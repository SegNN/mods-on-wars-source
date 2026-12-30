package ivf.forge.client.track;

import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.LooseTracks;
import ivf.forge.vehicle.VehicleWorld;
import ivf.physics.body.BodyState;
import ivf.physics.tracks.FallenTrack;
import ivf.physics.tracks.QmpTread;
import ivf.physics.world.WorldSnapshot;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class FallenTracks {
   private static final int KEEP = 12000;
   private static final int MOST = 64;
   private static final double RANGE = 160.0;
   private static final Map<UUID, FallenTracks.Entry> ENTRIES = new LinkedHashMap<>();
   private static ClientLevel level;
   private static long ticks;
   private static final double[] NOTHING = new double[0];
   private static final double[] CELL = new double[]{0.0, 0.0, 0.0, 1.0, 1.0, 1.0};
   private static final FallenTrack.Solids SOLIDS = FallenTracks::boxes;
   private static final MutableBlockPos AT = new MutableBlockPos();

   private FallenTracks() {
   }

   public static QmpTread.Pose link(Bmp2Entity e, WorldSnapshot frame, int side, int index) {
      FallenTracks.Entry entry = ENTRIES.get(e.getUUID());
      if (entry == null || entry.tracks[side] == null) {
         entry = entry(e);
         lay(entry, e, frame, side);
      }

      if (entry.frame[side] != frame) {
         entry.local[side] = QmpTread.relative(frame.bodies().get(e.rig().hull().id()), entry.tracks[side].poses(Minecraft.getInstance().getFrameTime()));
         entry.frame[side] = frame;
      }

      return entry.local[side][index];
   }

   public static QmpTread.Pose[] ofWreck(QmpTread tread, WorldSnapshot frame, BodyState hull, int side) {
      level(Minecraft.getInstance().level);
      FallenTrack found = null;
      double best = 30.0;

      for (FallenTracks.Entry entry : ENTRIES.values()) {
         FallenTrack t = entry.tracks[side];
         if (t != null && t.links() == tread.links() && (entry.vehicle == null || entry.vehicle.isRemoved())) {
            double d = entry.vehicle.position().distanceTo(new Vec3(hull.position().x(), hull.position().y(), hull.position().z()));
            if (d < best) {
               best = d;
               found = t;
            }
         }
      }

      if (found == null) {
         found = FallenTrack.lay(hull, tread.strip(frame, side), tread.underWheels(frame, side), tread.spec().thickness(), SOLIDS);
      }

      if (loaded(found)) {
         found.settle(SOLIDS);
      }

      return QmpTread.relative(hull, found.poses(1.0));
   }

   private static FallenTracks.Entry entry(Bmp2Entity e) {
      level((ClientLevel)e.level());
      FallenTracks.Entry entry = ENTRIES.computeIfAbsent(e.getUUID(), k -> new FallenTracks.Entry());
      entry.vehicle = e;
      entry.seen = ticks;
      return entry;
   }

   private static void level(ClientLevel now) {
      if (now != level) {
         level = now;
         ENTRIES.clear();
      }
   }

   private static void lay(FallenTracks.Entry entry, Bmp2Entity e, WorldSnapshot frame, int side) {
      QmpTread tread = e.rig().tread();
      BodyState hull = frame.bodies().get(e.rig().hull().id());
      FallenTrack t = FallenTrack.lay(hull, tread.strip(frame, side), tread.underWheels(frame, side), tread.spec().thickness(), SOLIDS);
      if (!entry.whole[side] && loaded(t)) {
         t.settle(SOLIDS);
      }

      entry.tracks[side] = t;
      entry.frame[side] = null;
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent event) {
      Minecraft mc = Minecraft.getInstance();
      if (event.phase == Phase.END && !mc.isPaused()) {
         level(mc.level);
         if (mc.level != null) {
            ticks++;
            VehicleWorld world = VehicleWorld.find(mc.level);

            for (Entity entity : mc.level.entitiesForRendering()) {
               if (entity instanceof Bmp2Entity e && world != null && world.hasAuxiliary(e) && e.rig().lightweight()) {
                  int off = e.damageMask() & 3;
                  FallenTracks.Entry entry = ENTRIES.get(e.getUUID());
                  if (off != 0 || entry != null || e.tickCount >= 20) {
                     entry = entry(e);

                     for (int side = 0; side < 2; side++) {
                        if ((off & (side == 0 ? 1 : 2)) == 0) {
                           entry.tracks[side] = null;
                           entry.whole[side] = true;
                        } else if (entry.tracks[side] == null) {
                           lay(entry, e, e.assembly().binding().rendered(1.0), side);
                        }
                     }
                  }
               }
            }

            Vec3 camera = mc.gameRenderer.getMainCamera().getPosition();
            Iterator<FallenTracks.Entry> it = ENTRIES.values().iterator();

            while (it.hasNext()) {
               FallenTracks.Entry entry = it.next();
               if (ticks - entry.seen <= 12000L && (ENTRIES.size() <= 64 || !entry.vehicle.isRemoved())) {
                  AABB all = null;

                  for (FallenTrack t : entry.tracks) {
                     if (t != null) {
                        double[] b = t.bounds();
                        AABB box = new AABB(b[0], b[1], b[2], b[3], b[4], b[5]);
                        all = all == null ? box : all.minmax(box);
                        if (box.distanceToSqr(camera) < 25600.0 && loaded(t)) {
                           t.tick(SOLIDS);
                        }
                     }
                  }

                  if (!entry.vehicle.isRemoved()) {
                     entry.vehicle.looseTracks(all == null ? null : all.inflate(0.5));
                  }
               } else {
                  it.remove();
               }
            }
         }
      }
   }

   private static boolean loaded(FallenTrack t) {
      for (ivf.physics.math.Vec3 j : new ivf.physics.math.Vec3[]{t.joint(0), t.joint(t.links())}) {
         if (!level.hasChunk((int)Math.floor(j.x()) >> 4, (int)Math.floor(j.z()) >> 4)) {
            return false;
         }
      }

      return true;
   }

   private static double[] boxes(int x, int y, int z) {
      BlockState state = level.getBlockState(AT.set(x, y, z));
      if (state.isAir()) {
         return NOTHING;
      } else if (state.getBlock() instanceof SnowLayerBlock) {
         return new double[]{x, y, z, x + 1, y + ((Integer)state.getValue(SnowLayerBlock.LAYERS)).intValue() / 8.0 - 0.03, z + 1};
      } else {
         VoxelShape shape = state.getCollisionShape(level, AT);
         if (shape.isEmpty()) {
            return NOTHING;
         } else if (shape == Shapes.block()) {
            return new double[]{x + CELL[0], y + CELL[1], z + CELL[2], x + CELL[3], y + CELL[4], z + CELL[5]};
         } else {
            List<AABB> list = shape.toAabbs();
            double[] out = new double[list.size() * 6];
            int o = 0;

            for (AABB b : list) {
               out[o++] = x + b.minX;
               out[o++] = y + b.minY;
               out[o++] = z + b.minZ;
               out[o++] = x + b.maxX;
               out[o++] = y + b.maxY;
               out[o++] = z + b.maxZ;
            }

            return out;
         }
      }
   }

   private static List<VoxelShape> near(AABB box) {
      List<double[]> found = null;

      for (FallenTracks.Entry entry : ENTRIES.values()) {
         if (!entry.vehicle.isRemoved()) {
            for (FallenTrack t : entry.tracks) {
               if (t != null && t.calm()) {
                  if (found == null) {
                     found = new ArrayList<>();
                  }

                  t.boxes(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ, 0.17, found);
               }
            }
         }
      }

      if (found != null && !found.isEmpty()) {
         ArrayList<VoxelShape> out = new ArrayList<>(found.size());

         for (double[] b : found) {
            out.add(Shapes.create(b[0], b[1], b[2], b[3], b[4], b[5]));
         }

         return out;
      } else {
         return List.of();
      }
   }

   public static double[] joints(Entity e, int side) {
      FallenTracks.Entry entry = ENTRIES.get(e.getUUID());
      FallenTrack t = entry == null ? null : entry.tracks[side];
      if (t == null) {
         return null;
      } else {
         double[] out = new double[(t.links() + 1) * 3];

         for (int i = 0; i <= t.links(); i++) {
            ivf.physics.math.Vec3 j = t.joint(i);
            out[i * 3] = j.x();
            out[i * 3 + 1] = j.y();
            out[i * 3 + 2] = j.z();
         }

         return out;
      }
   }

   static {
      LooseTracks.near = FallenTracks::near;
   }

   private static final class Entry {
      Bmp2Entity vehicle;
      final FallenTrack[] tracks = new FallenTrack[2];
      final boolean[] whole = new boolean[2];
      long seen;
      final WorldSnapshot[] frame = new WorldSnapshot[2];
      final QmpTread.Pose[][] local = new QmpTread.Pose[2][];
   }
}
