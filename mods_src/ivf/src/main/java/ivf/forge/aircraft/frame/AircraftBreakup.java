package ivf.forge.aircraft.frame;

import ivf.aircraft.damage.Breakup;
import ivf.aircraft.damage.WreckRest;
import ivf.aircraft.frame.AnimationState;
import ivf.forge.aircraft.Su25Debris;
import ivf.forge.vehicle.VehicleWorld;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.world.PhysicsWorld;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Map.Entry;
import java.util.function.BooleanSupplier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;

public final class AircraftBreakup {
   public static final int MEMORY = 8;
   private static final double CRASH_SPEED = 25.0;
   private static final double ON_GROUND = 5.0;
   private static final double PLOUGHING = 2.2;
   private static final int WAIT = 40;
   private static final int PLOUGH_TICKS = 600;
   private final AircraftEntity entity;
   private final Vec3[] speeds = new Vec3[8];
   private int at;
   private final List<AircraftBreakup.Pending> pending = new ArrayList<>();
   private int waited;
   private int plough;
   private int still;
   private Object assembly;
   private double surface = Double.NaN;
   private final WreckRest rest = new WreckRest();
   private int rested;
   private Map<String, BodyState> lying = new HashMap<>();
   private Map<String, BodyState> restore = Map.of();

   AircraftBreakup(AircraftEntity entity) {
      this.entity = entity;
   }

   public void tick(VehicleWorld.Airborne assembly, PhysicsWorld world, BodyHandle root, double surface) {
      this.surface = surface;
      if (this.assembly != assembly) {
         this.assembly = assembly;
         this.pending.clear();
         Arrays.fill(this.speeds, null);
         this.waited = 0;
         this.restore = this.lying.isEmpty() ? Map.of() : Map.copyOf(this.lying);
      }

      this.speeds[this.at] = world.heldVelocity(root);
      this.at = (this.at + 1) % 8;
      if (!this.pending.isEmpty() || !this.restore.isEmpty() || this.plough != 0 || (this.entity.tickCount + this.entity.getId()) % 20 == 0) {
         List<List<BodyHandle>> groups = assembly.flyingGroups();
         if (this.entity.soot() > 0 && this.plough == 0 && ++this.rested >= 3.0) {
            this.rested = 0;
            this.rest.check(world, groups);
         }

         if (groups.size() < 2 && this.pending.isEmpty() && this.restore.isEmpty()) {
            if (!this.lying.isEmpty()) {
               this.lying.clear();
            }
         } else if (!world.frozen(root)) {
            this.waited++;
            if (!this.restore.isEmpty()) {
               this.putBack(world, root, groups);
            }

            if (!this.pending.isEmpty()) {
               this.apply(world, root, groups);
            }

            if (this.plough > 0) {
               this.plough(world, assembly.bodies());
            }

            if (this.restore.isEmpty()) {
               this.remember(world, root, groups);
            }
         }
      }
   }

   private void remember(PhysicsWorld world, BodyHandle root, List<List<BodyHandle>> groups) {
      int prefix = this.entity.physicsId().length();

      for (List<BodyHandle> group : groups) {
         if (!group.contains(root)) {
            for (BodyHandle b : group) {
               this.lying.put(b.id().substring(prefix), world.state(b));
            }
         }
      }
   }

   private void putBack(PhysicsWorld world, BodyHandle root, List<List<BodyHandle>> groups) {
      int prefix = this.entity.physicsId().length();
      HashMap<String, BodyState> left = new HashMap<>(this.restore);

      for (List<BodyHandle> group : groups) {
         if (!group.contains(root)) {
            for (BodyHandle b : group) {
               BodyState old = left.remove(b.id().substring(prefix));
               if (old != null) {
                  world.restoreLoosePose(
                     b,
                     new BodyState(
                        old.position(),
                        old.rotation(),
                        old.position().add(old.rotation().rotate(world.definition(b).mass().center())),
                        old.linearVelocity(),
                        old.angularVelocity(),
                        old.active()
                     )
                  );
               }
            }
         }
      }

      this.restore = (Map<String, BodyState>)(this.waited > 40 ? Map.of() : left);
   }

