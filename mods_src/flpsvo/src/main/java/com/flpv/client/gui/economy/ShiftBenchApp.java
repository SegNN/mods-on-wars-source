package com.flpv.client.gui.economy;

import com.flpv.client.gui.work.WorkWindow;
import com.flpv.economy.FLPVShiftGames;
import com.flpv.economy.FLPVShiftModes;
import com.flpv.network.FLPVMachineResultC2SPacket;
import com.flpv.network.FLPVMachineStartS2CPacket;
import com.flpv.network.FLPVNetwork;
import com.flpv.pvd.PvdCargo;
import java.util.List;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;

public final class ShiftBenchApp extends WorkWindow {
   private static final float FW = 800.0F;
   private static final float FH = 440.0F;
   private static final float POUR_SECONDS = 1.15F;
   private static final float GOOD_FROM = 0.64F;
   private static final float GOOD_TO = 0.8F;
   private static final int STEEL = -9472392;
   private static final int STEEL_LOW = -11906990;
   private static final int WELL = -15265009;
   private static final float[][] TAPS = new float[][]{{0.62F, 0.24F}, {0.6F, 0.43F}, {0.53F, 0.61F}, {0.41F, 0.77F}};
   private static final float[][] NAIL = new float[][]{{110.0F, 84.0F}, {690.0F, 84.0F}, {690.0F, 356.0F}, {110.0F, 356.0F}};
   private static final float MAG_X = 250.0F;
   private static final float MAG_Y = 84.0F;
   private static final float MAG_W = 300.0F;
   private static final float MAG_H = 340.0F;
   private static final float LIPS_X = 442.0F;
   private static final float LIPS_Y = 102.020004F;
   private final int sessionId;
   private final int game;
   private final int limitMs;
   private final int mode;
   private final int shiftsDone;
   private final int quota;
   private final FLPVShiftGames.Op[] ops;
   private final PvdCargo crate;
   private long startNs;
   private long finishedAt;
   private long abortArmedAt;
   private long hintUntil;
   private long soundAt;
   private int opStart;
   private int lastItemT;
   private boolean lmbDown;
   private boolean bot;
   private boolean finished;
   private boolean serverReplied;
   private boolean serverOk;
   private String serverMessage = "";
   private String hint = "";
   private int cur;
   private int item;
   private boolean held;
   private float grabX;
   private float grabY;
   private float grabF;
   private float grip;
   private float level;
   private boolean pouring;
   private int hits;
   private float shake;
   private final int[] order = new int[10];
   private final int[] fault = new int[7];
   private final boolean[] out = new boolean[7];
   private float ox;
   private float oy;
   private float u = 1.0F;
   private static final String[] AMMO = new String[]{"pack_rounds", "pack_mag"};
   private static final String[] SUPPLY = new String[]{"pack_part", "pack_kit", "pack_food"};

   public ShiftBenchApp(Runnable var1, FLPVMachineStartS2CPacket var2) {
      super(var1);
      this.sessionId = var2.sessionId();
      this.game = var2.game();
      this.limitMs = Math.max(30000, var2.limitMs());
      this.mode = FLPVShiftModes.clamp(var2.mode());
      this.shiftsDone = var2.shiftsDone();
      this.quota = Math.max(1, var2.quota());
      this.ops = FLPVShiftGames.plan(this.game, var2.weapon(), FLPVShiftModes.timePermille(this.mode));
      this.crate = FLPVShiftModes.cargo(this.mode);
      Random var3 = new Random(31L * this.sessionId + 7L);
      int var4 = 0;

      while (var4 < this.order.length) {
         this.order[var4] = var4++;
      }

      for (int var7 = this.order.length - 1; var7 > 0; var7--) {
         int var5 = var3.nextInt(var7 + 1);
         int var6 = this.order[var7];
         this.order[var7] = this.order[var5];
         this.order[var5] = var6;
      }

      var4 = var3.nextInt(7);
      int var9 = (var4 + 2 + var3.nextInt(4)) % 7;
      int var10 = var3.nextInt(3);
      this.fault[var4] = 1 + var10;
      this.fault[var9] = 1 + (var10 + 1 + var3.nextInt(2)) % 3;
   }

   public int operation() {
      return this.cur;
   }

   public int operations() {
      return this.ops.length;
   }

   public boolean finishedForTests() {
      return this.finished && this.serverReplied;
   }

   public boolean serverOk() {
      return this.serverOk;
   }

   public void testBot(boolean var1) {
      this.bot = var1;
   }

   @Override
   protected float designHeight() {
      return 900.0F;
   }

   @Override
   protected float wantW() {
      return 1180.0F;
   }

   @Override
   protected float wantH() {
      return 800.0F;
   }

   @Override
   protected String title() {
      return calm(FLPVShiftGames.title(this.game));
   }

   @Override
   protected String subtitle() {
      return this.game == 3 ? "снаряди пять штук" : (this.game == 4 ? "набей десять патронов" : "последняя смена нормы");
   }

