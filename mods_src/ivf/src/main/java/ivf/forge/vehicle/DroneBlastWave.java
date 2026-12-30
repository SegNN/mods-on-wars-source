package ivf.forge.vehicle;

import ivf.forge.ForgeGeometry;
import ivf.humvee.HumveeDamage;
import ivf.humvee.HumveeInspectionLayout;
import ivf.humvee.HumveeRig;
import ivf.humvee.HumveeVariant;
import ivf.humvee.ModuleRules;
import ivf.humvee.VehicleArmor;
import ivf.physics.ballistics.ArmorBallistics;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import ivf.physics.tracks.Bmp2Rig;
import ivf.physics.vehicle.WheeledVehicle;
import ivf.physics.world.PhysicsWorld;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.phys.AABB;

public final class DroneBlastWave {
   public static final DroneBlastWave.Wave FPV = new DroneBlastWave.Wave(2.0, 8.0, 2.2, 2500.0, 5000.0);
   public static final DroneBlastWave.Wave SHAHED = new DroneBlastWave.Wave(3.0, 26.0, 8.0, 30000.0, 60000.0);
   public static final DroneBlastWave.Wave GERAN = new DroneBlastWave.Wave(4.0, 32.0, 10.0, 40000.0, 80000.0);
   public static final DroneBlastWave.Wave FLAMINGO = new DroneBlastWave.Wave(10.0, 60.0, 24.0, 130000.0, 300000.0);
   public static final Map<String, DroneBlastWave.Wave> WAVES = new ConcurrentHashMap<>(
      Map.of("FpvDroneEntity", FPV, "ShahedDroneEntity", SHAHED, "Shahed238DroneEntity", SHAHED, "Geran5Entity", GERAN, "Fp5FlamingoEntity", FLAMINGO)
   );
   public static final int DOOM_TICKS = 45;
   static final double CAR = 1.5;
   static final double ARMOURED = 1.1;
   static final double LIGHT_TRACKS = 1.0;
   static final double TANK = 0.7;
   static final double TANK_MASS = 30000.0;
   private static final double ROUND_COVER = 0.35;
   private static final double MAX_SHOVE = 6.0;
   private static final boolean SHOVE = Boolean.getBoolean("ivf.blastShove");

   private DroneBlastWave() {
   }

   public static DroneBlastWave.Wave wave(DamageSource source) {
      Entity direct = source == null ? null : source.getDirectEntity();
      return direct != null && VehicleExplosions.droneBlast(source) ? WAVES.get(direct.getClass().getSimpleName()) : null;
   }

   public static double fpvKills(Entity vehicle) {
      if (vehicle instanceof Bmp2Entity t) {
         return t.spec().mass() >= 30000.0 ? 2.9 : 1.9;
      } else if (vehicle instanceof HumveeEntity h) {
         return heavy(h.variant()) ? 1.9 : 0.95;
      } else {
         return 1.9;
      }
   }

   private static boolean heavy(HumveeVariant v) {
      return ModuleRules.enclosedTurret(v) || v.modelId().startsWith("maxxpro") || v.armored() && v.curbMass() > 7000.0;
   }

   static double gap(AABB box, net.minecraft.world.phys.Vec3 p) {
      return Math.sqrt(box.distanceToSqr(p));
   }

   static double share(DroneBlastWave.Wave wave, double gap, double top) {
      if (gap <= wave.full()) {
         return 1.5;
      } else if (gap >= wave.reach()) {
         return 0.0;
      } else {
         double left = (wave.reach() - gap) / (wave.reach() - wave.full());
         return top * left * left;
      }
   }

   private static double cover(Entity vehicle, Vec3 centre) {
      return 0.35 + 0.65 * Explosion.getSeenPercent(ForgeGeometry.minecraft(centre), vehicle);
   }

   static boolean strike(HumveeEntity v, Vec3 centre, DamageSource source, double fpvPoints) {
      DroneBlastWave.Wave wave = wave(source);
      if (wave == null) {
         return false;
      } else {
         double gap = gap(v.getBoundingBox(), ForgeGeometry.minecraft(centre));
         double open = cover(v, centre);
         double caught = KitGuard.drone(v, source);
         double points = wave == FPV
            ? fpvPoints * VehicleArmor.hullScale(v.variant())
            : 400.0 * share(wave, gap, heavy(v.variant()) ? 1.1 : 1.5) * (gap <= wave.full() ? 1.0 : open);
         boolean dead = points >= v.hullHealth();
         if (gap < wave.reach()) {
            tear(v, centre, wave, dead, open * caught, source);
            if (v.isRemoved()) {
               return true;
            }

            shove(v, VehicleWorld.get(v.level()).physics(), v.rig().car().chassis(), v.variant().curbMass(), centre, wave, gap, open * caught);
         }

         if (VehicleExplosions.applied != null) {
            VehicleExplosions.applied
               .accept("wave " + v.variant().name() + " gap " + String.format(Locale.ROOT, "%.1f hull -%.1f%s", gap, points, dead ? " dead" : ""));
         }

         if (points > 0.0) {
            if (dead && !v.variant().light()) {
               v.doom(source);
            } else {
               v.applyWeaponDamage((float)points, source);
            }
         }

         if (wave != FPV && gap <= wave.full() && !dead) {
            KitGuard.strip(v);
         }

         return true;
      }
   }

