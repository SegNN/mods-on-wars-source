package com.flpv.inbound.client.far;

import com.flpv.inbound.client.fx.layer.FxAtlas;
import com.flpv.inbound.client.fx.layer.FxQuads;
import com.flpv.inbound.client.fx.layer.SourceProbes;
import com.flpv.inbound.client.render.FarDraw;
import com.flpv.inbound.client.render.FarModels;
import com.flpv.inbound.client.render.ProjectilePose;
import com.flpv.inbound.client.render.WeaponModels;
import java.util.Arrays;
import org.joml.Vector3f;

public final class FarSprites implements SmokePuffs.Out {
   public static final double DISC = 1.115;
   public static final double GLOW = 2.43;
   public static final double FIREBALL = 1.3;
   public static final double FIRE = 1.7;
   public static final double BALL_FRONT = 0.5;
   private static final double SHAPE_FROM = 2.0;
   private static final double SHAPE_FULL = 4.0;
   static final double EYE = 0.25;
   static final double EYE_DEPTH = 0.1;
   static final double AIR_NEAR = 1.5;
   public static final double RIBBON = 2.74;
   private static final float BODY_SOFT = 0.25F;
   final FarModels models = new FarModels();
   private final float[] tile = new float[11];
   private FxQuads out;
   private SourceProbes probes;
   private double far;
   private float fx;
   private float fy;
   private float fz;
   private final int[] counts = new int[6];
   private static final FarSprites.RibbonShape SHAPE = new FarSprites.RibbonShape();
   static final float STRIP_CROSS = (float)(0.93 / (0.42 * Math.sqrt(Math.PI) / 2.0));
   static final double VEIL_AT = 2.0;

   void begin(FarView var1, FxQuads var2, SourceProbes var3) {
      this.out = var2;
      this.probes = var3;
      this.far = var1.far();
      this.fx = var1.forward().x();
      this.fy = var1.forward().y();
      this.fz = var1.forward().z();
      Arrays.fill(this.counts, 0);
      this.models.begin();
   }

   public boolean isEmpty() {
      return this.counts[0] + this.counts[1] + this.counts[2] + this.counts[3] + this.counts[4] + this.counts[5] == 0;
   }

   void counts(int[] var1) {
      System.arraycopy(this.counts, 0, var1, 0, this.counts.length);
   }

   public void puff(double var1, double var3, double var5, double var7, float var9, int var10, float var11, float var12, float var13, float var14) {
      FxQuads.Part var15 = this.out.part(FxQuads.Part.CLUBS);
      if (this.billboard(var1, var3, var5, var7, var9, FxAtlas.puff(var10), var11 * var14, var12 * var14, var13 * var14, var14, (float)var7 * 0.5F)) {
         this.counts[0]++;
      }

      this.out.part(var15);
   }

   @Override
   public void puff6(
      double var1,
      double var3,
      double var5,
      double var7,
      double var9,
      FxAtlas.Sprite var11,
      float var12,
      float var13,
      float var14,
      float var15,
      float var16,
      float var17
   ) {
      if (!(var17 < 0.002F)) {
         double var18 = Math.sqrt(var1 * var1 + var3 * var3 + var5 * var5);
         double var20 = FarDraw.fold(var18, this.far);
         FxQuads.Part var22 = this.out.part(FxQuads.Part.CLUBS);
         this.out.sixWay(var12, var13);
         this.out
            .facePosition(
               (float)(var1 * var20),
               (float)(var3 * var20),
               (float)(var5 * var20),
               (float)var18,
               (float)(var7 * var20),
               (float)(var9 * var20),
               var11,
               Math.min(1.0F, var14 * var17),
               Math.min(1.0F, var15 * var17),
               Math.min(1.0F, var16 * var17),
               Math.min(1.0F, var17),
               (float)Math.max(var7, var9) * 0.5F,
               (float)var20,
               15728880,
               0.0F
            );
         this.out.sixWay(-1.0F);
         this.out.part(var22);
         this.counts[0]++;
      }
   }

   @Override
   public void puff6Flat(
      double var1,
      double var3,
      double var5,
      double var7,
      double var9,
      double var11,
      double var13,
      FxAtlas.Sprite var15,
      float var16,
      float var17,
      float var18,
      float var19,
      float var20,
      float var21
   ) {
      if (!(var21 < 0.002F)) {
         double var22 = Math.sqrt(var1 * var1 + var3 * var3 + var5 * var5);
         double var24 = FarDraw.fold(var22, this.far);
         FxQuads.Part var26 = this.out.part(FxQuads.Part.CLUBS);
         this.out.sixWay(var16, var17);
         this.out
            .flat(
               (float)(var1 * var24),
               (float)(var3 * var24),
               (float)(var5 * var24),
               (float)var22,
               (float)(var7 * var24),
               (float)(var9 * var24),
               var13,
               var15,
               Math.min(1.0F, var18 * var21),
               Math.min(1.0F, var19 * var21),
               Math.min(1.0F, var20 * var21),
               Math.min(1.0F, var21),
               (float)var11,
               (float)var24,
               15728880,
               0.0F
            );
         this.out.sixWay(-1.0F);
         this.out.part(var26);
         this.counts[0]++;
      }
   }

