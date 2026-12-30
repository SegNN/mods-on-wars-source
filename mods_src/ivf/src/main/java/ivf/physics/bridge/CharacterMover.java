package ivf.physics.bridge;

import ivf.physics.body.BodyHandle;
import ivf.physics.math.Vec3;
import ivf.physics.world.PhysicsWorld;
import ivf.physics.world.ShapeCastHit;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public final class CharacterMover {
   public static final double SKIN = 0.001;
   public static final double SUPPORT_DISTANCE = 0.006;
   private static final double WALKABLE_Y = Math.cos(Math.toRadians(45.0));
   private final PhysicsWorld world;

   public CharacterMover(PhysicsWorld world) {
      this.world = Objects.requireNonNull(world);
   }

   public Optional<ShapeCastHit> support(CollisionBox box, Collection<BodyHandle> targets) {
      Vec3 down = new Vec3(0.0, -0.006, 0.0);
      return this.world
         .castBox(box.center(), box.halfExtents(), down, targets)
         .stream()
         .map(h -> facing(h, box, down))
         .filter(h -> h.normal().y() >= WALKABLE_Y && h.penetrationDepth() < 0.002)
         .findFirst();
   }

   static ShapeCastHit facing(ShapeCastHit hit, CollisionBox box, Vec3 motion) {
      Vec3 n = hit.normal();
      if (Math.abs(n.y()) > 0.05) {
         return hit;
      } else {
         CollisionBox at = box.moved(motion.multiply(hit.fraction()));
         Vec3 p = hit.point();
         double tolerance = hit.penetrationDepth() + 0.002;
         boolean alongX = Math.abs(n.x()) >= Math.abs(n.z());
         boolean inside = alongX
            ? p.x() > at.minimum().x() + tolerance && p.x() < at.maximum().x() - tolerance
            : p.z() > at.minimum().z() + tolerance && p.z() < at.maximum().z() - tolerance;
         if (!inside) {
            return hit;
         } else if (Math.abs(p.y() - at.minimum().y()) <= tolerance) {
            return new ShapeCastHit(hit.body(), hit.elementId(), hit.fraction(), new Vec3(0.0, 1.0, 0.0), p, hit.penetrationDepth());
         } else {
            return Math.abs(p.y() - at.maximum().y()) <= tolerance
               ? new ShapeCastHit(hit.body(), hit.elementId(), hit.fraction(), new Vec3(0.0, -1.0, 0.0), p, hit.penetrationDepth())
               : hit;
         }
      }
   }

   public CharacterMover.Movement move(
      CollisionBox box, Vec3 wanted, Collection<BodyHandle> targets, double stepHeight, boolean wasGrounded, CharacterMover.Environment environment
   ) {
      if (Double.isFinite(stepHeight) && !(stepHeight < 0.0) && !(stepHeight > 2.0)) {
         List<BodyHandle> bodies = List.copyOf(targets);
         CharacterMover.Movement base = this.slide(box, wanted, bodies, environment);
         if (stepHeight != 0.0
            && !base.unresolvedOverlap()
            && (wasGrounded || base.grounded())
            && !(wanted.y() > 0.0)
            && !(horizontal(base.displacement()) + 1.0E-10 >= horizontal(wanted))) {
            CharacterMover.Movement up = this.slide(box, new Vec3(0.0, stepHeight, 0.0), bodies, environment);
            if (!up.unresolvedOverlap() && !(up.displacement().y() < stepHeight - 0.002)) {
               CharacterMover.Movement across = this.slide(box.moved(up.displacement()), new Vec3(wanted.x(), 0.0, wanted.z()), bodies, environment);
               CharacterMover.Movement down = this.slide(
                  box.moved(up.displacement().add(across.displacement())), new Vec3(0.0, wanted.y() - stepHeight, 0.0), bodies, environment
               );
               Vec3 result = up.displacement().add(across.displacement()).add(down.displacement());
               if (!across.unresolvedOverlap()
                  && !down.unresolvedOverlap()
                  && down.grounded()
                  && !(result.y() > stepHeight + 0.001)
                  && !(horizontal(result) <= horizontal(base.displacement()) + 1.0E-10)) {
                  List<ShapeCastHit> hits = new ArrayList<>(up.contacts());
                  hits.addAll(across.contacts());
                  hits.addAll(down.contacts());
                  return new CharacterMover.Movement(result, hits, true, false);
               } else {
                  return base;
               }
            } else {
               return base;
            }
         } else {
            return base;
         }
      } else {
         throw new IllegalArgumentException("Character step height");
      }
   }

   private CharacterMover.Movement slide(CollisionBox start, Vec3 wanted, List<BodyHandle> targets, CharacterMover.Environment environment) {
      Vec3 moved = Vec3.ZERO;
      ArrayList<ShapeCastHit> contacts = new ArrayList<>();
      boolean grounded = false;
      boolean finalCheck = true;

      for (int i = 0; i < 12; i++) {
         CollisionBox box = start.moved(moved);
         Optional<ShapeCastHit> overlap = this.world
            .castBox(box.center(), box.halfExtents(), Vec3.ZERO, targets)
            .stream()
            .filter(hx -> hx.penetrationDepth() > 1.0E-5)
            .findFirst()
            .map(hx -> facing(hx, box, Vec3.ZERO));
         if (overlap.isEmpty()) {
            finalCheck = false;
            break;
         }

         ShapeCastHit hit = overlap.get();
         contacts.add(hit);
         Vec3 push = hit.normal().multiply(hit.penetrationDepth() + 0.001);
         if (moved.add(push).length() > 0.75) {
            return new CharacterMover.Movement(moved, contacts, false, true);
         }

         Vec3 safe = environment.clip(box, push);
         if (safe.subtract(push).length() > 0.001) {
            return new CharacterMover.Movement(moved, contacts, false, true);
         }

         moved = moved.add(safe);
         grounded |= hit.normal().y() >= WALKABLE_Y;
      }

      CollisionBox recovered = start.moved(moved);
      if (finalCheck
         && this.world.castBox(recovered.center(), recovered.halfExtents(), Vec3.ZERO, targets).stream().anyMatch(hx -> hx.penetrationDepth() > 1.0E-5)) {
         return new CharacterMover.Movement(moved, contacts, grounded, true);
      } else {
         Vec3 remaining = wanted;

         for (int i = 0; i < 6 && remaining.length() > 1.0E-9; i++) {
            CollisionBox boxx = start.moved(moved);
            Vec3 bounded = environment.clip(boxx, remaining);
            Optional<ShapeCastHit> hitx = this.world
               .castBox(boxx.center(), boxx.halfExtents(), bounded, targets)
               .stream()
               .map(hx -> facing(hx, boxx, bounded))
               .filter(hx -> bounded.dot(hx.normal()) < -1.0E-9)
               .findFirst();
            if (hitx.isEmpty()) {
               moved = moved.add(bounded);
               break;
            }

            ShapeCastHit h = hitx.get();
            contacts.add(h);
            double approach = -bounded.dot(h.normal());
            double fraction = Math.max(0.0, h.fraction() - 0.001 / approach);
            Vec3 advance = bounded.multiply(fraction);
            moved = moved.add(advance);
            remaining = bounded.multiply(1.0 - fraction);
            grounded |= h.normal().y() >= WALKABLE_Y && wanted.y() <= 0.0;
            if (h.normal().y() >= WALKABLE_Y && horizontal(remaining) < 1.0E-12 && remaining.y() < 0.0) {
               break;
            }

            remaining = remaining.subtract(h.normal().multiply(Math.min(0.0, remaining.dot(h.normal()))));
         }

         return new CharacterMover.Movement(moved, contacts, grounded, false);
      }
   }

   private static double horizontal(Vec3 v) {
      return v.x() * v.x() + v.z() * v.z();
   }

   @FunctionalInterface
   public interface Environment {
      Vec3 clip(CollisionBox var1, Vec3 var2);
   }

   public record Movement(Vec3 displacement, List<ShapeCastHit> contacts, boolean grounded, boolean unresolvedOverlap) {
      public Movement(Vec3 displacement, List<ShapeCastHit> contacts, boolean grounded, boolean unresolvedOverlap) {
         contacts = List.copyOf(contacts);
         this.displacement = displacement;
         this.contacts = contacts;
         this.grounded = grounded;
         this.unresolvedOverlap = unresolvedOverlap;
      }
   }
}
