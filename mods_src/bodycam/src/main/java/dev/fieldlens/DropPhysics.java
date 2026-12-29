package dev.fieldlens;

final class DropPhysics {
    private DropPhysics() {
    }

    static double mass(double radius) {
        return radius * radius * radius;
    }

    static double rainExposure(double pitch) {
        return Compat.clamp(0.325 - 0.675 * Math.sin(Math.toRadians(pitch)), 0.0, 1.0);
    }

    static double velocityAfterPickup(double speed, double volume, double added) {
        return volume + added > 0.0 ? speed * volume / (volume + added) : 0.0;
    }

    static double mergedRadius(double a, double b) {
        return Math.cbrt(mass(a) + mass(b));
    }

    static double velocity(double speed, double radius, double force, double grip, double shake, double dt) {
        double[] result = new double[2];
        velocity(speed, 0.0, radius, force, 0.0, grip, shake, dt, result);
        return result[0];
    }

    static void velocity(double vx, double vy, double radius, double fx, double fy, double grip, double shake, double dt, double[] out) {
        double size = Math.max(0.1, radius / 0.01);
        double mass = size * size * size;
        double retention = 0.85 * size * grip * (1.0 - 0.99 * Compat.clamp(shake, 0.0, 1.0));
        double force = Math.hypot(fx, fy) * mass;
        double speed = Math.hypot(vx, vy);
        if (speed < 5.0E-4 && force <= retention) {
            out[0] = out[1] = 0.0;
        } else {
            double drag = Compat.clamp(2.5 / (size * size), 1.2, 12.0);
            double decay = Math.exp(-drag * dt);
            double gain = (1.0 - decay) / drag;
            double x = vx * decay + 0.35 * fx * gain;
            double y = vy * decay + 0.35 * fy * gain;
            double norm = Math.hypot(x, y);
            double friction = 0.35 * retention * (speed > 5.0E-4 ? 0.55 : 1.0) / mass * gain;
            double next = Math.min(0.7, Math.max(0.0, norm - friction));
            double scale = norm > 0.0 ? next / norm : 0.0;
            out[0] = x * scale;
            out[1] = y * scale;
        }
    }

    static double evaporatedRadius(double radius, double drying, double dt) {
        return Math.sqrt(Math.max(0.0, radius * radius - 7.5E-6 * Compat.clamp(drying, 0.4, 3.0) * dt));
    }

    static double solarAbsorption(double visibility, double elevation, double incidence) {
        return Compat.clamp(visibility, 0.0, 1.0) * Math.sqrt(Compat.clamp(elevation, 0.0, 1.0)) * Compat.clamp(incidence, 0.0, 1.0);
    }

    static double drying(double sky, boolean exposed, double rain, double airflow) {
        double sunshine = exposed ? Compat.clamp(sky, 0.0, 1.0) : 0.0;
        return 0.7 + 0.75 * sunshine + 0.12 * Compat.clamp(airflow, 0.0, 2.0) - 0.25 * Compat.clamp(rain, 0.0, 1.0);
    }
}
