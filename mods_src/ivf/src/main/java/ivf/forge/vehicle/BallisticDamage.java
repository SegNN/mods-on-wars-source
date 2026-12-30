package ivf.forge.vehicle;

import ivf.humvee.BulletRules;
import ivf.humvee.GlassState;
import ivf.humvee.HumveeDamage;
import ivf.humvee.HumveeInspectionLayout;
import ivf.humvee.HumveePicker;
import ivf.humvee.HumveeRig;
import ivf.humvee.HumveeWeaponSystem;
import ivf.humvee.ModuleRules;
import ivf.humvee.RocketFlight;
import ivf.humvee.WeaponBalance;
import ivf.physics.ballistics.ArmorBallistics;
import ivf.physics.ballistics.DebrisImpulse;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import ivf.physics.vehicle.WheeledVehicle;
import ivf.physics.world.PhysicsWorld;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Map.Entry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;

public final class BallisticDamage {
   public static final double HMG_AP_MM = 24.0;
   public static final double HEDP_MM = 51.0;
   public static final double KPVT_AP_MM = 32.0;
   public static final double PKT_AP_MM = 10.0;
   public static final double S60_SPEED = 1000.0;
   public static final double S60_AP_MM = 100.0;
   public static final double S60_HE_BURST_MM = 15.0;
   public static final ArmorBallistics.Projectile VOG17 = new ArmorBallistics.Projectile(0.28, 30.0, 185.0, 8.0, ArmorBallistics.Kind.EXPLOSIVE);
   private static final double ENCLOSED_TURRET_BLAST = 0.1;

   private BallisticDamage() {
   }

   public static boolean gunBullet(DamageSource source) {
      ResourceKey<DamageType> key = source == null ? null : (ResourceKey)source.typeHolder().unwrapKey().orElse(null);
      return key != null && BulletRules.gunBullet(key.location().getNamespace(), key.location().getPath());
   }

   public static ArmorBallistics.Projectile profile(HumveeWeaponSystem.Weapon weapon) {
      return switch (weapon) {
         case M2, DSHK -> new ArmorBallistics.Projectile(0.048, 12.7, 460.0, 24.0, ArmorBallistics.Kind.KINETIC);
         case MK19 -> new ArmorBallistics.Projectile(0.24, 40.0, 300.0, 51.0, ArmorBallistics.Kind.HEAT);
         case TOW -> new ArmorBallistics.Projectile(0.12, 152.0, 65.0, 871.0, ArmorBallistics.Kind.HEAT);
         case GRAD, TURNTABLE -> new ArmorBallistics.Projectile(66.0, 122.0, RocketFlight.GRAD.launchSpeed, 40.0, ArmorBallistics.Kind.EXPLOSIVE);
         case KPVT -> new ArmorBallistics.Projectile(0.064, 14.5, 520.0, 32.0, ArmorBallistics.Kind.KINETIC);
         case PKT -> new ArmorBallistics.Projectile(0.0096, 7.62, 415.0, 10.0, ArmorBallistics.Kind.KINETIC);
         case S60_AP -> new ArmorBallistics.Projectile(2.82, 57.0, 1000.0, 100.0, ArmorBallistics.Kind.KINETIC);
         case S60_HE -> new ArmorBallistics.Projectile(2.85, 57.0, 1000.0, 15.0, ArmorBallistics.Kind.EXPLOSIVE);
         case A72_AP -> new ArmorBallistics.Projectile(0.4, 30.0, 970.0, 55.0, ArmorBallistics.Kind.KINETIC);
         case A72_HE -> new ArmorBallistics.Projectile(0.39, 30.0, 960.0, 8.0, ArmorBallistics.Kind.EXPLOSIVE);
         case SPRUT_AP -> new ArmorBallistics.Projectile(3.6, 40.0, 1785.0, 420.0, ArmorBallistics.Kind.KINETIC);
         case SPRUT_HEAT -> new ArmorBallistics.Projectile(19.0, 125.0, 905.0, 550.0, ArmorBallistics.Kind.HEAT);
         case SPRUT_HE -> new ArmorBallistics.Projectile(23.0, 125.0, 850.0, 40.0, ArmorBallistics.Kind.EXPLOSIVE);
         default -> throw new IllegalArgumentException("Smoke is not an armor projectile");
      };
   }

