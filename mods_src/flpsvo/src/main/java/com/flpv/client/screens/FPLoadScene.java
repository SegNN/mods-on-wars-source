package com.flpv.client.screens;

final class FPLoadScene {
   private static final float GROUND = 880.0F;
   private static final float VILLAGE = 716.0F;
   private static final float SKY = 524.0F;
   private static final float TILT = 0.3256F;
   private static final float UPRIGHT = 0.9455F;
   static final float SPEED = 300.0F;
   private static final float FAR = 0.38F;
   private static final float NEARER = 1.9F;
   private final FPLoadPen p;
   private FPLoadArt a;
   private float s;
   private int w;
   private int h;
   private double t;
   private double road;

   FPLoadScene(FPLoadPen var1) {
      this.p = var1;
   }

   private float y(float var1) {
      return this.h - (1080.0F - var1) * this.s;
   }

   static float nose(FPLoadArt.Car var0) {
      return (var0.lampZ + 0.25F) * 64.0F;
   }

   void paint(FPLoadArt var1, int var2, int var3, double var4, double var6, float var8, float var9) {
      this.a = var1;
      this.w = var2;
      this.h = var3;
      this.t = var4;
      this.road = var6;
      this.s = scale(var2, var3);
      FPLoadArt.Car var10 = var1.car;
      float var11 = var9 - nose(var10) * this.s;
      float var12 = Math.min(1.0F, var8);
      this.sky();
      this.village();
      this.ground();
      this.drift(false);
      float var13 = var11 + var10.hubs[0] * 64.0F * this.s;
      this.tracks(var13);
      this.p.sheet(this.a.shade, 2, var11 - 793.6F * this.s, this.y(696.0F), var11 + 422.40002F * this.s, this.y(984.0F), 0.0F, 0.0F, 1.0F, 1.0F, -1);
      this.light(var10, var11);
      this.exhaust(var10, var11, var12);
      this.vehicle(var10, var11, var12);
      this.spray(var10, var11, var12);
      this.fore();
      this.drift(true);
      this.front();
      this.lamp(var10, var11);
      this.snow(var12);
   }

   static float scale(int var0, int var1) {
      return Math.min(var1 / 1080.0F, var0 / 1060.0F);
   }

   private void sky() {
      FPLoadArt.Sheet var1 = this.a.sky;
      float var2 = this.y(524.0F);
      float var3 = Math.max(this.s, var2 / var1.h);
      float var4 = (float)frac(this.road * 0.014 / var1.w);
      this.p.sheet(var1, 0, 0.0F, var2 - var1.h * var3, this.w, var2, var4, 0.0F, var4 + this.w / (var1.w * var3), 1.0F, -1);
      FPLoadArt.Mood var5 = this.a.mood;
      if (var5.shine > 0.0F) {
         this.glow(var5.shineAt * this.w, this.y(478.0F), 980.0F * this.s, 420.0F * this.s, var5.glow, var5.shine);
      }

      if (var5 == FPLoadArt.Mood.NIGHT || var5 == FPLoadArt.Mood.STORM) {
         this.flashes(var5 == FPLoadArt.Mood.NIGHT ? 0.55F : 0.22F);
      }
   }

   private void flashes(float var1) {
      for (int var2 = 0; var2 < 2; var2++) {
         double var3 = this.t / 3.7 + var2 * 0.5;
         int var5 = (int)Math.floor(var3);
         if (!(rnd(var5, 11 + var2) > 0.62F)) {
            float var6 = (float)(var3 - var5) * 3.7F - rnd(var5, 12 + var2) * 1.6F;
            if (!(var6 < 0.0F) && !(var6 > 0.75F)) {
               float var7 = var6 < 0.05F ? var6 / 0.05F : (float)Math.exp(-(var6 - 0.05F) * 6.0F) * (0.75F + 0.25F * (float)Math.sin(var6 * 41.0F));
               this.glow(
                  this.w * (0.38F + 0.6F * rnd(var5, 13 + var2)),
                  this.y(484.0F),
                  (460.0F + 260.0F * rnd(var5, 14)) * this.s,
                  230.0F * this.s,
                  16757866,
                  var1 * var7
               );
            }
         }
      }
   }

