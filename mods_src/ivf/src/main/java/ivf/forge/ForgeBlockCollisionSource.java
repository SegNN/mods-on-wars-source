package ivf.forge;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import ivf.physics.bridge.BlockColliderCache;
import ivf.physics.bridge.CollisionBox;
import ivf.physics.bridge.GroupedBlockColliderCache;
import java.lang.ref.WeakReference;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class ForgeBlockCollisionSource implements GroupedBlockColliderCache.VersionedSource {
   private final Level level;
   private final CollisionContext context;
   private final Thread owner = Thread.currentThread();
   private static final String OUTSIDE = "outside build height";
   private final Object[] liveChunks = new Object[4];
   private final long[] liveRevisions = new long[4];
   private final Set<ForgeBlockCollisionSource.Tile> dynamicTiles = new HashSet<>();
   private final Long2ObjectOpenHashMap<Object> chunkCache = new Long2ObjectOpenHashMap();
   private long snapshot;
   private static final Object NO_CHUNK = new Object();
   public static boolean SOFT_SNOW = !Boolean.getBoolean("ivf.snowSolid");

   public ForgeBlockCollisionSource(Level level, CollisionContext context) {
      this.level = Objects.requireNonNull(level);
      this.context = Objects.requireNonNull(context);
   }

   @Override
   public void beginSnapshot() {
      this.requireOwner();
      this.chunkCache.clear();
      this.snapshot++;
   }

   private void requireOwner() {
      if (Thread.currentThread() != this.owner) {
         throw new IllegalStateException("Minecraft collision read on wrong thread");
      }
   }

   private static ForgeBlockCollisionSource.Tile tile(BlockColliderCache.Cell cell) {
      return new ForgeBlockCollisionSource.Tile(Math.floorDiv(cell.x(), 4), cell.y(), Math.floorDiv(cell.z(), 4));
   }

   private Object chunk(int x, int z) {
      long key = ChunkPos.asLong(x, z);
      Object cached = this.chunkCache.get(key);
      if (cached != null) {
         return cached == NO_CHUNK ? null : cached;
      } else {
         LevelChunk chunk = this.level.getChunkSource().getChunkNow(x, z);
         this.chunkCache.put(key, chunk == null ? NO_CHUNK : chunk);
         return chunk;
      }
   }

   private int dependencies(int cellX, int cellY, int cellZ) {
      int x = cellX >> 4;
      int z = cellZ >> 4;
      Object own = this.chunk(x, z);
      if (own == null) {
         return -1;
      } else {
         int lx = Math.floorMod(cellX, 16);
         int lz = Math.floorMod(cellZ, 16);
         int minDx = lx < 4 ? -1 : 0;
         int maxDx = lx >= 12 ? 1 : 0;
         int minDz = lz < 4 ? -1 : 0;
         int maxDz = lz >= 12 ? 1 : 0;
         int count = 0;

         for (int dx = minDx; dx <= maxDx; dx++) {
            for (int dz = minDz; dz <= maxDz; dz++) {
               Object chunk = dx == 0 && dz == 0 ? own : this.chunk(x + dx, z + dz);
               if (chunk == null) {
                  return -1;
               }

               long revision = 0L;
               if (chunk instanceof TerrainRevision source) {
                  int below = Math.max(this.level.getMinBuildHeight(), cellY - 1);
                  int above = Math.min(this.level.getMaxBuildHeight() - 1, cellY + 1);
                  revision = source.ivf$sectionRevision(cellY);
                  if (below >> 4 != cellY >> 4) {
                     revision = revision * 31L + source.ivf$sectionRevision(below);
                  }

                  if (above >> 4 != cellY >> 4) {
                     revision = revision * 31L + source.ivf$sectionRevision(above);
                  }
               }

               this.liveChunks[count] = chunk;
               this.liveRevisions[count] = revision;
               count++;
            }
         }

         return count;
      }
   }

   private boolean outsideBuildHeight(int y) {
      return y < this.level.getMinBuildHeight() || y >= this.level.getMaxBuildHeight();
   }

   @Override
   public Optional<Object> revision(BlockColliderCache.Cell cell) {
      this.requireOwner();
      if (this.outsideBuildHeight(cell.y())) {
         return Optional.of("outside build height");
      } else {
         int count = this.dependencies(cell.x(), cell.y(), cell.z());
         if (count < 0) {
            return Optional.empty();
         } else {
            long volatileStep = this.dynamicTiles.remove(tile(cell)) ? this.snapshot : 0L;
            return Optional.of(new ForgeBlockCollisionSource.Stamp(this.liveChunks, this.liveRevisions, count, volatileStep));
         }
      }
   }

   @Override
   public boolean valid(int x, int y, int z, Object previous) {
      this.requireOwner();
      if (this.outsideBuildHeight(y)) {
         return "outside build height".equals(previous);
      } else if (!(previous instanceof ForgeBlockCollisionSource.Stamp stamp && stamp.volatileStep == 0L)) {
         return false;
      } else if (!this.dynamicTiles.isEmpty() && this.dynamicTiles.contains(new ForgeBlockCollisionSource.Tile(Math.floorDiv(x, 4), y, Math.floorDiv(z, 4)))) {
         return false;
      } else {
         int count = this.dependencies(x, y, z);
         return count >= 0 && stamp.matches(this.liveChunks, this.liveRevisions, count);
      }
   }

   @Override
   public Object regionStamp(int x0, int y0, int z0, int x1, int y1, int z1) {
      this.requireOwner();

      for (ForgeBlockCollisionSource.Tile tile : this.dynamicTiles) {
         if (tile.x() * 4 <= x1 && tile.x() * 4 + 3 >= x0 && tile.y() <= y1 && tile.y() >= y0 && tile.z() * 4 <= z1 && tile.z() * 4 + 3 >= z0) {
            return null;
         }
      }

      int bottom = Math.max(this.level.getMinBuildHeight(), y0 - 1);
      int top = Math.min(this.level.getMaxBuildHeight() - 1, y1 + 1);
      if (top < bottom) {
         return null;
      } else {
         ForgeBlockCollisionSource.RegionStamp stamp = new ForgeBlockCollisionSource.RegionStamp(
            x0 - 1 >> 4, z0 - 1 >> 4, x1 + 1 >> 4, z1 + 1 >> 4, bottom, top
         );
         int n = 0;
         int at = 0;

         for (int x = stamp.chunkX0; x <= stamp.chunkX1; x++) {
            for (int z = stamp.chunkZ0; z <= stamp.chunkZ1; z++) {
               Object chunk = this.chunk(x, z);
               if (chunk == null) {
                  return null;
               }

               stamp.chunks[n++] = new WeakReference<>(chunk);

               for (int section = bottom >> 4; section <= top >> 4; section++) {
                  stamp.revisions[at++] = chunk instanceof TerrainRevision source ? source.ivf$sectionRevision(section << 4) : 0L;
               }
            }
         }

         return stamp;
      }
   }

   @Override
   public boolean regionValid(Object previous) {
      this.requireOwner();
      if (!(previous instanceof ForgeBlockCollisionSource.RegionStamp stamp)) {
         return false;
      } else {
         int n = 0;
         int at = 0;
         int from = stamp.bottom >> 4;
         int to = stamp.top >> 4;

         for (int x = stamp.chunkX0; x <= stamp.chunkX1; x++) {
            for (int z = stamp.chunkZ0; z <= stamp.chunkZ1; z++) {
               Object chunk = this.chunk(x, z);
               if (chunk == null || stamp.chunks[n++].get() != chunk) {
                  return false;
               }

               for (int section = from; section <= to; section++) {
                  if (stamp.revisions[at++] != (chunk instanceof TerrainRevision source ? source.ivf$sectionRevision(section << 4) : 0L)) {
                     return false;
                  }
               }
            }
         }

         return true;
      }
   }

   @Override
   public Optional<List<CollisionBox>> read(BlockColliderCache.Cell cell) {
      this.requireOwner();
      BlockPos pos = new BlockPos(cell.x(), cell.y(), cell.z());
      if (this.level.isOutsideBuildHeight(pos)) {
         return Optional.of(List.of());
      } else if (this.chunk(cell.x() >> 4, cell.z() >> 4) instanceof LevelChunk own) {
         BlockState state = own.getBlockState(pos);
         if (state.getBlock().hasDynamicShape()) {
            this.dynamicTiles.add(tile(cell));
         }

         VoxelShape shape = vehicleShape(state, this.level, pos, this.context);
         return Optional.of(shape.toAabbs().stream().map(ForgeGeometry::physics).toList());
      } else {
         return Optional.empty();
      }
   }

   public static VoxelShape vehicleShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      if (state.is(Blocks.MOSS_CARPET)) {
         return Shapes.empty();
      } else if (state.is(Blocks.SNOW) && SOFT_SNOW) {
         return Shapes.empty();
      } else if (state.is(Blocks.POWDER_SNOW)) {
         return Shapes.block();
      } else {
         return state.is(Blocks.FARMLAND) ? Shapes.block() : state.getCollisionShape(level, pos, context);
      }
   }

   private static final class RegionStamp {
      final int chunkX0;
      final int chunkZ0;
      final int chunkX1;
      final int chunkZ1;
      final int bottom;
      final int top;
      final WeakReference<?>[] chunks;
      final long[] revisions;

      RegionStamp(int chunkX0, int chunkZ0, int chunkX1, int chunkZ1, int bottom, int top) {
         this.chunkX0 = chunkX0;
         this.chunkZ0 = chunkZ0;
         this.chunkX1 = chunkX1;
         this.chunkZ1 = chunkZ1;
         this.bottom = bottom;
         this.top = top;
         int count = (chunkX1 - chunkX0 + 1) * (chunkZ1 - chunkZ0 + 1);
         this.chunks = new WeakReference[count];
         this.revisions = new long[count * ((top >> 4) - (bottom >> 4) + 1)];
      }
   }

   private static final class Stamp {
      final WeakReference<?>[] chunks;
      final long[] revisions;
      final long volatileStep;

      Stamp(Object[] live, long[] revisions, int count, long volatileStep) {
         this.chunks = new WeakReference[count];
         this.revisions = Arrays.copyOf(revisions, count);
         this.volatileStep = volatileStep;

         for (int i = 0; i < count; i++) {
            this.chunks[i] = new WeakReference<>(live[i]);
         }
      }

      boolean matches(Object[] live, long[] current, int count) {
         if (this.chunks.length != count) {
            return false;
         } else {
            for (int i = 0; i < count; i++) {
               if (this.chunks[i].get() != live[i] || this.revisions[i] != current[i]) {
                  return false;
               }
            }

            return true;
         }
      }

      @Override
      public boolean equals(Object other) {
         if (other instanceof ForgeBlockCollisionSource.Stamp s && this.volatileStep == s.volatileStep && this.chunks.length == s.chunks.length) {
            for (int i = 0; i < this.chunks.length; i++) {
               Object a = this.chunks[i].get();
               if (a == null || a != s.chunks[i].get() || this.revisions[i] != s.revisions[i]) {
                  return false;
               }
            }

            return true;
         } else {
            return false;
         }
      }

      @Override
      public int hashCode() {
         return Arrays.hashCode(this.revisions) * 31 + Long.hashCode(this.volatileStep);
      }
   }

   private record Tile(int x, int y, int z) {
   }
}
