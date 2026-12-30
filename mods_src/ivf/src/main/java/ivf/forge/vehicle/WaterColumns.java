package ivf.forge.vehicle;

import it.unimi.dsi.fastutil.longs.Long2DoubleOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2DoubleMap.Entry;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import ivf.forge.TerrainRevision;
import ivf.humvee.WaterField;
import ivf.physics.math.Vec3;
import java.lang.ref.WeakReference;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.material.FluidState;

public final class WaterColumns implements WaterField {
   static final double CURRENT = 1.2;
   static final int REACH = 16;
   private final Level level;
   private final Long2DoubleOpenHashMap surfaces = new Long2DoubleOpenHashMap();
   private final Long2ObjectOpenHashMap<Vec3> flows = new Long2ObjectOpenHashMap();
   private long tick = Long.MIN_VALUE;
   private final Long2ObjectOpenHashMap<WaterColumns.Column> columns = new Long2ObjectOpenHashMap();
   private static final boolean KEEP = !"false".equals(System.getProperty("ivf.waterColumns"));

   public WaterColumns(Level level) {
      this.level = level;
   }

   private void fresh() {
      long now = this.level.getGameTime();
      if (now != this.tick) {
         this.tick = now;
         this.surfaces.clear();
         this.flows.clear();
      }
   }

   @Override
   public double surface(double x, double z, double bottom) {
      if (Double.isFinite(x) && Double.isFinite(z) && Double.isFinite(bottom)) {
         this.fresh();
         int bx = (int)Math.floor(x);
         int bz = (int)Math.floor(z);
         int by = (int)Math.floor(bottom) - 1;
         long key = BlockPos.asLong(bx, by, bz);
         if (this.surfaces.containsKey(key)) {
            return this.surfaces.get(key);
         } else {
            double surface = this.column(bx, by, bz, key);
            this.surfaces.put(key, surface);
            return surface;
         }
      } else {
         return Double.NaN;
      }
   }

   private double column(int bx, int by, int bz, long key) {
      LevelChunk chunk = this.level.getChunkSource().getChunkNow(bx >> 4, bz >> 4);
      if (chunk == null || this.level.isOutsideBuildHeight(by)) {
         return Double.NaN;
      } else if (KEEP && chunk instanceof TerrainRevision terrain) {
         long revision = 0L;

         for (int known = by & -16; known <= by + 16 + 1; known += 16) {
            revision += terrain.ivf$sectionRevision(known);
         }

         WaterColumns.Column known = (WaterColumns.Column)this.columns.get(key);
         if (known != null && known.chunk().get() == chunk && known.revision() == revision) {
            return known.surface();
         } else {
            double surface = this.scan(chunk, bx, by, bz);
            if (this.columns.size() >= 4096) {
               this.columns.clear();
            }

            this.columns.put(key, new WaterColumns.Column(new WeakReference<>(chunk), revision, surface));
            return surface;
         }
      } else {
         return this.scan(chunk, bx, by, bz);
      }
   }

   private double scan(LevelChunk chunk, int bx, int by, int bz) {
      MutableBlockPos pos = new MutableBlockPos(bx, by, bz);
      double surface = Double.NaN;
      boolean inWater = false;
      int i = 0;

      while (i <= 16) {
         FluidState fluid = chunk.getFluidState(pos);
         if (fluid.is(FluidTags.WATER)) {
            inWater = true;
            surface = pos.getY() + (i == 16 ? 1.0F : fluid.getHeight(this.level, pos));
         } else {
            if (inWater) {
               break;
            }

            if (i > 2) {
               BlockState state = chunk.getBlockState(pos);
               if (!state.isAir() && !state.getCollisionShape(this.level, pos).isEmpty()) {
                  break;
               }
            }
         }

         i++;
         pos.move(0, 1, 0);
      }

      return surface;
   }

   @Override
   public Vec3 flow(double x, double z) {
      this.fresh();
      int bx = (int)Math.floor(x);
      int bz = (int)Math.floor(z);
      long key = BlockPos.asLong(bx, 0, bz);
      Vec3 cached = (Vec3)this.flows.get(key);
      if (cached != null) {
         return cached;
      } else {
         Vec3 result = Vec3.ZERO;
         ObjectIterator var11 = this.surfaces.long2DoubleEntrySet().iterator();

         while (var11.hasNext()) {
            Entry e = (Entry)var11.next();
            long k = e.getLongKey();
            if (BlockPos.getX(k) == bx && BlockPos.getZ(k) == bz && Double.isFinite(e.getDoubleValue())) {
               BlockPos pos = BlockPos.containing(x, e.getDoubleValue() - 0.5, z);
               FluidState fluid = this.level.getFluidState(pos);
               if (fluid.is(FluidTags.WATER) && !fluid.isSource()) {
                  net.minecraft.world.phys.Vec3 f = fluid.getFlow(this.level, pos);
                  result = new Vec3(f.x * 1.2, 0.0, f.z * 1.2);
               }
               break;
            }
         }

         this.flows.put(key, result);
         return result;
      }
   }

   private record Column(WeakReference<?> chunk, long revision, double surface) {
   }
}