   private void village() {
      FPLoadArt.Sheet var1 = this.a.far;
      double var2 = this.road * 0.38F;
      float var4 = this.y(286.0F);
      float var5 = (float)frac(var2 / var1.w);
      this.p.sheet(var1, 0, 0.0F, var4, this.w, var4 + var1.h * this.s, var5, 0.0F, var5 + this.w / (var1.w * this.s), 1.0F, -1);
      float var6 = var1.w * this.s;

      for (float var7 = (float)(-frac(var2 / var1.w) * var6); var7 < this.w; var7 += var6) {
         this.smoke(var7 + 962.0F * this.s, var4 + 276.8F * this.s, 1.0F, dark(this.a.mood), 0);

         for (int var8 = 0; var8 < FPLoadArt.STOVES.length; var8++) {
            this.smoke(var7 + FPLoadArt.STOVES[var8][0] * this.s, var4 + FPLoadArt.STOVES[var8][1] * this.s, 0.56F, light(this.a.mood), 40 + 40 * var8);
         }

         for (int var12 = 0; var12 < FPLoadArt.WINDOWS.length; var12++) {
            float[] var9 = FPLoadArt.WINDOWS[var12];
            float var10 = var7 + var9[0] * this.s;
            if (!(var10 < -90.0F * this.s) && !(var10 > this.w + 90.0F * this.s)) {
               this.glow(
                  var10,
                  var4 + var9[1] * this.s,
                  62.0F * this.s,
                  58.0F * this.s,
                  16752704,
                  this.a.mood.lamps * var9[4] * (0.3F + 0.03F * (float)Math.sin(this.t * (2.1 + var12 * 0.37) + var12))
               );
            }
         }
      }

      int var11 = this.a.mist;
      this.p.begin(null, 0, 1);
      this.p.quad(0.0F, this.y(590.0F), this.w, this.y(720.0F), 0.0F, 0.0F, 0.0F, 0.0F, var11, var11, var11 | 1711276032, var11 | 1711276032);
      this.p.end();
   }

   private static int dark(FPLoadArt.Mood var0) {
      return var0 == FPLoadArt.Mood.NIGHT ? 1710112 : (var0 == FPLoadArt.Mood.STORM ? 5858155 : (var0 == FPLoadArt.Mood.DAWN ? 6971238 : 4075576));
   }

   private static int light(FPLoadArt.Mood var0) {
      return var0 == FPLoadArt.Mood.NIGHT ? 3949398 : (var0 == FPLoadArt.Mood.STORM ? 12240590 : (var0 == FPLoadArt.Mood.DAWN ? 15325906 : 14267560));
   }

   private void smoke(float var1, float var2, float var3, int var4, int var5) {
      if (!(var1 < -260.0F * this.s) && !(var1 > this.w + 60.0F * this.s)) {
         this.p.begin(this.a.air, 0, 2);
         byte var6 = 9;

         for (int var7 = 0; var7 < var6; var7++) {
            double var8 = this.t / 7.0 + (double)var7 / var6;
            int var10 = (int)Math.floor(var8);
            float var11 = (float)(var8 - var10);
            float var12 = (9.0F + 46.0F * var11) * var3 * this.s;
            float var13 = var5 + var10 * var6 + var7;
            float var14 = var1 - (96.0F * var11 * var11 + 26.0F * var11) * var3 * this.s + (rnd((int)var13, 3) - 0.5F) * 14.0F * var11 * var3 * this.s;
            float var15 = var2 - 168.0F * var11 * var3 * this.s;
            this.puff(
               var14,
               var15,
               var12,
               (rnd((int)var13, 4) - 0.5F) * 5.0F + var11,
               var4,
               (var3 < 1.0F ? 0.66F : 0.46F) * Math.min(1.0F, var11 * 9.0F) * (1.0F - var11) * (1.3F - 0.3F * var11),
               (var7 & 1) == 0
            );
         }

         this.p.end();
      }
   }

   private void puff(float var1, float var2, float var3, float var4, int var5, float var6, boolean var7) {
      if (!(var6 < 0.01F)) {
         float var8 = var7 ? 0.0F : 0.5F;
         this.p.turned(var1, var2, var3, var3, var4, 1.0F, var8, 0.0F, var8 + 0.5F, 0.5F, var5 & 16777215 | Math.round(255.0F * Math.min(1.0F, var6)) << 24);
      }
   }

   private float shift(FPLoadArt.Sheet var1) {
      double var2 = frac(this.road / var1.w) * var1.w * this.s;
      return (float)((this.s >= 0.99F ? Math.floor(var2) : var2) / (var1.w * this.s));
   }

