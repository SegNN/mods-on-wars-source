package ivf.forge.aircraft.client;

import com.mojang.blaze3d.platform.InputConstants.Type;
import com.mojang.blaze3d.vertex.PoseStack;
import ivf.aircraft.escape.K36Ejection;
import ivf.forge.aircraft.Su25Debris;
import ivf.forge.aircraft.Su25Ejection;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.Su25Escape;
import ivf.forge.aircraft.Su25FreeBody;
import ivf.forge.aircraft.f16.client.F16Model;
import ivf.forge.aircraft.frame.client.AircraftWreckLook;
import ivf.forge.client.Bmp2Client;
import ivf.forge.client.ForgeModelResources;
import ivf.forge.client.ForgePhysicsModelRenderer;
import ivf.forge.client.SeatKeyMapping;
import ivf.forge.mixin.CameraPositionAccess;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.world.WorldSnapshot;
import ivf.render.model.ObjModel;
import ivf.render.scene.RenderAssembly;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.client.Camera;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.EntityRenderersEvent.RegisterRenderers;
import net.minecraftforge.client.event.RenderLivingEvent.Pre;
import net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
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
public final class Su25EjectionClient {
   static final KeyMapping EJECT = new SeatKeyMapping("key.ivf_su25.eject", Su25Client.Context.PILOT, Type.KEYSYM, 69, "key.categories.ivf_su25");
   static final int HOLD = 10;
   private static int held;
   static int posedArms;
   private static final float ARM_UP = -2.95F;
   private static final float ARM_OUT = 0.1F;
   private static final float LEG_SWING = 0.06F;
   private static final float PULL_FORE = 0.75F;
   private static final float PULL_AFT = 0.35F;
   private static final float PULL_SIDE = 0.6F;
   public static volatile Supplier<Vec3[]> watch;
   private static long risersSequence;
   private static int hinted = -1;

   private Su25EjectionClient() {
   }

   @SubscribeEvent
   public static void keys(RegisterKeyMappingsEvent event) {
      event.register(EJECT);
   }

   @SubscribeEvent
   public static void renderers(RegisterRenderers event) {
      event.registerEntityRenderer((EntityType)Su25Escape.EJECTION.get(), Su25EjectionRenderer::new);
      event.registerEntityRenderer(
         (EntityType)Su25Escape.DEBRIS.get(),
         c -> new ForgePhysicsModelRenderer<>(c, new ResourceLocation("ivf:textures/qmp/su25/su25_green.png"), Su25EjectionClient::debrisView)
      );
   }

   @SubscribeEvent
   public static void setup(FMLClientSetupEvent event) {
      event.enqueueWork(() -> {
         IEventBus bus = MinecraftForge.EVENT_BUS;
         bus.addListener(Su25EjectionClient::tick);
         bus.addListener(EventPriority.LOW, Su25EjectionClient::place);
         bus.addListener(Su25EjectionClient::rider);
         bus.addListener(EventPriority.LOW, Su25EjectionClient::camera);
      });
   }

   static void tick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();

         while (EJECT.consumeClick()) {
         }

