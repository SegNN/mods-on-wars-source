package ivf.forge;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import ivf.forge.mixin.EntitySectionsAccess;
import ivf.forge.mixin.ServerEntitiesAccess;
import ivf.physics.body.BodyDefinition;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.bridge.BlockColliderCache;
import ivf.physics.bridge.CollisionBox;
import ivf.physics.bridge.GroupedBlockColliderCache;
import ivf.physics.bridge.TerrainShare;
import ivf.physics.math.Vec3;
import ivf.physics.world.PhysicsWorld;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkSource;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.entity.Visibility;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.shapes.CollisionContext;

public final class ForgeTerrainBridge implements AutoCloseable {
   private static final double SWEEP_SECONDS = 0.05;
   private final PhysicsWorld world;
   private final BlockColliderCache cache;
   private final GroupedBlockColliderCache grouped;
   private final ForgeBlockCollisionSource source;
   private final Level level;
   private final int maximumCells;
   public static final boolean SHARE = !"false".equals(System.getProperty("ivf.terrainShare"));
   private static final int FLEET_CELLS = budget("ivf.terrainCells", 262144, 1048576);
   private static final int FLEET_BODIES = budget("ivf.terrainBodies", 12288, 14336);
   private static final int VEHICLE_CELLS = budget("ivf.terrainVehicleCells", 32768, 1048576);
   private final TerrainShare<Object> share;
   public static final double AIR_LOOKAHEAD_SECONDS = 0.1;
   public static final double AIR_CLEARANCE = 2.5;
   private static final double ENTITY_MARGIN = 1.0;
   private static final TicketType<ChunkPos> FLIGHT_PATH = TicketType.create("ivf_flight_path", Comparator.comparingLong(ChunkPos::toLong), 40);
   public static final double PATH_SECONDS = 2.0;
   public static final int PATH_SPACING = 3;
   public static final int PATH_RADIUS = 4;
   public static final int PATH_TICKETS = 12;

   private static int budget(String name, int normal, int most) {
      return Math.max(1024, Math.min(most, Integer.getInteger(name, normal)));
   }

   public ForgeTerrainBridge(Level level, PhysicsWorld world, CollisionContext context, int maximumCells) {
      this(level, world, context, maximumCells, false);
   }

   public ForgeTerrainBridge(Level level, PhysicsWorld world, CollisionContext context, int maximumCells, boolean groupVoxels) {
      this(level, world, context, maximumCells, groupVoxels, 1);
   }

   public ForgeTerrainBridge(Level level, PhysicsWorld world, CollisionContext context, int maximumCells, boolean groupVoxels, int tileHeight) {
      if (tileHeight != 1 && tileHeight != 2 && tileHeight != 4 && tileHeight != 8) {
         throw new IllegalArgumentException("Terrain tile height must be 1, 2, 4 or 8");
      } else {
         this.world = Objects.requireNonNull(world);
         this.maximumCells = maximumCells;
         this.cache = groupVoxels ? null : new BlockColliderCache(world, "minecraft/terrain", maximumCells);
         boolean fleet = SHARE && groupVoxels && !level.isClientSide;
         this.grouped = !groupVoxels
            ? null
            : (
               fleet
                  ? new GroupedBlockColliderCache(world, "minecraft/terrain", FLEET_CELLS, tileHeight, FLEET_BODIES)
                  : new GroupedBlockColliderCache(world, "minecraft/terrain", 65536, tileHeight)
            );
         this.share = fleet ? new TerrainShare<>(this.grouped, VEHICLE_CELLS) : null;
         this.source = new ForgeBlockCollisionSource(level, context);
         this.level = level;
      }
   }

   public boolean available(Collection<BodyHandle> vehicle, double maximumAcceleration) {
      return this.available(this.sweepEnvelope(vehicle, maximumAcceleration));
   }

   public boolean available(CollisionBox union) {
      if (union == null) {
         return true;
      } else {
         int x0 = (int)Math.floor(union.minimum().x() - 8.0) >> 4;
         int x1 = (int)Math.floor(union.maximum().x() + 8.0) >> 4;
         int z0 = (int)Math.floor(union.minimum().z() - 8.0) >> 4;
         int z1 = (int)Math.floor(union.maximum().z() + 8.0) >> 4;
         if ((long)(x1 - x0 + 1) * (z1 - z0 + 1) > 256L) {
            return false;
         } else {
            for (int x = x0; x <= x1; x++) {
               for (int z = z0; z <= z1; z++) {
                  if (this.level.getChunkSource().getChunkNow(x, z) == null) {
                     return false;
                  }
               }
            }

            return true;
         }
      }
   }

