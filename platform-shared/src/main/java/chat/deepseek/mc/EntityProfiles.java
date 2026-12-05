package chat.deepseek.mc;

import chat.deepseek.core.EntityProfile;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.npc.Villager;

import java.util.UUID;

/** Builds the shared entity snapshot for presets, prompts and the talk command. */
public final class EntityProfiles {

    private EntityProfiles() {
    }

    public static EntityProfile of(Entity entity, ServerPlayer player) {
        String typeId = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString();
        String profession = null;
        int level = 0;
        if (entity instanceof Villager villager) {
            profession = BuiltInRegistries.VILLAGER_PROFESSION
                    .getKey(villager.getVillagerData().getProfession()).toString();
            level = villager.getVillagerData().getLevel();
        }
        float health = entity instanceof LivingEntity living ? living.getHealth() : 0.0F;
        UUID ownerId = entity instanceof OwnableEntity ownable ? ownable.getOwnerUUID() : null;
        String owner = null;
        if (ownerId != null) {
            ServerPlayer online = entity.getServer() == null ? null
                    : entity.getServer().getPlayerList().getPlayer(ownerId);
            owner = online != null ? online.getGameProfile().getName() : ownerId.toString();
        }
        boolean isOwner = ownerId != null && ownerId.equals(player.getUUID());
        boolean tameable = entity instanceof net.minecraft.world.entity.TamableAnimal;
        boolean tamed = entity instanceof net.minecraft.world.entity.TamableAnimal tamable && tamable.isTame();
        return new EntityProfile(entity.getUUID(), typeId, entity.getName().getString(),
                profession, level, health, owner, isOwner, tameable, tamed);
    }
}
