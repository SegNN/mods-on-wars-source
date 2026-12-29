package dev.fieldlens;

import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.Random;

final class FilmGrid {
    static final int W = 32;
    static final int H = 16;
    static final int N = 512;
    static final double INITIAL = 0.0032;
    static final double CELL = 6.25E-6;
    private final double[] water = new double[512];
    private final double[] next = new double[512];
    double evaporated;
    double drained;

    void clear() {
        Arrays.fill(this.water, 0.0);
        this.evaporated = this.drained = 0.0;
    }

    void fill() {
        Arrays.fill(this.water, 6.25E-6);
    }

    void coat(Random random) {
        double sum = 0.0;

        for (int i = 0; i < 512; i++) {
            this.water[i] = 0.18 + Math.pow(random.nextDouble(), 1.6) * 2.4;
            sum += this.water[i];
        }

        for (int i = 0; i < 512; i++) {
            this.water[i] = this.water[i] * (0.0032 / sum);
        }
    }

    double wetness(double x, double y) {
        return Compat.clamp(this.water[this.cell(x, y)] / 6.25E-6, 0.0, 1.0);
    }

    double volume() {
        double sum = 0.0;

        for (double v : this.water) {
            sum += v;
        }

        return sum;
    }

    double coverage() {
        return Compat.clamp(this.volume() / 0.0032, 0.0, 1.0);
    }

    int cell(double x, double y) {
        return Compat.clamp((int)(x * 32.0), 0, 31) + Compat.clamp((int)(y * 16.0), 0, 15) * 32;
    }

    void deposit(double x, double y, double volume) {
        this.water[this.cell(x, y)] += Math.max(0.0, volume);
    }

    double take(int cell, double wanted) {
        double amount = Math.min(this.water[cell], Math.max(0.0, wanted));
        this.water[cell] = this.water[cell] - amount;
        return amount;
    }

    double available(int cell) {
        return this.water[cell];
    }

    void update(double dt, double gx, double gy, double drying, double aspect) {
        this.evaporated = this.drained = 0.0;
        Arrays.fill(this.next, 0.0);
        double ax = Math.abs(gx) * 32.0 / Math.max(0.4, aspect);
        double ay = Math.abs(gy) * 16.0;
        double evaporationFraction = 1.0 - Math.exp(-0.22 * drying * dt);

        for (int i = 0; i < 512; i++) {
            double loss = this.water[i] * evaporationFraction;
            double v = this.water[i] - loss;
            this.evaporated += loss;
            double thickness = v / 6.25E-6;
            double mobility = Compat.clamp(thickness * thickness, 0.001, 2.5);
            double moved = -Math.expm1(-(ax + ay) * mobility * dt);
            double sx = ax + ay > 0.0 ? moved * ax / (ax + ay) : 0.0;
            double sy = moved - sx;
            this.next[i] = this.next[i] + v * (1.0 - moved);
            int x = i % 32;
            int y = i / 32;
            int nx = x + (gx < 0.0 ? -1 : 1);
            int ny = y + (gy < 0.0 ? -1 : 1);
            if (nx >= 0 && nx < 32) {
                this.next[y * 32 + nx] = this.next[y * 32 + nx] + v * sx;
            } else {
                this.drained += v * sx;
            }

            if (ny >= 0 && ny < 16) {
                this.next[ny * 32 + x] = this.next[ny * 32 + x] + v * sy;
            } else {
                this.drained += v * sy;
            }
        }

        System.arraycopy(this.next, 0, this.water, 0, 512);
    }

    void write(ByteBuffer out) {
        for (double v : this.water) {
            out.putFloat((float)(v / 6.25E-6));
        }
    }
}
