package com.fullfud.fullfud.common.entity;

import com.fullfud.fullfud.core.ShahedLinkQuality;
import com.fullfud.fullfud.core.network.FullfudNetwork;
import com.fullfud.fullfud.core.network.packet.DroneAudioLoopPacket;
import com.fullfud.fullfud.core.network.packet.DroneAudioOneShotPacket;
import com.fullfud.fullfud.core.network.packet.ShahedGhostUpdatePacket;
import com.fullfud.fullfud.core.network.packet.ShahedStatusPacket;
import java.util.Comparator;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.network.PacketDistributor;

final class ShahedBroadcast {
   private static final byte AUDIO_KIND_START = 1;
   private static final byte AUDIO_KIND_STOP = 2;
   private static final float ENGINE_ACTIVE_THRESHOLD = 0.02F;
   private static final double SHAHED_AUDIO_RANGE_BLOCKS = 1500.0;
   private static final double GHOST_BROADCAST_RANGE_BLOCKS = 10000.0;
   private static final TicketType<ChunkPos> FIND_TICKET = TicketType.create("fullfud_find", Comparator.comparingLong(ChunkPos::toLong), 100);
   private static final double OCCLUSION_RANGE_SQR = 40000.0;
   private static final double GHOST_FAR_SQR = 262144.0;
   private static final double AUDIO_FAR_SQR = 160000.0;

   private ShahedBroadcast() {
   }

   static void broadcastEngineAudio(ShahedDroneEntity drone) {
      if (drone.level() instanceof ServerLevel serverLevel) {
         if (drone.tickCount % 4 == 0) {
            float engineMix = drone.getAudioEngineMix();
            boolean engineActive = engineMix > 0.02F;
            double range = 1500.0;
            double rangeSqr = 2250000.0;
            byte audioType = drone.getAudioDroneType();
            if (engineActive != drone.lastEngineActiveAudio) {
               byte kind = (byte)(engineActive ? 1 : 2);
               float strength = engineActive ? engineMix : drone.lastThrustAudio;
               if (audioType != 2) {
                  for (ServerPlayer player : serverLevel.players()) {
                     boolean controlling = drone.controllingPlayer != null && drone.controllingPlayer.equals(player.getUUID());
                     double distSqr = controlling ? 0.0 : player.distanceToSqr(drone);
                     if (controlling || !(distSqr > 2250000.0)) {
                        float distanceFactor = distanceFactor(distSqr, 1500.0, 1.4);
                        float volume = (0.25F + 0.75F * strength) * distanceFactor;
                        if (!controlling && isOccluded(drone, serverLevel, player)) {
                           volume *= 0.45F;
                        }

                        if (!(volume <= 0.001F)) {
                           float pitch = 0.9F + 0.2F * strength;
                           FullfudNetwork.getChannel()
                              .send(
                                 PacketDistributor.PLAYER.with(() -> player),
                                 new DroneAudioOneShotPacket(
                                    audioType, kind, drone.getUUID(), drone.getX(), drone.getY(), drone.getZ(), volume, pitch
                                 )
                              );
                        }
                     }
                  }
               }
            }

            if (engineActive) {
               Vec3 motion = drone.getDeltaMovement();
               double speed = motion.length();
               float speedFactor = (float)Mth.clamp(speed / 1.8, 0.0, 1.0);
               float flightVolumeMult = 1.0F + speedFactor * 0.35F;
               float airSpeed = drone.telemetry == null ? 0.0F : drone.telemetry.airSpeed();
               float strain = drone.computeAudioStrain(airSpeed);
               float pitch = drone.computeAudioLoopPitch(engineMix, speedFactor, airSpeed);
               float base = (0.3F + engineMix * 0.7F) * flightVolumeMult * (1.0F + 0.5F * strain);
               boolean farTurn = drone.tickCount % 8 == 0;

               for (ServerPlayer playerx : serverLevel.players()) {
                  boolean controlling = drone.controllingPlayer != null && drone.controllingPlayer.equals(playerx.getUUID());
                  double distSqr = controlling ? 0.0 : playerx.distanceToSqr(drone);
                  if (controlling || !(distSqr > 2250000.0) && (!(distSqr > 160000.0) || farTurn)) {
                     float volumex = base;
                     if (!controlling && isOccluded(drone, serverLevel, playerx)) {
                        volumex = base * 0.45F;
                     }

                     FullfudNetwork.getChannel()
                        .send(
                           PacketDistributor.PLAYER.with(() -> playerx),
                           new DroneAudioLoopPacket(
                              audioType, drone.getUUID(), drone.getX(), drone.getY(), drone.getZ(), volumex, pitch, strain, true
                           )
                        );
                  }
               }
            } else if (drone.lastEngineActiveAudio) {
               for (ServerPlayer playerxx : serverLevel.players()) {
                  boolean controlling = drone.controllingPlayer != null && drone.controllingPlayer.equals(playerxx.getUUID());
                  double distSqr = controlling ? 0.0 : playerxx.distanceToSqr(drone);
                  if (controlling || !(distSqr > 2250000.0)) {
                     FullfudNetwork.getChannel()
                        .send(
                           PacketDistributor.PLAYER.with(() -> playerxx),
                           new DroneAudioLoopPacket(audioType, drone.getUUID(), drone.getX(), drone.getY(), drone.getZ(), 0.0F, 1.0F, false)
                        );
                  }
               }
            }

            drone.lastEngineActiveAudio = engineActive;
            drone.lastThrustAudio = engineMix;
         }
      }
   }