   public static ArmorBallistics.Projectile profile(HumveeWeaponSystem system, HumveeWeaponSystem.Weapon weapon) {
      return weapon == HumveeWeaponSystem.Weapon.MK19 && system.ags30() ? VOG17 : profile(weapon);
   }

   public static void apply(
      HumveeEntity vehicle,
      HumveePicker.BallisticHit hit,
      ArmorBallistics.Result result,
      Vec3 incoming,
      ArmorBallistics.Projectile profile,
      DamageSource source
   ) {
      if (VehicleGlass.window(vehicle, hit)) {
         double points = !(profile.diameterMm() >= 20.0) && profile.kind() == ArmorBallistics.Kind.KINETIC
            ? (profile.diameterMm() >= 12.0 ? 62.0 : (profile.diameterMm() >= 9.0 ? 32.0 : 12.0))
            : 2000.0;
         VehicleGlass.struck(
            vehicle, hit, points > 1000.0 ? 2000 : GlassState.points(points), result.outcome() == ArmorBallistics.Outcome.PENETRATE, profile.diameterMm()
         );
      } else {
         HumveeDamage.Part part = hit.part();
         if (part != null) {
            double speed = incoming.subtract(hit.surfaceVelocity()).length();
            double energy = profile.energy(speed);
            double strain = result.depositedJoules();
            double share = part.wheel()
               ? WeaponBalance.wheelShare(profile, speed)
               : (part.internal() && part != HumveeDamage.Part.AMMO ? WeaponBalance.moduleShare(profile, speed) : Double.NaN);
            if (part.wheel()) {
               strain = Double.isFinite(share) ? share * part.failureJoules : strain + energy * 0.35;
            } else if (part.panel()) {
               HumveeRig.Door door = vehicle.rig().doors().stream().filter(d -> d.spec().mesh().equals(part.id)).findFirst().orElse(null);
               boolean hinge = door != null && VehicleWorld.get(vehicle.level()).physics().state(door.body()).position().subtract(hit.point()).length() < 0.3;
               strain *= hinge ? 0.55 : 0.12;
            } else if (part == HumveeDamage.Part.TURRET && ModuleRules.enclosedTurret(vehicle.variant())) {
               strain = part.failureJoules
                  * ModuleRules.turretShare(
                     profile,
                     profile.kind() == ArmorBallistics.Kind.EXPLOSIVE
                        ? result.effectiveThicknessMm() < profile.penetrationMm()
                        : result.outcome() == ArmorBallistics.Outcome.PENETRATE
                  );
            } else if (part == HumveeDamage.Part.GUN || part == HumveeDamage.Part.TURRET) {
               strain *= 0.5;
            } else if (Double.isFinite(share)) {
               strain = share * part.failureJoules;
            } else if (result.outcome() == ArmorBallistics.Outcome.PENETRATE) {
               strain = Math.max(strain, energy * 0.65);
            }

            if (result.outcome() == ArmorBallistics.Outcome.RICOCHET) {
               strain *= 0.2;
            }

            boolean counted = gunBullet(source) && (part.wheel() || part == HumveeDamage.Part.DOOR_LEFT || part == HumveeDamage.Part.DOOR_RIGHT);
            if (!counted) {
               vehicle.damagePart(
                  part,
                  strain,
                  source,
                  new BallisticDamage.Separation(hit.point(), incoming.subtract(hit.surfaceVelocity()), hit.normal(), energy),
                  profile.kind()
               );
            }

            if (part.internal() && !vehicle.isRemoved()) {
               ModuleHits.struck(
                  vehicle,
                  part,
                  hit.point(),
                  hit.normal(),
                  incoming,
                  profile.kind(),
                  profile.energy(result.velocity().subtract(hit.surfaceVelocity()).length()),
                  result.remainingPenetrationMm(),
                  result.outcome() == ArmorBallistics.Outcome.PENETRATE,
                  source
               );
            }

            if (!vehicle.isRemoved()) {
               if (profile.kind() == ArmorBallistics.Kind.KINETIC) {
                  HumveeRig rig = vehicle.rig();
                  BodyHandle body = rig.car().chassis();
                  if (part.wheel()) {
                     body = rig.car().wheels().stream().filter(w -> w.definition().id().equals(part.id)).findFirst().orElseThrow().body();
                  } else if (part.panel()) {
                     body = rig.doors().stream().filter(d -> d.spec().mesh().equals(part.id)).findFirst().orElseThrow().body();
                  } else if (rig.detachedWeapon(part) != null) {
                     body = rig.detachedWeapon(part);
                  }

                  Vec3 impulse = incoming.subtract(result.velocity()).multiply(profile.massKg());
                  if (!body.equals(rig.car().chassis())) {
                     VehicleWorld.get(vehicle.level()).physics().addImpulse(body, impulse, hit.point());
                  }
               }
            }
         }
      }
   }

