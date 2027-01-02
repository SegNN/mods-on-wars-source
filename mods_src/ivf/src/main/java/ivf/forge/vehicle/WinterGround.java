package ivf.forge.vehicle;

import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import ivf.forge.ForgeBlockCollisionSource;
import ivf.physics.body.BodyDefinition;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.geometry.ShapeProjection;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.tracks.Bmp2Rig;
import ivf.physics.vehicle.WheeledVehicle;
import ivf.physics.world.PhysicsWorld;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.LongPredicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Plane;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.chunk.LevelChunk;

public final class WinterGround {
   public static final double HEAVY_KG = 500.0;
   public static final int MOVING_PERIOD = 2;
   public static final int STANDING_PERIOD = 20;
   public static final int VEHICLE_LIMIT = 16;
   public static final int WORLD_LIMIT = 128;
   static final double STEP = 0.9;
   static final double MARGIN = 0.5;
   static final double ICE_ABOVE = 3.0;
   static final double BARREL_SIDE = 0.4;
   static final double MOVING = 0.3;
   static final double PLOW_HEIGHT = 1.6;
   static final double SNOW_REACH = 1.0;
   static final double POWDER_LEAD = 0.35;
   static final double RUT_LEAD = 0.2;
   public static final int RUT_LIMIT = 16;
   static final double RUT_STEP = 0.4;
   static final double RUT_JUMP = 8.0;
   static final double RUT_BELOW = 0.3;
   static final double RUT_ABOVE = 0.6;
   public static long iceBroken;
   public static long snowPressed;
   public static long snowShaved;
   public static int peakPerTick;
   private static final MutableBlockPos POS = new MutableBlockPos();
   private static final MutableBlockPos NEAR = new MutableBlockPos();
   private static int budgetWorld;
   private static long budgetTick = Long.MIN_VALUE;
   private static int used;
   private static final MutableBlockPos UNDER = new MutableBlockPos();
   private static final boolean KNOWN_SHAPES = !"false".equals(System.getProperty("ivf.snowShapes"));
   private static final Long2LongOpenHashMap OWN = new Long2LongOpenHashMap();
   private static long refused = Long.MIN_VALUE;
   private static final int BACK_TICKS = 100;
   private static final int BACK_BLOCKS = 3;
   private static int shards;

   private WinterGround() {
   }

   public static WinterGround.Footprint footprint(Entity vehicle) {
      if (vehicle instanceof ru.front.field.CometRig c && c.chassis!=null) {
         return footprint(c.chassis.car.wheels().stream().map(w->w.definition().hub()).toArray(Vec3[]::new),
            ru.front.field.CometMotion.WHEEL,VehicleWorld.get(c.level()).physics(),c.chassis.car.chassis());
      }
      if (vehicle instanceof Bmp2Entity b) {
         PhysicsWorld world = b.assembly().owner().physics();
         WinterGround.Footprint f = footprint(b.wheelHubs(), b.hubRadius(), world, b.rig().hull());
         BodyState state = world.state(b.rig().barrel());
         Vec3 az = state.rotation().rotate(Vec3.Z);
         ShapeProjection.Range range = ShapeProjection.range(world.definition(b.rig().barrel()), state, az);
         double pz = state.position().dot(az);
         f.barrelFrom = range.minimum() - pz;
         f.barrelTo = range.maximum() - pz;
         return f;
      } else {
         return vehicle instanceof HumveeEntity h
            ? footprint(h.wheelHubs(), h.variant().profile().wheelRadius(), VehicleWorld.get(h.level()).physics(), h.rig().car().chassis())
            : null;
      }
   }

   public static WinterGround.Footprint footprint(Vec3[] hubs, double radius) {
      return footprint(hubs, radius, null, null);
   }

