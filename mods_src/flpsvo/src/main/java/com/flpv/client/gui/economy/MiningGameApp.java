package com.flpv.client.gui.economy;

import com.flpv.client.kpk.AppWindow;
import com.flpv.client.kpk.app.ItemIcons;
import com.flpv.economy.FLPVMiningGames;
import com.flpv.network.FLPVNetwork;
import com.flpv.network.FLPVOreMineFinishC2SPacket;
import com.flpv.network.FLPVOreMineStartS2CPacket;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;

public abstract class MiningGameApp extends AppWindow {
   protected static final int BG = -15001837;
   protected static final int PANEL = -14343910;
   protected static final int CARD = -13620959;
   protected static final int EDGE = -12437202;
   protected static final int TEXT = -1;
   protected static final int GRAY = -6385282;
   protected static final int DIM = -10858689;
   protected static final int GOLD = -998837;
   protected static final int GREEN = -11744401;
   protected static final int RED = -38050;
   protected static final int WHITE = -1;
   protected static final int BLACK = -16777216;
   protected static final int FIELD = -15001581;
   private static final long VERDICT_WAIT_NS = 4000000000L;
   protected final int sessionId;
   protected final String title;
   protected final String blockId;
   protected final int durationMs;
   protected final int strikes;
   protected final int bonus;
   protected final Random rng = new Random();
   protected long startNs;
   protected int good;
   protected int miss;
   protected int lockUntilMs;
   protected int reward;
   protected boolean finished;
   protected boolean cancelled;
   protected int verdict = -1;
   protected long finishedAtNs;
   protected long flashUntilNs;
   protected boolean flashGood = true;
   protected int sentEvents;
   protected int lastEventMs = -1000;
   protected float fx0;
   protected float fy0;
   protected float fx1;
   protected float fy1;
   private final List<float[]> debris = new ArrayList<>();
   private final float[] cancelRect = new float[4];
   private final int[] pending = new int[80];
   private int pendingN;
   private int lastSampleMs;
   private int lastFlushMs;
   private int lastX = -1000;
   private int lastY = -1000;
   private boolean lastDown;

   protected MiningGameApp(Runnable var1, FLPVOreMineStartS2CPacket var2) {
      super(var1);
      this.sessionId = var2.sessionId();
      this.title = var2.title();
      this.blockId = var2.blockId();
      this.durationMs = Math.max(5000, var2.durationMs());
      this.strikes = Math.max(1, var2.strikes());
      this.bonus = Math.max(1, var2.bonus());
   }

   protected abstract String gameName();

   protected abstract String[] rules();

   protected abstract String hint();

   protected abstract String counterLabel();

   protected abstract int pipsTotal();

   protected abstract int pipsOn();

   protected float crackProgress() {
      return this.strikes <= 0 ? 0.0F : Mth.clamp((float)this.good / this.strikes, 0.0F, 1.0F);
   }

   protected boolean samplesAreEvents() {
      return false;
   }

   protected boolean takesScore(int var1) {
      return var1 >= this.sentEvents;
   }

   protected void begin() {
   }

   protected void tick(int var1) {
   }

   protected abstract void drawField(float var1, float var2, float var3, float var4, int var5);

   protected abstract void onData(float[] var1);

   protected void onPress(float var1, float var2) {
   }

   public int good() {
      return this.good;
   }

   public int misses() {
      return this.miss;
   }

   public boolean finished() {
      return this.finished && (this.cancelled || this.verdict >= 0);
   }

   public boolean success() {
      return this.verdict == 1;
   }

   public int reward() {
      return this.reward;
   }

   protected float elapsedMs() {
      return this.startNs == 0L ? 0.0F : (float)(System.nanoTime() - this.startNs) / 1000000.0F;
   }

   protected int clockMs() {
      return this.startNs == 0L ? 0 : (int)Math.max(0L, Math.round((System.nanoTime() - this.startNs) / 1000000.0));
   }

   protected float cursorX() {
      return Mth.clamp((this.mx - this.fx0) / Math.max(1.0F, this.fx1 - this.fx0), 0.0F, 1.0F);
   }

