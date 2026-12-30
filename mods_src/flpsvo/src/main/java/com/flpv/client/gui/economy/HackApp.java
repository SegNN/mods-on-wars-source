package com.flpv.client.gui.economy;

import com.flpv.client.kpk.AppWindow;
import com.flpv.entity.FLPVCrateEntity;
import com.flpv.haul.FLPVHackGame;
import com.flpv.network.FLPVHackResultC2SPacket;
import com.flpv.network.FLPVHackStartS2CPacket;
import com.flpv.network.FLPVNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

public final class HackApp extends AppWindow {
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
   private static final long FLASH_MS = 320L;
   private static final long END_CLOSE_MS = 1500L;
   private static final long VERDICT_WAIT_MS = 4000L;
   private final int sessionId;
   private final int crateId;
   private final FLPVHackGame.Params params;
   private final boolean enemy;
   private int round;
   private double roundStartMs;
   private float zoneCenter;
   private float startAngle;
   private int direction;
   private boolean pendingRound;
   private int lives;
   private int misses;
   private HackApp.Phase phase = HackApp.Phase.PLAY;
   private long startNanos;
   private long phaseAtMs;
   private long flashAtMs = -10000L;
   private boolean flashGood;
   private boolean sent;
   private boolean verdict;
   private boolean voided;
   private int lastPressMs;
   private int sentCount;
   private int lastPress;
   private float frozenNeedle;
   private float crateCheck;

   public HackApp(Runnable var1, FLPVHackStartS2CPacket var2) {
      super(var1);
      this.sessionId = var2.sessionId();
      this.crateId = var2.crateId();
      this.params = new FLPVHackGame.Params(var2.rounds(), var2.lives(), var2.speed(), var2.startWidth(), var2.shrink(), var2.minWidth(), var2.growth());
      this.enemy = var2.enemy();
      this.lives = var2.lives();
      this.zoneCenter = var2.zoneCenter();
      this.startAngle = var2.startAngle();
      this.direction = var2.direction();
   }

   public int sessionId() {
      return this.sessionId;
   }

   private static long nowMs() {
      return System.currentTimeMillis();
   }

   private double elapsedMs() {
      return this.startNanos == 0L ? 0.0 : (System.nanoTime() - this.startNanos) / 1000000.0;
   }

   private void send(int var1, int var2) {
      FLPVNetwork.sendToServerSafe(new FLPVHackResultC2SPacket(this.sessionId, var1, var2));
   }

   private boolean inZoneAt(int var1, double var2) {
      return FLPVHackGame.inZone(this.params, var1, this.zoneCenter, this.startAngle, this.direction, this.roundStartMs, var2);
   }

   public boolean needleInZone() {
      return this.phase == HackApp.Phase.PLAY && this.startNanos != 0L && !this.pendingRound && this.inZoneAt(this.round, this.elapsedMs());
   }

   public int round() {
      return this.round;
   }

   public int rounds() {
      return this.params.rounds();
   }

   public int lives() {
      return this.lives;
   }

   public boolean finished() {
      return this.phase != HackApp.Phase.PLAY && this.verdict;
   }

   public boolean won() {
      return this.phase == HackApp.Phase.WON && this.verdict;
   }

   public boolean resultSent() {
      return this.sent;
   }

   public void pressNow() {
      if (this.phase == HackApp.Phase.PLAY && this.startNanos != 0L && !this.pendingRound && !this.sent) {
         int var1 = (int)Math.max(0L, Math.round(this.elapsedMs()));
         if (var1 - this.lastPressMs >= 120 && this.sentCount < 64) {
            this.lastPressMs = var1;
            this.lastPress = var1;
            this.sentCount++;
            this.send(1, var1);
            boolean var2 = this.inZoneAt(this.round, var1);
            this.frozenNeedle = FLPVHackGame.needleAngle(this.params, this.round, this.startAngle, this.direction, this.roundStartMs, var1);
            this.flashAtMs = nowMs();
            this.flashGood = var2;
            if (var2) {
               this.round++;
               this.roundStartMs = var1;
               this.sound((SoundEvent)SoundEvents.NOTE_BLOCK_CHIME.get(), 0.7F, 1.0F + 0.12F * this.round);
               if (this.round >= this.params.rounds()) {
                  this.phase = HackApp.Phase.WON;
                  this.phaseAtMs = nowMs();
                  this.sound(SoundEvents.PLAYER_LEVELUP, 0.6F, 1.3F);
               } else {
                  this.pendingRound = true;
               }
            } else {
               this.misses++;
               this.lives--;
               this.sound((SoundEvent)SoundEvents.NOTE_BLOCK_BASS.get(), 0.8F, 0.6F);
               if (this.lives <= 0) {
                  this.phase = HackApp.Phase.LOST;
                  this.phaseAtMs = nowMs();
               }
            }
         }
      }
   }

