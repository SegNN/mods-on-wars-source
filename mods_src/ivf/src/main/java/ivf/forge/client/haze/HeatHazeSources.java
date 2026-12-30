package ivf.forge.client.haze;

import ivf.aircraft.ah1z.Ah1zFlight;
import ivf.aircraft.ah1z.Ah1zPoints;
import ivf.aircraft.airframe.Su25Geometry;
import ivf.aircraft.f16.F16Plume;
import ivf.aircraft.f16.F16Points;
import ivf.aircraft.mi8.Mi8Flight;
import ivf.aircraft.mi8.Mi8Points;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.Su25Network;
import ivf.forge.aircraft.ah1z.Ah1zEntity;
import ivf.forge.aircraft.f16.F16Entity;
import ivf.forge.aircraft.f16.F16Network;
import ivf.forge.aircraft.mi8.Mi8Entity;
import ivf.forge.client.IrisCompat;
import ivf.forge.client.particle.VehicleParticleClient;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.VehicleNetwork;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.VehicleExhaust;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import ivf.physics.tracks.TrackedSpec;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;

final class HeatHazeSources {
   static final int MAX = 32;
   static final int PACK_MAX = 8;
   private static final Set<UUID> SEEN = new HashSet<>();
   private static final Vec3 UP = new Vec3(0.0, 1.0, 0.0);
   private static final Vec3[] SU25_NOZZLES = new Vec3[]{Su25Geometry.ENGINE_LEFT.nozzle(), Su25Geometry.ENGINE_RIGHT.nozzle()};
   private static final Vec3 TRACKED_EXHAUST = new Vec3(-1.48103, 2.5237, 1.77453);
   private static final double DECK_ABOVE_ENGINE = 0.9;
   private static final double SU25_FAR = 420.0;
   private static final double AH1Z_FAR = 260.0;
   private static final double EXHAUST_FAR = 70.0;
   private static final double DECK_FAR = 60.0;
   private static final double FIRE_FAR = 180.0;
   private static final Map<UUID, Double> WARMTH = new HashMap<>();
   private static final Map<Long, double[]> FIRES = new HashMap<>();
   private static long lastNanos;
   private static final List<HeatHazeSources.Source> LIST = new ArrayList<>();

   private HeatHazeSources() {
   }

   static void clear() {
      WARMTH.clear();
      FIRES.clear();
      LIST.clear();
      lastNanos = 0L;
   }

   static void fire(Vec3 point, double size) {
      long key = Math.round(point.x() * 1.5) & 2097151L | (Math.round(point.y() * 1.5) & 2097151L) << 21 | (Math.round(point.z() * 1.5) & 2097151L) << 42;
      double[] f = FIRES.get(key);
      long until = System.nanoTime() + 700000000L;
      if (f == null) {
         FIRES.put(key, new double[]{point.x(), point.y(), point.z(), size, until});
      } else {
         f[3] = Math.max(f[3] * 0.98, size);
         f[4] = until;
      }
   }

