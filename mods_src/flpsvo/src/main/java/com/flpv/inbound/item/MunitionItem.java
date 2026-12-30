package com.flpv.inbound.item;

import com.flpv.inbound.registry.ModDataComponents;
import com.flpv.inbound.strike.Munitions;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;

public class MunitionItem extends Item {
   private static final int BAR_COLOR = 14721072;

   public MunitionItem(Properties var1) {
      super(var1);
   }

   public void appendHoverText(ItemStack var1, Level var2, List<Component> var3, TooltipFlag var4) {
      var3.add(Component.translatable(this.getDescriptionId() + ".tip").withStyle(ChatFormatting.GRAY));
      int var5 = Munitions.perItem(this);
      if (var5 > 1) {
         var3.add(Component.translatable("item.flpv.munition.rounds", new Object[]{Munitions.left(var1, var5), var5}).withStyle(ChatFormatting.GOLD));
      }
   }

   public boolean isBarVisible(ItemStack var1) {
      return ModDataComponents.hasRounds(var1);
   }

   public int getBarWidth(ItemStack var1) {
      int var2 = Munitions.perItem(this);
      return Math.round(13.0F * Munitions.left(var1, var2) / var2);
   }

   public int getBarColor(ItemStack var1) {
      return 14721072;
   }
}
