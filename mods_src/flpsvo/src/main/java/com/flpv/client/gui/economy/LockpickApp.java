package com.flpv.client.gui.economy;

import com.flpv.client.hud.FLPVUgonkaClient;
import com.flpv.client.kpk.AppWindow;
import com.flpv.client.kpk.app.AppsClient;
import com.flpv.ugon.FLPVLockpickGame;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import org.lwjgl.glfw.GLFW;

public final class LockpickApp extends AppWindow {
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
   private static final int STEEL = -4668465;
   private static final int STEEL_DARK = -9470838;
   private static final int BRASS = -3892658;
   private static final int BRASS_DARK = -8758228;
   private static final int HOUSING = -13883617;
   private static final int PLUG = -13818080;
   private static final long FLASH_MS = 320L;
   private static final long END_CLOSE_MS = 1500L;
   private static final long VERDICT_WAIT_MS = 4000L;
   private static final int TURN_DELAY_MS = 150;
   private final LockpickApp.Start start;
   private final FLPVLockpickGame.Params params;
   private int pin;
   private double pinStartMs;
   private int slips;
   private float curCenter;
   private double curStartPhase;
   private boolean pendingPin;
   private LockpickApp.Phase phase = LockpickApp.Phase.PINS;
   private long startNanos;
   private long phaseAtMs;
   private long flashAtMs = -10000L;
   private boolean flashGood;
   private boolean sent;
   private boolean verdict;
   private boolean voided;
   private int lastSentMs;
   private int sentCount;
   private int doneAtMs = -1;
   private int turnStart = -1;
   private float turnShown;
   private boolean spaceWasDown;
   private Boolean holdForTests;
   private float carCheck;
   private boolean seenLocked;
   private float lockX0;
   private float lockY0;
   private float lockX1;
   private float lockY1;
   private float cancelX0 = -1.0F;
   private float cancelY0;
   private float cancelX1;
   private float cancelY1;

   public LockpickApp(Runnable var1, LockpickApp.Start var2) {
      super(var1);
      this.start = var2;
      this.params = var2.params();
      this.curCenter = var2.center0();
      this.curStartPhase = var2.startPhase0();
   }

   private static long nowMs() {
      return System.currentTimeMillis();
   }

   private double elapsedMs() {
      return this.startNanos == 0L ? 0.0 : (System.nanoTime() - this.startNanos) / 1000000.0;
   }

   private int clockMs() {
      return (int)Math.max(0L, Math.round(this.elapsedMs()));
   }

   private void sendOp(int var1, int var2) {
      int var3 = this.start.sessionId();
      AppsClient.send("ugon", var1, var2x -> {
         var2x.writeVarInt(var3);
         var2x.writeVarInt(Math.max(0, var2));
      });
   }

   public LockpickApp.Phase phase() {
      return this.phase;
   }

   public int pin() {
      return this.pin;
   }

   public int slips() {
      return this.slips;
   }

   public boolean resultSent() {
      return this.sent;
   }

   public boolean markerInSweet() {
      return this.phase == LockpickApp.Phase.PINS
         && this.startNanos != 0L
         && !this.pendingPin
         && FLPVLockpickGame.inSweet(this.params, this.pin, this.curCenter, this.curStartPhase, this.pinStartMs, this.elapsedMs());
   }

   public void holdForTests(Boolean var1) {
      this.holdForTests = var1;
   }

