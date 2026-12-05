package chat.deepseek.forge.client;

import chat.deepseek.core.ConfigModel;
import chat.deepseek.core.Presets;
import chat.deepseek.forge.ForgeConfig;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Function;

/** Hand written config screen with tabs and a scrollable field area. */
public final class DeepSeekConfigScreen extends Screen {

    private enum Kind { TEXT, INT, LIST, BOOL }

    private static final class Row {
        final String labelKey;
        final Kind kind;
        final Function<ConfigModel, String> read;
        final BiConsumer<ConfigModel, String> write;
        final Function<ConfigModel, Boolean> readBool;
        final BiConsumer<ConfigModel, Boolean> writeBool;

        Row(String labelKey, Kind kind,
            Function<ConfigModel, String> read, BiConsumer<ConfigModel, String> write,
            Function<ConfigModel, Boolean> readBool, BiConsumer<ConfigModel, Boolean> writeBool) {
            this.labelKey = labelKey;
            this.kind = kind;
            this.read = read;
            this.write = write;
            this.readBool = readBool;
            this.writeBool = writeBool;
        }
    }

    private static final int ROW_HEIGHT = 30;
    private static final int FIELD_WIDTH = 200;
    private static final int FIELD_HEIGHT = 18;
    private static final String[] TAB_KEYS = {
            "deepseekchat.config.tab.api", "deepseekchat.config.tab.chat", "deepseekchat.config.tab.interaction",
            "deepseekchat.config.tab.commands", "deepseekchat.config.tab.bubble", "deepseekchat.config.tab.presets"
    };

    private static final int PRESET_TAB = 5;

    private final Screen parent;
    private final List<List<Row>> tabs = new ArrayList<>();
    private final Map<Row, EditBox> editors = new LinkedHashMap<>();
    private final Map<Row, Button> toggles = new LinkedHashMap<>();

    private ConfigModel draft;
    private final List<Presets.Preset> presetDraft = new ArrayList<>();
    private int tab;
    private int scroll;

    public DeepSeekConfigScreen(Screen parent) {
        super(Component.translatable("deepseekchat.config.title"));
        this.parent = parent;
        this.draft = ForgeConfig.snapshot();
        this.presetDraft.addAll(Presets.parse(this.draft.interactionEntities));
        buildRows();
    }