   public static WinterGround.Footprint footprint(Vec3[] hubs, double radius, PhysicsWorld world, BodyHandle hull) {
      double minX = Double.POSITIVE_INFINITY;
      double maxX = Double.NEGATIVE_INFINITY;
      double minZ = Double.POSITIVE_INFINITY;
      double maxZ = Double.NEGATIVE_INFINITY;
      double y = 0.0;

      for (Vec3 h : hubs) {
         minX = Math.min(minX, h.x());
         maxX = Math.max(maxX, h.x());
         minZ = Math.min(minZ, h.z());
         maxZ = Math.max(maxZ, h.z());
         y += h.y();
      }

      y /= Math.max(1, hubs.length);
      double snowMinZ = minZ - 1.0;
      double snowMaxZ = maxZ + 1.0;
      if (world != null && hull != null) {
         BodyState state = world.state(hull);
         BodyDefinition def = world.definition(hull);
         Vec3 ax = state.rotation().rotate(Vec3.X);
         Vec3 az = state.rotation().rotate(Vec3.Z);
         ShapeProjection.Range rx = ShapeProjection.range(def, state, ax);
         ShapeProjection.Range rz = ShapeProjection.range(def, state, az);
         double px = state.position().dot(ax);
         double pz = state.position().dot(az);
         minX = Math.min(minX, rx.minimum() - px);
         maxX = Math.max(maxX, rx.maximum() - px);
         minZ = Math.min(minZ, rz.minimum() - pz);
         maxZ = Math.max(maxZ, rz.maximum() - pz);
      }

      int nx = columns(maxX - minX);
      int nz = columns(maxZ - minZ);
      double[] xs = new double[nx * nz];
      double[] zs = new double[nx * nz];

      for (int k = 0; k < nz; k++) {
         for (int i = 0; i < nx; i++) {
            xs[k * nx + i] = minX - 0.5 + (maxX - minX + 1.0) * i / (nx - 1);
            zs[k * nx + i] = minZ - 0.5 + (maxZ - minZ + 1.0) * k / (nz - 1);
         }
      }

      WinterGround.Footprint f = new WinterGround.Footprint(xs, zs, y, radius);
      f.snowMinZ = snowMinZ;
      f.snowMaxZ = snowMaxZ;
      return f;
   }

   private static int columns(double span) {
      return Math.max(2, (int)Math.ceil((span + 1.0) / 0.9) + 1);
   }

   public static boolean due(Entity vehicle) {
      return !vehicle.level().isClientSide && due(vehicle, vehicle.level().getGameTime());
   }

   public static boolean due(Entity vehicle, long now) {
      return (now + vehicle.getId()) % 2L == 0L;
   }

   private static void put(ServerLevel level, LevelChunk chunk, BlockPos at, BlockState state) {
      if (!KNOWN_SHAPES) {
         level.setBlock(at, state, 2);
      } else {
         level.setBlock(at, state, 18);
         if (state.isAir()) {
            UNDER.set(at.getX(), at.getY() - 1, at.getZ());
            BlockState ground = chunk.getBlockState(UNDER);
            BooleanProperty snowy = BlockStateProperties.SNOWY;
            if (ground.hasProperty(snowy) && (Boolean)ground.getValue(snowy)) {
               level.setBlock(UNDER, (BlockState)ground.setValue(snowy, false), 18);
            }
         }

         UNDER.set(at.getX(), at.getY() + 1, at.getZ());
         BlockState over = chunk.getBlockState(UNDER);
         if (!over.isAir()) {
            BlockState now = over.updateShape(Direction.DOWN, state, level, UNDER, at);
            if (now != over) {
               Block.updateOrDestroy(over, now, level, UNDER, 18);
            }
         }
      }
   }

   public static int tick(Entity vehicle, WinterGround.Footprint f, BodyState hull, BodyState barrel, double massKg) {
      return tick(vehicle, f, hull, barrel, massKg, vehicle.level().getGameTime());
   }

