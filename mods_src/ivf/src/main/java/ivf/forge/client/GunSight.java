package ivf.forge.client;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class GunSight {
   public static final double AIM_RANGE = 1024.0;
   static final double NEAR = 0.3;
   private static final double CONVERGE = 12.0;
   private static final double TICK = 0.05;
   private static final MutableBlockPos POS = new MutableBlockPos();
   private static final int WHITE = -1;
   private static final int AMBER = -22016;
   private static final int SHADOW = -1728053248;
   private static final int AIM = -855638017;
   private static double aimX;
   private static double aimY;
   private static double aimZ;
   private static double aimDistance;
   private static boolean aimValid;
   private static long aimNanos;
   private static final double[] IMPACT = new double[3];
   static final double GUIDED_RANGE = 2048.0;
   private static final Vector3f SCREEN = new Vector3f();
   private static final Quaternionf INVERSE = new Quaternionf();

   private GunSight() {
   }

   static double blocks(Level level, double ox, double oy, double oz, double dx, double dy, double dz, double max) {
      int x = Mth.floor(ox);
      int y = Mth.floor(oy);
      int z = Mth.floor(oz);
      int sx = dx > 0.0 ? 1 : -1;
      int sy = dy > 0.0 ? 1 : -1;
      int sz = dz > 0.0 ? 1 : -1;
      double ax = Math.abs(dx);
      double ay = Math.abs(dy);
      double az = Math.abs(dz);
      double tx = ax > 1.0E-12 ? (dx > 0.0 ? x + 1 - ox : ox - x) / ax : Double.POSITIVE_INFINITY;
      double ty = ay > 1.0E-12 ? (dy > 0.0 ? y + 1 - oy : oy - y) / ay : Double.POSITIVE_INFINITY;
      double tz = az > 1.0E-12 ? (dz > 0.0 ? z + 1 - oz : oz - z) / az : Double.POSITIVE_INFINITY;
      double ddx = ax > 1.0E-12 ? 1.0 / ax : Double.POSITIVE_INFINITY;
      double ddy = ay > 1.0E-12 ? 1.0 / ay : Double.POSITIVE_INFINITY;
      double ddz = az > 1.0E-12 ? 1.0 / az : Double.POSITIVE_INFINITY;
      int minY = level.getMinBuildHeight();
      int maxY = level.getMaxBuildHeight();
      double t = 0.0;

      for (int steps = 0; steps < 8192 && t <= max; steps++) {
         if (y >= minY && y < maxY) {
            BlockState state = level.getBlockState(POS.set(x, y, z));
            if (!state.isAir()) {
               VoxelShape shape = state.getCollisionShape(level, POS);
               if (!shape.isEmpty()) {
                  if (shape == Shapes.block()) {
                     return t;
                  }

                  BlockHitResult hit = shape.clip(new Vec3(ox, oy, oz), new Vec3(ox + dx * max, oy + dy * max, oz + dz * max), POS);
                  if (hit != null) {
                     Vec3 at = hit.getLocation();
                     double d = Math.sqrt(
                        (at.x - ox) * (at.x - ox) + (at.y - oy) * (at.y - oy) + (at.z - oz) * (at.z - oz)
                     );
                     if (d <= max) {
                        return d;
                     }
                  }
               }
            }
         } else if (y < minY && dy <= 0.0 || y >= maxY && dy >= 0.0) {
            break;
         }

         if (tx < ty) {
            if (tx < tz) {
               t = tx;
               x += sx;
               tx += ddx;
            } else {
               t = tz;
               z += sz;
               tz += ddz;
            }
         } else if (ty < tz) {
            t = ty;
            y += sy;
            ty += ddy;
         } else {
            t = tz;
            z += sz;
            tz += ddz;
         }
      }

      return Double.POSITIVE_INFINITY;
   }

   private static boolean target(Entity e, Entity vehicle, Entity player) {
      return e != vehicle && e != player && e.getVehicle() != vehicle && !e.isSpectator() && e.isAlive() && (e.isPickable() || e instanceof LivingEntity);
   }

   static double entities(Level level, Entity vehicle, double ox, double oy, double oz, double dx, double dy, double dz, double from, double max) {
      LocalPlayer player = Minecraft.getInstance().player;
      double best = Double.POSITIVE_INFINITY;
      if (level instanceof ClientLevel client) {
         double mx = ox + dx * (from + max) * 0.5;
         double my = oy + dy * (from + max) * 0.5;
         double mz = oz + dz * (from + max) * 0.5;
         double half = (max - from) * 0.5;

         for (Entity e : client.entitiesForRendering()) {
            if (target(e, vehicle, player)) {
               AABB box = e.getBoundingBox();
               double cx = (box.minX + box.maxX) * 0.5;
               double cy = (box.minY + box.maxY) * 0.5;
               double cz = (box.minZ + box.maxZ) * 0.5;
               double r = half + (box.maxX - box.minX + box.maxY - box.minY + box.maxZ - box.minZ);
               if (!((cx - mx) * (cx - mx) + (cy - my) * (cy - my) + (cz - mz) * (cz - mz) > r * r)) {
                  double t = slab(box.minX, box.maxX, ox, dx, from, Math.min(max, best));
                  if (!(t < 0.0)) {
                     double t1 = slab(box.minY, box.maxY, oy, dy, from, Math.min(max, best));
                     if (!(t1 < 0.0)) {
                        double t2 = slab(box.minZ, box.maxZ, oz, dz, from, Math.min(max, best));
                        if (!(t2 < 0.0)) {
                           double entry = Math.max(t, Math.max(t1, t2));
                           if (entry <= exit(box.minX, box.maxX, ox, dx, max)
                              && entry <= exit(box.minY, box.maxY, oy, dy, max)
                              && entry <= exit(box.minZ, box.maxZ, oz, dz, max)) {
                              best = entry;
                           }
                        }
                     }
                  }
               }
            }
         }

         return best;
      } else {
         return best;
      }
   }

   private static double slab(double lo, double hi, double o, double d, double from, double to) {
      if (!(Math.abs(d) < 1.0E-12)) {
         double a = (lo - o) / d;
         double b = (hi - o) / d;
         if (a > b) {
            double c = a;
            a = b;
            b = c;
         }

         return !(b < from) && !(a > to) ? Math.max(from, a) : -1.0;
      } else {
         return !(o < lo) && !(o > hi) ? from : -1.0;
      }
   }

   private static double exit(double lo, double hi, double o, double d, double max) {
      if (Math.abs(d) < 1.0E-12) {
         return max;
      } else {
         double a = (lo - o) / d;
         double b = (hi - o) / d;
         return Math.max(a, b);
      }
   }

   static void aim(Level level, Entity vehicle, double ox, double oy, double oz, double dx, double dy, double dz, double skip) {
      double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
      if (length > 1.0E-9) {
         dx /= length;
         dy /= length;
         dz /= length;
         double from = Math.max(0.3, skip);
         double sx = ox + dx * from;
         double sy = oy + dy * from;
         double sz = oz + dz * from;
         double t = from + Math.min(blocks(level, sx, sy, sz, dx, dy, dz, 1024.0 - from), 1024.0 - from);
         t = Math.min(t, entities(level, vehicle, ox, oy, oz, dx, dy, dz, from, t));
         t = Math.max(t, from + 12.0);
         aimX = ox + dx * t;
         aimY = oy + dy * t;
         aimZ = oz + dz * t;
         aimDistance = t;
         aimValid = true;
         aimNanos = System.nanoTime();
      }
   }

   static ivf.physics.math.Vec3 aimPoint() {
      return aimValid && System.nanoTime() - aimNanos <= 500000000L ? new ivf.physics.math.Vec3(aimX, aimY, aimZ) : null;
   }

   static boolean aimFresh() {
      return aimValid && System.nanoTime() - aimNanos <= 500000000L;
   }

   static double aimX() {
      return aimX;
   }

   static double aimY() {
      return aimY;
   }

   static double aimZ() {
      return aimZ;
   }

   static double aimDistance() {
      return aimDistance;
   }

   static void forgetAim() {
      aimValid = false;
   }

   static void aimAt(double x, double y, double z, double distance) {
      aimX = x;
      aimY = y;
      aimZ = z;
      aimDistance = distance;
      aimValid = true;
      aimNanos = System.nanoTime();
   }

   static boolean impact(Level level, Entity vehicle, double px, double py, double pz, double vx, double vy, double vz, boolean guided) {
      double speed = Math.sqrt(vx * vx + vy * vy + vz * vz);
      if (!(speed > 1.0E-6)) {
         IMPACT[0] = px;
         IMPACT[1] = py;
         IMPACT[2] = pz;
         return false;
      } else {
         if (guided) {
            double scale = 256.0 / speed;
            vx *= scale;
            vy *= scale;
            vz *= scale;
         }

         double travelled = 0.0;
         double range = guided ? 2048.0 : 768.0;

         for (int tick = 0; tick < 160 && travelled < range; tick++) {
            if (!guided) {
               vy -= 0.49050000000000005;
            }

            double sx = vx * 0.05;
            double sy = vy * 0.05;
            double sz = vz * 0.05;
            double length = Math.sqrt(sx * sx + sy * sy + sz * sz);
            if (!(length > 1.0E-9)) {
               break;
            }

            double dx = sx / length;
            double dy = sy / length;
            double dz = sz / length;
            double t = Math.min(blocks(level, px, py, pz, dx, dy, dz, length), entities(level, vehicle, px, py, pz, dx, dy, dz, 0.0, length));
            if (t <= length) {
               IMPACT[0] = px + dx * t;
               IMPACT[1] = py + dy * t;
               IMPACT[2] = pz + dz * t;
               return true;
            }

            px += sx;
            py += sy;
            pz += sz;
            travelled += length;
            if (py < level.getMinBuildHeight() - 64) {
               break;
            }
         }

         IMPACT[0] = px;
         IMPACT[1] = py;
         IMPACT[2] = pz;
         return false;
      }
   }

   static double impactX() {
      return IMPACT[0];
   }

   static double impactY() {
      return IMPACT[1];
   }

   static double impactZ() {
      return IMPACT[2];
   }

   static boolean project(Camera camera, double fov, int width, int height, double wx, double wy, double wz, int[] out) {
      Vec3 at = camera.getPosition();
      SCREEN.set((float)(wx - at.x), (float)(wy - at.y), (float)(wz - at.z));
      INVERSE.set(camera.rotation()).conjugate().transform(SCREEN);
      double focal = height / (2.0 * Math.tan(Math.toRadians(fov) / 2.0));
      if (SCREEN.z > 0.01F) {
         out[0] = (int)Math.round(width / 2.0 - SCREEN.x / SCREEN.z * focal);
         out[1] = (int)Math.round(height / 2.0 - SCREEN.y / SCREEN.z * focal);
         return true;
      } else {
         double length = Math.max(1.0E-6, Math.hypot(SCREEN.x, SCREEN.y));
         double radius = Math.min(width, height) * 0.42;
         out[0] = (int)Math.round(width / 2.0 - SCREEN.x / length * radius);
         out[1] = (int)Math.round(height / 2.0 - SCREEN.y / length * radius);
         return false;
      }
   }

   static void aimMark(GuiGraphics g, int width, int height) {
      int x = width / 2;
      int y = height / 2;

      for (int pass = 0; pass < 2; pass++) {
         int o = pass == 0 ? 1 : 0;
         int c = pass == 0 ? -1728053248 : -855638017;
         g.fill(x - 2 + o, y - 2 + o, x + 3 + o, y - 1 + o, c);
         g.fill(x - 2 + o, y + 2 + o, x + 3 + o, y + 3 + o, c);
         g.fill(x - 2 + o, y - 1 + o, x - 1 + o, y + 2 + o, c);
         g.fill(x + 2 + o, y - 1 + o, x + 3 + o, y + 2 + o, c);
      }
   }

   static void gunMark(GuiGraphics g, int x, int y, boolean stop) {
      int color = stop ? -22016 : -1;

      for (int pass = 0; pass < 2; pass++) {
         int o = pass == 0 ? 1 : 0;
         int c = pass == 0 ? -1728053248 : color;
         g.fill(x - 10 + o, y + o, x - 4 + o, y + 1 + o, c);
         g.fill(x + 5 + o, y + o, x + 11 + o, y + 1 + o, c);
         g.fill(x + o, y - 10 + o, x + 1 + o, y - 4 + o, c);
         g.fill(x + o, y + 5 + o, x + 1 + o, y + 11 + o, c);
      }
   }

   static double fov() {
      return Double.isFinite(VehicleZoom.lastFov) ? VehicleZoom.lastFov : ((Integer)Minecraft.getInstance().options.fov().get()).intValue();
   }
}
