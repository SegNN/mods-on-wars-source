package com.raiiiden.warborn.common.patch;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public final class PatchAttachment {
   private PatchAttachment() {
   }

   public static List<String> getPatchIds(ItemStack stack) {
      if (!stack.isEmpty() && stack.hasTag()) {
         ListTag list = stack.getTag().getList("WarbornPatches", 8);
         if (list.isEmpty()) {
            return List.of();
         } else {
            List<String> ids = new ArrayList<>(list.size());

            for (Tag tag : list) {
               String id = tag.getAsString();
               if (!id.isEmpty()) {
                  ids.add(id);
               }
            }

            return Collections.unmodifiableList(ids);
         }
      } else {
         return List.of();
      }
   }

   public static boolean isEmpty(ItemStack stack) {
      return getPatchIds(stack).isEmpty();
   }

   public static boolean contains(ItemStack stack, String patchId) {
      return getPatchIds(stack).contains(patchId);
   }

   public static int count(ItemStack stack) {
      return getPatchIds(stack).size();
   }

   public static void setPatchIds(ItemStack stack, List<String> patchIds) {
      if (!stack.isEmpty()) {
         if (patchIds != null && !patchIds.isEmpty()) {
            ListTag list = new ListTag();

            for (String id : patchIds) {
               if (id != null && !id.isEmpty()) {
                  list.add(StringTag.valueOf(id));
               }
            }

            stack.getOrCreateTag().put("WarbornPatches", list);
         } else {
            if (stack.hasTag()) {
               stack.getTag().remove("WarbornPatches");
               if (stack.getTag().isEmpty()) {
                  stack.setTag(null);
               }
            }
         }
      }
   }

   public static void clear(ItemStack stack) {
      setPatchIds(stack, List.of());
   }

   public static boolean addPatch(ItemStack stack, String patchId) {
      List<String> current = new ArrayList<>(getPatchIds(stack));
      if (current.contains(patchId)) {
         return false;
      } else if (current.size() >= 3) {
         return false;
      } else {
         current.add(patchId);
         setPatchIds(stack, current);
         return true;
      }
   }

   public static void addTooltip(ItemStack stack, List<Component> tooltip) {
      List<String> ids = getPatchIds(stack);
      if (!ids.isEmpty()) {
         tooltip.add(Component.translatable("warborn.patch.on_armor_header").withStyle(ChatFormatting.GRAY));

         for (String id : ids) {
            tooltip.add(Component.translatable("warborn.patch.on_armor_line", new Object[]{id}).withStyle(ChatFormatting.DARK_AQUA));
         }
      }
   }
}
