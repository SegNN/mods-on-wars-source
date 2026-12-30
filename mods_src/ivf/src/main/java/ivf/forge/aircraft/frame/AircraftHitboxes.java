package ivf.forge.aircraft.frame;

import ivf.aircraft.frame.AircraftDefinition;
import ivf.aircraft.frame.AnimatedObject;
import ivf.aircraft.frame.AnimationState;
import ivf.aircraft.frame.CanopyRule;
import ivf.aircraft.frame.HitboxSpec;
import ivf.aircraft.stores.Loadout;
import ivf.forge.vehicle.VehicleWorld;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.bridge.CompoundRaycast;
import ivf.physics.geometry.ShapeChild;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.world.PhysicsWorld;
import ivf.render.scene.ShapeWireframe;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.Map.Entry;
import java.util.function.Predicate;

public final class AircraftHitboxes {
   private static final Map<AircraftEntity, AircraftHitboxes.Geometry> CACHE = Collections.synchronizedMap(new WeakHashMap<>());

   private AircraftHitboxes() {
   }

   public static List<AircraftHitboxes.Region> regions(AircraftEntity entity) {
      VehicleWorld.Airborne assembly = entity.assembly();
      List<String> stores = stores(entity);
      AircraftHitboxes.Geometry cached = CACHE.get(entity);
      if (cached != null && cached.assembly() == assembly && cached.root().equals(assembly.binding().root()) && cached.stores().equals(stores)) {
         return cached.regions();
      } else {
         AircraftHitboxes.Geometry geometry = new AircraftHitboxes.Geometry(assembly, assembly.binding().root(), stores, build(entity, assembly));
         CACHE.put(entity, geometry);
         return geometry.regions();
      }
   }

   private static List<String> stores(AircraftEntity entity) {
      ArrayList<String> out = new ArrayList<>();

      for (int i = 0; i < entity.definition().stations().size(); i++) {
         Loadout.Slot s = entity.storeSlot(i);
         out.add(s.empty() ? "" : s.type().id() + "/" + s.rounds());
      }

      return out;
   }

   private static List<AircraftHitboxes.Region> build(AircraftEntity entity, VehicleWorld.Airborne assembly) {
      AircraftDefinition definition = entity.definition();
      PhysicsWorld world = VehicleWorld.get(entity.level()).physics();
      AnimationState animations = entity.animations();
      ArrayList<AircraftHitboxes.Region> regions = new ArrayList<>();
      HashMap<String, BodyHandle> byKey = new HashMap<>();

      for (BodyHandle body : assembly.bodies()) {
         String key = AircraftDefinition.bodyKey(entity.physicsId(), body.id());
         byKey.put(key, body);
         LinkedHashMap<AircraftDefinition.Region, List<ShapeChild>> groups = new LinkedHashMap<>();

         for (ShapeChild shape : world.definition(body).shapes()) {
            AircraftDefinition.Region r = definition.classify(key, shape.elementId());
            if (r != null) {
               groups.computeIfAbsent(r, k -> new ArrayList<>()).add(shape);
            }
         }

         for (Entry<AircraftDefinition.Region, List<ShapeChild>> g : groups.entrySet()) {
            regions.add(new AircraftHitboxes.Region(new HitboxSpec(g.getKey().id(), g.getKey().kind(), key, g.getValue(), null, -1), body, -1));
         }
      }

      for (HitboxSpec spec : definition.hitboxes()) {
         BodyHandle body = byKey.get(spec.carrier());
         if (body != null) {
            regions.add(new AircraftHitboxes.Region(spec, body, spec.animated() == null ? -1 : animations.index(spec.animated())));
         }
      }

      for (int i = 0; i < definition.stations().size(); i++) {
         Loadout.Slot s = entity.storeSlot(i);
         if (!s.empty()) {
            HitboxSpec specx = definition.storeHitbox(i, s.type(), s.rounds(), s.fuel());
            BodyHandle body = byKey.get(specx.carrier());
            if (body != null) {
               regions.add(new AircraftHitboxes.Region(specx, body, -1));
            }
         }
      }

      return List.copyOf(regions);
   }

