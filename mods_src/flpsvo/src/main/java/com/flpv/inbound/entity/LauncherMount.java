package com.flpv.inbound.entity;

import com.flpv.inbound.strike.WeaponType;
import com.flpv.inbound.util.Local;
import net.minecraft.world.phys.Vec3;

public enum LauncherMount {
   TRAILER(1.6, 2.2),
   PAD(1.25, 0.0);

   public final double up;
   public final double back;

   private LauncherMount(double var3, double var5) {
      this.up = var3;
      this.back = var5;
   }

   public Vec3 pivot(Vec3 var1, float var2) {
      return Local.at(var1, var2, 0.0F, 0.0, this.up, -this.back);
   }

   public Vec3 railPoint(Vec3 var1, float var2, WeaponType var3, int var4) {
      LauncherRack var5 = LauncherRack.of(var3);
      double[] var6 = var5.slotOffset(var4);
      return Local.at(this.pivot(var1, var2), var2, -var5.elevation(), var6[0], var6[1], var6[2]);
   }
}
