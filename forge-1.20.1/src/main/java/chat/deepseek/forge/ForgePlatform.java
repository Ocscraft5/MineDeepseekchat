package chat.deepseek.forge;

import chat.deepseek.DeepSeekChat;
import chat.deepseek.core.ChatPlatform;
import chat.deepseek.core.ConfigModel;
import chat.deepseek.core.Messages;
import chat.deepseek.core.Msg;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.server.ServerLifecycleHooks;

import java.util.UUID;

public final class ForgePlatform implements ChatPlatform {

    @Override
    public void send(UUID player, Msg msg) {
        ServerPlayer p = player(player);
        if (p != null) {
            p.sendSystemMessage(format(msg));
        }
    }

    @Override
    public void sendAs(UUID player, UUID entityId, Msg msg) {
        ServerPlayer p = player(player);
        if (p == null) {
            return;
        }
        Entity entity = findEntity(entityId);
        if (entity == null) {
            send(player, msg);
            return;
        }
        p.sendSystemMessage(Component.literal("<").withStyle(ChatFormatting.YELLOW)
                .append(entity.getDisplayName())
                .append(Component.literal("> ").withStyle(ChatFormatting.YELLOW))
                .append(toComponent(msg)));
    }

    private static Entity findEntity(UUID id) {
        MinecraftServer server = server();
        if (server == null) {
            return null;
        }
        for (ServerLevel level : server.getAllLevels()) {
            Entity entity = level.getEntity(id);
            if (entity != null) {
                return entity;
            }
        }
        return null;
    }

    @Override
    public void sendActionBar(UUID player, Msg msg) {
        ServerPlayer p = player(player);
        if (p != null) {
            p.displayClientMessage(toComponent(msg), true);
        }
    }

    @Override
    public void broadcast(Msg msg) {
        MinecraftServer server = server();
        if (server != null) {
            server.getPlayerList().broadcastSystemMessage(format(msg), false);
        }
    }

    @Override
    public boolean isOnline(UUID player) {
        return player(player) != null;
    }

    @Override
    public String playerName(UUID player) {
        ServerPlayer p = player(player);
        return p == null ? "Player" : p.getGameProfile().getName();
    }

    @Override
    public String playerWorld(UUID player) {
        ServerPlayer p = player(player);
        return p == null ? "unknown" : p.level().dimension().location().toString();
    }

    @Override
    public String playerPosition(UUID player) {
        ServerPlayer p = player(player);
        return p == null ? "?" : p.getBlockX() + " " + p.getBlockY() + " " + p.getBlockZ();
    }

    @Override
    public void runOnServer(Runnable task) {
        MinecraftServer server = server();
        if (server != null) {
            server.execute(task);
        }
    }


    @Override
    public boolean runCommand(UUID player, String command, int permissionLevel) {
        ServerPlayer p = player(player);
        MinecraftServer server = server();
        if (p == null || server == null || command == null || command.isBlank()) {
            return false;
        }
        try {
            var source = p.createCommandSourceStack()
                    .withPermission(Math.max(0, Math.min(4, permissionLevel)))
                    .withSuppressedOutput();
            server.getCommands().getDispatcher().execute(command.strip(), source);
            return true;
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
            log("command rejected: /" + command + " -> " + e.getMessage());
            return false;
        } catch (RuntimeException e) {
            log("command failed: /" + command + " -> " + e.getMessage());
            return false;
        }
    }

    @Override
    public int permissionLevel(UUID player) {
        ServerPlayer p = player(player);
        if (p == null) {
            return 0;
        }
        for (int i = 4; i >= 0; i--) {
            if (p.hasPermissions(i)) {
                return i;
            }
        }
        return 0;
    }