   public static int tick(Entity vehicle, WinterGround.Footprint f, BodyState hull, BodyState barrel, double massKg, long now) {
      if (vehicle.level() instanceof ServerLevel level && f != null && hull != null) {
         Vec3 v = hull.linearVelocity();
         boolean moving = v.x() * v.x() + v.y() * v.y() + v.z() * v.z() > 0.09;
         if (!moving && (now + vehicle.getId()) % 20L != 0L) {
            return 0;
         } else if (!IvfSettings.get(level.getServer()).winterGround()) {
            return 0;
         } else if (held(vehicle)) {
            return 0;
         } else {
            int world = System.identityHashCode(level);
            if (world != budgetWorld || now != budgetTick) {
               budgetWorld = world;
               budgetTick = now;
               used = 0;
            }

            int limit = Math.min(moving ? 16 : 160, 128 - used);
            if (limit <= 0) {
               return 0;
            } else {
               boolean heavy = massKg >= 500.0;
               Vec3 p = hull.position();
               Quat q = hull.rotation();
               double qx = q.x();
               double qy = q.y();
               double qz = q.z();
               double qw = q.w();
               int wheels = moving ? contacts(vehicle, f) : 0;
               double lift = wheels > 0 ? lift(f, wheels, p, q) : 0.0;
               double aheadX = 0.0;
               double aheadY = 0.0;
               double aheadZ = 0.0;
               if (moving) {
                  BodyState driver = VehicleWorld.get(level).driverPose(vehicle, vehicle.getControllingPassenger());
                  Vec3 go = driver == null ? v : driver.linearVelocity();
                  aheadX = go.x() * 0.35;
                  aheadZ = go.z() * 0.35;
                  if (driver != null) {
                     Vec3 d = driver.position();
                     aheadX += d.x() - p.x();
                     aheadY = d.y() - p.y();
                     aheadZ += d.z() - p.z();
                  }
               }

               int changed = 0;
               long broken = iceBroken;
               int patch = Math.min(64, 128 - used);
               shards = 0;
               boolean wading = wading(vehicle);
               changed += iceUnder(level, f, p.x(), p.y(), p.z(), q, heavy, wading, patch, POS, NEAR, null);
               if (moving) {
                  changed += iceUnder(level, f, p.x() + aheadX, p.y() + aheadY, p.z() + aheadZ, q, heavy, wading, patch - changed, POS, NEAR, null);
               }

               limit = Math.min(limit + changed, 128 - used);

               for (int i = 0; i < f.x.length && changed < limit; i++) {
                  double lx = f.x[i];
                  double ly = f.y;
                  double lz = f.z[i];
                  double tx = (qy * lz - qz * ly) * 2.0;
                  double ty = (qz * lx - qx * lz) * 2.0;
                  double tz = (qx * ly - qy * lx) * 2.0;
                  double wx = p.x() + lx + tx * qw + (qy * tz - qz * ty);
                  double wy = p.y() + ly + ty * qw + (qz * tx - qx * tz);
                  double wz = p.z() + lz + tz * qw + (qx * ty - qy * tx);
                  double bottom = wy - f.radius;
                  boolean snow = moving && lz >= f.snowMinZ && lz <= f.snowMaxZ;
                  if (snow) {
                     changed += plow(level, wx, wz, bottom + lift, limit - changed, false);
                  }

                  if (moving && changed < limit) {
                     changed += plow(level, wx + aheadX, wz + aheadZ, bottom + lift + aheadY, limit - changed, true);
                  }

                  int bx = (int)Math.floor(wx);
                  int bz = (int)Math.floor(wz);
                  LevelChunk chunk = level.getChunkSource().getChunkNow(bx >> 4, bz >> 4);
                  if (chunk != null) {
                     int low = (int)Math.floor(bottom - 0.45);
                     int top = (int)Math.floor(bottom + 0.55);
                     low = Math.max(low, level.getMinBuildHeight() + 1);
                     top = Math.min(top, level.getMaxBuildHeight() - 2);

                     for (int y = low; y <= top && changed < limit; y++) {
                        POS.set(bx, y, bz);
                        BlockState state = chunk.getBlockState(POS);
                        if (state.is(Blocks.SNOW)
                           && snow
                           && (Integer)state.getValue(SnowLayerBlock.LAYERS) > 1
                           && !WinterGround.Keep.kept(level, POS)) {
                           NEAR.set(bx, y + 1, bz);
                           BlockState above = chunk.getBlockState(NEAR);
                           if (above.is(Blocks.SNOW)) {
                              NEAR.setY(y + 2);
                              if (chunk.getBlockState(NEAR).is(Blocks.SNOW)) {
                                 continue;
                              }

                              NEAR.setY(y + 1);
                              put(level, chunk, NEAR, Blocks.AIR.defaultBlockState());
                              changed++;
                              snowPressed++;
                           }

                           put(level, chunk, POS, (BlockState)state.setValue(SnowLayerBlock.LAYERS, 1));
                           changed++;
                           snowPressed++;
                        }
                     }
                  }
               }

               if (wheels > 0 && ForgeBlockCollisionSource.SOFT_SNOW) {
                  changed += ruts(level, f, wheels, v, Math.min(16, 128 - used - changed));
               }

               if (heavy && barrel != null && f.barrelTo > f.barrelFrom) {
                  Vec3 b = barrel.position();
                  Quat r = barrel.rotation();
                  double rx = r.x();
                  double ry = r.y();
                  double rz = r.z();
                  double rw = r.w();
                  double ax = 2.0 * (rx * rz + rw * ry);
                  double ay = 2.0 * (ry * rz - rw * rx);
                  double az = 1.0 - 2.0 * (rx * rx + ry * ry);
                  double h = Math.hypot(ax, az);
                  double sx = h > 1.0E-6 ? -az / h * 0.4 : 0.4;
                  double sz = h > 1.0E-6 ? ax / h * 0.4 : 0.0;
                  int n = (int)Math.ceil((f.barrelTo - f.barrelFrom) / 0.9) + 1;

                  for (int k = 0; k < 3 * n && changed < limit; k++) {
                     int i = k / 3;
                     int side = k % 3 - 1;
                     double t = f.barrelFrom + (f.barrelTo - f.barrelFrom) * i / (n - 1);
                     double wxx = b.x() + ax * t + sx * side;
                     double wyx = b.y() + ay * t;
                     double wzx = b.z() + az * t + sz * side;
                     int bx = (int)Math.floor(wxx);
                     int bz = (int)Math.floor(wzx);
                     LevelChunk chunk = level.getChunkSource().getChunkNow(bx >> 4, bz >> 4);
                     if (chunk != null) {
                        for (int yx = (int)Math.floor(wyx - 1.2); yx <= (int)Math.floor(wyx) && changed < limit; yx++) {
                           POS.set(bx, yx, bz);
                           BlockState state = chunk.getBlockState(POS);
                           if ((state.is(Blocks.ICE) || state.is(Blocks.FROSTED_ICE)) && breakIce(level, chunk, state, false, null)) {
                              changed++;
                           }
                        }
                     }
                  }
               }

               used += changed;
               peakPerTick = Math.max(peakPerTick, used);
               if (iceBroken != broken) {
                  wake(vehicle);
               }

               return changed;
            }
         }
      } else {
         return 0;
      }
   }

