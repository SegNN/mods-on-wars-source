package com.irondrone.client;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

final class CockpitDials {
    private static final int WHITE = 16447208;
    private static final int AMBER = 14063174;
    private static final int STEEL = 8422538;
    private static final int YELLOW = 15251504;
    private static final int SKY_HIGH = 8435928;
    private static final int SKY = 6594244;
    private static final int EARTH = 9858118;
    private static final int EARTH_LOW = 8016950;
    private static final int TICK = 12896446;
    private static final int HUB = 3355706;
    private static final int[] SCREEN = new int[]{1322534, 1850930, 2910286, 5548666, 10547380};
    private static final float LOW = 0.03F;
    private static final float MID = 0.05F;
    private static final float HIGH = 0.07F;
    private static final float TOP = 0.09F;

    private CockpitDials() {
    }

    static void draw(CockpitDials.Layout layout, CockpitDials.Frame f, CockpitDials.Pen pen) {
        for (CockpitDials.Dial d : layout.dials) {
            CockpitDials.Sheet s = new CockpitDials.Sheet(d, layout.texel, pen);
            String var8 = d.kind;
            switch (var8) {
                case "adi":
                    horizon(s, f);
                    break;
                case "hsi":
                    compass(s, f);
                    break;
                case "lamp":
                    lamp(s, f);
                    break;
                case "screen":
                    screen(s, f);
                    break;
                default:
                    pointers(s, f);
            }
        }
    }

    private static void pointers(CockpitDials.Sheet s, CockpitDials.Frame f) {
        CockpitDials.Dial d = s.d;
        String var3 = d.kind;
        switch (var3) {
            case "two":
                boolean clock = d.read.equals("clock");
                float turns = clock ? f.hour : f.altitude / 100.0F;
                hand(s, turned(f, frac(clock ? turns / 12.0F : turns / 10.0F) * 360.0F), 0.62F, 14063174, 0.05F);
                hand(s, turned(f, frac(turns) * 360.0F), 1.0F, 16447208, 0.07F);
                break;
            case "pair":
                hand(s, dial(f, f.rpm[1]), 0.9F, 14063174, 0.05F);
                hand(s, dial(f, f.rpm[0]), 1.0F, 16447208, 0.07F);
                break;
            default:
                hand(s, dial(f, value(d.read, f)), 1.0F, 16447208, 0.07F);
        }

        if (d.r >= 3.0F) {
            s.rect(-0.5F, -0.5F, 0.5F, 0.5F, 0.09F, 8422538, 0.4F);
        }
    }

    private static float value(String read, CockpitDials.Frame f) {
        int last = read.isEmpty() ? 0 : read.charAt(read.length() - 1) - '1';
        if (read.startsWith("rpm")) {
            return f.rpm[last & 3];
        } else if (read.startsWith("temp")) {
            return f.temp[last & 3];
        } else if (read.startsWith("oil")) {
            return f.rpm[last & 3] <= 0.0F ? 0.0F : 0.35F + 0.25F * f.rpm[last & 3];
        } else {
            return switch (read) {
                case "speed" -> f.speed;
                case "climb" -> 0.5F + 0.5F * f.climb;
                case "g" -> f.g;
                case "hydraulics" -> f.hydraulics;
                case "sweep" -> f.sweep;
                default -> 0.0F;
            };
        }
    }

    private static float dial(CockpitDials.Frame f, float value) {
        float v = clamp(value, 0.0F, 1.0F) * settled(f);
        return -135.0F + 270.0F * (f.waking ? Math.max(v, sweeping(f)) : v);
    }

    private static float turned(CockpitDials.Frame f, float angle) {
        return f.waking ? angle * settled(f) + 360.0F * sweeping(f) : angle;
    }

    private static float settled(CockpitDials.Frame f) {
        return f.waking ? smooth((f.power - 0.55F) / 0.45F) : f.power;
    }

    private static float sweeping(CockpitDials.Frame f) {
        return f.power >= 0.8F ? 0.0F : (float)Math.sin(Math.PI * f.power / 0.8F);
    }

