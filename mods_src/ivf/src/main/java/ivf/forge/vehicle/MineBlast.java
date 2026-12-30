package ivf.forge.vehicle;

import ivf.forge.ForgeGeometry;
import ivf.forge.aircraft.frame.AircraftEntity;
import ivf.humvee.HumveeDamage;
import ivf.humvee.HumveeVariant;
import ivf.humvee.PressPoint;
import ivf.humvee.VehicleCatalog;
import ivf.physics.ballistics.ArmorBallistics;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import ivf.physics.tracks.TrackedSpec;
import ivf.physics.vehicle.WheeledVehicle;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Explosion;
import net.minecraftforge.event.level.ExplosionEvent.Detonate;

public final class MineBlast {
   public static final Map<String, Double> CHARGES = new ConcurrentHashMap<>(Map.of("Tm62MEntity", 7.5, "Pmn1Entity", 0.1, "LepestokEntity", 0.04));
   private static final double TM = 7.5;
   private static final double FOOT = 1.0;
   private static final double BESIDE = 0.35;
   private static final MineBlast.Belly BIKE = new MineBlast.Belly(1.5, 60.0);
   private static final MineBlast.Belly CAR = new MineBlast.Belly(1.2, 30.0);
   private static final MineBlast.Belly BUS = new MineBlast.Belly(0.8, 16.0);
   private static final MineBlast.Belly HUMVEE = new MineBlast.Belly(0.9, 18.0);
   private static final MineBlast.Belly ARMOURED_HUMVEE = new MineBlast.Belly(0.75, 13.0);
   private static final MineBlast.Belly ARMOURED_CAR = new MineBlast.Belly(0.6, 9.0);
   private static final MineBlast.Belly TRUCK = new MineBlast.Belly(0.6, 11.0);
   private static final MineBlast.Belly SCOUT = new MineBlast.Belly(0.6, 9.0);
   private static final MineBlast.Belly CARRIER = new MineBlast.Belly(0.4, 6.0);
   private static final MineBlast.Belly MRAP = new MineBlast.Belly(0.25, 2.5);
   private static final MineBlast.Belly LIGHT_TRACKS = new MineBlast.Belly(0.35, 7.0);
   private static final MineBlast.Belly TANK = new MineBlast.Belly(0.12, 2.0);

   private MineBlast() {
   }

   public static MineBlast.Belly belly(HumveeVariant v) {
      String var1 = v.family();

      return switch (var1) {
         case "pitbike", "quad" -> BIKE;
         case "humvee" -> v.armored() ? ARMOURED_HUMVEE : HUMVEE;
         case "tigr", "scorpion" -> ARMOURED_CAR;
         case "maxxpro", "varta" -> MRAP;
         case "brdm2" -> SCOUT;
         case "btr80" -> CARRIER;
         case "m939", "ural4320", "ural4320_s60", "kamaz4350", "bm21", "himars" -> TRUCK;
         case "paz3205", "sprutb" -> BUS;
         default -> CAR;
      };
   }

   public static MineBlast.Belly belly(TrackedSpec spec) {
      return spec.mass() >= 30000.0 ? TANK : LIGHT_TRACKS;
   }

   static double strength(double kg) {
      return Math.pow(kg / 7.5, 0.6666666666666666);
   }

   static double reach(double kg) {
      return 3.2 * Math.cbrt(kg);
   }

   static double charge(Explosion explosion) {
      DamageSource source = explosion.getDamageSource();
      Entity direct = source == null ? null : source.getDirectEntity();
      if (direct == null) {
         return 0.0;
      } else {
         Double kg = CHARGES.get(direct.getClass().getSimpleName());
         return kg == null ? 0.0 : kg;
      }
   }

   static void detonate(Detonate event, Vec3 centre, double kg) {
      DamageSource source = event.getExplosion().getDamageSource();
      LinkedHashSet<Entity> met = new LinkedHashSet<>();
      Iterator<Entity> it = event.getAffectedEntities().iterator();

      while (it.hasNext()) {
         Entity e = it.next();
         if (!e.isRemoved()) {
            Entity root = e.getRootVehicle();
            if (root instanceof HumveeEntity || root instanceof Bmp2Entity) {
               it.remove();
               met.add(root);
            } else if (e instanceof AircraftEntity) {
               it.remove();
               met.add(e);
            }
         }
      }

      for (Entity vehicle : met) {
         if (!vehicle.isRemoved()) {
            if (vehicle instanceof HumveeEntity h) {
               wheeled(h, centre, kg, source);
            } else if (vehicle instanceof Bmp2Entity t) {
               tracked(t, centre, kg, source);
            } else {
               aircraft(vehicle, centre, kg, source);
            }
         }
      }
   }

