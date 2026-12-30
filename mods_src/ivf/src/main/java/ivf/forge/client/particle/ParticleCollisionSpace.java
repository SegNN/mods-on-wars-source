package ivf.forge.client.particle;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import ivf.forge.TerrainRevision;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

final class ParticleCollisionSpace {
   private static final LinkedHashMap<ParticleCollisionSpace.Key, ParticleCollisionSpace.Region> REGIONS = new LinkedHashMap<>(4096, 0.75F, true);
   private static int cachedShapes;
   private static final Long2ObjectOpenHashMap<ParticleCollisionSpace.Top> TOPS = new Long2ObjectOpenHashMap();
   private static ClientLevel current;

   private ParticleCollisionSpace() {
   }

   static void clear() {
      REGIONS.clear();
      TOPS.clear();
      cachedShapes = 0;
      current = null;
   }

   static Vec3 collide(ClientLevel level, Vec3 motion, AABB box) {
      if (current != level) {
         clear();
         current = level;
      }

      if (empty(level, box, motion)) {
         return motion;
      } else {
         AABB swept = box.expandTowards(motion);
         int x = Mth.floor(swept.minX) & -4;
         int y = Mth.floor(swept.minY) & -4;
         int z = Mth.floor(swept.minZ) & -4;
         int sx = (Mth.floor(swept.maxX) + 4 & -4) - x;
         int sy = (Mth.floor(swept.maxY) + 4 & -4) - y;
         int sz = (Mth.floor(swept.maxZ) + 4 & -4) - z;
         if (sx <= 8 && sy <= 8 && sz <= 8) {
            ParticleCollisionSpace.Key key = new ParticleCollisionSpace.Key(x, y, z, sx, sy, sz);
            ParticleCollisionSpace.Region region = REGIONS.get(key);
            if (region == null || !region.valid(level)) {
               if (region != null) {
                  remove(key);
               }

               region = region(level, x, y, z, sx, sy, sz);
               if (region == null) {
                  return vanilla(level, motion, box);
               }

               int shapes = region.shapes == null ? 0 : region.shapes.size();

               while (REGIONS.size() >= 4096 || cachedShapes + shapes > 65536) {
                  remove(REGIONS.keySet().iterator().next());
               }

               REGIONS.put(key, region);
               cachedShapes += shapes;
            }

            return region.shapes == null ? vanilla(level, motion, box) : clip(motion, box, region.shapes);
         } else {
            return vanilla(level, motion, box);
         }
      }
   }

   private static void remove(ParticleCollisionSpace.Key key) {
      ParticleCollisionSpace.Region old = REGIONS.remove(key);
      if (old.shapes != null) {
         cachedShapes = cachedShapes - old.shapes.size();
      }
   }

   private static Vec3 vanilla(ClientLevel level, Vec3 motion, AABB box) {
      return Entity.collideBoundingBox(null, motion, box, level, List.of());
   }

   private static ParticleCollisionSpace.Region region(ClientLevel level, int x, int y, int z, int sx, int sy, int sz) {
      ArrayList<LevelChunk> chunks = new ArrayList<>();

      for (int cx = x - 1 >> 4; cx <= x + sx + 1 >> 4; cx++) {
         for (int cz = z - 1 >> 4; cz <= z + sz + 1 >> 4; cz++) {
            LevelChunk c = level.getChunkSource().getChunk(cx, cz, ChunkStatus.FULL, false);
            if (c == null || !(c instanceof TerrainRevision)) {
               return null;
            }

            chunks.add(c);
         }
      }

      long[] revisions = new long[chunks.size()];

      for (int i = 0; i < revisions.length; i++) {
         revisions[i] = ((TerrainRevision)chunks.get(i)).ivf$terrainRevision();
      }

      for (BlockPos p : BlockPos.betweenClosed(x - 1, y - 1, z - 1, x + sx + 1, y + sy + 1, z + sz + 1)) {
         BlockState state = level.getBlockState(p);
         if (state.getBlock().hasDynamicShape() || state.hasBlockEntity()) {
            return new ParticleCollisionSpace.Region(null, chunks.toArray(LevelChunk[]::new), revisions);
         }
      }

      ArrayList<VoxelShape> shapes = new ArrayList<>();
      level.getBlockCollisions(null, new AABB(x, y, z, x + sx, y + sy, z + sz)).forEach(shapes::add);
      return new ParticleCollisionSpace.Region(List.copyOf(shapes), chunks.toArray(LevelChunk[]::new), revisions);
   }

