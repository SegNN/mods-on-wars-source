package com.flpv.weed.client;

import com.flpv.weed.WeedGeoBlockEntity;
import com.flpv.weed.WeedPotBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

public record WeedPotHint(String key, String text, int color) {
   private static final int GREEN = 10215773;
   private static final int BLUE = 5949695;
   private static final int GOLD = 15778379;
   private static final int GREY = 10391934;
   private static final int RED = 15680580;

   public static WeedPotHint of(Minecraft var0, BlockPos var1) {
      if (var0.level == null) {
         return null;
      } else {
         BlockState var2 = var0.level.getBlockState(var1);
         if (!(var2.getBlock() instanceof WeedPotBlock)) {
            return null;
         } else {
            long var3 = var0.level.getGameTime();
            long var5 = 0L;
            long var7 = 0L;
            if (var0.level.getBlockEntity(var1) instanceof WeedGeoBlockEntity var9) {
               var5 = var9.growAt();
               var7 = var9.dryAt();
            }

            int var14 = (Integer)var2.getValue(WeedPotBlock.SOIL);
            int var15 = (Integer)var2.getValue(WeedPotBlock.STAGE);
            if ((Boolean)var2.getValue(WeedPotBlock.DEAD)) {
               return new WeedPotHint("ПКМ", "КУСТ ЗАСОХ · ПОДНЯТЬ И ВЫСЫПАТЬ НА УЛИЦЕ (ЛКМ)", 15680580);
            } else if (var14 == 3) {
               return new WeedPotHint("ПКМ", "ЗЕМЛЯ ОТРАВЛЕНА · ПОДНЯТЬ И ВЫСЫПАТЬ НА УЛИЦЕ (ЛКМ)", 15680580);
            } else if (var14 == 0) {
               return new WeedPotHint("ПКМ", "НУЖНО 2 ВЕДРА ЗЕМЛИ", 10391934);
            } else if (var14 == 1) {
               return new WeedPotHint("ПКМ", "НУЖНО ЕЩЁ 1 ВЕДРО ЗЕМЛИ", 10391934);
            } else if (!(Boolean)var2.getValue(WeedPotBlock.PLANTED) && var15 == 0) {
               return var2.getValue(WeedPotBlock.WET)
                  ? new WeedPotHint("ПКМ", "ПОСАДИТЬ СЕМЕЧКО", 10215773)
                  : new WeedPotHint("ПКМ", "ПРОЛИТЬ ЗЕМЛЮ ЛЕЙКОЙ", 5949695);
            } else if (var15 >= 4) {
               int var11 = 9 - Integer.bitCount(var0.level.getBlockEntity(var1) instanceof WeedGeoBlockEntity var12 ? var12.cutMask() : 0);
               return new WeedPotHint(
                  "ПКМ",
                  (
                        var0.level.getBlockEntity(var1) instanceof WeedGeoBlockEntity var16 && var16.tobacco()
                           ? "СРЕЗАТЬ СЕКАТОРОМ · ЛИСТЬЕВ "
                           : "СРЕЗАТЬ СЕКАТОРОМ · ШИШЕК "
                     )
                     + var11,
                  15778379
               );
            } else if ((Boolean)var2.getValue(WeedPotBlock.WET)) {
               return new WeedPotHint("ЖДИ", "РАСТЁТ · СТАДИЯ " + var15 + "/4 · " + time(var5 - var3), 10215773);
            } else {
               return var15 != 0 && var7 > 0L
                  ? new WeedPotHint("ПКМ", "ПОЛИТЬ · ЗАСОХНЕТ ЧЕРЕЗ " + time(var7 + 6000L - var3), 5949695)
                  : new WeedPotHint("ПКМ", "ПОЛИТЬ", 5949695);
            }
         }
      }
   }

   private static String time(long var0) {
      long var2 = Math.max(0L, (var0 + 19L) / 20L);
      return var2 / 60L + ":" + String.format("%02d", var2 % 60L);
   }
}
