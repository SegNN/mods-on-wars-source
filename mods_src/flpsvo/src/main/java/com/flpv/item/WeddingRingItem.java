package com.flpv.item;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;

public class WeddingRingItem extends Item {
   public WeddingRingItem(Properties var1) {
      super(var1);
   }

   public void appendHoverText(ItemStack var1, @Nullable Level var2, List<Component> var3, TooltipFlag var4) {
      var3.add(Component.translatable("item.flpv.wedding_ring.tooltip").withStyle(ChatFormatting.GRAY));
      var3.add(Component.translatable("item.flpv.wedding_ring.tooltip2").withStyle(ChatFormatting.GRAY));
   }
}
