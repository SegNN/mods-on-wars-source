package ivf.forge.aircraft.client;

import ivf.forge.IvfClientConfig;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.Su25Network;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import ivf.render.PilotCameraMotion;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class Su25PilotCamera {
   private static final PilotCameraMotion MOTION = new PilotCameraMotion();
   private static Su25Entity active;
   private static long nanos;

   private Su25PilotCamera() {
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void camera(ComputeCameraAngles event) {
      Minecraft mc = Minecraft.getInstance();
      long now = System.nanoTime();
      Su25Entity e = mc.player != null
            && mc.getCameraEntity() == mc.player
            && !event.getCamera().isDetached()
            && Su25Client.inspect == null
            && mc.player.getVehicle() instanceof Su25Entity s
         ? s
         : null;
      if (e == null || e != active) {
         MOTION.reset();
         active = e;
         nanos = now;
      }

      if (e != null) {
         double dt = mc.isPaused() ? 0.0 : (now - nanos) * 1.0E-9;
         nanos = now;
         Su25Network.State sx = e.shown();
         BodyState root = e.assembly().binding().renderFrame(event.getPartialTick()).snapshot().bodies().get(e.assembly().fuselage().id());
         if (sx != null && root != null) {
            Vec3 w = root.rotation().conjugate().rotate(root.angularVelocity());
            PilotCameraMotion.Angles a = MOTION.update(dt, root.linearVelocity().length(), sx.loadFactor(), w.x(), w.y(), w.z(), sx.throttle());
            double strength = (Double)IvfClientConfig.PILOT_CAMERA_MOTION.get();
            event.setPitch((float)(event.getPitch() + a.pitch() * strength));
            event.setYaw((float)(event.getYaw() + a.yaw() * strength));
            event.setRoll((float)(event.getRoll() + a.roll() * strength));
         }
      }
   }
}
