package com.irondrone.client;

import com.irondrone.entity.GroundVehicle;
import com.irondrone.registry.ModParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class VehicleEffects {
    private VehicleEffects() {
    }

    static void tick(GroundVehicle v) {
        if (!v.isWreck()) {
            Level level = v.level();
            RandomSource r = level.random;
            double speed = Math.abs(v.groundSpeed());
            boolean running = v.driver() != null || speed > 0.01;
            Vec3 exhaust = v.exhaust();
            if (exhaust != null && running) {
                Vec3 at = v.position().add(v.onHull(exhaust.x, exhaust.y, exhaust.z));
                Vec3 d = v.exhaustDirection();
                Vec3 out = v.onHull(d.x, d.y, d.z).subtract(v.onHull(0.0, 0.0, 0.0)).normalize();
                if (v.pulling()) {
                    if (v.tickCount % 2 == 0) {
                        add(level, (ParticleOptions)ModParticles.EXHAUST.get(), at, out.scale(0.08 + r.nextDouble() * 0.04).add(jitter(r, 0.01)));
                    }
                } else if (v.tickCount % 8 == 0) {
                    add(level, (ParticleOptions)ModParticles.EXHAUST.get(), at, out.scale(0.04).add(jitter(r, 0.008)));
                }
            }

            if (!(speed < 0.05) && v.suspension.grounded()) {
                BlockPos under = BlockPos.containing(v.getX(), v.getY() - 0.2, v.getZ());
                BlockState ground = level.getBlockState(under);
                if (v.isInWater()) {
                    for (int i = 0; i < 4; i++) {
                        double side = r.nextBoolean() ? 1.0 : -1.0;
                        Vec3 at = v.position().add(v.onHull(side * v.body.halfWidth(), 0.4, (r.nextDouble() - 0.5) * v.body.rear()));
                        add(level, ParticleTypes.SPLASH, at, new Vec3(0.0, 0.1, 0.0));
                    }
                } else if (wheelDust(ground)) {
                    float dustiness = 1.0F;
                    ColorParticleOption dust = ColorParticleOption.create((ParticleType)ModParticles.DUST.get(), dustColour(ground));
                    Vec3 back = v.onHull(0.0, 0.0, -1.0).subtract(v.onHull(0.0, 0.0, 0.0)).scale(Math.signum(v.groundSpeed()));
                    float chance = (float)Math.min(1.0, speed * 1.4) * dustiness;

                    for (int side = -1; side <= 1; side += 2) {
                        for (double along : new double[]{-v.body.rear() * 0.65, v.body.front() * 0.55}) {
                            if (!(r.nextFloat() >= chance * (along < 0.0 ? 1.0F : 0.4F))) {
                                Vec3 at = v.position().add(v.onHull(side * v.body.halfWidth() * 0.85, 0.15, along));
                                add(level, dust, at, back.scale(speed * 0.25).add(side * 0.02, 0.03 + r.nextDouble() * 0.03, 0.0).add(jitter(r, 0.015)));
                                if (r.nextFloat() < 0.25F) {
                                    add(
                                        level,
                                        new BlockParticleOption(ParticleTypes.BLOCK, ground),
                                        at,
                                        back.scale(speed * 0.5).add(0.0, 0.15, 0.0).add(jitter(r, 0.04))
                                    );
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    static boolean wheelDust(BlockState ground) {
        return !ground.isAir() && ground.getFluidState().isEmpty() && !ground.is(Blocks.MUD) && !ground.is(Blocks.MUDDY_MANGROVE_ROOTS)
            ? ground.is(BlockTags.DIRT) || ground.is(BlockTags.SAND) || ground.is(Blocks.DIRT_PATH) || ground.is(Blocks.FARMLAND)
            : false;
    }

    static float dustiness(BlockState ground) {
        if (ground.isAir() || !ground.getFluidState().isEmpty()) {
            return 0.0F;
        } else if (!ground.is(BlockTags.SAND)
            && !ground.is(Blocks.GRAVEL)
            && !ground.is(BlockTags.DIRT)
            && !ground.is(BlockTags.SNOW)
            && !ground.is(Blocks.DIRT_PATH)
            && !ground.is(Blocks.FARMLAND)) {
            return !ground.is(Blocks.MUD) && !ground.is(BlockTags.ICE) ? 0.3F : 0.0F;
        } else {
            return 1.0F;
        }
    }

    static int dustColour(BlockState ground) {
        int rgb;
        if (ground.is(Blocks.GRASS_BLOCK) || ground.is(BlockTags.DIRT) || ground.is(Blocks.DIRT_PATH) || ground.is(Blocks.FARMLAND)) {
            rgb = 12622448;
        } else if (ground.is(BlockTags.SNOW)) {
            rgb = 15922938;
        } else {
            rgb = ground.getBlock().defaultMapColor().col;
        }

        int red = (rgb >> 16 & 0xFF) / 2 + 120;
        int green = (rgb >> 8 & 0xFF) / 2 + 108;
        int blue = (rgb & 0xFF) / 2 + 90;
        return 0xFF000000 | Math.min(255, red) << 16 | Math.min(255, green) << 8 | Math.min(255, blue);
    }

    private static void add(Level level, ParticleOptions particle, Vec3 pos, Vec3 velocity) {
        level.addParticle(particle, pos.x, pos.y, pos.z, velocity.x, velocity.y, velocity.z);
    }

    private static Vec3 jitter(RandomSource r, double amount) {
        return new Vec3(r.nextGaussian() * amount, r.nextGaussian() * amount, r.nextGaussian() * amount);
    }
}
