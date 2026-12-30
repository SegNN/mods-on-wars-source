package ivf.forge.aircraft.f16.client;

import ivf.aircraft.f16.F16Armament;
import ivf.aircraft.f16.F16Definition;
import ivf.aircraft.f16.F16Points;
import ivf.aircraft.f16.F16Stores;
import ivf.aircraft.stores.StoreBallistics;
import ivf.aircraft.stores.StoreType;
import ivf.aircraft.weapons.ReleaseMode;
import ivf.aircraft.weapons.RocketFlight;
import ivf.aircraft.weapons.Terrain;
import ivf.forge.aircraft.f16.F16Entity;
import ivf.forge.aircraft.frame.AircraftEntity;
import ivf.forge.aircraft.frame.Surface;
import ivf.forge.aircraft.frame.client.CollimatorHud;
import ivf.forge.aircraft.preflight.client.PreflightClient;
import ivf.forge.aircraft.weapons.AircraftWeaponNetwork;
import ivf.forge.aircraft.weapons.client.AircraftWeaponsClient;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;

public final class F16WeaponsHud {
   private static final double TEXT = 18.0;
   private static final double SMALL = 14.0;
   private static final double K = 1.6;
   private static final double EDGE = 188.0;
   private static final double MODE_EL = -193.0;
   private static final double DLZ_AZ = 172.0;
   private static final double DLZ_BOTTOM = -168.0;
   private static final double DLZ_TOP = -86.0;
   private static final double SPAN = 10.0;
   private static final double FUNNEL_FROM = 0.15;
   private static final double FUNNEL_TO = 1.5;
   static volatile String last = "";
   public static final CollimatorHud.Layer LAYER = (sink, aircraft, partial) -> {
      if (aircraft instanceof F16Entity e) {
         AircraftWeaponNetwork.Status status = AircraftWeaponsClient.status(e.getId());
         BodyState root = sink.carrier();
         Vec3 eye = root.worldPoint(F16Definition.EYE);
         Vec3 axis = root.rotation().rotate(Vec3.Z);
         Vec3 v = root.linearVelocity();
         StoreType type = status != null && !status.selected().isEmpty() ? F16Stores.byId(status.selected()) : null;
         Vec3 lock = null;
         boolean air = false;
         if (status != null && status.lockKind() != 0) {
            lock = status.lockPoint();
            air = status.lockKind() == 3;
            Minecraft mc = Minecraft.getInstance();
            Entity target = status.lockEntity() >= 0 && mc.level != null ? mc.level.getEntity(status.lockEntity()) : null;
            if (target instanceof AircraftEntity a) {
               lock = a.trackPoint();
            } else if (target != null) {
               net.minecraft.world.phys.Vec3 c = target.getBoundingBox().getCenter();
               lock = new Vec3(c.x, c.y, c.z);
            }
         }

         F16Armament.Use use = type == null ? null : F16Armament.use(type);
         String mode;
         if (use == null) {
            mode = "GUN";
         } else {
            mode = switch (use) {
               case IR_MISSILE -> "SRM";
               case RADAR_MISSILE -> "MRM";
               case BOMB -> "CCIP";
               case GUIDED_BOMB -> "LGB";
               case DROP_TANK -> "TANK";
            };
         }

         double range = lock == null ? Double.NaN : lock.subtract(eye).length();
         switch (mode) {
            case "GUN":
               gun(sink, e, eye, axis, v, air ? range : Double.NaN);
               break;
            case "SRM":
               if (air && lock != null) {
                  target(sink, lock.subtract(eye), range, true);
               } else {
                  sink.intensity(System.currentTimeMillis() % 1000L < 700L ? 1.0 : 0.5);
                  sink.circle(0.0, 0.0, F16Armament.AIM9_SEEKER.gate() * 1000.0);
                  sink.intensity(1.0);
               }

               if (air) {
                  dlz(sink, range, 3500.0);
               }
               break;
            case "MRM":
               if (air && lock != null) {
                  target(sink, lock.subtract(eye), range, false);
                  dlz(sink, range, 8000.0);
               }
               break;
            case "CCIP":
            case "LGB":
               bombs(
                  sink,
                  e,
                  root,
                  v,
                  type,
                  status == null ? ReleaseMode.SINGLE : ReleaseMode.byId(status.mode()),
                  lock != null && !air ? lock.subtract(eye) : null
               );
         }

         sink.text(-188.0, -193.0, 18.0, mode, CollimatorHud.Align.LEFT);
         if (type != null) {
            sink.text(-188.0, -213.0, 14.0, switch (ReleaseMode.byId(status.mode())) {
               case SINGLE -> "SGL";
               case PAIR -> "PAIR";
               case SALVO -> "RIPL";
            }, CollimatorHud.Align.LEFT);
         }

         int rounds = status == null ? e.assembly().aircraft().gunRounds() : status.gunRounds();
         String counts = (type == null ? "" : F16Stores.label(type) + " " + status.count() + "  ") + "GUN " + rounds;
         sink.text(188.0, -193.0, 14.0, counts, CollimatorHud.Align.RIGHT);
         if (status != null) {
            sink.text(188.0, -211.0, 14.0, "FLR " + status.flares(), CollimatorHud.Align.RIGHT);
         }

         last = mode + (Double.isNaN(range) ? "" : f(" lock %.0f m", range)) + " " + counts + (status == null ? "" : " FLR " + status.flares());
      }
   };

