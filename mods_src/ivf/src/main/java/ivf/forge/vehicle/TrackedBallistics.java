package ivf.forge.vehicle;

import ivf.humvee.KitCoverage;
import ivf.humvee.ModuleRules;
import ivf.humvee.VehicleKit;
import ivf.humvee.WeaponBalance;
import ivf.physics.ballistics.ArmorBallistics;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.bridge.CompoundRaycast;
import ivf.physics.geometry.ShapeChild;
import ivf.physics.geometry.ShapeSpec;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.tracks.Bmp2Rig;
import ivf.physics.tracks.Bmp2Spec;
import ivf.physics.tracks.TrackedSpec;
import ivf.physics.tracks.TrackedStowage;
import ivf.physics.world.PhysicsWorld;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.stream.Collectors;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;

public final class TrackedBallistics {
   private final TrackedAssembly assembly;
   private final Map<BodyHandle, CompoundRaycast> queries = new LinkedHashMap<>();
   private static final Map<String, Double> SOURCE_ARMOR = Bmp2Spec.solids().stream().collect(Collectors.toUnmodifiableMap(s -> s.id(), s -> s.armorMm()));
   private static final Map<TrackedSpec, Map<String, Double>> SOURCES = new IdentityHashMap<>();
   public static final double HULL_FRONT_MM = 19.0;
   public static final double HULL_SIDE_MM = 16.0;
   public static final double HULL_REAR_MM = 16.0;
   public static final double HULL_ROOF_MM = 7.0;
   public static final double HULL_FLOOR_MM = 7.0;
   public static final double TURRET_FRONT_MM = 23.0;
   public static final double TURRET_SIDE_MM = 16.0;
   public static final double TURRET_REAR_MM = 10.0;
   public static final double TURRET_ROOF_MM = 8.0;
   public static final double GUN_MM = 15.0;
   public static final double LINK_MM = 12.0;
   public static final double LAUNCHER_MM = 3.0;
   private final Map<BodyHandle, CompoundRaycast> stowage = new LinkedHashMap<>();
   public static final double STOWAGE_MM = 2.0;
   private int kitMask;
   private Object kitCages;
   private Map<BodyHandle, CompoundRaycast> kitQueries = Map.of();
   private Map<String, VehicleKit.Protection> kitProtection = Map.of();
   public static final String KIT_LAYER = "/kit/";
   public static final int RIG_MASK = 31;
   public static final int VALID_MASK = 63;
   public static final double BLAST_DISTANCE = 0.35;

   private static Map<String, Double> sourceArmor(TrackedSpec spec) {
      if (spec == TrackedSpec.BMP2) {
         return SOURCE_ARMOR;
      } else {
         synchronized (SOURCES) {
            return SOURCES.computeIfAbsent(spec, s -> s.solids().stream().collect(Collectors.toUnmodifiableMap(x -> x.id(), x -> x.armorMm(), (a, b) -> a)));
         }
      }
   }

   static double armour(String body, String element, Vec3 local) {
      return armour(TrackedSpec.BMP2, body, element, local, false);
   }

   static double armour(TrackedSpec spec, String body, String element, Vec3 local, boolean heat) {
      TrackedSpec.Armour a = spec.armour();
      if (element.equals("hull/engine-core")) {
         return 2.0;
      } else if (body.contains("/link/")) {
         return a.link();
      } else if (body.contains("/roller/")) {
         return sourceArmor(spec).getOrDefault(element, 8.0);
      } else {
         int slash = element.indexOf(47);
         int next = slash < 0 ? -1 : element.indexOf(47, slash + 1);
         String mesh = next < 0 ? "" : element.substring(slash + 1, next);
         Double own = (heat ? a.heatMeshes() : a.meshes()).get(mesh);
         if (own == null && heat) {
            own = a.meshes().get(mesh);
         }

         if (own != null) {
            return own;
         } else if (element.startsWith("gun/")) {
            return a.gun();
         } else if (element.contains("/ptur_bk/")) {
            return 3.0;
         } else {
            double slope = a.lineOfSight() ? Math.abs(local.z()) : 1.0;
            double hullFront = a.lineOfSight() ? 0.2 : 0.35;
            double turretFront = a.lineOfSight() ? 0.3 : 0.5;
            if (element.startsWith("turret/")) {
               return local.z() > turretFront
                  ? (heat ? a.heatTurretFront() : a.turretFront()) * slope
                  : (local.z() < -0.5 ? a.turretRear() : (local.y() > 0.75 ? a.turretRoof() : a.turretSide()));
            } else if (element.startsWith("hull/")) {
               return local.z() > hullFront
                  ? (heat ? a.heatHullFront() : a.hullFront()) * slope
                  : (local.y() < -0.5 ? a.hullFloor() : (local.z() < -0.5 ? a.hullRear() : (local.y() > 0.75 ? a.hullRoof() : a.hullSide())));
            } else {
               return sourceArmor(spec).getOrDefault(element, 8.0);
            }
         }
      }
   }

