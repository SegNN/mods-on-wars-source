package ivf.physics.bridge;

import ivf.physics.body.BodyDefinition;
import ivf.physics.body.BodyHandle;
import ivf.physics.geometry.ShapeChild;
import ivf.physics.geometry.ShapeSpec;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.world.PhysicsWorld;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

public final class GroupedBlockColliderCache implements AutoCloseable {
   private static final CollisionBox FULL = new CollisionBox(Vec3.ZERO, new Vec3(1.0, 1.0, 1.0));
   private final PhysicsWorld world;
   private final String namespace;
   private final int maximum;
   private final int tileHeight;
   private final int maximumBodies;
   public static final int DEFAULT_BODIES = 6144;
   private final Map<GroupedBlockColliderCache.Group, GroupedBlockColliderCache.Entry> entries = new LinkedHashMap<>();
   private final Map<GroupedBlockColliderCache.Group, GroupedBlockColliderCache.Geometry> geometry = new LinkedHashMap<>(128, 0.75F, true);
   private long[] lastRegions = new long[0];
   private int lastRegionCount = -1;
   private int lastBorder;
   private int lastBudget;
   private Set<GroupedBlockColliderCache.Group> lastGroups = Set.of();
   private long built;
   private static final boolean REGION_STAMPS = !"false".equals(System.getProperty("ivf.regionStamps"));
   private boolean regional;
   private long pass;
   private int used;
   private final Map<GroupedBlockColliderCache.Extent, GroupedBlockColliderCache.Region> regions = new HashMap<>();
   private final Map<GroupedBlockColliderCache.Group, GroupedBlockColliderCache.Tile> tiles = new HashMap<>();
   private List<GroupedBlockColliderCache.Region> asked = new ArrayList<>();
   private List<GroupedBlockColliderCache.Region> spare = new ArrayList<>();
   private GroupedBlockColliderCache.Region[] byBox = new GroupedBlockColliderCache.Region[0];
   private final List<GroupedBlockColliderCache.Tile> left = new ArrayList<>();
   private final List<GroupedBlockColliderCache.Tile> changed = new ArrayList<>();
   private final List<GroupedBlockColliderCache.Tile> gone = new ArrayList<>();
   private final List<GroupedBlockColliderCache.Tile> fresh = new ArrayList<>();
   private int validPrefix;

   public GroupedBlockColliderCache(PhysicsWorld world, String namespace, int maximum) {
      this(world, namespace, maximum, 1);
   }

   public GroupedBlockColliderCache(PhysicsWorld world, String namespace, int maximum, int tileHeight) {
      this(world, namespace, maximum, tileHeight, 6144);
   }

   public GroupedBlockColliderCache(PhysicsWorld world, String namespace, int maximum, int tileHeight, int maximumBodies) {
      this.world = Objects.requireNonNull(world);
      this.namespace = Objects.requireNonNull(namespace);
      this.maximum = maximum;
      if (namespace.isBlank() || maximum < 1 || maximum > 1048576 || maximumBodies < 1) {
         throw new IllegalArgumentException("Voxel budget");
      } else if (tileHeight != 1 && tileHeight != 2 && tileHeight != 4 && tileHeight != 8) {
         throw new IllegalArgumentException("Terrain tile height must be 1, 2, 4 or 8");
      } else {
         this.tileHeight = tileHeight;
         this.maximumBodies = maximumBodies;
      }
   }

   public int tileHeight() {
      return this.tileHeight;
   }

   public void synchronize(Collection<BlockColliderCache.Cell> requested, BlockColliderCache.Source source) {
      LinkedHashSet<BlockColliderCache.Cell> cells = new LinkedHashSet<>(requested);
      if (cells.size() > this.maximum) {
         throw new IllegalArgumentException("Voxel budget");
      } else {
         LinkedHashSet<GroupedBlockColliderCache.Group> groups = new LinkedHashSet<>();

         for (BlockColliderCache.Cell c : cells) {
            groups.add(
               new GroupedBlockColliderCache.Group(Math.floorDiv(c.x(), 4), Math.floorDiv(c.y(), this.tileHeight) * this.tileHeight, Math.floorDiv(c.z(), 4))
            );
         }

         this.synchronizeGroups(groups, source);
      }
   }

