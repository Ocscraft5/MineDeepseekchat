package chat.deepseek.core;

import java.util.List;
import java.util.UUID;

/** Everything the shared service needs from the loader specific side. */
public interface ChatPlatform {

    /** Sends one prefixed chat line to a single player. */
    void send(UUID player, Msg msg);

    /** Sends one chat line attributed to an entity instead of the mod. */
    default void sendAs(UUID player, UUID entityId, Msg msg) {
        send(player, msg);
    }

    /** Sends a transient action bar line; an empty key clears it. */
    void sendActionBar(UUID player, Msg msg);

    /** Sends one prefixed chat line to every online player. */
    void broadcast(Msg msg);

    boolean isOnline(UUID player);

    String playerName(UUID player);

    String playerWorld(UUID player);

    /** "x y z" of the player, used when chat.sharePosition is enabled. */
    String playerPosition(UUID player);

    void runOnServer(Runnable task);

    /** Runs a command as the player with the given permission level. */
    boolean runCommand(UUID player, String command, int permissionLevel);

    /** Best permission level the player currently has (0-4). */
    int permissionLevel(UUID player);

    /** Shows a speech bubble above the entity to nearby players. */
    void showBubble(UUID entityId, String text, int durationMillis, int argb);

    /** Main-hand item plus local recipe context for the system prompt, or null. */
    default String heldItemContext(UUID player) {
        return null;
    }

    /** Shows a big title on the player's screen (used by the undercover game). */
    default void showTitle(UUID player, String text) {
    }

    /** Villager trade list + match hint for the entity, or null. */
    default String tradeContext(UUID entityId, String message) {
        return null;
    }

    /** Deterministic recipe/material lines for the main-hand item. */
    default List<String> recipeLines(UUID player, int items) {
        return List.of();
    }

    ConfigModel config();

    void log(String message);
}