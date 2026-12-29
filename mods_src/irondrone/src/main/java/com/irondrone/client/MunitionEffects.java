package com.irondrone.client;

import com.irondrone.client.light.DynamicLights;
import com.irondrone.client.particle.ModParticleProviders;
import com.irondrone.client.particle.PixelParticle;
import com.irondrone.entity.BanderolEntity;
import com.irondrone.entity.Fragments;
import com.irondrone.entity.GuidedMunition;
import com.irondrone.entity.Kh101Entity;
import com.irondrone.entity.StormShadowEntity;
import com.irondrone.entity.TaurusEntity;
import com.irondrone.entity.WarheadBlast;
import com.irondrone.registry.ModParticles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jetbrains.annotations.Nullable;

public final class MunitionEffects {
    private static final double NOZZLE_BACK = 2.85;
    private static final double NOZZLE_UP = 0.3125;
    private static final int START_SMOKE = 26;
    private static final double FINE_SEEN = 128.0;
    private static final double CLOSE_SEEN = 256.0;
    private static final float BLASTS_FULL = 3.0F;
    private static float blastLoad;
    private static long blastTick;
    private static final double BLAST_CLOUD = 3.0;
    private static final double BLAST_BACK = 6.0;
    private static final double CELL_CLOUD = 1.6;
    private static final double ROCKET_CLOUD = 4.0;
    private static final double CANISTER_CLOUD = 3.2;
    private static final double CLOUD_BACK = 3.6;
    private static final double GROUND_BLAST = 20.0;
    private static final int IMPACTS_PER_TICK = 10;
    private static long impactTick;
    private static int impactsThisTick;
    private static final int BURSTS_PER_TICK = 4;
    private static long burstTick;
    private static int burstsThisTick;
    private static final int FRAGMENT_STRIKES = 70;
    private static final double FRAGMENTS_SEEN = 64.0;
    private static final int GLITTER = 1500;
    private static final int GLITTER_WINDOW = 45;

    private MunitionEffects() {
    }

    static void tick(GuidedMunition m) {
        if (m.fallsFree()) {
            offPylon(m);
        }

        if (m.engineRunning()) {
            Level level = m.level();
            RandomSource r = level.random;
            double cy = m.spec().centerY();
            Vec3 back = m.forward().scale(-1.0);
            boolean jet = m.jetEngine();
            if (m.getState() == GuidedMunition.State.LAUNCH && m.rocketLaunch()) {
                SmokeTrails.feed(m, SmokeTrails.Style.MISSILE, 1, cy, jet ? 1.9 : 1.5, 0.0, 1.1, 1.0, 0.55);
                if (m.tickCount % 2 == 0) {
                    Vec3 tail = m.localToWorld(0.0, cy, jet ? -1.9 : -1.5, 0.0F);
                    far(level, (ParticleOptions)ModParticles.FIREBALL.get(), tail, back.scale(0.08).add(jitter(r, 0.02)));
                }
            }

            for (GuidedMunition.PartKind side : new GuidedMunition.PartKind[]{GuidedMunition.PartKind.WING_RIGHT, GuidedMunition.PartKind.WING_LEFT}) {
                double sx = side == GuidedMunition.PartKind.WING_RIGHT ? 1.0 : -1.0;
                GuidedMunition.WingState ws = m.wing(side);
                double flown = m.getDeltaMovement().length();
                if (ws == GuidedMunition.WingState.DAMAGED) {
                    Vec3 at = m.localToWorld(sx * 0.6, cy - 0.1, -0.3, 0.0F);
                    PixelBlasts.damaged(at.add(back.scale(Math.max(1.4, flown))), at);
                } else if (ws == GuidedMunition.WingState.OFF && m.getState() == GuidedMunition.State.FALLING) {
                    wreckSmoke(m, side == GuidedMunition.PartKind.WING_RIGHT ? 1 : 2, sx * 0.25, cy - 0.1, r);
                }
            }

            if (m.getState() == GuidedMunition.State.FALLING
                && m.wing(GuidedMunition.PartKind.WING_RIGHT) != GuidedMunition.WingState.OFF
                && m.wing(GuidedMunition.PartKind.WING_LEFT) != GuidedMunition.WingState.OFF) {
                wreckSmoke(m, 0, 0.0, cy, r);
            }
        }
    }

    private static Vec3 nozzle(GuidedMunition m) {
        return m.localToWorld(0.0, 0.3125, -2.85, 1.0F).add(m.drawnOffset(1.0F));
    }

    private static void offPylon(GuidedMunition m) {
        if (m.dropAge() == 1) {
            Level level = m.level();
            double top = m.spec().centerY() + 0.4;
            Vec3 off = m.drawnOffset(1.0F);
            Vec3 way = m.getDeltaMovement();

            for (int end = -1; end <= 1; end += 2) {
                PixelBlasts.vent(m.localToWorld(0.0, top, end * 0.7, 1.0F).add(off), way);
            }

            Vec3 at = m.position().add(off);
            level.playLocalSound(at.x, at.y, at.z, SoundEvents.PISTON_EXTEND, SoundSource.NEUTRAL, 4.0F, 0.55F, false);
            level.playLocalSound(at.x, at.y, at.z, SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.NEUTRAL, 4.0F, 0.6F, false);
        }

        int lit = m.litAge();
        if (lit > 0 && lit <= 26) {
            Vec3 to = nozzle(m);
            PixelBlasts.spooling(to.subtract(m.seenVelocity()), to, 1.0 - lit / 27.0);
        }
    }

    private static void wreckSmoke(GuidedMunition m, int nozzle, double side, double lift, RandomSource r) {
        Vec3 at = m.localToWorld(side, lift, -0.2, 0.0F);
        PixelBlasts.burning(at.subtract(m.getDeltaMovement()), at, nozzle == 0 ? 1.0 : 0.7, true);
    }

    static void event(GuidedMunition m, byte event) {
        switch (event) {
            case 80:
                explosion(m);
                break;
            case 81:
                wingTorn(m, 1.0);
                break;
            case 82:
                wingTorn(m, -1.0);
                break;
            case 83:
                hit(m);
                break;
            case 84:
                launch(m);
                break;
            case 85:
                graze(m);
                break;
            case 86:
                ignite(m);
                break;
            case 87:
                DroneWrecks.burst(m, false);
                break;
            case 88:
                crash(m);
                break;
            case 89:
                DroneWrecks.burst(m, true);
        }
    }