   private static int plow(ServerLevel level, double x, double z, double bottom, int limit, boolean powderOnly) {
      int bx = (int)Math.floor(x);
      int bz = (int)Math.floor(z);
      LevelChunk chunk = level.getChunkSource().getChunkNow(bx >> 4, bz >> 4);
      if (chunk == null) {
         return 0;
      } else {
         int low = Math.max((int)Math.floor(bottom + 0.25), level.getMinBuildHeight() + 1);
         int top = Math.min((int)Math.floor(bottom + 1.6), level.getMaxBuildHeight() - 2);
         NEAR.set(bx, top + 1, bz);
         BlockState over = chunk.getBlockState(NEAR);
         if (!over.is(Blocks.SNOW) && !over.is(Blocks.POWDER_SNOW)) {
            if (powderOnly) {
               while (low <= top && !chunk.getBlockState(POS.set(bx, low, bz)).is(Blocks.POWDER_SNOW)) {
                  low++;
               }

               if (low > top) {
                  return 0;
               }
            }

            int changed = 0;

            for (int y = top; y >= low && changed < limit; y--) {
               POS.set(bx, y, bz);
               BlockState state = chunk.getBlockState(POS);
               boolean powder = state.is(Blocks.POWDER_SNOW);
               if (powder || state.is(Blocks.SNOW)) {
                  NEAR.set(bx, y - 1, bz);
                  boolean stacked = powder || chunk.getBlockState(NEAR).is(Blocks.SNOW);
                  if ((stacked || (Integer)state.getValue(SnowLayerBlock.LAYERS) > 1) && !WinterGround.Keep.kept(level, POS)) {
                     put(level, chunk, POS, stacked ? Blocks.AIR.defaultBlockState() : (BlockState)state.setValue(SnowLayerBlock.LAYERS, 1));
                     changed++;
                     snowPressed++;
                  }
               }
            }

            return changed;
         } else {
            return 0;
         }
      }
   }

   static int contacts(Entity vehicle, WinterGround.Footprint f) {
      try {
         PhysicsWorld world;
         if (vehicle instanceof HumveeEntity || vehicle instanceof ru.front.field.CometRig) {
            WheeledVehicle car = vehicle instanceof HumveeEntity h?h.rig().car():((ru.front.field.CometRig)vehicle).chassis.car;
            world = VehicleWorld.get(vehicle.level()).physics();
            if (f.wheelOwner != car) {
               ArrayList<BodyHandle> bodies = new ArrayList<>();
               ArrayList<Double> radii = new ArrayList<>();

               for (WheeledVehicle.Wheel w : car.wheels()) {
                  bodies.add(w.body());
                  radii.add(w.definition().radius());
               }

               f.wheels(car, bodies, radii);
            }
         } else {
            if (!(vehicle instanceof Bmp2Entity b)) {
               return 0;
            }

            Bmp2Rig rig = b.rig();
            world = b.assembly().owner().physics();
            if (f.wheelOwner != rig) {
               ArrayList<BodyHandle> bodies = new ArrayList<>();
               ArrayList<Double> radii = new ArrayList<>();
               int last = b.spec().gear().roadWheels() - 1;

               for (Bmp2Rig.Roller r : rig.rollers()) {
                  if (r.index() == 0 || r.index() == last) {
                     bodies.add(r.body());
                     radii.add(b.spec().contactRadius(r.index()));
                  }
               }

               f.wheels(rig, bodies, radii);
            }
         }

         for (int i = 0; i < f.wheels.length; i++) {
            Vec3 c = world.state(f.wheels[i]).centerOfMass();
            f.cx[i] = c.x();
            f.cy[i] = c.y() - f.wheelRadius[i];
            f.cz[i] = c.z();
         }

         return f.wheels.length;
      } catch (IllegalStateException | IllegalArgumentException var11) {
         f.wheelOwner = null;
         return 0;
      }
   }

