package com.irondrone.client;


import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import com.irondrone.client.particle.PixelParticle;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

public final class PixelBlasts {
    private static final double SPARKS_SEEN = 256.0;
    private static final double BITS_SEEN = 160.0;
    private static final double COLUMN_SEEN = 640.0;
    private static final int MOST_SPOTS = 40;
    private static final int MOST_COLUMNS = 16;
    private static final int MOST_PALLS = 3;
    private static final double BIG = 1.8;
    private static final double AIR_BIG = 1.5;
    private static final double MISSILE_BIG = 2.3;
    private static final double MISSILE_FROM = 8.0;
    private static final double MISSILE_FULL = 13.0;
    private static final float LIT_FROM = 10.0F;
    private static final double LIT_CLOUD_BIG = 1.5;
    private static final double LIT_LIFT = 0.7;
    private static final double PALL_BURNS = 300.0;
    private static final double PALL_SEEN = 1024.0;
    private static final double PALLS_APART = 100.0;
    private static final List<PixelBlasts.Pending> pending = new ArrayList<>();
    private static final List<PixelBlasts.Pending> adding = new ArrayList<>();
    private static long ticks;
    private static final List<PixelBlasts.Spot> spots = new ArrayList<>();
    private static final int FIRE_REACH = 8;
    private static final List<PixelBlasts.Column> columns = new ArrayList<>();
    private static final int SPARKS = 25;
    private static final int EMBERS = 70;
    private static final int SHOCK = 30;
    private static final int STREAMERS = 4;
    private static final int FLUNG = 3;
    private static final double BALL_SMOKE = 0.75;
    private static final double LIT_HELD = 0.15;
    private static final double LIT_GOING = 2.4;
    private static final int MOST_LITS = 8;
    private static final List<PixelBlasts.Lit> lits = new ArrayList<>();
    private static final float HALO = 0.45F;
    private static final float HALO_WIDE = 0.22F;
    private static final int MOST_HALOS = 700;
    private static final List<PixelBlasts.Halo> halos = new ArrayList<>();
    private static final double SAG = 14.0;
    private static final int VENT_REACH = 14;
    private static final int VENT_CELLS = 1500;
    private static final Direction[] VENT_WAYS = new Direction[]{
        Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST, Direction.DOWN
    };
    private static final List<PixelBlasts.Pall> palls = new ArrayList<>();
    private static final int TRAIL_TICKS = 300;
    private static final int TRAIL_BUDGET = 7000;
    private static final int[] laid = new int[300];
    private static int laidSum;

    private static double missileBig(float power) {
        double t = Mth.clamp((power - 8.0) / 5.0, 0.0, 1.0);
        return 1.0 + 1.2999999999999998 * t * t * (3.0 - 2.0 * t);
    }

