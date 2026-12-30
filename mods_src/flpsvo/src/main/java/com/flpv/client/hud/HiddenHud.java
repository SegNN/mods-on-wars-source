package com.flpv.client.hud;

import java.util.Locale;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

public final class HiddenHud {
   private static final String[] EYE = new String[]{
      "#.........#", ".#..###..#.", "..##...##..", ".##.###.##.", "#...###...#", ".##.###.##.", "..##...##..", ".#..###..#.", "#.........#"
   };
   private static final int VIOLET = -3562753;
   private static final int ICE = -6301454;
   private static final int H = 26;
   private static volatile boolean vanished;
   private static float up;
   private static long last;
   private static int accent = -3562753;
   private static int seconds = -1;
   private static int width;
   private static String title = "";
   private static String note = "";

   private HiddenHud() {
   }

   static void vanished(boolean var0) {
      vanished = var0;
   }

   static float bottom(Minecraft var0) {
      return up <= 0.02F ? 0.0F : CockpitHud.ease(up) * 34.0F * BattleHud.toGui() * (float)var0.getWindow().getGuiScale();
   }

   static void render(Minecraft var0, GuiGraphics var1) {
      if (var0.player != null) {
         long var2 = Util.getMillis();
         float var4 = Math.min(0.1F, (float)(var2 - last) / 1000.0F);
         last = var2;
         MobEffectInstance var5 = var0.player.getEffect(MobEffects.INVISIBILITY);
         boolean var6 = vanished || var5 != null;
         up = var6 ? Math.min(1.0F, up + var4 * 5.0F) : Math.max(0.0F, up - var4 * 4.0F);
         if (!(up <= 0.02F) && !var0.options.hideGui && !var0.options.renderDebug) {
            if (var6) {
               words(var5);
            }

            float var7 = CockpitHud.ease(up);
            BattleHud.push(var1);

            try {
               int var8 = 8 - Math.round((1.0F - var7) * 14.0F);
               byte var9 = 8;
               CockpitHud.plate(var1, var8, var9, width, 26, var7, accent);
               int var10 = BattleHud.fade(accent, var7 * (0.8F + 0.2F * (float)Math.sin(var2 % 2400L / 2400.0 * Math.PI * 2.0)));

               for (int var11 = 0; var11 < EYE.length; var11++) {
                  for (int var12 = 0; var12 < 11; var12++) {
                     if (EYE[var11].charAt(var12) == '#') {
                        var1.fill(var8 + 8 + var12, var9 + 9 + var11, var8 + 9 + var12, var9 + 10 + var11, var10);
                     }
                  }
               }

               BattleHud.text(var1, title, var8 + 26, var9 + 5, BattleHud.fade(-1, var7), true);
               BattleHud.small(var1, note, var8 + 26, var9 + 16, BattleHud.fade(-3094857, var7), true);
            } finally {
               BattleHud.pop(var1);
            }
         }
      }
   }

   private static void words(MobEffectInstance var0) {
      int var1 = var0 == null ? -1 : (var0.isInfiniteDuration() ? 0 : Math.max(1, var0.getDuration() / 20));
      if (var1 != seconds || title.isEmpty() || vanished != (accent == -3562753)) {
         seconds = var1;
         accent = vanished ? -3562753 : -6301454;
         String var2 = var1 <= 0 ? "" : String.format(Locale.ROOT, "%d:%02d", var1 / 60, var1 % 60);
         title = vanished ? "Ваниш" : "Невидимость";
         note = vanished
            ? (var1 < 0 ? "Игроки вас не видят" : "И зелье невидимости" + (var2.isEmpty() ? "" : " " + var2))
            : (var2.isEmpty() ? "Вас не видно" : "Осталось " + var2);
         width = 26 + Math.max(BattleHud.width(title), BattleHud.smallWidth(note)) + 9;
      }
   }
}