    @Override
    public void showBubble(UUID entityId, String text, int durationMillis, int argb) {
        MinecraftServer server = server();
        if (server == null || text == null || text.isBlank()) {
            return;
        }
        Entity target = null;
        for (ServerLevel level : server.getAllLevels()) {
            target = level.getEntity(entityId);
            if (target != null) {
                break;
            }
        }
        if (target == null) {
            return;
        }
        ConfigModel config = config();
        double maxDistance = config.bubbleMaxDistance;
        double maxSq = maxDistance * maxDistance;
        int sent = 0;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.level() != target.level() || player.distanceToSqr(target) > maxSq) {
                continue;
            }
            if (net.minecraftforge.network.NetworkHooks.isVanillaConnection(player.connection.connection)) {
                continue;
            }
            chat.deepseek.forge.network.BubbleNetwork.sendTo(player, target.getId(), text, durationMillis, argb);
            sent++;
        }
        if (config.logRequests) {
            log("bubble for entity " + target.getId() + " sent to " + sent + " player(s)");
        }
    }

    @Override
    public void showTitle(UUID player, String text) {
        ServerPlayer p = player(player);
        if (p != null) {
            p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket(10, 80, 20));
            p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket(
                    Component.literal(text == null ? "" : text)));
        }
    }

    @Override
    public String tradeContext(UUID entityId, String message) {
        Entity entity = findEntity(entityId);
        if (!(entity instanceof net.minecraft.world.entity.npc.Villager villager)) {
            return null;
        }
        String base = chat.deepseek.mc.Trades.context(villager, message);
        String hint = librarianHint(villager);
        if (hint == null) {
            return base;
        }
        return base == null ? hint : base + "\n" + hint;
    }

    private static String librarianHint(net.minecraft.world.entity.npc.Villager villager) {
        if (villager.getVillagerData().getProfession()
                != net.minecraft.world.entity.npc.VillagerProfession.LIBRARIAN) {
            return null;
        }
        java.util.List<String> found = new java.util.ArrayList<>();
        for (var offer : villager.getOffers()) {
            var result = offer.getResult();
            if (!result.is(net.minecraft.world.item.Items.ENCHANTED_BOOK)) {
                continue;
            }
            var ench = net.minecraft.world.item.enchantment.EnchantmentHelper.getEnchantments(result);
            for (var entry : ench.entrySet()) {
                var key = net.minecraft.core.registries.BuiltInRegistries.ENCHANTMENT.getKey(entry.getKey());
                if (key == null) {
                    continue;
                }
                String path = key.getPath();
                int level = entry.getValue();
                if (path.equals("mending")) {
                    found.add("经验修补");
                } else if (path.equals("unbreaking") && level >= 3) {
                    found.add("耐久III");
                } else if (path.equals("protection") && level >= 4) {
                    found.add("保护IV");
                }
            }
        }
        if (found.isEmpty() || java.util.concurrent.ThreadLocalRandom.current().nextDouble() > 0.35D) {
            return null;
        }
        return "[提示] 这个图书管理员在卖：" + String.join("、", found)
                + "。可以在回答里偶尔自然提一下，不要每句都说。";
    }

    @Override
    public String heldItemContext(UUID player) {
        ServerPlayer p = player(player);
        return p == null ? null : Recipes.context(p);
    }

    @Override
    public java.util.List<String> recipeLines(UUID player, int items) {
        ServerPlayer p = player(player);
        return p == null ? java.util.List.of() : Recipes.lines(p, items);
    }

    @Override
    public ConfigModel config() {
        return ForgeConfig.snapshot();
    }

    @Override
    public void log(String message) {
        DeepSeekChat.LOGGER.info(message);
    }

    private static MinecraftServer server() {
        return ServerLifecycleHooks.getCurrentServer();
    }

    private static ServerPlayer player(UUID id) {
        MinecraftServer server = server();
        return server == null ? null : server.getPlayerList().getPlayer(id);
    }

    /** Resolves a message through the client language, falling back to the configured one. */
    public static Component toComponent(Msg msg) {
        if (msg.isLiteral()) {
            return Component.literal(String.valueOf(msg.args[0]));
        }
        ConfigModel config = ForgeConfig.snapshot();
        String fallback = Messages.fallback(config.language, msg.key, msg.args);
        return Component.translatableWithFallback(msg.key, fallback, msg.args);
    }

    private static Component format(Msg msg) {
        return Component.literal("[DeepSeek] ").withStyle(ChatFormatting.AQUA).append(toComponent(msg));
    }
}