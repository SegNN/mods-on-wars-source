package com.flpv.client.gui.economy;

import com.flpv.economy.FLPVMiningGames;
import com.flpv.network.FLPVOreMineStartS2CPacket;

public final class MiningSpotApp extends MiningGameApp {
   private float[] target;

   public MiningSpotApp(Runnable var1, FLPVOreMineStartS2CPacket var2) {
      super(var1, var2);
      this.onData(var2.data());
   }

   @Override
   protected String gameName() {
      return "ДОБЫЧА: СЛАБОЕ МЕСТО";
   }

   @Override
   protected String[] rules() {
      return new String[]{
         "По породе бродит трещина. Когда она вспыхивает золотом, нажмите на неё левой кнопкой мыши.",
         "Нажали рядом, мимо вспышки или раньше срока — промах. Каждая следующая трещина быстрее и мельче."
      };
   }

   @Override
   protected String hint() {
      return "ЛЕВАЯ КНОПКА МЫШИ — удар по вспыхнувшей трещине";
   }

   @Override
   protected String counterLabel() {
      return "ТОЧНЫХ УДАРОВ";
   }

   @Override
   protected int pipsTotal() {
      return this.strikes;
   }

   @Override
   protected int pipsOn() {
      return Math.min(this.strikes, this.good);
   }

   @Override
   protected void onData(float[] var1) {
      if (var1 != null && var1.length == 13) {
         this.target = (float[])var1.clone();
      }
   }

   @Override
   protected void tick(int var1) {
      this.track(var1, this.cursorX(), this.cursorY(), this.leftHeld());
   }

   @Override
   protected void onPress(float var1, float var2) {
      if (this.insideField() && this.target != null) {
         int var3 = this.clockMs();
         if (var3 >= this.lockUntilMs && this.eventGap(var3)) {
            int var4 = Math.round(this.cursorX() * 1000.0F);
            int var5 = Math.round(this.cursorY() * 1000.0F);
            this.track(var3, this.cursorX(), this.cursorY(), true);
            this.flushTrace();
            this.sentEvents++;
            this.sendEx(4, var3, var4, var5, 0, null);
            if (FLPVMiningGames.spotHit(this.target, var3, var4, var5)) {
               if (this.good < this.strikes) {
                  this.good++;
               }

               this.burstAt(var1, var2);
               this.flash(true, 200L);
               this.soundHit();
               this.target = null;
               if (this.good >= this.strikes) {
                  this.endGame();
               }
            } else {
               this.miss++;
               this.lockUntilMs = var3 + 450;
               this.flash(false, 280L);
               this.soundMiss();
            }
         }
      }
   }

   @Override
   protected void drawField(float var1, float var2, float var3, float var4, int var5) {
      boolean var6 = System.nanoTime() < this.flashUntilNs;
      this.drawFace(var1, var2, var3, var4, var6);
      float var7 = var3 - var1;
      this.clip(var1 + 2.0F, var2 + 2.0F, var3 - 2.0F, var4 - 2.0F);
      boolean var8 = this.startNs != 0L && var5 < this.lockUntilMs;
      if (this.target != null && !this.finished) {
         float var9 = var1 + (float)FLPVMiningGames.spotX(this.target, var5) * var7;
         float var10 = var2 + (float)FLPVMiningGames.spotY(this.target, var5) * var7;
         float var11 = FLPVMiningGames.spotRadius(this.target) * var7;
         if (FLPVMiningGames.spotShown(this.target, var5)) {
            if (FLPVMiningGames.spotOpen(this.target, var5)) {
               this.circle(var9, var10, var11 * 1.3F, 821084747);
               this.circle(var9, var10, var11, 1727054411);
               this.ring(var9, var10, var11, 3.0F, var8 ? -7701942 : -998837);
               this.circle(var9, var10, var11 * 0.25F, -1);
               float[][] var12 = new float[][]{{-1.0F, -0.6F}, {0.9F, -0.8F}, {1.0F, 0.3F}, {-0.3F, 1.0F}, {-0.9F, 0.7F}, {0.2F, -1.0F}};

               for (float[] var16 : var12) {
                  this.line(var9, var10, var9 + var16[0] * var11 * 0.8F, var10 + var16[1] * var11 * 0.8F, 2.0F, -1);
               }
            } else {
               double var17 = FLPVMiningGames.spotUntilOpen(this.target, var5);
               float var18 = var17 < 220.0 ? (float)(1.0 - var17 / 220.0) : 0.0F;
               this.ring(var9, var10, var11, 2.0F, mix(-10858689, -998837, var18));
               this.circle(var9, var10, var11 * 0.12F, mix(-10858689, -998837, var18));
            }
         }
      }

      if (this.insideField() && !this.finished) {
         this.ring(this.mx, this.my, 6.0F, 1.5F, var8 ? -7963797 : -1);
         this.fill(this.mx - 0.75F, this.my - 0.75F, this.mx + 0.75F, this.my + 0.75F, var8 ? -7963797 : -1);
      }

      this.unclip();
      if (var8 && !this.finished) {
         this.textMid("ПРОМАХ", (var1 + var3) / 2.0F, var4 - 18.0F, 15.0F, -38050, 1);
      }
   }
}