   private F16WeaponsHud() {
   }

   private static String f(String pattern, double v) {
      return String.format(Locale.ROOT, pattern, v);
   }

   private static void gun(CollimatorHud.SymbolSink sink, F16Entity e, Vec3 eye, Vec3 axis, Vec3 v, double range) {
      BodyState root = sink.carrier();
      Vec3 muzzle = root.worldPoint(F16Points.GUN_MUZZLE);
      Vec3 gunAxis = root.rotation().rotate(F16Armament.GUN_AXIS);
      double[] lastL = null;
      double[] lastR = null;

      for (double t = 0.15; t <= 1.500000001; t += 0.15) {
         Vec3 p = F16Armament.round(muzzle, gunAxis, v, t);
         Vec3 d = p.subtract(eye);
         double r = d.length();
         double[] a = sink.worldAngles(d);
         double half = 5.0 / r * 1000.0;
         double[] l = new double[]{a[0] - half, a[1]};
         double[] rr = new double[]{a[0] + half, a[1]};
         if (lastL != null) {
            sink.line(lastL[0], lastL[1], l[0], l[1]);
            sink.line(lastR[0], lastR[1], rr[0], rr[1]);
         }

         lastL = l;
         lastR = rr;
      }

      double t;
      if (!Double.isNaN(range)) {
         t = F16Armament.timeOfFlight(gunAxis, v, range);
      } else {
         ClientLevel level = Minecraft.getInstance().level;
         Terrain ground = (x, z) -> level == null ? Double.NaN : Surface.top(level, x, z);
         Vec3 hit = StoreBallistics.roundImpact(muzzle, v.add(gunAxis.multiply(1030.0)), ground, 3.0, 0.05);
         t = hit == null ? 0.9 : F16Armament.timeOfFlight(gunAxis, v, hit.subtract(muzzle).length());
         range = hit == null ? Double.NaN : hit.subtract(eye).length();
      }

      Vec3 p = F16Armament.round(muzzle, gunAxis, v, t);
      double[] a = sink.worldAngles(p.subtract(eye));
      sink.circle(a[0], a[1], 12.8);
      sink.dot(a[0], a[1], 1.2);
      if (!Double.isNaN(range)) {
         sink.text(a[0] + 19.200000000000003, a[1] - 4.0, 14.0, f("%.1f", range / 1000.0), CollimatorHud.Align.LEFT);
      }
   }

