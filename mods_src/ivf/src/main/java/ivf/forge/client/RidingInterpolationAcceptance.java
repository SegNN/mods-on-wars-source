package ivf.forge.client;

import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.VehicleNetwork;
import ivf.forge.vehicle.VehicleWorld;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import ivf.render.scene.RenderAssembly;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.PriorityQueue;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

final class RidingInterpolationAcceptance {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.ridingInterpolationSmoke");
   private static final boolean BIKE_JITTER = Boolean.getBoolean("ivf.bikePacketJitter");
   private static final boolean IMPACT_JITTER = Boolean.getBoolean("ivf.impactPacketJitter");
   private static long bikeDue;
   private static final List<String> FRAMES = new ArrayList<>(
      List.of(
         "nanos,dt,client_tick,partial,packet_step,source_time,source_dt,speed,camera_error,dx,dy,dz,local_yaw,local_pitch,bob,walk_distance,player_yaw,vehicle_yaw,pose_tick"
      )
   );
   private static long previousNanos;
   private static double previousTime;
   private static Vec3 previousPosition;
   private static int moving;
   private static int held;
   private static int backwards;
   private static int frameStalls;
   private static double maximumCameraError;
   private static double maximumSourceDt;
   private static double maximumLookError;
   private static double mouseYaw;
   private static double expectedYaw = Double.NaN;
   private static long mouseNanos;
   private static long pauseNanos;
   private static int pausedFrames;
   private static double pausedTime = Double.NaN;
   private static double maximumPausedDelta;
   private static final List<String> KEYS = new ArrayList<>(List.of("nanos,key,down"));
   private static final PriorityQueue<RidingInterpolationAcceptance.Delivery> DELIVERIES = new PriorityQueue<>(
      Comparator.comparingLong(RidingInterpolationAcceptance.Delivery::due)
   );

   static void key(String name, boolean down) {
      KEYS.add(System.nanoTime() + "," + name + "," + down);
   }

   static void mouse(HumveeEntity h, long driveStep) {
      long now = System.nanoTime();
      double dt = mouseNanos == 0L ? 0.0 : Math.min(0.02, (now - mouseNanos) / 1.0E9);
      mouseNanos = now;
      double age = (h.telemetry.step() - driveStep) / 120.0;
      Minecraft mc = Minecraft.getInstance();
      if (Boolean.getBoolean("ivf.ridingPauseSmoke") && age > 16.0 && pauseNanos == 0L) {
         pauseNanos = now;
         mc.pauseGame(false);
      }

      if (pauseNanos != 0L && now - pauseNanos > 600000000L && mc.isPaused()) {
         mc.setScreen(null);
      }

      if (Boolean.getBoolean("ivf.ridingMouseSmoke") && (age > 5.0 && age < 7.0 || age > 11.0 && age < 13.0)) {
         Minecraft.getInstance().player.turn(400.0 * dt, 0.0);
         mouseYaw += 60.0 * dt;
      }
   }

   static boolean delay(VehicleNetwork.State state) {
      if (!IMPACT_JITTER && (!BIKE_JITTER || !state.variant().bike())) {
         if (ENABLED && Boolean.getBoolean("ivf.ridingPacketJitter")) {
            long millis = new long[]{0L, 8L, 32L, 55L, 18L, 40L, 2L, 25L}[(int)(state.step() / 6L % 8L)];
            DELIVERIES.add(new RidingInterpolationAcceptance.Delivery(System.nanoTime() + millis * 1000000L, state));
            return true;
         } else {
            return false;
         }
      } else {
         long millis = new long[]{75L, 85L, 125L, 155L, 95L, 115L, 80L, 100L}[(int)(state.step() / 6L % 8L)];
         bikeDue = Math.max(bikeDue + 1L, System.nanoTime() + millis * 1000000L);
         DELIVERIES.add(new RidingInterpolationAcceptance.Delivery(bikeDue, state));
         return true;
      }
   }