    private static void hand(CockpitDials.Sheet s, float degrees, float reach, int colour, float lift) {
        float r = s.d.r;
        float wide = r >= 4.0F ? 0.5F : (r >= 3.0F ? 0.45F : 0.38F);
        float to = (r - 1.15F + (r < 3.0F ? 0.35F : 0.0F)) * reach;
        double a = Math.toRadians(degrees);
        float ux = (float)Math.sin(a);
        float uy = (float)Math.cos(a);
        float back = r >= 3.0F ? -1.1F : -0.4F;
        s.quad(
            lift,
            colour,
            0.8F,
            ux * back - uy * wide,
            uy * back + ux * wide,
            ux * back + uy * wide,
            uy * back - ux * wide,
            ux * to + uy * wide * 0.7F,
            uy * to - ux * wide * 0.7F,
            ux * to - uy * wide * 0.7F,
            uy * to + ux * wide * 0.7F
        );
    }

    private static void horizon(CockpitDials.Sheet s, CockpitDials.Frame f) {
        float r = s.d.r;
        float on = smooth(f.power);
        float roll = (float)Math.toRadians(mix(28.0F, f.roll, on));
        float pitch = mix(-22.0F, f.pitch, on);
        float ux = -((float)Math.sin(roll));
        float uy = (float)Math.cos(roll);
        float off = clamp(pitch * r * 0.024F, 1.4F - r, r - 1.4F);
        float band = r * 0.42F;

        for (int row = (int)(-r); row <= r; row++) {
            int half = -1;

            while (Math.hypot(half + 1, row) <= r - 0.65) {
                half++;
            }

            if (half >= 0) {
                float[] strip = new float[]{-half - 0.5F, row - 0.5F, half + 0.5F, row - 0.5F, half + 0.5F, row + 0.5F, -half - 0.5F, row + 0.5F};
                s.fill(strip, ux, uy, off, band, 99.0F, 0.03F, 8435928, 0.45F);
                s.fill(strip, ux, uy, off, 0.3F, band, 0.03F, 6594244, 0.45F);
                s.fill(strip, ux, uy, off, -0.3F, 0.3F, 0.03F, 16447208, 0.6F);
                s.fill(strip, ux, uy, off, -band, -0.3F, 0.03F, 9858118, 0.4F);
                s.fill(strip, ux, uy, off, -99.0F, -band, 0.03F, 8016950, 0.4F);
            }
        }

        float in = r > 4.0F ? 1.5F : 1.0F;
        float out = r > 4.0F ? 3.5F : 2.6F;
        s.rect(-out, -0.4F, -in, 0.4F, 0.07F, 15251504, 0.8F);
        s.rect(in, -0.4F, out, 0.4F, 0.07F, 15251504, 0.8F);
        s.rect(-0.5F, -0.5F, 0.5F, 0.5F, 0.07F, 15251504, 0.8F);
        float tick = r - 1.6F;
        s.quad(
            0.07F,
            16447208,
            0.7F,
            ux * tick - uy * 0.55F,
            uy * tick + ux * 0.55F,
            ux * tick + uy * 0.55F,
            uy * tick - ux * 0.55F,
            ux * (tick + 0.9F),
            uy * (tick + 0.9F),
            ux * (tick + 0.9F),
            uy * (tick + 0.9F)
        );
    }

