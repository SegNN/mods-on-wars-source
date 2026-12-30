package ivf.forge.aircraft.weapons;

import ivf.aircraft.weapons.Blast;
import ivf.aircraft.weapons.FlareRule;
import ivf.aircraft.weapons.HeatSource;
import ivf.aircraft.weapons.Homing;
import ivf.aircraft.weapons.IrSeeker;
import ivf.aircraft.weapons.Rocket;
import ivf.aircraft.weapons.RocketFlight;
import ivf.forge.aircraft.frame.AircraftEntity;
import ivf.forge.aircraft.frame.AircraftHitboxes;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.MountedWeapons;
import ivf.forge.vehicle.VehicleAudioNetwork;
import ivf.forge.vehicle.VehicleWorld;
import ivf.forge.vehicle.WeaponDamage;
import ivf.forge.vehicle.WeaponNetwork;
import ivf.humvee.HumveeWeaponSystem;
import ivf.humvee.VehicleAcoustics;
import ivf.humvee.acoustics.RocketAudio;
import ivf.physics.math.Vec3;
import ivf.render.projectile.ProjectilePath;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.event.TickEvent.LevelTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.level.LevelEvent.Unload;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf"
)
public final class LaunchedWeapons {
   public static final int SUBSTEPS = 4;
   public static final double TRAIL_AFTER = 0.4;
   private static long sequence = 1099511627776L;
   private static final Map<ServerLevel, List<LaunchedWeapons.Flight>> FLIGHTS = new IdentityHashMap<>();
   private static final Map<ServerLevel, List<LaunchedWeapons.Decoy>> FLARES = new IdentityHashMap<>();
   private static final Map<Long, LaunchedWeapons.Fate> FATES = new LinkedHashMap<Long, LaunchedWeapons.Fate>() {
      @Override
      protected boolean removeEldestEntry(Entry<Long, LaunchedWeapons.Fate> e) {
         return this.size() > 256;
      }
   };
   private static final Map<Long, Vec3> ENDS = new LinkedHashMap<Long, Vec3>() {
      @Override
      protected boolean removeEldestEntry(Entry<Long, Vec3> e) {
         return this.size() > 256;
      }
   };
   private static final Set<Long> DECOYED = Collections.newSetFromMap(new LinkedHashMap<Long, Boolean>() {
      @Override
      protected boolean removeEldestEntry(Entry<Long, Boolean> e) {
         return this.size() > 256;
      }
   });
   public static final int MAX_FLIGHTS = 128;
   public static final int MAX_FLARES = 96;
   public static final int FLARE_LIFE = (int)Math.round(100.0);
   public static final double FUZE_REACH = 3.0;
   private static final double SCENE_RANGE = 6000.0;
   private static final double TAILPIPE_SEARCH = 16.0;

   private LaunchedWeapons() {
   }

   private static long step(ServerLevel level) {
      VehicleWorld w = VehicleWorld.find(level);
      return w == null ? 0L : w.physics().stepIndex();
   }

   public static long launch(ServerLevel level, LaunchedWeapons.Launch l) {
      return launch(level, l, null, 0);
   }

   public static long launch(ServerLevel level, LaunchedWeapons.Launch l, LaunchedWeapons.Guidance guidance, int visual) {
      return launch(level, l, guidance, visual, false);
   }

   public static long drop(ServerLevel level, LaunchedWeapons.Launch l, int visual) {
      return launch(level, l, null, visual, true);
   }

