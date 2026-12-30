package ivf.forge.launcher;

import ivf.forge.aircraft.frame.Surface;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;

final class BlockGround implements GunBody.Ground {
   private static final double STEP = 0.4;
   private static final double FAR = 2.5;
   private final MutableBlockPos at = new MutableBlockPos();
   private Level level;

   BlockGround at(Level level) {
      this.level = level;
      return this;
   }

   boolean ready(Level level, double x, double z) {
      for (int i = 0; i < 4; i++) {
         if (Surface.chunk(level, Mth.floor(x + ((i & 1) == 0 ? -4 : 4)), Mth.floor(z + ((i & 2) == 0 ? -4 : 4))) == null) {
            return false;
         }
      }

      return true;
   }

   private AABB box(double x, double y, double z) {
      int bx = Mth.floor(x);
      int by = Mth.floor(y);
      int bz = Mth.floor(z);
      LevelChunk chunk = Surface.chunk(this.level, bx, bz);
      if (chunk == null) {
         return null;
      } else {
         this.at.set(bx, by, bz);
         BlockState state = chunk.getBlockState(this.at);
         if (state.isAir()) {
            return null;
         } else {
            VoxelShape shape = state.getCollisionShape(this.level, this.at);
            if (shape.isEmpty()) {
               return null;
            } else {
               double px = x - bx;
               double py = y - by;
               double pz = z - bz;

               for (AABB b : shape.toAabbs()) {
                  if (px >= b.minX && px <= b.maxX && py >= b.minY && py < b.maxY && pz >= b.minZ && pz <= b.maxZ) {
                     return b;
                  }
               }

               return null;
            }
         }
      }
   }

   @Override
   public double[] out(double x, double y, double z) {
      AABB in = this.box(x, y, z);
      if (in == null) {
         return null;
      } else {
         double up = this.way(x, y, z, 1, 1, in);
         if (up <= 0.4) {
            return new double[]{0.0, 1.0, 0.0, up};
         } else {
            double best = up * 0.8;
            double[] out = new double[]{0.0, 1.0, 0.0, up};

            for (int i = 0; i < 4; i++) {
               int axis = (i & 1) * 2;
               int sign = i < 2 ? 1 : -1;
               double d = this.way(x, y, z, axis, sign, in);
               if (d < best) {
                  best = d;
                  out = axis == 0 ? new double[]{sign, 0.0, 0.0, d} : new double[]{0.0, 0.0, sign, d};
               }
            }

            return out;
         }
      }
   }

   private double way(double x, double y, double z, int axis, int sign, AABB in) {
      double gone = 0.0;
      AABB b = in;

      while (b != null && gone < 2.5) {
         double p = (axis == 0 ? x : (axis == 1 ? y : z)) + sign * gone;
         double local = p - Math.floor(p);
         double edge = axis == 0
            ? (sign > 0 ? b.maxX : b.minX)
            : (axis == 1 ? (sign > 0 ? b.maxY : b.minY) : (sign > 0 ? b.maxZ : b.minZ));
         gone += Math.max(0.0, (edge - local) * sign) + 1.0E-5;
         b = axis == 0 ? this.box(x + sign * gone, y, z) : (axis == 1 ? this.box(x, y + sign * gone, z) : this.box(x, y, z + sign * gone));
      }

      return gone >= 2.5 ? 2.5 : gone;
   }

   double top(double x, double z, double y) {
      int bx = Mth.floor(x);
      int bz = Mth.floor(z);
      LevelChunk chunk = Surface.chunk(this.level, bx, bz);
      if (chunk == null) {
         return y;
      } else {
         double px = x - bx;
         double pz = z - bz;

         for (int by = Mth.floor(y + 1.05); by >= Mth.floor(y - 1.5); by--) {
            this.at.set(bx, by, bz);
            BlockState state = chunk.getBlockState(this.at);
            if (!state.isAir()) {
               double top = -1.0;

               for (AABB b : state.getCollisionShape(this.level, this.at).toAabbs()) {
                  if (px >= b.minX && px <= b.maxX && pz >= b.minZ && pz <= b.maxZ) {
                     top = Math.max(top, b.maxY);
                  }
               }

               if (top >= 0.0 && by + top <= y + 1.05) {
                  return by + top;
               }
            }
         }

         return y;
      }
   }
}
