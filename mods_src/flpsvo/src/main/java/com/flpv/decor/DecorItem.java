package com.flpv.decor;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;

public class DecorItem extends BlockItem {
   public DecorItem(Block var1, Properties var2) {
      super(var1, var2);
   }

   public InteractionResult useOn(UseOnContext var1) {
      return var1.getPlayer() != null && !var1.getPlayer().isSecondaryUseActive() && this.getBlock() instanceof DecorBlock var2
         ? DecorPlace.use(var1, var2)
         : super.useOn(var1);
   }
}