   private void apply(PhysicsWorld world, BodyHandle root, List<List<BodyHandle>> groups) {
      Iterator<AircraftBreakup.Pending> it = this.pending.iterator();

      while (it.hasNext()) {
         AircraftBreakup.Pending p = it.next();
         boolean hull = p.body().equals(root);
         if (!hull || this.pending.size() <= 1 || this.waited >= 4) {
            for (List<BodyHandle> group : groups) {
               if (group.contains(p.body()) && (hull || !group.contains(root))) {
                  push(world, group, p.motion());
                  it.remove();
                  break;
               }
            }
         }
      }

      if (this.waited > 40) {
         this.pending.clear();
      }
   }

   private static void push(PhysicsWorld world, List<BodyHandle> group, Breakup.Motion motion) {
      Vec3 c = center(world, group);

      for (BodyHandle b : group) {
         if (!world.frozen(b)) {
            BodyState s = world.state(b);
            world.restoreLoosePose(
               b,
               new BodyState(
                  s.position(), s.rotation(), s.centerOfMass(), motion.velocity().add(motion.spin().cross(s.centerOfMass().subtract(c))), motion.spin(), true
               )
            );
         }
      }
   }

   private static Vec3 center(PhysicsWorld world, List<BodyHandle> group) {
      double m = 0.0;
      Vec3 sum = Vec3.ZERO;

      for (BodyHandle b : group) {
         double k = world.aggregateMass(b).mass();
         m += k;
         sum = sum.add(world.state(b).centerOfMass().multiply(k));
      }

      return sum.multiply(1.0 / m);
   }

   private void plough(PhysicsWorld world, List<BodyHandle> bodies) {
      this.plough--;
      boolean moving = false;

      for (BodyHandle b : bodies) {
         if (!world.sleeping(b) && !world.frozen(b)) {
            BodyState s = world.state(b);
            Vec3 v = s.linearVelocity();
            double along = Math.hypot(v.x(), v.z());
            moving |= v.length() > 0.2;
            if (!(along < 0.5)) {
               Vec3 c = s.centerOfMass();
               double ground = Surface.top(this.entity.level(), c.x(), c.z());
               if (c.y() - ground < 2.2) {
                  double k = (Breakup.ploughed(along, 0.05) / along - 1.0) * world.aggregateMass(b).mass();
                  world.addImpulse(b, new Vec3(v.x() * k, 0.0, v.z() * k), c);
               }
            }
         }
      }

      this.still = moving ? 0 : this.still + 1;
      if (this.still > 20) {
         this.plough = 0;
      }
   }

   private Vec3 velocity(Vec3 now, boolean ground) {
      if (!ground) {
         return now;
      } else {
         Vec3 best = now;

         for (Vec3 v : this.speeds) {
            if (v != null && v.length() > best.length()) {
               best = v;
            }
         }

         return best;
      }
   }