   protected float cursorY() {
      return Mth.clamp((this.my - this.fy0) / Math.max(1.0F, this.fy1 - this.fy0), 0.0F, 1.0F);
   }

   protected boolean insideField() {
      return this.mx >= this.fx0 && this.mx <= this.fx1 && this.my >= this.fy0 && this.my <= this.fy1;
   }

   protected boolean leftHeld() {
      return this.heldButton() == 0;
   }

   protected void send(int var1, int var2) {
      FLPVNetwork.sendToServerSafe(new FLPVOreMineFinishC2SPacket(this.sessionId, var1, var2));
   }

   protected void sendEx(int var1, int var2, int var3, int var4, int var5, int[] var6) {
      FLPVNetwork.sendToServerSafe(new FLPVOreMineFinishC2SPacket(this.sessionId, var1, var2, var3, var4, var5, var6 == null ? new int[0] : var6));
   }

   protected boolean eventGap(int var1) {
      if (var1 - this.lastEventMs < 60) {
         return false;
      } else {
         this.lastEventMs = var1;
         return true;
      }
   }

   protected final void track(int var1, float var2, float var3, boolean var4) {
      if (!this.finished && this.startNs != 0L) {
         int var5 = Math.round(Mth.clamp(var2, 0.0F, 1.0F) * 1000.0F);
         int var6 = Math.round(Mth.clamp(var3, 0.0F, 1.0F) * 1000.0F);
         var1 = Math.max(var1, this.lastSampleMs);
         boolean var7 = Math.abs(var5 - this.lastX) + Math.abs(var6 - this.lastY) >= 4;
         boolean var8 = var4 != this.lastDown;
         boolean var9 = this.lastX == -1000;
         if (var9 || var8 || var1 - this.lastSampleMs >= 30 && var7 || var1 - this.lastSampleMs >= 250) {
            this.pending[this.pendingN++] = var1 - this.lastSampleMs;
            this.pending[this.pendingN++] = FLPVMiningGames.packSample(var4, var5, var6);
            this.lastSampleMs = var1;
            this.lastX = var5;
            this.lastY = var6;
            this.lastDown = var4;
            if (this.pendingN >= this.pending.length) {
               this.flushTrace();
            }
         }

         if (this.pendingN > 0 && (var8 || this.pendingN >= 16 || var1 - this.lastFlushMs >= 250)) {
            this.flushTrace();
         }
      }
   }

   protected final void flushTrace() {
      if (this.pendingN != 0) {
         this.sendEx(7, this.lastSampleMs, 0, 0, 0, Arrays.copyOf(this.pending, this.pendingN));
         this.pendingN = 0;
         this.lastFlushMs = this.lastSampleMs;
         if (this.samplesAreEvents()) {
            this.sentEvents++;
         }
      }
   }

   public void gameState(int var1, int var2, int var3, int var4, int var5, int var6, int var7, float[] var8) {
      if (var1 == this.sessionId && (!this.finished || this.verdict < 0)) {
         if (var2 != 0) {
            this.good = var4;
            this.miss = var5;
            this.reward = var7;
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
         } else {
            if (var8 != null && var8.length > 0) {
               this.onData(var8);
            }

            if (this.takesScore(var3)) {
               if (var5 > this.miss) {
                  this.soundMiss();
                  this.flash(false, 280L);
               }

               this.good = var4;
               this.miss = var5;
            }

            this.lockUntilMs = Math.max(this.lockUntilMs, var6);
         }
      }
   }

   protected void soundHit() {
      Minecraft var1 = Minecraft.getInstance();
      if (var1.player != null) {
         var1.player.playSound(SoundEvents.STONE_BREAK, 0.7F, 0.9F + 0.05F * Math.min(this.good, 10));
         var1.player.playSound(SoundEvents.ANVIL_PLACE, 0.18F, 1.7F);
      }
   }

   protected void soundMiss() {
      Minecraft var1 = Minecraft.getInstance();
      if (var1.player != null) {
         var1.player.playSound((SoundEvent)SoundEvents.NOTE_BLOCK_BASS.get(), 0.5F, 0.6F);
      }
   }

