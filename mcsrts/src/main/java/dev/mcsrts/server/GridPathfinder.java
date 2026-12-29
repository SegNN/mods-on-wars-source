package dev.mcsrts.server;

import dev.mcsrts.block.ModBlocks;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

final class GridPathfinder {
    private static final double GRID_STEP = 0.5;
    private static final double HALF_WIDTH = 0.3;
    private static final double UNIT_HEIGHT = 1.8;
    private static final double MAX_STEP_UP = 1.05;
    private static final double MAX_STEP_DOWN = 3.0;
    private static final AABB[] EMPTY_BOXES = new AABB[0];

    private final ServerLevel level;
    private final Map<Long, AABB[]> boxCache = new HashMap<>();
    private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

    GridPathfinder(ServerLevel level) {
        this.level = level;
    }

    private AABB[] cellBoxes(int bx, int by, int bz) {
        long key = BlockPos.asLong(bx, by, bz);
        AABB[] cached = this.boxCache.get(key);
        if (cached != null) {
            return cached;
        }
        this.cursor.set(bx, by, bz);
        BlockState state = this.level.getBlockState(this.cursor);
        if (!state.isAir() && !isPassableDoorOrGate(state)) {
            if (!state.getFluidState().is(FluidTags.LAVA) && !state.is(BlockTags.FIRE)) {
                cached = state.getCollisionShape(this.level, this.cursor, CollisionContext.empty())
                        .toAabbs()
                        .toArray(AABB[]::new);
                for (int i = 0; i < cached.length; ++i) {
                    cached[i] = cached[i].move(bx, by, bz);
                }
            } else {
                cached = new AABB[]{new AABB(bx, by, bz, bx + 1, by + 2.5, bz + 1)};
            }
        } else {
            cached = EMPTY_BOXES;
        }
        this.boxCache.put(key, cached);
        return cached;
    }

    static boolean isPassableDoorOrGate(BlockState state) {
        return (state.getBlock() instanceof DoorBlock && state.is(BlockTags.WOODEN_DOORS))
                || state.getBlock() instanceof FenceGateBlock;
    }

    private List<AABB> overlappingBoxes(double x, double z, double halfWidth, double minY, double maxY) {
        List<AABB> boxes = new ArrayList<>();
        int minBx = (int) Math.floor(x - halfWidth);
        int maxBx = (int) Math.floor(x + halfWidth);
        int minBz = (int) Math.floor(z - halfWidth);
        int maxBz = (int) Math.floor(z + halfWidth);
        int minBy = (int) Math.floor(minY) - 1;
        int maxBy = (int) Math.floor(maxY);

        for (int bx = minBx; bx <= maxBx; ++bx) {
            for (int bz = minBz; bz <= maxBz; ++bz) {
                for (int by = minBy; by <= maxBy; ++by) {
                    for (AABB box : this.cellBoxes(bx, by, bz)) {
                        if (box.minX < x + halfWidth - 1.0E-4
                                && box.maxX > x - halfWidth + 1.0E-4
                                && box.minZ < z + halfWidth - 1.0E-4
                                && box.maxZ > z - halfWidth + 1.0E-4) {
                            boxes.add(box);
                        }
                    }
                }
            }
        }
        return boxes;
    }

    private static boolean hasHeadroom(List<AABB> boxes, double floorY) {
        for (AABB box : boxes) {
            if (box.minY < floorY + UNIT_HEIGHT - 1.0E-4 && box.maxY > floorY + 1.0E-4) {
                return false;
            }
        }
        return true;
    }

    private boolean canStandAt(double x, double y, double z, double halfWidth) {
        return hasHeadroom(this.overlappingBoxes(x, z, halfWidth, y, y + UNIT_HEIGHT), y);
    }

    private double findStandY(double x, double z, double refY, double maxUp, double maxDown, double halfWidth) {
        List<AABB> boxes = this.overlappingBoxes(x, z, halfWidth, refY - maxDown - 0.5, refY + maxUp + UNIT_HEIGHT);
        double bestY = Double.NaN;
        for (AABB box : boxes) {
            double topY = box.maxY;
            if (topY <= refY + maxUp + 1.0E-4
                    && topY >= refY - maxDown - 1.0E-4
                    && !(topY <= bestY)
                    && hasHeadroom(boxes, topY)) {
                bestY = topY;
            }
        }
        return bestY;
    }

    Vec3 snapToGround(double x, double y, double z) {
        double groundY = this.findStandY(x, z, y, 0.6, 0.6, HALF_WIDTH);
        if (Double.isNaN(groundY)) {
            groundY = this.findStandY(x, z, y, MAX_STEP_UP, 4.0, HALF_WIDTH);
        }
        if (Double.isNaN(groundY)) {
            groundY = this.findStandY(x, z, y, 4.0, 4.0, HALF_WIDTH);
        }
        return Double.isNaN(groundY) ? null : new Vec3(x, groundY, z);
    }

