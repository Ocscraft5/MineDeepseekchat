package chat.deepseek.neoforge.client;

import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientChatEvent;

/** Hijacks the next chat line while a talk target is pending. */
@EventBusSubscriber(modid = "deepseekchat", bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public final class DeepSeekChatHandler {

    private DeepSeekChatHandler() {
    }

    @SubscribeEvent
    public static void onChat(ClientChatEvent event) {
        Integer id = DeepSeekKeyHandler.takePending();
        if (id == null) {
            return;
        }
        event.setCanceled(true);
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null) {
            minecraft.player.connection.sendCommand("d talk " + id + " " + event.getMessage());
        }
    }
}