   static boolean fitting(TrackedSpec spec, String element) {
      int slash = element.indexOf(47);
      int next = slash < 0 ? -1 : element.indexOf(47, slash + 1);
      if (next < 0) {
         return false;
      } else {
         String mesh = element.substring(slash + 1, next);
         return spec.armour().meshes().containsKey(mesh) || spec.armour().heatMeshes().containsKey(mesh);
      }
   }

   public TrackedBallistics(TrackedAssembly assembly) {
      this.assembly = assembly;

      for (BodyHandle b : assembly.bodies()) {
         this.queries.put(b, new CompoundRaycast(assembly.owner().physics().definition(b).shapes()));
      }

      Bmp2Rig rig = assembly.rig();
      int index = 0;
      ArrayList<ShapeChild> hull = new ArrayList<>();
      ArrayList<ShapeChild> turret = new ArrayList<>();

      for (TrackedStowage.Box box : TrackedStowage.ammunition(assembly.entity().spec())) {
         (box.turret() ? turret : hull).add(new ShapeChild("ammo/" + index++, box.center(), Quat.IDENTITY, new ShapeSpec.Box(box.half())));
      }

      if (!hull.isEmpty()) {
         this.stowage.put(rig.hull(), new CompoundRaycast(hull));
      }

      if (!turret.isEmpty()) {
         this.stowage.put(rig.turret(), new CompoundRaycast(turret));
      }
   }

   public List<Vec3> stowagePoints() {
      Map<String, BodyState> poses = this.assembly.owner().physics().snapshot().bodies();
      ArrayList<Vec3> points = new ArrayList<>();

      for (Entry<BodyHandle, CompoundRaycast> entry : this.stowage.entrySet()) {
         BodyState pose = poses.get(entry.getKey().id());
         if (pose != null) {
            for (ShapeChild child : entry.getValue().shapes()) {
               points.add(pose.worldPoint(child.position()));
            }
         }
      }

      return points;
   }

   private void kits() {
      Bmp2Entity entity = this.assembly.entity();
      int mask = entity.kitMask();
      VehicleCages.Layers cages = entity.cages().layers(KitEffects.ring(entity));
      if (mask != this.kitMask || cages != this.kitCages) {
         Bmp2Rig rig = this.assembly.rig();
         ArrayList<ShapeChild> hull = new ArrayList<>();
         ArrayList<ShapeChild> turret = new ArrayList<>();
         HashMap<String, VehicleKit.Protection> protection = new HashMap<>();
         KitCoverage.Models models = KitEffects.models(entity);
         String key = entity.kitKey();

         for (VehicleKit kit : VehicleKit.fromMask(mask)) {
            VehicleKit.Fit fit = kit.fit(key).orElse(null);
            if (fit != null && fit.protection().layer()) {
               protection.put(kit.id(), fit.protection());
               int index = 0;

               for (KitCoverage.Box box : KitCoverage.boxes(key, kit, models)) {
                  (box.turret() ? turret : hull).add(new ShapeChild(kit.id() + "/" + index++, box.center(), Quat.IDENTITY, new ShapeSpec.Box(box.half())));
               }
            }
         }

         for (int i = 0; i < cages.boxes().size(); i++) {
            VehicleKit.Protection p = cages.protection().get(i);
            if (p.layer()) {
               KitCoverage.Box box = cages.boxes().get(i);
               String id = VehicleCages.Layers.id(i);
               protection.put(id, p);
               (box.turret() ? turret : hull).add(new ShapeChild(id + "/0", box.center(), Quat.IDENTITY, new ShapeSpec.Box(box.half())));
            }
         }

         LinkedHashMap<BodyHandle, CompoundRaycast> queries = new LinkedHashMap<>();
         if (!hull.isEmpty()) {
            queries.put(rig.hull(), new CompoundRaycast(hull));
         }

         if (!turret.isEmpty()) {
            queries.put(rig.turret(), new CompoundRaycast(turret));
         }

         this.kitQueries = queries;
         this.kitProtection = Map.copyOf(protection);
         this.kitMask = mask;
         this.kitCages = cages;
      }
   }

