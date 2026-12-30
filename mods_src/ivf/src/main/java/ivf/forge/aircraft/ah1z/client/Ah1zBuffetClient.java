package ivf.forge.aircraft.ah1z.client;

import ivf.aircraft.helictl.HelicopterInstruments;
import ivf.aircraft.helictl.HelicopterVibration;
import ivf.forge.aircraft.ah1z.Ah1zEntity;
import ivf.forge.aircraft.helictl.client.HelicopterClient;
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
public final class Ah1zBuffetClient {
   private static final double RATED_HZ = 5.0;
   private static final double RISE = 0.25;
   private static final double FALL = 0.6;
   private static double tonal;
   private static double stall;
   private static double vortex;
   private static double hz = 5.0;
   private static double asked;
   private static long lastNanos;
   private static HelicopterVibration.Angles last = new HelicopterVibration.Angles(0.0, 0.0, 0.0);

   private Ah1zBuffetClient() {
   }

   public static double level() {
      return new HelicopterVibration.Parts(tonal, stall, vortex).level();
   }

   public static HelicopterVibration.Parts parts() {
      return new HelicopterVibration.Parts(tonal, stall, vortex);
   }

   public static double asked() {
      return asked;
   }

   public static HelicopterVibration.Angles last() {
      return last;
   }

   private static double ease(double now, double want, double dt) {
      return now + (want - now) * (1.0 - Math.exp(-dt / (want > now ? 0.25 : 0.6)));
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void camera(ComputeCameraAngles event) {
      Minecraft mc = Minecraft.getInstance();
      long now = System.nanoTime();
      double dt = lastNanos == 0L ? 0.0 : Math.max(0.0, Math.min(0.1, (now - lastNanos) / 1.0E9));
      lastNanos = now;
      Ah1zEntity e = mc.player != null && !mc.isPaused() && !event.getCamera().isDetached() && Ah1zClient.inspect == null && !Ah1zTssClient.viewing()
         ? Ah1zClient.ridden()
         : null;
      HelicopterInstruments i = e == null ? null : HelicopterClient.instruments(e);
      if (i == null) {
         asked = 0.0;
         vortex = 0.0;
         stall = 0.0;
         tonal = 0.0;
         last = new HelicopterVibration.Angles(0.0, 0.0, 0.0);
      } else {
         HelicopterVibration.Parts want = HelicopterVibration.parts(i);
         asked = want.level();
         tonal = ease(tonal, want.tonal(), dt);
         stall = ease(stall, want.stall(), dt);
         vortex = ease(vortex, want.vortex(), dt);
         hz = 5.0 * Math.max(0.0F, i.rotorRpm()) / 100.0;
         if (tonal < 0.003 && want.tonal() == 0.0) {
            tonal = 0.0;
         }

         if (stall < 0.003 && want.stall() == 0.0) {
            stall = 0.0;
         }

         if (vortex < 0.003 && want.vortex() == 0.0) {
            vortex = 0.0;
         }

         HelicopterVibration.Parts parts = parts();
         if (parts.level() <= 0.0) {
            last = new HelicopterVibration.Angles(0.0, 0.0, 0.0);
         } else {
            last = HelicopterVibration.shake(now * 1.0E-9, parts, hz);
            event.setPitch((float)(event.getPitch() + last.pitch()));
            event.setYaw((float)(event.getYaw() + last.yaw()));
            event.setRoll((float)(event.getRoll() + last.roll()));
         }
      }
   }
}
