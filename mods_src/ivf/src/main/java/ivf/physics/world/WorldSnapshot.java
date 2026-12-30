package ivf.physics.world;

import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.util.AbstractMap;
import java.util.AbstractSet;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.AbstractMap.SimpleImmutableEntry;
import java.util.Map.Entry;
import java.util.function.BiConsumer;

public record WorldSnapshot(UUID worldId, long topologyRevision, long step, double time, Map<String, BodyState> bodies) {
   public WorldSnapshot(UUID worldId, long topologyRevision, long step, double time, Map<String, BodyState> bodies) {
      Objects.requireNonNull(worldId);
      if (step >= 0L && topologyRevision >= 0L && Double.isFinite(time) && !(time < 0.0)) {
         if (!(bodies instanceof WorldSnapshot.Sealed) && !(bodies instanceof WorldSnapshot.Placed) && !(bodies instanceof WorldSnapshot.Layered)) {
            LinkedHashMap<String, BodyState> copy = new LinkedHashMap<>(bodies);
            copy.forEach((id, state) -> {
               if (id == null || id.isBlank() || state == null) {
                  throw new IllegalArgumentException("Snapshot body");
               }
            });
            bodies = new WorldSnapshot.Sealed(copy);
         }

         this.worldId = worldId;
         this.topologyRevision = topologyRevision;
         this.step = step;
         this.time = time;
         this.bodies = bodies;
      } else {
         throw new IllegalArgumentException("Snapshot time/revision");
      }
   }

   static WorldSnapshot trusted(
      UUID worldId, long topologyRevision, long step, double time, WorldSnapshot.Places places, BodyState[] states, WorldSnapshot.Ground ground
   ) {
      return new WorldSnapshot(worldId, topologyRevision, step, time, new WorldSnapshot.Layered(places, states, ground));
   }

   static WorldSnapshot trusted(UUID worldId, long topologyRevision, long step, double time, WorldSnapshot.Places places, BodyState[] states) {
      return new WorldSnapshot(worldId, topologyRevision, step, time, new WorldSnapshot.Placed(places, states));
   }

   static WorldSnapshot trusted(UUID worldId, long topologyRevision, long step, double time, LinkedHashMap<String, BodyState> bodies) {
      return new WorldSnapshot(worldId, topologyRevision, step, time, new WorldSnapshot.Sealed(bodies));
   }

   public void validateInterval(WorldSnapshot next) {
      this.validateTopology(next);
      this.bodies.forEach((id, a) -> {
         BodyState b = next.bodies.get(id);
         if (a != b && !a.equals(b)) {
            Vec3 ca = a.rotation().conjugate().rotate(a.centerOfMass().subtract(a.position()));
            Vec3 cb = b.rotation().conjugate().rotate(b.centerOfMass().subtract(b.position()));
            if (ca.subtract(cb).length() > 1.0E-5) {
               throw new IllegalArgumentException("Changed mass layout: " + id);
            }
         }
      });
   }

   public void validateTopology(WorldSnapshot next) {
      Objects.requireNonNull(next);
      if (next.step < this.step
         || next.time < this.time
         || !this.worldId.equals(next.worldId)
         || this.topologyRevision != next.topologyRevision
         || !sameBodies(this.bodies, next.bodies)) {
         throw new IllegalArgumentException("Incompatible snapshots");
      }
   }

   private static boolean sameBodies(Map<String, BodyState> a, Map<String, BodyState> b) {
      if (a == b || a instanceof WorldSnapshot.Placed x && b instanceof WorldSnapshot.Placed y && x.places == y.places) {
         return true;
      } else if (a instanceof WorldSnapshot.Layered x && b instanceof WorldSnapshot.Layered y && x.places == y.places && x.ground == y.ground) {
         return true;
      } else if (a.size() != b.size()) {
         return false;
      } else {
         Iterator<String> i = a.keySet().iterator();
         Iterator<String> j = b.keySet().iterator();

         while (i.hasNext() && j.hasNext()) {
            if (i.next() != j.next()) {
               return a.keySet().equals(b.keySet());
            }
         }

         return true;
      }
   }

