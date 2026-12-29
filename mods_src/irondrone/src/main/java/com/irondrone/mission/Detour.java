package com.irondrone.mission;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedList;
import java.util.List;
import org.jetbrains.annotations.Nullable;

public final class Detour {
    private static final double CLEAR = 1.06;
    private static final double TURNS = 1.12;
    private static final int SIDES = 12;

    private Detour() {
    }

    @Nullable
    public static List<Detour.Point> route(Detour.Point from, List<Detour.Point> via, Detour.Point to, List<Detour.Zone> zones) {
        List<Detour.Point> points = new ArrayList<>();
        points.add(from);
        points.addAll(via);
        points.add(to);
        List<Detour.Point> out = new ArrayList<>();

        for (int i = 0; i + 1 < points.size(); i++) {
            List<Detour.Point> turns = leg(points.get(i), points.get(i + 1), zones);
            if (turns == null) {
                return null;
            }

            out.addAll(turns);
            if (i + 2 < points.size()) {
                out.add(points.get(i + 1));
            }
        }

        return out;
    }

    @Nullable
    static List<Detour.Point> leg(Detour.Point a, Detour.Point b, List<Detour.Zone> zones) {
        List<Detour.Zone> avoid = zones.stream().filter(z -> !z.holds(a) && !z.holds(b)).toList();
        if (clear(a, b, avoid)) {
            return List.of();
        } else {
            List<Detour.Point> nodes = new ArrayList<>(List.of(a, b));

            for (Detour.Zone z : avoid) {
                double r = z.radius() * 1.12 / Math.cos(Math.PI / 12);

                for (int k = 0; k < 12; k++) {
                    double t = (Math.PI * 2) * k / 12.0;
                    Detour.Point p = new Detour.Point(z.x() + Math.cos(t) * r, z.z() + Math.sin(t) * r);
                    if (avoid.stream().noneMatch(o -> o.holds(p))) {
                        nodes.add(p);
                    }
                }
            }

            int n = nodes.size();
            double[] dist = new double[n];
            int[] prev = new int[n];
            boolean[] done = new boolean[n];
            Arrays.fill(dist, Double.MAX_VALUE);
            Arrays.fill(prev, -1);
            dist[0] = 0.0;

            while (true) {
                int u = -1;

                for (int i = 0; i < n; i++) {
                    if (!done[i] && dist[i] < Double.MAX_VALUE && (u < 0 || dist[i] < dist[u])) {
                        u = i;
                    }
                }

                if (u < 0 || u == 1) {
                    if (prev[1] < 0) {
                        return null;
                    } else {
                        LinkedList<Detour.Point> turns = new LinkedList<>();

                        for (int v = prev[1]; v > 0; v = prev[v]) {
                            turns.addFirst(nodes.get(v));
                        }

                        return turns;
                    }
                }

                done[u] = true;

                for (int v = 0; v < n; v++) {
                    double d = dist[u] + nodes.get(u).distanceTo(nodes.get(v));
                    if (!done[v] && d < dist[v] && clear(nodes.get(u), nodes.get(v), avoid)) {
                        dist[v] = d;
                        prev[v] = u;
                    }
                }
            }
        }
    }

    private static boolean clear(Detour.Point a, Detour.Point b, List<Detour.Zone> zones) {
        double dx = b.x() - a.x();
        double dz = b.z() - a.z();
        double len2 = dx * dx + dz * dz;

        for (Detour.Zone z : zones) {
            double t = len2 == 0.0 ? 0.0 : Math.max(0.0, Math.min(1.0, ((z.x() - a.x()) * dx + (z.z() - a.z()) * dz) / len2));
            double px = a.x() + dx * t - z.x();
            double pz = a.z() + dz * t - z.z();
            if (px * px + pz * pz < z.radius() * 1.06 * z.radius() * 1.06 - 1.0E-6) {
                return false;
            }
        }

        return true;
    }

    public record Point(double x, double z) {
        double distanceTo(Detour.Point o) {
            return Math.hypot(this.x - o.x, this.z - o.z);
        }
    }

    public record Zone(double x, double z, double radius) {
        boolean holds(Detour.Point p) {
            return Math.hypot(p.x() - this.x, p.z() - this.z) < this.radius * 1.06;
        }
    }
}
