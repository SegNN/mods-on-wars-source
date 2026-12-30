package ivf.aircraft;

import ivf.aircraft.stores.BombFuze;
import ivf.aircraft.stores.StoreAerodynamics;
import ivf.aircraft.stores.StoreBallistics;
import ivf.aircraft.stores.StoreType;
import ivf.aircraft.stores.Su25Armament;
import ivf.aircraft.weapons.ReleaseMode;
import ivf.aircraft.weapons.Rocket;
import ivf.aircraft.weapons.RocketFlight;
import ivf.aircraft.weapons.Terrain;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.util.List;

public final class Su25Sight {
   public static final double GUN_TIME = 3.0;
   public static final double GUN_FALLBACK = 1.2;
   public static final double FALL_TIME = 60.0;
   public static final double FALL_SAMPLE = 0.25;
   public static final int FALL_POINTS = 48;

   private Su25Sight() {
   }

   public static double[] angles(Vec3 eye, Quat attitude, Vec3 point) {
      Vec3 d = attitude.conjugate().rotate(point.subtract(eye));
      return new double[]{Math.atan2(-d.x(), d.z()) * 1000.0, Math.atan2(d.y(), Math.hypot(d.x(), d.z())) * 1000.0};
   }

   public static Su25SightPicture picture(Su25Sight.Input in) {
      Vec3 axis = in.attitude().rotate(Vec3.Z);
      StoreType type = in.selected();
      Su25Armament.Use use = type == null ? null : Su25Armament.use(type);
      Su25SightPicture.Mode var10000;
      if (use == null) {
         var10000 = Su25SightPicture.Mode.GUN;
      } else {
         switch (use) {
            case BOMB:
            case GUIDED_BOMB:
               var10000 = Su25SightPicture.Mode.BOMB;
               break;
            case ROCKET:
               var10000 = Su25SightPicture.Mode.ROCKET;
               break;
            case GUN_POD:
               var10000 = Su25SightPicture.Mode.GUN_POD;
               break;
            case GUIDED_GROUND:
               var10000 = Su25SightPicture.Mode.GUIDED_GROUND;
               break;
            case GUIDED_AIR:
               var10000 = Su25SightPicture.Mode.GUIDED_AIR;
               break;
            case DROP_TANK:
               var10000 = Su25SightPicture.Mode.GUN;
               break;
            default:
               throw new IncompatibleClassChangeError();
         }
      }

      Su25SightPicture.Mode mode = var10000;
      boolean pods = mode == Su25SightPicture.Mode.GUN_POD && in.storePoint() != null;
      Vec3 muzzle = pods ? in.storePoint() : in.muzzle();
      Vec3 shot = in.velocity().add(axis.multiply(pods ? 715.0 : 870.0));
      Vec3 gunPoint = StoreBallistics.roundImpact(muzzle, shot, in.ground(), 3.0, 0.05);
      double gunRange = gunPoint == null ? Double.NaN : gunPoint.subtract(in.eye()).length();
      if (gunPoint == null) {
         gunPoint = StoreBallistics.round(muzzle, shot, 1.2);
      }

      double[] gun = angles(in.eye(), in.attitude(), gunPoint);
      double ia = Double.NaN;
      double ie = Double.NaN;
      double ir = Double.NaN;
      double it = Double.NaN;
      double[] line = new double[0];
      boolean arms = true;
      if (in.storePoint() != null && (mode == Su25SightPicture.Mode.BOMB || mode == Su25SightPicture.Mode.ROCKET)) {
         Vec3 impact = null;
         double time = Double.NaN;
         List<Vec3> path = List.of();
         if (mode != Su25SightPicture.Mode.BOMB) {
            Rocket rocket = Su25Armament.rocket(type);
            if (rocket != null) {
               RocketFlight.Impact flight = RocketFlight.predict(rocket, in.storePoint(), axis, in.velocity(), in.ground(), 0.1);
               impact = flight.point();
               time = flight.time();
               path = flight.path();
            }
         } else {
            Vec3 v = in.velocity().add(in.attitude().rotate(Vec3.Y).multiply(-1.5));
            StoreBallistics.Fall fall = StoreBallistics.fall(type, Math.max(1.0, in.storeMass()), in.storePoint(), v, in.air(), in.ground(), 60.0, 0.25);
            impact = fall.impact();
            time = fall.time();
            path = fall.path();
            arms = !fall.lands() || fall.time() >= 2.0;
         }

         if (impact != null) {
            double[] a = angles(in.eye(), in.attitude(), impact);
            ia = a[0];
            ie = a[1];
            ir = impact.subtract(in.eye()).length();
            it = time;
            int n = Math.min(48, path.size());
            line = new double[2 * n];

            for (int i = 0; i < n; i++) {
               Vec3 p = path.get(n == path.size() ? i : (int)Math.round(i * (path.size() - 1.0) / (n - 1)));
               double[] b = angles(in.eye(), in.attitude(), p);
               line[2 * i] = b[0];
               line[2 * i + 1] = b[1];
            }
         }
      }

      double la = Double.NaN;
      double le = Double.NaN;
      double lr = Double.NaN;
      if (in.lockPoint() != null) {
         double[] a = angles(in.eye(), in.attitude(), in.lockPoint());
         la = a[0];
         le = a[1];
         lr = in.lockPoint().subtract(in.eye()).length();
      }

      Su25SightPicture.Lock lock = in.lock() == null ? Su25SightPicture.Lock.NONE : in.lock();
      if (mode == Su25SightPicture.Mode.GUIDED_AIR && lock == Su25SightPicture.Lock.NONE) {
         lock = Su25SightPicture.Lock.SEARCH;
      }

      double search = mode == Su25SightPicture.Mode.GUIDED_AIR ? Su25Armament.AIR_LOCK_CONE * 1000.0 : Double.NaN;
      return new Su25SightPicture(
         mode,
         gun[0],
         gun[1],
         gunRange,
         ia,
         ie,
         ir,
         it,
         line,
         la,
         le,
         lr,
         lock,
         search,
         type == null ? "" : Su25Armament.label(type),
         in.count(),
         in.releaseMode() == null ? ReleaseMode.PAIR : in.releaseMode(),
         in.fuze() == null ? BombFuze.Setting.INSTANT : in.fuze(),
         arms,
         in.gunRounds(),
         in.flares()
      );
   }

   public record Input(
      Vec3 eye,
      Quat attitude,
      Vec3 velocity,
      Vec3 muzzle,
      Terrain ground,
      StoreAerodynamics.Air air,
      StoreType selected,
      Vec3 storePoint,
      double storeMass,
      int count,
      ReleaseMode releaseMode,
      BombFuze.Setting fuze,
      int gunRounds,
      int flares,
      Vec3 lockPoint,
      Su25SightPicture.Lock lock
   ) {
   }
}
