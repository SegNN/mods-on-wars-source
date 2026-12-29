package com.irondrone.client;

import com.irondrone.client.light.DynamicLights;
import com.irondrone.registry.ModParticles;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class CookOff {
    private static final float POURING = 0.3F;

    private CookOff() {
    }

    public static void start(Level level, Vec3 at, float size) {
        RandomSource r = level.random;
        Vec3 core = at.add(0.0, 1.2, 0.0);
        far(level, (ParticleOptions)ModParticles.FLASH.get(), core, new Vec3(4.0F + 4.0F * size, 0.0, 0.0));
        DynamicLights.flash(core, 15, 40 + Math.round(40.0F * size));
        fountain(level, at, r, Math.round(120.0F + 200.0F * size), 1.0F + 0.4F * size, 0.26);

        for (int i = 0; i < 3.0F + 6.0F * size; i++) {
            round(level, at, r, size);
        }

        if (ClientConfig.ownBlasts()) {
            PixelBlasts.cookOff(at, size);
        } else {
            for (int i = 0; i < 6.0F + 8.0F * size; i++) {
                Vec3 p = at.add(r.nextGaussian() * 2.0, 1.0 + r.nextDouble() * 5.0, r.nextGaussian() * 2.0);
                far(
                    level,
                    (ParticleOptions)ModParticles.COOK_CLOUD.get(),
                    p,
                    new Vec3(r.nextGaussian() * 0.05, (0.3 + r.nextDouble() * 0.35) * (0.8 + 0.5 * size), r.nextGaussian() * 0.05)
                );
            }

            for (int i = 0; i < 4.0F + 6.0F * size; i++) {
                double a = r.nextDouble() * Math.PI * 2.0;
                double out = 0.06 + r.nextDouble() * 0.1;
                Vec3 p = at.add(Math.cos(a) * 2.0, 8.0F + 6.0F * size + r.nextDouble() * 3.0, Math.sin(a) * 2.0);
                far(level, (ParticleOptions)ModParticles.COOK_CLOUD.get(), p, new Vec3(Math.cos(a) * out, 0.12 + r.nextDouble() * 0.1, Math.sin(a) * out));
            }
        }
    }

    public static void tick(Level level, Vec3 at, int t, int last, float size) {
        RandomSource r = level.random;
        float done = (float)t / last;
        float fade = Math.max(0.0F, 1.0F - done);
        float hot = fade * fade;
        if (done < 0.3F) {
            float pour = 1.0F - done / 0.3F;
            fountain(level, at, r, Math.round((2.0F + 5.0F * size) * pour + 1.0F), 0.8F + 0.5F * pour + 0.3F * size, 0.26);
        } else if (r.nextFloat() < fade) {
            fountain(level, at.add(r.nextGaussian(), 0.0, r.nextGaussian()), r, 1, 0.5F + 0.5F * fade, 0.5);
        }

        if (r.nextFloat() < (0.04F + 0.1F * size) * hot + 0.01F) {
            Vec3 from = at.add(r.nextGaussian() * 1.5, 0.0, r.nextGaussian() * 1.5);
            fountain(level, from, r, Math.round((12 + r.nextInt(20)) * (0.6F + 0.6F * size)), 1.0F + 0.5F * fade, 0.2 + r.nextDouble() * 0.25);
            ClientSounds.airburst(from.x, from.y + 1.0, from.z, 0.9F + 0.6F * size);
        }

        if (r.nextFloat() < (0.02F + 0.05F * size) * fade) {
            round(level, at, r, size);
        }

        if (r.nextBoolean()) {
            Vec3 p = at.add(r.nextGaussian() * 1.6, 0.4 + r.nextDouble() * 1.2, r.nextGaussian() * 1.6);
            add(
                level,
                (ParticleOptions)ModParticles.FIREBALL.get(),
                p,
                new Vec3(r.nextGaussian() * 0.02, 0.06 + r.nextDouble() * 0.06, r.nextGaussian() * 0.02)
            );
        }

        if (t % 6 == 0 && fade > 0.5F) {
            Vec3 p = at.add(r.nextGaussian(), 1.5 + r.nextDouble() * 3.0, r.nextGaussian());
            far(
                level,
                (ParticleOptions)ModParticles.FIREBALL_BIG.get(),
                p,
                new Vec3((2.5 + r.nextDouble() * 2.0) * (0.7 + 0.6 * size), 0.18 + r.nextDouble() * 0.2, 0.0)
            );
        }

        if (ClientConfig.ownBlasts()) {
            if (t % 2 == 0 && r.nextFloat() < 0.3F + 0.7F * fade) {
                PixelBlasts.fireSmoke(r, at, 0.6 + 0.4 * size, 0.12 + 0.88 * fade);
            }
        } else if (t % 4 == 0 && fade > 0.2F) {
            Vec3 p = at.add(r.nextGaussian() * 1.5, 1.5 + r.nextDouble() * 2.0, r.nextGaussian() * 1.5);
            far(
                level,
                (ParticleOptions)ModParticles.COOK_CLOUD.get(),
                p,
                new Vec3(r.nextGaussian() * 0.04, (0.25 + r.nextDouble() * 0.3) * (0.6 + 0.4 * fade) * (0.8 + 0.5 * size), r.nextGaussian() * 0.04)
            );
        } else if (t % 4 == 2) {
            Vec3 p = at.add(r.nextGaussian() * 1.4, 1.0 + r.nextDouble() * 2.0, r.nextGaussian() * 1.4);
            far(
                level,
                (ParticleOptions)ModParticles.FIRE_SMOKE.get(),
                p,
                new Vec3(r.nextGaussian() * 0.02, 0.2 + r.nextDouble() * 0.15, r.nextGaussian() * 0.02)
            );
        }

        DynamicLights.glow(at.add(0.0, 2.0, 0.0), 12 + r.nextInt(4));
        SkyGlow.burn(at, (2.0F + 3.0F * size) * (0.4F + 0.6F * fade));
    }

    private static void fountain(Level level, Vec3 from, RandomSource r, int n, float speed, double spread) {
        for (int i = 0; i < n; i++) {
            Vec3 dir = new Vec3(r.nextGaussian() * spread, 1.0, r.nextGaussian() * spread).normalize();
            double v = (0.6 + r.nextDouble() * 1.1) * speed;
            far(
                level,
                (ParticleOptions)ModParticles.COOK_SPARK.get(),
                from.add(r.nextGaussian() * 0.6, 0.8 + r.nextDouble() * 0.6, r.nextGaussian() * 0.6),
                dir.scale(v)
            );
        }
    }

    private static void round(Level level, Vec3 at, RandomSource r, float size) {
        double a = r.nextDouble() * Math.PI * 2.0;
        double up = Math.toRadians(25.0 + r.nextDouble() * 50.0);
        double v = (0.6 + r.nextDouble() * 0.9) * (0.8 + 0.4 * size);
        far(
            level,
            (ParticleOptions)ModParticles.COOK_ROUND.get(),
            at.add(r.nextGaussian(), 1.5, r.nextGaussian()),
            new Vec3(Math.cos(a) * Math.cos(up), Math.sin(up), Math.sin(a) * Math.cos(up)).scale(v)
        );
    }

    private static void add(Level level, ParticleOptions particle, Vec3 pos, Vec3 velocity) {
        level.addParticle(particle, pos.x, pos.y, pos.z, velocity.x, velocity.y, velocity.z);
    }

    private static void far(Level level, ParticleOptions particle, Vec3 pos, Vec3 velocity) {
        level.addAlwaysVisibleParticle(particle, true, pos.x, pos.y, pos.z, velocity.x, velocity.y, velocity.z);
    }
}
