package com.flpv.client.hud;

import com.flpv.FLPV;
import com.flpv.client.gui.economy.FLPVFactoryHud;
import com.flpv.client.kpk.KpkCapture;
import com.flpv.util.FLPVHudLayout;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent.Post;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class FLPVCaptureHud {
   private static final int FINALS = -2307672;
   private static final int MUTED = -7634833;
   private static final int NEUTRAL = -7563613;
   private static volatile int lastBottomFb = 0;

   static int lastBottomFb() {
      return lastBottomFb;
   }

   private FLPVCaptureHud() {
   }

   static float clampShare(float var0, int var1, int var2) {
      float var3 = Math.max(0.0F, Math.min(1.0F, var0));
      if (var1 > 0 && var3 < 0.04F) {
         var3 = 0.04F;
      }

      if (var2 > 0 && var3 > 0.96F) {
         var3 = 0.96F;
      }

      return var3;
   }

   @SubscribeEvent
   public static void onRenderGui(Post var0) {
      KpkCapture.State var1 = KpkCapture.state();
      Minecraft var2 = Minecraft.getInstance();
      lastBottomFb = 0;
      if (var1.active() && var2.player != null && var2.level != null && !var2.options.hideGui && !FLPVTab.open() && FLPVHudPrefs.capturePlate()) {
         if (var2.screen == null || var2.screen instanceof ChatScreen) {
            try {
               draw(var0, var2, var1);
            } catch (Throwable var4) {
               FLPV.LOGGER.error("Capture bar render failed", var4);
               KpkCapture.clear();
            }
         }
      }
   }

   private static void draw(Post var0, Minecraft var1, KpkCapture.State var2) {
      GuiGraphics var3 = var0.getGuiGraphics();
      int var4 = BattleHud.unit();
      boolean var5 = var2.fighting();
      boolean var6 = var2.scoreBlue() + var2.scoreRed() == 0;
      String var7 = (var2.finals() ? "Финал " : "Сектор ") + var2.cell();
      String var8 = var5 ? clock(var2.millisLeft()) : "бой в " + KpkCapture.untilClock(var2);
      int var9 = Math.round(var2.blueShare() * 100.0F);
      String var10 = var6 ? "0" : 100 - var9 + "%";
      String var11 = var6 ? "0" : var9 + "%";
      int var12 = BattleHud.width(var7) + 6 + BattleHud.width(var8);
      int var13 = Math.max(BattleHud.width(var10), BattleHud.width(var11)) + 6;
      int var14 = Math.max(198, var12 + var13 * 2 + 16);
      byte var15 = 27;
      int var16 = (BattleHud.width() - var14) / 2;
      int var18 = FLPVWipeBarHud.lastBottomFb();
      int var17;
      if (var18 > 0) {
         var17 = var18 / var4 + 3;
      } else {
         int var19 = FLPVWipeBarHud.foreignBossBars(var1);
         var17 = var19 == 0 ? 6 : (int)Math.ceil((19 * var19 + 2) / BattleHud.toGui());
      }

      int[] var29 = FLPVFactoryHud.bannerRectFb();
      if (!FLPVHudLayout.hideCapture(new int[]{var16 * var4, var17 * var4, (var16 + var14) * var4, (var17 + var15) * var4}, var29)) {
         lastBottomFb = (var17 + var15) * var4;
         BattleHud.push(var3);
         var3.pose().translate(0.0F, 0.0F, 300.0F);

         try {
            BattleHud.plate(var3, var16, var17, var14, var15);
            int var20 = var16 + 8;
            int var21 = var16 + var14 - 8;
            int var22 = var16 + (var14 - var12) / 2;
            BattleHud.text(var3, var10, var20, var17 + 6, var5 ? -1947074 : -7634833, false);
            BattleHud.text(var3, var11, var21 - BattleHud.width(var11), var17 + 6, var5 ? -11233568 : -7634833, false);
            BattleHud.text(var3, var7, var22, var17 + 6, var2.finals() ? -2307672 : (var5 ? -1 : -7634833), false);
            BattleHud.text(var3, var8, var22 + BattleHud.width(var7) + 6, var17 + 6, var5 && var2.millisLeft() < 60000L ? -46532 : -3094857, false);
            float var23 = var5 ? 1.0F : 0.45F;
            int var24 = var21 - var20;
            int var25 = var6 ? var24 / 2 : Math.round(var24 * (1.0F - clampShare(var2.blueShare(), var2.scoreBlue(), var2.scoreRed())));
            var3.fill(var20, var17 + 17, var21, var17 + 21, 956301311);
            var3.fill(var20, var17 + 17, var20 + var25, var17 + 21, BattleHud.fade(var6 ? -7563613 : -1947074, var23));
            var3.fill(var20 + var25, var17 + 17, var21, var17 + 21, BattleHud.fade(var6 ? -7563613 : -11233568, var23));
            var3.fill(var20 + var25, var17 + 16, var20 + var25 + 1, var17 + 22, BattleHud.fade(-1, var23));
         } finally {
            BattleHud.pop(var3);
         }
      }
   }

   static String clock(long var0) {
      long var2 = Math.max(0L, var0) / 1000L;
      return var2 >= 3600L
         ? String.format(Locale.ROOT, "%d:%02d:%02d", var2 / 3600L, var2 / 60L % 60L, var2 % 60L)
         : String.format(Locale.ROOT, "%d:%02d", var2 / 60L, var2 % 60L);
   }
}
