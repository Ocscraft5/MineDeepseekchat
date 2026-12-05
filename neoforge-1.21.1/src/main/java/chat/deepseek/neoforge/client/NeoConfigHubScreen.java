package chat.deepseek.neoforge.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;

/** Lets the player pick between the generic config page and the preset editor. */
public final class NeoConfigHubScreen extends Screen {

    private final ModContainer container;
    private final Screen parent;

    public NeoConfigHubScreen(ModContainer container, Screen parent) {
        super(Component.translatable("deepseekchat.config.title"));
        this.container = container;
        this.parent = parent;
    }

    @Override
    protected void init() {
        int left = this.width / 2 - 100;
        addRenderableWidget(Button.builder(Component.translatable("deepseekchat.config.general"), b ->
                this.minecraft.setScreen(new ConfigurationScreen(container, this)))
                .bounds(left, this.height / 2 - 26, 200, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("deepseekchat.config.tab.presets"), b ->
                this.minecraft.setScreen(new NeoPresetScreen(this)))
                .bounds(left, this.height / 2, 200, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("deepseekchat.config.cancel"), b -> onClose())
                .bounds(left, this.height / 2 + 40, 200, 20).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, this.height / 2 - 70, 0xFFFFFF);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            this.minecraft.setScreen(parent);
        }
    }
}