   private static long launch(ServerLevel level, LaunchedWeapons.Launch l, LaunchedWeapons.Guidance guidance, int visual, boolean quiet) {
      Vec3 axis = l.axis().normalized();
      double s = l.rocket().spread();
      if (s > 0.0) {
         axis = axis.add(new Vec3(level.random.nextGaussian() * s, level.random.nextGaussian() * s, level.random.nextGaussian() * s)).normalized();
      }

      LaunchedWeapons.Flight flight = new LaunchedWeapons.Flight(
         l.source(), l.shooter(), new RocketFlight(l.rocket(), l.position(), axis, l.carrier()), l.blast(), l.target(), step(level)
      );
      flight.guidance = guidance;
      flight.visual = visual;
      flight.quiet = quiet;
      if (l.seeker() != null && l.rocket().guided()) {
         Vec3 at = l.target() != null && AircraftLock.entity(level, l.target()) instanceof AircraftEntity a ? centre(heat(a)) : null;
         flight.head = new IrSeeker.Track(l.seeker(), at != null && !(at.subtract(l.position()).length() < 1.0E-6) ? at.subtract(l.position()) : axis);
      }

      List<LaunchedWeapons.Flight> list = FLIGHTS.computeIfAbsent(level, k -> new ArrayList<>());
      if (list.size() >= 128) {
         end(level, list.remove(0), LaunchedWeapons.Fate.EXPIRED, false);
      }

      list.add(flight);
      FATES.put(flight.id, LaunchedWeapons.Fate.FLYING);
      WeaponFx.Warhead look = WeaponFx.of(l.blast());
      AircraftWeaponNetwork.launch(level, l.position(), flight.id, look, visual);
      if (quiet) {
         return flight.id;
      } else {
         AircraftWeaponNetwork.effect(
            l.source(),
            new MountedWeapons.Effect(
                  flight.sourceId,
                  HumveeWeaponSystem.Weapon.TOW.ordinal(),
                  l.position(),
                  axis,
                  l.carrier(),
                  null,
                  false,
                  false,
                  flight.id,
                  0,
                  null,
                  -1,
                  0,
                  false,
                  0
               )
               .at(flight.launch)
         );
         VehicleAudioNetwork.emit(
            level,
            l.rocket().guided() ? VehicleAcoustics.Kind.TOW : VehicleAcoustics.Kind.ROCKET_LAUNCH,
            l.position(),
            0.9F + level.random.nextFloat() * 0.15F,
            flight.sourceId,
            flight.launch
         );
         return flight.id;
      }
   }

   public static int flares(ServerLevel level, Entity aircraft, List<Vec3> points, Vec3 velocity) {
      List<LaunchedWeapons.Decoy> list = FLARES.computeIfAbsent(level, k -> new ArrayList<>());

      for (Vec3 p : points) {
         list.add(new LaunchedWeapons.Decoy(p, velocity));
      }

      while (list.size() > 96) {
         list.remove(0);
      }

      AircraftWeaponNetwork.flares(level, new AircraftWeaponNetwork.Flares(aircraft.getId(), points, velocity));
      VehicleAudioNetwork.emit(level, VehicleAcoustics.Kind.FLARE, points.get(0), 0.95F + level.random.nextFloat() * 0.1F);
      int after = 0;
      List<LaunchedWeapons.Flight> flights = FLIGHTS.get(level);
      if (flights == null) {
         return 0;
      } else {
         for (LaunchedWeapons.Flight f : flights) {
            if (f.head != null && (f.head.brightest() == aircraft || f.target != null && aircraft.getUUID().equals(f.target.entity()))) {
               after++;
            }
         }

         return after;
      }
   }

   public static List<net.minecraft.world.phys.Vec3> freshFlares(ServerLevel level, net.minecraft.world.phys.Vec3 near, double radius, int maxAge) {
      List<LaunchedWeapons.Decoy> list = FLARES.get(level);
      if (list == null) {
         return List.of();
      } else {
         ArrayList<net.minecraft.world.phys.Vec3> out = new ArrayList<>();
         double r2 = radius * radius;

         for (LaunchedWeapons.Decoy d : list) {
            if (d.age <= maxAge) {
               net.minecraft.world.phys.Vec3 p = new net.minecraft.world.phys.Vec3(d.position.x(), d.position.y(), d.position.z());
               if (p.distanceToSqr(near) <= r2) {
                  out.add(p);
               }
            }
         }

         return out;
      }
   }

   @SubscribeEvent
   public static void tick(LevelTickEvent event) {
      if (event.phase == Phase.END && event.level instanceof ServerLevel level) {
         advance(level);
      }
   }

   @SubscribeEvent
   public static void unloaded(Unload event) {
      FLIGHTS.remove(event.getLevel());
      FLARES.remove(event.getLevel());
   }

