package ivf.forge.vehicle;

import ivf.humvee.KitCoverage;
import ivf.humvee.VehicleKit;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import ivf.physics.tracks.TrackedSpec;
import ivf.physics.world.PhysicsWorld;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.world.entity.Entity;
import org.slf4j.LoggerFactory;

public final class KitEffects {
   public static final double BLAST_MARGIN = 0.5;
   public static final double MIN_BLAST_FACTOR = 0.3;
   private static final Map<Entity, KitEffects.Applied> APPLIED = Collections.synchronizedMap(new WeakHashMap<>());

   private KitEffects() {
   }

   public static KitCoverage.Models models(Entity vehicle) {
      if (vehicle instanceof HumveeEntity h) {
         return new KitCoverage.Models(h.variant().model(), null, Vec3.ZERO);
      } else if (vehicle instanceof Bmp2Entity b) {
         TrackedSpec.Model m = b.spec().model();
         return new KitCoverage.Models(m.body(), m.turret(), m.bodyOffset());
      } else {
         return null;
      }
   }

   public static Vec3 ring(Entity vehicle) {
      return vehicle instanceof Bmp2Entity b ? b.spec().turret().ring() : Vec3.ZERO;
   }

   public static double[] mass(String key, int mask, KitCoverage.Models models, Vec3 ring) {
      double total = 0.0;
      Vec3 sum = Vec3.ZERO;
      Vec3 lo = null;
      Vec3 hi = null;

      for (VehicleKit kit : VehicleKit.fromMask(mask)) {
         VehicleKit.Fit fit = kit.fit(key).orElse(null);
         if (fit != null && !(fit.massKg() <= 0.0)) {
            Vec3[] at = KitCoverage.massCentre(key, kit, models, ring);
            if (at != null) {
               total += fit.massKg();
               sum = sum.add(at[0].multiply(fit.massKg()));
               Vec3 min = at[0].subtract(at[1].multiply(0.5));
               Vec3 max = at[0].add(at[1].multiply(0.5));
               lo = lo == null ? min : new Vec3(Math.min(lo.x(), min.x()), Math.min(lo.y(), min.y()), Math.min(lo.z(), min.z()));
               hi = hi == null ? max : new Vec3(Math.max(hi.x(), max.x()), Math.max(hi.y(), max.y()), Math.max(hi.z(), max.z()));
            }
         }
      }

      if (total <= 0.0) {
         return null;
      } else {
         Vec3 c = sum.multiply(1.0 / total);
         Vec3 size = hi.subtract(lo);
         return new double[]{total, c.x(), c.y(), c.z(), size.x(), size.y(), size.z()};
      }
   }

   public static void applyMass(Entity vehicle) {
      if (!vehicle.level().isClientSide && !vehicle.isRemoved() && vehicle instanceof Kitted kitted) {
         Object rig;
         BodyHandle body;
         PhysicsWorld world;
         if (vehicle instanceof HumveeEntity h) {
            rig = h.rig();
            body = h.rig().car().chassis();
            world = VehicleWorld.get(h.level()).physics();
         } else {
            if (!(vehicle instanceof Bmp2Entity b)) {
               return;
            }

            rig = b.rig();
            body = b.rig().hull();
            world = b.assembly().owner().physics();
         }

         int mask = kitted.kitMask();
         KitEffects.Applied applied = APPLIED.get(vehicle);
         VehicleCages.Layers cages = vehicle instanceof VehicleCages.Carrier carrier ? carrier.cages().layers(ring(vehicle)) : null;
         boolean panels = cages != null && cages.kg() > 0.0;
         if (applied == null || applied.rig() != rig || applied.mask() != mask || applied.cages() != cages) {
            if (applied == null && mask == 0 && !panels) {
               APPLIED.put(vehicle, new KitEffects.Applied(rig, 0, cages));
            } else {
               try {
                  if (world.faulted()) {
                     return;
                  }

                  double[] m = withPanels(mass(kitted.kitKey(), mask, models(vehicle), ring(vehicle)), panels ? cages : null);
                  boolean done = m == null
                     ? world.setExtraMass(body, 0.0, Vec3.ZERO, Vec3.ZERO)
                     : world.setExtraMass(body, m[0], new Vec3(m[1], m[2], m[3]), new Vec3(m[4], m[5], m[6]));
                  if (done) {
                     APPLIED.put(vehicle, new KitEffects.Applied(rig, mask, cages));
                  }
               } catch (RuntimeException var12) {
                  APPLIED.put(vehicle, new KitEffects.Applied(rig, mask, cages));
                  LoggerFactory.getLogger(KitEffects.class).warn("IVF kit mass of {}: {}", vehicle, var12.toString());
               }
            }
         }
      }
   }

