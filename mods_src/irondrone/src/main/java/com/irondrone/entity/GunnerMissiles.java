package com.irondrone.entity;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

public interface GunnerMissiles {
    int missiles();

    int maxMissiles();

    default boolean missilesUp() {
        return true;
    }

    @Nullable
    Entity sightTarget(Iterable<? extends Entity> var1);

    void gunnerLaunch(Player var1);
}