    private static void launch(GuidedMunition m) {
        Level level = m.level();
        RandomSource r = level.random;
        Vec3 tail = m.localToWorld(0.0, m.spec().centerY(), -1.5, 0.0F);
        DynamicLights.flash(tail, 15, 6);

        for (int i = 0; i < 10; i++) {
            far(level, (ParticleOptions)ModParticles.FIREBALL.get(), tail, jitter(r, 0.08));
        }

        for (int i = 0; i < 24; i++) {
            Vec3 dir = randomUnit(r);
            far(level, (ParticleOptions)ModParticles.WHITE_SMOKE.get(), tail.add(jitter(r, 0.3)), new Vec3(dir.x * 0.15, Math.abs(dir.y) * 0.05, dir.z * 0.15));
        }
    }

    private static void ignite(GuidedMunition m) {
        Level level = m.level();
        if (m.fallsFree()) {
            Vec3 at = nozzle(m);
            DynamicLights.flash(at, 9, 4);

            for (int i = 0; i < 3; i++) {
                PixelBlasts.flame(at.add(jitter(level.random, 0.08)), 0.45, 0.2);
            }

            level.playLocalSound(at.x, at.y, at.z, SoundEvents.FIRECHARGE_USE, SoundSource.NEUTRAL, 3.0F, 0.55F, false);
        } else {
            RandomSource r = level.random;
            Vec3 tail = m.localToWorld(0.0, m.spec().centerY(), -1.9, 0.0F);
            Vec3 back = m.forward().scale(-1.0);
            DynamicLights.flash(tail, 12, 4);

            for (int i = 0; i < 5; i++) {
                far(level, (ParticleOptions)ModParticles.FIREBALL.get(), tail.add(back.scale(i * 0.3)), back.scale(0.1).add(jitter(r, 0.04)));
            }

            for (int i = 0; i < 8; i++) {
                far(level, (ParticleOptions)ModParticles.WHITE_SMOKE.get(), tail.add(back.scale(r.nextDouble() * 1.5)), back.scale(0.05).add(jitter(r, 0.03)));
            }
        }
    }

    private static void hit(GuidedMunition m) {
        Level level = m.level();
        Vec3 c = m.localToWorld(0.0, m.spec().centerY(), 0.0, 0.0F);
        DynamicLights.flash(c, 14, 5);
        AirIntercepts.burst(c, 1.2F);
    }

    private static void graze(GuidedMunition m) {
        Level level = m.level();
        RandomSource r = level.random;
        Vec3 c = m.localToWorld(0.0, m.spec().centerY(), 0.0, 0.0F).add(jitter(r, 0.4));

        for (int i = 0; i < 2; i++) {
            add(level, (ParticleOptions)ModParticles.SPARK.get(), c, randomUnit(r).scale(0.1 + r.nextDouble() * 0.15));
        }
    }

    private static void wingTorn(GuidedMunition m, double side) {
        DroneWrecks.wingOff(m, side > 0.0 ? GuidedMunition.PartKind.WING_RIGHT : GuidedMunition.PartKind.WING_LEFT);
        Level level = m.level();
        RandomSource r = level.random;
        double cy = m.spec().centerY();
        Vec3 root = m.localToWorld(side * 0.3, cy - 0.1, -0.2, 0.0F);
        BlockParticleOption debris = new BlockParticleOption(ParticleTypes.BLOCK, skin(m));

        for (int i = 0; i < 30; i++) {
            Vec3 out = m.localToWorld(side * (0.3 + r.nextDouble() * 1.1), cy - 0.1, -0.6 + r.nextDouble() * 0.9, 0.0F);
            add(level, debris, out, jitter(r, 0.25).add(0.0, 0.1, 0.0));
        }

        for (int i = 0; i < 25; i++) {
            far(level, (ParticleOptions)ModParticles.SPARK.get(), root, randomUnit(r).scale(0.2 + r.nextDouble() * 0.3));
        }

        for (int i = 0; i < 4; i++) {
            PixelBlasts.flame(root.add(jitter(r, 0.3)), 0.9 + r.nextDouble() * 0.5, 0.35);
        }

        for (int i = 0; i < 8; i++) {
            PixelBlasts.smoke(root.add(jitter(r, 0.4)), 0.7 + r.nextDouble() * 0.4, 0.22F + r.nextFloat() * 0.08F, 3.5, 0.4);
        }
    }

    private static void crash(GuidedMunition m) {
        DroneWrecks.crash(m);
        Level level = m.level();
        Vec3 c = m.position().add(0.0, m.spec().centerY(), 0.0);
        float power = 2.5F;
        DynamicLights.flash(c, 13, 14);
        SkyGlow.flare(c, power, true);
        BlastFlash.blast(c, power);
        NetCloth.blast(c, power);
        Vec3 struck = groundTop(level, c);
        if (struck != null) {
            GroundFires.start(struck, 3.0F);
            PixelBlasts.ground(
                level, new Vec3(c.x, struck.y, c.z), 4.0F, groundBelow(level, c), true, detail(level, ClientSounds.listener().distanceTo(c)), false
            );
        } else {
            PixelBlasts.air(level, c, 0.8, m.getDeltaMovement(), detail(level, ClientSounds.listener().distanceTo(c)));
        }
    }

    private static void explosion(GuidedMunition m) {
        Vec3 c = m.localToWorld(0.0, m.spec().centerY(), 0.0, 0.0F);
        if (m.shotApart() && groundTop(m.level(), c) == null && waterBelow(m.level(), c) == null) {
            AirIntercepts.burst(c, 2.4F);
        } else {
            blast(m.level(), c, m.spec().explosionPower(), skin(m), false, true, m.leavesPlume() && WarheadBlast.building(m.level(), c));
        }
    }

    public static void blast(Level level, Vec3 c, float power, @Nullable BlockState skin) {
        blast(level, c, power, skin, false);
    }

    public static void blast(Level level, Vec3 c, float power, @Nullable BlockState skin, boolean onGround) {
        blast(level, c, power, skin, onGround, true);
    }

    public static void blast(Level level, Vec3 c, float power, @Nullable BlockState skin, boolean onGround, boolean lingering) {
        blast(level, c, power, skin, onGround, lingering, false);
    }

