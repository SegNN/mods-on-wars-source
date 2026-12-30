package com.flpv.inbound.compat.sable;

import com.flpv.inbound.compat.sable.math.BoundingBox3d;
import java.util.List;
import net.minecraft.core.Position;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class SableCompanion {
   public static final SableCompanion INSTANCE = new SableCompanion();

   public SubLevelAccess getContaining(Level var1, Position var2) {
      return null;
   }

   public SubLevelAccess getContaining(Level var1, ChunkPos var2) {
      return null;
   }

   public Vec3 projectOutOfSubLevel(Level var1, Position var2) {
      return new Vec3(var2.x(), var2.y(), var2.z());
   }

   public Iterable<SubLevelAccess> getAllIntersecting(Level var1, BoundingBox3d var2) {
      return List.of();
   }

   public boolean isInPlotGrid(Level var1, ChunkPos var2) {
      return false;
   }
}