   @Override
   protected void headRight(float var1, float var2) {
      int var3 = this.limitMs - this.clockMs();
      if (this.startNs != 0L && !this.finished && var3 < 60000) {
         this.textMid("осталось " + Math.max(0, (var3 + 999) / 1000) + " с", var1, var2, 15.0F, var3 < 20000 ? -2070182 : -998837, 2);
      } else {
         int var4 = Math.min(this.quota, this.shiftsDone + 1);
         String var5 = "Смена " + var4 + " из " + this.quota;
         this.textMid(var5, var1, var2, 15.0F, -998837, 2);
         if (this.crate != null) {
            float var6 = var1 - this.tw(var5, 15.0F) - 16.0F - this.quota * 14;

            for (int var7 = 0; var7 < this.quota; var7++) {
               boolean var8 = var7 < this.shiftsDone || this.finished && this.serverOk && var7 < var4;
               this.fill(var6 + var7 * 14, var2 - 7.0F, var6 + var7 * 14 + 11.0F, var2 + 7.0F, var8 ? this.crate.colour : -13752545);
               if (var7 == var4 - 1 && !var8) {
                  this.outline(var6 + var7 * 14, var2 - 7.0F, var6 + var7 * 14 + 11.0F, var2 + 7.0F, 1.5F, -998837);
               }
            }
         }
      }
   }

   private int clockMs() {
      return this.startNs == 0L ? 0 : (int)Math.max(0L, (System.nanoTime() - this.startNs) / 1000000L);
   }

   private void send(int var1, int var2, int var3) {
      FLPVNetwork.sendToServerSafe(new FLPVMachineResultC2SPacket(this.sessionId, var1, var2, var3));
   }

   private static void sound(SoundEvent var0, float var1, float var2) {
      Minecraft var3 = Minecraft.getInstance();
      if (var3.player != null) {
         var3.player.playSound(var0, var1, var2);
      }
   }

   private void say(String var1, long var2) {
      this.hint = var1;
      this.hintUntil = System.currentTimeMillis() + var2;
   }

   public void onResult(boolean var1, String var2) {
      this.end(var1, var2 == null ? "" : var2);
      sound(var1 ? SoundEvents.PLAYER_LEVELUP : (SoundEvent)SoundEvents.NOTE_BLOCK_BASS.get(), 0.55F, var1 ? 1.3F : 0.5F);
   }

   private void end(boolean var1, String var2) {
      this.finished = this.serverReplied = true;
      this.serverOk = var1;
      this.serverMessage = var2;
      this.finishedAt = System.currentTimeMillis();
      this.held = this.pouring = false;
   }

   private void cancelShift(String var1) {
      if (!this.finished) {
         this.end(false, var1);
         this.send(3, 0, this.clockMs());
      }
   }

   @Override
   protected void onClosed() {
      this.cancelShift("");
   }

   private boolean stay() {
      if (this.finished) {
         return false;
      } else {
         long var1 = System.currentTimeMillis();
         if (var1 - this.abortArmedAt < 2200L) {
            this.cancelShift("Смена прервана: награда не выдана.");
            return false;
         } else {
            this.abortArmedAt = var1;
            this.say("Нажмите ещё раз, чтобы прервать смену", 2200L);
            return true;
         }
      }
   }

   @Override
   protected boolean backInApp() {
      return this.stay();
   }

   @Override
   protected void closeApp() {
      if (!this.stay()) {
         super.closeApp();
      }
   }

   @Override
   protected void update(float var1) {
      super.update(var1);
      long var2 = System.currentTimeMillis();
      this.shake = Math.max(0.0F, this.shake - var1 * 5.0F);
      if (this.finished) {
         if (this.serverReplied && var2 - this.finishedAt > (this.serverOk ? 2600L : 4200L)) {
            super.closeApp();
         }

         if (!this.serverReplied && var2 - this.finishedAt > 9000L) {
            this.end(false, "Сервер не ответил.");
         }
      } else {
         if (this.startNs == 0L) {
            if (this.inTransition()) {
               return;
            }

            this.startNs = System.nanoTime();
            this.send(0, 0, 0);
            sound(SoundEvents.ARMOR_EQUIP_IRON, 0.4F, 0.8F);
         }

         int var4 = this.clockMs();
         if (var4 > this.limitMs) {
            this.cancelShift("Время смены вышло: работа не закончена.");
         } else if (this.cur < this.ops.length) {
            FLPVShiftGames.Op var5 = this.ops[this.cur];
            if (this.bot) {
               float var6 = Mth.clamp((float)(var4 - this.opStart) / var5.ms(), 0.0F, 1.0F) * var5.count();
               this.item = Math.min(var5.count(), (int)var6);
               this.grip = var6 - this.item;
               this.level = this.grip * 0.64F;
            } else if (this.item < var5.count() && this.ready(var4)) {
               this.hands(var5, var1);
            }

            if (this.item >= var5.count() && var4 >= this.opStart + var5.ms()) {
               this.next(var4, var2);
            }
         }
      }
   }

   private static float per(FLPVShiftGames.Op var0) {
      return (float)var0.ms() / Math.max(1, var0.count());
   }

   private int readyAt() {
      FLPVShiftGames.Op var1 = this.ops[this.cur];
      return this.item == 0 ? this.opStart : Math.max(this.lastItemT + 140, this.opStart + Math.round(per(var1) * this.item * 0.94F));
   }

   private boolean ready(int var1) {
      return var1 >= this.readyAt();
   }

   private float feed() {
      if (this.startNs != 0L && this.cur < this.ops.length) {
         int var1 = this.item == 0 ? this.opStart : this.lastItemT;
         int var2 = Math.max(var1 + 160, this.readyAt());
         float var3 = Mth.clamp((float)(this.clockMs() - var1) / (var2 - var1), 0.0F, 1.0F);
         return var3 * var3 * (3.0F - 2.0F * var3);
      } else {
         return 0.0F;
      }
   }