   public static void advance(ServerLevel level) {
      List<LaunchedWeapons.Decoy> flares = FLARES.get(level);
      if (flares != null) {
         for (LaunchedWeapons.Decoy d : flares) {
            d.velocity = FlareRule.velocity(d.velocity, 0.05);
            d.position = d.position.add(d.velocity.multiply(0.05));
            d.age++;
         }

         flares.removeIf(d -> d.age > FLARE_LIFE);
         if (flares.isEmpty()) {
            FLARES.remove(level);
         }
      }

      List<LaunchedWeapons.Flight> list = FLIGHTS.get(level);
      if (list != null) {
         List<IrSeeker.Emitter> scene = null;

         for (LaunchedWeapons.Flight f : list) {
            if (f.head != null) {
               scene = scene(level, list, FLARES.get(level));
               break;
            }
         }

         List<IrSeeker.Emitter> seen = scene;
         list.removeIf(fx -> !advance(level, fx, seen));
         if (list.isEmpty()) {
            FLIGHTS.remove(level);
         }
      }
   }

   public static int inFlight(ServerLevel level) {
      List<LaunchedWeapons.Flight> list = FLIGHTS.get(level);
      return list == null ? 0 : list.size();
   }

   public static List<LaunchedWeapons.Threat> threats(ServerLevel level) {
      ArrayList<LaunchedWeapons.Threat> out = new ArrayList<>();

      for (LaunchedWeapons.Flight f : FLIGHTS.getOrDefault(level, List.of())) {
         if (f.flight.spec().guided()) {
            UUID target = f.target == null ? null : f.target.entity();
            if (f.head != null) {
               Object seen = f.head.brightest();
               if (seen instanceof AircraftEntity a) {
                  target = a.getUUID();
               } else if (seen != null) {
                  target = null;
               }
            }

            out.add(new LaunchedWeapons.Threat(f.id, f.flight.position(), f.flight.velocity(), target, f.head == null && f.target != null && f.target.air()));
         }
      }

      return out;
   }

   public static LaunchedWeapons.Fate fate(long id) {
      return FATES.get(id);
   }

   public static Vec3 end(long id) {
      return ENDS.get(id);
   }

   public static boolean decoyed(long id) {
      return DECOYED.contains(id);
   }

   public static Vec3 position(ServerLevel level, long id) {
      List<LaunchedWeapons.Flight> list = FLIGHTS.get(level);
      if (list != null) {
         for (LaunchedWeapons.Flight f : list) {
            if (f.id == id) {
               return f.flight.position();
            }
         }
      }

      return null;
   }

   private static List<IrSeeker.Emitter> scene(ServerLevel level, List<LaunchedWeapons.Flight> flights, List<LaunchedWeapons.Decoy> flares) {
      ArrayList<IrSeeker.Emitter> out = new ArrayList<>();
      HashSet<AircraftEntity> seen = new HashSet<>();

      for (LaunchedWeapons.Flight f : flights) {
         if (f.head != null) {
            Vec3 p = f.flight.position();
            AABB box = new AABB(p.x() - 6000.0, p.y() - 6000.0, p.z() - 6000.0, p.x() + 6000.0, p.y() + 6000.0, p.z() + 6000.0);

            for (AircraftEntity a : level.getEntitiesOfClass(AircraftEntity.class, box, e -> e.isAlive() && !e.isRemoved())) {
               if (seen.add(a)) {
                  out.add(new IrSeeker.Emitter(heat(a), a.trackVelocity(), false, a));
               }
            }
         }
      }

      if (flares != null) {
         for (LaunchedWeapons.Decoy d : flares) {
            double h = d.heat();
            if (h > 0.0) {
               out.add(new IrSeeker.Emitter(List.of(HeatSource.glow(d.position, h)), d.velocity, true, d));
            }
         }
      }

      return out;
   }

   private static List<HeatSource> heat(AircraftEntity a) {
      ArrayList<HeatSource> out = new ArrayList<>();
      a.heat(out);
      return out;
   }