   private static int over(List<PressPoint> points, Vec3 at, double kg) {
      int best = -1;
      double near = 1.0E9;
      double slack = kg < 1.0 ? 0.2 : 0.4;

      for (int i = 0; i < points.size(); i++) {
         PressPoint p = points.get(i);
         Vec3 d = at.subtract(p.centre());
         double along = Math.max(0.0, Math.abs(d.dot(p.forward())) - p.half());
         double across = Math.max(0.0, Math.abs(d.dot(p.axle())) - p.width());
         if (!(d.y() < -p.radius() - 0.8) && !(d.y() > p.radius())) {
            double far = Math.hypot(along, across);
            if (along <= p.radius() * 0.6 + slack && across <= slack && far < near) {
               near = far;
               best = i;
            }
         }
      }

      return best;
   }

   private static void wheeled(HumveeEntity vehicle, Vec3 centre, double kg, DamageSource source) {
      if (!vehicle.displayMode() && !vehicle.doomed() && !VehicleSafeZones.safe(vehicle)) {
         HumveeVariant variant = vehicle.variant();
         MineBlast.Belly belly = belly(variant);
         VehicleWorld world = VehicleWorld.get(vehicle.level());
         BodyState root = world.root(vehicle);
         WheeledVehicle car = vehicle.rig().car();
         List<WheeledVehicle.Wheel> wheels = car.wheels().stream().filter(car::attached).toList();
         int on = over(WheelContact.points(vehicle, new ArrayList<>()), centre, kg);
         Vec3 local = root.rotation().conjugate().rotate(centre.subtract(root.position()));
         Vec3 lo = variant.bodyMin();
         Vec3 hi = variant.bodyMax();
         double gap = gap(local, lo, hi);
         boolean under = on >= 0
            || local.x() > lo.x() && local.x() < hi.x() && local.z() > lo.z() && local.z() < hi.z() && local.y() < lo.y() + 0.6 && local.y() > lo.y() - 1.5;
         double share = share(vehicle, centre, kg, gap, under);
         if (!(share <= 0.0)) {
            ru.front.field.Fleet.beforeBlast(vehicle, under && kg >= 1.0);
            if(kg>=1.0)ru.front.field.Fleet.wave(vehicle,centre,kg,
               ru.front.field.physics.BlastModel.mineExposure(kg,gap,under?1:Explosion.getSeenPercent(
                  ForgeGeometry.minecraft(centre).add(0.0,0.15,0.0),vehicle),under),under,source);
            if (on >= 0 && on < wheels.size()) {
               HumveeDamage.Part part = HumveeDamage.Part.named(wheels.get(on).definition().id());
               if (part != null) {
                  Vec3 at = world.physics().state(wheels.get(on).body()).position();
                  double side = Math.signum(root.rotation().conjugate().rotate(at.subtract(root.position())).x());
                  Vec3 way = root.rotation().rotate(new Vec3(side * 0.7, 0.0, 0.0)).add(new Vec3(0.0, 1.0, 0.0)).normalized();
                  vehicle.damagePart(
                     part,
                     kg < 1.0 ? 150.0 : part.failureJoules * 1.01,
                     source,
                     new BallisticDamage.Separation(at, way, way, 1200.0 * kg),
                     ArmorBallistics.Kind.EXPLOSIVE
                  );
               }
            }

            if (!vehicle.isRemoved()) {
               boolean soft = kg >= 1.0 || VehicleCatalog.vehicleClass(variant.modelId()).equals("LIGHT");
               if (kg >= 1.0) {
                  BallisticDamage.blast(vehicle, centre, 600.0 * kg, source, 2.0 * Math.cbrt(kg));
                  if (vehicle.isRemoved()) {
                     return;
                  }

                  VehicleExplosions.mineWindows(vehicle, centre, 2.55 * Math.cbrt(kg));
                  if (vehicle.isRemoved()) {
                     return;
                  }
               }

               float hull = soft ? (float)(400.0 * belly.hull() * share) : 0.0F;
               tell("wheeled " + variant.name(), kg, on, under, gap, hull);
               crew(vehicle, centre, soft ? (variant.light() && kg < 1.0 ? 8.0 : belly.crew() * share) : 0.0, source);
               if (hull >= vehicle.hullHealth() && !variant.light()) {
                  vehicle.doom(source);
               } else if (hull > 0.0F) {
                  vehicle.applyWeaponDamage(hull, source);
               }
            }
         }
      }
   }