   private void hands(FLPVShiftGames.Op var1, float var2) {
      int var3 = var1.type();
      if (var3 == 15) {
         if (this.pouring) {
            this.level += var2 / 1.15F;
            this.hiss(SoundEvents.SAND_STEP, 0.18F, 1.7F, 110L);
            if (this.level >= 1.0F) {
               this.spoil();
            }
         }
      } else {
         float var4 = pull(var3);
         if (!(var4 <= 0.0F)) {
            if (this.held && this.lmbDown) {
               float var5 = (this.mx - this.ox) / this.u - this.grabX;
               float var6 = (this.my - this.oy) / this.u - this.grabY;
               float var7 = this.grabF + (var3 == 21 ? var5 * 0.733F + var6 * 0.68F : (var3 == 26 ? var5 : var6)) / var4;
               float var8 = var2 * 1000.0F / (var1.count() == 1 ? var1.ms() * 0.82F : 260.0F);
               this.grip = this.grip + Mth.clamp(var7 - this.grip, -1.0F, var8);
               this.grip = Mth.clamp(this.grip, 0.0F, 1.0F);
               if (var1.count() == 1 && var7 > this.grip + 0.01F) {
                  this.hiss(var3 == 26 ? SoundEvents.WOOL_PLACE : SoundEvents.IRON_TRAPDOOR_OPEN, 0.1F, 1.6F, 170L);
               }

               if (this.grip >= 0.999F) {
                  this.pieceDone();
               }
            } else if (var3 != 26) {
               this.grip = Math.max(0.0F, this.grip - var2 * 3.5F);
            }
         }
      }
   }

   private void hiss(SoundEvent var1, float var2, float var3, long var4) {
      long var6 = System.currentTimeMillis();
      if (var6 - this.soundAt >= var4) {
         this.soundAt = var6;
         sound(var1, var2, var3);
      }
   }

   private static float pull(int var0) {
      return switch (var0) {
         case 16, 20 -> 80.0F;
         case 17 -> 120.0F;
         default -> 0.0F;
         case 19 -> 130.0F;
         case 21 -> 96.0F;
         case 24 -> 190.0F;
         case 26 -> 330.0F;
      };
   }

   private void spoil() {
      this.level = 0.0F;
      this.pouring = false;
      this.shake = 1.0F;
      this.say("Пересыпал: гильзу вытряхнули, сыпь снова", 1800L);
      sound((SoundEvent)SoundEvents.NOTE_BLOCK_BASS.get(), 0.35F, 0.8F);
   }

   private void pieceDone() {
      int var1 = this.ops[this.cur].type();
      this.item++;
      this.lastItemT = this.clockMs();
      this.grip = this.level = 0.0F;
      this.hits = 0;
      this.held = this.pouring = false;
      switch (var1) {
         case 14:
         case 16:
         case 20:
            sound(SoundEvents.IRON_TRAPDOOR_CLOSE, 0.4F, 1.5F + this.item * 0.03F);
            break;
         case 15:
            sound(SoundEvents.SAND_PLACE, 0.4F, 1.5F);
            break;
         case 17:
            sound(SoundEvents.PISTON_CONTRACT, 0.25F, 1.7F);
            break;
         case 18:
         case 19:
         case 21:
         case 22:
         default:
            sound(SoundEvents.IRON_TRAPDOOR_CLOSE, 0.4F, 1.2F);
            break;
         case 23:
         case 24:
            sound(SoundEvents.WOOD_PLACE, 0.5F, 1.1F);
            break;
         case 25:
            sound(SoundEvents.WOOD_PLACE, 0.6F, 0.8F);
      }
   }

   private void next(int var1, long var2) {
      this.send(4, this.cur, var1);
      this.cur++;
      this.item = 0;
      this.opStart = this.lastItemT = var1;
      this.grip = this.level = 0.0F;
      this.held = this.pouring = false;
      sound(SoundEvents.ANVIL_PLACE, 0.18F, 1.8F);
      if (this.cur >= this.ops.length) {
         this.finished = true;
         this.finishedAt = var2;
      }
   }

   private float caseX(int var1) {
      return 74 + var1 * 104;
   }

   private float checkX(int var1) {
      return 88 + var1 * 104;
   }

   private static float[] slot(int var0) {
      float var1 = 66 + var0 % 5 * 135;
      float var2 = 46 + var0 / 5 * 177;
      return new float[]{var1, var2, var1 + 128.0F, var2 + 170.0F};
   }

   private boolean near(float var1, float var2, float var3, float var4, float var5) {
      return Math.hypot(var1 - var3, var2 - var4) <= var5;
   }