    public static void blast(Level level, Vec3 c, float power, @Nullable BlockState skin, boolean onGround, boolean lingering, boolean plume) {
        RandomSource r = level.random;
        BlockState ground = groundBelow(level, c);
        double off = ClientSounds.listener().distanceTo(c);
        float q = detail(level, off);
        DynamicLights.flash(c, 15, 30 + Math.round(3.0F * power));
        Vec3 struck = groundTop(level, c);
        if (struck == null && onGround && !level.isLoaded(BlockPos.containing(c))) {
            struck = c;
        }

        SkyGlow.flare(c, power, struck != null);
        BlastFlash.blast(c, power);
        NetCloth.blast(c, power);
        Vec3 water = struck == null ? waterBelow(level, c) : null;
        if (struck != null) {
            if (power >= 3.0F && lingering) {
                GroundFires.start(struck, power);
            }

            PixelBlasts.ground(level, new Vec3(c.x, struck.y, c.z), power, ground, lingering, q, plume);
            ClientSounds.debrisRain(struck, power, ground);
        } else if (water != null) {
            PixelBlasts.water(level, water, power, q);
        } else {
            PixelBlasts.air(level, c, Math.sqrt(power / 8.0), Vec3.ZERO, q);
        }

        if (skin != null && off < 128.0 && ClientConfig.ownBlasts()) {
            BlockParticleOption shards = new BlockParticleOption(ParticleTypes.BLOCK, skin);

            for (int i = count(r, 40.0F * q); i > 0; i--) {
                add(level, shards, c, randomUnit(r).scale(0.5 + r.nextDouble() * 0.6).add(0.0, 0.3, 0.0));
            }
        }
    }

    private static void scrap(Vec3 at, Vec3 velocity, float size) {
        Particle p = Minecraft.getInstance()
            .particleEngine
            .createParticle((ParticleOptions)ModParticles.FIRE_DEBRIS.get(), at.x, at.y, at.z, velocity.x, velocity.y, velocity.z);
        if (p != null && size != 1.0F) {
            p.scale(size);
        }
    }

    @Nullable
    private static Vec3 waterBelow(Level level, Vec3 c) {
        MutableBlockPos pos = BlockPos.containing(c).mutable();

        for (int i = 0; i < 5; i++) {
            BlockState state = level.getBlockState(pos);
            if (state.getFluidState().is(FluidTags.WATER)) {
                return waterAbove(level, new Vec3(c.x, pos.getY() + 0.5, c.z));
            }

            if (!state.isAir()) {
                return null;
            }

            pos.move(0, -1, 0);
        }

        return null;
    }

    static float detail(Level level, double off) {
        long now = level.getGameTime();
        long since = now - blastTick;
        blastLoad = (since >= 0L && since <= 200L ? blastLoad * (float)Math.pow(0.85, since) : 0.0F) + 1.0F;
        blastTick = now;
        float load = blastLoad <= 3.0F ? 1.0F : 3.0F / blastLoad;
        float seen = (float)Mth.clamp(1.0 - (off - 96.0) / 600.0 * 0.6, 0.4, 1.0);
        return Math.max(0.12F, load * seen);
    }

    private static int count(RandomSource r, double n) {
        int whole = (int)n;
        return r.nextDouble() < n - whole ? whole + 1 : whole;
    }

    private static void later(ParticleOptions particle, Vec3 pos, Vec3 velocity, int delay) {
        ModParticleProviders.delay(
            Minecraft.getInstance().particleEngine.createParticle(particle, pos.x, pos.y, pos.z, velocity.x, velocity.y, velocity.z), delay
        );
    }

    public static void missileLaunch(Level level, Vec3 tube, Vec3 dir, Vec3 ground) {
        RandomSource r = level.random;
        Vec3 back = dir.scale(-1.0);
        if (dir.y > 0.8) {
            LaunchClouds.wisp(tube.add(0.0, 0.48, 0.0), 1.6);
        } else {
            level.addAlwaysVisibleParticle((ParticleOptions)ModParticles.FLASH.get(), true, tube.x, tube.y, tube.z, 1.6, 0.0, 0.0);
            DynamicLights.flash(tube, 15, 6);
            if (SkyGlow.night(1.0F) > 0.15F) {
                BlastFlash.motor(tube, 3.0F, 1.0F);
            }

            for (int i = 0; i < 8; i++) {
                far(
                    level,
                    (ParticleOptions)ModParticles.FLAME_JET.get(),
                    tube.add(back.scale(0.3)),
                    back.scale(0.25 + r.nextDouble() * 0.15).add(jitter(r, 0.05))
                );
            }

            far(level, (ParticleOptions)ModParticles.FIREBALL.get(), tube, back.scale(0.1).add(jitter(r, 0.03)));
            Vec3 behind = new Vec3(back.x, 0.0, back.z);
            behind = behind.lengthSqr() > 1.0E-4 ? behind.normalize().scale(6.0) : Vec3.ZERO;
            LaunchClouds.wisp(new Vec3(tube.x + behind.x, ground.y + 1.35, tube.z + behind.z), 3.0);
            BlockState under = level.getBlockState(BlockPos.containing(ground).below());
            if (VehicleEffects.dustiness(under) > 0.0F) {
                ColorParticleOption dust = ColorParticleOption.create((ParticleType)ModParticles.DUST.get(), VehicleEffects.dustColour(under));

                for (int i = 0; i < 7; i++) {
                    double a = r.nextDouble() * Math.PI * 2.0;
                    far(level, dust, ground.add(0.0, 0.2, 0.0), new Vec3(Math.cos(a) * 0.2, 0.03, Math.sin(a) * 0.2));
                }
            }
        }
    }

    public static void himarsLaunch(Level level, Vec3 tube, Vec3 dir, double length, Vec3 ground) {
        rocketLaunch(level, tube, dir, length, ground, false);
    }

