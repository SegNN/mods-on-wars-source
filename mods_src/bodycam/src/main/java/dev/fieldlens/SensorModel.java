package dev.fieldlens;

public final class SensorModel {
    private SensorModel.Reading reading = new SensorModel.Reading(0.3, 0.0);
    private boolean sampled;
    private double sunlight;
    public double exposure = 1.0;
    public double whiteBalance;
    public double darkness;

    public void sunlight(double value) {
        this.sunlight = Double.isFinite(value) ? Compat.clamp(value, 0.0, 1.0) : 0.0;
    }

    public double outputExposure(boolean external) {
        double gain = Compat.clamp(this.exposure, 0.55, 1.9);
        return external ? 1.0 + (gain - 1.0) * 0.14 : gain;
    }

    public void reset() {
        this.sampled = false;
        this.sunlight = 0.0;
        this.reading = new SensorModel.Reading(0.3, 0.0);
        this.exposure = 1.0;
        this.whiteBalance = this.darkness = 0.0;
    }

    public void accept(SensorModel.Reading value) {
        if (Double.isFinite(value.light) && Double.isFinite(value.warmth)) {
            this.reading = new SensorModel.Reading(Compat.clamp(value.light, 0.0, 1.0), Compat.clamp(value.warmth, -0.12, 0.12));
            this.sampled = true;
        }
    }

    public double meteredLight() {
        return this.reading.light;
    }

    public void update(double dt) {
        if (this.sampled && Double.isFinite(dt) && !(dt <= 0.0)) {
            double gain = Compat.clamp(Math.pow(0.3 / Math.max(0.015, this.reading.light), 0.34), 0.68, 1.65);
            gain *= 1.0 - 0.16 * this.sunlight;
            this.exposure = this.exposure + (gain - this.exposure) * (1.0 - Math.exp(-dt * (gain < this.exposure ? 2.8 : 0.8)));
            this.whiteBalance = this.whiteBalance + (this.reading.warmth - this.whiteBalance) * (1.0 - Math.exp(-dt * 0.55));
            double dark = 1.0 - Compat.clamp((this.reading.light - 0.025) / 0.25, 0.0, 1.0);
            this.darkness = this.darkness + (dark - this.darkness) * (1.0 - Math.exp(-dt * 1.4));
        }
    }

    public static SensorModel.Reading measure(int[] argb, int width, int height) {
        if (width >= 1 && height >= 1 && argb.length == width * height) {
            double light = 0.0;
            double weight = 0.0;
            double warmth = 0.0;
            double neutralWeight = 0.0;

            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    int rgb = argb[y * width + x];
                    double r = (rgb >>> 16 & 0xFF) / 255.0;
                    double g = (rgb >>> 8 & 0xFF) / 255.0;
                    double b = (rgb & 0xFF) / 255.0;
                    double l = 0.2126 * r + 0.7152 * g + 0.0722 * b;
                    double px = (x + 0.5) / width - 0.5;
                    double py = (y + 0.5) / height - 0.5;
                    double w = 1.2 - Math.min(1.0, 2.0 * (px * px + py * py));
                    light += Math.log(0.02 + l) * w;
                    weight += w;
                    double max = Math.max(r, Math.max(g, b));
                    double min = Math.min(r, Math.min(g, b));
                    if (l > 0.08 && l < 0.88 && max - min < 0.18) {
                        warmth += (r - b) / Math.max(0.15, r + b) * w;
                        neutralWeight += w;
                    }
                }
            }

            return new SensorModel.Reading(
                Math.max(0.0, Math.exp(light / weight) - 0.02), neutralWeight > weight * 0.12 ? Compat.clamp(warmth / neutralWeight * 0.35, -0.12, 0.12) : 0.0
            );
        } else {
            throw new IllegalArgumentException("Invalid meter image");
        }
    }

    public record Reading(double light, double warmth) {
    }
}
