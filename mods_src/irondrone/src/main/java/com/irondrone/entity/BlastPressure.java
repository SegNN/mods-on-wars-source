package com.irondrone.entity;

import com.irondrone.mixin.ExplosionAccessor;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.level.ExplosionEvent.Detonate;

public class BlastPressure extends ExplosionDamageCalculator {
    public static final BlastPressure PLAIN = new BlastPressure();
    private static final double KG_PER_POWER3 = 0.14285714285714285;
    private static final double GROUND = 1.8;
    private static final double GROUND_HIGH = 4.0;
    private static final double A = 0.084;
    private static final double B = 0.27;
    private static final double C = 0.7;
    private static final double MOST = 20000.0;
    private static final double LEAST = 15.0;
    private static final double REACH = 7.0;
    private static final double AIR = 101.325;
    private static final double LETHAL = 300.0;
    private static final double STEEP = 1.8;
    private static final float MAN = 20.0F;
    private static final float BIGGER = 3.0F;
    private static final double SPREAD = 0.2;
    private static final float LEAST_HARM = 0.25F;
    private static final double BEHIND = 0.45;
    private static final double FALLING = 1.2;
    private static final double THICK = 6.0;
    private static final double ROOM = 2.5;
    private static final double LEAST_ROOM = 3.0;
    private static final double OPEN = 0.35;
    private static final double CLOSED = 2.0;
    private static final double CROUCHED = 0.85;
    private static final double LYING = 0.6;
    private static final double HULL = 0.05;
    private static final double CAB = 0.5;
    private static final double DRAG = 1.2;
    private static final double FRONT = 0.65;
    private static final double FLESH = 123.45679012345678;
    private static final double MOST_THROW = 1.2;
    private static final double LIFT = 0.3;
    private static final Vec3[] UP;
    private static final int MOST_SEEN = 4;

    public boolean shouldDamageEntity(Explosion explosion, Entity entity) {
        return !(entity instanceof LivingEntity) && super.shouldDamageEntity(explosion, entity);
    }

    public float getKnockbackMultiplier(Entity entity) {
        return entity instanceof LivingEntity ? 0.0F : super.getKnockbackMultiplier(entity);
    }

    public static double charge(float power) {
        return power * power * power * 0.14285714285714285;
    }

    public static double overpressure(double r, double cbrt) {
        double z = Math.max(r, 0.1) / cbrt;
        return Math.min(20000.0, 1000.0 * (0.084 / z + 0.27 / (z * z) + 0.7 / (z * z * z)));
    }

    public static void onDetonate(Detonate event) {
        Explosion explosion = event.getExplosion();
        if (event.getLevel() instanceof ServerLevel level && ((ExplosionAccessor)explosion).irondrone$calculator() instanceof BlastPressure) {
            spare(level, explosion, event.getAffectedEntities());
            double charge = charge(explosion.radius());
            if (charge <= 0.0) {
                return;
            }

            Vec3 c = explosion.center();
            List<Entity> living = level.getEntities(
                explosion.getDirectSourceEntity(),
                new AABB(c, c).inflate(7.0 * Math.cbrt(charge * 1.8)),
                e -> e instanceof LivingEntity && e.isAlive() && !e.isSpectator()
            );
            if (living.isEmpty()) {
                return;
            }

            injure(level, explosion, charge, living, (Set<BlockPos>)(explosion.interactsWithBlocks() ? new HashSet<>(event.getAffectedBlocks()) : Set.of()));
        }
    }

    public static void onDetonateLast(Detonate event) {
        Explosion explosion = event.getExplosion();
        if (event.getLevel() instanceof ServerLevel level && ((ExplosionAccessor)explosion).irondrone$calculator() instanceof BlastPressure pressure) {
            ArrayList<GroundVehicle> vehicles = null;
            Iterator it = event.getAffectedEntities().iterator();

            while (it.hasNext()) {
                Entity e = (Entity)it.next();
                if (e instanceof HullPart) {
                    it.remove();
                } else if (e instanceof GroundVehicle g) {
                    it.remove();
                    if (vehicles == null) {
                        vehicles = new ArrayList<>();
                    }

                    vehicles.add(g);
                }
            }

            if (vehicles != null) {
                for (GroundVehicle g : vehicles) {
                    pressure.strike(level, explosion, g);
                }
            }
        }
    }

