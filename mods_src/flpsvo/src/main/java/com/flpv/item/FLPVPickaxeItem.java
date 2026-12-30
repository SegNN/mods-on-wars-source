package com.flpv.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public final class FLPVPickaxeItem extends PickaxeItem {
   private static final float SLOWEST = 40.0F;

   public FLPVPickaxeItem(Properties var1) {
      super(Tiers.IRON, 1, -2.8F, var1);
   }

   public float getDestroySpeed(ItemStack var1, BlockState var2) {
      float var3 = var2.requiresCorrectToolForDrops() && !this.isCorrectToolForDrops(var1, var2) ? 100.0F : 30.0F;
      return Math.max(this.speed, var2.getDestroySpeed(EmptyBlockGetter.INSTANCE, BlockPos.ZERO) * var3 / 40.0F);
   }

   public void appendHoverText(ItemStack var1, Level var2, List<Component> var3, TooltipFlag var4) {
      var3.add(Component.translatable("item.flpv.pickaxe.tooltip").withStyle(ChatFormatting.GRAY));
   }
}
