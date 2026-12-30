package ivf.forge.aircraft.client;

import ivf.aircraft.Su25Buffet;
import ivf.aircraft.stores.StoreCatalog;
import ivf.forge.IvfClientConfig;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.Su25Network;
import ivf.physics.body.BodyState;
import java.util.UUID;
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
public final class Su25BuffetClient {
   private static final double RISE = 0.25;
   private static final double FALL = 0.6;
   private static final double RECOIL_DECAY = 0.12;
   private static double level;
   private static double target;
   private static double gun;
   private static long lastNanos;
   private static long gunNanos;
   private static Su25Buffet.Angles last = new Su25Buffet.Angles(0.0, 0.0, 0.0);
   private static Su25Buffet.Angles lastRecoil = new Su25Buffet.Angles(0.0, 0.0, 0.0);
   private static Su25Network.State counted;
   private static double storeDrag;
   private static double mach;
   private static double stall;
   private static double damaged;

   private Su25BuffetClient() {
   }

   public static double level() {
      return level;
   }

   public static double target() {
      return target;
   }

   public static double machPart() {
      return mach;
   }

   public static double stallPart() {
      return stall;
   }

   public static double damagePart() {
      return damaged;
   }

   public static double recoilLevel() {
      return gunLevel(System.nanoTime());
   }

   public static Su25Buffet.Angles last() {
      return last;
   }

   public static Su25Buffet.Angles lastRecoil() {
      return lastRecoil;
   }

   private static double stores(Su25Network.State s) {
      if (s == counted) {
         return storeDrag;
      } else {
         double drag = 0.0;

         for (Su25Network.Station station : s.stations()) {
            if (!station.store().isEmpty() && StoreCatalog.exists(station.store())) {
               drag += Su25Buffet.drag(StoreCatalog.byId(station.store()));
            }
         }

         counted = s;
         storeDrag = drag;
         return drag;
      }
   }

   public static int[] damage(int flags) {
      int out = Integer.bitCount(flags >> 0 & 3);
      int burning = Integer.bitCount((flags >> 22 | flags >> 24) & 3);
      int parts = Integer.bitCount(flags >> 15 & 127);
      return new int[]{out, burning, parts};
   }

   private static double wanted(Su25Entity e, float partial) {
      Su25Network.State s = e.shown();
      if (s == null) {
         damaged = 0.0;
         stall = 0.0;
         mach = 0.0;
         return 0.0;
      } else {
         BodyState root = e.assembly().binding().renderFrame(partial).snapshot().bodies().get(e.assembly().fuselage().id());
         if (root == null) {
            damaged = 0.0;
            stall = 0.0;
            mach = 0.0;
            return 0.0;
         } else {
            double eas = s.indicatedAirspeed();
            mach = Su25Buffet.level(eas, root.centerOfMass().y() - 63.0, s.loadFactor(), s.airbrake(), stores(s));
            stall = Su25Buffet.stallLevel(s.angleOfAttack(), Su25Buffet.configuration(s.surface("w4"), s.slat()), eas);
            int[] d = damage(e.damageFlags());
            damaged = Su25Buffet.damageLevel(d[0], d[1], d[2], eas);
            return Su25Buffet.combine(mach, stall, damaged);
         }
      }
   }

   public static void recoil(UUID vehicle, double level) {
      push(vehicle, level, false);
   }

   public static void kick(UUID vehicle, double level) {
      push(vehicle, level, true);
   }

   private static void push(UUID vehicle, double level, boolean add) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && mc.player.getVehicle() instanceof Su25Entity e && e.getUUID().equals(vehicle)) {
         long now = System.nanoTime();
         double current = gunLevel(now);
         gun = Math.min(1.0, add ? current + level : Math.max(current, level));
         gunNanos = now;
      }
   }

   private static double gunLevel(long now) {
      return gun <= 0.0 ? 0.0 : gun * Math.exp(-(now - gunNanos) * 1.0E-9 / 0.12);
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void camera(ComputeCameraAngles event) {
      Minecraft mc = Minecraft.getInstance();
      long now = System.nanoTime();
      double dt = lastNanos == 0L ? 0.0 : Math.max(0.0, Math.min(0.1, (now - lastNanos) / 1.0E9));
      lastNanos = now;
      Su25Entity seat = mc.player != null && !mc.isPaused() && !event.getCamera().isDetached() && Su25Client.inspect == null
         ? (mc.player.getVehicle() instanceof Su25Entity e ? e : null)
         : null;
      if (seat == null) {
         gun = 0.0;
         target = 0.0;
         level = 0.0;
         damaged = 0.0;
         stall = 0.0;
         mach = 0.0;
         last = lastRecoil = new Su25Buffet.Angles(0.0, 0.0, 0.0);
      } else {
         target = wanted(seat, (float)event.getPartialTick());
         level = level + (target - level) * (1.0 - Math.exp(-dt / (target > level ? 0.25 : 0.6)));
         if (level < 0.003 && target == 0.0) {
            level = 0.0;
         }

         double recoil = gunLevel(now) * (Double)IvfClientConfig.WEAPON_SHAKE.get();
         if (recoil < 0.005) {
            recoil = 0.0;
         }

         last = level <= 0.0 ? new Su25Buffet.Angles(0.0, 0.0, 0.0) : Su25Buffet.shake(now * 1.0E-9, level);
         lastRecoil = recoil <= 0.0 ? new Su25Buffet.Angles(0.0, 0.0, 0.0) : Su25Buffet.recoil(now * 1.0E-9, recoil);
         if (!(level <= 0.0) || !(recoil <= 0.0)) {
            event.setPitch((float)(event.getPitch() + last.pitch() + lastRecoil.pitch()));
            event.setYaw((float)(event.getYaw() + last.yaw() + lastRecoil.yaw()));
            event.setRoll((float)(event.getRoll() + last.roll() + lastRecoil.roll()));
         }
      }
   }
}