    private void strike(ServerLevel level, Explosion explosion, Entity e) {
        if (!e.ignoreExplosion(explosion)) {
            Vec3 c = explosion.center();
            float twice = explosion.radius() * 2.0F;
            double d = Math.sqrt(e.distanceToSqr(c)) / twice;
            if (!(d > 1.0)) {
                double dx = e.getX() - c.x;
                double dy = e.getEyeY() - c.y;
                double dz = e.getZ() - c.z;
                double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
                if (len != 0.0) {
                    double seen = seen(level, c, e);
                    if (this.shouldDamageEntity(explosion, e)) {
                        double k = (1.0 - d) * seen;
                        e.hurt(((ExplosionAccessor)explosion).irondrone$source(), (float)((k * k + k) / 2.0 * 7.0 * twice + 1.0) * this.vehicleShare());
                    }

                    double push = (1.0 - d) * seen * this.getKnockbackMultiplier(e) / len;
                    Vec3 v = EventHooks.getExplosionKnockback(level, explosion, e, new Vec3(dx * push, dy * push, dz * push));
                    e.setDeltaMovement(e.getDeltaMovement().add(v));
                    e.onExplosionHit(explosion.getDirectSourceEntity());
                }
            }
        }
    }

    protected float vehicleShare() {
        return 1.0F;
    }

    static float seen(ServerLevel level, Vec3 c, Entity e) {
        AABB box = e.getBoundingBox();
        if (!MunitionChunkLoader.loaded(level, box.minmax(new AABB(c, c)))) {
            return 0.0F;
        } else {
            int nx = sides(box.getXsize());
            int ny = sides(box.getYsize());
            int nz = sides(box.getZsize());
            int open = 0;

            for (int i = 0; i < nx; i++) {
                double x = Mth.lerp((i + 0.5) / nx, box.minX, box.maxX);

                for (int j = 0; j < ny; j++) {
                    double y = Mth.lerp(ny == 1 ? 0.5 : j / (ny - 1.0), box.minY, box.maxY);

                    for (int k = 0; k < nz; k++) {
                        double z = Mth.lerp((k + 0.5) / nz, box.minZ, box.maxZ);
                        if (level.clip(new ClipContext(new Vec3(x, y, z), c, Block.COLLIDER, Fluid.NONE, e)).getType() == Type.MISS) {
                            open++;
                        }
                    }
                }
            }

            return (float)open / (nx * ny * nz);
        }
    }

    private static int sides(double size) {
        return Mth.clamp(Mth.floor(size * 2.0 + 1.0) + 1, 1, 4);
    }

    private static void spare(ServerLevel level, Explosion explosion, List<Entity> affected) {
        Vec3 c = explosion.center();
        double reach = explosion.radius() * 2.0F;
        DamageSource source = ((ExplosionAccessor)explosion).irondrone$source();
        List<Entity> loose = new ArrayList<>();
        affected.removeIf(ex -> {
            if (!(ex instanceof ItemEntity) && !(ex instanceof ExperienceOrb)) {
                return ex instanceof LivingEntity && !(ex instanceof Player) || ex instanceof FallingBlockEntity;
            } else {
                loose.add(ex);
                return true;
            }
        });

        for (Entity e : loose) {
            double d = Math.sqrt(e.distanceToSqr(c)) / reach;
            if (!(d > 1.0) && !e.ignoreExplosion(explosion)) {
                Vec3 at = e.getBoundingBox().getCenter();
                if (MunitionChunkLoader.loaded(level, new AABB(c, at))
                    && level.clip(new ClipContext(c, at, Block.COLLIDER, Fluid.NONE, e)).getType() == Type.MISS) {
                    double k = 1.0 - d;
                    e.hurt(source, (float)((k * k + k) / 2.0 * 7.0 * reach + 1.0));
                }
            }
        }
    }

