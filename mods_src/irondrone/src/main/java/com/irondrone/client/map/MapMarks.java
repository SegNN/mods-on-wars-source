package com.irondrone.client.map;

import com.irondrone.client.Ui;
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphics;

public final class MapMarks {
    static final String[] LAUNCH = new String[]{
        ".#############.",
        "#DDDDDDDDDDDDD#",
        "#DDDDDDDDDDDDD#",
        "#DDDDDD#DDDDDD#",
        "#DDDDD###DDDDD#",
        "#DDDD#####DDDD#",
        "#DDD#######DDD#",
        "#DDDDD###DDDDD#",
        "#DDDDD###DDDDD#",
        "#DDDDD###DDDDD#",
        "#DD#DDDDDDD#DD#",
        "#DD#########DD#",
        "#DDDDDDDDDDDDD#",
        "#DDDDDDDDDDDDD#",
        ".#############."
    };
    static final String[] WAYPOINT = diamond(7);
    private static final int CLOTH_W = 10;
    private static final int CLOTH_H = 7;
    private static final int POLE_H = 16;
    private static final int FLAG_X = 2;
    private static final int FLAG_Y = 16;
    private static final int[] RIPPLE = new int[]{-9, 1, 4, 7};
    private static final long RIPPLE_MS = 190L;
    public static final long GROW_MS = 240L;
    private static final String[][] FLAG = new String[RIPPLE.length][];
    private static final String[][] FLAG_GROW = new String[17][];
    private static final String[] FLAG_HOLLOW = flag(-9, true);
    public static final int TARGET_TAB_X = 14;
    public static final int TARGET_TAB_Y = -13;
    public static final int HALF = 7;
    private static final int HALO = -1711276032;
    private static final int GROUND = -436207616;
    private static final Map<String[], boolean[][]> HALOS;
    private static final double[][] DART;
    private static final int DART_HEADINGS = 16;
    private static final int DART_SIZE = 15;
    private static final String[][] DART_SOLID;
    private static final String[][] DART_HOLLOW;
    public static final float HIT_LIFE = 8.0F;
    private static final int STAR_MAX = 10;
    private static final int RING_MAX = 19;
    private static final String[] HIT_FLASH;
    private static final String[] HIT_STAY;
    private static final String[][] HIT_STAR;
    private static final String[][] HIT_STAR_THIN;
    private static final String[][] HIT_RING;

    private MapMarks() {
    }

    public static void hit(GuiGraphics g, int cx, int cy, float age) {
        if (!(age < 0.0F) && !(age >= 8.0F)) {
            if (age < 1.2F) {
                float k = age / 1.2F;
                faded(g, cx, cy, HIT_RING[Math.round(4.0F + 15.0F * ease(k))], 16185078, 0.85F * (1.0F - k));
            }

            if (age < 0.07F) {
                faded(g, cx, cy, HIT_FLASH, 16777215, 1.0F);
            } else if (age < 0.7F) {
                boolean opening = age < 0.35F;
                float k = opening ? ease((age - 0.07F) / 0.28F) : 1.0F - ease((age - 0.35F) / 0.35F) * 0.6F;
                int l = Math.max(3, Math.min(10, Math.round(3.0F + 7.0F * k)));
                faded(g, cx, cy, (opening ? HIT_STAR : HIT_STAR_THIN)[l], 16777215, 1.0F);
            } else {
                faded(g, cx, cy, HIT_STAY, 16777215, 1.0F - (age - 0.7F) / 7.3F);
            }
        }
    }

    private static void faded(GuiGraphics g, int cx, int cy, String[] rows, int rgb, float alpha) {
        int a = Math.round(Math.max(0.0F, Math.min(1.0F, alpha)) * 255.0F);
        if (a != 0) {
            spriteAt(g, cx - rows[0].length() / 2, cy - rows.length / 2, rows, a << 24 | rgb, -436207616, Math.round(154 * a / 255.0F) << 24);
        }
    }

