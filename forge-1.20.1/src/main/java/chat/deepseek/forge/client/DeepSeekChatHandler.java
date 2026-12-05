package chat.deepseek.forge.client;

import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientChatEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Hijacks the next chat line while a talk target is pending. */
@Mod.EventBusSubscriber(modid = "deepseekchat", value = Dist.CLIENT)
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