   public void veil(double var1, double var3, double var5, double var7, float var9, float var10, float var11, float var12) {
      this.veil(var1, var3, var5, var7, var9, var10, var11, var12, 15728880);
   }

   public void veil(double var1, double var3, double var5, double var7, float var9, float var10, float var11, float var12, int var13) {
      if (!(var12 < 0.002F)) {
         double var14 = Math.sqrt(var1 * var1 + var3 * var3 + var5 * var5);
         FxQuads.Part var16 = this.out.part(FxQuads.Part.VEIL);
         this.out
            .billboard(
               (float)var1,
               (float)var3,
               (float)var5,
               (float)var14,
               (float)var7,
               0.0F,
               FxAtlas.white(),
               Math.min(1.0F, var9 * var12),
               Math.min(1.0F, var10 * var12),
               Math.min(1.0F, var11 * var12),
               Math.min(1.0F, var12),
               0.0F,
               1.0F,
               var13,
               0.0F
            );
         this.out.part(var16);
         this.counts[5]++;
      }
   }

   @Override
   public void veil(SmokePuffs.Veil var1, int var2) {
      FxAtlas.Sprite var3 = FxAtlas.white();
      float var4 = (var3.u0() + var3.u1()) / 2.0F;
      float var5 = (var3.v0() + var3.v1()) / 2.0F;
      byte var6 = 13;
      float var7 = var1.depth();
      FxQuads.Part var8 = this.out.part(FxQuads.Part.VEIL);

      for (int var9 = 0; var9 + 1 < var6; var9++) {
         for (int var10 = 0; var10 + 1 < var6; var10++) {
            int var11 = SmokePuffs.Veil.index(var10, var9);
            int var12 = SmokePuffs.Veil.index(var10 + 1, var9);
            int var13 = SmokePuffs.Veil.index(var10 + 1, var9 + 1);
            int var14 = SmokePuffs.Veil.index(var10, var9 + 1);
            if (!(Math.max(Math.max(var1.alpha(var11), var1.alpha(var12)), Math.max(var1.alpha(var13), var1.alpha(var14))) < 0.002F)) {
               this.out.quad(var7);
               this.veilCorner(var1, var10, var9, var11, var4, var5, var2);
               this.veilCorner(var1, var10, var9 + 1, var14, var4, var5, var2);
               this.veilCorner(var1, var10 + 1, var9 + 1, var13, var4, var5, var2);
               this.veilCorner(var1, var10 + 1, var9, var12, var4, var5, var2);
            }
         }
      }

      this.out.part(var8);
      this.counts[5]++;
   }

   private void veilCorner(SmokePuffs.Veil var1, int var2, int var3, int var4, float var5, float var6, int var7) {
      float var8 = Math.min(1.0F, var1.alpha(var4));
      this.out
         .vertex(
            (float)var1.place(var2, var3, 0),
            (float)var1.place(var2, var3, 1),
            (float)var1.place(var2, var3, 2),
            var5,
            var6,
            Math.min(1.0F, var1.r[var4] * var8),
            Math.min(1.0F, var1.g[var4] * var8),
            Math.min(1.0F, var1.b[var4] * var8),
            var8,
            var1.soft[var4],
            1.0F,
            var7,
            0.0F
         );
   }

