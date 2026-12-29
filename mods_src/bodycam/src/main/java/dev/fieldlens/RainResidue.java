package dev.fieldlens;

import java.nio.ByteBuffer;
import java.util.Arrays;

public final class RainResidue {
    public static final int W = 192;
    public static final int H = 96;
    public static final int N = 18432;
    public static final int VECTORS = 768;
    public static final int BYTES = 12304;
    private final float[] water = new float[18432];
    private final int[] active = new int[18432];
    private final int[] slot = new int[18432];
    private int count;

    public RainResidue() {
        Arrays.fill(this.slot, -1);
    }

    public int cells() {
        return this.count;
    }

    public double wetness(double x, double y) {
        if (Double.isFinite(x + y) && !(x < 0.0) && !(x > 1.0) && !(y < 0.0) && !(y > 1.0)) {
            double px = Math.max(0.0, Math.min(191.0, x * 192.0 - 0.5));
            double py = Math.max(0.0, Math.min(95.0, y * 96.0 - 0.5));
            int ix = (int)px;
            int iy = (int)py;
            int jx = Math.min(191, ix + 1);
            int jy = Math.min(95, iy + 1);
            double u = px - ix;
            double v = py - iy;
            u = u * u * (3.0 - 2.0 * u);
            v = v * v * (3.0 - 2.0 * v);
            return (this.water[iy * 192 + ix] * (1.0 - u) + this.water[iy * 192 + jx] * u) * (1.0 - v)
                + (this.water[jy * 192 + ix] * (1.0 - u) + this.water[jy * 192 + jx] * u) * v;
        } else {
            return 0.0;
        }
    }

    public void clear() {
        for (int i = 0; i < this.count; i++) {
            this.water[this.active[i]] = 0.0F;
            this.slot[this.active[i]] = -1;
        }

        this.count = 0;
    }

    public void update(double dt, double drying) {
        float decay = (float)Math.exp(-dt * (0.75 + Math.max(0.4, drying) * 0.8));

        for (int i = this.count - 1; i >= 0; i--) {
            int c = this.active[i];
            this.water[c] = this.water[c] * decay;
            if (this.water[c] < 0.012) {
                this.water[c] = 0.0F;
                this.slot[c] = -1;
                this.active[i] = this.active[--this.count];
                if (i < this.count) {
                    this.slot[this.active[i]] = i;
                }
            }
        }
    }

    public void stroke(double x0, double y0, double x1, double y1, double radius, double aspect, double seed, double volume) {
        if (!(volume <= 0.0) && Double.isFinite(x0 + y0 + x1 + y1 + radius + aspect) && !(aspect <= 0.0)) {
            double dx = (x1 - x0) * aspect;
            double dy = y1 - y0;
            double length = Math.hypot(dx, dy);
            if (!(length < 1.0E-7)) {
                int steps = Math.min(96, Math.max(1, (int)Math.ceil(Math.hypot((x1 - x0) * 192.0, (y1 - y0) * 96.0) * 1.2)));
                double width = radius * (0.25 + 0.06 * Math.sin(seed + y1 * 137.0));
                double intensity = Math.min(0.9, 0.2 + radius * 28.0);

                for (int i = 0; i <= steps; i++) {
                    double t = (double)i / steps;
                    double x = x0 + (x1 - x0) * t;
                    double y = y0 + (y1 - y0) * t;
                    double wobble = Math.sin(y * 283.0 + seed) * width * 0.23;
                    x += dy / length * wobble / aspect;
                    y -= dx / length * wobble;
                    double rx = Math.max(0.58, width * 192.0 / aspect);
                    double ry = Math.max(0.58, width * 96.0);
                    double cx = x * 192.0 - 0.5;
                    double cy = y * 96.0 - 0.5;

                    for (int py = Math.max(0, (int)(cy - ry * 2.0)); py <= Math.min(95, (int)Math.ceil(cy + ry * 2.0)); py++) {
                        for (int px = Math.max(0, (int)(cx - rx * 2.0)); px <= Math.min(191, (int)Math.ceil(cx + rx * 2.0)); px++) {
                            double u = (px - cx) / rx;
                            double v = (py - cy) / ry;
                            double q = u * u + v * v;
                            if (!(q > 4.0)) {
                                int c = py * 192 + px;
                                float a = (float)(intensity * Math.exp(-q * 1.9));
                                if (!(a < 0.012)) {
                                    if (this.slot[c] < 0) {
                                        this.slot[c] = this.count;
                                        this.active[this.count++] = c;
                                    }

                                    this.water[c] = Math.min(1.0F, Math.max(this.water[c], a) + a * 0.025F);
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    public void write(ByteBuffer data, double fog) {
        data.putFloat((float)fog).putFloat(this.count).putFloat(192.0F).putFloat(96.0F);

        for (int i = 0; i < 18432; i += 6) {
            int packed = 0;

            for (int j = 0; j < 6; j++) {
                packed |= Math.min(15, Math.round(this.water[i + j] * 15.0F)) << j * 4;
            }

            data.putFloat(packed);
        }
    }
}