   private static double lift(WinterGround.Footprint f, int wheels, Vec3 p, Quat q) {
      double sum = 0.0;
      int n = 0;
      Quat inverse = q.conjugate();

      for (int i = 0; i < wheels; i++) {
         Vec3 local = inverse.rotate(new Vec3(f.cx[i] - p.x(), f.cy[i] - p.y(), f.cz[i] - p.z()));
         if (!(local.x() < f.minX)
            && !(local.x() > f.maxX)
            && !(local.z() < f.minZ)
            && !(local.z() > f.maxZ)
            && !(Math.abs(local.y() - (f.y - f.radius)) > 1.5)) {
            double planeY = p.y() + q.rotate(new Vec3(local.x(), f.y, local.z())).y() - f.radius;
            sum += f.cy[i] - planeY;
            n++;
         } else {
            f.cy[i] = Double.NaN;
         }
      }

      return n == 0 ? 0.0 : Math.max(-0.5, Math.min(0.5, sum / n));
   }

   private static int ruts(ServerLevel level, WinterGround.Footprint f, int wheels, Vec3 v, int limit) {
      int changed = 0;
      double speed = Math.hypot(v.x(), v.z());
      double ahead = speed < 1.0E-6 ? 0.0 : Math.min(0.2, 1.0 / speed);

      for (int i = 0; i < wheels && changed < limit; i++) {
         double x = f.cx[i];
         double y = f.cy[i];
         double z = f.cz[i];
         double fromX = f.rutX[i];
         double fromY = f.rutY[i];
         double fromZ = f.rutZ[i];
         if (Double.isNaN(y)) {
            f.rutX[i] = Double.NaN;
         } else {
            double dx = x - fromX;
            double dz = z - fromZ;
            double length = Math.sqrt(dx * dx + dz * dz);
            if (Double.isNaN(fromX) || length > 8.0) {
               fromX = x;
               fromY = y;
               fromZ = z;
               length = 0.0;
               f.rutBlock[i] = Long.MIN_VALUE;
            }

            int steps = Math.max(1, (int)Math.ceil(length / 0.4));
            double doneX = fromX;
            double doneY = fromY;
            double doneZ = fromZ;

            for (int k = 1; k <= steps; k++) {
               double t = (double)k / steps;
               double atX = fromX + (x - fromX) * t;
               double atY = fromY + (y - fromY) * t;
               double atZ = fromZ + (z - fromZ) * t;
               int bx = (int)Math.floor(atX);
               int bz = (int)Math.floor(atZ);
               long block = BlockPos.asLong(bx, 0, bz);
               if (block != f.rutBlock[i]) {
                  if (changed >= limit) {
                     break;
                  }

                  changed += shave(level, bx, bz, atY, limit - changed);
                  f.rutBlock[i] = block;
               }

               doneX = atX;
               doneY = atY;
               doneZ = atZ;
            }

            f.rutX[i] = doneX;
            f.rutY[i] = doneY;
            f.rutZ[i] = doneZ;
            int nextX = (int)Math.floor(x + v.x() * ahead);
            int nextZ = (int)Math.floor(z + v.z() * ahead);
            if (changed < limit && BlockPos.asLong(nextX, 0, nextZ) != f.rutBlock[i]) {
               changed += shave(level, nextX, nextZ, y, limit - changed);
            }
         }
      }

      return changed;
   }

   private static int shave(ServerLevel level, int bx, int bz, double bottom, int limit) {
      LevelChunk chunk = level.getChunkSource().getChunkNow(bx >> 4, bz >> 4);
      if (chunk == null) {
         return 0;
      } else {
         int low = Math.max((int)Math.floor(bottom - 0.3), level.getMinBuildHeight() + 1);
         int top = Math.min((int)Math.floor(bottom + 0.6), level.getMaxBuildHeight() - 2);
         NEAR.set(bx, top + 1, bz);
         BlockState over = chunk.getBlockState(NEAR);
         if (!over.is(Blocks.SNOW) && !over.is(Blocks.POWDER_SNOW)) {
            int changed = 0;

            for (int y = top; y >= low && changed < limit; y--) {
               POS.set(bx, y, bz);
               if (chunk.getBlockState(POS).is(Blocks.SNOW)) {
                  if (WinterGround.Keep.kept(level, POS)) {
                     break;
                  }

                  put(level, chunk, POS, Blocks.AIR.defaultBlockState());
                  changed++;
                  snowShaved++;
               }
            }

            return changed;
         } else {
            return 0;
         }
      }
   }

   private static boolean held(Entity vehicle) {
      if (vehicle instanceof Bmp2Entity b) {
         return b.assembly().owner().physics().frozen(b.rig().hull()) && !b.assembly().owner().clientDriven(b);
      } else {
         return !(vehicle instanceof HumveeEntity h)
            ? false
            : VehicleWorld.get(h.level()).physics().frozen(h.rig().car().chassis()) && !VehicleWorld.get(h.level()).clientDriven(h);
      }
   }