   public void serverState(FLPVHackStartS2CPacket var1) {
      if (var1.sessionId() == this.sessionId && !this.verdict) {
         boolean var2 = var1.status() != 0;
         if (var2 || var1.seq() >= this.sentCount) {
            this.round = var1.round();
            this.lives = var1.livesLeft();
            this.misses = Math.max(this.misses, this.params.lives() - var1.livesLeft());
            this.roundStartMs = var1.roundStartMs();
            this.zoneCenter = var1.zoneCenter();
            this.startAngle = var1.startAngle();
            this.direction = var1.direction();
            this.pendingRound = false;
            if (var2) {
               this.verdict = true;
               this.sent = true;
               this.voided = var1.status() == 3;
               HackApp.Phase var3 = var1.status() == 1 ? HackApp.Phase.WON : HackApp.Phase.LOST;
               if (this.phase != var3) {
                  this.phase = var3;
                  this.phaseAtMs = nowMs();
               }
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

   @Override
   public boolean keyPressed(int var1, int var2, int var3) {
      if (var1 == 32) {
         this.pressNow();
         return true;
      } else {
         return super.keyPressed(var1, var2, var3);
      }
   }

   private void cancel() {
      if (!this.sent) {
         this.sent = true;
         this.send(2, (int)Math.round(this.elapsedMs()));
      }
   }

   @Override
   protected boolean backInApp() {
      this.cancel();
      return false;
   }

   @Override
   protected void onClosed() {
      if (this.phase == HackApp.Phase.PLAY) {
         this.cancel();
      }
   }

   @Override
   protected void update(float var1) {
      Minecraft var2 = Minecraft.getInstance();
      this.crateCheck += var1;
      if (this.crateCheck >= 0.5F && var2.level != null && this.phase == HackApp.Phase.PLAY) {
         this.crateCheck = 0.0F;
         if (!(var2.level.getEntity(this.crateId) instanceof FLPVCrateEntity var4 && var4.isAlive() && var4.isLocked())) {
            this.sent = true;
            var2.setScreen(null);
         }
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
         this.send(0, 0);
      }

      long var1 = nowMs();
      if (this.phase == HackApp.Phase.PLAY || (!this.verdict || var1 - this.phaseAtMs < 1500L) && var1 - this.phaseAtMs < 4000L) {
         boolean var3 = var1 - this.flashAtMs < 320L;
         this.fill(0.0F, 0.0F, this.W, this.H, -804319989);
         float var4 = Math.min(this.W - 60.0F, 880.0F);
         float var5 = Math.min(this.H - 40.0F, 640.0F);
         float var6 = (this.W - var4) / 2.0F;
         float var7 = (this.H - var5) / 2.0F;
         float var8 = var6 + var4;
         float var9 = var7 + var5;
         int var10 = this.enemy ? -38050 : -998837;
         this.panel(var6, var7, var8, var9, -15001837, var3 ? (this.flashGood ? -11744401 : -38050) : (this.enemy ? mix(-12437202, -38050, 0.5F) : -12437202));
         this.panel(var6 + 10.0F, var7 + 10.0F, var8 - 10.0F, var7 + 78.0F, -14343910, -12437202);
         this.textMid("ВЗЛОМ ЯЩИКА", var6 + 32.0F, var7 + 30.0F, 22.0F, -1, 0);
         this.textMid(this.enemy ? "ЧУЖОЙ ЯЩИК · ВЛАДЕЛЕЦ УЖЕ УВЕДОМЛЁН" : "ЗАМОК ЯЩИКА", var6 + 32.0F, var7 + 59.0F, 16.0F, var10, 0);
         float var11 = Math.min(this.round + 1, this.params.rounds());
         this.panel(var8 - 190.0F, var7 + 20.0F, var8 - 24.0F, var7 + 68.0F, -13620959, var10);
         this.textMid("РАУНД " + (int)var11 + " / " + this.params.rounds(), (var8 - 190.0F + var8 - 24.0F) / 2.0F, var7 + 44.0F, 18.0F, var10, 1);
         float var12 = (var6 + var8) / 2.0F;
         float var13 = var7 + 92.0F + (var5 - 92.0F - 56.0F) / 2.0F;
         float var14 = Math.min(190.0F, (var5 - 92.0F - 90.0F) / 2.0F);
         float var15 = var14 * 0.74F;
         this.circle(var12, var13, var14 + 16.0F, -12437202);
         this.circle(var12, var13, var14 + 13.0F, -15198959);

         for (int var16 = 0; var16 < 24; var16++) {
            double var17 = Math.toRadians(var16 * 15.0);
            float var19 = (float)Math.sin(var17);
            float var20 = (float)Math.cos(var17);
            boolean var21 = var16 % 6 == 0;
            float var22 = var14 + (var21 ? 3.0F : 6.0F);
            float var23 = var14 + 11.0F;
            this.line(
               var12 + var22 * var19, var13 - var22 * var20, var12 + var23 * var19, var13 - var23 * var20, var21 ? 3.0F : 1.6F, var21 ? -10596030 : -12239824
            );
         }

         this.circle(var12, var13, var14, -14935788);
         int var47 = Math.min(this.round, this.params.rounds() - 1);
         if (this.phase != HackApp.Phase.LOST && !this.pendingRound) {
            float var48 = FLPVHackGame.zoneWidth(this.params, var47);
            float var18 = this.zoneCenter;
            int var50 = var3 ? (this.flashGood ? -11744401 : -38050) : -998837;
            this.wedge(
               var12, var13, var14, var18 - var48 / 2.0F - 2.4F, var18 + var48 / 2.0F + 2.4F, mix(-14935788, var50, 0.22F), mix(-14935788, var50, 0.22F)
            );
            this.wedge(var12, var13, var14, var18 - var48 / 2.0F, var18 + var48 / 2.0F, mix(-14935788, var50, 0.55F), var50);

            for (float var57 : new float[]{var18 - var48 / 2.0F, var18 + var48 / 2.0F}) {
               double var24 = Math.toRadians(var57);
               this.line(
                  var12 + var15 * (float)Math.sin(var24),
                  var13 - var15 * (float)Math.cos(var24),
                  var12 + (var14 + 5.0F) * (float)Math.sin(var24),
                  var13 - (var14 + 5.0F) * (float)Math.cos(var24),
                  3.0F,
                  -1
               );
            }
         }

         this.circle(var12, var13, var15 + 3.0F, -12437202);
         this.circle(var12, var13, var15, -15001581);
         double var49 = this.phase == HackApp.Phase.PLAY ? this.elapsedMs() : this.lastPress;
         float var51 = !this.pendingRound && this.phase == HackApp.Phase.PLAY
            ? FLPVHackGame.needleAngle(this.params, var47, this.startAngle, this.direction, this.roundStartMs, var49)
            : this.frozenNeedle;
         double var53 = Math.toRadians(var51);
         float var56 = (float)Math.sin(var53);
         float var58 = (float)Math.cos(var53);
         boolean var59 = this.needleInZone();
         int var25 = this.phase == HackApp.Phase.WON ? -11744401 : (this.phase == HackApp.Phase.LOST ? -38050 : (var59 ? -998837 : -1));
         this.line(
            var12 + 20.0F * var56, var13 - 20.0F * var58, var12 + (var14 + 8.0F) * var56, var13 - (var14 + 8.0F) * var58, 11.0F, mix(-14935788, var25, 0.25F)
         );
         this.line(var12 + 20.0F * var56, var13 - 20.0F * var58, var12 + (var14 + 8.0F) * var56, var13 - (var14 + 8.0F) * var58, 5.0F, var25);
         float var26 = var12 + (var14 + 14.0F) * var56;
         float var27 = var13 - (var14 + 14.0F) * var58;
         float var28 = var12 + (var14 - 6.0F) * var56;
         float var29 = var13 - (var14 - 6.0F) * var58;
         float var30 = -var58 * 8.0F;
         float var31 = -var56 * 8.0F;
         this.triangle(var26, var27, var28 + var30, var29 + var31, var28 - var30, var29 - var31, var25);
         this.circle(var12, var13, 20.0F, -12437202);
         this.circle(var12, var13, 14.0F, var25);
         this.circle(var12, var13, 6.0F, -15001837);
         float var32 = var13 + var15 * 0.52F;
         this.panel(var12 - 78.0F, var32 - 22.0F, var12 + 78.0F, var32 + 50.0F, -15001581, mix(-15001581, -12437202, 0.5F));
         String var33 = this.phase == HackApp.Phase.WON
            ? (this.verdict ? "ВСКРЫТО" : "...")
            : (
               this.phase == HackApp.Phase.LOST
                  ? (this.voided ? "НЕ ЗАСЧИТАНО" : "СОРВАНО")
                  : Math.min(this.round + 1, this.params.rounds()) + " / " + this.params.rounds()
            );
         int var34 = this.phase == HackApp.Phase.WON ? -11744401 : (this.phase == HackApp.Phase.LOST ? -38050 : -1);
         this.textMid(var33, var12, var13 + var15 * 0.52F, this.phase == HackApp.Phase.PLAY ? 28.0F : 22.0F, var34, 1);
         this.textMid(
            this.phase == HackApp.Phase.PLAY ? (var59 ? "СЕЙЧАС!" : "ЖДИТЕ ЗОНУ") : (this.phase == HackApp.Phase.WON ? "ЯЩИК ОТКРЫТ" : "ЗАМОК ЗАБЛОКИРОВАН"),
            var12,
            var13 + var15 * 0.52F + 30.0F,
            13.0F,
            this.phase == HackApp.Phase.PLAY ? (var59 ? -998837 : -10858689) : var34,
            1
         );
         float var35 = var6 + 24.0F;
         float var36 = var35 + 170.0F;
         float var37 = var7 + 110.0F;
         this.panel(var35, var37, var36, var37 + 150.0F, -13620959, -12437202);
         this.textMid("ЖИЗНИ", var35 + 16.0F, var37 + 24.0F, 13.0F, -6385282, 0);

         for (int var38 = 0; var38 < this.params.lives(); var38++) {
            float var39 = var35 + 16.0F + var38 * 30;
            boolean var40 = var38 < this.lives;
            this.plate(
               var39,
               var37 + 44.0F,
               var39 + 22.0F,
               var37 + 66.0F,
               1,
               var40 ? -38050 : -12437202,
               var40 ? mix(-38050, -16777216, 0.2F) : -15001581,
               mix(var40 ? -38050 : -15001581, -1, 0.14F),
               mix(var40 ? -38050 : -15001581, -16777216, 0.25F),
               false
            );
         }

         this.textMid("ПРОМАХОВ: " + this.misses, var35 + 16.0F, var37 + 92.0F, 12.0F, this.misses > 0 ? -38050 : -10858689, 0);
         this.textMid("РАУНДЫ", var35 + 16.0F, var37 + 118.0F, 13.0F, -6385282, 0);
         float var60 = Math.min(18.0F, (var36 - var35 - 32.0F - (this.params.rounds() - 1) * 3.0F) / this.params.rounds());

         for (int var61 = 0; var61 < this.params.rounds(); var61++) {
            this.fill(
               var35 + 16.0F + var61 * (var60 + 3.0F),
               var37 + 132.0F,
               var35 + 16.0F + var61 * (var60 + 3.0F) + var60,
               var37 + 140.0F,
               var61 < this.round ? -11744401 : -12437202
            );
         }

         float var62 = var8 - 24.0F;
         float var63 = var62 - 190.0F;
         this.panel(var63, var37, var62, var37 + 190.0F, -13620959, -12437202);
         this.textMid("КАК ВЗЛАМЫВАТЬ", var63 + 16.0F, var37 + 24.0F, 13.0F, -6385282, 0);
         String[] var41 = new String[]{
            "ПРОБЕЛ — когда стрелка", "в золотой зоне.", "Зона с каждым раундом", "уже, стрелка быстрее.", "Промах — минус жизнь.", "ESC — отмена."
         };

         for (int var42 = 0; var42 < var41.length; var42++) {
            this.textMid(var41[var42], var63 + 16.0F, var37 + 52.0F + var42 * 21, 12.0F, var42 < 2 ? -1 : -6385282, 0);
         }

         this.textMid("ПРОБЕЛ — удар   ·   ESC — отмена", (var6 + var8) / 2.0F, var9 - 26.0F, 12.0F, -6385282, 1);
         if (this.phase == HackApp.Phase.PLAY) {
            float var64 = var8 - 150.0F;
            float var43 = var8 - 24.0F;
            float var44 = var9 - 52.0F;
            float var45 = var9 - 14.0F;
            boolean var46 = this.over(var64, var44, var43, var45);
            this.click(var64, var44, var43, var45, () -> {
               this.cancel();
               this.closeApp();
            });
            this.plate(
               var64,
               var44,
               var43,
               var45,
               2,
               -12437202,
               var46 ? mix(-13620959, -38050, 0.35F) : -13620959,
               mix(-13620959, -1, 0.1F),
               mix(-13620959, -16777216, 0.2F),
               false
            );
            this.textMid("ОТМЕНА", (var64 + var43) / 2.0F, (var44 + var45) / 2.0F, 12.0F, var46 ? -1 : -6385282, 1);
            this.mark("cancel", var64, var44, var43, var45);
         }
      } else {
         this.closeApp();
      }
   }

   private static enum Phase {
      PLAY,
      WON,
      LOST;
   }
}
