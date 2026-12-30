package com.flpv.client.gui.economy;

import com.flpv.client.kpk.AppWindow;
import com.flpv.client.kpk.app.ItemIcons;
import com.flpv.economy.FLPVOreNodes;
import com.flpv.network.FLPVNetwork;
import com.flpv.network.FLPVOreMineFinishC2SPacket;
import com.flpv.network.FLPVOreMineStartS2CPacket;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;

public final class MiningApp extends AppWindow {
   private static final int BG = -15001837;
   private static final int PANEL = -14343910;
   private static final int CARD = -13620959;
   private static final int EDGE = -12437202;
   private static final int TEXT = -1;
   private static final int GRAY = -6385282;
   private static final int DIM = -10858689;
   private static final int GOLD = -998837;
   private static final int GREEN = -11744401;
   private static final int RED = -38050;
   private static final int WHITE = -1;
   private static final int BLACK = -16777216;
   private static final int FIELD = -15001581;
   private static final float ZONE_W = 0.0975F;
   private static final long VERDICT_WAIT_NS = 4000000000L;
   private final int sessionId;
   private final String title;
   private final String blockId;
   private final int durationMs;
   private final int strikes;
   private final int bonus;
   private int reward;
   private final Random rng = new Random();
   private long startNs;
   private float zoneCenter;
   private float zoneFrom;
   private float zoneSlide = 1.0F;
   private int good;
   private int miss;
   private int lockUntilMs;
   private long flashUntilNs;
   private boolean flashGood = true;
   private boolean pendingZone;
   private int lastStrikeMs;
   private int sentStrikes;
   private boolean finished;
   private boolean cancelled;
   private int verdict = -1;
   private long finishedAtNs;
   private final List<float[]> debris = new ArrayList<>();
   private final float[] cancelRect = new float[4];

   public MiningApp(Runnable var1, FLPVOreMineStartS2CPacket var2) {
      super(var1);
      this.sessionId = var2.sessionId();
      this.title = var2.title();
      this.blockId = var2.blockId();
      this.durationMs = Math.max(5000, var2.durationMs());
      this.strikes = Math.max(1, var2.strikes());
      this.bonus = Math.max(1, var2.bonus());
      this.zoneCenter = var2.zone();
      this.zoneFrom = this.zoneCenter;
   }

   public int good() {
      return this.good;
   }

   public int strikes() {
      return this.strikes;
   }

   public boolean finished() {
      return this.finished && (this.cancelled || this.verdict >= 0);
   }

   public boolean success() {
      return this.verdict == 1;
   }

   public float needle() {
      return this.markerPos();
   }

   public float zone() {
      return this.zoneCenter;
   }

   private float elapsedMs() {
      return this.startNs == 0L ? 0.0F : (float)(System.nanoTime() - this.startNs) / 1000000.0F;
   }

   private int clockMs() {
      return this.startNs == 0L ? 0 : (int)Math.max(0L, Math.round((System.nanoTime() - this.startNs) / 1000000.0));
   }

   private float markerPos() {
      return FLPVOreNodes.miningNeedle(this.good, this.elapsedMs());
   }

   private void send(int var1, int var2) {
      FLPVNetwork.sendToServerSafe(new FLPVOreMineFinishC2SPacket(this.sessionId, var1, var2));
   }

   @Override
   public boolean keyPressed(int var1, int var2, int var3) {
      if (var1 != 32 && var1 != 257 && var1 != 335) {
         return super.keyPressed(var1, var2, var3);
      } else {
         this.strike();
         return true;
      }
   }

   @Override
   public boolean mouseClicked(double var1, double var3, int var5) {
      boolean var6 = super.mouseClicked(var1, var3, var5);
      if (var5 == 0
         && !this.inTransition()
         && (!(this.mx >= this.cancelRect[0]) || !(this.mx <= this.cancelRect[2]) || !(this.my >= this.cancelRect[1]) || !(this.my <= this.cancelRect[3]))) {
         this.strike();
      }

      return var6;
   }

