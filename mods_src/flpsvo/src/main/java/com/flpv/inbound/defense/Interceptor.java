package com.flpv.inbound.defense;

import com.flpv.inbound.entity.InterceptorEntity;
import com.flpv.inbound.entity.StrikeProjectile;
import com.flpv.inbound.guidance.Homing;
import com.flpv.inbound.util.Terrain;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import org.jetbrains.annotations.Nullable;

public final class Interceptor {
   private final UUID id = UUID.randomUUID();
   private final InterceptorSpec spec;
   private final UUID target;
   @Nullable
   private final UUID owner;
   private final String launcher;
   private Vec3 pos;
   private Vec3 dir;
   private double speed;
   private int age;
   @Nullable
   private Interceptor.End end;
   @Nullable
   private InterceptorEntity view;

   Interceptor(InterceptorSpec var1, UUID var2, @Nullable UUID var3, String var4, Vec3 var5, Vec3 var6) {
      this.spec = var1;
      this.target = var2;
      this.owner = var3;
      this.launcher = var4;
      this.pos = var5;
      this.dir = var6.normalize();
      this.speed = var1.launchSpeed();
   }

   public UUID id() {
      return this.id;
   }

   public Vec3 position() {
      return this.pos;
   }

   public Vec3 direction() {
      return this.dir;
   }

   public double speed() {
      return this.speed;
   }

   public int age() {
      return this.age;
   }

   public UUID target() {
      return this.target;
   }

   @Nullable
   public UUID owner() {
      return this.owner;
   }

   public boolean done() {
      return this.end != null;
   }

   @Nullable
   public InterceptorEntity view() {
      return this.view;
   }

   void setView(@Nullable InterceptorEntity var1) {
      this.view = var1;
   }

   static Vec3 railDirection(Vec3 var0, Vec3 var1, InterceptorSpec var2) {
      Vec3 var3 = var1.subtract(var0);
      Vec3 var4 = new Vec3(var3.x, 0.0, var3.z);
      var4 = var4.lengthSqr() < 1.0E-6 ? new Vec3(0.0, 0.0, 1.0) : var4.normalize();
      double var5 = Math.toRadians(var2.elevation());
      return var4.scale(Math.cos(var5)).add(0.0, Math.sin(var5), 0.0);
   }

   void tick(ServerLevel var1, DefenseWorld var2) {
      StrikeProjectile var3 = var2.find(var1, this.target);
      if (var3 != null && Radar.airborne(var3) && !var3.isVehicle()) {
         if (this.age >= this.spec.fuelTicks()) {
            var2.burst(var1, this, this.pos, (StrikeProjectile)null, Interceptor.End.FUEL);
         } else {
            Vec3 var4 = var3.position();
            Vec3 var5 = var4.subtract(var3.getDeltaMovement());
            Vec3 var6 = this.steer(var4);
            double var7 = this.fuze(var6, var5, var4, var3.airframe().noseLength());
            Vec3 var9 = obstacle(var1, this.pos, var6);
            if (!(var7 >= 0.0) || var9 != null && !(var7 * this.pos.distanceTo(var6) <= this.pos.distanceTo(var9))) {
               if (var9 != null) {
                  var2.burst(var1, this, var9, (StrikeProjectile)null, Interceptor.End.GROUND);
               } else {
                  this.moveTo(var6);
                  if (this.pos.y > this.spec.ceiling() || this.pos.y < var1.getMinBuildHeight()) {
                     var2.burst(var1, this, this.pos, (StrikeProjectile)null, Interceptor.End.FUEL);
                  }
               }
            } else {
               var2.burst(var1, this, this.pos.lerp(var6, var7), var3, Interceptor.End.KILL);
            }
         }
      } else {
         var2.burst(var1, this, this.pos, (StrikeProjectile)null, Interceptor.End.LOST);
      }
   }

   Vec3 steer(Vec3 var1) {
      this.age++;
      if (this.age > this.spec.railTicks()) {
         Vec3 var2 = var1.subtract(this.pos);
         if (var2.lengthSqr() > 1.0E-6) {
            this.dir = Homing.turn(this.dir, var2.normalize(), this.spec.turnLimit(this.speed));
         }
      }

      this.speed = this.spec.speed(this.speed, this.age, this.dir.y);
      return this.pos.add(this.dir.scale(this.speed));
   }

   double fuze(Vec3 var1, Vec3 var2, Vec3 var3, double var4) {
      if (this.age <= this.spec.railTicks()) {
         return -1.0;
      } else {
         double var6 = Homing.closest(this.pos, var1, var2, var3);
         if (var6 >= 1.0) {
            return -1.0;
         } else {
            return Homing.distanceAt(this.pos, var1, var2, var3, var6) <= this.spec.fuse() + var4 ? var6 : -1.0;
         }
      }
   }

   void moveTo(Vec3 var1) {
      this.pos = var1;
   }

   void finish(Interceptor.End var1) {
      this.end = var1;
   }

   String launcher() {
      return this.launcher;
   }

   @Nullable
   static Vec3 obstacle(ServerLevel var0, Vec3 var1, Vec3 var2) {
      Vec3 var3 = Terrain.readyUntil(var0, var1, var2);
      if (var3.distanceToSqr(var1) > 1.0E-8 && Terrain.ready(var0, BlockPos.containing(var1))) {
         BlockHitResult var4 = var0.clip(new ClipContext(var1, var3, Block.COLLIDER, Fluid.NONE, (Entity)null));
         if (var4.getType() != Type.MISS) {
            return var4.getLocation();
         }
      }

      if (var3.distanceToSqr(var2) > 1.0E-8) {
         Terrain.Surface var5 = Terrain.estimate(var0, Types.MOTION_BLOCKING, Mth.floor(var2.x), Mth.floor(var2.z), Terrain.Allowed.FLIGHT);
         if (var5.source() == Terrain.Source.CHUNK && var2.y < var5.y()) {
            return var2;
         }
      }

      return null;
   }

   public static enum End {
      KILL,
      LOST,
      FUEL,
      GROUND;
   }
}