   static Vec3 localCenter(BodyState s) {
      return s.rotation().conjugate().rotate(s.centerOfMass().subtract(s.position()));
   }

   static Vec3 localCenter(BodyState a, BodyState b, double alpha) {
      Vec3 ca = localCenter(a);
      Vec3 cb = localCenter(b);
      return ca.subtract(cb).lengthSquared() <= 1.0E-20 ? ca : ca.lerp(cb, alpha);
   }

   public WorldSnapshot select(Collection<String> ids) {
      Map<String, BodyState> selected = new LinkedHashMap<>();

      for (String id : ids) {
         BodyState state = this.bodies.get(id);
         if (state == null || selected.put(id, state) != null) {
            throw new IllegalArgumentException("Missing/repeated assembly body: " + id);
         }
      }

      return new WorldSnapshot(this.worldId, this.topologyRevision, this.step, this.time, selected);
   }

   public WorldSnapshot interpolate(WorldSnapshot next, double alpha) {
      if (Double.isFinite(alpha) && !(alpha < 0.0) && !(alpha > 1.0)) {
         this.validateTopology(next);
         if (alpha == 0.0) {
            return this;
         } else if (alpha == 1.0) {
            return next;
         } else {
            Map<String, BodyState> result = new LinkedHashMap<>();
            this.bodies
               .forEach(
                  (id, a) -> {
                     BodyState b = next.bodies.get(id);
                     if (a != b && !a.equals(b)) {
                        Vec3 localCom = localCenter(a, b, alpha);
                        Quat rotation = a.rotation().slerp(b.rotation(), alpha);
                        Vec3 center = a.centerOfMass().lerp(b.centerOfMass(), alpha);
                        Vec3 position = center.subtract(rotation.rotate(localCom));
                        result.put(
                           id,
                           new BodyState(
                              position,
                              rotation,
                              center,
                              a.linearVelocity().lerp(b.linearVelocity(), alpha),
                              a.angularVelocity().lerp(b.angularVelocity(), alpha),
                              alpha == 1.0 ? b.active() : a.active()
                           )
                        );
                     } else {
                        result.put(id, a);
                     }
                  }
               );
            return new WorldSnapshot(this.worldId, this.topologyRevision, this.step, this.time + (next.time - this.time) * alpha, result);
         }
      } else {
         throw new IllegalArgumentException("Interpolation alpha");
      }
   }

   public WorldSnapshot interpolateAttached(WorldSnapshot next, double alpha, String rootId) {
      return new AttachedBlend(this, next, rootId).at(alpha);
   }

   WorldSnapshot interpolateAttachedReference(WorldSnapshot next, double alpha, String rootId) {
      if (rootId != null && this.bodies.containsKey(rootId) && next.bodies.containsKey(rootId)) {
         WorldSnapshot blended = this.interpolate(next, alpha);
         if (alpha != 0.0 && alpha != 1.0) {
            BodyState rootA = this.bodies.get(rootId);
            BodyState rootB = next.bodies.get(rootId);
            BodyState root = blended.bodies().get(rootId);
            Map<String, BodyState> result = new LinkedHashMap<>();
            blended.bodies()
               .forEach(
                  (id, independent) -> {
                     if (id.equals(rootId)) {
                        result.put(id, independent);
                     } else {
                        BodyState a = this.bodies.get(id);
                        BodyState b = next.bodies.get(id);
                        Vec3 local = rootA.rotation()
                           .conjugate()
                           .rotate(a.position().subtract(rootA.position()))
                           .lerp(rootB.rotation().conjugate().rotate(b.position().subtract(rootB.position())), alpha);
                        Quat localRot = rootA.rotation().conjugate().multiply(a.rotation()).slerp(rootB.rotation().conjugate().multiply(b.rotation()), alpha);
                        Quat worldRot = root.rotation().multiply(localRot);
                        Vec3 position = root.position().add(root.rotation().rotate(local));
                        Vec3 localCom = localCenter(a, b, alpha);
                        result.put(
                           id,
                           new BodyState(
                              position,
                              worldRot,
                              position.add(worldRot.rotate(localCom)),
                              independent.linearVelocity(),
                              independent.angularVelocity(),
                              independent.active()
                           )
                        );
                     }
                  }
               );
            return new WorldSnapshot(this.worldId, this.topologyRevision, blended.step(), blended.time(), result);
         } else {
            return blended;
         }
      } else {
         throw new IllegalArgumentException("Missing assembly root");
      }
   }