   public static void blast(HumveeEntity vehicle, Vec3 origin, double joules, DamageSource source) {
      blast(vehicle, origin, joules, source, Double.POSITIVE_INFINITY);
   }

   public static void blast(HumveeEntity vehicle, Vec3 origin, double joules, DamageSource source, double reach) {
      ru.front.field.Fleet.beforeBlast(vehicle, false);
      HitMarks.blast(vehicle, origin, joules, reach);
      VehicleWorld manager = VehicleWorld.get(vehicle.level());
      HumveeRig rig = vehicle.rig();
      BodyState root = manager.root(vehicle);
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
               points.put(part, manager.physics().state(door.body()).position());
            }
         }
      }

      for (HumveeInspectionLayout.Module module : HumveeInspectionLayout.modules(vehicle.variant())) {
         points.put(module.part(), root.worldPoint(module.center()));
      }

      if (vehicle.variant().armed()) {
         points.put(HumveeDamage.Part.GUN, root.worldPoint(vehicle.variant().weaponMount().add(new Vec3(0.0, 0.5, 0.0))));
         points.put(HumveeDamage.Part.TURRET, root.worldPoint(vehicle.variant().weaponMount()));
      }

      for (Entry<HumveeDamage.Part, Vec3> item : points.entrySet()) {
         HumveeDamage.Part part = item.getKey();
         if (!vehicle.damageState().broken(part)) {
            Vec3 point = item.getValue();
            double distance = point.subtract(origin).length();
            if (!(distance >= reach)) {
               double strain = joules / (1.0 + distance * distance) * (Double.isFinite(reach) ? 1.0 - distance / reach : 1.0);
               BlockHitResult cover = vehicle.level().clip(new ClipContext(mc(origin), mc(point), Block.COLLIDER, Fluid.NONE, vehicle));
               if (cover.getType() != Type.MISS && cover.getLocation().distanceTo(mc(point)) > 0.15) {
                  strain *= 0.1;
               }

               strain *= Math.max(0.03, plates(vehicle, manager.ballistic(vehicle, origin, point), part));
               if (part == HumveeDamage.Part.TURRET && ModuleRules.enclosedTurret(vehicle.variant())) {
                  strain *= 0.1;
               }

               Vec3 outward = point.subtract(origin);
               if (outward.lengthSquared() < 1.0E-12) {
                  outward = Vec3.Y;
               }

               vehicle.damagePart(
                  part, strain, source, new BallisticDamage.Separation(point, outward, outward.normalized(), strain), ArmorBallistics.Kind.EXPLOSIVE
               );
               if (vehicle.isRemoved()) {
                  return;
               }
            }
         }
      }
   }

   private static double plates(HumveeEntity vehicle, List<HumveePicker.BallisticHit> hits, HumveeDamage.Part part) {
      double share = 1.0;
      double covered = -1.0;
      HashSet<String> covers = new HashSet<>();

      for (HumveePicker.BallisticHit hit : hits.stream().sorted(Comparator.comparingDouble(HumveePicker.BallisticHit::fraction)).toList()) {
         if (hit.kit() && hit.fraction() < 1.0) {
            String id = KitGuard.cover(hit.layer());
            if (!hit.startedInside() && covers.add(id)) {
               share *= KitGuard.fragments(vehicle, id);
            }
         } else if (!hit.internal() && (hit.part() != part || part == null) && !(hit.fraction() >= 1.0)) {
            boolean same = hit.fraction() <= covered + 1.0E-6;
            covered = Math.max(covered, hit.exit());
            if (!same) {
               share *= CrewProtection.fragmentShare(hit.material(), hit.thicknessMm());
            }
         }
      }

      return share;
   }

   private static BodyHandle debrisBody(HumveeRig rig, HumveeDamage.Part part) {
      if (part.wheel()) {
         return rig.car().wheels().stream().filter(w -> w.definition().id().equals(part.id)).map(w -> w.body()).findFirst().orElse(null);
      } else {
         return part.panel()
            ? rig.doors().stream().filter(d -> d.spec().mesh().equals(part.id)).map(d -> d.body()).findFirst().orElse(null)
            : rig.detachedWeapon(part);
      }
   }

   public static void detached(HumveeEntity vehicle, int newlyBroken, double strain, BallisticDamage.Separation impact) {
      VehicleWorld manager = VehicleWorld.get(vehicle.level());
      PhysicsWorld world = manager.physics();
      HumveeRig rig = vehicle.rig();

      for (HumveeDamage.Part part : HumveeDamage.Part.values()) {
         if ((newlyBroken & part.bit()) != 0 && part.detachable()) {
            BodyHandle body = debrisBody(rig, part);
            if (body != null && rig.debrisBodies().contains(body)) {
               BodyState state = world.state(body);
               Vec3 outward = state.centerOfMass().subtract(manager.root(vehicle).centerOfMass());
               if (outward.lengthSquared() < 1.0E-12) {
                  outward = Vec3.Y;
               }

               Vec3 direction = impact == null ? outward : impact.direction();
               Vec3 normal = impact == null ? outward.normalized() : impact.normal();
               if (normal.lengthSquared() < 1.0E-12) {
                  normal = outward.normalized();
               }

               Vec3 point = impact == null ? state.centerOfMass() : impact.point();
               double energy = impact == null ? strain : impact.joules();
               int count = Integer.bitCount(newlyBroken & (HumveeDamage.Part.GUN.bit() | HumveeDamage.Part.TURRET.bit()));
               if ((part == HumveeDamage.Part.GUN || part == HumveeDamage.Part.TURRET) && count > 1) {
                  energy /= count;
               }

               Vec3 impulse = DebrisImpulse.impulse(energy, world.definition(body).mass().mass(), direction);
               world.addImpulse(body, impulse.multiply(0.8), state.centerOfMass());
               world.addImpulse(body, impulse.multiply(0.2), DebrisImpulse.applicationPoint(state.centerOfMass(), point));
               BodyState after = world.state(body);
               double spin = after.angularVelocity().length();
               if (spin > 18.0) {
                  world.restoreLoosePose(
                     body,
                     new BodyState(
                        after.position(), after.rotation(), after.centerOfMass(), after.linearVelocity(), after.angularVelocity().multiply(18.0 / spin), true
                     )
                  );
               }

               MountedWeapons.detached(vehicle, part, point, normal, world.state(body).linearVelocity());
            }
         }
      }
   }

   public static int surfaceState(ArmorBallistics.Material material) {
      net.minecraft.world.level.block.Block block = switch (material) {
         case STEEL, ALUMINUM -> Blocks.IRON_BLOCK;
         case GLASS -> Blocks.GLASS;
         case RUBBER -> Blocks.BLACK_WOOL;
         case WOOD -> Blocks.OAK_PLANKS;
         case SOIL -> Blocks.DIRT;
         case STONE -> Blocks.STONE;
      };
      return net.minecraft.world.level.block.Block.getId(block.defaultBlockState());
   }

   private static net.minecraft.world.phys.Vec3 mc(Vec3 p) {
      return new net.minecraft.world.phys.Vec3(p.x(), p.y(), p.z());
   }

   public record Separation(Vec3 point, Vec3 direction, Vec3 normal, double joules) {
      public Separation(Vec3 point, Vec3 direction, Vec3 normal, double joules) {
         Objects.requireNonNull(point);
         Objects.requireNonNull(direction);
         Objects.requireNonNull(normal);
         if (Double.isFinite(joules) && !(joules < 0.0)) {
            this.point = point;
            this.direction = direction;
            this.normal = normal;
            this.joules = joules;
         } else {
            throw new IllegalArgumentException("Separation energy");
         }
      }
   }
}