    private static void injure(ServerLevel level, Explosion explosion, double charge, List<Entity> found, Set<BlockPos> blown) {
        Vec3 c = explosion.center();
        BlastPressure.Probe probe = new BlastPressure.Probe(level, blown);
        double own = Math.cbrt(charge);
        double h = probe.height(c, 4.0 * own);
        double ground = h <= own ? 1.8 : Mth.lerp(Mth.clamp((h - own) / (3.0 * own), 0.0, 1.0), 1.8, 1.0);
        double cbrt = Math.cbrt(charge * ground);
        double reach = 7.0 * cbrt;
        double room = Math.max(3.0, 2.5 * cbrt);
        double closed = 1.0 + 2.0 * Mth.clamp((probe.roofed(c, room) - 0.35) / 0.65, 0.0, 1.0);
        double lasts = 0.0015 * Math.sqrt(cbrt);
        DamageSource source = ((ExplosionAccessor)explosion).irondrone$source();
        RandomSource r = level.random;

        for (Entity e : found) {
            LivingEntity living = (LivingEntity)e;
            AABB box = e.getBoundingBox();
            Vec3 mid = box.getCenter();
            double d = Math.max(0.3, mid.distanceTo(c));
            double p = overpressure(d, cbrt);
            if (!(d > reach) && !(p < 15.0) && !living.ignoreExplosion(explosion)) {
                double open = probe.open(c, box);
                p *= open * shelter(living);
                if (closed > 1.0 && d < room && open > 0.5) {
                    p *= closed;
                }

                if (!(p < 15.0)) {
                    double harm = 20.0
                        * Math.pow(p * posture(living) / 300.0, 1.8)
                        * Mth.clamp(living.getMaxHealth() / 20.0F, 1.0F, 3.0F)
                        * Math.exp(0.2 * r.nextGaussian());
                    if (harm >= 0.25) {
                        living.invulnerableTime = 0;
                        living.hurt(source, (float)harm);
                    }

                    if (!living.isPassenger() && !(living instanceof Player player && player.isCreative() && player.getAbilities().flying)) {
                        throwOff(living, c, mid, d, p, lasts);
                    }
                }
            }
        }
    }

    private static void throwOff(LivingEntity e, Vec3 c, Vec3 mid, double d, double p, double lasts) {
        double wind = 2.5 * p * p / (709.275 + p);
        double w = e.getBbWidth();
        double h = e.getBbHeight();
        double push = 1.2 * w * h * 0.65 * wind * 1000.0 * lasts * Math.sqrt(Math.max(d, 1.0)) / 2.0;
        double v = push
            / Mth.clamp(123.45679012345678 * w * w * h, 2.0, 4000.0)
            / 20.0
            * (1.0 - e.getAttributeValue(Attributes.EXPLOSION_KNOCKBACK_RESISTANCE));
        if (!(v < 0.02)) {
            v = Math.min(v, 1.2);
            Vec3 away = mid.subtract(c);
            away = away.lengthSqr() < 1.0E-4 ? new Vec3(0.0, 1.0, 0.0) : away.normalize();
            e.setDeltaMovement(e.getDeltaMovement().add(away.x * v, Math.max(away.y, 0.3) * v, away.z * v));
            e.hasImpulse = true;
            e.hurtMarked = true;
        }
    }

    private static double posture(LivingEntity e) {
        return switch (e.getPose()) {
            case CROUCHING -> 0.85;
            case SWIMMING, SLEEPING, DYING -> 0.6;
            default -> 1.0;
        };
    }

    private static double shelter(Entity e) {
        Entity v = e.getVehicle();
        if (v instanceof GroundVehicle g) {
            return g.fragmentShare() < 0.2F ? 0.05 : 0.5;
        } else {
            return v == null || !ForeignVehicles.is(v) && !"irondrone".equals(BuiltInRegistries.ENTITY_TYPE.getKey(v.getType()).getNamespace()) ? 1.0 : 0.5;
        }
    }

    static {
        Vec3[] up = new Vec3[17];
        int i = 0;

        for (int ring = 0; ring < 2; ring++) {
            double rise = Math.toRadians(ring == 0 ? 30.0 : 60.0);

            for (int k = 0; k < 8; k++) {
                double a = k * Math.PI / 4.0 + ring * Math.PI / 8.0;
                up[i++] = new Vec3(Math.cos(rise) * Math.cos(a), Math.sin(rise), Math.cos(rise) * Math.sin(a));
            }
        }

        up[i] = new Vec3(0.0, 1.0, 0.0);
        UP = up;
    }

    private static final class Probe {
        private final ServerLevel level;
        private final Set<BlockPos> blown;
        private final MutableBlockPos pos = new MutableBlockPos();
        private LevelChunk chunk;
        private int chunkX = Integer.MIN_VALUE;
        private int chunkZ = Integer.MIN_VALUE;

