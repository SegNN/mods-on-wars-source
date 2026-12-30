package ivf.forge.client;

import com.mojang.blaze3d.vertex.PoseStack;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.HandNetwork;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.HumveeCabinPose;
import ivf.humvee.HumveeDriverPose;
import ivf.humvee.HumveeRig;
import ivf.humvee.HumveeVariant;
import ivf.humvee.dash.RadioPanel;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.tracks.Bmp2Rig;
import ivf.physics.tracks.TrackedSpec;
import ivf.render.model.ObjModel;
import ivf.render.scene.RenderAssembly;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BiFunction;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.EntityRenderersEvent.AddLayers;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.client.event.RenderLivingEvent.Post;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.level.LevelEvent.Unload;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import org.joml.Quaternionf;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class HandGestures {
   private static final double DOOR_OUT = 190.0;
   private static final double DOOR_HOLD = 520.0;
   private static final double DOOR_BACK = 300.0;
   private static final double RADIO_OUT = 380.0;
   private static final double RADIO_BACK = 320.0;
   private static final double REACH = 0.72;
   private static final Map<Integer, HandGestures.Gesture> ACTIVE = new HashMap<>();
   private static final Map<HumveeVariant, Vec3[]> DASH = new HashMap<>();
   private static BiFunction<Entity, float[], double[]> seats;
   private static BiFunction<Entity, Float, double[]> hands;
   private static final HandGestures.Led[] NONE = new HandGestures.Led[0];
   private static final Map<Long, Vec3> HANGING = new HashMap<>();
   private static PlayerModel<?> drawn;
   private static int drawnId = -1;
   private static final float[] GIVEN = new float[6];

   private HandGestures() {
   }

   static void receive(HandNetwork.Gesture g) {
      if (g.kind() == 2) {
         HandGestures.Gesture held = ACTIVE.get(g.player());
         if (held != null && held.radio() && held.released == 0L) {
            held.from = held.amount();
            held.released = Util.getMillis();
         }
      } else if (g.kind() == 0 || g.kind() == 1) {
         ACTIVE.put(g.player(), new HandGestures.Gesture(g));
      }
   }

   static void radio(boolean open) {
      if (Minecraft.getInstance().getConnection() != null) {
         HandNetwork.CHANNEL.sendToServer(new HandNetwork.Radio(open));
      }
   }

   public static double amount(Entity player) {
      HandGestures.Gesture g = ACTIVE.get(player.getId());
      return g != null && !g.over() ? g.amount() : 0.0;
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         if (HANGING.size() > 64) {
            HANGING.clear();
         }

         if (!ACTIVE.isEmpty()) {
            ClientLevel level = Minecraft.getInstance().level;
            if (level == null) {
               ACTIVE.clear();
            } else {
               ACTIVE.entrySet()
                  .removeIf(
                     e -> {
                        Entity player = level.getEntity(e.getKey());
                        HandGestures.Gesture g = e.getValue();
                        return player == null
                           || g.over()
                           || g.radio()
                              && Util.getMillis() - g.start > 1000L
                              && (player.getVehicle() == null || player.getVehicle().getId() != g.what.vehicle());
                     }
                  );
            }
         }
      }
   }

   @SubscribeEvent
   public static void unload(Unload event) {
      if (event.getLevel().isClientSide()) {
         ACTIVE.clear();
         DASH.clear();
      }
   }

   private static double ease(double t) {
      t = Mth.clamp(t, 0.0, 1.0);
      return t * t * t * (10.0 + t * (-15.0 + 6.0 * t));
   }

   private static HandGestures.Gesture active(Entity player) {
      HandGestures.Gesture g = ACTIVE.isEmpty() ? null : ACTIVE.get(player.getId());
      return g != null && !g.over() ? g : null;
   }

   private static Vec3 vec(net.minecraft.world.phys.Vec3 v) {
      return new Vec3(v.x, v.y, v.z);
   }

   private static Vec3 target(HandGestures.Gesture g, AbstractClientPlayer player, float partial) {
      Entity vehicle = player.level().getEntity(g.what.vehicle());
      if (vehicle != null && !vehicle.isRemoved()) {
         try {
            if (vehicle instanceof HumveeEntity h && h.poseBuffer.ready()) {
               Map<String, BodyState> bodies = VehicleWorld.get(h.level()).rendered(h, partial).snapshot().bodies();
               if (g.radio()) {
                  int seat = h.seat(player);
                  return seat < 0 ? null : bodies.get(h.rig().car().chassis().id()).worldPoint(dash(h, seat));
               }

               List<HumveeRig.Door> doors = h.rig().doors();
               if (g.what.part() >= 0 && g.what.part() < doors.size()) {
                  HumveeRig.Door door = doors.get(g.what.part());
                  BodyState state = bodies.get(door.body().id());
                  return state == null ? null : state.worldPoint(g.what.point() != null ? g.what.point() : handle(h, door));
               }

               return null;
            }

            if (vehicle instanceof Bmp2Entity b) {
               Map<String, BodyState> bodiesx = b.assembly().binding().renderFrame(partial).snapshot().bodies();
               if (g.radio()) {
                  int index = b.seat(player);
                  if (index < 0) {
                     return null;
                  }

                  Vec3 radio = b.turretSeat(index) ? null : RadioPanel.centre(RadioClient.cluster(b));
                  if (radio != null && radio.subtract(b.spec().seat(index).position()).length() < 1.7) {
                     return bodiesx.get(b.rig().hull().id()).worldPoint(radio);
                  }

                  BodyState parent = bodiesx.get(b.turretSeat(index) ? b.rig().turret().id() : b.rig().hull().id());
                  TrackedSpec.Seat seat = b.spec().seat(index);
                  return parent.worldPoint(seat.position().add(Quat.axisAngle(Vec3.Y, -Math.toRadians(seat.yaw())).rotate(new Vec3(-0.22, 0.36, 0.55))));
               }

               List<Bmp2Rig.Hatch> hatches = b.rig().hatches();
               if (g.what.part() >= 0 && g.what.part() < hatches.size()) {
                  BodyState state = bodiesx.get(hatches.get(g.what.part()).body().id());
                  return state == null ? null : state.worldPoint(g.what.point() == null ? Vec3.ZERO : g.what.point());
               }

               return null;
            }
         } catch (RuntimeException var10) {
         }

         return null;
      } else {
         return null;
      }
   }

   private static Vec3 handle(HumveeEntity h, HumveeRig.Door door) {
      double ax = 1.0E9;
      double ay = 1.0E9;
      double az = 1.0E9;
      double bx = -1.0E9;
      double by = -1.0E9;
      double bz = -1.0E9;

      for (RenderAssembly.Binding b : HumveeClient.assembly(h).bindings()) {
         if (b.body().equals(door.body())) {
            for (ObjModel.Vertex v : b.model().meshes().get(b.mesh()).vertices()) {
               Vec3 p = v.position().multiply(b.scale()).add(b.offset());
               ax = Math.min(ax, p.x());
               ay = Math.min(ay, p.y());
               az = Math.min(az, p.z());
               bx = Math.max(bx, p.x());
               by = Math.max(by, p.y());
               bz = Math.max(bz, p.z());
            }
         }
      }

      if (ax > bx) {
         return Vec3.ZERO;
      } else if (Math.abs(door.spec().axis().y()) < 0.5) {
         return new Vec3((ax + bx) / 2.0, (ay + by) / 2.0, (az + bz) / 2.0);
      } else {
         double z = Math.abs(az) > Math.abs(bz) ? az : bz;
         return new Vec3(door.spec().pivot().x() > 0.0 ? ax + 0.04 : bx - 0.04, ay + 0.48 * (by - ay), z * 0.72);
      }
   }

   private static Vec3 dash(HumveeEntity h, int seat) {
      Vec3[] points = DASH.computeIfAbsent(h.variant(), v -> new Vec3[v.seats().size()]);
      if (seat < points.length && points[seat] != null) {
         return points[seat];
      } else {
         List<Vec3> seats = h.variant().seats();
         Vec3 at = seats.get(seat);
         Vec3 front = seats.get(0);
         double side = Math.abs(at.x()) < 0.15 ? -0.28 : -Math.signum(at.x()) * Math.min(0.34, Math.abs(at.x()) * 0.8);
         Vec3 radio = RadioPanel.centre(RadioClient.cluster(h));
         Vec3 result;
         if (radio != null && at.z() >= front.z() - 0.45) {
            result = radio;
         } else if (at.z() < front.z() - 0.45) {
            result = new Vec3(0.0, front.y() + 0.42, front.z() + 0.6);
         } else {
            double best = Double.MAX_VALUE;
            double height = 0.4;

            for (double y : new double[]{0.4, 0.32, 0.48}) {
               double z = surface(h, at.x() + side, at.y() + y, at.z() + 0.28, at.z() + 1.15);
               if (z < best - 0.05) {
                  best = z;
                  height = y;
               }
            }

            result = new Vec3(at.x() + side, at.y() + height, best == Double.MAX_VALUE ? at.z() + 0.62 : best - 0.03);
         }

         if (seat < points.length) {
            points[seat] = result;
         }

         return result;
      }
   }

   private static double surface(HumveeEntity h, double x, double y, double from, double to) {
      double best = Double.MAX_VALUE;
      String steering = h.variant().steeringMesh();

      for (RenderAssembly.Binding b : HumveeClient.assembly(h).bindings()) {
         if (b.body().equals(h.rig().car().chassis())) {
            ObjModel.Mesh mesh = b.model().meshes().get(b.mesh());
            if (!mesh.name().equals(steering) && !mesh.name().toLowerCase(Locale.ROOT).contains("glass")) {
               List<ObjModel.Vertex> list = mesh.vertices();

               for (int i = 0; i + 2 < list.size(); i += 3) {
                  Vec3 p = list.get(i).position().multiply(b.scale()).add(b.offset());
                  Vec3 q = list.get(i + 1).position().multiply(b.scale()).add(b.offset());
                  Vec3 r = list.get(i + 2).position().multiply(b.scale()).add(b.offset());
                  double d = (q.y() - r.y()) * (p.x() - r.x()) + (r.x() - q.x()) * (p.y() - r.y());
                  if (!(Math.abs(d) < 1.0E-9)) {
                     double u = ((q.y() - r.y()) * (x - r.x()) + (r.x() - q.x()) * (y - r.y())) / d;
                     double w = ((r.y() - p.y()) * (x - r.x()) + (p.x() - r.x()) * (y - r.y())) / d;
                     if (!(u < 0.0) && !(w < 0.0) && !(u + w > 1.0)) {
                        double z = u * p.z() + w * q.z() + (1.0 - u - w) * r.z();
                        if (z >= from && z <= to && z < best) {
                           best = z;
                        }
                     }
                  }
               }
            }
         }
      }

      return best;
   }

   private static boolean left(HandGestures.Gesture g, AbstractClientPlayer player, double x) {
      if (g.left == null || g.seatedOn != player.getVehicle()) {
         g.seatedOn = player.getVehicle();
         boolean mainLeft = player.getMainArm() == HumanoidArm.LEFT;
         g.left = g.seatedOn instanceof HumveeEntity || g.seatedOn instanceof Bmp2Entity
            ? x > 0.0
            : (!player.getMainHandItem().isEmpty() ? !mainLeft : (player.getOffhandItem().isEmpty() && Math.abs(x) > 5.0 ? x > 0.0 : mainLeft));
      }

      return g.left;
   }

   static HumveeCabinPose.Reach seated(HumveeEntity h, AbstractClientPlayer player, double facing, RenderAssembly.Frame frame, float partial) {
      HandGestures.Gesture g = active(player);
      if (g != null && g.what.vehicle() == h.getId()) {
         Vec3 world = target(g, player, partial);
         if (world == null) {
            return null;
         } else {
            BodyState root = frame.snapshot().bodies().get(h.rig().car().chassis().id());
            Vec3 seat = h.sitAnchor(h.seat(player));
            Vec3 point = root.rotation().conjugate().rotate(world.subtract(root.position()));
            if (h.variant().enclosedSeat(h.seat(player)) && !ownView(player)) {
               point = seat.add(point.subtract(seat).multiply(1.25));
            }

            return new HumveeCabinPose.Reach(left(g, player, HumveeDriverPose.modelPoint(seat, facing, point).x()), point, g.amount());
         }
      } else {
         return null;
      }
   }

   public static void seatedHands(BiFunction<Entity, float[], double[]> leads) {
      seats = leads;
   }

   static double[] offWheel(Entity player, float partial, float yaw) {
      if (seats == null) {
         return null;
      } else {
         try {
            double[] n = seats.apply(player, new float[]{partial, yaw});
            return n != null && n.length >= 5 && !(n[4] <= 0.0) ? n : null;
         } catch (RuntimeException var4) {
            seats = null;
            return null;
         }
      }
   }

   static HumveeCabinPose.Reach offWheel(double[] n, HumveeDriverPose.Pose rest, Vec3 seat, double facing, boolean own) {
      boolean left = n[0] > 0.5;
      Vec3 palm = own ? new Vec3(left ? 7.0 : -7.0, 12.5, -1.5) : new Vec3(n[1], n[2], n[3]);
      return new HumveeCabinPose.Reach(
         left,
         HumveeDriverPose.vehiclePoint(seat, facing, palm.add(new Vec3(rest.torsoX(), -rest.lift(), rest.torsoZ()))),
         own ? ease(Math.min(1.0, n[4] * 2.0)) : Math.min(1.0, n[4])
      );
   }

   public static int handOff(Entity rider) {
      if (rider == null) {
         return 0;
      } else if (rider.getVehicle() instanceof HumveeEntity h) {
         int seat = h.seat(rider);
         return seat >= 0 && !h.variant().bike() && !h.variant().saddleSeat(seat) && !h.isGunner(rider)
            ? (seat == 0 ? 3 : 1) | (h.variant().standingSeat(seat) ? 0 : 4)
            : 0;
      } else if (rider.getVehicle() instanceof Bmp2Entity b) {
         int seat = b.seat(rider);
         if (seat >= 0 && seat < b.spec().seatRoles().size() && b.spec().roofGun(seat) == null) {
            return switch ((TrackedSpec.SeatRole)b.spec().seatRoles().get(seat)) {
               case DRIVER -> 3;
               case PASSENGER, LOADER -> 1;
               default -> 0;
            };
         } else {
            return 0;
         }
      } else {
         return 0;
      }
   }

   private static boolean ownView(Entity player) {
      Minecraft mc = Minecraft.getInstance();
      return player == mc.player && mc.getCameraEntity() == player && mc.options.getCameraType().isFirstPerson();
   }

   private static boolean upright(AbstractClientPlayer player) {
      return !player.isInvisible() && !player.isSpectator() && (player.isPassenger() || player.getPose() == Pose.STANDING || player.getPose() == Pose.CROUCHING);
   }

   private static HandGestures.Arm arm(AbstractClientPlayer player, float partial) {
      return arm(player, partial, Double.NaN);
   }

   public static double[] reach(Entity person, float partial, double yaw) {
      if (!ACTIVE.isEmpty() && person instanceof AbstractClientPlayer player && !player.isPassenger()) {
         HandGestures.Arm a = arm(player, partial, Math.toRadians(yaw));
         return a == null ? null : new double[]{a.left() ? 1.0 : 0.0, a.target().x(), a.target().y(), a.target().z(), a.amount()};
      } else {
         return null;
      }
   }

   private static HandGestures.Arm arm(AbstractClientPlayer player, float partial, double turned) {
      HandGestures.Gesture g = active(player);
      if (g != null && upright(player)) {
         Vec3 world = target(g, player, partial);
         if (world == null) {
            return null;
         } else {
            Vec3 origin = vec(player.getPosition(partial));
            Quat tilt = Quat.IDENTITY;
            double scale = 1.0;
            double yaw = Double.isNaN(turned) ? Math.toRadians(Mth.rotLerp(partial, player.yBodyRotO, player.yBodyRot)) : turned;
            if (player.getVehicle() instanceof Bmp2Entity b) {
               Bmp2Client.RiderFrame f = Bmp2Client.riderFrame(b, player, partial);
               if (f == null) {
                  return null;
               }

               origin = f.origin();
               tilt = f.tilt();
               yaw = Math.toRadians(f.yaw());
               scale = 0.8;
            } else if (player.isCrouching()) {
               origin = origin.add(new Vec3(0.0, -0.125, 0.0));
            }

            Vec3 local = tilt.conjugate().rotate(world.subtract(origin)).multiply(1.0 / scale);
            Vec3 point = HumveeDriverPose.modelPoint(new Vec3(0.0, 0.75, 0.0), yaw, local);
            return new HandGestures.Arm(left(g, player, point.x()), origin, tilt, scale, yaw, point, g.amount());
         }
      } else {
         return null;
      }
   }

   public static void hands(BiFunction<Entity, Float, double[]> leads) {
      hands = leads;
   }

   private static HandGestures.Led[] led(Entity player, float partial) {
      BiFunction<Entity, Float, double[]> leads = hands;
      if (leads == null) {
         return NONE;
      } else {
         double[] n;
         try {
            n = leads.apply(player, partial);
         } catch (RuntimeException var8) {
            hands = null;
            return NONE;
         }

         if (n != null && n.length >= 8 && player instanceof AbstractClientPlayer p && upright(p) && !DriverPoseClient.posedHere(player)) {
            HandGestures.Led[] out = new HandGestures.Led[n.length / 8];

            for (int i = 0; i < out.length; i++) {
               int k = i * 8;
               out[i] = new HandGestures.Led(
                  n[k] > 0.5, new Vec3(n[k + 1], n[k + 2], n[k + 3]), Mth.clamp(n[k + 4], 0.0, 1.0), new Vec3(n[k + 5], n[k + 6], n[k + 7])
               );
            }

            return out;
         } else {
            return NONE;
         }
      }
   }

   private static long key(Entity player, boolean left) {
      return player.getId() * 2L + (left ? 1 : 0);
   }

   private static Quat turn(ModelPart part) {
      Quaternionf q = new Quaternionf().rotationZYX(part.zRot, part.yRot, part.xRot);
      return new Quat(q.x, q.y, q.z, q.w);
   }

   private static Vec3 palmOf(ModelPart arm, boolean left) {
      return new Vec3(arm.x, arm.y, arm.z).add(turn(arm).rotate(new Vec3(left ? 1.0 : -1.0, 10.4, 0.0)));
   }

   private static HumveeDriverPose.Bone bend(AbstractClientPlayer player, HandGestures.Led l) {
      double side = l.left() ? 1.0 : -1.0;
      boolean slim = player.getModelName().equals("slim");
      Vec3 start = new Vec3(side * (slim ? 5.5 : 6.0), player.isCrouching() ? 3.2 : 0.0, 0.0);
      Vec3 pole = new Vec3(side * 2.5, 7.0, 2.4).lerp(l.pole(), l.amount());
      if (drawn != null && drawnId == player.getId()) {
         ModelPart arm = l.left() ? drawn.leftArm : drawn.rightArm;
         Quat chest = turn(drawn.body);
         start = new Vec3(arm.x, arm.y, arm.z).add(chest.rotate(new Vec3(side * (slim ? 0.5 : 1.0), -2.0, 0.0)));
         pole = chest.rotate(pole);
      }

      Vec3 hanging = HANGING.getOrDefault(key(player, l.left()), start.add(new Vec3(side * 0.6, 10.6, -0.4)));
      HumveeDriverPose.Bone b = HumveeDriverPose.solve(start, hanging.lerp(l.palm(), l.amount()), pole, 6.0, 5.0, null);
      return new HumveeDriverPose.Bone(b.start(), b.elbow(), b.end(), b.upper(), b.lower(), b.elbow().add(b.lower().rotate(Vec3.Y.multiply(4.0))), b.lower());
   }

   static HumveeDriverPose.Bone ledBone(Entity person, boolean left) {
      if (hands != null && person instanceof AbstractClientPlayer player) {
         for (HandGestures.Led l : led(player, Minecraft.getInstance().getFrameTime())) {
            if (l.left() == left) {
               return bend(player, l);
            }
         }

         return null;
      } else {
         return null;
      }
   }

   static boolean ownBody(Entity person) {
      return ownView(person);
   }

   private static void hide(HumanoidModel<?> model, boolean left) {
      ModelPart part = left ? model.leftArm : model.rightArm;
      if (model instanceof PlayerModel<?> skin) {
         part.visible = false;
         ModelPart sleeve = left ? skin.leftSleeve : skin.rightSleeve;
         sleeve.copyFrom(part);
         sleeve.visible = false;
      }
   }

   private static void lead(HumanoidModel<?> model, AbstractClientPlayer player) {
      for (HandGestures.Led l : led(player, Minecraft.getInstance().getFrameTime())) {
         ModelPart part = l.left() ? model.leftArm : model.rightArm;
         HANGING.put(key(player, l.left()), palmOf(part, l.left()));
         HumveeDriverPose.Bone d = bend(player, l);
         Vec3 up = d.elbow().subtract(d.start());
         float k = (float)l.amount();
         part.xRot = Mth.lerp(k, part.xRot, (float)(-Math.atan2(-up.z(), up.y())));
         part.yRot = Mth.lerp(k, part.yRot, 0.0F);
         part.zRot = Mth.lerp(k, part.zRot, (float)(-Math.atan2(up.x(), Math.hypot(up.y(), up.z()))));
         int g = l.left() ? 3 : 0;
         GIVEN[g] = part.xRot;
         GIVEN[g + 1] = part.yRot;
         GIVEN[g + 2] = part.zRot;
         hide(model, l.left());
      }
   }

   private static void settled(AbstractClientPlayer player, HandGestures.Led[] arms) {
      if (drawn != null && drawnId == player.getId()) {
         for (HandGestures.Led l : arms) {
            ModelPart part = l.left() ? drawn.leftArm : drawn.rightArm;
            int g = l.left() ? 3 : 0;
            if (part.xRot != GIVEN[g] || part.yRot != GIVEN[g + 1] || part.zRot != GIVEN[g + 2]) {
               HANGING.put(key(player, l.left()), palmOf(part, l.left()));
            }
         }
      }
   }

   public static void animate(HumanoidModel<?> model, LivingEntity person) {
      if (hands != null && person instanceof AbstractClientPlayer led) {
         if (model instanceof PlayerModel<?> own) {
            drawn = own;
            drawnId = led.getId();
         }

         lead(model, led);
      }

      if (!ACTIVE.isEmpty() && person instanceof AbstractClientPlayer player && !DriverPoseClient.posedHere(player)) {
         HandGestures.Arm a = arm(player, Minecraft.getInstance().getFrameTime());
         if (a != null) {
            ModelPart part = a.left() ? model.leftArm : model.rightArm;
            Vec3 d = a.target().subtract(new Vec3(a.left() ? 5.0 : -5.0, 2.0, 0.0));
            if (d.length() > 0.001) {
               float pitch = (float)(-Math.atan2(-d.z(), d.y()));
               float roll = (float)(-Math.atan2(d.x(), Math.hypot(d.y(), d.z())));
               float k = (float)a.amount();
               part.xRot = Mth.lerp(k, part.xRot, pitch);
               part.yRot = Mth.lerp(k, part.yRot, 0.0F);
               part.zRot = Mth.lerp(k, part.zRot, roll);
            }

            if (model instanceof PlayerModel<?> skin) {
               part.visible = false;
               ModelPart sleeve = a.left() ? skin.leftSleeve : skin.rightSleeve;
               sleeve.copyFrom(part);
               sleeve.visible = false;
            }
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void others(Post<?, ?> event) {
      drawn = null;
      drawnId = -1;
      if (!ACTIVE.isEmpty() && event.getEntity() instanceof AbstractClientPlayer player && event.getRenderer() instanceof PlayerRenderer renderer) {
         if (!ownView(player) && !DriverPoseClient.posedHere(player)) {
            HandGestures.Arm a = arm(player, event.getPartialTick());
            if (a != null) {
               double side = a.left() ? 1.0 : -1.0;
               double shoulderX = player.getModelName().equals("slim") ? 5.5 : 6.0;
               Vec3 start = new Vec3(side * shoulderX, player.isCrouching() ? 3.2 : 0.0, 0.0);
               Vec3 hanging = start.add(new Vec3(side * 0.6, 10.6, -0.4));
               HumveeDriverPose.Bone bone = HumveeDriverPose.solve(start, hanging.lerp(a.target(), a.amount()), new Vec3(side * 2.5, 7.0, 2.4), 6.0, 5.0, null);
               bone = new HumveeDriverPose.Bone(
                  bone.start(), bone.elbow(), bone.end(), bone.upper(), bone.lower(), bone.elbow().add(bone.lower().rotate(Vec3.Y.multiply(4.0))), bone.lower()
               );
               PoseStack stack = event.getPoseStack();
               stack.pushPose();
               model(stack, a.yaw());
               DriverPoseClient.freeArm(stack, event.getMultiBufferSource(), renderer, player, a.left(), bone, event.getPackedLight(), 1.0);
               stack.popPose();
            }
         }
      }
   }

   private static void model(PoseStack stack, double yaw) {
      stack.mulPose(new Quaternionf().rotationY((float)(Math.PI - yaw)));
      float s = 0.9375F;
      stack.scale(-s, -s, s);
      stack.translate(0.0F, -1.501F, 0.0F);
   }

   @SubscribeEvent
   public static void own(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_ENTITIES && !ACTIVE.isEmpty()) {
         Minecraft mc = Minecraft.getInstance();
         LocalPlayer player = mc.player;
         if (player != null && ownView(player) && upright(player) && !DriverPoseClient.ownArmsHere()) {
            HandGestures.Gesture g = active(player);
            if (g != null) {
               float partial = event.getPartialTick();
               net.minecraft.world.phys.Vec3 camera = event.getCamera().getPosition();
               if (!(camera.distanceTo(player.getEyePosition(partial)) > 0.9)) {
                  Vec3 world = target(g, player, partial);
                  if (world != null) {
                     Quaternionf rotation = event.getCamera().rotation();
                     Quat view = new Quat(rotation.x(), rotation.y(), rotation.z(), rotation.w());
                     Vec3 eye = vec(camera);
                     Vec3 seen = view.conjugate().rotate(world.subtract(eye));
                     boolean left = left(g, player, seen.x() / 0.05859375);
                     double side = left ? 1.0 : -1.0;
                     double k = g.amount();
                     Vec3 shoulder = eye.add(view.rotate(new Vec3(side * 0.25, -0.3, 0.0)));
                     Vec3 reach = world.subtract(shoulder);
                     if (reach.length() > 0.72) {
                        reach = reach.normalized().multiply(0.72);
                     }

                     Vec3 hand = eye.add(view.rotate(new Vec3(side * 0.34, -0.8, 0.25))).lerp(shoulder.add(reach), k);
                     if (!(view.conjugate().rotate(hand.subtract(eye)).z() < 0.08)) {
                        Vec3 from = eye.add(view.rotate(new Vec3(side * 0.42, -0.62, 0.1)));
                        Vec3 start = point(from.subtract(eye));
                        Vec3 end = point(hand.subtract(eye));
                        Vec3 delta = end.subtract(start);
                        if (!(delta.length() < 1.0)) {
                           Vec3 direction = delta.normalized();
                           Vec3 cross = Vec3.Y.cross(direction);
                           Quat turn = direction.y() < -0.999999
                              ? Quat.axisAngle(Vec3.X, Math.PI)
                              : new Quat(cross.x(), cross.y(), cross.z(), 1.0 + direction.y());
                           HumveeDriverPose.Bone bone = new HumveeDriverPose.Bone(
                              start, end.subtract(direction.multiply(5.0)), end, turn, turn, end.subtract(direction), turn
                           );
                           PoseStack stack = event.getPoseStack();
                           stack.pushPose();
                           model(stack, 0.0);
                           BufferSource buffers = mc.renderBuffers().bufferSource();
                           DriverPoseClient.freeArm(
                              stack,
                              buffers,
                              (PlayerRenderer)mc.getEntityRenderDispatcher().getRenderer(player),
                              player,
                              left,
                              bone,
                              mc.getEntityRenderDispatcher().getPackedLightCoords(player, partial),
                              0.82
                           );
                           stack.popPose();
                           buffers.endBatch();
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static Vec3 point(Vec3 offset) {
      return HumveeDriverPose.modelPoint(new Vec3(0.0, 0.75, 0.0), 0.0, offset);
   }

   static {
      HandNetwork.clientReceiver = HandGestures::receive;
   }

   private record Arm(boolean left, Vec3 origin, Quat tilt, double scale, double yaw, Vec3 target, double amount) {
   }

   private static final class Gesture {
      final HandNetwork.Gesture what;
      final long start = Util.getMillis();
      long released;
      double from;
      Boolean left;
      Entity seatedOn;

      Gesture(HandNetwork.Gesture what) {
         this.what = what;
      }

      boolean radio() {
         return this.what.kind() == 1;
      }

      double amount() {
         double t = Util.getMillis() - this.start;
         if (this.radio()) {
            return this.released == 0L ? HandGestures.ease(t / 380.0) : this.from * (1.0 - HandGestures.ease((Util.getMillis() - this.released) / 320.0));
         } else {
            return t < 190.0 ? HandGestures.ease(t / 190.0) : (t < 520.0 ? 1.0 : 1.0 - HandGestures.ease((t - 520.0) / 300.0));
         }
      }

      boolean over() {
         long now = Util.getMillis();
         return this.radio() ? this.released != 0L && now - this.released > 320.0 : now - this.start > 820.0;
      }
   }

   @EventBusSubscriber(
      modid = "ivf",
      value = {Dist.CLIENT},
      bus = Bus.MOD
   )
   public static final class Layers {
      private Layers() {
      }

      @SubscribeEvent(
         priority = EventPriority.HIGHEST
      )
      public static void add(AddLayers event) {
         for (String skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof PlayerRenderer renderer) {
               renderer.addLayer(new HandGestures.LedArms(renderer));
            }
         }
      }
   }

   private record Led(boolean left, Vec3 palm, double amount, Vec3 pole) {
   }

   private static final class LedArms extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
      private final PlayerRenderer renderer;

      LedArms(PlayerRenderer renderer) {
         super(renderer);
         this.renderer = renderer;
      }

      public void render(
         PoseStack stack,
         MultiBufferSource buffers,
         int light,
         AbstractClientPlayer player,
         float limbSwing,
         float limbAmount,
         float partial,
         float age,
         float headYaw,
         float headPitch
      ) {
         if (HandGestures.hands != null && !HandGestures.ownView(player)) {
            HandGestures.Led[] arms = HandGestures.led(player, partial);
            HandGestures.settled(player, arms);

            for (HandGestures.Led l : arms) {
               DriverPoseClient.freeArm(stack, buffers, this.renderer, player, l.left(), HandGestures.bend(player, l), light, 1.0);
            }
         }
      }
   }
}