   public boolean model(
      WeaponModels.Look var1, ProjectilePose var2, double var3, double var5, double var7, double var9, double var11, Vector3f var13, float var14
   ) {
      if (!this.models.add(var1, var2, var3, var5, var7, var9, var11, var13, this.tile)) {
         return false;
      } else {
         double var15 = Math.sqrt(var3 * var3 + var5 * var5 + var7 * var7);
         double var17 = FarDraw.fold(var15, this.far);
         float var19 = (float)(var3 * var17);
         float var20 = (float)(var5 * var17);
         float var21 = (float)(var7 * var17);
         float var22 = (float)(this.tile[6] * var17);
         float var23 = this.tile[0] * var22;
         float var24 = this.tile[1] * var22;
         float var25 = this.tile[2] * var22;
         float var26 = this.tile[3] * var22;
         float var27 = this.tile[4] * var22;
         float var28 = this.tile[5] * var22;
         float var29 = this.tile[7];
         float var30 = this.tile[8];
         float var31 = this.tile[9];
         float var32 = this.tile[10];
         float var33 = Math.min(1.0F, var14);
         float var34 = this.tile[6] * 0.25F;
         float var35 = (float)var17;
         int var36 = 15728880;
         this.out.modelTiles(true);
         this.out.quad((float)var15);
         this.out
            .vertex(var19 - var23 - var26, var20 - var24 - var27, var21 - var25 - var28, var29, var30, var33, var33, var33, var33, var34, var35, var36, 0.0F);
         this.out
            .vertex(var19 + var23 - var26, var20 + var24 - var27, var21 + var25 - var28, var31, var30, var33, var33, var33, var33, var34, var35, var36, 0.0F);
         this.out
            .vertex(var19 + var23 + var26, var20 + var24 + var27, var21 + var25 + var28, var31, var32, var33, var33, var33, var33, var34, var35, var36, 0.0F);
         this.out
            .vertex(var19 - var23 + var26, var20 - var24 + var27, var21 - var25 + var28, var29, var32, var33, var33, var33, var33, var34, var35, var36, 0.0F);
         this.out.modelTiles(false);
         this.counts[4]++;
         return true;
      }
   }

   public void disc(double var1, double var3, double var5, double var7, float var9, float var10, float var11, float var12) {
      if (this.billboard(var1, var3, var5, var7 * 1.115, 0.0F, FxAtlas.disc(), var9 * var12, var10 * var12, var11 * var12, var12, (float)var7 * 0.25F)) {
         this.counts[1]++;
      }
   }

   public void glow(double var1, double var3, double var5, double var7, double var9, float var11, float var12, float var13, float var14) {
      if (!(var11 * var14 + var12 * var14 + var13 * var14 < 0.006F)) {
         double var15 = Math.sqrt(var1 * var1 + var3 * var3 + var5 * var5);
         double var17 = (var1 * this.fx + var3 * this.fy + var5 * this.fz) / Math.max(var15, 1.0E-9);
         double var19 = Math.max(var15 - var9, 1.5 / Math.max(var17, 0.1));
         FxQuads.Part var21 = this.out.part(FxQuads.Part.GLARE);
         this.out.glowShape(true);
         if (var19 >= var15) {
            if (this.billboard(var1, var3, var5, var7 * 2.43, 0.0F, FxAtlas.glow(), var11 * var14, var12 * var14, var13 * var14, 0.0F, 0.0F)) {
               this.counts[2]++;
            }
         } else {
            double var22 = FarDraw.fold(var19, this.far);
            double var24 = var19 / var15 * var22;
            this.out
               .billboard(
                  (float)(var1 * var24),
                  (float)(var3 * var24),
                  (float)(var5 * var24),
                  (float)var15,
                  (float)(var7 * 2.43 * var24),
                  0.0F,
                  FxAtlas.glow(),
                  Math.min(1.0F, var11 * var14),
                  Math.min(1.0F, var12 * var14),
                  Math.min(1.0F, var13 * var14),
                  0.0F,
                  (float)(var15 - var19),
                  (float)var22,
                  15728880,
                  0.0F
               );
            this.counts[2]++;
         }

         this.out.glowShape(false);
         this.out.part(var21);
      }
   }

   public void light(
      double var1,
      double var3,
      double var5,
      double var7,
      double var9,
      double var11,
      double var13,
      float var15,
      float var16,
      float var17,
      double var18,
      double var20,
      double[] var22
   ) {
      double var23 = Math.sqrt(var1 * var1 + var3 * var3 + var5 * var5);
      Sight.light(var7, var9, var23, var13, var22);
      this.core(var1, var3, var5, var22, var11, var15, var16, var17, var18);
      this.glare(var1, var3, var5, var7, var22, var9, var15, var16, var17, var20, 1.0);
   }

   public void shaped(
      double var1,
      double var3,
      double var5,
      double var7,
      FxAtlas.Sprite var9,
      double var10,
      float var12,
      double var13,
      double var15,
      double var17,
      float var19,
      float var20,
      float var21,
      double var22,
      double var24,
      double var26,
      double var28,
      double[] var30
   ) {
      double var31 = Math.sqrt(var1 * var1 + var3 * var3 + var5 * var5);
      Sight.light(var7, var13, var31, var17, var30);
      double var33 = smoothstep(2.0, 4.0, var7 / Math.max(var31 * var17, 1.0E-12));
      if (var33 < 1.0) {
         this.core(var1, var3, var5, var30, var15, var19, var20, var21, var22 * (1.0 - var33));
      }

      float var35 = (float)(var15 * var22 * var33);
      FxQuads.Part var36 = this.out.part(FxQuads.Part.FIRE);
      this.out.fireballMix(var12);
      this.out.emission((float)Math.max(1.0, var28));
      if (var33 > 0.0 && this.billboard(var1, var3, var5, var10, fireballRotation(), var9, var35, var35, var35, var35, (float)(var7 * 0.25), 0.5 * var7)) {
         this.counts[1]++;
      }

      this.out.emission(0.0F);
      this.out.fireballMix(-1.0F);
      this.out.part(var36);
      this.glare(var1, var3, var5, var7, var30, var13, var19, var20, var21, var24, var26);
   }

