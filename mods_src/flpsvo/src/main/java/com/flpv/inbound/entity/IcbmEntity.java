package com.flpv.inbound.entity;

import com.flpv.inbound.guidance.FlightController;
import com.flpv.inbound.strike.WeaponSpec;
import com.flpv.inbound.strike.WeaponType;
import com.flpv.inbound.target.Target;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class IcbmEntity extends StrikeProjectile {
   private static final WeaponSpec.Airframe AIR = WeaponSpec.NUKE.airframe();
   private static final WeaponSpec.Ascent ASCENT = WeaponSpec.NUKE.ascent();
   private static final Vec3 UP = new Vec3(0.0, 1.0, 0.0);
   private static final EntityDataAccessor<Boolean> CONVENTIONAL = SynchedEntityData.defineId(IcbmEntity.class, EntityDataSerializers.BOOLEAN);

   public IcbmEntity(EntityType<? extends IcbmEntity> var1, Level var2) {
      super(var1, var2);
   }

   @Override
   public WeaponType weapon() {
      return WeaponType.NUKE;
   }

   @Override
   public boolean fliesVirtually() {
      return false;
   }

   @Override
   public boolean acceptsRetarget() {
      return false;
   }

   @Override
   public boolean isNuclear() {
      return !(Boolean)this.entityData.get(CONVENTIONAL);
   }

   @Override
   public void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(CONVENTIONAL, false);
   }

   public void conventional(boolean var1) {
      this.entityData.set(CONVENTIONAL, var1);
   }

   @Override
   public void readAdditionalSaveData(CompoundTag var1) {
      super.readAdditionalSaveData(var1);
      this.conventional(var1.getBoolean("conventional_icbm"));
   }

   @Override
   public void addAdditionalSaveData(CompoundTag var1) {
      super.addAdditionalSaveData(var1);
      var1.putBoolean("conventional_icbm", !this.isNuclear());
   }

   public void prepare(Vec3 var1, Vec3 var2, @Nullable UUID var3) {
      super.launch(var1.add(0.0, 9.0, 0.0), new Target.Point(var2), var2, var3);
      float[] var4 = FlightController.anglesTo(var1, var2);
      this.flight.set(var4[0], -89.0F);
      this.setYRot(var4[0]);
      this.setXRot(-89.0F);
      this.speed = 0.0;
      this.setPhase(FlightPhase.IGNITION);
   }

   @Override
   public void serverTick(ServerLevel var1) {
      this.speed = Math.min(AIR.cruiseSpeed(), ASCENT.step(this.speed, this.age));
      if (this.age >= 40) {
         this.setPhase(FlightPhase.BOOST);
      }

      if (this.age > ASCENT.pitchOverTick()) {
         this.flight.holdPitch(-ASCENT.climbPitch(), 0.02, 0.6, 0.05);
      }

      Vec3 var2 = this.age > ASCENT.pitchOverTick() ? this.flight.forward() : UP;
      Vec3 var3 = this.position().add(var2.scale(this.speed));
      if (var3.y > var1.getMaxBuildHeight() + ASCENT.ceiling() || this.exhausted()) {
         this.discard();
      } else if (!this.leavesTickingChunks(var1, var3)) {
         this.moveAlong(var1, var3, Vec3.directionFromRotation(0.0F, this.flight.yaw()));
      }
   }

   @Override
   public void impact(ServerLevel var1, Vec3 var2, @Nullable Entity var3) {
      this.discard();
   }
}