   public List<TrackedBallistics.Hit> cast(Vec3 start, Vec3 end) {
      Map<String, BodyState> poses = this.assembly.owner().physics().snapshot().bodies();
      ArrayList<TrackedBallistics.Hit> result = new ArrayList<>();
      this.kits();

      for (Entry<BodyHandle, CompoundRaycast> entry : this.kitQueries.entrySet()) {
         BodyHandle body = entry.getKey();
         BodyState pose = poses.get(body.id());
         if (pose != null) {
            for (CompoundRaycast.Interval interval : entry.getValue().intervals(pose.position(), pose.rotation(), start, end)) {
               VehicleKit.Protection p = this.kitProtection.get(interval.elementId().substring(0, interval.elementId().indexOf(47)));
               if (p != null) {
                  Vec3 point = start.lerp(end, interval.enter());
                  result.add(
                     new TrackedBallistics.Hit(
                        body,
                        body.id() + "/kit/" + interval.elementId(),
                        interval.enter(),
                        interval.exit(),
                        point,
                        interval.normal(),
                        pose.pointVelocity(point),
                        p.material(),
                        p.rawKineticMm(),
                        TrackedBallistics.Module.STRUCTURE,
                        interval.startedInside(),
                        p.rawHeatMm(),
                        true
                     )
                  );
               }
            }
         }
      }

      for (Entry<BodyHandle, CompoundRaycast> entryx : this.stowage.entrySet()) {
         BodyHandle body = entryx.getKey();
         BodyState pose = poses.get(body.id());
         if (pose != null) {
            for (CompoundRaycast.Interval intervalx : entryx.getValue().intervals(pose.position(), pose.rotation(), start, end)) {
               Vec3 point = start.lerp(end, intervalx.enter());
               result.add(
                  new TrackedBallistics.Hit(
                     body,
                     body.id() + "/" + intervalx.elementId(),
                     intervalx.enter(),
                     intervalx.exit(),
                     point,
                     intervalx.normal(),
                     pose.pointVelocity(point),
                     ArmorBallistics.Material.STEEL,
                     2.0,
                     TrackedBallistics.Module.AMMO,
                     intervalx.startedInside(),
                     2.0
                  )
               );
            }
         }
      }

      for (Entry<BodyHandle, CompoundRaycast> entryxx : this.queries.entrySet()) {
         BodyHandle body = entryxx.getKey();
         BodyState pose = poses.get(body.id());

         for (CompoundRaycast.Interval intervalx : entryxx.getValue().intervals(pose.position(), pose.rotation(), start, end)) {
            if (!intervalx.elementId().equals("hull/ballast")) {
               TrackedBallistics.Module module = module(body.id(), intervalx.elementId());
               ArmorBallistics.Material material = body.id().contains("/roller/") ? ArmorBallistics.Material.RUBBER : ArmorBallistics.Material.STEEL;
               TrackedSpec spec = this.assembly.entity().spec();
               Vec3 local = pose.rotation().conjugate().rotate(intervalx.normal());
               double thickness = armour(spec, body.id(), intervalx.elementId(), local, false);
               double heat = armour(spec, body.id(), intervalx.elementId(), local, true);
               Vec3 point = start.lerp(end, intervalx.enter());
               result.add(
                  new TrackedBallistics.Hit(
                     body,
                     body.id() + "/" + intervalx.elementId(),
                     intervalx.enter(),
                     intervalx.exit(),
                     point,
                     intervalx.normal(),
                     pose.pointVelocity(point),
                     material,
                     thickness,
                     module,
                     intervalx.startedInside(),
                     heat,
                     fitting(spec, intervalx.elementId())
                  )
               );
            }
         }
      }

      result.sort(Comparator.comparingDouble(TrackedBallistics.Hit::fraction).thenComparing(TrackedBallistics.Hit::layer));
      return List.copyOf(result);
   }

   private static TrackedBallistics.Module module(String body, String element) {
      if (element.equals("hull/engine-core")) {
         return TrackedBallistics.Module.ENGINE;
      } else if (body.contains("/link/0/") || body.contains("/roller/0/")) {
         return TrackedBallistics.Module.LEFT_TRACK;
      } else if (body.contains("/link/1/") || body.contains("/roller/1/")) {
         return TrackedBallistics.Module.RIGHT_TRACK;
      } else if (body.endsWith("/gun") || body.endsWith("/barrel")) {
         return TrackedBallistics.Module.GUN;
      } else {
         return body.endsWith("/turret") ? TrackedBallistics.Module.TURRET : TrackedBallistics.Module.STRUCTURE;
      }
   }

