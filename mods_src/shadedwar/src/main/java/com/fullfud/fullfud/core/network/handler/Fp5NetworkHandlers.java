package com.fullfud.fullfud.core.network.handler;

import com.fullfud.fullfud.common.entity.Fp5FlamingoEntity;
import com.fullfud.fullfud.common.item.MonitorItem;
import com.fullfud.fullfud.common.menu.Fp5MonitorMenu;
import com.fullfud.fullfud.core.network.packet.Fp5LaunchPacket;
import com.fullfud.fullfud.core.network.packet.Fp5TargetPacket;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

public final class Fp5NetworkHandlers {
   private Fp5NetworkHandlers() {
   }

   public static void handleLaunch(Fp5LaunchPacket packet, ServerPlayer sender) {
      if (packet != null && isAuthorizedMonitor(sender, packet.flamingoId()) && validTarget(packet.targetX(), packet.targetY(), packet.targetZ())) {
         BlockPos targetPos = new BlockPos(packet.targetX(), packet.targetY(), packet.targetZ());
         findLoadedFlamingo(sender, packet.flamingoId()).filter(flamingo -> flamingo.canAccess(sender)).ifPresent(flamingo -> {
            if (flamingo.isDamaged()) {
               sender.sendSystemMessage(Component.translatable("message.fullfud.missile_damaged"));
            } else if (flamingo.level().getWorldBorder().isWithinBounds(targetPos)) {
               double dx = targetPos.getX() + 0.5 - flamingo.getX();
               double dz = targetPos.getZ() + 0.5 - flamingo.getZ();
               double dist = Math.sqrt(dx * dx + dz * dz);
               if (dist < 400.0) {
                  sender.sendSystemMessage(Component.translatable("message.fullfud.fp5.target_too_close", new Object[]{(int)Math.round(dist), (int)Math.round(400.0)}));
               } else {
                  flamingo.launchToCoordinates(targetPos);
               }
            }
         });
      }
   }

   public static void handleTarget(Fp5TargetPacket packet, ServerPlayer sender) {
      if (packet != null && isAuthorizedMonitor(sender, packet.flamingoId()) && validTarget(packet.x(), packet.y(), packet.z())) {
         BlockPos target = new BlockPos(packet.x(), packet.y(), packet.z());
         findLoadedFlamingo(sender, packet.flamingoId())
            .filter(flamingo -> flamingo.canAccess(sender))
            .filter(flamingo -> flamingo.level().getWorldBorder().isWithinBounds(target))
            .ifPresent(flamingo -> flamingo.setMonitorTarget(target));
      }
   }

   public static boolean validTarget(int x, int y, int z) {
      return Math.abs((long)x) <= 30000000L && Math.abs((long)z) <= 30000000L && y >= -2048 && y <= 2048;
   }

   public static boolean isAuthorizedMonitor(ServerPlayer player, UUID id) {
      if (player != null
         && id != null
         && player.isAlive()
         && !player.isSpectator()
         && player.containerMenu instanceof Fp5MonitorMenu menu
         && id.equals(menu.getFlamingoId())) {
         for (ItemStack stack : player.getInventory().items) {
            if (stack.getItem() instanceof MonitorItem && MonitorItem.getLinkedFp5(stack).filter(id::equals).isPresent()) {
               return true;
            }
         }

         ItemStack offhand = player.getOffhandItem();
         return offhand.getItem() instanceof MonitorItem && MonitorItem.getLinkedFp5(offhand).filter(id::equals).isPresent();
      } else {
         return false;
      }
   }

   public static Optional<Fp5FlamingoEntity> findLoadedFlamingo(ServerPlayer player, UUID id) {
      if (player != null && id != null && player.getServer() != null) {
         for (ServerLevel level : player.getServer().getAllLevels()) {
            if (level.getEntity(id) instanceof Fp5FlamingoEntity flamingo && flamingo.isAlive()) {
               return Optional.of(flamingo);
            }
         }

         return Optional.empty();
      } else {
         return Optional.empty();
      }
   }
}
