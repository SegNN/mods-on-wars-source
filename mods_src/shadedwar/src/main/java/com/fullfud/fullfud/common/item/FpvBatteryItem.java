package com.fullfud.fullfud.common.item;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;

public class FpvBatteryItem extends Item {
   public static final String TAG_CHARGE = "Charge";

   public FpvBatteryItem(Properties properties) {
      super(properties);
   }

   public static float getCharge(ItemStack stack) {
      CompoundTag tag = stack.getTag();
      return tag != null && tag.contains("Charge") ? Mth.clamp(tag.getFloat("Charge"), 0.0F, 1.0F) : 1.0F;
   }

   public static ItemStack withCharge(ItemStack stack, float charge) {
      stack.getOrCreateTag().putFloat("Charge", Mth.clamp(charge, 0.0F, 1.0F));
      return stack;
   }

   public boolean isBarVisible(ItemStack stack) {
      return true;
   }

   public int getBarWidth(ItemStack stack) {
      return Math.round(getCharge(stack) * 13.0F);
   }

   public int getBarColor(ItemStack stack) {
      return Mth.hsvToRgb(getCharge(stack) / 3.0F, 1.0F, 1.0F);
   }

   public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
      tooltip.add(Component.translatable("item.fullfud.fpv_battery.charge", new Object[]{Math.round(getCharge(stack) * 100.0F)}).withStyle(ChatFormatting.GRAY));
      tooltip.add(Component.translatable("item.fullfud.fpv_battery.hint").withStyle(ChatFormatting.DARK_GRAY));
   }
}
