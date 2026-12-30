package ivf.forge.vehicle;

import ivf.forge.ForgeCollisionScene;
import ivf.humvee.HumveeRig;
import ivf.humvee.ImpactFx;
import ivf.humvee.ImpactWatch;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.geometry.ShapeProjection;
import ivf.physics.math.Vec3;
import ivf.physics.world.PhysicsWorld;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.network.PacketDistributor;

public final class VehicleImpacts {
   private static final ImpactFx.Gate SERVER_GATE = new ImpactFx.Gate();
   private static final ImpactFx.Gate CLIENT_GATE = new ImpactFx.Gate();
   private static final double REPORT_REACH = 20.0;
   private static final double VEHICLE_REACH = 12.0;
   public static volatile long seen;
   public static volatile long told;
   static final int SPAWN_QUIET_TICKS = 100;

   private VehicleImpacts() {
   }

   static void drain(HumveeEntity vehicle, HumveeRig rig) {
      ImpactWatch.Impact impact = rig.takeImpact();
      if (impact == null || !vehicle.exhibit() && !vehicle.displayMode() && vehicle.tickCount >= 100) {
         if (impact != null) {
            detected(vehicle, impact, ImpactFx.Hull.ofFamily(vehicle.variant().family()), vehicle.variant().curbMass());
         }
      }
   }

   static void watch(Bmp2Entity vehicle, boolean told) {
      PhysicsWorld world = vehicle.assembly().owner().physics();
      BodyHandle hull = vehicle.rig().hull();
      BodyState s = world.state(hull);
      if (vehicle.knocks == null) {
         AABB size = vehicle.getBoundingBox();
         double w = size.getXsize() / 2.0;
         double h = size.getYsize();
         vehicle.knocks = new ImpactWatch(world.config().fixedStep(), new Vec3(-w, 0.0, -w), new Vec3(w, h, w), d -> {
            PhysicsWorld w0 = vehicle.assembly().owner().physics();
            BodyHandle h0 = vehicle.rig().hull();
            BodyState now = w0.state(h0);
            return ShapeProjection.range(w0.definition(h0), now, d).maximum() - d.dot(now.position());
         });
      }

      vehicle.knocks.observe(s.position(), s.rotation(), s.linearVelocity(), vehicle.rig().climbing(), world.frozen(hull), true);
      ImpactWatch.Impact impact = vehicle.knocks.take();
      if (impact != null && told && !vehicle.exhibit() && !vehicle.displayFrozen() && vehicle.tickCount >= 100) {
         detected(vehicle, impact, ImpactFx.Hull.ARMOUR, vehicle.spec().mass());
      }
   }

   private static void detected(Entity vehicle, ImpactWatch.Impact impact, ImpactFx.Hull hull, double kg) {
      ru.front.field.Fleet.contact(vehicle, impact);
      int strength = ImpactFx.quantize(impact.strength());
      if (strength > 0) {
         seen++;
         Level level = vehicle.level();
         Vec3 p = impact.point();
         Vec3 d = impact.direction();
         long now = level.getGameTime();
         int code = impact.kind().ordinal() | (touchesVehicle(vehicle, p, d) ? 4 : 0) | ImpactFx.massClass(kg) << 3 | hull.ordinal() << 6;
         int heading = ImpactFx.heading(d.x(), d.z());
         if (level instanceof ServerLevel server) {
            if (SERVER_GATE.accept(vehicle.getId(), impact.kind(), now, p.x(), p.y(), p.z())) {
               broadcast(server, null, code, strength, p.x(), p.y(), p.z(), heading);
            }
         } else if (CLIENT_GATE.accept(vehicle.getId(), impact.kind(), now, p.x(), p.y(), p.z())) {
            VehicleNetwork.impactReceiver
               .accept(
                  new VehicleNetwork.Impact(code, strength, ImpactFx.packPosition(p.x()), ImpactFx.packPosition(p.y()), ImpactFx.packPosition(p.z()), heading)
               );
            Vec3 o = origin(vehicle);
            VehicleNetwork.CHANNEL
               .sendToServer(
                  new VehicleNetwork.ImpactReport(
                     vehicle.getId(), code, strength, (float)(p.x() - o.x()), (float)(p.y() - o.y()), (float)(p.z() - o.z()), heading
                  )
               );
         }
      }
   }

   public static void report(ServerPlayer player, VehicleNetwork.ImpactReport report) {
      if (player.level() instanceof ServerLevel level) {
         Entity vehicle = level.getEntity(report.entity());
         if (vehicle != null
            && player.getVehicle() == vehicle
            && (vehicle instanceof HumveeEntity h && h.seat(player) == 0 || vehicle instanceof Bmp2Entity b && b.getControllingPassenger() == player)) {
            double dx = report.dx();
            double dy = report.dy();
            double dz = report.dz();
            if (!(dx * dx + dy * dy + dz * dz > 400.0)) {
               ImpactWatch.Kind kind = ImpactWatch.Kind.values()[report.code() & 3];
               Vec3 o = origin(vehicle);
               double x = o.x() + dx;
               double y = o.y() + dy;
               double z = o.z() + dz;
               if (SERVER_GATE.accept(vehicle.getId(), kind, level.getGameTime(), x, y, z)) {
                  broadcast(level, player, report.code(), report.strength(), x, y, z, report.heading());
               }
            }
         }
      }
   }

   private static void broadcast(ServerLevel level, ServerPlayer except, int code, int strength, double x, double y, double z, int heading) {
      told++;
      VehicleNetwork.Impact message = null;
      double reach = 2304.0;

      for (ServerPlayer player : level.players()) {
         if (player != except && !(player.distanceToSqr(x, y, z) > reach)) {
            if (message == null) {
               message = new VehicleNetwork.Impact(code, strength, ImpactFx.packPosition(x), ImpactFx.packPosition(y), ImpactFx.packPosition(z), heading);
            }

            VehicleNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), message);
         }
      }
   }

   private static Vec3 origin(Entity vehicle) {
      if (vehicle instanceof Bmp2Entity tracked) {
         return tracked.hullPose().position();
      } else {
         VehicleWorld world = VehicleWorld.find(vehicle.level());
         BodyState root = world == null ? null : world.rootIfPresent((HumveeEntity)vehicle);
         return root != null ? root.position() : new Vec3(vehicle.getX(), vehicle.getY(), vehicle.getZ());
      }
   }

   private static boolean touchesVehicle(Entity self, Vec3 p, Vec3 d) {
      AABB box = new AABB(p.x() - 12.0, p.y() - 12.0, p.z() - 12.0, p.x() + 12.0, p.y() + 12.0, p.z() + 12.0);
      double far = self instanceof Bmp2Entity ? 4.5 : 0.5;

      for (Entity other : self.level().getEntitiesOfClass(Entity.class, box, o -> o != self && (o instanceof HumveeEntity || o instanceof Bmp2Entity))) {
         for (double out = 0.5; out <= far; out++) {
            double x = p.x() + d.x() * out;
            double y = p.y() + d.y() * out;
            double z = p.z() + d.z() * out;
            if (ForgeCollisionScene.touching(self.level(), new AABB(x - 1.0, y - 0.6, z - 1.0, x + 1.0, y + 0.6, z + 1.0), other)) {
               return true;
            }
         }
      }

      return false;
   }
}
