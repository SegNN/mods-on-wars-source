package com.flpv.inbound.client.far;

import com.flpv.inbound.client.fx.plume.TrailModel;
import com.flpv.inbound.client.fx.smoke.LaunchCloud;
import java.util.Arrays;

final class TrailPoints {
   static final int CAPACITY = 16384;
   static final long NONE = -1L;
   final double[] x = new double[16384];
   final double[] y = new double[16384];
   final double[] z = new double[16384];
   final long[] birth = new long[16384];
   final int[] light = new int[16384];
   final TrailModel.Trail[] style = new TrailModel.Trail[16384];
   final int[] owner = new int[16384];
   final float[] inverse = new float[16384];
   final float[] life = new float[16384];
   final float[] ice = new float[16384];
   final float[] wind = new float[16384];
   final float[] excess = new float[16384];
   final float[] rise = new float[16384];
   final float[] brunt = new float[16384];
   final double[] path = new double[16384];
   final float[] clearance = new float[16384];
   final int[] bendAge = new int[16384];
   final float[] bend = new float[98304];
   final float[] stability = new float[16384];
   final LaunchCloud[] cloud = new LaunchCloud[16384];
   final float[] column = new float[16384];
   final long[] prev = new long[16384];
   final boolean[] last = new boolean[16384];
   private long next;
   private long first;

   static int index(long var0) {
      return (int)(var0 % 16384L);
   }

   long add(
      double var1,
      double var3,
      double var5,
      long var7,
      TrailModel.Trail var9,
      int var10,
      int var11,
      long var12,
      float var14,
      float var15,
      float var16,
      float var17,
      float var18,
      float var19,
      float var20,
      float var21
   ) {
      int var22 = index(this.next);
      this.stability[var22] = var21;
      this.excess[var22] = var18;
      this.rise[var22] = var19;
      this.brunt[var22] = var20;
      this.inverse[var22] = var14;
      this.life[var22] = var15;
      this.ice[var22] = var16;
      this.wind[var22] = var17;
      this.x[var22] = var1;
      this.y[var22] = var3;
      this.z[var22] = var5;
      this.birth[var22] = var7;
      this.light[var22] = var10;
      this.style[var22] = var9;
      this.owner[var22] = var11;
      this.prev[var22] = var12;
      this.cloud[var22] = null;
      this.column[var22] = 0.0F;
      this.clearance[var22] = Float.POSITIVE_INFINITY;
      this.bendAge[var22] = -1;
      this.last[var22] = false;
      if (this.holds(var12)) {
         this.last[index(var12)] = false;
      }

      this.next++;
      this.first = Math.max(this.first, this.next - 16384L);
      return this.next - 1L;
   }

   void finish(long var1) {
      if (this.holds(var1)) {
         this.last[index(var1)] = true;
      }
   }

   long first() {
      return this.first;
   }

   long end() {
      return this.next;
   }

   boolean holds(long var1) {
      return var1 >= this.first && var1 < this.next;
   }

   boolean isEmpty() {
      return this.first == this.next;
   }

   void expire(double var1) {
      while (this.first < this.next) {
         int var3 = index(this.first);
         if (this.style[var3] != null && var1 - this.birth[var3] < this.life[var3]) {
            return;
         }

         this.style[var3] = null;
         this.cloud[var3] = null;
         this.first++;
      }
   }

   void hold() {
      for (long var1 = this.first; var1 < this.next; var1++) {
         this.birth[index(var1)]++;
      }
   }

   void kill(int var1) {
      for (long var2 = this.first; var2 < this.next; var2++) {
         int var4 = index(var2);
         if (this.owner[var4] == var1) {
            this.style[var4] = null;
         }
      }
   }

   void clear() {
      Arrays.fill(this.style, null);
      Arrays.fill(this.cloud, null);
      this.first = this.next;
   }
}
