package chat.deepseek.forge.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Opens the vanilla chat bar aimed at the entity under the crosshair. */
@Mod.EventBusSubscriber(modid = "deepseekchat", value = Dist.CLIENT)
public final class DeepSeekKeyHandler {

    private static Integer pendingEntity;

    private DeepSeekKeyHandler() {
    }

    /** Entity that the next sent chat line should go to. */
    public static Integer takePending() {
        Integer id = pendingEntity;
        pendingEntity = null;
        return id;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return;
        }
        if (minecraft.screen == null) {
            pendingEntity = null;
        } else {
            return;
        }
        while (DeepSeekKeys.TALK.consumeClick()) {
            if (minecraft.hitResult instanceof EntityHitResult hit && hit.getEntity() != minecraft.player) {
                pendingEntity = hit.getEntity().getId();
                minecraft.setScreen(new ChatScreen(""));
            } else {
                minecraft.player.displayClientMessage(Component.translatable("deepseekchat.msg.no_target"), true);
            }
        }
    }
}