   static boolean strike(Bmp2Entity v, Vec3 centre, DamageSource source, double fpvPoints) {
      DroneBlastWave.Wave wave = wave(source);
      if (wave == null) {
         return false;
      } else {
         boolean tank = v.spec().mass() >= 30000.0;
         double gap = gap(v.getBoundingBox(), ForgeGeometry.minecraft(centre));
         double open = cover(v, centre);
         double caught = KitGuard.drone(v, source);
         double points = wave == FPV ? fpvPoints * v.hullScale() : v.maxHull() * share(wave, gap, tank ? 0.7 : 1.0) * (gap <= wave.full() ? 1.0 : open);
         boolean dead = points >= v.hullHealth();
         if (gap < wave.reach()) {
            tear(v, centre, wave, dead, open * caught, tank, source);
            if (v.isRemoved()) {
               return true;
            }

            shove(v, v.assembly().owner().physics(), v.rig().hull(), v.spec().mass(), centre, wave, gap, open * caught);
         }

         if (VehicleExplosions.applied != null) {
            VehicleExplosions.applied
               .accept("wave " + v.spec().entityId() + " gap " + String.format(Locale.ROOT, "%.1f hull -%.1f%s", gap, points, dead ? " dead" : ""));
         }

         if (points > 0.0) {
            if (dead) {
               v.doom(source, wave == FPV ? 0.5 : 1.0);
            } else {
               v.applyHullDamage((float)points, source);
            }
         }

         if (wave != FPV && gap <= wave.full() && !dead) {
            KitGuard.strip(v);
         }

         return true;
      }
   }

   public static float aircraft(Entity aircraft, DamageSource source, float amount, double hull) {
      DroneBlastWave.Wave wave = wave(source);
      if (wave != null && amount > 0.0F) {
         double gap = gap(aircraft.getBoundingBox(), source.getDirectEntity().position());
         double left = gap <= wave.full() ? 1.0 : (gap >= wave.reach() ? 0.0 : (wave.reach() - gap) / (wave.reach() - wave.full()));
         return (float)Math.max((double)amount, hull * (wave == FPV ? 0.7 : 1.5) * left * left);
      } else {
         return amount;
      }
   }

   private static boolean torn(Entity vehicle, double distance, DroneBlastWave.Wave wave, double strength) {
      double chance = (2.0 - distance / wave.tear()) * strength;
      return distance < 2.0 * wave.tear() && (distance <= wave.tear() && strength > 0.999 || ModuleHits.roll(vehicle) < chance);
   }

