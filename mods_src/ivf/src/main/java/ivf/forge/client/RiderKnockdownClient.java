package ivf.forge.client;

import com.mojang.blaze3d.platform.GlStateManager.DestFactor;
import com.mojang.blaze3d.platform.GlStateManager.SourceFactor;
import com.mojang.blaze3d.systems.RenderSystem;
import ivf.forge.vehicle.RiderKnockdown;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Optional;
import java.util.Map.Entry;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.Input;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.client.event.InputEvent.InteractionKeyMappingTriggered;
import net.minecraftforge.client.event.RenderGuiEvent.Pre;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.joml.Quaternionf;
import org.joml.Vector3f;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class RiderKnockdownClient {
   private static final Logger LOG = LogManager.getLogger("ivf");
   public static final int GET_UP_TICKS = 14;
   private static final boolean DEBUG = Boolean.getBoolean("ivf.knockdownDebug");
   private static final ResourceLocation VIGNETTE = new ResourceLocation("textures/misc/vignette.png");
   private static final Map<Integer, RiderKnockdownClient.Down> DOWN = new HashMap<>();
   private static final Map<Integer, Long> UNHIDE = new HashMap<>();
   private static long tick;
   private static int selfId = -1;
   private static long selfStart;
   private static long selfUntil;
   private static boolean cameraAttached;
   private static Vec3 lastCameraPos;
   private static float lastYaw;
   private static float lastPitch;
   private static int getUp;
   private static Vec3 getUpFrom;
   private static float getUpYaw;
   private static float getUpPitch;
   private static Method setPosition;

   private RiderKnockdownClient() {
   }

   public static void install() {
      RiderKnockdown.clientStart = RiderKnockdownClient::start;
      RiderKnockdown.clientEnd = RiderKnockdownClient::end;
   }

   public static boolean selfDown() {
      return selfId >= 0;
   }

   static void start(RiderKnockdown.Start s) {
      Minecraft mc = Minecraft.getInstance();
      DOWN.put(s.entity(), new RiderKnockdownClient.Down(tick + s.ticks() + 60L, s.ragdoll()));
      UNHIDE.remove(s.entity());
      if (mc.player != null && mc.player.getId() == s.entity()) {
         selfId = s.entity();
         selfStart = tick;
         selfUntil = tick + s.ticks();
         cameraAttached = false;
         getUp = 0;
         lastCameraPos = null;
      }
   }

   static void end(RiderKnockdown.End e) {
      RiderKnockdownClient.Down down = DOWN.remove(e.entity());
      boolean ragdoll = down != null && down.ragdoll;
      if (e.entity() == selfId) {
         selfId = -1;
         Minecraft mc = Minecraft.getInstance();
         if (!mc.options.getCameraType().isFirstPerson()) {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
         }

         if (ragdoll && cameraAttached) {
            getUp = 14;
            getUpFrom = lastCameraPos;
            getUpYaw = lastYaw;
            getUpPitch = lastPitch;
         }

         if (ragdoll) {
            RiderKnockdownClient.Api.detachCamera(e.entity());
         }

         cameraAttached = false;
      }

      if ((ragdoll || down == null) && !e.dead()) {
         RiderKnockdownClient.Api.remove(e.entity());
      }

      if (ragdoll || down == null) {
         UNHIDE.put(e.entity(), tick + 3L);
      }
   }

   @SubscribeEvent
   public static void clientTick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         tick++;
         Minecraft mc = Minecraft.getInstance();
         if (mc.level == null) {
            clear();
         } else {
            if (getUp > 0) {
               getUp--;
            }

            Iterator<Entry<Integer, RiderKnockdownClient.Down>> it = DOWN.entrySet().iterator();

            while (it.hasNext()) {
               Entry<Integer, RiderKnockdownClient.Down> entry = it.next();
               int id = entry.getKey();
               RiderKnockdownClient.Down down = entry.getValue();
               if (tick > down.until) {
                  it.remove();
                  if (down.ragdoll) {
                     RiderKnockdownClient.Api.remove(id);
                     UNHIDE.put(id, tick);
                  }

                  if (id == selfId) {
                     selfId = -1;
                     RiderKnockdownClient.Api.detachCamera(id);
                  }
               } else if (down.ragdoll) {
                  if (!down.persistent) {
                     down.persistent = RiderKnockdownClient.Api.persist(id);
                  }

                  RiderKnockdownClient.Api.hide(id, true);
                  if (id == selfId) {
                     if (!cameraAttached) {
                        cameraAttached = RiderKnockdownClient.Api.attachCamera(id);
                        if (cameraAttached) {
                           LOG.info("IVF knockdown: the camera follows the ragdoll of {} (after {} ticks)", id, tick - selfStart);
                        }
                     }

                     if (DEBUG && (tick - selfStart) % 10L == 0L) {
                        LOG.info(
                           "IVF knockdown: t={} attached={} camera={} torso={}",
                           tick - selfStart,
                           cameraAttached,
                           lastCameraPos,
                           RiderKnockdownClient.Api.torso(id).orElse(null)
                        );
                     }

                     if (mc.player != null) {
                        Vec3 v = mc.player.getDeltaMovement();
                        mc.player.setDeltaMovement(0.0, Math.min(0.0, v.y), 0.0);
                     }

                     if (tick % 2L == 0L) {
                        RiderKnockdownClient.Api.torso(id)
                           .ifPresent(p -> RiderKnockdown.CHANNEL.sendToServer(new RiderKnockdown.Torso(p.x, p.y, p.z)));
                     }
                  }
               }
            }

            if (!UNHIDE.isEmpty()) {
               UNHIDE.entrySet().removeIf(entryx -> {
                  if (tick < (Long)entryx.getValue()) {
                     return false;
                  } else {
                     RiderKnockdownClient.Api.hide((Integer)entryx.getKey(), false);
                     return true;
                  }
               });
            }
         }
      }
   }

   @SubscribeEvent
   public static void input(MovementInputUpdateEvent event) {
      if (selfDown()) {
         Input in = event.getInput();
         in.forwardImpulse = 0.0F;
         in.leftImpulse = 0.0F;
         in.up = in.down = in.left = in.right = false;
         in.jumping = false;
         in.shiftKeyDown = false;
      }
   }

   @SubscribeEvent
   public static void interact(InteractionKeyMappingTriggered event) {
      if (selfDown()) {
         event.setSwingHand(false);
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void hand(RenderHandEvent event) {
      if (selfDown()) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void frame(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_SKY && selfDown()) {
         Camera camera = event.getCamera();
         lastCameraPos = camera.getPosition();
         lastYaw = camera.getYRot();
         lastPitch = camera.getXRot();
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void lying(ComputeCameraAngles event) {
      if (selfDown()) {
         RiderKnockdownClient.Down down = DOWN.get(selfId);
         if (down != null && down.ragdoll) {
            if (event.getCamera().isDetached()) {
               orbit(event);
            } else {
               double[] head = RiderKnockdownClient.Api.head(selfId, (float)event.getPartialTick());
               if (head != null) {
                  Quaternionf q = new Quaternionf((float)head[3], (float)head[4], (float)head[5], (float)head[6]).normalize();
                  Vector3f euler = new Quaternionf(q).rotateY((float) Math.PI).getEulerAnglesYXZ(new Vector3f());
                  Vector3f eye = q.transform(new Vector3f(0.0F, 0.05F, -0.325F));
                  Vec3 anchor = new Vec3(head[0], head[1], head[2]);
                  Vec3 wanted = anchor.add(eye.x, eye.y, eye.z);
                  Minecraft mc = Minecraft.getInstance();
                  if (mc.level != null && !mc.level.getBlockState(BlockPos.containing(wanted)).getCollisionShape(mc.level, BlockPos.containing(wanted)).isEmpty()) {
                     wanted = anchor;
                  }

                  setPosition(event.getCamera(), wanted);
                  event.setYaw((float)Math.toDegrees(-euler.y));
                  event.setPitch((float)Math.toDegrees(euler.x));
                  event.setRoll((float)Math.toDegrees(euler.z));
               }
            }
         }
      }
   }

   private static void orbit(ComputeCameraAngles event) {
      Vec3 torso = RiderKnockdownClient.Api.torso(selfId).orElse(null);
      Minecraft mc = Minecraft.getInstance();
      if (torso != null && mc.level != null) {
         double yaw = Math.toRadians(event.getYaw());
         double pitch = Math.toRadians(event.getPitch());
         Vec3 look = new Vec3(-Math.sin(yaw) * Math.cos(pitch), -Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch));
         Vec3 from = torso.add(0.0, 0.4, 0.0);
         Vec3 to = from.subtract(look.scale(4.0));
         BlockHitResult hit = mc.level.clip(new ClipContext(from, to, Block.VISUAL, Fluid.NONE, mc.player));
         Vec3 at = hit.getType() == Type.MISS ? to : hit.getLocation().add(look.scale(0.2));
         setPosition(event.getCamera(), at);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void camera(ComputeCameraAngles event) {
      if (getUp > 0 && getUpFrom != null && !selfDown() && !event.getCamera().isDetached()) {
         double t = 1.0 - (getUp - event.getPartialTick()) / 14.0;
         t = Math.max(0.0, Math.min(1.0, t));
         t = t * t * (3.0 - 2.0 * t);
         Camera camera = event.getCamera();
         Vec3 eye = camera.getPosition();
         setPosition(camera, getUpFrom.add(eye.subtract(getUpFrom).scale(t)));
         event.setYaw(lerpAngle(getUpYaw, event.getYaw(), (float)t));
         event.setPitch(getUpPitch + (event.getPitch() - getUpPitch) * (float)t);
         event.setRoll(event.getRoll() * (float)t);
      }
   }

   @SubscribeEvent
   public static void overlay(Pre event) {
      float strength;
      if (selfDown()) {
         float age = (float)(tick - selfStart) + event.getPartialTick();
         float left = (float)(selfUntil - tick) - event.getPartialTick();
         strength = (float)Math.min(1.0, 0.55 + 0.45 * Math.max(0.0F, 1.0F - age / 12.0F) + 0.08 * Math.sin(age * 0.25));
         if (left < 10.0F) {
            strength *= Math.max(0.6F, left / 10.0F);
         }
      } else {
         if (getUp <= 0) {
            return;
         }

         strength = 0.6F * (getUp - event.getPartialTick()) / 14.0F;
      }

      if (!(strength <= 0.0F)) {
         GuiGraphics g = event.getGuiGraphics();
         int w = g.guiWidth();
         int h = g.guiHeight();
         RenderSystem.disableDepthTest();
         RenderSystem.depthMask(false);
         RenderSystem.enableBlend();
         RenderSystem.blendFuncSeparate(SourceFactor.ZERO, DestFactor.ONE_MINUS_SRC_COLOR, SourceFactor.ONE, DestFactor.ZERO);
         RenderSystem.setShaderColor(strength, strength, strength, 1.0F);
         g.blit(VIGNETTE, 0, 0, -90, 0.0F, 0.0F, w, h, w, h);
         g.blit(VIGNETTE, 0, 0, -90, 0.0F, 0.0F, w, h, w, h);
         RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
         RenderSystem.defaultBlendFunc();
         RenderSystem.disableBlend();
         RenderSystem.depthMask(true);
         RenderSystem.enableDepthTest();
      }
   }

   @SubscribeEvent
   public static void loggedOut(LoggingOut event) {
      clear();
   }

   private static void clear() {
      if (!DOWN.isEmpty() || !UNHIDE.isEmpty() || selfId >= 0 || getUp != 0) {
         for (int id : DOWN.keySet()) {
            RiderKnockdownClient.Api.hide(id, false);
         }

         for (int id : UNHIDE.keySet()) {
            RiderKnockdownClient.Api.hide(id, false);
         }

         if (selfId >= 0) {
            RiderKnockdownClient.Api.detachCamera(selfId);
         }

         DOWN.clear();
         UNHIDE.clear();
         selfId = -1;
         cameraAttached = false;
         getUp = 0;
      }
   }

   private static float lerpAngle(float from, float to, float t) {
      float d = ((to - from) % 360.0F + 540.0F) % 360.0F - 180.0F;
      return from + d * t;
   }

   private static void setPosition(Camera camera, Vec3 p) {
      try {
         if (setPosition == null) {
            setPosition = ObfuscationReflectionHelper.findMethod(Camera.class, "m_90584_", new Class[]{double.class, double.class, double.class});
         }

         setPosition.invoke(camera, p.x, p.y, p.z);
      } catch (RuntimeException | ReflectiveOperationException var3) {
         getUp = 0;
      }
   }

   static final class Api {
      private static boolean probed;
      private static boolean ok;
      private static Method getHandle;
      private static Method setPersistent;
      private static Method setHidden;
      private static Method attach;
      private static Method detach;
      private static Method remove;
      private static Method getState;
      private static Method torsoPosition;
      private static Object head;
      private static Object cameraOptions;
      private static Method managerGet;
      private static Method snapshot;
      private static Method interpolated;
      private static Field position;
      private static Field rotation;
      private static boolean headProbed;

      private static synchronized boolean ready() {
         if (probed) {
            return ok;
         } else {
            probed = true;
            if (!ModList.get().isLoaded("ragdollified")) {
               return false;
            } else {
               try {
                  Class<?> api = Class.forName("com.raiiiden.ragdollified.api.RagdollifiedApi");
                  Class<?> handle = Class.forName("com.raiiiden.ragdollified.api.RagdollHandle");
                  Class<?> part = Class.forName("com.raiiiden.ragdollified.RagdollPart");
                  Class<?> options = Class.forName("com.raiiiden.ragdollified.api.CameraOptions");
                  Class<?> state = Class.forName("com.raiiiden.ragdollified.api.RagdollState");
                  getHandle = api.getMethod("getHandle", int.class);
                  setPersistent = handle.getMethod("setPersistent", boolean.class);
                  setHidden = api.getMethod("setEntityHidden", int.class, boolean.class);
                  attach = api.getMethod("attachCamera", int.class, part, options);
                  detach = api.getMethod("detachCamera", int.class);
                  remove = api.getMethod("remove", int.class);
                  getState = api.getMethod("getState", int.class);
                  torsoPosition = state.getMethod("torsoPosition");

                  for (Object constant : part.getEnumConstants()) {
                     if (((Enum)constant).name().equals("HEAD")) {
                        head = constant;
                     }
                  }

                  cameraOptions = options.getConstructor(boolean.class, boolean.class).newInstance(true, true);
                  ok = head != null;
               } catch (LinkageError | RuntimeException | ReflectiveOperationException var9) {
                  RiderKnockdownClient.LOG.warn("IVF: Ragdollified client API not usable, knockdowns without a ragdoll camera: {}", var9.toString());
                  ok = false;
               }

               return ok;
            }
         }
      }

      static boolean persist(int id) {
         if (!ready()) {
            return false;
         } else {
            try {
               Optional<?> h = (Optional<?>)getHandle.invoke(null, id);
               if (h.isEmpty()) {
                  return false;
               } else {
                  setPersistent.invoke(h.get(), true);
                  return true;
               }
            } catch (RuntimeException | ReflectiveOperationException var2) {
               return false;
            }
         }
      }

      static void hide(int id, boolean hidden) {
         if (ready()) {
            try {
               setHidden.invoke(null, id, hidden);
            } catch (RuntimeException | ReflectiveOperationException var3) {
            }
         }
      }

      static boolean attachCamera(int id) {
         if (!ready()) {
            return false;
         } else {
            try {
               return (Boolean)attach.invoke(null, id, head, cameraOptions);
            } catch (RuntimeException | ReflectiveOperationException var2) {
               return false;
            }
         }
      }

      static void detachCamera(int id) {
         if (ready()) {
            try {
               detach.invoke(null, id);
            } catch (RuntimeException | ReflectiveOperationException var2) {
            }
         }
      }

      static void remove(int id) {
         if (ready()) {
            try {
               remove.invoke(null, id);
            } catch (RuntimeException | ReflectiveOperationException var2) {
            }
         }
      }

      static double[] head(int id, float partial) {
         if (!ready()) {
            return null;
         } else {
            try {
               if (!headProbed) {
                  headProbed = true;
                  managerGet = Class.forName("com.raiiiden.ragdollified.client.ClientRagdollManager").getMethod("get", int.class);
                  Class<?> snap = Class.forName("com.raiiiden.ragdollified.client.ClientRagdoll$TransformSnapshot");
                  snapshot = Class.forName("com.raiiiden.ragdollified.client.ClientRagdoll").getMethod("getSnapshot");
                  interpolated = snap.getMethod("getInterpolatedTransform", head.getClass(), float.class);
                  Class<?> transform = Class.forName("com.raiiiden.ragdollified.RagdollTransform");
                  position = transform.getField("position");
                  rotation = transform.getField("rotation");
               }

               if (managerGet == null) {
                  return null;
               } else {
                  Object ragdoll = managerGet.invoke(null, id);
                  if (ragdoll == null) {
                     return null;
                  } else {
                     Object snap = snapshot.invoke(ragdoll);
                     if (snap != null && !snap.getClass().getField("destroyed").getBoolean(snap)) {
                        Object t = interpolated.invoke(snap, head, partial);
                        if (t == null) {
                           return null;
                        } else {
                           Object p = position.get(t);
                           Object r = rotation.get(t);
                           return new double[]{f(p, "x"), f(p, "y"), f(p, "z"), f(r, "x"), f(r, "y"), f(r, "z"), f(r, "w")};
                        }
                     } else {
                        return null;
                     }
                  }
               }
            } catch (RuntimeException | LinkageError | ReflectiveOperationException var7) {
               if (managerGet != null) {
                  RiderKnockdownClient.LOG.warn("IVF: the ragdoll's head is not readable: {}", var7.toString());
               }

               managerGet = null;
               return null;
            }
         }
      }

      private static double f(Object o, String name) throws ReflectiveOperationException {
         return o.getClass().getField(name).getFloat(o);
      }

      static Optional<Vec3> torso(int id) {
         if (!ready()) {
            return Optional.empty();
         } else {
            try {
               Optional<?> s = (Optional<?>)getState.invoke(null, id);
               return s.isEmpty() ? Optional.empty() : Optional.ofNullable((Vec3)torsoPosition.invoke(s.get()));
            } catch (RuntimeException | ReflectiveOperationException var2) {
               return Optional.empty();
            }
         }
      }
   }

   private static final class Down {
      final long until;
      final boolean ragdoll;
      boolean persistent;

      Down(long until, boolean ragdoll) {
         this.until = until;
         this.ragdoll = ragdoll;
      }
   }

   @EventBusSubscriber(
      modid = "ivf",
      value = {Dist.CLIENT},
      bus = Bus.MOD
   )
   public static final class KnockdownSetup {
      @SubscribeEvent
      public static void setup(FMLClientSetupEvent event) {
         RiderKnockdownClient.install();
      }
   }
}
