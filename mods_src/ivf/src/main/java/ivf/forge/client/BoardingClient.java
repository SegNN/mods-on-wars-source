package ivf.forge.client;

import ivf.forge.IvfClientConfig;
import ivf.forge.mixin.CameraPositionAccess;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.BoardingPath;
import ivf.humvee.BoardingWays;
import ivf.humvee.HumveeDriverPose;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.Util;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SoundType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles;
import net.minecraftforge.event.level.LevelEvent.Unload;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Quaternionf;
import org.slf4j.LoggerFactory;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class BoardingClient {
   private static final double SWAP = 1.9;
   private static final double FAST = 6.0;
   private static final Map<Entity, BoardingClient.Track> TRACKS = new WeakHashMap<>();
   private static long nanos;
   private static int climbing;
   private static Vec3 eye;
   private static Quat view;
   private static final boolean SCRIPTED = System.getProperty("ivf.film") != null
      || Boolean.getBoolean("ivf.noBoarding")
      || !Boolean.getBoolean("ivf.boardingSmoke")
         && System.getProperties().stringPropertyNames().stream().anyMatch(n -> n.startsWith("ivf.") && n.endsWith("Smoke") && Boolean.getBoolean(n));

   private BoardingClient() {
   }

   private static boolean enabled() {
      return !SCRIPTED && (Boolean)IvfClientConfig.BOARDING_ANIMATION.get();
   }

   private static boolean waits(BoardingClient.Track t, Entity person) {
      return t != null
         && t.seat < 0
         && t.foot != null
         && t.vehicle != null
         && person.getVehicle() == t.vehicle
         && Util.getNanos() - t.onFoot < 500000000L
         && enabled();
   }

   static Vec3 waiting(Entity person) {
      BoardingClient.Track t = TRACKS.get(person);
      return waits(t, person) ? t.foot : null;
   }

   private static BoardingClient.Climb climb(Entity person) {
      if (climbing == 0) {
         return null;
      } else {
         BoardingClient.Track t = TRACKS.get(person);
         return t != null && t.climb != null && person.getVehicle() == t.climb.vehicle ? t.climb : null;
      }
   }

   public static boolean climbs(Entity person) {
      return climb(person) != null;
   }

   public static double progress(Entity person) {
      BoardingClient.Climb c = climb(person);
      return c == null ? -1.0 : c.part();
   }

   public static double seconds(Entity person) {
      BoardingClient.Climb c = climb(person);
      return c == null ? 0.0 : c.path.seconds();
   }

   private static BodyState root(Entity vehicle, double partial) {
      if(vehicle instanceof ru.front.field.CometRig c){
         return c.chassis==null?null:c.chassis.rendered(c.chassis.car.chassis().id(),partial);
      }
      if (vehicle instanceof HumveeEntity h) {
         return h.poseBuffer.ready() ? VehicleWorld.get(h.level()).rendered(h, partial).snapshot().bodies().get(h.rig().car().chassis().id()) : null;
      } else {
         return vehicle instanceof Bmp2Entity b ? b.assembly().binding().renderFrame(partial).snapshot().bodies().get(b.rig().hull().id()) : null;
      }
   }

   private static int seat(Entity vehicle, Entity person) {
      return vehicle instanceof ru.front.field.CometRig c?c.seat(person):vehicle instanceof HumveeEntity h ? h.seat(person) : (vehicle instanceof Bmp2Entity b ? b.seat(person) : -1);
   }

   private static double yawOf(Quat rotation) {
      Vec3 f = rotation.rotate(Vec3.Z);
      return Math.atan2(-f.x(), f.z());
   }

   static void frame(double partial) {
      Minecraft mc = Minecraft.getInstance();
      long now = Util.getNanos();
      double dt = nanos != 0L && !mc.isPaused() ? Math.min(0.1, (now - nanos) * 1.0E-9) : 0.0;
      nanos = now;
      int count = 0;

      for (AbstractClientPlayer player : mc.level.players()) {
         BoardingClient.Track track = TRACKS.computeIfAbsent(player, p -> new BoardingClient.Track());
         Entity vehicle = player.getVehicle();
         if (vehicle == null) {
            net.minecraft.world.phys.Vec3 p = player.getPosition((float)partial);
            Vec3 at = new Vec3(p.x, p.y, p.z);
            if (track.last != null && track.foot != null && at.subtract(track.last).length() > 1.0 && now - track.jumped > 400000000L) {
               track.jumped = now;
            }

            track.last = at;
            if (now - track.jumped > 250000000L) {
               track.foot = at;
               track.yaw = Math.toRadians(player.yBodyRot);
            }

            track.onFoot = now;
            track.vehicle = null;
            track.seat = -1;
            track.climb = null;
         } else {
            track.last = null;
            if (!(vehicle instanceof HumveeEntity) && !(vehicle instanceof Bmp2Entity) && !(vehicle instanceof ru.front.field.CometRig)) {
               track.vehicle = vehicle;
               track.seat = -1;
               track.foot = null;
               track.climb = null;
            } else {
               int seat = seat(vehicle, player);
               if (seat < 0) {
                  if (track.vehicle != vehicle) {
                     track.vehicle = vehicle;
                     track.seat = -1;
                     track.climb = null;
                  }
               } else if (root(vehicle, partial) == null) {
                  if (track.vehicle != vehicle) {
                     track.vehicle = vehicle;
                     track.seat = -1;
                     track.climb = null;
                  }
               } else {
                  if (track.vehicle != vehicle || track.seat != seat) {
                     if (Boolean.getBoolean("ivf.boardingLog")) {
                        LoggerFactory.getLogger(BoardingClient.class)
                           .info(
                              "IVF boarding: {} seat {} -> {}, on foot {} s ago at {}, enabled {}",
                              new Object[]{
                                 vehicle.getName().getString(),
                                 track.vehicle == vehicle ? track.seat : -1,
                                 seat,
                                 (now - track.onFoot) * 1.0E-9,
                                 track.foot,
                                 enabled()
                              }
                           );
                     }

                     boolean aboard = track.vehicle == vehicle && track.seat >= 0;
                     boolean fresh = !aboard && track.foot != null && now - track.onFoot < 1500000000L;
                     int before = track.seat;
                     track.vehicle = vehicle;
                     track.seat = seat;
                     track.climb = null;
                     if (enabled() && !player.isSpectator()) {
                        try {
                           track.climb = aboard ? swap(vehicle, before, seat) : (fresh ? board(vehicle, player, seat, track, partial) : null);
                        } catch (RuntimeException var17) {
                           LoggerFactory.getLogger(BoardingClient.class)
                              .warn("IVF boarding of seat {} of {}: {}", new Object[]{seat, vehicle, var17.toString()});
                        }
                     }

                     if (player == mc.player) {
                        eyeFrom(track.climb, partial);
                        if(vehicle instanceof ru.front.field.CometRig c){
                           track.cabYaw=(float)Math.toDegrees(yawOf(root(c,partial).rotation()));
                           player.setYRot(track.cabYaw);
                           player.yRotO=player.getYRot();
                           player.setXRot(10);
                           player.xRotO=10;
                        }
                     }
                  }

                  if(player==mc.player && vehicle instanceof ru.front.field.CometRig truck){
                     float heading=(float)Math.toDegrees(yawOf(root(truck,partial).rotation()));
                     float turn=net.minecraft.util.Mth.wrapDegrees(heading-track.cabYaw);
                     player.setYRot(player.getYRot()+turn);
                     player.yRotO+=turn;
                     track.cabYaw=heading;
                  }
                  BoardingClient.Climb c = track.climb;
                  if (c != null) {
                     c.t += dt;
                     if (c.t >= c.path.seconds()) {
                        track.climb = null;
                     } else {
                        c.now = c.path.at(c.t);
                        count++;
                        sounds(c, player, partial);
                     }
                  }
               }
            }
         }
      }

      climbing = count;
   }

   private static void eyeFrom(BoardingClient.Climb c, double partial) {
      if (c != null && eye != null) {
         BodyState root = root(c.vehicle, partial);
         if (root != null) {
            Quat back = root.rotation().conjugate();
            c.fromEye = back.rotate(eye.subtract(root.position()));
            c.fromView = back.multiply(view);
         }
      }
   }

   private static BoardingClient.Climb board(Entity vehicle, AbstractClientPlayer player, int seat, BoardingClient.Track track, double partial) {
      BodyState root = root(vehicle, partial);
      if (root != null && !(root.linearVelocity().length() > 6.0)) {
         Vec3 start = root.rotation().conjugate().rotate(track.foot.subtract(root.position()));
         double yaw = track.yaw - yawOf(root.rotation());
         BoardingPath.Seat to;
         BoardingPath.Way way;
         double[] b;
         if (vehicle instanceof HumveeEntity h) {
            boolean own = player == Minecraft.getInstance().player && Minecraft.getInstance().options.getCameraType().isFirstPerson();
            to = BoardingWays.seat(h.variant(), seat, h.weaponSnapshot().yaw(), own);
            way = BoardingWays.way(h.variant(), seat, to, start);
            b = BoardingWays.bounds(h.variant());
         } else if(vehicle instanceof ru.front.field.CometRig c){
            to=ru.front.field.client.CometCabin.seat(seat);
            way=ru.front.field.client.CometCabin.way(seat);
            b=new double[]{-1.85,1.85,0,4.2,-12.7,4.2};
         } else {
            Bmp2Entity e = (Bmp2Entity)vehicle;
            BodyState turret = e.assembly().binding().renderFrame(partial).snapshot().bodies().get(e.rig().turret().id());
            double turned = turret == null ? 0.0 : -yawOf(root.rotation().conjugate().multiply(turret.rotation()));
            Vec3 at = Bmp2Client.seatedOrigin(e, player, partial);
            if (at == null) {
               return null;
            }

            Vec3 anchor = root.rotation().conjugate().rotate(at.subtract(root.position())).add(new Vec3(0.0, 0.6000000000000001, 0.0));
            to = TrackedBoarding.seat(e.spec(), seat, anchor, turned);
            way = TrackedBoarding.way(e.spec(), seat, to, start, turned, e.crew()::open);
            b = BoardingWays.bounds(TrackedBoarding.shapes(e.spec(), Quat.axisAngle(Vec3.Y, turned)));
         }

         double x = Math.max(b[0] - start.x(), start.x() - b[1]);
         double z = Math.max(b[4] - start.z(), start.z() - b[5]);
         if (Boolean.getBoolean("ivf.boardingLog")) {
            LoggerFactory.getLogger(BoardingClient.class)
               .info(
                  "IVF boarding: start {} root {} way {} out {} {} bounds {}",
                  new Object[]{start, root.position(), way == null ? null : way.kind(), x, z, Arrays.toString(b)}
               );
         }

         return way != null
               && (!(Math.max(x, z) < -0.35) || !(start.y() < b[3] - 1.0) || way.kind() == BoardingPath.Kind.SADDLE)
               && !(Math.max(x, z) > 4.5)
               && !(Math.abs(start.y() - (b[2] + b[3]) / 2.0) > 5.0)
            ? new BoardingClient.Climb(vehicle, new BoardingPath(way, to, BoardingWays.start(way, start), yaw))
            : null;
      } else {
         return null;
      }
   }

   private static BoardingClient.Climb swap(Entity vehicle, int from, int to) {
      if (vehicle instanceof HumveeEntity h && !h.variant().enclosedSeat(from) && !h.variant().enclosedSeat(to) && from < h.variant().seats().size()) {
         BoardingPath.Seat a = BoardingWays.seat(h.variant(), from, h.weaponSnapshot().yaw(), true);
         BoardingPath.Seat b = BoardingWays.seat(h.variant(), to, h.weaponSnapshot().yaw(), true);
         return b.hip().subtract(a.hip()).length() > 1.9 ? null : new BoardingClient.Climb(vehicle, new BoardingPath(a, b));
      } else {
         return null;
      }
   }

   private static void sounds(BoardingClient.Climb c, AbstractClientPlayer player, double partial) {
      List<BoardingPath.Contact> contacts = c.path.contacts();

      while (c.sounded < contacts.size() && contacts.get(c.sounded).t() <= c.t) {
         BoardingPath.Contact contact = contacts.get(c.sounded++);
         BodyState root = root(c.vehicle, partial);
         if (root == null) {
            return;
         }

         Vec3 p = root.worldPoint(contact.at());
         Level level = player.level();
         float pitch = 0.9F + player.getRandom().nextFloat() * 0.2F;
         if (contact.seat()) {
            level.playLocalSound(p.x(), p.y(), p.z(), SoundEvents.ARMOR_EQUIP_LEATHER, SoundSource.PLAYERS, 0.45F, pitch * 0.85F, false);
         } else {
            SoundType type = contact.ground() ? level.getBlockState(BlockPos.containing(p.x(), p.y() - 0.2, p.z())).getSoundType() : SoundType.METAL;
            level.playLocalSound(
               p.x(), p.y(), p.z(), type.getStepSound(), SoundSource.PLAYERS, contact.ground() ? 0.16F : 0.22F, pitch * (contact.ground() ? 1.0F : 0.8F), false
            );
         }
      }
   }

   private static Quat orient(BoardingClient.Climb c, BodyState root) {
      double k = Math.min(1.0, c.part() * 1.5);
      k = k * k * (3.0 - 2.0 * k);
      return k >= 1.0 ? root.rotation() : Quat.axisAngle(Vec3.Y, -yawOf(root.rotation())).slerp(root.rotation(), k);
   }

   public static BoardingClient.Place place(Entity person, double partial) {
      BoardingClient.Climb c = climb(person);
      if (c == null) {
         return null;
      } else {
         BodyState root = root(c.vehicle, partial);
         if (root == null) {
            return null;
         } else {
            BoardingPath.Frame f = c.now;
            Quat body = orient(c, root).multiply(Quat.axisAngle(Vec3.Y, -f.yaw()));
            double yaw = yawOf(body);
            return new BoardingClient.Place(root.worldPoint(f.origin()), body.multiply(Quat.axisAngle(Vec3.Y, yaw)), (float)Math.toDegrees(yaw), f.scale());
         }
      }
   }

   static HumveeDriverPose.Pose pose(AbstractClientPlayer player, HumveeDriverPose.Pose seated) {
      BoardingClient.Climb c = climb(player);
      boolean slim = player.getModelName().equals("slim");
      HumveeDriverPose.Pose pose = BoardingPath.pose(c.now, slim);
      if (!(c.now.settle() <= 0.0) && !c.path.standing()) {
         if (seated == null) {
            seated = HumveeDriverPose.sample(TrackedBoarding.CREW, c.now.origin().add(new Vec3(0.0, 0.75, 0.0)), false, slim, TrackedBoarding.REST);
         }

         return BoardingPath.mix(pose, seated, c.now.settle());
      } else {
         return pose;
      }
   }

   static boolean settles(Entity person) {
      BoardingClient.Climb c = climb(person);
      return c != null && c.now.settle() > 0.0;
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void camera(ComputeCameraAngles event) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && mc.getCameraEntity() == mc.player) {
         Camera camera = event.getCamera();
         if(!camera.isDetached() && mc.player.getVehicle() instanceof ru.front.field.CometRig rig
               && rig.chassis!=null && rig.seat(mc.player)>=0){
            BodyState body=root(rig,event.getPartialTick());
            Vec3 hip=ru.front.field.client.CometCabin.hip(rig.seat(mc.player));
            Vec3 inside=body.worldPoint(hip.add(new Vec3(0,.82,.055)));
            ((CameraPositionAccess)camera).ivfPosition(inside.x(),inside.y(),inside.z());
         }
         net.minecraft.world.phys.Vec3 at = camera.getPosition();
         Quaternionf r = camera.rotation();
         Vec3 seatEye = new Vec3(at.x, at.y, at.z);
         Quat seatView = new Quat(r.x(), r.y(), r.z(), r.w());
         BoardingClient.Climb c = climb(mc.player);
         if (c != null) {
            double partial = event.getPartialTick();
            BodyState root = root(c.vehicle, partial);
            if (root != null && c.fromEye != null) {
               double p = c.part();
               Vec3 from = root.worldPoint(c.fromEye);
               Quat fromView = root.rotation().multiply(c.fromView);
               Vec3 position;
               Quat look;
               if (camera.isDetached()) {
                  double k = smooth(p);
                  position = from.lerp(seatEye, k);
                  look = fromView.slerp(seatView, k);
               } else {
                  BoardingPath.Frame f = c.now;
                  Quat orient = orient(c, root);
                  Vec3 head = root.worldPoint(f.origin()).add(orient.rotate(f.eye().subtract(f.origin())));
                  head = head.add(from.subtract(root.worldPoint(c.path.at(0.0).eye())).multiply(1.0 - smooth(p / 0.22)));
                  Quat back = root.rotation().conjugate();
                  Vec3 here = back.rotate(head.subtract(root.position()));
                  double most = c.fromEye.lerp(back.rotate(seatEye.subtract(root.position())), Math.min(1.0, p / 0.45)).z() + 0.12;
                  double over = here.z() - most;
                  if (over > 0.0) {
                     head = head.add(root.rotation().rotate(new Vec3(0.0, 0.0, 0.1 * Math.tanh(over / 0.1) - over)));
                  }

                  Quat towards = orient.multiply(Quat.axisAngle(Vec3.Y, -f.lookYaw()))
                     .multiply(Quat.axisAngle(Vec3.X, f.lookPitch()))
                     .multiply(Quat.axisAngle(Vec3.Z, f.roll() * 0.35));
                  double sit = smooth((p - 0.58) / 0.42);
                  position = head.lerp(seatEye, sit);
                  look = fromView.slerp(towards, smooth(p / 0.34)).slerp(seatView, smooth((p - 0.5) / 0.5));
               }

               set(event, position, look);
            }
         } else {
            if (eye != null && waits(TRACKS.get(mc.player), mc.player)) {
               set(event, eye, view);
            } else {
               eye = seatEye;
               view = seatView;
            }
         }
      }
   }

   private static double smooth(double t) {
      t = Math.max(0.0, Math.min(1.0, t));
      return t * t * (3.0 - 2.0 * t);
   }

   private static void set(ComputeCameraAngles event, Vec3 position, Quat view) {
      Vec3 forward = view.rotate(Vec3.Z);
      Vec3 up = view.rotate(Vec3.Y);
      Vec3 left = view.rotate(Vec3.X);
      double yaw = Math.atan2(-forward.x(), forward.z());
      double pitch = Math.asin(Math.max(-1.0, Math.min(1.0, -forward.y())));
      Vec3 right = new Vec3(Math.cos(yaw), 0.0, Math.sin(yaw));
      double roll = Math.atan2(-up.dot(right), up.y() * Math.cos(pitch) - (up.x() * Math.sin(yaw) - up.z() * Math.cos(yaw)) * Math.sin(pitch));
      event.setYaw((float)Math.toDegrees(yaw));
      event.setPitch((float)Math.toDegrees(pitch));
      event.setRoll((float)Math.toDegrees(roll));
      Camera camera = event.getCamera();
      camera.rotation().set((float)view.x(), (float)view.y(), (float)view.z(), (float)view.w());
      camera.getLookVector().set((float)forward.x(), (float)forward.y(), (float)forward.z());
      camera.getUpVector().set((float)up.x(), (float)up.y(), (float)up.z());
      camera.getLeftVector().set((float)left.x(), (float)left.y(), (float)left.z());
      ((CameraPositionAccess)camera).ivfPosition(position.x(), position.y(), position.z());
   }

   static float headYaw(Entity person, float own) {
      BoardingClient.Climb c = climb(person);
      double w = c.now.settle();
      return (float)(Math.toDegrees(c.now.lookYaw() - c.now.yaw()) * (1.0 - w) + own * w);
   }

   static float headPitch(Entity person, float own) {
      BoardingClient.Climb c = climb(person);
      double w = c.now.settle();
      return (float)(Math.toDegrees(c.now.lookPitch()) * (1.0 - w) + own * w);
   }

   @SubscribeEvent
   public static void unload(Unload event) {
      if (event.getLevel().isClientSide()) {
         TRACKS.clear();
         climbing = 0;
         eye = null;
         view = null;
      }
   }

   private static final class Climb {
      final Entity vehicle;
      final BoardingPath path;
      double t;
      int sounded;
      BoardingPath.Frame now;
      Vec3 fromEye;
      Quat fromView;

      Climb(Entity vehicle, BoardingPath path) {
         this.vehicle = vehicle;
         this.path = path;
         this.now = path.at(0.0);
      }

      double part() {
         return this.t / this.path.seconds();
      }
   }

   public record Place(Vec3 origin, Quat tilt, float yaw, double scale) {
   }

   private static final class Track {
      Vec3 foot;
      Vec3 last;
      double yaw;
      float cabYaw;
      long onFoot;
      long jumped;
      Entity vehicle;
      int seat = -1;
      BoardingClient.Climb climb;
   }
}