   @Override
   public boolean mouseClicked(double var1, double var3, int var5) {
      boolean var6 = super.mouseClicked(var1, var3, var5);
      if (var5 == 0 && !this.inTransition()) {
         this.lmbDown = true;
         if (!this.finished && this.startNs != 0L && !this.bot && this.cur < this.ops.length) {
            FLPVShiftGames.Op var7 = this.ops[this.cur];
            float var8 = (this.mx - this.ox) / this.u;
            float var9 = (this.my - this.oy) / this.u;
            if (this.item < var7.count() && !(var8 < 0.0F) && !(var8 > 800.0F) && !(var9 < 0.0F) && !(var9 > 440.0F)) {
               boolean var10 = this.ready(this.clockMs());
               if (var10 || var7.type() != 14 && var7.type() != 22 && var7.type() != 23 && var7.type() != 25) {
                  switch (var7.type()) {
                     case 14:
                        if (Math.abs(var8 - this.caseX(this.item)) <= 48.0F && var9 > 60.0F) {
                           this.pieceDone();
                        } else {
                           this.say("Нажми на гильзу в рамке", 1400L);
                        }
                        break;
                     case 15:
                        this.pouring = true;
                        break;
                     case 16:
                     case 17:
                     case 19:
                     case 20:
                     case 21:
                     case 24:
                     default:
                        if (var7.type() == 16 && Math.abs(var8 - this.caseX(this.item)) > 60.0F) {
                           this.say("Бери пулю над гильзой в рамке", 1400L);
                           return var6;
                        }

                        this.held = true;
                        this.grabX = var8;
                        this.grabY = var9;
                        this.grabF = this.grip;
                        break;
                     case 18:
                        this.check(var8, var9);
                        break;
                     case 22:
                        if (this.near(var8, var9, 250.0F + 300.0F * TAPS[this.item][0], 84.0F + 340.0F * TAPS[this.item][1], 34.0F)) {
                           this.shake = 1.0F;
                           this.pieceDone();
                        }
                        break;
                     case 23:
                        float[] var11 = slot(this.order[this.item]);
                        if (var8 >= var11[0] && var8 <= var11[2] && var9 >= var11[1] && var9 <= var11[3]) {
                           this.pieceDone();
                        } else {
                           this.say("Клади в слот «Сюда»", 1400L);
                        }
                        break;
                     case 25:
                        if (!this.near(var8, var9, NAIL[this.item][0], NAIL[this.item][1], 44.0F)) {
                           return var6;
                        }

                        this.shake = 0.6F;
                        if (++this.hits >= 2) {
                           this.pieceDone();
                        } else {
                           sound(SoundEvents.WOOD_HIT, 0.7F, 0.9F);
                        }
                  }

                  return var6;
               } else {
                  return var6;
               }
            } else {
               return var6;
            }
         } else {
            return var6;
         }
      } else {
         return var6;
      }
   }

   @Override
   public boolean mouseReleased(double var1, double var3, int var5) {
      boolean var6 = super.mouseReleased(var1, var3, var5);
      if (var5 == 0) {
         this.letGo();
      }

      return var6;
   }

   @Override
   public void mouseCaptureCancelled(double var1, double var3, int var5) {
      super.mouseCaptureCancelled(var1, var3, var5);
      this.letGo();
   }

   private void letGo() {
      this.lmbDown = this.held = false;
      if (this.pouring) {
         this.pouring = false;
         if (this.level > 0.8F) {
            this.spoil();
         } else if (this.level >= 0.64F) {
            this.pieceDone();
         } else if (this.level > 0.02F) {
            this.say("Мало: досыпь до зелёной метки", 1500L);
         }
      }
   }

   private void check(float var1, float var2) {
      for (int var3 = 0; var3 < this.fault.length; var3++) {
         if (!(Math.abs(var1 - this.checkX(var3)) > 46.0F) && !this.out[var3]) {
            if (this.fault[var3] == 0) {
               this.say("Этот патрон целый, ищи дальше", 1500L);
               sound((SoundEvent)SoundEvents.NOTE_BLOCK_BASS.get(), 0.3F, 0.8F);
               return;
            }

            this.out[var3] = true;
            this.pieceDone();
            return;
         }
      }
   }

   private float X(float var1) {
      return this.ox + var1 * this.u;
   }

   private float Y(float var1) {
      return this.oy + var1 * this.u;
   }

   private void box(float var1, float var2, float var3, float var4, int var5) {
      this.fill(this.X(var1), this.Y(var2), this.X(var3), this.Y(var4), var5);
   }

   private void frame(float var1, float var2, float var3, float var4, float var5, int var6) {
      this.outline(this.X(var1), this.Y(var2), this.X(var3), this.Y(var4), var5, var6);
   }

   private void say(String var1, float var2, float var3, float var4, int var5, int var6) {
      this.textMid(var1, this.X(var2), this.Y(var3), var4 * this.u, var5, var6);
   }

   private void img(String var1, float var2, float var3, float var4, float var5, int var6) {
      this.texSmooth(ShiftModeApp.pic(var1), this.X(var2), this.Y(var3), this.X(var2 + var4), this.Y(var3 + var5), var6);
   }

   private static int fade(int var0, float var1) {
      return Math.round((var0 >>> 24) * Mth.clamp(var1, 0.0F, 1.0F)) << 24 | var0 & 16777215;
   }

   private void arrow(float var1, float var2, float var3) {
      this.line(this.X(var1), this.Y(var2), this.X(var1), this.Y(var3 - 10.0F), 5.0F * this.u, -998837);
      this.triangle(this.X(var1 - 13.0F), this.Y(var3 - 18.0F), this.X(var1 + 13.0F), this.Y(var3 - 18.0F), this.X(var1), this.Y(var3 + 4.0F), -998837);
   }

   @Override
   protected void body(float var1, float var2, float var3, float var4) {
      float var5 = var2 + 16.0F;
      float var6 = var4 - 118.0F;
      this.fill(var1, var5, var3, var6, -15462128);
      this.outline(var1, var5, var3, var6, 1.0F, -12963544);
      this.u = Math.min((var3 - var1) / 800.0F, (var6 - var5) / 440.0F);
      this.ox = (var1 + var3) / 2.0F - 800.0F * this.u / 2.0F;
      this.oy = (var5 + var6) / 2.0F - 440.0F * this.u / 2.0F;
      float var7 = this.ox;
      if (this.shake > 0.0F) {
         this.ox = this.ox + Mth.sin(this.shake * 21.0F) * this.shake * 4.0F;
      }

      this.clip(var1 + 1.0F, var5 + 1.0F, var3 - 1.0F, var6 - 1.0F);
      if (this.game == 3) {
         this.rounds();
      } else if (this.game == 4) {
         this.magazine();
      } else {
         this.pack();
      }

      this.unclip();
      this.ox = var7;
      if (this.finished) {
         this.result((var1 + var3) / 2.0F, (var5 + var6) / 2.0F);
      }

      long var8 = System.currentTimeMillis();
      boolean var10 = var8 < this.hintUntil;
      String var11 = var10 ? this.hint : (this.finished ? "" : this.what());
      this.textMid(this.fit(var11, 19.0F, var3 - var1), (var1 + var3) / 2.0F, var6 + 30.0F, 19.0F, var10 ? -998837 : -923173, 1);
      this.steps(var1, var4 - 62.0F, var3, var4 - 22.0F);
   }

