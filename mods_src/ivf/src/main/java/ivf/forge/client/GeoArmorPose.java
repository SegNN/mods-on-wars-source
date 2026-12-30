package ivf.forge.client;

import com.google.common.collect.MapMaker;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import ivf.humvee.BentLimb;
import ivf.humvee.HumveeDriverPose;
import ivf.physics.math.Vec3;
import ivf.render.model.ObjModel;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.joml.Matrix4f;
import org.joml.Vector3f;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT},
   bus = Bus.MOD
)
public final class GeoArmorPose {
   private static final Logger LOG = LogManager.getLogger("ivf");
   private static final String PRE = "software.bernie.geckolib.event.GeoRenderEvent$Armor$Pre";
   private static final String POST = "software.bernie.geckolib.event.GeoRenderEvent$Armor$Post";
   private static final Map<String, Method> METHODS = new ConcurrentHashMap<>();
   private static volatile boolean broken;
   private static boolean warned;
   private static final Map<Object, List<BentLimb.Vertex>> LIMBS = new MapMaker().weakKeys().makeMap();
   private static final Set<Object> UNBENT = Collections.newSetFromMap(new MapMaker().weakKeys().makeMap());
   private static final List<Object> HIDDEN = new ArrayList<>();

   private GeoArmorPose() {
   }

   @SubscribeEvent
   public static void setup(FMLClientSetupEvent event) {
      if (ModList.get().isLoaded("geckolib")) {
         try {
            Class<Event> pre = (Class<Event>)Class.forName("software.bernie.geckolib.event.GeoRenderEvent$Armor$Pre");
            Class<Event> post = (Class<Event>)Class.forName("software.bernie.geckolib.event.GeoRenderEvent$Armor$Post");
            MinecraftForge.EVENT_BUS.addListener(EventPriority.LOW, false, pre, GeoArmorPose::pre);
            MinecraftForge.EVENT_BUS.addListener(EventPriority.LOW, false, post, GeoArmorPose::post);
         } catch (LinkageError | RuntimeException | ReflectiveOperationException var3) {
            LOG.warn("IVF: GeckoLib armor events not found, seated riders' GeckoLib armor keeps the standing pose: {}", var3.toString());
         }
      }
   }

   static void pre(Event event) {
      if (!broken) {
         try {
            Object renderer = call(event, "getRenderer");
            if (!(call(renderer, "getCurrentEntity") instanceof Entity entity)) {
               return;
            }

            DriverPoseClient.ArmorPose pose = DriverPoseClient.armorPose(entity);
            if (pose == null) {
               led(event, renderer, entity);
               return;
            }

            Object head = call(renderer, "getHeadBone");
            Object body = call(renderer, "getBodyBone");
            Object rightArm = call(renderer, "getRightArmBone");
            Object leftArm = call(renderer, "getLeftArmBone");
            Object rightLeg = call(renderer, "getRightLegBone");
            Object leftLeg = call(renderer, "getLeftLegBone");
            Object rightBoot = call(renderer, "getRightBootBone");
            Object leftBoot = call(renderer, "getLeftBootBone");
            if (pose.first()) {
               if (call(renderer, "getCurrentSlot") == EquipmentSlot.HEAD) {
                  hide(head);
                  hide(body);
                  hide(rightArm);
                  hide(leftArm);
                  return;
               }

               hide(head);
               hide(body);

               for (int i = 0; i < 2; i++) {
                  if (!DriverPoseClient.bends(entity, i)) {
                     hide(i == 0 ? rightArm : leftArm);
                  }
               }
            }

            set(body, pose.tx(), -pose.ty(), pose.tz(), -pose.pitch(), 0.0F, pose.roll());
            scaleY(body, pose.scale());
            shift(head, pose.tx(), -pose.ty(), pose.tz());
            Object[] limbs = new Object[]{rightArm, leftArm, rightLeg, leftLeg, rightBoot, leftBoot};
            VertexConsumer out = null;

            for (int ix = 0; ix < limbs.length; ix++) {
               int limb = ix < 4 ? ix : ix - 2;
               Object bone = limbs[ix];
               if (bone != null && !(Boolean)call(bone, "isHidden")) {
                  if (!DriverPoseClient.bends(entity, limb)) {
                     shift(bone, pose.tx(), -pose.ty(), pose.tz());
                  } else {
                     List<BentLimb.Vertex> mesh = limbMesh(bone, limb);
                     if (mesh == null) {
                        shift(bone, pose.tx(), -pose.ty(), pose.tz());
                     } else {
                        if (!mesh.isEmpty()) {
                           if (out == null) {
                              out = buffer(event, renderer);
                           }

                           DriverPoseClient.armor(
                              (PoseStack)call(event, "getPoseStack"),
                              out,
                              mesh,
                              limb,
                              ((Float)call(bone, "getScaleX")).floatValue(),
                              (Integer)call(event, "getPackedLight")
                           );
                        }

                        hide(bone);
                     }
                  }
               }
            }
         } catch (RuntimeException | ReflectiveOperationException var18) {
            failed(var18);
         }
      }
   }

