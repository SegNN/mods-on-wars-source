package com.irondrone.entity;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public final class ForeignVehicles {
    private static final String SUPERB_WARFARE = "com.atsuishio.superbwarfare.entity.vehicle.base.VehicleEntity";
    private static final Map<EntityType<?>, Boolean> KNOWN = new ConcurrentHashMap<>();
    public static final float HARM_SCALE = 20.0F;
    private static final ResourceKey<DamageType> THEIR_BLAST = ResourceKey.create(
        Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("superbwarfare", "custom_explosion")
    );

    private ForeignVehicles() {
    }

    public static DamageSource blast(Level level, Entity direct, @Nullable Entity by) {
        return level.registryAccess()
            .registryOrThrow(Registries.DAMAGE_TYPE)
            .getHolder(THEIR_BLAST)
            .map(type -> new DamageSource(type, direct, by))
            .orElseGet(() -> level.damageSources().explosion(direct, by));
    }

    public static boolean is(Entity e) {
        return KNOWN.computeIfAbsent(e.getType(), type -> {
            for (Class<?> c = e.getClass(); c != null && c != Entity.class; c = c.getSuperclass()) {
                if ("com.atsuishio.superbwarfare.entity.vehicle.base.VehicleEntity".equals(c.getName())) {
                    return true;
                }
            }

            return false;
        });
    }
}