   public void prepareTick(Collection<BodyHandle> vehicles, double maximumAcceleration) {
      if (this.prepareTick(List.of(vehicles), maximumAcceleration) < 1) {
         throw new IllegalArgumentException("Combined vehicle terrain region exceeds cell budget");
      }
   }

   public int prepareTick(List<? extends Collection<BodyHandle>> vehicles, double maximumAcceleration) {
      return this.prepareTick(vehicles, maximumAcceleration, List.of());
   }

   public int prepareTick(List<? extends Collection<BodyHandle>> vehicles, double maximumAcceleration, List<CollisionBox> lookaheads) {
      ArrayList<CollisionBox> envelopes = new ArrayList<>(vehicles.size());

      for (Collection<BodyHandle> vehicle : vehicles) {
         envelopes.add(this.sweepEnvelope(vehicle, maximumAcceleration));
      }

      return this.prepareBounds(envelopes, lookaheads);
   }

   public boolean shares() {
      return this.share != null;
   }

   public boolean[] prepareShared(List<TerrainShare.Request<Object>> requests) {
      ArrayList<TerrainShare.Request<Object>> asked = new ArrayList<>(requests.size());

      for (TerrainShare.Request<Object> r : requests) {
         asked.add(r.ahead() != null && !this.chunksLoaded(r.ahead()) ? new TerrainShare.Request<>(r.key(), r.box(), null, r.rank(), r.distance()) : r);
      }

      return this.share.prepare(this.level.getGameTime(), asked, this.source);
   }

   public int prepareBounds(List<CollisionBox> vehicles, List<CollisionBox> lookaheads) {
      int count = vehicles.size();
      ArrayList<CollisionBox> ahead = new ArrayList<>(count);

      for (int i = 0; i < count; i++) {
         ahead.add(i < lookaheads.size() && lookaheads.get(i) != null && this.chunksLoaded(lookaheads.get(i)) ? lookaheads.get(i) : null);
      }

      boolean withLookahead = ahead.stream().anyMatch(Objects::nonNull);

      while (true) {
         ArrayList<CollisionBox> boxes = new ArrayList<>(count * 2);

         for (int i = 0; i < count; i++) {
            CollisionBox vehicle = vehicles.get(i);
            if (vehicle != null) {
               boxes.add(vehicle);
            }

            if (withLookahead && ahead.get(i) != null) {
               boxes.add(ahead.get(i));
            }
         }

         try {
            if (this.grouped != null) {
               this.grouped.synchronizeBounds(boxes, 1, this.maximumCells, this.source);
            } else {
               LinkedHashSet<BlockColliderCache.Cell> cells = new LinkedHashSet<>();

               for (CollisionBox box : boxes) {
                  cells.addAll(BlockColliderCache.cells(box, 1, this.maximumCells));
                  if (cells.size() > this.maximumCells) {
                     throw new IllegalArgumentException("Combined vehicle terrain region exceeds cell budget");
                  }
               }

               this.cache.synchronize(cells, this.source);
            }

            return count;
         } catch (BlockColliderCache.UnavailableRegionException var10) {
            throw var10;
         } catch (IllegalArgumentException var11) {
            if (withLookahead) {
               withLookahead = false;
            } else if (count <= 1) {
               if (count != 1) {
                  return 0;
               }

               count = 0;
            } else {
               count /= 2;
            }
         }
      }
   }

   public CollisionBox sweepEnvelope(Collection<BodyHandle> vehicle, double maximumAcceleration) {
      double minX = Double.POSITIVE_INFINITY;
      double minY = minX;
      double minZ = minX;
      double maxX = Double.NEGATIVE_INFINITY;
      double maxY = maxX;
      double maxZ = maxX;
      boolean any = false;

      for (BodyHandle body : vehicle) {
         BodyDefinition definition = this.world.definition(body);
         if (!definition.dynamic()) {
            throw new IllegalArgumentException("Terrain query target must be a dynamic vehicle body");
         }

         BodyState state = this.world.state(body);
         double radius = this.world.radiusBound(body) + 0.5 * maximumAcceleration * 0.05 * 0.05;
         if (!Double.isFinite(radius) || radius <= 0.0 || !Double.isFinite(maximumAcceleration) || maximumAcceleration < 0.0) {
            throw new IllegalArgumentException("Sweep preparation budget");
         }

         Vec3 c = state.centerOfMass();
         Vec3 v = state.linearVelocity();
         double ex = c.x() + v.x() * 0.05;
         double ey = c.y() + v.y() * 0.05;
         double ez = c.z() + v.z() * 0.05;
         minX = Math.min(minX, Math.min(c.x(), ex) - radius);
         maxX = Math.max(maxX, Math.max(c.x(), ex) + radius);
         minY = Math.min(minY, Math.min(c.y(), ey) - radius);
         maxY = Math.max(maxY, Math.max(c.y(), ey) + radius);
         minZ = Math.min(minZ, Math.min(c.z(), ez) - radius);
         maxZ = Math.max(maxZ, Math.max(c.z(), ez) + radius);
         any = true;
      }

      return any ? new CollisionBox(new Vec3(minX, minY, minZ), new Vec3(maxX, maxY, maxZ)) : null;
   }