   private void ground() {
      FPLoadArt.Sheet var1 = this.a.near;
      float var2 = this.y(524.0F);
      float var3 = this.shift(var1);
      float var4 = var3 + this.w / (var1.w * this.s);
      this.p
         .sheet(
            var1,
            0,
            0.0F,
            var2 + (var1.h - 2.0F) * this.s,
            this.w,
            Math.max((float)this.h, var2 + 640.0F * this.s),
            var3,
            500.0F / var1.h,
            var4,
            510.0F / var1.h,
            -1
         );
      this.p.sheet(var1, 0, 0.0F, var2, this.w, var2 + var1.h * this.s, var3, 0.0F, var4, 1.0F, -1);
   }

   private void tracks(float var1) {
      if (!(var1 <= 0.0F)) {
         FPLoadArt.Sheet var2 = this.a.rut;
         float var3 = this.y(828.0F);
         float var4 = this.shift(var2);
         float var5 = Math.min(var1, (float)this.w);
         this.p.sheet(var2, 0, 0.0F, var3, var5, var3 + var2.h * this.s, var4, 0.0F, var4 + var5 / (var2.w * this.s), 1.0F, -1);
      }
   }

   private void fore() {
      FPLoadArt.Sheet var1 = this.a.fore;
      float var2 = this.y(864.0F);
      float var3 = this.shift(var1);
      this.p.sheet(var1, 0, 0.0F, var2, this.w, var2 + var1.h * this.s, var3, 0.0F, var3 + this.w / (var1.w * this.s), 1.0F, -1);
   }

   private void front() {
      FPLoadArt.Sheet var1 = this.a.front;
      float var2 = 3.4F * this.s;
      float var3 = this.y(1066.0F);
      float var4 = var3 - 75.0F * var2;
      float var5 = (float)frac(this.road * 1.9F * this.s / (var1.w * var2));
      this.p.sheet(var1, 0, 0.0F, var4, this.w, var4 + var1.h * var2, var5, 0.0F, var5 + this.w / (var1.w * var2), 1.0F, -1);
   }

   private float at(float var1, float var2) {
      return this.y(880.0F) + (var2 * 0.3256F - var1 * 0.9455F) * 64.0F * this.s;
   }

   private float bump(double var1) {
      return (float)(Math.sin(var1 * 0.021) * 0.5 + Math.sin(var1 * 0.047 + 1.3) * 0.32 + Math.sin(var1 * 0.113 + 0.4) * 0.18);
   }

   private void vehicle(FPLoadArt.Car var1, float var2, float var3) {
      float var4 = 64.0F * this.s;
      float var5 = var1.radius * 1.03F * var4;
      double var6 = (this.road + var2 / this.s) / (var1.radius * 64.0F);

      for (int var8 = 0; var8 < 2; var8++) {
         this.p.begin(this.a.wheel, 0, 1);

         for (int var9 = 0; var9 < var1.hubs.length; var9++) {
            float var10 = var2 + var1.hubs[var9] * var4;
            float var11 = 1.1F * this.s * var3 * this.bump(this.road * 1.6 + var1.hubs[var9] * 90.0F);
            float var12 = this.at(var1.hub, var1.out) + var11;
            if (var8 == 0) {
               this.p.turned(var10, var12 - 2.0F * this.s, var5 * 1.05F, var5 * 1.05F, 0.0F, 0.9455F, 0.0F, 0.0F, 1.0F, 1.0F, -15329766);
            } else {
               this.p.turned(var10, var12, var5, var5, (float)((var6 + var9 * 1.7) % (Math.PI * 2)), 0.9455F, 0.0F, 0.0F, 1.0F, 1.0F, -1);
            }
         }

         this.p.end();
      }

      float var15 = 2.2F * this.s * var3 * this.bump(this.road);
      float var16 = 2.2F * this.s * var3 * this.bump(this.road + 210.0);
      float var17 = 0.5F * this.s * (float)Math.sin(this.t * 57.0) * (1.0F - var3);
      float var18 = var2 + (var1.x - 422.4F) * this.s;
      float var19 = this.y(580.0F + var1.y) + var17;
      float var13 = var1.w * this.s / 2.0F;
      float var14 = var1.h * this.s / 2.0F;
      this.p.begin(this.a.body, 0, 1);
      this.p.turned(var18 + var13, var19 + var14 + (var15 + var16) / 2.0F, var13, var14, (var16 - var15) / (var13 * 2.0F), 1.0F, 0.0F, 0.0F, 1.0F, 1.0F, -1);
      this.p.end();
   }