   public void synchronizeBounds(Collection<CollisionBox> bounds, int border, int maximumCellsPerBox, BlockColliderCache.Source source) {
      if (border >= 0 && border <= 8 && maximumCellsPerBox >= 1) {
         int boxes = bounds.size();
         long[] regions = new long[boxes * 6];
         int at = 0;

         for (CollisionBox box : bounds) {
            long x0 = (long)Math.floor(box.minimum().x()) - border;
            long y0 = (long)Math.floor(box.minimum().y()) - border;
            long z0 = (long)Math.floor(box.minimum().z()) - border;
            long x1 = (long)Math.floor(box.maximum().x()) + border;
            long y1 = (long)Math.floor(box.maximum().y()) + border;
            long z1 = (long)Math.floor(box.maximum().z()) + border;
            if (x0 < -2147483648L
               || y0 < -2147483648L
               || z0 < -2147483648L
               || x1 > 2147483647L
               || y1 > 2147483647L
               || z1 > 2147483647L
               || (double)(x1 - x0 + 1L) * (y1 - y0 + 1L) * (z1 - z0 + 1L) > maximumCellsPerBox) {
               throw new IllegalArgumentException("Collision region budget/range");
            }

            regions[at++] = x0;
            regions[at++] = y0;
            regions[at++] = z0;
            regions[at++] = x1;
            regions[at++] = y1;
            regions[at++] = z1;
         }

         if (this.lastRegionCount == boxes && this.lastBorder == border && this.lastBudget == maximumCellsPerBox && Arrays.equals(regions, this.lastRegions)) {
            this.synchronizeGroups(this.lastGroups, source);
         } else if (REGION_STAMPS && source instanceof GroupedBlockColliderCache.VersionedSource versioned) {
            this.synchronizeRegions(regions, boxes, versioned);
         } else {
            LinkedHashSet<GroupedBlockColliderCache.Group> groups = new LinkedHashSet<>();
            long previousKey = Long.MIN_VALUE;

            for (int i = 0; i < boxes; i++) {
               long x0 = regions[6 * i];
               long y0 = regions[6 * i + 1];
               long z0 = regions[6 * i + 2];
               long x1 = regions[6 * i + 3];
               long y1 = regions[6 * i + 4];
               long z1 = regions[6 * i + 5];
               long key = ((x0 * 31L + y0) * 31L + z0) * 31L + (x1 * 31L + y1) * 31L + z1;
               if (key != previousKey) {
                  previousKey = key;
                  int gx0 = Math.floorDiv((int)x0, 4);
                  int gx1 = Math.floorDiv((int)x1, 4);
                  int gz0 = Math.floorDiv((int)z0, 4);
                  int gz1 = Math.floorDiv((int)z1, 4);
                  int gy0 = Math.floorDiv((int)y0, this.tileHeight) * this.tileHeight;
                  int gy1 = Math.floorDiv((int)y1, this.tileHeight) * this.tileHeight;

                  for (int gx = gx0; gx <= gx1; gx++) {
                     for (int gy = gy0; gy <= gy1; gy += this.tileHeight) {
                        for (int gz = gz0; gz <= gz1; gz++) {
                           groups.add(new GroupedBlockColliderCache.Group(gx, gy, gz));
                        }
                     }
                  }

                  if (groups.size() * 16L * this.tileHeight > this.maximum) {
                     throw new IllegalArgumentException("Voxel budget");
                  }
               }
            }

            this.lastRegions = regions;
            this.lastRegionCount = boxes;
            this.lastBorder = border;
            this.lastBudget = maximumCellsPerBox;
            this.lastGroups = Collections.unmodifiableSet(groups);
            this.synchronizeGroups(groups, source);
         }
      } else {
         throw new IllegalArgumentException("Region budget");
      }
   }

