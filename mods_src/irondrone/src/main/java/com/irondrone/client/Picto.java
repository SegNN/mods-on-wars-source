package com.irondrone.client;

import com.mojang.blaze3d.platform.InputConstants.Key;
import com.mojang.blaze3d.platform.InputConstants.Type;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

final class Picto {
    static final String[] MOUSE = new String[]{".##.##.", "####..#", "####..#", "#######", "#.....#", "#.....#", "#.....#", "#.....#", ".#####."};
    static final String[] MOUSE_R = new String[]{".##.##.", "#..####", "#..####", "#######", "#.....#", "#.....#", "#.....#", "#.....#", ".#####."};
    static final String[] MOUSE_0 = new String[]{".##.##.", "#..#..#", "#..#..#", "#######", "#.....#", "#.....#", "#.....#", "#.....#", ".#####."};
    static final String[] UP = new String[]{"..#..", ".###.", "#.#.#", "..#..", "..#..", "..#..", "..#.."};
    static final String[] LOCK = new String[]{"..###..", ".#...#.", ".#...#.", "#######", "#######", "###.###", "###.###", "#######", "#######"};
    static final String[] OPEN = new String[]{"...###.", "..#...#", "..#....", "#######", "#######", "###.###", "###.###", "#######", "#######"};
    static final String[] BURST = new String[]{
        "#...#...#", ".#.....#.", "....#....", "...###...", "##.###.##", "...###...", "....#....", ".#.....#.", "#...#...#"
    };
    static final String[] MISSILE = new String[]{"##.........", ".########..", "###########", ".########..", "##........."};
    static final String[] RADAR_MISSILE = beside(MISSILE, 2, new String[]{"#..#.", ".#..#", ".#..#", ".#..#", "#..#."});
    static final String[] STALL = new String[]{"#########", "....#....", "....#....", "....#....", "..#.#.#..", "...###...", "....#...."};
    static final String[] PULL_UP = new String[]{"....#....", "...###...", "..#.#.#..", "....#....", "....#....", ".........", "#########", "#.#.#.#.#"};
    static final String[] FIRE = new String[]{"...#...", "...##..", "..###..", ".####.#", ".######", "###.###", "##...##", "##...##", ".#####."};
    static final String[] RELOAD = new String[]{"..####.#.", ".#....##.", "#....###.", "#........", "#.......#", "#.......#", ".#.....#.", "..#####.."};
    static final String[] SHELL = new String[]{".#.", "###", "###", "...", "###", "###", "###", "###"};
    private static final Map<String[], int[]> RUNS = new IdentityHashMap<>();

    private Picto() {
    }

    static int width(String[] p) {
        return p[0].length();
    }

    static int height(String[] p) {
        return p.length;
    }

    static void draw(GuiGraphics g, String[] p, int x, int y, int colour) {
        if (colour >>> 24 >= 10) {
            int[] runs = RUNS.computeIfAbsent(p, Picto::runs);
            int[] r = new int[runs.length];

            for (int i = 0; i < runs.length; i += 4) {
                r[i] = runs[i] + x;
                r[i + 1] = runs[i + 1] + y;
                r[i + 2] = runs[i + 2];
                r[i + 3] = 1;
            }

            CornerSight.pixels(g, colour, r);
        }
    }

    static void onLine(GuiGraphics g, String[] p, int x, int y, int colour) {
        draw(g, p, x, p.length >= 8 ? y - 1 : y + (7 - p.length) / 2, colour);
    }

    static int key(GuiGraphics g, Font font, KeyMapping key, int x, int y, int colour) {
        String[] mouse = mouse(key);
        if (mouse != null) {
            draw(g, mouse, x, y - 1, colour);
            return width(mouse);
        } else {
            return CornerSight.inverted(g, font, Boarding.keyName(key), x, y);
        }
    }

    static int keyWidth(Font font, KeyMapping key) {
        String[] mouse = mouse(key);
        return mouse != null ? width(mouse) : font.width(Boarding.keyName(key)) + 4;
    }

    private static String[] mouse(KeyMapping key) {
        Key k = key.getKey();
        if (k.getType() != Type.MOUSE) {
            return null;
        } else {
            return k.getValue() == 0 ? MOUSE : (k.getValue() == 1 ? MOUSE_R : null);
        }
    }

    private static String[] beside(String[] a, int gap, String[] b) {
        String[] out = new String[a.length];

        for (int i = 0; i < a.length; i++) {
            out[i] = a[i] + ".".repeat(gap) + b[i];
        }

        return out;
    }

    private static int[] runs(String[] p) {
        List<Integer> out = new ArrayList<>();

        for (int y = 0; y < p.length; y++) {
            String row = p[y];
            int x = 0;

            while (x < row.length()) {
                if (row.charAt(x) != '#') {
                    x++;
                } else {
                    int end = x;

                    while (end < row.length() && row.charAt(end) == '#') {
                        end++;
                    }

                    out.add(x);
                    out.add(y);
                    out.add(end - x);
                    out.add(1);
                    x = end;
                }
            }
        }

        return out.stream().mapToInt(Integer::intValue).toArray();
    }
}
