package dev.mcsrts;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.event.entity.EntityEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = McsRts.MOD_ID)
public final class Stances {
    private static final String TAG_STANCE = "mcsrtsStance";
    private static final String SQUAD_MEMBER_ID = "mcs:squad_member";

    private Stances() {
    }

    public static boolean isSquadMember(Entity entity) {
        return entity instanceof Mob
                && SQUAD_MEMBER_ID.equals(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString());
    }

    public static Stance getStance(Entity entity) {
        byte ordinal = entity.getPersistentData().getByte(TAG_STANCE);
        return ordinal >= 0 && ordinal < Stance.values().length ? Stance.values()[ordinal] : Stance.STAND;
    }

    public static void setStance(Entity entity, Stance stance) {
        if (getStance(entity) != stance) {
            entity.getPersistentData().putByte(TAG_STANCE, (byte) stance.ordinal());
            entity.refreshDimensions();
        }
    }

    @SubscribeEvent
    public static void onSize(EntityEvent.Size event) {
        Entity entity = event.getEntity();
        if (isSquadMember(entity)) {
            switch (getStance(entity)) {
                case KNEEL -> {
                    event.setNewSize(EntityDimensions.scalable(0.6F, 1.25F));
                    event.setNewEyeHeight(1.1F);
                }
                case PRONE -> {
                    event.setNewSize(EntityDimensions.scalable(0.6F, 0.6F));
                    event.setNewEyeHeight(0.45F);
                }
                case STAND -> {
                }
            }
        }
    }

    public enum Stance {
        STAND,
        KNEEL,
        PRONE
    }

    public enum StanceOrder {
        AUTO,
        STAND,
        KNEEL,
        PRONE
    }

    public enum Pose {
        NONE,
        CARRY,
        DIG,
        LEAN,
        DUCK,
        SIGNAL,
        SNEAK
    }
}