   public void pressNow() {
      if (this.phase == LockpickApp.Phase.PINS && this.startNanos != 0L && !this.pendingPin && !this.sent) {
         int var1 = this.clockMs();
         if (var1 - this.lastSentMs >= 120) {
            if (this.sentCount < 64) {
               this.lastSentMs = var1;
               this.sentCount++;
               this.sendOp(4, var1);
               boolean var2 = FLPVLockpickGame.inSweet(this.params, this.pin, this.curCenter, this.curStartPhase, this.pinStartMs, var1);
               this.flashAtMs = nowMs();
               this.flashGood = var2;
               if (var2) {
                  this.pin++;
                  this.pinStartMs = var1;
                  this.sound((SoundEvent)SoundEvents.NOTE_BLOCK_HAT.get(), 0.8F, 1.2F + 0.1F * this.pin);
                  if (this.pin >= this.params.pins()) {
                     this.phase = LockpickApp.Phase.TURN;
                     this.doneAtMs = var1;
                     this.phaseAtMs = nowMs();
                     this.sound(SoundEvents.CHAIN_PLACE, 0.7F, 1.5F);
                  } else {
                     this.pendingPin = true;
                  }
               } else {
                  this.slips++;
                  this.pinStartMs = var1;
                  this.sound((SoundEvent)SoundEvents.NOTE_BLOCK_BASS.get(), 0.8F, 0.6F);
                  if (this.slips >= this.params.slips()) {
                     this.phase = LockpickApp.Phase.LOST;
                     this.phaseAtMs = nowMs();
                     this.sound(SoundEvents.ITEM_BREAK, 0.6F, 1.6F);
                  }
               }
            }
         }
      }
   }

   public void serverState(int var1, int var2, int var3, int var4, int var5, int var6, float var7, double var8) {
      if (var1 == this.start.sessionId() && !this.verdict) {
         boolean var10 = var2 == 2 || var2 == 3 || var2 == 4;
         if (var10 || var3 >= this.sentCount) {
            this.pin = var4;
            this.slips = var5;
            this.pinStartMs = var6;
            this.curCenter = var7;
            this.curStartPhase = var8;
            this.pendingPin = false;
            if (var10) {
               this.verdict = true;
               this.voided = var2 == 4;
               this.sent = true;
               LockpickApp.Phase var11 = var2 == 2 ? LockpickApp.Phase.WON : LockpickApp.Phase.LOST;
               if (this.phase != var11) {
                  this.phase = var11;
                  this.phaseAtMs = nowMs();
                  if (var11 == LockpickApp.Phase.LOST) {
                     this.sound(SoundEvents.ITEM_BREAK, 0.6F, 1.6F);
                  }
               }
            } else if (var2 == 1 && this.phase == LockpickApp.Phase.PINS) {
               this.phase = LockpickApp.Phase.TURN;
               this.doneAtMs = var6;
               this.phaseAtMs = nowMs();
            } else if (var2 == 0 && this.phase == LockpickApp.Phase.TURN) {
               this.phase = LockpickApp.Phase.PINS;
               this.turnStart = -1;
            }
         }
      }
   }

   private void sound(SoundEvent var1, float var2, float var3) {
      Minecraft var4 = Minecraft.getInstance();
      if (var4.player != null) {
         var4.player.playSound(var1, var2, var3);
      }
   }

   private boolean overCancel() {
      return this.cancelX0 >= 0.0F && this.mx >= this.cancelX0 && this.mx < this.cancelX1 && this.my >= this.cancelY0 && this.my < this.cancelY1;
   }

   private boolean holding() {
      if (this.holdForTests != null) {
         return this.holdForTests;
      } else {
         long var1 = Minecraft.getInstance().getWindow().getWindow();
         boolean var3 = InputConstants.isKeyDown(var1, 32);
         boolean var4 = GLFW.glfwGetMouseButton(var1, 0) == 1 && !this.overCancel();
         return var3 || var4;
      }
   }

   @Override
   public boolean keyPressed(int var1, int var2, int var3) {
      if (var1 == 32) {
         if (!this.spaceWasDown) {
            this.pressNow();
         }

         this.spaceWasDown = true;
         return true;
      } else {
         return super.keyPressed(var1, var2, var3);
      }
   }

   @Override
   public boolean mouseClicked(double var1, double var3, int var5) {
      boolean var6 = super.mouseClicked(var1, var3, var5);
      if (var5 == 0
         && this.phase == LockpickApp.Phase.PINS
         && this.mx >= this.lockX0
         && this.mx < this.lockX1
         && this.my >= this.lockY0
         && this.my < this.lockY1) {
         this.pressNow();
      }

      return var6;
   }

   private void cancel() {
      if (!this.sent) {
         this.sent = true;
         this.sendOp(2, this.clockMs());
      }
   }

   @Override
   protected boolean backInApp() {
      this.cancel();
      return false;
   }

   @Override
   protected void onClosed() {
      if (this.phase == LockpickApp.Phase.PINS || this.phase == LockpickApp.Phase.TURN) {
         this.cancel();
      }
   }