   protected void flash(boolean var1, long var2) {
      this.flashGood = var1;
      this.flashUntilNs = System.nanoTime() + var2 * 1000000L;
   }

   protected void burstAt(float var1, float var2) {
      for (int var3 = 0; var3 < 14; var3++) {
         double var4 = this.rng.nextDouble() * Math.PI * 2.0;
         float var6 = 60.0F + this.rng.nextFloat() * 170.0F;
         this.debris
            .add(
               new float[]{
                  (float)Math.cos(var4) * var6,
                  (float)Math.sin(var4) * var6 - 70.0F,
                  0.6F + this.rng.nextFloat() * 0.4F,
                  3.0F + this.rng.nextFloat() * 4.0F,
                  var1,
                  var2
               }
            );
      }
   }

   private void drawDebris() {
      int var1 = this.blockId.contains("diamond")
         ? -10492960
         : (this.blockId.contains("gold") ? -1523382 : (this.blockId.contains("iron") ? -3292236 : -13489373));

      for (int var2 = this.debris.size() - 1; var2 >= 0; var2--) {
         float[] var3 = this.debris.get(var2);
         var3[2] -= this.dt * 1.4F;
         if (var3[2] <= 0.0F) {
            this.debris.remove(var2);
         } else {
            var3[0] *= 1.0F - this.dt * 0.8F;
            var3[1] += 420.0F * this.dt;
            var3[4] += var3[0] * this.dt;
            var3[5] += var3[1] * this.dt;
            int var4 = Math.min(255, (int)(var3[2] * 330.0F));
            float var5 = var3[3];
            this.fill(var3[4] - var5 / 2.0F, var3[5] - var5 / 2.0F, var3[4] + var5 / 2.0F, var3[5] + var5 / 2.0F, var4 << 24 | var1 & 16777215);
         }
      }
   }

   @Override
   public boolean mouseClicked(double var1, double var3, int var5) {
      boolean var6 = super.mouseClicked(var1, var3, var5);
      if (var5 == 0
         && !this.inTransition()
         && !this.finished
         && this.startNs != 0L
         && (!(this.mx >= this.cancelRect[0]) || !(this.mx <= this.cancelRect[2]) || !(this.my >= this.cancelRect[1]) || !(this.my <= this.cancelRect[3]))) {
         this.onPress(this.mx, this.my);
      }

      return var6;
   }