   private static Vec3 clip(Vec3 motion, AABB box, List<VoxelShape> shapes) {
      if (shapes.isEmpty()) {
         return motion;
      } else {
         double x = motion.x;
         double y = motion.y;
         double z = motion.z;
         if (y != 0.0) {
            y = Shapes.collide(Axis.Y, box, shapes, y);
            if (y != 0.0) {
               box = box.move(0.0, y, 0.0);
            }
         }

         boolean zFirst = Math.abs(x) < Math.abs(z);
         if (zFirst && z != 0.0) {
            z = Shapes.collide(Axis.Z, box, shapes, z);
            if (z != 0.0) {
               box = box.move(0.0, 0.0, z);
            }
         }

         if (x != 0.0) {
            x = Shapes.collide(Axis.X, box, shapes, x);
            if (!zFirst && x != 0.0) {
               box = box.move(x, 0.0, 0.0);
            }
         }

         if (!zFirst && z != 0.0) {
            z = Shapes.collide(Axis.Z, box, shapes, z);
         }

         return new Vec3(x, y, z);
      }
   }

   private static boolean empty(ClientLevel level, AABB box, Vec3 motion) {
      int x0 = Mth.floor(box.minX + Math.min(0.0, motion.x) - 1.0E-7) - 1 >> 4;
      int x1 = Mth.floor(box.maxX + Math.max(0.0, motion.x) + 1.0E-7) + 1 >> 4;
      int z0 = Mth.floor(box.minZ + Math.min(0.0, motion.z) - 1.0E-7) - 1 >> 4;
      int z1 = Mth.floor(box.maxZ + Math.max(0.0, motion.z) + 1.0E-7) + 1 >> 4;
      int y0 = Math.max(level.getMinBuildHeight(), Mth.floor(box.minY + Math.min(0.0, motion.y) - 1.0E-7) - 1);
      int y1 = Math.min(level.getMaxBuildHeight() - 1, Mth.floor(box.maxY + Math.max(0.0, motion.y) + 1.0E-7) + 1);
      if (y1 < y0) {
         return true;
      } else if ((long)(x1 - x0 + 1) * (z1 - z0 + 1) > 16L) {
         return false;
      } else {
         int s0 = level.getSectionIndex(y0);
         int s1 = level.getSectionIndex(y1);

         for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
               LevelChunk chunk = level.getChunkSource().getChunk(x, z, ChunkStatus.FULL, false);
               if (chunk == null) {
                  return false;
               }

               if (chunk instanceof TerrainRevision revision && chunk.hasPrimedHeightmap(Types.WORLD_SURFACE)) {
                  long key = ChunkPos.asLong(x, z);
                  ParticleCollisionSpace.Top top = (ParticleCollisionSpace.Top)TOPS.get(key);
                  long version = revision.ivf$terrainRevision();
                  if (top == null || top.chunk != chunk || top.revision != version) {
                     int highest = level.getMinBuildHeight() - 1;
                     Heightmap heights = chunk.getOrCreateHeightmapUnprimed(Types.WORLD_SURFACE);

                     for (int bx = 0; bx < 16; bx++) {
                        for (int bz = 0; bz < 16; bz++) {
                           highest = Math.max(highest, heights.getHighestTaken(bx, bz));
                        }
                     }

                     top = new ParticleCollisionSpace.Top(chunk, version, highest);
                     if (TOPS.size() >= 1024) {
                        TOPS.clear();
                     }

                     TOPS.put(key, top);
                  }

                  if (y0 > top.y) {
                     continue;
                  }
               }

               LevelChunkSection[] sections = chunk.getSections();

               for (int s = s0; s <= s1; s++) {
                  if (!sections[s].hasOnlyAir()) {
                     return false;
                  }
               }
            }
         }

         return true;
      }
   }

   private record Key(int x, int y, int z, int sx, int sy, int sz) {
   }

   private record Region(List<VoxelShape> shapes, LevelChunk[] chunks, long[] revisions) {
      boolean valid(ClientLevel level) {
         for (int i = 0; i < this.chunks.length; i++) {
            LevelChunk c = this.chunks[i];
            if (level.getChunkSource().getChunk(c.getPos().x, c.getPos().z, ChunkStatus.FULL, false) != c
               || ((TerrainRevision)c).ivf$terrainRevision() != this.revisions[i]) {
               return false;
            }
         }

         return true;
      }
   }

   private record Top(LevelChunk chunk, long revision, int y) {
   }
}
