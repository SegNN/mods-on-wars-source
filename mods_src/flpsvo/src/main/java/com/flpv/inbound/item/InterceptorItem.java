package com.flpv.inbound.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;

public class InterceptorItem extends Item {
   public InterceptorItem(Properties var1) {
      super(var1);
   }

   public void appendHoverText(ItemStack var1, Level var2, List<Component> var3, TooltipFlag var4) {
      var3.add(Component.translatable("item.flpv.interceptor.tip").withStyle(ChatFormatting.GRAY));
   }
}
