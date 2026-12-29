package dev.fieldlens;

final class LensThermalModel {
    private double temperature = 20.0;

    void reset() {
        this.temperature = 20.0;
    }

    double temperature() {
        return this.temperature;
    }

    double update(double sunshine, double rain, double airflow, boolean submerged, double wetness, double dt) {
        rain = Compat.clamp(rain, 0.0, 1.0);
        airflow = Compat.clamp(airflow, 0.0, 3.0);
        double target = submerged
            ? 15.0
            : 20.0 - 4.0 * rain + 14.0 * Compat.clamp(sunshine, 0.0, 1.0) / (1.0 + 0.35 * airflow) - 2.0 * Compat.clamp(wetness, 0.0, 1.0);
        double rate = submerged ? 0.35 : (1.0 + 0.45 * airflow + rain) / 45.0;
        if (Double.isFinite(dt) && dt > 0.0) {
            this.temperature = this.temperature + (target - this.temperature) * (1.0 - Math.exp(-dt * rate));
        }

        return Compat.clamp(0.85 * Math.exp(0.06 * (this.temperature - 20.0)) * (1.0 - 0.45 * rain) * (1.0 + 0.12 * airflow), 0.4, 3.0);
    }
}
