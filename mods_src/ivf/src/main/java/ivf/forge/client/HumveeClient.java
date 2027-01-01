package ivf.forge.client;

import com.mojang.blaze3d.platform.InputConstants.Key;
import com.mojang.blaze3d.platform.InputConstants.Type;
import com.mojang.blaze3d.vertex.PoseStack;
import ivf.forge.client.sight.IronSights;
import ivf.forge.mixin.CameraPositionAccess;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.VehicleNetwork;
import ivf.forge.vehicle.VehicleRegistry;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.GlassVisual;
import ivf.humvee.GlassWindows;
import ivf.humvee.GunLaying;
import ivf.humvee.HumveeCabinPose;
import ivf.humvee.HumveeCabinVisual;
import ivf.humvee.HumveeLivery;
import ivf.humvee.HumveeRecoil;
import ivf.humvee.HumveeRig;
import ivf.humvee.HumveeSteeringVisual;
import ivf.humvee.HumveeTurretAim;
import ivf.humvee.HumveeVariant;
import ivf.humvee.HumveeVariantVisual;
import ivf.humvee.HumveeWeaponSystem;
import ivf.humvee.SightClearance;
import ivf.humvee.VehicleKit;
import ivf.humvee.VehiclePaints;
import ivf.humvee.bike.BikeHeadLook;
import ivf.humvee.bike.BikePassengerPose;
import ivf.humvee.bike.BikeRiderPose;
import ivf.humvee.bike.BikeVisual;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.vehicle.WheeledVehicle;
import ivf.render.model.ObjModel;
import ivf.render.scene.RenderAssembly;
import java.io.IOException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.Map.Entry;
import net.minecraft.Util;
import net.minecraft.client.Camera;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.EntityRenderersEvent.RegisterRenderers;
import net.minecraftforge.client.event.RenderLivingEvent.Post;
import net.minecraftforge.client.event.RenderLivingEvent.Pre;
import net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import org.joml.Quaternionf;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT},
   bus = Bus.MOD
)
public final class HumveeClient {
   static final KeyMapping ENGINE = new SeatKeyMapping("key.ivf.engine", VehicleKeyContext.ANY_VEHICLE, Type.KEYSYM, 73, "key.categories.ivf");
   static final KeyMapping REVERSE = new SeatKeyMapping("key.ivf.reverse", VehicleKeyContext.WHEELED, Type.KEYSYM, 82, "key.categories.ivf");
   static final KeyMapping RANGE = new SeatKeyMapping("key.ivf.range", VehicleKeyContext.WHEELED, Type.KEYSYM, 74, "key.categories.ivf");
   static final KeyMapping PARK = new SeatKeyMapping("key.ivf.park", VehicleKeyContext.WHEELED, Type.KEYSYM, 32, "key.categories.ivf");
   static final KeyMapping DOORS = new SeatKeyMapping("key.ivf.doors", VehicleKeyContext.WHEELED, Type.KEYSYM, 72, "key.categories.ivf");
   static final KeyMapping STUNT = new SeatKeyMapping("key.ivf.stunt", VehicleKeyContext.WHEELED, Type.KEYSYM, 341, "key.categories.ivf");
   private static final Map<HumveeEntity, HumveeClient.Cached> MODELS = new WeakHashMap<>();
   private static final Map<HumveeEntity, HumveeClient.Cached> SIGHTS = new WeakHashMap<>();
   private static final Map<HumveeVariant, ObjModel> BODY_MODELS = new EnumMap<>(HumveeVariant.class);
   private static long bodyGeneration = -1L;
   private static final Map<UUID, VehicleNetwork.State> PENDING = new LinkedHashMap<>();
   private static HumveeEntity driven;
   private static ClientLevel clientLevel;
   private static HumveeEntity crewVehicle;
   private static int crewSeat = -1;
   private static float lookYaw;
   private static float lookPitch;
   private static float lookYawPrev;
   private static float lookPitchPrev;
   private static float lockedYaw;
   private static long sequence;
   private static boolean parked;
   private static float sentThrottle;
   private static float sentBrake;
   private static float sentSteering;
   private static boolean sentStunt;
   private static final BikeHeadLook BIKE_HEAD = new BikeHeadLook();
   private static HumveeEntity bikeHeadVehicle;
   private static int bikeHeadSeat = -1;
   private static long bikeHeadNanos;
   private static boolean bikeMousePending;
   private static float bikeMouseYaw;
   private static float bikeMousePitch;
   private static final Logger LOGGER = LoggerFactory.getLogger(HumveeClient.class);
   private static long refusedLogged;

   private HumveeClient() {
   }

   static KeyMapping engineKey() {
      return ENGINE;
   }

   @SubscribeEvent
   public static void keys(RegisterKeyMappingsEvent e) {
      e.register(ENGINE);
      e.register(REVERSE);
      e.register(PARK);
      e.register(DOORS);
      e.register(RANGE);
      e.register(STUNT);
      e.register(ChaseCamera.VIEW);
      e.register(ControlsHelp.KEY);
      e.register(SeatScreen.KEY);
      e.register(ClientSettingsScreen.MENU_KEY);
   }

