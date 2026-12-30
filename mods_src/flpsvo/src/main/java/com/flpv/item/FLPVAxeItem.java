package com.flpv.item;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.context.UseOnContext;

public final class FLPVAxeItem extends AxeItem {
   public static final int BITE_TICKS = 4;

   public FLPVAxeItem(Properties var1) {
      super(Tiers.IRON, 6.0F, -3.1F, var1);
   }

   public InteractionResult useOn(UseOnContext var1) {
      return InteractionResult.PASS;
   }
}
