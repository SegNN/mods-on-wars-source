package ivf.forge.aircraft.mi8;

import ivf.forge.vehicle.VehicleAudioNetwork;
import ivf.humvee.VehicleAcoustics;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.world.PhysicsWorld;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf"
)
public final class Mi8CrashFlight {
   public static final int WAITING = 0;
   public static final int FLYING = 1;
   public static final int FAILING = 2;
   public static final int FALLING = 3;
   public static final int DOWN = 4;
   public static final int OFF = 5;
   private static final TicketType<ChunkPos> PATH = TicketType.create("ivf_crash_flight", Comparator.comparingLong(ChunkPos::toLong), 100);
   private static final double DT = 0.05;
   private static final double LOW = 22.0;
   private static final double CLIMB = 8.0;
   private static final double FAIL_SECONDS = 5.0;
   private static final double SINK = 3.2;
   private static final double SINK_MOST = 24.0;
   private static final double SLOWEST = 5.0;
   private static final int LAND_WAIT = 600;
   private static final int KEEP = 1200;
   private static final int SETTLE = 400;
   private static final Map<Integer, Mi8CrashFlight.Flight> FLIGHTS = new LinkedHashMap<>();
   private static int next = 1;

   private Mi8CrashFlight() {
   }

   public static int start(ServerLevel level, double fromX, double fromZ, double toX, double toZ, double height, double speed) {
      int id = next++;
      FLIGHTS.put(id, new Mi8CrashFlight.Flight(level, fromX, fromZ, toX, toZ, Math.max(30.0, Math.min(150.0, height)), Math.max(15.0, Math.min(60.0, speed))));
      return id;
   }

   public static double[] state(int id) {
      Mi8CrashFlight.Flight f = FLIGHTS.get(id);
      return f == null ? null : new double[]{f.phase, f.at.x(), f.at.y(), f.at.z()};
   }

   public static Entity entity(int id) {
      Mi8CrashFlight.Flight f = FLIGHTS.get(id);
      return f == null ? null : f.entity;
   }

   public static boolean stop(int id) {
      Mi8CrashFlight.Flight f = FLIGHTS.remove(id);
      if (f == null) {
         return false;
      } else {
         if (f.entity != null && !f.entity.isRemoved() && !f.entity.wrecked()) {
            f.entity.discard();
         }

         return true;
      }
   }

   @SubscribeEvent
   public static void tick(ServerTickEvent e) {
      if (e.phase == Phase.START && !FLIGHTS.isEmpty()) {
         Iterator<Mi8CrashFlight.Flight> it = FLIGHTS.values().iterator();

         while (it.hasNext()) {
            Mi8CrashFlight.Flight f = it.next();

            try {
               step(f);
            } catch (RuntimeException var4) {
               Mi8Assembly.LOG.warn("MI8 crash flight stopped: {}", var4.toString(), var4);
               if (f.entity != null && !f.entity.isRemoved() && !f.entity.wrecked()) {
                  f.entity.discard();
               }

               f.phase(5);
            }

            f.ticks++;
            f.phaseTicks++;
            if ((f.phase == 4 || f.phase == 5) && f.phaseTicks > 1200) {
               it.remove();
            }
         }
      }
   }

   @SubscribeEvent
   public static void stopped(ServerStoppedEvent e) {
      FLIGHTS.clear();
   }

   private static void ticket(Mi8CrashFlight.Flight f, double x, double z) {
      ChunkPos c = new ChunkPos((int)Math.floor(x) >> 4, (int)Math.floor(z) >> 4);
      f.level.getChunkSource().addRegionTicket(PATH, c, 4, c);
   }

   private static boolean land(Mi8CrashFlight.Flight f, double x, double z) {
      int cx = (int)Math.floor(x) >> 4;
      int cz = (int)Math.floor(z) >> 4;

      for (int i = -1; i <= 1; i++) {
         for (int k = -1; k <= 1; k++) {
            if (f.level.getChunkSource().getChunkNow(cx + i, cz + k) == null) {
               return false;
            }
         }
      }

      return f.level.isPositionEntityTicking(new BlockPos((int)Math.floor(x), 64, (int)Math.floor(z)));
   }

   private static double ground(Mi8CrashFlight.Flight f, double x, double z) {
      int bx = (int)Math.floor(x);
      int bz = (int)Math.floor(z);
      LevelChunk c = f.level.getChunkSource().getChunkNow(bx >> 4, bz >> 4);
      return c == null ? Double.NaN : c.getHeight(Types.MOTION_BLOCKING, bx & 15, bz & 15) + 1;
   }