   public static int bit(TrackedBallistics.Module module) {
      return switch (module) {
         case LEFT_TRACK -> 1;
         case RIGHT_TRACK -> 2;
         case ENGINE -> 4;
         case GUN -> 8;
         case TURRET -> 16;
         case AMMO -> 32;
         default -> 0;
      };
   }

   public static double threshold(TrackedBallistics.Module module) {
      return switch (module) {
         case LEFT_TRACK, RIGHT_TRACK -> 6000.0;
         case ENGINE -> 6000.0;
         case GUN -> 9000.0;
         case TURRET -> 16000.0;
         case AMMO -> 12000.0;
         default -> Double.POSITIVE_INFINITY;
      };
   }

   public static double threshold(TrackedSpec spec, TrackedBallistics.Module module) {
      return threshold(module) * Math.pow(spec.mass() / 14300.0, 0.6666666666666666);
   }

   public static void apply(Bmp2Entity entity, TrackedBallistics.Hit hit, ArmorBallistics.Result result, Vec3 incoming, ArmorBallistics.Projectile profile) {
      apply(entity, hit, result, incoming, profile, null);
   }

   public static void apply(
      Bmp2Entity entity, TrackedBallistics.Hit hit, ArmorBallistics.Result result, Vec3 incoming, ArmorBallistics.Projectile profile, DamageSource source
   ) {
      PhysicsWorld world = entity.assembly().owner().physics();
      double energy = profile.energy(incoming.subtract(hit.velocity()).length());
      double strain = result.outcome() == ArmorBallistics.Outcome.PENETRATE
         ? Math.max(result.depositedJoules(), energy * 0.65)
         : result.depositedJoules() * 0.2;
      double speed = incoming.subtract(hit.velocity()).length();
      boolean through = profile.kind() == ArmorBallistics.Kind.EXPLOSIVE
         ? result.effectiveThicknessMm() < profile.penetrationMm()
         : result.outcome() == ArmorBallistics.Outcome.PENETRATE;
      double share = hit.module() != TrackedBallistics.Module.LEFT_TRACK && hit.module() != TrackedBallistics.Module.RIGHT_TRACK
         ? (
            hit.module() == TrackedBallistics.Module.ENGINE
               ? WeaponBalance.moduleShare(profile, speed)
               : (
                  hit.module() == TrackedBallistics.Module.TURRET
                     ? ModuleRules.turretShare(profile, through)
                     : (hit.module() == TrackedBallistics.Module.GUN ? ModuleRules.gunShare(profile) : Double.NaN)
               )
         )
         : WeaponBalance.trackShare(profile, speed);
      if (Double.isFinite(share)) {
         strain = share * threshold(entity.spec(), hit.module());
      }

      if (result.outcome() == ArmorBallistics.Outcome.RICOCHET) {
         strain *= 0.1;
      }

      if (hit.module() == TrackedBallistics.Module.AMMO) {
         strain = Math.min(strain, 0.5 * threshold(entity.spec(), TrackedBallistics.Module.AMMO));
      }

      if (source != null && !entity.displayMode()) {
         entity.noteAttacker(source);
      }

      if (source != null) {
         entity.damageModule(hit.module(), strain, source);
      } else {
         entity.damageModule(hit.module(), strain);
      }

      if (hit.module() == TrackedBallistics.Module.AMMO || hit.module() == TrackedBallistics.Module.ENGINE) {
         ModuleHits.struck(
            entity,
            hit.module(),
            hit.point(),
            hit.normal(),
            incoming,
            profile.kind(),
            profile.energy(result.velocity().subtract(hit.velocity()).length()),
            result.remainingPenetrationMm(),
            result.outcome() == ArmorBallistics.Outcome.PENETRATE,
            source != null ? source : entity.level().damageSources().generic(),
            hit.body().equals(entity.rig().turret())
         );
      }
   }