   private void synchronizeGroups(Set<GroupedBlockColliderCache.Group> groups, BlockColliderCache.Source source) {
      if (this.regional) {
         this.leaveRegions();
      }

      GroupedBlockColliderCache.VersionedSource versioned = source instanceof GroupedBlockColliderCache.VersionedSource v ? v : null;
      if (versioned != null) {
         versioned.beginSnapshot();
      }

      this.validPrefix = 0;
      if (versioned == null || !this.unchanged(groups, versioned)) {
         LinkedHashMap<GroupedBlockColliderCache.Group, GroupedBlockColliderCache.Geometry> prepared = new LinkedHashMap<>(groups.size() * 4 / 3 + 1);
         int filled = 0;
         int index = 0;

         for (GroupedBlockColliderCache.Group group : groups) {
            GroupedBlockColliderCache.Geometry previous = this.geometry.get(group);
            boolean validated = index++ < this.validPrefix;
            if (versioned != null && previous != null && (validated || this.valid(group, previous, versioned))) {
               prepared.put(group, previous);
               if (!previous.cells().isEmpty()) {
                  filled++;
               }
            } else {
               GroupedBlockColliderCache.Geometry now = this.read(group, previous, versioned, source);
               prepared.put(group, now);
               if (!now.cells().isEmpty()) {
                  filled++;
               }
            }
         }

         if (filled > this.maximumBodies) {
            throw new IllegalArgumentException("Active terrain tile budget (" + this.maximumBodies + ") exceeded before integration");
         } else {
            try (PhysicsWorld.TopologyBatch batch = this.world.batchTopology()) {
               for (GroupedBlockColliderCache.Group groupx : List.copyOf(this.entries.keySet())) {
                  GroupedBlockColliderCache.Geometry next = prepared.get(groupx);
                  Map<BlockColliderCache.Cell, List<CollisionBox>> built = this.entries.get(groupx).cells();
                  if (next != null && (built == next.cells() || built.equals(next.cells()))) {
                     if (built != next.cells()) {
                        GroupedBlockColliderCache.Entry kept = this.entries.get(groupx);
                        this.entries.put(groupx, new GroupedBlockColliderCache.Entry(next.cells(), kept.body(), kept.sources(), kept.order()));
                     }
                  } else {
                     this.world.removeBody(this.entries.remove(groupx).body());
                  }
               }

               for (Map.Entry<GroupedBlockColliderCache.Group, GroupedBlockColliderCache.Geometry> item : prepared.entrySet()) {
                  if (!this.entries.containsKey(item.getKey()) && !item.getValue().cells().isEmpty()) {
                     this.build(item.getKey(), item.getValue());
                  }
               }
            }

            if (versioned != null) {
               this.geometry.putAll(prepared);
               int capacity = Math.max(64, Math.min(16384, this.maximum) / this.tileHeight);
               Iterator<GroupedBlockColliderCache.Group> it = this.geometry.keySet().iterator();

               while (this.geometry.size() > capacity && it.hasNext()) {
                  it.next();
                  it.remove();
               }
            } else {
               this.geometry.clear();
            }
         }
      }
   }

   private GroupedBlockColliderCache.Entry build(GroupedBlockColliderCache.Group group, GroupedBlockColliderCache.Geometry geometry) {
      Vec3 origin = group.origin();
      GroupedBlockColliderCache.Compiled compiled = geometry.compiled();
      String id = this.namespace + "/group/" + group.x() + "/" + group.y() + "/" + group.z();
      BodyHandle body = this.world.addBody(new BodyDefinition(id, compiled.shapes(), null, origin, Quat.IDENTITY, Vec3.ZERO, Vec3.ZERO, 0.8, 0.0));
      GroupedBlockColliderCache.Entry entry = new GroupedBlockColliderCache.Entry(geometry.cells(), body, compiled.sources(), ++this.built);
      this.entries.put(group, entry);
      return entry;
   }

   private GroupedBlockColliderCache.Geometry read(
      GroupedBlockColliderCache.Group group,
      GroupedBlockColliderCache.Geometry previous,
      GroupedBlockColliderCache.VersionedSource versioned,
      BlockColliderCache.Source source
   ) {
      Object revision = null;
      if (versioned != null) {
         ArrayList<Object> stamps = new ArrayList<>(this.tileHeight);

         for (int y = 0; y < this.tileHeight; y++) {
            BlockColliderCache.Cell representative = new BlockColliderCache.Cell(group.x() * 4, group.y() + y, group.z() * 4);
            stamps.add(versioned.revision(representative).orElseThrow(() -> new BlockColliderCache.UnavailableRegionException(representative)));
         }

         revision = new GroupedBlockColliderCache.SliceRevisions(List.copyOf(stamps));
      }

      if (revision != null && previous != null && revision.equals(previous.revision())) {
         return previous;
      } else {
         LinkedHashMap<BlockColliderCache.Cell, List<CollisionBox>> read = new LinkedHashMap<>();

         for (int y = 0; y < this.tileHeight; y++) {
            for (int x = 0; x < 4; x++) {
               for (int z = 0; z < 4; z++) {
                  BlockColliderCache.Cell cell = new BlockColliderCache.Cell(group.x() * 4 + x, group.y() + y, group.z() * 4 + z);
                  List<CollisionBox> boxes = List.copyOf(source.read(cell).orElseThrow(() -> new BlockColliderCache.UnavailableRegionException(cell)));
                  if (!boxes.isEmpty()) {
                     read.put(cell, boxes);
                  }
               }
            }
         }

         return new GroupedBlockColliderCache.Geometry(revision, Map.copyOf(read), compile(read, group.origin()));
      }
   }