   public WorldSnapshot repose(String rootId, Vec3 origin, Quat rotation) {
      BodyState root = this.bodies.get(rootId);
      if (root != null && origin != null && rotation != null) {
         if (root.position().equals(origin) && root.rotation().equals(rotation)) {
            return this;
         } else {
            Quat delta = rotation.multiply(root.rotation().conjugate());
            Map<String, BodyState> result = new LinkedHashMap<>();
            this.bodies
               .forEach(
                  (id, state) -> {
                     Vec3 localCom = state.rotation().conjugate().rotate(state.centerOfMass().subtract(state.position()));
                     Vec3 position = origin.add(delta.rotate(state.position().subtract(root.position())));
                     Quat world = delta.multiply(state.rotation());
                     result.put(
                        id,
                        new BodyState(position, world, position.add(world.rotate(localCom)), state.linearVelocity(), state.angularVelocity(), state.active())
                     );
                  }
               );
            return new WorldSnapshot(this.worldId, this.topologyRevision, this.step, this.time, result);
         }
      } else {
         throw new IllegalArgumentException("Missing assembly root");
      }
   }

   static final class Ground {
      final String[] ids;
      final BodyState[] states;
      private volatile HashMap<String, Integer> at;

      Ground(String[] ids, BodyState[] states) {
         this.ids = ids;
         this.states = states;
      }

      BodyState get(Object key) {
         Integer i = this.places().get(key);
         return i == null ? null : this.states[i];
      }

      private HashMap<String, Integer> places() {
         HashMap<String, Integer> found = this.at;
         if (found != null) {
            return found;
         } else {
            found = new HashMap<>(this.ids.length * 4 / 3 + 1);

            for (int i = 0; i < this.ids.length; i++) {
               found.put(this.ids[i], i);
            }

            return this.at = found;
         }
      }
   }

   private static final class Layered extends AbstractMap<String, BodyState> {
      private final WorldSnapshot.Places places;
      private final BodyState[] states;
      private final WorldSnapshot.Ground ground;

      Layered(WorldSnapshot.Places places, BodyState[] states, WorldSnapshot.Ground ground) {
         this.places = places;
         this.states = states;
         this.ground = ground;
      }

      public BodyState get(Object key) {
         Integer i = this.places.at.get(key);
         return i != null ? this.states[i] : this.ground.get(key);
      }

      @Override
      public boolean containsKey(Object key) {
         return this.places.at.containsKey(key) || this.ground.places().containsKey(key);
      }

      @Override
      public int size() {
         return this.states.length + this.ground.states.length;
      }

      @Override
      public void forEach(BiConsumer<? super String, ? super BodyState> action) {
         for (int i = 0; i < this.states.length; i++) {
            action.accept(this.places.ids[i], this.states[i]);
         }

         for (int i = 0; i < this.ground.states.length; i++) {
            action.accept(this.ground.ids[i], this.ground.states[i]);
         }
      }