   private void light(FPLoadArt.Car var1, float var2) {
      float var3 = this.a.mood.lamps;
      FPLoadArt.Sheet var4 = this.a.near;
      float var5 = 64.0F * this.s;
      float var6 = var2 + (var1.lampZ + 0.1F) * var5;
      float var7 = var6 + 8.4F * var5;
      float var8 = this.y(811.2333F);
      float var9 = this.y(950.8506F);
      float var10 = this.y(524.0F);
      float var11 = this.shift(var4);
      byte var12 = 14;
      byte var13 = 6;
      this.p.begin(var4, 1, 1);

      for (int var14 = 0; var14 < var13; var14++) {
         for (int var15 = 0; var15 < var12; var15++) {
            float var16 = var6 + (var7 - var6) * var15 / var12;
            float var17 = var6 + (var7 - var6) * (var15 + 1) / var12;
            float var18 = var8 + (var9 - var8) * var14 / var13;
            float var19 = var8 + (var9 - var8) * (var14 + 1) / var13;
            this.p
               .quad(
                  var16,
                  var18,
                  var17,
                  var19,
                  var11 + var16 / (var4.w * this.s),
                  (var18 - var10) / (var4.h * this.s),
                  var11 + var17 / (var4.w * this.s),
                  (var19 - var10) / (var4.h * this.s),
                  pool(var15, var14, var12, var13, var3),
                  pool(var15 + 1, var14, var12, var13, var3),
                  pool(var15 + 1, var14 + 1, var12, var13, var3),
                  pool(var15, var14 + 1, var12, var13, var3)
               );
         }
      }

      this.p.end();
   }

   private static int pool(int var0, int var1, int var2, int var3, float var4) {
      float var5 = (float)var0 / var2;
      float var6 = ((float)var1 / var3 - 0.46F) * 2.0F;
      float var7 = 0.22F + 0.78F * var5;
      float var8 = Math.max(0.0F, 1.0F - var6 * var6 / (var7 * var7));
      float var9 = var4 * 1.9F * var8 * var8 * Math.min(1.0F, var5 * 4.0F) * (1.0F - var5) * (1.0F - var5 * 0.35F);
      return 0xFF000000 | b(255.0F * var9) << 16 | b(176.0F * var9) << 8 | b(88.0F * var9);
   }

   private static int b(float var0) {
      return Math.max(0, Math.min(255, Math.round(var0)));
   }

   private void lamp(FPLoadArt.Car var1, float var2) {
      float var3 = this.a.mood.lamps;
      float var4 = 64.0F * this.s;
      float var5 = var2 + var1.lampZ * var4;
      float var6 = this.at(var1.lampY, 0.72F);
      this.p.begin(this.a.air, 1, 1);
      int var7 = tint(16771524, 0.95F * var3);
      int var8 = tint(16761466, 0.42F * var3);
      int var9 = tint(16764818, 0.2F * var3);
      int var10 = -16777216;
      this.lightQuad(var5, var6, 34.0F * this.s, 34.0F * this.s, var7);
      this.lightQuad(var5, var6, 120.0F * this.s, 104.0F * this.s, var8);
      this.lightQuad(var5 + 1.9F * var4, var6 + 0.22F * var4, 3.1F * var4, 0.92F * var4, var9);
      this.lightQuad(var5 + 2.7F * var4, this.y(880.0F) - 0.1F * var4, 3.5F * var4, 0.8F * var4, tint(16751176, 0.4F * var3));
      this.p.end();
      this.p.begin(null, 1, 1);
      int var11 = tint(16767394, 0.17F * var3);

      for (int var12 = 0; var12 < 6; var12++) {
         float var13 = var12 / 6.0F;
         float var14 = (var12 + 1) / 6.0F;
         float var15 = 6.4F * var4;
         this.cone(
            var5 + var15 * var13,
            var6,
            var5 + var15 * var14,
            (0.07F + 0.62F * var13) * var4,
            (0.07F + 0.62F * var14) * var4,
            scaled(var11, (1.0F - var13) * (1.0F - var13)),
            scaled(var11, (1.0F - var14) * (1.0F - var14)),
            var10
         );
      }

      this.p.end();
   }

