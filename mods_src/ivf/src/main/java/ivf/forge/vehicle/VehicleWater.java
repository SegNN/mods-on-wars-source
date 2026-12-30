package ivf.forge.vehicle;

import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.material.FluidState;

public final class VehicleWater {
   private static final int SCAN = 6;

   private VehicleWater() {
   }

   public static VehicleWater.Wade sample(Level level, BodyState root, Vec3[] hubs, double wheelRadius, double[] depths) {
      if (hubs.length == 0) {
         return VehicleWater.Wade.DRY;
      } else {
         double low = Double.POSITIVE_INFINITY;
         double high = Double.NEGATIVE_INFINITY;

         for (Vec3 hub : hubs) {
            low = Math.min(low, hub.z());
            high = Math.max(high, hub.z());
         }

         double middle = (low + high) / 2.0;
         double front = 0.0;
         double rear = 0.0;
         double max = 0.0;

         for (int i = 0; i < hubs.length; i++) {
            Vec3 world = root.worldPoint(hubs[i]);
            double depth = depth(level, world.x(), world.y() - wheelRadius, world.z());
            if (depths != null) {
               depths[i] = depth;
            }

            if (hubs[i].z() >= middle) {
               front = Math.max(front, depth);
            } else {
               rear = Math.max(rear, depth);
            }

            max = Math.max(max, depth);
         }

         return max > 0.0 ? new VehicleWater.Wade(front, rear, max) : VehicleWater.Wade.DRY;
      }
   }

   public static double depth(Level level, double x, double bottom, double z) {
      int bx = Mth.floor(x);
      int bz = Mth.floor(z);
      int by = Mth.floor(bottom + 0.05);
      LevelChunk chunk = level.getChunkSource().getChunkNow(bx >> 4, bz >> 4);
      if (chunk == null) {
         return 0.0;
      } else {
         FluidState fluid = chunk.getFluidState(bx, by, bz);
         if (!fluid.is(FluidTags.WATER)) {
            return 0.0;
         } else {
            int top = by;

            for (int i = 0; i < 6; i++) {
               FluidState above = chunk.getFluidState(bx, top + 1, bz);
               if (!above.is(FluidTags.WATER)) {
                  break;
               }

               top++;
               fluid = above;
            }

            double surface = top + fluid.getOwnHeight();
            return Math.max(0.0, surface - bottom);
         }
      }
   }

   public record Wade(double front, double rear, double max) {
      public static final VehicleWater.Wade DRY = new VehicleWater.Wade(0.0, 0.0, 0.0);

      public boolean wet() {
         return this.max > 0.0;
      }
   }
}