   static float fireballRotation() {
      return 0.0F;
   }

   public void eyeLight(
      double var1, double var3, double var5, double var7, double var9, double var11, float var13, float var14, float var15, double var16, double[] var18
   ) {
      Sight.light(var7, var9, Math.sqrt(var1 * var1 + var3 * var3 + var5 * var5), var11, var18);
      this.glare(var1, var3, var5, var7, var18, var9, var13, var14, var15, 1.0, var16);
   }

   private void core(double var1, double var3, double var5, double[] var7, double var8, float var10, float var11, float var12, double var13) {
      double var15 = var7[2];
      float[] var17 = Sight.onScreen(var10, var11, var12, var15, (float)var13);
      float var18 = (float)(var7[1] * var8 * Math.min(1.0, 4.0 * var15) * var13);
      FxQuads.Part var19 = this.out.part(FxQuads.Part.FIRE);
      this.out.emission((float)Math.max(1.0, var15));
      if (this.billboard(var1, var3, var5, var7[0] * 1.115, 0.0F, FxAtlas.disc(), var17[0], var17[1], var17[2], var18, (float)(var7[0] * 0.25))) {
         this.counts[1]++;
      }

      this.out.emission(0.0F);
      this.out.part(var19);
   }

   private void glare(
      double var1, double var3, double var5, double var7, double[] var9, double var10, float var12, float var13, float var14, double var15, double var17
   ) {
      if (!(var15 <= 0.0)) {
         int var19 = this.probes.add(var1, var3, var5, var7);
         FxQuads.Part var20 = this.out.part(FxQuads.Part.GLARE);
         this.eye(var1, var3, var5, var9[3], var12, var13, var14, (float)(Math.min(Math.min(0.6, 0.01 * var10), var17) * var15), var19);
         if (var9[4] > 0.0) {
            this.eye(var1, var3, var5, var9[4], var12, var13, var14, (float)(Math.min(0.22, var17) * var15), var19);
         }

         this.out.part(var20);
      }
   }

   private void eye(double var1, double var3, double var5, double var7, float var9, float var10, float var11, float var12, int var13) {
      if (!(var9 * var12 + var10 * var12 + var11 * var12 < 0.006F)) {
         double var14 = Math.sqrt(var1 * var1 + var3 * var3 + var5 * var5);
         double var16 = (var1 * this.fx + var3 * this.fy + var5 * this.fz) / Math.max(var14, 1.0E-9);
         double var18 = Math.max(0.25, 0.1 / Math.max(var16, 0.001)) / Math.max(var14, 1.0E-9);
         if (var18 >= 1.0) {
            this.glow(var1, var3, var5, var7, 0.0, var9, var10, var11, var12);
         } else {
            this.out.seenBy(var13);
            this.out.glowShape(true);
            this.out
               .billboard(
                  (float)(var1 * var18),
                  (float)(var3 * var18),
                  (float)(var5 * var18),
                  (float)var14,
                  (float)(var7 * 2.43 * var18),
                  0.0F,
                  FxAtlas.glow(),
                  Math.min(1.0F, var9 * var12),
                  Math.min(1.0F, var10 * var12),
                  Math.min(1.0F, var11 * var12),
                  0.0F,
                  0.0F,
                  (float)var18,
                  15728880,
                  0.0F
               );
            this.out.glowShape(false);
            this.out.seenBy(0);
            this.counts[2]++;
         }
      }
   }

   private static double smoothstep(double var0, double var2, double var4) {
      double var6 = Math.max(0.0, Math.min(1.0, (var4 - var0) / (var2 - var0)));
      return var6 * var6 * (3.0 - 2.0 * var6);
   }