   private void cone(float var1, float var2, float var3, float var4, float var5, int var6, int var7, int var8) {
      byte var9 = 8;

      for (int var10 = 0; var10 < var9; var10++) {
         float var11 = (float)var10 / var9;
         float var12 = (float)(var10 + 1) / var9;
         float var13 = var1 + (var3 - var1) * var11;
         float var14 = var1 + (var3 - var1) * var12;
         float var15 = var4 + (var5 - var4) * (var11 + var12) / 2.0F;
         float var16 = (var13 - var1) * 0.03F;
         int var17 = mixed(var6, var7, var11);
         int var18 = mixed(var6, var7, var12);
         this.p.quad(var13, var2 - var15 + var16, var14, var2 + var16, 0.0F, 0.0F, 0.0F, 0.0F, var8, var8, var18, var17);
         this.p.quad(var13, var2 + var16, var14, var2 + var15 + var16, 0.0F, 0.0F, 0.0F, 0.0F, var17, var18, var8, var8);
      }
   }

   private void exhaust(FPLoadArt.Car var1, float var2, float var3) {
      float var4 = 64.0F * this.s;
      float var5 = var2 + var1.pipeZ * var4;
      float var6 = this.at(var1.pipeY, 0.3F);
      int var7 = light(this.a.mood);
      this.p.begin(this.a.air, 0, 2);
      byte var8 = 7;

      for (int var9 = 0; var9 < var8; var9++) {
         double var10 = this.t / 1.5 + (double)var9 / var8;
         int var12 = (int)Math.floor(var10);
         int var13 = var12 * var8 + var9;
         float var14 = (float)(var10 - var12);
         this.puff(
            var5 - (20.0F + 210.0F * var3) * var14 * this.s,
            var6 - (34.0F * var14 + 10.0F * rnd(var13, 5) * var14 + (1.0F - var3) * 60.0F * var14) * this.s,
            (7.0F + 34.0F * var14) * this.s,
            rnd(var13, 6) * 6.0F,
            var7,
            0.34F * (1.0F - var14) * Math.min(1.0F, var14 * 8.0F),
            (var13 & 1) == 0
         );
      }

      this.p.end();
   }

   private void spray(FPLoadArt.Car var1, float var2, float var3) {
      if (!(var3 < 0.05F)) {
         float var4 = 64.0F * this.s;
         int var5 = this.a.powder;
         this.p.begin(this.a.air, 0, 2);
         byte var6 = 14;

         for (int var7 = 0; var7 < var1.hubs.length; var7++) {
            boolean var8 = var7 == var1.hubs.length - 1;

            for (int var9 = 0; var9 < (var8 ? var6 : var6 / 2); var9++) {
               double var10 = this.t / (var8 ? 1.25 : 0.8) + (var9 + var7 * 0.31) / (var8 ? var6 : var6 / 2);
               int var12 = (int)Math.floor(var10);
               int var13 = var12 * var6 + var9 + var7 * 977;
               float var14 = (float)(var10 - var12);
               float var15 = rnd(var13, 8);
               float var16 = var2
                  + var1.hubs[var7] * var4
                  - (0.34F * var4 + 300.0F * (var8 ? 1.05F : 0.55F) * var14 * (0.7F + 0.6F * rnd(var13, 7)) * this.s * var3);
               float var17 = this.at(0.05F, var1.out + 0.25F)
                  - (var8 ? 62.0F : 26.0F) * (float)Math.sin(Math.min(1.571F, var14 * 2.1F)) * (0.25F + var15) * this.s;
               this.puff(
                  var16,
                  var17,
                  ((var8 ? 9.0F : 6.0F) + (var8 ? 44.0F : 22.0F) * var14 * (0.6F + 0.8F * rnd(var13, 9))) * this.s,
                  rnd(var13, 10) * 6.0F,
                  var5,
                  (var8 ? 0.5F : 0.42F) * var3 * (1.0F - var14) * Math.min(1.0F, var14 * 9.0F),
                  (var13 & 1) == 0
               );
            }
         }

         this.p.end();
      }
   }

   private void drift(boolean var1) {
      int var2 = this.a.powder & 16777215;
      float var3 = Math.min(1.0F, 0.3F + 0.2F * this.a.mood.snow);
      if (var1) {
         this.strand(this.a.drift, 892.0F, 118.0F, 1.62, 210.0, var2 | Math.round(255.0F * var3 * 0.75F) << 24);
      } else {
         this.strand(this.a.drift, 752.0F, 118.0F, 1.05, 105.0, var2 | Math.round(255.0F * var3 * 0.8F) << 24);
         this.strand(this.a.drift, 834.0F, 100.0F, 1.3, 150.0, var2 | Math.round(255.0F * var3) << 24);
      }
   }