    private static void rocketLaunch(Level level, Vec3 tube, Vec3 dir, double length, Vec3 ground, boolean sam) {
        RandomSource r = level.random;
        Vec3 back = dir.scale(-1.0);
        Vec3 rear = tube.add(back.scale(length));
        MuzzleFlames.rocket(tube, dir, rear, ground.y);
        DynamicLights.flash(rear, 15, 30);
        DynamicLights.flash(ground.add(0.0, 1.0, 0.0), 15, 24);
        if (SkyGlow.night(1.0F) > 0.15F) {
            BlastFlash.blast(rear, 5.0F);
            SkyGlow.flare(rear, 4.0F, true);
        }

        for (int i = 0; i < 6; i++) {
            far(
                level,
                (ParticleOptions)ModParticles.FIREBALL.get(),
                rear.add(back.scale(2.0 + r.nextDouble() * 3.0)),
                back.scale(0.2 + r.nextDouble() * 0.2).add(jitter(r, 0.08))
            );
        }

        for (int i = 0; i < 2; i++) {
            far(
                level,
                (ParticleOptions)ModParticles.FIREBALL_BIG.get(),
                rear.add(back.scale(1.5 + r.nextDouble() * 2.0)),
                new Vec3(1.4 + r.nextDouble() * 0.9, 0.02, 0.0)
            );
        }

        for (int i = 0; i < 28; i++) {
            far(level, (ParticleOptions)ModParticles.SPARK.get(), rear, back.scale(0.6 + r.nextDouble() * 0.8).add(jitter(r, 0.3)).add(0.0, 0.1, 0.0));
        }

        Vec3 behind = new Vec3(back.x, 0.0, back.z);
        behind = behind.lengthSqr() > 1.0E-4 ? behind.normalize().scale(3.6) : Vec3.ZERO;
        double cloud = sam ? 3.2 : 4.0;
        LaunchClouds.wisp(new Vec3(rear.x + behind.x, ground.y + cloud * 0.45, rear.z + behind.z), cloud);
        BlockState under = level.getBlockState(BlockPos.containing(ground).below());
        if (VehicleEffects.dustiness(under) > 0.0F) {
            ColorParticleOption dust = ColorParticleOption.create((ParticleType)ModParticles.DUST.get(), VehicleEffects.dustColour(under));

            for (int i = 0; i < (sam ? 10 : 14); i++) {
                double a = r.nextDouble() * Math.PI * 2.0;
                double v = 0.4 + r.nextDouble() * 0.5;
                far(level, dust, ground.add(back.scale(2.0)).add(0.0, 0.3, 0.0), new Vec3(Math.cos(a) * v, 0.05, Math.sin(a) * v));
            }
        }
    }

    public static void patriotLaunch(Level level, Vec3 mouth, Vec3 dir, double length, Vec3 ground) {
        rocketLaunch(level, mouth, dir, length, ground, true);
        RandomSource r = level.random;
        level.addAlwaysVisibleParticle((ParticleOptions)ModParticles.FLASH.get(), true, mouth.x, mouth.y, mouth.z, 2.2, 0.0, 0.0);

        for (int i = 0; i < 6; i++) {
            far(
                level,
                (ParticleOptions)ModParticles.FIREBALL.get(),
                mouth.add(dir.scale(0.5 + r.nextDouble())),
                dir.scale(0.15 + r.nextDouble() * 0.1).add(jitter(r, 0.06))
            );
        }

        for (int i = 0; i < 12; i++) {
            far(level, (ParticleOptions)ModParticles.SPARK.get(), mouth, dir.scale(0.4 + r.nextDouble() * 0.5).add(jitter(r, 0.25)));
        }

        LaunchClouds.wisp(mouth.add(dir.scale(1.5)), 1.6);
    }

    public static void s300Launch(Level level, Vec3 mouth, Vec3 dir, Vec3 ground) {
        coldThrow(level, mouth, dir, ground, 1.0F);
    }

    public static void coldThrow(Level level, Vec3 mouth, Vec3 dir, Vec3 ground, float size) {
        RandomSource r = level.random;
        Vec3 a = dir.cross(new Vec3(0.0, 0.0, 1.0));
        a = a.lengthSqr() < 1.0E-4 ? new Vec3(1.0, 0.0, 0.0) : a.normalize();
        Vec3 b = dir.cross(a).normalize();
        if (ClientConfig.ownBlasts()) {
            PixelBlasts.coldGas(mouth, dir, a, b, size, ground.y);
        } else {
            int i = 0;

            for (int n = Math.round(5.0F * size) + 2; i < n; i++) {
                double k = (double)i / n;
                far(
                    level,
                    (ParticleOptions)ModParticles.LAUNCH_CLOUD.get(),
                    mouth.add(dir.scale(0.3 + k * 1.5)),
                    dir.scale((0.08 + 0.42 * (1.0 - k)) * (0.8 + r.nextDouble() * 0.4) * Math.sqrt(size)).add(jitter(r, 0.025))
                );
            }

            double turn = r.nextDouble() * Math.PI * 2.0;
            int ix = 0;

            for (int n = Math.round(6.0F * size) + 3; ix < n; ix++) {
                double t = turn + (ix + r.nextDouble() * 0.5) / n * Math.PI * 2.0;
                Vec3 out = a.scale(Math.cos(t)).add(b.scale(Math.sin(t)));
                far(
                    level,
                    (ParticleOptions)ModParticles.GUN_SMOKE.get(),
                    mouth,
                    dir.scale(0.04 + r.nextDouble() * 0.06).add(out.scale((0.2 + r.nextDouble() * 0.14) * size))
                );
            }

            ix = 0;

            for (int n = Math.round(2.0F * size); ix < n; ix++) {
                double t = r.nextDouble() * Math.PI * 2.0;
                Vec3 out = a.scale(Math.cos(t)).add(b.scale(Math.sin(t)));
                far(
                    level,
                    (ParticleOptions)ModParticles.LAUNCH_CLOUD.get(),
                    mouth.add(out.scale(0.6)),
                    out.scale(0.08 + r.nextDouble() * 0.06).add(dir.scale(-0.06 - r.nextDouble() * 0.05))
                );
            }
        }

        LaunchClouds.wisp(mouth.add(dir.scale(1.2)), 1.6 * size);
        BlockState under = level.getBlockState(BlockPos.containing(ground).below());
        if (VehicleEffects.dustiness(under) > 0.0F) {
            if (ClientConfig.ownBlasts()) {
                PixelBlasts.launchDust(ground, under, size, 10.0F * size);
            } else {
                ColorParticleOption dust = ColorParticleOption.create((ParticleType)ModParticles.DUST.get(), VehicleEffects.dustColour(under));
                int i = 0;

                for (int n = Math.round(10.0F * size); i < n; i++) {
                    double t = r.nextDouble() * Math.PI * 2.0;
                    double v = (0.25 + r.nextDouble() * 0.25) * size;
                    far(level, dust, ground.add(Math.cos(t) * 1.5, 0.2, Math.sin(t) * 1.5), new Vec3(Math.cos(t) * v, 0.03, Math.sin(t) * v));
                }
            }
        }

        ClientSounds.coldThrow(mouth.x, mouth.y, mouth.z, size);
    }