   @Override
   protected void update(float var1) {
      Minecraft var2 = Minecraft.getInstance();
      this.carCheck += var1;
      if (this.carCheck >= 0.5F && var2.level != null && (this.phase == LockpickApp.Phase.PINS || this.phase == LockpickApp.Phase.TURN)) {
         this.carCheck = 0.0F;
         Entity var3 = var2.level.getEntity(this.start.entityId());
         boolean var4 = FLPVUgonkaClient.isLocked(this.start.entityId());
         this.seenLocked |= var4;
         if (var3 == null || !var3.isAlive() || this.seenLocked && !var4) {
            this.cancel();
            var2.setScreen(null);
            return;
         }
      }

      boolean var8 = this.startNanos != 0L && this.holding();
      if (this.phase == LockpickApp.Phase.TURN && !this.sent) {
         double var9 = this.elapsedMs();
         if (var8 && var9 >= this.doneAtMs + 150) {
            if (this.turnStart < 0) {
               this.turnStart = (int)Math.round(var9);
               this.sentCount++;
               this.sendOp(5, this.turnStart);
            }

            float var6 = (float)((var9 - this.turnStart) / Math.max(1, this.params.turnMs()));
            this.turnShown = Math.min(1.0F, var6);
            if (var6 >= 1.0F) {
               int var7 = (int)Math.round(var9);
               this.sentCount++;
               this.sent = true;
               this.sendOp(6, var7);
               this.phase = LockpickApp.Phase.WON;
               this.phaseAtMs = nowMs();
               this.sound(SoundEvents.IRON_DOOR_OPEN, 0.7F, 1.4F);
               this.sound(SoundEvents.PLAYER_LEVELUP, 0.5F, 1.3F);
            }
         } else {
            this.turnStart = -1;
            this.turnShown = Math.max(0.0F, this.turnShown - var1 * 4.0F);
         }
      }

      if (this.holdForTests == null) {
         long var10 = var2.getWindow().getWindow();
         this.spaceWasDown = InputConstants.isKeyDown(var10, 32);
      } else {
         this.spaceWasDown = false;
      }
   }

   private void panel(float var1, float var2, float var3, float var4, int var5, int var6) {
      this.plate(var1, var2, var3, var4, 3, var6, var5, mix(var5, -1, 0.06F), mix(var5, -16777216, 0.25F), false);
   }

