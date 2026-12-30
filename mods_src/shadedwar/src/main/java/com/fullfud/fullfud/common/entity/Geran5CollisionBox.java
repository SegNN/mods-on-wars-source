package com.fullfud.fullfud.common.entity;

import java.util.Optional;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class Geran5CollisionBox extends AABB {
   private final Geran5Entity entity;

   public Geran5CollisionBox(Geran5Entity entity) {
      super(
         entity.getBoundingBox().minX,
         entity.getBoundingBox().minY,
         entity.getBoundingBox().minZ,
         entity.getBoundingBox().maxX,
         entity.getBoundingBox().maxY,
         entity.getBoundingBox().maxZ
      );
      this.entity = entity;
   }

   public AABB inflate(double amount) {
      return this;
   }

   public AABB inflate(double x, double y, double z) {
      return this;
   }

   public boolean contains(Vec3 point) {
      return false;
   }

   public boolean contains(double x, double y, double z) {
      return false;
   }

   public Optional<Vec3> clip(Vec3 start, Vec3 end) {
      return Optional.ofNullable(Geran5HitGeometry.clip(this.entity, start, end)).map(Geran5HitGeometry.Hit::position);
   }
}
