package com.flpv.client.gui.economy;

import com.flpv.economy.FLPVMiningGames;
import com.flpv.network.FLPVOreMineStartS2CPacket;

public final class MiningContourApp extends MiningGameApp {
   private static final int SEGMENTS = 64;
   private float[] line;
   private float progress;
   private float checkpoint;
   private boolean serverGrip;

   public MiningContourApp(Runnable var1, FLPVOreMineStartS2CPacket var2) {
      super(var1, var2);
      this.onData(var2.data());
   }

   @Override
   protected String gameName() {
      return "ДОБЫЧА: ЖИЛА ПО КОНТУРУ";
   }

   @Override
   protected String[] rules() {
      return new String[]{
         "Зажмите левую кнопку на светящемся начале жилы и ведите курсор по контуру до конца, не выходя из коридора.",
         "Вышли из коридора или отпустили кнопку — срыв: возврат на последнюю контрольную точку, нажмите на неё снова."
      };
   }

   @Override
   protected String hint() {
      return "ЛЕВАЯ КНОПКА МЫШИ зажата — ведите по контуру";
   }

   @Override
   protected String counterLabel() {
      return "КОНТРОЛЬНЫХ ТОЧЕК";
   }

   @Override
   protected int pipsTotal() {
      return 4;
   }

   @Override
   protected int pipsOn() {
      return Math.min(4, (int)(this.progress * 4.0F + 0.001F));
   }

   @Override
   protected float crackProgress() {
      return this.progress;
   }

   @Override
   protected boolean samplesAreEvents() {
      return true;
   }

   @Override
   protected boolean takesScore(int var1) {
      return true;
   }

   @Override
   protected void onData(float[] var1) {
      if (var1 != null) {
         if (var1.length == 6) {
            this.line = (float[])var1.clone();
         } else if (var1.length == 3) {
            this.progress = var1[0];
            this.checkpoint = var1[1];
            this.serverGrip = var1[2] > 0.5F;
         }
      }
   }

   @Override
   protected void tick(int var1) {
      this.track(var1, this.cursorX(), this.cursorY(), this.leftHeld());
   }

   @Override
   protected void drawField(float var1, float var2, float var3, float var4, int var5) {
      boolean var6 = System.nanoTime() < this.flashUntilNs;
      this.drawFace(var1, var2, var3, var4, var6);
      if (this.line != null) {
         float var7 = var3 - var1;
         this.clip(var1 + 2.0F, var2 + 2.0F, var3 - 2.0F, var4 - 2.0F);
         float[] var8 = new float[65];
         float[] var9 = new float[65];

         for (int var10 = 0; var10 <= 64; var10++) {
            double[] var11 = FLPVMiningGames.contourPoint(this.line, var10 / 64.0);
            var8[var10] = var1 + (float)var11[0] * var7;
            var9[var10] = var2 + (float)var11[1] * var7;
         }

         float var17 = 0.1F * var7;

         for (int var18 = 0; var18 < 64; var18++) {
            this.line(var8[var18], var9[var18], var8[var18 + 1], var9[var18 + 1], var17, 821084747);
         }

         for (int var19 = 0; var19 < 64; var19++) {
            this.line(var8[var19], var9[var19], var8[var19 + 1], var9[var19 + 1], 2.0F, -1997487541);
         }

         int var20 = Math.round(this.progress * 64.0F);

         for (int var12 = 0; var12 < var20 && var12 < 64; var12++) {
            this.line(var8[var12], var9[var12], var8[var12 + 1], var9[var12 + 1], 5.0F, -11744401);
         }

         for (int var21 = 0; var21 < 4; var21++) {
            double[] var13 = FLPVMiningGames.contourPoint(this.line, var21 / 4.0);
            float var14 = var1 + (float)var13[0] * var7;
            float var15 = var2 + (float)var13[1] * var7;
            boolean var16 = var21 / 4.0F <= this.checkpoint + 0.001F;
            this.fill(var14 - 5.0F, var15 - 5.0F, var14 + 5.0F, var15 + 5.0F, var16 ? -11744401 : -6385282);
            this.fill(var14 - 3.0F, var15 - 3.0F, var14 + 3.0F, var15 + 3.0F, -15001837);
         }

         this.ring(var8[64], var9[64], 9.0F, 3.0F, -998837);
         if (!this.serverGrip && !this.finished) {
            double[] var22 = FLPVMiningGames.contourPoint(this.line, this.checkpoint);
            float var24 = var1 + (float)var22[0] * var7;
            float var26 = var2 + (float)var22[1] * var7;
            float var27 = 0.5F + 0.5F * (float)Math.sin(this.time * 6.0);
            this.ring(var24, var26, 0.08F * var7, 2.0F, mix(-10858689, -11744401, var27));
            this.circle(var24, var26, 5.0F, -11744401);
         }

         if (this.insideField() && !this.finished) {
            boolean var23 = this.leftHeld();
            double var25 = FLPVMiningGames.contourDistance(this.line, this.cursorX(), this.cursorY());
            boolean var28 = var23 && this.serverGrip && var25 > 0.05F;
            int var29 = var28 ? -38050 : (var23 && this.serverGrip ? -11744401 : (var23 ? -998837 : -1));
            this.ring(this.mx, this.my, 6.0F, 1.5F, var29);
            this.fill(this.mx - 0.75F, this.my - 0.75F, this.mx + 0.75F, this.my + 0.75F, var29);
         }

         this.unclip();
      }
   }
}