   private void synchronizeRegions(long[] blocks, int boxes, GroupedBlockColliderCache.VersionedSource source) {
      source.beginSnapshot();
      long now = ++this.pass;
      if (!this.regional) {
         this.enterRegions();
      }

      if (this.byBox.length < boxes) {
         this.byBox = Arrays.copyOf(this.byBox, Math.max(boxes, 2 * this.byBox.length));
      }

      for (int i = boxes; i < this.byBox.length && this.byBox[i] != null; i++) {
         this.byBox[i] = null;
      }

      List<GroupedBlockColliderCache.Region> next = this.spare;
      next.clear();

      try {
         for (int i = 0; i < boxes; i++) {
            int gx0 = Math.floorDiv((int)blocks[6 * i], 4);
            int gy0 = Math.floorDiv((int)blocks[6 * i + 1], this.tileHeight) * this.tileHeight;
            int gz0 = Math.floorDiv((int)blocks[6 * i + 2], 4);
            int gx1 = Math.floorDiv((int)blocks[6 * i + 3], 4);
            int gy1 = Math.floorDiv((int)blocks[6 * i + 4], this.tileHeight) * this.tileHeight;
            int gz1 = Math.floorDiv((int)blocks[6 * i + 5], 4);
            GroupedBlockColliderCache.Region region = this.byBox[i];
            GroupedBlockColliderCache.Region before = region;
            if (region == null
               || region.extent.gx0() != gx0
               || region.extent.gy0() != gy0
               || region.extent.gz0() != gz0
               || region.extent.gx1() != gx1
               || region.extent.gy1() != gy1
               || region.extent.gz1() != gz1) {
               GroupedBlockColliderCache.Extent extent = new GroupedBlockColliderCache.Extent(gx0, gy0, gz0, gx1, gy1, gz1);
               if ((long)(gx1 - gx0 + 1) * (gz1 - gz0 + 1) * ((gy1 - gy0) / this.tileHeight + 1) * 16L * this.tileHeight > this.maximum) {
                  throw new IllegalArgumentException("Voxel budget");
               }

               this.byBox[i] = region = this.regions.computeIfAbsent(extent, GroupedBlockColliderCache.Region::new);
            }

            if (region.asked != now) {
               region.asked = now;
               next.add(region);
               if (!region.live) {
                  this.take(region, before);
                  region.taken = now;
               }
            }
         }

         for (GroupedBlockColliderCache.Region regionx : this.asked) {
            if (regionx.asked != now) {
               this.drop(regionx);
            }
         }

         if (this.used * 16L * this.tileHeight > this.maximum) {
            throw new IllegalArgumentException("Voxel budget");
         }

         boolean walked = false;

         for (GroupedBlockColliderCache.Region regionxx : next) {
            if (regionxx.stamp == null || !source.regionValid(regionxx.stamp)) {
               regionxx.stamp = null;
               regionxx.walked = now;
               walked = true;
               boolean whole = true;

               for (GroupedBlockColliderCache.Tile tile : regionxx.tiles) {
                  if (tile.seen != now) {
                     tile.seen = now;
                     tile.same = tile.geometry != null && this.valid(tile.group, tile.geometry, source);
                     if (!tile.same) {
                        tile.geometry = this.read(tile.group, tile.geometry, source, source);
                        if (tile.entry != null) {
                           this.changed.add(tile);
                        }
                     }
                  }

                  whole &= tile.same;
               }

               GroupedBlockColliderCache.Extent e = regionxx.extent;
               if (whole) {
                  regionxx.stamp = source.regionStamp(e.gx0() * 4, e.gy0(), e.gz0() * 4, e.gx1() * 4 + 3, e.gy1() + this.tileHeight - 1, e.gz1() * 4 + 3);
               }
            }
         }

         for (GroupedBlockColliderCache.Tile tile : this.left) {
            if (tile.refs == 0 && tile.entry != null) {
               tile.going = true;
               this.gone.add(tile);
            }
         }

         for (GroupedBlockColliderCache.Tile tilex : this.changed) {
            if (tilex.refs != 0 && tilex.entry != null && !tilex.going) {
               GroupedBlockColliderCache.Entry was = tilex.entry;
               Map<BlockColliderCache.Cell, List<CollisionBox>> cells = tilex.geometry.cells();
               if (was.cells() != cells) {
                  if (was.cells().equals(cells)) {
                     tilex.entry = new GroupedBlockColliderCache.Entry(cells, was.body(), was.sources(), was.order());
                     this.entries.put(tilex.group, tilex.entry);
                  } else {
                     tilex.going = true;
                     this.gone.add(tilex);
                  }
               }
            }
         }

         if (walked) {
            for (GroupedBlockColliderCache.Region regionxxx : next) {
               if (regionxxx.walked == now) {
                  for (GroupedBlockColliderCache.Tile tilexx : regionxxx.tiles) {
                     if ((tilexx.entry == null || tilexx.going) && !tilexx.coming && !tilexx.geometry.cells().isEmpty()) {
                        tilexx.coming = true;
                        this.fresh.add(tilexx);
                     }
                  }
               }
            }
         }

         if (this.entries.size() - this.gone.size() + this.fresh.size() > this.maximumBodies) {
            throw new IllegalArgumentException("Active terrain tile budget (" + this.maximumBodies + ") exceeded before integration");
         }
      } catch (RuntimeException var19) {
         for (GroupedBlockColliderCache.Tile tilexxx : this.gone) {
            tilexxx.going = false;
         }

         for (GroupedBlockColliderCache.Tile tilexxx : this.fresh) {
            tilexxx.coming = false;
         }

         this.gone.clear();
         this.fresh.clear();

         for (GroupedBlockColliderCache.Region regionxxxx : next) {
            if (regionxxxx.taken == now) {
               if (regionxxxx.live) {
                  this.drop(regionxxxx);
               }

               this.forget(regionxxxx);
            }
         }

         for (GroupedBlockColliderCache.Region regionxxxxx : this.asked) {
            if (!regionxxxxx.live) {
               this.hold(regionxxxxx);
            }
         }

         Arrays.fill(this.byBox, null);
         this.settle();
         throw var19;
      }

      if (!this.gone.isEmpty() || !this.fresh.isEmpty()) {
         try (PhysicsWorld.TopologyBatch batch = this.world.batchTopology()) {
            if (this.gone.size() > 1) {
               this.gone.sort(Comparator.comparingLong(tilexxx -> tilexxx.entry.order()));
            }

            for (GroupedBlockColliderCache.Tile tilexxx : this.gone) {
               this.entries.remove(tilexxx.group);
               BodyHandle body = tilexxx.entry.body();
               tilexxx.entry = null;
               tilexxx.going = false;
               this.world.removeBody(body);
            }

            for (GroupedBlockColliderCache.Tile tilexxx : this.fresh) {
               tilexxx.coming = false;
               tilexxx.entry = this.build(tilexxx.group, tilexxx.geometry);
            }
         }
      }

      this.gone.clear();
      this.fresh.clear();
      this.changed.clear();
      this.settle();

      for (GroupedBlockColliderCache.Region regionxxxxxx : this.asked) {
         if (regionxxxxxx.asked != now) {
            this.forget(regionxxxxxx);
         }
      }

      this.spare = this.asked;
      this.spare.clear();
      this.asked = next;
   }