   private static void wake(Entity vehicle) {
      if(vehicle instanceof ru.front.field.CometRig c && c.chassis!=null){
         VehicleWorld.get(c.level()).physics().activate(c.chassis.bodies());return;
      }
      if (vehicle instanceof Bmp2Entity b) {
         b.assembly().owner().physics().activate(b.rig().bodies());
      } else if (vehicle instanceof HumveeEntity h) {
         VehicleWorld.get(h.level()).physics().activate(h.rig().bodies());
      }
   }

   private static boolean onWater(LevelChunk chunk, BlockPos at, MutableBlockPos near) {
      near.set(at.getX(), at.getY(), at.getZ());

      for (int k = 0; k < 4; k++) {
         near.setY(near.getY() - 1);
         BlockState under = chunk.getBlockState(near);
         if (under.getFluidState().is(FluidTags.WATER)) {
            return true;
         }

         if (!under.is(Blocks.ICE) && !under.is(Blocks.FROSTED_ICE)) {
            return false;
         }
      }

      return false;
   }

   private static boolean wading(Entity vehicle) {
      double water = vehicle instanceof Bmp2Entity b ? b.rig().water().submerged() : (vehicle instanceof HumveeEntity h ? h.rig().water().submerged() : 0.0);
      return water > 0.15;
   }

   private static boolean frozenShore(Level level, BlockPos at, MutableBlockPos near) {
      for (Direction side : Plane.HORIZONTAL) {
         near.setWithOffset(at, side);
         LevelChunk chunk = level.getChunkSource().getChunkNow(near.getX() >> 4, near.getZ() >> 4);
         if (chunk != null && chunk.getBlockState(near).getFluidState().is(FluidTags.WATER)) {
            return true;
         }
      }

      return false;
   }

   private static int iceUnder(
      Level level,
      WinterGround.Footprint f,
      double px,
      double py,
      double pz,
      Quat q,
      boolean heavy,
      boolean wading,
      int limit,
      MutableBlockPos at,
      MutableBlockPos near,
      LongPredicate each
   ) {
      int n = 0;
      double qx = q.x();
      double qy = q.y();
      double qz = q.z();
      double qw = q.w();

      for (int i = 0; i < f.x.length && n < limit; i++) {
         double lx = f.x[i];
         double ly = f.y;
         double lz = f.z[i];
         double tx = (qy * lz - qz * ly) * 2.0;
         double ty = (qz * lx - qx * lz) * 2.0;
         double tz = (qx * ly - qy * lx) * 2.0;
         double wx = px + lx + tx * qw + (qy * tz - qz * ty);
         double wy = py + ly + ty * qw + (qz * tx - qx * tz);
         double wz = pz + lz + tz * qw + (qx * ty - qy * tx);
         double bottom = wy - f.radius;
         int bx = (int)Math.floor(wx);
         int bz = (int)Math.floor(wz);
         LevelChunk chunk = level.getChunkSource().getChunkNow(bx >> 4, bz >> 4);
         if (chunk != null) {
            int low = Math.max((int)Math.floor(bottom - 0.45), level.getMinBuildHeight() + 1);
            int top = Math.min((int)Math.floor(bottom + (heavy ? 3.0 : 0.55)), level.getMaxBuildHeight() - 2);

            for (int y = low; y <= top && n < limit; y++) {
               at.set(bx, y, bz);
               BlockState state = chunk.getBlockState(at);
               if ((state.is(Blocks.FROSTED_ICE) || heavy && state.is(Blocks.ICE))
                  && (
                     each == null
                        ? breakIce((ServerLevel)level, chunk, state, wading, null)
                        : (onWater(chunk, at, near) || wading && frozenShore(level, at, near)) && each.test(at.asLong())
                  )) {
                  n++;
               }
            }
         }
      }

      return n;
   }

