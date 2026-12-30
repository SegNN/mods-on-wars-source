package ivf.forge.client;

import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.HumveeEntity;
import ivf.humvee.GunLaying;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

public final class VehicleAim {
   static final double EASE = 0.08;
   private static Entity mountVehicle;
   private static double qx;
   private static double qy;
   private static double qz;
   private static double qw = 1.0;
   private static double minElevation;
   private static double maxElevation;
   private static long mountNanos;
   private static final double[] DIRECTION = new double[3];
   private static final GunLaying.Lay LOCAL = new GunLaying.Lay();
   private static float beforeYaw;
   private static float beforePitch;
   private static boolean bracketed;

   private VehicleAim() {
   }

   public static VehicleAim.Station station(Minecraft mc) {
      LocalPlayer player = mc.player;
      if (player == null) {
         return VehicleAim.Station.NONE;
      } else {
         Entity vehicle = player.getVehicle();
         if (vehicle instanceof HumveeEntity h && h.isGunner(player)) {
            return VehicleAim.Station.WHEELED;
         } else {
            if (vehicle instanceof Bmp2Entity b) {
               int seat = b.seat(player);
               if (seat < 0) {
                  return VehicleAim.Station.NONE;
               }

               if (seat == b.gunnerSeat()) {
                  return VehicleAim.Station.TRACKED_GUNNER;
               }

               if (b.spec().roofGun(seat) != null) {
                  return VehicleAim.Station.TRACKED_ROOF;
               }
            }

            return VehicleAim.Station.NONE;
         }
      }
   }

   public static boolean aiming(Minecraft mc) {
      return station(mc) != VehicleAim.Station.NONE;
   }

   static void mount(Entity vehicle, Quat rotation, double min, double max) {
      mountVehicle = vehicle;
      qx = rotation.x();
      qy = rotation.y();
      qz = rotation.z();
      qw = rotation.w();
      minElevation = min;
      maxElevation = max;
      mountNanos = System.nanoTime();
   }

   private static boolean mountFresh(Entity vehicle) {
      return vehicle != null && mountVehicle == vehicle && System.nanoTime() - mountNanos < 500000000L;
   }

   static void forget() {
      mountVehicle = null;
   }

   public static double minElevation() {
      return minElevation;
   }

   public static double maxElevation() {
      return maxElevation;
   }

   static float lookYaw(Entity player, float partial) {
      return Mth.lerp(partial, player.yRotO, player.getYRot());
   }

   static float lookPitch(Entity player, float partial) {
      return Mth.lerp(partial, player.xRotO, player.getXRot());
   }

   static double[] look(double yaw, double pitch, double[] out) {
      double a = Math.toRadians(yaw);
      double p = Math.toRadians(pitch);
      double cp = Math.cos(p);
      out[0] = -Math.sin(a) * cp;
      out[1] = -Math.sin(p);
      out[2] = Math.cos(a) * cp;
      return out;
   }

   static Quat view(double yaw, double pitch) {
      return Quat.axisAngle(Vec3.Y, Math.toRadians(-yaw)).multiply(Quat.axisAngle(Vec3.X, Math.toRadians(pitch)));
   }

   static GunLaying.Lay local(Quat mount, double yaw, double pitch, GunLaying.Lay out) {
      look(yaw, pitch, DIRECTION);
      return GunLaying.localAngles(mount, DIRECTION[0], DIRECTION[1], DIRECTION[2], out);
   }

   private static double elevation(float yaw, float pitch) {
      look(yaw, pitch, DIRECTION);
      double x = DIRECTION[0];
      double y = DIRECTION[1];
      double z = DIRECTION[2];
      double cx = -qx;
      double cy = -qy;
      double cz = -qz;
      double tx = (cy * z - cz * y) * 2.0;
      double ty = (cz * x - cx * z) * 2.0;
      double tz = (cx * y - cy * x) * 2.0;
      double ly = y + ty * qw + (cz * tx - cx * tz);
      return Math.toDegrees(Math.asin(Math.max(-1.0, Math.min(1.0, ly))));
   }

   private static void setElevation(Entity player, double elevation) {
      Quat mount = new Quat(qx, qy, qz, qw);
      local(mount, player.getYRot(), player.getXRot(), LOCAL);
      GunLaying.worldDirection(mount, LOCAL.yaw, elevation, DIRECTION);
      float yaw = (float)Math.toDegrees(Math.atan2(-DIRECTION[0], DIRECTION[2]));
      float pitch = (float)Math.toDegrees(Math.asin(Math.max(-1.0, Math.min(1.0, -DIRECTION[1]))));
      float dYaw = Mth.wrapDegrees(yaw - player.getYRot());
      float dPitch = pitch - player.getXRot();
      player.setYRot(player.getYRot() + dYaw);
      player.yRotO += dYaw;
      player.setXRot(Mth.clamp(player.getXRot() + dPitch, -90.0F, 90.0F));
      player.xRotO = Mth.clamp(player.xRotO + dPitch, -90.0F, 90.0F);
      if (player instanceof LivingEntity living) {
         living.setYHeadRot(player.getYRot());
         living.yHeadRotO += dYaw;
      }
   }

   private static boolean limited(Entity player) {
      Minecraft mc = Minecraft.getInstance();
      return player == mc.player
         && mc.options.getCameraType().isFirstPerson()
         && aiming(mc)
         && mountFresh(player.getVehicle())
         && !(player.getVehicle() instanceof HumveeEntity h && GradClient.cabView(h));
   }

   public static void beforeTurn(Entity player) {
      bracketed = limited(player);
      if (bracketed) {
         beforeYaw = player.getYRot();
         beforePitch = player.getXRot();
      }
   }

   public static void afterTurn(Entity player) {
      if (bracketed) {
         bracketed = false;
         if (limited(player)) {
            double before = elevation(beforeYaw, beforePitch);
            double now = elevation(player.getYRot(), player.getXRot());
            double high = Math.max(maxElevation, before);
            double low = Math.min(minElevation, before);
            if (now > high + 1.0E-6) {
               setElevation(player, high);
            } else if (now < low - 1.0E-6) {
               setElevation(player, low);
            }
         }
      }
   }

   static void ease(Entity player, double dt) {
      if (limited(player) && dt > 0.0) {
         double now = elevation(player.getYRot(), player.getXRot());
         if (now > maxElevation + 1.0E-4) {
            setElevation(player, maxElevation + (now - maxElevation) * Math.exp(-dt / 0.08));
         } else if (now < minElevation - 1.0E-4) {
            setElevation(player, minElevation + (now - minElevation) * Math.exp(-dt / 0.08));
         }
      }
   }

   static boolean lookAtStop(Entity player) {
      if (!mountFresh(player.getVehicle())) {
         return false;
      } else {
         double e = elevation(player.getYRot(), player.getXRot());
         return e >= maxElevation - 0.1 || e <= minElevation + 0.1;
      }
   }

   static boolean mountLocal(Entity player, double yaw, double pitch, GunLaying.Lay out) {
      if (!mountFresh(player.getVehicle())) {
         return false;
      } else {
         local(new Quat(qx, qy, qz, qw), yaw, pitch, out);
         return true;
      }
   }

   static Vec3 target() {
      return GunSight.aimPoint();
   }

   public static enum Station {
      NONE,
      WHEELED,
      TRACKED_GUNNER,
      TRACKED_ROOF;
   }
}