   private void take(GroupedBlockColliderCache.Region region, GroupedBlockColliderCache.Region near) {
      if (region.tiles == null) {
         GroupedBlockColliderCache.Extent e = region.extent;
         int n = 0;
         region.tiles = new GroupedBlockColliderCache.Tile[(e.gx1() - e.gx0() + 1) * ((e.gy1() - e.gy0()) / this.tileHeight + 1) * (e.gz1() - e.gz0() + 1)];
         GroupedBlockColliderCache.Extent from = near != null && near.tiles != null ? near.extent : null;
         int columns = 0;
         int layers = 0;
         if (from != null) {
            columns = from.gz1() - from.gz0() + 1;
            layers = (from.gy1() - from.gy0()) / this.tileHeight + 1;
         }

         for (int gx = e.gx0(); gx <= e.gx1(); gx++) {
            for (int gy = e.gy0(); gy <= e.gy1(); gy += this.tileHeight) {
               for (int gz = e.gz0(); gz <= e.gz1(); gz++) {
                  if (from != null && gx >= from.gx0() && gx <= from.gx1() && gy >= from.gy0() && gy <= from.gy1() && gz >= from.gz0() && gz <= from.gz1()) {
                     region.tiles[n++] = near.tiles[((gx - from.gx0()) * layers + (gy - from.gy0()) / this.tileHeight) * columns + gz - from.gz0()];
                  } else {
                     GroupedBlockColliderCache.Group group = new GroupedBlockColliderCache.Group(gx, gy, gz);
                     GroupedBlockColliderCache.Tile tile = this.tiles.get(group);
                     if (tile == null) {
                        tile = new GroupedBlockColliderCache.Tile(group);
                        tile.geometry = this.geometry.remove(group);
                        this.tiles.put(group, tile);
                     }

                     region.tiles[n++] = tile;
                  }
               }
            }
         }
      }

      this.hold(region);
   }

   private void hold(GroupedBlockColliderCache.Region region) {
      for (GroupedBlockColliderCache.Tile tile : region.tiles) {
         if (tile.refs++ == 0) {
            this.used++;
         }
      }

      region.live = true;
   }

