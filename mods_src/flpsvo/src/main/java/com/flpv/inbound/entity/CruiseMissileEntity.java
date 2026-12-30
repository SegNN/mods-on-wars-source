package com.flpv.inbound.entity;

import com.flpv.inbound.guidance.MissileAutopilot;
import com.flpv.inbound.nuclear.NuclearStrikes;
import com.flpv.inbound.nuclear.NuclearWarhead;
import com.flpv.inbound.strike.WeaponSpec;
import com.flpv.inbound.strike.WeaponType;
import com.flpv.inbound.target.Target;
import com.flpv.inbound.util.Terrain;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class CruiseMissileEntity extends StrikeProjectile {
   private static final WeaponSpec.Airframe AIR = WeaponSpec.MISSILE.airframe();
   private static final double LEGACY_CRUISE_SPEED = 11.5;
   private final MissileAutopilot autopilot = new MissileAutopilot(AIR);

   public CruiseMissileEntity(EntityType<? extends CruiseMissileEntity> var1, Level var2) {
      super(var1, var2);
   }

   @Override
   public WeaponType weapon() {
      return WeaponType.MISSILE;
   }

   @Override
   public void launch(Vec3 var1, Target var2, Vec3 var3, @Nullable UUID var4) {
      double var5 = this.autopilot.airborneAltitude(var3, surfaceY(this.level(), var1.x, var1.z));
      Vec3 var7 = new Vec3(var1.x, var5, var1.z);
      super.launch(var7, var2, var3, var4);
      this.speed = AIR.cruiseSpeed();
      this.altitude.reset(var5);
      this.autopilot.approach(Math.sqrt(var3.subtract(var7).horizontalDistanceSqr()));
      this.setPhase(FlightPhase.CRUISE);
   }

   @Override
   public void onRetarget() {
      this.autopilot.retarget(this.craft, this.tracker.point());
   }

   @Override
   public void onRouteDone(Vec3 var1) {
      this.autopilot.approach(this.bearingTo(var1).horizontal());
   }

   @Override
   public void serverTick(ServerLevel var1) {
      Vec3 var2 = this.updateTarget(var1);
      if (!this.launchTick(var1)) {
         Vec3 var3 = this.navPoint(var2);
         if (this.nuclear != null
            && this.nuclear.airBurst()
            && this.onFinalLeg()
            && this.armed()
            && this.bearingTo(var2).horizontal() <= this.speed * 2.0 + 12.0
            && (!this.isVirtual() || Terrain.ready(var1, BlockPos.containing(var2)))) {
            this.impact(var1, var2, (Entity)null);
         } else {
            this.autopilot.fly(this.craft, var2, var3, this.onFinalLeg(), this.flightClearance);
            this.advance(var1, var2, AIR.reachPad());
         }
      }
   }

   @Override
   public void impact(ServerLevel var1, Vec3 var2, @Nullable Entity var3) {
      if (this.nuclear == null) {
         super.impact(var1, var2, var3);
      } else {
         this.discard();
         NuclearWarhead.detonate(var1, NuclearStrikes.ground(var1, var2), this.nuclear.yieldKt(), this.nuclear.airBurst(), this.ownerId());
      }
   }

   @Override
   public void readAdditionalSaveData(CompoundTag var1) {
      super.readAdditionalSaveData(var1);
      this.autopilot.setPopUp(!var1.contains("pop_up") || var1.getBoolean("pop_up"));
      if (this.savedCruiseSpeed(var1) > AIR.cruiseSpeed()) {
         this.speed = Math.min(this.speed, AIR.cruiseSpeed());
      }
   }

   @Override
   public double savedCruiseSpeed(CompoundTag var1) {
      return var1.contains("cruise_speed") ? var1.getDouble("cruise_speed") : 11.5;
   }

   @Override
   public void addAdditionalSaveData(CompoundTag var1) {
      super.addAdditionalSaveData(var1);
      var1.putBoolean("pop_up", this.autopilot.popUp());
      var1.putDouble("cruise_speed", AIR.cruiseSpeed());
   }
}