   static List<HeatHazeSources.Source> gather(float partial, net.minecraft.world.phys.Vec3 camera) {
      LIST.clear();
      Minecraft mc = Minecraft.getInstance();
      ClientLevel level = mc.level;
      if (level == null) {
         return LIST;
      } else {
         long now = System.nanoTime();
         double dt = lastNanos == 0L ? 0.0 : Math.min(0.25, (now - lastNanos) * 1.0E-9);
         lastNanos = now;
         Vec3 cam = new Vec3(camera.x, camera.y, camera.z);
         Set<UUID> seen = SEEN;
         seen.clear();
         Entity own = mc.player != null && mc.options.getCameraType().isFirstPerson() ? mc.player.getRootVehicle() : null;
         if (own == mc.player) {
            own = null;
         }

         for (Entity entity : level.entitiesForRendering()) {
            if (!entity.isRemoved()) {
               if (entity == own) {
                  seen.add(entity.getUUID());
               } else {
                  double d = Math.sqrt(entity.distanceToSqr(camera));

                  try {
                     if (entity instanceof Su25Entity e && d < 450.0) {
                        su25(e, partial, cam);
                     } else if (entity instanceof Ah1zEntity e && d < 280.0) {
                        ah1z(e, partial, cam);
                     } else if (entity instanceof Mi8Entity e && d < 280.0) {
                        mi8(e, partial, cam);
                     } else if (entity instanceof F16Entity e && d < 450.0) {
                        f16(e, partial, cam);
                     } else if (entity instanceof HumveeEntity h && d < 80.0) {
                        seen.add(h.getUUID());
                        humvee(h, partial, cam, dt);
                     } else if (entity instanceof Bmp2Entity b && d < 80.0) {
                        seen.add(b.getUUID());
                        tracked(b, partial, cam, dt);
                     }
                  } catch (RuntimeException var21) {
                  }
               }
            }
         }

         WARMTH.keySet().retainAll(seen);
         Iterator<double[]> it = FIRES.values().iterator();

         while (it.hasNext()) {
            double[] f = it.next();
            if (f[4] < now) {
               it.remove();
            } else {
               Vec3 at = new Vec3(f[0], f[1], f[2]);
               double size = Math.max(0.6, Math.min(4.0, f[3]));
               add(
                  at.add(new Vec3(0.0, 0.2, 0.0)),
                  at.add(new Vec3(0.0, 3.0 + 3.0 * size, 0.0)),
                  0.8 * size,
                  1.7 * size,
                  new Vec3(0.0, 2.6, 0.0),
                  0.0065,
                  2.8,
                  0.06,
                  0.45,
                  cam,
                  180.0
               );
            }
         }

         LIST.sort(Comparator.comparingDouble(HeatHazeSources.Source::distance));
         int max = IrisCompat.shaderPackInUse() ? 8 : 32;
         if (LIST.size() > max) {
            LIST.subList(max, LIST.size()).clear();
         }

         return LIST;
      }
   }

   private static void su25(Su25Entity e, float partial, Vec3 cam) {
      Su25Network.State shown = e.shown();
      boolean forced = !Double.isNaN(HeatHazeLook.forcedSpool);
      if (shown != null && (shown.enginesOn() || forced) && !e.wreckStage().destroyed()) {
         BodyState root = e.assembly().binding().renderFrame(partial).snapshot().bodies().get(e.assembly().fuselage().id());
         if (root != null) {
            Vec3 back = root.rotation().rotate(new Vec3(0.0, 0.0, -1.0));
            double speed = root.linearVelocity().length();
            double slow = Math.max(0.0, 1.0 - speed / 60.0);

            for (int i = 0; i < 2; i++) {
               double spool = forced ? HeatHazeLook.forcedSpool : Math.max(0.0, Math.min(1.05, i == 0 ? shown.spoolLeft() : shown.spoolRight()));
               double length = 5.0 + 19.0 * spool * spool;
               double strength = 0.0019 + 0.0026 * spool * spool;
               Vec3 a = root.worldPoint(SU25_NOZZLES[i]).add(back.multiply(0.15));
               Vec3 b = a.add(back.multiply(length)).add(UP.multiply(length * 0.07 * slow));
               add(a, b, 0.42, 0.42 + 0.11 * length, back.multiply(14.0 + 46.0 * spool).add(UP.multiply(0.6)), strength, 3.2, 0.05, 0.5, cam, 420.0);
            }
         }
      }
   }

   private static void f16(F16Entity e, float partial, Vec3 cam) {
      F16Network.State shown = e.shown();
      boolean forced = !Double.isNaN(HeatHazeLook.forcedSpool);
      if (shown != null && (shown.engineOn() || forced) && !e.wreckStage().destroyed()) {
         BodyState root = e.assembly().binding().renderFrame(partial).snapshot().bodies().get(e.assembly().fuselage().id());
         if (root != null) {
            Vec3 back = root.rotation().rotate(new Vec3(0.0, 0.0, -1.0));
            double speed = root.linearVelocity().length();
            double slow = Math.max(0.0, 1.0 - speed / 60.0);
            double spool = forced ? HeatHazeLook.forcedSpool : Math.max(0.0, Math.min(1.05, (double)shown.rpm()));
            double ab = Math.max(0.0F, Math.min(1.0F, shown.afterburner()));
            double p = F16Plume.power(spool);
            double length = F16Plume.hazeLength(spool, ab);
            double strength = 0.0019 + 0.0026 * p * p + 0.0015 * ab;
            Vec3 a = root.worldPoint(F16Points.NOZZLE_EXIT).add(back.multiply(0.15));
            Vec3 b = a.add(back.multiply(length)).add(UP.multiply(length * 0.07 * slow));
            add(a, b, 0.62, 0.62 + 0.11 * length, back.multiply(14.0 + 46.0 * p + 30.0 * ab).add(UP.multiply(0.6)), strength, 3.0, 0.05, 0.5, cam, 420.0);
         }
      }
   }

