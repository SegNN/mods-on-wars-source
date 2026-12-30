package com.flpv.client.gui.economy;

import com.flpv.client.kpk.AppWindow;
import com.flpv.economy.FLPVFactoryPlant;
import com.flpv.economy.FLPVRepairPuzzle;
import com.flpv.network.FLPVNetwork;
import com.flpv.network.FLPVRepairResultC2SPacket;
import com.flpv.network.FLPVRepairStartS2CPacket;
import java.util.Arrays;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;

public final class RepairApp extends AppWindow {
   private static final int BG = -15001837;
   private static final int PANEL = -14343910;
   private static final int CARD = -13620959;
   private static final int FIELD = -14804459;
   private static final int EDGE = -12437202;
   private static final int TEXT = -1;
   private static final int GRAY = -6385282;
   private static final int DIM = -10858689;
   private static final int GOLD = -998837;
   private static final int GREEN = -11744401;
   private static final int RED = -38050;
   private static final int WHITE = -1;
   private static final int BLACK = -16777216;
   private static final int[] PALETTE = new int[]{-11713, -11870106, -12674049, -1096636, -856342, -4160260};
   private static final String[] LETTERS = new String[]{"Ж", "З", "С", "К", "Б", "Ф"};
   private static final String[] NAMES = new String[]{"ЖЁЛТЫЙ", "ЗЕЛЁНЫЙ", "СИНИЙ", "КРАСНЫЙ", "БЕЛЫЙ", "ФИОЛЕТОВЫЙ"};
   private static final long ATTEMPT_MS = 28000L;
   private static final long SHORT_MS = 1300L;
   private static final long SOLVED_MS = 900L;
   private final int sessionId;
   private final int wires;
   private final int fault;
   private final int severity;
   private final long seed;
   private int attempt;
   private FLPVRepairPuzzle.Layout layout;
   private int[] conn;
   private boolean[] rightUsed;
   private int selected = -1;
   private int errors;
   private RepairApp.Phase phase = RepairApp.Phase.PLAY;
   private long phaseSince;
   private long attemptStart;
   private boolean sent;
   private String message = "";
   private String shortReason = "";
   private int flashLeft = -1;
   private int flashRight = -1;
   private long flashAt;
   private boolean flashGood;
   private float leftX;
   private float rightX;
   private float termW;
   private float termH;
   private float firstY;
   private float pitch;

   public RepairApp(Runnable var1, FLPVRepairStartS2CPacket var2) {
      super(var1);
      this.sessionId = var2.sessionId();
      this.seed = var2.seed();
      this.wires = Math.max(4, Math.min(6, var2.wires()));
      this.fault = var2.fault();
      this.severity = var2.severity();
      long var3 = System.currentTimeMillis();
      this.phaseSince = var3;
      this.buildAttempt();
   }

   private static long now() {
      return System.currentTimeMillis();
   }

   private void buildAttempt() {
      this.layout = FLPVRepairPuzzle.generate(this.seed, this.attempt, this.wires);
      this.conn = new int[this.wires];
      Arrays.fill(this.conn, -1);
      this.rightUsed = new boolean[this.wires];
      this.selected = -1;
      this.errors = 0;
      this.attemptStart = now();
   }

   private void sound(SoundEvent var1, float var2, float var3) {
      Minecraft var4 = Minecraft.getInstance();
      if (var4.player != null) {
         var4.player.playSound(var1, var2, var3);
      }
   }

   private int connectedCount() {
      int var1 = 0;

      for (int var5 : this.conn) {
         if (var5 >= 0) {
            var1++;
         }
      }

      return var1;
   }

   private void shortCircuit(String var1) {
      this.phase = RepairApp.Phase.SHORT;
      this.phaseSince = now();
      this.shortReason = var1;
      this.selected = -1;
      this.sound((SoundEvent)SoundEvents.NOTE_BLOCK_BASS.get(), 0.7F, 0.5F);
      this.sound(SoundEvents.ANVIL_LAND, 0.25F, 1.8F);
   }