   private static Vec3 centre(List<HeatSource> sources) {
      double w = 0.0;
      double x = 0.0;
      double y = 0.0;
      double z = 0.0;

      for (HeatSource h : sources) {
         double i = h.intensity();
         w += i;
         x += i * h.position().x();
         y += i * h.position().y();
         z += i * h.position().z();
      }

      return w <= 0.0 ? null : new Vec3(x / w, y / w, z / w);
   }

   private static boolean advance(ServerLevel level, LaunchedWeapons.Flight f, List<IrSeeker.Emitter> scene) {
      f.age++;
      RocketFlight rf = f.flight;
      double dt = 0.0125;
      Vec3 goal = null;
      Vec3 goalVelocity = null;
      if (f.head == null && f.target != null) {
         goal = AircraftLock.position(level, f.target);
         if (goal != null) {
            goalVelocity = AircraftLock.velocity(level, f.target);
         }
      }

      if (f.guidance != null) {
         LaunchedWeapons.Aim signal = f.guidance.aim(level, rf.position());
         goal = signal == null ? null : signal.point();
         goalVelocity = signal == null ? null : signal.velocity();
         if (goal != null && Homing.offAngle(rf.velocity(), goal.subtract(rf.position())) > Math.toRadians(55.0)) {
            goal = null;
         }
      }

      List<IrSeeker.Emitter> looked = null;
      if (f.head != null) {
         looked = new ArrayList<>(scene.size());

         for (IrSeeker.Emitter e : scene) {
            if (e.tag() != f.source) {
               looked.add(e);
            }
         }
      }

      ArrayList<ProjectilePath.Node> path = new ArrayList<>();
      path.add(new ProjectilePath.Node(0.0, rf.position(), rf.velocity()));

      for (int sub = 0; sub < 4; sub++) {
         double maxTurn = rf.spec().turnRate() * dt;
         if (f.head != null) {
            IrSeeker.Look look = f.head.look(rf.position(), rf.velocity(), sub == 0 ? looked : shifted(looked, sub * dt));
            goal = look.aim();
            goalVelocity = look.velocity();
            if (look.onFlare() && !f.decoyed) {
               f.decoyed = true;
               DECOYED.add(f.id);
            }

            maxTurn = f.head.spec().maxTurn(rf.spec().turnRate(), rf.velocity().length(), dt);
         }

         Vec3 aim = goal == null ? null : Homing.lead(rf.position(), Math.max(1.0, rf.velocity().length()), goal, goalVelocity, 2.0);
         Vec3 from = rf.position();
         Vec3 to = rf.step(dt, aim, maxTurn);
         if (rf.armed()) {
            LaunchedWeapons.Hit hit = contact(level, f, from, to);
            double prox = rf.spec().proximity();
            if (prox > 0.0 && goal != null) {
               double t = closest(from, to, goal);
               Vec3 at = from.lerp(to, t);
               if (at.subtract(goal).length() <= prox && (hit == null || t < hit.fraction)) {
                  node(path, (sub + t) / 4.0, at, rf.velocity());
                  burst(level, f, at, false, LaunchedWeapons.Fate.PROXIMITY);
                  return ending(level, f, path);
               }
            }

            if (prox > 0.0 && looked != null) {
               for (IrSeeker.Emitter ex : looked) {
                  if (!ex.flare() && ex.tag() instanceof AircraftEntity a) {
                     Vec3 c = a.trackPoint().add(a.trackVelocity().multiply(sub * dt));
                     double t = closest(from, to, c);
                     Vec3 at = from.lerp(to, t);
                     if (at.subtract(c).length() <= prox + 3.0 && (hit == null || t < hit.fraction)) {
                        node(path, (sub + t) / 4.0, at, rf.velocity());
                        burst(level, f, at, false, LaunchedWeapons.Fate.PROXIMITY);
                        return ending(level, f, path);
                     }
                  }
               }
            }

            if (hit != null) {
               Vec3 at = from.lerp(to, hit.fraction);
               node(path, (sub + hit.fraction) / 4.0, at, rf.velocity());
               burst(level, f, at, hit.ground, LaunchedWeapons.Fate.CONTACT);
               return ending(level, f, path);
            }
         }

         node(path, (sub + 1.0) / 4.0, rf.position(), rf.velocity());
      }

      Vec3 p = rf.position();
      boolean gone = p.y() < level.getMinBuildHeight() - 16 || p.y() > level.getMaxBuildHeight() + 512;
      if (!rf.expired() && !gone) {
         if (f.target != null && goal == null && FATES.get(f.id) == LaunchedWeapons.Fate.FLYING && !f.decoyed) {
            FATES.put(f.id, LaunchedWeapons.Fate.FLYING);
         }

         metadata(level, f);
         AircraftWeaponNetwork.frame(
            f.source,
            new WeaponNetwork.ProjectileFrame(
               f.sourceId, f.id, HumveeWeaponSystem.Weapon.TOW.ordinal(), Math.min(2000, f.age), f.launch, new ProjectilePath(path, true)
            )
         );
         if (!f.quiet && rf.time() < rf.spec().burn() + 0.4 && f.age < 2000) {
            AircraftWeaponNetwork.effect(
               f.source,
               new MountedWeapons.Effect(
                     f.sourceId,
                     HumveeWeaponSystem.Weapon.TOW.ordinal(),
                     p,
                     rf.velocity().length() > 1.0E-6 ? rf.velocity().normalized() : Vec3.Z,
                     rf.velocity(),
                     null,
                     false,
                     false,
                     f.id,
                     f.age,
                     null,
                     -1,
                     0,
                     true
                  )
                  .at(f.launch)
            );
         }

         voice(level, f, true);
         return true;
      } else {
         if (gone || f.head == null && (f.target == null || !f.target.air())) {
            FATES.put(f.id, LaunchedWeapons.Fate.EXPIRED);
            ENDS.put(f.id, p);
         } else {
            burst(level, f, p, false, LaunchedWeapons.Fate.EXPIRED);
         }

         return ending(level, f, path);
      }
   }

