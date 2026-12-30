package com.flpv.client.gui.economy;

import com.flpv.client.kpk.AppWindow;
import com.flpv.economy.FLPVShiftGames;
import com.flpv.economy.FLPVShiftModes;
import com.flpv.economy.FLPVShiftMotion;
import com.flpv.economy.FLPVWeaponAssembly;
import com.flpv.network.FLPVMachineResultC2SPacket;
import com.flpv.network.FLPVMachineStartS2CPacket;
import com.flpv.network.FLPVNetwork;
import com.flpv.pvd.PvdCargo;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;

public final class ServiceApp extends AppWindow {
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
   private static final int BLUE = -10832651;
   private static final int WHITE = -1;
   private static final int BLACK = -16777216;
   private static final int BENCH = -12371409;
   private static final int BENCH_LINE = -11779274;
   private static final int STEEL = -7891805;
   private static final int STEEL_DARK = -11115921;
   private static final int STEEL_EDGE = -13945792;
   private static final int OIL = -1525686;
   private static final int DIRT = -11912152;
   private static final int WOOD = -7708104;
   private static final int WOOD_DARK = -10600414;
   private static final int FOAM = -854278;
   private static final int SPONGE = -1652662;
   private static final int SPONGE_DARK = -4680146;
   private static final float BANK_MS = 400.0F;
   private static final float CARRY = 0.12F;
   private static final float REACH = 22.0F;
   private static final float SAW_AMP = 46.0F;
   private final int sessionId;
   private final int game;
   private final int weapon;
   private final int limitMs;
   private final int mode;
   private final int shiftsDone;
   private final int quota;
   private final FLPVShiftGames.Op[] ops;
   private long startNs;
   private int lastEventMs;
   private boolean lmbDown;
   private boolean bot;
   private boolean finished;
   private boolean serverReplied;
   private boolean serverOk;
   private String serverMessage = "";
   private long finishedAt;
   private long abortArmedAt;
   private long refusedFlashAt;
   private long soundAt;
   private long opStartWall;
   private long lastStrokeAt;
   private long wasteAt;
   private String hint = "";
   private long hintUntil;
   private int cur;
   private float motion;
   private boolean working;
   private int combo;
   private final FLPVShiftMotion.Budget budget = new FLPVShiftMotion.Budget();
   private final FLPVShiftMotion.Strokes strokes = new FLPVShiftMotion.Strokes();
   private final FLPVShiftMotion.Orbit[] orbits = new FLPVShiftMotion.Orbit[]{
      new FLPVShiftMotion.Orbit(), new FLPVShiftMotion.Orbit(), new FLPVShiftMotion.Orbit(), new FLPVShiftMotion.Orbit()
   };
   private final float[] spotX = new float[4];
   private final float[] spotY = new float[4];
   private final float[] spotR = new float[4];
   private final float[] smudgeClean = new float[3];
   private final float[] polishClean = new float[4];
   private int holeIdx;
   private boolean drilling;
   private float drillMs;
   private final float[] scan = new float[4];
   private final boolean[] checked = new boolean[4];
   private boolean found;
   private boolean chimed;
   private boolean crackKnown;
   private float oil;
   private boolean oiling;
   private final float[] pullF = new float[3];
   private int dragGroup = -1;
   private float grabX;
   private float grabY;
   private float grabF;
   private int swapPhase;
   private boolean swapDrag;
   private boolean faultyGone;
   private boolean spareIn;
   private float swapX;
   private float swapY;
   private float swapDx;
   private float swapDy;
   private float boltTurn;
   private final FLPVShiftMotion.Orbit boltOrbit = new FLPVShiftMotion.Orbit();
   private float sx0;
   private float sy0;
   private float sx1;
   private float sy1;
   private float ax0;
   private float ay0;
   private float ax1;
   private float ay1;
   private float gunK = 1.0F;
   private float gunX;
   private float gunY;
   private float barX0;
   private float barY;
   private float barLen;
   private float thick;
   private float stock;
   private float cutX;
   private float boreX0;
   private float boreX1;
   private float boreY;
   private final float[] binRect = new float[4];
   private final float[] shelfRect = new float[4];
   private final int defect;
   private final int[] smudgePart = new int[3];
   private final float[] smudgeFx = new float[3];
   private final float[] smudgeFy = new float[3];
   private final float[][][] blob = new float[3][6][3];
   private static final float GUN_W = 640.0F;
   private static final float GUN_H = 210.0F;
   private int[][] gun;
   private float gunW;
   private float gunH;
   private float moveK;
   private GunPartBaker.Baked baked;
   private final int[] bakedOf;
   private boolean modelTried;
   private static final int[][] GUN = new int[][]{
      {0, 62, 130, 72}, {130, 50, 190, 82}, {200, 132, 50, 72}, {260, 132, 56, 72}, {320, 56, 150, 62}, {470, 72, 170, 26}
   };
   private static final int[][] RAIL = new int[][]{{-110, 0}, {0, 0}, {0, 0}, {26, 84}, {72, -12}, {140, 0}};
   private static final int[] NODE_PART = new int[]{0, 3, 4, 2};
   private static final String[] NODE_NAMES = new String[]{"ПРИКЛАД", "МАГАЗИН", "ЦЕВЬЁ", "РУКОЯТКА"};
   private static final int[][] PULL_PARTS = new int[][]{{0}, {3}, {4, 5}};
   private static final int[] PULL_LEAD = new int[]{0, 3, 4};
   private static final String[] PULL_NAMES = new String[]{"ПРИКЛАД", "МАГАЗИН", "ЦЕВЬЁ И СТВОЛ"};
   private final float[] railTmp;

   public ServiceApp(Runnable var1, FLPVMachineStartS2CPacket var2) {
      super(var1);
      this.gun = GUN;
      this.gunW = 640.0F;
      this.gunH = 210.0F;
      this.moveK = 1.0F;
      this.bakedOf = new int[]{-1, -1, -1, -1, -1, -1};
      this.railTmp = new float[3];
      this.sessionId = var2.sessionId();
      this.game = var2.game() == 2 ? 2 : 1;
      this.weapon = FLPVWeaponAssembly.valid(var2.weapon()) ? var2.weapon() : 2;
      this.limitMs = Math.max(30000, var2.limitMs());
      this.mode = FLPVShiftModes.clamp(var2.mode());
      this.shiftsDone = var2.shiftsDone();
      this.quota = Math.max(1, var2.quota());
      this.ops = FLPVShiftGames.plan(this.game, this.weapon, FLPVShiftModes.timePermille(this.mode));
      Random var3 = new Random(31L * this.sessionId + this.weapon);
      this.defect = var3.nextInt(NODE_PART.length);
      int[] var4 = new int[]{1, 4, 0, 3};

      for (int var5 = var4.length - 1; var5 > 0; var5--) {
         int var6 = var3.nextInt(var5 + 1);
         int var7 = var4[var5];
         var4[var5] = var4[var6];
         var4[var6] = var7;
      }

      for (int var10 = 0; var10 < this.smudgePart.length; var10++) {
         this.smudgePart[var10] = var4[var10];
         this.smudgeFx[var10] = 0.3F + 0.4F * var3.nextFloat();
         this.smudgeFy[var10] = 0.3F + 0.4F * var3.nextFloat();

         for (float[] var9 : this.blob[var10]) {
            var9[0] = var3.nextFloat() * 2.0F - 1.0F;
            var9[1] = var3.nextFloat() * 2.0F - 1.0F;
            var9[2] = var3.nextFloat();
         }
      }
   }