   public void strikeAligned() {
      if (!this.finished && this.startNs != 0L && !this.pendingZone) {
         int var1 = this.clockMs();
         double var2 = FLPVOreNodes.miningPeriodMs(this.good);
         double var4 = Math.floor(var1 / var2) * var2;
         double var6 = -1.0;

         for (double var11 : new double[]{
            var4 - var2 + (1.0 - this.zoneCenter / 2.0) * var2, var4 + this.zoneCenter / 2.0 * var2, var4 + (1.0 - this.zoneCenter / 2.0) * var2
         }) {
            if (var11 <= var1 && var11 > var6) {
               var6 = var11;
            }
         }

         if (!(var6 < 0.0) && !(var1 - var6 > 45.0)) {
            this.strikeAt((int)Math.round(var6));
         }
      }
   }

   public void strike() {
      this.strikeAt(this.clockMs());
   }

   private void strikeAt(int var1) {
      if (!this.finished && this.startNs != 0L && !this.pendingZone && var1 >= this.lockUntilMs && var1 - this.lastStrikeMs >= 60 && var1 <= this.durationMs) {
         long var2 = System.nanoTime();
         this.lastStrikeMs = var1;
         this.sentStrikes++;
         this.send(1, var1);
         Minecraft var4 = Minecraft.getInstance();
         if (FLPVOreNodes.miningHit(this.good, var1, this.zoneCenter)) {
            if (this.good < this.strikes) {
               this.good++;
            }

            this.burst();
            this.zoneFrom = this.zoneCenter;
            this.pendingZone = this.good < this.strikes;
            this.flashGood = true;
            this.flashUntilNs = var2 + 200000000L;
            if (this.good >= this.strikes) {
               this.endGame();
            }

            if (var4.player != null) {
               var4.player.playSound(SoundEvents.STONE_BREAK, 0.7F, 0.9F + 0.05F * this.good);
               var4.player.playSound(SoundEvents.ANVIL_PLACE, 0.18F, 1.7F);
            }
         } else {
            this.miss++;
            this.lockUntilMs = var1 + 450;
            this.flashGood = false;
            this.flashUntilNs = var2 + 280000000L;
            if (var4.player != null) {
               var4.player.playSound((SoundEvent)SoundEvents.NOTE_BLOCK_BASS.get(), 0.5F, 0.6F);
            }
         }
      }
   }

   public void serverState(int var1, int var2, int var3, int var4, int var5, float var6, int var7) {
      this.serverState(var1, var2, var3, var4, var5, var6, var7, 0);
   }

   public void serverState(int var1, int var2, int var3, int var4, int var5, float var6, int var7, int var8) {
      if (var1 == this.sessionId && (!this.finished || this.verdict < 0)) {
         if (var2 != 0) {
            this.good = var4;
            this.miss = var5;
            this.reward = var8;
            this.verdict = var2;
            if (!this.finished) {
               this.endGame();
            }

            this.finishedAtNs = System.nanoTime();
            Minecraft var9 = Minecraft.getInstance();
            boolean var10 = var2 == 1;
            if (var9.player != null) {
               var9.player.playSound(var10 ? SoundEvents.PLAYER_LEVELUP : (SoundEvent)SoundEvents.NOTE_BLOCK_BASS.get(), 0.6F, var10 ? 1.2F : 0.5F);
            }
         } else if (var3 >= this.sentStrikes) {
            if (this.pendingZone || var6 != this.zoneCenter) {
               this.zoneFrom = this.pendingZone ? this.zoneFrom : this.zoneCenter;
               this.zoneCenter = var6;
               this.zoneSlide = 0.0F;
               this.pendingZone = false;
            }

            this.good = var4;
            this.miss = var5;
            this.lockUntilMs = Math.max(this.lockUntilMs, var7);
         }
      }
   }

