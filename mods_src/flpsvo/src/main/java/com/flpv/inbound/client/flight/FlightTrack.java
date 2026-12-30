package com.flpv.inbound.client.flight;

import com.flpv.inbound.client.ClientWeaponSpec;
import com.flpv.inbound.client.sound.Acoustics;
import com.flpv.inbound.defense.InterceptorSpec;
import com.flpv.inbound.entity.BunkerBusterEntity;
import com.flpv.inbound.entity.FlightPhase;
import com.flpv.inbound.entity.InterceptorEntity;
import com.flpv.inbound.entity.StrikeProjectile;
import com.flpv.inbound.net.S2C;
import com.flpv.inbound.strike.WeaponType;
import java.util.UUID;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class FlightTrack implements Acoustics.Path {
   private static final int CAPACITY = 1264;
   private static final int MAX_GAP = 8;
   public final UUID id;
   @Nullable
   public final WeaponType weapon;
   public final boolean bomber;
   private final double[] xs = new double[1264];
   private final double[] ys = new double[1264];
   private final double[] zs = new double[1264];
   private final double[] vxs = new double[1264];
   private final double[] vys = new double[1264];
   private final double[] vzs = new double[1264];
   private final int[] phases = new int[1264];
   private final int[] phaseAges = new int[1264];
   private final double[] axs = new double[1264];
   private final double[] ays = new double[1264];
   private final double[] azs = new double[1264];
   private final float[] yaws = new float[1264];
   private final float[] pitches = new float[1264];
   private final float[] rolls = new float[1264];
   private final boolean[] servers = new boolean[1264];
   private long first = -1L;
   private long last = -1L;
   private long previous = -1L;
   private long death = Long.MAX_VALUE;
   private boolean confirmedEnd;
   private double maxSpeed;
   private int slack = 1;
   private boolean fromEntity;
   private boolean drilling;
   private double launchGround = Double.NaN;

   public FlightTrack(UUID var1, @Nullable WeaponType var2, boolean var3) {
      this.id = var1;
      this.weapon = var2;
      this.bomber = var3;
   }

   public static FlightTrack interceptor(UUID var0) {
      return new FlightTrack(var0, (WeaponType)null, false);
   }

   public void record(long var1, InterceptorEntity var3) {
      Vec3 var4 = var3.position().subtract(var3.xo, var3.yo, var3.zo);
      int var5 = var3.age();
      boolean var6 = var5 <= InterceptorSpec.SAM.boostTicks();
      this.append(
         var1,
         new FlightTrack.Sample(
            var3.position(),
            var4,
            var3.getYRot(),
            var3.getXRot(),
            0.0F,
            (var6 ? FlightPhase.BOOST : FlightPhase.CRUISE).ordinal(),
            var6 ? var5 : var5 - InterceptorSpec.SAM.boostTicks(),
            var3.position().add(var4.scale(1200.0)),
            false
         )
      );
      this.fromEntity = true;
      this.slack = 1;
   }

   public void record(long var1, StrikeProjectile var3) {
      this.append(
         var1,
         new FlightTrack.Sample(
            var3.position(),
            var3.velocity(),
            var3.getYRot(),
            var3.getXRot(),
            var3.roll(),
            var3.flightPhase().ordinal(),
            var3.phaseAge(),
            var3.aimPoint(),
            false
         )
      );
      this.fromEntity = true;
      this.slack = 1;
      boolean var4;
      if (var3 instanceof BunkerBusterEntity var5 && var5.isDrilling()) {
         var4 = true;
      } else {
         var4 = false;
      }

      this.drilling = var4;
   }

   public void record(long var1, S2C.FarFlight var3) {
      if (var1 >= this.last && (var1 != this.last || !this.fromEntity)) {
         this.append(
            var1, new FlightTrack.Sample(var3.pos(), var3.velocity(), var3.yaw(), var3.pitch(), var3.roll(), var3.phase(), var3.phaseAge(), var3.aim(), true)
         );
         this.fromEntity = false;
         this.slack = var3.period() + 2;
         this.drilling = var3.drilling();
         if (Float.isFinite(var3.ground())) {
            this.launchGround = var3.ground();
         }
      }
   }

   public double launchGround() {
      return this.launchGround;
   }

   private void append(long var1, FlightTrack.Sample var3) {
      if (var1 >= this.last) {
         if (var1 > this.last) {
            this.previous = this.last;
         }

         long var4 = this.previous;
         if (var4 >= 0L && var1 - var4 > 8L) {
            this.first = var1;
         } else if (var4 >= 0L && var1 - var4 > 1L) {
            int var6 = (int)(var4 % 1264L);
            Vec3 var7 = new Vec3(this.xs[var6], this.ys[var6], this.zs[var6]);
            Vec3 var8 = new Vec3(this.vxs[var6], this.vys[var6], this.vzs[var6]);
            float var9 = this.yaws[var6];
            float var10 = this.pitches[var6];
            float var11 = this.rolls[var6];

            for (long var12 = var4 + 1L; var12 < var1; var12++) {
               double var14 = (double)(var12 - var4) / (var1 - var4);
               float var16 = (float)var14;
               this.put(
                  var12,
                  new FlightTrack.Sample(
                     var7.lerp(var3.pos, var14),
                     var8.lerp(var3.vel, var14),
                     Mth.rotLerp(var16, var9, var3.yaw),
                     Mth.lerp(var16, var10, var3.pitch),
                     Mth.rotLerp(var16, var11, var3.roll),
                     var3.phase,
                     var3.phaseAge - (int)(var1 - var12),
                     var3.aim,
                     var3.server
                  )
               );
            }
         }

         this.put(var1, var3);
      }
   }

   private void put(long var1, FlightTrack.Sample var3) {
      if (this.first < 0L) {
         this.first = var1;
      }

      long var4 = var1 > this.last ? this.last : this.previous;
      if (var4 >= 0L && var4 >= this.first && var1 > var4) {
         int var6 = (int)(var4 % 1264L);
         this.maxSpeed = Math.max(
            this.maxSpeed,
            Math.sqrt(sq(var3.pos.x - this.xs[var6]) + sq(var3.pos.y - this.ys[var6]) + sq(var3.pos.z - this.zs[var6])) / (var1 - var4)
         );
      }

      this.maxSpeed = Math.max(this.maxSpeed, var3.vel.length());
      this.last = var1;
      int var7 = (int)(var1 % 1264L);
      this.xs[var7] = var3.pos.x;
      this.ys[var7] = var3.pos.y;
      this.zs[var7] = var3.pos.z;
      this.vxs[var7] = var3.vel.x;
      this.vys[var7] = var3.vel.y;
      this.vzs[var7] = var3.vel.z;
      this.axs[var7] = var3.aim.x;
      this.ays[var7] = var3.aim.y;
      this.azs[var7] = var3.aim.z;
      this.yaws[var7] = var3.yaw;
      this.pitches[var7] = var3.pitch;
      this.rolls[var7] = var3.roll;
      this.phases[var7] = var3.phase;
      this.phaseAges[var7] = Math.max(0, var3.phaseAge);
      this.servers[var7] = var3.server;
   }

   public boolean covers(double var1) {
      return var1 <= (this.isDead() ? Math.min(this.death, this.last + 8L) : this.last + this.slack);
   }

   public void impact(long var1) {
      this.confirmedEnd = true;
      if (this.last >= 0L && !this.isDead()) {
         this.death = Math.max(this.last, var1);
      }
   }

   public boolean fromServer() {
      return !this.fromEntity;
   }

   public boolean drilling() {
      return this.drilling;
   }

   public void die(long var1) {
      if (this.death == Long.MAX_VALUE) {
         this.death = Math.max(this.last, Math.min(var1, this.last + 1L));
      }
   }

   public boolean confirmedEnd() {
      return this.confirmedEnd;
   }

   public boolean isDead() {
      return this.death != Long.MAX_VALUE;
   }

   public long deathTick() {
      return this.death;
   }

   public long lastTick() {
      return this.last;
   }

   @Override
   public double maxSpeed() {
      return this.maxSpeed;
   }

   private static double sq(double var0) {
      return var0 * var0;
   }

   @Override
   public double start() {
      return Math.max(this.first, this.last - 1264L + 1L);
   }

   @Override
   public void at(double var1, double[] var3) {
      if (this.last >= 0L && var1 > this.last) {
         this.ahead(var1 - this.last, var3);
      } else {
         double var4 = Math.max(this.start(), var1);
         long var6 = (long)Math.floor(var4);
         long var8 = Math.min(this.last, var6 + 1L);
         double var10 = var4 - var6;
         int var12 = (int)(var6 % 1264L);
         int var13 = (int)(var8 % 1264L);
         var3[0] = this.xs[var12] + (this.xs[var13] - this.xs[var12]) * var10;
         var3[1] = this.ys[var12] + (this.ys[var13] - this.ys[var12]) * var10;
         var3[2] = this.zs[var12] + (this.zs[var13] - this.zs[var12]) * var10;
      }
   }

   public boolean predict(double var1, double[] var3) {
      if (this.last >= 0L && this.covers(var1)) {
         this.at(var1, var3);
         return true;
      } else {
         return false;
      }
   }

   private void ahead(double var1, double[] var3) {
      int var4 = (int)(this.last % 1264L);
      double var5 = this.vxs[var4];
      double var7 = this.vys[var4];
      double var9 = this.vzs[var4];
      double var11 = Math.min(var1, 8.0);
      double var13 = var5 * var5 + var7 * var7 + var9 * var9;
      if (var13 > 1.0E-9) {
         double var15 = ((this.axs[var4] - this.xs[var4]) * var5 + (this.ays[var4] - this.ys[var4]) * var7 + (this.azs[var4] - this.zs[var4]) * var9) / var13;
         if (var15 >= 0.0) {
            var11 = Math.min(var11, var15);
         }
      }

      var3[0] = this.xs[var4] + var5 * var11;
      var3[1] = this.ys[var4] + var7 * var11;
      var3[2] = this.zs[var4] + var9 * var11;
   }

   public boolean fromServer(long var1) {
      return var1 >= this.start() && var1 <= this.last && this.servers[(int)(var1 % 1264L)];
   }

   public Vec3 velocity(double var1) {
      double var3 = Math.max(this.start(), Math.min((double)this.last, var1));
      long var5 = (long)Math.floor(var3);
      long var7 = Math.min(this.last, var5 + 1L);
      double var9 = var3 - var5;
      int var11 = (int)(var5 % 1264L);
      int var12 = (int)(var7 % 1264L);
      return new Vec3(
         this.vxs[var11] + (this.vxs[var12] - this.vxs[var11]) * var9,
         this.vys[var11] + (this.vys[var12] - this.vys[var11]) * var9,
         this.vzs[var11] + (this.vzs[var12] - this.vzs[var11]) * var9
      );
   }

   public int phase(double var1) {
      long var3 = (long)Math.max(this.start(), Math.min((double)this.last, Math.floor(var1)));
      return this.phases[(int)(var3 % 1264L)];
   }

   public Vec3 aim(double var1) {
      int var3 = (int)((long)Math.max(this.start(), Math.min((double)this.last, Math.floor(var1))) % 1264L);
      return new Vec3(this.axs[var3], this.ays[var3], this.azs[var3]);
   }

   public void aim(double var1, double[] var3) {
      int var4 = (int)((long)Math.max(this.start(), Math.min((double)this.last, Math.floor(var1))) % 1264L);
      var3[0] = this.axs[var4];
      var3[1] = this.ays[var4];
      var3[2] = this.azs[var4];
   }

   public void angles(double var1, float[] var3) {
      double var4 = Math.max(this.start(), Math.min((double)this.last, var1));
      long var6 = (long)Math.floor(var4);
      long var8 = Math.min(this.last, var6 + 1L);
      float var10 = (float)(var4 - var6);
      int var11 = (int)(var6 % 1264L);
      int var12 = (int)(var8 % 1264L);
      var3[0] = Mth.rotLerp(var10, this.yaws[var11], this.yaws[var12]);
      var3[1] = Mth.lerp(var10, this.pitches[var11], this.pitches[var12]);
      var3[2] = Mth.rotLerp(var10, this.rolls[var11], this.rolls[var12]);
   }

   public double age(double var1) {
      return Math.max(0.0, var1 - this.first);
   }

   public double phaseAge(double var1) {
      double var3 = Math.max(this.start(), Math.min((double)this.last, var1));
      long var5 = (long)Math.floor(var3);
      return this.phaseAges[(int)(var5 % 1264L)] + (var3 - var5);
   }

   public void offset(double var1, ClientWeaponSpec.At var3, double[] var4) {
      int var5 = (int)((long)Math.max(this.start(), Math.min((double)this.last, Math.floor(var1))) % 1264L);
      float var6 = this.yaws[var5];
      float var7 = this.pitches[var5];
      double var8 = Mth.cos((var6 + 90.0F) * (float) (Math.PI / 180.0));
      double var10 = Mth.sin((var6 + 90.0F) * (float) (Math.PI / 180.0));
      double var12 = Mth.cos(-var7 * (float) (Math.PI / 180.0));
      double var14 = Mth.sin(-var7 * (float) (Math.PI / 180.0));
      double var16 = Mth.cos((-var7 + 90.0F) * (float) (Math.PI / 180.0));
      double var18 = Mth.sin((-var7 + 90.0F) * (float) (Math.PI / 180.0));
      double var20 = var8 * var12;
      double var22 = var10 * var12;
      double var24 = var8 * var16;
      double var26 = var10 * var16;
      double var28 = var22 * var18 - var14 * var26;
      double var30 = var20 * var26 - var22 * var24;
      double var32 = var14 * var24 - var20 * var18;
      var4[0] += var20 * var3.z() + var24 * var3.y() + var28 * var3.x();
      var4[1] += var14 * var3.z() + var18 * var3.y() + var30 * var3.x();
      var4[2] += var22 * var3.z() + var26 * var3.y() + var32 * var3.x();
   }

   public Vec3 forward(double var1) {
      long var3 = (long)Math.max(this.start(), Math.min((double)this.last, Math.floor(var1)));
      int var5 = (int)(var3 % 1264L);
      return Vec3.directionFromRotation(this.pitches[var5], this.yaws[var5]);
   }

   private record Sample(Vec3 pos, Vec3 vel, float yaw, float pitch, float roll, int phase, int phaseAge, Vec3 aim, boolean server) {
   }
}
