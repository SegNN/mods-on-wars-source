package com.irondrone.entity;

import com.irondrone.network.AirburstPayload;
import com.irondrone.network.ImpactPayload;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.Tags.Blocks;
import net.neoforged.neoforge.entity.PartEntity;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent.Post;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

public final class Ballistics {
    private static final double MISS_NEAR = 40.0;
    private static final double MISS_ON = 300.0;
    private static final double MOST_MOVED = 30.0;
    private static final List<Ballistics.Round> flying = new ArrayList<>();
    private static final List<Ballistics.Round> fresh = new ArrayList<>();
    private static final List<Ballistics.Cloud> clouds = new ArrayList<>();
    private static final int CLOUD_TICKS = 8;
    private static final double CLOUD_RADIUS = 3.0;
    @Nullable
    private static Vec3 lastBurst;

    private Ballistics() {
    }

    public static void fire(
        ServerLevel level, Entity gun, Vec3 from, Vec3 dir, double speed, double range, Predicate<Entity> canHit, BiConsumer<Entity, Vec3> onHit
    ) {
        fire(level, gun, from, dir, speed, range, canHit, onHit, null);
    }

    public static void fire(
        ServerLevel level,
        Entity gun,
        Vec3 from,
        Vec3 dir,
        double speed,
        double range,
        Predicate<Entity> canHit,
        BiConsumer<Entity, Vec3> onHit,
        @Nullable Ballistics.Fuse fuse
    ) {
        Ballistics.Round r = new Ballistics.Round(
            level, gun, dir.normalize(), speed, canHit, onHit, fuse, new Vec3[]{from}, new double[]{range}, new boolean[1]
        );
        if (!step(r)) {
            fresh.add(r);
        }
    }

    public static void onServerTick(Post event) {
        Iterator<Ballistics.Round> it = flying.iterator();

        while (it.hasNext()) {
            if (step(it.next())) {
                it.remove();
            }
        }

        flying.addAll(fresh);
        fresh.clear();
        Iterator<Ballistics.Cloud> cloudIt = clouds.iterator();

        while (cloudIt.hasNext()) {
            Ballistics.Cloud c = cloudIt.next();

            for (GuidedMunition m : GuidedMunition.airborne(c.level())) {
                if (!c.caught().contains(m.getId()) && m.getBoundingBox().getCenter().distanceToSqr(c.at()) < 9.0) {
                    c.caught().add(m.getId());
                    c.fuse().onNear().accept(m, c.at());
                }
            }

            if (--c.left()[0] <= 0) {
                cloudIt.remove();
            }
        }
    }

    public static void clear() {
        flying.clear();
        fresh.clear();
        clouds.clear();
    }

    private static boolean step(Ballistics.Round r) {
        Vec3 from = r.pos()[0];
        double len = Math.min(r.speed(), r.left()[0]);
        Vec3 to = from.add(r.dir().scale(len));
        HitResult block = clipLoaded(r.level(), from, to, r.gun());
        boolean stopped = block != null && block.getType() != Type.MISS;
        if (stopped) {
            to = block.getLocation();
        }

        EntityHitResult hit = ProjectileUtil.getEntityHitResult(r.level(), r.gun(), from, to, new AABB(from, to).inflate(1.0), r.canHit());
        if (hit != null) {
            Entity struck = hit.getEntity() instanceof PartEntity<?> part ? part.getParent() : hit.getEntity();
            if (struck instanceof WheeledVehicle wheeled) {
                wheeled.struck(hit.getLocation());
            }

            r.onHit().accept(hit.getEntity(), hit.getLocation());
            if (r.fuse() == null || !(struck instanceof GuidedMunition) && !(struck instanceof Su24mEntity) && !(hit.getEntity() instanceof MunitionPart)) {
                if (armoured(struck)) {
                    ImpactPayload.send(
                        r.level(),
                        hit.getLocation(),
                        faceNormal(hit.getEntity().getBoundingBox(), hit.getLocation(), r.dir()),
                        null,
                        r.fuse() != null,
                        burstSize(r.gun())
                    );
                }
            } else {
                burst(r.level(), hit.getLocation(), burstSize(r.gun()));
            }

            return true;
        } else {
            if (r.fuse() != null && r.fuse().airburst()) {
                double best = r.fuse().proximity() * r.fuse().proximity();
                double passedAt = -1.0;
                GuidedMunition near = null;
                Vec3 at = null;
                Vec3 seg = to.subtract(from);
                double segLen2 = Math.max(1.0E-9, seg.lengthSqr());

                for (GuidedMunition m : GuidedMunition.airborne(r.level())) {
                    Vec3 c = m.getBoundingBox().getCenter();
                    double along = c.subtract(from).dot(seg) / segLen2;
                    Vec3 moved = m.position().subtract(m.xo, m.yo, m.zo);
                    if (moved.lengthSqr() > 900.0) {
                        moved = Vec3.ZERO;
                    }

                    Vec3 gap = from.subtract(c.subtract(moved));
                    Vec3 closing = seg.subtract(moved);
                    double t = Math.max(0.0, Math.min(1.0, -gap.dot(closing) / Math.max(1.0E-9, closing.lengthSqr())));
                    Vec3 p = from.add(seg.scale(t));
                    double d = gap.add(closing.scale(t)).lengthSqr();
                    if (along >= 0.0 && along < 1.0 && d < 1600.0 && (passedAt < 0.0 || along < passedAt)) {
                        passedAt = along;
                    }

                    if (d < best) {
                        best = d;
                        near = m;
                        at = p;
                    }
                }

                if (near != null) {
                    r.fuse().onNear().accept(near, at);
                    burst(r.level(), at, burstSize(r.gun()));
                    return true;
                }

                if (passedAt >= 0.0 && !r.missed()[0]) {
                    r.missed()[0] = true;
                    r.left()[0] = Math.min(r.left()[0], passedAt * len + 300.0 + r.level().random.nextGaussian() * 40.0);
                }

                if (!stopped && r.left()[0] - len <= 0.001) {
                    burst(r.level(), to, burstSize(r.gun()));
                    clouds.add(new Ballistics.Cloud(r.level(), to, r.fuse(), new int[]{8}, new HashSet<>()));
                    return true;
                }
            }

            if (stopped && block instanceof BlockHitResult face) {
                ImpactPayload.send(
                    r.level(),
                    face.getLocation(),
                    Vec3.atLowerCornerOf(face.getDirection().getNormal()),
                    r.level().getBlockState(face.getBlockPos()),
                    r.fuse() != null,
                    burstSize(r.gun())
                );
                return true;
            } else {
                r.pos()[0] = to;
                r.left()[0] -= len;
                return r.left()[0] <= 0.001;
            }
        }
    }

