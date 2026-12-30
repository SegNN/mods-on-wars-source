package ivf.forge.aircraft.frame.client;

import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.platform.InputConstants.Type;
import ivf.aircraft.frame.Collimator;
import ivf.forge.aircraft.frame.AircraftEntity;
import ivf.forge.client.SeatKeyMapping;
import ivf.physics.math.Vec3;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.InputEvent.MouseScrollingEvent;
import net.minecraftforge.client.event.ViewportEvent.ComputeFov;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class CollimatorZoom {
   public static final KeyMapping ZOOM = new SeatKeyMapping(
      "key.ivf_aircraft.sight_zoom", AircraftClient.SHARED, Type.KEYSYM, 90, "key.categories.ivf_aircraft"
   );
   private static final int TAP = 5;
   private static final double EASE = 0.16;
   public static final double FILL = 0.85;
   private static final double TIGHT_YAW = 8.0;
   private static final double TIGHT_PITCH = 6.0;
   public static final double STEP = 0.25;
   private static double level;
   private static double before;
   private static int held;
   private static int aircraft = -1;
   private static double travel;
   private static long nanos;
   private static double normalFov = 70.0;
   private static double fov = 70.0;

   private CollimatorZoom() {
   }

   private static AircraftEntity seated(Minecraft mc) {
      return mc.player != null
            && mc.player.getVehicle() instanceof AircraftEntity e
            && e.crewStation(mc.player) >= 0
            && (e.definition().collimator() != null || e.definition().helmetDisplay())
            && mc.options.getCameraType().isFirstPerson()
         ? e
         : null;
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         AircraftEntity e = seated(mc);

         while (ZOOM.consumeClick()) {
         }

         if (e == null || e.getId() != aircraft) {
            level = 0.0;
            held = 0;
            travel = 0.0;
            aircraft = e == null ? -1 : e.getId();
            if (e == null) {
               return;
            }
         }

         boolean down = mc.screen == null && ZOOM.isDown();
         if (down) {
            if (held == 0) {
               before = level;
               level = 1.0;
            }

            held++;
         } else if (held > 0) {
            level = held <= 5 ? (before > 0.0 ? 0 : 1) : before;
            held = 0;
         }
      }
   }

   @SubscribeEvent
   public static void frame(RenderTickEvent event) {
      if (event.phase == Phase.START) {
         Minecraft mc = Minecraft.getInstance();
         long now = System.nanoTime();
         double dt = nanos != 0L && !mc.isPaused() ? Math.min(0.1, (now - nanos) / 1.0E9) : 0.0;
         nanos = now;
         double goal = seated(mc) != null ? level : 0.0;
         travel = travel + (goal - travel) * -Math.expm1(-dt / 0.16);
         if (Math.abs(travel - goal) < 0.001) {
            travel = goal;
         }
      }
   }

   public static double amount() {
      return travel * travel * (3.0 - 2.0 * travel);
   }

   public static boolean zoomed() {
      return level > 0.0;
   }

   public static double level() {
      return level;
   }

   public static void set(boolean on) {
      level = on ? 1.0 : 0.0;
      held = 0;
   }

   @SubscribeEvent
   public static void wheel(MouseScrollingEvent event) {
      Minecraft mc = Minecraft.getInstance();
      if (!event.isCanceled() && event.getScrollDelta() != 0.0 && mc.screen == null && seated(mc) != null) {
         level = Math.max(0.0, Math.min(1.0, Math.rint((level + Math.signum(event.getScrollDelta()) * 0.25) / 0.25) * 0.25));
         held = 0;
         event.setCanceled(true);
      }
   }

   private static Collimator sight(AircraftEntity e) {
      return e == null ? null : e.definition().collimator();
   }

   public static Vec3 eye(AircraftEntity e, double yaw, double pitch, Vec3 seated) {
      Collimator c = sight(e);
      return c == null ? seated : c.eye(yaw, pitch, amount());
   }

   public static float[] limit(AircraftEntity e, float yaw, float pitch) {
      Collimator c = sight(e);
      double k = amount();
      if (c != null && !(k <= 0.0)) {
         double[] middle = c.lookAtGlass(c.designEye());
         double wy = 180.0 + -172.0 * k;
         double wp = 90.0 + -84.0 * k;
         return new float[]{
            (float)Math.max(middle[0] - wy, Math.min(middle[0] + wy, (double)yaw)), (float)Math.max(middle[1] - wp, Math.min(middle[1] + wp, (double)pitch))
         };
      } else {
         return new float[]{yaw, pitch};
      }
   }

   public static double fieldOfView() {
      return fov;
   }

   public static double sensitivity() {
      return amount() <= 0.0 ? 1.0 : Math.tan(Math.toRadians(fov) / 2.0) / Math.tan(Math.toRadians(normalFov) / 2.0);
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void fov(ComputeFov event) {
      if (event.usedConfiguredFov()) {
         Minecraft mc = Minecraft.getInstance();
         AircraftEntity e = seated(mc);
         normalFov = event.getFOV();
         fov = normalFov;
         double k = amount();
         if (e != null && !(k <= 0.0) && !event.getCamera().isDetached()) {
            Window w = mc.getWindow();
            double aspect = w.getHeight() == 0 ? 1.7777777777777777 : (double)w.getWidth() / w.getHeight();
            Collimator glass = sight(e);
            double narrow = glass == null ? 30.0 : glass.fillFov(0.85, aspect);
            fov = normalFov + (Math.min(normalFov, narrow) - normalFov) * k;
            event.setFOV(fov);
         }
      }
   }

   static {
      CockpitKeyGuard.register(a -> a.definition().collimator() != null || a.definition().helmetDisplay(), new CockpitKeyGuard.Exceptions() {
         @Override
         public boolean usesWheel(AircraftEntity a) {
            return CollimatorZoom.seated(Minecraft.getInstance()) == a;
         }
      });
   }

   @EventBusSubscriber(
      modid = "ivf",
      value = {Dist.CLIENT},
      bus = Bus.MOD
   )
   static final class CollimatorSetup {
      @SubscribeEvent
      public static void keys(RegisterKeyMappingsEvent event) {
         event.register(CollimatorZoom.ZOOM);
      }
   }
}
