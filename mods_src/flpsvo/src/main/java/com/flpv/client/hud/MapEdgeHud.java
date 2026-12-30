package com.flpv.client.hud;

import com.flpv.client.FLPVClientData;
import com.flpv.data.FLPVSettings;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;

public final class MapEdgeHud {
   public static final double NEAR = 200.0;
   public static final double SECONDS = 6.0;
   public static final double FARTHEST = 1200.0;
   private static final int AMBER = -16310;
   private static final int W = 214;
   private static final int H = 34;
   private static final String[] SIDE = new String[]{"запад", "восток", "север", "юг"};
   private static final String[] BACK = new String[]{"восток", "запад", "юг", "север"};
   private static float up;
   private static long last;
   private static int side;
   private static int shown;
   private static boolean out;
   private static float bar;

   private MapEdgeHud() {
   }

   static void render(Minecraft var0, GuiGraphics var1, float var2) {
      long var3 = Util.getMillis();
      float var5 = Math.min(0.1F, (float)(var3 - last) / 1000.0F);
      last = var3;
      boolean var6 = near(var0, var2);
      up = var6 ? Math.min(1.0F, up + var5 * 5.0F) : Math.max(0.0F, up - var5 * 4.0F);
      if (!(up <= 0.02F) && !var0.options.hideGui) {
         float var7 = CockpitHud.ease(up);
         int var8 = !out && shown > 100 ? -16310 : -46532;
         String var9 = out ? "ВЫ ЗА ГРАНИЦЕЙ КАРТЫ" : "ГРАНИЦА КАРТЫ: " + shown + " БЛ";
         String var10 = out ? "Поверните на " + BACK[side] + ", до карты " + shown + " бл" : "Впереди " + SIDE[side] + ", разворачивайтесь";
         BattleHud.push(var1);

         try {
            int var11 = (BattleHud.width() - 214) / 2;
            int var12 = Math.round(BattleHud.height() * 0.2F - (1.0F - var7) * 6.0F);
            CockpitHud.plate(var1, var11, var12, 214, 34, var7, var8);
            float var13 = !out && shown > 50 ? 1.0F : 0.62F + 0.38F * Mth.cos((float)(var3 % 700L) / 700.0F * (float) (Math.PI * 2));
            BattleHud.text(var1, var9, var11 + (214 - BattleHud.width(var9)) / 2.0F, var12 + 6, BattleHud.fade(var8, var7 * var13), true);
            BattleHud.small(var1, var10, var11 + (214 - BattleHud.smallWidth(var10)) / 2.0F, var12 + 19, BattleHud.fade(-3094857, var7), true);
            var1.fill(var11 + 8, var12 + 34 - 5, var11 + 214 - 8, var12 + 34 - 3, BattleHud.fade(956301311, var7));
            var1.fill(var11 + 8, var12 + 34 - 5, var11 + 8 + Math.round(198.0F * bar), var12 + 34 - 3, BattleHud.fade(var8, var7));
         } finally {
            BattleHud.pop(var1);
         }
      }
   }

   private static boolean near(Minecraft var0, float var1) {
      LocalPlayer var2 = var0.player;
      FLPVSettings var3 = FLPVClientData.settings();
      if (var2 != null
         && var0.level != null
         && var3 != null
         && var2.isPassenger()
         && var0.level.dimension() == Level.OVERWORLD
         && CockpitHud.flies(FLPVVehicleHintsHud.seat())) {
         double var4 = Math.min(var3.minX(), var3.maxX());
         double var6 = Math.max(var3.minX(), var3.maxX());
         double var8 = Math.min(var3.minZ(), var3.maxZ());
         double var10 = Math.max(var3.minZ(), var3.maxZ());
         if (!(var6 - var4 < 500.0) && !(var10 - var8 < 500.0)) {
            double var12 = Mth.lerp(var1, var2.xo, var2.getX());
            double var14 = Mth.lerp(var1, var2.zo, var2.getZ());
            double var16 = (var2.getX() - var2.xo) * 20.0;
            double var18 = (var2.getZ() - var2.zo) * 20.0;
            double var20 = Double.MAX_VALUE;
            double var22 = 200.0;

            for (int var24 = 0; var24 < 4; var24++) {
               double var25 = var24 == 0 ? var12 - var4 : (var24 == 1 ? var6 - var12 : (var24 == 2 ? var14 - var8 : var10 - var14));
               double var27 = var24 == 0 ? -var16 : (var24 == 1 ? var16 : (var24 == 2 ? -var18 : var18));
               double var29 = Math.max(200.0, Math.min(1200.0, var27 * 6.0)) + (up > 0.0F ? 15.0 : 0.0);
               if (!(var25 > var29) && !(var25 >= var20)) {
                  var20 = var25;
                  var22 = var29;
                  side = var24;
               }
            }

            if (var20 == Double.MAX_VALUE) {
               return false;
            } else {
               out = var20 < 0.0;
               shown = Math.max(1, (int)Math.ceil(Math.abs(var20)));
               bar = out ? 1.0F : (float)Math.max(0.0, Math.min(1.0, var20 / var22));
               return true;
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }
}