   private void strand(FPLoadArt.Sheet var1, float var2, float var3, double var4, double var6, int var8) {
      float var9 = var3 / var1.h * 1.5F * this.s;
      float var10 = (float)frac((this.road * var4 + this.t * var6) * this.s / (var1.w * var9));
      this.p.sheet(var1, 0, 0.0F, this.y(var2), this.w, this.y(var2 + var3), var10, 0.0F, var10 + this.w / (var1.w * var9), 1.0F, var8);
   }

   private void snow(float var1) {
      float var2 = this.a.mood.snow;
      float var3 = (float)Math.sqrt(this.w / (this.s * 1920.0F));
      this.flakes(Math.round(90.0F * var2 * var3), 1, 3.2F, 4.4F, 46.0F, 0.1, 18.0, 0.62F, false);
      this.flakes(Math.round(54.0F * var2 * var3), 2, 5.5F, 8.0F, 84.0F, 0.32, 34.0, 0.72F, false);
      this.flakes(Math.round(9.0F * Math.min(1.6F, var2) * var3), 3, 15.0F, 34.0F, 150.0F, 0.95, 70.0, 0.15F, true);
   }

   private void flakes(int var1, int var2, float var3, float var4, float var5, double var6, double var8, float var10, boolean var11) {
      float var12 = this.w + 2.0F * var4 * this.s;
      float var13 = this.h + 2.0F * var4 * this.s;
      double var14 = (this.road * var6 + this.t * var8) * this.s;
      this.p.begin(this.a.air, 0, var11 ? 4 : 1);

      for (int var16 = 0; var16 < var1; var16++) {
         float var17 = rnd(var16, 20 + var2);
         float var18 = rnd(var16, 30 + var2);
         float var19 = rnd(var16, 40 + var2);
         float var20 = (var3 + (var4 - var3) * var19 * var19) * 0.5F * this.s * (var11 ? 1.0F : 1.7F);
         float var21 = 0.75F + 0.5F * var19;
         float var22 = (float)(frac(var17 - var14 * var21 / var12) * var12)
            - var4 * this.s
            + (float)Math.sin(this.t * (0.6 + var17) + var18 * 6.0) * 7.0F * this.s;
         float var23 = (float)(frac(var18 + this.t * var5 * this.s * var21 / var13) * var13) - var4 * this.s;
         int var24 = this.a.mood.flake | Math.round(255.0F * var10 * (0.55F + 0.45F * var18)) << 24;
         float var25 = var11 ? 0.125F : 0.0F;
         float var26 = 0.5F;
         float var27 = var11 ? 0.25F : 0.125F;
         this.p.quad(var22 - var20, var23 - var20, var22 + var20, var23 + var20, var25, var26, var25 + var27, var26 + var27, var24, var24, var24, var24);
      }

      this.p.end();
   }

   private void glow(float var1, float var2, float var3, float var4, int var5, float var6) {
      if (!(var6 <= 0.004F)) {
         this.p.begin(this.a.air, 1, 1);
         this.lightQuad(var1, var2, var3, var4, tint(var5, var6));
         this.p.end();
      }
   }

   private void lightQuad(float var1, float var2, float var3, float var4, int var5) {
      this.p.quad(var1 - var3, var2 - var4, var1 + var3, var2 + var4, 0.37890625F, 0.50390625F, 0.74609375F, 0.87109375F, var5, var5, var5, var5);
   }

   private static int tint(int var0, float var1) {
      return 0xFF000000 | b((var0 >> 16 & 0xFF) * var1) << 16 | b((var0 >> 8 & 0xFF) * var1) << 8 | b((var0 & 0xFF) * var1);
   }

   private static int scaled(int var0, float var1) {
      return tint(var0, var1);
   }

   private static int mixed(int var0, int var1, float var2) {
      return 0xFF000000
         | b((var0 >> 16 & 0xFF) + ((var1 >> 16 & 0xFF) - (var0 >> 16 & 0xFF)) * var2) << 16
         | b((var0 >> 8 & 0xFF) + ((var1 >> 8 & 0xFF) - (var0 >> 8 & 0xFF)) * var2) << 8
         | b((var0 & 0xFF) + ((var1 & 0xFF) - (var0 & 0xFF)) * var2);
   }

   static double frac(double var0) {
      return var0 - Math.floor(var0);
   }

   static float rnd(int var0, int var1) {
      int var2 = var0 * 668265261 ^ var1 * 374761393;
      var2 = (var2 ^ var2 >>> 15) * -2048144789;
      var2 = (var2 ^ var2 >>> 13) * -1028477387;
      return ((var2 ^ var2 >>> 16) & 16777215) / 1.6777216E7F;
   }
}