   private void tryConnect(int var1, int var2) {
      this.flashLeft = var1;
      this.flashRight = var2;
      this.flashAt = now();
      if (this.layout.target()[var1] == var2) {
         this.conn[var1] = var2;
         this.rightUsed[var2] = true;
         this.selected = -1;
         this.flashGood = true;
         this.sound((SoundEvent)SoundEvents.NOTE_BLOCK_PLING.get(), 0.55F, 0.9F + 0.12F * this.connectedCount());
         if (this.connectedCount() >= this.wires) {
            this.phase = RepairApp.Phase.SOLVED;
            this.phaseSince = now();
            this.sound(SoundEvents.PLAYER_LEVELUP, 0.5F, 1.4F);
         }
      } else {
         this.flashGood = false;
         this.errors++;
         this.selected = -1;
         this.sound((SoundEvent)SoundEvents.NOTE_BLOCK_BASS.get(), 0.6F, 0.7F);
         if (this.errors >= 3) {
            this.shortCircuit("ТРИ ОШИБКИ");
         }
      }
   }

   private void sendSolution() {
      if (!this.sent) {
         this.sent = true;
         FLPVNetwork.sendToServerSafe(new FLPVRepairResultC2SPacket(this.sessionId, this.attempt, true, (int[])this.conn.clone()));
         this.phase = RepairApp.Phase.SENT;
         this.phaseSince = now();
      }
   }

   private void cancelSession() {
      if (!this.sent) {
         this.sent = true;
         FLPVNetwork.sendToServerSafe(new FLPVRepairResultC2SPacket(this.sessionId, this.attempt, false, new int[0]));
      }
   }

   public void onResult(boolean var1, String var2) {
      if (this.phase == RepairApp.Phase.SENT) {
         this.message = var2 == null ? "" : var2;
         this.phase = var1 ? RepairApp.Phase.DONE : RepairApp.Phase.FAILED;
         this.phaseSince = now();
         this.sound(var1 ? SoundEvents.PLAYER_LEVELUP : (SoundEvent)SoundEvents.NOTE_BLOCK_BASS.get(), 0.6F, var1 ? 1.3F : 0.6F);
      }
   }

   @Override
   protected void onClosed() {
      if (this.phase != RepairApp.Phase.SENT && this.phase != RepairApp.Phase.DONE && this.phase != RepairApp.Phase.FAILED) {
         this.cancelSession();
      }
   }

   @Override
   protected boolean backInApp() {
      if (this.phase == RepairApp.Phase.SENT) {
         return true;
      } else if (this.selected >= 0) {
         this.selected = -1;
         return true;
      } else {
         this.cancelSession();
         return false;
      }
   }

   @Override
   protected void update(float var1) {
      long var2 = now();
      if (this.phase == RepairApp.Phase.PLAY && var2 - this.attemptStart > 28000L) {
         this.shortCircuit("ПЕРЕГРЕВ ЖГУТА");
      }

      if (this.phase == RepairApp.Phase.SHORT && var2 - this.phaseSince > 1300L) {
         this.attempt++;
         if (this.attempt >= 8) {
            this.cancelSession();
            this.closeApp();
         } else {
            this.buildAttempt();
            this.phase = RepairApp.Phase.PLAY;
            this.phaseSince = var2;
         }
      }

      if (this.phase == RepairApp.Phase.SOLVED && var2 - this.phaseSince > 900L) {
         this.sendSolution();
      }

      if (this.phase == RepairApp.Phase.DONE && var2 - this.phaseSince > 1100L) {
         this.closeApp();
      }

      if (this.phase == RepairApp.Phase.FAILED && var2 - this.phaseSince > 1900L) {
         this.closeApp();
      }

      if (this.phase == RepairApp.Phase.SENT && var2 - this.phaseSince > 8000L) {
         this.message = "Сервер не ответил.";
         this.phase = RepairApp.Phase.FAILED;
         this.phaseSince = var2;
      }
   }

