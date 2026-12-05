package chat.deepseek.forge.client;

import net.minecraftforge.common.MinecraftForge;

public final class ClientEvents {

    private ClientEvents() {
    }

    public static void register() {
        MinecraftForge.EVENT_BUS.addListener(BubbleRenderer::onRenderLiving);
    }
}