   public void start(
      VehicleWorld.Airborne assembly, BodyHandle root, Vec3 burst, double fuel, List<AircraftBreakup.Member> members, List<AircraftBreakup.Loose> loose
   ) {
      this.assembly = assembly;
      PhysicsWorld world = VehicleWorld.get(this.entity.level()).physics();
      Random random = new Random(this.entity.level().random.nextLong());
      BodyState s = world.state(root);
      boolean ground = s.centerOfMass().y() - this.surface < 5.0;
      Vec3 velocity = this.velocity(world.heldVelocity(root), ground);
      double crash = ground ? Math.min(1.0, velocity.length() / 25.0) : 1.0;
      int n = members.size();
      boolean[] gone = new boolean[n];
      boolean[] off = new boolean[n];
      int count = 0;
      int likeliest = -1;

      for (int i = 0; i < n; i++) {
         AircraftBreakup.Member m = members.get(i);
         gone[i] = m.broken().getAsBoolean() || m.carrier() >= 0 && gone[m.carrier()];
         if (!gone[i]) {
            double chance = m.still() + (m.crash() - m.still()) * crash;
            off[i] = random.nextDouble() < chance;
            if (off[i]) {
               count++;
            }

            if (likeliest < 0 || chance > members.get(likeliest).still() + (members.get(likeliest).crash() - members.get(likeliest).still()) * crash) {
               likeliest = i;
            }
         }
      }

      if (count == 0 && likeliest >= 0) {
         off[likeliest] = true;
      }

      LinkedHashMap<Integer, List<BodyHandle>> groups = new LinkedHashMap<>();
      groups.put(-1, new ArrayList<>());
      HashMap<BodyHandle, Integer> index = new HashMap<>();

      for (int ix = 0; ix < n; ix++) {
         index.put(members.get(ix).body(), ix);
      }

      for (BodyHandle b : assembly.bodies()) {
         int ix = index.getOrDefault(b, -1);

         while (ix >= 0 && !off[ix] && !gone[ix]) {
            ix = members.get(ix).carrier();
         }

         if (ix < 0 || off[ix]) {
            groups.computeIfAbsent(ix, k -> new ArrayList<>()).add(b);
         }
      }

      ArrayList<Breakup.Piece> pieces = new ArrayList<>();
      ArrayList<BodyHandle> bodies = new ArrayList<>();

      for (Entry<Integer, List<BodyHandle>> e : groups.entrySet()) {
         double mass = 0.0;

         for (BodyHandle b : e.getValue()) {
            mass += world.aggregateMass(b).mass();
         }

         pieces.add(new Breakup.Piece(mass, e.getKey() < 0 ? 8.0 : members.get(e.getKey()).area(), center(world, e.getValue())));
         bodies.add(e.getKey() < 0 ? root : members.get(e.getKey()).body());
      }

      ArrayList<AircraftBreakup.Loose> flying = new ArrayList<>();
      int had = this.entity.lost();

      for (AircraftBreakup.Loose l : loose) {
         if (this.there(l, had) && random.nextDouble() < l.still() + (l.crash() - l.still()) * crash) {
            flying.add(l);
            pieces.add(new Breakup.Piece(l.kind().mass, l.kind().area(), world.state(l.body()).worldPoint(l.center())));
         }
      }

      List<Breakup.Motion> motions = Breakup.scatter(velocity, s.angularVelocity(), s.centerOfMass(), burst, Breakup.impulse(fuel), pieces, ground, random);
      this.pending.clear();
      this.waited = 0;
      this.plough = 600;
      this.still = 0;

      for (int ix = 0; ix < bodies.size(); ix++) {
         this.pending.add(new AircraftBreakup.Pending(bodies.get(ix), motions.get(ix)));
      }

      for (int ix = 0; ix < n; ix++) {
         if (off[ix]) {
            members.get(ix).tear().run();
         }
      }

      for (int ixx = 0; ixx < flying.size(); ixx++) {
         this.leave(world, flying.get(ixx), motions.get(bodies.size() + ixx), 0.15);
      }

      AircraftCrew.LOG
         .info(
            "{} breaks up at {} m/s {}: {} parts and {} pieces off",
            new Object[]{this.entity.physicsId(), Math.round(velocity.length()), ground ? "on the ground" : "in the air", bodies.size() - 1, flying.size()}
         );
   }

   public void shed(PhysicsWorld world, List<AircraftBreakup.Loose> loose) {
      int had = this.entity.lost();
      RandomSource random = this.entity.level().random;

      for (AircraftBreakup.Loose l : loose) {
         if (this.there(l, had) && random.nextDouble() < l.crash()) {
            BodyState s = world.state(l.body());
            Vec3 p = s.worldPoint(l.center());
            Vec3 spin = new Vec3(random.nextGaussian() * 2.0, random.nextGaussian() * 3.0, random.nextGaussian() * 2.0);
            this.leave(world, l, new Breakup.Motion(world.heldVelocity(l.body()).add(s.angularVelocity().cross(p.subtract(s.centerOfMass()))), spin), 0.0);
         }
      }
   }