   private static void ah1z(Ah1zEntity e, float partial, Vec3 cam) {
      BodyState root = e.assembly().binding().renderFrame(partial).snapshot().bodies().get(e.assembly().binding().root().id());
      if (root != null) {
         Ah1zFlight fm = e.assembly().flightModel();
         int flags = e.damageFlags();

         for (int i = 0; i < 2; i++) {
            boolean burning = (flags & 1 << 20 + i) != 0;
            double ng = fm != null ? Math.max(0.0, Math.min(1.05, fm.model().engine(i).ng())) : (e.drive().running(i) ? 0.8 : 0.0);
            boolean forced = !Double.isNaN(HeatHazeLook.forcedNg);
            if (forced) {
               ng = HeatHazeLook.forcedNg;
            }

            if (burning || (e.drive().running(i) || forced) && !(ng < 0.05)) {
               double side = i == 0 ? 1.0 : -1.0;
               double heat = burning ? 1.0 : ng * ng * ng;
               Vec3 out = root.rotation().rotate(new Vec3(0.55 * side, 0.55, -0.63).normalized());
               Vec3 down = root.rotation().rotate(new Vec3(0.0, -1.0, -0.35).normalized());
               double length = 4.5 + 7.0 * heat;
               Vec3 a = root.worldPoint(i == 0 ? Ah1zPoints.EXHAUST_LEFT : Ah1zPoints.EXHAUST_RIGHT);
               Vec3 b = a.add(out.multiply(length * 0.45)).add(down.multiply(length * 0.55 * (!e.drive().running(i) && !forced ? 0.2 : 1.0)));
               add(a, b, 0.3, 0.3 + 0.17 * length, out.multiply(5.0 + 9.0 * heat).add(down.multiply(3.0)), 0.0034 + 0.008 * heat, 3.4, 0.06, 0.5, cam, 260.0);
            }
         }
      }
   }

   private static void mi8(Mi8Entity e, float partial, Vec3 cam) {
      BodyState root = e.assembly().binding().renderFrame(partial).snapshot().bodies().get(e.assembly().binding().root().id());
      if (root != null) {
         Mi8Flight fm = e.assembly().flightModel();
         int flags = e.damageFlags();

         for (int i = 0; i < 2; i++) {
            boolean burning = (flags & 1 << 20 + i) != 0;
            double ng = fm != null ? Math.max(0.0, Math.min(1.05, fm.model().engine(i).ng())) : (e.drive().running(i) ? 0.8 : 0.0);
            boolean forced = !Double.isNaN(HeatHazeLook.forcedNg);
            if (forced) {
               ng = HeatHazeLook.forcedNg;
            }

            if (burning || (e.drive().running(i) || forced) && !(ng < 0.05)) {
               double side = i == 0 ? 1.0 : -1.0;
               double heat = burning ? 1.0 : ng * ng * ng;
               double wash = e.drive().rotor();
               Vec3 out = root.rotation().rotate(new Vec3(0.85 * side, 0.15, -0.5).normalized());
               Vec3 down = root.rotation().rotate(new Vec3(0.0, -1.0, -0.5).normalized());
               double length = 5.0 + 9.0 * heat;
               Vec3 a = root.worldPoint(i == 0 ? Mi8Points.EXHAUST_LEFT : Mi8Points.EXHAUST_RIGHT);
               Vec3 b = a.add(out.multiply(length * 0.5)).add(down.multiply(length * 0.5 * Math.max(0.2, wash)));
               add(
                  a,
                  b,
                  0.32,
                  0.32 + 0.18 * length,
                  out.multiply(7.0 + 12.0 * heat).add(down.multiply(4.0 * wash)),
                  0.004 + 0.009 * heat,
                  3.4,
                  0.06,
                  0.5,
                  cam,
                  260.0
               );
            }
         }
      }
   }

