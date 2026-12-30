package com.raiiiden.warborn.common.util;

import com.raiiiden.warborn.common.object.capability.PlateHolderProvider;
import com.raiiiden.warborn.common.object.plate.MaterialType;
import com.raiiiden.warborn.common.object.plate.Plate;
import com.raiiiden.warborn.common.object.plate.ProtectionTier;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.item.ItemStack;

public final class PlateTooltip {
   private static final String KEY_PREFIX_TOOLTIP = "tooltip.warborn.";
   private static final String KEY_PREFIX_ITEM = "item.warborn.";
   private static final String KEY_PLATE_RATING = "tooltip.warborn.plate.rating";
   private static final String KEY_PLATE_MATERIAL = "tooltip.warborn.plate.material";
   private static final String KEY_PLATE_DURABILITY = "tooltip.warborn.plate.durability";
   private static final String KEY_PLATE_MOVEMENT = "tooltip.warborn.plate.movement";
   private static final String KEY_PLATE_MOVEMENT_SUFFIX = "tooltip.warborn.plate.movement.suffix";
   private static final String KEY_PLATE_VEST_ONLY = "tooltip.warborn.plate.vest_only";
   private static final String KEY_VEST_COMPATIBLE = "tooltip.warborn.vest.compatible";
   private static final String KEY_VEST_FRONT = "tooltip.warborn.vest.front";
   private static final String KEY_VEST_BACK = "tooltip.warborn.vest.back";
   private static final String KEY_VEST_SPEED = "tooltip.warborn.vest.speed";

   private PlateTooltip() {
   }

   public static void addPlate(List<Component> tip, ProtectionTier tier, MaterialType material, ItemStack stack) {
      int maxDur = material.getBaseDurability();
      int curDur = maxDur - stack.getDamageValue();
      tip.add(Component.translatable("tooltip.warborn.plate.rating", new Object[]{tier.getDisplayName()}).withStyle(ChatFormatting.GRAY));
      tip.add(Component.translatable("tooltip.warborn.plate.material", new Object[]{material.getDisplayName()}).withStyle(ChatFormatting.GRAY));
      Style durabilityStyle = getDurabilityColor(curDur, maxDur);
      tip.add(
         Component.translatable(
               "tooltip.warborn.plate.durability",
               new Object[]{
                  Component.literal(String.valueOf(curDur)).withStyle(durabilityStyle),
                  Component.literal(String.valueOf(maxDur)).withStyle(ChatFormatting.GRAY)
               }
            )
            .withStyle(ChatFormatting.GRAY)
      );
      float speed = material.getSpeedModifier();
      String pct = String.format("%+.1f%%", speed * 100.0F);
      ChatFormatting speedColour = speed >= 0.0F ? ChatFormatting.GREEN : ChatFormatting.RED;
      tip.add(
         Component.translatable("tooltip.warborn.plate.movement", new Object[]{Component.literal(pct).withStyle(speedColour)})
            .withStyle(ChatFormatting.GRAY)
            .append(Component.translatable("tooltip.warborn.plate.movement.suffix").withStyle(ChatFormatting.DARK_GRAY))
      );
      tip.add(Component.translatable("tooltip.warborn.plate.vest_only").withStyle(ChatFormatting.RED));
   }

   public static void addChestplate(List<Component> list, ItemStack stack) {
      list.add(Component.translatable("tooltip.warborn.vest.compatible").withStyle(style -> style.withColor(16755200)));
      stack.getCapability(PlateHolderProvider.CAP)
         .ifPresent(
            cap -> {
               float totalSpeed = 0.0F;
               int count = 0;
               Plate front = cap.hasFrontPlate() ? cap.getFrontPlate() : null;
               Plate back = cap.hasBackPlate() ? cap.getBackPlate() : null;
               if (front != null && !front.isBroken()) {
                  list.add(
                     Component.translatable("tooltip.warborn.vest.front", new Object[]{front.getMaterial().getDisplayName(), front.getTier().getDisplayName()})
                        .withStyle(ChatFormatting.GRAY)
                  );
                  totalSpeed += front.getSpeedModifier();
                  count++;
               }

               if (back != null && !back.isBroken()) {
                  list.add(
                     Component.translatable("tooltip.warborn.vest.back", new Object[]{back.getMaterial().getDisplayName(), back.getTier().getDisplayName()})
                        .withStyle(ChatFormatting.GRAY)
                  );
                  totalSpeed += back.getSpeedModifier();
                  count++;
               }

               if (count > 0) {
                  float avg = totalSpeed / count;
                  String pct = String.format("%+.1f%%", avg * 100.0F);
                  ChatFormatting colour = avg >= 0.0F ? ChatFormatting.GREEN : ChatFormatting.RED;
                  list.add(
                     Component.translatable("tooltip.warborn.vest.speed", new Object[]{Component.literal(pct).withStyle(colour)}).withStyle(ChatFormatting.GRAY)
                  );
               }
            }
         );
   }

   private static Style getDurabilityColor(int current, int max) {
      double percentage = (double)current / max;
      if (percentage > 0.6) {
         return Style.EMPTY.applyFormat(ChatFormatting.GREEN);
      } else {
         return percentage > 0.25 ? Style.EMPTY.applyFormat(ChatFormatting.YELLOW) : Style.EMPTY.applyFormat(ChatFormatting.RED);
      }
   }
}