   private static void failed(Exception e) {
      if (e instanceof NoSuchMethodException) {
         broken = true;
      }

      if (!warned || broken) {
         LOG.warn("IVF: posing GeckoLib armor failed{}", broken ? ", left as it is from now on" : " for a piece", e);
      }

      warned = true;
   }

   private static void led(Event event, Object renderer, Entity entity) throws ReflectiveOperationException {
      for (int limb = 0; limb < 2; limb++) {
         HumveeDriverPose.Bone bent = HandGestures.ledBone(entity, limb == 1);
         if (bent != null) {
            Object bone = call(renderer, limb == 0 ? "getRightArmBone" : "getLeftArmBone");
            if (bone != null && !(Boolean)call(bone, "isHidden")) {
               List<BentLimb.Vertex> mesh = limbMesh(bone, limb);
               if (mesh != null) {
                  if (!mesh.isEmpty() && !HandGestures.ownBody(entity)) {
                     DriverPoseClient.ledArmor(
                        (PoseStack)call(event, "getPoseStack"),
                        buffer(event, renderer),
                        mesh,
                        limb,
                        bent,
                        ((Float)call(bone, "getScaleX")).floatValue(),
                        (Integer)call(event, "getPackedLight")
                     );
                  }

                  hide(bone);
               }
            }
         }
      }
   }

   static void post(Event event) {
      if (!broken) {
         try {
            for (Object bone : HIDDEN) {
               call(bone, "setHidden", false);
            }

            HIDDEN.clear();
            Object renderer = call(event, "getRenderer");
            if (!(call(renderer, "getCurrentEntity") instanceof Entity entity && DriverPoseClient.armorPose(entity) != null)) {
               return;
            }

            scaleY(call(renderer, "getBodyBone"), 1.0F);
         } catch (RuntimeException | ReflectiveOperationException var4) {
            failed(var4);
         }
      }
   }

   private static VertexConsumer buffer(Object event, Object renderer) throws ReflectiveOperationException {
      MultiBufferSource buffers = (MultiBufferSource)call(event, "getBufferSource");
      Object item = call(renderer, "getAnimatable");

      for (Method m : renderer.getClass().getMethods()) {
         if (m.getName().equals("getRenderType")
            && m.getParameterCount() == 4
            && RenderType.class.isAssignableFrom(m.getReturnType())
            && m.getParameterTypes()[0].isInstance(item)) {
            m.setAccessible(true);
            return buffers.getBuffer((RenderType)m.invoke(renderer, item, texture(renderer, item), buffers, call(event, "getPartialTick")));
         }
      }

      throw new NoSuchMethodException("getRenderType");
   }

   private static ResourceLocation texture(Object renderer, Object item) throws ReflectiveOperationException {
      for (Method m : renderer.getClass().getMethods()) {
         if (m.getName().equals("getTextureLocation") && m.getParameterCount() == 1 && m.getParameterTypes()[0].isInstance(item)) {
            m.setAccessible(true);
            return (ResourceLocation)m.invoke(renderer, item);
         }
      }

      throw new NoSuchMethodException("getTextureLocation");
   }

   private static Vec3 unit(double x, double y, double z) {
      double l = Math.sqrt(x * x + y * y + z * z);
      return l > 1.0E-6 && Double.isFinite(l) ? new Vec3(x / l, y / l, z / l) : Vec3.Y;
   }

   private static List<BentLimb.Vertex> limbMesh(Object bone, int limb) throws ReflectiveOperationException {
      List<BentLimb.Vertex> mesh = LIMBS.get(bone);
      if (mesh != null) {
         return mesh;
      } else if (UNBENT.contains(bone)) {
         return null;
      } else {
         try {
            LIMBS.put(bone, mesh = mesh(bone, limb));
            return mesh;
         } catch (RuntimeException var4) {
            UNBENT.add(bone);
            LOG.warn("IVF: a piece of GeckoLib armor cannot be bent, it stays straight: {}", var4.toString());
            return null;
         }
      }
   }

   private static List<BentLimb.Vertex> mesh(Object bone, int limb) throws ReflectiveOperationException {
      ArrayList<ObjModel.Vertex> quads = new ArrayList<>();
      boolean arm = limb < 2;
      double x = (arm ? 5 : 2) * (limb % 2 == 0 ? -1 : 1);
      double y = arm ? 2.0 : 12.0;
      collect(bone, new Matrix4f(), quads, x, y);
      return BentLimb.cut(quads, arm ? BentLimb.ARM : BentLimb.LEG);
   }

