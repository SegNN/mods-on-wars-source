package com.flpv.client.hud;

import com.flpv.client.screens.FPReturn;
import com.flpv.server.FLPVPatience;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public final class SilenceHud {
   private static final float FROM = 5.0F;
   private static final int AMBER = -16310;
   private static final int W = 226;
   private static final int H = 34;
   private static final String SMALL = "Ждём ответа, выходить не нужно";
   private static float up;
   private static long last;
   private static int shown = -1;
   private static String big = "";

   private SilenceHud() {
   }

   static void render(Minecraft var0, GuiGraphics var1) {
      long var2 = Util.getMillis();
      float var4 = Math.min(0.1F, (float)(var2 - last) / 1000.0F);
      float var5 = FPReturn.silent();
      last = var2;
      boolean var6 = var5 >= 5.0F;
      up = var6 ? Math.min(1.0F, up + var4 * 5.0F) : Math.max(0.0F, up - var4 * 4.0F);
      if (!(up <= 0.02F) && !var0.options.hideGui) {
         if (var6 && (int)var5 != shown) {
            shown = (int)var5;
            big = "СЕРВЕР НЕ ОТВЕЧАЕТ: " + shown + " С";
         }

         float var7 = CockpitHud.ease(up);
         BattleHud.push(var1);

         try {
            int var8 = (BattleHud.width() - 226) / 2;
            int var9 = Math.round(BattleHud.height() * 0.2F - (1.0F - var7) * 6.0F);
            CockpitHud.plate(var1, var8, var9, 226, 34, var7, -16310);
            BattleHud.text(var1, big, var8 + (226 - BattleHud.width(big)) / 2.0F, var9 + 6, BattleHud.fade(-16310, var7), true);
            BattleHud.small(
               var1,
               "Ждём ответа, выходить не нужно",
               var8 + (226 - BattleHud.smallWidth("Ждём ответа, выходить не нужно")) / 2.0F,
               var9 + 19,
               BattleHud.fade(-3094857, var7),
               true
            );
            float var10 = var6 ? Math.max(0.0F, 1.0F - var5 / FLPVPatience.SECONDS) : 1.0F;
            var1.fill(var8 + 8, var9 + 34 - 5, var8 + 226 - 8, var9 + 34 - 3, BattleHud.fade(956301311, var7));
            var1.fill(var8 + 8, var9 + 34 - 5, var8 + 8 + Math.round(210.0F * var10), var9 + 34 - 3, BattleHud.fade(-16310, var7));
         } finally {
            BattleHud.pop(var1);
         }
      }
   }
}
