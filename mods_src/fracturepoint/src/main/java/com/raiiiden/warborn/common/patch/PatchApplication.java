package com.raiiiden.warborn.common.patch;

import com.raiiiden.warborn.common.item.WBArmorItem;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

public final class PatchApplication {
   private PatchApplication() {
   }

   public static PatchApplication.Result apply(ServerPlayer player, String patchId, boolean consumeItem) {
      if (patchId != null && !patchId.isEmpty()) {
         PatchData patchData = PatchConfig.getPatchById(patchId);
         if (patchData == null) {
            return PatchApplication.Result.UNKNOWN_PATCH;
         } else {
            EquipmentSlot slot = patchData.isHeadSlot() ? EquipmentSlot.HEAD : EquipmentSlot.CHEST;
            ItemStack armorStack = player.getItemBySlot(slot);
            if (armorStack.isEmpty() || !(armorStack.getItem() instanceof WBArmorItem)) {
               return PatchApplication.Result.NO_ARMOR;
            } else if (PatchAttachment.contains(armorStack, patchId)) {
               return PatchApplication.Result.ALREADY_ON_ARMOR;
            } else if (consumeItem && !PatchItemHelper.playerHasPatchItem(player, patchId)) {
               return PatchApplication.Result.NO_PATCH_ITEM;
            } else if (!PatchAttachment.addPatch(armorStack, patchId)) {
               return PatchApplication.Result.LIMIT_REACHED;
            } else if (consumeItem && !PatchItemHelper.consumeOnePatchItem(player, patchId)) {
               List<String> reverted = new ArrayList<>(PatchAttachment.getPatchIds(armorStack));
               reverted.remove(patchId);
               PatchAttachment.setPatchIds(armorStack, reverted);
               return PatchApplication.Result.CONSUME_FAILED;
            } else {
               return PatchApplication.Result.SUCCESS;
            }
         }
      } else {
         return PatchApplication.Result.UNKNOWN_PATCH;
      }
   }

   public static int removeAll(ServerPlayer player, boolean returnItems) {
      int removed = 0;

      for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST}) {
         ItemStack armorStack = player.getItemBySlot(slot);
         if (!armorStack.isEmpty()) {
            for (String patchId : new ArrayList<>(PatchAttachment.getPatchIds(armorStack))) {
               if (returnItems) {
                  givePatchItemStack(player, PatchItemHelper.createPatchStack(patchId));
               }

               removed++;
            }

            PatchAttachment.clear(armorStack);
         }
      }

      return removed;
   }

   public static void removeAll(ServerPlayer player) {
      removeAll(player, true);
   }

   public static boolean removeOne(ServerPlayer player, String patchId, boolean returnItems) {
      if (patchId != null && !patchId.isEmpty()) {
         PatchData patchData = PatchConfig.getPatchById(patchId);
         if (patchData == null) {
            return false;
         } else {
            EquipmentSlot slot = patchData.isHeadSlot() ? EquipmentSlot.HEAD : EquipmentSlot.CHEST;
            ItemStack armorStack = player.getItemBySlot(slot);
            if (!armorStack.isEmpty() && PatchAttachment.contains(armorStack, patchId)) {
               List<String> remaining = new ArrayList<>(PatchAttachment.getPatchIds(armorStack));
               remaining.remove(patchId);
               PatchAttachment.setPatchIds(armorStack, remaining);
               if (returnItems) {
                  givePatchItemStack(player, PatchItemHelper.createPatchStack(patchId));
               }

               return true;
            } else {
               return false;
            }
         }
      } else {
         return false;
      }
   }

   public static int countOnArmor(ServerPlayer player) {
      int count = 0;

      for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST}) {
         count += PatchAttachment.count(player.getItemBySlot(slot));
      }

      return count;
   }

   private static void givePatchItemStack(ServerPlayer player, ItemStack stack) {
      if (!player.getInventory().add(stack)) {
         player.drop(stack, false);
      }
   }

   public static Component messageFor(PatchApplication.Result result, String patchId, String slot) {
      return switch (result) {
         case SUCCESS -> Component.translatable("warborn.message.patch_installed", new Object[]{patchId});
         case UNKNOWN_PATCH -> Component.translatable("warborn.command.unknown_patch", new Object[]{patchId});
         case NO_ARMOR -> Component.translatable("warborn.message.no_armor_for_slot", new Object[]{slot});
         case ALREADY_ON_ARMOR -> Component.translatable("warborn.patch.already_on_armor");
         case LIMIT_REACHED -> Component.translatable("warborn.command.patch_limit_reached");
         case NO_PATCH_ITEM -> Component.translatable("warborn.patch.need_item");
         case CONSUME_FAILED -> Component.translatable("warborn.message.patch_consume_failed");
      };
   }

   public static enum Result {
      SUCCESS,
      UNKNOWN_PATCH,
      NO_ARMOR,
      ALREADY_ON_ARMOR,
      LIMIT_REACHED,
      NO_PATCH_ITEM,
      CONSUME_FAILED;
   }
}
