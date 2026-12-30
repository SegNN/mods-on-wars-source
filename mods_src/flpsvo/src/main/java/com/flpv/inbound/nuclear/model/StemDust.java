package com.flpv.inbound.nuclear.model;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.concurrent.CompletableFuture;
import org.jetbrains.annotations.Nullable;
import org.slf4j.LoggerFactory;

public final class StemDust {
   static final double STEP = 1.0;
   static final int RINGS = 24;
   static final double SPAN = 1.5;
   public static final double CLEAR = 20000.0;
   private static final Map<String, StemDust> CACHE = new LinkedHashMap<String, StemDust>(16, 0.75F, true) {
      @Override
      public boolean removeEldestEntry(Entry<String, StemDust> var1) {
         return this.size() > 8;
      }
   };
   private final double yieldKt;
   private final double hob;
   private final boolean surface;
   private final double[] lambda;
   private final double[] top;
   private static final Set<String> PENDING = new HashSet<>();
   private static final Set<String> FAILED = new HashSet<>();

   private StemDust(double var1, double var3, boolean var5, double var6) {
      this.yieldKt = var1;
      this.hob = Math.max(0.0, var3);
      this.surface = var5;
      double var8 = Math.cbrt(var1 / 15.0);
      double var10 = 1000.0 * var8;
      DustModel.Column[] var12 = new DustModel.Column[24];
      double[] var13 = new double[24];
      double[] var14 = new double[24];

      for (int var15 = 0; var15 < 24; var15++) {
         double var16 = var10 * var15 / 24.0;
         double var18 = var10 * (var15 + 1) / 24.0;
         double var20 = 0.5 * (var16 + var18);
         var12[var15] = DustModel.column(var20, this.hob, var1, var5, var6, DustModel.Surface.REFERENCE);
         var13[var15] = Math.PI * (var18 * var18 - var16 * var16);
         var14[var15] = HobBlast.arrivalSeconds(var20, this.hob, var1);
      }

      int var31 = (int)Math.ceil(1.5 * CloudModel.stabilizationSeconds(var1) / 1.0) + 1;
      boolean var32 = this.hob <= FireballModel.maxRadius(var1, var5);
      double[] var17 = new double[var31];
      double[] var33 = new double[var31];
      this.lambda = new double[var31];
      this.top = new double[var31];

      for (int var19 = 0; var19 < var31; var19++) {
         double var35 = var19 * 1.0;
         double var22 = 0.0;

         for (int var24 = 0; var24 < 24; var24++) {
            DustModel.Column var25 = var12[var24];
            double var26 = var35 - var14[var24];
            if (var26 > var25.stemFrom()) {
               var22 += var13[var24] * var25.stem() / 90.0 * var25.depth(var26);
            }
         }

         var17[var19] = var22 * 1.0;
         var33[var19] = MushroomModel.stemRise(var35, this.hob, var1, var5);
      }

      for (int var34 = 0; var34 < var31; var34++) {
         double var36 = var34 * 1.0;
         double var37 = Math.max(this.hob, CloudModel.capBottom(var36, this.hob, var1, var5));
         double var38 = 0.0;
         double var39 = 0.0;

         for (int var28 = 0; var28 <= var34; var28++) {
            if (!(var17[var28] <= 0.0)) {
               double var29 = var33[var34] - var33[var28];
               if (!(var29 >= var37)) {
                  var38 += var17[var28];
                  var39 = Math.max(var39, var29);
               }
            }
         }

         if (var32) {
            this.top[var34] = var37;
            this.lambda[var34] = var38 / Math.max(var37, 1.0);
         } else {
            this.top[var34] = var39;
            this.lambda[var34] = var38 / Math.max(Math.max(var39, var34 > 0 ? var33[var34] - var33[var34 - 1] : 0.0), 1.0);
         }
      }
   }

   public static StemDust of(double var0, double var2, boolean var4, double var5) {
      String var7 = key(var0, var2, var4, var5);
      synchronized (CACHE) {
         StemDust var9 = CACHE.get(var7);
         if (var9 != null) {
            return var9;
         }
      }

      StemDust var14 = new StemDust(var0, var2, var4, var5);
      synchronized (CACHE) {
         CACHE.put(var7, var14);
         return var14;
      }
   }

   @Nullable
   public static StemDust ready(double var0, double var2, boolean var4, double var5) {
      String var7 = key(var0, var2, var4, var5);
      synchronized (CACHE) {
         StemDust var9 = CACHE.get(var7);
         if (var9 != null || FAILED.contains(var7) || !PENDING.add(var7)) {
            return var9;
         }
      }

      CompletableFuture.runAsync(() -> {
         try {
            of(var0, var2, var4, var5);
         } catch (RuntimeException var23) {
            LoggerFactory.getLogger(StemDust.class).error("Stem dust table failed for {}", var7, var23);
            synchronized (CACHE) {
               FAILED.add(var7);
            }
         } finally {
            synchronized (CACHE) {
               PENDING.remove(var7);
            }
         }
      });
      return null;
   }

   private static String key(double var0, double var2, boolean var4, double var5) {
      return var0 + "/" + Math.max(0.0, var2) + "/" + var4 + "/" + var5;
   }

   private double at(double[] var1, double var2) {
      double var4 = Math.max(0.0, var2 / 1.0);
      int var6 = (int)Math.min((double)(var1.length - 2), Math.floor(var4));
      if (var6 < 0) {
         return var1[0];
      } else {
         double var7 = Math.min(1.0, var4 - var6);
         return var1[var6] + (var1[var6 + 1] - var1[var6]) * var7;
      }
   }

   public double lambda(double var1) {
      return this.at(this.lambda, var1);
   }

   public double top(double var1) {
      return this.at(this.top, var1);
   }

   public double tau(double var1, double var3) {
      return 2.0 * this.lambda(var1) / (Math.PI * Math.max(var3, 1.0));
   }

   double yieldKt() {
      return this.yieldKt;
   }

   double hob() {
      return this.hob;
   }

   boolean surface() {
      return this.surface;
   }
}