   private static void target(CollimatorHud.SymbolSink sink, Vec3 direction, double range, boolean diamond) {
      double[] a = PreflightClient.insError(sink.worldAngles(direction));
      double az = a[0];
      double el = a[1];
      boolean on = Math.abs(az) < 180.0 && el < 70.0 && el > -250.0;
      if (on) {
         double s = 12.8;
         if (diamond) {
            sink.line(az, el + s, az + s, el);
            sink.line(az + s, el, az, el - s);
            sink.line(az, el - s, az - s, el);
            sink.line(az - s, el, az, el + s);
         } else {
            sink.box(az - s, el - s, az + s, el + s);
         }

         sink.text(az + s + 4.0, el - s - 2.0, 14.0, f("%.1f", range / 1000.0), CollimatorHud.Align.LEFT);
      } else {
         double n = Math.hypot(az, el);
         double ux = az / n;
         double uy = el / n;
         sink.line(0.0, 0.0, ux * 60.0, uy * 60.0);
         sink.text(
            ux * 66.0,
            uy * 66.0 - 6.0,
            14.0,
            f("%.0f", Math.toDegrees(Math.atan(n / 1000.0))),
            ux >= 0.0 ? CollimatorHud.Align.LEFT : CollimatorHud.Align.RIGHT
         );
      }
   }

   private static void dlz(CollimatorHud.SymbolSink sink, double range, double max) {
      if (!Double.isNaN(range)) {
         sink.line(172.0, -168.0, 172.0, -86.0);
         sink.line(172.0, -86.0, 166.0, -86.0);
         sink.line(172.0, -168.0, 166.0, -168.0);
         double el = -168.0 + 82.0 * Math.min(1.1, range / max);
         if (range > max) {
            sink.intensity(System.currentTimeMillis() % 500L < 333L ? 1.0 : 0.3);
         }

         sink.line(174.0, el, 182.0, el + 5.0);
         sink.line(174.0, el, 182.0, el - 5.0);
         sink.intensity(1.0);
      }
   }

   private static void bombs(CollimatorHud.SymbolSink sink, F16Entity e, BodyState root, Vec3 v, StoreType type, ReleaseMode mode, Vec3 spot) {
      List<Integer> stations = e.loadout().stations(type, mode);
      if (!stations.isEmpty()) {
         Vec3 from = root.worldPoint(e.loadout().center(stations.get(0)));
         Vec3 eye = root.worldPoint(F16Definition.EYE);
         ClientLevel level = Minecraft.getInstance().level;
         Terrain ground = (x, z) -> level == null ? Double.NaN : Surface.top(level, x, z);
         RocketFlight.Impact flight = RocketFlight.predict(F16Armament.flight(type), from, root.rotation().rotate(Vec3.Z), v, ground, 0.25);
         if (flight.point() != null) {
            double[] a = PreflightClient.insError(sink.worldAngles(flight.point().subtract(eye)));
            double[] fpm = v.length() > 3.0 ? sink.worldAngles(v.normalized()) : new double[]{0.0, 0.0};
            sink.line(fpm[0], fpm[1] - 8.0, a[0], a[1] + 9.600000000000001);
            boolean arms = flight.time() >= 2.0;
            if (!arms) {
               sink.intensity(System.currentTimeMillis() % 500L < 333L ? 1.0 : 0.3);
            }

            sink.circle(a[0], a[1], 9.600000000000001);
            sink.dot(a[0], a[1], 1.2);
            sink.intensity(1.0);
            sink.text(a[0] + 16.0, a[1] - 4.0, 14.0, f("%.1f", flight.point().subtract(eye).length() / 1000.0), CollimatorHud.Align.LEFT);
         }

         if (spot != null) {
            double[] a = sink.worldAngles(spot);
            double s = 8.0;
            sink.box(a[0] - s, a[1] - s, a[0] + s, a[1] + s);
            sink.dot(a[0], a[1], 1.0);
         }
      }
   }
}
