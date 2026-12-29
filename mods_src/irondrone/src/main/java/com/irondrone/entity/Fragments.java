package com.irondrone.entity;

import com.irondrone.IronDrone;
import com.irondrone.network.FragmentsPayload;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

public final class Fragments {
    public static final ResourceKey<DamageType> FRAGMENT = ResourceKey.create(Registries.DAMAGE_TYPE, IronDrone.id("fragment"));
    private static final double SHOWN = 160.0;
    private static final double LIFT = 0.25;
    private static final int VEHICLE_HITS = 6;
    private static final int HITS = 12;
    private static final float INSIDE_SOFT = 0.5F;
    private static final float ARMOURED = 0.2F;

    private Fragments() {
    }

    public static void burst(ServerLevel level, Entity round, @Nullable Entity owner, Vec3 at, Fragments.Kind kind) {
        long seed = level.random.nextLong();
        Vec3 from = at.add(0.0, 0.25, 0.0);
        List<Entity> near = level.getEntities(
            round, new AABB(from, from).inflate(kind.reach), ex -> ex.isPickable() && !ex.isSpectator() && ex.isAlive() && !(ex instanceof FallingBlockEntity)
        );
        if (!near.isEmpty()) {
            RandomSource r = RandomSource.create(seed ^ 25214903917L);
            DamageSource source = source(level, round, owner);
            Map<Entity, double[]> aimed = new HashMap<>();

            for (Entity e : near) {
                Entity target = e instanceof HullPart<?> part ? part.getParent() : e;
                AABB box = e.getBoundingBox();
                Vec3 c = box.getCenter();
                double d = Math.max(0.5, c.distanceTo(from));
                if (target != round && !(d >= kind.reach) && !(share(target) <= 0.0F)) {
                    double seen = seen(level, round, from, box);
                    if (!(seen <= 0.0)) {
                        Vec3 u = c.subtract(from).scale(1.0 / d);
                        double area = Math.abs(u.x) * box.getYsize() * box.getZsize()
                            + Math.abs(u.y) * box.getXsize() * box.getZsize()
                            + Math.abs(u.z) * box.getXsize() * box.getYsize();
                        double[] at2 = aimed.computeIfAbsent(target, k -> new double[]{0.0, Double.MAX_VALUE});
                        at2[0] += kind.count * area / ((Math.PI * 4) * d * d) * seen;
                        at2[1] = Math.min(at2[1], d);
                    }
                }
            }

            aimed.forEach((targetx, at2x) -> {
                float share = share(targetx);
                int hits = Math.min(poisson(r, Math.min(kind.count * 0.5, at2x[0])), share < 1.0F ? 6 : 12);
                if (hits > 0) {
                    double left = 1.0 - at2x[1] / kind.reach;
                    targetx.invulnerableTime = 0;
                    targetx.hurt(source, (float)(hits * kind.harm * left * left * share));
                }
            });
        }

        PacketDistributor.sendToPlayersNear(
            level, null, at.x, at.y, at.z, 160.0, new FragmentsPayload(at.x, at.y, at.z, seed, (byte)kind.ordinal()), new CustomPacketPayload[0]
        );
    }

    public static void strike(ServerLevel level, Entity round, @Nullable Entity owner, Entity target, float harm) {
        target.invulnerableTime = 0;
        target.hurt(source(level, round, owner), harm);
    }

    private static DamageSource source(ServerLevel level, Entity round, @Nullable Entity owner) {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(FRAGMENT), round, owner);
    }

    private static float share(Entity e) {
        if (e instanceof HullPart<?> part) {
            return share(part.getParent());
        } else if (e instanceof GroundVehicle v) {
            return v.fragmentShare();
        } else if (e.getVehicle() instanceof GroundVehicle v) {
            return v.fragmentShare() < 0.2F ? 0.0F : 0.5F;
        } else {
            return 1.0F;
        }
    }

    private static double seen(ServerLevel level, Entity round, Vec3 from, AABB box) {
        Vec3 c = box.getCenter();
        double seen = 0.0;

        for (Vec3 p : new Vec3[]{c, new Vec3(c.x, box.minY + box.getYsize() * 0.85, c.z)}) {
            HitResult hit = level.clip(new ClipContext(from, p, Block.COLLIDER, Fluid.NONE, round));
            if (hit.getType() == Type.MISS || hit.getLocation().distanceToSqr(p) < 0.3) {
                seen += 0.5;
            }
        }

        return seen;
    }

    private static int poisson(RandomSource r, double mean) {
        if (mean <= 0.0) {
            return 0;
        } else if (mean > 30.0) {
            return Math.max(0, (int)Math.round(mean + Math.sqrt(mean) * r.nextGaussian()));
        } else {
            double limit = Math.exp(-mean);
            double p = 1.0;
            int k = 0;

            do {
                k++;
                p *= r.nextDouble();
            } while (p > limit);

            return k - 1;
        }
    }

    public static Vec3 direction(RandomSource r) {
        double y = r.nextDouble() * 2.0 - 1.0;
        double a = r.nextDouble() * Math.PI * 2.0;
        double flat = Math.sqrt(1.0 - y * y);
        return new Vec3(flat * Math.cos(a), y, flat * Math.sin(a));
    }

    public static Vec3 origin(Vec3 at) {
        return at.add(0.0, 0.25, 0.0);
    }

    public static enum Kind {
        SHELL(2500, 220, 48.0, 16.0F),
        WARHEAD(4000, 320, 72.0, 20.0F),
        BOMBLET(2400, 24, 26.0, 16.0F),
        DRONE(2600, 220, 45.0, 15.0F),
        GRENADE(900, 40, 18.0, 11.0F);

        public final int count;
        public final int shown;
        public final double reach;
        public final float harm;

        private Kind(int count, int shown, double reach, float harm) {
            this.count = count;
            this.shown = shown;
            this.reach = reach;
            this.harm = harm;
        }

        public static Fragments.Kind forPower(float power) {
            return power <= 3.0F ? GRENADE : (power <= 9.0F ? DRONE : WARHEAD);
        }
    }
}
