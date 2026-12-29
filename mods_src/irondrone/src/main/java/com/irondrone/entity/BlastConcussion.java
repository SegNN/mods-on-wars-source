package com.irondrone.entity;

import com.irondrone.network.ConcussionPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.level.ExplosionEvent.Detonate;
import net.neoforged.neoforge.network.PacketDistributor;

public final class BlastConcussion {
    private static final double REACH = 9.0;
    private static final double STUN = 0.45;
    private static final float LEAST = 1.5F;
    private static final double ARMOUR = 0.45;
    private static final double CAB = 0.8;
    private static final double COVER = 0.6;

    private BlastConcussion() {
    }

    public static void onDetonate(Detonate event) {
        if (event.getLevel() instanceof ServerLevel level) {
            Explosion explosion = event.getExplosion();
            float power = explosion.radius();
            if (!(power < 1.5F)) {
                Vec3 c = explosion.center();
                double reach = power * 9.0;

                for (ServerPlayer player : level.players()) {
                    Vec3 eye = player.getEyePosition();
                    double d = eye.distanceTo(c);
                    if (!player.isSpectator() && !(d > reach)) {
                        double k = 1.0 - d / reach;
                        if (player.getVehicle() instanceof TrackedVehicle) {
                            k *= 0.45;
                        } else if (player.getVehicle() instanceof GroundVehicle) {
                            k *= 0.8;
                        }

                        if (!(k * 1.25 < 0.05)) {
                            if (!Ballistics.seesLoaded(level, c, eye, player)) {
                                k *= 0.6;
                            }

                            float suppressed = (float)Mth.clamp(k * 1.25, 0.0, 1.0);
                            float stunned = (float)Mth.clamp((k - 0.55) / 0.45, 0.0, 1.0);
                            if (!(suppressed < 0.05F)) {
                                PacketDistributor.sendToPlayer(player, new ConcussionPayload(suppressed, stunned), new CustomPacketPayload[0]);
                                if (stunned > 0.15F && !player.isCreative()) {
                                    int ticks = Math.round(40.0F + 160.0F * stunned);
                                    player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, ticks + 40, 0, false, false, false));
                                    player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, stunned > 0.6F ? 1 : 0, false, false, false));
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
