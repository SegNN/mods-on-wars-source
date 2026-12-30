package ivf.forge.vehicle;

import ivf.aircraft.ah1z.Ah1zDamageModel;
import ivf.aircraft.ah1z.Ah1zPart;
import ivf.aircraft.airframe.Su25Part;
import ivf.aircraft.damage.Su25DamageModel;
import ivf.aircraft.frame.HitboxSpec;
import ivf.aircraft.gear.StandInAirframe;
import ivf.aircraft.mi8.Mi8DamageModel;
import ivf.aircraft.mi8.Mi8Part;
import ivf.forge.ForgeGeometry;
import ivf.forge.IvfServerConfig;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.ah1z.Ah1zEntity;
import ivf.forge.aircraft.frame.AircraftEntity;
import ivf.forge.aircraft.frame.AircraftHitboxes;
import ivf.forge.aircraft.mi8.Mi8Entity;
import ivf.forge.launcher.Zu23Entity;
import ivf.humvee.HumveeDamage;
import ivf.humvee.HumveeInspectionLayout;
import ivf.humvee.HumveePicker;
import ivf.humvee.HumveeSpec;
import ivf.humvee.HumveeVariant;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.body.RigidPart;
import ivf.physics.bridge.CompoundRaycast;
import ivf.physics.math.Quat;
import ivf.physics.vehicle.WheelMount;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public final class Welding {
   public static final double REACH = 5.0;
   static final double DEPTH = 1.4;
   static final double WHOLE = 0.999999;
   private static final Map<String, CompoundRaycast> PANELS = new ConcurrentHashMap<>();
   static final double HULL_SECONDS = 30.0;
   private static final Map<Entity, Map<Object, Double>> PROGRESS = new WeakHashMap<>();

   private Welding() {
   }

   public static Welding.Target find(Player player) {
      ivf.physics.math.Vec3 eye = ForgeGeometry.physics(player.getEyePosition());
      ivf.physics.math.Vec3 end = eye.add(ForgeGeometry.physics(player.getLookAngle()).multiply(5.0));
      Welding.Target best = null;
      double nearest = Double.MAX_VALUE;

      for (Entity e : player.level().getEntities((Entity)null, new AABB(player.getEyePosition(), player.getEyePosition()).inflate(14.0), Welding::weldable)) {
         if (e != player.getRootVehicle() && !e.isRemoved()) {
            ArrayList<Welding.Candidate> hits = new ArrayList<>();
            Welding.Candidate hull = null;
            Welding.Block block = Welding.Block.NONE;

            try {
               if (e instanceof HumveeEntity v) {
                  hull = wheeled(v, eye, end, hits);
                  block = Math.abs(v.rig().speed()) > 0.5 ? Welding.Block.MOVING : Welding.Block.NONE;
               } else if (e instanceof Bmp2Entity v) {
                  hull = tracked(v, eye, end, hits);
                  block = Math.abs(v.rig().speed()) > 0.5 ? Welding.Block.MOVING : Welding.Block.NONE;
               } else if (e instanceof Su25Entity v) {
                  hull = su25(v, eye, end, hits);
                  block = v.wreckStage().destroyed() ? Welding.Block.WRECK : moving(v);
               } else if (e instanceof Ah1zEntity v) {
                  hull = ah1z(v, eye, end, hits);
                  block = v.wrecked() ? Welding.Block.WRECK : moving(v);
               } else if (e instanceof Mi8Entity v) {
                  hull = mi8(v, eye, end, hits);
                  block = v.wrecked() ? Welding.Block.WRECK : moving(v);
               } else if (e instanceof Zu23Entity v) {
                  hull = zu23(v, eye, end, hits);
               }
            } catch (RuntimeException var17) {
               continue;
            }

            if (!hits.isEmpty()) {
               hits.sort(Comparator.comparingDouble(Welding.Candidate::distance));
               double distance = hits.get(0).distance();
               if (!(distance >= nearest) && clear(player, hits.get(0).point())) {
                  Welding.Target target = choose(e, hits, hull);
                  if (target != null) {
                     if (block == Welding.Block.NONE && crewInTheWay(e, target)) {
                        block = Welding.Block.CREW;
                     }

                     nearest = distance;
                     best = block == Welding.Block.NONE ? target : target.blocked(block);
                  }
               }
            }
         }
      }

      return best;
   }

   private static boolean weldable(Entity e) {
      return e instanceof HumveeEntity
         || e instanceof Bmp2Entity
         || e instanceof AircraftEntity && (e instanceof Su25Entity || e instanceof Ah1zEntity || e instanceof Mi8Entity)
         || e instanceof Zu23Entity;
   }

   private static boolean clear(Player player, ivf.physics.math.Vec3 point) {
      Vec3 to = new Vec3(point.x(), point.y(), point.z());
      BlockHitResult hit = player.level()
         .clip(new ClipContext(player.getEyePosition(), to, net.minecraft.world.level.ClipContext.Block.COLLIDER, Fluid.NONE, player));
      return hit.getType() == Type.MISS || hit.getLocation().distanceTo(player.getEyePosition()) >= player.getEyePosition().distanceTo(to) - 0.05;
   }

   private static Welding.Target choose(Entity v, List<Welding.Candidate> hits, Welding.Candidate hull) {
      double first = hits.get(0).distance();

      for (Welding.Candidate c : hits) {
         if (c.distance() > first + 1.4) {
            break;
         }

         if (c.part() != null && c.health() < 0.999999) {
            return target(v, c, c.point());
         }
      }

      Welding.Candidate c = hits.get(0);
      return hull == null || !(hull.health() < 0.999999) && c.part() != null ? target(v, c, c.point()) : target(v, hull, c.point());
   }

   private static Welding.Target target(Entity v, Welding.Candidate c, ivf.physics.math.Vec3 point) {
      return new Welding.Target(v, c.zone(), c.part(), Math.max(0.0, Math.min(1.0, c.health())), point, c.seconds(), Welding.Block.NONE);
   }

   private static Welding.Block moving(AircraftEntity v) {
      BodyState root = VehicleWorld.get(v.level()).physics().state(v.assembly().binding().root());
      return root.linearVelocity().length() > 0.5 ? Welding.Block.MOVING : Welding.Block.NONE;
   }

   private static boolean crewInTheWay(Entity v, Welding.Target t) {
      return v instanceof AircraftEntity && !v.getPassengers().isEmpty() && lasting(v, t.part());
   }

   private static Welding.Candidate wheeled(HumveeEntity v, ivf.physics.math.Vec3 eye, ivf.physics.math.Vec3 end, List<Welding.Candidate> out) {
      VehicleWorld world = VehicleWorld.get(v.level());
      BodyState root = world.root(v);
      HumveeDamage damage = v.damageState();
      double length = end.subtract(eye).length();

      for (HumveePicker.BallisticHit hit : world.ballistic(v, eye, end)) {
         HumveeDamage.Part part = hit.kit() ? null : hit.part();
         if (part == null || !part.detachable() || !damage.broken(part)) {
            out.add(
               part == null
                  ? new Welding.Candidate(hit.fraction() * length, null, "hull", 1.0, 0.0, hit.point())
                  : new Welding.Candidate(
                     hit.fraction() * length,
                     part,
                     part == HumveeDamage.Part.ENGINE && v.hydrolocked() ? "engine_hydrolock" : zone(part),
                     health(v, part),
                     seconds(part),
                     hit.point()
                  )
            );
         }
      }

      for (HumveeDamage.Part part : HumveeDamage.Part.values()) {
         if (part.detachable() && damage.broken(part)) {
            double t = silhouette(v, part, root, eye, end);
            if (t >= 0.0 && t <= 1.0) {
               out.add(new Welding.Candidate(t * length, part, zone(part), health(v, part), seconds(part), eye.lerp(end, t)));
            }
         }
      }

      double hull = v.hullHealth() / 400.0F;
      if (hull >= 1.0 && damage.glassDamaged()) {
         hull = 0.9;
      }

      if (hull >= 1.0 && !v.hitMarks().isEmpty()) {
         hull = 0.9;
      }

      return new Welding.Candidate(0.0, null, "hull", hull, 30.0, root.position());
   }

   private static double silhouette(HumveeEntity v, HumveeDamage.Part part, BodyState root, ivf.physics.math.Vec3 eye, ivf.physics.math.Vec3 end) {
      HumveeVariant variant = v.variant();
      if (part.wheel()) {
         for (WheelMount w : HumveeSpec.definition("inspection", variant).wheels()) {
            if (w.id().equals(part.id)) {
               return box(root, w.hub(), new ivf.physics.math.Vec3(Math.max(0.15, w.width() / 2.0), w.radius(), w.radius()), eye, end);
            }
         }

         return -1.0;
      } else if (part.panel()) {
         for (HumveeSpec.Panel panel : variant.panels()) {
            if (panel.mesh().equals(part.id)) {
               CompoundRaycast query = PANELS.computeIfAbsent(
                  variant.name() + "/" + panel.mesh(),
                  k -> new CompoundRaycast(HumveeSpec.panelParts(panel, variant).stream().map(RigidPart::collision).toList())
               );
               CompoundRaycast.Hit hit = query.cast(root.worldPoint(panel.pivot()), root.rotation(), eye, end);
               return hit == null ? -1.0 : hit.fraction();
            }
         }

         return -1.0;
      } else {
         ivf.physics.math.Vec3 anchor = HumveeInspectionLayout.anchor(variant, part);
         return anchor == null ? -1.0 : box(root, anchor, new ivf.physics.math.Vec3(0.55, 0.45, 0.55), eye, end);
      }
   }

   private static double health(HumveeEntity v, HumveeDamage.Part part) {
      HumveeDamage d = v.damageState();
      return !d.broken(part) && (d.puncturedMask() & part.bit()) == 0 ? Math.max(0.0, 1.0 - d.absorbed(part) / part.failureJoules) : progress(v, part);
   }

   private static String zone(HumveeDamage.Part part) {
      if (part.wheel()) {
         return "wheel";
      } else if (part.panel()) {
         return "panel";
      } else {
         return switch (part) {
            case ENGINE -> "engine";
            case TRANSMISSION -> "transmission";
            case FUEL -> "fuel";
            case AMMO -> "ammo";
            case GUN -> "gun";
            case TURRET -> "turret";
            default -> "hull";
         };
      }
   }

   private static double seconds(HumveeDamage.Part part) {
      if (part.wheel()) {
         return 8.0;
      } else if (part.panel()) {
         return 6.0;
      } else {
         return switch (part) {
            case ENGINE, TRANSMISSION -> 12.0;
            case TURRET -> 15.0;
            default -> 10.0;
         };
      }
   }

   private static Welding.Candidate tracked(Bmp2Entity v, ivf.physics.math.Vec3 eye, ivf.physics.math.Vec3 end, List<Welding.Candidate> out) {
      double length = end.subtract(eye).length();

      for (TrackedBallistics.Hit hit : v.assembly().ballistics().cast(eye, end)) {
         TrackedBallistics.Module module = !hit.fitting() && hit.module() != TrackedBallistics.Module.STRUCTURE ? hit.module() : null;
         out.add(
            module == null
               ? new Welding.Candidate(hit.fraction() * length, null, "hull", 1.0, 0.0, hit.point())
               : new Welding.Candidate(
                  hit.fraction() * length, module, zone(module), health(v, module), seconds(module) * Math.sqrt(v.maxHull() / 400.0F), hit.point()
               )
         );
      }

      double hull = v.hullHealth() / v.maxHull();
      if (hull >= 1.0 && !v.hitMarks().isEmpty()) {
         hull = 0.9;
      }

      return new Welding.Candidate(0.0, null, "hull", hull, (double)(40.0F * v.maxHull() / 400.0F), v.hullPose().position());
   }

   private static double health(Bmp2Entity v, TrackedBallistics.Module m) {
      int bit = TrackedBallistics.bit(m);
      if (bit == 0) {
         return 1.0;
      } else {
         return (v.damageMask() & bit) != 0 ? 0.0 : Math.max(0.0, 1.0 - v.moduleDamage(m) / TrackedBallistics.threshold(v.spec(), m));
      }
   }

   private static String zone(TrackedBallistics.Module m) {
      return switch (m) {
         case LEFT_TRACK, RIGHT_TRACK -> "track";
         case ENGINE -> "engine";
         case GUN -> "gun";
         case TURRET -> "turret";
         case AMMO -> "ammo";
         default -> "hull";
      };
   }

   private static double seconds(TrackedBallistics.Module m) {
      return switch (m) {
         case LEFT_TRACK, RIGHT_TRACK, ENGINE -> 15.0;
         default -> 10.0;
         case TURRET -> 18.0;
      };
   }

   private static Map<String, BodyState> poses(AircraftEntity e, Set<String> suffixes) {
      VehicleWorld.Airborne a = e.assembly();
      HashMap<String, BodyState> poses = new HashMap<>(VehicleWorld.get(e.level()).physics().snapshot().bodies());
      BodyState root = poses.get(a.binding().root().id());
      if (root != null) {
         for (BodyHandle body : a.bodies()) {
            for (String suffix : suffixes) {
               if (body.id().endsWith(suffix)) {
                  poses.put(body.id(), root);
               }
            }
         }
      }

      return poses;
   }

   private static boolean hitbox(AircraftHitboxes.Region r) {
      HitboxSpec.Kind k = r.kind();
      return k != HitboxSpec.Kind.SEAT && k != HitboxSpec.Kind.CANOPY && k != HitboxSpec.Kind.STORE && k != HitboxSpec.Kind.STATION;
   }

   private static Welding.Candidate su25(Su25Entity v, ivf.physics.math.Vec3 eye, ivf.physics.math.Vec3 end, List<Welding.Candidate> out) {
      Su25DamageModel model = v.damage().model();
      HashSet<String> torn = new HashSet<>();

      for (Su25Part part : Su25Part.values()) {
         if (model.tornOff(part)) {
            torn.add("/" + Su25DamageModel.id(part));
         }
      }

      Map<String, BodyState> poses = poses(v, torn);
      double length = end.subtract(eye).length();

      for (AircraftHitboxes.Hit hit : AircraftHitboxes.castAll(v, poses, 1.0, eye, end, Welding::hitbox)) {
         Su25DamageModel.Component c = Su25DamageModel.component(hit.region().id());
         double d = hit.fraction() * length;
         if (c != null && (c.part() != Su25Part.FUSELAGE || c.kind() != HitboxSpec.Kind.STRUCTURE)) {
            out.add(
               new Welding.Candidate(
                  d,
                  c.id(),
                  zone(c),
                  lasting(v, c.id()) ? progress(v, c.id()) : Math.max(0.0, 1.0 - model.damage(c.id()) / c.failure()),
                  seconds(c),
                  hit.point()
               )
            );
         } else {
            out.add(new Welding.Candidate(d, null, "hull", 1.0, 0.0, hit.point()));
         }
      }

      BodyState root = poses.get(v.assembly().binding().root().id());
      return new Welding.Candidate(0.0, null, "hull", (double)(v.wreck().hull() / 300.0F), 35.0, root == null ? ivf.physics.math.Vec3.ZERO : root.position());
   }

   private static String zone(Su25DamageModel.Component c) {
      return switch (c.kind()) {
         case ENGINE -> "engine";
         case GEAR -> "gear";
         case CONTROL -> "control";
         default -> {
            if (c.part() == null) {
               yield "hull";
            } else {
               yield switch (c.part()) {
                  case WING_LEFT, WING_RIGHT -> "wing";
                  case TAIL -> "tail";
                  case STAB_LEFT, STAB_RIGHT -> "stabilizer";
                  case FIN -> "fin";
                  default -> "hull";
               };
            }
         }
      };
   }

   private static double seconds(Su25DamageModel.Component c) {
      return switch (c.kind()) {
         case ENGINE -> 15.0;
         case GEAR -> 10.0;
         case CONTROL -> 8.0;
         default -> c.part() != Su25Part.WING_LEFT && c.part() != Su25Part.WING_RIGHT && c.part() != Su25Part.TAIL ? 12.0 : 25.0;
      };
   }

   private static Welding.Candidate ah1z(Ah1zEntity v, ivf.physics.math.Vec3 eye, ivf.physics.math.Vec3 end, List<Welding.Candidate> out) {
      Ah1zDamageModel model = v.damage().model();
      HashSet<String> torn = new HashSet<>();

      for (Ah1zPart part : Ah1zPart.values()) {
         Ah1zDamageModel.System s = system(part);
         if (s != null && model.failed(s)) {
            torn.add(part.key());
         }
      }

      if (model.failed(Ah1zDamageModel.System.TAIL)) {
         torn.add(Ah1zPart.TAIL_SKID.key());
      }

      Map<String, BodyState> poses = poses(v, torn);
      double length = end.subtract(eye).length();

      for (AircraftHitboxes.Hit hit : AircraftHitboxes.castAll(v, poses, 1.0, eye, end, Welding::hitbox)) {
         Ah1zDamageModel.System s = Ah1zDamageModel.component(hit.region().id());
         double d = hit.fraction() * length;
         if (s == Ah1zDamageModel.System.FUSELAGE) {
            out.add(new Welding.Candidate(d, null, "hull", 1.0, 0.0, hit.point()));
         } else {
            out.add(new Welding.Candidate(d, s, zone(s), model.failed(s) ? progress(v, s) : model.strength(s), seconds(s), hit.point()));
         }
      }

      BodyState root = poses.get(v.assembly().binding().root().id());
      return new Welding.Candidate(
         0.0, null, "hull", model.strength(Ah1zDamageModel.System.FUSELAGE), 35.0, root == null ? ivf.physics.math.Vec3.ZERO : root.position()
      );
   }

   private static Ah1zDamageModel.System system(Ah1zPart part) {
      return switch (part) {
         case TAIL_BOOM -> Ah1zDamageModel.System.TAIL;
         case WING_LEFT -> Ah1zDamageModel.System.WING_LEFT;
         case WING_RIGHT -> Ah1zDamageModel.System.WING_RIGHT;
         case SKID_LEFT -> Ah1zDamageModel.System.SKID_LEFT;
         case SKID_RIGHT -> Ah1zDamageModel.System.SKID_RIGHT;
         case TAIL_SKID -> Ah1zDamageModel.System.TAIL_SKID;
         default -> null;
      };
   }

   private static String zone(Ah1zDamageModel.System s) {
      return switch (s) {
         case ENGINE_LEFT, ENGINE_RIGHT -> "engine";
         case TAIL -> "tail";
         case ROTOR -> "rotor";
         case TAIL_ROTOR -> "tail_rotor";
         case WING_LEFT, WING_RIGHT -> "wing";
         case SENSOR -> "sensor";
         case GUN -> "gun";
         case SKID_LEFT, SKID_RIGHT, TAIL_SKID -> "skid";
         default -> "hull";
      };
   }

   private static double seconds(Ah1zDamageModel.System s) {
      return switch (s) {
         case ENGINE_LEFT, ENGINE_RIGHT, WING_LEFT, WING_RIGHT -> 15.0;
         case TAIL -> 25.0;
         case ROTOR -> 22.0;
         case TAIL_ROTOR -> 12.0;
         default -> 10.0;
      };
   }

   private static Welding.Candidate mi8(Mi8Entity v, ivf.physics.math.Vec3 eye, ivf.physics.math.Vec3 end, List<Welding.Candidate> out) {
      Mi8DamageModel model = v.damage().model();
      HashSet<String> torn = new HashSet<>();

      for (Mi8Part part : Mi8Part.values()) {
         Mi8DamageModel.System s = system(part);
         if (s != null && model.failed(s)) {
            torn.add(part.key());
         }
      }

      Map<String, BodyState> poses = poses(v, torn);
      double length = end.subtract(eye).length();

      for (AircraftHitboxes.Hit hit : AircraftHitboxes.castAll(v, poses, 1.0, eye, end, Welding::hitbox)) {
         Mi8DamageModel.System s = Mi8DamageModel.component(hit.region().id());
         double d = hit.fraction() * length;
         if (s == Mi8DamageModel.System.FUSELAGE) {
            out.add(new Welding.Candidate(d, null, "hull", 1.0, 0.0, hit.point()));
         } else {
            out.add(new Welding.Candidate(d, s, zone(s), model.failed(s) ? progress(v, s) : model.strength(s), seconds(s), hit.point()));
         }
      }

      BodyState root = poses.get(v.assembly().binding().root().id());
      return new Welding.Candidate(
         0.0, null, "hull", model.strength(Mi8DamageModel.System.FUSELAGE), 45.0, root == null ? ivf.physics.math.Vec3.ZERO : root.position()
      );
   }

   private static Mi8DamageModel.System system(Mi8Part part) {
      return switch (part) {
         case TAIL_BOOM -> Mi8DamageModel.System.TAIL;
         case GEAR_NOSE -> Mi8DamageModel.System.GEAR_NOSE;
         case GEAR_LEFT -> Mi8DamageModel.System.GEAR_LEFT;
         case GEAR_RIGHT -> Mi8DamageModel.System.GEAR_RIGHT;
         default -> null;
      };
   }

   private static String zone(Mi8DamageModel.System s) {
      return switch (s) {
         case ENGINE_LEFT, ENGINE_RIGHT -> "engine";
         case TAIL -> "tail";
         case ROTOR -> "rotor";
         case TAIL_ROTOR -> "tail_rotor";
         case GEAR_NOSE, GEAR_LEFT, GEAR_RIGHT -> "gear";
         default -> "hull";
      };
   }

   private static double seconds(Mi8DamageModel.System s) {
      return switch (s) {
         case ENGINE_LEFT, ENGINE_RIGHT -> 18.0;
         case TAIL -> 30.0;
         case ROTOR -> 28.0;
         case TAIL_ROTOR -> 14.0;
         default -> 12.0;
      };
   }

   private static boolean lasting(Entity v, Object part) {
      if (v instanceof Su25Entity s && part instanceof String id) {
         Su25DamageModel.Component c = Su25DamageModel.component(id);
         if (c == null) {
            return false;
         } else {
            double d = s.damage().model().damage(id);
            return c.kind() == HitboxSpec.Kind.GEAR
               ? d >= c.jam()
               : (c.structural() || c.kind() == HitboxSpec.Kind.ENGINE || c.kind() == HitboxSpec.Kind.CONTROL) && d >= c.failure();
         }
      } else {
         return v instanceof Mi8Entity m && part instanceof Mi8DamageModel.System sxx
            ? m.damage().model().failed(sxx)
            : v instanceof Ah1zEntity a && part instanceof Ah1zDamageModel.System sx && a.damage().model().failed(sx);
      }
   }

   private static Welding.Candidate zu23(Zu23Entity v, ivf.physics.math.Vec3 eye, ivf.physics.math.Vec3 end, List<Welding.Candidate> out) {
      Optional<Vec3> hit = v.getBoundingBox().clip(new Vec3(eye.x(), eye.y(), eye.z()), new Vec3(end.x(), end.y(), end.z()));
      if (hit.isPresent()) {
         ivf.physics.math.Vec3 p = ForgeGeometry.physics(hit.get());
         out.add(new Welding.Candidate(p.subtract(eye).length(), null, "mount", 1.0, 0.0, p));
      }

      return new Welding.Candidate(0.0, null, "mount", (double)(v.health() / 160.0F), 15.0, ForgeGeometry.physics(v.position()));
   }

   public static Entity weld(Welding.Target t) {
      if (t.block() == Welding.Block.NONE && t.damaged() && ru.front.field.Fleet.mayRepair(t.vehicle())) {
         double share = 1.0 / (Math.max(1.0, t.seconds() * IvfServerConfig.get(IvfServerConfig.WELDER_TIME_SCALE)) * 20.0);
         Entity e = t.vehicle();
         if (e instanceof HumveeEntity v) {
            if (t.part() instanceof HumveeDamage.Part part) {
               weldPart(v, part, share);
               ru.front.field.Fleet.serviced(v, part, share);
            } else if (v.hullHealth() < 400.0F) {
               v.mendHull((float)(400.0 * share));
            } else if (v.damageState().glassDamaged()) {
               v.damageState().repairGlass();
               VehicleWorld.get(v.level()).syncDamage(v);
            } else {
               HitMarks.clear(v);
            }
         } else if (e instanceof Bmp2Entity vx) {
            if (t.part() instanceof TrackedBallistics.Module m) {
               vx.mendModule(m, TrackedBallistics.threshold(vx.spec(), m) * share);
               ru.front.field.Fleet.serviced(vx, m, share);
            } else if (vx.hullHealth() < vx.maxHull()) {
               vx.mendHull((float)(vx.maxHull() * share));
            } else {
               HitMarks.clear(vx);
            }
         } else if (e instanceof Su25Entity vxx) {
            if (t.part() instanceof String id) {
               Su25DamageModel.Component c = Su25DamageModel.component(id);
               if (c == null) {
                  return e;
               }

               if (lasting(vxx, id)) {
                  if (advance(vxx, id, share) && vxx.damage().mend(id, c.failure())) {
                     return rebuild(vxx, c.structural() ? c.part().ordinal() : -1);
                  }
               } else {
                  vxx.damage().mend(id, c.failure() * share);
               }
            } else {
               vxx.wreck().mend((float)(300.0 * share));
            }
         } else if (e instanceof Ah1zEntity vxxx) {
            Ah1zDamageModel.System s = t.part() instanceof Ah1zDamageModel.System system ? system : Ah1zDamageModel.System.FUSELAGE;
            if (s != Ah1zDamageModel.System.FUSELAGE && vxxx.damage().model().failed(s)) {
               if (advance(vxxx, s, share) && vxxx.damage().mend(s, s.reserve)) {
                  int member = -1;

                  for (Ah1zPart p : Ah1zPart.values()) {
                     if (system(p) == s) {
                        member = p.ordinal();
                     }
                  }

                  return rebuild(vxxx, member);
               }
            } else {
               vxxx.damage().mend(s, s.reserve * share);
            }
         } else if (e instanceof Mi8Entity vxxxx) {
            Mi8DamageModel.System s = t.part() instanceof Mi8DamageModel.System system ? system : Mi8DamageModel.System.FUSELAGE;
            if (s != Mi8DamageModel.System.FUSELAGE && vxxxx.damage().model().failed(s)) {
               if (advance(vxxxx, s, share) && vxxxx.damage().mend(s, s.reserve)) {
                  int member = -1;

                  for (Mi8Part px : Mi8Part.values()) {
                     if (system(px) == s) {
                        member = px.ordinal();
                     }
                  }

                  return rebuild(vxxxx, member);
               }
            } else {
               vxxxx.damage().mend(s, s.reserve * share);
            }
         } else if (e instanceof Zu23Entity vxxxxx) {
            vxxxxx.mend((float)(160.0 * share));
         }

         return e;
      } else {
         return t.vehicle();
      }
   }

   private static void weldPart(HumveeEntity v, HumveeDamage.Part part, double share) {
      HumveeDamage d = v.damageState();
      if (part == HumveeDamage.Part.GUN && d.broken(HumveeDamage.Part.TURRET)) {
         part = HumveeDamage.Part.TURRET;
      }

      if (!d.broken(part) && (d.puncturedMask() & part.bit()) == 0) {
         double[] energy = d.snapshot().energy();
         int i = part.ordinal();
         energy[i] = Math.max(0.0, Math.min(energy[i], part.failureJoules) - part.failureJoules * share);
         d.restore(new HumveeDamage.Snapshot(d.brokenMask(), d.puncturedMask(), energy));
      } else {
         if (advance(v, part, share)) {
            ru.front.field.ScrapWheel.preserve(v, part);
            VehicleWorld.get(v.level()).repair(v, part);
         }
      }
   }

   private static double progress(Entity v, Object part) {
      Map<Object, Double> m = PROGRESS.get(v);
      return m == null ? 0.0 : m.getOrDefault(part, 0.0);
   }

   private static boolean advance(Entity v, Object part, double share) {
      Map<Object, Double> m = PROGRESS.computeIfAbsent(v, k -> new HashMap<>());
      double p = m.getOrDefault(part, 0.0) + share;
      if (p >= 0.999999) {
         m.remove(part);
         return true;
      } else {
         m.put(part, p);
         return false;
      }
   }

   static AircraftEntity rebuild(AircraftEntity e, int member) {
      if (e.level() instanceof ServerLevel level && e.getPassengers().isEmpty()) {
         BodyState root = VehicleWorld.get(level).physics().state(e.assembly().binding().root());
         ivf.physics.math.Vec3 nose = root.rotation().rotate(ivf.physics.math.Vec3.Z);
         float yaw = (float)(-Math.toDegrees(Math.atan2(nose.x(), nose.z())));
         ivf.physics.math.Vec3 at = root.position();
         BlockHitResult down = level.clip(
            new ClipContext(
               new Vec3(at.x(), at.y() + 3.0, at.z()),
               new Vec3(at.x(), at.y() - 16.0, at.z()),
               net.minecraft.world.level.ClipContext.Block.COLLIDER,
               Fluid.ANY,
               null
            )
         );
         double ground = down.getType() == Type.MISS ? at.y() : down.getLocation().y;
         double lift = e instanceof Su25Entity ? StandInAirframe.groundHeight() + 0.02 : (e instanceof Mi8Entity ? 0.12000000000000001 : -0.24200000000000002);
         CompoundTag tag = e.saveWithoutId(new CompoundTag());
         tag.remove("UUID");
         tag.remove("Physics");
         ListTag values = tag.getList("StructuralIntegrity", 6);
         if (member >= 0) {
            for (int k = 0; k < 3; k++) {
               if (member * 3 + k < values.size()) {
                  values.set(member * 3 + k, DoubleTag.valueOf(0.0));
               }
            }
         }

         if (e.getType().create(level) instanceof AircraftEntity fresh) {
            fresh.load(tag);
            fresh.setPos(at.x(), ground + lift, at.z());
            fresh.setYRot(yaw);
            fresh.setDeltaMovement(Vec3.ZERO);
            e.discard();
            level.addFreshEntity(fresh);
            fresh.assembly();
            return fresh;
         } else {
            return e;
         }
      } else {
         return e;
      }
   }

   static double box(BodyState root, ivf.physics.math.Vec3 center, ivf.physics.math.Vec3 half, ivf.physics.math.Vec3 start, ivf.physics.math.Vec3 end) {
      Quat inverse = root.rotation().conjugate();
      ivf.physics.math.Vec3 a = inverse.rotate(start.subtract(root.position())).subtract(center);
      ivf.physics.math.Vec3 b = inverse.rotate(end.subtract(root.position())).subtract(center);
      double[] p = new double[]{a.x(), a.y(), a.z()};
      double[] d = new double[]{b.x() - a.x(), b.y() - a.y(), b.z() - a.z()};
      double[] h = new double[]{half.x(), half.y(), half.z()};
      double near = 0.0;
      double far = 1.0;

      for (int k = 0; k < 3; k++) {
         if (Math.abs(d[k]) < 1.0E-12) {
            if (Math.abs(p[k]) > h[k]) {
               return -1.0;
            }
         } else {
            double t1 = (-h[k] - p[k]) / d[k];
            double t2 = (h[k] - p[k]) / d[k];
            near = Math.max(near, Math.min(t1, t2));
            far = Math.min(far, Math.max(t1, t2));
            if (near > far) {
               return -1.0;
            }
         }
      }

      return near;
   }

   public static enum Block {
      NONE,
      MOVING,
      CREW,
      WRECK;
   }

   private record Candidate(double distance, Object part, String zone, double health, double seconds, ivf.physics.math.Vec3 point) {
   }

   public record Target(Entity vehicle, String zone, Object part, double health, ivf.physics.math.Vec3 point, double seconds, Welding.Block block) {
      public boolean damaged() {
         return this.health < 0.999999;
      }

      public Welding.Target blocked(Welding.Block why) {
         return new Welding.Target(this.vehicle, this.zone, this.part, this.health, this.point, this.seconds, why);
      }
   }
}