    private static void compass(CockpitDials.Sheet s, CockpitDials.Frame f) {
        float r = s.d.r;
        float rim = r - 1.2F;
        float turn = f.waking ? f.heading * settled(f) : f.heading;

        for (int k = 0; k < 8; k++) {
            double a = Math.toRadians(k * 45 - turn);
            float ux = (float)Math.sin(a);
            float uy = (float)Math.cos(a);
            float wide = k == 0 ? 0.75F : (k % 2 == 0 ? 0.5F : 0.3F);
            float deep = k == 0 ? 1.7F : 1.0F;
            int colour = k == 0 ? 15251504 : 12896446;
            float tip = k == 0 ? 0.12F : wide;
            s.quad(
                0.03F,
                colour,
                k == 0 ? 0.8F : 0.5F,
                ux * (rim - deep) - uy * wide,
                uy * (rim - deep) + ux * wide,
                ux * (rim - deep) + uy * wide,
                uy * (rim - deep) - ux * wide,
                ux * (rim + 0.4F) + uy * tip,
                uy * (rim + 0.4F) - ux * tip,
                ux * (rim + 0.4F) - uy * tip,
                uy * (rim + 0.4F) + ux * tip
            );
        }

        if (!Float.isNaN(f.course) && f.power > 0.5F) {
            double a = Math.toRadians(f.course - f.heading);
            float ux = (float)Math.sin(a);
            float uy = (float)Math.cos(a);
            float to = rim - 0.4F;
            float neck = to - 1.5F;
            s.quad(
                0.05F,
                7132798,
                0.8F,
                -ux * to - uy * 0.3F,
                -uy * to + ux * 0.3F,
                -ux * to + uy * 0.3F,
                -uy * to - ux * 0.3F,
                ux * neck + uy * 0.3F,
                uy * neck - ux * 0.3F,
                ux * neck - uy * 0.3F,
                uy * neck + ux * 0.3F
            );
            s.quad(0.05F, 7132798, 0.8F, ux * neck - uy, uy * neck + ux, ux * neck + uy, uy * neck - ux, ux * to, uy * to, ux * to, uy * to);
        }

        s.rect(-0.35F, -1.2F, 0.35F, 1.0F, 0.07F, 16447208, 0.8F);
        s.rect(-1.4F, -0.25F, 1.4F, 0.4F, 0.07F, 16447208, 0.8F);
    }

    private static void lamp(CockpitDials.Sheet s, CockpitDials.Frame f) {
        boolean trial = f.waking && f.power > 0.25F && f.power < 0.8F;
        if (trial || !(f.power < 0.5F) && f.lamps.contains(s.d.read)) {
            String var4 = s.d.tint;

            int colour = switch (var4) {
                case "r" -> 15882818;
                case "a" -> 16300104;
                case "g" -> 7659658;
                default -> 15263958;
            };
            s.rect(-s.d.w / 2.0F, -s.d.h / 2.0F, s.d.w / 2.0F, s.d.h / 2.0F, 0.03F, colour, 1.0F);
        }
    }