    public static void coldIgnite(Level level, Vec3 fire, Vec3 dir, float size) {
        RandomSource r = level.random;
        Vec3 back = dir.scale(-1.0);
        Vec3 a = dir.cross(new Vec3(0.0, 0.0, 1.0));
        a = a.lengthSqr() < 1.0E-4 ? new Vec3(1.0, 0.0, 0.0) : a.normalize();
        Vec3 b = dir.cross(a).normalize();
        level.addAlwaysVisibleParticle((ParticleOptions)ModParticles.FLASH.get(), true, fire.x, fire.y, fire.z, 3.2 * size, 0.0, 0.0);
        DynamicLights.flash(fire, 15, 14);
        if (SkyGlow.night(1.0F) > 0.15F) {
            BlastFlash.motor(fire, 5.0F * size, 1.0F);
            SkyGlow.flare(fire, 4.0F * size, true);
        }

        int i = 0;

        for (int n = Math.round(14.0F * size); i < n; i++) {
            far(
                level,
                (ParticleOptions)ModParticles.FLAME_JET.get(),
                fire.add(back.scale(0.3 + r.nextDouble() * 0.6)),
                back.scale(0.45 + r.nextDouble() * 0.45).add(jitter(r, 0.07))
            );
        }

        i = 0;

        for (int n = Math.round(6.0F * size); i < n; i++) {
            far(
                level,
                (ParticleOptions)ModParticles.FIREBALL.get(),
                fire.add(back.scale(0.6 + r.nextDouble() * 2.0)),
                back.scale(0.15 + r.nextDouble() * 0.15).add(jitter(r, 0.08))
            );
        }

        i = 0;

        for (int n = Math.round(24.0F * size); i < n; i++) {
            far(level, (ParticleOptions)ModParticles.SPARK.get(), fire, back.scale(0.4 + r.nextDouble() * 0.7).add(jitter(r, 0.35)));
        }

        if (ClientConfig.ownBlasts()) {
            PixelBlasts.igniteRing(fire.add(back.scale(0.8)), back, a, b, size);
        } else {
            double turn = r.nextDouble() * Math.PI * 2.0;
            int ix = 0;

            for (int n = Math.round(6.0F * size) + 3; ix < n; ix++) {
                double t = turn + (ix + r.nextDouble() * 0.5) / n * Math.PI * 2.0;
                Vec3 out = a.scale(Math.cos(t)).add(b.scale(Math.sin(t)));
                far(
                    level,
                    (ParticleOptions)ModParticles.LAUNCH_CLOUD.get(),
                    fire.add(back.scale(0.8)).add(out.scale(0.4)),
                    out.scale((0.22 + r.nextDouble() * 0.16) * size).add(back.scale(0.05))
                );
            }
        }

        LaunchClouds.wisp(fire.add(back.scale(1.5)), 2.0F * size);
        i = level.getHeight(Types.MOTION_BLOCKING, Mth.floor(fire.x), Mth.floor(fire.z));
        double h = fire.y - i;
        if (h > 0.0 && h < 20.0) {
            double k = 1.0 - h / 20.0;
            Vec3 foot = new Vec3(fire.x, i + 0.2, fire.z);
            LaunchClouds.wisp(foot.add(0.0, 0.9 * size, 0.0), 2.0F * size * (0.5 + 0.5 * k));
            BlockState under = level.getBlockState(BlockPos.containing(foot).below());
            if (VehicleEffects.dustiness(under) > 0.0F) {
                if (ClientConfig.ownBlasts()) {
                    PixelBlasts.launchDust(foot, under, size * (0.4 + 0.6 * k), 15.0F * size);
                } else {
                    ColorParticleOption dust = ColorParticleOption.create((ParticleType)ModParticles.DUST.get(), VehicleEffects.dustColour(under));
                    int ix = 0;

                    for (int n = Math.round(12.0F * size * (float)k); ix < n; ix++) {
                        double t = r.nextDouble() * Math.PI * 2.0;
                        double v = (0.35 + r.nextDouble() * 0.4) * size;
                        far(level, dust, foot.add(Math.cos(t), 0.0, Math.sin(t)), new Vec3(Math.cos(t) * v, 0.04, Math.sin(t) * v));
                    }
                }
            }
        }
    }

    public static void tubeKick(Level level, Vec3 mouth, Vec3 dir, double back) {
        RandomSource r = level.random;
        Vec3 rear = mouth.subtract(dir.scale(back));
        Vec3 behind = dir.scale(-1.0);
        level.addAlwaysVisibleParticle((ParticleOptions)ModParticles.FLASH.get(), true, rear.x, rear.y, rear.z, 0.7, 0.0, 0.0);
        DynamicLights.flash(rear, 12, 3);
        if (ClientConfig.ownBlasts()) {
            PixelBlasts.noseJet(mouth, dir, 0.45);
            PixelBlasts.noseJet(rear, behind, 0.9);
        } else {
            for (int i = 0; i < 4; i++) {
                far(level, (ParticleOptions)ModParticles.GUN_SMOKE.get(), mouth, dir.scale(0.08 + r.nextDouble() * 0.08).add(jitter(r, 0.03)));
            }

            for (int i = 0; i < 8; i++) {
                far(level, (ParticleOptions)ModParticles.GUN_SMOKE.get(), rear, behind.scale(0.25 + r.nextDouble() * 0.25).add(jitter(r, 0.06)));
            }
        }

        for (int i = 0; i < 3; i++) {
            far(level, (ParticleOptions)ModParticles.FLAME_JET.get(), rear, behind.scale(0.2 + r.nextDouble() * 0.15).add(jitter(r, 0.04)));
        }

        LaunchClouds.add(rear.add(behind.scale(1.2)), 1.3);
    }

