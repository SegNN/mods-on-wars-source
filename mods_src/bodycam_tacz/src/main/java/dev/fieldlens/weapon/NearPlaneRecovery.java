package dev.fieldlens.weapon;

public final class NearPlaneRecovery {
    private double distance;

    public void reset() {
        this.distance = 0.0;
    }

    public float update(double closest, double compression, double dt) {
        return this.updateAgainstRest(closest, -0.12, compression, dt);
    }

    public float updateAgainstRest(double closest, double restingClosest, double compression, double dt) {
        if (!Double.isFinite(closest + restingClosest + compression + dt)) {
            return (float)this.distance;
        } else {
            double required = compression > 0.005 ? Math.max(0.0, closest - Math.max(-0.12, restingClosest)) : 0.0;
            if (dt <= 0.0) {
                return (float)(this.distance = Math.max(this.distance, required));
            } else {
                this.distance = Math.max(required, this.distance * Math.exp(-Math.min(0.05, dt) / 0.09));
                if (this.distance < 1.0E-5) {
                    this.distance = 0.0;
                }

                return (float)this.distance;
            }
        }
    }
}