   private String what() {
      if (this.cur >= this.ops.length) {
         return "";
      } else {
         return switch (this.ops[this.cur].type()) {
            case 14 -> "Нажми на гильзу в рамке: встанет капсюль";
            case 15 -> "Держи кнопку и отпусти на зелёной метке";
            case 16 -> "Тяни пулю вниз, в гильзу";
            case 17 -> "Тяни рычаг вниз до упора";
            case 18 -> "Найди два бракованных патрона";
            case 19 -> "Тяни пружину вниз, в корпус";
            case 20 -> "Тяни патрон вниз до щелчка";
            case 21 -> "Задвинь крышку по стрелке";
            case 22 -> "Постучи по меткам: патроны лягут ровно";
            case 23 -> "Разложи всё, что собрал за норму";
            case 24 -> "Тяни крышку вниз";
            case 25 -> "По два удара на каждый гвоздь";
            default -> "Веди валик слева направо";
         };
      }
   }

   private void steps(float var1, float var2, float var3, float var4) {
      int var5 = this.ops.length;
      float var6 = 8.0F;
      float var7 = (var3 - var1 - var6 * (var5 - 1)) / var5;

      for (int var8 = 0; var8 < var5; var8++) {
         float var9 = var1 + var8 * (var7 + var6);
         boolean var10 = var8 < this.cur;
         boolean var11 = var8 == this.cur && !this.finished;
         this.fill(var9, var2, var9 + var7, var4, var11 ? -13424358 : -14475752);
         this.outline(var9, var2, var9 + var7, var4, var11 ? 1.5F : 1.0F, var11 ? -998837 : -12963544);
         if (var11) {
            this.fill(
               var9 + 2.0F,
               var4 - 5.0F,
               var9 + 2.0F + (var7 - 4.0F) * Math.min(1.0F, (this.item + Math.max(this.grip, this.level)) / this.ops[var8].count()),
               var4 - 2.0F,
               -998837
            );
         }

         this.textMid(calm(this.ops[var8].name()), var9 + var7 / 2.0F, (var2 + var4) / 2.0F, 16.0F, var10 ? -7552913 : (var11 ? -998837 : -8161174), 1);
      }
   }

   private int type() {
      return this.cur < this.ops.length ? this.ops[this.cur].type() : -1;
   }

   private void rounds() {
      int var1 = this.type();
      if (var1 != 18 && this.cur < this.ops.length) {
         float var2 = this.feed();

         for (int var3 = 0; var3 < 5; var3++) {
            float var4 = this.caseX(var3);
            boolean var5 = var3 == this.item;
            boolean var6 = this.cur > 0 || var3 < this.item;
            boolean var7 = var1 == 17 || var1 == 16 && var3 < this.item;
            boolean var8 = var1 == 17 && var3 < this.item;
            if (var7) {
               this.img("bullet", var4 - 36.0F, 110.0F, 72.0F, 300.0F, -1);
            } else if (var1 == 16 && var5) {
               this.img("bullet", var4 - 36.0F, 110.0F - 80.0F * (1.0F - this.grip) - 40.0F * (1.0F - var2), 72.0F, 300.0F, fade(-1, var2));
            }

            this.img("case", var4 - 36.0F, 110.0F, 72.0F, 300.0F, -1);
            if (var8) {
               this.box(var4 - 19.0F, 216.0F, var4 + 19.0F, 220.0F, -1874843120);
            }

            if (var6) {
               this.box(var4 - 7.0F, 401.0F, var4 + 7.0F, 407.0F, -3569074);
            }

            if (var1 == 14 && var5) {
               this.box(var4 - 7.0F, 401.0F + 24.0F * (1.0F - var2 * 0.4F), var4 + 7.0F, 408.0F + 24.0F * (1.0F - var2 * 0.4F), -2055582);
            }

            if (var1 == 15 && var3 < this.item || this.cur > 1 && !var7) {
               this.box(var4 - 15.0F, 211.0F, var4 + 15.0F, 214.0F, -10790312);
            }

            if (var5) {
               float var9 = 0.75F + 0.25F * Mth.sin((float)System.currentTimeMillis() / 180.0F);
               this.frame(var4 - 47.0F, 20.0F, var4 + 47.0F, 426.0F, 2.0F, fade(-998837, 0.45F + 0.55F * var2 * var9));
            }
         }

         if (var1 == 15 && this.item < 5) {
            this.powder(this.caseX(this.item));
         }

         if (var1 == 16 && this.item < 5) {
            this.arrow(this.caseX(this.item) + (this.item < 4 ? 70 : 64), 40.0F, 130.0F);
         }

         if (var1 == 17) {
            this.lever();
         } else if (var1 == 14 || var1 == 16) {
            this.count(690.0F, 200.0F, this.item, 5);
         }
      } else {
         this.checking();
      }
   }