    private static String[] disc(double r) {
        int n = (int)Math.ceil(r);
        String[] rows = new String[2 * n + 1];

        for (int y = -n; y <= n; y++) {
            StringBuilder b = new StringBuilder();

            for (int x = -n; x <= n; x++) {
                b.append((char)(x * x + y * y <= (r + 0.4) * (r + 0.4) ? '#' : '.'));
            }

            rows[y + n] = b.toString();
        }

        return rows;
    }

    private static String[] ring(int r) {
        String[] rows = new String[2 * r + 3];

        for (int y = -r - 1; y <= r + 1; y++) {
            StringBuilder b = new StringBuilder();

            for (int x = -r - 1; x <= r + 1; x++) {
                b.append((char)(Math.abs(Math.hypot(x, y) - r) < 0.5 ? '#' : '.'));
            }

            rows[y + r + 1] = b.toString();
        }

        return rows;
    }

    private static String[] star(int len, double core) {
        int n = 10;
        int size = 2 * n + 1;
        char[][] grid = new char[size][size];

        for (char[] row : grid) {
            Arrays.fill(row, '.');
        }

        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4.0;
            double l = i % 2 == 1 ? len * 0.62 : len;
            int ex = (int)Math.round(Math.sin(a) * l);
            int ey = (int)(-Math.round(Math.cos(a) * l));
            int steps = Math.max(1, Math.max(Math.abs(ex), Math.abs(ey)));

            for (int s = 0; s <= steps; s++) {
                grid[n + (int)Math.round((double)(ey * s) / steps)][n + (int)Math.round((double)(ex * s) / steps)] = '#';
            }
        }

        int c = (int)Math.ceil(core);

        for (int y = -c; y <= c; y++) {
            for (int x = -c; x <= c; x++) {
                if (x * x + y * y <= (core + 0.4) * (core + 0.4)) {
                    grid[n + y][n + x] = '#';
                }
            }
        }

        String[] rows = new String[size];

        for (int r = 0; r < size; r++) {
            rows[r] = new String(grid[r]);
        }