      @Override
      public Set<Entry<String, BodyState>> entrySet() {
         return new AbstractSet<Entry<String, BodyState>>() {
            @Override
            public int size() {
               return Layered.this.size();
            }

            @Override
            public Iterator<Entry<String, BodyState>> iterator() {
               return new Iterator<Entry<String, BodyState>>() {
                  private int next;

                  @Override
                  public boolean hasNext() {
                     return this.next < Layered.this.size();
                  }

                  public Entry<String, BodyState> next() {
                     if (!this.hasNext()) {
                        throw new NoSuchElementException();
                     } else {
                        int i = this.next++;
                        int n = Layered.this.states.length;
                        return i < n
                           ? new SimpleImmutableEntry<>(Layered.this.places.ids[i], Layered.this.states[i])
                           : new SimpleImmutableEntry<>(Layered.this.ground.ids[i - n], Layered.this.ground.states[i - n]);
                     }
                  }
               };
            }
         };
      }
   }

   private static final class Placed extends AbstractMap<String, BodyState> {
      private final WorldSnapshot.Places places;
      private final BodyState[] states;

      Placed(WorldSnapshot.Places places, BodyState[] states) {
         this.places = places;
         this.states = states;
      }

      public BodyState get(Object key) {
         Integer i = this.places.at.get(key);
         return i == null ? null : this.states[i];
      }

      @Override
      public boolean containsKey(Object key) {
         return this.places.at.containsKey(key);
      }

      @Override
      public int size() {
         return this.states.length;
      }

      @Override
      public void forEach(BiConsumer<? super String, ? super BodyState> action) {
         for (int i = 0; i < this.states.length; i++) {
            action.accept(this.places.ids[i], this.states[i]);
         }
      }

      @Override
      public Set<Entry<String, BodyState>> entrySet() {
         return new AbstractSet<Entry<String, BodyState>>() {
            @Override
            public int size() {
               return Placed.this.states.length;
            }

            @Override
            public Iterator<Entry<String, BodyState>> iterator() {
               return new Iterator<Entry<String, BodyState>>() {
                  private int next;

                  @Override
                  public boolean hasNext() {
                     return this.next < Placed.this.states.length;
                  }

                  public Entry<String, BodyState> next() {
                     if (this.next >= Placed.this.states.length) {
                        throw new NoSuchElementException();
                     } else {
                        SimpleImmutableEntry<String, BodyState> entry = new SimpleImmutableEntry<>(
                           Placed.this.places.ids[this.next], Placed.this.states[this.next]
                        );
                        this.next++;
                        return entry;
                     }
                  }
               };
            }
         };
      }
   }

   static final class Places {
      final String[] ids;
      final HashMap<String, Integer> at;

      Places(String[] ids) {
         this.ids = ids;
         this.at = new HashMap<>(ids.length * 4 / 3 + 1);

         for (int i = 0; i < ids.length; i++) {
            if (this.at.put(ids[i], i) != null) {
               throw new IllegalArgumentException("Repeated capture handle");
            }
         }
      }
   }

   private static final class Sealed extends AbstractMap<String, BodyState> {
      private final LinkedHashMap<String, BodyState> map;
      private final Map<String, BodyState> view;

      Sealed(LinkedHashMap<String, BodyState> map) {
         this.map = map;
         this.view = Collections.unmodifiableMap(map);
      }

      @Override
      public Set<Entry<String, BodyState>> entrySet() {
         return this.view.entrySet();
      }

      @Override
      public Set<String> keySet() {
         return this.view.keySet();
      }

      @Override
      public Collection<BodyState> values() {
         return this.view.values();
      }

      public BodyState get(Object key) {
         return this.map.get(key);
      }

      @Override
      public boolean containsKey(Object key) {
         return this.map.containsKey(key);
      }

      @Override
      public int size() {
         return this.map.size();
      }

      @Override
      public void forEach(BiConsumer<? super String, ? super BodyState> action) {
         this.map.forEach(action);
      }
   }
}
