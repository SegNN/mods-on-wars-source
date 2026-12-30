package com.flpv.kit;

import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;

public interface KitModelItem {
   KitPiece piece();

   static Component withCamo(Component var0, KitPiece var1, ItemStack var2) {
      if (var1.camos().isEmpty()) {
         return var0;
      } else {
         KitCamo var3 = var1.camoOr(KitData.camo(var2));
         if (var3 == null) {
            return var0;
         } else {
            MutableComponent var4 = var0.copy();
            return var4.append(", " + var3.title.toLowerCase(Locale.ROOT));
         }
      }
   }
}