    private static boolean armoured(Entity e) {
        return e instanceof GroundVehicle;
    }

    private static Vec3 faceNormal(AABB box, Vec3 at, Vec3 dir) {
        double[] gaps = new double[]{at.x - box.minX, box.maxX - at.x, at.y - box.minY, box.maxY - at.y, at.z - box.minZ, box.maxZ - at.z};
        int nearest = 0;

        for (int i = 1; i < gaps.length; i++) {
            if (Math.abs(gaps[i]) < Math.abs(gaps[nearest])) {
                nearest = i;
            }
        }

        double sign = nearest % 2 == 0 ? -1.0 : 1.0;
        Vec3 face = nearest < 2 ? new Vec3(sign, 0.0, 0.0) : (nearest < 4 ? new Vec3(0.0, sign, 0.0) : new Vec3(0.0, 0.0, sign));
        return face.add(dir.normalize().reverse()).normalize();
    }

    public static void onProjectileImpact(ProjectileImpactEvent event) {
        if (event.getProjectile().level() instanceof ServerLevel level && event.getRayTraceResult() instanceof EntityHitResult hit) {
            Entity struck = hit.getEntity() instanceof PartEntity<?> part ? part.getParent() : hit.getEntity();
            if (armoured(struck)) {
                Vec3 v = event.getProjectile().getDeltaMovement();
                ImpactPayload.send(
                    level,
                    hit.getLocation(),
                    faceNormal(hit.getEntity().getBoundingBox(), hit.getLocation(), v.lengthSqr() < 1.0E-6 ? new Vec3(0.0, -1.0, 0.0) : v),
                    null,
                    false,
                    0.45F
                );
            }
        }
    }

    @Nullable
    public static Vec3 lastBurst() {
        return lastBurst;
    }

    private static void burst(ServerLevel level, Vec3 at, float size) {
        lastBurst = at;
        PacketDistributor.sendToPlayersNear(level, null, at.x, at.y, at.z, 1500.0, new AirburstPayload(at.x, at.y, at.z, size), new CustomPacketPayload[0]);
    }

    private static float burstSize(Entity gun) {
        return gun instanceof DerivatsiyaEntity ? 1.7F : (gun instanceof TechnicalEntity ? 0.5F : 1.0F);
    }

    public static boolean clearLine(Level level, Vec3 from, Vec3 to, Entity viewer) {
        int steps = Math.max(1, (int)Math.ceil(from.distanceTo(to) / 16.0));
        Vec3 a = from;

        for (int i = 1; i <= steps; i++) {
            Vec3 b = from.lerp(to, (double)i / steps);
            if (loadedBetween(level, a, b)) {
                if (blocksSight(level, a, b)) {
                    return false;
                }
            } else if (level instanceof ServerLevel server && b.y < UnloadedTerrain.heightAt(server, b.x, b.z)) {
                return false;
            }

            a = b;
        }

        return true;
    }

