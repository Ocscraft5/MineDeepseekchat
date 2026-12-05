package chat.deepseek.forge.client;

import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.fml.ModLoadingContext;

/** Registers the Mods-screen "Config" button for Forge 1.20.1. */
public final class ClientConfigUi {

    private ClientConfigUi() {
    }

    public static void register() {
        ModLoadingContext.get().registerExtensionPoint(
                ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory(
                        (minecraft, parent) -> new DeepSeekConfigScreen(parent)));
    }
}
