package com.flpv.item;

import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.Item.Properties;

public final class FLPVKnifeItem extends SwordItem {
   public final String variant;

   public FLPVKnifeItem(String var1, int var2, float var3, Properties var4) {
      super(Tiers.IRON, var2, var3, var4);
      this.variant = var1;
   }
}
