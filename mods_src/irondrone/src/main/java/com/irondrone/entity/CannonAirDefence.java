package com.irondrone.entity;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public interface CannonAirDefence extends AirDefence {
    int SEAT_GUNNER = 0;
    int SEAT_DRIVER = 1;
    float JET_SPREAD = 2.0F;

    boolean radarOn();

    int reloadSeconds();

    @Nullable
    @Override
    GuidedMunition currentTarget();

    default boolean gunsTakeJets() {
        return this.takesJets();
    }

    @Nullable
    default Su24mEntity jetForGuns(int current, double range, boolean search) {
        if (!this.gunsTakeJets()) {
            return null;
        } else {
            Vec3 eye = this.trunnion();
            if (search) {
                return Su24mEntity.nearestFor(this, eye, range, this.mode() == Strela10Entity.Mode.ALL, jetx -> true);
            } else {
                return GuidedMunition.entity(this.entity().level(), current) instanceof Su24mEntity jet
                        && jet.targetable()
                        && jet.middle().distanceTo(eye) <= range
                        && this.rules().engages(this.siteKind(), MunitionTypes.SU24M)
                    ? jet
                    : null;
            }
        }
    }

    static Vec3 aimOf(Entity target) {
        return target instanceof Su24mEntity jet ? jet.middle() : target.getBoundingBox().getCenter();
    }

    static Vec3 motionOf(Entity target) {
        return target instanceof Su24mEntity jet ? jet.motion() : target.getDeltaMovement();
    }

    Vec3 gunDirection();

    Vec3 trunnion();

    float radarSweep(float var1);

    @Nullable
    Player driver();

    boolean isWreck();

    boolean board(Player var1, int var2);

    default boolean boardAny(Player player) {
        return this.board(player, 0) || this.board(player, 1);
    }

    default boolean needsDeploying() {
        return false;
    }

    default boolean deployed() {
        return true;
    }

    default void deploy(boolean on) {
    }

    default void sighted(int target, float dYaw, float dPitch) {
    }
}
