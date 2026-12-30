package com.flpv.inbound.entity;

import com.flpv.inbound.guidance.DroneAutopilot;
import com.flpv.inbound.strike.WeaponSpec;
import com.flpv.inbound.strike.WeaponType;
import com.flpv.inbound.target.Target;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class DroneEntity extends StrikeProjectile {
   private static final WeaponSpec.Airframe AIR = WeaponSpec.DRONE.airframe();
   private final DroneAutopilot autopilot = new DroneAutopilot(AIR);

   public DroneEntity(EntityType<? extends DroneEntity> var1, Level var2) {
      super(var1, var2);
   }

   @Override
   public WeaponType weapon() {
      return WeaponType.DRONE;
   }

   @Override
   public void launch(Vec3 var1, Target var2, Vec3 var3, @Nullable UUID var4) {
      double var5 = this.autopilot.airborneAltitude(var1, var3, surfaceY(this.level(), var1.x, var1.z));
      Vec3 var7 = new Vec3(var1.x, var5, var1.z);
      super.launch(var7, var2, var3, var4);
      this.speed = AIR.cruiseSpeed();
      this.altitude.reset(var5);
      this.setPhase(FlightPhase.CRUISE);
   }

   @Override
   public void placeOnLauncher(Vec3 var1, float var2, float var3, int var4, int var5, Target var6, Vec3 var7, @Nullable UUID var8) {
      super.placeOnLauncher(var1, var2, var3, var4, var5, var6, var7, var8);
      this.autopilot.fromLauncher(var1, var7);
   }

   @Override
   public void serverTick(ServerLevel var1) {
      Vec3 var2 = this.updateTarget(var1);
      if (!this.launchTick(var1)) {
         Vec3 var3 = this.navPoint(var2);
         this.autopilot.fly(this.craft, var2, var3, this.onFinalLeg(), this.flightClearance);
         this.advance(var1, var2, AIR.reachPad());
      }
   }

   @Override
   public void readAdditionalSaveData(CompoundTag var1) {
      super.readAdditionalSaveData(var1);
      this.autopilot.setCruiseAlt(var1.getDouble("cruise_alt"));
   }

   @Override
   public void addAdditionalSaveData(CompoundTag var1) {
      super.addAdditionalSaveData(var1);
      var1.putDouble("cruise_alt", this.autopilot.cruiseAlt());
   }
}