   private static void humvee(HumveeEntity h, float partial, Vec3 cam, double dt) {
      VehicleNetwork.State t = h.telemetry;
      if (t != null) {
         VehicleWorld world = VehicleWorld.find(h.level());
         if (world != null) {
            BodyState root = world.rendered(h, partial).snapshot().bodies().get(h.physicsId() + "/chassis");
            if (root != null) {
               double load = t.running() ? Math.max(0.0F, Math.min(1.0F, t.throttle())) : 0.0;
               double warmth = warm(h.getUUID(), t.running(), load, dt);
               if (t.running()) {
                  for (VehicleExhaust.Pipe pipe : VehicleExhaust.of(h.variant())) {
                     exhaust(root.worldPoint(pipe.point()), root.rotation().rotate(pipe.out()), root.linearVelocity(), load, pipe.size(), 1.0, cam);
                  }
               }

               if (warmth > 0.04) {
                  Vec3 deck = VehicleParticleClient.engineDeck(h, root);
                  if (deck != null && deck.y() - h.variant().enginePoint().y() > 0.9) {
                     deck = null;
                  }

                  if (deck != null) {
                     Vec3 at = root.worldPoint(deck);
                     deck(at, h.variant().bike() ? 0.25 : 0.75, warmth, root.linearVelocity(), cam);
                  }
               }
            }
         }
      }
   }

   private static void tracked(Bmp2Entity b, float partial, Vec3 cam, double dt) {
      BodyState root = b.assembly().binding().renderFrame(partial).snapshot().bodies().get(b.rig().hull().id());
      if (root != null) {
         double speed = root.linearVelocity().length();
         double load = b.running() ? Math.min(1.0, 0.35 + speed / 10.0) : 0.0;
         double warmth = warm(b.getUUID(), b.running(), load, dt);
         if (b.running()) {
            for (HeatHazeSources.TrackedPipe pipe : trackedPipes(b.spec())) {
               exhaust(
                  root.worldPoint(pipe.point()),
                  root.rotation().rotate(pipe.out()),
                  root.linearVelocity(),
                  load,
                  pipe.size(),
                  pipe.family().equals("abrams") ? 2.0 : (pipe.family().equals("t72") ? 1.3 : 1.15),
                  cam
               );
            }
         }

         if (warmth > 0.04) {
            TrackedSpec spec = b.spec();
            Vec3 top = spec.engine().add(new Vec3(0.0, spec.engineHalf().y() + 0.05, 0.0));
            deck(
               root.worldPoint(top),
               Math.max(0.6, Math.min(1.3, Math.max(spec.engineHalf().x(), spec.engineHalf().z()) * 0.9)),
               warmth * 1.3,
               root.linearVelocity(),
               cam
            );
         }
      }
   }