   private void burst() {
      for (int var1 = 0; var1 < 14; var1++) {
         double var2 = this.rng.nextDouble() * Math.PI * 2.0;
         float var4 = 60.0F + this.rng.nextFloat() * 170.0F;
         this.debris
            .add(
               new float[]{
                  (float)Math.cos(var2) * var4,
                  (float)Math.sin(var2) * var4 - 70.0F,
                  0.6F + this.rng.nextFloat() * 0.4F,
                  3.0F + this.rng.nextFloat() * 4.0F,
                  0.0F,
                  0.0F
               }
            );
      }
   }

   private void endGame() {
      if (!this.finished) {
         this.finished = true;
         this.finishedAtNs = System.nanoTime();
      }
   }

   @Override
   protected boolean backInApp() {
      this.cancelled = true;
      if (!this.finished) {
         this.send(2, this.clockMs());
      }

      this.finished = true;
      return false;
   }

   @Override
   protected void onClosed() {
      if (!this.finished) {
         this.finished = true;
         this.cancelled = true;
         this.send(2, this.clockMs());
      }
   }

   private void panel(float var1, float var2, float var3, float var4, int var5, int var6) {
      this.plate(var1, var2, var3, var4, 3, var6, var5, mix(var5, -1, 0.06F), mix(var5, -16777216, 0.25F), false);
   }

