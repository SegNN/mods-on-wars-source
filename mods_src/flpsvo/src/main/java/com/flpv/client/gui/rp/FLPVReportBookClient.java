package com.flpv.client.gui.rp;

import com.flpv.data.PromotionData;
import net.minecraft.client.Minecraft;

public final class FLPVReportBookClient {
   public static volatile PromotionData.PromotionView current;

   private FLPVReportBookClient() {
   }

   public static void handleSync(boolean var0, PromotionData.PromotionView var1) {
      current = var1;
      Minecraft var2 = Minecraft.getInstance();
      if (var2 != null) {
         if (var0) {
            var2.setScreen(new FLPVReportBookScreen(var1));
         } else if (var2.screen instanceof FLPVReportBookScreen var3) {
            var3.update(var1);
         } else if (var2.screen instanceof FLPVPromotionBookScreen var4) {
            var4.update(var1);
         }
      }
   }
}