   private void count(float var1, float var2, int var3, int var4) {
      this.say(String.valueOf(var3), var1, var2, 58.0F, -998837, 1);
      this.say("из " + var4, var1, var2 + 44.0F, 16.0F, -5003631, 1);
   }

   private void powder(float var1) {
      this.triangle(this.X(var1 - 38.0F), this.Y(34.0F), this.X(var1 + 38.0F), this.Y(34.0F), this.X(var1), this.Y(104.0F), -9472392);
      this.box(var1 - 7.0F, 84.0F, var1 + 7.0F, 104.0F, -11906990);
      if (this.pouring) {
         long var2 = System.currentTimeMillis();

         for (int var4 = 0; var4 < 16; var4++) {
            float var5 = (var4 / 16.0F + (float)(var2 % 400L) / 400.0F) % 1.0F;
            this.box(var1 - 3.0F + var4 * 5 % 7 - 2.0F, 104.0F + 106.0F * var5, var1 + var4 * 5 % 7 - 2.0F, 107.0F + 106.0F * var5, -7698556);
         }
      }

      float var8 = 640.0F;
      float var3 = 690.0F;
      float var9 = 30.0F;
      float var10 = 410.0F;
      float var6 = var10 - var9;
      this.box(var8, var9, var3, var10, -13752545);
      this.box(var8, var10 - var6 * 0.8F, var3, var10 - var6 * 0.64F, -11630016);
      this.box(var8 + 1.0F, var10 - var6 * Math.min(1.0F, this.level), var3 - 1.0F, var10, this.level > 0.8F ? -5220790 : -8620172);
      this.frame(var8, var9, var3, var10, 1.5F, -10793409);
      float var7 = var10 - var6 * Math.min(1.0F, this.level);
      this.box(var8 - 10.0F, var7 - 1.5F, var3 + 10.0F, var7 + 1.5F, -998837);
      this.say("брак", var3 + 16.0F, var9 + 26.0F, 16.0F, -2070182, 0);
      this.say("норма", var3 + 16.0F, var10 - var6 * 1.44F / 2.0F, 16.0F, -7552913, 0);
      this.say("мало", var3 + 16.0F, var10 - 18.0F, 16.0F, -8161174, 0);
   }

   private void lever() {
      if (this.item < 5) {
         float var1 = this.caseX(this.item);
         float var2 = 26.0F * (1.0F - this.grip);
         this.box(var1 - 44.0F - var2 * 0.3F, 200.0F, var1 - 18.0F - var2, 232.0F, -9472392);
         this.box(var1 + 18.0F + var2, 200.0F, var1 + 44.0F + var2 * 0.3F, 232.0F, -9472392);
      }

      this.box(610.0F, 120.0F, 634.0F, 410.0F, -11906990);
      this.box(590.0F, 396.0F, 760.0F, 412.0F, -9472392);
      double var7 = Math.toRadians(-38.0F + 76.0F * this.grip);
      float var3 = 622.0F;
      float var4 = 210.0F;
      float var5 = var3 + 128.0F * (float)Math.cos(var7);
      float var6 = var4 + 128.0F * (float)Math.sin(var7);
      this.line(this.X(var3), this.Y(var4), this.X(var5), this.Y(var6), 13.0F * this.u, -9472392);
      this.circle(this.X(var3), this.Y(var4), 15.0F * this.u, -11906990);
      this.circle(this.X(var5), this.Y(var6), 17.0F * this.u, this.held ? -2070182 : -5223876);
      if (!this.held) {
         this.arrow(782.0F, 120.0F, 240.0F);
      }

      this.say(Math.min(5, this.item) + " из 5", 676.0F, 372.0F, 18.0F, -998837, 1);
   }

   private void checking() {
      for (int var1 = 0; var1 < this.fault.length; var1++) {
         float var2 = this.checkX(var1);
         float var3 = 100.0F;
         float var4 = this.out[var1] ? 14.0F : 0.0F;
         int var5 = this.out[var1] ? 1728053247 : -1;
         this.img("bullet", var2 - 36.0F + (this.fault[var1] == 2 ? 6 : 0), var3 + var4 - (this.fault[var1] == 1 ? 24 : 0), 72.0F, 300.0F, var5);
         this.img("case", var2 - 36.0F, var3 + var4, 72.0F, 300.0F, var5);
         if (this.fault[var1] == 3) {
            this.box(var2 - 19.0F, var3 + var4 + 196.0F, var2 + 9.0F, var3 + var4 + 222.0F, this.out[var1] ? 1145056274 : -1337971694);
            this.box(var2 - 13.0F, var3 + var4 + 201.0F, var2 + 3.0F, var3 + var4 + 215.0F, this.out[var1] ? 1142952965 : -803204091);
         }

         if (this.out[var1]) {
            this.line(this.X(var2 - 22.0F), this.Y(230.0F), this.X(var2 + 22.0F), this.Y(274.0F), 6.0F * this.u, -2070182);
            this.line(this.X(var2 - 22.0F), this.Y(274.0F), this.X(var2 + 22.0F), this.Y(230.0F), 6.0F * this.u, -2070182);
         } else if (!this.finished && Math.abs((this.mx - this.ox) / this.u - var2) < 46.0F && this.my > this.oy && this.my < this.oy + 440.0F * this.u) {
            this.frame(var2 - 46.0F, 74.0F, var2 + 46.0F, 420.0F, 1.5F, -4217476);
         }
      }

      this.say("найдено " + Math.min(2, this.cur >= this.ops.length ? 2 : this.item) + " из 2", 400.0F, 36.0F, 18.0F, -998837, 1);
   }