   private static void voice(ServerLevel level, LaunchedWeapons.Flight f, boolean flying) {
      if (!f.quiet && (flying || f.voiced)) {
         if (!flying || !f.voiced || (f.age + f.id) % 2L == 0L) {
            RocketFlight rf = f.flight;
            VehicleAcoustics.Kind kind = rf.spec().guided() ? VehicleAcoustics.Kind.MISSILE_MOTOR : VehicleAcoustics.Kind.ROCKET_MOTOR;
            UUID id = new UUID(f.sourceId.getMostSignificantBits() ^ 330983L, f.id);
            float value = RocketAudio.pack(Math.min(999.0, rf.velocity().length()), rf.time() < rf.spec().burn());
            VehicleAudioNetwork.emit(
               level,
               new VehicleAudioNetwork.Cue(
                  level.dimension().location(),
                  kind,
                  rf.position(),
                  voiceSize(f.blast),
                  level.random.nextLong(),
                  id,
                  value,
                  flying,
                  null,
                  -1L,
                  flying ? rf.velocity() : Vec3.ZERO
               )
            );
            f.voiced = flying;
         }
      }
   }

   private static float voiceSize(Blast blast) {
      return RocketAudio.size(calibre(blast));
   }

   private static double calibre(Blast blast) {
      return switch (WeaponFx.of(blast)) {
         case S13 -> 122.0;
         case S24 -> 240.0;
         case S25 -> 340.0;
         case KH25 -> 275.0;
         case KH29 -> 400.0;
         case R60 -> 120.0;
         case R73 -> 170.0;
         case HELLFIRE -> 178.0;
         case SIDEWINDER -> 127.0;
         case GENERIC -> 70.0;
         default -> 80.0;
      };
   }

   private static boolean ending(ServerLevel level, LaunchedWeapons.Flight f, List<ProjectilePath.Node> path) {
      metadata(level, f);
      voice(level, f, false);
      AircraftWeaponNetwork.frame(
         f.source,
         new WeaponNetwork.ProjectileFrame(
            f.sourceId, f.id, HumveeWeaponSystem.Weapon.TOW.ordinal(), Math.min(2000, f.age), f.launch, new ProjectilePath(path, false)
         )
      );
      return false;
   }

