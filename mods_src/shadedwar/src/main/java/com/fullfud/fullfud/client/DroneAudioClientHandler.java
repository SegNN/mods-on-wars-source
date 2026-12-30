package com.fullfud.fullfud.client;

import com.fullfud.fullfud.client.sound.RemoteDroneLoopSoundInstance;
import com.fullfud.fullfud.core.DroneEntityIndex;
import com.fullfud.fullfud.core.FullfudRegistries;
import com.fullfud.fullfud.core.config.FullfudClientConfig;
import com.fullfud.fullfud.core.network.packet.DroneAudioLoopPacket;
import com.fullfud.fullfud.core.network.packet.DroneAudioOneShotPacket;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public final class DroneAudioClientHandler {
   public static final byte TYPE_FPV = 0;
   public static final byte TYPE_SHAHED = 1;
   public static final byte TYPE_SHAHED_238 = 2;
   public static final byte KIND_START = 1;
   public static final byte KIND_STOP = 2;
   private static final Map<UUID, RemoteDroneLoopSoundInstance> LOOPS = new HashMap<>();

   private DroneAudioClientHandler() {
   }

   public static void handleLoop(DroneAudioLoopPacket packet) {
      if (packet != null && packet.droneId() != null) {
         Minecraft mc = Minecraft.getInstance();
         if (mc == null || mc.level == null) {
            clearLoops();
         } else if (!(Boolean)FullfudClientConfig.CLIENT.droneAudioRemoteEnabled.get()) {
            clearLoops();
         } else {
            cleanupStoppedLoops();
            if (shouldMuteForLoadedEntity(mc, packet.droneType(), packet.droneId())) {
               stopLoop(packet.droneId());
            } else if (!packet.active()) {
               RemoteDroneLoopSoundInstance ending = LOOPS.remove(packet.droneId());
               if (ending != null) {
                  ending.endEmission(packet.x(), packet.y(), packet.z());
               }
            } else {
               SoundEvent event = switch (packet.droneType()) {
                  case 0 -> (SoundEvent)FullfudRegistries.FPV_ENGINE_LOOP.get();
                  case 1 -> (SoundEvent)FullfudRegistries.SHAHED_ENGINE_LOOP.get();
                  case 2 -> (SoundEvent)FullfudRegistries.SHAHED_238_ENGINE_LOOP.get();
                  default -> null;
               };
               if (event != null) {
                  long tick = mc.level.getGameTime();
                  double volumeScale = (Double)FullfudClientConfig.CLIENT.droneAudioRemoteVolumeScale.get();
                  float scaledVolume = (float)Mth.clamp(packet.volume() * volumeScale, 0.0, 10.0);
                  RemoteDroneLoopSoundInstance instance = LOOPS.get(packet.droneId());
                  if (instance == null || instance.isStopped() || instance.isEnding()) {
                     instance = new RemoteDroneLoopSoundInstance(event, profile(packet.droneType()));
                     LOOPS.put(packet.droneId(), instance);
                     mc.getSoundManager().play(instance);
                  }

                  instance.update(packet.x(), packet.y(), packet.z(), scaledVolume, packet.pitch(), packet.strain(), tick);
               }
            }
         }
      }
   }

   private static RemoteDroneLoopSoundInstance.Profile profile(byte droneType) {
      return switch (droneType) {
         case 1 -> RemoteDroneLoopSoundInstance.Profile.SHAHED;
         case 2 -> RemoteDroneLoopSoundInstance.Profile.SHAHED_JET;
         default -> RemoteDroneLoopSoundInstance.Profile.FPV;
      };
   }

   public static void handleOneShot(DroneAudioOneShotPacket packet) {
      if (packet != null) {
         Minecraft mc = Minecraft.getInstance();
         if (mc == null || mc.level == null) {
            clearLoops();
         } else if (!(Boolean)FullfudClientConfig.CLIENT.droneAudioRemoteEnabled.get()) {
            clearLoops();
         } else {
            cleanupStoppedLoops();
            if (shouldMuteForLoadedEntity(mc, packet.droneType(), packet.droneId())) {
               stopLoop(packet.droneId());
            } else {
               SoundEvent event = resolveOneShot(packet.droneType(), packet.soundKind());
               if (event != null) {
                  double volumeScale = (Double)FullfudClientConfig.CLIENT.droneAudioRemoteVolumeScale.get();
                  float scaledVolume = (float)Mth.clamp(packet.volume() * volumeScale, 0.0, 10.0);
                  mc.level.playLocalSound(packet.x(), packet.y(), packet.z(), event, SoundSource.NEUTRAL, scaledVolume, packet.pitch(), false);
               }
            }
         }
      }
   }

   private static SoundEvent resolveOneShot(byte droneType, byte kind) {
      if (droneType == 0) {
         return switch (kind) {
            case 1 -> (SoundEvent)FullfudRegistries.FPV_ENGINE_START.get();
            case 2 -> (SoundEvent)FullfudRegistries.FPV_ENGINE_STOP.get();
            default -> null;
         };
      } else if (droneType == 1) {
         return switch (kind) {
            case 1 -> (SoundEvent)FullfudRegistries.SHAHED_ENGINE_START.get();
            case 2 -> (SoundEvent)FullfudRegistries.SHAHED_ENGINE_END.get();
            default -> null;
         };
      } else {
         return null;
      }
   }

   private static boolean isDroneEntityPresent(Minecraft mc, UUID droneId) {
      return mc != null && mc.level != null && droneId != null
         ? DroneEntityIndex.fpv(mc.level, droneId) != null || DroneEntityIndex.shahed(mc.level, droneId) != null
         : false;
   }

   private static boolean shouldMuteForLoadedEntity(Minecraft mc, byte droneType, UUID droneId) {
      if (droneId == null) {
         return false;
      } else {
         boolean muteWhenLoaded = switch (droneType) {
            case 0 -> FullfudClientConfig.CLIENT.droneAudioMuteRemoteFpvWhenLoaded.get();
            case 1, 2 -> false;
            default -> false;
         };
         return muteWhenLoaded && isDroneEntityPresent(mc, droneId);
      }
   }

   private static void stopLoop(UUID droneId) {
      if (droneId != null) {
         RemoteDroneLoopSoundInstance existing = LOOPS.remove(droneId);
         if (existing != null) {
            existing.endEmission();
         }
      }
   }

   private static void cleanupStoppedLoops() {
      LOOPS.entrySet().removeIf(entry -> entry.getValue() == null || entry.getValue().isStopped());
   }

   private static void clearLoops() {
      for (RemoteDroneLoopSoundInstance loop : LOOPS.values()) {
         if (loop != null) {
            loop.forceStop();
         }
      }

      LOOPS.clear();
   }
}
