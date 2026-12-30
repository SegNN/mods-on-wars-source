package com.fullfud.fullfud.common.menu;

import com.fullfud.fullfud.common.entity.ShahedDroneEntity;
import com.fullfud.fullfud.core.FullfudRegistries;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;

public class ShahedMonitorMenu extends AbstractContainerMenu {
   private final UUID droneId;
   private final int droneEntityId;

   public ShahedMonitorMenu(int containerId, Inventory inventory, FriendlyByteBuf buffer) {
      this(containerId, inventory, readDroneUuid(buffer), readDroneEntityId(buffer));
   }

   public ShahedMonitorMenu(int containerId, Inventory inventory, UUID droneId, int droneEntityId) {
      super((MenuType)FullfudRegistries.SHAHED_MONITOR_MENU.get(), containerId);
      this.droneId = droneId;
      this.droneEntityId = droneEntityId;
   }

   public UUID getDroneId() {
      return this.droneId;
   }

   public int getDroneEntityId() {
      return this.droneEntityId;
   }

   public boolean stillValid(Player player) {
      if (this.droneId == null || player == null || !player.isAlive()) {
         return false;
      } else {
         return player instanceof ServerPlayer serverPlayer ? findDrone(serverPlayer, this.droneId).isPresent() : true;
      }
   }

   public ItemStack quickMoveStack(Player player, int slot) {
      return ItemStack.EMPTY;
   }

   public void removed(Player player) {
      super.removed(player);
      if (player instanceof ServerPlayer serverPlayer && this.droneId != null) {
         if (!findDrone(serverPlayer, this.droneId).map(drone -> {
            drone.removeViewer(serverPlayer);
            drone.endRemoteControl(serverPlayer);
            return true;
         }).orElse(false)) {
            CompoundTag root = serverPlayer.getPersistentData();
            if (root.contains("fullfud_shahed_remote", 10)) {
               CompoundTag tag = root.getCompound("fullfud_shahed_remote");
               ShahedDroneEntity.forceRestoreFromPersistentData(serverPlayer, tag);
               root.remove("fullfud_shahed_remote");
            }
         }
      }
   }

   private static Optional<ShahedDroneEntity> findDrone(ServerPlayer player, UUID droneId) {
      ServerLevel currentLevel = player.serverLevel();
      Optional<ShahedDroneEntity> local = ShahedDroneEntity.find(currentLevel, droneId);
      if (local.isPresent()) {
         return local;
      } else if (player.getServer() == null) {
         return Optional.empty();
      } else {
         for (ServerLevel level : player.getServer().getAllLevels()) {
            if (level != currentLevel) {
               Optional<ShahedDroneEntity> found = ShahedDroneEntity.find(level, droneId);
               if (found.isPresent()) {
                  return found;
               }
            }
         }

         return Optional.empty();
      }
   }

   private static UUID readDroneUuid(FriendlyByteBuf buffer) {
      return buffer != null && buffer.readableBytes() >= 16 ? buffer.readUUID() : null;
   }

   private static int readDroneEntityId(FriendlyByteBuf buffer) {
      return buffer != null && buffer.readableBytes() >= 4 ? buffer.readInt() : -1;
   }
}