    private PixelBlasts() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> tick());
        WorldLeft.then(PixelBlasts::clear);
        NeoForge.EVENT_BUS.addListener((RenderLevelStageEvent event) -> {
            if (event.getStage() == Stage.AFTER_WEATHER) {
                renderHalos(event.getCamera(), event.getPartialTick().getGameTimeDeltaPartialTick(false));
                renderLits(event.getCamera(), event.getPartialTick().getGameTimeDeltaPartialTick(false));
            }
        });
    }

    private static void later(double seconds, Runnable run) {
        adding.add(new PixelBlasts.Pending(ticks + Math.max(0L, Math.round(seconds * 20.0)), run));
    }

    private static void clear() {
        pending.clear();
        adding.clear();
        spots.clear();
        columns.clear();
        palls.clear();
        lits.clear();
        halos.clear();
        Arrays.fill(laid, 0);
        laidSum = 0;
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            clear();
        } else if (!mc.isPaused()) {
            ticks++;
            int slot = (int)(ticks % 300L);
            laidSum = laidSum - laid[slot];
            laid[slot] = 0;
            pending.addAll(adding);
            adding.clear();
            Iterator<PixelBlasts.Pending> it = pending.iterator();

            while (it.hasNext()) {
                PixelBlasts.Pending p = it.next();
                if (p.tick() <= ticks) {
                    it.remove();
                    p.run().run();
                }
            }

            pending.addAll(adding);
            adding.clear();
            smoulder(mc.level);
            columns(mc.level);
            palls(mc.level);
            lits();
            halos.removeIf(h -> !h.p().isAlive() || ticks > h.until());
        }
    }

    private static double perTick(double blocksPerSecond) {
        return blocksPerSecond / 20.0;
    }

    private static float keep(double dragPerSecond) {
        return (float)Math.exp(-dragPerSecond / 20.0);
    }

    private static float accel(double blocksPerSecondSquared) {
        return (float)(blocksPerSecondSquared / 400.0);
    }

    private static int ticks(double seconds) {
        return Math.max(1, (int)Math.round(seconds * 20.0));
    }

    private static Vec3 unit(RandomSource r) {
        Vec3 v = new Vec3(r.nextGaussian(), r.nextGaussian(), r.nextGaussian());
        return v.lengthSqr() < 1.0E-6 ? new Vec3(0.0, 1.0, 0.0) : v.normalize();
    }

    private static int count(RandomSource r, double n) {
        int whole = (int)n;
        return r.nextDouble() < n - whole ? whole + 1 : whole;
    }

    @Nullable
    private static PixelParticle sprite(PixelParticle.Kind kind, RandomSource r, Vec3 at, double size, double seconds) {
        return PixelParticle.spawn(kind, r.nextInt(4), at.x, at.y, at.z, (float)size, ticks(seconds));
    }

    @Nullable
    private static PixelParticle puff(
        RandomSource r,
        Vec3 at,
        Vec3 v,
        double size,
        double grow,
        double seconds,
        float red,
        float green,
        float blue,
        double drag,
        double lift,
        double cool,
        double sink,
        double take,
        double flow,
        double swell
    ) {
        return puff(r, at, v, size, grow, seconds, red, green, blue, drag, lift, cool, sink, take, flow, swell, false);
    }

    @Nullable
    private static PixelParticle puff(
        RandomSource r,
        Vec3 at,
        Vec3 v,
        double size,
        double grow,
        double seconds,
        float red,
        float green,
        float blue,
        double drag,
        double lift,
        double cool,
        double sink,
        double take,
        double flow,
        double swell,
        boolean soft
    ) {
        PixelParticle p = PixelParticle.spawn(PixelParticle.Kind.SMOKE, (soft ? 4 : 0) + r.nextInt(4), at.x, at.y, at.z, (float)size, ticks(seconds));
        if (p != null) {
            p.tint(red, green, blue);
            p.velocity(perTick(v.x), perTick(v.y), perTick(v.z));
            p.grow = (float)grow;
            p.keep = keep(drag);
            p.buoy = accel(lift);
            p.cool = ticks(cool);
            p.gravity = accel(sink);
            p.windTake = (float)take;
            p.flow = (float)flow;
            p.swell = ticks(swell);
        }

        return p;
    }

    public static void ground(Level level, Vec3 c, float power, @Nullable BlockState ground, boolean lingering, float detail, boolean plume) {
        if (ClientConfig.ownBlasts()) {
            RandomSource r = RandomSource.create();
            double big = missileBig(power);
            double k0 = Math.sqrt(power / 15.0) * 1.8;
            double k = k0 * big;
            double ek = k0 * Math.sqrt(big);
            double q = 0.5 + 0.5 * detail;
            double seen = ClientSounds.listener().distanceTo(c);
            boolean lit = power >= 10.0F || lingering;
            if (lit) {
                litCloud(r, c, k0 * Math.min(big, 1.5), q);
                if (seen < 256.0) {
                    Vec3 from = c.add(0.0, 1.5 * ek, 0.0);
                    int thrown = (int)Math.round(25.0 * q);

                    for (int i = 0; i < 3; i++) {
                        int n = (thrown + i) / 3;
                        later(0.1 * i, () -> sparks(r, from, ek, n, 0.7, 0.3, 14.0, 30.0, 9.0, 0.8, 1.7));
                    }

                    sparkCloud(r, c, ek, k0 * Math.min(big, 1.5), q);
                }
            } else {
                ball(r, c, k, q, seen);
            }

            hitExtras(r, c, k, q, seen, ground, power, lit);
            if (!lit) {
                burstSmoke(r, c, k, q, lingering, 0.75, 1.5 * k);
            }

            if (lingering) {
                RandomSource fate = RandomSource.create(BlockPos.containing(c).asLong() * 31L + Float.floatToIntBits(power));
                if (plume && power >= 4.0F && fate.nextDouble() < 0.2 + 0.3 * Math.min(1.0, power / 20.0) && !pallNear(c)) {
                    pall(fate, c, power, Mth.clamp(k0, 0.9, 1.8), q, GroundFires.justLit(c), lit ? 2.55 : 0.0);
                } else if (power >= 3.0F) {
                    column(c, k0 / 1.8, 20.0 + 25.0 * Math.min(1.0, power / 15.0), q, lit ? 2.55 : 0.0);
                }
            }

            if (seen < 160.0 && ground != null && !ground.isAir()) {
                BlockParticleOption earth = new BlockParticleOption(ParticleTypes.BLOCK, ground);

                for (int i = count(r, 34.0 * q); i > 0; i--) {
                    double az = r.nextDouble() * Math.PI * 2.0;
                    double el = Math.toRadians(25.0 + 55.0 * r.nextDouble());
                    double sp = (9.0 + 13.0 * r.nextDouble()) * ek;
                    double var10003 = c.y + 0.6;
                    Particle p = Minecraft.getInstance().particleEngine.createParticle(earth, c.x, var10003, c.z, 0.0, 0.0, 0.0);
                    if (p != null) {
                        p.setParticleSpeed(perTick(Math.cos(el) * Math.cos(az) * sp), perTick(Math.sin(el) * sp), perTick(Math.cos(el) * Math.sin(az) * sp));
                        p.scale(3.0F + 2.5F * r.nextFloat());
                        p.setLifetime(60 + r.nextInt(30));
                    }
                }
            }
        }
    }

    private static Vec3 unit(RandomSource r, double up, double lift) {
        Vec3 d = unit(r);
        d = new Vec3(d.x, Math.abs(d.y) * up + lift, d.z);
        return d.lengthSqr() < 1.0E-6 ? new Vec3(0.0, 1.0, 0.0) : d.normalize();
    }

    private static void fire(RandomSource r, Vec3 at, Vec3 v, double size, double grow, double life, double born, double drag, double lift) {
        later(born, () -> {
            PixelParticle p = sprite(PixelParticle.Kind.FIRE, r, at, size, life);
            if (p != null) {
                p.velocity(perTick(v.x), perTick(v.y), perTick(v.z));
                p.grow = (float)grow;
                p.keep = keep(drag);
                if (lift >= 0.0) {
                    p.rise = accel(lift);
                } else {
                    p.gravity = accel(-lift);
                }
            }
        });
    }

    private static void sparks(RandomSource r, Vec3 at, double k, int n, double up, double lift, double lo, double hi, double fall, double l0, double l1) {
        for (int i = 0; i < n; i++) {
            Vec3 d = unit(r, up, lift);
            PixelParticle p = sprite(PixelParticle.Kind.SPARK, r, at, 0.11 + 0.05 * r.nextDouble(), l0 + (l1 - l0) * r.nextDouble());
            if (p != null) {
                Vec3 v = d.scale((lo + (hi - lo) * r.nextDouble()) * Math.max(0.6, k));
                p.velocity(perTick(v.x), perTick(v.y), perTick(v.z));
                p.keep = keep(1.5);
                p.gravity = accel(fall);
                glitter(r, p);
                p.kindle = 5.6F;
            }
        }
    }

    private static void ball(RandomSource r, Vec3 c, double k, double q, double seen) {
        Vec3 base = c.add(0.0, 0.8 * k, 0.0);

        for (int i = count(r, 8.0 * q); i > 0; i--) {
            glow(
                r,
                base.add(r.nextGaussian() * 0.5 * k, r.nextDouble() * 0.6 * k, r.nextGaussian() * 0.5 * k),
                new Vec3(r.nextGaussian() * 1.5, 3.0 + 3.0 * r.nextDouble(), r.nextGaussian() * 1.5).scale(k),
                (3.2 + 1.4 * r.nextDouble()) * k,
                2.5 * k,
                1.1 + 0.5 * r.nextDouble(),
                0.0,
                2.5,
                2.5 * k,
                1.0F
            );
        }

        for (int i = count(r, 22.0 * q); i > 0; i--) {
            Vec3 d = unit(r, 0.8, 0.3);
            glow(
                r,
                base.add(d.scale(0.6 * k)),
                d.scale((5.0 + 5.0 * r.nextDouble()) * k),
                (3.0 + 1.5 * r.nextDouble()) * k,
                (3.0 + 1.5 * r.nextDouble()) * k,
                1.4 + r.nextDouble(),
                0.04 * r.nextDouble(),
                2.0,
                (3.0 + 2.0 * r.nextDouble()) * k,
                1.0F
            );
        }

        for (int i = count(r, 6.0 * q); i > 0; i--) {
            glow(
                r,
                c.add(r.nextGaussian() * 0.4 * k, (0.3 + 0.8 * r.nextDouble()) * k, r.nextGaussian() * 0.4 * k),
                new Vec3(0.0, (1.0 + 2.0 * r.nextDouble()) * k, 0.0),
                (2.0 + r.nextDouble()) * k,
                1.2 * k,
                2.4 + r.nextDouble(),
                0.1 + 0.2 * r.nextDouble(),
                1.5,
                0.5 * k,
                0.55F
            );
        }

        BlastFlash.heart(c.add(0.0, 1.1 * k, 0.0), k);
        if (seen < 256.0) {
            sparks(r, c.add(0.0, 1.5 * k, 0.0), k, (int)Math.round(25.0 * q), 0.7, 0.3, 14.0, 30.0, 9.0, 0.5, 1.2);
            sparkCloud(r, c, k, 0.9 * k, q);
        }
    }

    private static void litCloud(RandomSource r, Vec3 c, double k, double q) {
        litCloud(r, c, k, q, false);
    }

    private static void litCloud(RandomSource r, Vec3 c, double k, double q, boolean air) {
        double sk = Math.sqrt(k);
        Vec3[] heads = new Vec3[]{unit(r), unit(r), unit(r), unit(r)};
        if (lits.size() >= 8) {
            for (PixelBlasts.LitPuff l : lits.remove(0).puffs) {
                l.p().lit = 0.0F;
            }
        }

        PixelBlasts.Lit lit = new PixelBlasts.Lit(k);

        for (int i = count(r, 90.0 * q * Math.min(1.0, 0.35 + 0.65 * k / 2.7)); i > 0; i--) {
            double az = r.nextDouble() * Math.PI * 2.0;
            double up = 0.2 + 0.8 * Math.pow(r.nextDouble(), 0.6);
            double out = Math.sqrt(1.0 - up * up);
            Vec3 d = air ? unit(r) : new Vec3(Math.cos(az) * out, up, Math.sin(az) * out);
            double u = r.nextDouble();
            double size = (3.0 + 1.8 * r.nextDouble()) * k;
            double far = 1.0;
            if (air) {
                double near = 0.0;

                for (Vec3 h : heads) {
                    near = Math.max(near, d.dot(h));
                }

                far = 0.75 + 0.6 * near * near * near * near;
            }

            float g = 0.08F + 0.06F * r.nextFloat();
            PixelParticle p = puff(
                r,
                c.add(d.scale(0.4 * k)).add(0.0, air ? 0.0 : 0.5 * k, 0.0),
                d.scale((0.15 + 0.85 * u) * 11.5 * k * far),
                size,
                size * (0.9 + 0.5 * r.nextDouble()),
                6.0 + 1.5 * r.nextDouble(),
                g,
                g * 0.97F,
                g * 0.94F,
                3.2,
                (2.2 + 3.6 * r.nextDouble()) * sk * (air ? 0.3 : 0.7),
                5.0,
                0.0,
                0.5,
                0.6,
                2.2,
                true
            );
            if (p != null) {
                if (!air) {
                    p.floor = c.y;
                }

                p.fadeIn = 1.0F;
                p.pale(0.3F, 0.29F, 0.29F, ticks(3.0)).see(0.94F, 0.3F, 0.5F).lifelike();
                lit.puffs.add(new PixelBlasts.LitPuff(p, (float)(1.0 - u)));
            }
        }

        if (!lit.puffs.isEmpty()) {
            lits.add(lit);
            shine(lit, 1.0F);
        }
    }

    private static void lits() {
        Iterator<PixelBlasts.Lit> it = lits.iterator();

        while (it.hasNext()) {
            PixelBlasts.Lit lit = it.next();
            float level = litLevel((float)(ticks - lit.start));
            lit.puffs.removeIf(lx -> !lx.p().isAlive());
            if (!(level <= 0.0F) && !lit.puffs.isEmpty()) {
                shine(lit, level);
            } else {
                for (PixelBlasts.LitPuff l : lit.puffs) {
                    l.p().lit = 0.0F;
                }

                it.remove();
            }
        }
    }

    private static float litLevel(float age) {
        double f = Math.max(0.0, age / 20.0 - 0.15) / 2.4;
        return 1.0F - (float)(f >= 1.0 ? 1.0 : f * f * (3.0 - 2.0 * f));
    }

    private static void renderLits(Camera camera, float partial) {
        Minecraft mc = Minecraft.getInstance();
        if (!lits.isEmpty() && mc.level != null && Glows.ready()) {
            Vec3 cam = camera.getPosition();
            Vec3 left = new Vec3(camera.getLeftVector());
            Vec3 up = new Vec3(camera.getUpVector());
            float dusk = 0.35F + 0.65F * SkyGlow.night(partial);
            Matrix4f m = Glows.view(camera);
            BufferSource buffers = mc.renderBuffers().bufferSource();
            VertexConsumer vc = AfterShaders.buffer(buffers, Glows.WORLD);

            for (PixelBlasts.Lit lit : lits) {
                float level = litLevel((float)(ticks - lit.start) + partial);
                if (!(level <= 0.01F) && !(lit.width <= 0.0)) {
                    Vec3 p = lit.heart.subtract(cam);
                    double r = lit.spread + 0.5 * lit.width;
                    float wide = level * 0.6F;
                    Glows.oval(
                        vc,
                        m,
                        p,
                        left.scale(r * 2.2),
                        up.scale(r * 1.9),
                        hot255(wide, 0),
                        hot255(wide, 1),
                        hot255(wide, 2),
                        Math.min(1.0F, 0.22F * level * dusk)
                    );
                    Glows.oval(
                        vc,
                        m,
                        p,
                        left.scale(r * 1.15),
                        up.scale(r * 1.1),
                        hot255(level, 0),
                        hot255(level, 1),
                        hot255(level, 2),
                        Math.min(1.0F, 0.45F * level * dusk)
                    );
                }
            }

            AfterShaders.endBatch(buffers, Glows.WORLD);
        }
    }

    private static int hot255(float heat, int channel) {
        return Math.round(255.0F * PixelParticle.hot(heat, channel));
    }

    private static void shine(PixelBlasts.Lit lit, float level) {
        double wx = 0.0;
        double wy = 0.0;
        double wz = 0.0;
        double w = 0.0;
        double mx = 0.0;
        double my = 0.0;
        double mz = 0.0;
        int n = lit.puffs.size();
        Vec3[] at = new Vec3[n];

        for (int i = 0; i < n; i++) {
            PixelBlasts.LitPuff l = lit.puffs.get(i);
            Vec3 a = at[i] = l.p().at();
            double wi = l.core() * l.core() + 0.001;
            wx += a.x * wi;
            wy += a.y * wi;
            wz += a.z * wi;
            w += wi;
            mx += a.x;
            my += a.y;
            mz += a.z;
        }

        Vec3 heart = new Vec3(wx / w, wy / w, wz / w);
        Vec3 mean = new Vec3(mx / n, my / n, mz / n);
        double spread = 0.0;

        for (Vec3 a : at) {
            spread += a.distanceToSqr(mean);
        }

        double reach = 1.3 * Math.sqrt(spread / n) + 0.4 * lit.k;
        double wide = 0.0;

        for (PixelBlasts.LitPuff l : lit.puffs) {
            l.p().light(heart, level, reach);
            wide += l.p().width();
        }

        lit.heart = heart;
        lit.spread = Math.sqrt(spread / n);
        lit.width = wide / n;
    }

    private static void glow(RandomSource r, Vec3 at, Vec3 v, double size, double grow, double life, double born, double drag, double lift, float cools) {
        later(born, () -> {
            PixelParticle p = sprite(PixelParticle.Kind.GLOW, r, at, size, life);
            if (p != null) {
                p.velocity(perTick(v.x), perTick(v.y), perTick(v.z));
                p.grow = (float)grow;
                p.keep = keep(drag);
                p.rise = accel(lift);
                p.cools = cools;
            }
        });
    }

    private static void sparkCloud(RandomSource r, Vec3 c, double k, double cloud, double q) {
        for (int i = count(r, 70.0 * q); i > 0; i--) {
            Vec3 d = unit(r, 0.9, 0.35);
            double born = r.nextFloat() < 0.7F ? 0.05 + 0.95 * Math.pow(r.nextDouble(), 1.3) : 1.0 + 1.6 * r.nextDouble();
            double face = (1.2 + 3.1 * (1.0 - Math.exp(-3.2 * born))) * (0.95 + 0.2 * r.nextDouble()) * cloud;
            Vec3 at = c.add(d.scale(face)).add(0.0, 0.5 * cloud, 0.0);
            Vec3 v = d.scale((4.0 + 9.0 * r.nextDouble()) * k);
            double size = 0.08 + 0.06 * r.nextDouble();
            double life = 1.8 + 3.0 * r.nextDouble();
            boolean falls = r.nextFloat() < 0.55F;
            later(born, () -> {
                PixelParticle p = sprite(PixelParticle.Kind.EMBER, r, at, size, life);
                if (p != null) {
                    p.velocity(perTick(v.x), perTick(v.y), perTick(v.z));
                    p.keep = keep(1.4);
                    if (falls) {
                        p.gravity = accel(2.0);
                    } else {
                        p.rise = accel(0.35);
                    }

                    p.windTake = 0.6F;
                    glitter(r, p);
                    p.glints = p.size > 0.2F;
                }
            });
        }
    }

    private static void glitter(RandomSource r, PixelParticle p) {
        p.flow = 1.0F;
        cinder(r, p, true);
    }

    public static void cinder(RandomSource r, PixelParticle p, boolean tailed) {
        float u = r.nextFloat();
        cinder(p, tailed, u < 0.25F ? 7 : (u < 0.8F ? 5 : 3));
    }

    public static void cinder(PixelParticle p, boolean tailed, int across) {
        p.point = true;
        p.cinder = true;
        p.tailed = tailed;
        p.kindle = 3.2F;
        p.size = across / 16.0F;
        if (halos.size() < 700) {
            halos.add(new PixelBlasts.Halo(p, ticks + p.getLifetime() + 2L));
        }
    }

    private static void renderHalos(Camera camera, float partial) {
        Minecraft mc = Minecraft.getInstance();
        if (!halos.isEmpty() && mc.level != null && Glows.ready()) {
            Vec3 cam = camera.getPosition();
            Vec3 left = new Vec3(camera.getLeftVector());
            Vec3 up = new Vec3(camera.getUpVector());
            float bright = Mth.lerp(SkyGlow.night(partial), 0.42F, 0.7F);
            Matrix4f m = Glows.view(camera);
            BufferSource buffers = mc.renderBuffers().bufferSource();
            VertexConsumer vc = AfterShaders.buffer(buffers, Glows.WORLD);

            for (PixelBlasts.Halo h : halos) {
                Vec3 at = h.p().at(partial).subtract(cam).scale(0.99);
                float flare = h.p().flare(partial);
                float a = bright * h.p().halo(partial) * (1.0F + 0.9F * flare);
                double half = Math.max(0.2 + 1.5 * h.p().size, 0.009 * at.length()) * (1.0 + 0.8 * flare);
                Glows.oval(vc, m, at, left.scale(2.1 * half), up.scale(2.1 * half), 255, 92, 15, 0.45F * a);
                Glows.oval(vc, m, at, left.scale(half), up.scale(half), 255, 122, 31, 0.8F * a);
            }

            AfterShaders.endBatch(buffers, Glows.WORLD);
        }
    }

    private static void airGlitter(RandomSource r, Vec3 c, double s, Vec3 way, int n) {
        for (int i = 0; i < n; i++) {
            Vec3 at = c.add(unit(r).scale(r.nextDouble() * 1.2 * s));
            Vec3 v = unit(r).scale((2.0 + 8.0 * r.nextDouble()) * s).add(way.scale(0.15));
            double size = 0.08 + 0.06 * r.nextDouble();
            double life = 1.5 + 2.5 * r.nextDouble();
            later(0.05 + 0.6 * r.nextDouble(), () -> {
                PixelParticle p = sprite(PixelParticle.Kind.SPARK, r, at, size, life);
                if (p != null) {
                    p.velocity(perTick(v.x), perTick(v.y), perTick(v.z));
                    p.keep = keep(1.6);
                    p.gravity = accel(1.5);
                    p.windTake = 0.6F;
                    glitter(r, p);
                    p.glints = p.size > 0.2F;
                }
            });
        }
    }

    private static void fountain(RandomSource r, Vec3 c, double k, double q, double seen) {
        PixelParticle.spawn(PixelParticle.Kind.FLASH, 0, c.x, c.y + 2.5 * k, c.z, (float)(9.0 * k), 4);

        for (int i = count(r, 42.0 * q); i > 0; i--) {
            double az = r.nextDouble() * Math.PI * 2.0;
            double el = Math.toRadians(76.0 + 13.0 * r.nextDouble());
            double sp = (12.0 + 16.0 * r.nextDouble()) * k;
            Vec3 v = new Vec3(Math.cos(el) * Math.cos(az), Math.sin(el), Math.cos(el) * Math.sin(az)).scale(sp);
            fire(
                r,
                c.add(r.nextGaussian() * 0.4 * k, 0.8 * k, r.nextGaussian() * 0.4 * k),
                v,
                (2.0 + 1.6 * r.nextDouble()) * k,
                1.6 * k,
                0.8 + 0.7 * r.nextDouble(),
                0.12 * r.nextDouble(),
                2.6,
                -4.0
            );
        }

        for (int i = count(r, 12.0 * q); i > 0; i--) {
            Vec3 d = unit(r, 0.3, 0.1);
            fire(
                r,
                c.add(d.scale(k)).add(0.0, 0.9 * k, 0.0),
                d.scale((5.0 + 5.0 * r.nextDouble()) * k),
                (2.4 + 1.2 * r.nextDouble()) * k,
                1.5 * k,
                0.6 + 0.4 * r.nextDouble(),
                0.0,
                5.0,
                0.0
            );
        }

        if (seen < 256.0) {
            sparks(r, c.add(0.0, 1.5 * k, 0.0), k, (int)Math.round(110.0 * q), 1.0, 2.6, 22.0, 42.0, 11.0, 1.2, 2.4);
            embers(r, c, k, q, 30, 1.2);
        }
    }

    private static void dome(RandomSource r, Vec3 c, double k, double q, double seen) {
        PixelParticle.spawn(PixelParticle.Kind.FLASH, 0, c.x, c.y + 1.6 * k, c.z, (float)(19.0 * k), 5);

        for (int i = count(r, 44.0 * q); i > 0; i--) {
            Vec3 d = unit(r, 0.45, 0.08);
            fire(
                r,
                c.add(d.scale(0.6 * k)).add(0.0, 0.9 * k, 0.0),
                d.scale((32.0 + 14.0 * r.nextDouble()) * k),
                (2.6 + 1.6 * r.nextDouble()) * k,
                2.8 * k,
                0.45 + 0.35 * r.nextDouble(),
                0.0,
                8.0,
                0.0
            );
        }

        for (int i = count(r, 10.0 * q); i > 0; i--) {
            Vec3 d = unit(r, 0.8, 0.3);
            fire(
                r,
                c.add(d.scale(0.8 * k)).add(0.0, 1.2 * k, 0.0),
                d.scale((4.0 + 4.0 * r.nextDouble()) * k),
                (3.4 + 1.2 * r.nextDouble()) * k,
                2.0 * k,
                0.7 + 0.3 * r.nextDouble(),
                0.05,
                5.0,
                3.0 * k
            );
        }

        if (seen < 256.0) {
            sparks(r, c.add(0.0, k, 0.0), k, (int)Math.round(120.0 * q), 0.25, 0.05, 30.0, 55.0, 10.0, 0.3, 0.7);
            embers(r, c, k, q, 60, 4.0);
        }
    }

    private static void embers(RandomSource r, Vec3 c, double k, double q, int n, double spread) {
        for (int i = count(r, n * q); i > 0; i--) {
            Vec3 at = c.add(r.nextGaussian() * spread * k, (1.0 + 3.5 * r.nextDouble()) * k, r.nextGaussian() * spread * k);
            Vec3 v = new Vec3(r.nextGaussian() * 2.5, 2.5 + 5.0 * r.nextDouble(), r.nextGaussian() * 2.5);
            double size = 0.14 + 0.06 * r.nextDouble();
            double life = 1.8 + 3.0 * r.nextDouble();
            later(0.15 + 0.7 * r.nextDouble(), () -> {
                PixelParticle p = sprite(PixelParticle.Kind.EMBER, r, at, size, life);
                if (p != null) {
                    p.velocity(perTick(v.x), perTick(v.y), perTick(v.z));
                    p.keep = keep(1.0);
                    p.rise = accel(0.6);
                    p.windTake = 1.0F;
                }
            });
        }
    }

    private static void flash(Vec3 at, double size) {
        PixelParticle.spawn(PixelParticle.Kind.FLASH, 0, at.x, at.y, at.z, (float)size, 4);
    }

    private static void fireballs(RandomSource r, Vec3 c, double k, double q) {
        for (int i = count(r, 10.0 * q); i > 0; i--) {
            Vec3 d = unit(r);
            d = new Vec3(d.x, Math.abs(d.y) * 0.9 + 0.25, d.z).normalize();
            PixelParticle p = sprite(
                PixelParticle.Kind.FIRE, r, c.add(d.scale(0.5 * k)).add(0.0, 1.2 * k, 0.0), (1.8 + 1.4 * r.nextDouble()) * k, 0.35 + 0.25 * r.nextDouble()
            );
            if (p != null) {
                Vec3 v = d.scale((12.0 + 14.0 * r.nextDouble()) * k);
                p.velocity(perTick(v.x), perTick(v.y), perTick(v.z));
                p.grow = (float)(1.6 * k);
                p.keep = keep(8.0);
            }
        }

        for (int ix = count(r, 24.0 * q); ix > 0; ix--) {
            Vec3 d = unit(r);
            d = new Vec3(d.x, Math.abs(d.y) * 0.9 + 0.3, d.z).normalize();
            double core = r.nextDouble();
            Vec3 at = c.add(d.scale((0.3 + 1.3 * r.nextDouble()) * k)).add(0.0, 1.2 * k, 0.0);
            PixelParticle p = sprite(PixelParticle.Kind.FIRE, r, at, (2.8 + 2.2 * r.nextDouble()) * k, 0.9 + 0.6 * r.nextDouble() + 0.3 * core);
            if (p != null) {
                Vec3 v = d.scale((5.0 + 12.0 * (1.0 - core)) * k);
                p.velocity(perTick(v.x), perTick(v.y), perTick(v.z));
                p.grow = (float)(1.4 * k);
                p.keep = keep(6.0);
                p.rise = accel(3.5 * k);
            }
        }

        for (int ixx = count(r, 9.0 * q); ixx > 0; ixx--) {
            double dx = r.nextGaussian() * 0.5;
            double dz = r.nextGaussian() * 0.5;
            Vec3 at = c.add(dx * k, (1.6 + 1.6 * r.nextDouble()) * k, dz * k);
            Vec3 v = new Vec3(dx * 2.0, 6.5 + 2.5 * r.nextDouble(), dz * 2.0).scale(k);
            double size = (3.0 + 1.4 * r.nextDouble()) * k;
            double life = 1.5 + 0.9 * r.nextDouble();
            later(0.1 + 0.3 * r.nextDouble(), () -> {
                PixelParticle p = sprite(PixelParticle.Kind.FIRE, r, at, size, life);
                if (p != null) {
                    p.velocity(perTick(v.x), perTick(v.y), perTick(v.z));
                    p.grow = (float)(2.0 * k);
                    p.keep = keep(1.3);
                    p.rise = accel(2.0 * k);
                }
            });
        }
    }

    private static void streamers(RandomSource r, Vec3 at, double k, int n) {
        for (int i = 0; i < n; i++) {
            double az = r.nextDouble() * Math.PI * 2.0;
            double el = Math.toRadians(28.0 + 50.0 * r.nextDouble());
            double sp = (16.0 + 12.0 * r.nextDouble()) * Math.max(0.6, k);
            double seconds = 1.5 + r.nextDouble();
            PixelParticle p = sprite(PixelParticle.Kind.SPARK, r, at, 0.24, seconds);
            if (p != null) {
                p.velocity(perTick(Math.cos(el) * Math.cos(az) * sp), perTick(Math.sin(el) * sp), perTick(Math.cos(el) * Math.sin(az) * sp));
                p.keep = keep(0.45);
                p.gravity = accel(17.0);
                p.sparkle = ticks(seconds);
                p.collides();
                cinder(p, true, 7);
                p.kindle = 9.0F;
            }
        }
    }

    private static void burstSmoke(RandomSource r, Vec3 c, double k, double q, boolean black) {
        burstSmoke(r, c, k, q, black, 0.0, 0.0);
    }

    private static void burstSmoke(RandomSource r, Vec3 c, double k, double q, boolean black, double delay, double higher) {
        for (int i = count(r, (black ? 55 : 34) * q); i > 0; i--) {
            Vec3 u = unit(r);
            Vec3 d = new Vec3(u.x, Math.abs(u.y) * 0.6 + 0.3, u.z).normalize();
            double rise = Math.pow(r.nextDouble(), 1.5);
            double sk = Math.sqrt(k);
            double born = delay + 0.1 + 0.25 * r.nextDouble();
            Vec3 at = c.add(d.scale((0.4 + 1.2 * r.nextDouble()) * k)).add(0.0, (0.6 + 1.2 * rise) * k + higher, 0.0);
            Vec3 v = d.scale((2.5 + 2.5 * r.nextDouble()) * sk).add(0.0, (1.5 + 3.0 * rise) * sk, 0.0);
            double size = (3.0 + r.nextDouble()) * k;
            double grow = (6.5 + 2.0 * r.nextDouble()) * k;
            double life = black ? 5.0 + 2.0 * r.nextDouble() : 3.5 + 1.5 * r.nextDouble();
            float g = black ? 0.07F + 0.05F * r.nextFloat() : 0.26F + 0.08F * r.nextFloat();
            later(
                born,
                () -> {
                    PixelParticle p = puff(
                        r, at, v, size, grow, life, g, g * 0.97F, g * 0.94F, 1.4, (black ? 0.4 + 1.6 * rise : 0.3 + 0.9 * rise) * sk, 6.0, 0.0, 0.5, 0.6, 4.0
                    );
                    if (p != null) {
                        p.heat = 0.6F;
                        p.floor = c.y;
                        p.fadeIn = 5.0F;
                        if (black) {
                            p.pale(0.3F, 0.29F, 0.29F, ticks(3.0)).see(0.95F, 0.3F, 0.45F).lifelike();
                        } else {
                            p.pale(0.5F, 0.48F, 0.45F, ticks(2.0)).see(0.88F, 0.5F, 0.4F).lifelike();
                        }
                    }
                }
            );
        }
    }

    private static void earth(RandomSource r, Vec3 c, double k, double q, float[] dust) {
        float m = (dust[0] + dust[1] + dust[2]) / 3.0F;

        for (int i = count(r, 20.0 * q); i > 0; i--) {
            double az = r.nextDouble() * Math.PI * 2.0;
            double el = Math.toRadians(62.0 + 24.0 * r.nextDouble());
            double sp = (10.0 + 6.0 * r.nextDouble()) * k;
            float g = 0.5F + 0.15F * r.nextFloat();
            Vec3 v = new Vec3(Math.cos(el) * Math.cos(az), Math.sin(el), Math.cos(el) * Math.sin(az)).scale(sp);
            PixelParticle p = puff(
                r,
                c.add(r.nextGaussian() * 0.5, 0.8, r.nextGaussian() * 0.5),
                v,
                (2.0 + 0.8 * r.nextDouble()) * k,
                (4.0 + 1.5 * r.nextDouble()) * k,
                11.0 + 3.0 * r.nextDouble(),
                dust[0] * g,
                dust[1] * g * 0.93F,
                dust[2] * g * 0.84F,
                1.6,
                0.0,
                3.0,
                4.5,
                0.4,
                0.4,
                2.5
            );
            if (p != null) {
                p.floor = c.y;
                p.pale(Mth.lerp(0.5F, dust[0], m) * 0.85F, Mth.lerp(0.5F, dust[1], m) * 0.85F, Mth.lerp(0.5F, dust[2], m) * 0.85F, ticks(4.0))
                    .see(0.9F, 0.6F, 0.45F)
                    .lifelike();
            }
        }
    }

    private static void surge(RandomSource r, Vec3 c, double k, double q, float[] dust) {
        float m = (dust[0] + dust[1] + dust[2]) / 3.0F;

        for (int i = count(r, 30.0 * q); i > 0; i--) {
            double a = r.nextDouble() * Math.PI * 2.0;
            double sp = (5.0 + 6.0 * r.nextDouble()) * k;
            float g = (0.8F + 0.15F * r.nextFloat()) * 0.9F;
            PixelParticle p = puff(
                r,
                c.add(Math.cos(a) * 1.5, 0.8 + 0.5 * r.nextDouble(), Math.sin(a) * 1.5),
                new Vec3(Math.cos(a) * sp, 0.8, Math.sin(a) * sp),
                (2.2 + 0.8 * r.nextDouble()) * k,
                (4.5 + 1.5 * r.nextDouble()) * k,
                12.0 + 4.0 * r.nextDouble(),
                Mth.lerp(0.5F, dust[0], m) * g,
                Mth.lerp(0.5F, dust[1], m) * g,
                Mth.lerp(0.5F, dust[2], m) * g,
                2.2,
                0.25,
                8.0,
                0.0,
                0.45,
                0.4,
                3.0
            );
            if (p != null) {
                p.floor = c.y;
                p.see(0.75F, 0.6F, 0.45F).lifelike();
            }
        }
    }

    public static void collapse(Vec3 foot, double hx, double hz, double fail, double height, @Nullable BlockState state) {
        if (ClientConfig.ownBlasts() && !(ClientSounds.listener().distanceTo(foot) > 640.0)) {
            float[] dust = dust(state);
            double k = Mth.clamp(Math.sqrt(hx * hz) / 7.0, 0.8, 2.0);
            double down = Math.sqrt(2.0 * fail / 14.0);
            double gone = Math.sqrt(2.0 * height / 14.0) + 0.4;

            for (double t = 0.1; t < gone; t += 0.15) {
                double front = Math.max(0.0, fail - 7.0 * t * t);
                later(t, () -> crushed(RandomSource.create(), foot, hx, hz, front, k, dust));
            }

            later(down, () -> rolledOut(RandomSource.create(), foot, hx, hz, k, dust));
            later(down + 0.3, () -> billow(RandomSource.create(), foot, hx, hz, k, dust));
        }
    }

    private static void crushed(RandomSource r, Vec3 foot, double hx, double hz, double front, double k, float[] dust) {
        boolean low = front < 1.5;

        for (int i = 0; i < 7; i++) {
            Vec3[] e = edge(r, foot, hx, hz);
            float g = 0.75F + 0.2F * r.nextFloat();
            Vec3 at = e[0].add(0.0, low ? 0.6 + 1.5 * r.nextDouble() : front + r.nextGaussian(), 0.0);
            Vec3 v = e[1].scale((low ? 4 : 3) + 3.0 * r.nextDouble()).add(r.nextGaussian() * 0.6, low ? 0.6 : -0.4, r.nextGaussian() * 0.6);
            PixelParticle p = puff(
                r,
                at,
                v,
                (1.5 + 0.8 * r.nextDouble()) * k,
                (3.5 + 1.5 * r.nextDouble()) * k,
                10.0 + 5.0 * r.nextDouble(),
                dust[0] * g,
                dust[1] * g,
                dust[2] * g,
                1.6,
                0.1,
                3.0,
                low ? 0.0 : 0.3,
                0.5,
                0.4,
                2.5
            );
            if (p != null) {
                p.floor = foot.y;
                p.see(0.8F, 0.6F, 0.45F).lifelike();
            }
        }
    }

    private static void rolledOut(RandomSource r, Vec3 foot, double hx, double hz, double k, float[] dust) {
        float m = (dust[0] + dust[1] + dust[2]) / 3.0F;

        for (int i = 0; i < 50; i++) {
            Vec3[] e = edge(r, foot, hx, hz);
            double sp = (4.0 + 6.0 * r.nextDouble()) * k;
            float g = (0.8F + 0.15F * r.nextFloat()) * 0.9F;
            PixelParticle p = puff(
                r,
                e[0].add(0.0, 0.8 + 0.6 * r.nextDouble(), 0.0),
                e[1].scale(sp).add(r.nextGaussian(), 0.8, r.nextGaussian()),
                (2.4 + 0.8 * r.nextDouble()) * k,
                (5.0 + 2.0 * r.nextDouble()) * k,
                14.0 + 5.0 * r.nextDouble(),
                Mth.lerp(0.4F, dust[0], m) * g,
                Mth.lerp(0.4F, dust[1], m) * g,
                Mth.lerp(0.4F, dust[2], m) * g,
                2.2,
                0.25,
                8.0,
                0.0,
                0.45,
                0.4,
                3.0
            );
            if (p != null) {
                p.floor = foot.y;
                p.see(0.75F, 0.6F, 0.45F).lifelike();
            }
        }
    }

    private static void billow(RandomSource r, Vec3 foot, double hx, double hz, double k, float[] dust) {
        for (int i = 0; i < 18; i++) {
            Vec3 at = foot.add((r.nextDouble() * 2.0 - 1.0) * hx, 1.0 + 2.0 * r.nextDouble(), (r.nextDouble() * 2.0 - 1.0) * hz);
            float g = 0.85F + 0.12F * r.nextFloat();
            PixelParticle p = puff(
                r,
                at,
                new Vec3(r.nextGaussian(), 2.0 + 2.0 * r.nextDouble(), r.nextGaussian()),
                (3.0 + r.nextDouble()) * k,
                (7.0 + 2.0 * r.nextDouble()) * k,
                22.0 + 8.0 * r.nextDouble(),
                dust[0] * g,
                dust[1] * g,
                dust[2] * g,
                1.0,
                0.6,
                6.0,
                0.0,
                0.6,
                0.4,
                5.0
            );
            if (p != null) {
                p.floor = foot.y;
                p.see(0.7F, 0.55F, 0.45F).lifelike();
            }
        }
    }

    private static Vec3[] edge(RandomSource r, Vec3 c, double hx, double hz) {
        double t = r.nextDouble() * 4.0 * (hx + hz);
        if (t < 2.0 * hx) {
            return new Vec3[]{c.add(-hx + t, 0.0, -hz), new Vec3(0.0, 0.0, -1.0)};
        } else if (t < 4.0 * hx) {
            return new Vec3[]{c.add(-hx + t - 2.0 * hx, 0.0, hz), new Vec3(0.0, 0.0, 1.0)};
        } else {
            return t < 4.0 * hx + 2.0 * hz
                ? new Vec3[]{c.add(-hx, 0.0, -hz + t - 4.0 * hx), new Vec3(-1.0, 0.0, 0.0)}
                : new Vec3[]{c.add(hx, 0.0, -hz + t - 4.0 * hx - 2.0 * hz), new Vec3(1.0, 0.0, 0.0)};
        }
    }

    private static void column(Vec3 c, double k, double seconds, double q) {
        column(c, k, seconds, q, 0.0);
    }

    private static void column(Vec3 c, double k, double seconds, double q, double quiet) {
        if (columns.size() >= 16) {
            columns.remove(0);
        }

        PixelBlasts.Column col = new PixelBlasts.Column(c, k, seconds, Math.max(0.4, q));
        col.quiet = quiet;
        col.next = Math.max(col.next, quiet);
        columns.add(col);
    }

    private static void columns(ClientLevel level) {
        Vec3 eye = ClientSounds.listener();
        double crowd = Math.max(1.0, columns.size() / 6.0);
        Iterator<PixelBlasts.Column> it = columns.iterator();

        while (it.hasNext()) {
            PixelBlasts.Column col = it.next();
            col.t += 0.05;
            if (ticks % 20L == col.salt || col.t < 3.0 && ticks % 5L == col.salt % 5) {
                lookForFire(level, col);
                col.vent = vent(level, col.base);
            }

            double own = col.t < col.burns ? dyingDown(col.t / col.burns) : 0.0;
            col.strength = col.strength + (Math.max(own, col.blocks) - col.strength) * 0.03;
            if (col.t >= col.burns && col.blocks <= 0.0 && col.strength < 0.1) {
                it.remove();
            } else {
                if (col.blocks > 0.0) {
                    GroundFires.blaze(col.base, (float)(col.blocksK * Math.min(1.0, col.blocks)));
                }

                if (!(col.t < col.quiet) && !(col.strength < 0.1) && !(eye.distanceToSqr(col.base) > 409600.0)) {
                    double k = Math.max(col.k, col.blocksK);

                    while (col.next <= col.t) {
                        col.next = col.next + (0.1 + 0.002 * Math.min(col.t, 45.0)) * crowd / col.rate / Math.max(0.3, col.strength);
                        if (col.vent != null) {
                            fireSmoke(col.r, col.vent[0], k, col.strength, col.vent[1]);
                        }
                    }
                } else {
                    col.next = col.t;
                }
            }
        }
    }

    private static void lookForFire(ClientLevel level, PixelBlasts.Column col) {
        Vec3 ground = GroundFires.settle(level, col.c);
        BlockPos at = BlockPos.containing(ground);
        if (!level.isLoaded(at)) {
            col.blocks = Math.max(0.0, col.blocks - 0.008333333333333333);
        } else {
            if (col.base.y > ground.y) {
                col.base = new Vec3(col.base.x, ground.y, col.base.z);
            }

            MutableBlockPos p = new MutableBlockPos();
            int n = 0;
            int low = Integer.MAX_VALUE;
            double sx = 0.0;
            double sz = 0.0;

            for (int dx = -8; dx <= 8; dx++) {
                for (int dz = -8; dz <= 8; dz++) {
                    for (int dy = -4; dy <= 6; dy++) {
                        p.set(at.getX() + dx, at.getY() + dy, at.getZ() + dz);
                        if (level.getBlockState(p).is(BlockTags.FIRE)) {
                            n++;
                            sx += p.getX() + 0.5;
                            sz += p.getZ() + 0.5;
                            low = Math.min(low, p.getY());
                        }
                    }
                }
            }

            if (n == 0) {
                col.blocks = 0.0;
            } else {
                col.base = new Vec3(sx / n, low, sz / n);
                col.blocks = Math.min(1.0, 0.35 + n / 24.0);
                col.blocksK = 0.45 + 0.55 * Math.min(1.0, n / 30.0);
            }
        }
    }

    @Nullable
    private static Vec3[] vent(Level level, Vec3 base) {
        BlockPos start = BlockPos.containing(base.x, base.y + 0.5, base.z);
        if (!level.isLoaded(start)) {
            return new Vec3[]{base, Vec3.ZERO};
        } else {
            if (level.getBlockState(start).blocksMotion()) {
                start = start.above();
            }

            if (!level.getBlockState(start).blocksMotion() && !open(level, start)) {
                LongOpenHashSet seen = new LongOpenHashSet();
                ArrayDeque<BlockPos> queue = new ArrayDeque<>();
                seen.add(start.asLong());
                queue.add(start);

                while (!queue.isEmpty() && seen.size() < 1500) {
                    BlockPos p = queue.poll();

                    for (Direction d : VENT_WAYS) {
                        BlockPos q = p.relative(d);
                        if (Math.abs(q.getX() - start.getX()) <= 14
                            && Math.abs(q.getZ() - start.getZ()) <= 14
                            && q.getY() - start.getY() <= 14
                            && start.getY() - q.getY() <= 3
                            && seen.add(q.asLong())
                            && level.isLoaded(q)
                            && !level.getBlockState(q).blocksMotion()) {
                            if (open(level, q)) {
                                return new Vec3[]{Vec3.atBottomCenterOf(q), new Vec3(d.getStepX(), d.getStepY(), d.getStepZ())};
                            }

                            queue.add(q);
                        }
                    }
                }

                return null;
            } else {
                return new Vec3[]{base, Vec3.ZERO};
            }
        }
    }

    private static boolean open(Level level, BlockPos p) {
        return p.getY() >= level.getHeight(Types.MOTION_BLOCKING, p.getX(), p.getZ());
    }

    private static double dyingDown(double f) {
        double x = Mth.clamp((f - 0.45) / 0.55, 0.0, 1.0);
        return 1.0 - 0.88 * x * x * (3.0 - 2.0 * x);
    }

    public static void fireSmoke(RandomSource r, Vec3 base, double k, double strength) {
        fireSmoke(r, base, k, strength, Vec3.ZERO);
    }

    public static void fireSmoke(RandomSource r, Vec3 base, double k, double strength, Vec3 out) {
        if (out.lengthSqr() > 0.0) {
            double s = k * (0.35 + 0.65 * strength);
            float g = Mth.lerp((float)strength, 0.3F, 0.06F + 0.04F * r.nextFloat());
            Vec3 at = base.add(r.nextGaussian() * 0.25, 0.5 + r.nextGaussian() * 0.2, r.nextGaussian() * 0.25);
            PixelParticle p = puff(
                r,
                at,
                out.scale(2.0 + 1.5 * r.nextDouble()).add(r.nextGaussian() * 0.3, 0.6, r.nextGaussian() * 0.3),
                (1.6 + 0.6 * r.nextDouble()) * s,
                (11.0 + 4.0 * r.nextDouble()) * s,
                26.0 + 6.0 * r.nextDouble(),
                g,
                g * 0.97F,
                g * 0.95F,
                0.6,
                2.2 * Math.sqrt(k),
                10.0,
                0.0,
                0.45,
                0.5,
                12.0
            );
            if (p != null) {
                p.heat = (float)(0.6 * strength);
                p.heatTime = 26.0F;
                p.pale(0.3F, 0.29F, 0.29F, ticks(24.0)).see((float)(0.7 + 0.25 * strength), 0.28F, 0.65F).lifelike();
            }
        } else {
            double s = k * (0.35 + 0.65 * strength);
            double up = Math.sqrt(k) * (0.6 + 0.4 * strength);
            float g = Mth.lerp((float)strength, 0.3F, 0.06F + 0.04F * r.nextFloat());
            PixelParticle p = puff(
                r,
                base.add(r.nextGaussian() * 1.1 * s, 1.4, r.nextGaussian() * 1.1 * s),
                new Vec3(r.nextGaussian() * 0.4, (2.8 + r.nextDouble()) * up, r.nextGaussian() * 0.4),
                (3.6 + r.nextDouble()) * s,
                (11.0 + 4.0 * r.nextDouble()) * s,
                26.0 + 6.0 * r.nextDouble(),
                g,
                g * 0.97F,
                g * 0.95F,
                0.4,
                1.6 * up,
                10.0,
                0.0,
                0.45,
                0.5,
                10.0
            );
            if (p != null) {
                p.heat = (float)(0.75 * strength);
                p.heatTime = 28.0F;
                p.floor = base.y;
                p.pale(0.3F, 0.29F, 0.29F, ticks(24.0)).see((float)(0.7 + 0.25 * strength), 0.28F, 0.65F).lifelike();
            }
        }
    }

    public static void cookOff(Vec3 at, float size) {
        if (ClientConfig.ownBlasts()) {
            burstSmoke(RandomSource.create(), at, 0.6 + 0.4 * size, 1.0, true);
        }
    }

    private static void sparks(RandomSource r, Vec3 at, double k, Vec3 carried, int n) {
        for (int i = 0; i < n; i++) {
            Vec3 d = unit(r);
            d = new Vec3(d.x, Math.abs(d.y) * 0.8 + 0.1, d.z).normalize();
            PixelParticle p = sprite(PixelParticle.Kind.SPARK, r, at, 0.11 + 0.05 * r.nextDouble(), 0.5 + 0.9 * r.nextDouble());
            if (p != null) {
                Vec3 v = d.scale((16.0 + 24.0 * r.nextDouble()) * Math.max(0.6, k)).add(carried);
                p.velocity(perTick(v.x), perTick(v.y), perTick(v.z));
                p.keep = keep(1.5);
                p.gravity = accel(14.0);
                glitter(r, p);
                p.kindle = 5.6F;
            }
        }
    }

    private static void burningScrap(RandomSource r, Vec3 at, Vec3 v, double seconds) {
        burningScrap(r, at, v, seconds, true);
    }

    private static void burningScrap(RandomSource r, Vec3 at, Vec3 v, double seconds, boolean smoky) {
        PixelParticle p = sprite(PixelParticle.Kind.EMBER, r, at, 0.42, seconds);
        if (p != null) {
            p.velocity(perTick(v.x), perTick(v.y), perTick(v.z));
            p.keep = keep(0.25);
            p.gravity = accel(20.0);
            cinder(p, true, 7);
            p.kindle = 9.0F;
            if (smoky) {
                p.trail = ticks(Math.min(seconds, 2.2));
            }
        }
    }

    private static void hitExtras(RandomSource r, Vec3 c, double k, double q, double seen, @Nullable BlockState ground, float power, boolean lit) {
        if (seen < 256.0) {
            shock(r, c.add(0.0, 0.6 * k, 0.0), k, q, true);
        }

        if (seen < 256.0 && ground != null && !ground.isAir()) {
            float[] dust = dust(ground);
            dustRing(r, c, k, q, dust);
            if (power >= 4.0F && !lit) {
                earth(r, c, k / Math.sqrt(missileBig(power)), q, dust);
            }
        }

        if (seen < 160.0) {
            flung(r, c, k, q);
            streamers(r, c.add(0.0, 0.8 * k, 0.0), k / Math.sqrt(missileBig(power)), count(r, 4.0 * q));
        }
    }

    private static void shock(RandomSource r, Vec3 c, double k, double q, boolean half) {
        int n = (int)Math.round(30.0 * q);
        double turn = Math.PI * (3.0 - Math.sqrt(5.0));
        double sk = Math.sqrt(Math.max(0.3, k));

        for (int i = 0; i < n; i++) {
            double y = half ? 1.0 - (i + 0.5) / n * 1.05 : 1.0 - 2.0 * (i + 0.5) / n;
            double ring = Math.sqrt(Math.max(0.0, 1.0 - y * y));
            double a = i * turn + 0.2 * r.nextDouble();
            Vec3 d = new Vec3(Math.cos(a) * ring, y, Math.sin(a) * ring);
            PixelParticle p = sprite(PixelParticle.Kind.SPARK, r, c.add(d.scale(0.6 * sk)), 0.2 + 0.06 * r.nextDouble(), 0.16 + 0.1 * r.nextDouble());
            if (p != null) {
                Vec3 v = d.scale((50.0 + 15.0 * r.nextDouble()) * sk);
                p.velocity(perTick(v.x), perTick(v.y), perTick(v.z));
                p.keep = keep(4.0);
            }
        }
    }

    private static void dustRing(RandomSource r, Vec3 c, double k, double q, float[] dust) {
        float m = (dust[0] + dust[1] + dust[2]) / 3.0F;
        int n = (int)Math.round(44.0 * q);
        double sk = Math.sqrt(Math.max(0.3, k));

        for (int i = 0; i < n; i++) {
            double a = (i + 0.7 * r.nextDouble()) / n * Math.PI * 2.0;
            double sp = (24.0 + 10.0 * r.nextDouble()) * sk;
            float g = 0.85F + 0.12F * r.nextFloat();
            PixelParticle p = puff(
                r,
                c.add(Math.cos(a) * 0.8 * sk, 0.35 + 0.3 * r.nextDouble(), Math.sin(a) * 0.8 * sk),
                new Vec3(Math.cos(a) * sp, 0.5 + r.nextDouble(), Math.sin(a) * sp),
                (1.1 + 0.5 * r.nextDouble()) * sk,
                (2.8 + r.nextDouble()) * sk,
                1.8 + 1.2 * r.nextDouble(),
                Mth.lerp(0.4F, dust[0], m) * g,
                Mth.lerp(0.4F, dust[1], m) * g,
                Mth.lerp(0.4F, dust[2], m) * g,
                3.2,
                0.15,
                2.0,
                0.0,
                0.3,
                0.3,
                0.8
            );
            if (p != null) {
                p.floor = c.y;
                p.see(0.7F, 0.5F, 0.45F).lifelike();
            }
        }
    }

    private static void flung(RandomSource r, Vec3 c, double k, double q) {
        double sk = Math.sqrt(Math.max(0.3, k));

        for (int i = count(r, 3.0 * q); i > 0; i--) {
            double az = r.nextDouble() * Math.PI * 2.0;
            double el = Math.toRadians(40.0 + 38.0 * r.nextDouble());
            double sp = (13.0 + 9.0 * r.nextDouble()) * sk;
            Vec3 v = new Vec3(Math.cos(el) * Math.cos(az), Math.sin(el), Math.cos(el) * Math.sin(az)).scale(sp);
            burningScrap(r, c.add(0.0, 0.8 * k, 0.0), v, 3.0 + 2.0 * r.nextDouble(), false);
        }
    }

    public static void intercept(Vec3 c, float size) {
        if (ClientConfig.ownBlasts()) {
            double seen = ClientSounds.listener().distanceTo(c);
            if (!(seen > 512.0)) {
                RandomSource r = RandomSource.create();
                double s = Math.sqrt(Math.max(0.3, (double)size));
                double q = seen < 256.0 ? 1.0 : 0.5;
                shock(r, c, 1.5 * s, q, false);
                sparks(r, c, s, Vec3.ZERO, (int)Math.round(60.0 * q * Math.min(1.0F, size)));
                airGlitter(r, c, s, Vec3.ZERO, (int)Math.round(110.0 * q * Math.min(1.0F, size)));
                if (!(size < 1.0F) && !(seen > 160.0)) {
                    for (int i = count(r, 7.0 * s); i > 0; i--) {
                        burningScrap(r, c, unit(r).scale(4.0 + 9.0 * r.nextDouble()).add(0.0, 2.0, 0.0), 5.0 + 3.0 * r.nextDouble(), false);
                    }

                    for (int i = count(r, 14.0 * s); i > 0; i--) {
                        Vec3 v = unit(r).scale(4.0 + 9.0 * r.nextDouble()).add(0.0, 2.0, 0.0);
                        PixelParticle p = PixelParticle.spawn(PixelParticle.Kind.SCRAP, r.nextInt(4), c.x, c.y, c.z, 0.28F + 0.18F * r.nextFloat(), 160);
                        if (p != null) {
                            p.velocity(perTick(v.x), perTick(v.y), perTick(v.z));
                            p.keep = keep(0.5);
                            p.gravity = accel(18.0);
                            p.spin = (float)(r.nextGaussian() * 0.4);
                        }
                    }
                }
            }
        }
    }

    public static void air(Level level, Vec3 c, double size, Vec3 carried, float detail) {
        if (ClientConfig.ownBlasts()) {
            RandomSource r = RandomSource.create();
            double q = 0.5 + 0.5 * detail;
            double s = size * 1.5;
            double seen = ClientSounds.listener().distanceTo(c);
            Vec3 way = carried.scale(20.0);
            flash(c, 11.5 * s);
            if (seen < 256.0) {
                shock(r, c, s, q, false);
            }

            for (int i = count(r, 16.0 * q); i > 0; i--) {
                Vec3 d = unit(r);
                PixelParticle p = sprite(
                    PixelParticle.Kind.FIRE, r, c.add(d.scale(r.nextDouble() * 0.8 * s)), (1.9 + 1.8 * r.nextDouble()) * s, 0.5 + 0.5 * r.nextDouble()
                );
                if (p != null) {
                    Vec3 v = d.scale((3.0 + 9.0 * r.nextDouble()) * s).add(way.scale(0.2));
                    p.velocity(perTick(v.x), perTick(v.y), perTick(v.z));
                    p.grow = (float)(0.8 * s);
                    p.keep = keep(6.0);
                    p.rise = accel(1.5);
                }
            }

            if (seen < 256.0) {
                sparks(r, c, s, way.scale(0.3), (int)Math.round(50.0 * q));
                airGlitter(r, c, s, way, (int)Math.round(90.0 * q));
            }

            cloud(r, c, s, way, 42.0 * q, 40.0);
            if (seen < 160.0) {
                for (int ix = count(r, 16.0 * q); ix > 0; ix--) {
                    Vec3 v = unit(r).scale(5.0 + 10.0 * r.nextDouble()).add(way.scale(0.3)).add(0.0, 3.0, 0.0);
                    PixelParticle p = PixelParticle.spawn(PixelParticle.Kind.SCRAP, r.nextInt(4), c.x, c.y, c.z, 0.28F + 0.18F * r.nextFloat(), 120);
                    if (p != null) {
                        p.velocity(perTick(v.x), perTick(v.y), perTick(v.z));
                        p.keep = keep(0.5);
                        p.gravity = accel(18.0);
                        p.spin = (float)(r.nextGaussian() * 0.4);
                    }
                }

                for (int ixx = 0; ixx < 6; ixx++) {
                    burningScrap(r, c, unit(r).scale(5.0 + 10.0 * r.nextDouble()).add(way.scale(0.3)).add(0.0, 3.0, 0.0), 6.0, false);
                }
            }
        }
    }

    private static void cloud(RandomSource r, Vec3 c, double s, Vec3 way, double n, double seconds) {
        Vec3 lumpy = unit(r);

        for (int i = count(r, n); i > 0; i--) {
            Vec3 d = unit(r);
            double lump = 1.0 + 0.8 * Math.max(0.0, d.dot(lumpy));
            float g = 0.11F + 0.06F * r.nextFloat();
            Vec3 at = c.add(d.scale(r.nextDouble() * 0.6 * s));
            Vec3 v = d.scale((2.0 + 3.5 * r.nextDouble()) * s * lump).add(way.scale(0.05 + 0.55 * r.nextDouble()));
            double wide = (2.6 + r.nextDouble()) * s;
            double grow = (6.5 + 2.0 * r.nextDouble()) * s;
            double life = seconds * (1.0 + r.nextDouble() / 3.5);
            later(0.05 * r.nextDouble(), () -> {
                PixelParticle p = puff(r, at, v, wide, grow, life, g, g, g * 1.02F, 2.5, 0.3, 4.0, 0.0, 0.6, 0.5, seconds / 8.0);
                if (p != null) {
                    p.heat = 0.45F;
                    p.pale(0.46F, 0.46F, 0.47F, ticks(seconds / 2.8)).see(0.92F, 0.55F, 0.5F).lifelike();
                }
            });
        }
    }

    public static void burstFire(Vec3 c, float size, float detail) {
        if (ClientConfig.ownBlasts()) {
            litCloud(RandomSource.create(), c, 0.8 * Math.sqrt(Math.min(size, 2.5F)), 0.5 + 0.5 * detail, true);
        }
    }

    private static void pall(RandomSource fate, Vec3 c, float power, double s, double q, @Nullable GroundFires.Fire lit) {
        pall(fate, c, power, s, q, lit, 0.0);
    }

    private static void pall(RandomSource fate, Vec3 c, float power, double s, double q, @Nullable GroundFires.Fire lit, double quiet) {
        if (palls.size() >= 3) {
            GroundFires.dieDown(palls.remove(0).fire, ticks(3.0));
        }

        double wx = Wind.x;
        double wz = Wind.z;
        double w = Math.hypot(wx, wz);
        double a = fate.nextDouble() * Math.PI * 2.0;
        double ux = w > 1.0E-4 ? wx / w : Math.cos(a);
        double uz = w > 1.0E-4 ? wz / w : Math.sin(a);
        GroundFires.Fire fire = lit;
        if (lit == null) {
            fire = GroundFires.burnFor(c, power, ticks(300.0));
        } else {
            GroundFires.keepBurning(lit, ticks(300.0));
        }

        PixelBlasts.Pall pall = new PixelBlasts.Pall(fire, s, Math.max(0.5, q), ux * perTick(1.5), uz * perTick(1.5));
        pall.quiet = quiet;
        pall.next = quiet;
        palls.add(pall);
    }

    private static boolean pallNear(Vec3 c) {
        for (PixelBlasts.Pall p : palls) {
            double dx = p.fire.at.x - c.x;
            double dz = p.fire.at.z - c.z;
            if (!p.fire.out && dx * dx + dz * dz < 10000.0) {
                return true;
            }
        }

        return false;
    }

    private static void palls(ClientLevel level) {
        Vec3 eye = ClientSounds.listener();
        Iterator<PixelBlasts.Pall> it = palls.iterator();

        while (it.hasNext()) {
            PixelBlasts.Pall p = it.next();
            if (p.fire.out) {
                it.remove();
            } else {
                p.t += 0.05;
                if (p.ticks++ % 20 == 0) {
                    p.vent = vent(level, p.fire.at);
                }

                double burn = p.fire.burn;
                if (!(p.t < p.quiet) && !(burn < 0.05) && p.vent != null && !(eye.distanceToSqr(p.fire.at) > 1048576.0)) {
                    while (p.next <= p.t) {
                        p.next = p.next + 1.0 / (1.6 * burn * p.q);
                        RandomSource r = p.r;
                        double s = p.s;
                        double root = Math.sqrt(s);
                        double big = 0.6 + 0.4 * burn;
                        double spread = 0.8 + 1.1 * p.fire.size;
                        Vec3 out = p.vent[1];
                        Vec3 at;
                        Vec3 v;
                        if (out.lengthSqr() > 0.0) {
                            at = p.vent[0].add(r.nextGaussian() * 0.3, 0.5 + r.nextGaussian() * 0.2, r.nextGaussian() * 0.3);
                            v = out.scale(2.0 + 1.5 * r.nextDouble()).add(r.nextGaussian() * 0.3, 0.8, r.nextGaussian() * 0.3);
                        } else {
                            at = p.fire.at.add(r.nextGaussian() * 0.4 * spread, 0.6 + 0.6 * r.nextDouble(), r.nextGaussian() * 0.4 * spread);
                            v = new Vec3(r.nextGaussian() * 0.3, (3.0 + 2.0 * r.nextDouble()) * root, r.nextGaussian() * 0.3);
                        }

                        float g = 0.08F + 0.07F * r.nextFloat();
                        PixelParticle d = puff(
                            r,
                            at,
                            v,
                            (1.2 + 0.8 * r.nextDouble()) * s * big,
                            (24.0 + 8.0 * r.nextDouble()) * s * big,
                            110.0 + 40.0 * r.nextDouble(),
                            g,
                            g * 1.02F,
                            g * 1.08F,
                            0.3,
                            (0.5 + 0.6 * r.nextDouble()) * root,
                            25.0,
                            0.0,
                            0.1,
                            0.5,
                            25.0
                        );
                        if (d != null) {
                            d.heat = 0.2F;
                            d.fadeIn = ticks(1.0);
                            d.floor = p.fire.at.y;
                            d.driftX = (float)p.dx;
                            d.driftZ = (float)p.dz;
                            d.driftHigh = (float)(45.0 * s);
                            d.pale(0.3F, 0.31F, 0.34F, ticks(80.0)).see(0.92F, 0.3F, 0.65F).lifelike();
                        }
                    }
                } else {
                    p.next = p.t;
                }
            }
        }
    }

    public static void water(Level level, Vec3 surface, float power, float detail) {
        if (ClientConfig.ownBlasts()) {
            RandomSource r = RandomSource.create();
            double k = Math.sqrt(power / 15.0);
            double s = power / 6.0;
            double q = 0.5 + 0.5 * detail;
            flash(surface.add(0.0, 1.5 * k, 0.0), 8.0 * k);
            double cone = Math.toRadians(11.0);

            for (int i = count(r, (14.0 + 10.0 * s) * 2.2 * q); i > 0; i--) {
                double az = r.nextDouble() * Math.PI * 2.0;
                double el = cone * Math.sqrt(r.nextDouble());
                double v0 = (0.45 + 0.75 * r.nextDouble()) * Math.sqrt(s) * 1.9;
                PixelParticle p = sprite(
                    PixelParticle.Kind.SMOKE, r, surface.add(0.0, 0.3, 0.0), (1.1 + 0.6 * r.nextDouble()) * Math.sqrt(s), (36 + r.nextInt(24) + 8.0 * s) / 20.0
                );
                if (p != null) {
                    float g = 0.9F + 0.08F * r.nextFloat();
                    p.tint(g, g * 1.03F, Math.min(1.0F, g * 1.08F));
                    p.velocity(Math.sin(el) * Math.cos(az) * v0, Math.cos(el) * v0, Math.sin(el) * Math.sin(az) * v0);
                    p.grow = (float)(1.4 * Math.sqrt(s));
                    p.keep = 0.87F;
                    p.gravity = 0.045F;
                }
            }

            for (int ix = count(r, 18.0 * q); ix > 0; ix--) {
                double a = (ix + r.nextDouble() * 0.6) / 18.0 * Math.PI * 2.0;
                double out = (10.0 + 6.0 * r.nextDouble()) * k;
                PixelParticle p = puff(
                    r,
                    surface.add(Math.cos(a), 0.6, Math.sin(a)),
                    new Vec3(Math.cos(a) * out, 0.4, Math.sin(a) * out),
                    (1.8 + r.nextDouble()) * k,
                    3.5 * k,
                    4.0 + 2.0 * r.nextDouble(),
                    0.92F,
                    0.95F,
                    0.98F,
                    3.2,
                    0.2,
                    6.0,
                    0.0,
                    0.7,
                    0.5,
                    1.8
                );
                if (p != null) {
                    p.floor = surface.y;
                    p.see(0.8F, 0.6F, 0.4F).lifelike();
                }
            }

            for (int ixx = count(r, 26.0 * s * q); ixx > 0; ixx--) {
                double a = r.nextDouble() * Math.PI * 2.0;
                double out = r.nextDouble() * (1.0 + s);
                level.addAlwaysVisibleParticle(
                    ParticleTypes.SPLASH,
                    true,
                    surface.x + Math.cos(a) * out,
                    surface.y + 0.1,
                    surface.z + Math.sin(a) * out,
                    Math.cos(a) * 0.2,
                    0.4 + r.nextDouble() * 0.5,
                    Math.sin(a) * 0.2
                );
            }

            ClientSounds.splash(surface.x, surface.y, surface.z, (float)(1.5 * s + 1.0));
        }
    }

    public static void burning(Vec3 from, Vec3 to, double size, boolean fire) {
        RandomSource r = RandomSource.create();
        double way = from.distanceTo(to);
        int n = Mth.clamp((int)Math.ceil(way / 1.1), 1, 5);

        for (int i = 0; i < n; i++) {
            Vec3 at = from.lerp(to, (i + r.nextDouble()) / n);
            float g = 0.12F + 0.06F * r.nextFloat();
            PixelParticle p = puff(
                r,
                at,
                new Vec3(r.nextGaussian() * 0.3, 0.6, r.nextGaussian() * 0.3),
                (1.1 + 0.5 * r.nextDouble()) * size,
                3.5 * size,
                9.0 + 2.0 * r.nextDouble(),
                g,
                g,
                g,
                0.9,
                0.5,
                3.0,
                0.0,
                0.6,
                0.5,
                2.5
            );
            if (p != null) {
                p.pale(0.36F, 0.36F, 0.36F, ticks(8.0)).see(0.9F, 0.45F, 0.5F).lifelike();
            }
        }

        if (fire && r.nextFloat() < 0.8F) {
            PixelParticle p = sprite(
                PixelParticle.Kind.FIRE,
                r,
                to.add(r.nextGaussian() * 0.2, r.nextGaussian() * 0.2, r.nextGaussian() * 0.2),
                (0.9 + 0.6 * r.nextDouble()) * size,
                0.32
            );
            if (p != null) {
                p.velocity(0.0, perTick(1.0), 0.0);
            }
        }
    }

    public static void damaged(Vec3 from, Vec3 to) {
        RandomSource r = RandomSource.create();
        int n = Mth.clamp((int)Math.ceil(from.distanceTo(to) / 1.2), 1, 5);

        for (int i = 0; i < n; i++) {
            Vec3 at = from.lerp(to, (i + r.nextDouble()) / n);
            float g = 0.3F + 0.08F * r.nextFloat();
            PixelParticle p = puff(r, at, Vec3.ZERO, 0.6 + 0.2 * r.nextDouble(), 1.8, 3.0 + r.nextDouble(), g, g, g, 1.0, 0.0, 3.0, 0.0, 1.0, 0.6, 1.5);
            if (p != null) {
                p.pale(0.5F, 0.5F, 0.5F, ticks(3.0)).see(0.7F, 0.5F, 0.45F).lifelike();
            }
        }
    }

    public static void vent(Vec3 at, Vec3 motion) {
        RandomSource r = RandomSource.create();

        for (int i = 0; i < 3; i++) {
            float g = 0.62F + 0.12F * r.nextFloat();
            Vec3 v = motion.scale(20.0 * (0.75 + 0.15 * r.nextDouble())).add(r.nextGaussian() * 0.8, r.nextGaussian() * 0.4, r.nextGaussian() * 0.8);
            PixelParticle p = puff(r, at, v, 0.25 + 0.1 * r.nextDouble(), 0.9, 0.7 + 0.5 * r.nextDouble(), g, g, g, 2.5, 0.0, 3.0, 0.0, 0.6, 0.6, 0.5);
            if (p != null) {
                p.pale(0.7F, 0.7F, 0.7F, ticks(1.0)).see(0.6F, 0.4F, 0.5F).lifelike();
            }
        }
    }

    public static void spooling(Vec3 from, Vec3 to, double dense) {
        RandomSource r = RandomSource.create();
        int n = Mth.clamp((int)Math.ceil(from.distanceTo(to) / 0.6 * dense), 1, 7);

        for (int i = 0; i < n; i++) {
            Vec3 at = from.lerp(to, (i + r.nextDouble()) / n);
            float g = 0.32F + 0.08F * r.nextFloat() + 0.2F * (float)(1.0 - dense);
            PixelParticle p = puff(
                r,
                at,
                Vec3.ZERO,
                (0.3 + 0.15 * r.nextDouble()) * (0.6 + 0.4 * dense),
                1.0 + 0.6 * dense,
                1.2 + 1.8 * dense,
                g,
                g * 0.96F,
                g * 0.9F,
                1.0,
                0.0,
                3.0,
                0.0,
                1.0,
                0.6,
                1.0
            );
            if (p != null) {
                p.pale(0.52F, 0.51F, 0.5F, ticks(2.0)).see(0.2F + 0.5F * (float)dense, 0.4F, 0.45F).lifelike();
            }
        }
    }

    public static void smoke(Vec3 at, double size, float grey, double seconds, double up) {
        RandomSource r = RandomSource.create();
        PixelParticle p = puff(
            r,
            at,
            new Vec3(r.nextGaussian() * 0.2, up, r.nextGaussian() * 0.2),
            size,
            size * 2.4,
            seconds,
            grey,
            grey,
            grey * 0.97F,
            0.8,
            0.7,
            3.0,
            0.0,
            0.6,
            0.5,
            seconds * 0.45
        );
        if (p != null) {
            float pale = Math.min(0.45F, grey * 1.5F);
            p.floor = at.y - 0.3;
            p.pale(pale, pale, pale, ticks(seconds * 0.8)).see(0.85F, 0.45F, 0.5F).lifelike();
        }
    }

    public static double trailSpacing(double thick, double seen) {
        return Math.max(0.3, 0.25 * thick) * Mth.clamp(seen / 90.0, 1.0, 6.0) * Math.max(1.0, laidSum / 7000.0);
    }

    public static void trailPuff(Vec3 at, double thick, double dense, Vec3 motion) {
        trailPuff(at, thick, dense, motion, 0.0F, 1.0);
    }

    public static void trailPuff(Vec3 at, double thick, double dense, Vec3 motion, float showFrom, double stay) {
        if (ClientConfig.ownBlasts()) {
            RandomSource r = RandomSource.create();
            float g = 0.84F + 0.1F * r.nextFloat();
            Vec3 v = motion.scale(0.8).add(r.nextGaussian() * 0.3, r.nextGaussian() * 0.3, r.nextGaussian() * 0.3);
            PixelParticle p = puff(
                r,
                at,
                v,
                (0.28 + 0.08 * r.nextDouble()) * thick,
                (1.1 + 0.4 * r.nextDouble()) * thick,
                (12.0 + 5.0 * r.nextDouble()) * (0.6 + 0.4 * dense) * stay,
                g,
                g,
                g * 0.98F,
                1.5,
                0.15,
                6.0,
                0.0,
                0.6,
                0.6,
                0.8
            );
            if (p != null) {
                p.see((float)(0.2 + 0.7 * dense), 0.55F, 0.45F).lifelike();
                p.showFrom(showFrom);
                laid[(int)(ticks % 300L)]++;
                laidSum++;
            }
        }
    }

    public static void launchCloud(Vec3 at, double size) {
        RandomSource r = RandomSource.create();

        for (int i = 0; i < 14; i++) {
            double a = r.nextDouble() * Math.PI * 2.0;
            double out = Math.sqrt(r.nextDouble()) * 0.7 * size;
            Vec3 p0 = at.add(Math.cos(a) * out, (r.nextDouble() - 0.4) * 0.4 * size, Math.sin(a) * out);
            Vec3 v = new Vec3(Math.cos(a), 0.15, Math.sin(a)).scale((1.0 + 1.5 * r.nextDouble()) * Math.sqrt(size));
            float g = 0.86F + 0.09F * r.nextFloat();
            PixelParticle p = puff(
                r,
                p0,
                v,
                (0.45 + 0.2 * r.nextDouble()) * size,
                (1.0 + 0.4 * r.nextDouble()) * size,
                8.0 + 4.0 * r.nextDouble(),
                g,
                g,
                g * 0.97F,
                2.0,
                0.4,
                5.0,
                0.0,
                0.6,
                0.5,
                1.5
            );
            if (p != null) {
                p.heat = 0.45F;
                p.floor = at.y - 0.45 * size;
                p.see(0.88F, 0.5F, 0.45F).lifelike();
            }
        }
    }

    public static void launchWisp(Vec3 at, double size) {
        RandomSource r = RandomSource.create();

        for (int i = 0; i < 5; i++) {
            double a = r.nextDouble() * Math.PI * 2.0;
            double out = Math.sqrt(r.nextDouble()) * 0.5 * size;
            Vec3 v = new Vec3(Math.cos(a), 0.15, Math.sin(a)).scale((1.0 + r.nextDouble()) * Math.sqrt(size));
            float g = 0.86F + 0.09F * r.nextFloat();
            PixelParticle p = puff(
                r,
                at.add(Math.cos(a) * out, (r.nextDouble() - 0.4) * 0.3 * size, Math.sin(a) * out),
                v,
                (0.22 + 0.1 * r.nextDouble()) * size,
                (0.45 + 0.2 * r.nextDouble()) * size,
                2.5 + 1.5 * r.nextDouble(),
                g,
                g,
                g * 0.97F,
                2.0,
                0.4,
                5.0,
                0.0,
                0.6,
                0.5,
                1.5
            );
            if (p != null) {
                p.heat = 0.45F;
                p.floor = at.y - 0.45 * size;
                p.see(0.55F, 0.35F, 0.45F).lifelike();
            }
        }
    }

    public static void coldGas(Vec3 mouth, Vec3 dir, Vec3 a, Vec3 b, double size, double floor) {
        if (ClientConfig.ownBlasts()) {
            RandomSource r = RandomSource.create();
            double s = Math.sqrt(size);
            int i = 0;

            for (int n = count(r, 4.0 * size) + 2; i < n; i++) {
                double k = (double)i / n;
                Vec3 v = dir.scale((2.0 + 8.0 * (1.0 - k)) * (0.8 + 0.4 * r.nextDouble()) * s)
                    .add(r.nextGaussian() * 0.4, r.nextGaussian() * 0.4, r.nextGaussian() * 0.4);
                gas(
                    r,
                    mouth.add(dir.scale(0.3 + k * 1.5)),
                    v,
                    (0.4 + 0.15 * r.nextDouble()) * size,
                    (1.0 + 0.3 * r.nextDouble()) * size,
                    3.0 + 1.5 * r.nextDouble(),
                    2.4,
                    0.3,
                    0.0,
                    floor
                );
            }

            double turn = r.nextDouble() * Math.PI * 2.0;
            int ix = 0;

            for (int n = count(r, 5.0 * size) + 3; ix < n; ix++) {
                double t = turn + (ix + r.nextDouble() * 0.5) / n * Math.PI * 2.0;
                Vec3 out = a.scale(Math.cos(t)).add(b.scale(Math.sin(t)));
                gas(
                    r,
                    mouth.add(out.scale(0.3 * size)),
                    dir.scale(0.8 + 1.2 * r.nextDouble()).add(out.scale((4.0 + 3.0 * r.nextDouble()) * s)),
                    (0.3 + 0.1 * r.nextDouble()) * size,
                    (0.8 + 0.25 * r.nextDouble()) * size,
                    2.5 + r.nextDouble(),
                    2.4,
                    0.15,
                    0.0,
                    floor
                );
            }

            ix = 0;

            for (int n = count(r, 2.0 * size); ix < n; ix++) {
                double t = r.nextDouble() * Math.PI * 2.0;
                Vec3 out = a.scale(Math.cos(t)).add(b.scale(Math.sin(t)));
                gas(
                    r,
                    mouth.add(out.scale(0.6 * size)),
                    out.scale(1.6 + 1.2 * r.nextDouble()).add(dir.scale(-1.2 - r.nextDouble())),
                    (0.3 + 0.1 * r.nextDouble()) * size,
                    (0.8 + 0.2 * r.nextDouble()) * size,
                    2.5 + r.nextDouble(),
                    1.2,
                    0.0,
                    0.6,
                    floor
                );
            }
        }
    }

    public static void igniteRing(Vec3 at, Vec3 back, Vec3 a, Vec3 b, double size) {
        if (ClientConfig.ownBlasts()) {
            RandomSource r = RandomSource.create();
            double turn = r.nextDouble() * Math.PI * 2.0;
            int i = 0;

            for (int n = count(r, 5.0 * size) + 3; i < n; i++) {
                double t = turn + (i + r.nextDouble() * 0.5) / n * Math.PI * 2.0;
                Vec3 out = a.scale(Math.cos(t)).add(b.scale(Math.sin(t)));
                float g = 0.8F + 0.1F * r.nextFloat();
                PixelParticle p = puff(
                    r,
                    at.add(out.scale(0.4 * size)),
                    out.scale((4.4 + 3.2 * r.nextDouble()) * size).add(back),
                    (0.35 + 0.15 * r.nextDouble()) * size,
                    (1.0 + 0.3 * r.nextDouble()) * size,
                    3.0 + 1.5 * r.nextDouble(),
                    g,
                    g,
                    g * 0.97F,
                    2.0,
                    0.45,
                    5.0,
                    0.0,
                    0.6,
                    0.5,
                    1.5
                );
                if (p != null) {
                    p.heat = 0.45F;
                    p.see(0.6F, 0.4F, 0.45F).lifelike();
                }
            }
        }
    }

    public static void noseJet(Vec3 at, Vec3 push, double size) {
        if (ClientConfig.ownBlasts()) {
            RandomSource r = RandomSource.create();
            gas(r, at, push.scale((3.2 + 2.0 * r.nextDouble()) * size), 0.2 * size, 0.7 * size, 2.0 + r.nextDouble(), 3.0, 0.1, 0.0, at.y - 4.0);
        }
    }

    public static void launchDust(Vec3 foot, BlockState ground, double size, double speed) {
        if (ClientConfig.ownBlasts()) {
            RandomSource r = RandomSource.create();
            float[] dust = dust(ground);
            int i = 0;

            for (int n = count(r, 4.0 * size) + 1; i < n; i++) {
                double a = r.nextDouble() * Math.PI * 2.0;
                double sp = speed * (0.5 + 0.5 * r.nextDouble());
                float g = 0.85F + 0.12F * r.nextFloat();
                PixelParticle p = puff(
                    r,
                    foot.add(Math.cos(a) * 1.5, 0.3, Math.sin(a) * 1.5),
                    new Vec3(Math.cos(a) * sp, 0.4, Math.sin(a) * sp),
                    (0.45 + 0.2 * r.nextDouble()) * size,
                    (1.2 + 0.4 * r.nextDouble()) * size,
                    2.5 + 1.5 * r.nextDouble(),
                    dust[0] * g,
                    dust[1] * g,
                    dust[2] * g,
                    2.4,
                    0.1,
                    3.0,
                    0.0,
                    0.5,
                    0.4,
                    1.5
                );
                if (p != null) {
                    p.floor = foot.y;
                    p.see(0.7F, 0.55F, 0.45F).lifelike();
                }
            }
        }
    }

    private static void gas(RandomSource r, Vec3 at, Vec3 v, double size, double grow, double seconds, double drag, double lift, double sink, double floor) {
        float g = 0.88F + 0.08F * r.nextFloat();
        PixelParticle p = puff(r, at, v, size, grow, seconds, g, g, g * 0.98F, drag, lift, 4.0, sink, 0.6, 0.5, 1.5);
        if (p != null) {
            p.floor = floor;
            p.see(0.6F, 0.4F, 0.45F).lifelike();
        }
    }

    public static void thread(Vec3 at, double size, boolean dark) {
        RandomSource r = RandomSource.create();
        float g = dark ? 0.12F + 0.06F * r.nextFloat() : 0.24F + 0.08F * r.nextFloat();
        PixelParticle p = puff(
            r,
            at,
            new Vec3(r.nextGaussian() * 0.15, 0.3, r.nextGaussian() * 0.15),
            0.35 * size,
            1.4 * size,
            4.0 + 2.0 * r.nextDouble(),
            g,
            g,
            g,
            1.0,
            0.3,
            3.0,
            0.0,
            0.6,
            0.5,
            1.5
        );
        if (p != null) {
            p.pale(0.42F, 0.42F, 0.42F, ticks(4.0)).see(0.8F, 0.5F, 0.45F).lifelike();
        }
    }

    public static void flame(Vec3 at, double size, double seconds) {
        RandomSource r = RandomSource.create();
        PixelParticle p = sprite(PixelParticle.Kind.FIRE, r, at, size, seconds);
        if (p != null) {
            p.velocity(perTick(r.nextGaussian() * 0.15), perTick(0.8 + 0.6 * r.nextDouble()), perTick(r.nextGaussian() * 0.15));
            p.keep = keep(1.5);
        }
    }

    public static void smoulder(double x, double y, double z, float size) {
        if (spots.size() >= 40) {
            spots.remove(0);
        }

        RandomSource r = RandomSource.create();
        spots.add(new PixelBlasts.Spot(x, y, z, size, Math.round((50 + r.nextInt(110)) * Mth.clamp(size * 3.0F, 0.6F, 1.6F))));
    }

    private static void smoulder(ClientLevel level) {
        RandomSource r = level.random;
        Vec3 eye = ClientSounds.listener();
        Iterator<PixelBlasts.Spot> it = spots.iterator();

        while (it.hasNext()) {
            PixelBlasts.Spot p = it.next();
            if (++p.age >= p.life) {
                it.remove();
            } else if (!(eye.distanceToSqr(p.x, p.y, p.z) > 25600.0)) {
                float fade = 1.0F - (float)p.age / p.life;
                if (r.nextFloat() < 0.35F * fade + 0.1F) {
                    flame(new Vec3(p.x + r.nextGaussian() * 0.1, p.y + 0.15, p.z + r.nextGaussian() * 0.1), 0.45 + 0.35 * p.size, 0.3);
                }

                if (p.age % 5 == 0) {
                    smoke(new Vec3(p.x, p.y + 0.4, p.z), 0.45, 0.3F, 2.2, 0.8);
                }
            }
        }
    }

    static float[] dust(@Nullable BlockState ground) {
        int c = ground == null ? -4152186 : VehicleEffects.dustColour(ground);
        float r = (c >> 16 & 0xFF) / 255.0F * 0.95F;
        float g = (c >> 8 & 0xFF) / 255.0F * 0.95F;
        float b = (c & 0xFF) / 255.0F * 0.95F;
        return new float[]{Mth.lerp(0.2F, r, 0.72F), Mth.lerp(0.2F, g, 0.68F), Mth.lerp(0.2F, b, 0.64F)};
    }

    private static final class Column {
        final Vec3 c;
        final double k;
        final double burns;
        final double rate;
        final RandomSource r = RandomSource.create();
        final int salt = (int)(Math.random() * 20.0);
        double t;
        double next = 0.3;
        double strength = 1.0;
        double blocks;
        double blocksK;
        double quiet;
        Vec3 base;
        @Nullable
        Vec3[] vent;

        Column(Vec3 c, double k, double burns, double rate) {
            this.c = c;
            this.base = c;
            this.k = k;
            this.burns = burns;
            this.rate = rate;
        }
    }

    private record Halo(PixelParticle p, long until) {
    }

    private static final class Lit {
        final List<PixelBlasts.LitPuff> puffs = new ArrayList<>();
        final long start = PixelBlasts.ticks;
        final double k;
        Vec3 heart = Vec3.ZERO;
        double spread;
        double width;

        Lit(double k) {
            this.k = k;
        }
    }

    private record LitPuff(PixelParticle p, float core) {
    }

    private static final class Pall {
        final GroundFires.Fire fire;
        final double s;
        final double q;
        final double dx;
        final double dz;
        final RandomSource r = RandomSource.create();
        double t;
        double next;
        double quiet;
        int ticks;
        @Nullable
        Vec3[] vent;

        Pall(GroundFires.Fire fire, double s, double q, double dx, double dz) {
            this.fire = fire;
            this.s = s;
            this.q = q;
            this.dx = dx;
            this.dz = dz;
        }
    }

    private record Pending(long tick, Runnable run) {
    }

    private static final class Spot {
        final double x;
        final double y;
        final double z;
        final float size;
        final int life;
        int age;

        Spot(double x, double y, double z, float size, int life) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.size = size;
            this.life = life;
        }
    }
}
