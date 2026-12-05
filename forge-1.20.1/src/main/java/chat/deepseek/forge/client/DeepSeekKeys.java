package chat.deepseek.forge.client;

import net.minecraft.client.KeyMapping;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

/** Client key mapping: aim at a creature and press V to talk to it. */
@Mod.EventBusSubscriber(modid = "deepseekchat", value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class DeepSeekKeys {

    public static final KeyMapping TALK = new KeyMapping("key.deepseekchat.talk", GLFW.GLFW_KEY_V,
            "key.categories.deepseekchat");

    private DeepSeekKeys() {
    }

    @SubscribeEvent
    public static void register(RegisterKeyMappingsEvent event) {
        event.register(TALK);
    }
}
