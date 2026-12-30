package com.flpv.client.hud;

import com.flpv.FLPV;
import com.flpv.client.kpk.KpkCapture;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.client.event.RenderGuiEvent.Post;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class FLPVWipeBarHud {
   private static final long HOUR_MS = 3600000L;
   private static final long DAY_MS = 86400000L;
   private static final long FINAL_MS = 259200000L;
   private static final int PRE = -12743681;
   private static final int FINAL = -1687492;
   private static final int ENDED = -7634833;
   private static final int RUNNING = -2307672;
   private static final int VANILLA_FIRST = 12;
   private static final int VANILLA_STEP = 19;
   private static volatile boolean active = false;
   private static volatile long startMs = 0L;
   private static volatile long endMs = 0L;
   private static volatile long offsetMs = 0L;
   private static volatile String label = "ВАЙП";
   private static volatile String note = "";
   private static volatile int lastBottomFb = 0;

   static int lastBottomFb() {
      return lastBottomFb;
   }

   private FLPVWipeBarHud() {
   }

   public static void accept(boolean var0, long var1, long var3, long var5, String var7, String var8) {
      active = var0;
      startMs = var1;
      endMs = var3;
      offsetMs = var5 - System.currentTimeMillis();
      label = var7 != null && !var7.isEmpty() ? var7 : "ВАЙП";
      note = var8 == null ? "" : var8;
   }

   public static boolean isActive() {
      return active;
   }

   public static long startMs() {
      return startMs;
   }

   public static long days() {
      return Math.max(1L, Math.round(Math.max(1L, endMs - startMs) / 8.64E7));
   }

   public static long serverNow() {
      return System.currentTimeMillis() + offsetMs;
   }

   public static String noteText() {
      return note;
   }

   public static String labelText() {
      return label;
   }

   static int foreignBossBars(Minecraft var0) {
      try {
         BossHealthOverlay var1 = var0.gui.getBossOverlay();
         Map<?, LerpingBossEvent> var2 = (Map<?, LerpingBossEvent>)ObfuscationReflectionHelper.getPrivateValue(BossHealthOverlay.class, var1, "f_93699_");
         if (var2 == null) {
            return 0;
         } else {
            int var3 = 0;

            for (LerpingBossEvent var5 : var2.values()) {
               Component var6 = var5.getName();
               if (var6 == null || !var6.getString().contains("билетов")) {
                  var3++;
               }
            }

            return var3;
         }
      } catch (Throwable var7) {
         return 0;
      }
   }

   @SubscribeEvent
   public static void onLogout(LoggingOut var0) {
      active = false;
   }

   static String remaining(long var0) {
      if (var0 <= 0L) {
         return "0М";
      } else {
         long var2 = var0 / 86400000L;
         long var4 = var0 % 86400000L / 3600000L;
         long var6 = var0 % 3600000L / 60000L;
         if (var2 > 0L) {
            return var2 + "Д " + String.format(Locale.ROOT, "%02d", var4) + "Ч";
         } else {
            return var4 > 0L ? var4 + "Ч " + String.format(Locale.ROOT, "%02d", var6) + "М" : Math.max(1L, var6) + "М";
         }
      }
   }

   @SubscribeEvent
   public static void onRenderGui(Post var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (active
         && FLPVHudPrefs.wipeBar()
         && var1.player != null
         && var1.level != null
         && !var1.options.hideGui
         && (var1.screen == null || var1.screen instanceof ChatScreen)
         && !FLPVTab.open()
         && (!KpkCapture.state().fighting() || !FLPVHudPrefs.capturePlate())) {
         float var2 = CockpitHud.rest(var0.getPartialTick());
         if (var2 <= 0.01F) {
            lastBottomFb = 0;
         } else {
            PoseStack var3 = var0.getGuiGraphics().pose();
            var3.pushPose();

            try {
               var3.translate(0.0F, (var2 - 1.0F) * 44.0F, 0.0F);
               draw(var0, var1);
            } catch (Throwable var8) {
               FLPV.LOGGER.error("Wipe bar render failed", var8);
               active = false;
               lastBottomFb = 0;
            } finally {
               var3.popPose();
            }
         }
      } else {
         lastBottomFb = 0;
      }
   }

   private static void draw(Post var0, Minecraft var1) {
      GuiGraphics var2 = var0.getGuiGraphics();
      long var3 = System.currentTimeMillis() + offsetMs;
      long var5 = startMs;
      long var7 = endMs;
      long var9 = Math.max(1L, var7 - var5);
      long var11 = Math.max(1L, Math.round(var9 / 8.64E7));
      String var13 = BattleHud.sentence(label);
      String var14;
      String var15;
      float var16;
      int var17;
      if (var3 < var5) {
         var14 = var13 + ", начало";
         var15 = "через " + remaining(var5 - var3).toLowerCase(Locale.ROOT);
         var16 = 0.0F;
         var17 = -12743681;
      } else if (var3 >= var7) {
         var14 = var13 + " завершён";
         var15 = "";
         var16 = 1.0F;
         var17 = -7634833;
      } else {
         long var18 = Math.min(var11, (var3 - var5) / 86400000L + 1L);
         boolean var20 = var7 - var3 <= 259200000L;
         var14 = var13 + ", день " + var18 + " из " + var11 + (var20 ? ", финал" : "");
         var15 = remaining(var7 - var3).toLowerCase(Locale.ROOT);
         var16 = Math.min(1.0F, (float)(var3 - var5) / (float)var9);
         var17 = var20 ? -1687492 : -2307672;
      }

      String var21 = note.replaceFirst("(?iu)^день\\s+\\d+\\s*·\\s*", "");
      lastBottomFb = TopPlate.draw(var2, var1, TopPlate.top(var1, 19), var14, var15, var17 == -2307672 ? -3094857 : var17, var16, var17, var21);
   }
}