   private static void collect(Object bone, Matrix4f at, List<ObjModel.Vertex> quads, double px, double py) throws ReflectiveOperationException {
      for (Object cube : (List)call(bone, "getCubes")) {
         net.minecraft.world.phys.Vec3 pivot = (net.minecraft.world.phys.Vec3)call(cube, "pivot");
         net.minecraft.world.phys.Vec3 turn = (net.minecraft.world.phys.Vec3)call(cube, "rotation");
         Matrix4f m = new Matrix4f(at)
            .translate((float)pivot.x / 16.0F, (float)pivot.y / 16.0F, (float)pivot.z / 16.0F)
            .rotateZ((float)turn.z)
            .rotateY((float)turn.y)
            .rotateX((float)turn.x)
            .translate((float)(-pivot.x) / 16.0F, (float)(-pivot.y) / 16.0F, (float)(-pivot.z) / 16.0F);

         for (Object quad : (Object[])call(cube, "quads")) {
            if (quad != null) {
               Vector3f n = m.transformDirection(new Vector3f((Vector3f)call(quad, "normal")));
               Vec3 normal = unit(-n.x, -n.y, n.z);

               for (Object vertex : (Object[])call(quad, "vertices")) {
                  Vector3f p = m.transformPosition(new Vector3f((Vector3f)call(vertex, "position")));
                  quads.add(
                     new ObjModel.Vertex(
                        new Vec3(-16.0F * p.x - px, 24.0F - 16.0F * p.y - py, 16.0F * p.z),
                        normal,
                        ((Float)call(vertex, "texU")).floatValue(),
                        ((Float)call(vertex, "texV")).floatValue()
                     )
                  );
               }
            }
         }
      }

      for (Object child : (List)call(bone, "getChildBones")) {
         float x = (Float)call(child, "getPivotX") / 16.0F;
         float y = (Float)call(child, "getPivotY") / 16.0F;
         float z = (Float)call(child, "getPivotZ") / 16.0F;
         collect(
            child,
            new Matrix4f(at)
               .translate(-(Float)call(child, "getPosX") / 16.0F + x, (Float)call(child, "getPosY") / 16.0F + y, (Float)call(child, "getPosZ") / 16.0F + z)
               .rotateZ((Float)call(child, "getRotZ"))
               .rotateY((Float)call(child, "getRotY"))
               .rotateX((Float)call(child, "getRotX"))
               .scale((Float)call(child, "getScaleX"), (Float)call(child, "getScaleY"), (Float)call(child, "getScaleZ"))
               .translate(-x, -y, -z),
            quads,
            px,
            py
         );
      }
   }

   private static void set(Object bone, float x, float y, float z, float rx, float ry, float rz) throws ReflectiveOperationException {
      if (bone != null) {
         call(bone, "setPosX", x);
         call(bone, "setPosY", y);
         call(bone, "setPosZ", z);
         call(bone, "setRotX", rx);
         call(bone, "setRotY", ry);
         call(bone, "setRotZ", rz);
      }
   }

   private static void shift(Object bone, float x, float y, float z) throws ReflectiveOperationException {
      if (bone != null) {
         call(bone, "setPosX", (Float)call(bone, "getPosX") + x);
         call(bone, "setPosY", (Float)call(bone, "getPosY") + y);
         call(bone, "setPosZ", (Float)call(bone, "getPosZ") + z);
      }
   }

   private static void scaleY(Object bone, float s) throws ReflectiveOperationException {
      if (bone != null) {
         call(bone, "setScaleY", s);
      }
   }

   private static void hide(Object bone) throws ReflectiveOperationException {
      if (bone != null) {
         call(bone, "setHidden", true);
         HIDDEN.add(bone);
      }
   }

   private static Object call(Object target, String name, Object... args) throws ReflectiveOperationException {
      if (target == null) {
         return null;
      } else {
         String key = target.getClass().getName() + "#" + name + "/" + args.length;
         Method m = METHODS.get(key);
         if (m == null) {
            for (Method candidate : target.getClass().getMethods()) {
               if (candidate.getName().equals(name)
                  && candidate.getParameterCount() == args.length
                  && (args.length == 0 || candidate.getParameterTypes()[0] == float.class || candidate.getParameterTypes()[0] == boolean.class)) {
                  m = candidate;
                  break;
               }
            }

            if (m == null) {
               throw new NoSuchMethodException(key);
            }

            m.setAccessible(true);
            METHODS.put(key, m);
         }

         return m.invoke(target, args);
      }
   }
}
