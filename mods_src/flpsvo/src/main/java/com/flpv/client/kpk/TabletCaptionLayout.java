package com.flpv.client.kpk;

public final class TabletCaptionLayout {
   private TabletCaptionLayout() {
   }

   public static float[] centers(float var0, float var1, int[] var2) {
      float var3 = Math.min(10.0F, var0 * 0.02F);
      float var4 = Math.max(3.0F, var0 * 0.008F);
      float[] var5 = new float[var2.length];
      float var6 = var3 - var4;
      int var7 = 0;

      for (int var8 = 0; var8 < var5.length; var8++) {
         if (TabletAccess.visible(MenuSection.values()[var8])) {
            int var9 = TabletMenuLayout.rowOf(MenuSection.values()[var8]);
            if (var9 != var7) {
               var7 = var9;
               var6 = var3 - var4;
            }

            var5[var8] = (float)TabletMenuLayout.desktopX(TabletMenuLayout.centerX(MenuSection.values()[var8])) * var0 / 800.0F;
            float var10 = Math.max(var1, (float)var2[var8]) / 2.0F;
            if (var5[var8] - var10 < var6 + var4 || var5[var8] + var10 > var0 - var3) {
               return null;
            }

            var6 = var5[var8] + var10;
         }
      }

      return var5;
   }
}
