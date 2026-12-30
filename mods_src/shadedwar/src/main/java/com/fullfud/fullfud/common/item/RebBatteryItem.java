package com.fullfud.fullfud.common.item;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

public class RebBatteryItem extends Item {
   public static final String TAG_ENERGY_TICKS = "EnergyTicks";
   public static final int MAX_CHARGE_TICKS = 4000;

   public RebBatteryItem(Properties properties) {
      super(properties);
   }

   public ItemStack getDefaultInstance() {
      ItemStack stack = super.getDefaultInstance();
      setChargeTicks(stack, 4000);
      return stack;
   }

   public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
      int ticks = getChargeTicks(stack);
      float percent = ticks / 4000.0F * 100.0F;
      tooltip.add(Component.translatable("item.fullfud.reb_battery.charge", new Object[]{String.format("%.0f%%", percent)}).withStyle(ChatFormatting.GRAY));
   }

   public static int getChargeTicks(ItemStack stack) {
      CompoundTag tag = stack.getOrCreateTag();
      if (!tag.contains("EnergyTicks")) {
         tag.putInt("EnergyTicks", 4000);
      }

      return Math.min(tag.getInt("EnergyTicks"), 4000);
   }

   public static void setChargeTicks(ItemStack stack, int value) {
      CompoundTag tag = stack.getOrCreateTag();
      tag.putInt("EnergyTicks", Math.max(0, Math.min(4000, value)));
   }

   public InteractionResult useOn(UseOnContext context) {
      return InteractionResult.PASS;
   }
}
