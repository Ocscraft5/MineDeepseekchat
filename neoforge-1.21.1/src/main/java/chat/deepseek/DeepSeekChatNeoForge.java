package chat.deepseek;

import chat.deepseek.core.ChatService;
import chat.deepseek.core.ConfigModel;
import chat.deepseek.core.Msg;
import chat.deepseek.mc.CommandFeedback;
import chat.deepseek.mc.ConfigAccess;
import chat.deepseek.mc.DeepSeekCommand;
import net.minecraft.commands.CommandSourceStack;
import chat.deepseek.neoforge.NeoConfig;
import chat.deepseek.neoforge.NeoPlatform;
import com.mojang.logging.LogUtils;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import chat.deepseek.core.EntityProfile;
import chat.deepseek.core.InteractionRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.Villager;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.ServerChatEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import org.slf4j.Logger;

@Mod(DeepSeekChatNeoForge.MODID)
public final class DeepSeekChatNeoForge {
    public static final String MODID = "deepseekchat";
    public static final Logger LOGGER = LogUtils.getLogger();

    private final ChatService service = new ChatService(new NeoPlatform());

    public DeepSeekChatNeoForge(ModContainer container, IEventBus modBus) {
        container.registerConfig(ModConfig.Type.COMMON, NeoConfig.SPEC);
        modBus.addListener(chat.deepseek.neoforge.network.BubbleNetwork::register);
        NeoForge.EVENT_BUS.addListener(this::onRegisterCommands);
        NeoForge.EVENT_BUS.addListener(this::onServerChat);
        NeoForge.EVENT_BUS.addListener(this::onServerStopping);
        NeoForge.EVENT_BUS.addListener(this::onEntityInteract);
        if (FMLEnvironment.dist == Dist.CLIENT) {
            chat.deepseek.neoforge.client.ClientConfigUi.register(container);
            chat.deepseek.neoforge.client.ClientEvents.register();
        }
        LOGGER.info("DeepSeek Chat loaded (NeoForge 1.21.1)");
    }

    private void onRegisterCommands(RegisterCommandsEvent event) {
        DeepSeekCommand.register(event.getDispatcher(), service, new ConfigAccess() {
            @Override
            public ConfigModel snapshot() {
                return NeoConfig.snapshot();
            }

            @Override
            public void save(ConfigModel model) {
                NeoConfig.save(model);
            }
        }, new CommandFeedback() {
            @Override
            public void success(CommandSourceStack source, Msg msg) {
                source.sendSuccess(() -> NeoPlatform.toComponent(msg), false);
            }

            @Override
            public void failure(CommandSourceStack source, Msg msg) {
                source.sendFailure(NeoPlatform.toComponent(msg));
            }
        });
    }

    private void onServerChat(ServerChatEvent event) {
        ConfigModel config = NeoConfig.snapshot();
        String prefix = config.chatPrefix;
        if (prefix == null || prefix.isBlank()) {
            return;
        }
        String raw = event.getRawText();
        if (!raw.startsWith(prefix)) {
            return;
        }
        event.setCanceled(true);
        String text = raw.substring(prefix.length()).strip();
        if (!text.isEmpty()) {
            service.ask(event.getPlayer().getUUID(), text);
        }
    }

    private void onServerStopping(ServerStoppingEvent event) {
        service.shutdown();
    }

    private void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getEntity().level().isClientSide()) {
            return;
        }
        if (!(event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player)) {
            return;
        }
        ConfigModel config = NeoConfig.snapshot();
        if (!config.interactionEnabled) {
            return;
        }
        boolean sneaking = player.isShiftKeyDown() || player.isCrouching();
        if (config.logRequests) {
            LOGGER.info("[deepseekchat] entity interact sneak={} sneakRequired={} cancel={}",
                    sneaking, config.interactionRequireSneak, config.interactionCancelInteraction);
        }
        if (config.interactionRequireSneak && !sneaking) {
            return;
        }
        Entity target = event.getTarget();
        String typeId = BuiltInRegistries.ENTITY_TYPE.getKey(target.getType()).toString();
        EntityProfile profile = profileOf(target, typeId, player);
        chat.deepseek.core.Presets.Preset preset = chat.deepseek.core.Presets.find(
                chat.deepseek.core.Presets.parse(config.interactionEntities), typeId, profile.profession);
        if (preset == null) {
            return;
        }
        String template = preset.prompt();
        if (config.interactionCancelInteraction) {
            event.setCanceled(true);
        }
        service.askEntity(player.getUUID(), profile, template);
    }

    private static EntityProfile profileOf(Entity entity, String typeId, net.minecraft.server.level.ServerPlayer player) {
        String profession = null;
        int level = 0;
        if (entity instanceof Villager villager) {
            profession = BuiltInRegistries.VILLAGER_PROFESSION
                    .getKey(villager.getVillagerData().getProfession()).toString();
            level = villager.getVillagerData().getLevel();
        }
        float health = entity instanceof LivingEntity living ? living.getHealth() : 0.0F;
        String owner = ownerName(entity);
        boolean isOwner = ownerId(entity) != null && ownerId(entity).equals(player.getUUID());
        boolean tameable = entity instanceof net.minecraft.world.entity.TamableAnimal;
        boolean tamed = entity instanceof net.minecraft.world.entity.TamableAnimal tamable && tamable.isTame();
        return new EntityProfile(entity.getUUID(), typeId, entity.getName().getString(),
                profession, level, health, owner, isOwner, tameable, tamed);
    }

    private static java.util.UUID ownerId(Entity entity) {
        return entity instanceof net.minecraft.world.entity.OwnableEntity ownable ? ownable.getOwnerUUID() : null;
    }

    private static String ownerName(Entity entity) {
        if (!(entity instanceof net.minecraft.world.entity.OwnableEntity ownable)) {
            return null;
        }
        java.util.UUID id = ownable.getOwnerUUID();
        if (id == null) {
            return null;
        }
        if (entity.getServer() != null) {
            var online = entity.getServer().getPlayerList().getPlayer(id);
            if (online != null) {
                return online.getGameProfile().getName();
            }
        }
        return id.toString();
    }
}