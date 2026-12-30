package com.flpv.inbound.target;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.util.Nbt;
import java.lang.ref.WeakReference;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class TargetTracker {
   public static final double CHASE_BUDGET = 3000.0;
   private static final double MAX_SPEED = 10.0;
   private static final double MIN_MOVE = 0.01;
   private static final double VELOCITY_SMOOTHING = 0.3;
   private Target target;
   private Vec3 point;
   private Vec3 velocity = Vec3.ZERO;
   private double chased;
   private boolean lost;
   private boolean inSight;
   private boolean outOfReach;
   @Nullable
   private WeakReference<Entity> followed;

   public TargetTracker(Target var1, Vec3 var2) {
      this.target = var1;
      this.point = var2;
   }

   public double tick(ServerLevel var1, Predicate<Vec3> var2) {
      this.inSight = false;
      if (this.lost) {
         return 0.0;
      } else {
         Target var3 = this.target.subject();
         Optional var4;
         if (var3 instanceof Target.OfEntity var5) {
            Entity var6 = var1.getEntity(var5.uuid());
            if (this.followed != null && this.followed.get() != var6) {
               this.loseTarget();
               return 0.0;
            }

            if (this.followed == null && var6 != null) {
               this.followed = new WeakReference<>(var6);
            }

            var4 = var5.resolve(var1, var6);
         } else {
            var4 = var3.resolve(var1);
         }

         if (var4.isEmpty()) {
            this.loseTarget();
            return 0.0;
         } else {
            if (this.target instanceof Target.Sighted) {
               if (!var2.test((Vec3)var4.get())) {
                  this.velocity = this.velocity.scale(0.7);
                  return 0.0;
               }

               this.inSight = true;
            }

            Vec3 var8 = ((Vec3)var4.get()).subtract(this.point);
            double var9 = var8.length();
            if (var9 < 0.01) {
               this.velocity = this.velocity.scale(0.7);
               return 0.0;
            } else if (this.chased + var9 > 3000.0) {
               this.loseTarget();
               this.outOfReach = true;
               return 0.0;
            } else {
               this.chased += var9;
               this.point = (Vec3)var4.get();
               this.velocity = var9 > 10.0 ? Vec3.ZERO : this.velocity.lerp(var8, 0.3);
               return var9;
            }
         }
      }
   }

   public double retarget(Target var1, Vec3 var2) {
      double var3 = Math.min(this.point.distanceTo(var2), 3000.0 - this.chased);
      this.chased += var3;
      this.target = var1;
      this.point = var2;
      this.velocity = Vec3.ZERO;
      this.lost = false;
      this.outOfReach = false;
      this.followed = null;
      return var3;
   }

   public void settle(Vec3 var1) {
      this.target = new Target.Point(var1);
      this.point = var1;
      this.velocity = Vec3.ZERO;
   }

   private void loseTarget() {
      this.lost = true;
      this.velocity = Vec3.ZERO;
   }

   public Vec3 point() {
      return this.point;
   }

   public Vec3 velocity() {
      return this.velocity;
   }

   public Target target() {
      return this.target;
   }

   public boolean isLost() {
      return this.lost;
   }

   public boolean inSight() {
      return this.inSight;
   }

   public boolean outOfReach() {
      return this.outOfReach;
   }

   public CompoundTag save() {
      CompoundTag var1 = new CompoundTag();
      Target.CODEC.encodeStart(NbtOps.INSTANCE, this.target).resultOrPartial(Inbound.LOG::error).ifPresent(var1x -> var1.put("target", var1x));
      Nbt.putVec(var1, "", this.point);
      var1.putDouble("chased", this.chased);
      var1.putBoolean("lost", this.lost);
      return var1;
   }

   public static TargetTracker load(CompoundTag var0) {
      Vec3 var1 = Nbt.getVec(var0, "");
      if (var1 == null) {
         var1 = Vec3.ZERO;
      }

      Object var2 = var0.contains("target")
         ? Target.CODEC.parse(NbtOps.INSTANCE, var0.get("target")).resultOrPartial(Inbound.LOG::error).orElse(new Target.Point(var1))
         : new Target.Point(var1);
      TargetTracker var3 = new TargetTracker((Target)var2, var1);
      var3.chased = var0.getDouble("chased");
      var3.lost = var0.getBoolean("lost") && !(var2 instanceof Target.Point);
      return var3;
   }
}