        return rows;
    }

    public static void player(GuiGraphics g, int cx, int cy, float yaw, boolean own, int color) {
        int k = Math.floorMod(Math.round((yaw + 180.0F) / 360.0F * 16.0F), 16);
        sprite(g, cx, cy, (own ? DART_SOLID : DART_HOLLOW)[k], color, -436207616);
    }

    private static String[] dart(int heading) {
        double a = heading * Math.PI * 2.0 / 16.0;
        double cos = Math.cos(a);
        double sin = Math.sin(a);
        double[][] pts = new double[DART.length][];

        for (int i = 0; i < DART.length; i++) {
            double x = DART[i][0];
            double y = DART[i][1];
            pts[i] = new double[]{(x * cos - y * sin) * 0.86, (x * sin + y * cos) * 0.86};
        }

        int half = 7;
        String[] rows = new String[15];

        for (int r = 0; r < 15; r++) {
            StringBuilder b = new StringBuilder();

            for (int c = 0; c < 15; c++) {
                b.append((char)(inside(c - half, r - half, pts) ? '#' : '.'));
            }

            rows[r] = b.toString();
        }

        return rows;
    }

    private static boolean inside(double x, double y, double[][] pts) {
        boolean in = false;
        int i = 0;

        for (int j = pts.length - 1; i < pts.length; j = i++) {
            double xi = pts[i][0];
            double yi = pts[i][1];
            double xj = pts[j][0];
            double yj = pts[j][1];
            if (yi > y != yj > y && x < (xj - xi) * (y - yi) / (yj - yi) + xi) {
                in = !in;
            }
        }

        return in;
    }

    private static String[] hollow(String[] solid) {
        int h = solid.length;
        int w = solid[0].length();
        String[] out = new String[h];

        for (int r = 0; r < h; r++) {
            StringBuilder b = new StringBuilder();

            for (int c = 0; c < w; c++) {
                boolean on = solid[r].charAt(c) != '.';
                boolean edge = !filled(solid, r - 1, c) || !filled(solid, r + 1, c) || !filled(solid, r, c - 1) || !filled(solid, r, c + 1);
                b.append((char)(!on ? '.' : (edge ? '#' : 'D')));
            }

            out[r] = b.toString();
        }

        return out;
    }

    private static boolean filled(String[] rows, int r, int c) {
        return r >= 0 && r < rows.length && c >= 0 && c < rows[0].length() && rows[r].charAt(c) != '.';
    }

    private static String[] flag(int dip, boolean hollow) {
        int w = 13;
        int h = 17;
        char[][] g = new char[h][w];
        boolean[][] cloth = new boolean[h][w];

        for (char[] row : g) {
            Arrays.fill(row, '.');
        }

        for (int r = 0; r < 16; r++) {
            g[r][2] = '#';
        }

        for (int c = 0; c < 5; c++) {
            g[h - 1][c] = '#';
        }

        double mid = 3.0;

        for (int c = 0; c < 10; c++) {
            int d = c >= dip && c < dip + 3 ? 1 : 0;

            for (int r = d; r < 7 + d; r++) {
                double m = r - d;
                if ((c != 9 || !(Math.abs(m - mid) <= 1.0)) && (c != 8 || !(Math.abs(m - mid) < 0.6))) {
                    cloth[r][3 + c] = true;
                }
            }
        }

        for (int rx = 0; rx < h; rx++) {
            for (int c = 3; c < w; c++) {
                if (cloth[rx][c]) {
                    boolean inner = hollow && in(cloth, rx - 1, c) && in(cloth, rx + 1, c) && in(cloth, rx, c - 1) && in(cloth, rx, c + 1);
                    g[rx][c] = (char)(inner ? 68 : 35);
                }
            }
        }

        String[] rows = new String[h];

        for (int rx = 0; rx < h; rx++) {
            rows[rx] = new String(g[rx]);
        }

        return rows;
    }

    private static boolean in(boolean[][] cloth, int r, int c) {
        return r >= 0 && r < cloth.length && c >= 0 && c < cloth[0].length && (cloth[r][c] || c == 2);
    }

    private static String[] diamond(int r) {
        String[] rows = new String[2 * r + 1];

        for (int y = 0; y <= 2 * r; y++) {
            StringBuilder b = new StringBuilder();

            for (int x = 0; x <= 2 * r; x++) {
                int d = Math.abs(x - r) + Math.abs(y - r);
                b.append((char)(d == r ? '#' : (d < r ? 'D' : '.')));
            }

            rows[y] = b.toString();
        }

        return rows;
    }

    public static void launch(GuiGraphics g, int cx, int cy) {
        sprite(g, cx, cy, LAUNCH, -4342339, -436207616);
    }

    public static void waypoint(GuiGraphics g, int cx, int cy, int number, boolean hover) {
        sprite(g, cx, cy, WAYPOINT, hover ? -1 : -1, -436207616);
        String n = Integer.toString(number);
        Ui.digits(g, n, cx - Ui.digitsWidth(n) / 2, cy - 2, -1);
    }

    public static void target(GuiGraphics g, int cx, int cy, long age) {
        String[] rows = age >= 0L && age < 240L
            ? FLAG_GROW[Math.min(16, Math.round(16.0F * (1.0F - ease((float)age / 240.0F))))]
            : FLAG[(int)(System.currentTimeMillis() / 190L % FLAG.length)];
        spriteAt(g, cx - 2, cy - 16, rows, -1, -436207616);
    }

    public static void target(GuiGraphics g, int cx, int cy, int color) {
        spriteAt(g, cx - 2, cy - 16, FLAG_HOLLOW, color, -436207616);
    }

    public static boolean onTarget(double mx, double my, int cx, int cy) {
        return mx >= cx - 2 - 1 && mx <= cx - 2 + 3 + 10 + 1 && my >= cy - 16 - 1 && my <= cy + 2;
    }

    private static float ease(float p) {
        float q = 1.0F - p;
        return 1.0F - q * q * q;
    }

    static void sprite(GuiGraphics g, int cx, int cy, String[] rows, int color, int ground) {
        spriteAt(g, cx - rows[0].length() / 2, cy - rows.length / 2, rows, color, ground);
    }

    static void spriteAt(GuiGraphics g, int x0, int y0, String[] rows, int color, int ground) {
        spriteAt(g, x0, y0, rows, color, ground, -1711276032);
    }

    private static void spriteAt(GuiGraphics g, int x0, int y0, String[] rows, int color, int ground, int haloColor) {
        int h = rows.length;
        int w = rows[0].length();
        boolean[][] halo = HALOS.computeIfAbsent(rows, MapMarks::halo);

        for (int r = 0; r < h + 2; r++) {
            run(g, halo[r], x0 - 1, y0 - 1 + r, haloColor);
        }

        for (int r = 0; r < h; r++) {
            String row = rows[r];
            int c = 0;

            while (c < w) {
                char ch = row.charAt(c);
                int end = c + 1;

                while (end < w && row.charAt(end) == ch) {
                    end++;
                }

                if (ch != '.') {
                    g.fill(x0 + c, y0 + r, x0 + end, y0 + r + 1, ch == '#' ? color : ground);
                }

                c = end;
            }
        }
    }

    private static void run(GuiGraphics g, boolean[] on, int x0, int y, int color) {
        int c = 0;

        while (c < on.length) {
            if (!on[c]) {
                c++;
            } else {
                int end = c + 1;

                while (end < on.length && on[end]) {
                    end++;
                }

                g.fill(x0 + c, y, x0 + end, y + 1, color);
                c = end;
            }
        }
    }

    private static boolean[][] halo(String[] rows) {
        int h = rows.length;
        int w = rows[0].length();
        boolean[][] out = new boolean[h + 2][w + 2];

        for (int r = -1; r <= h; r++) {
            for (int c = -1; c <= w; c++) {
                if (r < 0 || r >= h || c < 0 || c >= w || rows[r].charAt(c) == '.') {
                    boolean near = false;

                    for (int dr = -1; dr <= 1 && !near; dr++) {
                        for (int dc = -1; dc <= 1 && !near; dc++) {
                            int rr = r + dr;
                            int cc = c + dc;
                            near = rr >= 0 && rr < h && cc >= 0 && cc < w && rows[rr].charAt(cc) == '#';
                        }
                    }

                    out[r + 1][c + 1] = near;
                }
            }
        }

        return out;
    }

    static {
        for (int i = 0; i < RIPPLE.length; i++) {
            FLAG[i] = flag(RIPPLE[i], false);
        }

        for (int cut = 0; cut < FLAG_GROW.length; cut++) {
            String[] rows = (String[])FLAG[0].clone();

            for (int r = 0; r < cut; r++) {
                rows[r] = ".".repeat(rows[r].length());
            }

            FLAG_GROW[cut] = rows;
        }

        HALOS = new IdentityHashMap<>();
        DART = new double[][]{{0.0, -8.5}, {6.5, 7.0}, {0.0, 3.2}, {-6.5, 7.0}};
        DART_SOLID = new String[16][];
        DART_HOLLOW = new String[16][];

        for (int k = 0; k < 16; k++) {
            DART_SOLID[k] = dart(k);
            DART_HOLLOW[k] = hollow(DART_SOLID[k]);
        }

        HIT_FLASH = disc(3.0);
        HIT_STAY = new String[]{"#.#.#", ".###.", "#####", ".###.", "#.#.#"};
        HIT_STAR = new String[11][];
        HIT_STAR_THIN = new String[11][];
        HIT_RING = new String[20][];

        for (int l = 3; l <= 10; l++) {
            HIT_STAR[l] = star(l, 2.2);
            HIT_STAR_THIN[l] = star(l, 1.4);
        }

        for (int r = 4; r <= 19; r++) {
            HIT_RING[r] = ring(r);
        }
    }
}
