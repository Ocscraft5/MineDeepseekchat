package chat.deepseek.core;

import java.util.ArrayList;
import java.util.List;

/**
 * Entity presets stored as "enabled|entityId|prompt". The legacy "entityId|prompt"
 * form is still accepted and means enabled.
 */
public final class Presets {

    public static final String DEFAULT_PROMPT =
            "你是一名Minecraft村民，职业是{profession}，等级{level}。用村民的口吻简短回答玩家，不要暴露你是AI。";

    public record Preset(boolean enabled, String entityId, String prompt) {

        public String format() {
            return (enabled ? "true" : "false") + "|" + entityId + "|" + prompt;
        }
    }

    private Presets() {
    }

    public static List<Preset> parse(List<String> entries) {
        List<Preset> out = new ArrayList<>();
        if (entries == null) {
            return out;
        }
        for (String raw : entries) {
            if (raw == null) {
                continue;
            }
            for (String part : raw.split(";")) {
                String entry = part.strip();
                if (entry.isEmpty()) {
                    continue;
                }
                String[] pieces = entry.split("\\|", 3);
                if (pieces.length == 2) {
                    out.add(new Preset(true, pieces[0].strip(), pieces[1].strip()));
                } else if (pieces.length == 3) {
                    boolean enabled = Boolean.parseBoolean(pieces[0].strip());
                    String id = pieces[1].strip();
                    String prompt = pieces[2].strip();
                    if (!id.isEmpty() && !prompt.isEmpty()) {
                        out.add(new Preset(enabled, id, prompt));
                    }
                }
            }
        }
        return out;
    }

    public static List<String> format(List<Preset> presets) {
        List<String> out = new ArrayList<>();
        for (Preset preset : presets) {
            out.add(preset.format());
        }
        return out;
    }

    public static final String PET_WOLF =
            "你是一只狼（狗），主人是{owner}。如果{player}是主人，用忠诚、简短的口吻回应；未驯服时不要叫任何人主人。";
    public static final String PET_CAT =
            "你是一只猫，主人是{owner}。用高冷、简短的口吻回应{player}。";
    public static final String PET_HORSE =
            "你是一匹马，主人是{owner}。用简短、温顺的口吻回应{player}，可以带一点嘶鸣。";

    public static List<Preset> defaults() {
        List<Preset> out = new ArrayList<>();
        out.add(new Preset(true, "minecraft:villager", DEFAULT_PROMPT));
        out.add(new Preset(false, "minecraft:wolf", PET_WOLF));
        out.add(new Preset(false, "minecraft:cat", PET_CAT));
        out.add(new Preset(false, "minecraft:horse", PET_HORSE));
        return out;
    }

    /** First enabled preset matching the entity type; an exact profession wins over a generic one. */
    public static Preset find(List<Preset> presets, String entityId) {
        return find(presets, entityId, null);
    }

    public static Preset find(List<Preset> presets, String entityId, String profession) {
        Preset generic = null;
        for (Preset preset : presets) {
            if (!preset.enabled()) {
                continue;
            }
            String[] parts = preset.entityId().split("#", 2);
            if (!parts[0].equalsIgnoreCase(entityId)) {
                continue;
            }
            if (parts.length == 2) {
                if (profession != null && parts[1].equalsIgnoreCase(profession)) {
                    return preset;
                }
            } else if (generic == null) {
                generic = preset;
            }
        }
        return generic;
    }
}