   public static BodyState place(AircraftEntity entity, AircraftHitboxes.Region region, BodyState body, double partial) {
      if (body != null && region.animation() >= 0) {
         AnimationState a = entity.animations();
         AnimatedObject.Placement placement = a.objects().get(region.animation()).at(a.amount(region.animation(), partial));
         if (placement == AnimatedObject.Placement.SHUT) {
            return body;
         } else {
            Vec3 p = body.position().add(body.rotation().rotate(placement.offset()));
            Quat q = body.rotation().multiply(placement.rotation());
            return new BodyState(p, q, p, Vec3.ZERO, Vec3.ZERO, true);
         }
      } else {
         return body;
      }
   }

   public static boolean live(AircraftEntity entity, AircraftHitboxes.Region region, double partial) {
      AnimationState a = entity.animations();
      if (region.animation() >= 0 && a.gone(region.animation())) {
         return false;
      } else if (region.kind() == HitboxSpec.Kind.SEAT) {
         CanopyRule.Spec canopy = entity.definition().canopyOf(region.spec().index());
         if (canopy == null) {
            return true;
         } else {
            int i = a.index(canopy.object());
            return i < 0 || a.gone(i) || a.amount(i, partial) >= 0.95;
         }
      } else {
         return true;
      }
   }

   public static AircraftHitboxes.Hit cast(
      AircraftEntity entity, Map<String, BodyState> poses, double partial, Vec3 start, Vec3 end, Predicate<AircraftHitboxes.Region> filter
   ) {
      AircraftHitboxes.Region best = null;
      double fraction = 1.0;

      for (AircraftHitboxes.Region region : regions(entity)) {
         if (filter.test(region) && live(entity, region, partial)) {
            BodyState pose = place(entity, region, poses.get(region.body().id()), partial);
            if (pose != null) {
               CompoundRaycast.Hit hit = region.query.cast(pose.position(), pose.rotation(), start, end);
               if (hit != null && hit.fraction() < fraction) {
                  fraction = hit.fraction();
                  best = region;
               }
            }
         }
      }

      return best == null ? null : new AircraftHitboxes.Hit(best, fraction, start.lerp(end, fraction));
   }

   public static List<AircraftHitboxes.Hit> castAll(
      AircraftEntity entity, Map<String, BodyState> poses, double partial, Vec3 start, Vec3 end, Predicate<AircraftHitboxes.Region> filter
   ) {
      ArrayList<AircraftHitboxes.Hit> out = new ArrayList<>();

      for (AircraftHitboxes.Region region : regions(entity)) {
         if (filter.test(region) && live(entity, region, partial)) {
            BodyState pose = place(entity, region, poses.get(region.body().id()), partial);
            if (pose != null) {
               CompoundRaycast.Hit hit = region.query.cast(pose.position(), pose.rotation(), start, end);
               if (hit != null) {
                  out.add(new AircraftHitboxes.Hit(region, hit.fraction(), start.lerp(end, hit.fraction())));
               }
            }
         }
      }

      out.sort(Comparator.comparingDouble(AircraftHitboxes.Hit::fraction));
      return List.copyOf(out);
   }

   private record Geometry(Object assembly, BodyHandle root, List<String> stores, List<AircraftHitboxes.Region> regions) {
   }

   public record Hit(AircraftHitboxes.Region region, double fraction, Vec3 point) {
   }

   public static final class Region {
      private final HitboxSpec spec;
      private final BodyHandle body;
      private final CompoundRaycast query;
      private final int animation;
      private List<ShapeWireframe.Edge> edges;

      Region(HitboxSpec spec, BodyHandle body, int animation) {
         this.spec = spec;
         this.body = body;
         this.animation = animation;
         this.query = new CompoundRaycast(spec.shapes());
      }

      public HitboxSpec spec() {
         return this.spec;
      }

      public HitboxSpec.Kind kind() {
         return this.spec.kind();
      }

      public String id() {
         return this.spec.id();
      }

      public BodyHandle body() {
         return this.body;
      }

      public int animation() {
         return this.animation;
      }

      public synchronized List<ShapeWireframe.Edge> edges() {
         if (this.edges == null) {
            this.edges = ShapeWireframe.compile(this.spec.shapes());
         }

         return this.edges;
      }
   }
}
