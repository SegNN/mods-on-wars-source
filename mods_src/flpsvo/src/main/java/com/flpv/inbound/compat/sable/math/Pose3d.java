package com.flpv.inbound.compat.sable.math;

import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;

public class Pose3d {
   public Vec3 transformPositionInverse(Vec3 var1) {
      return var1;
   }

   public Vec3 transformPosition(Vec3 var1) {
      return var1;
   }

   public Vector3d scale() {
      return new Vector3d(1.0, 1.0, 1.0);
   }
}
