package dev.fieldlens.weapon;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class DecalSurface {
    public final BlockPos block;
    public final BlockState state;
    public final Direction face;
    public final Vec3 n;
    public final Vec3 u;
    public final Vec3 v;
    public final Vec3 center;
    public final double plane;
    public final DecalGeometry.Rect rect;
    public final SurfacePigment pigment;
    public final boolean wrapped;
    private final Vec3 hit;
    private final Vec3 primaryN;
    private final Vec3 primaryU;
    private final Vec3 primaryV;

    private DecalSurface(DecalSurface.Solid solid, Direction face, DecalGeometry.Rect rect, Vec3 center, Vec3 hit, Direction primary, SurfacePigment ready) {
        this.block = solid.block;
        this.state = solid.state;
        this.face = face;
        this.rect = rect;
        this.center = center;
        this.hit = hit;
        this.n = normal(face);
        this.u = tangent(face);
        this.v = this.n.cross(this.u);
        this.plane = solidPlane(solid.bounds, face);
        this.primaryN = normal(primary);
        this.primaryU = tangent(primary);
        this.primaryV = this.primaryN.cross(this.primaryU);
        this.wrapped = face != primary;
        this.pigment = ready == null ? new SurfacePigment(this.block, this.state, face, this.u, this.v, this.n, this.plane) : ready;
    }

    public static Vec3 normal(Direction face) {
        return Vec3.atLowerCornerOf(face.getNormal());
    }

    public static Vec3 tangent(Direction face) {
        Vec3 n = normal(face);
        return Math.abs(n.y) < 0.9 ? n.cross(new Vec3(0.0, 1.0, 0.0)) : new Vec3(1.0, 0.0, 0.0);
    }

    public Vec3 point(double a, double b) {
        return this.u.scale(a).add(this.v.scale(b)).add(this.n.scale(this.plane));
    }

    public DecalGeometry.Point unfolded(Vec3 p) {
        Vec3 d = p.subtract(this.hit);
        if (this.wrapped) {
            d = d.add(this.n.scale(Math.max(0.0, -d.dot(this.primaryN))));
        }

        return new DecalGeometry.Point(d.dot(this.primaryU), d.dot(this.primaryV));
    }

    DecalSurface.GrainTransform grainTransform(Vec3 grain) {
        if (this.wrapped) {
            grain = grain.add(this.n.scale(-grain.dot(this.primaryN)));
        }

        double x = grain.dot(this.primaryU);
        double y = grain.dot(this.primaryV);
        double length = Math.hypot(x, y);
        return length < 0.01 ? null : new DecalSurface.GrainTransform(x / length, y / length);
    }

    public boolean samePlane(DecalSurface other) {
        return this.face == other.face && Math.abs(this.plane - other.plane) < 1.0E-5;
    }

    public static double solidPlane(AABB b, Direction f) {
        return switch (f) {
            case WEST -> -b.minX;
            case EAST -> b.maxX;
            case DOWN -> -b.minY;
            case UP -> b.maxY;
            case NORTH -> -b.minZ;
            case SOUTH -> b.maxZ;
            default -> throw new IncompatibleClassChangeError();
        };
    }

    private static DecalGeometry.Rect bounds(AABB box, Vec3 u, Vec3 v) {
        double l = Double.POSITIVE_INFINITY;
        double b = l;
        double r = -l;
        double t = -l;

        for (int i = 0; i < 8; i++) {
            Vec3 p = new Vec3(
                (i & 1) == 0 ? box.minX : box.maxX, (i & 2) == 0 ? box.minY : box.maxY, (i & 4) == 0 ? box.minZ : box.maxZ
            );
            double x = p.dot(u);
            double y = p.dot(v);
            l = Math.min(l, x);
            r = Math.max(r, x);
            b = Math.min(b, y);
            t = Math.max(t, y);
        }

        return new DecalGeometry.Rect(l, b, r, t);
    }

    public static List<DecalSurface> collect(ClientLevel level, Vec3 supplied, Direction primary, BlockPos receiver, double support) {
        ArrayList<DecalSurface.Solid> solids = new ArrayList<>();
        LinkedHashSet<BlockPos> positions = new LinkedHashSet<>();
        positions.add(receiver.immutable());

        for (BlockPos pos : BlockPos.betweenClosed(
            BlockPos.containing(supplied.add(-support, -support - 1.0, -support)), BlockPos.containing(supplied.add(support, support, support))
        )) {
            positions.add(pos.immutable());
        }

        for (BlockPos pos : positions) {
            BlockState state = level.getBlockState(pos);
            if (!state.isAir()) {
                int count = 0;

                for (AABB box : state.getCollisionShape(level, pos).toAabbs()) {
                    if (count++ >= 16 || solids.size() >= 128) {
                        break;
                    }

                    AABB bounds = box.move(pos);
                    if (state.getBlock() instanceof FenceBlock || state.getBlock() instanceof FenceGateBlock || state.getBlock() instanceof WallBlock) {
                        bounds = new AABB(
                            bounds.minX,
                            bounds.minY,
                            bounds.minZ,
                            bounds.maxX,
                            Math.min(bounds.maxY, (double)(pos.getY() + 1)),
                            bounds.maxZ
                        );
                    }

                    solids.add(new DecalSurface.Solid(pos.immutable(), state, bounds));
                }
            }
        }

        Vec3 pn = normal(primary);
        double pp = pn.dot(supplied);
        double best = 0.036;

        for (DecalSurface.Solid solid : solids) {
            if (solid.block.equals(receiver) && solid.bounds.inflate(0.035).contains(supplied)) {
                double p = solidPlane(solid.bounds, primary);
                double error = Math.abs(p - pp);
                if (error < best) {
                    best = error;
                    pp = p;
                }
            }
        }

        Vec3 hit = supplied.add(pn.scale(pp - pn.dot(supplied)));
        ArrayList<DecalSurface> out = new ArrayList<>();
        ArrayList<Direction> order = new ArrayList<>();
        order.add(primary);

        for (Direction d : Direction.values()) {
            if (d != primary && d != primary.getOpposite()) {
                order.add(d);
            }
        }

        label219:
        for (Direction face : order) {
            Iterator var57 = solids.iterator();

            while (true) {
                Vec3 n;
                Vec3 u;
                Vec3 v;
                double plane;
                Vec3 center;
                DecalSurface.Solid solidx;
                while (true) {
                    if (!var57.hasNext()) {
                        continue label219;
                    }

                    solidx = (DecalSurface.Solid)var57.next();
                    n = normal(face);
                    u = tangent(face);
                    v = n.cross(u);
                    plane = solidPlane(solidx.bounds, face);
                    if (face == primary) {
                        if (!(Math.abs(plane - pp) > 1.0E-5)) {
                            center = hit;
                            break;
                        }
                    } else {
                        double edge = plane - n.dot(hit);
                        if (!(edge < -1.0E-5) && !(edge > support) && !(Math.abs(solidPlane(solidx.bounds, primary) - pp) > 1.0E-5)) {
                            center = hit.add(n.scale(Math.max(0.0, edge))).add(pn.scale(Math.max(0.0, edge)));
                            break;
                        }
                    }
                }

                DecalGeometry.Rect rectangle = bounds(solidx.bounds, u, v);
                double cx = center.dot(u);
                double cy = center.dot(v);
                rectangle = new DecalGeometry.Rect(
                    Math.max(rectangle.left(), cx - support),
                    Math.max(rectangle.bottom(), cy - support),
                    Math.min(rectangle.right(), cx + support),
                    Math.min(rectangle.top(), cy + support)
                );
                if (rectangle.valid()) {
                    ArrayList<DecalGeometry.Rect> fragments = new ArrayList<>();
                    fragments.add(rectangle);

                    for (DecalSurface.Solid occluder : solids) {
                        if (occluder != solidx) {
                            double high = solidPlane(occluder.bounds, face);
                            double low = -solidPlane(occluder.bounds, face.getOpposite());
                            if (!(low > plane + 1.0E-4) && !(high < plane + 1.0E-4)) {
                                DecalGeometry.Rect cut = bounds(occluder.bounds, u, v);
                                ArrayList<DecalGeometry.Rect> next = new ArrayList<>();

                                for (DecalGeometry.Rect r : fragments) {
                                    next.addAll(DecalGeometry.subtract(r, cut));
                                }

                                fragments = next;
                                if (next.isEmpty()) {
                                    break;
                                }
                            }
                        }
                    }

                    for (DecalSurface previous : out) {
                        if (previous.face == face && Math.abs(previous.plane - plane) < 1.0E-5) {
                            ArrayList<DecalGeometry.Rect> next = new ArrayList<>();

                            for (DecalGeometry.Rect r : fragments) {
                                next.addAll(DecalGeometry.subtract(r, previous.rect));
                            }

                            fragments = next;
                        }
                    }

                    if (!fragments.isEmpty()) {
                        SurfacePigment shade = new SurfacePigment(solidx.block, solidx.state, face, u, v, n, plane);

                        for (DecalGeometry.Rect r : fragments) {
                            for (DecalGeometry.Rect visible : shade.bounds()) {
                                DecalGeometry.Rect intersection = new DecalGeometry.Rect(
                                    Math.max(r.left(), visible.left()),
                                    Math.max(r.bottom(), visible.bottom()),
                                    Math.min(r.right(), visible.right()),
                                    Math.min(r.top(), visible.top())
                                );
                                if (intersection.valid()) {
                                    ArrayList<DecalGeometry.Rect> pieces = new ArrayList<>();
                                    pieces.add(intersection);

                                    for (DecalSurface previousx : out) {
                                        if (previousx.face == face && Math.abs(previousx.plane - plane) < 1.0E-5) {
                                            ArrayList<DecalGeometry.Rect> next = new ArrayList<>();

                                            for (DecalGeometry.Rect part : pieces) {
                                                next.addAll(DecalGeometry.subtract(part, previousx.rect));
                                            }

                                            pieces = next;
                                        }
                                    }

                                    for (DecalGeometry.Rect part : pieces) {
                                        if (out.size() >= 24) {
                                            return out;
                                        }

                                        out.add(new DecalSurface(solidx, face, part, center, hit, primary, shade));
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        return out;
    }

    record GrainTransform(double x, double y) {
        DecalGeometry.Point apply(DecalGeometry.Point point) {
            return new DecalGeometry.Point(this.alongFirst(point.x(), point.y()), this.alongSecond(point.x(), point.y()));
        }

        double alongFirst(double a, double b) {
            return -a * this.y + b * this.x;
        }

        double alongSecond(double a, double b) {
            return a * this.x + b * this.y;
        }
    }

    public record Solid(BlockPos block, BlockState state, AABB bounds) {
    }
}
