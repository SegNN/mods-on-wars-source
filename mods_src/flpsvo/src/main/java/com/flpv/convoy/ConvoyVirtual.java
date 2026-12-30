package com.flpv.convoy;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

final class ConvoyVirtual {
   private ConvoyVirtual() {
   }

   static double[] cumulative(double[][] var0) {
      double[] var1 = new double[var0.length];

      for (int var2 = 1; var2 < var0.length; var2++) {
         double[] var3 = var0[var2 - 1];
         double[] var4 = var0[var2];
         var1[var2] = var1[var2 - 1]
            + Math.sqrt((var4[0] - var3[0]) * (var4[0] - var3[0]) + (var4[1] - var3[1]) * (var4[1] - var3[1]) + (var4[2] - var3[2]) * (var4[2] - var3[2]));
      }

      return var1;
   }

   static double[] pointAt(double[][] var0, double[] var1, double var2) {
      int var4 = 1;

      while (var4 < var0.length - 1 && var1[var4] < var2) {
         var4++;
      }

      double[] var5 = var0[var4 - 1];
      double[] var6 = var0[var4];
      double var7 = Math.max(1.0E-6, var1[var4] - var1[var4 - 1]);
      double var9 = Math.max(0.0, Math.min(1.0, (var2 - var1[var4 - 1]) / var7));
      double var11 = var6[0] - var5[0];
      double var13 = var6[2] - var5[2];
      float var15 = (float)Math.toDegrees(Math.atan2(-var11, var13));
      return new double[]{var5[0] + var11 * var9, var5[1] + (var6[1] - var5[1]) * var9, var5[2] + var13 * var9, var15};
   }

   static double project(double[][] var0, double[] var1, double var2, double var4, double var6) {
      return project(var0, var1, var2, var4, var6, Double.MAX_VALUE);
   }

   static double project(double[][] var0, double[] var1, double var2, double var4, double var6, double var8) {
      double var10 = Double.MAX_VALUE;
      double var12 = Math.max(0.0, var6);

      for (int var14 = 1; var14 < var0.length; var14++) {
         if (!(var1[var14] < var6)) {
            if (var1[var14 - 1] > var8) {
               break;
            }

            double[] var15 = var0[var14 - 1];
            double[] var16 = var0[var14];
            double var17 = var16[0] - var15[0];
            double var19 = var16[2] - var15[2];
            double var21 = var17 * var17 + var19 * var19;
            double var23 = var21 < 1.0E-9 ? 0.0 : Math.max(0.0, Math.min(1.0, ((var2 - var15[0]) * var17 + (var4 - var15[2]) * var19) / var21));
            double var25 = Math.hypot(var2 - (var15[0] + var17 * var23), var4 - (var15[2] + var19 * var23));
            double var27 = var1[var14 - 1] + (var1[var14] - var1[var14 - 1]) * var23;
            if (!(var27 < var6) && !(var27 > var8) && var25 < var10) {
               var10 = var25;
               var12 = var27;
            }
         }
      }

      return var12;
   }

   static boolean playerNear(ServerLevel var0, double var1, double var3, double var5) {
      double var7 = var5 * var5;
      List var9 = var0.players();

      for (int var10 = 0; var10 < var9.size(); var10++) {
         ServerPlayer var11 = (ServerPlayer)var9.get(var10);
         if (!var11.isSpectator()) {
            double var12 = var11.getX() - var1;
            double var14 = var11.getZ() - var3;
            if (var12 * var12 + var14 * var14 <= var7) {
               return true;
            }
         }
      }

      return false;
   }

   static final class Job {
      final double[][] at;
      int next;
      long nextTick;

      Job(double[][] var1) {
         this.at = var1;
      }
   }

   static final class Slot {
      final FLPVConvoys.Vehicle def;
      CompoundTag state;
      float[] botHp;
      List<UUID> botIds;
      final double back;
      final double length;

      Slot(FLPVConvoys.Vehicle var1, CompoundTag var2, float[] var3, double var4, double var6) {
         this.def = var1;
         this.state = var2;
         this.botHp = var3;
         this.back = var4;
         this.length = var6;
      }
   }

   static final class State {
      final double[][] path;
      final double[] cum;
      final double total;
      double headS;
      final List<ConvoyVirtual.Slot> slots = new ArrayList<>();
      float botHpMax;
      int crateSlot = -1;
      long retryTick;
      int fails;
      int farSeconds;
      ConvoyVirtual.Job job;
      long realSince;
      Runnable onReal;
      int joined;
      long nextJoinTick;
      int joinFails;
      int offstage;
      double lastS = Double.NaN;

      State(double[][] var1) {
         this.path = var1;
         this.cum = ConvoyVirtual.cumulative(var1);
         this.total = this.cum[this.cum.length - 1];
      }

      double[] at(double var1) {
         return ConvoyVirtual.pointAt(this.path, this.cum, var1);
      }

      double[] head() {
         return this.at(this.headS);
      }
   }
}
