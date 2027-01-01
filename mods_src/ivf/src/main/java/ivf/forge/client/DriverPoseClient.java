package ivf.forge.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.ah1z.Ah1zEntity;
import ivf.forge.aircraft.ah1z.client.Ah1zCrewPose;
import ivf.forge.aircraft.client.Su25PilotPose;
import ivf.forge.aircraft.f16.F16Entity;
import ivf.forge.aircraft.f16.client.F16PilotPose;
import ivf.forge.aircraft.mi8.Mi8Entity;
import ivf.forge.aircraft.mi8.client.Mi8CrewPose;
import ivf.forge.mixin.DriverModelPartAccess;
import ivf.forge.mixin.LivingRendererModelAccess;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.VehicleNetwork;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.BentLimb;
import ivf.humvee.HumveeCabinPose;
import ivf.humvee.HumveeDriverPose;
import ivf.humvee.HumveeRig;
import ivf.humvee.HumveeSteeringVisual;
import ivf.humvee.HumveeVariant;
import ivf.humvee.QuadRiderPose;
import ivf.humvee.SeatFit;
import ivf.humvee.bike.BikePassengerPose;
import ivf.humvee.bike.BikeRiderPose;
import ivf.humvee.bike.BikeVisual;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.vehicle.WheeledVehicle;
import ivf.render.model.ObjModel;
import ivf.render.model.SplitLimbMesh;
import ivf.render.scene.RenderAssembly;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.Map.Entry;
import java.util.function.BiFunction;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.ModelPart.Cube;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderArmEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.client.event.RenderPlayerEvent.Post;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.event.level.LevelEvent.Unload;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector4f;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class DriverPoseClient {
   private static final boolean VERIFY = Boolean.getBoolean("ivf.driverPoseSmoke")
      || Boolean.getBoolean("ivf.bikePoseSmoke")
      || Boolean.getBoolean("ivf.bikePassengerSmoke");
   private static final HumveeDriverPose.Hands REST_HANDS = new HumveeDriverPose.Motion().update(0.0, 0.0);
   private static long renderFrame;
   private static final Map<HumveeEntity, DriverPoseClient.WheelMotion> MOTION = new WeakHashMap<>();
   private static final Map<HumveeEntity, DriverPoseClient.CabinMotion> CABINS = new WeakHashMap<>();
   private static final Map<HumveeEntity, DriverPoseClient.PassengerMotion> PASSENGERS = new WeakHashMap<>();
   private static final Map<ModelPart, List<DriverPoseClient.Mesh>> MESHES = new WeakHashMap<>();
   private static final Map<ModelPart, List<ObjModel.Vertex>> LOWER_TORSOS = new WeakHashMap<>();
   private static final ThreadLocal<ArrayDeque<DriverPoseClient.Context>> CONTEXT = ThreadLocal.withInitial(ArrayDeque::new);
   private static final DriverPoseClient.Context INACTIVE = new DriverPoseClient.Context();
   private static int selfPass;
   private static long armDraws;
   private static long legDraws;
   private static long torsoDraws;
   private static long bodyFrames;
   private static long observerFrames;
   private static long wideFrames;
   private static long slimFrames;
   private static long passengerHoldFrames;
   private static long passengerRestFrames;
   private static long shiftFrames;
   private static long cabPassengerFrames;
   private static long yawLocks;
   private static double maxGripError;
   private static double headMinimum = 10.0;
   private static double headMaximum = -10.0;
   private static double minimumWheel;
   private static double maximumWheel;
   private static final Map<HumveeVariant, HumveeDriverPose.Wheel> WHEELS = new HashMap<>();
   private static final Map<HumveeVariant, QuadRiderPose.Bars> BARS = new HashMap<>();
   private static BiFunction<Entity, Float, double[]> scenes;
   private static final ThreadLocal<ArrayDeque<Object>> SWAPPED = ThreadLocal.withInitial(ArrayDeque::new);
   private static final Object KEPT = new Object();
   private static PlayerModel<AbstractClientPlayer> plainDefault;
   private static PlayerModel<AbstractClientPlayer> plainSlim;
   static final int RIGHT_ARM = 0;
   static final int LEFT_ARM = 1;
   static final int RIGHT_LEG = 2;
   static final int LEFT_LEG = 3;
   static final int BODY = 4;
   static final int HEAD = 5;

   private static HumveeCabinPose.State cabin(HumveeEntity vehicle, RenderAssembly.Frame frame) {
      return CABINS.computeIfAbsent(vehicle, k -> new DriverPoseClient.CabinMotion()).update(vehicle, frame);
   }

   public static RenderAssembly.LocalPose gearLever(HumveeEntity vehicle, RenderAssembly.Frame frame) {
      return gearLever(vehicle, frame, HumveeCabinPose.Lever.GEAR);
   }

   public static RenderAssembly.LocalPose gearLever(HumveeEntity vehicle, RenderAssembly.Frame frame, HumveeCabinPose.Lever lever) {
      return HumveeCabinPose.lever(cabin(vehicle, frame), lever);
   }

   public static HumveeCabinPose.State gearState(HumveeEntity vehicle) {
      DriverPoseClient.CabinMotion motion = CABINS.get(vehicle);
      return motion == null ? HumveeCabinPose.State.REST : motion.motion.state();
   }

   public static double gearReach(HumveeEntity vehicle) {
      DriverPoseClient.CabinMotion motion = CABINS.get(vehicle);
      return motion == null ? 0.0 : motion.motion.state().reach();
   }

   private static boolean posed(HumveeEntity h, Entity rider) {
      int seat = h.seat(rider);
      return seat >= 0 && (!h.isGunner(rider) || h.variant().seatedGunner()) && !h.variant().standingSeat(seat);
   }

   private static HumveeDriverPose.Wheel wheelOf(HumveeEntity h) {
      return !h.variant().custom() ? HumveeDriverPose.Wheel.HUMVEE : WHEELS.computeIfAbsent(h.variant(), v -> {
         HumveeSteeringVisual.Spec spec = HumveeSteeringVisual.of(v);
         double radius = 0.19;

         try {
            Vec3 side = Vec3.X.subtract(spec.axis().multiply(Vec3.X.dot(spec.axis())));
            side = side.length() < 1.0E-6 ? Vec3.Y : side.normalized();
            double widest = 0.0;

            for (RenderAssembly.Binding b : HumveeClient.assembly(h).bindings()) {
               ObjModel.Mesh mesh = b.model().meshes().get(b.mesh());
               if (mesh.name().equals(v.steeringMesh())) {
                  for (ObjModel.Vertex vertex : mesh.vertices()) {
                     widest = Math.max(widest, Math.abs(vertex.position().multiply(b.scale()).add(b.offset()).subtract(spec.pivot()).dot(side)));
                  }
               }
            }

            if (widest > 0.0) {
               radius = Mth.clamp(0.93 * widest, 0.12, 0.3);
            }
         } catch (RuntimeException var13) {
         }

         return HumveeDriverPose.Wheel.of(spec, radius, v.seats().get(0));
      });
   }

   private static QuadRiderPose.Bars barsOf(HumveeEntity h) {
      return BARS.computeIfAbsent(h.variant(), v -> {
         HumveeSteeringVisual.Spec spec = HumveeSteeringVisual.of(v);

         try {
            double widest = 0.0;
            List<Vec3> points = new ArrayList<>();

            for (RenderAssembly.Binding b : HumveeClient.assembly(h).bindings()) {
               ObjModel.Mesh mesh = b.model().meshes().get(b.mesh());
               if (mesh.name().equals(v.steeringMesh())) {
                  for (ObjModel.Vertex vertex : mesh.vertices()) {
                     Vec3 p = vertex.position().multiply(b.scale()).add(b.offset());
                     points.add(p);
                     widest = Math.max(widest, p.x());
                  }
               }
            }

            if (widest > 0.05) {
               double sx = 0.0;
               double sy = 0.0;
               double sz = 0.0;
               int n = 0;

               for (Vec3 p : points) {
                  if (p.x() >= 0.8 * widest) {
                     sx += p.x();
                     sy += p.y();
                     sz += p.z();
                     n++;
                  }
               }

               if (n > 0) {
                  return new QuadRiderPose.Bars(spec.pivot(), spec.axis(), new Vec3(sx / n, sy / n, sz / n));
               }
            }
         } catch (RuntimeException var15) {
         }

         return QuadRiderPose.Bars.of(spec.pivot(), spec.axis(), 0.3, 0.25);
      });
   }

   private DriverPoseClient() {
   }

   public static void scene(BiFunction<Entity, Float, double[]> poses) {
      scenes = poses;
   }

   private static double[] sceneOf(Entity player, float partial) {
      BiFunction<Entity, Float, double[]> poses = scenes;
      if (poses == null) {
         return null;
      } else {
         try {
            double[] pose = poses.apply(player, partial);
            return pose != null && pose.length >= 47 ? pose : null;
         } catch (RuntimeException var4) {
            scenes = null;
            return null;
         }
      }
   }

   private static Vec3 at(double[] scene, int i) {
      return new Vec3(scene[i], scene[i + 1], scene[i + 2]);
   }

   private static HumveeDriverPose.Bone limb(double[] scene, int limb, boolean arm) {
      int i = 11 + 9 * limb;
      HumveeDriverPose.Bone b = HumveeDriverPose.solve(at(scene, i), at(scene, i + 3), at(scene, i + 6), 6.0, arm ? 5.0 : 6.0, null);
      return arm ? new HumveeDriverPose.Bone(b.start(), b.elbow(), b.end(), b.upper(), b.lower(), b.end().subtract(b.lower().rotate(Vec3.Y)), b.lower()) : b;
   }

   public static void begin(AbstractClientPlayer player, float partial, PoseStack pose) {
      double[] scene = sceneOf(player, partial);
      DriverPoseClient.Context c = scene != null
         ? new DriverPoseClient.Context(player, partial, pose, scene)
         : (
            !BoardingClient.climbs(player)
                  && !(player.getVehicle() instanceof HumveeEntity h && posed(h, player) && h.poseBuffer.ready())
                  && !(player.getVehicle() instanceof Su25Entity jet && Su25PilotPose.posed(jet, player))
                  && !severCrew(player) && !ah1zCrew(player)
                  && !f16Pilot(player)
               ? INACTIVE
               : new DriverPoseClient.Context(player, partial, pose)
         );
      CONTEXT.get().push(c);
      if (VERIFY && c.active) {
         if (player.getModelName().equals("slim")) {
            slimFrames++;
         } else {
            wideFrames++;
         }
      }
   }

   public static void end() {
      ArrayDeque<DriverPoseClient.Context> stack = CONTEXT.get();
      if (!stack.isEmpty()) {
         DriverPoseClient.Context c = stack.pop();
         if (c.turned != null) {
            c.turned.zRot = 0.0F;
            c.turned.y = 0.0F;
         }
      }
   }

   private static DriverPoseClient.Context current() {
      DriverPoseClient.Context c = CONTEXT.get().peek();
      return c != null && c.active ? c : null;
   }

   public static float bodyYaw(LivingEntity person, float original) {
      DriverPoseClient.Context c = current();
      if (c != null && c.player == person) {
         yawLocks++;
         return c.yaw;
      } else {
         return original;
      }
   }

   private static PlayerModel<AbstractClientPlayer> plain(boolean slim) {
      if (slim ? plainSlim == null : plainDefault == null) {
         PlayerModel<AbstractClientPlayer> model = new PlayerModel(
            LayerDefinition.create(PlayerModel.createMesh(CubeDeformation.NONE, slim), 64, 64).bakeRoot(), slim
         );
         if (slim) {
            plainSlim = model;
         } else {
            plainDefault = model;
         }
      }

      return slim ? plainSlim : plainDefault;
   }

   private static boolean replacedParts(PlayerModel<?> model) {
      return model.head.getClass().getName().startsWith("traben.entity_model_features.");
   }

   public static void swapModel(PlayerRenderer renderer, AbstractClientPlayer player) {
      Object kept = KEPT;
      DriverPoseClient.Context c = current();
      if (c != null
         && c.player == player
         && renderer instanceof LivingRendererModelAccess access
         && access.ivfModel() instanceof PlayerModel<?> own
         && replacedParts(own)) {
         access.ivfSetModel(plain(player.getModelName().equals("slim")));
         kept = own;
      }

      SWAPPED.get().push(kept);
   }

   public static void restoreModel(PlayerRenderer renderer) {
      ArrayDeque<Object> stack = SWAPPED.get();
      if (!stack.isEmpty()) {
         Object kept = stack.pop();
         if (kept != KEPT && renderer instanceof LivingRendererModelAccess access) {
            access.ivfSetModel((EntityModel<?>)kept);
         }
      }
   }

   public static boolean seatedHands() {
      DriverPoseClient.Context c = current();
      return c != null
         && (c.driver || c.bike || c.climbing || c.scene != null || c.oneArm != null && c.oneArm.left() == (c.player.getMainArm() == HumanoidArm.LEFT));
   }

   public static boolean firstBody() {
      DriverPoseClient.Context c = current();
      return c != null && c.first;
   }

   public static float headYaw(LivingEntity person, float original) {
      DriverPoseClient.Context c = current();
      if (c == null || c.player != person) {
         return original;
      } else if (c.scene != null) {
         return (float)Math.toDegrees(c.scene[8]);
      } else {
         float own = Mth.clamp(Mth.wrapDegrees(Mth.rotLerp(c.partial, person.yHeadRotO, person.yHeadRot) - c.yaw), -85.0F, 85.0F);
         return c.climbing ? Mth.clamp(BoardingClient.headYaw(person, own), -85.0F, 85.0F) : own;
      }
   }

   public static void pose(HumanoidModel<?> model, LivingEntity person) {
      DriverPoseClient.Context c = current();
      if (c != null && c.player == person) {
         model.body.setPos(0.0F, 0.0F, 0.0F);
         model.body.setRotation(0.0F, 0.0F, 0.0F);
         model.head.yRot = (float)Math.toRadians(headYaw(person, 0.0F));
         if (c.climbing) {
            model.head.xRot = (float)Math.toRadians(BoardingClient.headPitch(person, Mth.lerp(c.partial, person.xRotO, person.getXRot())));
         }

         if (c.scene != null) {
            model.head.setRotation((float)c.scene[7], (float)c.scene[8], (float)c.scene[9]);
            model.head.y = (float)(-c.scene[10]);
            c.turned = model.head;
         }

         model.hat.copyFrom(model.head);
         c.bind(model);
      }
   }

   public static void copied(HumanoidModel<?> target) {
      DriverPoseClient.Context c = current();
      if (c != null) {
         c.bind(target);
      }
   }

   public static DriverPoseClient.ArmorPose armorPose(Entity person) {
      DriverPoseClient.Context c = current();
      if (c != null && c.player == person) {
         HumveeDriverPose.Pose p = c.pose;
         return new DriverPoseClient.ArmorPose(
            c.first, (float)p.torsoX(), (float)(-p.lift()), (float)p.torsoZ(), (float)p.torsoPitch(), (float)p.torsoRoll(), (float)p.torsoScale()
         );
      } else {
         return null;
      }
   }

   public static void heldItemOffset(PoseStack stack) {
      DriverPoseClient.Context c = current();
      if (c != null && !c.animatedHands) {
         stack.translate(c.pose.torsoX() / 16.0, -c.pose.lift() / 16.0, c.pose.torsoZ() / 16.0);
      }
   }

   public static boolean renderPart(ModelPart part, PoseStack stack, VertexConsumer target, int light, int overlay, float r, float g, float b, float a) {
      DriverPoseClient.Context c = current();
      if (c == null) {
         return false;
      } else if (c.first && c.heads.contains(part)) {
         return true;
      } else if (!c.torsos.contains(part) && !c.neck.contains(part)) {
         DriverPoseClient.Limb limb = c.limbs.get(part);
         if (limb == null) {
            return false;
         } else if (part.visible && !part.skipDraw) {
            if (!limb.arm || (limb.bone == c.pose.leftArm() ? !c.hideLeftArm : !c.hideRightArm)) {
               List<DriverPoseClient.Mesh> meshes = MESHES.computeIfAbsent(part, p -> mesh(p, limb.arm));
               if (meshes.isEmpty()) {
                  return false;
               } else {
                  if (VERIFY && limb.arm && c.animatedHands && c.leftWorld != null) {
                     Vec3 end = limb.bone.wrist().add(limb.bone.hand().rotate(Vec3.Y));
                     Vector4f actual = new Vector4f((float)(end.x() / 16.0), (float)(end.y() / 16.0), (float)(end.z() / 16.0), 1.0F)
                        .mul(stack.last().pose());
                     Vec3 point = (limb.bone == c.pose.leftArm() ? c.leftWorld : c.rightWorld).subtract(c.entityOrigin);
                     Vector4f expected = new Vector4f((float)point.x(), (float)point.y(), (float)point.z(), 1.0F).mul(c.entry);
                     maxGripError = Math.max(maxGripError, (double)actual.distance(expected));
                  }

                  boolean bikeView = c.first && c.player.getVehicle() instanceof HumveeEntity vehicle && vehicle.variant().bike();
                  double thickness = c.first && limb.arm ? (bikeView ? 0.72 : 0.82) : 1.0;
                  BentLimb.Frames frames = BentLimb.Frames.of(limb.bone, limb.arm);

                  for (DriverPoseClient.Mesh mesh : meshes) {
                     bent(stack, target, mesh.vertices, frames, mesh.centerX, mesh.centerZ, 1.0, thickness, light, overlay, r, g, b, a);
                  }

                  if (limb.arm) {
                     armDraws++;
                  } else {
                     legDraws++;
                  }

                  return true;
               }
            } else {
               return true;
            }
         } else {
            return true;
         }
      } else if (part.visible && !part.skipDraw) {
         stack.pushPose();
         stack.translate(c.pose.torsoX() / 16.0, -c.pose.lift() / 16.0, c.pose.torsoZ() / 16.0);
         if (c.torsos.contains(part)) {
            stack.mulPose(new Quaternionf().rotationZ((float)c.pose.torsoRoll()));
            stack.mulPose(new Quaternionf().rotationX((float)c.pose.torsoPitch()));
            stack.scale(1.0F, (float)c.pose.torsoScale(), 1.0F);
         }

         part.translateAndRotate(stack);
         if (c.first && c.bike && c.torsos.contains(part)) {
            List<ObjModel.Vertex> mesh = LOWER_TORSOS.computeIfAbsent(part, DriverPoseClient::lowerTorso);
            draw(stack, target, mesh, Vec3.ZERO, Quat.IDENTITY, 0.0, 0.0, 0.0, light, overlay, r, g, b, a, 1.0, 1.0);
            torsoDraws++;
         } else {
            for (Cube cube : ((DriverModelPartAccess)(Object)part).ivfCubes()) {
               cube.compile(stack.last(), target, light, overlay, r, g, b, a);
            }
         }

         stack.popPose();
         return true;
      } else {
         return true;
      }
   }

   static boolean posedHere(Entity rider) {
      return severCrew(rider) || sceneOf(rider, 1.0F) != null
         || BoardingClient.climbs(rider)
         || rider.getVehicle() instanceof HumveeEntity h && posed(h, rider) && h.poseBuffer.ready();
   }

   static boolean ownArmsHere() {
      return ownDriver();
   }

   static void freeArm(
      PoseStack stack,
      MultiBufferSource buffers,
      PlayerRenderer renderer,
      AbstractClientPlayer player,
      boolean left,
      HumveeDriverPose.Bone bone,
      int light,
      double thickness
   ) {
      PlayerModel<AbstractClientPlayer> model = plain(player.getModelName().equals("slim"));
      VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucent(renderer.getTextureLocation(player)));
      int overlay = OverlayTexture.NO_OVERLAY;
      boolean sleeve = player.isModelPartShown(left ? PlayerModelPart.LEFT_SLEEVE : PlayerModelPart.RIGHT_SLEEVE);

      for (ModelPart part : left ? List.of(model.leftArm, model.leftSleeve) : List.of(model.rightArm, model.rightSleeve)) {
         boolean skin = part == model.leftArm || part == model.rightArm;
         if (skin || sleeve) {
            for (DriverPoseClient.Mesh mesh : MESHES.computeIfAbsent(part, p -> mesh(p, true))) {
               bent(
                  stack, out, mesh.vertices, BentLimb.Frames.of(bone, true), mesh.centerX, mesh.centerZ, 1.0, thickness, light, overlay, 1.0F, 1.0F, 1.0F, 1.0F
               );
            }
         }
      }
   }

   private static List<DriverPoseClient.Mesh> mesh(ModelPart part, boolean arm) {
      ArrayList<DriverPoseClient.Mesh> result = new ArrayList<>();

      for (Cube cube : ((DriverModelPartAccess)(Object)part).ivfCubes()) {
         DriverPoseClient.Capture capture = new DriverPoseClient.Capture();
         cube.compile(new PoseStack().last(), capture, 0, 0, 1.0F, 1.0F, 1.0F, 1.0F);
         result.add(
            new DriverPoseClient.Mesh(
               BentLimb.cut(capture.vertices, arm ? BentLimb.ARM : BentLimb.LEG),
               (cube.minX + cube.maxX) * 0.5,
               (cube.minZ + cube.maxZ) * 0.5
            )
         );
      }

      return List.copyOf(result);
   }

   private static void bent(
      PoseStack stack,
      VertexConsumer out,
      List<BentLimb.Vertex> vertices,
      BentLimb.Frames frames,
      double cx,
      double cz,
      double width,
      double thickness,
      int light,
      int overlay,
      float r,
      float g,
      float b,
      float a
   ) {
      Pose pose = stack.last();

      for (BentLimb.Vertex v : vertices) {
         Vec3 p = frames.place(v, (v.position().x() - cx) * width * thickness, (v.position().z() - cz) * thickness);
         Vec3 n = frames.normal(v);
         out.vertex(pose.pose(), (float)(p.x() / 16.0), (float)(p.y() / 16.0), (float)(p.z() / 16.0))
            .color(r, g, b, a)
            .uv((float)v.u(), (float)v.v())
            .overlayCoords(overlay)
            .uv2(light)
            .normal(pose.normal(), (float)n.x(), (float)n.y(), (float)n.z())
            .endVertex();
      }
   }

   private static HumveeDriverPose.Bone bone(DriverPoseClient.Context c, int limb) {
      boolean arm = limb <= 1;
      boolean left = limb == 1 || limb == 3;
      if (!arm || c.animatedHands || c.oneArm != null && c.oneArm.left() == left) {
         return arm ? (left ? c.pose.leftArm() : c.pose.rightArm()) : (left ? c.pose.leftLeg() : c.pose.rightLeg());
      } else {
         return null;
      }
   }

   static boolean bends(Entity person, int limb) {
      DriverPoseClient.Context c = current();
      return c != null && c.player == person && bone(c, limb) != null;
   }

   static void armor(PoseStack stack, VertexConsumer out, List<BentLimb.Vertex> vertices, int limb, double width, int light) {
      DriverPoseClient.Context c = current();
      if (c != null) {
         boolean arm = limb <= 1;
         if (!arm || (limb == 1 ? !c.hideLeftArm : !c.hideRightArm)) {
            boolean bikeView = c.first && c.player.getVehicle() instanceof HumveeEntity vehicle && vehicle.variant().bike();
            bent(
               stack,
               out,
               vertices,
               BentLimb.Frames.of(bone(c, limb), arm),
               limb == 0 ? -1.0 : (limb == 1 ? 1.0 : 0.0),
               0.0,
               width,
               c.first && arm ? (bikeView ? 0.72 : 0.82) : 1.0,
               light,
               OverlayTexture.NO_OVERLAY,
               1.0F,
               1.0F,
               1.0F,
               1.0F
            );
         }
      }
   }

   public static int follow(Entity person, PoseStack stack, ModelPart part, int limb) {
      DriverPoseClient.Context c = current();
      if (c != null && c.player == person) {
         boolean wrist = limb > 5;
         if (wrist) {
            limb -= 6;
         }

         if (!c.first || limb != 5 && (limb != 4 || c.bike && c.driver) && (limb != 1 || !c.hideLeftArm) && (limb != 0 || !c.hideRightArm)) {
            HumveeDriverPose.Bone bone = limb <= 3 ? bone(c, limb) : null;
            if (bone != null) {
               onBone(stack, bone, limb, c.player.getModelName().equals("slim"), wrist);
               return 1;
            } else {
               stack.translate(c.pose.torsoX() / 16.0, -c.pose.lift() / 16.0, c.pose.torsoZ() / 16.0);
               if (limb == 4) {
                  stack.mulPose(new Quaternionf().rotationZ((float)c.pose.torsoRoll()));
                  stack.mulPose(new Quaternionf().rotationX((float)c.pose.torsoPitch()));
                  stack.scale(1.0F, (float)c.pose.torsoScale(), 1.0F);
               }

               part.translateAndRotate(stack);
               return 1;
            }
         } else {
            return 2;
         }
      } else {
         boolean onWrist = limb > 5;
         int arm = onWrist ? limb - 5 - 1 : limb;
         HumveeDriverPose.Bone free = arm <= 1 ? HandGestures.ledBone(person, arm == 1) : null;
         if (free == null) {
            return 0;
         } else if (HandGestures.ownBody(person)) {
            return 2;
         } else {
            onBone(stack, free, arm, person instanceof AbstractClientPlayer p && p.getModelName().equals("slim"), onWrist);
            return 1;
         }
      }
   }

   private static void onBone(PoseStack stack, HumveeDriverPose.Bone bone, int limb, boolean slim, boolean wrist) {
      boolean arm = limb <= 1;
      double cx = !arm ? 0.0 : (slim ? 0.5 : 1.0) * (limb == 1 ? 1 : -1);
      Quat q = bone.upper();
      if (wrist) {
         q = bone.hand();
         stack.translate(bone.wrist().x() / 16.0, bone.wrist().y() / 16.0, bone.wrist().z() / 16.0);
         stack.mulPose(new Quaternionf((float)q.x(), (float)q.y(), (float)q.z(), (float)q.w()));
         stack.translate(-cx / 16.0, -0.5, 0.0);
      } else {
         stack.translate(bone.start().x() / 16.0, bone.start().y() / 16.0, bone.start().z() / 16.0);
         stack.mulPose(new Quaternionf((float)q.x(), (float)q.y(), (float)q.z(), (float)q.w()));
         stack.scale(1.0F, (float)(bone.elbow().subtract(bone.start()).length() / 6.0), 1.0F);
         stack.translate(-cx / 16.0, (arm ? 2.0 : 0.0) / 16.0, 0.0);
      }
   }

   static void ledArmor(PoseStack stack, VertexConsumer out, List<BentLimb.Vertex> vertices, int limb, HumveeDriverPose.Bone bone, double width, int light) {
      bent(
         stack, out, vertices, BentLimb.Frames.of(bone, true), limb == 0 ? -1.0 : 1.0, 0.0, width, 1.0, light, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F
      );
   }

   private static List<ObjModel.Vertex> lowerTorso(ModelPart part) {
      ArrayList<ObjModel.Vertex> result = new ArrayList<>();

      for (Cube cube : ((DriverModelPartAccess)(Object)part).ivfCubes()) {
         DriverPoseClient.Capture capture = new DriverPoseClient.Capture();
         cube.compile(new PoseStack().last(), capture, 0, 0, 1.0F, 1.0F, 1.0F, 1.0F);
         result.addAll(SplitLimbMesh.split(capture.vertices, 10.5, true).lower());
      }

      return List.copyOf(result);
   }

   private static void draw(
      PoseStack stack,
      VertexConsumer out,
      List<ObjModel.Vertex> vertices,
      Vec3 origin,
      Quat rotation,
      double cx,
      double cy,
      double cz,
      int light,
      int overlay,
      float r,
      float g,
      float b,
      float a,
      double stretch,
      double thickness
   ) {
      stack.pushPose();
      stack.translate(origin.x() / 16.0, origin.y() / 16.0, origin.z() / 16.0);
      stack.mulPose(new Quaternionf((float)rotation.x(), (float)rotation.y(), (float)rotation.z(), (float)rotation.w()));
      stack.scale((float)thickness, (float)stretch, (float)thickness);
      Pose pose = stack.last();

      for (ObjModel.Vertex v : vertices) {
         Vec3 p = v.position();
         Vec3 n = v.normal();
         out.vertex(pose.pose(), (float)((p.x() - cx) / 16.0), (float)((p.y() - cy) / 16.0), (float)((p.z() - cz) / 16.0))
            .color(r, g, b, a)
            .uv((float)v.u(), (float)v.v())
            .overlayCoords(overlay)
            .uv2(light)
            .normal(pose.normal(), (float)n.x(), (float)n.y(), (float)n.z())
            .endVertex();
      }

      stack.popPose();
   }

   private static boolean ownBody() {
      Minecraft mc = Minecraft.getInstance();
      return mc.player != null
         && !GunScope.hidesBody()
         && !mc.player.isSpectator()
         && mc.options.getCameraType().isFirstPerson()
         && mc.getCameraEntity() == mc.player
         && (
            BoardingClient.climbs(mc.player)
               || mc.player.getVehicle() instanceof HumveeEntity h && posed(h, mc.player) && h.poseBuffer.ready()
               || mc.player.getVehicle() instanceof Su25Entity jet && Su25PilotPose.posed(jet, mc.player)
               || severCrew(mc.player) || ah1zCrew(mc.player)
               || f16Pilot(mc.player)
         );
   }

   private static boolean severCrew(Entity person){
      return person.getVehicle() instanceof ru.front.field.CometRig rig && rig.chassis!=null && rig.seat(person)>=0;
   }
   private static boolean f16Pilot(Entity player) {
      return player.getVehicle() instanceof F16Entity jet && F16PilotPose.posed(jet, player);
   }

   private static boolean ah1zCrew(Entity player) {
      return player.getVehicle() instanceof Ah1zEntity heli && heli.crewStation(player) >= 0 || mi8Pilot(player);
   }

   private static boolean mi8Pilot(Entity player) {
      return player.getVehicle() instanceof Mi8Entity heli && Mi8CrewPose.posed(heli.crewStation(player));
   }

   private static boolean emptyHands(AbstractClientPlayer player) {
      return player.getMainHandItem().isEmpty() && player.getOffhandItem().isEmpty();
   }

   private static boolean ownDriver() {
      Minecraft mc = Minecraft.getInstance();
      return ownBody()
         && (
            BoardingClient.climbs(mc.player)
               || mc.player.getVehicle() instanceof Su25Entity
               || severCrew(mc.player) || ah1zCrew(mc.player)
               || f16Pilot(mc.player)
               || mc.player.getVehicle() instanceof HumveeEntity h && (h.seat(mc.player) == 0 || h.variant().bike() || emptyHands(mc.player))
         );
   }

   @SubscribeEvent
   public static void hand(RenderHandEvent event) {
      if (ownDriver()) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void arm(RenderArmEvent event) {
      if (ownDriver()) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void frame(RenderTickEvent event) {
      if (event.phase == Phase.START) {
         renderFrame++;
      }
   }

   @SubscribeEvent
   public static void body(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_ENTITIES && ownBody()) {
         Minecraft mc = Minecraft.getInstance();
         LocalPlayer player = mc.player;
         float partial = event.getPartialTick();
         net.minecraft.world.phys.Vec3 camera = event.getCamera().getPosition();
         PoseStack stack = event.getPoseStack();
         double x = Mth.lerp(partial, player.xOld, player.getX()) - camera.x;
         double y = Mth.lerp(partial, player.yOld, player.getY()) - camera.y;
         double z = Mth.lerp(partial, player.zOld, player.getZ()) - camera.z;
         stack.pushPose();
         stack.translate(x, y, z);
         selfPass++;

         try {
            PlayerRenderer renderer = (PlayerRenderer)mc.getEntityRenderDispatcher().getRenderer(player);
            renderer.render(player, player.getYRot(), partial, stack, mc.renderBuffers().bufferSource(), mc.getEntityRenderDispatcher().getPackedLightCoords(player, partial));
            bodyFrames++;
         } finally {
            selfPass--;
            stack.popPose();
         }

         mc.renderBuffers().bufferSource().endBatch();
      }
   }

   @SubscribeEvent
   public static void observer(Post event) {
      DriverPoseClient.Context c = current();
      if (c != null && !c.first) {
         observerFrames++;
         headMinimum = Math.min(headMinimum, (double)((PlayerModel)event.getRenderer().getModel()).head.yRot);
         headMaximum = Math.max(headMaximum, (double)((PlayerModel)event.getRenderer().getModel()).head.yRot);
      }
   }

   public static double passengerHold(HumveeEntity h) {
      DriverPoseClient.PassengerMotion motion = PASSENGERS.get(h);
      return motion == null ? 0.0 : motion.hold;
   }

   @SubscribeEvent
   public static void unload(Unload event) {
      if (event.getLevel().isClientSide()) {
         MOTION.clear();
         CABINS.clear();
         PASSENGERS.clear();
         WHEELS.clear();
         MESHES.clear();
         LOWER_TORSOS.clear();
         CONTEXT.remove();
      }
   }

   public static Map<String, Long> diagnostics() {
      return Map.ofEntries(
         Map.entry("arms", armDraws),
         Map.entry("legs", legDraws),
         Map.entry("shifting", shiftFrames),
         Map.entry("cabPassengers", cabPassengerFrames),
         Map.entry("passengerHolding", passengerHoldFrames),
         Map.entry("passengerResting", passengerRestFrames),
         Map.entry("firstPersonTorso", torsoDraws),
         Map.entry("firstPerson", bodyFrames),
         Map.entry("observer", observerFrames),
         Map.entry("yawLocks", yawLocks),
         Map.entry("maxGripErrorMm", Math.round(maxGripError * 1000.0)),
         Map.entry("headMinimumMilli", Math.round(headMinimum * 1000.0)),
         Map.entry("headMaximumMilli", Math.round(headMaximum * 1000.0)),
         Map.entry("wide", wideFrames),
         Map.entry("slim", slimFrames),
         Map.entry("minimumWheelDegrees", Math.round(Math.toDegrees(minimumWheel))),
         Map.entry("maximumWheelDegrees", Math.round(Math.toDegrees(maximumWheel)))
      );
   }

   public record ArmorPose(boolean first, float tx, float ty, float tz, float pitch, float roll, float scale) {
   }

   private static final class CabinMotion {
      final HumveeCabinPose.Motion motion = new HumveeCabinPose.Motion();
      long nanos;
      long frame = -1L;

      HumveeCabinPose.State update(HumveeEntity vehicle, RenderAssembly.Frame rendered) {
         if (this.frame == DriverPoseClient.renderFrame) {
            return this.motion.state();
         } else {
            this.frame = DriverPoseClient.renderFrame;
            long now = Util.getNanos();
            double dt = this.nanos != 0L && !Minecraft.getInstance().isPaused() ? Math.min(0.1, (now - this.nanos) * 1.0E-9) : 0.0;
            this.nanos = now;
            BodyState root = rendered.snapshot().bodies().get(vehicle.rig().car().chassis().id());
            VehicleNetwork.State state = vehicle.telemetry;
            UUID driver = state == null ? null : state.seats().entrySet().stream().filter(e -> e.getValue() == 0).map(Entry::getKey).findFirst().orElse(null);
            boolean own = vehicle.ownGearbox();
            HumveeRig rig = vehicle.rig();
            boolean reverse = own ? rig.engine().reverse() : state != null && state.reverse();
            return this.motion
               .update(
                  root.rotation().conjugate().rotate(root.linearVelocity()),
                  root.rotation().conjugate().rotate(root.angularVelocity()),
                  driver,
                  own ? (reverse ? -1 : Math.max(1, rig.output().gear())) : (state == null ? 1 : state.gear()),
                  reverse,
                  own ? rig.engine().lowRange() : state != null && state.lowRange(),
                  state != null && state.running(),
                  dt
               );
         }
      }
   }

   private static final class Capture implements VertexConsumer {
      final List<ObjModel.Vertex> vertices = new ArrayList<>();
      double x;
      double y;
      double z;
      float u;
      float v;
      float nx;
      float ny;
      float nz;

      public VertexConsumer vertex(double x, double y, double z) {
         this.x = x * 16.0;
         this.y = y * 16.0;
         this.z = z * 16.0;
         return this;
      }

      public VertexConsumer color(int r, int g, int b, int a) {
         return this;
      }

      public VertexConsumer uv(float u, float v) {
         this.u = u;
         this.v = v;
         return this;
      }

      public VertexConsumer overlayCoords(int u, int v) {
         return this;
      }

      public VertexConsumer uv2(int u, int v) {
         return this;
      }

      public VertexConsumer normal(float x, float y, float z) {
         this.nx = x;
         this.ny = y;
         this.nz = z;
         return this;
      }

      public void endVertex() {
         this.vertices.add(new ObjModel.Vertex(new Vec3(this.x, this.y, this.z), new Vec3(this.nx, this.ny, this.nz).normalized(), this.u, this.v));
      }

      public void defaultColor(int r, int g, int b, int a) {
      }

      public void unsetDefaultColor() {
      }
   }

   private static final class Context {
      final AbstractClientPlayer player;
      final boolean active;
      final boolean driver;
      final boolean first;
      final float yaw;
      final float partial;
      final double facing;
      final HumveeDriverPose.Pose pose;
      final Matrix4f entry;
      final Vec3 entityOrigin;
      final Vec3 leftWorld;
      final Vec3 rightWorld;
      boolean bike;
      boolean animatedHands;
      boolean hideLeftArm;
      boolean hideRightArm;
      boolean climbing;
      HumveeCabinPose.Reach oneArm;
      double[] scene;
      ModelPart turned;
      final Map<ModelPart, DriverPoseClient.Limb> limbs = new IdentityHashMap<>();
      final Set<ModelPart> heads = Collections.newSetFromMap(new IdentityHashMap<>());
      final Set<ModelPart> torsos = Collections.newSetFromMap(new IdentityHashMap<>());
      final Set<ModelPart> neck = Collections.newSetFromMap(new IdentityHashMap<>());

      Context() {
         this.player = null;
         this.active = this.driver = this.first = false;
         this.yaw = this.partial = 0.0F;
         this.facing = 0.0;
         this.pose = null;
         this.entry = null;
         this.entityOrigin = this.leftWorld = this.rightWorld = null;
      }

      Context(AbstractClientPlayer player, float partial, PoseStack stack) {
         this(player, partial, stack, false);
      }

      Context(AbstractClientPlayer player, float partial, PoseStack stack, double[] scene) {
         this.player = player;
         this.partial = partial;
         this.scene = scene;
         this.entry = DriverPoseClient.VERIFY ? new Matrix4f(stack.last().pose()) : null;
         this.entityOrigin = this.leftWorld = this.rightWorld = null;
         this.active = this.animatedHands = true;
         this.driver = this.first = false;
         this.facing = 0.0;
         this.yaw = (float)scene[0];
         this.pose = new HumveeDriverPose.Pose(
            new HumveeDriverPose.Grip(DriverPoseClient.at(scene, 23), 0.0),
            new HumveeDriverPose.Grip(DriverPoseClient.at(scene, 14), 0.0),
            DriverPoseClient.limb(scene, 1, true),
            DriverPoseClient.limb(scene, 0, true),
            DriverPoseClient.limb(scene, 3, false),
            DriverPoseClient.limb(scene, 2, false),
            -scene[2],
            scene[3],
            scene[4],
            scene[6],
            scene[1],
            scene[5]
         );
      }

      Context(AbstractClientPlayer player, float partial, PoseStack stack, boolean seatOnly) {
         this.player = player;
         this.partial = partial;
         this.entry = DriverPoseClient.VERIFY ? new Matrix4f(stack.last().pose()) : null;
         this.entityOrigin = DriverPoseClient.VERIFY
            ? new Vec3(
               Mth.lerp(partial, player.xOld, player.getX()),
               Mth.lerp(partial, player.yOld, player.getY()),
               Mth.lerp(partial, player.zOld, player.getZ())
            )
            : null;
         if (!seatOnly && BoardingClient.climbs(player)) {
            BoardingClient.Place place = BoardingClient.place(player, partial);
            this.active = place != null;
            this.driver = false;
            this.first = this.active && DriverPoseClient.selfPass > 0 && player == Minecraft.getInstance().player;
            this.facing = 0.0;
            this.leftWorld = this.rightWorld = null;
            if (!this.active) {
               this.yaw = 0.0F;
               this.pose = null;
            } else {
               this.climbing = this.animatedHands = true;
               this.yaw = place.yaw();
               DriverPoseClient.Context end = BoardingClient.settles(player)
                     && player.getVehicle() instanceof HumveeEntity h
                     && DriverPoseClient.posed(h, player)
                     && h.poseBuffer.ready()
                  ? new DriverPoseClient.Context(player, partial, stack, true)
                  : null;
               this.pose = BoardingClient.pose(player, end != null && end.active ? end.pose : null);
            }
         } else if(player.getVehicle() instanceof ru.front.field.CometRig rig && rig.chassis!=null){
            BodyState root=rig.chassis.rendered(rig.chassis.car.chassis().id(),partial);
            this.active=rig.seat(player)>=0;
            this.driver=rig.seat(player)==0;
            this.first=this.active && DriverPoseClient.selfPass>0 && player==Minecraft.getInstance().player;
            this.facing=0;
            Vec3 forward=root.rotation().rotate(Vec3.Z);
            this.yaw=(float)-Math.toDegrees(Math.atan2(forward.x(),forward.z()));
            this.animatedHands=true;
            var seated=ru.front.field.client.CometCabin.pose(rig,player,partial);
            if(this.first){
               Quaternionf camera=Minecraft.getInstance().gameRenderer.getMainCamera().rotation();
               Quat view=Su25PilotPose.view(root.rotation(),new Quat(camera.x(),camera.y(),camera.z(),camera.w()));
               var worldEye=Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
               Vec3 eye=root.rotation().conjugate().rotate(new Vec3(worldEye.x,worldEye.y,worldEye.z).subtract(root.position()));
               this.pose=HumveeCabinPose.firstPerson(seated,ru.front.field.client.CometCabin.hip(rig.seat(player)),eye,view);
            }else this.pose=seated;
            this.leftWorld=DriverPoseClient.VERIFY?root.worldPoint(this.pose.leftGrip().point()):null;
            this.rightWorld=DriverPoseClient.VERIFY?root.worldPoint(this.pose.rightGrip().point()):null;
         } else if (player.getVehicle() instanceof Ah1zEntity heli) {
            BodyState root = heli.assembly().binding().renderFrame(partial).snapshot().bodies().get(heli.assembly().fuselage().id());
            int station = heli.crewStation(player);
            this.active = root != null && station >= 0;
            this.driver = this.active;
            this.first = this.active && DriverPoseClient.selfPass > 0 && player == Minecraft.getInstance().player;
            this.facing = 0.0;
            if (!this.active) {
               this.yaw = 0.0F;
               this.pose = null;
               this.leftWorld = this.rightWorld = null;
            } else {
               this.animatedHands = true;
               Vec3 forward = root.rotation().rotate(Vec3.Z);
               this.yaw = (float)(-Math.toDegrees(Math.atan2(forward.x(), forward.z())));
               HumveeDriverPose.Pose seated = Ah1zCrewPose.sample(heli, station, player.getModelName().equals("slim"));
               Vec3 anchor = Ah1zCrewPose.anchor(station);
               Vec3 eye = Ah1zCrewPose.eye(station);
               if (this.first) {
                  Quaternionf camera = Minecraft.getInstance().gameRenderer.getMainCamera().rotation();
                  Quat view = Su25PilotPose.view(root.rotation(), new Quat(camera.x(), camera.y(), camera.z(), camera.w()));
                  this.pose = HumveeCabinPose.firstPerson(seated, anchor, 0.0, eye, view);
                  this.hideLeftArm = view.conjugate().rotate(this.pose.leftGrip().point().subtract(eye)).z() < 0.05;
                  this.hideRightArm = view.conjugate().rotate(this.pose.rightGrip().point().subtract(eye)).z() < 0.05;
               } else {
                  this.pose = seated;
               }

               this.leftWorld = DriverPoseClient.VERIFY ? root.worldPoint(this.pose.leftGrip().point()) : null;
               this.rightWorld = DriverPoseClient.VERIFY ? root.worldPoint(this.pose.rightGrip().point()) : null;
            }
         } else if (player.getVehicle() instanceof Mi8Entity helix) {
            BodyState root = helix.assembly().binding().renderFrame(partial).snapshot().bodies().get(helix.assembly().fuselage().id());
            int station = helix.crewStation(player);
            this.active = root != null && Mi8CrewPose.posed(station);
            this.driver = this.active;
            this.first = this.active && DriverPoseClient.selfPass > 0 && player == Minecraft.getInstance().player;
            this.facing = 0.0;
            if (!this.active) {
               this.yaw = 0.0F;
               this.pose = null;
               this.leftWorld = this.rightWorld = null;
            } else {
               this.animatedHands = true;
               Vec3 forward = root.rotation().rotate(Vec3.Z);
               this.yaw = (float)(-Math.toDegrees(Math.atan2(forward.x(), forward.z())));
               HumveeDriverPose.Pose seated = Mi8CrewPose.sample(helix, station, player.getModelName().equals("slim"));
               Vec3 anchor = Mi8CrewPose.anchor(station);
               Vec3 eye = Mi8CrewPose.eye(station);
               if (this.first) {
                  Quaternionf camera = Minecraft.getInstance().gameRenderer.getMainCamera().rotation();
                  Quat view = Su25PilotPose.view(root.rotation(), new Quat(camera.x(), camera.y(), camera.z(), camera.w()));
                  this.pose = HumveeCabinPose.firstPerson(seated, anchor, 0.0, eye, view);
                  this.hideLeftArm = view.conjugate().rotate(this.pose.leftGrip().point().subtract(eye)).z() < 0.05;
                  this.hideRightArm = view.conjugate().rotate(this.pose.rightGrip().point().subtract(eye)).z() < 0.05;
               } else {
                  this.pose = seated;
               }

               this.leftWorld = DriverPoseClient.VERIFY ? root.worldPoint(this.pose.leftGrip().point()) : null;
               this.rightWorld = DriverPoseClient.VERIFY ? root.worldPoint(this.pose.rightGrip().point()) : null;
            }
         } else if (player.getVehicle() instanceof Su25Entity jet) {
            BodyState root = jet.assembly().binding().renderFrame(partial).snapshot().bodies().get(jet.assembly().fuselage().id());
            this.active = root != null && Su25PilotPose.posed(jet, player);
            this.driver = this.active;
            this.first = this.active && DriverPoseClient.selfPass > 0 && player == Minecraft.getInstance().player;
            this.facing = 0.0;
            if (!this.active) {
               this.yaw = 0.0F;
               this.pose = null;
               this.leftWorld = this.rightWorld = null;
            } else {
               this.animatedHands = true;
               Vec3 forward = root.rotation().rotate(Vec3.Z);
               this.yaw = (float)(-Math.toDegrees(Math.atan2(forward.x(), forward.z())));
               HumveeDriverPose.Pose seated = Su25PilotPose.sample(jet, player.getModelName().equals("slim"));
               if (this.first) {
                  Quaternionf camera = Minecraft.getInstance().gameRenderer.getMainCamera().rotation();
                  Quat view = Su25PilotPose.view(root.rotation(), new Quat(camera.x(), camera.y(), camera.z(), camera.w()));
                  this.pose = HumveeCabinPose.firstPerson(seated, Su25PilotPose.ANCHOR, 0.0, Su25PilotPose.EYE, view);
                  this.hideLeftArm = view.conjugate().rotate(this.pose.leftGrip().point().subtract(Su25PilotPose.EYE)).z() < 0.05;
                  this.hideRightArm = view.conjugate().rotate(this.pose.rightGrip().point().subtract(Su25PilotPose.EYE)).z() < 0.05;
               } else {
                  this.pose = seated;
               }

               this.leftWorld = DriverPoseClient.VERIFY ? root.worldPoint(this.pose.leftGrip().point()) : null;
               this.rightWorld = DriverPoseClient.VERIFY ? root.worldPoint(this.pose.rightGrip().point()) : null;
            }
         } else if (player.getVehicle() instanceof F16Entity jetx) {
            BodyState root = jetx.assembly().binding().renderFrame(partial).snapshot().bodies().get(jetx.assembly().fuselage().id());
            this.active = root != null && F16PilotPose.posed(jetx, player);
            this.driver = this.active;
            this.first = this.active && DriverPoseClient.selfPass > 0 && player == Minecraft.getInstance().player;
            this.facing = 0.0;
            if (!this.active) {
               this.yaw = 0.0F;
               this.pose = null;
               this.leftWorld = this.rightWorld = null;
            } else {
               this.animatedHands = true;
               Vec3 forward = root.rotation().rotate(Vec3.Z);
               this.yaw = (float)(-Math.toDegrees(Math.atan2(forward.x(), forward.z())));
               HumveeDriverPose.Pose seated = F16PilotPose.sample(jetx, player.getModelName().equals("slim"));
               if (this.first) {
                  Quaternionf camera = Minecraft.getInstance().gameRenderer.getMainCamera().rotation();
                  Quat view = F16PilotPose.view(root.rotation(), new Quat(camera.x(), camera.y(), camera.z(), camera.w()));
                  Vec3 eye = F16PilotPose.EYE;
                  this.pose = HumveeCabinPose.firstPerson(seated, F16PilotPose.ANCHOR, 0.0, eye, view);
                  this.hideLeftArm = view.conjugate().rotate(this.pose.leftGrip().point().subtract(eye)).z() < 0.05;
                  this.hideRightArm = view.conjugate().rotate(this.pose.rightGrip().point().subtract(eye)).z() < 0.05;
               } else {
                  this.pose = seated;
               }

               this.leftWorld = DriverPoseClient.VERIFY ? root.worldPoint(this.pose.leftGrip().point()) : null;
               this.rightWorld = DriverPoseClient.VERIFY ? root.worldPoint(this.pose.rightGrip().point()) : null;
            }
         } else {
            HumveeEntity h = player.getVehicle() instanceof HumveeEntity vehicle ? vehicle : null;
            this.active = h != null && DriverPoseClient.posed(h, player) && h.poseBuffer.ready();
            this.driver = this.active && h.seat(player) == 0;
            this.first = this.active && DriverPoseClient.selfPass > 0 && player == Minecraft.getInstance().player;
            if (!this.active) {
               this.yaw = 0.0F;
               this.facing = 0.0;
               this.pose = null;
               this.leftWorld = this.rightWorld = null;
            } else {
               double facingDegrees = h.variant().seatFacing(h.seat(player));
               if (Double.isNaN(facingDegrees)) {
                  facingDegrees = 0.0;
               }

               this.facing = Math.toRadians(facingDegrees);
               this.bike = h.variant().bike();
               this.animatedHands = this.driver || this.bike || DriverPoseClient.emptyHands(player);
               RenderAssembly.Frame frame = VehicleWorld.get(h.level()).rendered(h, partial);
               BodyState root = frame.snapshot().bodies().get(h.rig().car().chassis().id());
               Vec3 forward = root.rotation().rotate(Vec3.Z);
               this.yaw = (float)(-Math.toDegrees(Math.atan2(forward.x(), forward.z())) + facingDegrees);
               HumveeDriverPose.Wheel wheel = DriverPoseClient.wheelOf(h);
               double angle = 0.0;
               HumveeDriverPose.Hands hands = DriverPoseClient.REST_HANDS;
               if (this.driver && !h.variant().bike()) {
                  DriverPoseClient.WheelMotion motion = DriverPoseClient.MOTION
                     .computeIfAbsent(h, k -> new DriverPoseClient.WheelMotion(k.rig(), k.variant(), wheel));
                  angle = HumveeSteeringVisual.angle(motion.spec, frame.snapshot(), h.rig().car().chassis().id(), motion.knuckles);
                  hands = motion.update(angle);
               }

               if (DriverPoseClient.VERIFY && this.driver) {
                  DriverPoseClient.minimumWheel = Math.min(DriverPoseClient.minimumWheel, angle);
                  DriverPoseClient.maximumWheel = Math.max(DriverPoseClient.maximumWheel, angle);
               }

               if (h.variant().bike()) {
                  WheeledVehicle.Wheel front = h.rig().car().wheels().stream().filter(w -> w.steering() != null).findFirst().orElseThrow();
                  Quat fork = BikeVisual.forkRotation(frame.snapshot().bodies(), h.rig().car().chassis().id(), front.steering().knuckle().id());
                  LivingEntity controller = h.getControllingPassenger();
                  boolean driverSlim = controller instanceof AbstractClientPlayer p ? p.getModelName().equals("slim") : player.getModelName().equals("slim");
                  HumveeDriverPose.Pose rider = BikeRiderPose.sample(
                     fork, this.driver ? player.getModelName().equals("slim") : driverSlim, root.linearVelocity().length()
                  );
                  Quaternionf camera = Minecraft.getInstance().gameRenderer.getMainCamera().rotation();
                  Quat view = root.rotation().conjugate().multiply(new Quat(camera.x(), camera.y(), camera.z(), camera.w()));
                  if (this.driver) {
                     this.pose = this.first ? BikeRiderPose.firstPerson(rider, view) : rider;
                  } else {
                     DriverPoseClient.PassengerMotion motion = DriverPoseClient.PASSENGERS.computeIfAbsent(h, k -> new DriverPoseClient.PassengerMotion());
                     motion.update(player.getUUID(), controller != null, rider);
                     HumveeDriverPose.Pose seated = BikePassengerPose.sample(motion.lastDriver, player.getModelName().equals("slim"), motion.hold);
                     this.pose = this.first ? BikePassengerPose.firstPerson(seated, view) : seated;
                     if (DriverPoseClient.VERIFY) {
                        if (motion.hold > 0.95) {
                           DriverPoseClient.passengerHoldFrames++;
                        } else if (motion.hold < 0.05) {
                           DriverPoseClient.passengerRestFrames++;
                        }
                     }
                  }

                  if (this.first) {
                     Vec3 eye = h.seatAnchor(h.seat(player)).add(this.driver ? BikeRiderPose.eyeOffset() : BikePassengerPose.eyeOffset());
                     this.hideLeftArm = view.conjugate().rotate(this.pose.leftGrip().point().subtract(eye)).z() < 0.05;
                     this.hideRightArm = view.conjugate().rotate(this.pose.rightGrip().point().subtract(eye)).z() < 0.05;
                  }
               } else if (this.driver && h.variant().saddleSeat(h.seat(player))) {
                  Vec3 seat = h.seatAnchor(h.seat(player));
                  HumveeSteeringVisual.Spec spec = HumveeSteeringVisual.of(h.variant());
                  double steering01 = spec.lockToLockTurns() > 0.0 ? Math.abs(angle) / (Math.PI * spec.lockToLockTurns()) : 0.0;
                  HumveeDriverPose.Pose seated = QuadRiderPose.sample(
                     seat, DriverPoseClient.barsOf(h), angle, player.getModelName().equals("slim"), root.linearVelocity().length(), steering01
                  );
                  if (this.first) {
                     Vec3 eye = seat.add(new Vec3(0.0, player.getEyeHeight() + h.variant().riderOffset(h.seat(player)).y(), 0.0))
                        .add(h.variant().eyeShift(h.seat(player)))
                        .add(BodyInertia.eye());
                     Quaternionf camerax = Minecraft.getInstance().gameRenderer.getMainCamera().rotation();
                     Quat viewx = root.rotation().conjugate().multiply(new Quat(camerax.x(), camerax.y(), camerax.z(), camerax.w()));
                     this.pose = HumveeCabinPose.firstPerson(seated, seat, this.facing, eye, viewx);
                     this.hideLeftArm = viewx.conjugate().rotate(this.pose.leftGrip().point().subtract(eye)).z() < 0.05;
                     this.hideRightArm = viewx.conjugate().rotate(this.pose.rightGrip().point().subtract(eye)).z() < 0.05;
                  } else {
                     this.pose = seated;
                  }
               } else {
                  HumveeCabinPose.State cabin = DriverPoseClient.cabin(h, frame);
                  HumveeCabinPose.Reach reaching = HandGestures.seated(h, player, this.facing, frame, partial);
                  double[] smokes = reaching == null ? HandGestures.offWheel(player, partial, this.yaw) : null;
                  if (smokes != null) {
                     reaching = HandGestures.offWheel(
                        smokes,
                        HumveeCabinPose.sample(
                           wheel,
                           h.sitAnchor(h.seat(player)),
                           this.facing,
                           this.driver,
                           player.getModelName().equals("slim"),
                           hands,
                           cabin,
                           h.seat(player),
                           null,
                           SeatFit.of(h.variant(), h.seat(player))
                        ),
                        h.sitAnchor(h.seat(player)),
                        this.facing,
                        this.first
                     );
                  }

                  HumveeDriverPose.Pose seated = HumveeCabinPose.sample(
                     wheel,
                     h.sitAnchor(h.seat(player)),
                     this.facing,
                     this.driver,
                     player.getModelName().equals("slim"),
                     hands,
                     cabin,
                     h.seat(player),
                     reaching,
                     SeatFit.of(h.variant(), h.seat(player))
                  );
                  if (!this.animatedHands && !this.first) {
                     this.oneArm = reaching;
                  }

                  if (this.first && this.animatedHands) {
                     Vec3 seat = h.sitAnchor(h.seat(player));
                     Vec3 eye = h.seatAnchor(h.seat(player))
                        .add(h.variant().eyeOffset(h.seat(player), player.getEyeHeight()))
                        .add(h.variant().eyeShift(h.seat(player)))
                        .add(BodyInertia.eye());
                     Quaternionf camerax = Minecraft.getInstance().gameRenderer.getMainCamera().rotation();
                     Quat viewx = root.rotation().conjugate().multiply(new Quat(camerax.x(), camerax.y(), camerax.z(), camerax.w()));
                     this.pose = HumveeCabinPose.firstPerson(seated, seat, this.facing, eye, viewx);
                     this.hideLeftArm = viewx.conjugate().rotate(this.pose.leftGrip().point().subtract(eye)).z() < 0.05;
                     this.hideRightArm = viewx.conjugate().rotate(this.pose.rightGrip().point().subtract(eye)).z() < 0.05;
                     if (smokes != null && smokes[4] > 0.3) {
                        if (smokes[0] > 0.5) {
                           this.hideLeftArm = true;
                        } else {
                           this.hideRightArm = true;
                        }
                     }
                  } else {
                     this.pose = seated;
                  }

                  if (DriverPoseClient.VERIFY) {
                     if (this.driver && cabin.reach() > 0.1) {
                        DriverPoseClient.shiftFrames++;
                     }

                     if (!this.driver && this.animatedHands) {
                        DriverPoseClient.cabPassengerFrames++;
                     }
                  }
               }

               this.leftWorld = DriverPoseClient.VERIFY ? root.worldPoint(this.pose.leftGrip().point()) : null;
               this.rightWorld = DriverPoseClient.VERIFY ? root.worldPoint(this.pose.rightGrip().point()) : null;
            }
         }
      }

      void bind(HumanoidModel<?> model) {
         if (this.animatedHands) {
            this.limbs.put(model.leftArm, new DriverPoseClient.Limb(this.pose.leftArm(), true));
            this.limbs.put(model.rightArm, new DriverPoseClient.Limb(this.pose.rightArm(), true));
         } else {
            this.heads.add(model.leftArm);
            this.heads.add(model.rightArm);
            if (this.oneArm != null && this.oneArm.left()) {
               this.limbs.put(model.leftArm, new DriverPoseClient.Limb(this.pose.leftArm(), true));
            } else {
               this.neck.add(model.leftArm);
            }

            if (this.oneArm != null && !this.oneArm.left()) {
               this.limbs.put(model.rightArm, new DriverPoseClient.Limb(this.pose.rightArm(), true));
            } else {
               this.neck.add(model.rightArm);
            }
         }

         this.limbs.put(model.leftLeg, new DriverPoseClient.Limb(this.pose.leftLeg(), false));
         this.limbs.put(model.rightLeg, new DriverPoseClient.Limb(this.pose.rightLeg(), false));
         this.heads.add(model.head);
         this.heads.add(model.hat);
         if (!this.bike || !this.driver) {
            this.heads.add(model.body);
         }

         this.torsos.add(model.body);
         this.neck.add(model.head);
         this.neck.add(model.hat);
         if (model instanceof PlayerModel<?> p) {
            if (!this.bike || !this.driver) {
               this.heads.add(p.jacket);
            }

            this.torsos.add(p.jacket);
            if (this.animatedHands) {
               this.limbs.put(p.leftSleeve, new DriverPoseClient.Limb(this.pose.leftArm(), true));
               this.limbs.put(p.rightSleeve, new DriverPoseClient.Limb(this.pose.rightArm(), true));
            } else {
               this.heads.add(p.leftSleeve);
               this.heads.add(p.rightSleeve);
               if (this.oneArm != null && this.oneArm.left()) {
                  this.limbs.put(p.leftSleeve, new DriverPoseClient.Limb(this.pose.leftArm(), true));
               } else {
                  this.neck.add(p.leftSleeve);
               }

               if (this.oneArm != null && !this.oneArm.left()) {
                  this.limbs.put(p.rightSleeve, new DriverPoseClient.Limb(this.pose.rightArm(), true));
               } else {
                  this.neck.add(p.rightSleeve);
               }
            }

            this.limbs.put(p.leftPants, new DriverPoseClient.Limb(this.pose.leftLeg(), false));
            this.limbs.put(p.rightPants, new DriverPoseClient.Limb(this.pose.rightLeg(), false));
         }
      }
   }

   private record Limb(HumveeDriverPose.Bone bone, boolean arm) {
   }

   private record Mesh(List<BentLimb.Vertex> vertices, double centerX, double centerZ) {
   }

   private static final class PassengerMotion {
      UUID occupant;
      long nanos;
      long frame = -1L;
      double hold;
      HumveeDriverPose.Pose lastDriver;

      void update(UUID rider, boolean driverPresent, HumveeDriverPose.Pose driverPose) {
         if (!rider.equals(this.occupant)) {
            this.occupant = rider;
            this.nanos = 0L;
            this.hold = driverPresent ? 1.0 : 0.0;
            this.frame = -1L;
            this.lastDriver = null;
         }

         if (driverPresent) {
            this.lastDriver = driverPose;
         }

         if (this.frame != DriverPoseClient.renderFrame) {
            this.frame = DriverPoseClient.renderFrame;
            long now = Util.getNanos();
            double dt = this.nanos != 0L && !Minecraft.getInstance().isPaused() ? Math.min(0.1, (now - this.nanos) * 1.0E-9) : 0.0;
            this.nanos = now;
            this.hold = this.hold + ((driverPresent ? 1 : 0) - this.hold) * -Math.expm1(-dt / 0.12);
            if (!driverPresent && this.hold < 0.001) {
               this.hold = 0.0;
               this.lastDriver = null;
            }
         }
      }
   }

   private static final class WheelMotion {
      final List<HumveeSteeringVisual.Knuckle> knuckles;
      final HumveeSteeringVisual.Spec spec;
      final HumveeDriverPose.Motion state;
      long nanos;
      long frame = -1L;
      HumveeDriverPose.Hands hands;

      WheelMotion(HumveeRig rig, HumveeVariant variant, HumveeDriverPose.Wheel wheel) {
         this.spec = HumveeSteeringVisual.of(variant);
         this.state = new HumveeDriverPose.Motion(wheel);
         this.hands = new HumveeDriverPose.Motion(wheel).update(0.0, 0.0);
         this.knuckles = rig.car()
            .wheels()
            .stream()
            .filter(w -> w.steering() != null)
            .map(w -> new HumveeSteeringVisual.Knuckle(w.steering().knuckle().id(), w.definition().hub().x()))
            .toList();
      }

      HumveeDriverPose.Hands update(double angle) {
         if (this.frame == DriverPoseClient.renderFrame) {
            return this.hands;
         } else {
            this.frame = DriverPoseClient.renderFrame;
            long now = Util.getNanos();
            double dt = this.nanos != 0L && !Minecraft.getInstance().isPaused() ? Math.min(0.1, (now - this.nanos) * 1.0E-9) : 0.0;
            this.nanos = now;
            this.hands = this.state.update(angle, dt);
            return this.hands;
         }
      }
   }
}