    private static void screen(CockpitDials.Sheet s, CockpitDials.Frame f) {
        float bright = clamp((f.power - 0.35F) / 0.35F, 0.0F, 1.0F);
        if (!(bright <= 0.0F)) {
            if (bright < 1.0F) {
                bright *= 0.75F + 0.25F * (float)Math.sin(f.time * 60.0F);
            }

            s.bright = bright;
            int w = Math.round(s.d.w);
            int h = Math.round(s.d.h);
            int mid = w / 2;
            s.cells(0, 0, w, h, 0.03F, SCREEN[0]);
            String var6 = s.d.read;
            switch (var6) {
                case "radar":
                    for (int yx = 0; yx < h; yx += 2) {
                        s.cells(mid, yx, 1, 1, 0.05F, SCREEN[1]);
                    }

                    s.cells(0, h / 3, w, 1, 0.05F, SCREEN[1]);
                    s.cells(0, 2 * h / 3, w, 1, 0.05F, SCREEN[1]);
                    boolean right = frac(f.time / 2.4F) < 0.5F;
                    int at = Math.min(w - 1, (int)(w * (right ? frac(f.time / 1.2F) : 1.0F - frac(f.time / 1.2F))));

                    for (int k = 2; k >= 0; k--) {
                        int x = right ? at - k : at + k;
                        if (x >= 0 && x < w) {
                            s.cells(x, 0, 1, h - 1, 0.07F, blend(SCREEN[1], SCREEN[3], 0.75F - 0.3F * k));
                        }
                    }

                    s.cells(at, h - 1, 1, 1, 0.07F, SCREEN[4]);

                    for (float[] b : f.blips) {
                        s.blip(
                            clamp(b[0], -1.0F, 1.0F),
                            clamp(b[1], 0.0F, 1.0F),
                            w,
                            h,
                            b[2] > 0.0F ? (frac(f.time * 3.0F) < 0.5F ? 16765024 : 14063174) : SCREEN[4]
                        );
                    }
                    break;
                case "stores":
                    int wing = h / 2 - 1;
                    s.cells(0, wing, w, 1, 0.05F, SCREEN[2]);
                    s.cells(mid, 1, 1, h - 3, 0.05F, SCREEN[3]);

                    for (int i = 0; f.stores != null && i < f.stores.length; i++) {
                        int x = mid + (i % 2 == 0 ? 1 + i / 2 : -1 - i / 2);
                        if (x >= 0 && x < w) {
                            s.cells(
                                x,
                                wing + 1,
                                1,
                                2,
                                0.05F,
                                f.stores[i] == 0 ? SCREEN[1] : (f.stores[i] == 1 ? SCREEN[3] : (frac(f.time * 1.5F) < 0.7F ? 15269864 : SCREEN[3]))
                            );
                        }
                    }

                    int full = Math.round(clamp(f.rounds, 0.0F, 1.0F) * w);
                    s.cells(0, h - 1, w, 1, 0.05F, SCREEN[1]);
                    if (full > 0) {
                        s.cells(0, h - 1, full, 1, 0.07F, SCREEN[3]);
                    }
                    break;
                case "round":
                    for (int k = 0; k < 8; k++) {
                        double a = k * Math.PI / 4.0;
                        s.cells(mid + (int)Math.round(mid * Math.sin(a)), h / 2 - (int)Math.round(mid * Math.cos(a)), 1, 1, 0.05F, SCREEN[2]);
                    }

                    s.cells(mid, h / 2, 1, 1, 0.05F, SCREEN[3]);

                    for (float[] t : f.threats) {
                        double a = Math.toRadians(t[0]);
                        double out = 1.0F + clamp(t[1], 0.0F, 1.0F) * (mid - 1);
                        if (frac(f.time * 4.0F) < 0.6F) {
                            s.cells(mid + (int)Math.round(out * Math.sin(a)), h / 2 - (int)Math.round(out * Math.cos(a)), 1, 1, 0.07F, SCREEN[4]);
                        }
                    }
                    break;
                default:
                    if (f.ground != null) {
                        for (int x = 0; x < w; x++) {
                            byte[] column = f.ground[x * f.ground.length / w];

                            for (int y = 0; y < h; y++) {
                                int echo = column[y * column.length / h];
                                if (echo > 0) {
                                    s.cells(x, h - 1 - y, 1, 1, 0.05F, echo == 1 ? SCREEN[1] : (echo == 2 ? SCREEN[2] : SCREEN[3]));
                                }
                            }
                        }

                        int groundLine = f.groundAt * w / f.ground.length;
                        s.cells(groundLine, 0, 1, h, 0.07F, blend(SCREEN[2], SCREEN[4], 0.5F));
                    }

                    if (f.mark != null) {
                        s.blip(f.mark[0], f.mark[1], w, h, frac(f.time * 1.5F) < 0.7F ? 16762960 : 14063174);
                    }

                    s.cells(mid, h - 1, 1, 1, 0.09F, 16447208);
            }
        }
    }

    private static float[] cut(float[] shape, float ux, float uy, float edge) {
        float[] out = new float[shape.length + 4];
        int n = 0;

        for (int i = 0; i < shape.length; i += 2) {
            int j = (i + 2) % shape.length;
            float a = shape[i] * ux + shape[i + 1] * uy - edge;
            float b = shape[j] * ux + shape[j + 1] * uy - edge;
            if (a >= 0.0F) {
                out[n++] = shape[i];
                out[n++] = shape[i + 1];
            }

            if (a >= 0.0F != b >= 0.0F) {
                float t = a / (a - b);
                out[n++] = shape[i] + (shape[j] - shape[i]) * t;
                out[n++] = shape[i + 1] + (shape[j + 1] - shape[i + 1]) * t;
            }
        }

        return Arrays.copyOf(out, n);
    }

