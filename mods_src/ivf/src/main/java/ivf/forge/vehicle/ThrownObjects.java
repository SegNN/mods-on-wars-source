package ivf.forge.vehicle;

import ivf.humvee.HumveePicker;
import ivf.physics.ballistics.ArmorBallistics;
import ivf.physics.math.Vec3;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;

public final class ThrownObjects {
   static final float FRAGMENT_POINTS = 1.6F;
   static final float BURST_HULL = 120.0F;
   private static final int BURST_TICKS = 20;
   static final double GRENADE_HULL = 24.0;
   static final double GRENADE_REACH = 2.5;
   private static final Map<HumveeEntity, ThrownObjects.Burst> BURSTS = new WeakHashMap<>();
   private static final double INSIDE = 4.0;

   private ThrownObjects() {
   }

   public static double[] hull(Entity vehicle, Vec3 from, Vec3 to) {
      if (vehicle != null && !vehicle.isRemoved() && !(to.subtract(from).lengthSquared() < 1.0E-12)) {
         if (vehicle instanceof HumveeEntity h) {
            for (HumveePicker.BallisticHit hit : wheeled(h, from, to)) {
               if ((!hit.internal() || hit.kit())
                  && (
                     VehicleGlass.window(h, hit)
                        ? !h.damageState().glass().out(hit.glassPane())
                        : hit.material() != ArmorBallistics.Material.GLASS || !(hit.thicknessMm() <= 0.0)
                  )) {
                  return answer(hit.fraction(), hit.point(), hit.normal(), hit.material() == ArmorBallistics.Material.GLASS);
               }
            }
         }

         if (vehicle instanceof Bmp2Entity b) {
            Iterator var7 = tracked(b, from, to).iterator();
            if (var7.hasNext()) {
               TrackedBallistics.Hit hitx = (TrackedBallistics.Hit)var7.next();
               return answer(hitx.fraction(), hitx.point(), hitx.normal(), false);
            }
         }

         return null;
      } else {
         return null;
      }
   }

   private static double[] answer(double fraction, Vec3 p, Vec3 n, boolean glass) {
      return new double[]{fraction, p.x(), p.y(), p.z(), n.x(), n.y(), n.z(), glass ? 1.0 : 0.0};
   }

   private static List<HumveePicker.BallisticHit> wheeled(HumveeEntity h, Vec3 from, Vec3 to) {
      return VehicleWorld.get(h.level())
         .ballistic(h, from, to)
         .stream()
         .filter(l -> !l.startedInside() && l.fraction() < 1.0)
         .sorted(Comparator.comparingDouble(HumveePicker.BallisticHit::fraction))
         .toList();
   }

   private static List<TrackedBallistics.Hit> tracked(Bmp2Entity b, Vec3 from, Vec3 to) {
      return b.assembly()
         .ballistics()
         .cast(from, to)
         .stream()
         .filter(l -> !l.startedInside() && l.fraction() < 1.0 && l.module() != TrackedBallistics.Module.AMMO && l.module() != TrackedBallistics.Module.ENGINE)
         .toList();
   }

   static float ofBurst(HumveeEntity vehicle, float hull) {
      if (!(hull > 0.0F)) {
         return 0.0F;
      } else {
         long now = vehicle.level().getGameTime();
         ThrownObjects.Burst b = BURSTS.get(vehicle);
         if (b == null || now - b.from() > 20L || now < b.from()) {
            b = new ThrownObjects.Burst(now, 0.0F);
         }

         float take = Math.min(hull, Math.max(0.0F, 120.0F - b.taken()));
         BURSTS.put(vehicle, new ThrownObjects.Burst(b.from(), b.taken() + take));
         return take;
      }
   }

   static double grenadeHull(DamageSource source, double charge, double gap) {
      return !VehicleExplosions.droneBlast(source) && !(charge > 1.3) && !(gap >= 2.5) ? 24.0 * (1.0 - Math.max(0.0, gap) / 2.5) : 0.0;
   }

   public static double[] motion(Entity vehicle, Vec3 at) {
      Vec3 v;
      if (vehicle instanceof HumveeEntity h && !h.isRemoved()) {
         v = VehicleWorld.get(h.level()).root(h).pointVelocity(at);
      } else {
         if (!(vehicle instanceof Bmp2Entity b) || b.isRemoved()) {
            return null;
         }

         v = b.assembly().owner().physics().state(b.rig().hull()).pointVelocity(at);
      }

      return new double[]{v.x() / 20.0, v.y() / 20.0, v.z() / 20.0};
   }

   public static double fragment(Entity vehicle, DamageSource source, float amount, Vec3 from, Vec3 step, boolean strike) {
      double length = step.length();
      if (vehicle != null && !vehicle.isRemoved() && length > 1.0E-6 && amount > 0.0F) {
         Vec3 direction = step.multiply(1.0 / length);
         double reach = length + 4.0;
         Vec3 end = from.add(direction.multiply(reach));
         List<CrewHits.Rider> riders = CrewHits.onLine(vehicle, from, end, null);
         double man = riders.isEmpty() ? 2.0 : riders.get(0).fraction();
         if (vehicle instanceof HumveeEntity h) {
            List<HumveePicker.BallisticHit> layers = wheeled(h, from, end);
            double skin = 2.0;

            for (HumveePicker.BallisticHit l : layers) {
               if (!l.internal() || l.kit()) {
                  skin = l.fraction();
                  break;
               }
            }

            double met = Math.min(skin, man) * reach;
            if (met > length) {
               return -1.0;
            } else if (strike && !h.displayMode() && !VehicleSafeZones.safe(h)) {
               ready(riders);
               MountedWeapons.fragment(h, source, amount * 1.6F, layers, from, end, direction);
               return met / length;
            } else {
               return met / length;
            }
         } else if (vehicle instanceof Bmp2Entity b) {
            List<TrackedBallistics.Hit> layers = tracked(b, from, end);
            double skin = layers.isEmpty() ? 2.0 : layers.get(0).fraction();
            double met = Math.min(skin, man) * reach;
            if (met > length) {
               return -1.0;
            } else if (strike && !b.displayMode() && !VehicleSafeZones.safe(b)) {
               if (man < skin) {
                  ready(riders);
                  CrewHits.hit(riders.get(0).entity(), source, amount);
               } else {
                  MountedWeapons.fragment(b, layers.get(0), amount * 1.6F, direction);
               }

               return met / length;
            } else {
               return met / length;
            }
         } else {
            return -1.0;
         }
      } else {
         return -1.0;
      }
   }

   private static void ready(List<CrewHits.Rider> riders) {
      for (CrewHits.Rider r : riders) {
         r.entity().invulnerableTime = 0;
      }
   }

   private record Burst(long from, float taken) {
   }
}
