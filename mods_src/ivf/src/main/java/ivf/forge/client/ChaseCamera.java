package ivf.forge.client;

import com.mojang.blaze3d.platform.InputConstants.Type;
import ivf.forge.IvfClientConfig;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.VehicleWorld;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.vehicle.WheeledVehicle;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent.MouseScrollingEvent;
import net.minecraftforge.client.event.ViewportEvent.ComputeFov;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class ChaseCamera {
   public static final KeyMapping VIEW = new SeatKeyMapping("key.ivf.view", VehicleKeyContext.ANY_VEHICLE, Type.KEYSYM, 295, "key.categories.ivf");
   static final double PIVOT_TAU = 0.08;
   static final double HEADING_TAU = 0.2;
   static final double RECENTER_TAU = 0.5;
   static final double RECENTER_KMH = 3.0;
   static final double DEFAULT_PITCH = 13.0;
   static final double MAX_FOV_KICK = 3.0;
   static final double DISTANCE_TAU = 0.6;
   private static Entity vehicle;
   private static Vec3 pivot;
   private static Vec3 pivotPoint;
   private static Vec3 pivotLed;
   private static Vec3 pivotOffset = Vec3.ZERO;
   private static double heading;
   private static double recenter;
   private static double idle;
   private static double fovKick;
   private static double speedKmh;
   private static double distance;
   private static float lastYaw;
   private static float lastPitch;
   private static long lastNanos;
   private static double lastClock = Double.NaN;
   private static double lastHeading = Double.NaN;
   private static double headingOffset;
   static final double GUNNER_LIFT = 1.6;
   static final double TRACKED_GUNNER_LIFT = 2.1;

   private ChaseCamera() {
   }

   static ChaseCamera.Frame update(HumveeEntity h, BodyState root, float yawOffset, float pitchOffset) {
      return update(h, root, yawOffset, pitchOffset, length(h));
   }

   static ChaseCamera.Frame update(Bmp2Entity h, BodyState root, float yawOffset, float pitchOffset) {
      return update(h, root, yawOffset, pitchOffset, 7.3);
   }

   static ChaseCamera.Frame gunner(HumveeEntity h, BodyState root, Quat look) {
      ChaseCamera.Frame f = update(h, root, 0.0F, 0.0F);
      return new ChaseCamera.Frame(look, f.pivot().add(new Vec3(0.0, 1.6, 0.0)), f.distance());
   }

   static ChaseCamera.Frame gunner(Bmp2Entity h, BodyState root, Quat look) {
      ChaseCamera.Frame f = update(h, root, 0.0F, 0.0F);
      return new ChaseCamera.Frame(look, f.pivot().add(new Vec3(0.0, 2.1, 0.0)), f.distance());
   }

   private static ChaseCamera.Frame update(Entity h, BodyState root, float yawOffset, float pitchOffset, double vehicleLength) {
      long now = System.nanoTime();
      double clock = VehicleWorld.renderSeconds(h.level(), Minecraft.getInstance().getFrameTime());
      double dt = !Double.isNaN(clock) && !Double.isNaN(lastClock) ? clock - lastClock : (lastNanos == 0L ? 0.016 : (now - lastNanos) / 1.0E9);
      dt = Math.max(0.0, Math.min(0.1, dt));
      lastNanos = now;
      lastClock = clock;
      boolean fresh = h != vehicle;
      if (fresh) {
         vehicle = h;
         pivot = null;
         recenter = 0.0;
         idle = 0.0;
         fovKick = 0.0;
         distance = Double.NaN;
         lastYaw = yawOffset;
         lastPitch = pitchOffset;
      }

      Vec3 forward = root.rotation().rotate(Vec3.Z);
      double nowHeading = Math.atan2(-forward.x(), forward.z());
      Vec3 velocity = root.linearVelocity();
      Vec3 point = root.centerOfMass().add(new Vec3(0.0, 0.9, 0.0));
      Vec3 led = new Vec3(velocity.x(), 0.0, velocity.z());
      speedKmh = velocity.length() * 3.6;
      if (pivot == null || pivotPoint == null || point.subtract(pivotPoint).length() > 10.0) {
         pivotOffset = Vec3.ZERO;
      } else if (dt > 1.0E-6) {
         pivotOffset = ChaseMath.trailing(pivotOffset, point.subtract(pivotPoint), pivotLed.add(led).multiply(0.5), dt, 0.08);
      }

      pivotPoint = point;
      pivotLed = led;
      pivot = point.add(pivotOffset);
      if (fresh || Double.isNaN(lastHeading)) {
         headingOffset = 0.0;
      } else if (dt > 1.0E-6) {
         double step = nowHeading - lastHeading;
         step -= Math.floor((step + Math.PI) / (Math.PI * 2)) * 2.0 * Math.PI;
         headingOffset = ChaseMath.trailing(headingOffset, step, dt, 0.2);
      }

      lastHeading = nowHeading;
      heading = nowHeading + headingOffset;
      boolean moved = Math.abs(yawOffset - lastYaw) > 0.05 || Math.abs(pitchOffset - lastPitch) > 0.05;
      lastYaw = yawOffset;
      lastPitch = pitchOffset;
      idle = moved ? 0.0 : idle + dt;
      recenter = recenter
         + ((IvfClientConfig.CHASE_RECENTER.get() && idle > IvfClientConfig.CHASE_RECENTER_DELAY.get() && speedKmh > 3.0 ? 1 : 0) - recenter)
            * (1.0 - Math.exp(-dt / 0.5));
      double yaw = heading + Math.toRadians(yawOffset * (1.0 - recenter));
      double pitch = Math.toRadians(pitchOffset + (13.0 - pitchOffset) * recenter);
      fovKick = fovKick + ((IvfClientConfig.CHASE_FOV_KICK.get() ? Math.min(3.0, speedKmh * 0.03) : 0.0) - fovKick) * (1.0 - Math.exp(-dt / 0.35));
      Quat view = Quat.axisAngle(Vec3.Y, -yaw).multiply(Quat.axisAngle(Vec3.X, pitch));
      double wanted = ChaseMath.distance(vehicleLength, speedKmh) * zoom();
      distance = Double.isNaN(distance) ? wanted : distance + (wanted - distance) * (1.0 - Math.exp(-dt / 0.6));
      return new ChaseCamera.Frame(view, pivot, distance);
   }

   static double length(HumveeEntity h) {
      double min = Double.POSITIVE_INFINITY;
      double max = Double.NEGATIVE_INFINITY;

      try {
         for (WheeledVehicle.Wheel wheel : h.rig().car().wheels()) {
            double z = wheel.definition().hub().z();
            min = Math.min(min, z);
            max = Math.max(max, z);
         }
      } catch (RuntimeException var9) {
      }

      return Double.isFinite(min) && max > min ? max - min + 2.4 : 4.7;
   }

   static double zoom() {
      return (Double)IvfClientConfig.CHASE_DISTANCE.get();
   }

   @SubscribeEvent
   public static void scroll(MouseScrollingEvent event) {
      Minecraft mc = Minecraft.getInstance();
      Entity ride = riding(mc);
      if (ride != null && mc.screen == null && !mc.options.getCameraType().isFirstPerson() && event.getScrollDelta() != 0.0) {
         if (!(ride instanceof HumveeEntity h && WeaponClient.operating(h))) {
            double next = Math.max(0.5, Math.min(2.5, Math.round((zoom() - event.getScrollDelta() * 0.1) * 10.0) / 10.0));
            IvfClientConfig.CHASE_DISTANCE.set(next);
            IvfClientConfig.SPEC.save();
            event.setCanceled(true);
            mc.gui.setOverlayMessage(Component.translatable("message.ivf.camera_distance", new Object[]{Math.round(next * 100.0)}), false);
         }
      }
   }

   private static Entity riding(Minecraft mc) {
      if (mc.player == null) {
         return null;
      } else {
         Entity ride = mc.player.getVehicle();
         return !(ride instanceof HumveeEntity h && h.seat(mc.player) >= 0) && !(ride instanceof Bmp2Entity b && b.seat(mc.player) >= 0) ? null : ride;
      }
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         int presses = 0;

         while (VIEW.consumeClick()) {
            presses++;
         }

         if (riding(mc) == null) {
            if (vehicle != null) {
               vehicle = null;
               pivot = null;
               lastNanos = 0L;
            }
         } else if (mc.screen == null) {
            for (int i = 0; i < presses; i++) {
               mc.options.setCameraType(mc.options.getCameraType().cycle());
            }
         }
      }
   }

   @SubscribeEvent
   public static void fov(ComputeFov event) {
      Minecraft mc = Minecraft.getInstance();
      if (event.usedConfiguredFov() && !(fovKick < 0.05) && riding(mc) != null && mc.options.getCameraType().equals(CameraType.THIRD_PERSON_BACK)) {
         event.setFOV(event.getFOV() + fovKick);
      }
   }

   public record Frame(Quat view, Vec3 pivot, double distance) {
   }
}
