package chat.deepseek.core;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Parses the "entityId|prompt" entries of interaction.entities. */
public final class InteractionRegistry {

    private InteractionRegistry() {
    }

    /** @return entity id -> prompt template, in configuration order. */
    public static Map<String, String> parse(List<String> entries) {
        Map<String, String> out = new LinkedHashMap<>();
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
                int bar = entry.indexOf('|');
                if (bar <= 0) {
                    continue;
                }
                String id = entry.substring(0, bar).strip().toLowerCase(Locale.ROOT);
                String prompt = entry.substring(bar + 1).strip();
                if (!id.isEmpty() && !prompt.isEmpty()) {
                    out.put(id, prompt);
                }
            }
        }
        return out;
    }

    public static String render(String template, EntityProfile entity, String playerName, String world) {
        if (template == null) {
            return "";
        }
        return template
                .replace("{profession}", entity == null || entity.profession == null ? "none" : entity.profession)
                .replace("{level}", entity == null ? "0" : String.valueOf(entity.level))
                .replace("{name}", entity == null || entity.name == null ? "" : entity.name)
                .replace("{health}", entity == null ? "0" : String.valueOf(Math.round(entity.health)))
                .replace("{owner}", entity == null || entity.owner == null ? "none" : entity.owner)
                .replace("{player}", playerName == null ? "Player" : playerName)
                .replace("{world}", world == null ? "unknown" : world);
    }
}