   private static void step(Mi8CrashFlight.Flight f) {
      if (f.phase != 5) {
         if (f.phase == 4) {
            if (f.phaseTicks <= 400) {
               if (f.ticks % 40 == 0) {
                  ticket(f, f.at.x(), f.at.z());
               }

               if (f.entity != null && !f.entity.isRemoved()) {
                  BodyState s = f.entity.assembly().owner().physics().state(f.entity.assembly().fuselage());
                  f.at = s.position();
               }
            }
         } else {
            if (f.ticks % 10 == 0) {
               double left = left(f);
               double reach = Math.min(left + 32.0, f.cruise * 8.0);

               for (double d = 0.0; d <= reach; d += 48.0) {
                  ticket(f, f.at.x() + f.dx * d, f.at.z() + f.dz * d);
               }

               if (f.ticks % 40 == 0) {
                  ticket(f, f.toX, f.toZ);
               }
            }

            if (f.phase == 0) {
               if (land(f, f.fromX, f.fromZ) && land(f, f.toX, f.toZ)) {
                  launch(f);
               } else {
                  if (f.ticks > 600) {
                     Mi8Assembly.LOG.info("MI8 crash flight: the land did not load, off");
                     f.phase(5);
                  }
               }
            } else if (f.entity == null || f.entity.isRemoved()) {
               f.phase(5);
            } else if (f.entity.wrecked()) {
               BodyState s = f.entity.assembly().owner().physics().state(f.entity.assembly().fuselage());
               f.at = s.position();
               double g = ground(f, f.at.x(), f.at.z());
               if (f.phase != 3) {
                  f.phase(3);
               }

               if (f.phaseTicks > 20 && s.linearVelocity().length() < 2.0 || !Double.isNaN(g) && f.at.y() - g < 3.0 && f.phaseTicks > 20 || f.phaseTicks > 600) {
                  f.phase(4);
               }
            } else {
               fly(f);
            }
         }
      }
   }

   private static double left(Mi8CrashFlight.Flight f) {
      return (f.toX - f.at.x()) * f.dx + (f.toZ - f.at.z()) * f.dz;
   }

   private static void launch(Mi8CrashFlight.Flight f) {
      double g = ground(f, f.fromX, f.fromZ);
      double to = ground(f, f.toX, f.toZ);
      f.groundTo = to;
      double y = Math.max(g + 22.0, to + f.height);
      Mi8Entity e = Mi8Entity.spawn(f.level, f.fromX, y, f.fromZ, f.yaw);
      if (e == null) {
         f.phase(5);
      } else {
         f.entity = e;
         Mi8Assembly a = e.assembly();
         a.launch(new Vec3(f.dx, 0.0, f.dz).multiply(f.cruise));
         PhysicsWorld world = a.owner().physics();
         f.bodies = a.bodies();
         ArrayList<BodyState> pose = new ArrayList<>();

         for (BodyHandle b : f.bodies) {
            pose.add(world.state(b));
         }

         f.pose = pose;
         BodyState root = world.state(a.fuselage());
         f.rootWas = root.position();
         f.rotationWas = root.rotation();
         f.at = root.position();
         f.phase(1);
         Mi8Assembly.LOG
            .info(
               "MI8 crash flight from ({}, {}) to ({}, {}), {} m up",
               new Object[]{Math.round(f.fromX), Math.round(f.fromZ), Math.round(f.toX), Math.round(f.toZ), Math.round(y - g)}
            );
      }
   }

   private static double reach(Mi8CrashFlight.Flight f, double up) {
      double v = f.cruise;
      double h = up;
      double s = 0.0;
      double d = 0.0;

      for (int t = 0; t < 100.0; t++) {
         v = Math.max(v - 0.12, 24.0);
         h -= 0.1;
         d += v * 0.05;
      }

      while (h > 0.0 && d < 1500.0) {
         s = Math.min(24.0, s + 0.16000000000000003);
         v = Math.max(5.0, v - 0.16000000000000003);
         h -= (2.0 + s) * 0.05;
         d += v * 0.05;
      }

      return d;
   }