    public static void noseJets(Level level, Vec3 nose, Vec3 push, float size) {
        if (ClientConfig.ownBlasts()) {
            PixelBlasts.noseJet(nose, push, size);
        } else {
            RandomSource r = level.random;

            for (int i = 0; i < 2; i++) {
                far(level, (ParticleOptions)ModParticles.GUN_SMOKE.get(), nose, push.scale((0.16 + r.nextDouble() * 0.1) * size).add(jitter(r, 0.015)));
            }
        }
    }

    public static void howitzerShot(Level level, Vec3 muzzle, Vec3 dir, Vec3 ground) {
        RandomSource r = level.random;
        Vec3 side = dir.cross(new Vec3(0.0, 1.0, 0.0));
        side = side.lengthSqr() < 1.0E-4 ? new Vec3(1.0, 0.0, 0.0) : side.normalize();
        Vec3 mouth = muzzle.add(dir.scale(0.4));
        MuzzleFlames.gun(muzzle, dir, side, 1.0F);
        DynamicLights.flash(mouth, 15, 8);
        if (SkyGlow.night(1.0F) > 0.15F) {
            BlastFlash.blast(mouth, 4.0F);
            SkyGlow.flare(mouth, 3.0F, true);
        }

        for (int i = 0; i < 5; i++) {
            far(
                level,
                (ParticleOptions)ModParticles.FIREBALL.get(),
                mouth.add(dir.scale(2.0 + r.nextDouble() * 3.0)),
                dir.scale(0.35 + r.nextDouble() * 0.3).add(jitter(r, 0.06))
            );
        }

        for (int i = 0; i < 26; i++) {
            far(
                level,
                (ParticleOptions)ModParticles.SPARK.get(),
                mouth.add(dir.scale(r.nextDouble() * 2.0)),
                dir.scale(0.6 + r.nextDouble() * 0.9).add(jitter(r, 0.22))
            );
        }

        GunHaze.howitzer(muzzle, dir, side, r);
        BlockState under = level.getBlockState(BlockPos.containing(ground).below());
        if (VehicleEffects.dustiness(under) > 0.0F) {
            ColorParticleOption dust = ColorParticleOption.create((ParticleType)ModParticles.DUST.get(), VehicleEffects.dustColour(under));
            Vec3 foot = new Vec3(muzzle.x, ground.y + 0.3, muzzle.z);

            for (int i = 0; i < 22; i++) {
                double a = r.nextDouble() * Math.PI * 2.0;
                double v = 0.3 + r.nextDouble() * 0.45;
                far(level, dust, foot.add(Math.cos(a) * 1.5, 0.0, Math.sin(a) * 1.5), new Vec3(Math.cos(a) * v, 0.04, Math.sin(a) * v));
            }
        }
    }

    public static void rocketMotor(Level level, Vec3 was, Vec3 now, Vec3 forward, int flown, float thrust) {
        Vec3 back = forward.scale(-1.0);
        Vec3 tail = now.add(back.scale(2.0));
        int light = Math.round(15.0F * thrust);
        if (light > 0) {
            DynamicLights.glow(tail, light);
        }

        int ground = level.getHeight(Types.MOTION_BLOCKING, Mth.floor(tail.x), Mth.floor(tail.z));
        double high = tail.y - ground;
        if (high > 6.0 && high < 60.0 && thrust > 0.2F) {
            DynamicLights.glow(new Vec3(tail.x, ground + 1.5, tail.z), (int)Math.round((15.0 - high * 0.15) * thrust));
        }

        float night = SkyGlow.night(1.0F);
        if (night > 0.05F && thrust > 0.05F) {
            BlastFlash.motor(tail, 4.0F, night * thrust);
        }
    }

    public static void clusterOpen(Level level, Vec3 at) {
        RandomSource r = level.random;
        level.addAlwaysVisibleParticle((ParticleOptions)ModParticles.FLASH.get(), true, at.x, at.y, at.z, 2.5, 0.0, 0.0);
        DynamicLights.flash(at, 13, 8);

        for (int i = 0; i < 8; i++) {
            far(level, (ParticleOptions)ModParticles.ROCKET_TRAIL.get(), at.add(jitter(r, 1.2)), jitter(r, 0.06));
        }

        for (int i = 0; i < 10; i++) {
            far(level, (ParticleOptions)ModParticles.FIREBALL.get(), at, randomUnit(r).scale(0.2));
        }

        for (int i = 0; i < 60; i++) {
            Vec3 d = randomUnit(r);
            far(level, (ParticleOptions)ModParticles.SPARK.get(), at, new Vec3(d.x * 0.7, -0.3 - Math.abs(d.y) * 0.6, d.z * 0.7));
        }
    }

    public static void farShot(Level level, Vec3 muzzle, Vec3 dir, boolean tracer) {
        farShot(level, muzzle, dir, tracer, 58.0, 1000.0);
    }

    public static void farShot(Level level, Vec3 muzzle, Vec3 dir, boolean tracer, double speed, double range) {
        if (tracer) {
            TracerRenderer.add(level, muzzle, dir, speed, range);
        }
    }

    public static void cannonShot(Level level, Vec3 muzzle, Vec3 dir, boolean tracer) {
        cannonShot(level, muzzle, dir, tracer, 58.0, 1000.0);
    }

    public static void mgShot(Level level, Vec3 muzzle, Vec3 dir, boolean tracer, double speed, double range) {
        RandomSource r = level.random;
        DynamicLights.flash(muzzle, 10, 1);
        GunHaze.mg(muzzle, dir, r);
        if (tracer) {
            TracerRenderer.add(level, muzzle, dir, speed, range);
        }
    }

    public static void cannonShot(Level level, Vec3 muzzle, Vec3 dir, boolean tracer, double speed, double range) {
        RandomSource r = level.random;
        DynamicLights.flash(muzzle, 13, 2);
        GunHaze.cannon(muzzle, dir, r);
        if (dir.y < 0.5 && r.nextFloat() < 0.6F) {
            MutableBlockPos down = BlockPos.containing(muzzle).mutable();
            int i = 0;

            while (i < 4) {
                BlockState ground = level.getBlockState(down);
                if (!ground.getCollisionShape(level, down).isEmpty()) {
                    if (ground.getFluidState().isEmpty()) {
                        ColorParticleOption dust = ColorParticleOption.create((ParticleType)ModParticles.IMPACT_DUST.get(), VehicleEffects.dustColour(ground));
                        Vec3 foot = new Vec3(muzzle.x + dir.x * 1.5, down.getY() + 1.1, muzzle.z + dir.z * 1.5);

                        for (int k = 0; k < 2; k++) {
                            double a = r.nextDouble() * Math.PI * 2.0;
                            far(level, dust, foot, new Vec3(Math.cos(a) * 0.18 + dir.x * 0.1, 0.02, Math.sin(a) * 0.18 + dir.z * 0.1));
                        }
                    }
                    break;
                }

                i++;
                down.move(0, -1, 0);
            }
        }

        if (tracer) {
            TracerRenderer.add(level, muzzle, dir, speed, range);
        }
    }

