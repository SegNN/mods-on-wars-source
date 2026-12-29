package dev.fieldlens.weapon;

final class DecalUnion {
    private static final int SIZE = 33;
    private static final float CLEAR = 1.8F;
    private static final double CORE = 0.66;
    private final double extent;
    private final double step;
    private final float[] profile = new float[1089];

    DecalUnion(double extent, DecalUnion.Profile initial) {
        this.extent = extent;
        this.step = 2.0 * extent / 32.0;

        for (int y = 0; y < 33; y++) {
            for (int x = 0; x < 33; x++) {
                this.profile[y * 33 + x] = (float)Math.min(1.8F, initial.at(x * this.step - extent, y * this.step - extent));
            }
        }
    }

    static boolean touches(DecalUnion.Profile current, DecalUnion.Profile incoming, double x, double y, double radius) {
        for (int dy = -2; dy <= 2; dy++) {
            for (int dx = -2; dx <= 2; dx++) {
                double sx = x + dx * radius * 0.3;
                double sy = y + dy * radius * 0.3;
                if (current.at(sx, sy) < 0.66 && incoming.at(sx, sy) < 0.66) {
                    return true;
                }
            }
        }

        return false;
    }

    boolean add(double x, double y, double radius, DecalUnion.Profile incoming) {
        double reach = radius * 2.6;
        int left = Math.max(0, (int)Math.ceil((x - reach + this.extent) / this.step));
        int right = Math.min(32, (int)Math.floor((x + reach + this.extent) / this.step));
        int top = Math.max(0, (int)Math.ceil((y - reach + this.extent) / this.step));
        int bottom = Math.min(32, (int)Math.floor((y + reach + this.extent) / this.step));
        boolean changed = false;

        for (int row = top; row <= bottom; row++) {
            for (int col = left; col <= right; col++) {
                int index = row * 33 + col;
                if (!(this.profile[index] <= 0.18F)) {
                    float value = (float)incoming.at(col * this.step - this.extent, row * this.step - this.extent);
                    if (value < this.profile[index] - 0.005F) {
                        this.profile[index] = value;
                        changed = true;
                    }
                }
            }
        }

        return changed;
    }

    double sample(double x, double y) {
        double edge = Math.max(Math.abs(x), Math.abs(y));
        if (edge >= this.extent) {
            return 1.8F;
        } else {
            double cx = (x + this.extent) / this.step;
            double cy = (y + this.extent) / this.step;
            int col = Math.min(31, (int)cx);
            int row = Math.min(31, (int)cy);
            int index = row * 33 + col;
            double dx = cx - col;
            double dy = cy - row;
            double top = this.profile[index] + dx * (this.profile[index + 1] - this.profile[index]);
            double bottom = this.profile[index + 33] + dx * (this.profile[index + 33 + 1] - this.profile[index + 33]);
            double value = top + dy * (bottom - top);
            return value + (1.8F - value) * Math.max(0.0, 1.0 - (this.extent - edge) / this.step);
        }
    }

    @FunctionalInterface
    interface Profile {
        double at(double var1, double var3);
    }
}
