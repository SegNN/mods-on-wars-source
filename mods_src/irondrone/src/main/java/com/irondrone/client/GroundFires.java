package com.irondrone.client;


import net.neoforged.neoforge.client.event.ClientTickEvent;
import com.irondrone.client.light.DynamicLights;
import com.irondrone.client.particle.FireParticles;
import com.irondrone.client.particle.PixelParticle;
import com.irondrone.registry.ModParticles;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.Nullable;

public final class GroundFires {
    private static final int MAX = 40;
    private static final int BLASTS = 16;
    private static final int BLAZES = 16;
    private static final int SPREADS = 8;
    private static final int SPREADS_MORE = 10;
    private static final int CATCH_AFTER = 40;
    private static final int CATCH_EVERY = 25;
    private static final float CATCHING = 30.0F;
    private static final int BURNT_FOR = 2400;
    private static final double SEEN = 640.0;
    private static final List<GroundFires.Fire> fires = new ArrayList<>();
    private static Level was;
    private static List<GroundFires.Blaze> blazing = new ArrayList<>();
    private static List<GroundFires.Blaze> blazes = new ArrayList<>();
    private static long ticks;
    private static final Map<Long, Long> burnt = new HashMap<>();
    private static final List<GroundFires.Fire> caught = new ArrayList<>();
    private static final MutableBlockPos UNDER = new MutableBlockPos();