   static List<HeatHazeSources.TrackedPipe> trackedPipes(TrackedSpec spec) {
      Vec3 e = spec.engine();
      Vec3 half = spec.engineHalf();
      String var3 = spec.family();

      return switch (var3) {
         case "t72" -> List.of(
            new HeatHazeSources.TrackedPipe(new Vec3(e.x() + half.x() + 0.9, e.y() + 0.35, e.z() + 0.55), new Vec3(1.0, 0.25, 0.0).normalized(), 1.6, "t72")
         );
         case "bradley" -> List.of(
            new HeatHazeSources.TrackedPipe(new Vec3(e.x() - half.x() - 0.7, e.y() + 0.35, e.z()), new Vec3(-1.0, 0.3, 0.0).normalized(), 1.5, "bradley")
         );
         case "abrams" -> List.of(
            new HeatHazeSources.TrackedPipe(new Vec3(e.x(), e.y() - 0.05, e.z() - half.z() - 0.3), new Vec3(0.0, -0.15, -1.0).normalized(), 3.0, "abrams")
         );
         case "t64", "t84" -> List.of(
            new HeatHazeSources.TrackedPipe(new Vec3(e.x() + 0.55, e.y() + 0.15, e.z() - half.z() - 0.4), new Vec3(0.0, 0.15, -1.0).normalized(), 1.5, "t72")
         );
         case "leopard" -> List.of(
            new HeatHazeSources.TrackedPipe(new Vec3(e.x() + 0.8, e.y() - 0.05, e.z() - half.z() - 0.5), new Vec3(0.0, -0.1, -1.0).normalized(), 2.0, "leopard"),
            new HeatHazeSources.TrackedPipe(new Vec3(e.x() - 0.8, e.y() - 0.05, e.z() - half.z() - 0.5), new Vec3(0.0, -0.1, -1.0).normalized(), 2.0, "leopard")
         );
         case "cv90" -> List.of(new HeatHazeSources.TrackedPipe(new Vec3(-2.0, 1.45, 2.2), new Vec3(-1.0, 0.3, 0.0).normalized(), 1.5, "bradley"));
         case "leclerc" -> List.of(new HeatHazeSources.TrackedPipe(new Vec3(1.72, 2.08, -4.3), new Vec3(0.0, 1.0, -0.2).normalized(), 2.0, "leopard"));
         default -> List.of(new HeatHazeSources.TrackedPipe(TRACKED_EXHAUST, new Vec3(-1.0, 0.0, 0.0), 1.5, spec.family()));
      };
   }

   private static double warm(UUID id, boolean running, double load, double dt) {
      double w = WARMTH.getOrDefault(id, running ? 0.3 : 0.0);
      if (!Double.isNaN(HeatHazeLook.forcedWarmth)) {
         w = HeatHazeLook.forcedWarmth;
      }

      double target = running ? 0.35 + 0.65 * load : 0.0;
      double tau = target > w ? 40.0 : 180.0;
      w += (target - w) * Math.min(1.0, dt / tau);
      WARMTH.put(id, w);
      return w;
   }

   private static void exhaust(Vec3 pipe, Vec3 out, Vec3 velocity, double load, double scale, double hot, Vec3 cam) {
      double heat = 0.35 + 0.65 * load;
      Vec3 drift = velocity.multiply(-0.12);
      Vec3 b = pipe.add(out.multiply(0.6 * scale)).add(UP.multiply(0.75 + 0.35 * Math.min(scale, 1.6))).add(drift);
      add(
         pipe,
         b,
         0.07 * scale,
         0.4 * scale,
         out.multiply(2.5).add(UP.multiply(1.2)),
         0.0095 * hot * heat,
         5.0 / Math.max(1.0, scale * 0.7),
         0.05,
         0.45,
         cam,
         70.0
      );
   }

   private static void deck(Vec3 at, double radius, double warmth, Vec3 velocity, Vec3 cam) {
      Vec3 b = at.add(UP.multiply(0.9)).add(velocity.multiply(-0.08));
      add(at.add(UP.multiply(0.05)), b, radius, radius * 1.15, new Vec3(0.0, 0.8, 0.0), 0.005 * Math.min(1.3, warmth), 3.6, 0.12, 0.4, cam, 60.0);
   }

   private static void add(
      Vec3 a, Vec3 b, double ra, double rb, Vec3 flow, double strength, double frequency, double fadeIn, double fadeOut, Vec3 cam, double far
   ) {
      Vec3 mid = a.add(b).multiply(0.5);
      double d = mid.subtract(cam).length();
      if (!(d > far)) {
         double fade = Math.min(1.0, (far - d) / (far * 0.2));
         LIST.add(new HeatHazeSources.Source(a, b, ra, rb, flow, strength * fade, frequency, fadeIn, fadeOut, d));
      }
   }

   record Source(Vec3 a, Vec3 b, double ra, double rb, Vec3 flow, double strength, double frequency, double fadeIn, double fadeOut, double distance) {
   }

   record TrackedPipe(Vec3 point, Vec3 out, double size, String family) {
   }
}
