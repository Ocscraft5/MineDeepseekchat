package chat.deepseek.neoforge.client;

import net.neoforged.fml.ModContainer;

import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

/** Registers NeoForge's built-in config screen (Mods screen -> Config button). */
public final class ClientConfigUi {

    private ClientConfigUi() {
    }

    public static void register(ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, (minecraft, parent) -> new NeoConfigHubScreen(container, parent));
    }
}