   private static void tracked(Bmp2Entity vehicle, Vec3 centre, double kg, DamageSource source) {
      if (!vehicle.displayMode() && !vehicle.doomed() && !VehicleSafeZones.safe(vehicle) && !(kg < 1.0)) {
         BodyState root = vehicle.hullPose();
         PressPoint run = WheelContact.run(vehicle, 1);
         double wide = run.centre().x() + run.width();
         double floor = run.centre().y() - run.radius();
         Vec3 local = root.rotation().conjugate().rotate(centre.subtract(root.position()));
         Vec3 lo = new Vec3(-wide, floor, run.centre().z() - run.half() - 0.7);
         Vec3 hi = new Vec3(wide, floor + 1.8, run.centre().z() + run.half() + 0.7);
         int on = over(WheelContact.points(vehicle, new ArrayList<>()), centre, kg);
         double gap = gap(local, lo, hi);
         boolean under = on >= 0 || gap < 0.05 && local.y() < floor + 0.6;
         double share = share(vehicle, centre, kg, gap, under);
         if (!(share <= 0.0)) {
            ru.front.field.Fleet.beforeBlast(vehicle, under);
            ru.front.field.Fleet.wave(vehicle,centre,kg,
               ru.front.field.physics.BlastModel.mineExposure(kg,gap,under?1:Explosion.getSeenPercent(
                  ForgeGeometry.minecraft(centre).add(0.0,0.15,0.0),vehicle),under),under,source);
            HitMarks.blast(vehicle, centre, 600.0 * kg);
            if (on >= 0) {
               TrackedBallistics.Module track = on == 0 ? TrackedBallistics.Module.LEFT_TRACK : TrackedBallistics.Module.RIGHT_TRACK;
               vehicle.damageModule(track, TrackedBallistics.threshold(vehicle.spec(), track) * 1.01, source);
            } else if (gap < 0.5) {
               TrackedBallistics.Module track = local.x() > 0.0 ? TrackedBallistics.Module.LEFT_TRACK : TrackedBallistics.Module.RIGHT_TRACK;
               vehicle.damageModule(track, TrackedBallistics.threshold(vehicle.spec(), track) * 0.5, source);
            }

            if (!vehicle.isRemoved()) {
               MineBlast.Belly belly = belly(vehicle.spec());
               double plate = under && on < 0 ? 1.6 : 1.0;
               float hull = (float)(vehicle.maxHull() * belly.hull() * share * plate);
               tell("tracked " + vehicle.spec().entityId(), kg, on, under, gap, hull);
               crew(vehicle, centre, belly.crew() * share * plate, source);
               if (hull >= vehicle.hullHealth()) {
                  vehicle.doom(source, 0.2);
               } else {
                  vehicle.applyHullDamage(hull, source);
               }
            }
         }
      }
   }

   private static void aircraft(Entity vehicle, Vec3 centre, double kg, DamageSource source) {
      double gap = DroneBlastWave.gap(vehicle.getBoundingBox(), ForgeGeometry.minecraft(centre));
      boolean under = over(WheelContact.points(vehicle, new ArrayList<>()), centre, kg) >= 0;
      float amount = (float)(260.0 * share(vehicle, centre, kg, gap, under));
      if (amount >= 1.0F) {
         vehicle.hurt(source, amount);
      }
   }

   private static double share(Entity vehicle, Vec3 centre, double kg, double gap, boolean under) {
      if (under) {
         return strength(kg);
      } else {
         double left = 1.0 - gap / reach(kg);
         return left <= 0.0
            ? 0.0
            : strength(kg) * 0.35 * left * left * (0.35 + 0.65 * Explosion.getSeenPercent(ForgeGeometry.minecraft(centre).add(0.0, 0.15, 0.0), vehicle));
      }
   }

   private static void crew(Entity vehicle, Vec3 centre, double full, DamageSource source) {
      if (!(full <= 0.0)) {
         for (Entity rider : List.copyOf(vehicle.getPassengers())) {
            if (rider.isAlive()) {
               double far = ForgeGeometry.physics(rider.getBoundingBox().getCenter()).subtract(centre).length();
               float hurt = (float)(full * Math.max(0.35, Math.min(1.0, 1.25 - far / 6.0)));
               if (hurt >= 0.5F) {
                  CrewProtection.hurtResolved(rider, source, hurt);
               }
            }
         }
      }
   }

   private static double gap(Vec3 p, Vec3 lo, Vec3 hi) {
      double dx = Math.max(lo.x() - p.x(), Math.max(0.0, p.x() - hi.x()));
      double dy = Math.max(lo.y() - p.y(), Math.max(0.0, p.y() - hi.y()));
      double dz = Math.max(lo.z() - p.z(), Math.max(0.0, p.z() - hi.z()));
      return Math.sqrt(dx * dx + dy * dy + dz * dz);
   }

   private static void tell(String what, double kg, int on, boolean under, double gap, float hull) {
      VehicleExplosions.applied
         .accept(
            "mine "
               + what
               + String.format(Locale.ROOT, " %.2f kg", kg)
               + (on >= 0 ? " wheel " + on : (under ? " belly" : String.format(Locale.ROOT, " gap %.2f", gap)))
               + String.format(Locale.ROOT, " hull -%.1f", hull)
         );
   }

   public record Belly(double hull, double crew) {
   }
}