   private void magazine() {
      int var1 = this.type();
      float var2 = this.feed();
      boolean var3 = var1 == 22 || this.cur >= this.ops.length;
      if (var1 == 19) {
         this.spring(442.0F, 82.020004F - 130.0F * (1.0F - this.grip) * 0.54F, 58.0F + 74.0F * (1.0F - this.grip));
      }

      float var4 = var3 ? 0.0F : (var1 == 21 ? 1.0F - this.grip : -1.0F);
      if (var4 >= 0.0F) {
         this.img("mag_floor", 250.0F - 70.0F * var4, 84.0F - 65.0F * var4, 300.0F, 340.0F, -1);
      }

      this.img("mag", 250.0F, 84.0F, 300.0F, 340.0F, -1);
      if (this.cur > 1 || var1 == 20 && this.item > 0) {
         this.img("round", 398.0F, 92.020004F, 88.0F, 20.0F, -1);
      }

      if (var1 == 20) {
         int var5 = 10 - this.item;
         if (this.item < 10) {
            this.img("round", 398.0F, 16.020004F + 76.0F * this.grip - 24.0F * (1.0F - var2), 88.0F, 20.0F, fade(-1, var2));
         }

         for (int var6 = 0; var6 < Math.min(5, var5 - 1); var6++) {
            this.img("round", 36.0F, 60 + var6 * 52 + 26.0F * (1.0F - var2), 170.0F, 38.5F, -1);
         }

         this.say("осталось " + var5, 121.0F, 352.0F, 16.0F, -5003631, 1);
         this.arrow(600.0F, 40.0F, 150.0F);
         this.count(700.0F, 180.0F, this.item, 10);
      } else if (var1 == 19) {
         this.arrow(600.0F, 40.0F, 170.0F);
      } else if (var1 == 21) {
         float var10 = 223.0F;
         float var12 = 289.59998F;
         this.line(this.X(var10), this.Y(var12), this.X(var10 + 62.0F), this.Y(var12 + 57.0F), 5.0F * this.u, -998837);
         this.triangle(
            this.X(var10 + 50.0F), this.Y(var12 + 66.0F), this.X(var10 + 70.0F), this.Y(var12 + 44.0F), this.X(var10 + 76.0F), this.Y(var12 + 70.0F), -998837
         );
      } else if (var1 == 22) {
         for (int var11 = this.item; var11 < TAPS.length; var11++) {
            float var13 = this.X(250.0F + 300.0F * TAPS[var11][0]);
            float var7 = this.Y(84.0F + 340.0F * TAPS[var11][1]);
            boolean var8 = var11 == this.item;
            float var9 = var8 ? 3.0F * Mth.sin((float)System.currentTimeMillis() / 140.0F) : 0.0F;
            this.ring(var13, var7, (var8 ? 20.0F + var9 : 12.0F) * this.u, 3.0F * this.u, var8 ? fade(-998837, 0.3F + 0.7F * var2) : -10793409);
            if (var8) {
               this.circle(var13, var7, 6.0F * this.u, fade(-998837, var2));
            }
         }

         this.count(700.0F, 180.0F, this.item, 4);
      }
   }

   private void spring(float var1, float var2, float var3) {
      this.box(var1 - 40.0F, var2 - 8.0F, var1 + 40.0F, var2 + 2.0F, -9472392);
      byte var4 = 9;

      for (int var5 = 0; var5 < var4; var5++) {
         float var6 = var5 % 2 == 0 ? 30.0F : -30.0F;
         this.line(
            this.X(var1 - var6),
            this.Y(var2 + 2.0F + var3 * var5 / var4),
            this.X(var1 + var6),
            this.Y(var2 + 2.0F + var3 * (var5 + 1) / var4),
            4.0F * this.u,
            var5 % 2 == 0 ? -5656398 : -9472392
         );
      }
   }

   private String thing(int var1) {
      return this.crate == PvdCargo.SUPPLY ? SUPPLY[var1 % 3] : AMMO[var1 % 2];
   }

