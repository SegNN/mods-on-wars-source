package com.fullfud.fullfud.core.network.handler;

import com.fullfud.fullfud.client.ShahedClientHandler;
import com.fullfud.fullfud.common.entity.ShahedDroneEntity;
import com.fullfud.fullfud.common.menu.ShahedMonitorMenu;
import com.fullfud.fullfud.core.network.packet.ShahedControlPacket;
import com.fullfud.fullfud.core.network.packet.ShahedGhostUpdatePacket;
import com.fullfud.fullfud.core.network.packet.ShahedLinkPacket;
import com.fullfud.fullfud.core.network.packet.ShahedStatusPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

public final class ShahedNetworkHandlers {
   private ShahedNetworkHandlers() {
   }

   public static void handleControl(ShahedControlPacket packet, ServerPlayer sender) {
      if (sender != null && packet != null && sender.containerMenu instanceof ShahedMonitorMenu menu && packet.droneId().equals(menu.getDroneId())) {
         ServerLevel level = sender.serverLevel();
         if (level.getEntity(packet.droneId()) instanceof ShahedDroneEntity drone) {
            drone.applyControl(packet, sender);
         }
      }
   }

   public static void handleStatus(ShahedStatusPacket packet) {
      DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ShahedClientHandler.handleStatusPacket(packet));
   }

   public static void handleGhostUpdate(ShahedGhostUpdatePacket packet) {
      DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ShahedClientHandler.handleGhostPacket(packet));
   }

   public static void handleLinkUpdate(ShahedLinkPacket packet) {
      DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ShahedClientHandler.handleLinkPacket(packet));
   }
}