   private boolean inLeft(float var1, float var2, int var3) {
      float var4 = this.firstY + var3 * this.pitch;
      return var1 >= this.leftX - 4.0F && var1 <= this.leftX + this.termW + 4.0F && var2 >= var4 - 3.0F && var2 <= var4 + this.termH + 3.0F;
   }

   private boolean inRight(float var1, float var2, int var3) {
      float var4 = this.firstY + var3 * this.pitch;
      return var1 >= this.rightX - 4.0F && var1 <= this.rightX + this.termW + 4.0F && var2 >= var4 - 3.0F && var2 <= var4 + this.termH + 3.0F;
   }

   @Override
   public boolean mouseClicked(double var1, double var3, int var5) {
      boolean var6 = super.mouseClicked(var1, var3, var5);
      if (this.phase != RepairApp.Phase.PLAY || this.inTransition()) {
         return var6;
      } else if (var5 == 1) {
         this.selected = -1;
         return var6;
      } else if (var5 != 0) {
         return var6;
      } else {
         for (int var7 = 0; var7 < this.wires; var7++) {
            if (this.inLeft(this.mx, this.my, var7)) {
               if (this.conn[var7] >= 0) {
                  return var6;
               }

               this.selected = this.selected == var7 ? -1 : var7;
               this.sound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.get(), 0.5F, 1.2F);
               return var6;
            }
         }

         if (this.selected >= 0) {
            for (int var8 = 0; var8 < this.wires; var8++) {
               if (this.inRight(this.mx, this.my, var8)) {
                  if (!this.rightUsed[var8]) {
                     this.tryConnect(this.selected, var8);
                  }

                  return var6;
               }
            }
         }

         return var6;
      }
   }

   @Override
   public boolean mouseReleased(double var1, double var3, int var5) {
      boolean var6 = super.mouseReleased(var1, var3, var5);
      if (var5 == 0 && this.phase == RepairApp.Phase.PLAY && this.selected >= 0) {
         for (int var7 = 0; var7 < this.wires; var7++) {
            if (this.inRight(this.mx, this.my, var7)) {
               if (!this.rightUsed[var7]) {
                  this.tryConnect(this.selected, var7);
               }
               break;
            }
         }

         return var6;
      } else {
         return var6;
      }
   }

   private void panel(float var1, float var2, float var3, float var4, int var5, int var6) {
      this.plate(var1, var2, var3, var4, 3, var6, var5, mix(var5, -1, 0.06F), mix(var5, -16777216, 0.25F), false);
   }

   private static int tone(int var0, float var1) {
      int var2 = Mth.clamp(Math.round((var0 >>> 24 & 0xFF) * var1), 0, 255);
      return var2 << 24 | var0 & 16777215;
   }

   private static String[] faultIcon(int var0) {
      return PixelIcons.of(switch (var0) {
         case 1 -> "bolt";
         case 2 -> "drop";
         case 3 -> "window";
         case 4 -> "blast";
         default -> "wall";
      });
   }

   @Override
   protected void draw() {
      this.baseLayer();
      long var1 = now();
      this.fill(0.0F, 0.0F, this.W, this.H, -15001837);
      float var3 = Math.min(this.W - 100.0F, 1100.0F);
      float var4 = Math.min(this.H - 50.0F, 660.0F);
      float var5 = (this.W - var3) / 2.0F;
      float var6 = (this.H - var4) / 2.0F;
      float var7 = var5 + var3;
      float var8 = var6 + var4;
      this.panel(var5, var6, var7, var8, -15001837, -12437202);
      this.absorb(var5, var6, var7, var8, () -> {});
      this.header(var5, var6, var7);
      this.textMid(
         "Соедините клеммы одного цвета: сначала ВХОД слева, затем ВЫХОД справа (или протяните провод мышью).", var5 + 30.0F, var6 + 108.0F, 14.0F, -6385282, 0
      );
      this.board(var5 + 12.0F, var6 + 128.0F, var7 - 12.0F, var8 - 132.0F, var1);
      this.status(var5, var8 - 120.0F, var7);
      this.footer(var5, var8 - 74.0F, var7, var8);
   }

   private void header(float var1, float var2, float var3) {
      float var4 = var2 + 84.0F;
      this.panel(var1 + 12.0F, var2 + 12.0F, var3 - 12.0F, var4, -14343910, -12437202);
      this.textMid("РЕМОНТ · ПЕРЕПАЙКА ЖГУТА", var1 + 34.0F, var2 + 48.0F, 24.0F, -1, 0);
      int var5 = this.fault == 4 ? -38050 : -998837;
      String var6 = FLPVFactoryPlant.faultName(this.fault);
      float var7 = var3 - 34.0F;

      for (int var8 = 4; var8 >= 0; var8--) {
         float var9 = var7 - (4 - var8) * 16 - 12.0F;
         this.fill(var9, var2 + 40.0F, var9 + 12.0F, var2 + 56.0F, var8 < this.severity ? var5 : -13160409);
      }

      float var10 = var7 - 80.0F - 14.0F;
      this.textMid(var6, var10, var2 + 48.0F, 16.0F, var5, 2);
      float var11 = var10 - this.tw(var6, 16.0F) - 14.0F - 40.0F;
      this.pixelArt(faultIcon(this.fault), var11, var2 + 28.0F, 2.5F, var5);
   }

   private void board(float var1, float var2, float var3, float var4, long var5) {
      this.panel(var1, var2, var3, var4, -14343910, -12437202);
      float var7 = var3 - var1;
      float var8 = var4 - var2;
      this.termW = Math.min(170.0F, var7 * 0.2F);
      this.termH = Math.max(34.0F, Math.min(66.0F, (var8 - 110.0F) / this.wires - 12.0F));
      this.pitch = this.termH + Math.max(8.0F, Math.min(22.0F, (var8 - 100.0F - this.wires * this.termH) / Math.max(1, this.wires - 1)));
      this.firstY = var2 + 72.0F;
      this.leftX = var1 + 60.0F;
      this.rightX = var3 - 60.0F - this.termW;
      float var9 = Mth.clamp(1.0F - (float)(var5 - this.attemptStart) / 28000.0F, 0.0F, 1.0F);
      if (this.phase == RepairApp.Phase.SHORT) {
         var9 = 0.0F;
      }

      int var10 = var9 > 0.25F ? -998837 : (var5 / 180L % 2L == 0L ? -38050 : -8771030);
      this.textMid("ВХОД", this.leftX, var2 + 24.0F, 12.0F, -10858689, 0);
      this.textMid("ВЫХОД", this.rightX + this.termW, var2 + 24.0F, 12.0F, -10858689, 2);
      this.textMid("ПЕРЕГРЕВ", var1 + var7 / 2.0F - 150.0F, var2 + 24.0F, 12.0F, -6385282, 2);
      float var11 = var1 + var7 / 2.0F - 138.0F;
      float var12 = var1 + var7 / 2.0F + 150.0F;
      this.fill(var11, var2 + 18.0F, var12, var2 + 30.0F, -14804459);
      this.fill(var11, var2 + 18.0F, var11 + (var12 - var11) * var9, var2 + 30.0F, var10);

      for (int var13 = 0; var13 < this.wires; var13++) {
         if (this.conn[var13] >= 0) {
            this.wire(var13, this.conn[var13], PALETTE[this.layout.leftColor()[var13]]);
         }
      }

      if (this.phase == RepairApp.Phase.PLAY && this.selected >= 0) {
         this.preview(this.selected, this.mx, this.my, PALETTE[this.layout.leftColor()[this.selected]]);
      }

      for (int var17 = 0; var17 < this.wires; var17++) {
         this.terminal(true, var17, var5);
         this.terminal(false, var17, var5);
      }

      float var18 = (var1 + var3) / 2.0F;
      float var14 = (var2 + var4) / 2.0F + 20.0F;
      if (this.phase == RepairApp.Phase.SHORT) {
         float var15 = Mth.clamp((float)(var5 - this.phaseSince) / 1300.0F, 0.0F, 1.0F);
         float var16 = var5 / 70L % 2L == 0L ? 0.3F : 0.16F;
         this.fill(var1 + 4.0F, var2 + 4.0F, var3 - 4.0F, var4 - 4.0F, tone(-38050, var16 * (1.0F - var15 * 0.4F)));
         this.banner(var18, var14, 460.0F, "КОРОТКОЕ ЗАМЫКАНИЕ", this.shortReason + " · СХЕМА ПЕРЕСОБИРАЕТСЯ", -38050, "warn");
      } else if (this.phase == RepairApp.Phase.SOLVED || this.phase == RepairApp.Phase.SENT || this.phase == RepairApp.Phase.DONE) {
         this.fill(var1 + 4.0F, var2 + 4.0F, var3 - 4.0F, var4 - 4.0F, tone(-11744401, 0.08F));
         String var19 = this.phase == RepairApp.Phase.DONE
            ? (this.message.isEmpty() ? "Идёт ремонт" : this.message)
            : (this.phase == RepairApp.Phase.SENT ? "ПРОВЕРКА СХЕМЫ СЕРВЕРОМ…" : "ЗАПУСК РЕМОНТА…");
         this.banner(var18, var14, 480.0F, this.phase == RepairApp.Phase.DONE ? "РЕМОНТ ЗАПУЩЕН" : "ЦЕПЬ ЗАМКНУТА", var19, -11744401, "check");
      } else if (this.phase == RepairApp.Phase.FAILED) {
         this.fill(var1 + 4.0F, var2 + 4.0F, var3 - 4.0F, var4 - 4.0F, tone(-38050, 0.08F));
         this.banner(var18, var14, 520.0F, "РЕМОНТ НЕ ЗАПУЩЕН", this.message, -38050, "cross");
      }
   }

   private void banner(float var1, float var2, float var3, String var4, String var5, int var6, String var7) {
      this.panel(var1 - var3 / 2.0F, var2 - 56.0F, var1 + var3 / 2.0F, var2 + 56.0F, -266791407, var6);
      this.pixelArt(PixelIcons.of(var7), var1 - var3 / 2.0F + 24.0F, var2 - 28.0F, 3.5F, var6);
      this.textMid(var4, var1 + 36.0F, var2 - 14.0F, 24.0F, var6, 1);
      this.textMid(this.fit(var5, 14.0F, var3 - 120.0F), var1 + 36.0F, var2 + 20.0F, 14.0F, -6385282, 1);
   }

   private void terminal(boolean var1, int var2, long var3) {
      int var5 = var1 ? this.layout.leftColor()[var2] : this.layout.rightColor()[var2];
      int var6 = PALETTE[var5];
      float var7 = var1 ? this.leftX : this.rightX;
      float var8 = this.firstY + var2 * this.pitch;
      boolean var9 = var1 ? this.conn[var2] >= 0 : this.rightUsed[var2];
      boolean var10 = this.phase == RepairApp.Phase.PLAY
         && (var1 ? this.inLeft(this.mx, this.my, var2) : this.selected >= 0 && this.inRight(this.mx, this.my, var2) && !this.rightUsed[var2]);
      boolean var11 = var1 && this.selected == var2;
      int var12 = var9 ? var6 : (var11 ? -998837 : (var10 ? mix(-12437202, -1, 0.4F) : -12437202));
      int var13 = var10 ? mix(-13620959, -1, 0.08F) : -13620959;
      if (var3 - this.flashAt < 260L && (var1 && this.flashLeft == var2 || !var1 && this.flashRight == var2)) {
         var12 = this.flashGood ? -11744401 : -38050;
         var13 = mix(-13620959, var12, 0.35F * (1.0F - (float)(var3 - this.flashAt) / 260.0F));
      }

      this.plate(var7, var8, var7 + this.termW, var8 + this.termH, 2, var12, var13, mix(var13, -1, 0.08F), mix(var13, -16777216, 0.2F), false);
      float var14 = 18.0F;
      if (var1) {
         this.fill(var7 + this.termW - var14, var8 + 4.0F, var7 + this.termW - 4.0F, var8 + this.termH - 4.0F, var6);
      } else {
         this.fill(var7 + 4.0F, var8 + 4.0F, var7 + var14, var8 + this.termH - 4.0F, var6);
      }

      float var15 = var1 ? var7 + 14.0F : var7 + var14 + 12.0F;
      this.textMid(LETTERS[var5], var15, var8 + this.termH / 2.0F, Math.min(28.0F, this.termH * 0.55F), var6, 0);
      this.textMid(NAMES[var5], var15 + 36.0F, var8 + this.termH / 2.0F, 11.0F, -6385282, 0);
      if (var11) {
         float var16 = 0.5F + 0.5F * (float)Math.sin(var3 / 130.0);
         this.outline(var7 - 4.0F, var8 - 4.0F, var7 + this.termW + 4.0F, var8 + this.termH + 4.0F, 2.0F, tone(-998837, 0.5F + 0.5F * var16));
      }

      if (!var9) {
         float var18 = var1 ? var7 + this.termW : var7 - 18.0F;
         boolean var17 = (var3 / 220L + var2) % 3L != 0L;
         this.fill(var18, var8 + this.termH / 2.0F - 2.0F, var18 + 18.0F, var8 + this.termH / 2.0F + 2.0F, -12437202);
         this.fill(
            var1 ? var18 + 22.0F : var18 - 6.0F,
            var8 + this.termH / 2.0F - 3.0F,
            var1 ? var18 + 28.0F : var18,
            var8 + this.termH / 2.0F + 3.0F,
            var17 ? -38050 : -11920870
         );
      } else if (!var1) {
         this.pixelArt(PixelIcons.of("check"), var7 - 38.0F, var8 + this.termH / 2.0F - 10.0F, 1.25F, -11744401);
      }
   }

   private float lane(int var1) {
      float var2 = this.leftX + this.termW + 40.0F;
      float var3 = this.rightX - 40.0F;
      return var2 + (var3 - var2) * (var1 + 0.5F) / this.wires;
   }

   private void wire(int var1, int var2, int var3) {
      float var4 = this.firstY + var1 * this.pitch + this.termH / 2.0F;
      float var5 = this.firstY + var2 * this.pitch + this.termH / 2.0F;
      float var6 = this.leftX + this.termW;
      float var7 = this.rightX;
      float var8 = this.lane(var1);
      float var9 = 3.0F;
      this.fill(var6, var4 - var9, var8 + var9, var4 + var9, var3);
      this.fill(var8 - var9, Math.min(var4, var5) - var9, var8 + var9, Math.max(var4, var5) + var9, var3);
      this.fill(var8 - var9, var5 - var9, var7, var5 + var9, var3);
      this.circle(var6, var4, 5.0F, var3);
      this.circle(var7, var5, 5.0F, var3);
   }

   private void preview(int var1, float var2, float var3, int var4) {
      float var5 = this.firstY + var1 * this.pitch + this.termH / 2.0F;
      float var6 = this.leftX + this.termW;
      float var7 = Mth.clamp(var2, var6, this.rightX);
      float var8 = Mth.clamp(var3, this.firstY - 10.0F, this.firstY + this.wires * this.pitch);
      int var9 = tone(var4, 0.8F);
      this.fill(var6, var5 - 3.0F, var7 + 3.0F, var5 + 3.0F, var9);
      this.fill(var7 - 3.0F, Math.min(var5, var8) - 3.0F, var7 + 3.0F, Math.max(var5, var8) + 3.0F, var9);
      this.circle(var7, var8, 8.0F, var9);
   }

   private void status(float var1, float var2, float var3) {
      this.textMid("СХЕМА #" + (this.attempt + 1), var1 + 34.0F, var2 + 20.0F, 14.0F, -6385282, 0);
      String var4 = "ЖГУТ " + this.connectedCount() + " / " + this.wires;
      float var5 = (var1 + var3) / 2.0F;
      this.textMid(var4, var5 - 60.0F, var2 + 20.0F, 16.0F, -1, 2);

      for (int var6 = 0; var6 < this.wires; var6++) {
         this.fill(var5 - 44.0F + var6 * 22, var2 + 8.0F, var5 - 44.0F + var6 * 22 + 18.0F, var2 + 32.0F, var6 < this.connectedCount() ? -11744401 : -13160409);
      }

      float var9 = var3 - 34.0F;

      for (int var7 = 2; var7 >= 0; var7--) {
         float var8 = var9 - (2 - var7) * 26;
         this.fill(var8 - 20.0F, var2 + 8.0F, var8, var2 + 32.0F, var7 < this.errors ? -38050 : -13160409);
      }

      this.textMid("ОШИБКИ", var9 - 78.0F - 8.0F, var2 + 20.0F, 14.0F, -6385282, 2);
   }

   private void footer(float var1, float var2, float var3, float var4) {
      this.fill(var1 + 26.0F, var2, var3 - 26.0F, var2 + 1.0F, -12437202);
      boolean var5 = this.phase == RepairApp.Phase.PLAY;
      this.button(
         "СБРОС",
         var1 + 30.0F,
         var2 + 12.0F,
         var1 + 190.0F,
         var2 + 56.0F,
         var5 ? -13620959 : -14541545,
         mix(-13620959, -1, 0.12F),
         var5 ? -1 : -10858689,
         15.0F,
         () -> {
            if (this.phase == RepairApp.Phase.PLAY) {
               Arrays.fill(this.conn, -1);
               Arrays.fill(this.rightUsed, false);
               this.selected = -1;
            }
         }
      );
      this.mark("reset", var1 + 30.0F, var2 + 12.0F, var1 + 190.0F, var2 + 56.0F);
      this.textMid("ЛКМ — выбрать / соединить   ·   ПКМ — снять выбор", (var1 + var3) / 2.0F, var2 + 34.0F, 13.0F, -10858689, 1);
      this.button("ОТМЕНА · ESC", var3 - 230.0F, var2 + 12.0F, var3 - 30.0F, var2 + 56.0F, -12969448, -10607584, -38050, 15.0F, () -> {
         if (this.phase != RepairApp.Phase.SENT) {
            this.cancelSession();
            this.closeApp();
         }
      });
      this.mark("cancel", var3 - 230.0F, var2 + 12.0F, var3 - 30.0F, var2 + 56.0F);
   }

   public int connected() {
      return this.connectedCount();
   }

   public boolean solvedLocally() {
      return this.phase == RepairApp.Phase.SOLVED || this.phase == RepairApp.Phase.SENT || this.phase == RepairApp.Phase.DONE;
   }

   public void solveForTests() {
      for (int var1 = 0; var1 < this.wires; var1++) {
         if (this.conn[var1] < 0) {
            this.tryConnect(var1, this.layout.target()[var1]);
         }
      }
   }

   private static enum Phase {
      PLAY,
      SHORT,
      SOLVED,
      SENT,
      DONE,
      FAILED;
   }
}