   static void ahead(Entity vehicle, WinterGround.Footprint f, BodyState hull) {
      Level level = vehicle.level();
      if (level.isClientSide && f != null) {
         long now = level.getGameTime();
         if (now >= refused || refused - now > 1200L) {
            double mass = vehicle instanceof Bmp2Entity b ? b.spec().mass() : (vehicle instanceof HumveeEntity h ? h.variant().curbMass() : 0.0);
            if (!(mass <= 0.0)) {
               LongArrayList found = new LongArrayList();
               int[] back = new int[]{0};
               MutableBlockPos pos = new MutableBlockPos();
               MutableBlockPos near = new MutableBlockPos();
               LongPredicate each = atx -> {
                  long when = OWN.getOrDefault(atx, Long.MIN_VALUE);
                  if (when != Long.MIN_VALUE && now >= when && now - when < 100L) {
                     back[0]++;
                     return false;
                  } else if (found.contains(atx)) {
                     return false;
                  } else {
                     found.add(atx);
                     return true;
                  }
               };
               Vec3 p = hull.position();
               Vec3 v = hull.linearVelocity();
               double lead = 0.1;
               boolean heavy = mass >= 500.0;
               int patch = 64;
               boolean wading = wading(vehicle);
               iceUnder(level, f, p.x(), p.y(), p.z(), hull.rotation(), heavy, wading, patch, pos, near, each);
               if (back[0] == 0) {
                  iceUnder(level, f, p.x() + v.x() * lead, p.y(), p.z() + v.z() * lead, hull.rotation(), heavy, wading, patch, pos, near, each);
               }

               if (back[0] >= 3) {
                  refused = now + 1200L;
                  OWN.clear();
               } else if (!found.isEmpty()) {
                  if (OWN.size() > 4096) {
                     OWN.clear();
                  }

                  int flags = 18;
                  MutableBlockPos cursor = new MutableBlockPos();

                  for (int i = 0; i < found.size(); i++) {
                     long at = found.getLong(i);
                     cursor.set(at);
                     OWN.put(at, now);
                     if (i % Math.max(1, found.size() / 8) == 0) {
                        level.levelEvent(2001, cursor.immutable(), Block.getId(level.getBlockState(cursor)));
                     }

                     level.setBlock(cursor, Blocks.WATER.defaultBlockState(), flags);
                     cursor.move(0, 1, 0);
                     if (level.getBlockState(cursor).is(Blocks.SNOW)) {
                        level.setBlock(cursor, Blocks.AIR.defaultBlockState(), flags);
                     }
                  }

                  VehicleNetwork.CHANNEL.sendToServer(new VehicleNetwork.Ice(vehicle.getId(), found.toLongArray()));
               }
            }
         }
      }
   }

   static void accept(ServerPlayer driver, VehicleNetwork.Ice ice) {
      ServerLevel level = driver.serverLevel();
      Entity vehicle = level.getEntity(ice.entity());
      VehicleWorld world = VehicleWorld.find(level);
      boolean his = vehicle != null
         && world != null
         && vehicle.getControllingPassenger() == driver
         && world.clientDriven(vehicle)
         && IvfSettings.get(level.getServer()).winterGround();
      double mass = vehicle instanceof Bmp2Entity b ? b.spec().mass() : (vehicle instanceof HumveeEntity h ? h.variant().curbMass() : 0.0);
      shards = 0;
      int id = System.identityHashCode(level);
      long now = level.getGameTime();
      if (id != budgetWorld || now != budgetTick) {
         budgetWorld = id;
         budgetTick = now;
         used = 0;
      }

      for (long at : ice.at()) {
         POS.set(at);
         if (vehicle != null && !(POS.distToCenterSqr(vehicle.position()) > 1024.0)) {
            LevelChunk chunk = level.getChunkSource().getChunkNow(POS.getX() >> 4, POS.getZ() >> 4);
            if (chunk != null && !level.isOutsideBuildHeight(POS)) {
               BlockState state = chunk.getBlockState(POS);
               if (!state.getFluidState().is(FluidTags.WATER)) {
                  boolean river = state.is(Blocks.FROSTED_ICE) || mass >= 500.0 && state.is(Blocks.ICE);
                  if (his && river && POS.distToCenterSqr(vehicle.position()) <= 256.0 && breakIce(level, chunk, state, wading(vehicle), driver)) {
                     peakPerTick = Math.max(peakPerTick, ++used);
                  } else {
                     driver.connection.send(new ClientboundBlockUpdatePacket(POS.immutable(), state));
                     NEAR.set(POS.getX(), POS.getY() + 1, POS.getZ());
                     driver.connection.send(new ClientboundBlockUpdatePacket(NEAR.immutable(), chunk.getBlockState(NEAR)));
                  }
               }
            }
         }
      }
   }

   private static boolean breakIce(ServerLevel level, LevelChunk chunk, BlockState ice, boolean wading, Player heard) {
      if ((onWater(chunk, POS, NEAR) || wading && frozenShore(level, POS, NEAR)) && !WinterGround.Keep.kept(level, POS)) {
         if (shards++ % 8 == 0 && shards <= 64) {
            level.levelEvent(heard, 2001, POS, Block.getId(ice));
         }

         level.setBlock(POS, Blocks.WATER.defaultBlockState(), 3);
         iceBroken++;
         return true;
      } else {
         return false;
      }
   }

