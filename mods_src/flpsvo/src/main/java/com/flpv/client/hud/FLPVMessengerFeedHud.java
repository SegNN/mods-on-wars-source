package com.flpv.client.hud;

import com.flpv.FLPV;
import com.flpv.client.ui.FLPVFont;
import com.flpv.client.ui.FLPVUi;
import com.flpv.util.FLPVUtils;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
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
public final class FLPVMessengerFeedHud {
   public static final long SHOW_MS = 5500L;
   public static final long SHORT_MS = 2600L;
   private static final long IN_MS = 220L;
   private static final long OUT_MS = 300L;
   private static final int MAX_WAITING = 6;
   private static final int PANEL = -1274082037;
   private static final int BORDER = 620756991;
   private static final int ACCENT = -1847381;
   private static final int PLATE_W = 236;
   private static final int PLATE_H = 13;
   private static final List<FLPVMessengerFeedHud.Item> WAITING = new ArrayList<>();
   private static FLPVMessengerFeedHud.Item current;
   private static long shownAt;
   public static int pushed;
   static int lastTopFb;
   static int lastBottomFb;

   private FLPVMessengerFeedHud() {
   }

   public static synchronized void push(String var0, String var1, String var2) {
      if (var2 != null && !var2.isBlank()) {
         pushed++;

         while (WAITING.size() >= 6) {
            WAITING.remove(0);
         }

         WAITING.add(new FLPVMessengerFeedHud.Item(var0 == null ? "" : var0, var1 == null ? "" : var1, var2.replace('\n', ' ').trim()));
      }
   }

   private static synchronized FLPVMessengerFeedHud.Item tick(long var0) {
      if (current != null) {
         long var2 = WAITING.isEmpty() ? 5500L : 2600L;
         if (var0 - shownAt > var2 + 300L) {
            current = null;
         }
      }

      if (current == null && !WAITING.isEmpty()) {
         current = WAITING.remove(0);
         shownAt = var0;
      }

      return current;
   }

   @SubscribeEvent
   public static void onRenderGui(Post var0) {
      lastBottomFb = 0;
      lastTopFb = 0;
      Minecraft var1 = Minecraft.getInstance();
      if (var1.player != null && !var1.options.hideGui) {
         if (var1.screen == null || var1.screen instanceof ChatScreen) {
            long var2 = System.currentTimeMillis();
            FLPVMessengerFeedHud.Item var4 = tick(var2);
            if (var4 != null) {
               try {
                  draw(var0.getGuiGraphics(), var1, var4, var2);
               } catch (Throwable var9) {
                  synchronized (FLPVMessengerFeedHud.class) {
                     current = null;
                     WAITING.clear();
                  }

                  FLPV.LOGGER.warn("Messenger feed HUD failed: {}", var9.toString());
               }
            }
         }
      }
   }

   private static void draw(GuiGraphics var0, Minecraft var1, FLPVMessengerFeedHud.Item var2, long var3) {
      long var5 = var3 - shownAt;
      long var7 = WAITING.isEmpty() ? 5500L : 2600L;
      float var9 = Math.min(1.0F, (float)var5 / 220.0F);
      float var10 = var5 > var7 ? Math.max(0.0F, 1.0F - (float)(var5 - var7) / 300.0F) : 1.0F;
      float var11 = var9 * var10;
      if (!(var11 < 0.03F)) {
         int var12 = var1.getWindow().getGuiScaledWidth();
         int var13 = var1.getWindow().getGuiScaledHeight();
         double var14 = var1.getWindow().getGuiScale();
         float var16 = var14 >= 4.0 ? 0.7692308F : 1.0F;
         float var17 = var16 * FLPVUtils.getGuiScaleCompensation();
         int var18 = var17 == 1.0F ? 8 : Math.round(8.0F / var17);
         int var19 = var17 == 1.0F ? var13 - 34 - 10 : Math.round((var13 - 10) / var17 - 34.0F);
         int var20 = Math.max(2, var19 - 13 - 2);
         int var21 = var20 + Math.round((1.0F - var9) * 4.0F);
         lastTopFb = (int)Math.round(var20 * var17 * var14);
         lastBottomFb = (int)Math.round((var20 + 13) * var17 * var14);
         PoseStack var22 = var0.pose();
         RenderSystem.enableBlend();
         RenderSystem.defaultBlendFunc();
         if (var17 != 1.0F) {
            var22.pushPose();
            var22.scale(var17, var17, 1.0F);
         }

         int var23 = Math.min(236, Math.round(var12 / var17) - var18 - 8);
         FLPVUi.drawRoundedRect(var0, var18, var21, var23, 13, withAlpha(-1274082037, var11));
         FLPVUi.drawRoundedOutline(var0, var18, var21, var23, 13, withAlpha(620756991, var11));
         var0.fill(var18 + 1, var21 + 2, var18 + 3, var21 + 13 - 2, withAlpha(-1847381, var11));
         FLPVFont var24 = FLPVFont.getNoAA(7.0F);
         String var25 = var2.where().isEmpty() ? "" : var2.where().toUpperCase(Locale.ROOT);
         int var26;
         synchronized (FLPVMessengerFeedHud.class) {
            var26 = WAITING.size();
         }

         String var33 = var26 > 0 ? "+" + var26 : "";
         float var28 = var18 + 7;
         float var29 = var18 + var23 - 5 - (var33.isEmpty() ? 0.0F : var24.getWidth(var33) + 5.0F);
         float var30 = var21 + (13 - var24.getLineHeight()) / 2.0F;
         if (!var25.isEmpty()) {
            var24.draw(var22, var25, var28, var30, withAlpha(-1847381, var11));
            var28 += var24.getWidth(var25) + 5.0F;
         }

         String var31 = var2.sender().isEmpty() ? "" : var2.sender() + ": ";
         var24.draw(var22, var31, var28, var30, withAlpha(-1, var11));
         var28 += var24.getWidth(var31);
         var24.draw(var22, fit(var24, var2.text(), var29 - var28), var28, var30, withAlpha(-2963271, var11));
         if (!var33.isEmpty()) {
            var24.drawRight(var22, var33, var18 + var23 - 5, var30, withAlpha(-6582404, var11));
         }

         if (var17 != 1.0F) {
            var22.popPose();
         }
      }
   }

   private static String fit(FLPVFont var0, String var1, float var2) {
      if (var0.getWidth(var1) <= var2) {
         return var1;
      } else {
         String var3 = var1;

         while (var3.length() > 1 && var0.getWidth(var3 + "..") > var2) {
            var3 = var3.substring(0, var3.length() - 1);
         }

         return var3 + "..";
      }
   }

   private static int withAlpha(int var0, float var1) {
      int var2 = Math.round((var0 >>> 24 & 0xFF) * Math.max(0.0F, Math.min(1.0F, var1)));
      return var2 << 24 | var0 & 16777215;
   }

   private record Item(String where, String sender, String text) {
   }
}
