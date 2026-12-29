package com.example.remotec4.item;

import com.example.remotec4.AllahMod;
import com.example.remotec4.compat.ImmersiveVehiclesCompat;
import com.example.remotec4.entity.C4ChargeEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public final class C4Explosion {
    private C4Explosion() {
    }

    public static void detonate(C4ChargeEntity c4) {
        if (c4.level() instanceof ServerLevel level && c4.isAlive()) {
            Vec3 center = c4.position();
            detonateAt(level, c4, center, null);
            c4.discard();
        }
    }

    public static void detonateSuicideVest(ServerPlayer wearer) {
        if (wearer.level() instanceof ServerLevel level && wearer.isAlive()) {
            Vec3 center = new Vec3(wearer.getX(), wearer.getY() + wearer.getBbHeight() * 0.5, wearer.getZ());
            detonateAt(level, wearer, center, wearer);
        }
    }

    private static void detonateAt(ServerLevel level, Entity source, Vec3 center, ServerPlayer forcedVictim) {
        double x = center.x;
        double y = center.y;
        double z = center.z;
        sendParticles(level, source, center);
        Map<UUID, Double> vehicleDamageBefore = ImmersiveVehiclesCompat.captureVehicleDamageForC4(level, center, 4.0);
        Explosion explosion = level.explode(source, null, null, x, y, z, 4.0F, false, ExplosionInteraction.TNT, false);
        ImmersiveVehiclesCompat.damageVehiclesFromC4(level, center, 4.0, vehicleDamageBefore);

        for (Player hit : explosion.getHitPlayers().keySet()) {
            if (hit instanceof ServerPlayer serverPlayer) {
                serverPlayer.connection.send(new ClientboundSetEntityMotionPacket(serverPlayer));
            }
        }

        C4ExplosionSoundManager.queue(level, center);
        if (forcedVictim != null && forcedVictim.isAlive() && !forcedVictim.isCreative()) {
            DamageSource damageSource = level.damageSources().explosion(explosion);
            forcedVictim.hurt(damageSource, Float.MAX_VALUE);
            if (forcedVictim.isAlive()) {
                forcedVictim.setHealth(0.0F);
                forcedVictim.die(damageSource);
            }
        }
    }

    private static void sendParticles(ServerLevel level, Entity source, Vec3 charge) {
        Vec3 below = charge.add(0.0, -3.5, 0.0);
        BlockHitResult floor = level.clip(new ClipContext(charge, below, Block.COLLIDER, Fluid.NONE, source));
        double y = floor.getType() == Type.BLOCK ? floor.getLocation().y + 0.2 : Math.max(level.getMinBuildHeight() + 0.2, below.y);
        double x = charge.x;
        double z = charge.z;
        List<BlockPos> sandBlocks = findNearbySand(level, charge);
        BlockPos chargeBlock = BlockPos.containing(charge);
        boolean underwater = level.getFluidState(chargeBlock).is(FluidTags.WATER);

        for (ServerPlayer viewer : level.players()) {
            if (!(viewer.distanceToSqr(charge) > 16384.0)) {
                boolean close = viewer.distanceToSqr(charge) <= 2304.0;
                level.sendParticles(viewer, (SimpleParticleType)AllahMod.C4_FLASH.get(), true, x, y + 0.15, z, 1, 0.0, 0.0, 0.0, 0.0);
                level.sendParticles(viewer, (SimpleParticleType)AllahMod.C4_SHOCKWAVE.get(), true, x, y + 0.15, z, 1, 0.0, 0.0, 0.0, 0.0);
                level.sendParticles(viewer, (SimpleParticleType)AllahMod.C4_CLUSTER.get(), true, x, y, z, close ? 20 : 10, 0.7, 0.16, 0.7, 0.065);
                level.sendParticles(viewer, (SimpleParticleType)AllahMod.C4_SPARK.get(), true, x, y, z, close ? 160 : 80, 0.75, 0.18, 0.75, 0.5);
                level.sendParticles(viewer, (SimpleParticleType)AllahMod.C4_SMOKE.get(), true, x, y, z, close ? 135 : 72, 1.0, 0.16, 1.0, 0.14);
                level.sendParticles(viewer, (SimpleParticleType)AllahMod.C4_LARGE_SMOKE.get(), true, x, y, z, close ? 42 : 24, 0.75, 0.12, 0.75, 0.09);
                if (underwater) {
                    level.sendParticles(
                        viewer,
                        (SimpleParticleType)AllahMod.C4_WATER_BUBBLE.get(),
                        true,
                        charge.x,
                        charge.y,
                        charge.z,
                        close ? 75 : 38,
                        1.1,
                        0.9,
                        1.1,
                        0.24
                    );
                    level.sendParticles(
                        viewer,
                        (SimpleParticleType)AllahMod.C4_WATER_SPLASH.get(),
                        true,
                        charge.x,
                        charge.y,
                        charge.z,
                        close ? 48 : 24,
                        1.0,
                        0.8,
                        1.0,
                        0.32
                    );
                    level.sendParticles(
                        viewer,
                        (SimpleParticleType)AllahMod.C4_WATER_MIST.get(),
                        true,
                        charge.x,
                        charge.y,
                        charge.z,
                        close ? 26 : 14,
                        0.8,
                        0.7,
                        0.8,
                        0.08
                    );
                }

                int remainingSandParticles = close ? 180 : 90;

                for (BlockPos sandPos : sandBlocks) {
                    if (remainingSandParticles <= 0) {
                        break;
                    }

                    int count = Math.min(close ? 6 : 3, remainingSandParticles);
                    Vec3 origin = closestPointOnBlock(charge, sandPos);
                    level.sendParticles(
                        viewer,
                        (SimpleParticleType)AllahMod.C4_SAND_DEBRIS.get(),
                        true,
                        origin.x,
                        origin.y,
                        origin.z,
                        count,
                        0.3,
                        0.3,
                        0.3,
                        0.28
                    );
                    remainingSandParticles -= count;
                }

                if (!sandBlocks.isEmpty()) {
                    level.sendParticles(viewer, (SimpleParticleType)AllahMod.C4_SAND_DUST.get(), true, x, y + 0.12, z, close ? 70 : 36, 1.0, 0.25, 1.0, 0.12);
                }
            }
        }
    }

    private static List<BlockPos> findNearbySand(ServerLevel level, Vec3 center) {
        List<BlockPos> sandBlocks = new ArrayList<>();
        BlockPos origin = BlockPos.containing(center);
        double radiusSqr = 20.25;

        for (int dx = -4; dx <= 4; dx++) {
            for (int dy = -4; dy <= 4; dy++) {
                for (int dz = -4; dz <= 4; dz++) {
                    BlockPos pos = origin.offset(dx, dy, dz);
                    BlockState state = level.getBlockState(pos);
                    if (state.is(BlockTags.SAND) && closestPointOnBlock(center, pos).distanceToSqr(center) <= radiusSqr) {
                        sandBlocks.add(pos.immutable());
                    }
                }
            }
        }

        return sandBlocks;
    }

    private static Vec3 closestPointOnBlock(Vec3 point, BlockPos blockPos) {
        return new Vec3(
            Math.max((double)blockPos.getX(), Math.min(point.x, blockPos.getX() + 1.0)),
            Math.max((double)blockPos.getY(), Math.min(point.y, blockPos.getY() + 1.0)),
            Math.max((double)blockPos.getZ(), Math.min(point.z, blockPos.getZ() + 1.0))
        );
    }
}
