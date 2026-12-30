package com.flpv.client.gui.economy;

import com.flpv.client.kpk.AppWindow;
import com.flpv.economy.FLPVShiftModes;
import com.flpv.economy.FLPVWeaponAssembly;
import com.flpv.inbound.registry.ModSounds;
import com.flpv.network.FLPVMachineResultC2SPacket;
import com.flpv.network.FLPVMachineStartS2CPacket;
import com.flpv.network.FLPVNetwork;
import com.flpv.pvd.PvdCargo;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;

public final class AssemblyApp extends AppWindow {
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
   private static final int GLUE = -925008;
   private static final int WELD = -26052;
   private static final int ARC = -4659969;
   private static final int COLD_SEAM = -7501180;
   private static final float SNAP = 64.0F;
   private static final float GLUE_REACH = 34.0F;
   private final int sessionId;
   private final int weapon;
   private final int glueMs;
   private final int limitMs;
   private final int mode;
   private final int shiftsDone;
   private final int quota;
   private final boolean weighted;
   private AssemblyApp.Art art;
   private boolean noModel;
   private ResourceLocation[] tex;
   private ResourceLocation[] outlines;
   private boolean model;
   private final FLPVWeaponAssembly.Progress progress;
   private long startNs;
   private int lastEventMs;
   private int dragging = -1;
   private int seating = -1;
   private float seatDx;
   private float seatDy;
   private static final int BLOWS = 3;
   private int blows;
   private float pressAnim;
   private long lastBlowAt;
   private boolean keyWas;
   private boolean seatPress;
   private float seatPressX;
   private float seatPressY;
   private float glue;
   private boolean following;
   private long glueSoundAt;
   private long lastSnapSoundAt;
   private boolean lmbDown;
   private boolean finished;
   private boolean serverReplied;
   private boolean serverOk;
   private String serverMessage = "";
   private long finishedAt;
   private long abortArmedAt;
   private long refusedFlashAt;
   private String hint = "";
   private long hintUntil;
   private boolean bot;
   private long[] heatAt = new long[0];
   private static final int SPARKS = 72;
   private final float[] spX = new float[72];
   private final float[] spY = new float[72];
   private final float[] spVx = new float[72];
   private final float[] spVy = new float[72];
   private final float[] spLife = new float[72];
   private int spNext;
   private float sparkDebt;
   private float arcFlicker;
   private long crackleAt;
   private final Random weldRnd = new Random();
   private float ox;
   private float oy;
   private float k = 1.0F;
   private float bx0;
   private float by0;
   private float bx1;
   private float by1;
   private final float[][] cards;
   private final float[] pressButton = new float[4];

   public AssemblyApp(Runnable var1, FLPVMachineStartS2CPacket var2) {
      super(var1);
      this.sessionId = var2.sessionId();
      this.weapon = FLPVWeaponAssembly.valid(var2.weapon()) ? var2.weapon() : 2;
      this.glueMs = Math.max(1000, var2.glueMs());
      this.limitMs = Math.max(30000, var2.limitMs());
      this.weighted = var2.weighted();
      this.mode = FLPVShiftModes.clamp(var2.mode());
      this.shiftsDone = var2.shiftsDone();
      this.quota = Math.max(1, var2.quota());
      this.cards = new float[FLPVWeaponAssembly.parts(this.weapon)][];
      this.progress = new FLPVWeaponAssembly.Progress(this.weapon);
      this.adoptArt();
   }

   private boolean adoptArt() {
      if (this.art != null) {
         return true;
      } else {
         GunPartBaker.Baked var1 = null;

         try {
            var1 = GunPartBaker.getOrStandIn(this.weapon);
            this.noModel = var1 == null && GunPartBaker.hopeless(this.weapon);
         } catch (LinkageError var5) {
            this.noModel = true;
         }

         int var2 = FLPVWeaponAssembly.parts(this.weapon);
         if (var1 != null && var1.parts().length == var2) {
            String[] var3 = new String[var2];

            for (int var4 = 0; var4 < var2; var4++) {
               var3[var4] = "part" + var4;
            }

            this.art = new AssemblyApp.Art("tacz", var1.w(), var1.h(), var3, var1.names(), var1.rects(), var1.seams());
            this.tex = var1.parts();
            this.outlines = var1.ghosts();
            this.model = true;
            this.heatAt = new long[Math.max(0, var2 - 1)];
            return true;
         } else {
            if (var1 != null) {
               this.noModel = true;
            }

            return false;
         }
      }
   }

   private int seamMsFor(int var1) {
      return FLPVWeaponAssembly.seamMs(this.glueMs, this.weapon, Math.max(0, var1), this.weighted);
   }

   public int weapon() {
      return this.weapon;
   }

   public int placedCount() {
      return this.progress.placedCount();
   }