    public static boolean seesLoaded(Level level, Vec3 from, Vec3 to, Entity viewer) {
        int steps = Math.max(1, (int)Math.ceil(from.distanceTo(to) / 16.0));
        Vec3 a = from;

        for (int i = 1; i <= steps; i++) {
            Vec3 b = from.lerp(to, (double)i / steps);
            if (loadedBetween(level, a, b)) {
                if (level.clip(new ClipContext(a, b, Block.COLLIDER, Fluid.NONE, viewer)).getType() != Type.MISS) {
                    return false;
                }
            } else if (level instanceof ServerLevel server && b.y < UnloadedTerrain.heightAt(server, b.x, b.z)) {
                return false;
            }

            a = b;
        }

        return true;
    }

    private static boolean blocksSight(Level level, Vec3 a, Vec3 b) {
        return (Boolean)BlockGetter.traverseBlocks(a, b, level, (l, pos) -> {
            BlockState s = l.getBlockState(pos);
            if (!s.isAir() && !s.is(BlockTags.LEAVES) && !s.is(Blocks.GLASS_BLOCKS)) {
                boolean solid = s.isCollisionShapeFullBlock(l, pos) || s.is(BlockTags.SLABS) || s.is(BlockTags.STAIRS);
                if (!solid) {
                    return null;
                } else {
                    VoxelShape shape = s.getCollisionShape(l, pos);
                    return !shape.isEmpty() && shape.clip(a, b, pos) != null ? Boolean.TRUE : null;
                }
            } else {
                return null;
            }
        }, l -> Boolean.FALSE);
    }

    @Nullable
    private static HitResult clipLoaded(Level level, Vec3 from, Vec3 to, Entity viewer) {
        int steps = Math.max(1, (int)Math.ceil(from.distanceTo(to) / 16.0));
        Vec3 a = from;

        for (int i = 1; i <= steps; i++) {
            Vec3 b = from.lerp(to, (double)i / steps);
            if (loadedBetween(level, a, b)) {
                HitResult hit = level.clip(new ClipContext(a, b, Block.COLLIDER, Fluid.NONE, viewer));
                if (hit.getType() != Type.MISS) {
                    return hit;
                }
            }

            a = b;
        }

        return null;
    }

    private static boolean loadedBetween(Level level, Vec3 a, Vec3 b) {
        return MunitionChunkLoader.loaded(level, BlockPos.containing(a.x, 0.0, a.z))
            && MunitionChunkLoader.loaded(level, BlockPos.containing(b.x, 0.0, b.z))
            && MunitionChunkLoader.loaded(level, BlockPos.containing(a.x, 0.0, b.z))
            && MunitionChunkLoader.loaded(level, BlockPos.containing(b.x, 0.0, a.z));
    }

    @Nullable
    public static Vec3 lead(Vec3 gun, Vec3 target, Vec3 velocity, double speed) {
        double t = interceptTicks(gun, target, velocity, speed);
        return t > 0.0 ? target.add(velocity.scale(t)) : null;
    }

    public static double interceptTicks(Vec3 gun, Vec3 target, Vec3 velocity, double speed) {
        Vec3 d = target.subtract(gun);
        double a = velocity.lengthSqr() - speed * speed;
        double b = 2.0 * d.dot(velocity);
        double c = d.lengthSqr();
        double t;
        if (Math.abs(a) < 1.0E-9) {
            t = b == 0.0 ? -1.0 : -c / b;
        } else {
            double disc = b * b - 4.0 * a * c;
            if (disc < 0.0) {
                return -1.0;
            }

            double s = Math.sqrt(disc);
            double t1 = (-b - s) / (2.0 * a);
            double t2 = (-b + s) / (2.0 * a);
            t = Math.min(t1, t2) > 0.0 ? Math.min(t1, t2) : Math.max(t1, t2);
        }

        return t;
    }

    private record Cloud(ServerLevel level, Vec3 at, Ballistics.Fuse fuse, int[] left, Set<Integer> caught) {
    }

    public record Fuse(double proximity, BiConsumer<GuidedMunition, Vec3> onNear, boolean airburst) {
        public Fuse(double proximity, BiConsumer<GuidedMunition, Vec3> onNear) {
            this(proximity, onNear, true);
        }
    }

    private record Round(
        ServerLevel level,
        Entity gun,
        Vec3 dir,
        double speed,
        Predicate<Entity> canHit,
        BiConsumer<Entity, Vec3> onHit,
        @Nullable Ballistics.Fuse fuse,
        Vec3[] pos,
        double[] left,
        boolean[] missed
    ) {
    }
}
