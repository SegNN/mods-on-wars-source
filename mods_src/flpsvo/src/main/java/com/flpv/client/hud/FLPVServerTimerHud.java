package com.flpv.client.hud;

import com.flpv.FLPV;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.client.event.RenderGuiEvent.Post;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class FLPVServerTimerHud {
   private static final long GAUGE_MS = 1800000L;
   private static volatile boolean active;
   private static volatile String kind = "ПЕРЕЗАПУСК";
   private static volatile String at = "";
   private static volatile String reason = "";
   private static volatile long targetMs;

   private FLPVServerTimerHud() {
   }

   public static void accept(boolean var0, String var1, long var2, String var4, String var5) {
      active = var0 && var2 > 0L;
      kind = var1 != null && !var1.isEmpty() ? var1 : "ПЕРЕЗАПУСК";
      at = var4 == null ? "" : var4;
      reason = var5 == null ? "" : var5;
      targetMs = System.currentTimeMillis() + Math.max(0L, var2);
   }

   public static boolean isActive() {
      return active && targetMs > System.currentTimeMillis() - 5000L;
   }

   public static long millisLeft() {
      return Math.max(0L, targetMs - System.currentTimeMillis());
   }

   static String clock(long var0) {
      long var2 = (Math.max(0L, var0) + 999L) / 1000L;
      long var4 = var2 / 3600L;
      long var6 = var2 % 3600L / 60L;
      long var8 = var2 % 60L;
      return var4 > 0L ? String.format(Locale.ROOT, "%d:%02d:%02d", var4, var6, var8) : String.format(Locale.ROOT, "%d:%02d", var6, var8);
   }

   @SubscribeEvent
   public static void onLogout(LoggingOut var0) {
      active = false;
   }

   @SubscribeEvent
   public static void onRenderGui(Post var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (isActive()
         && var1.player != null
         && var1.level != null
         && !var1.options.hideGui
         && (var1.screen == null || var1.screen instanceof ChatScreen)
         && !FLPVTab.open()) {
         try {
            draw(var0, var1);
         } catch (Throwable var3) {
            FLPV.LOGGER.error("Server timer render failed", var3);
            active = false;
         }
      }
   }

   private static void draw(Post var0, Minecraft var1) {
      GuiGraphics var2 = var0.getGuiGraphics();
      long var3 = millisLeft();
      int var5 = var3 <= 300000L ? -46532 : -2307672;
      int var6 = var3 <= 60000L && System.currentTimeMillis() / 250L % 2L == 0L ? -1 : var5;
      String var7 = BattleHud.sentence(kind) + " сервера" + (at.isEmpty() ? "" : ", " + at + " МСК");
      String var8 = var3 <= 0L ? "сейчас" : "через " + clock(var3);
      int var9 = Math.max(FLPVWipeBarHud.lastBottomFb(), FLPVCaptureHud.lastBottomFb());
      TopPlate.draw(var2, var1, var9 > 0 ? TopPlate.under(var9) : TopPlate.top(var1, 19), var7, var8, var6, (float)var3 / 1800000.0F, var5, reason);
   }
}