    private double terrainCost(double x, double y, double z) {
        this.cursor.set(x, y + 0.1, z);
        BlockState state = this.level.getBlockState(this.cursor);
        if (state.is(ModBlocks.BARBED_WIRE.get())) {
            return 8.0;
        }
        return state.getFluidState().is(FluidTags.WATER) ? MAX_STEP_DOWN : 1.0;
    }

    private double stepOnto(double fromX, double fromY, double fromZ, double toX, double toZ) {
        double nextY = this.findStandY(toX, toZ, fromY, MAX_STEP_UP, MAX_STEP_DOWN, HALF_WIDTH);
        if (Double.isNaN(nextY)) {
            return nextY;
        }
        double midY = Math.max(fromY, nextY);
        if (!this.canStandAt((fromX + toX) / 2.0, midY, (fromZ + toZ) / 2.0, HALF_WIDTH)) {
            return Double.NaN;
        }
        if (nextY > fromY + 0.6 && !this.canStandAt(fromX, nextY, fromZ, HALF_WIDTH)) {
            return Double.NaN;
        }
        if (nextY < fromY - 0.6 && !this.canStandAt(toX, fromY, toZ, HALF_WIDTH)) {
            return Double.NaN;
        }
        return nextY;
    }

    boolean hasClearLine(Vec3 from, Vec3 to) {
        double horizDist = Math.hypot(to.x - from.x, to.z - from.z);
        if (horizDist > 40.0) {
            return false;
        }
        int steps = Math.max(1, (int) Math.ceil(horizDist / 0.25));
        double prevY = from.y;
        for (int i = 1; i <= steps; ++i) {
            double t = (double) i / steps;
            double sx = from.x + (to.x - from.x) * t;
            double sz = from.z + (to.z - from.z) * t;
            double groundY = this.findStandY(sx, sz, prevY, 0.6, 0.6, 0.32);
            if (Double.isNaN(groundY) || this.terrainCost(sx, groundY, sz) > 1.0) {
                return false;
            }
            if (Double.isNaN(this.findStandY(sx, sz, groundY, 0.05, 0.6, 0.1))) {
                return false;
            }
            prevY = groundY;
        }
        return Math.abs(prevY - to.y) < 0.6;
    }

    private static long packKey(int gx, int gz, double y) {
        return BlockPos.asLong(gx, (int) Math.round(y * 2.0), gz);
    }

    private static double heuristic(Node node, Vec3 goal) {
        double dx = Math.abs(node.gx * GRID_STEP - goal.x);
        double dz = Math.abs(node.gz * GRID_STEP - goal.z);
        return Math.max(dx, dz) + 0.414 * Math.min(dx, dz) + 0.5 * Math.abs(node.y - goal.y);
    }

