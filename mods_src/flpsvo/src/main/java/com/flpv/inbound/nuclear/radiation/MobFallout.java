package com.flpv.inbound.nuclear.radiation;

import com.flpv.inbound.nuclear.Detonation;
import com.flpv.inbound.nuclear.NuclearEvents;
import com.flpv.inbound.nuclear.world.NukeSeen;
import com.flpv.inbound.nuclear.world.WorkClock;
import com.flpv.inbound.registry.ModAttachments;
import com.flpv.inbound.util.Terrain;
import java.util.List;
import java.util.function.DoubleUnaryOperator;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.entity.EntityTypeTest;
import org.jetbrains.annotations.Nullable;

public final class MobFallout {
   public static final int PERIOD = 200;
   static final double BACKGROUND = 0.01;
   private static final long SHORT = 400L;
   static final int INTEGRAL_STEPS = 64;
   @Nullable
   private List<? extends Mob> mobs;
   private int next;
   private static final long NONE = Long.MIN_VALUE;
   private long lastSnapshot = Long.MIN_VALUE;
   private long passStart;

   public void work(ServerLevel var1, List<Detonation> var2, WorkClock var3) {
      long var4 = var1.getGameTime();
      if (this.mobs == null) {
         if (!enabled(var2)) {
            this.lastSnapshot = Long.MIN_VALUE;
            return;
         }

         if (this.lastSnapshot != Long.MIN_VALUE && var4 - this.lastSnapshot < 200L || !var3.canStart()) {
            return;
         }

         long var6 = var3.begin();
         this.mobs = var1.getEntities(EntityTypeTest.forClass(Mob.class), RadiationTicker::affectsMob);
         this.passStart = this.lastSnapshot == Long.MIN_VALUE ? var4 - 200L : this.lastSnapshot;
         this.lastSnapshot = var4;
         this.next = 0;
         var3.end(var6);
      }

      while (this.next < this.mobs.size() && var3.canStart()) {
         long var8 = var3.begin();
         this.expose(var1, var2, this.mobs.get(this.next++), var4);
         var3.end(var8);
      }

      if (this.next >= this.mobs.size()) {
         this.mobs = null;
      }
   }

   private void expose(ServerLevel var1, List<Detonation> var2, Mob var3, long var4) {
      if (var3.isAlive() && Terrain.ready(var1, var3.blockPosition())) {
         NukeSeen var6 = ModAttachments.existing(var3, ModAttachments.NUKE_SEEN).orElse(NukeSeen.NONE);
         int var7 = NuclearEvents.get(var1).lateFrom();
         double var8 = 0.0;
         long var10 = 0L;

         for (Detonation var13 : var2) {
            long var14 = var6.falloutAt() >= 0L ? Math.max(var6.falloutAt(), var13.gameTime()) : (var13.id() >= var7 ? var13.gameTime() : this.passStart);
            if (var14 < var4) {
               var8 += exposure(var13, var3.getX(), var3.getZ(), var14 - var13.gameTime(), var4 - var13.gameTime());
               var10 = Math.max(var10, var4 - var14);
            }
         }

         ModAttachments.set(var3, ModAttachments.NUKE_SEEN, var6.withFallout(var4));
         if (!(var8 < 0.01 * var10 / 1000.0)) {
            double var16 = var8 * Shielding.fallout(var1, RadiationTicker.middle(var3)) * 0.01;
            RadiationTicker.addDose(var3, (float)var16);
         }
      }
   }

   static double exposure(Detonation var0, double var1, double var3, long var5, long var7) {
      return var7 - var5 <= 400L
         ? var0.falloutRate(var1, var3, var7) * (var7 - var5) / 1000.0
         : integral(var5x -> var0.falloutRate(var1, var3, (long)var5x), var5, var7) / 1000.0;
   }

   static double integral(DoubleUnaryOperator var0, double var1, double var3) {
      double var5 = Math.max(var1, 1.0);
      if (var3 <= var5) {
         return 0.0;
      } else {
         double var7 = Math.pow(var3 / var5, 0.015625);
         double var9 = 0.0;

         for (int var11 = 0; var11 < 64; var11++) {
            double var12 = var11 == 63 ? var3 : var5 * var7;
            var9 += var0.applyAsDouble(Math.sqrt(var5 * var12)) * (var12 - var5);
            var5 = var12;
         }

         return var9;
      }
   }

   private static boolean enabled(List<Detonation> var0) {
      return false;
   }

   public void clear() {
      this.mobs = null;
   }
}
