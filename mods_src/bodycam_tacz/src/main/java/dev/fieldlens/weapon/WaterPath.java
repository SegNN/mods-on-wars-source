package dev.fieldlens.weapon;

public final class WaterPath {
    private WaterPath() {
    }

    public static void trace(double x, double y, double z, double dx, double dy, double dz, WaterPath.Height height, WaterPath.Interval out) {
        traverse(x, y, z, dx, dy, dz, height, null, (a, b, top, enteredTop) -> out.water(a, b, top));
    }

    public static void traceSurfaces(double x, double y, double z, double dx, double dy, double dz, WaterPath.Surface surface, WaterPath.SurfaceInterval out) {
        traverse(x, y, z, dx, dy, dz, null, surface, out);
    }

    private static void traverse(
        double x, double y, double z, double dx, double dy, double dz, WaterPath.Height height, WaterPath.Surface surface, WaterPath.SurfaceInterval out
    ) {
        if (Double.isFinite(x + y + z + dx + dy + dz) && !(dx * dx + dy * dy + dz * dz < 1.0E-16)) {
            int cx = (int)Math.floor(x);
            int cy = (int)Math.floor(y);
            int cz = (int)Math.floor(z);
            int sx = Double.compare(dx, 0.0);
            int sy = Double.compare(dy, 0.0);
            int sz = Double.compare(dz, 0.0);
            double tx = boundary(x, dx, cx);
            double ty = boundary(y, dy, cy);
            double tz = boundary(z, dz, cz);
            double t = 0.0;

            for (int cells = 0; cells < 512 && t < 1.0; cells++) {
                double end = Math.min(1.0, Math.min(tx, Math.min(ty, tz)));
                if (end > t) {
                    if (surface == null) {
                        double h = height.at(cx, cy, cz);
                        if (h > 0.0) {
                            interval(t, end, cy + Math.min(1.0, h), cy + Math.min(1.0, h), y, dy, out);
                        }
                    } else {
                        long corners = surface.at(cx, cy, cz);
                        if (corners != 0L) {
                            double localX = x - cx;
                            double localZ = z - cz;
                            double begin = cy + surfaceAt(corners, localX + dx * t, localZ + dz * t);
                            double finish = cy + surfaceAt(corners, localX + dx * end, localZ + dz * end);
                            double diagonal = dx == dz ? Double.NaN : (localZ - localX) / (dx - dz);
                            if (diagonal > t && diagonal < end) {
                                double middle = cy + surfaceAt(corners, localX + dx * diagonal, localZ + dz * diagonal);
                                interval(t, diagonal, begin, middle, y, dy, out);
                                interval(diagonal, end, middle, finish, y, dy, out);
                            } else {
                                interval(t, end, begin, finish, y, dy, out);
                            }
                        }
                    }
                }

                if (end >= 1.0) {
                    break;
                }

                if (tx <= end + 1.0E-12) {
                    cx += sx;
                    tx += 1.0 / Math.abs(dx);
                }

                if (ty <= end + 1.0E-12) {
                    cy += sy;
                    ty += 1.0 / Math.abs(dy);
                }

                if (tz <= end + 1.0E-12) {
                    cz += sz;
                    tz += 1.0 / Math.abs(dz);
                }

                t = end;
            }
        }
    }

    private static void interval(double a, double b, double topA, double topB, double y, double dy, WaterPath.SurfaceInterval out) {
        double depthA = topA - (y + dy * a);
        double depthB = topB - (y + dy * b);
        if (!(depthA <= 0.0) || !(depthB <= 0.0)) {
            boolean enteredTop = depthA < 0.0 || depthA == 0.0 && a > 1.0E-8;
            if (depthA <= 0.0) {
                double fraction = depthA / (depthA - depthB);
                a += (b - a) * fraction;
                topA += (topB - topA) * fraction;
            } else if (depthB <= 0.0) {
                b = a + (b - a) * depthA / (depthA - depthB);
            }

            if (b - a > 1.0E-10) {
                out.water(a, b, topA, enteredTop);
            }
        }
    }

    public static long corners(double nw, double ne, double sw, double se) {
        return pack(nw) | pack(ne) << 16 | pack(sw) << 32 | pack(se) << 48;
    }

    private static long pack(double h) {
        return Math.round(65535.0 * h);
    }

    private static double unpack(long corners, int shift) {
        return (corners >>> shift & 65535L) / 65535.0;
    }

    public static double surfaceAt(long corners, double x, double z) {
        double nw = unpack(corners, 0);
        double se = unpack(corners, 48);
        if (x >= z) {
            double ne = unpack(corners, 16);
            return nw + (ne - nw) * x + (se - ne) * z;
        } else {
            double sw = unpack(corners, 32);
            return nw + (sw - nw) * z + (se - sw) * x;
        }
    }

    private static double boundary(double p, double d, int cell) {
        return d > 0.0 ? (cell + 1 - p) / d : (d < 0.0 ? (cell - p) / d : Double.POSITIVE_INFINITY);
    }

    public interface Height {
        double at(int var1, int var2, int var3);
    }

    public interface Interval {
        void water(double var1, double var3, double var5);
    }

    public interface Surface {
        long at(int var1, int var2, int var3);
    }

    public interface SurfaceInterval {
        void water(double var1, double var3, double var5, boolean var7);
    }
}