    private Node findStartNode(Vec3 start) {
        int gx = (int) Math.round(start.x / GRID_STEP);
        int gz = (int) Math.round(start.z / GRID_STEP);
        for (int radius = 0; radius <= 2; ++radius) {
            for (int dx = -radius; dx <= radius; ++dx) {
                for (int dz = -radius; dz <= radius; ++dz) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) == radius) {
                        double groundY = this.findStandY((gx + dx) * GRID_STEP, (gz + dz) * GRID_STEP, start.y, 0.6, 1.2, HALF_WIDTH);
                        if (!Double.isNaN(groundY)) {
                            return new Node(gx + dx, gz + dz, groundY);
                        }
                    }
                }
            }
        }
        return null;
    }

    List<Vec3> findPath(Vec3 start, Vec3 goal, double tolerance, int maxExpanded) {
        Node startNode = this.findStartNode(start);
        if (startNode == null) {
            return List.of();
        }
        Map<Long, Node> nodes = new HashMap<>();
        PriorityQueue<Node> open = new PriorityQueue<>();
        startNode.fScore = heuristic(startNode, goal);
        nodes.put(packKey(startNode.gx, startNode.gz, startNode.y), startNode);
        open.add(startNode);

        Node bestNode = startNode;
        double bestHeuristic = heuristic(startNode, goal);
        int expanded = 0;

        while (!open.isEmpty() && expanded < maxExpanded) {
            Node current = open.poll();
            if (current.closed) {
                continue;
            }
            current.closed = true;
            ++expanded;

            double h = heuristic(current, goal);
            if (h < bestHeuristic) {
                bestNode = current;
                bestHeuristic = h;
            }
            if (Math.hypot(current.gx * GRID_STEP - goal.x, current.gz * GRID_STEP - goal.z) <= tolerance
                    && Math.abs(current.y - goal.y) < 1.2) {
                bestNode = current;
                break;
            }

            for (int dx = -1; dx <= 1; ++dx) {
                for (int dz = -1; dz <= 1; ++dz) {
                    if (dx == 0 && dz == 0) {
                        continue;
                    }
                    int nx = current.gx + dx;
                    int nz = current.gz + dz;
                    double ny = this.stepOnto(
                            current.gx * GRID_STEP,
                            current.y,
                            current.gz * GRID_STEP,
                            nx * GRID_STEP,
                            nz * GRID_STEP);
                    if (Double.isNaN(ny)) {
                        continue;
                    }
                    double stepCost = (dx != 0 && dz != 0 ? 1.414 : 1.0)
                            * GRID_STEP
                            * this.terrainCost(nx * GRID_STEP, ny, nz * GRID_STEP);
                    if (ny > current.y + 0.6) {
                        stepCost += 0.6;
                    }
                    if (ny < current.y - 1.1) {
                        stepCost += current.y - ny;
                    }
                    double candidateG = current.gScore + stepCost;
                    long key = packKey(nx, nz, ny);
                    Node existing = nodes.get(key);
                    Node next;
                    if (existing == null) {
                        next = new Node(nx, nz, ny);
                        nodes.put(key, next);
                    } else {
                        if (existing.closed || candidateG >= existing.gScore) {
                            continue;
                        }
                        existing.closed = true;
                        next = new Node(nx, nz, ny);
                        nodes.put(key, next);
                    }
                    next.parent = current;
                    next.gScore = candidateG;
                    next.fScore = candidateG + heuristic(next, goal) * 1.15;
                    open.add(next);
                }
            }
        }

        List<Vec3> raw = new ArrayList<>();
        for (Node n = bestNode; n != null; n = n.parent) {
            raw.add(0, n.pos());
        }
        if (Math.hypot(bestNode.gx * GRID_STEP - goal.x, bestNode.gz * GRID_STEP - goal.z) < 0.75) {
            Vec3 snappedGoal = this.snapToGround(goal.x, goal.y, goal.z);
            if (snappedGoal != null && this.hasClearLine(bestNode.pos(), snappedGoal)) {
                raw.add(snappedGoal);
            }
        }
        return this.smoothPath(raw);
    }

    private List<Vec3> smoothPath(List<Vec3> raw) {
        List<Vec3> result = new ArrayList<>();
        int nextIdx;
        for (int i = 0; i < raw.size() - 1; i = nextIdx) {
            nextIdx = i + 1;
            while (nextIdx + 1 < raw.size()
                    && nextIdx - i < 24
                    && this.hasClearLine(raw.get(i), raw.get(nextIdx + 1))) {
                ++nextIdx;
            }
            result.add(raw.get(nextIdx));
        }
        if (result.isEmpty() && !raw.isEmpty()) {
            result.add(raw.get(raw.size() - 1));
        }
        return result;
    }

    List<Vec3> spreadPositions(Vec3 center, int count, double minSpacing, Predicate<Vec3> filter) {
        List<Vec3> results = new ArrayList<>();
        Node seed = this.findStartNode(center);
        if (seed == null) {
            return results;
        }
        List<Node> queue = new ArrayList<>(List.of(seed));
        Set<Long> visited = new HashSet<>();
        visited.add(packKey(seed.gx, seed.gz, seed.y));
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

        for (int i = 0; i < queue.size() && results.size() < count && i < 2500; ++i) {
            Node current = queue.get(i);
            Vec3 pos = current.pos();
            if (filter.test(pos)
                    && results.stream().allMatch(existing -> existing.distanceToSqr(pos) >= minSpacing * minSpacing)) {
                results.add(pos);
            }
            for (int[] d : dirs) {
                int nx = current.gx + d[0];
                int nz = current.gz + d[1];
                double ny = this.stepOnto(
                        current.gx * GRID_STEP,
                        current.y,
                        current.gz * GRID_STEP,
                        nx * GRID_STEP,
                        nz * GRID_STEP);
                if (!Double.isNaN(ny)
                        && Math.abs(ny - current.y) <= 1.1
                        && visited.add(packKey(nx, nz, ny))) {
                    queue.add(new Node(nx, nz, ny));
                }
            }
        }
        return results;
    }

    private static final class Node implements Comparable<Node> {
        final int gx;
        final int gz;
        final double y;
        Node parent;
        double gScore;
        double fScore;
        boolean closed;

        Node(int gx, int gz, double y) {
            this.gx = gx;
            this.gz = gz;
            this.y = y;
        }

        Vec3 pos() {
            return new Vec3(this.gx * GRID_STEP, this.y, this.gz * GRID_STEP);
        }

        @Override
        public int compareTo(Node other) {
            return Double.compare(this.fScore, other.fScore);
        }
    }
}