   private static void fly(Mi8CrashFlight.Flight f) {
      double t = f.phaseTicks * 0.05;
      double clear = 0.1;
      double pitch = -0.06;
      double roll = 0.0;
      double here = ground(f, f.at.x(), f.at.z());
      boolean ready = land(f, f.at.x() + f.dx * Math.max(24.0, f.speed * 0.8), f.at.z() + f.dz * Math.max(24.0, f.speed * 0.8));
      double vx = 0.0;
      double vy = 0.0;
      double vz = 0.0;
      if (ready) {
         switch (f.phase) {
            case 1:
               f.speed = Math.min(f.cruise, f.speed + 0.30000000000000004);
               double want = f.groundTo + f.height + clear;
               int k = 0;

               for (; k <= 4; k++) {
                  double g = ground(f, f.at.x() + f.dx * k * 20.0, f.at.z() + f.dz * k * 20.0);
                  if (!Double.isNaN(g)) {
                     want = Math.max(want, g + 22.0 + clear);
                  }
               }

               vy = Math.max(-8.0, Math.min(8.0, (want - f.at.y()) * 0.8));
               pitch = 0.07;
               roll = 0.02 * Math.sin(f.ticks * 0.04);
               if (left(f) <= reach(f, f.at.y() - clear - f.groundTo)) {
                  f.entity.damage().engineHit(1);
                  f.phase(2);
                  VehicleAudioNetwork.emit(f.level, VehicleAcoustics.Kind.TOW_EXPLOSION, f.at, 1.0F);
               }
               break;
            case 2:
               f.speed = Math.max(f.speed - 0.12, 24.0);
               vy = -2.0;
               pitch = 0.04 + 0.07 * Math.sin(t * 2.3);
               roll = 0.16 * Math.sin(t * 1.9) * Math.min(1.0, t);
               f.turn = 0.14 * Math.sin(t * 1.3);
               if (t >= 5.0) {
                  f.entity.damage().engineHit(0);
                  f.phase(3);
               }
               break;
            default:
               f.sink = Math.min(24.0, f.sink + 0.16000000000000003);
               vy = -2.0 - f.sink;
               double up = Math.max(1.0, f.at.y() - clear - (Double.isNaN(here) ? f.groundTo : Math.min(here, f.groundTo)));
               double time = up / (2.0 + f.sink);
               double steer = Math.max(5.0, Math.min(32.0, left(f) / Math.max(0.5, time)));
               f.speed = f.speed + Math.max(-0.35000000000000003, Math.min(0.35000000000000003, steer - f.speed));
               f.spin = Math.min(1.9, f.spin + 0.037500000000000006);
               f.turn = f.turn + f.spin * 0.05;
               pitch = 0.1 + Math.min(0.22, t * 0.06);
               roll = 0.12 * Math.sin(t * 1.9) + Math.min(0.3, t * 0.08);
         }

         vx = f.dx * f.speed;
         vz = f.dz * f.speed;
      } else {
         f.speed = Math.max(0.0, f.speed - 2.0);
      }

      boolean falling = f.phase == 3 && ready;
      boolean down = falling && !Double.isNaN(here) && f.at.y() - clear + vy * 0.05 <= here + 0.8;
      if (down) {
         vx *= 0.8;
         vz *= 0.8;
         vy *= 0.6;
      }

      f.pitch = f.pitch + (pitch - f.pitch) * 0.12;
      f.roll = f.roll + (roll - f.roll) * 0.12;
      hold(f, new Vec3(vx, vy, vz), f.pitch, f.roll, falling ? f.spin : 0.0);
      if (down) {
         f.phase(4);
         f.entity.wreck().destroy("crashed on its way with a cargo", true);
         Mi8Assembly.LOG.info("MI8 crash flight is down at ({}, {}, {})", new Object[]{Math.round(f.at.x()), Math.round(f.at.y()), Math.round(f.at.z())});
      }
   }

   private static void hold(Mi8CrashFlight.Flight f, Vec3 v, double pitch, double roll, double spin) {
      PhysicsWorld world = f.entity.assembly().owner().physics();
      Quat attitude = Quat.axisAngle(Vec3.Y, -Math.toRadians(f.yaw) - f.turn).multiply(Quat.axisAngle(Vec3.X, pitch)).multiply(Quat.axisAngle(Vec3.Z, roll));
      Quat turned = attitude.multiply(f.rotationWas.conjugate());
      Vec3 omega = new Vec3(0.0, -spin, 0.0);

      for (int i = 0; i < f.bodies.size(); i++) {
         BodyState s = f.pose.get(i);
         Vec3 p = turned.rotate(s.position().subtract(f.rootWas));
         Vec3 c = turned.rotate(s.centerOfMass().subtract(f.rootWas));
         world.restoreLoosePose(f.bodies.get(i), new BodyState(f.at.add(p), turned.multiply(s.rotation()), f.at.add(c), v.add(omega.cross(c)), omega, true));
      }

      f.at = f.at.add(v.multiply(0.05));
   }

   private static final class Flight {
      final ServerLevel level;
      final double fromX;
      final double fromZ;
      final double toX;
      final double toZ;
      final double height;
      final double cruise;
      final double dx;
      final double dz;
      final float yaw;
      int phase = 0;
      int ticks;
      int phaseTicks;
      Vec3 at = Vec3.ZERO;
      double speed;
      double sink;
      double spin;
      double turn;
      double pitch = 0.07;
      double roll;
      double groundTo = Double.NaN;
      Mi8Entity entity;
      List<BodyHandle> bodies = List.of();
      List<BodyState> pose = List.of();
      Vec3 rootWas = Vec3.ZERO;
      Quat rotationWas = Quat.IDENTITY;

      Flight(ServerLevel level, double fromX, double fromZ, double toX, double toZ, double height, double speed) {
         this.level = level;
         this.fromX = fromX;
         this.fromZ = fromZ;
         this.toX = toX;
         this.toZ = toZ;
         this.height = height;
         this.cruise = speed;
         this.speed = speed;
         double x = toX - fromX;
         double z = toZ - fromZ;
         double l = Math.max(0.001, Math.hypot(x, z));
         this.dx = x / l;
         this.dz = z / l;
         this.yaw = (float)Math.toDegrees(Math.atan2(-this.dx, this.dz));
         this.at = new Vec3(fromX, 0.0, fromZ);
      }

      void phase(int p) {
         this.phase = p;
         this.phaseTicks = 0;
      }
   }
}
