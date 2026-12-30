package com.flpv.inbound.client.render;

import com.flpv.inbound.entity.FlightPhase;
import com.flpv.inbound.entity.StrikeProjectile;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

public final class ProjectilePose {
   public double x;
   public double y;
   public double z;
   public float yaw;
   public float pitch;
   public float roll;
   public FlightPhase phase = FlightPhase.READY;
   public float phaseAge;
   public float age;
   public double aimX;
   public double aimY;
   public double aimZ;
   public boolean coarse;

   public ProjectilePose set(StrikeProjectile var1, float var2) {
      Vec3 var3 = var1.getPosition(var2);
      this.x = var3.x;
      this.y = var3.y;
      this.z = var3.z;
      this.yaw = Mth.rotLerp(var2, var1.yRotO, var1.getYRot());
      this.pitch = Mth.lerp(var2, var1.xRotO, var1.getXRot());
      this.roll = var1.roll();
      this.phase = var1.flightPhase();
      this.phaseAge = var1.phaseAge() + var2;
      this.age = var1.age() + var2;
      Vec3 var4 = var1.aimPoint();
      this.aimX = var4.x;
      this.aimY = var4.y;
      this.aimZ = var4.z;
      this.coarse = false;
      return this;
   }

   public ProjectilePose copy(ProjectilePose var1) {
      this.x = var1.x;
      this.y = var1.y;
      this.z = var1.z;
      this.yaw = var1.yaw;
      this.pitch = var1.pitch;
      this.roll = var1.roll;
      this.phase = var1.phase;
      this.phaseAge = var1.phaseAge;
      this.age = var1.age;
      this.aimX = var1.aimX;
      this.aimY = var1.aimY;
      this.aimZ = var1.aimZ;
      this.coarse = var1.coarse;
      return this;
   }

   public Quaternionf rotation(Quaternionf var1) {
      return var1.rotationYXZ(-this.yaw * (float) (Math.PI / 180.0), this.pitch * (float) (Math.PI / 180.0), this.roll * (float) (Math.PI / 180.0));
   }
}
