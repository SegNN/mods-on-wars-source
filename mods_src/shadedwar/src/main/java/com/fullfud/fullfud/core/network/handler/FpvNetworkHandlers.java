package com.fullfud.fullfud.core.network.handler;

import com.fullfud.fullfud.client.FpvClientHandler;
import com.fullfud.fullfud.common.entity.FpvDroneEntity;
import com.fullfud.fullfud.common.entity.drone.FpvDroneConfig;
import com.fullfud.fullfud.core.network.FpvConfiguratorSessions;
import com.fullfud.fullfud.core.network.packet.FpvControlPacket;
import com.fullfud.fullfud.core.network.packet.FpvReleasePacket;
import com.fullfud.fullfud.core.network.packet.OpenFpvConfiguratorPacket;
import com.fullfud.fullfud.core.network.packet.UpdateFpvDroneConfigPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

public final class FpvNetworkHandlers {
   private FpvNetworkHandlers() {
   }

   public static void handleControl(FpvControlPacket packet, ServerPlayer sender) {
      if (sender != null) {
         ServerLevel level = sender.serverLevel();
         if (level != null) {
            if (level.getEntity(packet.droneId()) instanceof FpvDroneEntity drone) {
               drone.applyControl(packet, sender);
            }
         }
      }
   }

   public static void handleRelease(FpvReleasePacket packet, ServerPlayer sender) {
      if (sender != null) {
         ServerLevel level = sender.serverLevel();
         if (level != null) {
            if (level.getEntity(packet.droneId()) instanceof FpvDroneEntity drone) {
               drone.requestRelease(sender);
            }
         }
      }
   }

   public static void handleOpenConfigurator(OpenFpvConfiguratorPacket packet) {
      DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> FpvClientHandler.openConfigurator(packet.droneId(), FpvDroneConfig.fromTag(packet.configTag())));
   }

   public static void handleUpdateConfigurator(UpdateFpvDroneConfigPacket packet, ServerPlayer sender) {
      if (sender != null) {
         ServerLevel level = sender.serverLevel();
         if (level != null) {
            if (level.getEntity(packet.droneId()) instanceof FpvDroneEntity drone
               && FpvConfiguratorSessions.consume(sender, drone)
               && FpvDroneConfig.isValidNetworkTag(packet.configTag())) {
               drone.setDroneConfig(FpvDroneConfig.fromTag(packet.configTag()));
            }
         }
      }
   }
}