   private void pack() {
      int var1 = this.type();
      boolean var2 = this.crate != PvdCargo.SUPPLY;
      int var3 = var2 ? -11904463 : -6654909;
      int var4 = var2 ? -13879776 : -10599130;
      int var5 = var2 ? -13354198 : -11912926;
      int var6 = var2 ? -11180230 : -5207468;
      this.box(40.0F, 20.0F, 760.0F, 420.0F, var3);
      this.frame(40.0F, 20.0F, 760.0F, 420.0F, 2.0F, var4);
      this.box(56.0F, 36.0F, 744.0F, 404.0F, -15265009);
      int var7 = var1 == 23 ? this.item : 10;

      for (int var8 = 0; var8 < 10; var8++) {
         float[] var9 = slot(this.order[var8]);
         this.box(var9[0], var9[1], var9[2], var9[3], var5);
         this.frame(var9[0], var9[1], var9[2], var9[3], 1.0F, var4);
         if (var8 < var7) {
            this.img(this.thing(this.order[var8]), var9[0] + 16.0F, var9[1] + 39.0F, 96.0F, 92.0F, -1);
         }
      }

      if (var1 == 23 && this.item < 10) {
         float[] var18 = slot(this.order[this.item]);
         float var20 = 0.7F + 0.3F * Mth.sin((float)System.currentTimeMillis() / 170.0F);
         float var23 = this.feed();
         this.frame(var18[0], var18[1], var18[2], var18[3], 3.0F, fade(-998837, var20));
         this.say("сюда", (var18[0] + var18[2]) / 2.0F, (var18[1] + var18[3]) / 2.0F, 17.0F, -998837, 1);
         float var25 = Mth.clamp((this.mx - this.ox) / this.u, 0.0F, 800.0F);
         float var27 = Mth.clamp((this.my - this.oy) / this.u, 0.0F, 440.0F);
         this.img(this.thing(this.order[this.item]), var25 - 48.0F, var27 - 46.0F + 60.0F * (1.0F - var23), 96.0F, 92.0F, fade(-1, var23));
      } else {
         float var17 = var1 == 24 ? this.grip : 1.0F;
         float var19 = 20.0F - 372.0F * (1.0F - var17);

         for (int var10 = 0; var10 < 5; var10++) {
            this.box(34.0F, var19 + var10 * 80, 766.0F, var19 + var10 * 80 + 77.0F, var10 % 2 == 0 ? var6 : mix(var6, -16777216, 0.07F));
            this.box(34.0F, var19 + var10 * 80 + 77.0F, 766.0F, var19 + var10 * 80 + 80.0F, var4);
         }

         for (int var21 = 0; var21 < 2; var21++) {
            this.box(82 + var21 * 580, var19, 138 + var21 * 580, var19 + 400.0F, mix(var6, -16777216, 0.2F));
         }

         if (var1 == 24) {
            if (!this.held) {
               this.arrow(400.0F, 90.0F, 220.0F);
            }
         } else {
            boolean var22 = var1 == 25;

            for (int var11 = 0; var11 < 4; var11++) {
               float var12 = NAIL[var11][0];
               float var13 = NAIL[var11][1];
               boolean var14 = var22 && var11 == this.item;
               boolean var15 = !var22 || var11 < this.item;
               float var16 = var15 ? 7.0F : (var14 && this.hits > 0 ? 9.0F : 12.0F);
               this.circle(this.X(var12), this.Y(var13), (var16 + 2.0F) * this.u, -14474978);
               this.circle(this.X(var12), this.Y(var13), var16 * this.u, var15 ? -11906990 : -4932932);
               if (var14) {
                  this.ring(
                     this.X(var12),
                     this.Y(var13),
                     (24.0F + 3.0F * Mth.sin((float)System.currentTimeMillis() / 140.0F)) * this.u,
                     3.0F * this.u,
                     fade(-998837, this.feed())
                  );
               }
            }

            if (!var22) {
               float var24 = var1 == 26 ? this.grip : 1.0F;
               float var26 = 200.0F;
               float var28 = var26 + 400.0F * var24;
               String var29 = var2 ? "Боеприпасы" : "Снабжение";
               this.box(176.0F, 158.0F, 624.0F, 282.0F, 805306368);
               this.clip(this.X(var26 - 20.0F), this.Y(150.0F), this.X(var28), this.Y(290.0F));
               this.say(var29, 400.0F, 220.0F, 54.0F, var2 ? -1646396 : -14016488, 1);
               this.unclip();
               if (var1 == 26) {
                  this.box(var28 - 11.0F, 166.0F, var28 + 11.0F, 274.0F, -2501952);
                  this.frame(var28 - 11.0F, 166.0F, var28 + 11.0F, 274.0F, 1.5F, -11906990);
                  this.line(this.X(var28), this.Y(274.0F), this.X(var28 + 26.0F), this.Y(330.0F), 9.0F * this.u, -7710156);
                  if (!this.held) {
                     this.line(this.X(var28 + 30.0F), this.Y(140.0F), this.X(var28 + 100.0F), this.Y(140.0F), 5.0F * this.u, -998837);
                     this.triangle(
                        this.X(var28 + 96.0F), this.Y(127.0F), this.X(var28 + 96.0F), this.Y(153.0F), this.X(var28 + 118.0F), this.Y(140.0F), -998837
                     );
                  }
               }
            }
         }
      }
   }

   private void result(float var1, float var2) {
      boolean var3 = !this.serverReplied;
      boolean var4 = this.serverOk && this.game == 5 && this.crate != null;
      int var5 = var3 ? -998837 : (this.serverOk ? -7552913 : -2070182);
      float var6 = 330.0F;
      float var7 = var4 ? 170.0F : 92.0F;
      this.fill(var1 - var6, var2 - var7, var1 + var6, var2 + var7, -233565936);
      this.outline(var1 - var6, var2 - var7, var1 + var6, var2 + var7, 2.0F, var5);
      float var8 = var2 - var7 + 40.0F;
      if (var4) {
         this.picture(
            ShiftModeApp.pic(this.crate == PvdCargo.SUPPLY ? "crate_supply" : "crate_ammo"),
            var1 - 120.0F,
            var8 - 24.0F,
            var1 + 120.0F,
            var8 + 132.0F,
            1.439394F,
            -1
         );
         var8 += 164.0F;
      }

      this.textMid(
         var3 ? "Сервер проверяет смену" : (var4 ? this.crate.crate + " готов" : (this.serverOk ? "Работа готова" : "Смена не засчитана")),
         var1,
         var8,
         26.0F,
         var5,
         1
      );
      List var9 = this.wrap(this.serverMessage, 15.0F, var6 * 2.0F - 60.0F);

      for (int var10 = 0; var10 < Math.min(3, var9.size()); var10++) {
         this.textMid((String)var9.get(var10), var1, var8 + 36.0F + var10 * 21, 15.0F, -5003631, 1);
      }
   }
}
