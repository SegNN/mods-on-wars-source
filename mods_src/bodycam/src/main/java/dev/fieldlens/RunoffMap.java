package dev.fieldlens;

import java.nio.ByteBuffer;
import java.util.Arrays;

public final class RunoffMap {
    public static final int W = 512;
    public static final int H = 256;
    public static final int SIZE = 131072;
    private final float[] coverage = new float[131072];
    private final int[] active = new int[131072];
    private final int[] slot = new int[131072];
    private int count;
    private int revision;

    public RunoffMap() {
        Arrays.fill(this.slot, -1);
    }

    public int revision() {
        return this.revision;
    }

    public boolean visible() {
        return this.count > 0;
    }

    public int activeCells() {
        return this.count;
    }

    public void clear() {
        if (this.count != 0) {
            for (int i = 0; i < this.count; i++) {
                this.coverage[this.active[i]] = 0.0F;
                this.slot[this.active[i]] = -1;
            }

            this.count = 0;
            this.revision++;
        }
    }

    public void update(double dt, double drying) {
        if (this.count != 0) {
            float decay = (float)Math.exp(-dt * (1.3 + 1.8 * Math.max(0.4, drying)));

            for (int i = this.count - 1; i >= 0; i--) {
                int cell = this.active[i];
                this.coverage[cell] = this.coverage[cell] * decay;
                if (this.coverage[cell] < 0.003) {
                    this.coverage[cell] = 0.0F;
                    this.slot[cell] = -1;
                    this.active[i] = this.active[--this.count];
                    if (i < this.count) {
                        this.slot[this.active[i]] = i;
                    }
                }
            }

            this.revision++;
        }
    }

    public void stroke(double x0, double y0, double x1, double y1, double radius, double aspect, double seed, double liquid) {
        if (!(liquid <= 0.0)) {
            double dx = (x1 - x0) * aspect;
            double dy = y1 - y0;
            double travel = Math.hypot(dx, dy);
            if (!(travel < 1.0E-7)) {
                int steps = Math.min(24, Math.max(1, (int)Math.ceil(Math.hypot((x1 - x0) * 512.0, (y1 - y0) * 256.0) * 1.5)));
                double strength = Math.min(0.85, Math.max(0.08, radius * radius / 0.0012));

                for (int i = 0; i <= steps; i++) {
                    double t = (double)i / steps;
                    double x = x0 + (x1 - x0) * t;
                    double y = y0 + (y1 - y0) * t;
                    double wobble = Math.sin(y * 193.0 + x * 137.0 + seed) * 0.23;
                    double width = radius * (0.14 + 0.045 * Math.sin(y * 487.0 + seed * 2.0));
                    x += dy / travel * width * wobble / aspect;
                    y -= dx / travel * width * wobble;
                    double rx = Math.max(0.68, width * 512.0 / aspect);
                    double ry = Math.max(0.68, width * 256.0);
                    double cx = x * 512.0 - 0.5;
                    double cy = y * 256.0 - 0.5;
                    int left = Math.max(0, (int)Math.floor(cx - rx * 2.0));
                    int right = Math.min(511, (int)Math.ceil(cx + rx * 2.0));
                    int bottom = Math.max(0, (int)Math.floor(cy - ry * 2.0));
                    int top = Math.min(255, (int)Math.ceil(cy + ry * 2.0));

                    for (int py = bottom; py <= top; py++) {
                        for (int px = left; px <= right; px++) {
                            double u = (px - cx) / rx;
                            double v = (py - cy) / ry;
                            double q = u * u + v * v;
                            if (!(q > 4.0)) {
                                int cell = py * 512 + px;
                                float value = (float)(strength * Math.exp(-q * 1.7) * (0.82 + 0.18 * Math.sin(y * 321.0 + seed)));
                                if (!(value < 0.003)) {
                                    if (this.slot[cell] < 0) {
                                        this.slot[cell] = this.count;
                                        this.active[this.count++] = cell;
                                    }

                                    this.coverage[cell] = Math.min(1.0F, Math.max(this.coverage[cell], value) + value * 0.035F);
                                }
                            }
                        }
                    }
                }

                this.revision++;
            }
        }
    }

    public void write(ByteBuffer data) {
        for (int i = 0; i < 131072; i++) {
            data.put(i, (byte)0);
        }

        for (int i = 0; i < this.count; i++) {
            int cell = this.active[i];
            data.put(cell, (byte)Math.round(this.coverage[cell] * 255.0F));
        }

        data.position(131072);
    }
}