   @Override
   protected void draw() {
      this.baseLayer();
      if (this.startNanos == 0L && !this.inTransition()) {
         this.startNanos = System.nanoTime();
         this.lastSentMs = 0;
         this.sendOp(3, 0);
      }

      long var1 = nowMs();
      if (this.phase != LockpickApp.Phase.WON && this.phase != LockpickApp.Phase.LOST
         || (!this.verdict || var1 - this.phaseAtMs < 1500L) && var1 - this.phaseAtMs < 4000L) {
         boolean var3 = var1 - this.flashAtMs < 320L;
         this.fill(0.0F, 0.0F, this.W, this.H, -804319989);
         float var4 = Math.min(this.W - 60.0F, 920.0F);
         float var5 = Math.min(this.H - 40.0F, 600.0F);
         float var6 = (this.W - var4) / 2.0F;
         float var7 = (this.H - var5) / 2.0F;
         float var8 = var6 + var4;
         float var9 = var7 + var5;
         this.panel(var6, var7, var8, var9, -15001837, var3 ? (this.flashGood ? -11744401 : -38050) : -12437202);
         this.panel(var6 + 10.0F, var7 + 10.0F, var8 - 10.0F, var7 + 78.0F, -14343910, -12437202);
         this.textMid("ВЗЛОМ ЗАМКА", var6 + 32.0F, var7 + 30.0F, 22.0F, -1, 0);
         String var10 = (this.start.title() != null && !this.start.title().isBlank() ? this.start.title().toUpperCase(Locale.ROOT) : "МАШИНА")
            + " · СИГНАЛИЗАЦИЯ СРАБОТАЕТ ПРИ ВСКРЫТИИ";
         this.textMid(this.fit(var10, 14.0F, var4 - 280.0F), var6 + 32.0F, var7 + 59.0F, 14.0F, -998837, 0);

         String var11 = switch (this.phase) {
            case PINS -> "ПИН " + Math.min(this.pin + 1, this.params.pins()) + " / " + this.params.pins();
            case TURN -> "ПРОКРУТ";
            case WON -> "ОТКРЫТО";
            case LOST -> this.voided ? "НЕ ЗАСЧИТАНО" : "СОРВАНО";
         };
         int var12 = this.phase == LockpickApp.Phase.WON ? -11744401 : (this.phase == LockpickApp.Phase.LOST ? -38050 : -998837);
         this.panel(var8 - 200.0F, var7 + 20.0F, var8 - 24.0F, var7 + 68.0F, -13620959, var12);
         this.textMid(var11, (var8 - 200.0F + var8 - 24.0F) / 2.0F, var7 + 44.0F, 18.0F, var12, 1);
         float var13 = var6 + 34.0F;
         float var14 = var6 + 34.0F + Math.min(430.0F, var4 * 0.48F);
         float var15 = var7 + 104.0F;
         float var16 = var9 - 150.0F;
         this.lockX0 = var13;
         this.lockY0 = var15;
         this.lockX1 = var14;
         this.lockY1 = var16;
         this.drawLock(var13, var15, var14, var16, var3);
         float var17 = var8 - 24.0F;
         float var18 = var17 - 200.0F;
         float var19 = (var14 + var18) / 2.0F;
         if (this.phase != LockpickApp.Phase.PINS && this.phase != LockpickApp.Phase.LOST) {
            this.drawCylinder(var19, (var15 + var16) / 2.0F, Math.min(80.0F, (var18 - var14) / 2.0F - 16.0F));
         } else {
            this.drawDecoder(var19, var15, var16, var3);
         }

         this.panel(var18, var15, var17, var15 + 230.0F, -13620959, -12437202);
         this.textMid("КАК ВСКРЫВАТЬ", var18 + 16.0F, var15 + 24.0F, 13.0F, -6385282, 0);
         String[] var20 = new String[]{
            "ПРОБЕЛ — когда метка",
            "в золотой полосе:",
            "пин встаёт на место.",
            "Мимо — натяжение",
            "срывается, пин падает.",
            "Все пины — держите",
            "ПРОБЕЛ: прокрут 90°.",
            "ESC — отмена."
         };

         for (int var21 = 0; var21 < var20.length; var21++) {
            this.textMid(var20[var21], var18 + 16.0F, var15 + 52.0F + var21 * 21, 12.0F, var21 < 3 ? -1 : (var21 >= 5 && var21 < 7 ? -998837 : -6385282), 0);
         }

         float var32 = var13;
         float var23 = var16 + 16.0F;
         float var24 = var16 + 86.0F;
         this.panel(var13, var23, var14, var24, -13620959, -12437202);
         this.textMid("НАТЯЖЕНИЕ", var13 + 16.0F, var23 + 22.0F, 13.0F, -6385282, 0);

         for (int var25 = 0; var25 < this.params.slips(); var25++) {
            float var26 = var32 + 16.0F + var25 * 30;
            boolean var27 = var25 < this.params.slips() - this.slips;
            this.plate(
               var26,
               var23 + 38.0F,
               var26 + 22.0F,
               var23 + 58.0F,
               1,
               var27 ? -998837 : -12437202,
               var27 ? mix(-998837, -16777216, 0.2F) : -15001581,
               mix(var27 ? -998837 : -15001581, -1, 0.14F),
               mix(var27 ? -998837 : -15001581, -16777216, 0.25F),
               false
            );
         }

         this.textMid("ПИНЫ", var32 + 118.0F, var23 + 22.0F, 13.0F, -6385282, 0);

         for (int var33 = 0; var33 < this.params.pins(); var33++) {
            float var35 = var32 + 118.0F + var33 * 26;
            this.fill(
               var35,
               var23 + 40.0F,
               var35 + 20.0F,
               var23 + 56.0F,
               var33 < this.pin ? -11744401 : (var33 == this.pin && this.phase == LockpickApp.Phase.PINS ? mix(-12437202, -998837, 0.5F) : -12437202)
            );
         }
         String var34 = switch (this.phase) {
            case PINS -> this.markerInSweet() ? "СЕЙЧАС!" : "ЖДИТЕ ПОЛОСУ";
            case TURN -> this.turnStart >= 0 ? "ДЕРЖИТЕ..." : "ДЕРЖИТЕ ПРОБЕЛ";
            case WON -> this.verdict ? "ЗАМОК ОТКРЫТ" : "ПРОВЕРКА...";
            case LOST -> this.voided ? "НЕ ЗАСЧИТАНО" : "НАТЯЖЕНИЕ СОРВАНО";
         };
         int var36 = this.phase == LockpickApp.Phase.WON
            ? -11744401
            : (this.phase == LockpickApp.Phase.LOST ? -38050 : (this.phase == LockpickApp.Phase.PINS && !this.markerInSweet() ? -10858689 : -998837));
         this.textMid(
            this.fit(var34, 14.0F, Math.max(60.0F, var14 - var32 - 118.0F - this.params.pins() * 26 - 28.0F)), var14 - 16.0F, var23 + 48.0F, 14.0F, var36, 2
         );
         this.textMid(
            this.phase == LockpickApp.Phase.TURN
               ? "ДЕРЖИТЕ ПРОБЕЛ (ИЛИ ЛКМ) — ПРОВЕРНУТЬ ЦИЛИНДР   ·   ESC — отмена"
               : "ПРОБЕЛ / ЛКМ ПО ЗАМКУ — поставить пин   ·   ESC — отмена",
            (var6 + var8) / 2.0F,
            var9 - 26.0F,
            12.0F,
            -6385282,
            1
         );
         if (this.phase != LockpickApp.Phase.PINS && this.phase != LockpickApp.Phase.TURN) {
            this.cancelX0 = -1.0F;
         } else {
            float var37 = var8 - 150.0F;
            float var28 = var8 - 24.0F;
            float var29 = var9 - 52.0F;
            float var30 = var9 - 14.0F;
            this.cancelX0 = var37;
            this.cancelY0 = var29;
            this.cancelX1 = var28;
            this.cancelY1 = var30;
            boolean var31 = this.over(var37, var29, var28, var30);
            this.click(var37, var29, var28, var30, () -> {
               this.cancel();
               this.closeApp();
            });
            this.plate(
               var37,
               var29,
               var28,
               var30,
               2,
               -12437202,
               var31 ? mix(-13620959, -38050, 0.35F) : -13620959,
               mix(-13620959, -1, 0.1F),
               mix(-13620959, -16777216, 0.2F),
               false
            );
            this.textMid("ОТМЕНА", (var37 + var28) / 2.0F, (var29 + var30) / 2.0F, 12.0F, var31 ? -1 : -6385282, 1);
            this.mark("cancel", var37, var29, var28, var30);
         }
      } else {
         this.closeApp();
      }
   }