    public static void impact(Level level, Vec3 at, Vec3 normal, boolean metal, boolean explosive, @Nullable BlockState ground, float size) {
        RandomSource r = level.random;
        Vec3 c = at.add(normal.scale(0.06));
        if (impactTick != level.getGameTime()) {
            impactTick = level.getGameTime();
            impactsThisTick = 0;
        }

        boolean full = impactsThisTick++ < 10 || ClientSounds.listener().distanceToSqr(c) < 900.0;
        if (!metal) {
            Vec3 surface = waterAbove(level, c);
            if (surface != null) {
                splash(level, surface, explosive, size);
                return;
            }
        }

        if (explosive) {
            level.addAlwaysVisibleParticle(
                (ParticleOptions)ModParticles.IMPACT_FLASH.get(), true, c.x, c.y, c.z, glare(c, (metal ? 0.75 : 0.65) * size, 0.004 * size, 3.0), 5.0, 0.0
            );
            DynamicLights.flash(c, Math.round(7.0F + 2.0F * size), 2);
        }

        if (full) {
            if (explosive) {
                for (int i = 0; i < Math.round(2.0F * size); i++) {
                    far(
                        level,
                        (ParticleOptions)ModParticles.IMPACT_SMOKE.get(),
                        c.add(normal.scale(0.25)).add(jitter(r, 0.12 * size)),
                        normal.scale(0.03 + r.nextDouble() * 0.03).add(jitter(r, 0.012))
                    );
                }
            }

            if (metal) {
                int n = Math.round((explosive ? 16 : 7) * size);

                for (int i = 0; i < n; i++) {
                    Vec3 v = normal.scale(0.8).add(randomUnit(r)).normalize().scale((0.25 + r.nextDouble() * 0.5) * (explosive ? 1.0 : 0.7));
                    far(level, (ParticleOptions)ModParticles.IMPACT_SPARK.get(), c, v);
                }

                if (explosive) {
                    for (int i = 0; i < Math.round(3.0F * size); i++) {
                        far(
                            level,
                            (ParticleOptions)ModParticles.SPARK.get(),
                            c,
                            normal.scale(0.5).add(randomUnit(r)).normalize().scale(0.2 + r.nextDouble() * 0.2)
                        );
                    }
                }
            } else if (ground != null && !ground.isAir()) {
                BlockParticleOption chips = new BlockParticleOption(ParticleTypes.BLOCK, ground);
                int n = Math.round((explosive ? 12 : 6) * size);
                double throwOut = Math.sqrt(size) * (explosive ? 1.0 : 0.7);

                for (int i = 0; i < n; i++) {
                    Vec3 v = normal.scale(0.22 + r.nextDouble() * 0.3).add(jitter(r, 0.09)).scale(throwOut);
                    chip(c, chips, v, 0.8F + r.nextFloat() * (explosive ? 1.1F : 0.6F));
                }

                ColorParticleOption dust = ColorParticleOption.create((ParticleType)ModParticles.IMPACT_DUST.get(), VehicleEffects.dustColour(ground));
                int puffs = Math.round((explosive ? 3 : 1) * size + (VehicleEffects.dustiness(ground) > 0.0F ? 1 : 0));

                for (int i = 0; i < puffs; i++) {
                    far(
                        level,
                        dust,
                        c.add(normal.scale(0.2 + r.nextDouble() * 0.3)).add(jitter(r, 0.15 * size)),
                        normal.scale(0.04 + r.nextDouble() * 0.07).add(jitter(r, 0.02))
                    );
                }

                if (explosive) {
                    for (int i = 0; i < Math.round(5.0F * size); i++) {
                        far(
                            level,
                            (ParticleOptions)ModParticles.IMPACT_SPARK.get(),
                            c,
                            normal.scale(0.6).add(randomUnit(r)).normalize().scale(0.2 + r.nextDouble() * 0.35)
                        );
                    }
                }
            }

            ClientSounds.impact(c.x, c.y, c.z, size, metal, explosive, ground);
        }
    }

    private static void splash(Level level, Vec3 surface, boolean explosive, float size) {
        RandomSource r = level.random;

        for (int i = 0; i < Math.round(18.0F * size); i++) {
            Vec3 v = jitter(r, 0.12).add(0.0, 0.25 + r.nextDouble() * 0.25, 0.0);
            level.addAlwaysVisibleParticle(
                ParticleTypes.SPLASH, true, surface.x + r.nextGaussian() * 0.2, surface.y + 0.1, surface.z + r.nextGaussian() * 0.2, v.x, v.y, v.z
            );
        }

        ColorParticleOption spray = ColorParticleOption.create((ParticleType)ModParticles.IMPACT_DUST.get(), 15660022);

        for (int i = 0; i < Math.round((explosive ? 4 : 2) * size); i++) {
            far(level, spray, surface.add(jitter(r, 0.15)).add(0.0, 0.2 + i * 0.3, 0.0), new Vec3(0.0, 0.08 + r.nextDouble() * 0.1, 0.0).add(jitter(r, 0.02)));
        }

        ClientSounds.splash(surface.x, surface.y, surface.z, size);
    }

    @Nullable
    private static Vec3 waterAbove(Level level, Vec3 c) {
        MutableBlockPos pos = BlockPos.containing(c).mutable();
        if (!level.getFluidState(pos).is(FluidTags.WATER)) {
            return null;
        } else {
            for (int i = 0; i < 24 && level.getFluidState(pos.above()).is(FluidTags.WATER); i++) {
                pos.move(0, 1, 0);
            }

            return new Vec3(c.x, pos.getY() + level.getFluidState(pos).getHeight(level, pos), c.z);
        }
    }