   @Override
   protected void draw() {
      this.baseLayer();
      if (this.startNs == 0L && !this.inTransition()) {
         this.startNs = System.nanoTime();
         this.send(0, 0);
      }

      float var1 = this.elapsedMs();
      if (!this.finished && this.startNs != 0L && var1 >= this.durationMs) {
         this.endGame();
         this.send(3, this.clockMs());
      }

      long var2 = System.nanoTime() - this.finishedAtNs;
      if (!this.finished || this.cancelled || (this.verdict < 0 || var2 <= 1500000000L) && var2 <= 4000000000L) {
         if (this.zoneSlide < 1.0F) {
            this.zoneSlide = Math.min(1.0F, this.zoneSlide + this.dt / 0.18F);
         }

         long var4 = System.nanoTime();
         boolean var6 = var4 < this.flashUntilNs;
         boolean var7 = this.startNs != 0L && this.clockMs() < this.lockUntilMs;
         boolean var8 = this.success();
         this.fill(0.0F, 0.0F, this.W, this.H, -804319989);
         float var9 = Math.min(this.W - 80.0F, 920.0F);
         float var10 = Math.min(this.H - 50.0F, 560.0F);
         float var11 = (this.W - var9) / 2.0F;
         float var12 = (this.H - var10) / 2.0F;
         float var13 = var11 + var9;
         float var14 = var12 + var10;
         this.panel(var11, var12, var13, var14, -15001837, var6 ? (this.flashGood ? -11744401 : -38050) : -12437202);
         this.panel(var11 + 10.0F, var12 + 10.0F, var13 - 10.0F, var12 + 82.0F, -14343910, -12437202);
         this.textMid("ДОБЫЧА", var11 + 32.0F, var12 + 30.0F, 22.0F, -1, 0);
         this.textMid(this.title.toUpperCase(Locale.ROOT), var11 + 32.0F, var12 + 61.0F, 18.0F, -998837, 0);
         float var15 = Mth.clamp(1.0F - var1 / this.durationMs, 0.0F, 1.0F);
         int var16 = (int)Math.max(0.0, Math.ceil((this.durationMs - var1) / 1000.0F));
         int var17 = var15 > 0.25F ? -998837 : -38050;
         this.panel(var13 - 190.0F, var12 + 22.0F, var13 - 24.0F, var12 + 70.0F, -13620959, var17);
         this.textMid(this.finished ? "—" : var16 + " с", (var13 - 190.0F + var13 - 24.0F) / 2.0F, var12 + 46.0F, 24.0F, var17, 1);
         float var18 = var11 + 32.0F;
         float var19 = var12 + 104.0F;
         float var20 = var18 + 300.0F;
         float var21 = var19 + 300.0F;
         this.panel(var18, var19, var20, var21, -15001581, -12437202);
         float var22 = var6 && this.flashGood ? 8.0F : 0.0F;
         int var23 = ItemIcons.texture(this.blockId, "");
         float var24 = 36.0F - var22;
         if (var23 != 0) {
            this.texId(var23, var18 + var24, var19 + var24, var20 - var24, var21 - var24, -1);
         } else {
            this.textMid("?", (var18 + var20) / 2.0F, (var19 + var21) / 2.0F, 80.0F, -10858689, 1);
         }

         this.drawCracks(var18 + var24, var19 + var24, var20 - var24 - (var18 + var24));
         this.drawDebris(var18 + 150.0F, var19 + 150.0F);
         this.textMid("БЛОК РУДЫ", (var18 + var20) / 2.0F, var21 + 22.0F, 12.0F, -6385282, 1);
         float var25 = var20 + 40.0F;
         float var26 = var13 - 32.0F;
         float var27 = var12 + 190.0F;
         float var28 = var27 + 64.0F;
         this.textMid("ПОПАДИТЕ В ЗОЛОТУЮ ЗОНУ", var25, var27 - 28.0F, 14.0F, -6385282, 0);
         this.panel(var25 - 4.0F, var27 - 4.0F, var26 + 4.0F, var28 + 4.0F, -15001581, var6 ? (this.flashGood ? -11744401 : -38050) : -12437202);
         this.fill(var25, var27, var26, var28, -15198959);
         float var29 = var26 - var25;

         for (int var30 = 1; var30 < 10; var30++) {
            this.fill(
               var25 + var29 * var30 / 10.0F - 0.5F,
               var27 + (var30 % 5 == 0 ? 6 : 14),
               var25 + var29 * var30 / 10.0F + 0.5F,
               var28 - (var30 % 5 == 0 ? 6 : 14),
               -13883873
            );
         }

         float var43 = Mth.lerp(ease(this.zoneSlide), this.zoneFrom, this.zoneCenter);
         float var31 = var25 + (var43 - 0.04875F) * var29;
         float var32 = var25 + (var43 + 0.04875F) * var29;
         if (!this.finished) {
            if (!this.pendingZone) {
               this.fill(var31 - 3.0F, var27, var32 + 3.0F, var28, mix(-15198959, -998837, 0.12F));
               this.fill(var31, var27, var32, var28, mix(-15198959, -998837, 0.42F));
               this.fill(var31, var27, var32, var27 + 3.0F, -998837);
               this.fill(var31, var28 - 3.0F, var32, var28, -998837);
               this.fill(var31, var27, var31 + 2.0F, var28, -998837);
               this.fill(var32 - 2.0F, var27, var32, var28, -998837);
            }

            float var33 = var25 + this.markerPos() * var29;
            int var34 = var7 ? -7963797 : -1;
            this.fill(var33 - 4.0F, var27 - 8.0F, var33 + 4.0F, var27 - 8.0F + 3.0F, var34);
            this.triangle(var33 - 8.0F, var27 - 8.0F, var33 + 8.0F, var27 - 8.0F, var33, var27 + 4.0F, var34);
            this.fill(var33 - 1.5F, var27, var33 + 1.5F, var28, var34);
            this.triangle(var33 - 8.0F, var28 + 8.0F, var33 + 8.0F, var28 + 8.0F, var33, var28 - 4.0F, var34);
         }

         if (var7 && !this.finished) {
            this.textMid("ПРОМАХ", (var25 + var26) / 2.0F, var28 + 28.0F, 15.0F, -38050, 1);
         }

         float var44 = var28 + 70.0F;
         this.textMid("ТОЧНЫХ УДАРОВ", var25, var44, 13.0F, -6385282, 0);
         this.textMid(this.good + " / " + this.strikes, var26, var44, 20.0F, -998837, 2);
         float var45 = 5.0F;
         float var35 = Math.min(34.0F, (var29 - (this.strikes - 1) * var45) / this.strikes);
         float var36 = var25 + (var29 - (this.strikes * var35 + (this.strikes - 1) * var45)) / 2.0F;

         for (int var37 = 0; var37 < this.strikes; var37++) {
            float var38 = var36 + var37 * (var35 + var45);
            boolean var39 = var37 < this.good;
            this.plate(
               var38,
               var44 + 18.0F,
               var38 + var35,
               var44 + 18.0F + 22.0F,
               1,
               var39 ? -998837 : -12437202,
               var39 ? mix(-998837, -16777216, 0.15F) : -13620959,
               mix(var39 ? -998837 : -13620959, -1, 0.12F),
               mix(var39 ? -998837 : -13620959, -16777216, 0.25F),
               false
            );
         }

         this.textMid("ПРОМАХОВ: " + this.miss, var25, var44 + 60.0F, 13.0F, this.miss > 0 ? -38050 : -10858689, 0);
         if (this.bonus > 1) {
            boolean var46 = this.miss == 0;
            float var48 = var44 + 84.0F;
            this.plate(
               var25,
               var48,
               var26,
               var48 + 40.0F,
               2,
               var46 ? -11744401 : -12437202,
               var46 ? mix(-11744401, -16777216, 0.72F) : -13620959,
               mix(var46 ? -11744401 : -13620959, -1, 0.1F),
               mix(var46 ? -11744401 : -13620959, -16777216, 0.25F),
               false
            );
            this.textMid(
               var46 ? "БЕЗ ПРОМАХОВ: ×" + this.bonus : "ПРОМАХ — БОНУС ×" + this.bonus + " ПОТЕРЯН",
               (var25 + var26) / 2.0F,
               var48 + 20.0F,
               14.0F,
               var46 ? -11744401 : -6385282,
               1
            );
         }

         float var47 = var14 - 78.0F;
         this.fill(var11 + 32.0F, var47, var13 - 32.0F, var47 + 8.0F, -15001581);
         this.fill(var11 + 32.0F, var47, var11 + 32.0F + (var9 - 64.0F) * var15, var47 + 8.0F, var17);
         this.textMid(
            "ПРОБЕЛ или ЛЕВАЯ КНОПКА МЫШИ — удар   ·   заполните шкалу за отведённое время   ·   ESC — отмена",
            var11 + 32.0F,
            var14 - 31.0F,
            12.0F,
            -6385282,
            0
         );
         if (this.finished && !this.cancelled) {
            boolean var49 = this.verdict < 0;
            int var51 = var49 ? -998837 : (var8 ? -11744401 : -38050);
            this.fill(var11 + 10.0F, var12 + var10 / 2.0F - 60.0F, var13 - 10.0F, var12 + var10 / 2.0F + 60.0F, -301003509);
            this.fill(var11 + 10.0F, var12 + var10 / 2.0F - 60.0F, var13 - 10.0F, var12 + var10 / 2.0F - 58.0F, var51);
            this.fill(var11 + 10.0F, var12 + var10 / 2.0F + 58.0F, var13 - 10.0F, var12 + var10 / 2.0F + 60.0F, var51);
            this.textMid(
               var49 ? "ПРОВЕРКА..." : (var8 ? "ДОБЫТО!" : (this.verdict == 3 ? "НЕ ЗАСЧИТАНО" : "НЕУДАЧНО")),
               (var11 + var13) / 2.0F,
               var12 + var10 / 2.0F - 14.0F,
               34.0F,
               var51,
               1
            );
            int var40 = Math.max(1, this.reward);
            this.textMid(
               var49
                  ? ""
                  : (
                     var8
                        ? "+" + var40 + " " + this.title.toLowerCase(Locale.ROOT) + (var40 > 1 ? " — БЕЗ ПРОМАХОВ ×" + var40 : "") + " — продайте в шахте"
                        : (
                           this.verdict == 3
                              ? "Удары пришли не вовремя"
                              : (this.good >= this.strikes ? "Добыча не засчитана" : "Время вышло, шкала не заполнена")
                        )
                  ),
               (var11 + var13) / 2.0F,
               var12 + var10 / 2.0F + 26.0F,
               15.0F,
               -1,
               1
            );
         }

         float var50 = var13 - 150.0F;
         float var52 = var13 - 30.0F;
         float var53 = var14 - 48.0F;
         float var41 = var14 - 14.0F;
         this.cancelRect[0] = var50;
         this.cancelRect[1] = var53;
         this.cancelRect[2] = var52;
         this.cancelRect[3] = var41;
         if (!this.finished) {
            boolean var42 = this.over(var50, var53, var52, var41);
            this.click(var50, var53, var52, var41, () -> {
               this.backInApp();
               this.closeApp();
            });
            this.plate(
               var50,
               var53,
               var52,
               var41,
               2,
               -12437202,
               var42 ? mix(-13620959, -38050, 0.35F) : -13620959,
               mix(-13620959, -1, 0.1F),
               mix(-13620959, -16777216, 0.2F),
               false
            );
            this.textMid("ОТМЕНА", (var50 + var52) / 2.0F, (var53 + var41) / 2.0F, 12.0F, var42 ? -1 : -6385282, 1);
            this.mark("cancel", var50, var53, var52, var41);
         }
      } else {
         this.closeApp();
      }
   }

