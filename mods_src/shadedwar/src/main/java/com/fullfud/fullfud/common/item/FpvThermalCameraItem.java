package com.fullfud.fullfud.common.item;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;

public class FpvThermalCameraItem extends Item {
   public FpvThermalCameraItem(Properties properties) {
      super(properties);
   }

   public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
      tooltip.add(Component.translatable("item.fullfud.fpv_thermal_camera.hint").withStyle(ChatFormatting.GRAY));
   }
}