   static void broadcastEngineStop(ShahedDroneEntity drone, ServerLevel serverLevel) {
      if (drone.lastEngineActiveAudio) {
         drone.lastEngineActiveAudio = false;
         double rangeSqr = 2446096.0;
         DroneAudioLoopPacket packet = new DroneAudioLoopPacket(
            drone.getAudioDroneType(), drone.getUUID(), drone.getX(), drone.getY(), drone.getZ(), 0.0F, 1.0F, false
         );

         for (ServerPlayer player : serverLevel.players()) {
            boolean controlling = drone.controllingPlayer != null && drone.controllingPlayer.equals(player.getUUID());
            if (controlling || player.distanceToSqr(drone) <= 2446096.0) {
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

   static void requestChunk(ServerLevel level, ChunkPos pos) {
      level.getChunkSource().addRegionTicket(FIND_TICKET, pos, 1, pos);
   }

   private static boolean isOccluded(ShahedDroneEntity drone, ServerLevel level, ServerPlayer player) {
      if (level != null && player != null && !(player.distanceToSqr(drone) > 40000.0)) {
         Vec3 from = drone.position().add(0.0, 0.75, 0.0);
         Vec3 to = player.position().add(0.0, player.getEyeHeight(), 0.0);
         BlockHitResult result = level.clip(new ClipContext(from, to, Block.COLLIDER, Fluid.NONE, player));
         return result.getType() != Type.MISS;
      } else {
         return false;
      }
   }

   static void broadcastStatus(ShahedDroneEntity drone) {
      if (!drone.viewerDistances.isEmpty() && drone.level() instanceof ServerLevel serverLevel) {
         for (UUID viewerId : Set.copyOf(drone.viewerDistances.keySet())) {
            ServerPlayer viewer = serverLevel.getServer().getPlayerList().getPlayer(viewerId);
            if (viewer == null) {
               drone.viewerDistances.remove(viewerId);
            } else {
               sendStatusTo(drone, viewer);
            }
         }
      }
   }

   static void broadcastGhostState(ShahedDroneEntity drone) {
      // FLPVDroneSight sends the final pose at the end of the server tick.
      if (drone.isTestHover() && drone.getTags().contains("flpv_pusk")) return;
      if (drone.level() instanceof ServerLevel serverLevel) {
         double var11 = 1.0E8;
         boolean isJet = drone instanceof Shahed238DroneEntity;
         ShahedGhostUpdatePacket packet = new ShahedGhostUpdatePacket(
            drone.getUUID(),
            drone.getX(),
            drone.getY(),
            drone.getZ(),
            drone.getDeltaMovement().x,
            drone.getDeltaMovement().y,
            drone.getDeltaMovement().z,
            drone.getYRot(),
            drone.getXRot(),
            (float)drone.bodyRoll,
            drone.getThrust(),
            drone.getColor().getId(),
            drone.isOnLauncher(),
            isJet,
            false,
            drone.getDamageFlags()
         );
         boolean farTurn = drone.tickCount % 6 == 0;

         for (ServerPlayer player : serverLevel.players()) {
            if (player != null && !player.isRemoved()) {
               double distSqr = player.distanceToSqr(drone);
               if (!(distSqr > 1.0E8) && (!(distSqr > 262144.0) || farTurn || player.getUUID().equals(drone.controllingPlayer))) {
                  FullfudNetwork.getChannel().send(PacketDistributor.PLAYER.with(() -> player), packet);
               }
            }
         }
      }
   }

   static void broadcastGhostRemoval(ShahedDroneEntity drone, ServerLevel serverLevel) {
      ShahedGhostUpdatePacket packet = new ShahedGhostUpdatePacket(
         drone.getUUID(),
         drone.getX(),
         drone.getY(),
         drone.getZ(),
         0.0,
         0.0,
         0.0,
         drone.getYRot(),
         drone.getXRot(),
         (float)drone.bodyRoll,
         0.0F,
         drone.getColor().getId(),
         drone.isOnLauncher(),
         drone instanceof Shahed238DroneEntity,
         true,
         drone.getDamageFlags()
      );
      double rangeSqr = 1.0E8;

      for (ServerPlayer player : serverLevel.players()) {
         if (player.distanceToSqr(drone) <= 1.0E8 || player.getUUID().equals(drone.controllingPlayer) || drone.viewerDistances.containsKey(player.getUUID())) {
            FullfudNetwork.getChannel().send(PacketDistributor.PLAYER.with(() -> player), packet);
         }
      }
   }

   static void sendStatusTo(ShahedDroneEntity drone, ServerPlayer viewer) {
      double distance = drone.computeSignalDistance(viewer);
      float noise = Math.max(computeNoise(distance), drone.jammerOverride);
      boolean signalLost = ShahedLinkQuality.isSignalLost(distance);
      ShahedDroneEntity.FlightTelemetry data = drone.telemetry == null ? ShahedDroneEntity.FlightTelemetry.ZERO : drone.telemetry;
      ShahedStatusPacket packet = new ShahedStatusPacket(
         drone.getUUID(),
         drone.getX(),
         drone.getY(),
         drone.getZ(),
         drone.getYRot(),
         drone.getXRot(),
         drone.getThrust(),
         noise,
         signalLost,
         data.airSpeed(),
         data.groundSpeed(),
         data.verticalSpeed(),
         data.angleOfAttack(),
         data.slipAngle(),
         data.fuelKg(),
         data.airDensity()
      );
      FullfudNetwork.getChannel().send(PacketDistributor.PLAYER.with(() -> viewer), packet);
   }

   private static float computeNoise(double distance) {
      return ShahedLinkQuality.distanceDegradation(distance);
   }
}