   private static void metadata(ServerLevel level, LaunchedWeapons.Flight f) {
      if (f.visual != 0) {
         AircraftWeaponNetwork.flightVisual(level, f.flight.position(), f.id, WeaponFx.of(f.blast), f.visual);
      }
   }

   private static void end(ServerLevel level, LaunchedWeapons.Flight f, LaunchedWeapons.Fate fate, boolean burst) {
      FATES.put(f.id, fate);
      if (burst) {
         burst(level, f, f.flight.position(), false, fate);
      }

      List<ProjectilePath.Node> path = List.of(new ProjectilePath.Node(0.0, f.flight.position(), f.flight.velocity()));
      ending(level, f, new ArrayList<>(path));
   }

   private static void burst(ServerLevel level, LaunchedWeapons.Flight f, Vec3 at, boolean ground, LaunchedWeapons.Fate fate) {
      FATES.put(f.id, fate);
      ENDS.put(f.id, at);
      if (f.blast != null) {
         WeaponDamage.Source source = WeaponDamage.explosion(level, f.source, f.shooter, at).fired(calibre(f.blast));
         WeaponDamage.Batch batch = WeaponDamage.batch();

         try {
            if (f.blast.jet() != null && fate == LaunchedWeapons.Fate.CONTACT) {
               MountedWeapons.heatWarhead(f.source, f.shooter, at, f.flight.velocity(), f.blast.jet(), source);
            }

            AircraftBlast.detonate(level, f.source, f.shooter, at, f.blast, 0.0, ground, WeaponFx.of(f.blast), source);
         } finally {
            batch.close();
         }
      }

      if (f.head != null && f.blast != null && fate != LaunchedWeapons.Fate.EXPIRED) {
         AABB box = new AABB(at.x() - 16.0, at.y() - 16.0, at.z() - 16.0, at.x() + 16.0, at.y() + 16.0, at.z() + 16.0);
         DamageSource source = AircraftBlast.source(level, f.source, f.shooter, at);

         for (AircraftEntity a : level.getEntitiesOfClass(AircraftEntity.class, box, e -> e.isAlive() && e != f.source)) {
            a.tailpipeBurst(at, level.random, source);
         }
      }
   }

   private static void node(List<ProjectilePath.Node> path, double time, Vec3 point, Vec3 velocity) {
      double t = Math.max(0.0, Math.min(1.0, time));
      ProjectilePath.Node last = path.get(path.size() - 1);
      if (t <= last.time()) {
         path.set(path.size() - 1, new ProjectilePath.Node(last.time(), point, velocity));
      } else {
         path.add(new ProjectilePath.Node(t, point, velocity));
      }
   }

   private static List<IrSeeker.Emitter> shifted(List<IrSeeker.Emitter> scene, double dt) {
      ArrayList<IrSeeker.Emitter> out = new ArrayList<>(scene.size());

      for (IrSeeker.Emitter e : scene) {
         Vec3 d = e.velocity() == null ? Vec3.ZERO : e.velocity().multiply(dt);
         ArrayList<HeatSource> moved = new ArrayList<>(e.sources().size());

         for (HeatSource h : e.sources()) {
            moved.add(new HeatSource(h.position().add(d), h.axis(), h.intensity(), h.sharpness(), h.floor()));
         }

         out.add(new IrSeeker.Emitter(moved, e.velocity(), e.flare(), e.tag()));
      }

      return out;
   }

   private static double closest(Vec3 from, Vec3 to, Vec3 p) {
      Vec3 d = to.subtract(from);
      double l = d.lengthSquared();
      return l < 1.0E-12 ? 0.0 : Math.max(0.0, Math.min(1.0, p.subtract(from).dot(d) / l));
   }

