package com.flpv.inbound.client.fx;

import com.flpv.client.FLPVStunDraw;
import com.flpv.inbound.Inbound;
import com.flpv.inbound.InboundConfig;
import com.flpv.inbound.compat.mc120.DeltaTracker;
import com.flpv.inbound.nuclear.model.BodySway;
import com.flpv.inbound.nuclear.model.ConcussionDose;
import com.flpv.inbound.nuclear.model.ShockAtBody;
import com.google.gson.JsonSyntaxException;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

public final class Concussion {
   private static final Logger LOG = LogUtils.getLogger();
   private static final ResourceLocation CHAIN = Inbound.id("shaders/post/concussion.json");
   static final double BLUR_PX = 5.0;
   static final double GREY = 0.7;
   static final double EDGE = 0.55;
   static final double FLOOR = 0.002;
   private static final int HITS_MAX = 16;
   private static final List<Concussion.Hit> HITS = new ArrayList<>();
   private static long ticks;
   private static String last = "-";
   private static final boolean POST_CHAIN = false;
   @Nullable
   private static PostChain chain;
   private static boolean broken;
   private static int width;
   private static int height;
   public static final ResourceManagerReloadListener RELOAD = var0 -> {
      if (chain != null) {
         chain.close();
      }

      chain = null;
      broken = false;
   };

   private Concussion() {
   }

   public static double hit(double var0, double var2) {
      double var4 = Mth.clamp(var0, 0.0, 1.0);
      if (!(var4 > 0.0)) {
         return 0.0;
      } else {
         double var6 = ConcussionDose.durationSeconds(var4);
         if (!(var6 > 0.0)) {
            return 0.0;
         } else {
            if (HITS.size() >= 16) {
               HITS.remove(0);
            }

            HITS.add(new Concussion.Hit(ticks - Mth.clamp(var2, 0.0, 1.0), var4, var6));
            last = String.format(Locale.ROOT, "dose %.3f for %.2f s", var4, var6);
            return var6;
         }
      }
   }

   static double front(ShockAtBody var0, double var1, @Nullable BodySway.Motion var3, double var4) {
      double var6 = ConcussionDose.dose(var0, var1, var3 == null ? 0.0 : headPeak(var3));
      hit(var6, var4);
      return var6;
   }

   static double headPeak(BodySway.Motion var0) {
      double var1 = 0.0;
      double[] var3 = var0.body();
      double[] var4 = var0.neck();

      for (int var5 = 0; var5 < var3.length; var5++) {
         var1 = Math.max(var1, Math.abs(var3[var5] + (var4 != null && var5 < var4.length ? var4[var5] : 0.0)));
      }

      return var1;
   }

   static double level(double var0) {
      double var2 = 1.0;

      for (Concussion.Hit var5 : HITS) {
         var2 *= 1.0 - Mth.clamp(ConcussionDose.strength(var5.dose, (var0 - var5.from) / 20.0), 0.0, 1.0);
      }

      return 1.0 - var2;
   }

   static double[] look(double var0, int var2) {
      double var3 = Mth.clamp(var0, 0.0, 1.0);
      return new double[]{5.0 * var3 * var3 * var3 * var2 / 1080.0, 0.7 * var3, 0.55 * var3};
   }

   static double strength(double var0, double var2) {
      return Mth.clamp(var0, 0.0, 1.0) * Mth.clamp(var2, 0.0, 1.0);
   }

   public static String describe() {
      return String.format(Locale.ROOT, "%s level %.3f", last, level(ticks));
   }

   public static void tick() {
      ticks++;
      HITS.removeIf(var0 -> (ticks - var0.from) / 20.0 >= var0.seconds);
   }

   public static void reset() {
      HITS.clear();
      ticks = 0L;
      last = "-";
   }

   public static void render(GuiGraphics var0, DeltaTracker var1) {
      if (!HITS.isEmpty()) {
         Minecraft var2 = Minecraft.getInstance();
         double var3 = strength((Double)InboundConfig.CLIENT.screenEffects.get(), (Double)var2.options.screenEffectScale().get());
         double var5 = var3 * level((float)ticks + var1.getGameTimeDeltaPartialTick(false));
         if (!(var5 < 0.002)) {
            double[] var7 = look(var5, var2.getMainRenderTarget().height);
            FLPVStunDraw.render(var0, (float)(var7[1] * 0.6), (float)(var7[2] * 1.4));
            return;
         }
      }
   }

   @Nullable
   private static PostChain chain(Minecraft var0, RenderTarget var1) {
      if (chain == null && !broken) {
         try {
            chain = new PostChain(var0.getTextureManager(), var0.getResourceManager(), var1, CHAIN);
            height = -1;
            width = -1;
         } catch (IOException | JsonSyntaxException var3) {
            broken = true;
            LOG.warn("Concussion on screen is off: {} did not load", CHAIN, var3);
         }
      }

      if (chain != null && (var1.width != width || var1.height != height)) {
         width = var1.width;
         height = var1.height;
         chain.resize(width, height);
      }

      return chain;
   }

   private record Hit(double from, double dose, double seconds) {
   }
}
