package com.flpv.weed;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.block.Block;

public class WeedPotItem extends WeedGeoBlockItem {
   public WeedPotItem(Block var1, Properties var2) {
      super(var1, var2, "weed_pot", Set.of());
   }

   @Override
   public Set<String> hiddenBones(ItemStack var1) {
      CompoundTag var2 = var1.getTagElement("BlockEntityTag");
      HashSet var3 = new HashSet<>(WeedPotBlock.hiddenBones(WeedPotBlock.stateOf(var1), var2 != null && var2.getBoolean("Tobacco")));
      if (var2 != null) {
         var3.addAll(WeedGeoBlockEntity.cutBones(var2.getInt("Cut")));
      }

      return var3;
   }

   public static boolean hasSoil(ItemStack var0) {
      return var0.getItem() instanceof WeedPotItem && (Integer)WeedPotBlock.stateOf(var0).getValue(WeedPotBlock.SOIL) != 0;
   }

   static void empty(ItemStack var0) {
      CompoundTag var1 = var0.getTag();
      if (var1 != null) {
         var1.remove("BlockStateTag");
         var1.remove("BlockEntityTag");
         if (var1.isEmpty()) {
            var0.setTag(null);
         }
      }
   }
}
