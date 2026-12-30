package com.flpv.inbound.entity;

import com.flpv.inbound.strike.WeaponType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public interface Launcher {
   float TURN_THRESHOLD = 15.0F;

   WeaponType weapon();

   Vec3 position();

   float yaw();

   LauncherMount mount();

   long deployedAt();

   LaunchQueue queue();

   void turnTo(float var1, long var2);

   default LauncherRack rack() {
      return LauncherRack.of(this.weapon());
   }

   default float elevation() {
      return this.rack().elevation();
   }

   default Vec3 railPoint(int var1) {
      return this.mount().railPoint(this.position(), this.yaw(), this.weapon(), var1);
   }

   default int raisingTicks(long var1) {
      return (int)Math.max(0L, this.deployedAt() + 40L - var1);
   }

   default float deployedElevation(long var1, float var3) {
      float var4 = Mth.clamp(((float)(var1 - this.deployedAt()) + var3) / 40.0F, 0.0F, 1.0F);
      return this.elevation() * var4 * var4 * (3.0F - 2.0F * var4);
   }

   default int[] reserve(long var1, int var3, int var4) {
      return this.queue().reserve(this.rack(), var1, this.deployedAt() + 40L + 5L, var3, var4);
   }

   default float turnedYaw(float var1, long var2) {
      return !(Math.abs(Mth.wrapDegrees(var1 - this.yaw())) <= 15.0F) && this.queue().silent(var2) ? var1 : this.yaw();
   }
}
