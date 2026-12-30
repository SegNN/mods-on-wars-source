package com.flpv.util;

import net.minecraft.server.level.ServerPlayer;

public final class FLPVPressClock {
   public static final int SLACK_MS = 25;
   public static final int MIN_TOLERANCE_MS = 150;
   public static final int MAX_TOLERANCE_MS = 450;
   public static final int MAX_BEGIN_MS = 6000;
   private long startMs;
   private final int maxPresses;
   private boolean begun;
   private long minLag = Long.MAX_VALUE;
   private long maxLag = Long.MIN_VALUE;
   private int lastClientMs = -1073741824;
   private int presses;

   public FLPVPressClock(long var1, int var3) {
      this.startMs = var1;
      this.maxPresses = var3;
   }

   public long startMs() {
      return this.startMs;
   }

   public void backdate(long var1) {
      this.startMs -= var1;
   }

   public boolean begun() {
      return this.begun;
   }

   public int presses() {
      return this.presses;
   }

   public int lastClientMs() {
      return this.lastClientMs;
   }

   public static int toleranceFor(ServerPlayer var0) {
      int var1 = var0 == null ? 0 : Math.max(0, var0.latency);
      float var2 = 0.0F;

      try {
         if (var0 != null && var0.server != null) {
            var2 = var0.server.getAverageTickTime();
         }
      } catch (Throwable var5) {
      }

      long var3 = 150L + var1 + (long)Math.max(0.0F, Math.min(200.0F, var2));
      return (int)Math.max(150L, Math.min(450L, var3));
   }

   public boolean begin(long var1) {
      return this.begin(var1, 6000);
   }

   public boolean begin(long var1, int var3) {
      if (this.begun) {
         return false;
      } else {
         long var4 = var1 - this.startMs;
         if (var4 >= -25L && var4 <= var3) {
            this.begun = true;
            this.minLag = this.maxLag = Math.max(0L, var4);
            this.lastClientMs = 0;
            return true;
         } else {
            return false;
         }
      }
   }

   public FLPVPressClock.Verdict press(long var1, int var3, int var4, int var5) {
      if (this.begun && var3 >= 0 && this.presses < this.maxPresses) {
         if (var3 < (long)this.lastClientMs + Math.max(0, var4)) {
            return FLPVPressClock.Verdict.BAD;
         } else {
            long var6 = var1 - this.startMs - var3;
            if (var6 < -25L) {
               return FLPVPressClock.Verdict.OUT_OF_TIME;
            } else {
               long var8 = Math.min(this.minLag, var6);
               long var10 = Math.max(this.maxLag, var6);
               if (var10 - var8 > var5) {
                  return FLPVPressClock.Verdict.OUT_OF_TIME;
               } else {
                  this.minLag = var8;
                  this.maxLag = var10;
                  this.lastClientMs = var3;
                  this.presses++;
                  return FLPVPressClock.Verdict.OK;
               }
            }
         }
      } else {
         return FLPVPressClock.Verdict.BAD;
      }
   }

   public String describe(long var1, int var3) {
      return "lag " + (var1 - this.startMs - var3) + " ms, accepted " + (this.begun ? this.minLag + ".." + this.maxLag : "-") + " ms, presses " + this.presses;
   }

   public long serverElapsed(long var1) {
      return var1 - this.startMs;
   }

   public static enum Verdict {
      OK,
      OUT_OF_TIME,
      BAD;
   }
}