    private GroundFires() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> tick());
    }

    static void blaze(Vec3 at, float size) {
        if (blazing.size() < 16) {
            blazing.add(new GroundFires.Blaze(at, size));
        }
    }

    public static GroundFires.Fire start(Vec3 ground, float power) {
        RandomSource r = RandomSource.create();
        float size = Mth.clamp(power / 6.0F, 0.5F, 1.6F);
        room();
        GroundFires.Fire fire = new GroundFires.Fire(ground, size, Math.round((260 + r.nextInt(200)) * (0.7F + 0.3F * size)));
        fire.spreads = spreads(size);
        fires.add(fire);
        burnOut(fire);
        return fire;
    }

    private static int spreads(float size) {
        return Math.round(8.0F + 10.0F * Mth.clamp((size - 0.5F) / 1.1F, 0.0F, 1.0F));
    }

    static GroundFires.Fire justLit(Vec3 at) {
        for (int i = fires.size() - 1; i >= 0; i--) {
            GroundFires.Fire f = fires.get(i);
            if (f.age == 0 && !f.out && f.from == null && Math.abs(f.at.x - at.x) < 1.5 && Math.abs(f.at.z - at.z) < 1.5) {
                return f;
            }
        }

        return null;
    }

    static void keepBurning(GroundFires.Fire f, int ticks) {
        f.life = Math.max(f.life, ticks);
        f.hold = 0.8F;
    }

    static void dieDown(GroundFires.Fire f, int ticks) {
        if (!f.out && f.life - f.age > ticks) {
            float now = f.age < f.hold * f.life ? 1.0F : 1.0F - (f.age - f.hold * f.life) / ((1.0F - f.hold) * f.life);
            f.life = f.age + ticks;
            f.hold = Math.max(0.0F, 1.0F - ticks / (Math.max(now, 0.05F) * f.life));
        }
    }

    static GroundFires.Fire burnFor(Vec3 ground, float power, int ticks) {
        room();
        GroundFires.Fire fire = new GroundFires.Fire(ground, Mth.clamp(power / 6.0F, 0.5F, 1.6F), ticks);
        fire.hold = 0.8F;
        fire.spreads = spreads(fire.size);
        fires.add(fire);
        burnOut(fire);
        return fire;
    }

    private static void room() {
        int own = 0;

        for (GroundFires.Fire f : fires) {
            if (f.from == null) {
                own++;
            }
        }

        GroundFires.Fire gone = null;
        if (own >= 16) {
            gone = fires.stream()
                .filter(fx -> fx.from == null && fx.hold < 0.6F)
                .findFirst()
                .orElse(fires.stream().filter(fx -> fx.from == null).findFirst().orElse(null));
        } else if (fires.size() >= 40) {
            gone = fires.stream().filter(fx -> fx.from != null).findFirst().orElse(fires.get(0));
        }

        if (gone != null) {
            gone.out = true;
            fires.remove(gone);
        }
    }

    private static long column(int x, int z) {
        return (long)x << 32 | z & 4294967295L;
    }

    private static void burnOut(GroundFires.Fire f) {
        double r = 0.5 + 0.7 * f.size;
        int x0 = Mth.floor(f.at.x - r);
        int x1 = Mth.floor(f.at.x + r);
        int z0 = Mth.floor(f.at.z - r);
        int z1 = Mth.floor(f.at.z + r);

        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                double dx = x + 0.5 - f.at.x;
                double dz = z + 0.5 - f.at.z;
                if (dx * dx + dz * dz <= r * r) {
                    burnt.put(column(x, z), ticks);
                }
            }
        }

        burnt.put(column(Mth.floor(f.at.x), Mth.floor(f.at.z)), ticks);
    }

    @Nullable
    private static BlockPos ground(Level level, double x, double y, double z) {
        MutableBlockPos p = BlockPos.containing(x, y + 2.0, z).mutable();
        if (!level.isLoaded(p)) {
            return null;
        } else {
            for (int i = 0; i < 6; i++) {
                BlockPos below = p.below();
                if (level.getBlockState(p).getCollisionShape(level, p).isEmpty() && !level.getBlockState(below).getCollisionShape(level, below).isEmpty()) {
                    return below;
                }

                p.move(0, -1, 0);
            }

            return null;
        }
    }

    private static float fuel(Level level, BlockPos ground) {
        BlockPos up = ground.above();
        BlockState on = level.getBlockState(up);
        BlockState state = level.getBlockState(ground);
        if (on.getFluidState().isEmpty()
            && state.getFluidState().isEmpty()
            && !on.is(BlockTags.SNOW)
            && !state.is(BlockTags.SNOW)
            && !on.is(Blocks.FIRE)
            && !on.is(Blocks.SOUL_FIRE)) {
            int catches = Math.max(on.isAir() ? 0 : on.getFireSpreadSpeed(level, up, Direction.DOWN), state.getFireSpreadSpeed(level, ground, Direction.UP));
            float fuel;
            if (catches > 0) {
                fuel = Mth.clamp(catches / 30.0F, 0.3F, 1.0F);
            } else if (!state.is(Blocks.GRASS_BLOCK) && !state.is(Blocks.PODZOL) && !state.is(Blocks.MYCELIUM) && !state.is(Blocks.MOSS_BLOCK)) {
                if (!state.is(BlockTags.DIRT)) {
                    return 0.0F;
                }

                fuel = 0.12F;
            } else {
                fuel = 0.5F;
            }

            return level.isRainingAt(up) ? fuel * 0.15F : fuel;
        } else {
            return 0.0F;
        }
    }

    private static void spread(Level level, RandomSource r, GroundFires.Fire f, float fade) {
        GroundFires.Fire family = f.family();
        if (family.spreads > 0 && fires.size() + caught.size() < 40) {
            double reach = 1.4 + 1.3 * f.size + 0.8 * r.nextDouble();
            double a = r.nextFloat() < 0.55F ? Math.atan2(Wind.z, Wind.x) + r.nextGaussian() * 0.9 : r.nextDouble() * (float) (Math.PI * 2);
            double x = f.at.x + Math.cos(a) * reach;
            double z = f.at.z + Math.sin(a) * reach;
            if (!burnt.containsKey(column(Mth.floor(x), Mth.floor(z)))) {
                BlockPos ground = ground(level, x, f.at.y, z);
                if (ground != null) {
                    VoxelShape top = level.getBlockState(ground).getCollisionShape(level, ground);
                    Vec3 at = new Vec3(x, ground.getY() + top.max(Axis.Y), z);
                    if (!near(fires, at) && !near(caught, at)) {
                        float fuel = fuel(level, ground);
                        if (!(fuel <= 0.0F) && !(r.nextFloat() > fuel * (0.35F + 0.65F * fade))) {
                            family.spreads--;
                            float size = Mth.clamp(f.size * (0.65F + 0.25F * r.nextFloat()), 0.5F, 1.1F);
                            GroundFires.Fire lit = new GroundFires.Fire(at, size, Math.round((170 + r.nextInt(150)) * (0.55F + 0.6F * fuel)), family);
                            lit.hold = 0.5F;
                            caught.add(lit);
                            burnOut(lit);
                        }
                    }
                }
            }
        }
    }

    private static boolean near(List<GroundFires.Fire> these, Vec3 at) {
        for (GroundFires.Fire o : these) {
            double dx = o.at.x - at.x;
            double dz = o.at.z - at.z;
            if (dx * dx + dz * dz < 2.25 && Math.abs(o.at.y - at.y) < 3.0) {
                return true;
            }
        }

        return false;
    }

    static Vec3 settle(Level level, Vec3 at) {
        MutableBlockPos pos = BlockPos.containing(at).mutable();
        if (!level.isLoaded(pos)) {
            return at;
        } else {
            for (int i = 0; i < 64 && pos.getY() > level.getMinBuildHeight(); i++) {
                BlockPos below = pos.below();
                if (!level.getBlockState(below).getCollisionShape(level, below).isEmpty()) {
                    break;
                }

                pos.move(0, -1, 0);
            }

            return pos.getY() < at.y ? new Vec3(at.x, pos.getY(), at.z) : at;
        }
    }

    private static double surface(Level level, double x, double y, double z) {
        int top = Mth.floor(y);
        int bx = Mth.floor(x);
        int bz = Mth.floor(z);

        for (int k = 0; k < 4; k++) {
            UNDER.set(bx, top - k, bz);
            VoxelShape s = level.getBlockState(UNDER).getCollisionShape(level, UNDER);
            if (!s.isEmpty()) {
                double on = UNDER.getY() + s.max(Axis.Y);
                UNDER.move(0, 1, 0);
                return k == 0 && !level.getBlockState(UNDER).getCollisionShape(level, UNDER).isEmpty() ? Double.NaN : on;
            }
        }

        return Double.NaN;
    }

    private static void burn(Level level, RandomSource r, Vec3 at, float size, float fade) {
        if (!Double.isNaN(surface(level, at.x, at.y, at.z))) {
            float k = size * fade;
            double bed = 0.7 + 1.0 * size;
            float tall = (1.2F + 1.6F * size) * (0.4F + 0.6F * fade);

            for (float n = 0.9F + 1.4F * k; n > 0.0F && (!(n < 1.0F) || !(r.nextFloat() >= n)); n--) {
                double dx = Mth.clamp(r.nextGaussian() * 0.45, -1.0, 1.0);
                double dz = Mth.clamp(r.nextGaussian() * 0.45, -1.0, 1.0);
                double out = Math.min(1.0, Math.sqrt(dx * dx + dz * dz));
                double x = at.x + dx * bed;
                double z = at.z + dz * bed;
                double y = surface(level, x, at.y, z);
                if (!Double.isNaN(y)) {
                    float height = tall * (0.7F + 0.5F * r.nextFloat()) * (float)(1.0 - 0.5 * out);
                    FireParticles.tongue(x, y, z, height, Math.round((12 + r.nextInt(10)) * Mth.sqrt(height / 2.4F)), fade);
                }
            }

            if (r.nextFloat() < 0.8F * fade) {
                double a = r.nextDouble() * (float) (Math.PI * 2);
                double d = bed * (0.7 + 0.3 * r.nextDouble());
                double x = at.x + Math.cos(a) * d;
                double z = at.z + Math.sin(a) * d;
                double y = surface(level, x, at.y, z);
                if (!Double.isNaN(y)) {
                    FireParticles.tongue(x, y, z, tall * (0.25F + 0.2F * r.nextFloat()), 8 + r.nextInt(7), fade * 0.8F);
                }
            }

            if (r.nextFloat() < 0.25F * k) {
                level.addAlwaysVisibleParticle(
                    (ParticleOptions)ModParticles.FIREBALL.get(),
                    true,
                    at.x + r.nextGaussian() * bed * 0.25,
                    at.y + tall * 0.7,
                    at.z + r.nextGaussian() * bed * 0.25,
                    r.nextGaussian() * 0.012,
                    0.06 + r.nextDouble() * 0.05,
                    r.nextGaussian() * 0.012
                );
            }

            if (r.nextFloat() < 0.35F * fade) {
                PixelParticle e = PixelParticle.spawn(
                    PixelParticle.Kind.EMBER,
                    0,
                    at.x + r.nextGaussian() * bed * 0.4,
                    at.y + tall * 0.4,
                    at.z + r.nextGaussian() * bed * 0.4,
                    0.1F + 0.06F * r.nextFloat(),
                    40 + r.nextInt(50)
                );
                if (e != null) {
                    e.velocity(r.nextGaussian() * 0.03, 0.08 + r.nextDouble() * 0.08, r.nextGaussian() * 0.03);
                    e.keep = 0.95F;
                    e.rise = 0.003F;
                    e.windTake = 1.0F;
                    e.flow = 1.5F;
                    PixelBlasts.cinder(e, true, r.nextInt(3) == 0 ? 5 : 3);
                }
            }
        }
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != was) {
            fires.forEach(fx -> fx.out = true);
            fires.clear();
            blazing.clear();
            blazes.clear();
            burnt.clear();
            caught.clear();
            was = mc.level;
        }

        if (mc.level != null && !mc.isPaused()) {
            ticks++;
            if (ticks % 100L == 0L) {
                burnt.values().removeIf(t -> ticks - t > 2400L);
            }

            List<GroundFires.Blaze> swap = blazes;
            blazes = blazing;
            blazing = swap;
            blazing.clear();

            for (GroundFires.Blaze b : blazes) {
                SkyGlow.burn(b.at(), 0.4F + 0.6F * b.size());
                DynamicLights.glow(b.at().add(0.0, 1.0, 0.0), Math.round(10.0F + 4.0F * b.size()));
                BlastLight.fire(b.at(), 0.5F + 0.9F * b.size(), 0.6F + 0.4F * b.size(), (float)(b.at().x * 0.37 + b.at().z * 0.61));
            }

            Level level = mc.level;
            RandomSource r = level.random;
            Vec3 eye = ClientSounds.listener();
            Iterator<GroundFires.Fire> it = fires.iterator();

            while (it.hasNext()) {
                GroundFires.Fire f = it.next();
                if (++f.age >= f.life) {
                    f.out = true;
                    it.remove();
                } else {
                    if (f.age % 2 == 1) {
                        f.at = settle(level, f.at);
                    }

                    float fade = f.age < f.hold * f.life ? 1.0F : 1.0F - (f.age - f.hold * f.life) / ((1.0F - f.hold) * f.life);
                    if (f.from != null) {
                        fade *= Math.min(1.0F, 0.25F + 0.75F * f.age / 30.0F);
                    }

                    float k = f.size * fade;
                    f.burn = fade;
                    SkyGlow.burn(f.at, k);
                    if (f.age >= f.next) {
                        f.next = f.age + 25 + r.nextInt(25);
                        if (fade > 0.45F) {
                            spread(level, r, f, fade);
                        }
                    }

                    if (!(eye.distanceToSqr(f.at) > 409600.0)) {
                        DynamicLights.glow(f.at.add(0.0, 1.0, 0.0), Math.round(8.0F + 6.0F * fade));
                        BlastLight.fire(f.at, f.size, fade, f.phase);
                        burn(level, r, f.at, f.size, fade);
                        double spread = 0.8 + 1.1 * f.size;
                        if (f.from != null && ClientConfig.ownBlasts()) {
                            if (f.age % 4 == 0 && r.nextFloat() < 0.8F * fade) {
                                PixelBlasts.thread(
                                    f.at.add(r.nextGaussian() * 0.4, 1.0 + 1.2 * f.size * fade, r.nextGaussian() * 0.4), 1.6 + 1.4 * f.size, false
                                );
                            }
                        } else if (!ClientConfig.ownBlasts()) {
                            for (int i = 0; i < 1 + (r.nextFloat() < k * 0.6F ? 1 : 0); i++) {
                                Vec3 p = f.at.add(r.nextGaussian() * spread * 0.4, 0.8 + r.nextDouble() * 0.8, r.nextGaussian() * spread * 0.4);
                                level.addAlwaysVisibleParticle(
                                    (ParticleOptions)ModParticles.FIRE_SMOKE.get(),
                                    true,
                                    p.x,
                                    p.y,
                                    p.z,
                                    0.015 + r.nextGaussian() * 0.01,
                                    (0.25 + r.nextDouble() * 0.2) * (0.5 + 0.5 * fade),
                                    r.nextGaussian() * 0.01
                                );
                            }
                        }

                        if (r.nextInt(f.from == null ? 30 : 90) == 0 && eye.distanceToSqr(f.at) < 2304.0) {
                            level.playLocalSound(
                                f.at.x, f.at.y, f.at.z, SoundEvents.FIRE_AMBIENT, SoundSource.BLOCKS, 1.6F + k, 0.6F + r.nextFloat() * 0.3F, false
                            );
                        }
                    }
                }
            }

            fires.addAll(caught);
            caught.clear();
        }
    }

    private record Blaze(Vec3 at, float size) {
    }

    static final class Fire {
        Vec3 at;
        final float size;
        int life;
        int age;
        float burn;
        float hold = 0.55F;
        boolean out;
        final float phase = (float)(Math.random() * (float) (Math.PI * 2));
        @Nullable
        final GroundFires.Fire from;
        int spreads;
        int next = 40 + (int)(Math.random() * 25.0);

        Fire(Vec3 at, float size, int life) {
            this(at, size, life, null);
        }

        Fire(Vec3 at, float size, int life, @Nullable GroundFires.Fire from) {
            this.at = at;
            this.size = size;
            this.life = life;
            this.from = from;
        }

        GroundFires.Fire family() {
            return this.from == null ? this : this.from;
        }
    }
}