   private boolean chunksLoaded(CollisionBox box) {
      int x0 = (int)Math.floor(box.minimum().x() - 8.0) >> 4;
      int x1 = (int)Math.floor(box.maximum().x() + 8.0) >> 4;
      int z0 = (int)Math.floor(box.minimum().z() - 8.0) >> 4;
      int z1 = (int)Math.floor(box.maximum().z() + 8.0) >> 4;
      if ((long)(x1 - x0 + 1) * (z1 - z0 + 1) > 64L) {
         return false;
      } else {
         for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
               if (this.level.getChunkSource().getChunkNow(x, z) == null) {
                  return false;
               }
            }
         }

         return true;
      }
   }

   public ForgeTerrainBridge.AirTerrain airTerrain(Collection<BodyHandle> vehicle, double maximumAcceleration) {
      double minX = Double.POSITIVE_INFINITY;
      double minY = minX;
      double minZ = minX;
      double maxX = Double.NEGATIVE_INFINITY;
      double maxY = maxX;
      double maxZ = maxX;
      double airMinX = minX;
      double airMinY = minX;
      double airMinZ = minX;
      double airMaxX = maxX;
      double airMaxZ = maxX;
      double grow = 0.5 * maximumAcceleration * 0.05 * 0.05;
      double airGrow = 0.5 * maximumAcceleration * 0.1 * 0.1;
      boolean any = false;

      for (BodyHandle body : vehicle) {
         BodyState state = this.world.state(body);
         CollisionBox box = CollisionBox.of(this.world.definition(body), state);
         Vec3 v = state.linearVelocity();
         double sx = v.x() * 0.05;
         double sy = v.y() * 0.05;
         double sz = v.z() * 0.05;
         double ax = v.x() * 0.1;
         double ay = v.y() * 0.1;
         double az = v.z() * 0.1;
         Vec3 lo = box.minimum();
         Vec3 hi = box.maximum();
         minX = Math.min(minX, lo.x() + Math.min(0.0, sx) - grow);
         maxX = Math.max(maxX, hi.x() + Math.max(0.0, sx) + grow);
         minY = Math.min(minY, lo.y() + Math.min(0.0, sy) - grow);
         maxY = Math.max(maxY, hi.y() + Math.max(0.0, sy) + grow);
         minZ = Math.min(minZ, lo.z() + Math.min(0.0, sz) - grow);
         maxZ = Math.max(maxZ, hi.z() + Math.max(0.0, sz) + grow);
         airMinX = Math.min(airMinX, lo.x() + Math.min(0.0, ax) - airGrow);
         airMaxX = Math.max(airMaxX, hi.x() + Math.max(0.0, ax) + airGrow);
         airMinY = Math.min(airMinY, lo.y() + Math.min(0.0, ay) - airGrow);
         airMinZ = Math.min(airMinZ, lo.z() + Math.min(0.0, az) - airGrow);
         airMaxZ = Math.max(airMaxZ, hi.z() + Math.max(0.0, az) + airGrow);
         any = true;
      }

      if (!any) {
         return new ForgeTerrainBridge.AirTerrain(null, true, true, Double.POSITIVE_INFINITY);
      } else if (!Double.isFinite(minX + minY + minZ + maxX + maxY + maxZ + airMinX + airMinY + airMinZ + airMaxX + airMaxZ)) {
         return new ForgeTerrainBridge.AirTerrain(null, false, false, 0.0);
      } else {
         int x0 = (int)Math.floor(Math.min(airMinX, minX));
         int x1 = (int)Math.floor(Math.max(airMaxX, maxX));
         int z0 = (int)Math.floor(Math.min(airMinZ, minZ));
         int z1 = (int)Math.floor(Math.max(airMaxZ, maxZ));
         if ((long)(x1 - x0 + 1) * (z1 - z0 + 1) > 65536L) {
            return new ForgeTerrainBridge.AirTerrain(null, false, false, 0.0);
         } else {
            int top = this.level.getMinBuildHeight() - 1;
            boolean missing = false;

            for (int cx = x0 >> 4; cx <= x1 >> 4; cx++) {
               for (int cz = z0 >> 4; cz <= z1 >> 4; cz++) {
                  LevelChunk chunk = this.level.getChunkSource().getChunkNow(cx, cz);
                  if (chunk == null) {
                     missing = true;
                  } else {
                     int ax0 = Math.max(x0, cx << 4);
                     int ax1 = Math.min(x1, (cx << 4) + 15);
                     int az0 = Math.max(z0, cz << 4);
                     int az1 = Math.min(z1, (cz << 4) + 15);

                     for (int x = ax0; x <= ax1; x++) {
                        for (int z = az0; z <= az1; z++) {
                           top = Math.max(top, chunk.getHeight(Types.WORLD_SURFACE, x & 15, z & 15));
                        }
                     }
                  }
               }
            }

            double surface = missing ? this.level.getMaxBuildHeight() : top + 1;
            double clearance = airMinY - surface;
            CollisionBox swept = new CollisionBox(new Vec3(minX, minY, minZ), new Vec3(maxX, maxY, maxZ));
            if (clearance > 2.5) {
               return new ForgeTerrainBridge.AirTerrain(null, true, true, clearance, swept);
            } else if (missing) {
               return new ForgeTerrainBridge.AirTerrain(null, false, false, clearance, swept);
            } else {
               double ceiling = Math.min(maxY, surface + 1.5);
               return ceiling < minY
                  ? new ForgeTerrainBridge.AirTerrain(null, false, true, clearance, swept)
                  : new ForgeTerrainBridge.AirTerrain(
                     new CollisionBox(new Vec3(minX, minY, minZ), new Vec3(maxX, ceiling, maxZ)), false, true, clearance, swept
                  );
            }
         }
      }
   }

   public boolean entitiesTracked(Vec3 position, Vec3 velocity) {
      if (!(this.level instanceof ServerLevel server)) {
         return true;
      } else {
         double var16 = position.x() + velocity.x() * 0.1;
         double ez = position.z() + velocity.z() * 0.1;
         if (!Double.isFinite(var16 + ez + position.x() + position.z())) {
            return true;
         } else {
            int x0 = (int)Math.floor(Math.min(position.x(), var16) - 1.0) >> 4;
            int x1 = (int)Math.floor(Math.max(position.x(), var16) + 1.0) >> 4;
            int z0 = (int)Math.floor(Math.min(position.z(), ez) - 1.0) >> 4;
            int z1 = (int)Math.floor(Math.max(position.z(), ez) + 1.0) >> 4;
            if ((long)(x1 - x0 + 1) * (z1 - z0 + 1) > 64L) {
               return true;
            } else {
               Long2ObjectMap<Visibility> visibility = ((EntitySectionsAccess)((ServerEntitiesAccess)server).ivf$entityManager()).ivf$chunkVisibility();

               for (int x = x0; x <= x1; x++) {
                  for (int z = z0; z <= z1; z++) {
                     Visibility v = (Visibility)visibility.get(ChunkPos.asLong(x, z));
                     if (v == null || !v.isAccessible()) {
                        return false;
                     }
                  }
               }

               return true;
            }
         }
      }
   }

   public void loadAhead(Vec3 position, Vec3 velocity) {
      if (this.level instanceof ServerLevel server) {
         double speed = Math.hypot(velocity.x(), velocity.z());
         if (Double.isFinite(speed + position.x() + position.z())) {
            double step = 48.0;
            double reach = speed > 1.0 ? Math.min(2.0 * speed, 11.0 * step) : 0.0;
            long last = Long.MIN_VALUE;

            for (double d = 0.0; d <= reach; d += step) {
               double t = speed > 1.0 ? d / speed : 0.0;
               int cx = (int)Math.floor(position.x() + velocity.x() * t) >> 4;
               int cz = (int)Math.floor(position.z() + velocity.z() * t) >> 4;
               ChunkPos at = new ChunkPos(cx, cz);
               if (at.toLong() != last) {
                  last = at.toLong();
                  if (!this.loadedAround(cx, cz)) {
                     server.getChunkSource().addRegionTicket(FLIGHT_PATH, at, 4, at);
                  }
               }
            }
         }
      }
   }

   private boolean loadedAround(int cx, int cz) {
      ChunkSource chunks = this.level.getChunkSource();

      for (int x = cx - 1; x <= cx + 1; x++) {
         for (int z = cz - 1; z <= cz + 1; z++) {
            if (chunks.getChunkNow(x, z) == null) {
               return false;
            }
         }
      }

      return true;
   }

   public int terrainBodyCount() {
      return this.grouped != null ? this.grouped.bodyCount() : this.cache.bodyCount();
   }

   @Override
   public void close() {
      if (this.grouped != null) {
         this.grouped.close();
      } else {
         this.cache.close();
      }
   }

   public record AirTerrain(CollisionBox box, boolean clearAir, boolean available, double clearance, CollisionBox swept) {
      public AirTerrain(CollisionBox box, boolean clearAir, boolean available, double clearance) {
         this(box, clearAir, available, clearance, null);
      }
   }
}