   @Override
   public boolean ribbon(
      double var1,
      double var3,
      double var5,
      double var7,
      float var9,
      int var10,
      double var11,
      double var13,
      double var15,
      double var17,
      float var19,
      int var20,
      float var21,
      float var22,
      float var23,
      float[] var24
   ) {
      FarSprites.RibbonShape var25 = SHAPE;
      FxQuads.Part var26 = this.out.part(FxQuads.Part.RIBBONS);
      if (!var25.set(this.far, this.fx, this.fy, this.fz, var1, var3, var5, var7, var9, var11, var13, var15, var17, var19, var24)) {
         if (var25.cap) {
            var24[0] = Float.NaN;
         }

         this.emitVeilAndCap(var25, var21, var22, var23, var10);
         this.out.part(var26);
         return false;
      } else {
         this.emitVeilAndCap(var25, var21, var22, var23, var10);
         float var27 = Math.min(1.0F, var25.alphaA);
         float var28 = Math.min(1.0F, var25.alphaB);
         float var29 = Math.min(1.0F, var21);
         float var30 = Math.min(1.0F, var22);
         float var31 = Math.min(1.0F, var23);
         float var32 = (float)Math.max(var7, var17);
         float var33 = (float)var25.ka;
         float var34 = (float)var25.kb;
         FxAtlas.Sprite var35 = FxAtlas.glow();
         float var36 = var35.vMid();
         this.out.glowShape(true);
         this.out.quad((float)Math.max(var25.da, var25.db));
         this.out
            .vertex(
               var25.x0 - var25.px * var25.ha,
               var25.y0 - var25.py * var25.ha,
               var25.z0 - var25.pz * var25.ha,
               var35.u0(),
               var36,
               var29 * var27,
               var30 * var27,
               var31 * var27,
               var27,
               var32,
               var33,
               var10,
               0.0F
            );
         this.out
            .vertex(
               var25.x0 + var25.px * var25.ha,
               var25.y0 + var25.py * var25.ha,
               var25.z0 + var25.pz * var25.ha,
               var35.u1(),
               var36,
               var29 * var27,
               var30 * var27,
               var31 * var27,
               var27,
               var32,
               var33,
               var10,
               0.0F
            );
         this.out
            .vertex(
               var25.x1 + var25.nx * var25.hb,
               var25.y1 + var25.ny * var25.hb,
               var25.z1 + var25.nz * var25.hb,
               var35.u1(),
               var36,
               var29 * var28,
               var30 * var28,
               var31 * var28,
               var28,
               var32,
               var34,
               var20,
               0.0F
            );
         this.out
            .vertex(
               var25.x1 - var25.nx * var25.hb,
               var25.y1 - var25.ny * var25.hb,
               var25.z1 - var25.nz * var25.hb,
               var35.u0(),
               var36,
               var29 * var28,
               var30 * var28,
               var31 * var28,
               var28,
               var32,
               var34,
               var20,
               0.0F
            );
         this.out.glowShape(false);
         this.out.part(var26);
         this.counts[3]++;
         var24[0] = var25.nx;
         var24[1] = var25.ny;
         var24[2] = var25.nz;
         return true;
      }
   }

   private void emitVeilAndCap(FarSprites.RibbonShape var1, float var2, float var3, float var4, int var5) {
      if (var1.veil > 0.004F) {
         this.veil(this.fx * 2.0, this.fy * 2.0, this.fz * 2.0, 8.0, Math.min(1.0F, var2), Math.min(1.0F, var3), Math.min(1.0F, var4), var1.veil, var5);
      }

      if (var1.capAlpha > 0.0F) {
         float var6 = var1.capAlpha;
         this.out.glowShape(true);
         this.out
            .billboard(
               var1.mx,
               var1.my,
               var1.mz,
               (float)(0.5 * (var1.da + var1.db)),
               (float)(var1.halfW * 2.43),
               0.0F,
               FxAtlas.glow(),
               Math.min(1.0F, var2) * var6,
               Math.min(1.0F, var3) * var6,
               Math.min(1.0F, var4) * var6,
               var6,
               (float)var1.softCap,
               (float)(0.5 * (var1.ka + var1.kb)),
               var5,
               0.0F
            );
         this.out.glowShape(false);
         this.counts[3]++;
      }
   }