   static double[] withPanels(double[] kits, VehicleCages.Layers cages) {
      if (cages != null && cages.kg() > 0.0) {
         Vec3 c = cages.hullCentre();
         Vec3 s = cages.hullSize();
         if (kits == null) {
            return new double[]{cages.kg(), c.x(), c.y(), c.z(), s.x(), s.y(), s.z()};
         } else {
            double total = kits[0] + cages.kg();
            double a = kits[0] / total;
            double b = cages.kg() / total;
            double[] out = new double[7];
            out[0] = total;

            for (int k = 0; k < 3; k++) {
               double cc = k == 0 ? c.x() : (k == 1 ? c.y() : c.z());
               double ss = k == 0 ? s.x() : (k == 1 ? s.y() : s.z());
               double lo = Math.min(kits[1 + k] - kits[4 + k] / 2.0, cc - ss / 2.0);
               double hi = Math.max(kits[1 + k] + kits[4 + k] / 2.0, cc + ss / 2.0);
               out[1 + k] = kits[1 + k] * a + cc * b;
               out[4 + k] = hi - lo;
            }

            return out;
         }
      } else {
         return kits;
      }
   }

   public static double massOn(Entity vehicle) {
      BodyHandle body;
      PhysicsWorld world;
      if (vehicle instanceof HumveeEntity h) {
         body = h.rig().car().chassis();
         world = VehicleWorld.get(h.level()).physics();
      } else {
         if (!(vehicle instanceof Bmp2Entity b)) {
            return 0.0;
         }

         body = b.rig().hull();
         world = b.assembly().owner().physics();
      }

      return world.extraMass(body);
   }

   public static double blastFactor(Entity vehicle, Vec3 centre) {
      if (vehicle instanceof Kitted kitted && kitted.kitMask() != 0) {
         BodyState turret = null;
         BodyState hull;
         if (vehicle instanceof HumveeEntity h) {
            hull = VehicleWorld.get(h.level()).root(h);
         } else {
            if (!(vehicle instanceof Bmp2Entity b)) {
               return 1.0;
            }

            PhysicsWorld world = b.assembly().owner().physics();
            hull = world.state(b.rig().hull());
            turret = world.state(b.rig().turret());
         }

         Vec3 target = hull.centerOfMass();
         KitCoverage.Models models = models(vehicle);
         double factor = 1.0;

         for (VehicleKit kit : VehicleKit.fromMask(kitted.kitMask())) {
            VehicleKit.Fit fit = kit.fit(kitted.kitKey()).orElse(null);
            if (fit != null && !(fit.protection().blastFactor() >= 1.0)) {
               for (KitCoverage.Box box : KitCoverage.boxes(kitted.kitKey(), kit, models)) {
                  BodyState frame = box.turret() && turret != null ? turret : hull;
                  Vec3 c = local(frame, centre);
                  Vec3 t = local(frame, target);
                  if (box.grow(0.5).contains(c) || box.crosses(c, t)) {
                     factor *= fit.protection().blastFactor();
                     break;
                  }
               }
            }
         }

         return Math.max(0.3, factor);
      } else {
         return 1.0;
      }
   }

   private static Vec3 local(BodyState frame, Vec3 world) {
      return frame.rotation().conjugate().rotate(world.subtract(frame.position()));
   }

   private record Applied(Object rig, int mask, Object cages) {
   }
}
