package chat.deepseek.neoforge.client;

import chat.deepseek.core.Presets;
import chat.deepseek.neoforge.NeoConfig;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** Preset list editor for NeoForge (the generic screen only edits the raw list). */
public final class NeoPresetScreen extends Screen {

    private static final int WIDTH = 220;

    private final Screen parent;
    private final List<Presets.Preset> presets = new ArrayList<>();
    private int scroll;

    public NeoPresetScreen(Screen parent) {
        super(Component.translatable("deepseekchat.config.tab.presets"));
        this.parent = parent;
        this.presets.addAll(Presets.parse(NeoConfig.snapshot().interactionEntities));
    }

    @Override
    protected void init() {
        rebuild();
    }

    private void rebuild() {
        clearWidgets();
        int left = this.width / 2 - WIDTH / 2;
        int top = 56;
        int visible = Math.max(1, (this.height - top - 100) / 22);

        for (int i = 0; i < visible && scroll + i < presets.size(); i++) {
            final int index = scroll + i;
            Presets.Preset preset = presets.get(index);
            String label = (preset.enabled() ? "[ON] " : "[OFF] ") + preset.entityId();
            if (label.length() > 28) {
                label = label.substring(0, 28);
            }
            addRenderableWidget(Button.builder(Component.literal(label), b -> {
                Presets.Preset old = presets.get(index);
                presets.set(index, new Presets.Preset(!old.enabled(), old.entityId(), old.prompt()));
                persist();
                rebuild();
            }).bounds(left, top + i * 22, 170, 18).build());
            addRenderableWidget(Button.builder(Component.literal("X"), b -> {
                presets.remove(index);
                persist();
                rebuild();
            }).bounds(left + 174, top + i * 22, 20, 18).build());
        }

        int addY = top + visible * 22 + 10;
        EditBox idBox = new EditBox(this.font, left, addY, 90, 18, Component.empty());
        idBox.setMaxLength(160);
        idBox.setValue("minecraft:villager");
        addRenderableWidget(idBox);
        EditBox promptBox = new EditBox(this.font, left + 94, addY, 126, 18, Component.empty());
        promptBox.setMaxLength(400);
        addRenderableWidget(promptBox);
        addRenderableWidget(Button.builder(Component.literal("+"), b -> {
            if (!idBox.getValue().isBlank() && !promptBox.getValue().isBlank()) {
                presets.add(new Presets.Preset(true, idBox.getValue().strip(), promptBox.getValue().strip()));
                persist();
                rebuild();
            }
        }).bounds(left + 224, addY, 20, 18).build());

        addRenderableWidget(Button.builder(Component.translatable("deepseekchat.config.reset"), b -> {
            presets.clear();
            presets.addAll(Presets.defaults());
            persist();
            rebuild();
        }).bounds(left, this.height - 26, 100, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("deepseekchat.config.cancel"), b -> onClose())
                .bounds(left + 120, this.height - 26, 100, 20).build());
    }

    private void persist() {
        var model = NeoConfig.snapshot();
        model.interactionEntities = Presets.format(presets);
        NeoConfig.save(model);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 24, 0xFFFFFF);
        graphics.drawString(this.font, Component.translatable("deepseekchat.config.presetsHint"),
                this.width / 2 - WIDTH / 2, 40, 0xA0A0A0, false);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            this.minecraft.setScreen(parent);
        }
    }
}