   private static float ease(float var0) {
      return 1.0F - (1.0F - var0) * (1.0F - var0) * (1.0F - var0);
   }

   private void drawCracks(float var1, float var2, float var3) {
      float[][] var4 = new float[][]{
         {0.5F, 0.12F, 0.46F, 0.3F},
         {0.46F, 0.3F, 0.55F, 0.42F},
         {0.55F, 0.42F, 0.48F, 0.58F},
         {0.48F, 0.58F, 0.6F, 0.72F},
         {0.46F, 0.3F, 0.3F, 0.38F},
         {0.55F, 0.42F, 0.72F, 0.4F},
         {0.48F, 0.58F, 0.34F, 0.7F},
         {0.6F, 0.72F, 0.66F, 0.88F},
         {0.3F, 0.38F, 0.18F, 0.52F},
         {0.72F, 0.4F, 0.84F, 0.54F}
      };
      int var5 = Math.round(var4.length * ((float)this.good / this.strikes));

      for (int var6 = 0; var6 < Math.min(var5, var4.length); var6++) {
         float[] var7 = var4[var6];
         this.line(var1 + var7[0] * var3, var2 + var7[1] * var3, var1 + var7[2] * var3, var2 + var7[3] * var3, 3.0F, -536870912);
      }
   }

   private void drawDebris(float var1, float var2) {
      int var3 = this.blockId.contains("diamond")
         ? -10492960
         : (this.blockId.contains("gold") ? -1523382 : (this.blockId.contains("iron") ? -3292236 : -13489373));

      for (int var4 = this.debris.size() - 1; var4 >= 0; var4--) {
         float[] var5 = this.debris.get(var4);
         var5[2] -= this.dt * 1.4F;
         if (var5[2] <= 0.0F) {
            this.debris.remove(var4);
         } else {
            var5[0] *= 1.0F - this.dt * 0.8F;
            var5[1] += 420.0F * this.dt;
            var5[4] += var5[0] * this.dt;
            var5[5] += var5[1] * this.dt;
            int var6 = Math.min(255, (int)(var5[2] * 330.0F));
            float var7 = var5[3];
            this.fill(
               var1 + var5[4] - var7 / 2.0F,
               var2 + var5[5] - var7 / 2.0F,
               var1 + var5[4] + var7 / 2.0F,
               var2 + var5[5] + var7 / 2.0F,
               var6 << 24 | var3 & 16777215
            );
         }
      }
   }
}