   private static void tear(HumveeEntity v, Vec3 centre, DroneBlastWave.Wave wave, boolean dead, double strength, DamageSource source) {
      VehicleWorld manager = VehicleWorld.get(v.level());
      HumveeRig rig = v.rig();
      BodyState root = manager.root(v);
      Vec3 middle = root.centerOfMass();
      RandomSource random = v.level().random;
      EnumMap<HumveeDamage.Part, Vec3> points = new EnumMap<>(HumveeDamage.Part.class);

      for (WheeledVehicle.Wheel wheel : rig.car().wheels()) {
         if (rig.car().attached(wheel)) {
            HumveeDamage.Part part = HumveeDamage.Part.named(wheel.definition().id());
            if (part != null) {
               points.put(part, manager.physics().state(wheel.body()).position());
            }
         }
      }

      for (HumveeRig.Door door : rig.doors()) {
         if (!rig.detached(door.spec().mesh())) {
            HumveeDamage.Part part = HumveeDamage.Part.named(door.spec().mesh());
            if (part != null) {
               points.put(part, manager.physics().state(door.body()).centerOfMass());
            }
         }
      }

      for (HumveeInspectionLayout.Module module : HumveeInspectionLayout.modules(v.variant())) {
         if (module.part() == HumveeDamage.Part.ENGINE || module.part() == HumveeDamage.Part.TRANSMISSION) {
            points.put(module.part(), root.worldPoint(module.center()));
         }
      }

      if (v.variant().armed()) {
         points.put(HumveeDamage.Part.TURRET, root.worldPoint(v.variant().weaponMount()));
         points.put(HumveeDamage.Part.GUN, root.worldPoint(v.variant().weaponMount().add(new Vec3(0.0, 0.5, 0.0))));
      }

      boolean bolted = ModuleRules.enclosedTurret(v.variant());

      for (Entry<HumveeDamage.Part, Vec3> item : points.entrySet()) {
         HumveeDamage.Part part = item.getKey();
         if (!v.damageState().broken(part)) {
            double distance = item.getValue().subtract(centre).length();
            if (dead || (wave != FPV || !bolted || part != HumveeDamage.Part.TURRET) && torn(v, distance, wave, strength)) {
               Vec3 away = item.getValue().subtract(centre);
               Vec3 out = item.getValue().subtract(middle);
               Vec3 flat = new Vec3(away.x() + out.x() * 1.5, 0.0, away.z() + out.z() * 1.5);
               flat = flat.lengthSquared() > 1.0E-6 ? flat.normalized() : Vec3.X;
               Vec3 way = flat.add(new Vec3(random.nextGaussian() * 0.15, 0.45 + 0.5 * random.nextDouble(), random.nextGaussian() * 0.15)).normalized();
               v.damagePart(
                  part,
                  part.failureJoules * 1.01,
                  source,
                  new BallisticDamage.Separation(item.getValue(), way, way, wave.joules() * (0.6 + 0.8 * random.nextDouble())),
                  ArmorBallistics.Kind.EXPLOSIVE
               );
               if (v.isRemoved()) {
                  return;
               }
            }
         }
      }

      if (dead || gap(v.getBoundingBox(), ForgeGeometry.minecraft(centre)) < wave.tear()) {
         boolean broke = false;

         for (int pane = 0; pane < 4; pane++) {
            broke |= v.damageState().glassHit(pane, 300, 300);
         }

         if (broke) {
            manager.syncDamage(v);
         }

         VehicleGlass.all(v);
      }
   }

   private static void tear(Bmp2Entity v, Vec3 centre, DroneBlastWave.Wave wave, boolean dead, double strength, boolean tank, DamageSource source) {
      PhysicsWorld world = v.assembly().owner().physics();
      Bmp2Rig rig = v.rig();
      BodyState hull = world.state(rig.hull());
      EnumMap<TrackedBallistics.Module, Double> points = new EnumMap<>(TrackedBallistics.Module.class);
      points.put(TrackedBallistics.Module.ENGINE, hull.worldPoint(v.enginePoint()).subtract(centre).length());
      points.put(TrackedBallistics.Module.TURRET, world.state(rig.turret()).position().subtract(centre).length());
      points.put(
         TrackedBallistics.Module.GUN,
         Math.min(world.state(rig.barrel()).position().subtract(centre).length(), world.state(rig.gun()).position().subtract(centre).length())
      );

      for (Bmp2Rig.Roller roller : rig.rollers()) {
         points.merge(
            roller.side() == 0 ? TrackedBallistics.Module.LEFT_TRACK : TrackedBallistics.Module.RIGHT_TRACK,
            world.state(roller.body()).position().subtract(centre).length(),
            Math::min
         );
      }

      for (Entry<TrackedBallistics.Module, Double> item : points.entrySet()) {
         TrackedBallistics.Module module = item.getKey();
         if ((v.damageMask() & TrackedBallistics.bit(module)) == 0
            && (dead || (wave != FPV || !tank || module != TrackedBallistics.Module.TURRET) && torn(v, item.getValue(), wave, strength))) {
            v.damageModule(module, TrackedBallistics.threshold(v.spec(), module) * 1.01, source);
            if (v.isRemoved()) {
               return;
            }
         }
      }
   }

   private static void shove(Entity v, PhysicsWorld world, BodyHandle body, double mass, Vec3 centre, DroneBlastWave.Wave wave, double gap, double strength) {
      if (SHOVE) {
         double left = gap <= wave.full() ? 1.0 : Math.max(0.0, (wave.reach() - gap) / (wave.reach() - wave.full()));
         double speed = Math.min(6.0, wave.shove() * left * left * strength / Math.max(1.0, mass));
         if (speed > 0.05) {
            BodyState state = world.state(body);
            Vec3 away = state.centerOfMass().subtract(centre);
            Vec3 flat = new Vec3(away.x(), 0.0, away.z());
            flat = flat.lengthSquared() > 1.0E-6 ? flat.normalized() : Vec3.X;
            Vec3 way = flat.add(new Vec3(0.0, 0.35, 0.0)).normalized();
            world.addImpulse(body, way.multiply(speed * mass), state.centerOfMass().add(new Vec3(0.0, 0.25, 0.0)));
         }
      }
   }

   public record Wave(double full, double reach, double tear, double shove, double joules) {
   }
}
