package com.flpv.inbound.compat.sable.math;

import net.minecraft.world.phys.AABB;
import org.joml.Vector3d;

public record BoundingBox3d(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
   public Vector3d center() {
      return new Vector3d((this.minX + this.maxX) * 0.5, (this.minY + this.maxY) * 0.5, (this.minZ + this.maxZ) * 0.5);
   }

   public AABB toMojang() {
      return new AABB(this.minX, this.minY, this.minZ, this.maxX, this.maxY, this.maxZ);
   }
}