   private float markerNow() {
      if (this.phase == LockpickApp.Phase.PINS && this.startNanos != 0L) {
         return this.pendingPin ? 0.0F : FLPVLockpickGame.marker(this.params, this.pin, this.curStartPhase, this.pinStartMs, this.elapsedMs());
      } else {
         return 0.0F;
      }
   }

   private void drawLock(float var1, float var2, float var3, float var4, boolean var5) {
      float var6 = var4 - var2;
      float var7 = var2 + var6 * 0.46F;
      float var8 = var4 - var6 * 0.17F;
      float var9 = var4 - var6 * 0.05F;
      this.plate(var1, var2, var3, var7, 2, -12437202, -13883617, mix(-13883617, -1, 0.06F), mix(-13883617, -16777216, 0.25F), false);
      float var10 = this.phase != LockpickApp.Phase.TURN && this.phase != LockpickApp.Phase.WON
         ? 0.0F
         : (this.phase == LockpickApp.Phase.WON ? 1.0F : this.turnShown) * 6.0F;
      this.plate(var1 + var10, var7, var3 + var10, var4, 2, -12437202, -13818080, mix(-13818080, -1, 0.08F), mix(-13818080, -16777216, 0.25F), false);
      this.line(var1, var7, var3, var7, 2.0F, this.phase == LockpickApp.Phase.WON ? -11744401 : mix(-998837, -16777216, 0.3F));
      this.fill(var1 + 6.0F + var10, var8, var3 - 6.0F + var10, var9, -15462130);
      int var12 = this.params.pins();
      float var13 = (var3 - var1) / (var12 + 1);
      float var14 = Math.min(24.0F, var13 * 0.5F);
      float var15 = var6 * 0.3F;
      float var16 = var6 * 0.2F;
      float var17 = var6 * 0.22F;
      float var18 = this.markerNow();

      for (int var19 = 0; var19 < var12; var19++) {
         float var20 = var1 + var13 * (var19 + 1);
         float var21 = var2 + 8.0F;
         this.fill(var20 - var14 / 2.0F - 3.0F, var21, var20 + var14 / 2.0F + 3.0F, var8, -15001837);
         boolean var24 = var19 < this.pin || this.phase == LockpickApp.Phase.TURN || this.phase == LockpickApp.Phase.WON;
         boolean var25 = var19 == this.pin && this.phase == LockpickApp.Phase.PINS && !this.pendingPin;
         float var23;
         if (var24) {
            var23 = var7;
         } else if (var25) {
            float var26 = this.curCenter;
            var23 = var7 + (var26 - var18) * var15 * 1.6F;
         } else {
            var23 = var7 + var15 * 0.55F;
         }

         var23 = Math.max(var2 + 8.0F + var16 + 6.0F, Math.min(var8 - var17, var23));
         float var38 = var2 + 10.0F;
         float var27 = var23 - var16;
         byte var28 = 6;

         for (int var29 = 0; var29 < var28; var29++) {
            float var30 = var38 + (var27 - var38) * var29 / var28;
            float var31 = var38 + (var27 - var38) * (var29 + 1) / var28;
            this.line(var20 - var14 / 2.0F + 2.0F, var30, var20 + var14 / 2.0F - 2.0F, (var30 + var31) / 2.0F, 1.6F, -9470838);
            this.line(var20 + var14 / 2.0F - 2.0F, (var30 + var31) / 2.0F, var20 - var14 / 2.0F + 2.0F, var31, 1.6F, -9470838);
         }

         int var39 = var24 ? mix(-4668465, -11744401, 0.35F) : (var25 ? mix(-4668465, -1, 0.2F) : -4668465);
         this.plate(
            var20 - var14 / 2.0F,
            var23 - var16,
            var20 + var14 / 2.0F,
            var23 - 1.0F,
            1,
            -9470838,
            var39,
            mix(var39, -1, 0.2F),
            mix(var39, -16777216, 0.25F),
            false
         );
         int var40 = var24 ? mix(-3892658, -11744401, 0.35F) : -3892658;
         this.plate(
            var20 - var14 / 2.0F,
            var23 + 1.0F,
            var20 + var14 / 2.0F,
            var23 + var17,
            1,
            -8758228,
            var40,
            mix(var40, -1, 0.2F),
            mix(var40, -16777216, 0.25F),
            false
         );
         this.triangle(var20 - var14 / 2.0F, var23 + var17, var20 + var14 / 2.0F, var23 + var17, var20, var23 + var17 + var14 * 0.45F, var40);
         if (var25) {
            float var41 = var23 + var17 + var14 * 0.45F;
            float var32 = (var8 + var9) / 2.0F;
            this.line(var1 - 30.0F, var32, var20, var32, 4.0F, -4668465);
            this.line(var20, var32, var20, Math.min(var32, var41 + 2.0F), 3.0F, -4668465);
            this.outline(
               var20 - var14 / 2.0F - 4.0F, var2 + 4.0F, var20 + var14 / 2.0F + 4.0F, var9 + 2.0F, 2.0F, var5 ? (this.flashGood ? -11744401 : -38050) : -998837
            );
         }
      }

      if (this.phase != LockpickApp.Phase.PINS) {
         float var33 = (var8 + var9) / 2.0F;
         this.line(var1 - 30.0F, var33, var1 + var13 * var12, var33, 4.0F, -4668465);
      }

      float var34 = var1 - 6.0F;
      float var35 = var34 - 26.0F;
      float var36 = (var8 + var9) / 2.0F;
      this.plate(var35, var36 - 9.0F, var34, var36 + 9.0F, 1, -9470838, -4668465, mix(-4668465, -1, 0.2F), mix(-4668465, -16777216, 0.25F), false);
   }