   protected void endGame() {
      if (!this.finished) {
         this.flushTrace();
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

   protected void panel(float var1, float var2, float var3, float var4, int var5, int var6) {
      this.plate(var1, var2, var3, var4, 3, var6, var5, mix(var5, -1, 0.06F), mix(var5, -16777216, 0.25F), false);
   }

   protected final void drawFace(float var1, float var2, float var3, float var4, boolean var5) {
      this.panel(var1, var2, var3, var4, -15001581, var5 ? (this.flashGood ? -11744401 : -38050) : -12437202);
      int var6 = ItemIcons.texture(this.blockId, "");
      float var7 = 44.0F;
      if (var6 != 0) {
         this.texId(var6, var1 + var7, var2 + var7, var3 - var7, var4 - var7, 1442840575);
      }

      float[][] var8 = new float[][]{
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
      int var9 = Math.round(var8.length * this.crackProgress());
      float var10 = var3 - var1;

      for (int var11 = 0; var11 < Math.min(var9, var8.length); var11++) {
         float[] var12 = var8[var11];
         this.line(var1 + var12[0] * var10, var2 + var12[1] * var10, var1 + var12[2] * var10, var2 + var12[3] * var10, 3.0F, -1879048192);
      }
   }

   @Override
   protected final void draw() {
      this.baseLayer();
      if (this.startNs == 0L && !this.inTransition()) {
         this.startNs = System.nanoTime();
         this.send(0, 0);
         this.begin();
      }

      float var1 = this.elapsedMs();
      if (!this.finished && this.startNs != 0L && var1 >= this.durationMs) {
         this.endGame();
         this.send(3, this.clockMs());
      }

      long var2 = System.nanoTime() - this.finishedAtNs;
      if (!this.finished || this.cancelled || (this.verdict < 0 || var2 <= 1500000000L) && var2 <= 4000000000L) {
         long var4 = System.nanoTime();
         boolean var6 = var4 < this.flashUntilNs;
         int var7 = this.clockMs();
         this.fill(0.0F, 0.0F, this.W, this.H, -804319989);
         float var8 = Math.min(this.W - 80.0F, 920.0F);
         float var9 = Math.min(this.H - 50.0F, 560.0F);
         float var10 = (this.W - var8) / 2.0F;
         float var11 = (this.H - var9) / 2.0F;
         float var12 = var10 + var8;
         float var13 = var11 + var9;
         this.panel(var10, var11, var12, var13, -15001837, var6 ? (this.flashGood ? -11744401 : -38050) : -12437202);
         this.panel(var10 + 10.0F, var11 + 10.0F, var12 - 10.0F, var11 + 82.0F, -14343910, -12437202);
         this.textMid(this.gameName(), var10 + 32.0F, var11 + 30.0F, 22.0F, -1, 0);
         this.textMid(this.title.toUpperCase(Locale.ROOT), var10 + 32.0F, var11 + 61.0F, 18.0F, -998837, 0);
         float var14 = Mth.clamp(1.0F - var1 / this.durationMs, 0.0F, 1.0F);
         int var15 = (int)Math.max(0.0, Math.ceil((this.durationMs - var1) / 1000.0F));
         int var16 = var14 > 0.25F ? -998837 : -38050;
         this.panel(var12 - 190.0F, var11 + 22.0F, var12 - 24.0F, var11 + 70.0F, -13620959, var16);
         this.textMid(this.finished ? "—" : var15 + " с", (var12 - 190.0F + var12 - 24.0F) / 2.0F, var11 + 46.0F, 24.0F, var16, 1);
         float var17 = Math.min(var9 - 196.0F, 364.0F);
         this.fx0 = var10 + 32.0F;
         this.fy0 = var11 + 104.0F;
         this.fx1 = this.fx0 + var17;
         this.fy1 = this.fy0 + var17;
         if (!this.finished && this.startNs != 0L) {
            this.tick(var7);
         }

         this.drawField(this.fx0, this.fy0, this.fx1, this.fy1, var7);
         this.drawDebris();
         float var18 = this.fx1 + 30.0F;
         float var19 = var12 - 32.0F;
         float var20 = var19 - var18;
         float var21 = var11 + 112.0F;

         for (String var25 : this.rules()) {
            for (String var27 : this.wrap(var25, 13.0F, var20)) {
               this.textMid(var27, var18, var21, 13.0F, -6385282, 0);
               var21 += 19.0F;
            }

            var21 += 6.0F;
         }

         float var33 = Math.max(var21 + 14.0F, var11 + 250.0F);
         this.textMid(this.counterLabel(), var18, var33, 13.0F, -6385282, 0);
         this.textMid(this.pipsOn() + " / " + this.pipsTotal(), var19, var33, 20.0F, -998837, 2);
         int var34 = Math.max(1, this.pipsTotal());
         float var35 = 5.0F;
         float var36 = Math.min(34.0F, (var20 - (var34 - 1) * var35) / var34);
         float var37 = var18 + (var20 - (var34 * var36 + (var34 - 1) * var35)) / 2.0F;

         for (int var38 = 0; var38 < var34; var38++) {
            float var28 = var37 + var38 * (var36 + var35);
            boolean var29 = var38 < this.pipsOn();
            this.plate(
               var28,
               var33 + 18.0F,
               var28 + var36,
               var33 + 18.0F + 22.0F,
               1,
               var29 ? -998837 : -12437202,
               var29 ? mix(-998837, -16777216, 0.15F) : -13620959,
               mix(var29 ? -998837 : -13620959, -1, 0.12F),
               mix(var29 ? -998837 : -13620959, -16777216, 0.25F),
               false
            );
         }

         this.textMid("ПРОМАХОВ: " + this.miss, var18, var33 + 60.0F, 13.0F, this.miss > 0 ? -38050 : -10858689, 0);
         if (this.bonus > 1) {
            boolean var39 = this.miss == 0;
            float var41 = var33 + 84.0F;
            this.plate(
               var18,
               var41,
               var19,
               var41 + 40.0F,
               2,
               var39 ? -11744401 : -12437202,
               var39 ? mix(-11744401, -16777216, 0.72F) : -13620959,
               mix(var39 ? -11744401 : -13620959, -1, 0.1F),
               mix(var39 ? -11744401 : -13620959, -16777216, 0.25F),
               false
            );
            this.textMid(
               var39 ? "БЕЗ ПРОМАХОВ: ×" + this.bonus : "ПРОМАХ — БОНУС ×" + this.bonus + " ПОТЕРЯН",
               (var18 + var19) / 2.0F,
               var41 + 20.0F,
               14.0F,
               var39 ? -11744401 : -6385282,
               1
            );
         }

         float var40 = var13 - 78.0F;
         this.fill(var10 + 32.0F, var40, var12 - 32.0F, var40 + 8.0F, -15001581);
         this.fill(var10 + 32.0F, var40, var10 + 32.0F + (var8 - 64.0F) * var14, var40 + 8.0F, var16);
         this.textMid(this.hint() + "   ·   ESC — отмена", var10 + 32.0F, var13 - 31.0F, 12.0F, -6385282, 0);
         if (this.finished && !this.cancelled) {
            boolean var42 = this.verdict < 0;
            boolean var44 = this.success();
            int var30 = var42 ? -998837 : (var44 ? -11744401 : -38050);
            this.fill(var10 + 10.0F, var11 + var9 / 2.0F - 60.0F, var12 - 10.0F, var11 + var9 / 2.0F + 60.0F, -301003509);
            this.fill(var10 + 10.0F, var11 + var9 / 2.0F - 60.0F, var12 - 10.0F, var11 + var9 / 2.0F - 58.0F, var30);
            this.fill(var10 + 10.0F, var11 + var9 / 2.0F + 58.0F, var12 - 10.0F, var11 + var9 / 2.0F + 60.0F, var30);
            this.textMid(
               var42 ? "ПРОВЕРКА..." : (var44 ? "ДОБЫТО!" : (this.verdict == 3 ? "НЕ ЗАСЧИТАНО" : "НЕУДАЧНО")),
               (var10 + var12) / 2.0F,
               var11 + var9 / 2.0F - 14.0F,
               34.0F,
               var30,
               1
            );
            int var31 = Math.max(1, this.reward);
            this.textMid(
               var42
                  ? ""
                  : (
                     var44
                        ? "+" + var31 + " " + this.title.toLowerCase(Locale.ROOT) + (var31 > 1 ? " — БЕЗ ПРОМАХОВ ×" + var31 : "") + " — продайте в шахте"
                        : (this.verdict == 3 ? "Действия пришли не вовремя" : "Время вышло, игра не пройдена")
                  ),
               (var10 + var12) / 2.0F,
               var11 + var9 / 2.0F + 26.0F,
               15.0F,
               -1,
               1
            );
         }

         float var43 = var12 - 150.0F;
         float var45 = var12 - 30.0F;
         float var46 = var13 - 48.0F;
         float var47 = var13 - 14.0F;
         this.cancelRect[0] = var43;
         this.cancelRect[1] = var46;
         this.cancelRect[2] = var45;
         this.cancelRect[3] = var47;
         if (!this.finished) {
            boolean var32 = this.over(var43, var46, var45, var47);
            this.click(var43, var46, var45, var47, () -> {
               this.backInApp();
               this.closeApp();
            });
            this.plate(
               var43,
               var46,
               var45,
               var47,
               2,
               -12437202,
               var32 ? mix(-13620959, -38050, 0.35F) : -13620959,
               mix(-13620959, -1, 0.1F),
               mix(-13620959, -16777216, 0.2F),
               false
            );
            this.textMid("ОТМЕНА", (var43 + var45) / 2.0F, (var46 + var47) / 2.0F, 12.0F, var32 ? -1 : -6385282, 1);
            this.mark("cancel", var43, var46, var45, var47);
         }
      } else {
         this.closeApp();
      }
   }
}
