package dev.fieldlens;

import java.util.Random;

public final class BodyInterference {
    private final Random random;
    private double remaining;
    private double elapsed;
    private double duration;
    private double amplitude;
    private double seed;
    private int type;
    private int previous;

    public BodyInterference(long seed) {
        this.random = new Random(seed);
        this.reset();
    }

    public void reset() {
        this.type = this.previous = 0;
        this.elapsed = this.duration = 0.0;
        this.remaining = 3.0 + this.random.nextDouble() * 5.0;
    }

    public InterferenceModel.Event update(double dt, double intensity) {
        if (Double.isFinite(intensity) && !(intensity <= 0.0)) {
            intensity = Math.min(1.5, intensity);
            if (!Double.isFinite(dt) || dt < 0.0) {
                dt = 0.0;
            }

            if (dt > 2.0) {
                this.type = 0;
                this.remaining = 4.0;
                dt = 0.0;
            }

            while (dt > 0.0) {
                if (this.type == 0) {
                    double step = Math.min(dt, this.remaining);
                    this.remaining -= step;
                    dt -= step;
                    if (this.remaining > 1.0E-9) {
                        break;
                    }

                    double severity = this.random.nextDouble();
                    this.amplitude = severity < 0.4
                        ? 0.25 + this.random.nextDouble() * 0.35
                        : (
                            severity < 0.75
                                ? 0.75 + this.random.nextDouble() * 0.4
                                : (severity < 0.93 ? 1.35 + this.random.nextDouble() * 0.45 : 2.05 + this.random.nextDouble() * 0.35)
                        );

                    do {
                        this.type = severity >= 0.75 ? 13 + this.random.nextInt(8) : 1 + this.random.nextInt(20);
                    } while (this.type == this.previous);

                    this.previous = this.type;
                    this.seed = this.random.nextDouble() * 100.0;
                    this.duration = severity < 0.4 ? 0.22 + this.random.nextDouble() * 0.4 : 0.6 + this.random.nextDouble() * 0.7;
                    this.elapsed = 0.0;
                } else {
                    double step = Math.min(dt, this.duration - this.elapsed);
                    this.elapsed += step;
                    dt -= step;
                    if (this.elapsed >= this.duration - 1.0E-9) {
                        this.type = 0;
                        this.remaining = (6.0 + this.random.nextDouble() * 14.0) / (0.5 + intensity);
                    }
                }
            }

            if (this.type == 0) {
                return new InterferenceModel.Event(0, 0.0, this.seed);
            } else {
                double phase = this.elapsed / this.duration;
                double envelope = smooth(phase / 0.2) * smooth((1.0 - phase) / 0.3);
                return new InterferenceModel.Event(this.type, envelope * this.amplitude * intensity, this.seed);
            }
        } else {
            this.type = 0;
            this.elapsed = this.duration = 0.0;
            this.remaining = 4.0;
            return new InterferenceModel.Event(0, 0.0, 0.0);
        }
    }

    private static double smooth(double x) {
        x = Compat.clamp(x, 0.0, 1.0);
        return x * x * (3.0 - 2.0 * x);
    }
}