   private void drawDecoder(float var1, float var2, float var3, boolean var4) {
      float var5 = 46.0F;
      float var6 = var1 - var5 / 2.0F;
      float var7 = var1 + var5 / 2.0F;
      float var8 = var2 + 20.0F;
      float var9 = var3 - 20.0F;
      this.panel(var6 - 14.0F, var2, var7 + 14.0F, var3, -13620959, -12437202);
      this.fill(var6, var8, var7, var9, -15001581);
      int var10 = Math.min(this.pin, this.params.pins() - 1);
      float var11 = this.curCenter;
      float var12 = FLPVLockpickGame.sweetWidth(this.params, var10);
      float var13 = var9 - var8;
      float var14 = var9 - (var11 + var12 / 2.0F) * var13;
      float var15 = var9 - (var11 - var12 / 2.0F) * var13;
      int var16 = var4 ? (this.flashGood ? -11744401 : -38050) : -998837;
      if (!this.pendingPin) {
         this.fill(var6, var14, var7, var15, mix(-15001581, var16, 0.55F));
         this.line(var6, var14, var7, var14, 2.0F, var16);
         this.line(var6, var15, var7, var15, 2.0F, var16);
      }

      for (int var17 = 1; var17 <= 6; var17++) {
         float var18 = var9 - var13 * (var17 - 0.5F) / 6.0F;
         this.textMid(String.valueOf(var17), var6 - 8.0F, var18, 10.0F, -10858689, 2);
         this.line(var7, var18, var7 + 6.0F, var18, 1.5F, -10858689);
      }

      if (this.phase == LockpickApp.Phase.PINS && !this.pendingPin) {
         float var21 = this.markerNow();
         float var22 = var9 - var21 * var13;
         boolean var19 = this.markerInSweet();
         int var20 = var19 ? -998837 : -1;
         this.line(var6 - 10.0F, var22, var7 + 10.0F, var22, 9.0F, mix(-15001581, var20, 0.3F));
         this.line(var6 - 10.0F, var22, var7 + 10.0F, var22, 4.0F, var20);
         this.triangle(var6 - 12.0F, var22 - 7.0F, var6 - 12.0F, var22 + 7.0F, var6 - 2.0F, var22, var20);
      }

      this.textMid("ДЕКОДЕР", var1, var2 + 10.0F, 10.0F, -6385282, 1);
   }

