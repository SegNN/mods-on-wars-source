package com.irondrone.entity;

import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class FireControl {
    private static final int HOLD = 4;
    public static final float CONE = 6.0F;
    private int target = -1;
    private float dYaw;
    private float dPitch;
    private long at;

    public void sighted(long now, int target, float dYaw, float dPitch) {
        boolean on = target >= 0 && Float.isFinite(dYaw) && Float.isFinite(dPitch) && Math.abs(dYaw) <= 6.0F && Math.abs(dPitch) <= 6.0F;
        this.target = on ? target : -1;
        this.dYaw = dYaw;
        this.dPitch = dPitch;
        this.at = now;
    }

    public void release() {
        this.target = -1;
    }

    @Nullable
    public float[] laid(Level level, Vec3 gun, double speed) {
        if (this.target >= 0 && level.getGameTime() - this.at <= 4L && GuidedMunition.entity(level, this.target) instanceof GuidedMunition m && m.isFlying()) {
            Vec3 c = m.getBoundingBox().getCenter();
            Vec3 aim = Ballistics.lead(gun, c, m.getDeltaMovement(), speed);
            Vec3 to = (aim == null ? c : aim).subtract(gun);
            float bearing = (float)(Mth.atan2(-to.x, to.z) * 180.0F / (float)Math.PI);
            float elevation = (float)(Mth.atan2(to.y, Math.sqrt(to.x * to.x + to.z * to.z)) * 180.0F / (float)Math.PI);
            return new float[]{bearing + this.dYaw, elevation + this.dPitch};
        } else {
            return null;
        }
    }
}
