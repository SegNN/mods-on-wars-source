package dev.fieldlens.weapon;

public final class FreeAimFlow {
    private FreeAimFlow() {
    }

    public static double velocity(double value, double maximum) {
        double a = Math.abs(value);
        if (a == 0.0) {
            return 0.0;
        } else {
            double r = Math.min(a, maximum) / Math.max(a, maximum);
            double r2 = r * r;
            double r4 = r2 * r2;
            double scale = Math.sqrt(Math.sqrt(Math.sqrt(1.0 + r4 * r4)));
            return Math.copySign(Math.min(a, maximum) / scale, value);
        }
    }

    public static double advance(double offset, double inputVelocity, double pressure, double extent, double base, double dt) {
        if (dt <= 0.0) {
            return offset;
        } else {
            double rate = base + followBoost(pressure, inputVelocity, extent);
            double decay = Math.exp(-rate * dt);
            double time = -Math.expm1(-rate * dt) / rate;
            double candidate = offset * decay + inputVelocity * time;
            return offset + velocity((candidate - offset) / dt, extent * 6.0) * dt;
        }
    }

    public static double followBoost(double pressure, double inputVelocity, double extent) {
        double beyond = Math.max(0.0, (Math.abs(pressure) - 0.55) / 0.45);
        double squared = beyond * beyond;
        squared /= 1.0 + squared / 16.0;
        return 2.0 * squared + Math.abs(inputVelocity) / extent * squared * squared;
    }

    public static double frameTime(double dt) {
        return Math.max(0.0, Math.min(0.05, dt));
    }
}