   private boolean there(AircraftBreakup.Loose l, int had) {
      if ((had & l.kind().bit()) != 0) {
         return false;
      } else if (l.object() == null) {
         return true;
      } else {
         AnimationState a = this.entity.animations();
         int i = a.index(l.object());
         return i >= 0 && !a.gone(i);
      }
   }

   private void leave(PhysicsWorld world, AircraftBreakup.Loose l, Breakup.Motion motion, double soot) {
      BodyState s = world.state(l.body());
      Su25Debris.wreckage(
         this.entity,
         l.kind(),
         s.worldPoint(l.center()),
         s.rotation().multiply(l.turn()),
         new Breakup.Motion(motion.velocity().add(s.rotation().rotate(l.fling())), motion.spin()),
         soot
      );
      if (l.kind().bit() != 0) {
         this.entity.lose(l.kind().bit());
      }

      if (l.object() != null) {
         this.entity.jettison(l.object());
      }
   }

   public static void blades(
      List<AircraftBreakup.Loose> out,
      Su25Debris.Kind kind,
      BodyHandle body,
      Vec3 hub,
      int count,
      int blades,
      double radius,
      double speed,
      int direction,
      double still,
      RandomSource random
   ) {
      double start = random.nextDouble() * 2.0 * Math.PI;

      for (int i = 0; i < count; i++) {
         double a = start + (Math.PI * 2) * (i * blades / count) / blades;
         Quat turn = Quat.axisAngle(Vec3.Y, a);
         Vec3 way = turn.rotate(Vec3.X).multiply(direction * speed * (0.6 + 0.5 * random.nextDouble()));
         out.add(
            new AircraftBreakup.Loose(
               kind,
               body,
               hub.add(turn.rotate(new Vec3(0.0, 0.0, radius))),
               turn,
               still,
               1.0,
               null,
               way.add(new Vec3(0.0, 0.12 * speed * random.nextDouble(), 0.0))
            )
         );
      }
   }

   void save(CompoundTag tag) {
      if (!this.lying.isEmpty()) {
         CompoundTag all = new CompoundTag();

         for (Entry<String, BodyState> e : this.lying.entrySet()) {
            BodyState s = e.getValue();
            CompoundTag t = new CompoundTag();
            Vec3 p = s.position();
            Quat q = s.rotation();
            t.putDouble("x", p.x());
            t.putDouble("y", p.y());
            t.putDouble("z", p.z());
            t.putDouble("qx", q.x());
            t.putDouble("qy", q.y());
            t.putDouble("qz", q.z());
            t.putDouble("qw", q.w());
            all.put(e.getKey(), t);
         }

         tag.put("Wreckage", all);
      }
   }

   void load(CompoundTag tag) {
      this.lying = new HashMap<>();
      if (tag.contains("Wreckage", 10)) {
         CompoundTag all = tag.getCompound("Wreckage");

         for (String key : all.getAllKeys()) {
            CompoundTag t = all.getCompound(key);
            Vec3 p = new Vec3(t.getDouble("x"), t.getDouble("y"), t.getDouble("z"));
            double x = t.getDouble("qx");
            double y = t.getDouble("qy");
            double z = t.getDouble("qz");
            double w = t.getDouble("qw");
            if (this.lying.size() < 32 && Math.abs(x * x + y * y + z * z + w * w - 1.0) < 0.01) {
               this.lying.put(key, new BodyState(p, new Quat(x, y, z, w), p, Vec3.ZERO, Vec3.ZERO, true));
            }
         }
      }
   }

   public record Loose(Su25Debris.Kind kind, BodyHandle body, Vec3 center, Quat turn, double still, double crash, String object, Vec3 fling) {
      public Loose(Su25Debris.Kind kind, BodyHandle body, double still, double crash, String object) {
         this(kind, body, kind.center, Quat.IDENTITY, still, crash, object, Vec3.ZERO);
      }
   }

   public record Member(BodyHandle body, int carrier, double area, double still, double crash, BooleanSupplier broken, Runnable tear) {
   }

   private record Pending(BodyHandle body, Breakup.Motion motion) {
   }
}
