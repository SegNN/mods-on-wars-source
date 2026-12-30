package ivf.forge.aircraft.mi8.client;

import com.mojang.blaze3d.vertex.PoseStack;
import ivf.aircraft.mi8.Mi8Definition;
import ivf.aircraft.mi8.Mi8Points;
import ivf.forge.IvfClientConfig;
import ivf.forge.aircraft.frame.client.MouseAim;
import ivf.forge.aircraft.helictl.client.HelicopterClient;
import ivf.forge.aircraft.mi8.Mi8Entity;
import ivf.forge.aircraft.mi8.Mi8Network;
import ivf.forge.aircraft.mi8.Mi8Registry;
import ivf.forge.client.Bmp2Client;
import ivf.forge.client.ForgePhysicsModelRenderer;
import ivf.forge.mixin.CameraPositionAccess;
import ivf.humvee.bike.BikeHeadLook;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent.RegisterRenderers;
import net.minecraftforge.client.event.RenderLivingEvent.Pre;
import net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.joml.Quaternionf;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT},
   bus = Bus.MOD
)
public final class Mi8Client {
   static float lookYaw;
   static float lookPitch;
   private static float lastYaw;
   private static float lastPitch;
   private static Mi8Entity active;
   private static final BikeHeadLook HEAD = new BikeHeadLook(BikeHeadLook.Limits.SU25_PILOT, 0.04);
   private static Mi8Entity headOf;
   private static long headNanos;
   private static final Map<UUID, Mi8Network.State> PENDING = new LinkedHashMap<>();
   static volatile Vec3[] inspect;
   private static final double CHASE_DISTANCE = 38.0;
   private static final double CHASE_RISE = 7.0;
   private static final double CHASE_LOOK_DOWN = 8.0;

   private Mi8Client() {
   }

   @SubscribeEvent
   public static void renderers(RegisterRenderers event) {
      event.registerEntityRenderer(
         (EntityType)Mi8Registry.MI8.get(), c -> new ForgePhysicsModelRenderer<>(c, new ResourceLocation("ivf:textures/mi8/mi8_camo.png"), Mi8Model::view)
      );
      Mi8Network.clientReceiver = Mi8Client::receive;
   }

   @SubscribeEvent
   public static void setup(FMLClientSetupEvent event) {
      event.enqueueWork(() -> {
         IEventBus bus = MinecraftForge.EVENT_BUS;
         bus.addListener(Mi8Client::tick);
         bus.addListener(Mi8Client::camera);
         bus.addListener(Mi8Client::crew);
         bus.addListener(Mi8Client::crosshair);
      });
   }

   private static void crosshair(net.minecraftforge.client.event.RenderGuiOverlayEvent.Pre event) {
      Minecraft mc = Minecraft.getInstance();
      if (ridden() != null && mc.options.getCameraType().isFirstPerson() && event.getOverlay().id().equals(VanillaGuiOverlay.CROSSHAIR.id())) {
         event.setCanceled(true);
      }
   }