   public void glowStrip(
      Vector3f var1,
      Vector3f var2,
      Vector3f var3,
      Vector3f var4,
      float var5,
      float var6,
      float var7,
      float var8,
      float var9,
      float var10,
      float var11,
      float var12,
      float var13,
      float var14
   ) {
      if (!(var5 + var6 + var7 < 0.006F) || !(var8 + var9 + var10 < 0.006F)) {
         widen(var1, var2);
         widen(var4, var3);
         double var15 = var1.length();
         double var17 = var2.length();
         double var19 = var3.length();
         double var21 = var4.length();
         float var23 = (float)FarDraw.fold(var15, this.far);
         float var24 = (float)FarDraw.fold(var17, this.far);
         float var25 = (float)FarDraw.fold(var19, this.far);
         float var26 = (float)FarDraw.fold(var21, this.far);
         FxAtlas.Sprite var27 = FxAtlas.glow();
         float var28 = var27.vMid();
         var5 = Math.min(1.0F, var5);
         var6 = Math.min(1.0F, var6);
         var7 = Math.min(1.0F, var7);
         var8 = Math.min(1.0F, var8);
         var9 = Math.min(1.0F, var9);
         var10 = Math.min(1.0F, var10);
         this.out.glowShape(true);
         this.out.quad(var12);
         this.out.emission(Math.max(1.0F, var13));
         this.out.vertex(var1.x * var23, var1.y * var23, var1.z * var23, var27.u0(), var28, var5, var6, var7, 0.0F, var11, var23, 15728880, 0.0F);
         this.out.vertex(var2.x * var24, var2.y * var24, var2.z * var24, var27.u1(), var28, var5, var6, var7, 0.0F, var11, var24, 15728880, 0.0F);
         this.out.emission(Math.max(1.0F, var14));
         this.out.vertex(var3.x * var25, var3.y * var25, var3.z * var25, var27.u1(), var28, var8, var9, var10, 0.0F, var11, var25, 15728880, 0.0F);
         this.out.vertex(var4.x * var26, var4.y * var26, var4.z * var26, var27.u0(), var28, var8, var9, var10, 0.0F, var11, var26, 15728880, 0.0F);
         this.out.emission(0.0F);
         this.out.glowShape(false);
         this.counts[2]++;
      }
   }

   private static void widen(Vector3f var0, Vector3f var1) {
      float var2 = 0.5F * (var0.x + var1.x);
      float var3 = 0.5F * (var0.y + var1.y);
      float var4 = 0.5F * (var0.z + var1.z);
      var0.set(var2 + (var0.x - var2) * STRIP_CROSS, var3 + (var0.y - var3) * STRIP_CROSS, var4 + (var0.z - var4) * STRIP_CROSS);
      var1.set(var2 + (var1.x - var2) * STRIP_CROSS, var3 + (var1.y - var3) * STRIP_CROSS, var4 + (var1.z - var4) * STRIP_CROSS);
   }

   public void glowDisc(double var1, double var3, double var5, double var7, float var9, float var10, float var11, float var12, float var13) {
      FxQuads.Part var14 = this.out.part(FxQuads.Part.FIRE);
      this.out.emission(Math.max(1.0F, var13));
      if (this.billboard(var1, var3, var5, var7 * 1.115, 0.0F, FxAtlas.disc(), var9, var10, var11, 0.0F, var12)) {
         this.counts[2]++;
      }

      this.out.emission(0.0F);
      this.out.part(var14);
   }

   public void glowPlate(Vector3f var1, Vector3f var2, Vector3f var3, float var4, float var5, float var6, float var7, float var8) {
      if (!(var4 + var5 + var6 < 0.006F)) {
         FxAtlas.Sprite var9 = FxAtlas.disc();
         var4 = Math.min(1.0F, var4);
         var5 = Math.min(1.0F, var5);
         var6 = Math.min(1.0F, var6);
         FxQuads.Part var10 = this.out.part(FxQuads.Part.FIRE);
         this.out.quad(var7);
         this.out.emission(Math.max(1.0F, var8));
         this.plateCorner(var1, var2, var3, -1.0F, -1.0F, var9.u0(), var9.v0(), var4, var5, var6);
         this.plateCorner(var1, var2, var3, -1.0F, 1.0F, var9.u0(), var9.v1(), var4, var5, var6);
         this.plateCorner(var1, var2, var3, 1.0F, 1.0F, var9.u1(), var9.v1(), var4, var5, var6);
         this.plateCorner(var1, var2, var3, 1.0F, -1.0F, var9.u1(), var9.v0(), var4, var5, var6);
         this.out.emission(0.0F);
         this.out.part(var10);
         this.counts[2]++;
      }
   }

   private void plateCorner(Vector3f var1, Vector3f var2, Vector3f var3, float var4, float var5, float var6, float var7, float var8, float var9, float var10) {
      float var11 = 1.115F;
      float var12 = var1.x + (var2.x * var4 + var3.x * var5) * var11;
      float var13 = var1.y + (var2.y * var4 + var3.y * var5) * var11;
      float var14 = var1.z + (var2.z * var4 + var3.z * var5) * var11;
      float var15 = (float)FarDraw.fold(Math.sqrt(var12 * var12 + var13 * var13 + var14 * var14), this.far);
      this.out.vertex(var12 * var15, var13 * var15, var14 * var15, var6, var7, var8, var9, var10, 0.0F, 0.0F, var15, 15728880, 0.0F);
   }