   public static final class Footprint {
      final double[] x;
      final double[] z;
      final double y;
      final double radius;
      double barrelFrom;
      double barrelTo;
      double minX = Double.POSITIVE_INFINITY;
      double maxX = Double.NEGATIVE_INFINITY;
      double minZ = Double.POSITIVE_INFINITY;
      double maxZ = Double.NEGATIVE_INFINITY;
      double snowMinZ = Double.NEGATIVE_INFINITY;
      double snowMaxZ = Double.POSITIVE_INFINITY;
      Object wheelOwner;
      BodyHandle[] wheels = new BodyHandle[0];
      double[] wheelRadius = new double[0];
      double[] cx = new double[0];
      double[] cy = new double[0];
      double[] cz = new double[0];
      double[] rutX = new double[0];
      double[] rutY = new double[0];
      double[] rutZ = new double[0];
      long[] rutBlock = new long[0];

      Footprint(double[] x, double[] z, double y, double radius) {
         this.x = x;
         this.z = z;
         this.y = y;
         this.radius = radius;

         for (int i = 0; i < x.length; i++) {
            this.minX = Math.min(this.minX, x[i]);
            this.maxX = Math.max(this.maxX, x[i]);
            this.minZ = Math.min(this.minZ, z[i]);
            this.maxZ = Math.max(this.maxZ, z[i]);
         }
      }

      void wheels(Object owner, List<BodyHandle> bodies, List<Double> radii) {
         this.wheelOwner = owner;
         int n = bodies.size();
         this.wheels = bodies.toArray(new BodyHandle[0]);
         this.wheelRadius = new double[n];

         for (int i = 0; i < n; i++) {
            this.wheelRadius[i] = radii.get(i);
         }

         this.cx = new double[n];
         this.cy = new double[n];
         this.cz = new double[n];
         this.rutX = new double[n];
         this.rutY = new double[n];
         this.rutZ = new double[n];
         this.rutBlock = new long[n];
         Arrays.fill(this.rutX, Double.NaN);
         Arrays.fill(this.rutBlock, Long.MIN_VALUE);
      }

      public int points() {
         return this.x.length;
      }

      public double[] plan() {
         return new double[]{this.minX + 0.5, this.maxX - 0.5, this.minZ + 0.5, this.maxZ - 0.5};
      }

      @Override
      public String toString() {
         return String.format(
            Locale.ROOT,
            "%d points, x %.2f..%.2f, z %.2f..%.2f, y %.2f, radius %.2f",
            this.x.length,
            this.x[0],
            this.x[this.x.length - 1],
            this.z[0],
            this.z[this.z.length - 1],
            this.y,
            this.radius
         );
      }
   }

   static final class Keep {
      private static final Method APARTMENT = method("com.flpv.housing.FLPVHousing", "isApartmentChunk", String.class, int.class, int.class);
      private static final Method PMC_BASE = method("com.flpv.org.FLPVPmcZones", "inAnyBase", String.class, double.class, double.class, double.class);
      private static final Method SPAWN = method("com.flpv.server.FLPVSpawnZone", "inZone", Level.class, BlockPos.class);
      private static final Method AREAS = method("com.flpv.server.FLPVAreas", "allAt", String.class, double.class, double.class, double.class);
      private static Method kind;

      private Keep() {
      }

      private static Method method(String owner, String name, Class<?>... args) {
         try {
            return Class.forName(owner).getMethod(name, args);
         } catch (LinkageError | ReflectiveOperationException var4) {
            return null;
         }
      }

      static boolean kept(Level level, BlockPos pos) {
         if (APARTMENT == null && PMC_BASE == null && SPAWN == null && AREAS == null) {
            return false;
         } else {
            String dim = level.dimension().location().toString();
            double x = pos.getX() + 0.5;
            double y = pos.getY() + 0.5;
            double z = pos.getZ() + 0.5;

            try {
               if (APARTMENT != null && (Boolean)APARTMENT.invoke(null, dim, pos.getX() >> 4, pos.getZ() >> 4)) {
                  return true;
               } else if (PMC_BASE != null && (Boolean)PMC_BASE.invoke(null, dim, x, y, z)) {
                  return true;
               } else if (SPAWN != null && (Boolean)SPAWN.invoke(null, level, pos)) {
                  return true;
               } else {
                  if (AREAS != null) {
                     for (Object area : (Iterable)AREAS.invoke(null, dim, x, y, z)) {
                        if (kind == null) {
                           kind = area.getClass().getMethod("kind");
                        }

                        if (kind.invoke(area) instanceof Enum<?> k && k.name().equals("NOGO")) {
                           return true;
                        }
                     }
                  }

                  return false;
               }
            } catch (RuntimeException | ReflectiveOperationException var13) {
               return true;
            }
         }
      }
   }
}