   private void drop(GroupedBlockColliderCache.Region region) {
      for (GroupedBlockColliderCache.Tile tile : region.tiles) {
         if (--tile.refs == 0) {
            this.used--;
            if (!tile.queued) {
               tile.queued = true;
               this.left.add(tile);
            }
         }
      }

      region.live = false;
   }

   private void forget(GroupedBlockColliderCache.Region region) {
      region.tiles = null;
      region.stamp = null;
      this.regions.remove(region.extent, region);
   }

   private void settle() {
      if (!this.left.isEmpty()) {
         int kept = 0;

         for (GroupedBlockColliderCache.Tile tile : List.copyOf(this.left)) {
            if (tile.refs == 0 && tile.entry != null) {
               this.left.set(kept++, tile);
            } else {
               tile.queued = false;
               if (tile.refs <= 0) {
                  this.tiles.remove(tile.group);
                  if (tile.geometry != null) {
                     this.geometry.put(tile.group, tile.geometry);
                  }
               }
            }
         }

         this.left.subList(kept, this.left.size()).clear();
         int capacity = Math.max(64, Math.min(16384, this.maximum) / this.tileHeight) - this.tiles.size();
         Iterator<GroupedBlockColliderCache.Group> it = this.geometry.keySet().iterator();

         while (this.geometry.size() > Math.max(0, capacity) && it.hasNext()) {
            it.next();
            it.remove();
         }
      }
   }

   public boolean fits(CollisionBox box, int border, int maximumCellsPerBox) {
      double x = Math.floor(box.maximum().x()) - Math.floor(box.minimum().x()) + 1.0 + 2 * border;
      double y = Math.floor(box.maximum().y()) - Math.floor(box.minimum().y()) + 1.0 + 2 * border;
      double z = Math.floor(box.maximum().z()) - Math.floor(box.minimum().z()) + 1.0 + 2 * border;
      double far = Math.max(
         Math.max(Math.max(Math.abs(box.minimum().x()), Math.abs(box.maximum().x())), Math.max(Math.abs(box.minimum().y()), Math.abs(box.maximum().y()))),
         Math.max(Math.abs(box.minimum().z()), Math.abs(box.maximum().z()))
      );
      return x * y * z <= maximumCellsPerBox
         && (Math.floor(x / 4.0) + 2.0) * (Math.floor(z / 4.0) + 2.0) * (Math.floor(y / this.tileHeight) + 2.0) * 16.0 * this.tileHeight <= this.maximum
         && far < 2.147483583E9;
   }

   public GroupedBlockColliderCache.Admission admission() {
      return new GroupedBlockColliderCache.Admission();
   }

   private void enterRegions() {
      this.regional = true;
      this.lastRegionCount = -1;
      this.lastGroups = Set.of();

      for (Map.Entry<GroupedBlockColliderCache.Group, GroupedBlockColliderCache.Entry> item : this.entries.entrySet()) {
         GroupedBlockColliderCache.Tile tile = new GroupedBlockColliderCache.Tile(item.getKey());
         tile.entry = item.getValue();
         tile.geometry = this.geometry.remove(item.getKey());
         tile.queued = true;
         this.tiles.put(item.getKey(), tile);
         this.left.add(tile);
      }
   }

   private void leaveRegions() {
      for (GroupedBlockColliderCache.Tile tile : this.tiles.values()) {
         if (tile.geometry != null) {
            this.geometry.put(tile.group, tile.geometry);
         }
      }

      this.clearRegions();
   }

   private void clearRegions() {
      this.regional = false;
      this.used = 0;
      this.tiles.clear();
      this.regions.clear();
      this.asked.clear();
      this.spare.clear();
      this.left.clear();
      this.changed.clear();
      this.byBox = new GroupedBlockColliderCache.Region[0];
   }

   private boolean unchanged(Set<GroupedBlockColliderCache.Group> groups, GroupedBlockColliderCache.VersionedSource source) {
      int solid = 0;
      this.validPrefix = 0;

      for (GroupedBlockColliderCache.Group group : groups) {
         GroupedBlockColliderCache.Geometry known = this.geometry.get(group);
         if (known != null && this.valid(group, known, source)) {
            this.validPrefix++;
            if (known.cells().isEmpty()) {
               continue;
            }

            GroupedBlockColliderCache.Entry built = this.entries.get(group);
            if (built != null && built.cells() == known.cells()) {
               solid++;
               continue;
            }

            return false;
         }

         return false;
      }

      return solid == this.entries.size();
   }

