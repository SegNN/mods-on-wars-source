package dev.fieldlens;

import java.util.Random;

public final class InterferenceModel {
    private final Random random;
    private double wait;
    private double elapsed;
    private double duration;
    private double seed;
    private double amplitude;
    private int type;
    private int previousType;

    public InterferenceModel(long seed) {
        this.random = new Random(seed);
        this.reset();
    }

    public void reset() {
        this.wait = 12.0 + this.random.nextDouble() * 20.0;
        this.elapsed = this.duration = 0.0;
        this.type = 0;
    }

    public InterferenceModel.Event update(double dt, double intensity) {
        if (intensity <= 0.0) {
            this.type = 0;
            this.duration = 0.0;
            return new InterferenceModel.Event(0, 0.0, 0.0);
        } else {
            dt = Compat.clamp(dt, 0.0, 0.1);
            if (this.type == 0) {
                this.wait -= dt;
                if (this.wait <= 0.0) {
                    do {
                        this.type = 1 + this.random.nextInt(12);
                    } while (this.type == this.previousType);

                    this.previousType = this.type;
                    this.duration = this.type >= 7 ? 0.35 + this.random.nextDouble() * 0.5 : 0.12 + this.random.nextDouble() * 0.3;
                    this.elapsed = 0.0;
                    this.seed = this.random.nextDouble() * 100.0;
                    this.amplitude = this.random.nextDouble() < 0.28 ? 0.95 + this.random.nextDouble() * 0.4 : 0.42 + this.random.nextDouble() * 0.35;
                    if (this.type == 4 || this.type == 5 || this.type == 6) {
                        this.amplitude *= 0.65;
                    }
                }
            } else {
                this.elapsed += dt;
                if (this.elapsed >= this.duration) {
                    this.type = 0;
                    this.wait = (16.0 + this.random.nextDouble() * 30.0) / Math.max(0.5, intensity);
                }
            }

            return new InterferenceModel.Event(
                this.type, this.type == 0 ? 0.0 : Math.sin(Math.PI * this.elapsed / this.duration) * Math.min(intensity, 1.5) * this.amplitude, this.seed
            );
        }
    }

    public record Event(int type, double strength, double seed) {
    }
}
