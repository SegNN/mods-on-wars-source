package com.fullfud.fullfud.common.entity;

import com.fullfud.fullfud.core.network.FullfudNetwork;
import com.fullfud.fullfud.core.network.packet.DroneAudioLoopPacket;
import com.fullfud.fullfud.core.network.packet.DroneAudioOneShotPacket;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.network.PacketDistributor;

final class FpvDroneAudio {
   private static final byte AUDIO_TYPE_FPV = 0;
   private static final byte AUDIO_KIND_START = 1;
   private static final byte AUDIO_KIND_STOP = 2;
   private static final float FPV_AUDIO_VOLUME_MULT = 0.2F;
   private static final double FPV_AUDIO_RANGE_BLOCKS = 96.0;

   private FpvDroneAudio() {
   }

   static void broadcastEngineAudio(FpvDroneEntity drone) {
      if (drone.level() instanceof ServerLevel serverLevel) {
         if (drone.tickCount % 4 == 0) {
            boolean armed = drone.isArmed();
            float thrust = Mth.clamp(drone.getThrust(), 0.0F, 1.0F);
            double range = 96.0;
            double rangeSqr = 9216.0;
            if (armed != drone.lastArmedAudio) {
               byte kind = (byte)(armed ? 1 : 2);

               for (ServerPlayer player : serverLevel.players()) {
                  boolean controlling = ((Optional<UUID>)drone.getEntityData().get(FpvDroneEntity.DATA_CONTROLLER)).map(player.getUUID()::equals).orElse(false);
                  double distSqr = controlling ? 0.0 : player.distanceToSqr(drone);
                  if (controlling || !(distSqr > 9216.0)) {
                     float distanceFactor = distanceFactor(distSqr, 96.0, 1.6);
                     float volume = 0.2F * distanceFactor;
                     if (!controlling && isOccluded(drone, serverLevel, player)) {
                        volume *= 0.35F;
                     }

                     if (!(volume <= 0.001F)) {
                        FullfudNetwork.getChannel()
                           .send(
                              PacketDistributor.PLAYER.with(() -> player),
                              new DroneAudioOneShotPacket((byte)0, kind, drone.getUUID(), drone.getX(), drone.getY(), drone.getZ(), volume, 1.0F)
                           );
                     }
                  }
               }
            }

            if (armed) {
               float pitch = 0.8F + thrust * 0.7F;
               float engine = 0.1F + 0.9F * thrust;

               for (ServerPlayer playerx : serverLevel.players()) {
                  boolean controlling = ((Optional<UUID>)drone.getEntityData().get(FpvDroneEntity.DATA_CONTROLLER)).map(playerx.getUUID()::equals).orElse(false);
                  double distSqr = controlling ? 0.0 : playerx.distanceToSqr(drone);
                  if (controlling || !(distSqr > 9216.0)) {
                     float volumex = 0.2F * engine;
                     if (!controlling && isOccluded(drone, serverLevel, playerx)) {
                        volumex *= 0.35F;
                     }

                     FullfudNetwork.getChannel()
                        .send(
                           PacketDistributor.PLAYER.with(() -> playerx),
                           new DroneAudioLoopPacket((byte)0, drone.getUUID(), drone.getX(), drone.getY(), drone.getZ(), volumex, pitch, true)
                        );
                  }
               }
            } else if (drone.lastLoopAudio) {
               for (ServerPlayer playerxx : serverLevel.players()) {
                  boolean controlling = ((Optional<UUID>)drone.getEntityData().get(FpvDroneEntity.DATA_CONTROLLER)).map(playerxx.getUUID()::equals).orElse(false);
                  double distSqr = controlling ? 0.0 : playerxx.distanceToSqr(drone);
                  if (controlling || !(distSqr > 9216.0)) {
                     FullfudNetwork.getChannel()
                        .send(
                           PacketDistributor.PLAYER.with(() -> playerxx),
                           new DroneAudioLoopPacket((byte)0, drone.getUUID(), drone.getX(), drone.getY(), drone.getZ(), 0.0F, 1.0F, false)
                        );
                  }
               }
            }

            drone.lastArmedAudio = armed;
            drone.lastLoopAudio = armed;
         }
      }
   }

   static void broadcastEngineStop(FpvDroneEntity drone) {
      if (drone.lastLoopAudio && drone.level() instanceof ServerLevel serverLevel) {
         drone.lastLoopAudio = false;
         double var8 = 16384.0;
         DroneAudioLoopPacket packet = new DroneAudioLoopPacket(
            (byte)0, drone.getUUID(), drone.getX(), drone.getY(), drone.getZ(), 0.0F, 1.0F, false
         );

         for (ServerPlayer player : serverLevel.players()) {
            boolean controlling = ((Optional<UUID>)drone.getEntityData().get(FpvDroneEntity.DATA_CONTROLLER)).map(player.getUUID()::equals).orElse(false);
            if (controlling || player.distanceToSqr(drone) <= 16384.0) {
               FullfudNetwork.getChannel().send(PacketDistributor.PLAYER.with(() -> player), packet);
            }
         }
      }
   }

   private static float distanceFactor(double distSqr, double range, double exponent) {
      double dist = Math.sqrt(Math.max(0.0, distSqr));
      double norm = Mth.clamp(dist / range, 0.0, 1.0);
      return (float)Math.pow(1.0 - norm, exponent);
   }

   private static boolean isOccluded(FpvDroneEntity drone, ServerLevel level, ServerPlayer player) {
      if (level != null && player != null) {
         Vec3 from = drone.position().add(0.0, 0.5, 0.0);
         Vec3 to = player.position().add(0.0, player.getEyeHeight(), 0.0);
         BlockHitResult result = level.clip(new ClipContext(from, to, Block.COLLIDER, Fluid.NONE, player));
         return result.getType() != Type.MISS;
      } else {
         return false;
      }
   }
}