   private boolean valid(GroupedBlockColliderCache.Group group, GroupedBlockColliderCache.Geometry known, GroupedBlockColliderCache.VersionedSource source) {
      if (known.revision() instanceof GroupedBlockColliderCache.SliceRevisions stamps) {
         for (int var6 = 0; var6 < this.tileHeight; var6++) {
            if (!source.valid(group.x() * 4, group.y() + var6, group.z() * 4, stamps.values().get(var6))) {
               return false;
            }
         }

         return true;
      } else {
         return false;
      }
   }

   private static String leaf(BlockColliderCache.Cell c, int index) {
      return "block/" + c.x() + "/" + c.y() + "/" + c.z() + "/box/" + index;
   }

   private static GroupedBlockColliderCache.Compiled compile(Map<BlockColliderCache.Cell, List<CollisionBox>> cells, Vec3 origin) {
      ArrayList<ShapeChild> shapes = new ArrayList<>();
      LinkedHashMap<String, List<BlockColliderCache.Cell>> sources = new LinkedHashMap<>();
      TreeSet<BlockColliderCache.Cell> full = new TreeSet<>(
         Comparator.comparingInt(BlockColliderCache.Cell::y).thenComparingInt(BlockColliderCache.Cell::z).thenComparingInt(BlockColliderCache.Cell::x)
      );
      cells.forEach((cx, boxes) -> {
         if (boxes.equals(List.of(FULL))) {
            full.add(cx);
         } else {
            for (int i = 0; i < boxes.size(); i++) {
               CollisionBox boxx = boxes.get(i);
               String idx = leaf(cx, i);
               shapes.add(new ShapeChild(idx, cx.origin().subtract(origin).add(boxx.center()), Quat.IDENTITY, new ShapeSpec.Box(boxx.halfExtents())));
               sources.put(idx, List.of(cx));
            }
         }
      });

      while (!full.isEmpty()) {
         BlockColliderCache.Cell first = full.first();
         long x0 = first.x();
         long y0 = first.y();
         long z0 = first.z();
         long x1 = x0 + 1L;
         long y1 = y0 + 1L;
         long z1 = z0 + 1L;

         while (x1 <= 2147483647L && full.contains(new BlockColliderCache.Cell((int)x1, (int)y0, (int)z0))) {
            x1++;
         }

         while (filled(full, x0, x1, y0, y1, z1, z1 + 1L)) {
            z1++;
         }

         while (filled(full, x0, x1, y1, y1 + 1L, z0, z1)) {
            y1++;
         }

         ArrayList<BlockColliderCache.Cell> members = new ArrayList<>();

         for (long y = y0; y < y1; y++) {
            for (long z = z0; z < z1; z++) {
               for (long x = x0; x < x1; x++) {
                  BlockColliderCache.Cell c = new BlockColliderCache.Cell((int)x, (int)y, (int)z);
                  full.remove(c);
                  members.add(c);
               }
            }
         }

         String id = leaf(first, 0) + (members.size() == 1 ? "" : "/through/" + (x1 - 1L) + "/" + (y1 - 1L) + "/" + (z1 - 1L));
         CollisionBox box = new CollisionBox(new Vec3(x0, y0, z0), new Vec3(x1, y1, z1));
         shapes.add(new ShapeChild(id, box.center().subtract(origin), Quat.IDENTITY, new ShapeSpec.Box(box.halfExtents())));
         sources.put(id, List.copyOf(members));
      }

      return new GroupedBlockColliderCache.Compiled(List.copyOf(shapes), Map.copyOf(sources));
   }

   private static boolean filled(Set<BlockColliderCache.Cell> cells, long x0, long x1, long y0, long y1, long z0, long z1) {
      if (x1 - 1L <= 2147483647L && y1 - 1L <= 2147483647L && z1 - 1L <= 2147483647L) {
         for (long y = y0; y < y1; y++) {
            for (long z = z0; z < z1; z++) {
               for (long x = x0; x < x1; x++) {
                  if (!cells.contains(new BlockColliderCache.Cell((int)x, (int)y, (int)z))) {
                     return false;
                  }
               }
            }
         }

         return true;
      } else {
         return false;
      }
   }

   public List<BlockColliderCache.Cell> sourceCells(BodyHandle body, String elementId) {
      for (GroupedBlockColliderCache.Entry entry : this.entries.values()) {
         if (entry.body().equals(body)) {
            return entry.sources().getOrDefault(elementId, List.of());
         }
      }

      return List.of();
   }

   public List<BodyHandle> bodies() {
      return this.entries.values().stream().map(GroupedBlockColliderCache.Entry::body).toList();
   }

   public int bodyCount() {
      return this.entries.size();
   }