   static double distance(double var0, double var2, double var4, double var6, double var8, double var10) {
      double var12 = var6 * var6 + var8 * var8 + var10 * var10;
      double var14 = var12 < 1.0E-12 ? 0.0 : Math.max(0.0, Math.min(1.0, -(var0 * var6 + var2 * var8 + var4 * var10) / var12));
      double var16 = var0 + var6 * var14;
      double var18 = var2 + var8 * var14;
      double var20 = var4 + var10 * var14;
      return Math.sqrt(var16 * var16 + var18 * var18 + var20 * var20);
   }

   private static double sq(double var0) {
      return var0 * var0;
   }

   static double endOn(double var0, double var2) {
      double var4 = Math.max(0.0, Math.min(1.0, var0 / Math.max(2.0 * var2, 1.0E-9) - 1.0));
      return var4 * var4 * (3.0 - 2.0 * var4);
   }

   private boolean billboard(
      double var1, double var3, double var5, double var7, float var9, FxAtlas.Sprite var10, float var11, float var12, float var13, float var14, float var15
   ) {
      return this.billboard(var1, var3, var5, var7, var9, var10, var11, var12, var13, var14, var15, 0.0);
   }

   private boolean billboard(
      double var1,
      double var3,
      double var5,
      double var7,
      float var9,
      FxAtlas.Sprite var10,
      float var11,
      float var12,
      float var13,
      float var14,
      float var15,
      double var16
   ) {
      if (var14 < 0.002F && var11 + var12 + var13 < 0.006F) {
         return false;
      } else {
         double var18 = Math.sqrt(var1 * var1 + var3 * var3 + var5 * var5);
         double var20 = front(var18, var16);
         double var22 = FarDraw.fold(var18 * var20, this.far);
         double var24 = var20 * var22;
         this.out
            .billboard(
               (float)(var1 * var24),
               (float)(var3 * var24),
               (float)(var5 * var24),
               (float)var18,
               (float)(var7 * var24),
               var9,
               var10,
               Math.min(1.0F, var11),
               Math.min(1.0F, var12),
               Math.min(1.0F, var13),
               Math.min(1.0F, var14),
               var15,
               (float)var22,
               15728880,
               0.0F
            );
         return true;
      }
   }

   public static double front(double var0, double var2) {
      return !(var2 <= 0.0) && !(var0 <= 1.5) ? Math.max(var0 - var2, 1.5) / var0 : 1.0;
   }

   static final class RibbonShape {
      float x0;
      float y0;
      float z0;
      float x1;
      float y1;
      float z1;
      float mx;
      float my;
      float mz;
      float px;
      float py;
      float pz;
      float nx;
      float ny;
      float nz;
      float ha;
      float hb;
      float alphaA;
      float alphaB;
      float veil;
      float capAlpha;
      double da;
      double db;
      double ka;
      double kb;
      double halfW;
      double softCap;
      boolean cap;
      private final double[] strip = new double[12];