   private void drawCylinder(float var1, float var2, float var3) {
      float var4 = this.phase == LockpickApp.Phase.WON ? 1.0F : this.turnShown;
      this.circle(var1, var2, var3 + 10.0F, -12437202);
      this.circle(var1, var2, var3 + 7.0F, -15198959);
      if (var4 > 0.001F) {
         this.wedge(var1, var2, var3 + 7.0F, 0.0F, 90.0F * var4, mix(-15198959, -998837, 0.25F), this.phase == LockpickApp.Phase.WON ? -11744401 : -998837);
      }

      this.circle(var1, var2, var3, mix(-13818080, -3892658, 0.35F));
      this.circle(var1, var2, var3 * 0.82F, mix(-13818080, -3892658, 0.55F));
      double var5 = Math.toRadians(90.0 * var4);
      float var7 = (float)Math.sin(var5);
      float var8 = (float)Math.cos(var5);
      float var9 = var3 * 0.62F;
      this.line(var1 - var9 * var7, var2 + var9 * var8, var1 + var9 * var7, var2 - var9 * var8, 9.0F, -15462130);
      this.circle(var1, var2, 6.0F, -15462130);
      this.textMid(Math.round(90.0F * var4) + "°", var1, var2 + var3 + 30.0F, 16.0F, this.phase == LockpickApp.Phase.WON ? -11744401 : -998837, 1);
      this.textMid("ПРОКРУТ", var1, var2 - var3 - 30.0F, 12.0F, -6385282, 1);
   }

   public static enum Phase {
      PINS,
      TURN,
      WON,
      LOST;
   }

   public record Start(int sessionId, int entityId, FLPVLockpickGame.Params params, String title, float center0, double startPhase0) {
   }
}
