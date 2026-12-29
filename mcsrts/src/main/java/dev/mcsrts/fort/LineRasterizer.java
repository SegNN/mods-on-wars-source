package dev.mcsrts.fort;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.world.phys.Vec3;

public final class LineRasterizer {
    public static final int MAX_LENGTH = 64;
    public static final int MAX_POINTS = 48;
    private static final double ZIGZAG_SEGMENT_LENGTH = 4.0;
    private static final double ZIGZAG_OFFSET = 1.3;

    private LineRasterizer() {
    }

    public static List<Cell> traceTrench(List<Vec3> points) {
        List<Vec3> zigzag = buildZigzag(points);
        if (zigzag.size() < 2) {
            return List.of();
        }
        Set<Cell> cells = new LinkedHashSet<>();
        for (int i = 0; i + 1 < zigzag.size(); i++) {
            rasterizeSegment(zigzag.get(i), zigzag.get(i + 1), cells);
        }
        return cells.size() < 3 ? List.of() : new ArrayList<>(cells);
    }

    public static List<Cell> traceLine(List<Vec3> points) {
        Set<Cell> cells = new LinkedHashSet<>();
        double totalLength = 0.0;
        for (int i = 0; i + 1 < points.size() && totalLength < MAX_LENGTH; i++) {
            Vec3 start = points.get(i);
            Vec3 end = points.get(i + 1);
            double segmentLength = horizontalDistance(start, end);
            if (segmentLength >= 0.001) {
                if (totalLength + segmentLength > MAX_LENGTH) {
                    end = start.lerp(end, (MAX_LENGTH - totalLength) / segmentLength);
                }
                rasterizeSegment(start, end, cells);
                totalLength += segmentLength;
            }
        }
        return cells.size() < 2 ? List.of() : new ArrayList<>(cells);
    }

    private static List<Vec3> buildZigzag(List<Vec3> points) {
        double totalLength = 0.0;
        for (int i = 0; i + 1 < points.size(); i++) {
            totalLength += horizontalDistance(points.get(i), points.get(i + 1));
        }
        totalLength = Math.min(totalLength, MAX_LENGTH);
        if (totalLength < 2.0) {
            return List.of();
        }

        int segments = Math.max(1, (int) Math.round(totalLength / ZIGZAG_SEGMENT_LENGTH));
        List<Vec3> result = new ArrayList<>(segments + 1);
        for (int i = 0; i <= segments; i++) {
            double dist = totalLength * i / segments;
            Vec3 pos = sampleAlong(points, dist);
            if (i > 0 && i < segments) {
                Vec3 tangent = sampleAlong(points, Math.min(totalLength, dist + 1.5))
                        .subtract(sampleAlong(points, Math.max(0.0, dist - 1.5)));
                double tangentLen = Math.hypot(tangent.x, tangent.z);
                if (tangentLen > 0.001) {
                    double scale = (i % 2 == 1 ? ZIGZAG_OFFSET : -ZIGZAG_OFFSET) / tangentLen;
                    pos = pos.add(-tangent.z * scale, 0.0, tangent.x * scale);
                }
            }
            result.add(pos);
        }
        return result;
    }

    private static Vec3 sampleAlong(List<Vec3> points, double distance) {
        for (int i = 0; i + 1 < points.size(); i++) {
            double segmentLength = horizontalDistance(points.get(i), points.get(i + 1));
            if (distance <= segmentLength && segmentLength > 0.0) {
                return points.get(i).lerp(points.get(i + 1), distance / segmentLength);
            }
            distance -= segmentLength;
        }
        return points.get(points.size() - 1);
    }

    private static double horizontalDistance(Vec3 a, Vec3 b) {
        return Math.hypot(b.x - a.x, b.z - a.z);
    }

    private static void rasterizeSegment(Vec3 start, Vec3 end, Set<Cell> cells) {
        int x = (int) Math.floor(start.x);
        int z = (int) Math.floor(start.z);
        int targetX = (int) Math.floor(end.x);
        int targetZ = (int) Math.floor(end.z);
        int dx = Math.abs(targetX - x);
        int dz = Math.abs(targetZ - z);
        int stepX = Integer.signum(targetX - x);
        int stepZ = Integer.signum(targetZ - z);
        cells.add(new Cell(x, z));

        int ix = 0;
        int iz = 0;
        while (ix < dx || iz < dz) {
            if (iz < dz && (ix >= dx || !((ix + 0.5) * dz < (iz + 0.5) * dx))) {
                z += stepZ;
                iz++;
            } else {
                x += stepX;
                ix++;
            }
            cells.add(new Cell(x, z));
        }
    }

    public record Cell(int x, int z) {
    }
}
