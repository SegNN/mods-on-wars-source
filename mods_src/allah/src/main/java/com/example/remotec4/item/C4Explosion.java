package com.example.remotec4.item;

import com.example.remotec4.AllahMod;
import com.example.remotec4.compat.ImmersiveVehiclesCompat;
import com.example.remotec4.entity.C4ChargeEntity;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.phys.Vec3;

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
        // The extra packet contains only an origin. Damage, audio, impulses and
        // vehicle compatibility are owned by detonateAt, as before.
        for (ServerPlayer viewer : level.players()) {
            if (viewer.distanceToSqr(charge) <= 16384.0) {
                level.sendParticles(viewer, AllahMod.C4_FLASH.get(), true,
                        charge.x, charge.y, charge.z, 1, 0, 0, 0, 0);
            }
        }
    }
}
