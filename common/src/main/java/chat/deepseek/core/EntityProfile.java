package chat.deepseek.core;

import java.util.UUID;

/** Snapshot of the entity the player interacted with. */
public final class EntityProfile {

    public final UUID uuid;
    public final String typeId;
    public final String name;
    public final String profession;
    public final int level;
    public final float health;
    /** Name of the player who tamed/owns this entity, or null. */
    public final String owner;
    /** True when the player who clicked is the owner. */
    public final boolean playerIsOwner;
    /** True for wolves/cats/horses and other tameable types. */
    public final boolean tameable;
    /** True when the tameable entity is actually tamed. */
    public final boolean tamed;

    public EntityProfile(UUID uuid, String typeId, String name, String profession, int level, float health) {
        this(uuid, typeId, name, profession, level, health, null, false, false, false);
    }

    public EntityProfile(UUID uuid, String typeId, String name, String profession, int level, float health,
                         String owner, boolean playerIsOwner) {
        this(uuid, typeId, name, profession, level, health, owner, playerIsOwner, owner != null, owner != null);
    }

    public EntityProfile(UUID uuid, String typeId, String name, String profession, int level, float health,
                         String owner, boolean playerIsOwner, boolean tameable, boolean tamed) {
        this.uuid = uuid;
        this.typeId = typeId;
        this.name = name;
        this.profession = profession;
        this.level = level;
        this.health = health;
        this.owner = owner;
        this.playerIsOwner = playerIsOwner;
        this.tameable = tameable;
        this.tamed = tamed;
    }
}
