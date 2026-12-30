package com.raiiiden.warborn.common.patch;

import com.raiiiden.warborn.common.init.ModItemRegistry;
import com.raiiiden.warborn.common.item.PatchItem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import org.jetbrains.annotations.Nullable;

public final class PatchItemHelper {
   private PatchItemHelper() {
   }

   @Nullable
   public static String getPatchId(ItemStack stack) {
      if (!stack.isEmpty() && stack.getItem() instanceof PatchItem) {
         if (stack.hasTag() && stack.getTag().contains("WarbornPatchId")) {
            String id = stack.getTag().getString("WarbornPatchId");
            return id.isEmpty() ? null : id;
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   public static ItemStack createPatchStack(String patchId) {
      ItemStack stack = new ItemStack((ItemLike)ModItemRegistry.PATCH.get());
      stack.getOrCreateTag().putString("WarbornPatchId", patchId);
      return stack;
   }

   public static boolean isPatchStackFor(ItemStack stack, String patchId) {
      String id = getPatchId(stack);
      return patchId != null && patchId.equals(id);
   }

   public static boolean playerHasPatchItem(ServerPlayer player, String patchId) {
      for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
         if (isPatchStackFor(player.getInventory().getItem(i), patchId)) {
            return true;
         }
      }

      return isPatchStackFor(player.getOffhandItem(), patchId);
   }

   public static boolean consumeOnePatchItem(ServerPlayer player, String patchId) {
      for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
         ItemStack stack = player.getInventory().getItem(i);
         if (isPatchStackFor(stack, patchId)) {
            stack.shrink(1);
            if (stack.isEmpty()) {
               player.getInventory().setItem(i, ItemStack.EMPTY);
            }

            player.getInventory().setChanged();
            return true;
         }
      }

      ItemStack off = player.getOffhandItem();
      if (isPatchStackFor(off, patchId)) {
         off.shrink(1);
         if (off.isEmpty()) {
            player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
         }

         player.getInventory().setChanged();
         return true;
      } else {
         return false;
      }
   }
}