   static void deliver() {
      if (ENABLED || BIKE_JITTER || IMPACT_JITTER) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level != null && mc.getConnection() != null && mc.getConnection().getConnection().isConnected()) {
            long now = System.nanoTime();

            while (!DELIVERIES.isEmpty() && DELIVERIES.peek().due() <= now) {
               VehicleNetwork.State state = DELIVERIES.remove().state();
               VehicleWorld manager = VehicleWorld.find(mc.level);
               if (manager != null && mc.level.getEntity(state.entity()) instanceof HumveeEntity h && h.getUUID().equals(state.uuid())) {
                  manager.receive(h, state);
               }
            }
         } else {
            DELIVERIES.clear();
            bikeDue = 0L;
         }
      }
   }

   static void frame(HumveeEntity h) {
      Minecraft mc = Minecraft.getInstance();
      long now = System.nanoTime();
      RenderAssembly.Frame frame = VehicleWorld.get(mc.level).rendered(h, mc.getPartialTick());
      BodyState root = frame.snapshot().bodies().get(h.rig().car().chassis().id());
      net.minecraft.world.phys.Vec3 point = mc.gameRenderer.getMainCamera().getPosition();
      Vec3 camera = new Vec3(point.x, point.y, point.z);
      Vec3 expected = root.worldPoint(h.seatAnchor(h.seat(mc.player)).add(new Vec3(0.0, mc.player.getEyeHeight() - 0.75, 0.0)));
      double error = camera.subtract(expected).length();
      double dt = previousNanos == 0L ? 0.0 : (now - previousNanos) / 1.0E9;
      double time = frame.snapshot().time();
      double sourceDt = previousNanos == 0L ? 0.0 : time - previousTime;
      Vec3 delta = previousPosition == null ? Vec3.ZERO : camera.subtract(previousPosition);
      if (mc.isPaused()) {
         if (Double.isFinite(pausedTime)) {
            maximumPausedDelta = Math.max(maximumPausedDelta, Math.abs(time - pausedTime));
         }

         pausedTime = time;
         pausedFrames++;
      } else {
         pausedTime = Double.NaN;
      }

      if (!mc.isPaused() && h.telemetry.speed() > 5.0F && previousNanos != 0L) {
         moving++;
         if (sourceDt < 1.0E-8) {
            held++;
         }

         if (sourceDt < -1.0E-8) {
            backwards++;
         }

         if (dt > 0.025) {
            frameStalls++;
         }

         maximumCameraError = Math.max(maximumCameraError, error);
         maximumSourceDt = Math.max(maximumSourceDt, sourceDt);
      }

      Vector3f look = mc.gameRenderer.getMainCamera().getLookVector();
      Vec3 local = root.rotation().conjugate().rotate(new Vec3(look.x(), look.y(), look.z()));
      double yaw = Math.toDegrees(Math.atan2(-local.x(), local.z()));
      double pitch = Math.toDegrees(Math.asin(-local.y()));
      if (!Double.isFinite(expectedYaw)) {
         expectedYaw = yaw - mouseYaw;
      }

      maximumLookError = Math.max(maximumLookError, Math.abs(Mth.wrapDegrees(yaw - expectedYaw - mouseYaw)));
      FRAMES.add(
         String.format(
            Locale.ROOT,
            "%d,%.9f,%d,%.9f,%d,%.9f,%.9f,%.9f,%.9f,%.9f,%.9f,%.9f,%.9f,%.9f,%.9f,%.9f,%.9f,%.9f,%d",
            now,
            dt,
            mc.level.getGameTime(),
            mc.getPartialTick(),
            h.telemetry.step(),
            time,
            sourceDt,
            h.telemetry.speed(),
            error,
            delta.x(),
            delta.y(),
            delta.z(),
            yaw,
            pitch,
            mc.player.bob,
            mc.player.walkDist,
            mc.player.getYRot(),
            h.getYRot(),
            VehicleWorld.get(mc.level).clientPresentationTick()
         )
      );
      previousNanos = now;
      previousTime = time;
      previousPosition = camera;
   }

   static void finish(Path output) throws IOException {
      Files.write(output.resolve("riding-frames.csv"), FRAMES);
      Files.write(output.resolve("riding-keys.csv"), KEYS);
      Files.writeString(
         output.resolve("riding-motion.txt"),
         String.format(
            Locale.ROOT,
            "moving_frames=%d\nheld_frames=%d\nheld_ratio=%.9f\nbackwards=%d\nframe_stalls_25ms=%d\nmax_source_dt=%.9f\nmax_camera_error=%.9f\n",
            moving,
            held,
            (double)held / Math.max(1, moving),
            backwards,
            frameStalls,
            maximumSourceDt,
            maximumCameraError
         )
      );
      Files.writeString(output.resolve("riding-look.txt"), "max_look_error_degrees=" + maximumLookError + "\n");
      Files.writeString(output.resolve("riding-pause.txt"), "paused_frames=" + pausedFrames + "\nmax_paused_source_delta=" + maximumPausedDelta + "\n");
   }

   static void verify() {
      if (moving >= 900 && backwards == 0 && !(maximumCameraError > 2.0E-5) && !(maximumLookError > 0.003)) {
         if (Boolean.getBoolean("ivf.ridingPauseSmoke") && (pausedFrames < 20 || maximumPausedDelta > 1.0E-8)) {
            throw new IllegalStateException("Paused presentation advanced: frames=" + pausedFrames + ", delta=" + maximumPausedDelta);
         }
      } else {
         throw new IllegalStateException(
            "Riding camera regression: frames=" + moving + ", backwards=" + backwards + ", seat=" + maximumCameraError + ", look=" + maximumLookError
         );
      }
   }

   private record Delivery(long due, VehicleNetwork.State state) {
   }
}