   public int seamsDone() {
      return this.progress.seamsDone();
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
      this.dragging = -1;
      this.seating = -1;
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
      } else if (this.dragging >= 0) {
         this.dragging = -1;
         return true;
      } else if (var1 - this.abortArmedAt < 2200L) {
         this.cancelShift();
         return false;
      } else {
         this.abortArmedAt = var1;
         this.say("Нажмите ESC ещё раз, чтобы прервать смену", 2200L);
         return true;
      }
   }

   private boolean inside(float[] var1, float var2, float var3) {
      return var1 != null && var2 >= var1[0] && var2 < var1[2] && var3 >= var1[1] && var3 < var1[3];
   }

   @Override
   public boolean mouseClicked(double var1, double var3, int var5) {
      boolean var6 = super.mouseClicked(var1, var3, var5);
      if (var5 == 0 && !this.inTransition()) {
         this.lmbDown = true;
         if (!this.finished && this.startNs != 0L && !this.progress.allPlaced()) {
            for (int var7 = 0; var7 < this.cards.length; var7++) {
               if (this.inside(this.cards[var7], this.mx, this.my) && !this.progress.placed(var7)) {
                  if (!this.progress.canPlace(var7)) {
                     this.say("Сначала установите основу — " + this.art.names[0].toLowerCase(Locale.ROOT), 2200L);
                     this.sound((SoundEvent)SoundEvents.NOTE_BLOCK_BASS.get(), 0.4F, 0.7F);
                     return var6;
                  }

                  if (this.seating == var7) {
                     this.seating = -1;
                  }

                  this.dragging = var7;
                  this.sound(SoundEvents.ARMOR_EQUIP_IRON, 0.35F, 1.3F);
                  return var6;
               }
            }

            if (this.seating >= 0 && this.inside(this.pressButton, this.mx, this.my)) {
               this.blow();
               return var6;
            } else {
               if (this.seating >= 0 && this.overPart(this.seating, this.seatDx * (1.0F - this.pressEase()), this.seatDy * (1.0F - this.pressEase()))) {
                  this.seatPress = true;
                  this.seatPressX = this.mx;
                  this.seatPressY = this.my;
               }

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
      if (var5 != 0) {
         return var6;
      } else {
         this.lmbDown = false;
         if (this.seatPress) {
            this.seatPress = false;
            this.blow();
         }

         if (this.dragging >= 0) {
            this.drop(this.dragging);
         }

         return var6;
      }
   }

   @Override
   public void mouseCaptureCancelled(double var1, double var3, int var5) {
      super.mouseCaptureCancelled(var1, var3, var5);
      this.lmbDown = false;
      this.seatPress = false;
   }

   private void drop(int var1) {
      this.dragging = -1;
      int[] var2 = this.art.rects[var1];
      float var3 = this.ox + (var2[0] + var2[2] / 2.0F) * this.k;
      float var4 = this.oy + (var2[1] + var2[3] / 2.0F) * this.k;
      float var5 = (float)Math.hypot(this.mx - var3, this.my - var4);
      if (var5 <= 64.0F && this.progress.canPlace(var1)) {
         this.seating = var1;
         this.seatDx = (this.mx - var3) / this.k;
         this.seatDy = (this.my - var4) / this.k;
         this.blows = 0;
         this.pressAnim = 0.0F;
         this.seatPress = false;
         this.sound(SoundEvents.ARMOR_EQUIP_IRON, 0.5F, 0.9F);
         this.say("Деталь на месте — ударьте по ней три раза: клик по детали или кнопке, либо ПРОБЕЛ", 3000L);
      } else {
         this.sound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.get(), 0.3F, 0.7F);
         if (this.mx > this.bx0 && this.mx < this.bx1 && this.my > this.by0 && this.my < this.by1) {
            this.say("Не туда: совместите деталь с её пунктирным контуром", 2200L);
         }
      }
   }

   private boolean overPart(int var1, float var2, float var3) {
      int[] var4 = this.art.rects[var1];
      float var5 = this.ox + (var4[0] + var2) * this.k;
      float var6 = this.oy + (var4[1] + var3) * this.k;
      return this.mx >= var5 && this.mx < var5 + var4[2] * this.k && this.my >= var6 && this.my < var6 + var4[3] * this.k;
   }

   private static boolean keyDown(int var0) {
      try {
         return InputConstants.isKeyDown(Minecraft.getInstance().getWindow().getWindow(), var0);
      } catch (Throwable var2) {
         return false;
      }
   }

   @Override
   protected void update(float var1) {
      long var2 = System.currentTimeMillis();
      this.stepSparks(var1);
      this.arcFlicker = this.weldRnd.nextFloat();
      if (this.finished || this.adoptArt()) {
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
               this.sound(SoundEvents.ARMOR_EQUIP_IRON, 0.4F, 0.8F);
            }

            int var4 = this.clockMs();
            if (var4 > this.limitMs) {
               this.send(3, 0, var4);
               this.finished = true;
               this.serverReplied = true;
               this.serverOk = false;
               this.serverMessage = "Время смены вышло: оружие не собрано.";
               this.finishedAt = var2;
            } else {
               float var5 = var1 * 1000.0F;
               if (this.bot) {
                  this.botStep();
               }

               boolean var6 = keyDown(32) || keyDown(257);
               boolean var7 = var6 && !this.keyWas;
               this.keyWas = var6;
               if (!this.progress.allPlaced()) {
                  if (this.seating >= 0) {
                     if (var7 || this.bot && var2 - this.lastBlowAt >= 150L) {
                        this.blow();
                     }

                     if (this.seatPress) {
                        if (!this.lmbDown) {
                           this.seatPress = false;
                        } else if (Math.hypot(this.mx - this.seatPressX, this.my - this.seatPressY) > 14.0) {
                           this.dragging = this.seating;
                           this.seating = -1;
                           this.blows = 0;
                           this.pressAnim = 0.0F;
                           this.seatPress = false;
                        }
                     }

                     if (this.seating >= 0) {
                        this.pressAnim = this.pressAnim + (this.blows / 3.0F - this.pressAnim) * Math.min(1.0F, var5 / 50.0F);
                        if (this.blows >= 3 && this.pressAnim > 0.9F && var4 >= this.lastEventMs + 700) {
                           this.commitPart(this.seating, var4);
                        }
                     }
                  }
               } else {
                  int var8 = this.progress.nextSeam();
                  if (var8 >= 0) {
                     float[] var9 = this.seamPoint(var8, this.glue);
                     int var10 = this.seamMsFor(var8);
                     this.following = this.bot || this.lmbDown && Math.hypot(this.mx - var9[0], this.my - var9[1]) <= 34.0;
                     if (this.following) {
                        this.glue = Math.min(1.0F, this.glue + var5 / var10);
                        this.sparkDebt += var5 * 0.09F;

                        while (this.sparkDebt >= 1.0F) {
                           this.sparkDebt--;
                           this.spark(var9[0], var9[1]);
                        }

                        if (var2 - this.glueSoundAt > 140L + this.weldRnd.nextInt(120)) {
                           this.glueSoundAt = var2;
                           this.sound(weldSound(), 0.16F, 1.5F + 0.4F * this.weldRnd.nextFloat());
                        }

                        if (var2 - this.crackleAt > 420L) {
                           this.crackleAt = var2;
                           this.sound(SoundEvents.FIRE_AMBIENT, 0.5F, 1.8F + 0.2F * this.weldRnd.nextFloat());
                        }
                     }

                     if (this.glue >= 1.0F && var4 >= this.lastEventMs + var10) {
                        this.progress.glue(var8);
                        if (var8 < this.heatAt.length) {
                           this.heatAt[var8] = var2;
                        }

                        this.lastEventMs = var4;
                        this.send(2, var8, var4);
                        this.glue = 0.0F;
                        this.sound(SoundEvents.FIRE_EXTINGUISH, 0.18F, 1.6F);
                        if (this.progress.done()) {
                           this.finished = true;
                           this.finishedAt = var2;
                           this.sound(SoundEvents.ANVIL_USE, 0.3F, 1.6F);
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private float pressT() {
      return Mth.clamp(this.pressAnim, 0.0F, 1.0F);
   }

   private float pressEase() {
      float var1 = this.pressT();
      return var1 * var1 * (3.0F - 2.0F * var1);
   }

   private void blow() {
      long var1 = System.currentTimeMillis();
      if (this.seating >= 0 && this.blows < 3 && var1 - this.lastBlowAt >= 80L) {
         this.lastBlowAt = var1;
         this.blows++;
         this.sound(SoundEvents.ANVIL_PLACE, 0.18F, 1.1F + 0.25F * this.blows);
         this.sound(SoundEvents.IRON_TRAPDOOR_CLOSE, 0.3F, 1.2F + 0.2F * this.blows);
      }
   }

   private void commitPart(int var1, int var2) {
      if (this.progress.place(var1)) {
         this.lastEventMs = var2;
         this.send(1, var1, var2);
         this.seating = -1;
         this.blows = 0;
         this.pressAnim = 0.0F;
         this.lastSnapSoundAt = System.currentTimeMillis();
         this.sound(SoundEvents.ANVIL_PLACE, 0.22F, 1.8F);
         this.sound(SoundEvents.IRON_TRAPDOOR_CLOSE, 0.5F, 1.4F);
         if (this.progress.allPlaced()) {
            this.say("Все детали на месте. Зажмите ЛКМ и ведите сварку за точкой по шву", 4000L);
         }
      }
   }

   private void botStep() {
      if (this.seating < 0 && !this.progress.allPlaced()) {
         for (int var1 = 0; var1 < this.art.parts.length; var1++) {
            if (this.progress.canPlace(var1)) {
               this.seating = var1;
               this.seatDx = 18.0F;
               this.seatDy = -12.0F;
               this.blows = 0;
               this.pressAnim = 0.0F;
               break;
            }
         }
      }
   }

   private static SoundEvent weldSound() {
      try {
         if (ModSounds.GRID_SPARK.isPresent()) {
            return (SoundEvent)ModSounds.GRID_SPARK.get();
         }
      } catch (LinkageError | RuntimeException var1) {
      }

      return SoundEvents.FIRE_AMBIENT;
   }

   private void spark(float var1, float var2) {
      int var3 = this.spNext;
      this.spNext = (this.spNext + 1) % 72;
      float var4 = (float)(this.weldRnd.nextFloat() * Math.PI * 2.0);
      float var5 = 60.0F + 260.0F * this.weldRnd.nextFloat();
      this.spX[var3] = var1;
      this.spY[var3] = var2;
      this.spVx[var3] = Mth.cos(var4) * var5;
      this.spVy[var3] = Mth.sin(var4) * var5 - 90.0F;
      this.spLife[var3] = 0.55F + 0.45F * this.weldRnd.nextFloat();
   }

   private void stepSparks(float var1) {
      float var2 = Mth.clamp(var1, 0.0F, 0.1F);

      for (int var3 = 0; var3 < 72; var3++) {
         if (!(this.spLife[var3] <= 0.0F)) {
            this.spX[var3] = this.spX[var3] + this.spVx[var3] * var2;
            this.spY[var3] = this.spY[var3] + this.spVy[var3] * var2;
            this.spVy[var3] = this.spVy[var3] + 620.0F * var2;
            this.spVx[var3] = this.spVx[var3] * (1.0F - 0.8F * var2);
            this.spLife[var3] = this.spLife[var3] - var2 * 1.6F;
            if (this.spY[var3] > this.by1 - 6.0F && this.spVy[var3] > 0.0F) {
               this.spY[var3] = this.by1 - 6.0F;
               this.spVy[var3] = this.spVy[var3] * -0.3F;
               this.spVx[var3] = this.spVx[var3] * 0.6F;
            }
         }
      }
   }

   private float[] seamPoint(int var1, float var2) {
      int[] var3 = this.art.seams[var1];
      return new float[]{this.ox + Mth.lerp(var2, var3[0], var3[2]) * this.k, this.oy + Mth.lerp(var2, var3[1], var3[3]) * this.k};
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
      this.header(var5, var6, var7, var1);
      if (this.art == null) {
         this.textMid(this.finished ? "" : "ВЕРСТАК ГОТОВИТСЯ…", (var5 + var7) / 2.0F, (var6 + var8) / 2.0F, 18.0F, -6385282, 1);
         if (this.noModel && !this.finished) {
            this.textMid("Модель оружия TaCZ не загрузилась. ESC дважды — прервать смену", (var5 + var7) / 2.0F, (var6 + var8) / 2.0F + 30.0F, 13.0F, -38050, 1);
         }

         if (this.finished) {
            this.end(var5, var6, var7, var8, var1);
         }
      } else {
         this.stages(var5 + 16.0F, var6 + 92.0F, var7 - 16.0F, var1);
         float var9 = Math.min(270.0F, var3 * 0.24F);
         this.bench(var5 + 16.0F, var6 + 136.0F, var7 - 16.0F - var9 - 12.0F, var8 - 70.0F, var1);
         this.tray(var7 - 16.0F - var9, var6 + 136.0F, var7 - 16.0F, var8 - 70.0F, var1);
         this.footer(var5, var8 - 62.0F, var7, var8, var1);
         if (this.dragging >= 0) {
            this.drawDragged(this.dragging, var1);
         }

         if (this.finished) {
            this.end(var5, var6, var7, var8, var1);
         }
      }
   }

   private void header(float var1, float var2, float var3, long var4) {
      this.panel(var1 + 10.0F, var2 + 10.0F, var3 - 10.0F, var2 + 82.0F, -14343910, -12437202);
      this.pixelArt(PixelIcons.of("gun"), var1 + 30.0F, var2 + 26.0F, 2.5F, -998837);
      this.textMid("СТАНОК · СБОРКА ОРУЖИЯ", var1 + 82.0F, var2 + 32.0F, 22.0F, -1, 0);
      this.textMid(FLPVWeaponAssembly.title(this.weapon) + "   ·   " + this.normLine(), var1 + 82.0F, var2 + 62.0F, 16.0F, -998837, 0);
      this.crateSlots(var3 - 236.0F, var2 + 46.0F);
      int var6 = this.limitMs - this.clockMs();
      int var7 = var6 < 20000 ? -38050 : -1;
      this.panel(var3 - 214.0F, var2 + 20.0F, var3 - 24.0F, var2 + 72.0F, -13620959, -12437202);
      this.textMid(this.startNs == 0L ? clock(this.limitMs) : clock(var6), var3 - 34.0F, var2 + 40.0F, 24.0F, var7, 2);
      this.textMid("ДО КОНЦА СМЕНЫ", var3 - 34.0F, var2 + 62.0F, 10.0F, -10858689, 2);
      this.pixelArt(PixelIcons.of("clock"), var3 - 204.0F, var2 + 30.0F, 2.0F, -10858689);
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

   private void stages(float var1, float var2, float var3, long var4) {
      int var6 = FLPVWeaponAssembly.parts(this.weapon);
      int var7 = FLPVWeaponAssembly.seams(this.weapon);
      float var8 = 12.0F;
      float var9 = (var3 - var1 - var8) / 2.0F;
      boolean var10 = this.progress.allPlaced();
      float var12 = var1 + var9;
      this.panel(var1, var2, var12, var2 + 36.0F, var10 ? -13620959 : -13160410, var10 ? -12437202 : -998837);
      this.textMid("1  СБОРКА", var1 + 14.0F, var2 + 18.0F, 13.0F, var10 ? -11744401 : -998837, 0);
      this.textMid(this.progress.placedCount() + " / " + var6 + " ДЕТАЛЕЙ", var12 - 14.0F, var2 + 18.0F, 13.0F, var10 ? -11744401 : -1, 2);
      this.fill(var1 + 120.0F, var2 + 16.0F, var12 - 140.0F, var2 + 20.0F, -14804459);
      this.fill(
         var1 + 120.0F,
         var2 + 16.0F,
         var1 + 120.0F + (var12 - 140.0F - var1 - 120.0F) * this.progress.placedCount() / var6,
         var2 + 20.0F,
         var10 ? -11744401 : -998837
      );
      float var13 = var1 + var9 + var8;
      float var15 = this.glueFraction(var7);
      this.panel(var13, var2, var3, var2 + 36.0F, var10 && !this.progress.done() ? -13160410 : -13620959, var10 && !this.progress.done() ? -998837 : -12437202);
      this.textMid("2  СВАРКА", var13 + 14.0F, var2 + 18.0F, 13.0F, this.progress.done() ? -11744401 : (var10 ? -998837 : -10858689), 0);
      int var16 = 0;

      for (int var17 = 0; var17 < var7; var17++) {
         var16 += this.seamMsFor(var17);
      }

      int var18 = Math.round((1.0F - var15) * var16 / 1000.0F);
      this.textMid(
         this.progress.done() ? "ГОТОВО" : (var10 ? "ЕЩЁ " + var18 + " С" : Math.round(var16 / 1000.0F) + " С"),
         var3 - 14.0F,
         var2 + 18.0F,
         13.0F,
         var10 ? -1 : -10858689,
         2
      );
      this.fill(var13 + 130.0F, var2 + 16.0F, var3 - 90.0F, var2 + 20.0F, -14804459);
      this.fill(
         var13 + 130.0F,
         var2 + 16.0F,
         var13 + 130.0F + (var3 - 90.0F - var13 - 130.0F) * Mth.clamp(var15, 0.0F, 1.0F),
         var2 + 20.0F,
         this.progress.done() ? -11744401 : -26052
      );
   }

   private float glueFraction(int var1) {
      if (this.progress.done()) {
         return 1.0F;
      } else {
         float var2 = 0.0F;

         for (int var3 = 0; var3 < this.progress.seamsDone(); var3++) {
            var2 += this.seamMsFor(var3);
         }

         if (this.progress.allPlaced() && this.progress.nextSeam() >= 0) {
            var2 += this.glue * this.seamMsFor(this.progress.nextSeam());
         }

         float var5 = 0.0F;

         for (int var4 = 0; var4 < var1; var4++) {
            var5 += this.seamMsFor(var4);
         }

         return var2 / Math.max(1.0F, var5);
      }
   }

   private void bench(float var1, float var2, float var3, float var4, long var5) {
      this.bx0 = var1;
      this.by0 = var2;
      this.bx1 = var3;
      this.by1 = var4;
      this.panel(var1, var2, var3, var4, -12371409, -12437202);
      this.clip(var1 + 3.0F, var2 + 3.0F, var3 - 3.0F, var4 - 3.0F);

      for (float var7 = var1 + 24.0F; var7 < var3; var7 += 24.0F) {
         this.fill(var7, var2 + 3.0F, var7 + 1.0F, var4 - 3.0F, -11779274);
      }

      for (float var13 = var2 + 24.0F; var13 < var4; var13 += 24.0F) {
         this.fill(var1 + 3.0F, var13, var3 - 3.0F, var13 + 1.0F, -11779274);
      }

      this.unclip();
      this.textMid("ВЕРСТАК", var1 + 16.0F, var2 + 18.0F, 11.0F, -4280424, 0);
      float var14 = 34.0F;
      this.k = Math.min((var3 - var1 - var14 * 2.0F) / this.art.w, (var4 - var2 - var14 * 2.0F - 56.0F) / this.art.h);
      this.ox = (var1 + var3) / 2.0F - this.art.w * this.k / 2.0F;
      this.oy = var2 + var14 + 10.0F + (var4 - var2 - var14 * 2.0F - 56.0F - this.art.h * this.k) / 2.0F;
      int var8 = this.art.parts.length;

      for (int var9 = 0; var9 < var8; var9++) {
         if (!this.progress.placed(var9)) {
            int var10;
            if (var9 != this.dragging && var9 != this.seating) {
               if (this.progress.canPlace(var9) && var9 == 0) {
                  var10 = tone(-998837, 0.45F + 0.4F * this.pulse(var5, 220.0F));
               } else {
                  var10 = this.progress.canPlace(var9) ? -1325400065 : 1358954495;
               }
            } else {
               boolean var11 = var9 == this.dragging
                  && Math.hypot(
                        this.mx - (this.ox + (this.art.rects[var9][0] + this.art.rects[var9][2] / 2.0F) * this.k),
                        this.my - (this.oy + (this.art.rects[var9][1] + this.art.rects[var9][3] / 2.0F) * this.k)
                     )
                     <= 64.0;
               var10 = var11 ? -11744401 : tone(-998837, 0.55F + 0.45F * this.pulse(var5, 120.0F));
            }

            this.drawPart(this.outlines[var9], var9, 0.0F, 0.0F, var10);
         }
      }

      if (this.model) {
         for (int var15 = 0; var15 < var8; var15++) {
            if (this.progress.placed(var15)) {
               this.drawPart(this.tex[var15], var15, 4.0F / this.k, 6.0F / this.k, 1174405120);
            }
         }
      }

      for (int var16 = 0; var16 < var8; var16++) {
         if (this.progress.placed(var16)) {
            this.drawPart(this.tex[var16], var16, 0.0F, 0.0F, -1);
         }
      }

      float var17 = 1.0F - Mth.clamp((float)(var5 - this.lastSnapSoundAt) / 300.0F, 0.0F, 1.0F);
      if (var17 > 0.0F) {
         this.outline(this.ox - 6.0F, this.oy - 6.0F, this.ox + this.art.w * this.k + 6.0F, this.oy + this.art.h * this.k + 6.0F, 2.0F, tone(-11744401, var17));
      }

      if (this.seating >= 0) {
         float var18 = this.pressT();
         float var20 = var18 * var18 * (3.0F - 2.0F * var18);
         if (this.model) {
            this.drawPart(
               this.tex[this.seating],
               this.seating,
               this.seatDx * (1.0F - var20) + (4.0F + 8.0F * (1.0F - var20)) / this.k,
               this.seatDy * (1.0F - var20) + (6.0F + 10.0F * (1.0F - var20)) / this.k,
               1073741824
            );
         }

         this.drawPart(this.tex[this.seating], this.seating, this.seatDx * (1.0F - var20), this.seatDy * (1.0F - var20), -1);
         this.pressButton(var1, var4, var3, var5, var18);
      } else {
         this.pressButton[0] = this.pressButton[1] = this.pressButton[2] = this.pressButton[3] = -1.0F;
      }

      if (this.progress.allPlaced()) {
         this.drawWeld(var5);
      }

      this.drawSparks();
      String var19 = this.currentHint(var5);
      if (!var19.isEmpty() && this.seating < 0) {
         float var21 = this.tw(var19, 13.0F) + 36.0F;
         float var12 = (var1 + var3) / 2.0F;
         this.fill(var12 - var21 / 2.0F, var4 - 44.0F, var12 + var21 / 2.0F, var4 - 16.0F, -803662319);
         this.textMid(var19, var12, var4 - 30.0F, 13.0F, -1, 1);
      }
   }

   private String currentHint(long var1) {
      if (var1 < this.hintUntil && !this.hint.isEmpty()) {
         return this.hint;
      } else if (this.startNs == 0L || this.finished) {
         return "";
      } else if (this.dragging >= 0) {
         return "Отпустите деталь над её пунктирным контуром";
      } else if (!this.progress.placed(0)) {
         return "Перетащите ствольную коробку с полки на верстак — это основа";
      } else if (!this.progress.allPlaced()) {
         return "Перетащите следующую деталь на её контур";
      } else {
         return this.following ? "Варю! Ведите горелку дальше за точкой" : "Зажмите ЛКМ на золотой точке и ведите сварку по шву";
      }
   }

   private void drawPart(ResourceLocation var1, int var2, float var3, float var4, int var5) {
      int[] var6 = this.art.rects[var2];
      float var7 = this.ox + (var6[0] + var3) * this.k;
      float var8 = this.oy + (var6[1] + var4) * this.k;
      this.tex(var1, var7, var8, var7 + var6[2] * this.k, var8 + var6[3] * this.k, var5);
   }

   private void pressButton(float var1, float var2, float var3, long var4, float var6) {
      float var7 = 300.0F;
      float var8 = (var1 + var3) / 2.0F;
      float var9 = var8 - var7 / 2.0F;
      float var10 = var8 + var7 / 2.0F;
      float var11 = var2 - 56.0F;
      float var12 = var2 - 14.0F;
      this.pressButton[0] = var9;
      this.pressButton[1] = var11;
      this.pressButton[2] = var10;
      this.pressButton[3] = var12;
      boolean var13 = this.over(var9, var11, var10, var12);
      int var14 = var13 ? -11845324 : -13094617;
      this.plate(var9, var11, var10, var12, 2, -998837, var14, mix(var14, -1, 0.08F), mix(var14, -16777216, 0.2F), false);
      this.fill(var9 + 3.0F, var11 + 3.0F, var9 + 3.0F + (var7 - 6.0F) * var6, var12 - 3.0F, tone(-998837, 0.45F));
      this.textMid("ЗАБИТЬ ДЕТАЛЬ  " + this.blows + " / 3   [ЛКМ / ПРОБЕЛ]", var8, (var11 + var12) / 2.0F, 14.0F, -1, 1);
      this.outline(var9 - 3.0F, var11 - 3.0F, var10 + 3.0F, var12 + 3.0F, 1.0F, tone(-998837, 0.3F + 0.5F * this.pulse(var4, 140.0F)));
      this.mark("press", var9, var11, var10, var12);
   }

   private static int heat(float var0) {
      if (var0 < 250.0F) {
         return mix(-2864, -19641, var0 / 250.0F);
      } else if (var0 < 1100.0F) {
         return mix(-19641, -3652836, (var0 - 250.0F) / 850.0F);
      } else {
         return var0 < 3200.0F ? mix(-3652836, -7501180, (var0 - 1100.0F) / 2100.0F) : -7501180;
      }
   }

   private void bead(int[] var1, float var2, float var3, int var4) {
      float var5 = this.ox + Mth.lerp(var2, var1[0], var1[2]) * this.k;
      float var6 = this.oy + Mth.lerp(var2, var1[1], var1[3]) * this.k;
      float var7 = this.ox + Mth.lerp(var3, var1[0], var1[2]) * this.k;
      float var8 = this.oy + Mth.lerp(var3, var1[1], var1[3]) * this.k;
      this.line(var5, var6, var7, var8, 6.0F, mix(var4, -16777216, 0.35F));
      this.line(var5, var6, var7, var8, 3.5F, var4);
      float var9 = (float)Math.hypot(var7 - var5, var8 - var6);
      if (!(var9 < 4.0F)) {
         float var10 = (var7 - var5) / var9;
         float var11 = (var8 - var6) / var9;
         int var12 = mix(var4, -1, 0.3F);

         for (float var13 = 3.0F; var13 < var9; var13 += 6.0F) {
            float var14 = var5 + var10 * var13;
            float var15 = var6 + var11 * var13;
            this.line(
               var14 - var11 * 2.6F - var10 * 1.2F,
               var15 + var10 * 2.6F - var11 * 1.2F,
               var14 + var11 * 2.6F - var10 * 1.2F,
               var15 - var10 * 2.6F - var11 * 1.2F,
               1.2F,
               var12
            );
         }
      }
   }

   private void drawWeld(long var1) {
      int var3 = Math.min(FLPVWeaponAssembly.seams(this.weapon), this.art.seams.length);
      int var4 = this.progress.nextSeam();

      for (int var5 = 0; var5 < var3; var5++) {
         int[] var6 = this.art.seams[var5];
         if (var5 < this.progress.seamsDone()) {
            long var22 = var5 < this.heatAt.length ? this.heatAt[var5] : 0L;
            this.bead(var6, 0.0F, 1.0F, var22 == 0L ? -7501180 : heat((float)(var1 - var22) + 400.0F));
         } else if (var5 != var4) {
            this.line(this.ox + var6[0] * this.k, this.oy + var6[1] * this.k, this.ox + var6[2] * this.k, this.oy + var6[3] * this.k, 1.5F, 1627389951);
         } else {
            float var7 = this.ox + var6[0] * this.k;
            float var8 = this.oy + var6[1] * this.k;
            float var9 = this.ox + var6[2] * this.k;
            float var10 = this.oy + var6[3] * this.k;
            float var11 = (float)Math.hypot(var9 - var7, var10 - var8);
            int var12 = Math.max(2, (int)(var11 / 10.0F));

            for (byte var13 = 0; var13 < var12; var13 += 2) {
               float var14 = (float)var13 / var12;
               float var15 = Math.min(1.0F, (float)(var13 + 1) / var12);
               this.line(
                  Mth.lerp(var14, var7, var9),
                  Mth.lerp(var14, var8, var10),
                  Mth.lerp(var15, var7, var9),
                  Mth.lerp(var15, var8, var10),
                  2.0F,
                  -1056964609
               );
            }

            int var23 = this.seamMsFor(var5);
            int var24 = Math.max(1, Math.min(24, (int)(this.glue * var11 / 8.0F)));

            for (int var25 = 0; var25 < var24; var25++) {
               float var16 = this.glue * var25 / var24;
               float var17 = this.glue * (var25 + 1) / var24;
               this.bead(var6, var16, var17, heat((this.glue - (var16 + var17) / 2.0F) * var23));
            }

            float var26 = Mth.lerp(this.glue, var7, var9);
            float var27 = Mth.lerp(this.glue, var8, var10);
            if (this.following && !this.finished) {
               float var28 = this.arcFlicker;
               this.fill(this.bx0 + 3.0F, this.by0 + 3.0F, this.bx1 - 3.0F, this.by1 - 3.0F, tone(-4659969, 0.04F + 0.07F * var28));
               this.circle(var26, var27, 30.0F + 10.0F * var28, tone(-4659969, 0.12F + 0.08F * var28));
               this.circle(var26, var27, 15.0F + 4.0F * var28, tone(-4659969, 0.35F + 0.2F * var28));
               this.circle(var26, var27, 6.0F + 2.0F * var28, -1);

               for (int var18 = 0; var18 < 4; var18++) {
                  float var19 = this.weldRnd.nextFloat() * (float) (Math.PI * 2);
                  float var20 = 6.0F + 12.0F * this.weldRnd.nextFloat();
                  this.line(var26, var27, var26 + Mth.cos(var19) * var20, var27 + Mth.sin(var19) * var20, 1.4F, tone(-1640705, 0.8F));
               }
            } else {
               this.ring(var26, var27, 34.0F, 1.5F, tone(-998837, 0.35F));
               this.circle(var26, var27, 9.0F, tone(-998837, 0.6F + 0.4F * this.pulse(var1, 110.0F)));
               this.circle(var26, var27, 4.0F, -1);
            }

            this.textMid(Math.round((1.0F - this.glue) * var23 / 1000.0F) + " с", var26 + 16.0F, var27 - 22.0F, 11.0F, -1, 0);
         }
      }

      if (var4 >= 0 && !this.finished && this.mx > this.bx0 && this.mx < this.bx1 && this.my > this.by0 && this.my < this.by1) {
         boolean var21 = this.following && this.lmbDown;
         this.line(this.mx, this.my, this.mx + 9.0F, this.my + 12.0F, 3.0F, var21 ? -6480 : -6646388);
         this.line(this.mx + 9.0F, this.my + 12.0F, this.mx + 16.0F, this.my + 21.0F, 7.0F, -12962771);
         this.line(this.mx + 16.0F, this.my + 21.0F, this.mx + 36.0F, this.my + 47.0F, 10.0F, -14541286);
         this.line(this.mx + 18.0F, this.my + 24.0F, this.mx + 21.0F, this.my + 28.0F, 10.0F, -38050);
         if (!var21) {
            this.circle(this.mx, this.my, 2.5F, -3752786);
         }
      }
   }

   private void drawSparks() {
      for (int var1 = 0; var1 < 72; var1++) {
         float var2 = this.spLife[var1];
         if (!(var2 <= 0.0F)) {
            int var3 = tone(mix(-2368, -42476, 1.0F - Mth.clamp(var2, 0.0F, 1.0F)), Mth.clamp(var2 * 1.6F, 0.0F, 1.0F));
            this.line(this.spX[var1], this.spY[var1], this.spX[var1] - this.spVx[var1] * 0.025F, this.spY[var1] - this.spVy[var1] * 0.025F, 1.6F, var3);
         }
      }
   }

   private void drawDragged(int var1, long var2) {
      int[] var4 = this.art.rects[var1];
      float var5 = var4[2] * this.k;
      float var6 = var4[3] * this.k;
      this.tex(
         this.tex[var1], this.mx - var5 / 2.0F + 14.0F, this.my - var6 / 2.0F + 18.0F, this.mx + var5 / 2.0F + 14.0F, this.my + var6 / 2.0F + 18.0F, 1342177280
      );
      this.tex(this.tex[var1], this.mx - var5 / 2.0F, this.my - var6 / 2.0F, this.mx + var5 / 2.0F, this.my + var6 / 2.0F, -251658241);
   }

   private void tray(float var1, float var2, float var3, float var4, long var5) {
      this.panel(var1, var2, var3, var4, -14343910, -12437202);
      this.textMid("ДЕТАЛИ", var1 + 14.0F, var2 + 18.0F, 12.0F, -6385282, 0);
      int var7 = this.art.parts.length;
      float var8 = var2 + 34.0F;
      float var9 = 6.0F;
      float var10 = Math.min(84.0F, (var4 - 10.0F - var8 - var9 * (var7 - 1)) / var7);

      for (int var11 = 0; var11 < var7; var11++) {
         float var12 = var8 + var11 * (var10 + var9);
         float var13 = var12 + var10;
         float var14 = var1 + 10.0F;
         float var15 = var3 - 10.0F;
         boolean var16 = this.progress.placed(var11);
         boolean var17 = this.progress.canPlace(var11);
         boolean var18 = var11 == this.dragging || var11 == this.seating;
         this.cards[var11] = !var16 && !var18 ? new float[]{var14, var12, var15, var13} : null;
         boolean var19 = !var16 && !var18 && this.over(var14, var12, var15, var13) && this.dragging < 0;
         int var20 = var16
            ? tone(-11744401, 0.6F)
            : (var18 ? -998837 : (var19 && var17 ? -998837 : (var11 == 0 && var17 ? tone(-998837, 0.4F + 0.5F * this.pulse(var5, 220.0F)) : -12437202)));
         int var21 = var19 && var17 ? -12831702 : (var16 ? -15457508 : -13620959);
         this.plate(var14, var12, var15, var13, 2, var20, var21, mix(var21, -1, 0.06F), mix(var21, -16777216, 0.2F), false);
         float var22 = Math.min(118.0F, (var15 - var14) * 0.48F);
         float var23 = var10 - 12.0F;
         int[] var24 = this.art.rects[var11];
         float var25 = Math.min(var22 / var24[2], var23 / var24[3]);
         float var26 = var24[2] * var25;
         float var27 = var24[3] * var25;
         float var28 = var14 + 6.0F + (var22 - var26) / 2.0F;
         float var29 = var12 + 6.0F + (var23 - var27) / 2.0F;
         if (!var18) {
            this.tex(
               var16 ? this.outlines[var11] : this.tex[var11],
               var28,
               var29,
               var28 + var26,
               var29 + var27,
               var16 ? tone(-11744401, 0.7F) : (var17 ? -1 : -2130706433)
            );
         }

         float var30 = var14 + var22 + 14.0F;
         float var31 = var15 - var30 - 8.0F;
         List<String> var32 = this.wrap(this.art.names[var11], 11.0F, var31);
         float var33 = (var12 + var13) / 2.0F - (var32.size() - 1) * 7.0F - (!var16 && var17 && var11 != 0 ? 0.0F : 6.0F);

         for (String var35 : var32) {
            this.textMid(var35, var30, var33, 11.0F, var16 ? -11744401 : (var18 ? -998837 : (var17 ? -1 : -10858689)), 0);
            var33 += 14.0F;
         }

         if (var16) {
            this.textMid("УСТАНОВЛЕНО", var30, var33, 9.0F, tone(-11744401, 0.8F), 0);
         } else if (var18) {
            this.textMid(var11 == this.seating ? "НА МЕСТЕ" : "В РУКЕ", var30, var33, 9.0F, -998837, 0);
         } else if (!var17) {
            this.textMid("ПОСЛЕ КОРОБКИ", var30, var33, 9.0F, -10858689, 0);
         } else if (var11 == 0) {
            this.textMid("ОСНОВА · ПЕРВОЙ", var30, var33, 9.0F, -998837, 0);
         }

         this.mark("part:" + var11, var14, var12, var15, var13);
      }
   }

   private void footer(float var1, float var2, float var3, float var4, long var5) {
      String var7 = this.startNs == 0L
         ? "СМЕНА НАЧНЁТСЯ ЧЕРЕЗ МГНОВЕНИЕ…"
         : (
            this.finished
               ? "СМЕНА ОКОНЧЕНА"
               : (
                  this.progress.allPlaced()
                     ? "ЛКМ (зажать) — сварка по шву за точкой   ·   "
                        + FLPVWeaponAssembly.seams(this.weapon)
                        + " швов, около "
                        + Math.round(this.glueMs / 1000.0F)
                        + " с"
                     : "Перетащите деталь на контур   ·   три удара (клик или ПРОБЕЛ) — забить деталь   ·   сначала ствольная коробка"
               )
         );
      this.textMid(var7, var1 + 30.0F, var2 + 32.0F, 12.0F, -10858689, 0);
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
      String var11 = var7 ? "ПРОВЕРКА СБОРКИ…" : (this.serverOk ? "ОРУЖИЕ СОБРАНО" : "СБОРКА НЕ ЗАСЧИТАНА");
      this.pixelArt(PixelIcons.of(var7 ? "clock" : (this.serverOk ? "check" : "cross")), var9 - 336.0F, var10 - 64.0F, 4.0F, var8);
      this.textMid(var11, var9 + 40.0F, var10 - 52.0F, 30.0F, var8, 1);
      this.textMid(
         FLPVWeaponAssembly.title(this.weapon)
            + "   ·   деталей "
            + this.progress.placedCount()
            + " / "
            + FLPVWeaponAssembly.parts(this.weapon)
            + "   ·   швов "
            + this.progress.seamsDone()
            + " / "
            + FLPVWeaponAssembly.seams(this.weapon),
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

   private record Art(String id, int w, int h, String[] parts, String[] names, int[][] rects, int[][] seams) {
   }
}