   private static LaunchedWeapons.Hit contact(ServerLevel level, LaunchedWeapons.Flight f, Vec3 from, Vec3 to) {
      double length = to.subtract(from).length();
      if (length < 1.0E-9) {
         return null;
      } else {
         net.minecraft.world.phys.Vec3 a = mc(from);
         net.minecraft.world.phys.Vec3 b = mc(to);
         LaunchedWeapons.Hit best = null;
         BlockHitResult block = new AircraftLock.Loaded(level).clip(new ClipContext(a, b, Block.COLLIDER, Fluid.ANY, (Entity)null));
         if (block.getType() != Type.MISS) {
            best = new LaunchedWeapons.Hit(block.getLocation().distanceTo(a) / length, true);
         }

         AABB box = new AABB(a, b).inflate(1.0);

         for (Entity e : level.getEntities(
            (Entity)null,
            box,
            ex -> ex.isAlive()
               && ex != f.source
               && ex.getRootVehicle() != f.source
               && !(ex instanceof AircraftEntity)
               && (ex instanceof HumveeEntity || ex instanceof Bmp2Entity || ex instanceof LivingEntity && !(ex instanceof Player p && p.isSpectator()))
         )) {
            Optional<net.minecraft.world.phys.Vec3> clip = e.getBoundingBox().inflate(0.2).clip(a, b);
            if (!clip.isEmpty()) {
               double t = clip.get().distanceTo(a) / length;
               if (best == null || t < best.fraction) {
                  best = new LaunchedWeapons.Hit(t, e instanceof HumveeEntity || e instanceof Bmp2Entity);
               }
            }
         }

         for (AircraftEntity air : level.getEntitiesOfClass(AircraftEntity.class, box.inflate(15.0), ex -> ex != f.source && ex.isAlive())) {
            AircraftHitboxes.Hit hit = air.hitboxCast(from, to);
            if (hit != null && (best == null || hit.fraction() < best.fraction)) {
               best = new LaunchedWeapons.Hit(hit.fraction(), false);
            }
         }

         return best;
      }
   }

   private static net.minecraft.world.phys.Vec3 mc(Vec3 v) {
      return new net.minecraft.world.phys.Vec3(v.x(), v.y(), v.z());
   }

   public record Aim(Vec3 point, Vec3 velocity) {
   }

   private static final class Decoy {
      Vec3 position;
      Vec3 velocity;
      int age;

      Decoy(Vec3 p, Vec3 v) {
         this.position = p;
         this.velocity = v;
      }

      double heat() {
         return IrSeeker.flare(this.age * 0.05, 5.0);
      }
   }

   public static enum Fate {
      FLYING,
      CONTACT,
      PROXIMITY,
      EXPIRED,
      LOST;
   }

   private static final class Flight {
      final long id = ++LaunchedWeapons.sequence;
      final Entity source;
      final UUID sourceId;
      final LivingEntity shooter;
      final RocketFlight flight;
      final Blast blast;
      final long launch;
      AircraftLock.Lock target;
      boolean decoyed;
      boolean voiced;
      boolean quiet;
      int age;
      int visual;
      IrSeeker.Track head;
      LaunchedWeapons.Guidance guidance;

      Flight(Entity source, LivingEntity shooter, RocketFlight flight, Blast blast, AircraftLock.Lock target, long launch) {
         this.source = source;
         this.sourceId = source.getUUID();
         this.shooter = shooter;
         this.flight = flight;
         this.blast = blast;
         this.target = target;
         this.launch = launch;
      }
   }

   @FunctionalInterface
   public interface Guidance {
      LaunchedWeapons.Aim aim(ServerLevel var1, Vec3 var2);
   }

   private record Hit(double fraction, boolean ground) {
   }

   public record Launch(
      Entity source, LivingEntity shooter, Rocket rocket, Blast blast, Vec3 position, Vec3 axis, Vec3 carrier, AircraftLock.Lock target, IrSeeker seeker
   ) {
      public Launch(Entity source, LivingEntity shooter, Rocket rocket, Blast blast, Vec3 position, Vec3 axis, Vec3 carrier, AircraftLock.Lock target) {
         this(source, shooter, rocket, blast, position, axis, carrier, target, null);
      }
   }

   public record Threat(long id, Vec3 position, Vec3 velocity, UUID target, boolean radar) {
   }
}