    private void buildRows() {
        List<Row> api = new ArrayList<>();
        api.add(text("deepseekchat.config.apiKey", c -> c.apiKey, (c, v) -> c.apiKey = v));
        api.add(text("deepseekchat.config.baseUrl", c -> c.baseUrl, (c, v) -> c.baseUrl = v));
        api.add(text("deepseekchat.config.model", c -> c.model, (c, v) -> c.model = v));
        api.add(text("deepseekchat.config.temperature", c -> String.valueOf(c.temperature), (c, v) -> c.temperature = parseDouble(v, c.temperature)));
        api.add(text("deepseekchat.config.maxTokens", c -> String.valueOf(c.maxTokens), (c, v) -> c.maxTokens = parseInt(v, c.maxTokens)));
        api.add(text("deepseekchat.config.timeoutSeconds", c -> String.valueOf(c.timeoutSeconds), (c, v) -> c.timeoutSeconds = parseInt(v, c.timeoutSeconds)));
        api.add(text("deepseekchat.config.proxyHost", c -> c.proxyHost, (c, v) -> c.proxyHost = v));
        api.add(text("deepseekchat.config.proxyPort", c -> String.valueOf(c.proxyPort), (c, v) -> c.proxyPort = parseInt(v, c.proxyPort)));
        tabs.add(api);

        List<Row> chat = new ArrayList<>();
        chat.add(text("deepseekchat.config.systemPrompt", c -> c.systemPrompt, (c, v) -> c.systemPrompt = v));
        chat.add(text("deepseekchat.config.messagePrefix", c -> c.messagePrefix, (c, v) -> c.messagePrefix = v));
        chat.add(text("deepseekchat.config.maxHistory", c -> String.valueOf(c.maxHistory), (c, v) -> c.maxHistory = parseInt(v, c.maxHistory)));
        chat.add(text("deepseekchat.config.maxInputChars", c -> String.valueOf(c.maxInputChars), (c, v) -> c.maxInputChars = parseInt(v, c.maxInputChars)));
        chat.add(text("deepseekchat.config.cooldownMillis", c -> String.valueOf(c.cooldownMillis), (c, v) -> c.cooldownMillis = parseInt(v, c.cooldownMillis)));
        chat.add(text("deepseekchat.config.chatPrefix", c -> c.chatPrefix, (c, v) -> c.chatPrefix = v));
        chat.add(bool("deepseekchat.config.broadcastToAll", c -> c.broadcastToAll, (c, v) -> c.broadcastToAll = v));
        chat.add(bool("deepseekchat.config.sharePosition", c -> c.sharePosition, (c, v) -> c.sharePosition = v));
        chat.add(text("deepseekchat.config.requirePermissionLevel", c -> String.valueOf(c.requirePermissionLevel), (c, v) -> c.requirePermissionLevel = parseInt(v, c.requirePermissionLevel)));
        chat.add(text("deepseekchat.config.maxConcurrentRequests", c -> String.valueOf(c.maxConcurrentRequests), (c, v) -> c.maxConcurrentRequests = parseInt(v, c.maxConcurrentRequests)));
        chat.add(text("deepseekchat.config.maxReplyParts", c -> String.valueOf(c.maxReplyParts), (c, v) -> c.maxReplyParts = parseInt(v, c.maxReplyParts)));
        chat.add(text("deepseekchat.config.language", c -> c.language, (c, v) -> c.language = v));
        tabs.add(chat);

        List<Row> interaction = new ArrayList<>();
        interaction.add(bool("deepseekchat.config.interactionEnabled", c -> c.interactionEnabled, (c, v) -> c.interactionEnabled = v));
        interaction.add(bool("deepseekchat.config.interactionRequireSneak", c -> c.interactionRequireSneak, (c, v) -> c.interactionRequireSneak = v));
        interaction.add(bool("deepseekchat.config.interactionCancel", c -> c.interactionCancelInteraction, (c, v) -> c.interactionCancelInteraction = v));
        interaction.add(text("deepseekchat.config.interactionCooldown", c -> String.valueOf(c.interactionCooldownMillis), (c, v) -> c.interactionCooldownMillis = parseInt(v, c.interactionCooldownMillis)));
        interaction.add(list("deepseekchat.config.interactionEntities", c -> c.interactionEntities, (c, v) -> c.interactionEntities = v));
        tabs.add(interaction);

        List<Row> commands = new ArrayList<>();
        commands.add(bool("deepseekchat.config.allowCommands", c -> c.allowCommands, (c, v) -> c.allowCommands = v));
        commands.add(list("deepseekchat.config.commandWhitelist", c -> c.commandWhitelist, (c, v) -> c.commandWhitelist = v));
        commands.add(text("deepseekchat.config.commandPermissionLevel", c -> String.valueOf(c.commandPermissionLevel), (c, v) -> c.commandPermissionLevel = parseInt(v, c.commandPermissionLevel)));
        commands.add(text("deepseekchat.config.maxCommandsPerReply", c -> String.valueOf(c.maxCommandsPerReply), (c, v) -> c.maxCommandsPerReply = parseInt(v, c.maxCommandsPerReply)));
        tabs.add(commands);

        List<Row> bubble = new ArrayList<>();
        bubble.add(bool("deepseekchat.config.bubbleEnabled", c -> c.bubbleEnabled, (c, v) -> c.bubbleEnabled = v));
        bubble.add(text("deepseekchat.config.bubbleDuration", c -> String.valueOf(c.bubbleDurationSeconds), (c, v) -> c.bubbleDurationSeconds = parseInt(v, c.bubbleDurationSeconds)));
        bubble.add(text("deepseekchat.config.bubbleDistance", c -> String.valueOf(c.bubbleMaxDistance), (c, v) -> c.bubbleMaxDistance = parseInt(v, c.bubbleMaxDistance)));
        bubble.add(text("deepseekchat.config.bubbleLines", c -> String.valueOf(c.bubbleMaxLines), (c, v) -> c.bubbleMaxLines = parseInt(v, c.bubbleMaxLines)));
        bubble.add(text("deepseekchat.config.bubbleBackground", c -> c.bubbleBackgroundColor, (c, v) -> c.bubbleBackgroundColor = v));
        bubble.add(bool("deepseekchat.config.bubbleMirror", c -> c.bubbleMirrorToChat, (c, v) -> c.bubbleMirrorToChat = v));
        tabs.add(bubble);

        tabs.add(new ArrayList<>());
    }

