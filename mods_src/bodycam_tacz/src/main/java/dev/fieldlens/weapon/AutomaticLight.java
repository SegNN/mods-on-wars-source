package dev.fieldlens.weapon;

public final class AutomaticLight {
    private boolean dark;
    private double filtered = 15.0;
    private double amount;

    public void reset() {
        this.dark = false;
        this.filtered = 15.0;
        this.amount = 0.0;
    }

    public double amount() {
        return this.amount;
    }

    public double update(int light, boolean allowed, double dt) {
        return this.update(light, allowed, dt, FlashlightMode.AUTO);
    }

    public double update(int light, boolean allowed, double dt, FlashlightMode mode) {
        return this.update(light, allowed, dt, mode, false);
    }

    public double update(int light, boolean allowed, double dt, FlashlightMode mode, boolean night) {
        dt = Math.max(0.0, Math.min(0.1, dt));
        this.filtered = this.filtered + (Math.max(0, Math.min(15, light)) - this.filtered) * -Math.expm1(-dt / 0.18);
        if (this.filtered <= 6.0) {
            this.dark = true;
        } else if (this.filtered >= 9.0) {
            this.dark = false;
        }

        double target = !allowed || mode != FlashlightMode.ON && (mode == FlashlightMode.OFF || !this.dark) ? 0.0 : 1.0;
        this.amount = this.amount + (target - this.amount) * -Math.expm1(-dt / (target > this.amount ? 0.12 : 0.16));
        if (this.amount < 0.001) {
            this.amount = 0.0;
        }

        return this.amount;
    }
}