        Probe(ServerLevel level, Set<BlockPos> blown) {
            this.level = level;
            this.blown = blown;
        }

        private BlockState at(int x, int y, int z) {
            if (y >= this.level.getMinBuildHeight() && y < this.level.getMaxBuildHeight()) {
                if (x >> 4 != this.chunkX || z >> 4 != this.chunkZ) {
                    this.chunkX = x >> 4;
                    this.chunkZ = z >> 4;
                    this.chunk = this.level.getChunkSource().getChunkNow(this.chunkX, this.chunkZ);
                }

                return this.chunk == null ? null : this.chunk.getBlockState(this.pos.set(x, y, z));
            } else {
                return null;
            }
        }

        private double solid(int x, int y, int z) {
            BlockState s = this.at(x, y, z);
            if (s == null || s.isAir() || BlastWave.reach(s) > 0.0 || this.blown.contains(this.pos)) {
                return 0.0;
            } else if (s.isCollisionShapeFullBlock(this.chunk, this.pos)) {
                return 1.0;
            } else {
                return s.getCollisionShape(this.chunk, this.pos).isEmpty() ? 0.0 : 0.5;
            }
        }

        double through(Vec3 a, Vec3 b, double enough) {
            double dx = b.x - a.x;
            double dy = b.y - a.y;
            double dz = b.z - a.z;
            double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (len < 1.0E-6) {
                return 0.0;
            } else {
                int x = Mth.floor(a.x);
                int y = Mth.floor(a.y);
                int z = Mth.floor(a.z);
                int sx = (int)Math.signum(dx);
                int sy = (int)Math.signum(dy);
                int sz = (int)Math.signum(dz);
                double ix = sx == 0 ? Double.MAX_VALUE : Math.abs(1.0 / dx);
                double iy = sy == 0 ? Double.MAX_VALUE : Math.abs(1.0 / dy);
                double iz = sz == 0 ? Double.MAX_VALUE : Math.abs(1.0 / dz);
                double nx = sx == 0 ? Double.MAX_VALUE : ((sx > 0 ? x + 1 : x) - a.x) / dx;
                double ny = sy == 0 ? Double.MAX_VALUE : ((sy > 0 ? y + 1 : y) - a.y) / dy;
                double nz = sz == 0 ? Double.MAX_VALUE : ((sz > 0 ? z + 1 : z) - a.z) / dz;
                double t = 0.0;
                double thick = 0.0;

                for (int guard = 0; t < 1.0 && guard < 2048; guard++) {
                    double next = Math.min(nx, Math.min(ny, nz));
                    double s = this.solid(x, y, z);
                    if (s > 0.0) {
                        thick += s * (Math.min(next, 1.0) - t) * len;
                        if (thick >= enough) {
                            return thick;
                        }
                    }

                    t = next;
                    if (nx <= ny && nx <= nz) {
                        x += sx;
                        nx += ix;
                    } else if (ny <= nz) {
                        y += sy;
                        ny += iy;
                    } else {
                        z += sz;
                        nz += iz;
                    }
                }

                return thick;
            }
        }

        double open(Vec3 c, AABB box) {
            Vec3 mid = box.getCenter();
            double open = 0.0;

            for (double up : new double[]{0.25, 0.6, 0.92}) {
                double t = this.through(c, new Vec3(mid.x, box.minY + box.getYsize() * up, mid.z), 6.0);
                open += t <= 0.0 ? 1.0 : (1.0 - 0.55 * Math.min(t, 1.0)) * Math.exp(-Math.max(0.0, t - 1.0) / 1.2);
            }

            return open / 3.0;
        }

        double roofed(Vec3 c, double room) {
            int shut = 0;

            for (Vec3 u : BlastPressure.UP) {
                if (this.through(c, c.add(u.scale(room)), 0.5) >= 0.5) {
                    shut++;
                }
            }

            return (double)shut / BlastPressure.UP.length;
        }

        double height(Vec3 c, double most) {
            int x = Mth.floor(c.x);
            int z = Mth.floor(c.z);

            for (int y = Mth.floor(c.y); y >= Mth.floor(c.y - most); y--) {
                BlockState s = this.at(x, y, z);
                if (s != null && (!s.getCollisionShape(this.chunk, this.pos).isEmpty() || !s.getFluidState().isEmpty())) {
                    return Math.max(0.0, c.y - (y + 1));
                }
            }

            return most;
        }
    }
}