         risers(mc);
         Su25Entity e = mc.level == null ? null : Su25Client.piloted();
         if (e != null && mc.screen == null && EJECT.isDown() && e.ejection() == 0) {
            held++;
            if (held < 10) {
               mc.gui.setOverlayMessage(Component.translatable("message.ivf_su25.eject_hold", new Object[]{held * 100 / 10}), false);
            } else if (held == 10) {
               Su25Escape.CHANNEL.sendToServer(new Su25Escape.Handles(e.getId()));
               mc.gui.setOverlayMessage(Component.translatable("message.ivf_su25.ejecting"), false);
            }
         } else {
            held = 0;
         }
      }
   }

   private static void risers(Minecraft mc) {
      Su25Ejection e = riding(mc.player);
      if (e != null && e.phase() == K36Ejection.Phase.CANOPY) {
         boolean out = Su25EjectionBlackout.active();
         if (!out && hinted != e.getId() && e.shown(1.0).deploy() > 1.95F) {
            hinted = e.getId();
            Options o = mc.options;
            mc.gui
               .setOverlayMessage(
                  Component.translatable(
                     "message.ivf_su25.risers", new Object[]{o.keyUp.getTranslatedKeyMessage(), o.keyLeft.getTranslatedKeyMessage(), o.keyDown.getTranslatedKeyMessage(), o.keyRight.getTranslatedKeyMessage()}
                  ),
                  false
               );
         }

         boolean free = mc.screen == null && !out;
         Options o = mc.options;
         float fore = free ? (o.keyUp.isDown() ? 1 : 0) - (o.keyDown.isDown() ? 1 : 0) : 0.0F;
         float right = free ? (o.keyRight.isDown() ? 1 : 0) - (o.keyLeft.isDown() ? 1 : 0) : 0.0F;
         Su25Escape.CHANNEL.sendToServer(new Su25Escape.Risers(e.getId(), ++risersSequence, fore, right, mc.player.getYRot()));
      }
   }

   static void place(RenderTickEvent event) {
      if (event.phase == Phase.START) {
         ClientLevel level = Minecraft.getInstance().level;
         if (level != null) {
            for (Entity entity : level.entitiesForRendering()) {
               if (entity instanceof Su25Ejection e) {
                  for (Entity rider : e.getPassengers()) {
                     Vec3 feet = Su25Ejection.feet(e.shown(event.renderTickTime));
                     rider.setPos(feet.x(), feet.y(), feet.z());
                     rider.xo = rider.xOld = feet.x();
                     rider.yo = rider.yOld = feet.y();
                     rider.zo = rider.zOld = feet.z();
                  }
               }
            }
         }
      }
   }

   static void rider(Pre<?, ?> event) {
      LivingEntity person = event.getEntity();
      if (person.getVehicle() instanceof Su25Ejection e) {
         float var11 = event.getPartialTick();
         Su25FreeBody.Sample s = e.shown(var11);
         float yaw;
         Quat tilt;
         if (s.phase() <= K36Ejection.Phase.SEAT.ordinal()) {
            Vec3 f = s.rotation().rotate(Vec3.Z);
            yaw = (float)(-Math.toDegrees(Math.atan2(f.x(), f.z())));
            tilt = s.rotation().multiply(Quat.axisAngle(Vec3.Y, -Math.toRadians(yaw)).conjugate());
         } else {
            yaw = Su25EjectionRenderer.hangingYaw(e, s, var11);
            tilt = Su25EjectionRenderer.between(Vec3.Y, s.rotation().rotate(Vec3.Y));
         }

         Vec3 feet = Su25Ejection.feet(s);
         Vec3 at = new Vec3(
            Mth.lerp(var11, person.xOld, person.getX()),
            Mth.lerp(var11, person.yOld, person.getY()),
            Mth.lerp(var11, person.zOld, person.getZ())
         );
         Vec3 delta = feet.subtract(at);
         PoseStack pose = event.getPoseStack();
         pose.pushPose();
         pose.translate(delta.x(), delta.y(), delta.z());
         pose.mulPose(new Quaternionf((float)tilt.x(), (float)tilt.y(), (float)tilt.z(), (float)tilt.w()));
         Bmp2Client.seated(person, yaw, var11);
      }
   }

   public static void arms(HumanoidModel<?> model, LivingEntity person) {
      if (person.getVehicle() instanceof Su25Ejection e && !e.shouldRiderSit()) {
         posedArms++;
         Vec3 t = e.trim();
         double yaw = Math.toRadians(person.yBodyRot);
         double fore = -t.x() * Math.sin(yaw) + t.z() * Math.cos(yaw);
         double right = -t.x() * Math.cos(yaw) - t.z() * Math.sin(yaw);
         double sum = Math.abs(fore) + Math.abs(right) + 1.0E-6;
         double pitch = (fore > 0.0 ? 0.75F : -0.35F) * Math.abs(fore) / sum;
         double spread = 0.6F * Math.abs(right) / sum;
         float r = (float)Mth.clamp(Math.max(0.0, right) + Math.abs(fore) * (1.0 - Math.abs(right)), 0.0, 1.0);
         float l = (float)Mth.clamp(Math.max(0.0, -right) + Math.abs(fore) * (1.0 - Math.abs(right)), 0.0, 1.0);
         model.rightArm.xRot = -2.95F + r * (float)pitch;
         model.rightArm.yRot = 0.0F;
         model.rightArm.zRot = 0.1F + r * (float)spread;
         model.leftArm.xRot = -2.95F + l * (float)pitch;
         model.leftArm.yRot = 0.0F;
         model.leftArm.zRot = -0.1F - l * (float)spread;
         model.rightLeg.xRot = 0.06F;
         model.rightLeg.yRot = 0.0F;
         model.rightLeg.zRot = 0.02F;
         model.leftLeg.xRot = -0.03F;
         model.leftLeg.yRot = 0.0F;
         model.leftLeg.zRot = -0.02F;
      }
   }

   static void camera(ComputeCameraAngles event) {
      Supplier<Vec3[]> w = watch;
      if (w != null) {
         Vec3[] points = w.get();
         if (points != null) {
            Vec3 d = points[1].subtract(points[0]).normalized();
            event.setYaw((float)Math.toDegrees(Math.atan2(-d.x(), d.z())));
            event.setPitch((float)Math.toDegrees(Math.asin(Mth.clamp(-d.y(), -1.0, 1.0))));
            event.setRoll(0.0F);
            Camera camera = event.getCamera();
            Quat q = Quat.axisAngle(Vec3.Y, Math.atan2(d.x(), d.z())).multiply(Quat.axisAngle(Vec3.X, -Math.asin(Mth.clamp(d.y(), -1.0, 1.0))));
            camera.rotation().set((float)q.x(), (float)q.y(), (float)q.z(), (float)q.w());
            camera.getLookVector().set((float)d.x(), (float)d.y(), (float)d.z());
            Vec3 up = q.rotate(Vec3.Y);
            camera.getUpVector().set((float)up.x(), (float)up.y(), (float)up.z());
            Vec3 left = q.rotate(Vec3.X);
            camera.getLeftVector().set((float)left.x(), (float)left.y(), (float)left.z());
            ((CameraPositionAccess)camera).ivfPosition(points[0].x(), points[0].y(), points[0].z());
         }
      }
   }

   private static RenderAssembly.Material charred(RenderAssembly.Material clean, Su25Debris e) {
      return e.soot() == 0 ? clean : AircraftWreckLook.charred(clean, e.soot());
   }

   private static ForgePhysicsModelRenderer.View debrisView(Su25Debris e, Float partial) {
      Su25FreeBody.Sample s = e.sample(e.shownTick(partial.floatValue()));
      Vec3 at = s == null ? e.point() : s.position();
      Quat q = s == null ? Quat.IDENTITY : s.rotation();
      Su25Debris.Kind kind = e.kind();
      BodyHandle handle = new BodyHandle(e.getUUID(), "su25-debris/" + e.getId(), 0L);
      if (kind.broken()) {
         try {
            LinkedHashMap<String, BodyState> bodies = new LinkedHashMap<>();
            bodies.put(handle.id(), new BodyState(at, q, at, Vec3.ZERO, Vec3.ZERO, true));
            return new ForgePhysicsModelRenderer.View(
               AircraftWreckLook.piece(e, handle), new RenderAssembly.Frame(new WorldSnapshot(handle.worldId(), 0L, 0L, 0.0, bodies), Set.of(handle))
            );
         } catch (IOException var11) {
            throw new IllegalStateException("wreck piece model " + kind, var11);
         }
      } else if (kind.f16()) {
         try {
            ObjModel model = F16Model.body(ForgeModelResources.get());
            ArrayList<RenderAssembly.Binding> bindings = new ArrayList<>();

            for (ObjModel.Mesh m : model.meshes()) {
               if (m.name().equals(kind.object())) {
                  bindings.add(
                     new RenderAssembly.Binding(
                        model,
                        m.id(),
                        handle,
                        kind.center.multiply(-1.0),
                        Quat.IDENTITY,
                        1.0,
                        charred(kind == Su25Debris.Kind.F16_CANOPY ? F16Model.THIN : F16Model.MATERIAL, e)
                     )
                  );
               }
            }

            RenderAssembly render = new RenderAssembly(bindings);
            LinkedHashMap<String, BodyState> bodies = new LinkedHashMap<>();
            bodies.put(handle.id(), new BodyState(at, q, at, Vec3.ZERO, Vec3.ZERO, true));
            return new ForgePhysicsModelRenderer.View(
               render, new RenderAssembly.Frame(new WorldSnapshot(handle.worldId(), 0L, 0L, 0.0, bodies), Set.of(handle))
            );
         } catch (IOException var12) {
            throw new IllegalStateException("F-16 debris model", var12);
         }
      } else {
         try {
            ObjModel model = Su25SeatMesh.model(ForgeModelResources.get());
            RenderAssembly render = new RenderAssembly(
               List.of(
                  new RenderAssembly.Binding(
                     model,
                     Su25SeatMesh.mesh(model, kind == Su25Debris.Kind.CANOPY ? "kabina" : "seat"),
                     handle,
                     kind.center.multiply(-1.0),
                     Quat.IDENTITY,
                     1.0,
                     charred(Su25SeatMesh.MATERIAL, e)
                  )
               )
            );
            LinkedHashMap<String, BodyState> bodies = new LinkedHashMap<>();
            bodies.put(handle.id(), new BodyState(at, q, at, Vec3.ZERO, Vec3.ZERO, true));
            return new ForgePhysicsModelRenderer.View(
               render, new RenderAssembly.Frame(new WorldSnapshot(handle.worldId(), 0L, 0L, 0.0, bodies), Set.of(handle))
            );
         } catch (IOException var13) {
            throw new IllegalStateException("Su-25 debris model", var13);
         }
      }
   }

   static Su25Ejection riding(Entity person) {
      return person != null && person.getVehicle() instanceof Su25Ejection e ? e : null;
   }
}
