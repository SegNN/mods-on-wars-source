package dev.fieldlens.weapon;

public final class AimBodyMotion {
    private double yaw;
    private double pitch;

    public void reset(double yaw, double pitch) {
        this.yaw = yaw;
        this.pitch = pitch;
    }

    public double yaw() {
        return this.yaw;
    }

    public double pitch() {
        return this.pitch;
    }

    public void update(double targetYaw, double targetPitch, double dt) {
        dt = FreeAimFlow.frameTime(dt);
        if (!(dt <= 0.0)) {
            double weight = -Math.expm1(-dt / 0.045);
            this.yaw = this.yaw + FreeAimFlow.velocity((targetYaw - this.yaw) * weight / dt, 45.0) * dt;
            this.pitch = this.pitch + FreeAimFlow.velocity((targetPitch - this.pitch) * weight / dt, 45.0) * dt;
        }
    }
}
