package com.flpv.network.interaction;

import com.flpv.gunsmith.FLPVRangeGun;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.world.item.ItemStack;

public final class FLPVTradeSerializer {
   private FLPVTradeSerializer() {
   }

   public static String serializeItemStacks(List<ItemStack> var0) {
      if (var0 != null && !var0.isEmpty()) {
         CompoundTag var1 = new CompoundTag();
         ListTag var2 = new ListTag();

         for (ItemStack var4 : var0) {
            if (var4 != null && !var4.isEmpty()) {
               var2.add(var4.save(new CompoundTag()));
            }
         }

         var1.put("Items", var2);
         return var1.toString();
      } else {
         return "";
      }
   }

   public static String withoutRangeGuns(String var0) {
      return var0 != null && !var0.isBlank() && var0.contains("FlpvRangeGun") ? serializeItemStacks(deserializeItemStacks(var0)) : null;
   }

   public static List<ItemStack> deserializeItemStacks(String var0) {
      ArrayList var1 = new ArrayList();
      if (var0 != null && !var0.isBlank()) {
         try {
            CompoundTag var2 = TagParser.parseTag(var0);
            ListTag var3 = var2.getList("Items", 10);

            for (int var4 = 0; var4 < var3.size(); var4++) {
               ItemStack var5 = ItemStack.of(var3.getCompound(var4));
               if (!var5.isEmpty() && !FLPVRangeGun.is(var5)) {
                  var1.add(var5);
               }
            }
         } catch (Exception var6) {
         }

         return var1;
      } else {
         return var1;
      }
   }
}