   @SubscribeEvent
   public static void renderers(RegisterRenderers e) {
      e.<HumveeEntity>registerEntityRenderer(
         VehicleRegistry.HUMVEE.get(),
         c -> new ForgePhysicsModelRenderer<>(
            c,
            new ResourceLocation("ivf:textures/humvee/humvee_green.png"),
            (vehicle, partial) -> new ForgePhysicsModelRenderer.View(
               assembly(vehicle), VehicleWorld.get(vehicle.level()).rendered(vehicle, partial.floatValue())
            )
         )
      );
      VehicleNetwork.clientReceiver = state -> {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level != null) {
            if (!RidingInterpolationAcceptance.delay(state)) {
               if (mc.level.getEntity(state.entity()) instanceof HumveeEntity vehicle && vehicle.getUUID().equals(state.uuid())) {
                  receive(mc.level, vehicle, state);
               } else {
                  PENDING.put(state.uuid(), state);

                  while (PENDING.size() > 128) {
                     PENDING.remove(PENDING.keySet().iterator().next());
                  }
               }
            }
         }
      };
   }

   private static void receive(Level level, HumveeEntity vehicle, VehicleNetwork.State state) {
      try {
         VehicleWorld.get(level).receive(vehicle, state);
      } catch (RuntimeException var6) {
         long now = System.currentTimeMillis();
         if (now - refusedLogged > 10000L) {
            refusedLogged = now;
            LOGGER.warn("IVF dropped a state of {} (step {}, {} bodies): {}", new Object[]{vehicle, state.step(), state.bodies().size(), var6.toString(), var6});
         }
      }
   }

   static boolean panel(HumveeVariant variant, String mesh) {
      return variant.panels().stream().anyMatch(p -> p.mesh().equals(mesh));
   }

   public static ObjModel body(HumveeVariant variant) {
      return BODY_MODELS.get(variant);
   }

   public static RenderAssembly assembly(HumveeEntity entity) {
      ForgeModelResources resources = ForgeModelResources.get();
      boolean bare = GunScope.clearance(entity) != SightClearance.WHOLE;
      Map<HumveeEntity, HumveeClient.Cached> models = bare ? SIGHTS : MODELS;
      HumveeClient.Cached cached = models.get(entity);
      if (cached != null
         && cached.bare() == bare
         && cached.generation() == resources.generation()
         && cached.broken() == entity.damageState().brokenMask()
         && cached.glass() == entity.damageState().glass().outMask()
         && cached.variant() == entity.variant()
         && cached.livery() == entity.livery()
         && cached.kits() == entity.kitMask()
         && cached.root().equals(entity.rig().car().chassis())) {
         return cached.assembly();
      } else {
         try {
            HumveeRig rig = entity.rig();
            HumveeVariant variant = entity.variant();
            if (bodyGeneration != resources.generation()) {
               BODY_MODELS.clear();
               bodyGeneration = resources.generation();
            }

            ObjModel body = BODY_MODELS.get(variant);
            if (body == null) {
               body = HumveeVariantVisual.model(resources.model(variant.model()), variant);
               BODY_MODELS.put(variant, body);
            }

            String wheelModel = variant.wheelModel();
            ObjModel wheel = wheelModel == null ? null : resources.model(wheelModel);
            RenderAssembly.Material material = new RenderAssembly.Material(variant.texture(entity.livery()), RenderAssembly.Pass.CUTOUT, false, false);
            String paintWheel = VehiclePaints.paint(variant.family(), entity.livery()).map(VehiclePaints.Paint::wheelTexture).orElse(null);
            RenderAssembly.Material wheelMaterial = paintWheel == null
               ? material
               : new RenderAssembly.Material(paintWheel, RenderAssembly.Pass.CUTOUT, false, false);
            ArrayList<RenderAssembly.Binding> bindings = new ArrayList<>();
            if (variant.bike()) {
               bindings.addAll(BikeVisual.bindings(body, rig, material));
            }

            for (ObjModel.Mesh mesh : variant.bike() ? List.<ObjModel.Mesh>of() : body.meshes()) {
               if (mesh.name().startsWith("kit:")) {
                  if (VehicleKit.ofBatch(mesh.name()).map(k -> !bare && (entity.kitMask() & k.bit()) != 0).orElse(false)) {
                     Optional<HumveeRig.Door> door = rig.doors().stream().filter(d -> d.spec().mesh().equals(VehicleKit.batchDoor(mesh.name()))).findFirst();
                     bindings.add(
                        new RenderAssembly.Binding(
                           body,
                           mesh.id(),
                           door.map(HumveeRig.Door::body).orElse(rig.car().chassis()),
                           door.<Vec3>map(d -> d.spec().pivot().multiply(-1.0)).orElse(Vec3.ZERO),
                           Quat.IDENTITY,
                           1.0,
                           material
                        )
                     );
                  }
               } else if (!mesh.name().startsWith("#")) {
                  int pane = GlassVisual.pane(mesh.name());
                  if (pane >= 0) {
                     if (GlassWindows.of(variant).isEmpty() ? !entity.damageState().glassBroken(pane) : !entity.damageState().glass().out(pane)) {
                        bindings.add(new RenderAssembly.Binding(body, mesh.id(), rig.car().chassis(), Vec3.ZERO, Quat.IDENTITY, 1.0, material));
                     }
                  } else if (variant.custom() && mesh.name().startsWith("wheel_") && !panel(variant, mesh.name())) {
                     Optional<WheeledVehicle.Wheel> tire = rig.car()
                        .wheels()
                        .stream()
                        .filter(w -> ("wheel_" + w.definition().id().replace('-', '_')).equals(mesh.name()))
                        .findFirst();
                     if (tire.isPresent()) {
                        bindings.add(new RenderAssembly.Binding(body, mesh.id(), tire.get().body(), Vec3.ZERO, Quat.IDENTITY, 1.0, wheelMaterial));
                     }
                  } else {
                     Optional<HumveeRig.Door> panel = rig.doors().stream().filter(d -> d.spec().mesh().equals(mesh.name())).findFirst();
                     boolean steeringWheel = mesh.name().equals(variant.steeringMesh());
                     HumveeCabinPose.Lever lever = variant.custom() ? null : HumveeCabinVisual.lever(mesh.name());
                     bindings.add(
                        new RenderAssembly.Binding(
                           body,
                           mesh.id(),
                           panel.map(HumveeRig.Door::body).orElse(rig.car().chassis()),
                           panel.<Vec3>map(d -> d.spec().pivot().multiply(-1.0)).orElse(Vec3.ZERO),
                           Quat.IDENTITY,
                           1.0,
                           material,
                           steeringWheel
                              ? HumveeSteeringVisual.animation(rig)
                              : (lever != null ? frame -> DriverPoseClient.gearLever(entity, frame, lever) : null)
                        )
                     );
                  }
               }
            }

            if (wheel != null) {
               for (WheeledVehicle.Wheel tire : rig.car().wheels()) {
                  for (ObjModel.Mesh meshx : wheel.meshes()) {
                     if (meshx.name().equals(variant.wheelMesh(tire.definition().id()))) {
                        bindings.add(
                           new RenderAssembly.Binding(
                              wheel,
                              meshx.id(),
                              tire.body(),
                              Vec3.ZERO,
                              tire.definition().hub().x() < 0.0 ? Quat.axisAngle(Vec3.Y, Math.PI) : Quat.IDENTITY,
                              variant.wheelScale(),
                              wheelMaterial
                           )
                        );
                     }
                  }
               }
            }

            String extraName = variant.extraModel();
            if (extraName != null) {
               ObjModel extra = resources.model(extraName);
               RenderAssembly.Material extraMaterial = new RenderAssembly.Material(variant.extraTexture(), RenderAssembly.Pass.CUTOUT, false, false);

               for (ObjModel.Mesh meshxx : extra.meshes()) {
                  if (!meshxx.name().startsWith("#")) {
                     bindings.add(new RenderAssembly.Binding(extra, meshxx.id(), rig.car().chassis(), Vec3.ZERO, Quat.IDENTITY, 1.0, extraMaterial));
                  }
               }
            }

            if (!bare) {
               for (VehicleKit kit : entity.kits()) {
                  VehicleKit.Part part = kit.fit(entity.kitKey()).map(VehicleKit.Fit::part).orElse(null);
                  if (part != null) {
                     ObjModel kitModel = resources.model(part.model());
                     RenderAssembly.Material kitMaterial = new RenderAssembly.Material(part.texture(entity.livery()), RenderAssembly.Pass.CUTOUT, false, true);

                     for (ObjModel.Mesh meshxxx : kitModel.meshes()) {
                        bindings.add(new RenderAssembly.Binding(kitModel, meshxxx.id(), rig.car().chassis(), part.offset(), Quat.IDENTITY, 1.0, kitMaterial));
                     }
                  }
               }
            }

            MountedWeaponVisual.append(entity, bindings, entity::weaponSnapshot);
            RenderAssembly result = new RenderAssembly(bindings);
            models.put(
               entity,
               new HumveeClient.Cached(
                  resources.generation(),
                  entity.damageState().brokenMask(),
                  entity.damageState().glass().outMask(),
                  variant,
                  entity.livery(),
                  entity.kitMask(),
                  rig.car().chassis(),
                  bare,
                  result
               )
            );
            return result;
         } catch (IOException var22) {
            throw new IllegalStateException("Humvee model resource", var22);
         }
      }
   }

   private record Cached(
      long generation, int broken, int glass, HumveeVariant variant, HumveeLivery livery, int kits, BodyHandle root, boolean bare, RenderAssembly assembly
   ) {
   }

   @EventBusSubscriber(
      modid = "ivf",
      value = {Dist.CLIENT}
   )
   public static final class Events {
      private static int stuntGuard;
      static final double BIKE_CAMERA_ROLL = 0.5;
      private static long gunnerNanos;
      private static final GunLaying.Lay GUNNER_LAY = new GunLaying.Lay();
      public static final float ENCLOSED_SCALE = 0.8F;
      private static final double HIP = 0.75;

      private Events() {
      }

      @SubscribeEvent(
         priority = EventPriority.HIGHEST
      )
      public static void clock(RenderTickEvent e) {
         Minecraft mc = Minecraft.getInstance();
         if (e.phase == Phase.START && !mc.isPaused()) {
            VehicleWorld.beginClientFrameIfPresent(mc.level, e.renderTickTime);
         }
      }

      @SubscribeEvent
      public static void frame(RenderTickEvent e) {
         if (e.phase == Phase.START) {
            RidingInterpolationAcceptance.deliver();
            keysChanged();
         }
      }

      private static void keysChanged() {
         Minecraft mc = Minecraft.getInstance();
         if (HumveeClient.driven != null && mc.screen == null && mc.player != null && !mc.isPaused() && mc.player.getVehicle() == HumveeClient.driven) {
            float throttle = mc.options.keyUp.isDown() ? 1.0F : 0.0F;
            float brake = mc.options.keyDown.isDown() ? 1.0F : 0.0F;
            float steering = (mc.options.keyLeft.isDown() ? 1 : 0) - (mc.options.keyRight.isDown() ? 1 : 0);
            boolean stunt = HumveeClient.STUNT.isDown();
            if (throttle != HumveeClient.sentThrottle
               || brake != HumveeClient.sentBrake
               || steering != HumveeClient.sentSteering
               || stunt != HumveeClient.sentStunt) {
               send(throttle, brake, steering, stunt, false, false, false);
            }
         }
      }

      private static void send(float throttle, float brake, float steering, boolean stunt, boolean engine, boolean reverse, boolean range) {
         HumveeClient.sentThrottle = throttle;
         HumveeClient.sentBrake = brake;
         HumveeClient.sentSteering = steering;
         HumveeClient.sentStunt = stunt;
         VehicleNetwork.CHANNEL
            .sendToServer(
               new VehicleNetwork.Controls(
                  HumveeClient.driven.getId(),
                  HumveeClient.sequence++,
                  throttle,
                  brake,
                  steering,
                  HumveeClient.parked,
                  engine,
                  reverse,
                  range,
                  stunt,
                  HumveeClient.driven.gearbox()
               )
            );
      }

      @SubscribeEvent
      public static void tick(ClientTickEvent e) {
         Minecraft mc = Minecraft.getInstance();
         HumveeEntity.renderingRider = null;
         HumveeEntity.renderingStanding = null;
         if (e.phase == Phase.START) {
            if (mc.level != null && !mc.isPaused()) {
               VehicleWorld.beginClientTickIfPresent(mc.level);
            }

            if (mc.screen == null
               && mc.player != null
               && mc.player.getVehicle() instanceof HumveeEntity h
               && h.seat(mc.player) == 0
               && HumveeClient.RANGE.getKey().equals(mc.options.keyAdvancements.getKey())) {
               while (mc.options.keyAdvancements.consumeClick()) {
               }
            }

            stuntKeyGuard(mc, mc.player != null && mc.player.getVehicle() instanceof HumveeEntity h && h.seat(mc.player) >= 0);
         } else {
            if (HumveeClient.clientLevel != mc.level) {
               HumveeClient.clientLevel = mc.level;
               HumveeClient.driven = null;
               HumveeClient.crewVehicle = null;
               HumveeClient.lockedYaw = 0.0F;
               HumveeClient.lookPitchPrev = 0.0F;
               HumveeClient.lookYawPrev = 0.0F;
               HumveeClient.lookPitch = 0.0F;
               HumveeClient.lookYaw = 0.0F;
               HumveeClient.PENDING.clear();
               HumveeClient.MODELS.clear();
               HumveeClient.SIGHTS.clear();
               HumveeClient.BODY_MODELS.clear();
            }

            if (mc.level != null) {
               HumveeClient.MODELS.keySet().removeIf(vehicle -> vehicle.level() != mc.level || vehicle.isRemoved());
               HumveeClient.SIGHTS.keySet().removeIf(vehicle -> vehicle.level() != mc.level || vehicle.isRemoved());
               Iterator<Entry<UUID, VehicleNetwork.State>> it = HumveeClient.PENDING.entrySet().iterator();

               while (it.hasNext()) {
                  VehicleNetwork.State state = it.next().getValue();
                  if (mc.level.getEntity(state.entity()) instanceof HumveeEntity vehicle && vehicle.getUUID().equals(state.uuid())) {
                     it.remove();
                     HumveeClient.receive(mc.level, vehicle, state);
                  }
               }

               VehicleWorld.tickIfPresent(mc.level);
               HumveeEntity riding = mc.player != null && mc.player.getVehicle() instanceof HumveeEntity h && h.seat(mc.player) >= 0 ? h : null;
               if (riding != null && riding.isGunner(mc.player) && !GradClient.cabView(riding)) {
                  HumveeClient.crewVehicle = null;
                  HumveeClient.bikeHeadVehicle = null;
                  HumveeClient.bikeMousePending = false;
               } else if (riding != null) {
                  constrainBikeLook(mc.player);
                  float vehicleYaw = riding.getYRot();
                  HumveeClient.lookYawPrev = HumveeClient.lookYaw;
                  HumveeClient.lookPitchPrev = HumveeClient.lookPitch;
                  int crewSeatNow = riding.seat(mc.player);
                  if (HumveeClient.crewVehicle != riding) {
                     HumveeClient.crewVehicle = riding;
                     HumveeClient.crewSeat = crewSeatNow;
                     HumveeClient.lookYaw = HumveeClient.lookYawPrev = Mth.wrapDegrees(mc.player.getYRot() - vehicleYaw);
                     HumveeClient.lookPitch = HumveeClient.lookPitchPrev = mc.player.getXRot();
                     faceSeat(riding, crewSeatNow);
                  } else {
                     HumveeClient.lookYaw = Mth.wrapDegrees(HumveeClient.lookYaw + Mth.wrapDegrees(mc.player.getYRot() - HumveeClient.lockedYaw));
                     HumveeClient.lookPitch = mc.player.getXRot();
                     if (HumveeClient.crewSeat != crewSeatNow) {
                        HumveeClient.crewSeat = crewSeatNow;
                        faceSeat(riding, crewSeatNow);
                     }
                  }

                  float yaw = Mth.wrapDegrees(vehicleYaw + HumveeClient.lookYaw);
                  mc.player.yRotO = Mth.wrapDegrees(riding.yRotO + HumveeClient.lookYawPrev);
                  mc.player.yHeadRotO = mc.player.yRotO;
                  mc.player.setYRot(yaw);
                  mc.player.setYHeadRot(yaw);
                  HumveeClient.lockedYaw = yaw;
               } else {
                  HumveeClient.crewVehicle = null;
                  HumveeClient.bikeHeadVehicle = null;
                  HumveeClient.bikeMousePending = false;
               }

               WeaponAimClient.tick();
               boolean doors = false;

               while (HumveeClient.DOORS.consumeClick()) {
                  doors = true;
               }

               if (doors && riding != null && mc.screen == null) {
                  VehicleNetwork.CHANNEL.sendToServer(new VehicleNetwork.Doors(riding.getId()));
               }

               HumveeEntity current = mc.player != null && mc.player.getVehicle() instanceof HumveeEntity hx && hx.seat(mc.player) == 0 ? hx : null;
               boolean engine = false;
               boolean reverse = false;
               boolean range = false;

               while (HumveeClient.ENGINE.consumeClick()) {
                  engine = !engine;
               }

               while (HumveeClient.REVERSE.consumeClick()) {
                  reverse = !reverse;
               }

               while (HumveeClient.RANGE.consumeClick()) {
                  range = !range;
               }

               boolean parking = false;

               while (HumveeClient.PARK.consumeClick()) {
                  parking = !parking;
               }

               if (current != HumveeClient.driven) {
                  HumveeClient.driven = current;
                  HumveeClient.parked = current != null && current.telemetry != null && current.telemetry.parking();
               }

               if (current != null && mc.screen == null) {
                  if (parking) {
                     HumveeClient.parked = !HumveeClient.parked;
                  }

                  if (reverse || range) {
                     current.predictToggles(reverse, range);
                  }

                  float throttle = mc.options.keyUp.isDown() ? 1.0F : 0.0F;
                  float brake = mc.options.keyDown.isDown() ? 1.0F : 0.0F;
                  float steering = (mc.options.keyLeft.isDown() ? 1 : 0) - (mc.options.keyRight.isDown() ? 1 : 0);
                  boolean stunt = HumveeClient.STUNT.isDown();
                  send(throttle, brake, steering, stunt, engine, reverse, range);
               }
            }
         }
      }

      private static void stuntKeyGuard(Minecraft mc, boolean riding) {
         if (riding) {
            stuntGuard = 20;
         } else {
            if (stuntGuard <= 0) {
               return;
            }

            stuntGuard--;
         }

         if (mc.player != null && mc.screen == null) {
            Key stunt = HumveeClient.STUNT.getKey();
            boolean stunting = mc.player.getVehicle() instanceof HumveeEntity b && b.variant().bike() && Math.abs(b.rig().speed()) > 1.5;

            for (KeyMapping m : mc.options.keyMappings) {
               if (m != HumveeClient.STUNT
                  && (m != mc.options.keySprint || !(Boolean)mc.options.toggleSprint().get())
                  && (m != mc.options.keyShift || stunting && !(Boolean)mc.options.toggleCrouch().get())
                  && m.getKey().equals(stunt)
                  && !m.getCategory().startsWith("key.categories.ivf")) {
                  while (m.consumeClick()) {
                  }

                  if (m.isDown()) {
                     m.setDown(false);
                  }
               }
            }
         }
      }

      @SubscribeEvent
      public static void overlay(net.minecraftforge.client.event.RenderGuiEvent.Post e) {
         DriverDashboard.render(e.getGuiGraphics());
      }

      private static boolean bikeHead(Entity player) {
         Minecraft mc = Minecraft.getInstance();
         return player == mc.player && mc.options.getCameraType().isFirstPerson() && player.getVehicle() instanceof HumveeEntity h && h.variant().bike();
      }

      private static float bikeYaw(Entity player, HumveeEntity h) {
         return HumveeClient.crewVehicle == h
            ? HumveeClient.lookYaw + Mth.wrapDegrees(player.getYRot() - HumveeClient.lockedYaw)
            : Mth.wrapDegrees(player.getYRot() - h.getYRot());
      }

      public static void bikeMouseTurn(Entity player, double yaw, double pitch) {
         if (bikeHead(player)) {
            HumveeEntity h = (HumveeEntity)player.getVehicle();
            HumveeClient.bikeMouseYaw = (float)BikeHeadLook.limitYaw(bikeYaw(player, h) + yaw * 0.15);
            HumveeClient.bikeMousePitch = (float)BikeHeadLook.limitPitch(player.getXRot() + pitch * 0.15);
            HumveeClient.bikeMousePending = true;
         }
      }

      public static void constrainBikeLook(Entity player) {
         if (!bikeHead(player)) {
            HumveeClient.bikeMousePending = false;
         } else {
            HumveeEntity h = (HumveeEntity)player.getVehicle();
            float yaw = (float)BikeHeadLook.limitYaw(HumveeClient.bikeMousePending ? HumveeClient.bikeMouseYaw : bikeYaw(player, h));
            float pitch = (float)BikeHeadLook.limitPitch(HumveeClient.bikeMousePending ? HumveeClient.bikeMousePitch : player.getXRot());
            HumveeClient.bikeMousePending = false;
            player.setYRot(Mth.wrapDegrees(HumveeClient.crewVehicle == h ? HumveeClient.lockedYaw + yaw - HumveeClient.lookYaw : h.getYRot() + yaw));
            player.setYHeadRot(player.getYRot());
            player.setXRot(pitch);
            player.xRotO = (float)BikeHeadLook.limitPitch(player.xRotO);
         }
      }

      public static BikeHeadLook.Angles bikeView() {
         return HumveeClient.BIKE_HEAD.sample();
      }

      private static BikeHeadLook.Angles bikeView(HumveeEntity h, float yaw, float pitch) {
         long now = Util.getNanos();
         int seat = h.seat(Minecraft.getInstance().player);
         if (HumveeClient.bikeHeadVehicle != h || HumveeClient.bikeHeadSeat != seat) {
            HumveeClient.bikeHeadVehicle = h;
            HumveeClient.bikeHeadSeat = seat;
            HumveeClient.BIKE_HEAD.reset(yaw, pitch);
            HumveeClient.bikeHeadNanos = now;
         }

         double dt = Minecraft.getInstance().isPaused() ? 0.0 : Math.max(0.0, Math.min(0.1, (now - HumveeClient.bikeHeadNanos) * 1.0E-9));
         HumveeClient.bikeHeadNanos = now;
         return HumveeClient.BIKE_HEAD.update(yaw, pitch, dt);
      }

      private static double rollOf(Quat view) {
         Vec3 forward = view.rotate(Vec3.Z);
         Vec3 up = view.rotate(Vec3.Y);
         double yaw = Math.atan2(-forward.x(), forward.z());
         double p = Math.asin(Math.max(-1.0, Math.min(1.0, -forward.y())));
         Vec3 right = new Vec3(Math.cos(yaw), 0.0, Math.sin(yaw));
         return Math.atan2(-up.dot(right), up.y() * Math.cos(p) - (up.x() * Math.sin(yaw) - up.z() * Math.cos(yaw)) * Math.sin(p));
      }

      static Quat relaxRoll(Quat view, double keep) {
         double roll = rollOf(view);
         double undo = (1.0 - keep) * roll;
         Quat a = view.multiply(Quat.axisAngle(Vec3.Z, undo));
         Quat b = view.multiply(Quat.axisAngle(Vec3.Z, -undo));
         return Math.abs(rollOf(a)) <= Math.abs(rollOf(b)) ? a : b;
      }

      @SubscribeEvent
      public static void camera(ComputeCameraAngles e) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.player != null && mc.player.getVehicle() instanceof HumveeEntity h && h.seat(mc.player) >= 0 && h.poseBuffer.ready()) {
            BodyState root = VehicleWorld.get(mc.level).rendered(h, e.getPartialTick()).snapshot().bodies().get(h.rig().car().chassis().id());
            boolean cab = h.isGunner(mc.player) && GradClient.cabView(h);
            if (h.isGunner(mc.player) && !cab) {
               gunnerCamera(e, mc, h, root);
            } else {
               if (cab) {
                  WeaponAimClient.frame(h, root);
               }

               float yawOff = Mth.wrapDegrees(HumveeClient.lookYaw + Mth.wrapDegrees(mc.player.getYRot() - HumveeClient.lockedYaw));
               float pitchOff = mc.player.getXRot();
               if (h.variant().bike() && !e.getCamera().isDetached()) {
                  BikeHeadLook.Angles head = bikeView(h, yawOff, pitchOff);
                  yawOff = (float)head.yaw();
                  pitchOff = (float)BikeRiderPose.viewPitch(head.pitch());
               } else {
                  HumveeClient.bikeHeadVehicle = null;
               }

               Quat view = root.rotation().multiply(Quat.axisAngle(Vec3.Y, Math.toRadians(-yawOff))).multiply(Quat.axisAngle(Vec3.X, Math.toRadians(pitchOff)));
               if (h.isGunner(mc.player) && !cab && !e.getCamera().isDetached()) {
                  HumveeTurretAim.Angles gun = WeaponAimClient.sample(h);
                  view = root.rotation().multiply(HumveeWeaponSystem.aimRotation(gun.yaw(), gun.elevation()));
               }

               HumveeTurretAim.Angles gunState = WeaponAimClient.sample(h);
               Quat recoilFrame = root.rotation().multiply(HumveeWeaponSystem.aimRotation(gunState.yaw(), gunState.elevation()));
               HumveeRecoil.Pose recoil = WeaponRecoilClient.camera(h, e.getCamera().isDetached());
               view = recoilFrame.multiply(recoil.rotation()).multiply(recoilFrame.conjugate()).multiply(view);
               ChaseCamera.Frame chase = e.getCamera().isDetached() && !mc.options.getCameraType().isMirrored() ? ChaseCamera.update(h, root, yawOff, pitchOff) : null;
               if (chase != null) {
                  view = chase.view();
               }

               Vec3 viewForward = view.rotate(Vec3.Z);
               if (e.getCamera().isDetached() && mc.options.getCameraType().isMirrored()) {
                  view = view.multiply(Quat.axisAngle(Vec3.Y, Math.PI));
               }

               if (h.variant().bike() && chase == null) {
                  view = relaxRoll(view, 0.5);
               }

               Vec3 forward = view.rotate(Vec3.Z);
               Vec3 up = view.rotate(Vec3.Y);
               double yaw = Math.atan2(-forward.x(), forward.z());
               double p = Math.asin(Math.max(-1.0, Math.min(1.0, -forward.y())));
               Vec3 right = new Vec3(Math.cos(yaw), 0.0, Math.sin(yaw));
               double roll = Math.atan2(-up.dot(right), up.y() * Math.cos(p) - (up.x() * Math.sin(yaw) - up.z() * Math.cos(yaw)) * Math.sin(p));
               e.setYaw((float)Math.toDegrees(yaw));
               e.setPitch((float)Math.toDegrees(p));
               e.setRoll((float)Math.toDegrees(roll));
               Camera camera = e.getCamera();
               camera.rotation().set((float)view.x(), (float)view.y(), (float)view.z(), (float)view.w());
               camera.getLookVector().set((float)forward.x(), (float)forward.y(), (float)forward.z());
               camera.getUpVector().set((float)up.x(), (float)up.y(), (float)up.z());
               Vec3 left = view.rotate(Vec3.X);
               camera.getLeftVector().set((float)left.x(), (float)left.y(), (float)left.z());
               Vec3 anchor = root.worldPoint(
                  h.seatAnchor(h.seat(mc.player))
                     .add(h.variant().eyeOffset(h.seat(mc.player), mc.player.getEyeHeight()))
                     .add(e.getCamera().isDetached() ? Vec3.ZERO : h.variant().eyeShift(h.seat(mc.player)))
               );
               if (h.variant().bike() && !e.getCamera().isDetached()) {
                  anchor = root.worldPoint(
                     h.seatAnchor(h.seat(mc.player)).add(h.seat(mc.player) == 0 ? BikeRiderPose.eyeOffset() : BikePassengerPose.eyeOffset())
                  );
               }

               if (h.isGunner(mc.player) && !cab && !e.getCamera().isDetached()) {
                  HumveeTurretAim.Angles gun = WeaponAimClient.sample(h);
                  anchor = root.worldPoint(h.weaponSystem().sightPosition(h.variant().weaponMount(), gun.yaw(), gun.elevation()));
               }

               Vec3 shaken = anchor.add(recoilFrame.rotate(recoil.translation()));
               if (shaken.subtract(anchor).lengthSquared() > 1.0E-12) {
                  BlockHitResult recoilHit = mc.level
                     .clip(
                        new ClipContext(
                           new net.minecraft.world.phys.Vec3(anchor.x(), anchor.y(), anchor.z()),
                           new net.minecraft.world.phys.Vec3(shaken.x(), shaken.y(), shaken.z()),
                           Block.COLLIDER,
                           Fluid.NONE,
                           mc.player
                        )
                     );
                  net.minecraft.world.phys.Vec3 recoilPoint = recoilHit.getLocation();
                  anchor = new Vec3(recoilPoint.x, recoilPoint.y, recoilPoint.z);
               }

               if (chase != null) {
                  anchor = chase.pivot();
               }

               if (e.getCamera().isDetached()) {
                  Vec3 delta = viewForward.multiply(
                     mc.options.getCameraType().isMirrored() ? 4.0 * ChaseCamera.zoom() : -(chase != null ? chase.distance() : 4.0 * ChaseCamera.zoom())
                  );
                  BlockHitResult hit = mc.level
                     .clip(
                        new ClipContext(
                           new net.minecraft.world.phys.Vec3(anchor.x(), anchor.y(), anchor.z()),
                           new net.minecraft.world.phys.Vec3(anchor.x() + delta.x(), anchor.y() + delta.y(), anchor.z() + delta.z()),
                           Block.COLLIDER,
                           Fluid.NONE,
                           mc.player
                        )
                     );
                  net.minecraft.world.phys.Vec3 v = hit.getLocation();
                  anchor = new Vec3(v.x, v.y, v.z).subtract(delta.normalized().multiply(0.1));
               }

               ((CameraPositionAccess)e.getCamera()).ivfPosition(anchor.x(), anchor.y(), anchor.z());
            }
         }
      }

      private static void gunnerCamera(ComputeCameraAngles e, Minecraft mc, HumveeEntity h, BodyState root) {
         HumveeWeaponSystem system = h.weaponSystem();
         HumveeWeaponSystem.Spec spec = system.spec(system.installed());
         Vec3 mount = h.variant().weaponMount();
         Camera camera = e.getCamera();
         boolean detached = camera.isDetached();
         boolean mirrored = detached && mc.options.getCameraType().isMirrored();
         long now = System.nanoTime();
         double dt = gunnerNanos == 0L ? 0.0 : Math.min(0.1, (now - gunnerNanos) / 1.0E9);
         gunnerNanos = now;
         boolean grad = GradClient.launcher(h);
         double lowest = grad ? -30.0 : spec.minElevation();
         VehicleAim.mount(h, root.rotation(), lowest, spec.maxElevation());
         if (!detached && !mc.isPaused()) {
            VehicleAim.ease(mc.player, dt);
         }

         float partial = (float)e.getPartialTick();
         float yaw = VehicleAim.lookYaw(mc.player, partial);
         float pitch = VehicleAim.lookPitch(mc.player, partial);
         Quat look = VehicleAim.view(yaw, pitch);
         Vec3 forward = look.rotate(Vec3.Z);
         GunLaying.Lay lay = VehicleAim.local(root.rotation(), yaw, pitch, GUNNER_LAY);
         float eyeYaw = (float)lay.yaw;
         float eyeElevation = (float)Math.max((double)spec.minElevation(), Math.min((double)spec.maxElevation(), lay.elevation));
         Vec3 sight = root.worldPoint(system.sightPosition(mount, eyeYaw, eyeElevation));
         Vec3 irons = IronSights.eye(h.variant().armamentModel());
         double lean = irons != null && !detached ? IronSights.lean(GunScope.overIronSights(h)) : 0.0;
         if (lean > 0.0) {
            sight = sight.add(root.worldPoint(HumveeWeaponSystem.sightPoint(mount, spec, irons, eyeYaw, eyeElevation)).subtract(sight).multiply(lean));
         }

         HumveeTurretAim.Angles gun = WeaponAimClient.sample(h);
         Quat recoilFrame = root.rotation().multiply(HumveeWeaponSystem.aimRotation(gun.yaw(), gun.elevation()));
         HumveeRecoil.Pose recoil = WeaponRecoilClient.camera(h, detached);
         Quat view = recoilFrame.multiply(recoil.rotation()).multiply(recoilFrame.conjugate()).multiply(look);
         Vec3 rayOrigin = sight;
         double skip = 0.0;
         Vec3 anchor;
         if (!detached) {
            anchor = sight;
            Vec3 shaken = sight.add(recoilFrame.rotate(recoil.translation()));
            if (shaken.subtract(sight).lengthSquared() > 1.0E-12) {
               BlockHitResult hit = mc.level
                  .clip(
                     new ClipContext(
                        new net.minecraft.world.phys.Vec3(sight.x(), sight.y(), sight.z()),
                        new net.minecraft.world.phys.Vec3(shaken.x(), shaken.y(), shaken.z()),
                        Block.COLLIDER,
                        Fluid.NONE,
                        mc.player
                     )
                  );
               net.minecraft.world.phys.Vec3 point = hit.getLocation();
               anchor = new Vec3(point.x, point.y, point.z);
            }
         } else {
            Vec3 pivot;
            Vec3 delta;
            if (mirrored) {
               pivot = sight;
               delta = forward.multiply(4.0 * ChaseCamera.zoom());
               view = view.multiply(Quat.axisAngle(Vec3.Y, Math.PI));
            } else {
               ChaseCamera.Frame chase = ChaseCamera.gunner(h, root, look);
               pivot = chase.pivot();
               delta = forward.multiply(-chase.distance());
            }

            BlockHitResult hit = mc.level
               .clip(
                  new ClipContext(
                     new net.minecraft.world.phys.Vec3(pivot.x(), pivot.y(), pivot.z()),
                     new net.minecraft.world.phys.Vec3(pivot.x() + delta.x(), pivot.y() + delta.y(), pivot.z() + delta.z()),
                     Block.COLLIDER,
                     Fluid.NONE,
                     mc.player
                  )
               );
            net.minecraft.world.phys.Vec3 v = hit.getLocation();
            anchor = new Vec3(v.x, v.y, v.z).subtract(delta.normalized().multiply(0.1));
            if (!mirrored) {
               rayOrigin = anchor;
               skip = Math.max(0.0, pivot.subtract(anchor).dot(forward));
            }
         }

         Vec3 viewForward = view.rotate(Vec3.Z);
         Vec3 up = view.rotate(Vec3.Y);
         double viewYaw = Math.atan2(-viewForward.x(), viewForward.z());
         double p = Math.asin(Math.max(-1.0, Math.min(1.0, -viewForward.y())));
         Vec3 right = new Vec3(Math.cos(viewYaw), 0.0, Math.sin(viewYaw));
         double roll = Math.atan2(-up.dot(right), up.y() * Math.cos(p) - (up.x() * Math.sin(viewYaw) - up.z() * Math.cos(viewYaw)) * Math.sin(p));
         e.setYaw((float)Math.toDegrees(viewYaw));
         e.setPitch((float)Math.toDegrees(p));
         e.setRoll((float)Math.toDegrees(roll));
         camera.rotation().set((float)view.x(), (float)view.y(), (float)view.z(), (float)view.w());
         camera.getLookVector().set((float)viewForward.x(), (float)viewForward.y(), (float)viewForward.z());
         camera.getUpVector().set((float)up.x(), (float)up.y(), (float)up.z());
         Vec3 left = view.rotate(Vec3.X);
         camera.getLeftVector().set((float)left.x(), (float)left.y(), (float)left.z());
         ((CameraPositionAccess)camera).ivfPosition(anchor.x(), anchor.y(), anchor.z());
         GunSight.aim(mc.level, h, rayOrigin.x(), rayOrigin.y(), rayOrigin.z(), forward.x(), forward.y(), forward.z(), skip);
         if (GradClient.launcher(h)) {
            GradClient.unseen(root.worldPoint(mount), forward);
         }

         WeaponAimClient.frame(h, root);
      }

      private static void faceSeat(HumveeEntity vehicle, int seat) {
         double facing = vehicle.variant().seatFacing(seat);
         if (!Double.isNaN(facing)) {
            HumveeClient.lookYaw = HumveeClient.lookYawPrev = Mth.wrapDegrees((float)facing);
         }
      }

      public static Vec3 riderOrigin(HumveeEntity h, Entity person, double partial) {
         int seat = h.seat(person);
         if (seat >= 0 && seat < h.variant().seats().size() && h.poseBuffer.ready()) {
            BoardingClient.Place climbing = BoardingClient.place(person, partial);
            if (climbing != null) {
               return climbing.origin();
            } else {
               BodyState root = VehicleWorld.get(h.level()).rendered(h, partial).snapshot().bodies().get(h.rig().car().chassis().id());
               return root.worldPoint(h.seatAnchor(seat).add(h.variant().riderOffset(seat)));
            }
         } else {
            return null;
         }
      }

      @SubscribeEvent(
         priority = EventPriority.LOWEST
      )
      public static void passenger(Pre<?, ?> e) {
         HumveeEntity.renderingRider = e.getEntity().getVehicle() instanceof HumveeEntity || e.getEntity().getVehicle() instanceof ru.front.field.CometRig ? e.getEntity() : null;
         HumveeEntity.renderingStanding = !(
               e.getEntity().getVehicle() instanceof HumveeEntity v
                  && (
                     BoardingClient.waiting(e.getEntity()) != null
                        || v.seat(e.getEntity()) >= 0 && (v.variant().standingSeat(v.seat(e.getEntity())) || BoardingClient.climbs(e.getEntity()))
                  )
            )
            ? null
            : e.getEntity();
         if(e.getEntity().getVehicle() instanceof ru.front.field.CometRig c && c.chassis!=null && c.seat(e.getEntity())>=0){
            HumveeEntity.renderingStanding=BoardingClient.climbs(e.getEntity())?e.getEntity():null;
            ru.front.field.client.CometCabin.pre(c,e.getEntity(),e.getPoseStack(),e.getPartialTick());
         } else if (e.getEntity().getVehicle() instanceof HumveeEntity h && h.seat(e.getEntity()) >= 0 && h.poseBuffer.ready()) {
            BodyState root = VehicleWorld.get(h.level()).rendered(h, e.getPartialTick()).snapshot().bodies().get(h.rig().car().chassis().id());
            Vec3 forward = root.rotation().rotate(Vec3.Z);
            Quat yaw = Quat.axisAngle(Vec3.Y, Math.atan2(forward.x(), forward.z()));
            Quat tilt = root.rotation().multiply(yaw.conjugate());
            PoseStack stack = e.getPoseStack();
            stack.pushPose();
            LivingEntity person = e.getEntity();
            double alpha = e.getPartialTick();
            Vec3 actual = riderOrigin(h, person, alpha);
            Vec3 interpolated = new Vec3(
               person.xOld + (person.getX() - person.xOld) * alpha,
               person.yOld + (person.getY() - person.yOld) * alpha,
               person.zOld + (person.getZ() - person.zOld) * alpha
            );
            Vec3 correction = actual.subtract(interpolated);
            stack.translate(correction.x(), correction.y(), correction.z());
            BoardingClient.Place climbing = BoardingClient.place(person, alpha);
            if (climbing != null) {
               tilt = climbing.tilt();
               float s = (float)climbing.scale();
               stack.mulPose(new Quaternionf((float)tilt.x(), (float)tilt.y(), (float)tilt.z(), (float)tilt.w()));
               stack.scale(s, s, s);
            } else {
               stack.mulPose(new Quaternionf((float)tilt.x(), (float)tilt.y(), (float)tilt.z(), (float)tilt.w()));
               if (h.variant().enclosedSeat(h.seat(person))
                  && (person != Minecraft.getInstance().player || !Minecraft.getInstance().options.getCameraType().isFirstPerson())) {
                  stack.translate(0.0, 0.75, 0.0);
                  stack.scale(0.8F, 0.8F, 0.8F);
                  stack.translate(0.0, -0.75, 0.0);
               }
            }
         }
      }

      @SubscribeEvent(
         priority = EventPriority.LOWEST
      )
      public static void passengerPost(Post<?, ?> e) {
         HumveeEntity.renderingRider = null;
         HumveeEntity.renderingStanding = null;
         if(e.getEntity().getVehicle() instanceof ru.front.field.CometRig c && c.chassis!=null && c.seat(e.getEntity())>=0){
            e.getPoseStack().popPose();
         } else if (e.getEntity().getVehicle() instanceof HumveeEntity h && h.seat(e.getEntity()) >= 0 && h.poseBuffer.ready()) {
            e.getPoseStack().popPose();
         }
      }

      static {
         VehicleWorld.framePartial = () -> {
            Minecraft mc = Minecraft.getInstance();
            return mc.isPaused() ? Double.NaN : mc.getFrameTime();
         };
         VehicleWorld.localDriverInput = vehicle -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null && mc.player.getVehicle() == vehicle && vehicle.seat(mc.player) == 0 && mc.screen == null) {
               float throttle = mc.options.keyUp.isDown() ? 1.0F : 0.0F;
               float brake = mc.options.keyDown.isDown() ? 1.0F : 0.0F;
               float steering = (mc.options.keyLeft.isDown() ? 1 : 0) - (mc.options.keyRight.isDown() ? 1 : 0);
               return new HumveeRig.Input(throttle, brake, steering, HumveeClient.parked, HumveeClient.STUNT.isDown());
            } else {
               return null;
            }
         };
         VehicleNetwork.kickReceiver = packet -> {
            Minecraft mc = Minecraft.getInstance();
            Entity h = mc.level == null ? null : mc.level.getEntity(packet.entity());
            if (h != null) {
               VehicleWorld w = VehicleWorld.find(mc.level);
               if (w != null) {
                  w.kick(h, packet);
               }
            }
         };
         VehicleNetwork.authorityReceiver = packet -> {
            Minecraft mc = Minecraft.getInstance();
            Entity h = mc.level == null ? null : mc.level.getEntity(packet.entity());
            if (h != null) {
               VehicleWorld w = VehicleWorld.find(mc.level);
               if (w != null) {
                  w.authority(h, packet);
               }
            }
         };
      }
   }
}
