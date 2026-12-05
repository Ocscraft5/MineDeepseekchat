package chat.deepseek.mc;

import chat.deepseek.core.ChatService;
import chat.deepseek.core.ConfigModel;
import chat.deepseek.core.Messages;
import chat.deepseek.core.Msg;
import chat.deepseek.core.Presets;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.server.level.ServerPlayer;

import java.util.function.Supplier;

/** Command tree shared by both loaders. */
public final class DeepSeekCommand {

    private DeepSeekCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher,
                                ChatService service,
                                ConfigAccess access,
                                CommandFeedback feedback) {
        Supplier<ConfigModel> config = access::snapshot;
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("deepseek")
                .requires(source -> source.hasPermission(config.get().requirePermissionLevel));

        root.then(Commands.argument("message", StringArgumentType.greedyString())
                .executes(ctx -> {
                    ServerPlayer player = player(ctx, feedback);
                    if (player == null) {
                        return 0;
                    }
                    service.ask(player.getUUID(), StringArgumentType.getString(ctx, "message"));
                    return 1;
                }));

        root.then(Commands.literal("clear").executes(ctx -> {
            ServerPlayer player = player(ctx, feedback);
            if (player == null) {
                return 0;
            }
            service.clear(player.getUUID());
            return 1;
        }));

        root.then(Commands.literal("status").executes(ctx -> {
            ServerPlayer player = player(ctx, feedback);
            if (player == null) {
                return 0;
            }
            feedback.success(ctx.getSource(), service.status(player.getUUID()));
            return 1;
        }));

        root.then(Commands.literal("help").executes(ctx -> {
            feedback.success(ctx.getSource(), ChatService.help());
            return 1;
        }));

        root.then(Commands.literal("undercover")
                .executes(ctx -> {
                    boolean next = !service.isUndercoverEnabled();
                    service.setUndercoverEnabled(next);
                    feedback.success(ctx.getSource(), Msg.literal(next ? "谁是卧底已启用。" : "谁是卧底已关闭。"));
                    return 1;
                })
                .then(Commands.literal("on").executes(ctx -> {
                    service.setUndercoverEnabled(true);
                    feedback.success(ctx.getSource(), Msg.literal("谁是卧底已启用。"));
                    return 1;
                }))
                .then(Commands.literal("off").executes(ctx -> {
                    service.setUndercoverEnabled(false);
                    feedback.success(ctx.getSource(), Msg.literal("谁是卧底已关闭。"));
                    return 1;
                }))
                .then(Commands.literal("all").executes(ctx -> {
                    ServerPlayer host = player(ctx, feedback);
                    if (host == null) {
                        return 0;
                    }
                    java.util.List<java.util.UUID> targets = new java.util.ArrayList<>();
                    if (host.getServer() != null) {
                        for (ServerPlayer online : host.getServer().getPlayerList().getPlayers()) {
                            targets.add(online.getUUID());
                        }
                    }
                    service.undercover(host.getUUID(), targets);
                    return 1;
                }))
                .then(Commands.argument("targets", EntityArgument.players())
                        .executes(ctx -> {
                            ServerPlayer host = player(ctx, feedback);
                            if (host == null) {
                                return 0;
                            }
                            var targets = EntityArgument.getPlayers(ctx, "targets").stream()
                                    .map(ServerPlayer::getUUID).toList();
                            service.undercover(host.getUUID(), targets);
                            return 1;
                        })));

        root.then(Commands.literal("talk")
                .then(Commands.argument("entity", IntegerArgumentType.integer())
                        .then(Commands.argument("message", StringArgumentType.greedyString())
                                .executes(ctx -> {
                                    ServerPlayer player = player(ctx, feedback);
                                    if (player == null) {
                                        return 0;
                                    }
                                    int id = IntegerArgumentType.getInteger(ctx, "entity");
                                    var target = player.level().getEntity(id);
                                    if (target == null || target == player || target.distanceToSqr(player) > 64.0D) {
                                        feedback.failure(ctx.getSource(), Msg.literal("找不到那个生物，或者距离太远。"));
                                        return 0;
                                    }
                                    var profile = EntityProfiles.of(target, player);
                                    var preset = Presets.find(
                                            Presets.parse(access.snapshot().interactionEntities),
                                            profile.typeId, profile.profession);
                                    if (preset == null || !preset.enabled()) {
                                        feedback.failure(ctx.getSource(), Msg.literal("这个生物没有启用对话预设。"));
                                        return 0;
                                    }
                                    service.askEntity(player.getUUID(), profile, preset.prompt(),
                                            StringArgumentType.getString(ctx, "message"));
                                    return 1;
                                }))));

        root.then(Commands.literal("recipe")
                .executes(ctx -> {
                    ServerPlayer player = player(ctx, feedback);
                    if (player == null) {
                        return 0;
                    }
                    for (String line : service.recipe(player.getUUID(), 0)) {
                        feedback.success(ctx.getSource(), Msg.literal(line));
                    }
                    return 1;
                })
                .then(Commands.argument("count", IntegerArgumentType.integer(1, 9999))
                        .executes(ctx -> {
                            ServerPlayer player = player(ctx, feedback);
                            if (player == null) {
                                return 0;
                            }
                            int count = IntegerArgumentType.getInteger(ctx, "count");
                            for (String line : service.recipe(player.getUUID(), count)) {
                                feedback.success(ctx.getSource(), Msg.literal(line));
                            }
                            return 1;
                        })));

        root.then(Commands.literal("preset")
                .then(Commands.literal("list").executes(ctx -> {
                    var presets = Presets.parse(access.snapshot().interactionEntities);
                    if (presets.isEmpty()) {
                        feedback.success(ctx.getSource(), Msg.literal("No presets configured."));
                        return 1;
                    }
                    for (int i = 0; i < presets.size(); i++) {
                        var preset = presets.get(i);
                        String line = (i + 1) + ". [" + (preset.enabled() ? "on" : "off") + "] "
                                + preset.entityId() + " -> " + preset.prompt();
                        feedback.success(ctx.getSource(), Msg.literal(line.length() > 200 ? line.substring(0, 200) + "..." : line));
                    }
                    return 1;
                }))
                .then(Commands.literal("add")
                        .then(Commands.argument("entity", StringArgumentType.string())
                                .then(Commands.argument("prompt", StringArgumentType.greedyString())
                                        .executes(ctx -> {
                                            ConfigModel model = access.snapshot();
                                            var presets = Presets.parse(model.interactionEntities);
                                            presets.add(new Presets.Preset(true,
                                                    StringArgumentType.getString(ctx, "entity").strip(),
                                                    StringArgumentType.getString(ctx, "prompt").strip()));
                                            model.interactionEntities = Presets.format(presets);
                                            access.save(model);
                                            feedback.success(ctx.getSource(), Msg.literal("Preset added."));
                                            return 1;
                                        }))))
                .then(Commands.literal("remove")
                        .then(Commands.argument("index", IntegerArgumentType.integer(1))
                                .executes(ctx -> {
                                    ConfigModel model = access.snapshot();
                                    var presets = Presets.parse(model.interactionEntities);
                                    int index = IntegerArgumentType.getInteger(ctx, "index") - 1;
                                    if (index < 0 || index >= presets.size()) {
                                        feedback.failure(ctx.getSource(), Msg.literal("Index out of range."));
                                        return 0;
                                    }
                                    presets.remove(index);
                                    model.interactionEntities = Presets.format(presets);
                                    access.save(model);
                                    feedback.success(ctx.getSource(), Msg.literal("Preset removed."));
                                    return 1;
                                })))
                .then(Commands.literal("on").then(presetToggle(access, feedback, true)))
                .then(Commands.literal("off").then(presetToggle(access, feedback, false)))
                .then(Commands.literal("default").executes(ctx -> {
                    ConfigModel model = access.snapshot();
                    model.interactionEntities = Presets.format(Presets.defaults());
                    access.save(model);
                    feedback.success(ctx.getSource(), Msg.literal("Presets reset to defaults."));
                    return 1;
                })));

        var node = dispatcher.register(root);

        dispatcher.register(Commands.literal("d")
                .requires(source -> source.hasPermission(config.get().requirePermissionLevel))
                .redirect(node));
        dispatcher.register(Commands.literal("deepseekchat")
                .requires(source -> source.hasPermission(config.get().requirePermissionLevel))
                .redirect(node));
    }

    private static com.mojang.brigadier.builder.RequiredArgumentBuilder<CommandSourceStack, Integer> presetToggle(
            ConfigAccess access, CommandFeedback feedback, boolean enabled) {
        return Commands.argument("index", IntegerArgumentType.integer(1)).executes(ctx -> {
            ConfigModel model = access.snapshot();
            var presets = Presets.parse(model.interactionEntities);
            int index = IntegerArgumentType.getInteger(ctx, "index") - 1;
            if (index < 0 || index >= presets.size()) {
                feedback.failure(ctx.getSource(), Msg.literal("Index out of range."));
                return 0;
            }
            var old = presets.get(index);
            presets.set(index, new Presets.Preset(enabled, old.entityId(), old.prompt()));
            model.interactionEntities = Presets.format(presets);
            access.save(model);
            feedback.success(ctx.getSource(), Msg.literal("Preset " + (index + 1) + " -> " + (enabled ? "on" : "off")));
            return 1;
        });
    }

    private static ServerPlayer player(CommandContext<CommandSourceStack> ctx, CommandFeedback feedback) {
        ServerPlayer player = ctx.getSource().getPlayer();
        if (player == null) {
            feedback.failure(ctx.getSource(), Msg.of(Messages.COMMAND_ONLY_PLAYER));
        }
        return player;
    }
}