      boolean set(
         double var1,
         float var3,
         float var4,
         float var5,
         double var6,
         double var8,
         double var10,
         double var12,
         float var14,
         double var15,
         double var17,
         double var19,
         double var21,
         float var23,
         float[] var24
      ) {
         this.veil = this.capAlpha = 0.0F;
         this.cap = false;
         this.alphaA = var14;
         this.alphaB = var23;
         if (var14 < 0.002F && var23 < 0.002F) {
            return false;
         } else {
            this.da = Math.sqrt(var6 * var6 + var8 * var8 + var10 * var10);
            this.db = Math.sqrt(var15 * var15 + var17 * var17 + var19 * var19);
            this.ka = FarDraw.fold(this.da, var1);
            this.kb = FarDraw.fold(this.db, var1);
            this.x0 = (float)(var6 * this.ka);
            this.y0 = (float)(var8 * this.ka);
            this.z0 = (float)(var10 * this.ka);
            this.x1 = (float)(var15 * this.kb);
            this.y1 = (float)(var17 * this.kb);
            this.z1 = (float)(var19 * this.kb);
            float var25 = this.x1 - this.x0;
            float var26 = this.y1 - this.y0;
            float var27 = this.z1 - this.z0;
            this.mx = (this.x0 + this.x1) * 0.5F;
            this.my = (this.y0 + this.y1) * 0.5F;
            this.mz = (this.z0 + this.z1) * 0.5F;
            this.nx = var26 * this.mz - var27 * this.my;
            this.ny = var27 * this.mx - var25 * this.mz;
            this.nz = var25 * this.my - var26 * this.mx;
            float var28 = (float)Math.sqrt(this.nx * this.nx + this.ny * this.ny + this.nz * this.nz);
            double var29 = Math.sqrt(var25 * var25 + var26 * var26 + var27 * var27);
            double var31 = var28 / Math.max(Math.sqrt(this.mx * this.mx + this.my * this.my + this.mz * this.mz), 1.0E-9);
            double var33 = 0.5 * (var12 * this.ka + var21 * this.kb) / 2.74;
            double var35 = FarSprites.distance(this.x0, this.y0, this.z0, var25, var26, var27);
            double var37 = 1.0 - FarSprites.smoothstep(0.5 * var33, var33, var35);
            if (var37 > 0.0) {
               double var39 = Math.sqrt(Math.max(0.0, 1.0 - FarSprites.sq((var25 * var3 + var26 * var4 + var27 * var5) / Math.max(var29, 1.0E-9))));
               double var41 = Math.min(var29, 2.0 * var33 / Math.max(var39, 0.1));
               double var43 = 0.5 * (Math.min(1.0F, this.alphaA) + Math.min(1.0F, this.alphaB));
               this.veil = (float)(var37 * (1.0 - Math.pow(1.0 - Math.min(var43, 0.999), var41 / (2.0 * Math.max(var33, 1.0E-6)))));
               this.alphaA *= (float)(1.0 - var37);
               this.alphaB *= (float)(1.0 - var37);
               if (this.alphaA < 0.002F && this.alphaB < 0.002F) {
                  return false;
               }
            }

            double var47 = Math.max(0.0, Math.min(1.0, (var31 / Math.max(var29, 1.0E-9) - 0.35) / 0.15));
            double var48 = Math.max(FarSprites.endOn(var31, 0.5 * (var12 * this.ka + var21 * this.kb) / 2.74), var47 * var47 * (3.0 - 2.0 * var47));
            if (var48 < 1.0) {
               this.halfW = 0.5 * (var12 * this.ka + var21 * this.kb) / 2.74;
               this.softCap = 0.5 * (var12 + var21) / 2.74;
               double var49 = 0.5 * (Math.min(1.0F, this.alphaA) + Math.min(1.0F, this.alphaB));
               double var45 = 1.0 - Math.pow(1.0 - Math.min(var49, 0.999), var29 / (2.0 * Math.max(this.halfW, 1.0E-6)));
               this.capAlpha = (float)((1.0 - var48) * var45);
               if (var48 <= 0.0 || var28 < 1.0E-6F) {
                  this.cap = true;
                  return false;
               }

               this.alphaA *= (float)var48;
               this.alphaB *= (float)var48;
            }

            if (var28 < 1.0E-6F) {
               return false;
            } else {
               this.nx /= var28;
               this.ny /= var28;
               this.nz /= var28;
               this.px = this.nx;
               this.py = this.ny;
               this.pz = this.nz;
               if (!Float.isNaN(var24[0]) && var24[0] * this.nx + var24[1] * this.ny + var24[2] * this.nz > 0.0F) {
                  this.px = var24[0];
                  this.py = var24[1];
                  this.pz = var24[2];
               }

               this.ha = (float)(var12 * this.ka);
               this.hb = (float)(var21 * this.kb);
               return true;
            }
         }
      }

      double fill(FarView var1, boolean var2) {
         double var3 = 0.0;
         Vector3f var5 = var1.forward();
         if (this.veil > 0.004F) {
            var3 += SmokePuffs.cover(var1, var5.x * 2.0, var5.y * 2.0, var5.z * 2.0, 8.0, 8.0);
         }

         if (this.capAlpha > 0.0F) {
            var3 += SmokePuffs.cover(var1, this.mx, this.my, this.mz, this.halfW * 2.43, this.halfW * 2.43);
         }

         if (var2) {
            double[] var6 = this.strip;
            var6[0] = this.x0 - this.px * this.ha;
            var6[1] = this.y0 - this.py * this.ha;
            var6[2] = this.z0 - this.pz * this.ha;
            var6[3] = this.x0 + this.px * this.ha;
            var6[4] = this.y0 + this.py * this.ha;
            var6[5] = this.z0 + this.pz * this.ha;
            var6[6] = this.x1 + this.nx * this.hb;
            var6[7] = this.y1 + this.ny * this.hb;
            var6[8] = this.z1 + this.nz * this.hb;
            var6[9] = this.x1 - this.nx * this.hb;
            var6[10] = this.y1 - this.ny * this.hb;
            var6[11] = this.z1 - this.nz * this.hb;
            var3 += SmokePuffs.polygonFill(var1, var6);
         }

         return var3;
      }
   }
}
