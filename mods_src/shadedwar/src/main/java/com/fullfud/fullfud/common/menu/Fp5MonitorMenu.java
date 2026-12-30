package com.fullfud.fullfud.common.menu;

import com.fullfud.fullfud.core.FullfudRegistries;
import com.fullfud.fullfud.core.network.handler.Fp5NetworkHandlers;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;

public class Fp5MonitorMenu extends AbstractContainerMenu {
   private final UUID flamingoId;
   private final int flamingoEntityId;
   private final BlockPos targetPos;
   private final boolean launched;
   private final double flamingoX;
   private final double flamingoY;
   private final double flamingoZ;

   public Fp5MonitorMenu(int containerId, Inventory inventory, FriendlyByteBuf buffer) {
      this(
         containerId,
         inventory,
         readFlamingoUuid(buffer),
         readEntityId(buffer),
         readTargetPos(buffer),
         readLaunched(buffer),
         readDoubleOrDefault(buffer, 0.0),
         readDoubleOrDefault(buffer, 0.0),
         readDoubleOrDefault(buffer, 0.0)
      );
   }

   public Fp5MonitorMenu(int containerId, Inventory inventory, UUID flamingoId, int flamingoEntityId, BlockPos targetPos, boolean launched) {
      this(containerId, inventory, flamingoId, flamingoEntityId, targetPos, launched, 0.0, 0.0, 0.0);
   }

   public Fp5MonitorMenu(
      int containerId,
      Inventory inventory,
      UUID flamingoId,
      int flamingoEntityId,
      BlockPos targetPos,
      boolean launched,
      double flamingoX,
      double flamingoY,
      double flamingoZ
   ) {
      super((MenuType)FullfudRegistries.FP5_MONITOR_MENU.get(), containerId);
      this.flamingoId = flamingoId;
      this.flamingoEntityId = flamingoEntityId;
      this.targetPos = targetPos == null ? BlockPos.ZERO : targetPos.immutable();
      this.launched = launched;
      this.flamingoX = flamingoX;
      this.flamingoY = flamingoY;
      this.flamingoZ = flamingoZ;
   }

   public UUID getFlamingoId() {
      return this.flamingoId;
   }

   public int getFlamingoEntityId() {
      return this.flamingoEntityId;
   }

   public BlockPos getTargetPos() {
      return this.targetPos;
   }

   public double getFlamingoX() {
      return this.flamingoX;
   }

   public double getFlamingoY() {
      return this.flamingoY;
   }

   public double getFlamingoZ() {
      return this.flamingoZ;
   }

   public boolean isLaunched() {
      return this.launched;
   }

   public boolean stillValid(Player player) {
      if (this.flamingoId == null || player == null || !player.isAlive()) {
         return false;
      } else {
         return !(player instanceof ServerPlayer serverPlayer)
            ? true
            : Fp5NetworkHandlers.isAuthorizedMonitor(serverPlayer, this.flamingoId)
               && Fp5NetworkHandlers.findLoadedFlamingo(serverPlayer, this.flamingoId).filter(flamingo -> flamingo.canAccess(serverPlayer)).isPresent();
      }
   }

   public ItemStack quickMoveStack(Player player, int slot) {
      return ItemStack.EMPTY;
   }

   private static UUID readFlamingoUuid(FriendlyByteBuf buffer) {
      return buffer != null && buffer.readableBytes() >= 16 ? buffer.readUUID() : null;
   }

   private static int readEntityId(FriendlyByteBuf buffer) {
      return buffer != null && buffer.readableBytes() >= 4 ? buffer.readInt() : -1;
   }

   private static BlockPos readTargetPos(FriendlyByteBuf buffer) {
      return buffer != null && buffer.readableBytes() >= 8 ? buffer.readBlockPos() : BlockPos.ZERO;
   }

   private static boolean readLaunched(FriendlyByteBuf buffer) {
      return buffer != null && buffer.isReadable() ? buffer.readBoolean() : false;
   }

   private static double readDoubleOrDefault(FriendlyByteBuf buffer, double defaultValue) {
      return buffer != null && buffer.readableBytes() >= 8 ? buffer.readDouble() : defaultValue;
   }
}
