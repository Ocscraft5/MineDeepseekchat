package chat.deepseek.neoforge.client;

import net.minecraft.client.KeyMapping;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.bus.api.SubscribeEvent;
import org.lwjgl.glfw.GLFW;

/** Client key mapping: aim at a creature and press V to talk to it. */
@EventBusSubscriber(modid = "deepseekchat", bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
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