    private static void chip(Vec3 at, ParticleOptions chips, Vec3 v, float scale) {
        Particle p = Minecraft.getInstance().particleEngine.createParticle(chips, at.x, at.y, at.z, 0.0, 0.0, 0.0);
        if (p != null) {
            p.setParticleSpeed(v.x, v.y, v.z);
            p.scale(scale);
        }
    }

    public static void airburst(Level level, Vec3 c, float size) {
        RandomSource r = level.random;
        if (burstTick != level.getGameTime()) {
            burstTick = level.getGameTime();
            burstsThisTick = 0;
        }

        if (burstsThisTick++ < 4 || ClientSounds.listener().distanceToSqr(c) < 1600.0) {
            level.addAlwaysVisibleParticle((ParticleOptions)ModParticles.FLASH.get(), true, c.x, c.y, c.z, glare(c, 0.6 * size, 0.006 * size, 5.0), 0.0, 0.0);
            DynamicLights.flash(c, Math.round(7.0F + 2.0F * size), 2);
            SkyGlow.flare(c, 0.15F * size, false);
            far(level, (ParticleOptions)ModParticles.FIREBALL.get(), c, jitter(r, 0.04 * size));

            for (int i = 0; i < Math.round(3.0F * size); i++) {
                far(level, (ParticleOptions)ModParticles.SPARK.get(), c, randomUnit(r).scale((0.25 + r.nextDouble() * 0.3) * size));
            }
        }

        for (int i = 0; i < Math.round(2.0F * size); i++) {
            far(level, (ParticleOptions)ModParticles.FLAK_SMOKE.get(), c.add(jitter(r, 0.25 * size)), jitter(r, 0.012));
        }

        ClientSounds.airburst(c.x, c.y, c.z, size);
    }

    private static double glare(Vec3 c, double size, double perBlock, double most) {
        double d = ClientSounds.listener().distanceTo(c);
        return Math.min(Math.max(size, d * perBlock), most);
    }

    private static BlockState skin(GuidedMunition m) {
        return (!(m instanceof BanderolEntity) && !(m instanceof Kh101Entity)
                ? (m instanceof TaurusEntity ? Blocks.GREEN_TERRACOTTA : (m instanceof StormShadowEntity ? Blocks.GRAY_CONCRETE : Blocks.BLACK_CONCRETE))
                : Blocks.LIGHT_GRAY_CONCRETE)
            .defaultBlockState();
    }

    @Nullable
    private static Vec3 groundTop(Level level, Vec3 c) {
        MutableBlockPos pos = BlockPos.containing(c).mutable();

        for (int i = 0; i < 4; i++) {
            BlockState state = level.getBlockState(pos);
            if (!state.getFluidState().isEmpty()) {
                return null;
            }

            if (!state.isAir()) {
                return new Vec3(c.x, pos.getY() + 1, c.z);
            }

            pos.move(0, -1, 0);
        }

        return null;
    }

    private static BlockState groundBelow(Level level, Vec3 c) {
        MutableBlockPos pos = BlockPos.containing(c).mutable();

        for (int i = 0; i < 4; i++) {
            BlockState state = level.getBlockState(pos);
            if (!state.isAir()) {
                return state;
            }

            pos.move(0, -1, 0);
        }

        return null;
    }

    private static void add(Level level, ParticleOptions particle, Vec3 pos, Vec3 velocity) {
        level.addParticle(particle, pos.x, pos.y, pos.z, velocity.x, velocity.y, velocity.z);
    }

    static void fragments(Level level, Vec3 at, long seed, Fragments.Kind kind) {
        RandomSource r = RandomSource.create(seed);
        Vec3 from = Fragments.origin(at);
        boolean close = from.distanceToSqr(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition()) < 4096.0;
        int strikes = 0;

        for (int i = 0; i < kind.shown; i++) {
            Vec3 dir = Fragments.direction(r);
            if (close && strikes < 70) {
                HitResult hit = level.clip(new ClipContext(from, from.add(dir.scale(kind.reach)), Block.COLLIDER, Fluid.NONE, CollisionContext.empty()));
                if (hit.getType() == Type.BLOCK) {
                    add(level, (ParticleOptions)ModParticles.IMPACT_SPARK.get(), hit.getLocation(), dir.scale(-0.08));
                    Pits.add(level, (BlockHitResult)hit);
                    strikes++;
                }
            }
        }
    }

    private static void far(Level level, ParticleOptions particle, Vec3 pos, Vec3 velocity) {
        level.addAlwaysVisibleParticle(particle, true, pos.x, pos.y, pos.z, velocity.x, velocity.y, velocity.z);
    }

    static void shards(Level level, Vec3 from, BlockPos window, BlockState glass, int windows) {
        RandomSource r = level.random;
        Vec3 c = Vec3.atCenterOf(window);
        Vec3 out = c.subtract(from);
        double d = out.length();
        out = d < 0.001 ? new Vec3(0.0, 1.0, 0.0) : out.scale(1.0 / d);
        int n = Mth.clamp(1500 / Math.max(1, windows), 3, 45);

        for (int i = 0; i < n; i++) {
            Vec3 at = c.add((r.nextDouble() - 0.5) * 0.9, (r.nextDouble() - 0.5) * 0.9, (r.nextDouble() - 0.5) * 0.9);
            Vec3 v = out.scale(1.0 + 4.0 * r.nextDouble()).add(r.nextGaussian() * 0.8, -0.5 + 1.5 * r.nextDouble(), r.nextGaussian() * 0.8);
            PixelParticle p = PixelParticle.spawn(PixelParticle.Kind.GLASS, 0, at.x, at.y, at.z, 0.07F + 0.03F * r.nextFloat(), 50 + r.nextInt(25));
            if (p != null) {
                p.velocity(v.x / 20.0, v.y / 20.0, v.z / 20.0);
                p.gravity = 0.045F;
                p.keep = (float)Math.exp(-0.02);
                p.glitter((8.0F + 14.0F * r.nextFloat()) / 20.0F);
            }
        }
    }

    private static Vec3 jitter(RandomSource r, double amount) {
        return new Vec3(r.nextGaussian() * amount, r.nextGaussian() * amount, r.nextGaussian() * amount);
    }

    private static Vec3 randomUnit(RandomSource r) {
        Vec3 v = new Vec3(r.nextGaussian(), r.nextGaussian(), r.nextGaussian());
        return v.lengthSqr() < 1.0E-6 ? new Vec3(0.0, 1.0, 0.0) : v.normalize();
    }
}