   private static void receive(Mi8Network.State state) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null) {
         if (mc.level.getEntity(state.entity()) instanceof Mi8Entity e && e.getUUID().equals(state.uuid())) {
            e.assembly().receive(state);
         } else {
            PENDING.put(state.uuid(), state);

            while (PENDING.size() > 32) {
               PENDING.remove(PENDING.keySet().iterator().next());
            }
         }
      }
   }

   private static BodyState root(Mi8Entity e, double partial) {
      return e.assembly().binding().renderFrame(partial).snapshot().bodies().get(e.assembly().fuselage().id());
   }

   public static Vec3 riderOrigin(Mi8Entity e, Entity rider, double partial) {
      int station = e.crewStation(rider);
      BodyState root = root(e, partial);
      return station >= 0 && root != null ? e.seatPoint(root, station).add(root.rotation().rotate(new Vec3(0.0, -0.67, 0.0))) : null;
   }

   static void crew(Pre<?, ?> event) {
      if (event.getEntity().getVehicle() instanceof Mi8Entity e) {
         BodyState var12 = root(e, event.getPartialTick());
         Vec3 seat = riderOrigin(e, event.getEntity(), event.getPartialTick());
         if (var12 != null && seat != null) {
            Vec3 forward = var12.rotation().rotate(facing(e.crewStation(event.getEntity())));
            float bodyYaw = (float)(-Math.toDegrees(Math.atan2(forward.x(), forward.z())));
            Quat tilt = var12.rotation().multiply(Quat.axisAngle(Vec3.Y, -Math.toRadians(bodyYaw)).conjugate());
            LivingEntity person = event.getEntity();
            double a = event.getPartialTick();
            Vec3 delta = seat.subtract(
               new Vec3(
                  Mth.lerp(a, person.xOld, person.getX()),
                  Mth.lerp(a, person.yOld, person.getY()),
                  Mth.lerp(a, person.zOld, person.getZ())
               )
            );
            PoseStack pose = event.getPoseStack();
            pose.pushPose();
            pose.translate(delta.x(), delta.y(), delta.z());
            pose.mulPose(new Quaternionf((float)tilt.x(), (float)tilt.y(), (float)tilt.z(), (float)tilt.w()));
            Bmp2Client.seated(person, bodyYaw, event.getPartialTick());
         }
      }
   }

   static Mi8Entity ridden() {
      Minecraft mc = Minecraft.getInstance();
      return mc.player != null && mc.player.getVehicle() instanceof Mi8Entity e && e.crewStation(mc.player) >= 0 ? e : null;
   }

   static int station() {
      Mi8Entity e = ridden();
      return e == null ? -1 : e.crewStation(Minecraft.getInstance().player);
   }

   public static boolean mouseTurn(Entity entity, double yaw, double pitch) {
      Minecraft mc = Minecraft.getInstance();
      if (entity == mc.player && mc.screen == null) {
         Mi8Entity e = ridden();
         if (e != null && e == active && mc.options.getCameraType().isFirstPerson()) {
            LocalPlayer p = mc.player;
            float y = p.getYRot();
            float x = p.getXRot();
            takeLook(Mth.wrapDegrees(y - lastYaw), x - lastPitch, true);
            p.setYRot(heading(e) + lookYaw);
            p.setXRot(Mth.clamp(lookPitch, -90.0F, 90.0F));
            p.yRotO = p.yRotO + (p.getYRot() - y);
            p.xRotO = p.xRotO + (p.getXRot() - x);
            lastYaw = p.getYRot();
            lastPitch = p.getXRot();
            return false;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private static void takeLook(float dYaw, float dPitch, boolean first) {
      lookYaw = Mth.clamp(lookYaw + dYaw, -160.0F, 160.0F);
      lookPitch = Mth.clamp(lookPitch + dPitch, -80.0F, 80.0F);
      if (first) {
         BikeHeadLook.Angles stops = BikeHeadLook.Limits.SU25_PILOT.limit(lookYaw, lookPitch);
         lookYaw = (float)stops.yaw();
         lookPitch = (float)stops.pitch();
      }
   }

   static void tick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level == null) {
            PENDING.clear();
            Mi8Model.clear();
         } else {
            Iterator<Entry<UUID, Mi8Network.State>> it = PENDING.entrySet().iterator();

            while (it.hasNext()) {
               Mi8Network.State s = it.next().getValue();
               if (mc.level.getEntity(s.entity()) instanceof Mi8Entity e && e.getUUID().equals(s.uuid())) {
                  e.assembly().receive(s);
                  it.remove();
               }
            }

            Mi8Entity e = ridden();
            if (e != active) {
               active = e;
               headOf = null;
               lookPitch = 0.0F;
               lookYaw = 0.0F;
               if (e != null) {
                  lastYaw = mc.player.getYRot();
                  lastPitch = mc.player.getXRot();
               }
            }

            if (e != null) {
               float dYaw = Mth.wrapDegrees(mc.player.getYRot() - lastYaw);
               float dPitch = mc.player.getXRot() - lastPitch;
               takeLook(dYaw, dPitch, mc.options.getCameraType().isFirstPerson());
               mc.player.setYRot(heading(e) + lookYaw);
               mc.player.yRotO = mc.player.getYRot();
               mc.player.setXRot(Mth.clamp(lookPitch, -90.0F, 90.0F));
               mc.player.setYHeadRot(mc.player.getYRot());
               lastYaw = mc.player.getYRot();
               lastPitch = mc.player.getXRot();
            }
         }
      }
   }

   static Vec3 facing(int station) {
      return station < 0 ? Vec3.Z : Mi8Definition.INSTANCE.crew().get(station).forward();
   }

   private static double facingYaw() {
      Vec3 f = facing(station());
      return Math.atan2(f.x(), f.z());
   }

   private static float heading(Mi8Entity e) {
      BodyState root = root(e, 1.0);
      if (root == null) {
         return e.getYRot();
      } else {
         Vec3 f = root.rotation().rotate(facing(e.crewStation(Minecraft.getInstance().player)));
         return (float)(-Math.toDegrees(Math.atan2(f.x(), f.z())));
      }
   }

   private static BikeHeadLook.Angles head(Mi8Entity e, float yaw, float pitch) {
      long now = System.nanoTime();
      if (headOf != e) {
         headOf = e;
         HEAD.reset(yaw, pitch);
         headNanos = now;
      }

      double dt = Minecraft.getInstance().isPaused() ? 0.0 : Math.max(0.0, Math.min(0.1, (now - headNanos) * 1.0E-9));
      headNanos = now;
      return HEAD.update(yaw, pitch, dt);
   }

   public static BikeHeadLook.Angles headView() {
      return HEAD.sample();
   }

   static void camera(ComputeCameraAngles event) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && mc.player.getVehicle() instanceof Mi8Entity e) {
         int station = e.crewStation(mc.player);
         if (station >= 0) {
            BodyState root = root(e, event.getPartialTick());
            if (root != null) {
               boolean first = !event.getCamera().isDetached();
               float yawNow = e == active ? Mth.clamp(lookYaw + Mth.wrapDegrees(mc.player.getYRot() - lastYaw), -160.0F, 160.0F) : 0.0F;
               float pitchNow = e == active ? Mth.clamp(lookPitch + mc.player.getXRot() - lastPitch, -80.0F, 80.0F) : 0.0F;
               boolean arcade = e == HelicopterClient.active() && MouseAim.flies(e);
               if (e == HelicopterClient.active()) {
                  MouseAim.cockpit((arcade || MouseAim.rates(e)) && first);
               }

               if ((arcade || MouseAim.rates(e)) && first) {
                  float[] look = MouseAim.cockpitLook(root.rotation());
                  yawNow = look[0] + (float)Math.toDegrees(facingYaw());
                  pitchNow = look[1];
               }

               if (first) {
                  BikeHeadLook.Angles h = head(e, yawNow, pitchNow);
                  yawNow = (float)h.yaw();
                  pitchNow = (float)h.pitch();
               } else {
                  headOf = null;
               }

               Quat look = Quat.axisAngle(Vec3.Y, facingYaw() - Math.toRadians(yawNow)).multiply(Quat.axisAngle(Vec3.X, Math.toRadians(pitchNow)));
               Quat view = root.rotation().multiply(look);
               Vec3 anchor = root.worldPoint(Mi8CrewPose.eye(station));
               if (!first) {
                  Vec3 forward = root.rotation().rotate(Vec3.Z);
                  double heading = Math.atan2(forward.x(), forward.z());
                  boolean mirrored = mc.options.getCameraType().isMirrored();
                  view = Quat.axisAngle(Vec3.Y, heading)
                     .multiply(Quat.axisAngle(Vec3.X, Math.toRadians(8.0)))
                     .multiply(Quat.axisAngle(Vec3.Y, -Math.toRadians(yawNow)))
                     .multiply(Quat.axisAngle(Vec3.X, Math.toRadians(pitchNow)));
                  Vec3 pivot = root.worldPoint(Mi8Points.ROTOR_HUB).add(new Vec3(0.0, 3.0, 0.0));
                  double distance = 38.0 * (Double)IvfClientConfig.CHASE_DISTANCE.get();
                  Vec3 back = view.rotate(Vec3.Z).multiply(mirrored ? distance : -distance);
                  net.minecraft.world.phys.Vec3 start = new net.minecraft.world.phys.Vec3(pivot.x(), pivot.y(), pivot.z());
                  net.minecraft.world.phys.Vec3 end = start.add(back.x(), back.y(), back.z());
                  BlockHitResult hit = mc.level.clip(new ClipContext(start, end, Block.COLLIDER, Fluid.NONE, mc.player));
                  net.minecraft.world.phys.Vec3 p = hit.getLocation();
                  anchor = new Vec3(p.x, p.y, p.z);
                  if (mirrored) {
                     view = view.multiply(Quat.axisAngle(Vec3.Y, Math.PI));
                  }
               }

               if (arcade && !first) {
                  MouseAim.Chase chase = MouseAim.chase(
                     root.worldPoint(Mi8Points.ROTOR_HUB).add(new Vec3(0.0, 3.0, 0.0)),
                     38.0 * (Double)IvfClientConfig.CHASE_DISTANCE.get(),
                     2.0,
                     mc.options.getCameraType().isMirrored()
                  );
                  view = chase.view();
                  anchor = chase.anchor();
               }

               Vec3[] fixed = inspect;
               if (fixed != null) {
                  anchor = root.worldPoint(fixed[0]);
                  Vec3 d = root.rotation().rotate(fixed[1].subtract(fixed[0])).normalized();
                  view = Quat.axisAngle(Vec3.Y, Math.atan2(d.x(), d.z())).multiply(Quat.axisAngle(Vec3.X, -Math.asin(Mth.clamp(d.y(), -1.0, 1.0))));
               }

               Vec3 forward = view.rotate(Vec3.Z);
               Vec3 up = view.rotate(Vec3.Y);
               double yaw = Math.atan2(-forward.x(), forward.z());
               double pitch = Math.asin(Mth.clamp(-forward.y(), -1.0, 1.0));
               Vec3 right = new Vec3(Math.cos(yaw), 0.0, Math.sin(yaw));
               double roll = Math.atan2(-up.dot(right), up.y() * Math.cos(pitch) - (up.x() * Math.sin(yaw) - up.z() * Math.cos(yaw)) * Math.sin(pitch));
               event.setYaw((float)Math.toDegrees(yaw));
               event.setPitch((float)Math.toDegrees(pitch));
               event.setRoll((float)Math.toDegrees(roll));
               Camera camera = event.getCamera();
               camera.rotation().set((float)view.x(), (float)view.y(), (float)view.z(), (float)view.w());
               camera.getLookVector().set((float)forward.x(), (float)forward.y(), (float)forward.z());
               camera.getUpVector().set((float)up.x(), (float)up.y(), (float)up.z());
               Vec3 left = view.rotate(Vec3.X);
               camera.getLeftVector().set((float)left.x(), (float)left.y(), (float)left.z());
               ((CameraPositionAccess)camera).ivfPosition(anchor.x(), anchor.y(), anchor.z());
            }
         }
      }
   }
}