    static float clamp(float v, float lo, float hi) {
        return v < lo ? lo : Math.min(v, hi);
    }

    static float smooth(float t) {
        t = clamp(t, 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }

    private static float mix(float a, float b, float t) {
        return a + (b - a) * t;
    }

    private static float frac(float v) {
        return v - (float)Math.floor(v);
    }

    private static int blend(int a, int b, float t) {
        int out = 0;

        for (int shift = 0; shift < 24; shift += 8) {
            out |= Math.round(mix(a >> shift & 0xFF, b >> shift & 0xFF, clamp(t, 0.0F, 1.0F))) << shift;
        }

        return out;
    }

    static final class Dial {
        String kind = "";
        String read = "";
        String tint = "";
        float x;
        float y;
        float z;
        float r;
        float w;
        float h;
    }

    static final class Frame {
        float power;
        boolean waking;
        float speed;
        float climb;
        float g;
        float hydraulics;
        float sweep;
        float altitude;
        float pitch;
        float roll;
        float heading;
        float hour;
        float time;
        final float[] rpm = new float[4];
        final float[] temp = new float[4];
        float course = Float.NaN;
        Set<String> lamps = Set.of();
        List<float[]> blips = List.of();
        List<float[]> threats = List.of();
        byte[] stores;
        float rounds;
        byte[][] ground;
        int groundAt;
        float[] mark;
    }

    static final class Layout {
        float texel = 0.33333334F;
        float yoke;
        float[] stick = new float[]{0.0F, 0.0F};
        CockpitDials.Dial[] dials = new CockpitDials.Dial[0];
    }

    interface Pen {
        void quad(CockpitDials.Dial var1, float[] var2, float var3, int var4, float var5);
    }

    private static final class Sheet {
        private final CockpitDials.Dial d;
        private final float texel;
        private final CockpitDials.Pen pen;
        private float bright = 1.0F;

        private Sheet(CockpitDials.Dial d, float texel, CockpitDials.Pen pen) {
            this.d = d;
            this.texel = texel;
            this.pen = pen;
        }

        void quad(float lift, int colour, float glow, float... at) {
            float[] out = new float[8];

            for (int i = 0; i < 8; i += 2) {
                out[i] = this.d.x + at[i] * this.texel;
                out[i + 1] = this.d.y + at[i + 1] * this.texel;
            }

            this.pen.quad(this.d, out, lift, colour, glow);
        }

        void rect(float x0, float y0, float x1, float y1, float lift, int colour, float glow) {
            this.quad(lift, colour, glow, x0, y0, x1, y0, x1, y1, x0, y1);
        }

        void cells(int x, int y, int w, int h, float lift, int colour) {
            float left = x - this.d.w / 2.0F;
            float top = this.d.h / 2.0F - y;
            this.rect(left, top - h, left + w, top, lift, CockpitDials.blend(793623, colour, this.bright), 1.0F);
        }

        void blip(float across, float range, int w, int h, int colour) {
            this.cells(Math.round((across + 1.0F) / 2.0F * (w - 1)), Math.round((1.0F - range) * (h - 2)), 1, 1, 0.09F, colour);
        }

        void fill(float[] shape, float ux, float uy, float off, float from, float to, float lift, int colour, float glow) {
            float[] part = CockpitDials.cut(CockpitDials.cut(shape, ux, uy, from - off), -ux, -uy, off - to);
            int n = part.length / 2;

            for (int i = 1; i + 1 < n; i += 2) {
                int last = Math.min(i + 2, n - 1);
                this.quad(
                    lift, colour, glow, part[0], part[1], part[i * 2], part[i * 2 + 1], part[i * 2 + 2], part[i * 2 + 3], part[last * 2], part[last * 2 + 1]
                );
            }
        }
    }
}