   public int game() {
      return this.game;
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

   private int clockMs() {
      return this.startNs == 0L ? 0 : (int)Math.max(0L, (System.nanoTime() - this.startNs) / 1000000L);
   }

   private void send(int var1, int var2, int var3) {
      FLPVNetwork.sendToServerSafe(new FLPVMachineResultC2SPacket(this.sessionId, var1, var2, var3));
   }

   private void sound(SoundEvent var1, float var2, float var3) {
      Minecraft var4 = Minecraft.getInstance();
      if (var4.player != null) {
         var4.player.playSound(var1, var2, var3);
      }
   }

   private void workSound(SoundEvent var1, float var2, float var3, long var4) {
      long var6 = System.currentTimeMillis();
      if (var6 - this.soundAt >= var4) {
         this.soundAt = var6;
         this.sound(var1, var2, var3);
      }
   }

   private void say(String var1, long var2) {
      this.hint = var1;
      this.hintUntil = System.currentTimeMillis() + var2;
   }

   public void onResult(boolean var1, String var2) {
      this.serverReplied = true;
      this.serverOk = var1;
      this.serverMessage = var2 == null ? "" : var2;
      this.finished = true;
      this.finishedAt = System.currentTimeMillis();
      this.dragGroup = -1;
      this.swapDrag = false;
      if (!var1) {
         this.refusedFlashAt = this.finishedAt;
      }

      this.sound(var1 ? SoundEvents.PLAYER_LEVELUP : (SoundEvent)SoundEvents.NOTE_BLOCK_BASS.get(), 0.55F, var1 ? 1.3F : 0.5F);
   }

   private void cancelShift() {
      if (!this.finished) {
         this.finished = true;
         this.serverReplied = true;
         this.serverOk = false;
         this.serverMessage = "Смена прервана: награда не выдана.";
         this.finishedAt = System.currentTimeMillis();
         this.send(3, 0, this.clockMs());
      }
   }

   @Override
   protected void onClosed() {
      if (!this.finished) {
         this.cancelShift();
      }
   }

   @Override
   protected boolean backInApp() {
      long var1 = System.currentTimeMillis();
      if (this.finished) {
         return false;
      } else if (this.dragGroup < 0 && !this.swapDrag) {
         if (var1 - this.abortArmedAt < 2200L) {
            this.cancelShift();
            return false;
         } else {
            this.abortArmedAt = var1;
            this.say("Нажмите ESC ещё раз, чтобы прервать смену", 2200L);
            return true;
         }
      } else {
         this.dragGroup = -1;
         this.swapDrag = false;
         return true;
      }
   }

   private float holeX(int var1, int var2) {
      return this.barX0 + this.barLen * (var1 + 1) / (var2 + 1.0F);
   }

   private float[] nodePoint(int var1) {
      float[] var2 = this.gunRect(NODE_PART[var1]);
      return new float[]{(var2[0] + var2[2]) / 2.0F, (var2[1] + var2[3]) / 2.0F};
   }

   private static boolean inside(float[] var0, float var1, float var2) {
      return var1 >= var0[0] && var1 <= var0[2] && var2 >= var0[1] && var2 <= var0[3];
   }

   @Override
   public boolean mouseClicked(double var1, double var3, int var5) {
      boolean var6 = super.mouseClicked(var1, var3, var5);
      if (var5 == 0 && !this.inTransition()) {
         this.lmbDown = true;
         if (!this.finished && this.startNs != 0L && this.cur < this.ops.length && !this.bot) {
            FLPVShiftGames.Op var7 = this.ops[this.cur];
            switch (var7.type()) {
               case 3:
                  this.clickFind();
               case 4:
               case 5:
               case 6:
               case 7:
               case 10:
               case 12:
               default:
                  break;
               case 8:
                  this.grabPart(false);
                  break;
               case 9:
                  this.grabPart(true);
                  break;
               case 11:
                  this.grabSwap();
                  break;
               case 13:
                  this.clickDrill(var7);
            }

            return var6;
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
         this.lmbDown = false;
      }

      return var6;
   }

   @Override
   public void mouseCaptureCancelled(double var1, double var3, int var5) {
      super.mouseCaptureCancelled(var1, var3, var5);
      this.lmbDown = false;
   }

   private void clickFind() {
      if (!this.found) {
         for (int var1 = 0; var1 < NODE_PART.length; var1++) {
            float[] var2 = this.nodePoint(var1);
            if (!(Math.hypot(this.mx - var2[0], this.my - var2[1]) > 40.0)) {
               if (var1 == this.defect) {
                  this.found = true;
                  this.sound(SoundEvents.ANVIL_PLACE, 0.25F, 1.8F);
               } else {
                  this.checked[var1] = true;
                  this.say(NODE_NAMES[var1] + ": здесь всё исправно, ищите трещину", 1800L);
                  this.sound((SoundEvent)SoundEvents.NOTE_BLOCK_BASS.get(), 0.3F, 0.8F);
               }

               return;
            }
         }

         this.say("Наведите лупу на деталь и нажмите на трещину", 1600L);
      }
   }

   private void clickDrill(FLPVShiftGames.Op var1) {
      if (!this.drilling && this.holeIdx < var1.count()) {
         if (Math.hypot(this.mx - this.holeX(this.holeIdx, var1.count()), this.my - this.barY) <= 30.0) {
            this.drilling = true;
            this.drillMs = 0.0F;
            this.sound(SoundEvents.GRINDSTONE_USE, 0.3F, 1.6F);
         } else {
            this.say("Наведите сверло на светящуюся метку и нажмите", 1600L);
         }
      }
   }

   private void grabPart(boolean var1) {
      if (this.dragGroup < 0) {
         int var2 = -1;
         float var3 = Float.MAX_VALUE;

         for (int var4 = 0; var4 < PULL_PARTS.length; var4++) {
            if (var1 ? !(this.pullF[var4] <= 0.0F) : !(this.pullF[var4] >= 1.0F)) {
               for (int var8 : PULL_PARTS[var4]) {
                  if (this.hasPicture(var8)) {
                     float[] var9 = this.gunRect(var8);
                     if (!(this.mx < var9[0] - 8.0F) && !(this.mx > var9[2] + 8.0F) && !(this.my < var9[1] - 8.0F) && !(this.my > var9[3] + 8.0F)) {
                        float var10 = (var9[2] - var9[0]) * (var9[3] - var9[1]);
                        if (var10 < var3) {
                           var2 = var4;
                           var3 = var10;
                        }
                     }
                  }
               }
            }
         }

         if (var2 < 0) {
            this.say(var1 ? "Возьмите деталь с верстака и вставьте её на место по стрелке" : "Нажмите на деталь, удерживайте и тяните её по стрелке", 1800L);
         } else {
            this.dragGroup = var2;
            this.grabX = this.mx;
            this.grabY = this.my;
            this.grabF = this.pullF[var2];
            this.sound(SoundEvents.ARMOR_EQUIP_IRON, 0.3F, 1.5F);
         }
      }
   }

   private void grabSwap() {
      if (!this.swapDrag) {
         int var1 = NODE_PART[this.defect];
         if (this.swapPhase == 0 && !this.faultyGone) {
            float[] var2 = this.gunRect(var1);
            if (this.mx < var2[0] - 6.0F || this.mx > var2[2] + 6.0F || this.my < var2[1] - 6.0F || this.my > var2[3] + 6.0F) {
               this.say("Возьмите треснувшую деталь и отнесите её в утиль", 1800L);
               return;
            }

            this.swapDrag = true;
            this.swapDx = this.mx - (var2[0] + var2[2]) / 2.0F;
            this.swapDy = this.my - (var2[1] + var2[3]) / 2.0F;
            this.swapX = this.mx - this.swapDx;
            this.swapY = this.my - this.swapDy;
            this.sound(SoundEvents.ARMOR_EQUIP_IRON, 0.3F, 1.2F);
         } else if (this.swapPhase == 1) {
            if (!inside(this.shelfRect, this.mx, this.my)) {
               this.say("Возьмите новую деталь с полки слева", 1800L);
               return;
            }

            this.swapDrag = true;
            this.swapDx = 0.0F;
            this.swapDy = 0.0F;
            this.swapX = this.mx;
            this.swapY = this.my;
            this.sound(SoundEvents.ARMOR_EQUIP_IRON, 0.3F, 1.6F);
         }
      }
   }

   private void beginOp(int var1) {
      this.lastEventMs = var1;
      this.opStartWall = System.currentTimeMillis();
      this.motion = 0.0F;
      this.working = false;
      this.budget.restart();
      this.strokes.reset();
      this.combo = 0;
      this.lastStrokeAt = 0L;

      for (FLPVShiftMotion.Orbit var5 : this.orbits) {
         var5.reset();
      }

      this.boltOrbit.reset();
      Arrays.fill(this.polishClean, 0.0F);
      Arrays.fill(this.scan, 0.0F);
      Arrays.fill(this.checked, false);
      this.holeIdx = 0;
      this.drilling = false;
      this.drillMs = 0.0F;
      this.found = false;
      this.chimed = false;
      this.oil = 0.0F;
      this.oiling = false;
      this.dragGroup = -1;
      this.swapPhase = 0;
      this.swapDrag = false;
      this.faultyGone = false;
      this.spareIn = false;
      this.boltTurn = 0.0F;
   }

   private void nextOp(int var1, long var2) {
      FLPVShiftGames.Op var4 = this.ops[this.cur];
      this.send(4, this.cur, var1);
      switch (var4.type()) {
         case 3:
            this.crackKnown = true;
            break;
         case 4:
            Arrays.fill(this.smudgeClean, 1.0F);
            break;
         case 5:
            this.wasteAt = var2;
         case 6:
         case 7:
         default:
            break;
         case 8:
            Arrays.fill(this.pullF, 1.0F);
            break;
         case 9:
            Arrays.fill(this.pullF, 0.0F);
      }

      this.cur++;
      this.sound(SoundEvents.ANVIL_PLACE, 0.22F, 1.8F);
      this.sound(SoundEvents.IRON_TRAPDOOR_CLOSE, 0.45F, 1.4F);
      if (this.cur >= this.ops.length) {
         this.motion = 1.0F;
         this.working = false;
         this.finished = true;
         this.finishedAt = var2;
         this.sound(SoundEvents.ANVIL_USE, 0.3F, 1.6F);
      } else {
         this.beginOp(var1);
      }
   }

   @Override
   protected void update(float var1) {
      long var2 = System.currentTimeMillis();
      if (this.finished) {
         if (this.serverReplied && var2 - this.finishedAt > (this.serverOk ? 2600L : 4200L)) {
            this.closeApp();
         }

         if (!this.serverReplied && var2 - this.finishedAt > 9000L) {
            this.serverReplied = true;
            this.serverOk = false;
            this.serverMessage = "Сервер не ответил.";
            this.finishedAt = var2;
         }
      } else {
         if (this.startNs == 0L) {
            if (this.inTransition()) {
               return;
            }

            this.startNs = System.nanoTime();
            this.send(0, 0, 0);
            this.beginOp(0);
            this.sound(SoundEvents.ARMOR_EQUIP_IRON, 0.4F, 0.8F);
         }

         int var4 = this.clockMs();
         if (var4 > this.limitMs) {
            this.send(3, 0, var4);
            this.finished = true;
            this.serverReplied = true;
            this.serverOk = false;
            this.serverMessage = "Время смены вышло: работа не закончена.";
            this.finishedAt = var2;
         } else if (this.cur < this.ops.length) {
            FLPVShiftGames.Op var5 = this.ops[this.cur];
            float var6 = var1 * 1000.0F;
            this.budget.tick(var6, var5.ms(), 400.0F);
            this.layout();
            this.working = false;
            boolean var7;
            if (this.bot) {
               var7 = this.botStep(var5, var4);
            } else {
               var7 = switch (var5.type()) {
                  case 3 -> this.stepFind(var6);
                  case 4 -> this.stepScrub(var5, 3, this.smudgeClean);
                  case 5, 6, 10 -> this.stepStrokes(var5, var2);
                  case 7 -> this.stepScrub(var5, var5.count(), this.polishClean);
                  case 8 -> this.stepPull(false);
                  case 9 -> this.stepPull(true);
                  case 11 -> this.stepSwap(var5);
                  case 12 -> this.stepOil(var5, var6);
                  case 13 -> this.stepDrill(var5, var6);
                  default -> true;
               };
            }

            if (var7 && var4 >= this.lastEventMs + var5.ms()) {
               this.nextOp(var4, var2);
            }
         }
      }
   }

   private float shownFraction() {
      if (this.cur >= this.ops.length) {
         return 1.0F;
      } else {
         FLPVShiftGames.Op var1 = this.ops[this.cur];
         float var2 = Mth.clamp((float)(this.clockMs() - this.lastEventMs) / var1.ms(), 0.0F, 1.0F);
         return Math.min(this.motion, var2);
      }
   }

   private boolean botStep(FLPVShiftGames.Op var1, int var2) {
      float var3 = Mth.clamp((float)(var2 - this.lastEventMs) / var1.ms(), 0.0F, 1.0F);
      int var4 = Math.max(1, var1.count());
      this.motion = var3;
      this.working = var3 < 1.0F;
      switch (var1.type()) {
         case 3:
            this.found = true;
            break;
         case 4:
            for (int var8 = 0; var8 < this.smudgeClean.length; var8++) {
               this.smudgeClean[var8] = Mth.clamp(var3 * this.smudgeClean.length - var8, 0.0F, 1.0F);
            }
         case 5:
         case 6:
         case 10:
         default:
            break;
         case 7:
            for (int var7 = 0; var7 < this.polishClean.length; var7++) {
               this.polishClean[var7] = var7 < var4 ? Mth.clamp(var3 * var4 - var7, 0.0F, 1.0F) : 1.0F;
            }
            break;
         case 8:
            for (int var6 = 0; var6 < this.pullF.length; var6++) {
               this.pullF[var6] = Mth.clamp(var3 * this.pullF.length - var6, 0.0F, 1.0F);
            }
            break;
         case 9:
            for (int var5 = 0; var5 < this.pullF.length; var5++) {
               this.pullF[var5] = 1.0F - Mth.clamp(var3 * this.pullF.length - var5, 0.0F, 1.0F);
            }
            break;
         case 11:
            this.swapPhase = Math.min(2, (int)(var3 * 3.0F));
            this.faultyGone = var3 >= 0.33333334F;
            this.spareIn = var3 >= 0.6666667F;
            this.boltTurn = Mth.clamp(var3 * 3.0F - 2.0F, 0.0F, 1.0F);
            break;
         case 12:
            this.oil = var3;
            break;
         case 13:
            this.holeIdx = Math.min(var4, (int)(var3 * var4));
            this.drilling = this.holeIdx < var4;
            this.drillMs = (var3 * var4 - this.holeIdx) * var1.ms() / var4;
      }

      return var3 >= 1.0F;
   }

   private boolean stepStrokes(FLPVShiftGames.Op var1, long var2) {
      int var4 = var1.type();
      int var5 = Math.max(1, var1.count());
      boolean var6;
      float var7;
      float var8;
      if (var4 == 5) {
         var6 = Math.abs(this.mx - this.cutX) <= 90.0F && Math.abs(this.my - this.barY) <= 110.0F;
         var7 = this.my;
         var8 = 46.0F;
      } else if (var4 == 6) {
         var6 = this.mx >= this.barX0 - 40.0F && this.mx <= this.barX0 + this.barLen + 40.0F && Math.abs(this.my - this.barY) <= this.thick / 2.0F + 50.0F;
         var7 = this.mx;
         var8 = Math.max(60.0F, 0.45F * this.barLen);
      } else {
         var6 = this.mx >= this.boreX0 - 40.0F && this.mx <= this.boreX1 + 40.0F && Math.abs(this.my - this.boreY) <= 60.0F;
         var7 = this.mx;
         var8 = Math.max(70.0F, 0.7F * (this.boreX1 - this.boreX0));
      }

      if (this.lmbDown && var6) {
         int var9 = this.strokes.count();
         float var10 = this.strokes.feed(var7, var8);
         this.motion = Math.min(1.0F, this.motion + this.budget.spend(var10 / var5, 0.12F));
         this.working = var10 > 5.0E-4F;
         if (this.strokes.count() != var9) {
            this.beat(var2, (float)var1.ms() / var5);
         }

         return this.motion >= 0.999F;
      } else {
         this.strokes.lose();
         this.motion = Math.min(1.0F, this.motion + this.budget.spend(0.0F, 0.12F));
         return this.motion >= 0.999F;
      }
   }

   private void beat(long var1, float var3) {
      float var4 = this.lastStrokeAt == 0L ? var3 : (float)(var1 - this.lastStrokeAt);
      this.lastStrokeAt = var1;
      boolean var5 = Math.abs(var4 - var3) <= var3 * 0.4F;
      this.combo = var5 ? this.combo + 1 : 0;
      this.sound(SoundEvents.GRINDSTONE_USE, 0.22F, var5 ? Math.min(1.9F, 1.25F + this.combo * 0.06F) : 0.9F);
   }

   private boolean stepScrub(FLPVShiftGames.Op var1, int var2, float[] var3) {
      float var4 = FLPVShiftGames.scrubTurns(var1.ms(), var2);
      int var5 = -1;
      float var6 = Float.MAX_VALUE;

      for (int var7 = 0; var7 < var2; var7++) {
         if (!(var3[var7] >= 1.0F)) {
            float var8 = (float)Math.hypot(this.mx - this.spotX[var7], this.my - this.spotY[var7]);
            if (var8 <= this.spotR[var7] + 22.0F && var8 < var6) {
               var5 = var7;
               var6 = var8;
            }
         }
      }

      for (int var11 = 0; var11 < var2; var11++) {
         if (var11 != var5 || !this.lmbDown) {
            this.orbits[var11].lose();
         }
      }

      float var12 = 0.0F;
      if (var5 >= 0 && this.lmbDown) {
         var12 = this.orbits[var5].feed(this.spotX[var5], this.spotY[var5], this.mx, this.my, 8.0F, this.spotR[var5] + 22.0F);
      }

      float var13 = this.budget.spend(var12 / ((float) (Math.PI * 2) * var4 * var2), 0.0F);
      if (var5 >= 0 && var13 > 0.0F) {
         var3[var5] = Math.min(1.0F, var3[var5] + var13 * var2);
      }

      float var9 = 0.0F;

      for (int var10 = 0; var10 < var2; var10++) {
         var9 += var3[var10];
      }

      this.motion = var9 / var2;
      this.working = var12 > 0.002F;
      if (this.working) {
         if (var1.type() == 7) {
            this.workSound(SoundEvents.GRINDSTONE_USE, 0.1F, 1.9F, 240L);
         } else {
            this.workSound(SoundEvents.HONEY_BLOCK_SLIDE, 0.2F, 1.1F + 0.3F * this.motion, 280L);
         }
      }

      return this.motion >= 0.999F;
   }

   private boolean stepPull(boolean var1) {
      if (this.dragGroup >= 0) {
         float[] var2 = this.rail(this.dragGroup);
         if (this.lmbDown) {
            float var3 = (this.mx - this.grabX) * var2[0] + (this.my - this.grabY) * var2[1];
            this.pullF[this.dragGroup] = Mth.clamp(this.grabF + var3 / Math.max(1.0F, var2[2]), 0.0F, 1.0F);
            this.working = true;
            if (var1 ? this.pullF[this.dragGroup] <= 0.04F : this.pullF[this.dragGroup] >= 0.96F) {
               this.pullF[this.dragGroup] = var1 ? 0.0F : 1.0F;
               this.dragGroup = -1;
               this.sound(var1 ? SoundEvents.IRON_TRAPDOOR_CLOSE : SoundEvents.ARMOR_EQUIP_IRON, 0.4F, 1.5F);
            } else {
               this.workSound(SoundEvents.GRINDSTONE_USE, 0.06F, 1.2F, 200L);
            }
         } else {
            int var9 = this.dragGroup;
            this.dragGroup = -1;
            if (var1 ? this.pullF[var9] <= 0.2F : this.pullF[var9] >= 0.8F) {
               this.pullF[var9] = var1 ? 0.0F : 1.0F;
               this.sound(var1 ? SoundEvents.IRON_TRAPDOOR_CLOSE : SoundEvents.ARMOR_EQUIP_IRON, 0.4F, 1.5F);
            }
         }
      }

      float var8 = 0.0F;
      boolean var10 = true;

      for (float var7 : this.pullF) {
         var8 += var1 ? 1.0F - var7 : var7;
         if (var1 ? var7 > 0.0F : var7 < 1.0F) {
            var10 = false;
         }
      }

      this.motion = var8 / this.pullF.length;
      return var10;
   }

   private boolean stepFind(float var1) {
      for (int var2 = 0; var2 < NODE_PART.length; var2++) {
         float[] var3 = this.nodePoint(var2);
         boolean var4 = !this.found && Math.hypot(this.mx - var3[0], this.my - var3[1]) <= 46.0;
         this.scan[var2] = Mth.clamp(this.scan[var2] + (var4 ? var1 / 220.0F : -var1 / 500.0F), 0.0F, 1.0F);
         if (this.scan[var2] >= 1.0F && var2 != this.defect) {
            this.checked[var2] = true;
         }
      }

      if (!this.found && !this.chimed && this.scan[this.defect] >= 0.5F) {
         this.chimed = true;
         this.sound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.35F, 1.4F);
      }

      this.motion = this.found ? 1.0F : 0.0F;
      return this.found;
   }

   private boolean stepSwap(FLPVShiftGames.Op var1) {
      int var2 = NODE_PART[this.defect];
      float[] var3 = this.gunRect(var2);
      float var4 = (var3[0] + var3[2]) / 2.0F;
      float var5 = (var3[1] + var3[3]) / 2.0F;
      if (this.swapDrag) {
         if (this.lmbDown) {
            this.swapX = this.mx - this.swapDx;
            this.swapY = this.my - this.swapDy;
            this.working = true;
         } else {
            this.swapDrag = false;
            if (this.swapPhase == 0) {
               if (inside(this.binRect, this.mx, this.my)) {
                  this.faultyGone = true;
                  this.swapPhase = 1;
                  this.sound(SoundEvents.IRON_TRAPDOOR_CLOSE, 0.5F, 0.7F);
               } else {
                  this.sound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.get(), 0.3F, 0.7F);
               }
            } else if (this.swapPhase == 1) {
               if (Math.hypot(this.swapX - var4, this.swapY - var5) <= 70.0) {
                  this.spareIn = true;
                  this.swapPhase = 2;
                  this.sound(SoundEvents.ANVIL_PLACE, 0.3F, 1.4F);
               } else {
                  this.sound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.get(), 0.3F, 0.7F);
               }
            }
         }
      } else if (this.swapPhase == 2) {
         float var6 = FLPVShiftGames.scrubTurns(var1.ms(), 3);
         float var7 = 0.0F;
         if (this.lmbDown) {
            var7 = this.boltOrbit.feed(var4, var5, this.mx, this.my, 8.0F, 48.0F);
         } else {
            this.boltOrbit.lose();
         }

         float var8 = this.budget.spend(var7 / ((float) (Math.PI * 2) * var6) / 3.0F, 0.0F);
         this.boltTurn = Math.min(1.0F, this.boltTurn + var8 * 3.0F);
         this.working = var7 > 0.002F;
         if (this.working) {
            this.workSound(SoundEvents.GRINDSTONE_USE, 0.1F, 1.7F, 240L);
         }

         if (this.boltTurn >= 0.999F) {
            this.swapPhase = 3;
            this.sound(SoundEvents.ANVIL_PLACE, 0.3F, 1.8F);
         }
      }