   @Override
   public void close() {
      for (GroupedBlockColliderCache.Entry entry : this.entries.values()) {
         this.world.removeBody(entry.body());
      }

      this.entries.clear();
      this.geometry.clear();
      this.clearRegions();
   }

   public final class Admission {
      private final Set<GroupedBlockColliderCache.Group> taken = new HashSet<>();
      private int solid;

      private Admission() {
      }

      public boolean admit(CollisionBox box, int border, double share) {
         int gx0 = Math.floorDiv((int)Math.floor(box.minimum().x()) - border, 4);
         int gx1 = Math.floorDiv((int)Math.floor(box.maximum().x()) + border, 4);
         int gz0 = Math.floorDiv((int)Math.floor(box.minimum().z()) - border, 4);
         int gz1 = Math.floorDiv((int)Math.floor(box.maximum().z()) + border, 4);
         int gy0 = Math.floorDiv((int)Math.floor(box.minimum().y()) - border, GroupedBlockColliderCache.this.tileHeight)
            * GroupedBlockColliderCache.this.tileHeight;
         int gy1 = Math.floorDiv((int)Math.floor(box.maximum().y()) + border, GroupedBlockColliderCache.this.tileHeight)
            * GroupedBlockColliderCache.this.tileHeight;
         ArrayList<GroupedBlockColliderCache.Group> added = new ArrayList<>();
         int bodies = 0;

         for (int gx = gx0; gx <= gx1; gx++) {
            for (int gy = gy0; gy <= gy1; gy += GroupedBlockColliderCache.this.tileHeight) {
               for (int gz = gz0; gz <= gz1; gz++) {
                  GroupedBlockColliderCache.Group group = new GroupedBlockColliderCache.Group(gx, gy, gz);
                  if (this.taken.add(group)) {
                     added.add(group);
                     GroupedBlockColliderCache.Tile tile = GroupedBlockColliderCache.this.tiles.get(group);
                     GroupedBlockColliderCache.Geometry known = tile != null ? tile.geometry : GroupedBlockColliderCache.this.geometry.get(group);
                     if (known == null || !known.cells().isEmpty()) {
                        bodies++;
                     }
                  }
               }
            }
         }

         if (this.taken.size() * 16.0 * GroupedBlockColliderCache.this.tileHeight <= GroupedBlockColliderCache.this.maximum * share
            && this.solid + bodies <= GroupedBlockColliderCache.this.maximumBodies * share) {
            this.solid += bodies;
            return true;
         } else {
            for (GroupedBlockColliderCache.Group group : added) {
               this.taken.remove(group);
            }

            return false;
         }
      }
   }

   private record Compiled(List<ShapeChild> shapes, Map<String, List<BlockColliderCache.Cell>> sources) {
   }

   private record Entry(Map<BlockColliderCache.Cell, List<CollisionBox>> cells, BodyHandle body, Map<String, List<BlockColliderCache.Cell>> sources, long order) {
   }

   private record Extent(int gx0, int gy0, int gz0, int gx1, int gy1, int gz1) {
   }

   private record Geometry(Object revision, Map<BlockColliderCache.Cell, List<CollisionBox>> cells, GroupedBlockColliderCache.Compiled compiled) {
   }

   private record Group(int x, int y, int z) {
      Vec3 origin() {
         return new Vec3(this.x * 4.0, this.y, this.z * 4.0);
      }
   }

   private static final class Region {
      final GroupedBlockColliderCache.Extent extent;
      GroupedBlockColliderCache.Tile[] tiles;
      boolean live;
      Object stamp;
      long asked;
      long walked;
      long taken;

      Region(GroupedBlockColliderCache.Extent extent) {
         this.extent = extent;
      }
   }

   private record SliceRevisions(List<Object> values) {
   }

   private static final class Tile {
      final GroupedBlockColliderCache.Group group;
      GroupedBlockColliderCache.Geometry geometry;
      GroupedBlockColliderCache.Entry entry;
      int refs;
      long seen;
      boolean same;
      boolean queued;
      boolean going;
      boolean coming;

      Tile(GroupedBlockColliderCache.Group group) {
         this.group = group;
      }
   }

   public interface VersionedSource extends BlockColliderCache.Source {
      default void beginSnapshot() {
      }

      Optional<Object> revision(BlockColliderCache.Cell var1);

      default boolean valid(int x, int y, int z, Object previous) {
         return this.revision(new BlockColliderCache.Cell(x, y, z)).map(previous::equals).orElse(false);
      }

      default Object regionStamp(int x0, int y0, int z0, int x1, int y1, int z1) {
         return null;
      }

      default boolean regionValid(Object stamp) {
         return false;
      }
   }
}