   public static void blast(Bmp2Entity entity, Vec3 origin, double joules, DamageSource source) {
      if (!entity.isRemoved() && Double.isFinite(joules) && !(joules <= 0.0)) {
         ru.front.field.Fleet.beforeBlast(entity, false);
         HitMarks.blast(entity, origin, joules);
         PhysicsWorld world = entity.assembly().owner().physics();
         Bmp2Rig rig = entity.rig();
         BodyState hull = world.state(rig.hull());
         EnumMap<TrackedBallistics.Module, List<Vec3>> points = new EnumMap<>(TrackedBallistics.Module.class);
         points.put(TrackedBallistics.Module.ENGINE, List.of(hull.worldPoint(entity.enginePoint())));
         points.put(TrackedBallistics.Module.TURRET, List.of(world.state(rig.turret()).position()));
         points.put(TrackedBallistics.Module.GUN, List.of(world.state(rig.barrel()).position(), world.state(rig.gun()).position()));

         for (BodyHandle body : entity.assembly().bodies()) {
            TrackedBallistics.Module module = module(body.id(), "");
            if (module == TrackedBallistics.Module.LEFT_TRACK || module == TrackedBallistics.Module.RIGHT_TRACK) {
               points.computeIfAbsent(module, k -> new ArrayList<>()).add(world.state(body).position());
            }
         }

         List<Vec3> stowed = entity.assembly().ballistics().stowagePoints();
         if (!stowed.isEmpty()) {
            points.put(TrackedBallistics.Module.AMMO, stowed);
         }

         TrackedBallistics query = entity.assembly().ballistics();

         for (Entry<TrackedBallistics.Module, List<Vec3>> entry : points.entrySet()) {
            TrackedBallistics.Module module = entry.getKey();
            double best = 0.0;

            for (Vec3 point : entry.getValue()) {
               double distance = point.subtract(origin).length() / 0.35;
               double strain = joules / (1.0 + distance * distance);
               BlockHitResult cover = entity.level().clip(new ClipContext(mc(origin), mc(point), Block.COLLIDER, Fluid.NONE, entity));
               if (cover.getType() != Type.MISS && cover.getLocation().distanceTo(mc(point)) > 0.15) {
                  strain *= 0.1;
               }

               double share = 1.0;
               double covered = -1.0;
               HashSet<String> covers = new HashSet<>();

               for (TrackedBallistics.Hit wall : query.cast(origin, point)) {
                  String screen = KitGuard.cover(wall.layer());
                  if (screen != null) {
                     if (wall.fraction() < 1.0 && !wall.startedInside() && covers.add(screen)) {
                        share *= KitGuard.fragments(entity, screen);
                     }
                  } else if ((wall.module() != module || module == TrackedBallistics.Module.TURRET && !wall.startedInside())
                     && !(wall.fraction() < covered)
                     && !(wall.fraction() >= 1.0)) {
                     covered = wall.exit();
                     share *= CrewProtection.fragmentShare(wall.material(), wall.thicknessMm());
                  }
               }

               best = Math.max(best, strain * Math.max(0.03, share));
            }

            entity.damageModule(module, best, source);
         }
      }
   }

   private static net.minecraft.world.phys.Vec3 mc(Vec3 p) {
      return new net.minecraft.world.phys.Vec3(p.x(), p.y(), p.z());
   }

   public record Hit(
      BodyHandle body,
      String layer,
      double fraction,
      double exit,
      Vec3 point,
      Vec3 normal,
      Vec3 velocity,
      ArmorBallistics.Material material,
      double thicknessMm,
      TrackedBallistics.Module module,
      boolean startedInside,
      double heatMm,
      boolean fitting
   ) {
      public Hit(
         BodyHandle body,
         String layer,
         double fraction,
         double exit,
         Vec3 point,
         Vec3 normal,
         Vec3 velocity,
         ArmorBallistics.Material material,
         double thicknessMm,
         TrackedBallistics.Module module,
         boolean startedInside,
         double heatMm
      ) {
         this(body, layer, fraction, exit, point, normal, velocity, material, thicknessMm, module, startedInside, heatMm, false);
      }

      public Hit(
         BodyHandle body,
         String layer,
         double fraction,
         double exit,
         Vec3 point,
         Vec3 normal,
         Vec3 velocity,
         ArmorBallistics.Material material,
         double thicknessMm,
         TrackedBallistics.Module module,
         boolean startedInside
      ) {
         this(body, layer, fraction, exit, point, normal, velocity, material, thicknessMm, module, startedInside, thicknessMm, false);
      }

      public boolean envelope() {
         return (this.module == TrackedBallistics.Module.STRUCTURE || this.module == TrackedBallistics.Module.TURRET)
            && !this.fitting
            && !this.layer.contains("/ptur_bk/");
      }

      public double thicknessFor(ArmorBallistics.Kind kind) {
         return kind == ArmorBallistics.Kind.HEAT ? this.heatMm : this.thicknessMm;
      }
   }

   public static enum Module {
      STRUCTURE,
      LEFT_TRACK,
      RIGHT_TRACK,
      ENGINE,
      GUN,
      TURRET,
      AMMO;
   }
}