      this.motion = this.swapPhase >= 3 ? 1.0F : (this.swapPhase + (this.swapPhase == 2 ? this.boltTurn : 0.0F)) / 3.0F;
      return this.swapPhase >= 3;
   }

   private boolean stepOil(FLPVShiftGames.Op var1, float var2) {
      float[] var3 = this.oilPoint(this.oilLine(), this.oil);
      this.oiling = this.lmbDown && Math.hypot(this.mx - var3[0], this.my - var3[1]) <= 36.0;
      if (this.oiling) {
         this.oil = Math.min(1.0F, this.oil + var2 / var1.ms());
         this.working = true;
         this.workSound(SoundEvents.HONEY_BLOCK_SLIDE, 0.18F, 1.4F + 0.2F * this.oil, 380L);
      }

      this.motion = this.oil;
      return this.oil >= 0.999F;
   }

   private boolean stepDrill(FLPVShiftGames.Op var1, float var2) {
      int var3 = Math.max(1, var1.count());
      float var4 = (float)var1.ms() / var3;
      if (this.holeIdx < var3 && this.drilling) {
         boolean var5 = Math.hypot(this.mx - this.holeX(this.holeIdx, var3), this.my - this.barY) <= 30.0;
         if (var5) {
            this.drillMs += var2;
            this.working = true;
            this.workSound(SoundEvents.GRINDSTONE_USE, 0.14F, 1.5F + 0.4F * this.drillMs / var4, 200L);
         }

         if (this.drillMs >= var4) {
            this.holeIdx++;
            this.drilling = false;
            this.drillMs = 0.0F;
            this.sound(SoundEvents.IRON_TRAPDOOR_CLOSE, 0.3F, 1.9F);
         }
      }

      this.motion = (this.holeIdx + (this.drilling ? Mth.clamp(this.drillMs / var4, 0.0F, 1.0F) : 0.0F)) / var3;
      return this.holeIdx >= var3;
   }

   private boolean hasPicture(int var1) {
      return this.baked == null || this.bakedOf[var1] >= 0;
   }

   private float sepOf(int var1) {
      for (int var2 = 0; var2 < PULL_PARTS.length; var2++) {
         for (int var6 : PULL_PARTS[var2]) {
            if (var6 == var1) {
               return this.pullF[var2];
            }
         }
      }

      return 0.0F;
   }

   private float[] gunRect(int var1) {
      return this.gunRectAt(var1, this.sepOf(var1));
   }

   private float[] gunRectAt(int var1, float var2) {
      int[] var3 = this.gun[var1];
      int[] var4 = RAIL[var1];
      float var5 = this.gunX + (var3[0] + var4[0] * this.moveK * var2) * this.gunK;
      float var6 = this.gunY + (var3[1] + var4[1] * this.moveK * var2) * this.gunK;
      return new float[]{var5, var6, var5 + var3[2] * this.gunK, var6 + var3[3] * this.gunK};
   }

   private float[] rail(int var1) {
      int var2 = PULL_LEAD[var1];
      float var3 = RAIL[var2][0] * this.moveK * this.gunK;
      float var4 = RAIL[var2][1] * this.moveK * this.gunK;
      float var5 = Math.max(1.0F, (float)Math.hypot(var3, var4));
      this.railTmp[0] = var3 / var5;
      this.railTmp[1] = var4 / var5;
      this.railTmp[2] = var5;
      return this.railTmp;
   }

   private void layoutBore() {
      int var1 = this.baked != null && this.bakedOf[5] < 0 ? 4 : 5;
      float[] var2 = this.gunRect(var1);
      this.boreX0 = var2[0];
      this.boreX1 = Math.max(var2[2], var2[0] + 100.0F);
      this.boreY = (var2[1] + var2[3]) / 2.0F;
   }

   private void layout() {
      if (this.game == 2) {
         this.adoptModel();
         float var1 = 110.0F * this.moveK;
         float var2 = 140.0F * this.moveK;
         float var3 = 84.0F * this.moveK;
         float var4 = Math.max(300.0F, Math.min(this.sx1 - this.sx0 - 310.0F, 980.0F));
         float var5 = Math.max(120.0F, this.sy1 - this.sy0 - 48.0F);
         this.gunK = Mth.clamp(Math.min(var4 / (this.gunW + var1 + var2), var5 / (this.gunH + var3)), 0.3F, 1.35F);
         this.gunX = (this.sx0 + this.sx1) / 2.0F - (this.gunW + var1 + var2) * this.gunK / 2.0F + var1 * this.gunK;
         this.gunY = this.sy0 + 40.0F + (var5 - (this.gunH + var3) * this.gunK) / 2.0F;
         this.binRect[0] = this.sx1 - 150.0F;
         this.binRect[1] = this.sy1 - 112.0F;
         this.binRect[2] = this.sx1 - 12.0F;
         this.binRect[3] = this.sy1 - 12.0F;
         this.shelfRect[0] = this.sx0 + 12.0F;
         this.shelfRect[1] = this.sy1 - 112.0F;
         this.shelfRect[2] = this.sx0 + 150.0F;
         this.shelfRect[3] = this.sy1 - 12.0F;
         this.layoutBore();

         for (int var6 = 0; var6 < this.smudgePart.length; var6++) {
            float[] var7 = this.gunRect(this.smudgePart[var6]);
            float var8 = var7[2] - var7[0];
            float var9 = var7[3] - var7[1];
            this.spotX[var6] = var7[0] + this.smudgeFx[var6] * var8;
            this.spotY[var6] = var7[1] + this.smudgeFy[var6] * var9;
            this.spotR[var6] = Mth.clamp(0.4F * Math.min(var8, var9), 16.0F, 30.0F);
         }
      } else {
         int var10 = this.cur >= this.ops.length ? 2 : this.cur / 4;
         int var11 = FLPVShiftGames.blankSize(FLPVShiftGames.blankOf(this.weapon, var10));
         float var12 = (this.sx0 + this.sx1) / 2.0F;
         float var13 = (this.sy0 + this.sy1) / 2.0F - 6.0F;
         this.stock = Math.min(560.0F, Math.max(240.0F, this.sx1 - this.sx0 - 140.0F));
         this.barLen = this.stock * (0.38F + 0.22F * var11);
         this.thick = 36.0F + 6.0F * var11;
         this.barX0 = var12 - this.barLen / 2.0F;
         this.barY = var13 + 8.0F;
         this.cutX = this.barX0 + this.barLen;
         if (this.cur < this.ops.length && this.ops[this.cur].type() == 7) {
            int var14 = Math.min(this.spotX.length, this.ops[this.cur].count());

            for (int var15 = 0; var15 < var14; var15++) {
               this.spotX[var15] = this.barX0 + this.barLen * (var15 + 1) / (var14 + 1.0F);
               this.spotY[var15] = this.barY;
               this.spotR[var15] = Mth.clamp(this.thick * 0.55F, 18.0F, 26.0F);
            }
         }
      }
   }

   private int oilLine() {
      int var1 = 0;

      for (int var2 = 0; var2 < this.cur && var2 < this.ops.length; var2++) {
         if (this.ops[var2].type() == 12) {
            var1++;
         }
      }

      return Math.min(1, var1);
   }

   private void panel(float var1, float var2, float var3, float var4, int var5, int var6) {
      this.plate(var1, var2, var3, var4, 3, var6, var5, mix(var5, -1, 0.06F), mix(var5, -16777216, 0.25F), false);
   }

   private static int tone(int var0, float var1) {
      int var2 = Mth.clamp(Math.round((var0 >>> 24 & 0xFF) * var1), 0, 255);
      return var2 << 24 | var0 & 16777215;
   }

   private static String clock(int var0) {
      int var1 = (Math.max(0, var0) + 999) / 1000;
      return var1 / 60 + ":" + (var1 % 60 < 10 ? "0" : "") + var1 % 60;
   }

   private float pulse(long var1, float var3) {
      return 0.5F + 0.5F * (float)Math.sin((float)var1 / var3);
   }

   private void crateSlots(float var1, float var2) {
      PvdCargo var3 = FLPVShiftModes.cargo(this.mode);
      if (var3 != null) {
         float var4 = var1 - this.quota * 17;

         for (int var5 = 0; var5 < this.quota; var5++) {
            boolean var6 = var5 < this.shiftsDone || this.finished && this.serverOk && var5 == this.shiftsDone;
            this.fill(var4 + var5 * 17, var2 - 8.0F, var4 + var5 * 17 + 14.0F, var2 + 8.0F, var6 ? var3.colour : -12437202);
            if (var5 == this.shiftsDone && !var6) {
               this.outline(var4 + var5 * 17, var2 - 8.0F, var4 + var5 * 17 + 14.0F, var2 + 8.0F, 1.5F, -998837);
            }
         }
      }
   }

   private String normLine() {
      return "СМЕНА " + Math.min(this.quota, this.shiftsDone + 1) + " ИЗ " + this.quota + (this.mode == 0 ? "" : " · " + FLPVShiftModes.title(this.mode));
   }

   @Override
   protected void draw() {
      this.baseLayer();
      long var1 = System.currentTimeMillis();
      this.fill(0.0F, 0.0F, this.W, this.H, -435221237);
      float var3 = Math.min(this.W - 60.0F, 1240.0F);
      float var4 = Math.min(this.H - 30.0F, 690.0F);
      float var5 = (this.W - var3) / 2.0F;
      float var6 = (this.H - var4) / 2.0F;
      float var7 = var5 + var3;
      float var8 = var6 + var4;
      this.panel(var5, var6, var7, var8, -15001837, var1 - this.refusedFlashAt < 300L ? -38050 : -12437202);
      this.absorb(var5, var6, var7, var8, () -> {});
      this.header(var5, var6, var7);
      this.strip(var5 + 16.0F, var6 + 92.0F, var7 - 16.0F);
      this.bench(var5 + 16.0F, var6 + 136.0F, var7 - 16.0F, var8 - 70.0F, var1);
      this.footer(var5, var8 - 62.0F, var7, var8, var1);
      if (this.finished) {
         this.end(var5, var6, var7, var8, var1);
      }
   }

   private void header(float var1, float var2, float var3) {
      this.panel(var1 + 10.0F, var2 + 10.0F, var3 - 10.0F, var2 + 82.0F, -14343910, -12437202);
      this.pixelArt(PixelIcons.of("wrench"), var1 + 30.0F, var2 + 26.0F, 2.5F, -998837);
      this.textMid("СТАНОК · " + (this.game == 1 ? "ИЗГОТОВЛЕНИЕ ДЕТАЛЕЙ" : "ЧИСТКА И РЕМОНТ ОРУЖИЯ"), var1 + 82.0F, var2 + 32.0F, 22.0F, -1, 0);
      this.textMid(FLPVWeaponAssembly.title(this.weapon) + "   ·   " + this.normLine(), var1 + 82.0F, var2 + 62.0F, 16.0F, -998837, 0);
      this.crateSlots(var3 - 236.0F, var2 + 46.0F);
      int var4 = this.limitMs - this.clockMs();
      this.panel(var3 - 214.0F, var2 + 20.0F, var3 - 24.0F, var2 + 72.0F, -13620959, -12437202);
      this.textMid(this.startNs == 0L ? clock(this.limitMs) : clock(var4), var3 - 34.0F, var2 + 40.0F, 24.0F, var4 < 20000 ? -38050 : -1, 2);
      this.textMid("ДО КОНЦА СМЕНЫ", var3 - 34.0F, var2 + 62.0F, 10.0F, -10858689, 2);
      this.pixelArt(PixelIcons.of("clock"), var3 - 204.0F, var2 + 30.0F, 2.0F, -10858689);
   }

   private void strip(float var1, float var2, float var3) {
      int var4 = this.ops.length;
      float var5 = 4.0F;
      float var6 = (var3 - var1 - var5 * (var4 - 1)) / var4;

      for (int var7 = 0; var7 < var4; var7++) {
         float var8 = var1 + var7 * (var6 + var5);
         float var9 = var8 + var6;
         boolean var10 = var7 < this.cur;
         boolean var11 = var7 == this.cur && !this.finished;
         int var12 = var10 ? tone(-11744401, 0.7F) : (var11 ? -998837 : -12437202);
         int var13 = var10 ? -15457508 : (var11 ? -13160410 : -13620959);
         this.plate(var8, var2, var9, var2 + 30.0F, 2, var12, var13, mix(var13, -1, 0.05F), mix(var13, -16777216, 0.2F), false);
         if (var11) {
            this.fill(var8 + 3.0F, var2 + 25.0F, var8 + 3.0F + (var9 - var8 - 6.0F) * Mth.clamp(this.shownFraction(), 0.0F, 1.0F), var2 + 28.0F, -998837);
         }

         this.textMid(String.valueOf(var7 + 1), (var8 + var9) / 2.0F, var2 + 14.0F, 12.0F, var10 ? -11744401 : (var11 ? -998837 : -10858689), 1);
      }
   }

   private void bench(float var1, float var2, float var3, float var4, long var5) {
      this.panel(var1, var2, var3, var4, -12371409, -12437202);
      this.clip(var1 + 3.0F, var2 + 3.0F, var3 - 3.0F, var4 - 3.0F);

      for (float var7 = var1 + 24.0F; var7 < var3; var7 += 24.0F) {
         this.fill(var7, var2 + 3.0F, var7 + 1.0F, var4 - 3.0F, -11779274);
      }

      for (float var9 = var2 + 24.0F; var9 < var4; var9 += 24.0F) {
         this.fill(var1 + 3.0F, var9, var3 - 3.0F, var9 + 1.0F, -11779274);
      }

      this.unclip();
      FLPVShiftGames.Op var10 = this.cur < this.ops.length ? this.ops[this.cur] : null;
      String var8 = var10 == null ? "ГОТОВО" : "ОПЕРАЦИЯ " + (this.cur + 1) + " ИЗ " + this.ops.length + " · " + var10.name();
      this.textMid(this.fit(var8, 14.0F, var3 - var1 - 32.0F), var1 + 16.0F, var2 + 20.0F, 14.0F, -1840399, 0);
      this.sx0 = var1 + 20.0F;
      this.sx1 = var3 - 20.0F;
      this.sy0 = var2 + 36.0F;
      this.sy1 = var2 + (var4 - var2) * 0.8F;
      this.ax0 = var1 + 20.0F;
      this.ax1 = var3 - 20.0F;
      this.ay0 = this.sy1 + 6.0F;
      this.ay1 = var4 - 6.0F;
      this.layout();
      if (this.game == 1) {
         this.drawBlank(var10, var5);
      } else {
         this.drawGun(var10, var5);
      }

      if (var10 != null && !this.finished && this.startNs != 0L) {
         this.drawTool(var10, var5);
      }

      this.statusStrip(var10, var5);
   }

   private void statusStrip(FLPVShiftGames.Op var1, long var2) {
      if (var1 != null) {
         float var4 = Mth.clamp(this.shownFraction(), 0.0F, 1.0F);
         float var5 = this.ax0 + 10.0F;
         float var6 = this.ax1 - 100.0F;
         this.fill(var5, this.ay0 + 4.0F, var6, this.ay0 + 16.0F, -14804459);
         this.outline(var5, this.ay0 + 4.0F, var6, this.ay0 + 16.0F, 1.0F, -12437202);
         this.fill(var5 + 2.0F, this.ay0 + 6.0F, var5 + 2.0F + (var6 - var5 - 4.0F) * var4, this.ay0 + 14.0F, this.working ? -11744401 : -998837);
         this.textMid(Math.round(var4 * 100.0F) + " %", this.ax1 - 14.0F, this.ay0 + 10.0F, 14.0F, this.working ? -11744401 : -6385282, 2);
         String var7 = this.currentHint(var2, var1);
         if (!var7.isEmpty()) {
            this.textMid(this.fit(var7, 14.0F, this.ax1 - this.ax0 - 40.0F), (this.ax0 + this.ax1) / 2.0F, this.ay0 + 34.0F, 14.0F, -1, 1);
         }

         int var8 = var1.type();
         if (var8 == 5 || var8 == 6 || var8 == 10) {
            float var9 = (float)var1.ms() / Math.max(1, var1.count());
            float var10 = this.ax0 + 50.0F;
            float var11 = this.ax0 + 330.0F;
            float var12 = this.ay0 + 58.0F;
            float var13 = (float)((var2 - this.opStartWall) % (long)(2.0F * var9)) / (2.0F * var9);
            float var14 = var13 < 0.5F ? var13 * 2.0F : 2.0F - var13 * 2.0F;
            this.textMid("РИТМ", this.ax0 + 10.0F, var12, 11.0F, -10858689, 0);
            this.fill(var10, var12 - 1.0F, var11, var12 + 1.0F, -12437202);
            this.circle(var10, var12, 5.0F, tone(-998837, 0.35F));
            this.circle(var11, var12, 5.0F, tone(-998837, 0.35F));
            this.circle(Mth.lerp(var14, var10, var11), var12, 7.0F, this.working ? -11744401 : -998837);
            if (this.combo >= 2) {
               this.textMid("В РИТМЕ  x" + this.combo, var11 + 22.0F, var12, 13.0F, -11744401, 0);
            }
         }
      }
   }

   private String currentHint(long var1, FLPVShiftGames.Op var3) {
      if (var1 < this.hintUntil && !this.hint.isEmpty()) {
         return this.hint;
      } else if (this.startNs != 0L && !this.finished && var3 != null) {
         return switch (var3.type()) {
            case 3 -> "Водите лупой по деталям: трещину видно вблизи. Найдёте — нажмите на неё";
            case 4 -> "Наведите губку на пятно, зажмите ЛКМ и трите круговыми движениями";
            case 5 -> "Зажмите ЛКМ и пилите вверх-вниз по красной линии, в ритме метронома";
            case 6 -> "Зажмите ЛКМ и водите напильник вдоль детали туда-обратно";
            case 7 -> "Зажмите ЛКМ и полируйте тусклые пятна круговыми движениями";
            case 8 -> "Нажмите на деталь, удерживайте и тяните её по стрелке из оружия";
            case 9 -> "Нажмите на деталь, удерживайте и вставьте её обратно по стрелке";
            case 10 -> "Зажмите ЛКМ и водите шомпол вдоль ствола туда-обратно";
            case 11 -> this.swapPhase == 0
               ? "Перетащите треснувшую деталь в утиль (справа)"
               : (this.swapPhase == 1 ? "Возьмите новую деталь с полки (слева) и поставьте на место" : "Зажмите ЛКМ и затяните болт круговыми движениями");
            case 12 -> "Зажмите ЛКМ на масленке-точке и ведите её по линии";
            case 13 -> this.drilling ? "Держите сверло над меткой" : "Наведите сверло на светящуюся метку и нажмите";
            default -> "";
         };
      } else {
         return "";
      }
   }

   private void drawTool(FLPVShiftGames.Op var1, long var2) {
      if (!(this.mx < this.sx0) && !(this.mx > this.sx1) && !(this.my < this.sy0 - 10.0F) && !(this.my > this.sy1 + 10.0F)) {
         int var4 = var1.type();
         boolean var5 = this.lmbDown;
         switch (var4) {
            case 3:
               this.toolLoupe(this.mx, this.my, var2);
               break;
            case 4:
               this.toolSponge(this.mx, this.my, var5, false, var2);
               break;
            case 5:
               this.toolSaw(
                  Math.abs(this.mx - this.cutX) <= 90.0F ? this.cutX : this.mx,
                  Mth.clamp(this.my, this.barY - 110.0F, this.barY + 110.0F),
                  this.working,
                  var2
               );
               break;
            case 6:
               this.toolFile(Mth.clamp(this.mx, this.barX0 - 20.0F, this.barX0 + this.barLen + 20.0F), this.working, var2);
               break;
            case 7:
               this.toolSponge(this.mx, this.my, var5, true, var2);
            case 8:
            case 9:
            case 10:
            case 11:
            default:
               break;
            case 12:
               this.toolCan(this.mx, this.my, var5, var2);
               break;
            case 13:
               this.toolDrill(this.mx, this.my, var2);
         }
      }
   }

   private void toolSponge(float var1, float var2, boolean var3, boolean var4, long var5) {
      float var7 = var3 ? 42.0F : 46.0F;
      float var8 = var3 ? 25.0F : 28.0F;
      int var9 = tone(var4 ? -1450291 : -1652662, 0.92F);
      int var10 = var4 ? -4148838 : -4680146;
      this.fill(var1 - var7 / 2.0F + 3.0F, var2 - var8 / 2.0F + 5.0F, var1 + var7 / 2.0F + 3.0F, var2 + var8 / 2.0F + 5.0F, 1073741824);
      this.plate(
         var1 - var7 / 2.0F,
         var2 - var8 / 2.0F,
         var1 + var7 / 2.0F,
         var2 + var8 / 2.0F,
         2,
         var10,
         var9,
         mix(var9, -1, 0.25F),
         mix(var9, -16777216, 0.15F),
         false
      );
      if (!var4) {
         for (int var11 = 0; var11 < 6; var11++) {
            this.circle(var1 - var7 / 2.0F + 9.0F + var11 % 3 * 13, var2 - 4.0F + var11 / 3 * 9, 2.2F, var10);
         }
      } else {
         for (float var14 = var1 - var7 / 2.0F + 6.0F; var14 < var1 + var7 / 2.0F - 6.0F; var14 += 8.0F) {
            this.line(var14, var2 - var8 / 2.0F + 4.0F, var14 + 4.0F, var2 + var8 / 2.0F - 4.0F, 1.0F, tone(var10, 0.6F));
         }
      }

      if (var3 && this.working) {
         for (int var15 = 0; var15 < 4; var15++) {
            float var12 = var1 + (float)Math.sin(var5 / 90.0 + var15 * 1.7) * (var7 / 2.0F + 7.0F);
            float var13 = var2 + (float)Math.cos(var5 / 110.0 + var15 * 2.3) * (var8 / 2.0F + 5.0F);
            this.circle(var12, var13, 2.6F + var15 % 2, tone(var4 ? -998837 : -854278, 0.85F));
         }
      }
   }

   private void toolSaw(float var1, float var2, boolean var3, long var4) {
      float var6 = 112.0F;
      float var7 = var2 - var6 / 2.0F;
      float var8 = var2 + var6 / 2.0F;
      float var9 = var3 ? (float)Math.sin(var4 / 30.0) * 1.2F : 0.0F;
      var1 += var9;
      this.fill(var1 - 4.0F, var7, var1 + 4.0F, var8, tone(-7891805, 0.95F));
      this.outline(var1 - 4.0F, var7, var1 + 4.0F, var8, 1.0F, -13945792);

      for (float var10 = var7 + 4.0F; var10 < var8 - 4.0F; var10 += 7.0F) {
         this.triangle(var1 - 4.0F, var10, var1 - 4.0F, var10 + 6.0F, var1 - 11.0F, var10 + 3.0F, -11115921);
      }

      this.plate(var1 - 10.0F, var7 - 34.0F, var1 + 10.0F, var7, 2, -10600414, -7708104, mix(-7708104, -1, 0.15F), mix(-7708104, -16777216, 0.2F), false);
      if (var3) {
         for (int var12 = 0; var12 < 4; var12++) {
            this.circle(
               var1 + (float)Math.sin(var4 / 55.0 + var12 * 2) * 9.0F,
               this.barY - this.thick / 2.0F + 2.0F + (float)Math.cos(var4 / 40.0 + var12) * 5.0F,
               1.8F,
               -998837
            );
         }
      }
   }

   private void toolFile(float var1, boolean var2, long var3) {
      float var5 = this.barY - this.thick / 2.0F - 12.0F;
      this.fill(var1 - 62.0F, var5 - 6.0F, var1 + 70.0F, var5 + 6.0F, tone(-7891805, 0.95F));
      this.outline(var1 - 62.0F, var5 - 6.0F, var1 + 70.0F, var5 + 6.0F, 1.0F, -13945792);

      for (float var6 = var1 - 56.0F; var6 < var1 + 66.0F; var6 += 6.0F) {
         this.line(var6, var5 - 5.0F, var6 + 3.0F, var5 + 5.0F, 1.0F, -11115921);
      }

      this.plate(var1 - 118.0F, var5 - 8.0F, var1 - 62.0F, var5 + 8.0F, 2, -10600414, -7708104, mix(-7708104, -1, 0.15F), mix(-7708104, -16777216, 0.2F), false);
      if (var2) {
         for (int var7 = 0; var7 < 4; var7++) {
            this.circle(
               var1 + (float)Math.sin(var3 / 50.0 + var7 * 2) * 18.0F, var5 + 9.0F + (float)Math.abs(Math.cos(var3 / 40.0 + var7)) * 5.0F, 1.6F, -998837
            );
         }
      }
   }

   private void toolDrill(float var1, float var2, long var3) {
      float var5 = this.drilling
         ? Mth.clamp(this.drillMs / Math.max(1.0F, (float)this.ops[this.cur].ms() / Math.max(1, this.ops[this.cur].count())), 0.0F, 1.0F)
         : 0.0F;
      float var6 = this.working ? (float)Math.sin(var3 / 22.0) * 1.4F : 0.0F;
      float var7 = var1 + var6;
      float var8 = var2 - 6.0F + var5 * this.thick * 0.35F;
      this.fill(var7 - 3.0F, var8 - 70.0F, var7 + 3.0F, var8, tone(-3489614, 0.95F));
      this.triangle(var7 - 3.0F, var8, var7 + 3.0F, var8, var7, var8 + 9.0F, tone(-3489614, 0.95F));

      for (float var9 = var8 - 66.0F; var9 < var8 - 4.0F; var9 += 8.0F) {
         this.line(var7 - 3.0F, var9 + 4.0F, var7 + 3.0F, var9, 1.0F, -11115921);
      }

      this.plate(
         var7 - 16.0F, var8 - 118.0F, var7 + 16.0F, var8 - 70.0F, 2, -13945792, -11115921, mix(-11115921, -1, 0.15F), mix(-11115921, -16777216, 0.2F), false
      );
      this.fill(var7 - 5.0F, var8 - 130.0F, var7 + 5.0F, var8 - 118.0F, -7891805);
   }

   private void toolLoupe(float var1, float var2, long var3) {
      boolean var5 = false;

      for (int var6 = 0; var6 < NODE_PART.length; var6++) {
         if (var6 == this.defect && this.scan[var6] > 0.3F) {
            var5 = true;
         }
      }

      this.circle(var1, var2, 30.0F, tone(-10832651, 0.1F));
      this.ring(var1, var2, 30.0F, 4.0F, var5 ? -998837 : -2305342);
      this.ring(var1 - 8.0F, var2 - 9.0F, 10.0F, 1.5F, tone(-1, 0.45F));
      this.line(var1 + 21.0F, var2 + 21.0F, var1 + 46.0F, var2 + 46.0F, 7.0F, -10600414);
      this.line(var1 + 21.0F, var2 + 21.0F, var1 + 46.0F, var2 + 46.0F, 4.0F, -7708104);
   }

   private void toolCan(float var1, float var2, boolean var3, long var4) {
      this.plate(
         var1 - 20.0F, var2 - 4.0F, var1 + 12.0F, var2 + 20.0F, 2, -13945792, -11567184, mix(-11567184, -1, 0.2F), mix(-11567184, -16777216, 0.2F), false
      );
      this.line(var1 + 10.0F, var2 + 2.0F, var1 + 34.0F, var2 - 14.0F, 4.0F, -7891805);
      this.line(var1 - 16.0F, var2 - 4.0F, var1 - 6.0F, var2 - 16.0F, 3.0F, -11115921);
      if (var3 && this.oiling) {
         this.circle(var1 + 36.0F, var2 - 10.0F + (float)(var4 / 90L % 3L) * 5.0F, 2.6F, -1525686);
      }
   }

   private void drawGunPart(int var1, float[] var2, int var3) {
      if (this.baked != null) {
         int var4 = this.bakedOf[var1];
         if (var4 >= 0 && var4 < this.baked.parts().length) {
            this.tex(this.baked.parts()[var4], var2[0], var2[1], var2[2], var2[3], var3);
         }
      }
   }

   private void drawGhost(int var1, float[] var2, int var3) {
      if (this.baked != null) {
         int var4 = this.bakedOf[var1];
         if (var4 >= 0 && var4 < this.baked.ghosts().length) {
            this.tex(this.baked.ghosts()[var4], var2[0], var2[1], var2[2], var2[3], var3);
         }
      }
   }

   private void drawArrow(float var1, float var2, float var3, float var4, int var5) {
      this.line(var1, var2, var3, var4, 3.0F, var5);
      float var6 = Math.max(1.0F, (float)Math.hypot(var3 - var1, var4 - var2));
      float var7 = (var3 - var1) / var6;
      float var8 = (var4 - var2) / var6;
      this.triangle(
         var3 + var7 * 8.0F,
         var4 + var8 * 8.0F,
         var3 - var7 * 6.0F - var8 * 7.0F,
         var4 - var8 * 6.0F + var7 * 7.0F,
         var3 - var7 * 6.0F + var8 * 7.0F,
         var4 - var8 * 6.0F - var7 * 7.0F,
         var5
      );
   }

   private void drawGun(FLPVShiftGames.Op var1, long var2) {
      int var4 = var1 == null ? -1 : var1.type();
      this.textMid(
         this.cur >= this.ops.length ? "ГОТОВО" : "НА ВЕРСТАКЕ · " + FLPVWeaponAssembly.title(this.weapon),
         (this.sx0 + this.sx1) / 2.0F,
         this.sy0 + 6.0F,
         18.0F,
         -998837,
         1
      );
      if (this.baked == null) {
         this.textMid(
            this.modelTried ? "Модель оружия TaCZ не загрузилась" : "ВЕРСТАК ГОТОВИТСЯ…",
            (this.sx0 + this.sx1) / 2.0F,
            (this.sy0 + this.sy1) / 2.0F,
            16.0F,
            this.modelTried ? -38050 : -6385282,
            1
         );
      }

      int var5 = NODE_PART[this.defect];
      boolean var6 = this.crackKnown;
      boolean var7 = this.cur > 4 || this.cur == 4 && this.spareIn;
      if ((var4 == 8 || var4 == 9) && !this.finished) {
         boolean var8 = var4 == 9;

         for (int var9 = 0; var9 < PULL_PARTS.length; var9++) {
            if (var8 ? !(this.pullF[var9] <= 0.0F) : !(this.pullF[var9] >= 1.0F)) {
               for (int var13 : PULL_PARTS[var9]) {
                  if (this.hasPicture(var13)) {
                     this.drawGhost(var13, this.gunRectAt(var13, var8 ? 0.0F : 1.0F), tone(-998837, 0.35F + 0.4F * this.pulse(var2 + var9 * 200L, 160.0F)));
                  }
               }
            }
         }
      }

      for (int var17 = 0; var17 < this.gun.length; var17++) {
         if (this.hasPicture(var17)) {
            float[] var21 = this.gunRect(var17);
            int var24 = -1;
            if (var17 == var5) {
               if (var4 == 11 && (this.swapDrag && this.swapPhase == 0 || this.faultyGone && !this.spareIn)) {
                  this.drawGhost(var17, var21, tone(-1, 0.45F));
                  continue;
               }

               if (var6) {
                  var24 = mix(-1, -38050, 0.45F);
               }

               if (var7) {
                  var24 = mix(-1, -11744401, 0.5F);
               }
            }

            this.drawGunPart(var17, var21, var24);
         }
      }

      if (this.cur <= 2) {
         float var18 = this.cur == 2 ? this.motion : 0.0F;
         float var22 = Math.max(6.0F, (this.boreX1 - this.boreX0) / 12.0F);

         for (int var25 = 0; var25 < var22; var25++) {
            float var27 = this.boreX0 + (this.boreX1 - this.boreX0) * (var25 + 0.5F) / var22;
            this.fill(var27 - 3.0F, this.boreY - 3.0F, var27 + 3.0F, this.boreY + 3.0F, tone(-15067630, 0.8F * (1.0F - var18)));
         }
      }

      for (int var19 = 0; var19 < this.smudgePart.length; var19++) {
         this.drawSmudge(var19, var1, var2);
      }

      this.drawOil(var1, var2);
      if ((var4 == 8 || var4 == 9) && !this.finished) {
         boolean var20 = var4 == 9;

         for (int var23 = 0; var23 < PULL_PARTS.length; var23++) {
            if (var20 ? !(this.pullF[var23] <= 0.0F) : !(this.pullF[var23] >= 1.0F)) {
               float[] var26 = this.gunRect(PULL_LEAD[var23]);
               float[] var28 = this.rail(var23);
               float var29 = (var26[0] + var26[2]) / 2.0F;
               float var30 = (var26[1] + var26[3]) / 2.0F;
               float var14 = var20 ? -this.pullF[var23] * var28[2] : (1.0F - this.pullF[var23]) * var28[2];
               boolean var15 = this.dragGroup == var23;
               int var16 = var15 ? -11744401 : tone(-998837, 0.55F + 0.45F * this.pulse(var2 + var23 * 250L, 140.0F));
               if (Math.abs(var14) > 12.0F) {
                  this.drawArrow(var29, var30, var29 + var28[0] * var14, var30 + var28[1] * var14, var16);
               }

               if (!var15) {
                  this.textMid(PULL_NAMES[var23], var29, var26[1] - 12.0F, 11.0F, var16, 1);
               }
            }
         }
      }

      if (var4 == 10 && !this.finished) {
         this.drawRod(var2);
      }

      if (var4 == 3) {
         this.drawNodes(var2);
      }

      if (var4 == 11 && !this.finished) {
         this.drawSwap(var2);
      }
   }

   private void drawSmudge(int var1, FLPVShiftGames.Op var2, long var3) {
      float var5 = 1.0F - this.smudgeClean[var1];
      if (!(var5 <= 0.01F)) {
         float var6 = this.spotX[var1];
         float var7 = this.spotY[var1];
         float var8 = this.spotR[var1];

         for (float[] var12 : this.blob[var1]) {
            this.circle(var6 + var12[0] * var8 * 0.7F, var7 + var12[1] * var8 * 0.7F, var8 * (0.35F + 0.35F * var12[2]), tone(-11912152, 0.8F * var5));
         }

         this.circle(var6, var7, var8 * 0.55F, tone(-14607081, 0.7F * var5));
         if (var2 != null && var2.type() == 4 && !this.finished) {
            this.drawSpotGuide(var6, var7, var8, this.smudgeClean[var1], var3, var1);
         }
      }
   }

   private void drawSpotGuide(float var1, float var2, float var3, float var4, long var5, int var7) {
      float var8 = var3 + 14.0F;
      double var9 = var5 / 380.0 + var7 * 2.1;

      for (int var11 = 0; var11 < 3; var11++) {
         double var12 = var9 + var11 * 2.0944;
         this.circle(var1 + (float)Math.cos(var12) * var8, var2 + (float)Math.sin(var12) * var8, 3.0F - var11 * 0.6F, tone(-998837, 0.9F - var11 * 0.25F));
      }

      byte var17 = 24;

      for (int var18 = 0; var18 < var17; var18++) {
         double var13 = (-Math.PI / 2) + (Math.PI * 2) * var18 / var17;
         double var15 = (-Math.PI / 2) + (Math.PI * 2) * (var18 + 0.55) / var17;
         this.line(
            (float)(var1 + (var8 + 8.0F) * Math.cos(var13)),
            (float)(var2 + (var8 + 8.0F) * Math.sin(var13)),
            (float)(var1 + (var8 + 8.0F) * Math.cos(var15)),
            (float)(var2 + (var8 + 8.0F) * Math.sin(var15)),
            3.0F,
            var18 < var4 * var17 ? -11744401 : tone(-1, 0.2F)
         );
      }
   }

   private void drawOil(FLPVShiftGames.Op var1, long var2) {
      int var4 = this.cur;

      for (int var5 = 0; var5 < 2; var5++) {
         float[] var6 = this.oilPoint(var5, 0.0F);
         float[] var7 = this.oilPoint(var5, 1.0F);
         int var8 = this.oilOpIndex(var5);
         if (var8 >= 0) {
            if (var4 > var8) {
               this.line(var6[0], var6[1], var7[0], var7[1], 5.0F, -1525686);
            } else if (var4 == var8 && !this.finished) {
               float var9 = this.oil;
               this.line(var6[0], var6[1], var7[0], var7[1], 5.0F, tone(-1, 0.35F));
               this.line(var6[0], var6[1], Mth.lerp(var9, var6[0], var7[0]), Mth.lerp(var9, var6[1], var7[1]), 5.0F, -1525686);
               float[] var10 = this.oilPoint(var5, var9);
               this.ring(var10[0], var10[1], 34.0F, 1.5F, tone(this.oiling ? -11744401 : -998837, 0.4F));
               this.circle(var10[0], var10[1], 9.0F, this.oiling ? -11744401 : tone(-998837, 0.6F + 0.4F * this.pulse(var2, 110.0F)));
               this.circle(var10[0], var10[1], 4.0F, -1);
               this.textMid(var5 == 0 ? "КОРОТКАЯ ЛИНИЯ" : "ДЛИННАЯ ЛИНИЯ", (var6[0] + var7[0]) / 2.0F, Math.min(var6[1], var7[1]) - 18.0F, 12.0F, -1525686, 1);
            }
         }
      }
   }

   private int oilOpIndex(int var1) {
      int var2 = 0;

      for (int var3 = 0; var3 < this.ops.length; var3++) {
         if (this.ops[var3].type() == 12) {
            if (var2 == var1) {
               return var3;
            }

            var2++;
         }
      }

      return -1;
   }

   private float[] oilPoint(int var1, float var2) {
      if (var1 == 0) {
         float[] var5 = this.gunRect(3);
         return new float[]{Mth.lerp(var2, var5[0] - 10.0F * this.gunK, var5[2] + 6.0F * this.gunK), var5[1] - 8.0F};
      } else {
         float[] var3 = this.gunRect(4);
         float[] var4 = this.gunRect(this.hasPicture(5) ? 5 : 4);
         return new float[]{Mth.lerp(var2, var3[0], var4[2]), Mth.lerp(var2, var3[1] - 10.0F, var4[1] - 10.0F)};
      }
   }

   private void drawRod(long var1) {
      float var3 = Mth.clamp(this.mx, this.boreX0 - 30.0F, this.boreX1 + 30.0F);
      this.line(this.boreX0 - 12.0F, this.boreY, this.boreX1 + 12.0F, this.boreY, 2.0F, tone(-1, 0.25F));
      float var4 = var3;
      float var5 = var3 - 190.0F;
      this.line(var5, this.boreY, var3, this.boreY, 4.0F, tone(-7891805, 0.95F));
      this.plate(
         var5 - 8.0F,
         this.boreY - 18.0F,
         var5 + 8.0F,
         this.boreY + 18.0F,
         2,
         -10600414,
         -7708104,
         mix(-7708104, -1, 0.15F),
         mix(-7708104, -16777216, 0.2F),
         false
      );
      this.fill(var3 - 28.0F, this.boreY - 9.0F, var3, this.boreY + 9.0F, -13477254);

      for (float var6 = var3 - 26.0F; var6 < var4 - 2.0F; var6 += 5.0F) {
         this.line(var6, this.boreY - 12.0F, var6 + 2.0F, this.boreY + 12.0F, 1.0F, -12963288);
      }

      if (this.working) {
         for (int var7 = 0; var7 < 3; var7++) {
            this.circle(var4 + 6.0F + var7 * 6.0F, this.boreY + (float)Math.sin(var1 / 50.0 + var7 * 2) * 6.0F, 1.8F, tone(-11912152, 0.9F));
         }
      }
   }

   private void drawNodes(long var1) {
      for (int var3 = 0; var3 < NODE_PART.length; var3++) {
         float[] var4 = this.nodePoint(var3);
         boolean var5 = var3 == this.defect;
         this.circle(var4[0], var4[1], 3.0F, tone(-1, 0.35F));
         if (var5 && (this.scan[var3] > 0.05F || this.found)) {
            float var6 = this.found ? 1.0F : this.scan[var3];
            this.circle(var4[0], var4[1], 26.0F, tone(-38050, 0.1F * var6));
            this.ring(var4[0], var4[1], 26.0F, 2.0F, tone(this.found ? -998837 : -38050, 0.8F * var6));
            this.line(var4[0] - 12.0F, var4[1] - 14.0F, var4[0] - 2.0F, var4[1] - 2.0F, 3.0F, tone(-38050, var6));
            this.line(var4[0] - 2.0F, var4[1] - 2.0F, var4[0] + 7.0F, var4[1] + 3.0F, 3.0F, tone(-38050, var6));
            this.line(var4[0] + 7.0F, var4[1] + 3.0F, var4[0] + 4.0F, var4[1] + 15.0F, 3.0F, tone(-38050, var6));
            if (this.found) {
               this.textMid("ТРЕЩИНА: " + NODE_NAMES[var3], var4[0], var4[1] - 36.0F, 12.0F, -38050, 1);
            }
         } else if (!var5 && this.checked[var3]) {
            this.ring(var4[0], var4[1], 22.0F, 1.5F, tone(-11744401, 0.7F));
            this.textMid(NODE_NAMES[var3], var4[0], var4[1] - 32.0F, 11.0F, -11744401, 1);
         }
      }
   }

   private void drawSwap(long var1) {
      int var3 = NODE_PART[this.defect];
      float[] var4 = this.gunRect(var3);
      float var5 = (var4[0] + var4[2]) / 2.0F;
      float var6 = (var4[1] + var4[3]) / 2.0F;
      float var7 = var4[2] - var4[0];
      float var8 = var4[3] - var4[1];
      boolean var9 = this.swapDrag && this.swapPhase == 0 && inside(this.binRect, this.mx, this.my);
      this.panel(this.binRect[0], this.binRect[1], this.binRect[2], this.binRect[3], var9 ? -12967392 : -14015203, var9 ? -38050 : -12437202);
      this.textMid("УТИЛЬ", (this.binRect[0] + this.binRect[2]) / 2.0F, this.binRect[1] + 14.0F, 12.0F, var9 ? -38050 : -6385282, 1);
      this.fill(this.binRect[0] + 30.0F, this.binRect[1] + 34.0F, this.binRect[2] - 30.0F, this.binRect[3] - 12.0F, tone(-16777216, 0.45F));
      this.panel(this.shelfRect[0], this.shelfRect[1], this.shelfRect[2], this.shelfRect[3], -14535382, this.swapPhase == 1 ? -998837 : -12437202);
      this.textMid(
         "НОВАЯ ДЕТАЛЬ", (this.shelfRect[0] + this.shelfRect[2]) / 2.0F, this.shelfRect[1] + 14.0F, 12.0F, this.swapPhase == 1 ? -998837 : -6385282, 1
      );
      if (this.swapPhase <= 1 && (!this.swapDrag || this.swapPhase != 1)) {
         float var10 = Math.min((this.shelfRect[2] - this.shelfRect[0] - 28.0F) / var7, (this.shelfRect[3] - this.shelfRect[1] - 44.0F) / var8);
         var10 = Math.min(1.0F, var10);
         float var11 = (this.shelfRect[0] + this.shelfRect[2]) / 2.0F;
         float var12 = this.shelfRect[1] + 30.0F + (this.shelfRect[3] - this.shelfRect[1] - 36.0F) / 2.0F;
         float[] var13 = new float[]{var11 - var7 * var10 / 2.0F, var12 - var8 * var10 / 2.0F, var11 + var7 * var10 / 2.0F, var12 + var8 * var10 / 2.0F};
         this.drawGunPart(var3, var13, mix(-1, -11744401, 0.5F));
      }

      if (this.swapPhase == 1) {
         this.ring(var5, var6, 70.0F, 2.0F, tone(-998837, 0.4F + 0.4F * this.pulse(var1, 130.0F)));
      }

      if (this.swapDrag) {
         float[] var19 = new float[]{this.swapX - var7 / 2.0F, this.swapY - var8 / 2.0F, this.swapX + var7 / 2.0F, this.swapY + var8 / 2.0F};
         this.drawGunPart(var3, var19, this.swapPhase == 0 ? mix(-1, -38050, 0.45F) : mix(-1, -11744401, 0.5F));
      } else if (this.swapPhase == 0 && !this.faultyGone) {
         this.ring(var5, var6, Math.max(var7, var8) / 2.0F + 6.0F, 2.0F, tone(-998837, 0.4F + 0.4F * this.pulse(var1, 130.0F)));
      }

      if (this.spareIn) {
         float var20 = 13.0F;
         this.circle(var5, var6, var20, -11845324);
         this.ring(var5, var6, var20, 2.0F, this.swapPhase == 2 ? tone(-998837, 0.5F + 0.5F * this.pulse(var1, 120.0F)) : -7891805);
         double var21 = this.boltTurn * Math.PI * 2.0;
         this.line(
            (float)(var5 - var20 * 0.8 * Math.cos(var21)),
            (float)(var6 - var20 * 0.8 * Math.sin(var21)),
            (float)(var5 + var20 * 0.8 * Math.cos(var21)),
            (float)(var6 + var20 * 0.8 * Math.sin(var21)),
            3.0F,
            -7891805
         );
         if (this.swapPhase == 2) {
            double var22 = var1 / 380.0;

            for (int var15 = 0; var15 < 3; var15++) {
               double var16 = var22 + var15 * 2.0944;
               this.circle(
                  var5 + (float)Math.cos(var16) * 34.0F, var6 + (float)Math.sin(var16) * 34.0F, 3.0F - var15 * 0.6F, tone(-998837, 0.9F - var15 * 0.25F)
               );
            }
         }
      }
   }

   private void drawBlank(FLPVShiftGames.Op var1, long var2) {
      int var4 = this.cur >= this.ops.length ? 2 : this.cur / 4;
      int var5 = this.cur >= this.ops.length ? 3 : this.cur % 4;
      float var6 = this.cur >= this.ops.length ? 1.0F : this.motion;
      int var7 = FLPVShiftGames.blankOf(this.weapon, var4);
      float var8 = (this.sx0 + this.sx1) / 2.0F;
      this.textMid("ДЕТАЛЬ " + (var4 + 1) + " ИЗ 3 · " + FLPVShiftGames.blankName(var7), var8, this.sy0 + 6.0F, 18.0F, -998837, 1);
      this.adoptModel();
      if (this.baked != null) {
         float var9 = Math.min((this.sx1 - this.sx0) * 0.46F / this.baked.w(), (this.sy1 - this.sy0) * 0.2F / this.baked.h());
         float var10 = var8 - this.baked.w() * var9 / 2.0F;
         float var11 = this.sy1 - 40.0F - this.baked.h() * var9;

         for (int var12 = 0; var12 < this.baked.parts().length; var12++) {
            int[] var13 = this.baked.rects()[var12];
            this.tex(
               this.baked.parts()[var12],
               var10 + var13[0] * var9,
               var11 + var13[1] * var9,
               var10 + (var13[0] + var13[2]) * var9,
               var11 + (var13[1] + var13[3]) * var9,
               -1325400065
            );
         }

         this.textMid("ДЛЯ: " + FLPVWeaponAssembly.title(this.weapon), var8, var11 - 12.0F, 11.0F, -10858689, 1);
      }

      float var22 = this.barY - this.thick / 2.0F;
      float var23 = this.barY + this.thick / 2.0F;
      float var24 = var5 == 3 ? var6 : 0.0F;
      int var25 = mix(-10398652, -1581877, var24);
      float var26 = var5 == 0 ? this.stock : this.barLen;
      this.fill(this.barX0, var22, this.barX0 + var26, var23, var25);
      this.outline(this.barX0, var22, this.barX0 + var26, var23, 2.0F, -13945792);
      if (var5 == 0) {
         for (float var14 = var22 - 14.0F; var14 < var23 + 14.0F; var14 += 10.0F) {
            this.line(this.cutX, var14, this.cutX, var14 + 5.0F, 2.0F, -38050);
         }

         float var27 = Mth.clamp(var6, 0.0F, 1.0F) * this.thick;
         this.fill(this.cutX - 3.0F, var22, this.cutX + 3.0F, var22 + var27, -14936045);
      } else if (var5 == 1 && this.wasteAt > 0L && var2 - this.wasteAt < 700L) {
         float var28 = (float)(var2 - this.wasteAt) / 700.0F;
         float var15 = var28 * var28 * 70.0F;
         float var16 = this.barX0 + this.barLen + 8.0F;
         int var17 = tone(-10398652, 1.0F - var28);
         this.fill(var16, var22 + var15, var16 + Math.min(120.0F, this.stock - this.barLen), var23 + var15, var17);
      }

      if (var5 < 2) {
         float var29 = var5 == 0 ? 1.0F : 1.0F - var6;

         for (float var31 = this.barX0 + 6.0F; var31 < this.barX0 + var26 - 6.0F; var31 += 14.0F) {
            float var35 = 4.0F * var29;
            if (var35 > 0.5F) {
               this.fill(var31, var22 - var35, var31 + 7.0F, var22, var25);
               this.fill(var31 + 5.0F, var23, var31 + 12.0F, var23 + var35, var25);
            }
         }
      }

      int var30 = this.ops[var4 * 4 + 2].count();

      for (int var32 = 0; var32 < var30; var32++) {
         float var36 = this.holeX(var32, var30);
         boolean var39 = var5 > 2 || var5 == 2 && var32 < this.holeIdx;
         boolean var18 = var5 == 2 && var32 == this.holeIdx && this.drilling;
         boolean var19 = var5 == 2 && var32 == this.holeIdx && !this.drilling && !this.finished;
         if (var39) {
            this.circle(var36, this.barY, 9.0F, -14672874);
            this.ring(var36, this.barY, 9.0F, 1.5F, -13945792);
         } else if (var5 == 2) {
            boolean var20 = var19 && Math.hypot(this.mx - var36, this.my - this.barY) <= 30.0;
            this.ring(
               var36,
               this.barY,
               var20 ? 15.0F : 11.0F,
               2.0F,
               var19 ? tone(var20 ? -11744401 : -998837, 0.5F + 0.5F * this.pulse(var2, 110.0F)) : tone(-1, 0.3F)
            );
            if (var19) {
               this.circle(var36, this.barY, 4.0F, var20 ? -11744401 : -998837);
            }

            if (var18) {
               float var21 = Math.max(1.0F, (float)this.ops[this.cur].ms() / var30);
               this.circle(var36, this.barY, 6.0F * Mth.clamp(this.drillMs / var21, 0.0F, 1.0F) + 2.0F, -14672874);
               if (!this.working) {
                  this.textMid("держите над меткой", var36, var23 + 22.0F, 12.0F, -38050, 1);
               }
            }
         }
      }

      if (var5 == 3 && this.cur < this.ops.length && this.ops[this.cur].type() == 7) {
         int var33 = Math.min(this.spotX.length, this.ops[this.cur].count());

         for (int var37 = 0; var37 < var33; var37++) {
            this.drawPolishSpot(var37, var2);
         }
      }

      float var34 = this.sx0 + 6.0F;

      for (int var38 = 0; var38 < var4; var38++) {
         String var40 = FLPVShiftGames.blankName(FLPVShiftGames.blankOf(this.weapon, var38));
         float var41 = this.tw(var40, 11.0F) + 26.0F;
         this.plate(var34, this.sy1 - 26.0F, var34 + var41, this.sy1 - 2.0F, 2, tone(-11744401, 0.6F), -15457508, -14995675, -15984878, false);
         this.textMid(var40, var34 + var41 / 2.0F, this.sy1 - 14.0F, 11.0F, -11744401, 1);
         var34 += var41 + 8.0F;
      }
   }

   private void drawPolishSpot(int var1, long var2) {
      float var4 = this.spotX[var1];
      float var5 = this.spotY[var1];
      float var6 = this.spotR[var1];
      float var7 = this.polishClean[var1];
      if (var7 < 1.0F) {
         this.circle(var4, var5, var6, tone(-13489373, 0.62F * (1.0F - var7)));
         this.circle(var4, var5, var6 * 0.6F, tone(-14541545, 0.5F * (1.0F - var7)));
         this.drawSpotGuide(var4, var5, var6, var7, var2, var1);
      } else {
         float var8 = 9.0F + 3.0F * this.pulse(var2 + var1 * 300L, 200.0F);
         this.line(var4 - var8, var5, var4 + var8, var5, 2.0F, tone(-1, 0.8F));
         this.line(var4, var5 - var8, var4, var5 + var8, 2.0F, tone(-1, 0.8F));
      }
   }

   private void adoptModel() {
      if (this.baked == null && !this.modelTried) {
         GunPartBaker.Baked var1 = null;

         boolean var2;
         try {
            var1 = GunPartBaker.getOrStandIn(this.weapon);
            var2 = var1 == null && GunPartBaker.hopeless(this.weapon);
         } catch (LinkageError var8) {
            var2 = true;
         }

         int var3 = var1 == null ? 0 : var1.parts().length;
         if (var1 != null && var3 >= 6) {
            float var4 = Math.min(640.0F / var1.w(), 210.0F / var1.h());
            this.bakedOf[0] = 1;
            this.bakedOf[1] = 0;
            this.bakedOf[2] = 3;
            this.bakedOf[3] = 4;
            this.bakedOf[4] = var3 >= 7 ? var3 - 2 : var3 - 1;
            this.bakedOf[5] = var3 >= 7 ? var3 - 1 : -1;
            int[][] var5 = new int[6][];

            for (int var6 = 0; var6 < 6; var6++) {
               if (this.bakedOf[var6] >= 0) {
                  int[] var7 = var1.rects()[this.bakedOf[var6]];
                  var5[var6] = new int[]{
                     Math.round(var7[0] * var4), Math.round(var7[1] * var4), Math.max(8, Math.round(var7[2] * var4)), Math.max(8, Math.round(var7[3] * var4))
                  };
               }
            }

            if (var5[5] == null) {
               int[] var9 = var5[4];
               var5[5] = new int[]{
                  var9[0] + Math.round(var9[2] * 0.6F), var9[1] + var9[3] / 3, Math.max(8, Math.round(var9[2] * 0.4F)), Math.max(8, var9[3] / 3)
               };
            }

            this.gun = var5;
            this.gunW = var1.w() * var4;
            this.gunH = var1.h() * var4;
            this.moveK = this.gunW / 640.0F;
            this.baked = var1;
         } else {
            if (var1 != null || var2) {
               this.modelTried = true;
            }
         }
      }
   }

   private void footer(float var1, float var2, float var3, float var4, long var5) {
      String var7 = this.startNs == 0L
         ? "СМЕНА НАЧНЁТСЯ ЧЕРЕЗ МГНОВЕНИЕ…"
         : (
            this.finished
               ? "СМЕНА ОКОНЧЕНА"
               : (
                  this.game == 1
                     ? "Три детали: отрезать · опилить · просверлить · отполировать   ·   чем крупнее деталь, тем дольше работа"
                     : "Разобрать · очистить губкой · прочистить ствол · найти трещину · заменить · смазать две линии · собрать"
               )
         );
      this.textMid(this.fit(var7, 12.0F, var3 - var1 - 330.0F), var1 + 30.0F, var2 + 32.0F, 12.0F, -10858689, 0);
      boolean var8 = var5 - this.abortArmedAt < 2200L;
      String var9 = this.finished ? (this.serverReplied ? "ЗАКРЫТЬ" : "ОЖИДАНИЕ…") : (var8 ? "ТОЧНО ПРЕРВАТЬ?" : "ПРЕРВАТЬ СМЕНУ");
      boolean var10 = !this.finished || this.serverReplied;
      this.button(
         var9,
         var3 - 270.0F,
         var2 + 10.0F,
         var3 - 30.0F,
         var2 + 54.0F,
         this.finished ? -13620959 : -12969448,
         this.finished ? mix(-13620959, -1, 0.12F) : -10607584,
         var10 ? (this.finished ? -1 : -38050) : -10858689,
         15.0F,
         () -> {
            if (this.finished) {
               if (this.serverReplied) {
                  this.closeApp();
               }
            } else {
               if (var8) {
                  this.cancelShift();
                  this.closeApp();
               } else {
                  this.abortArmedAt = System.currentTimeMillis();
               }
            }
         }
      );
      this.mark("abort", var3 - 270.0F, var2 + 10.0F, var3 - 30.0F, var2 + 54.0F);
   }

   private void end(float var1, float var2, float var3, float var4, long var5) {
      boolean var7 = !this.serverReplied;
      int var8 = var7 ? -998837 : (this.serverOk ? -11744401 : -38050);
      this.fill(var1 + 12.0F, var2 + 12.0F, var3 - 12.0F, var4 - 12.0F, tone(var8, 0.1F));
      float var9 = (var1 + var3) / 2.0F;
      float var10 = (var2 + var4) / 2.0F - 20.0F;
      this.panel(var9 - 360.0F, var10 - 100.0F, var9 + 360.0F, var10 + 100.0F, -266791407, var8);
      String var11 = var7 ? "ПРОВЕРКА РАБОТЫ…" : (this.serverOk ? "РАБОТА ГОТОВА" : "СМЕНА НЕ ЗАСЧИТАНА");
      this.pixelArt(PixelIcons.of(var7 ? "clock" : (this.serverOk ? "check" : "cross")), var9 - 336.0F, var10 - 64.0F, 4.0F, var8);
      this.textMid(var11, var9 + 40.0F, var10 - 52.0F, 30.0F, var8, 1);
      this.textMid(
         FLPVShiftGames.title(this.game) + "   ·   операций " + Math.min(this.cur, this.ops.length) + " / " + this.ops.length,
         var9 + 40.0F,
         var10 - 8.0F,
         14.0F,
         -6385282,
         1
      );
      List var12 = this.wrap(var7 ? "Сервер проверяет смену…" : this.serverMessage, 15.0F, 600.0F);
      float var13 = var10 + 26.0F;

      for (int var14 = 0; var14 < Math.min(3, var12.size()); var14++) {
         this.textMid((String)var12.get(var14), var9 + 40.0F, var13, 15.0F, -1, 1);
         var13 += 20.0F;
      }

      if (var7) {
         float var15 = (float)(var5 / 700L % 3L) / 2.0F;
         this.fill(var9 - 20.0F, var10 + 84.0F, var9 - 20.0F + 80.0F * var15 + 6.0F, var10 + 88.0F, -998837);
      }
   }
}