    private static Row text(String key, Function<ConfigModel, String> read, BiConsumer<ConfigModel, String> write) {
        return new Row(key, Kind.TEXT, read, write, null, null);
    }

    private static Row list(String key, Function<ConfigModel, List<String>> read, BiConsumer<ConfigModel, List<String>> write) {
        return new Row(key, Kind.LIST,
                c -> String.join(";", read.apply(c)),
                (c, v) -> write.accept(c, splitList(v)), null, null);
    }

    private static Row bool(String key, Function<ConfigModel, Boolean> read, BiConsumer<ConfigModel, Boolean> write) {
        return new Row(key, Kind.BOOL, null, null, read, write);
    }

    private static List<String> splitList(String value) {
        List<String> out = new ArrayList<>();
        if (value == null) {
            return out;
        }
        for (String part : value.split(";")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                out.add(trimmed);
            }
        }
        return out;
    }

    private static int parseInt(String value, int fallback) {
        try {
            return Integer.parseInt(value.trim());
        } catch (RuntimeException e) {
            return fallback;
        }
    }

    private static double parseDouble(String value, double fallback) {
        try {
            return Double.parseDouble(value.trim());
        } catch (RuntimeException e) {
            return fallback;
        }
    }

    @Override
    protected void init() {
        rebuild();
    }

    private void rebuild() {
        clearWidgets();
        editors.clear();
        toggles.clear();

        int tabWidth = Math.max(52, (this.width - 20) / TAB_KEYS.length);
        int tabX = this.width / 2 - (tabWidth * TAB_KEYS.length) / 2;
        for (int i = 0; i < TAB_KEYS.length; i++) {
            final int index = i;
            Button button = Button.builder(Component.translatable(TAB_KEYS[i]), b -> {
                flush();
                tab = index;
                scroll = 0;
                rebuild();
            }).bounds(tabX + i * tabWidth, 22, tabWidth - 2, 18).build();
            button.active = i != tab;
            addRenderableWidget(button);
        }

        int left = this.width / 2 - FIELD_WIDTH / 2;
        int top = 48;
        if (tab == PRESET_TAB) {
            rebuildPresets(left, 60);
            addFooter(left);
            return;
        }

        List<Row> rows = tabs.get(tab);
        int visible = visibleRows();
        for (int i = 0; i < visible && scroll + i < rows.size(); i++) {
            Row row = rows.get(scroll + i);
            int y = top + i * ROW_HEIGHT;
            if (row.kind == Kind.BOOL) {
                Button toggle = Button.builder(booleanLabel(row), b -> {
                    boolean next = !row.readBool.apply(draft);
                    row.writeBool.accept(draft, next);
                    b.setMessage(booleanLabel(row));
                }).bounds(left, y + 10, FIELD_WIDTH, FIELD_HEIGHT).build();
                addRenderableWidget(toggle);
                toggles.put(row, toggle);
            } else {
                EditBox box = new EditBox(this.font, left, y + 10, FIELD_WIDTH, FIELD_HEIGHT, Component.empty());
                box.setMaxLength(row.kind == Kind.LIST ? 1024 : 512);
                box.setValue(row.read.apply(draft));
                addRenderableWidget(box);
                editors.put(row, box);
            }
        }

        addFooter(left);
    }

    private void addFooter(int left) {
        int footerY = this.height - 26;
        addRenderableWidget(Button.builder(Component.translatable("deepseekchat.config.save"), b -> {
            flush();
            draft.interactionEntities = Presets.format(presetDraft);
            ForgeConfig.save(draft);
            onClose();
        }).bounds(left, footerY, 64, 18).build());
        addRenderableWidget(Button.builder(Component.translatable("deepseekchat.config.cancel"), b -> onClose())
                .bounds(left + 68, footerY, 64, 18).build());
        addRenderableWidget(Button.builder(Component.translatable("deepseekchat.config.reset"), b -> {
            draft = new ConfigModel();
            presetDraft.clear();
            presetDraft.addAll(Presets.defaults());
            scroll = 0;
            rebuild();
        }).bounds(left + 136, footerY, Math.max(60, FIELD_WIDTH - 136), 18).build());
    }

    private void rebuildPresets(int left, int top) {
        int visible = Math.max(1, (this.height - top - 100) / 22);
        int y = top;
        for (int i = 0; i < visible && scroll + i < presetDraft.size(); i++) {
            final int index = scroll + i;
            Presets.Preset preset = presetDraft.get(index);
            String label = (preset.enabled() ? "[ON] " : "[OFF] ") + preset.entityId();
            if (label.length() > 26) {
                label = label.substring(0, 26);
            }
            addRenderableWidget(Button.builder(Component.literal(label), b -> {
                Presets.Preset old = presetDraft.get(index);
                presetDraft.set(index, new Presets.Preset(!old.enabled(), old.entityId(), old.prompt()));
                persistPresets();
                rebuild();
            }).bounds(left, y, 150, 18).build());
            addRenderableWidget(Button.builder(Component.literal("X"), b -> {
                presetDraft.remove(index);
                persistPresets();
                rebuild();
            }).bounds(left + 154, y, 20, 18).build());
            y += 22;
        }

        int addY = top + visible * 22 + 8;
        EditBox idBox = new EditBox(this.font, left, addY, 80, 18, Component.empty());
        idBox.setMaxLength(120);
        idBox.setValue("minecraft:villager");
        addRenderableWidget(idBox);
        EditBox promptBox = new EditBox(this.font, left + 84, addY, 96, 18, Component.empty());
        promptBox.setMaxLength(400);
        promptBox.setValue("");
        addRenderableWidget(promptBox);
        addRenderableWidget(Button.builder(Component.literal("+"), b -> {
            if (!idBox.getValue().isBlank() && !promptBox.getValue().isBlank()) {
                presetDraft.add(new Presets.Preset(true, idBox.getValue().strip(), promptBox.getValue().strip()));
                persistPresets();
                rebuild();
            }
        }).bounds(left + 184, addY, 20, 18).build());
    }

    private void persistPresets() {
        draft.interactionEntities = Presets.format(presetDraft);
        ForgeConfig.save(draft);
    }

    private int visibleRows() {
        int available = this.height - 48 - 40;
        return Math.max(1, available / ROW_HEIGHT);
    }

    private Component booleanLabel(Row row) {
        boolean value = row.readBool.apply(draft);
        return Component.translatable(row.labelKey).append(": ").append(value ? "ON" : "OFF");
    }

    private void flush() {
        for (Map.Entry<Row, EditBox> entry : editors.entrySet()) {
            entry.getKey().write.accept(draft, entry.getValue().getValue());
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        List<Row> rows = tabs.get(tab);
        int maxScroll = Math.max(0, rows.size() - visibleRows());
        int next = Math.max(0, Math.min(maxScroll, scroll - (int) Math.signum(delta)));
        if (next != scroll) {
            flush();
            scroll = next;
            rebuild();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 8, 0xFFFFFF);

        if (tab == PRESET_TAB) {
            graphics.drawString(this.font, Component.translatable("deepseekchat.config.presetsHint"),
                    this.width / 2 - FIELD_WIDTH / 2, 43, 0xA0A0A0, false);
            super.render(graphics, mouseX, mouseY, partialTick);
            return;
        }
        List<Row> rows = tabs.get(tab);
        int visible = visibleRows();
        int left = this.width / 2 - FIELD_WIDTH / 2;
        int top = 48;
        for (int i = 0; i < visible && scroll + i < rows.size(); i++) {
            Row row = rows.get(scroll + i);
            graphics.drawString(this.font, Component.translatable(row.labelKey), left, top + i * ROW_HEIGHT, 0xA0A0A0, false);
        }

        super.render(graphics, mouseX, mouseY, partialTick);
        drawScrollbar(graphics, rows.size(), visible);
    }

    private void drawScrollbar(GuiGraphics graphics, int total, int visible) {
        if (total <= visible) {
            return;
        }
        int left = this.width / 2 + FIELD_WIDTH / 2 + 6;
        int top = 48;
        int height = visible * ROW_HEIGHT - 12;
        graphics.fill(left, top, left + 3, top + height, 0x40FFFFFF);
        int thumb = Math.max(12, height * visible / total);
        int offset = (height - thumb) * scroll / Math.max(1, total - visible);
        graphics.fill(left, top + offset, left + 3, top + offset + thumb, 0xFFFFFFFF);
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            this.minecraft.setScreen(parent);
        }
    }
}