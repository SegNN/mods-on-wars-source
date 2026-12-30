package com.flpv.economy;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class FLPVMiningGames {
   public static final int GAUGE = 0;
   public static final int SPOT = 1;
   public static final int CONTOUR = 2;
   public static final int RHYTHM = 3;
   public static final String[] IDS = new String[]{"gauge", "spot", "contour", "rhythm"};
   public static final String[] TITLES = new String[]{"СТРЕЛКА", "СЛАБОЕ МЕСТО", "ЖИЛА ПО КОНТУРУ", "УДАРНЫЙ РИТМ"};
   public static final int REVISION = 20261107;
   public static final int MISS_LOCK_MS = 450;
   public static final int KEY_LOCK_MS = 300;
   private static final double TWO_PI = Math.PI * 2;
   private static final Map<UUID, Integer> CLIENT_REVISION = new ConcurrentHashMap<>();
   private static final Map<UUID, Integer> LAST_GAME = new ConcurrentHashMap<>();
   public static final int MAX_BATCH = 40;
   public static final int SPOT_LEN = 13;
   private static final int S_CX = 0;
   private static final int S_CY = 1;
   private static final int S_AX = 2;
   private static final int S_AY = 3;
   private static final int S_WX = 4;
   private static final int S_WY = 5;
   private static final int S_PX = 6;
   private static final int S_PY = 7;
   private static final int S_SHOW = 8;
   private static final int S_LEAD = 9;
   private static final int S_PERIOD = 10;
   private static final int S_DUTY = 11;
   private static final int S_RADIUS = 12;
   public static final int SPOT_PAUSE_MS = 500;
   public static final float C_X0 = 0.08F;
   public static final float C_X1 = 0.92F;
   public static final float C_HALF = 0.05F;
   public static final float C_GRAB = 0.08F;
   public static final double C_VMAX = 2.6;
   public static final int C_CHECKPOINTS = 4;
   public static final int LANES = 4;
   public static final int WINDOW_MS = 120;
   public static final int APPROACH_MS = 1100;
   public static final int AHEAD = 3;
   public static final int GOOD_MS = 60;
   private static final int FIRST_MS = 1700;
   private static final int GAP_MIN_MS = 620;
   private static final int GAP_MAX_MS = 1000;

   private FLPVMiningGames() {
   }

   public static void noteClient(UUID var0, int var1) {
      if (var0 != null) {
         CLIENT_REVISION.put(var0, var1);
      }
   }

   public static boolean knows(UUID var0) {
      Integer var1 = var0 == null ? null : CLIENT_REVISION.get(var0);
      return var1 != null && var1 >= 20261107;
   }

   public static void forget(UUID var0) {
      CLIENT_REVISION.remove(var0);
      LAST_GAME.remove(var0);
   }

   public static void noteClientForTests(UUID var0, int var1) {
      noteClient(var0, var1);
   }

   public static boolean gaugeOnly() {
      String var0 = System.getProperty("flpv.mineGames", "");
      return "gauge".equalsIgnoreCase(var0) || Boolean.getBoolean("flpv.smoke");
   }

   public static int pick(UUID var0, Random var1) {
      FLPVMiningConfig.Games var2 = FLPVMiningConfig.get().games;
      int[] var3 = new int[]{var2.gauge, var2.spot, var2.contour, var2.rhythm};
      if (var0 != null && !gaugeOnly() && knows(var0)) {
         Integer var4 = LAST_GAME.get(var0);
         if (var2.noRepeat && var4 != null) {
            int var5 = 0;

            for (int var6 = 0; var6 < var3.length; var6++) {
               if (var6 != var4) {
                  var5 += var3[var6];
               }
            }

            if (var5 > 0) {
               var3[var4] = 0;
            }
         }

         int var10 = 0;

         for (int var9 : var3) {
            var10 += var9;
         }

         int var12 = var1.nextInt(Math.max(1, var10));
         int var13 = 0;

         for (int var14 = 0; var14 < var3.length; var14++) {
            if (var12 < var3[var14]) {
               var13 = var14;
               break;
            }

            var12 -= var3[var14];
         }

         LAST_GAME.put(var0, var13);
         return var13;
      } else {
         return 0;
      }
   }

   public static int strikesFor(int var0) {
      FLPVMiningConfig.Games var1 = FLPVMiningConfig.get().games;

      return switch (var0) {
         case 1 -> var1.spotHits;
         case 2 -> 4;
         case 3 -> var1.rhythmHits;
         default -> 8;
      };
   }

   public static int packSample(boolean var0, int var1, int var2) {
      return (var0 ? 1048576 : 0) | Math.max(0, Math.min(1000, var1)) << 10 | Math.max(0, Math.min(1000, var2));
   }

   public static FLPVMiningGames.Play create(int var0, Random var1, FLPVMiningWatch.Trace var2) {
      return (FLPVMiningGames.Play)(switch (var0) {
         case 1 -> new FLPVMiningGames.SpotPlay(var1, var2, strikesFor(1));
         case 2 -> new FLPVMiningGames.ContourPlay(var1, var2, strikesFor(2));
         case 3 -> new FLPVMiningGames.RhythmPlay(var1, var2, strikesFor(3));
         default -> null;
      });
   }

   public static float[] spotTarget(Random var0, int var1, int var2) {
      return new float[]{
         0.3F + var0.nextFloat() * 0.4F,
         0.3F + var0.nextFloat() * 0.4F,
         0.08F + var0.nextFloat() * 0.12F,
         0.08F + var0.nextFloat() * 0.12F,
         1.6F + var0.nextFloat() * 1.4F,
         1.3F + var0.nextFloat() * 1.4F,
         var0.nextFloat() * (float) (Math.PI * 2),
         var0.nextFloat() * (float) (Math.PI * 2),
         var2 + 500,
         150 + var0.nextInt(300),
         Math.max(800.0F, 1250.0F - 40.0F * var1),
         0.46F,
         Math.max(0.065F, 0.088F - 0.003F * var1)
      };
   }

   public static double spotX(float[] var0, double var1) {
      return var0[0] + var0[2] * StrictMath.sin(var0[4] * ((var1 - var0[8]) / 1000.0) + var0[6]);
   }

   public static double spotY(float[] var0, double var1) {
      return var0[1] + var0[3] * StrictMath.sin(var0[5] * ((var1 - var0[8]) / 1000.0) + var0[7]);
   }

   public static boolean spotOpen(float[] var0, double var1) {
      double var3 = var0[8] + var0[9];
      return var1 < var3 ? false : (var1 - var3) % var0[10] / var0[10] < var0[11];
   }

   public static boolean spotShown(float[] var0, double var1) {
      return var1 >= var0[8];
   }

   public static double spotUntilOpen(float[] var0, double var1) {
      double var3 = var0[8] + var0[9];
      if (var1 < var3) {
         return var3 - var1;
      } else {
         double var5 = (var1 - var3) % var0[10];
         return var5 < var0[11] * var0[10] ? 0.0 : var0[10] - var5;
      }
   }

   public static float spotRadius(float[] var0) {
      return var0[12];
   }

   public static double spotMiss(float[] var0, double var1, int var3, int var4) {
      double var5 = var3 / 1000.0 - spotX(var0, var1);
      double var7 = var4 / 1000.0 - spotY(var0, var1);
      return Math.sqrt(var5 * var5 + var7 * var7) / var0[12];
   }

   public static boolean spotHit(float[] var0, double var1, int var3, int var4) {
      if (!spotOpen(var0, var1)) {
         return false;
      } else {
         double var5 = var3 / 1000.0 - spotX(var0, var1);
         double var7 = var4 / 1000.0 - spotY(var0, var1);
         return Math.sqrt(var5 * var5 + var7 * var7) <= var0[12] + 0.004;
      }
   }

   public static double spotTimeError(float[] var0, double var1) {
      double var3 = var0[8] + var0[9];
      double var5 = Math.floor((var1 - var3) / var0[10]);
      return var1 - (var3 + var5 * var0[10] + var0[11] * var0[10] / 2.0);
   }

   public static float[] contourLine(Random var0) {
      return new float[]{
         0.12F + var0.nextFloat() * 0.1F,
         0.6F + var0.nextFloat() * 0.4F,
         var0.nextFloat(),
         0.03F + var0.nextFloat() * 0.06F,
         1.4F + var0.nextFloat() * 0.6F,
         var0.nextFloat()
      };
   }

   public static double contourY(float[] var0, double var1) {
      return 0.5 + var0[0] * StrictMath.sin((Math.PI * 2) * (var0[1] * var1 + var0[2])) + var0[3] * StrictMath.sin((Math.PI * 2) * (var0[4] * var1 + var0[5]));
   }

   static double contourSlope(float[] var0, double var1) {
      return var0[0] * (Math.PI * 2) * var0[1] * StrictMath.cos((Math.PI * 2) * (var0[1] * var1 + var0[2]))
         + var0[3] * (Math.PI * 2) * var0[4] * StrictMath.cos((Math.PI * 2) * (var0[4] * var1 + var0[5]));
   }

   public static double contourDistance(float[] var0, double var1, double var3) {
      double var5 = Math.max(0.08F, Math.min(0.92F, var1));
      double var7 = Math.abs(var3 - contourY(var0, var5)) / Math.sqrt(1.0 + contourSlope(var0, var5) * contourSlope(var0, var5));
      return var1 == var5 ? var7 : Math.sqrt(var7 * var7 + (var1 - var5) * (var1 - var5));
   }

   public static double[] contourPoint(float[] var0, double var1) {
      double var3 = 0.08F + var1 * 0.84000003F;
      return new double[]{var3, contourY(var0, var3)};
   }

   public static double contourProgress(double var0) {
      return Math.max(0.0, Math.min(1.0, (var0 - 0.08F) / 0.84000003F));
   }

   public static boolean contourSegmentInside(float[] var0, double var1, double var3, double var5, double var7) {
      int var9 = (int)Math.ceil(Math.max(Math.abs(var5 - var1), Math.abs(var7 - var3)) / 0.02);

      for (int var10 = 1; var10 <= Math.max(1, var9); var10++) {
         double var11 = (double)var10 / Math.max(1, var9);
         if (contourDistance(var0, var1 + (var5 - var1) * var11, var3 + (var7 - var3) * var11) > 0.05400000074505806) {
            return false;
         }
      }

      return true;
   }

   public static double contourCheckpoint(double var0) {
      return Math.min(3.0, Math.floor(var0 * 4.0 + 1.0E-9)) / 4.0;
   }

   static final class ContourPlay extends FLPVMiningGames.Play {
      final float[] line;
      double progress;
      double checkpoint;
      double lastU;
      double lastX;
      double lastY;
      int lastT;
      boolean gripped;

      ContourPlay(Random var1, FLPVMiningWatch.Trace var2, int var3) {
         super(var1, var2, var3);
         this.line = FLPVMiningGames.contourLine(var1);
      }

      @Override
      public int game() {
         return 2;
      }

      @Override
      public float[] startData() {
         return (float[])this.line.clone();
      }

      @Override
      public float[] stateData() {
         return new float[]{(float)this.progress, (float)this.checkpoint, this.gripped ? 1.0F : 0.0F};
      }

      @Override
      public int minElapsedMs() {
         return 2500;
      }

      @Override
      public boolean eventsAreSamples() {
         return true;
      }

      @Override
      public FLPVMiningGames.Out input(int var1, int var2, int var3, int var4, int var5, int[] var6) {
         if (var1 != 7) {
            return FLPVMiningGames.Out.BAD;
         } else if (!this.samples(var2, var6)) {
            return FLPVMiningGames.Out.BAD;
         } else {
            return this.progress >= 0.995 && this.gripped ? FLPVMiningGames.Out.WON : FLPVMiningGames.Out.REPLY;
         }
      }

      @Override
      protected void onSample(int var1, int var2, int var3, boolean var4) {
         super.onSample(var1, var2, var3, var4);
         if (!(this.progress >= 0.995)) {
            double var5 = var2 / 1000.0;
            double var7 = var3 / 1000.0;
            if (!this.gripped) {
               if (var4) {
                  double[] var14 = FLPVMiningGames.contourPoint(this.line, this.checkpoint);
                  if (Math.hypot(var5 - var14[0], var7 - var14[1]) <= 0.08F) {
                     this.gripped = true;
                     this.lastU = this.checkpoint;
                     this.lastX = var5;
                     this.lastY = var7;
                     this.lastT = var1;
                  }
               }
            } else if (!var4) {
               this.breakLine();
            } else if (!FLPVMiningGames.contourSegmentInside(this.line, this.lastX, this.lastY, var5, var7)) {
               this.breakLine();
            } else {
               double var9 = FLPVMiningGames.contourProgress(var5);
               int var11 = Math.max(1, var1 - this.lastT);
               double var12 = 2.6 * var11 / 1000.0 + 0.015;
               if (!(Math.abs(var9 - this.lastU) > var12)) {
                  if (var11 >= 8) {
                     this.trace
                        .grip(
                           var7 - FLPVMiningGames.contourY(this.line, Math.max(0.08F, Math.min(0.92F, var5))),
                           Math.hypot(var5 - this.lastX, var7 - this.lastY) / (var11 / 1000.0),
                           Math.abs(var5 - this.lastX) / (var11 / 1000.0),
                           0.05F
                        );
                  }

                  this.lastU = var9;
                  this.lastX = var5;
                  this.lastY = var7;
                  this.lastT = var1;
                  this.progress = Math.max(this.progress, var9);
                  this.checkpoint = FLPVMiningGames.contourCheckpoint(this.progress);
               }
            }
         }
      }

      private void breakLine() {
         this.miss++;
         this.trace.misses++;
         this.progress = this.checkpoint;
         this.gripped = false;
      }
   }

   public static enum Out {
      SILENT,
      REPLY,
      WON,
      BAD;
   }

   public abstract static class Play {
      protected final Random rnd;
      protected final FLPVMiningWatch.Trace trace;
      public final int strikes;
      public int good;
      public int miss;
      public int lockUntilMs;
      private int lastSampleMs;

      protected Play(Random var1, FLPVMiningWatch.Trace var2, int var3) {
         this.rnd = var1;
         this.trace = var2;
         this.strikes = var3;
      }

      public abstract int game();

      public abstract float[] startData();

      public abstract float[] stateData();

      public abstract int minElapsedMs();

      public abstract boolean eventsAreSamples();

      public abstract FLPVMiningGames.Out input(int var1, int var2, int var3, int var4, int var5, int[] var6);

      protected void onSample(int var1, int var2, int var3, boolean var4) {
         this.trace.sample(var1, var2, var3, var4);
      }

      protected final boolean samples(int var1, int[] var2) {
         if (var2 != null && var2.length >= 2 && var2.length <= 80 && (var2.length & 1) == 0) {
            int var3 = this.lastSampleMs;

            for (byte var4 = 0; var4 < var2.length; var4 += 2) {
               int var5 = var2[var4];
               int var6 = var2[var4 + 1];
               if (var5 < 0 || var5 > 20000 || var6 < 0) {
                  return false;
               }

               var3 += var5;
               int var7 = Math.min(1000, var6 >> 10 & 1023);
               int var8 = Math.min(1000, var6 & 1023);
               this.onSample(var3, var7, var8, (var6 >> 20 & 1) != 0);
            }

            if (Math.abs(var3 - var1) > 2) {
               return false;
            } else {
               this.lastSampleMs = var3;
               return true;
            }
         } else {
            return false;
         }
      }
   }

   static final class RhythmPlay extends FLPVMiningGames.Play {
      final List<int[]> notes = new ArrayList<>();
      int nextIndex;
      int lastHit = 1699;
      int lastLane = -1;

      RhythmPlay(Random var1, FLPVMiningWatch.Trace var2, int var3) {
         super(var1, var2, var3);
         this.reveal();
      }

      private void reveal() {
         while (this.notes.size() < 3) {
            int var1;
            if (this.lastLane < 0) {
               var1 = this.rnd.nextInt(4);
            } else {
               var1 = this.rnd.nextInt(3);
               if (var1 >= this.lastLane) {
                  var1++;
               }
            }

            this.lastLane = var1;
            this.lastHit = this.nextIndex == 0 ? 1700 : this.lastHit + 620 + this.rnd.nextInt(381);
            this.notes.add(new int[]{this.nextIndex++, var1, this.lastHit});
         }
      }

      @Override
      public int game() {
         return 3;
      }

      @Override
      public float[] startData() {
         return this.stateData();
      }

      @Override
      public float[] stateData() {
         float[] var1 = new float[1 + this.notes.size() * 3];
         var1[0] = this.notes.size();

         for (int var2 = 0; var2 < this.notes.size(); var2++) {
            int[] var3 = this.notes.get(var2);
            var1[1 + var2 * 3] = var3[0];
            var1[2 + var2 * 3] = var3[1];
            var1[3 + var2 * 3] = var3[2];
         }

         return var1;
      }

      @Override
      public int minElapsedMs() {
         return 1700 + (this.strikes - 1) * 620 - 120;
      }

      @Override
      public boolean eventsAreSamples() {
         return false;
      }

      private void expire(int var1) {
         while (!this.notes.isEmpty() && ((int[])this.notes.get(0))[2] + 120 < var1) {
            this.notes.remove(0);
            this.miss++;
            this.trace.misses++;
         }

         this.reveal();
      }

      @Override
      public FLPVMiningGames.Out input(int var1, int var2, int var3, int var4, int var5, int[] var6) {
         if (var1 == 6) {
            this.expire(var2);
            return FLPVMiningGames.Out.REPLY;
         } else if (var1 != 5 || var5 < 0 || var5 >= 4) {
            return FLPVMiningGames.Out.BAD;
         } else if (var2 < this.lockUntilMs) {
            return FLPVMiningGames.Out.REPLY;
         } else {
            this.expire(var2);
            int[] var7 = this.notes.isEmpty() ? null : this.notes.get(0);
            if (var7 != null && Math.abs(var2 - var7[2]) <= 120) {
               this.notes.remove(0);
               if (var7[1] == var5) {
                  this.good++;
                  this.trace.hit(var2, Math.abs(var2 - var7[2]) / 60.0, var2 - var7[2]);
               } else {
                  this.miss++;
                  this.trace.misses++;
                  this.lockUntilMs = var2 + 300;
               }

               this.reveal();
            } else {
               this.miss++;
               this.trace.misses++;
               this.lockUntilMs = var2 + 300;
            }

            return this.good >= this.strikes ? FLPVMiningGames.Out.WON : FLPVMiningGames.Out.REPLY;
         }
      }
   }

   static final class SpotPlay extends FLPVMiningGames.Play {
      float[] target;

      SpotPlay(Random var1, FLPVMiningWatch.Trace var2, int var3) {
         super(var1, var2, var3);
         this.target = FLPVMiningGames.spotTarget(var1, 0, 0);
      }

      @Override
      public int game() {
         return 1;
      }

      @Override
      public float[] startData() {
         return (float[])this.target.clone();
      }

      @Override
      public float[] stateData() {
         return (float[])this.target.clone();
      }

      @Override
      public int minElapsedMs() {
         return 500 + 650 * this.strikes;
      }

      @Override
      public boolean eventsAreSamples() {
         return false;
      }

      @Override
      public FLPVMiningGames.Out input(int var1, int var2, int var3, int var4, int var5, int[] var6) {
         if (var1 == 7) {
            return this.samples(var2, var6) ? FLPVMiningGames.Out.SILENT : FLPVMiningGames.Out.BAD;
         } else if (var1 != 4 || var3 < 0 || var3 > 1000 || var4 < 0 || var4 > 1000) {
            return FLPVMiningGames.Out.BAD;
         } else if (var2 < this.lockUntilMs) {
            return FLPVMiningGames.Out.REPLY;
         } else {
            if (FLPVMiningGames.spotHit(this.target, var2, var3, var4)) {
               this.good++;
               this.trace.hit(var2, FLPVMiningGames.spotMiss(this.target, var2, var3, var4), FLPVMiningGames.spotTimeError(this.target, var2));
               if (this.good >= this.strikes) {
                  return FLPVMiningGames.Out.WON;
               }

               this.target = FLPVMiningGames.spotTarget(this.rnd, this.good, var2);
            } else {
               this.miss++;
               this.trace.misses++;
               this.lockUntilMs = var2 + 450;
            }

            return FLPVMiningGames.Out.REPLY;
         }
      }
   }
}
