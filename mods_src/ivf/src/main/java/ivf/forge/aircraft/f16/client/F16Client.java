package ivf.forge.aircraft.f16.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Key;
import com.mojang.blaze3d.platform.InputConstants.Type;
import com.mojang.blaze3d.vertex.PoseStack;
import ivf.aircraft.f16.F110;
import ivf.aircraft.f16.F16Controls;
import ivf.aircraft.f16.F16Definition;
import ivf.aircraft.f16.F16Points;
import ivf.aircraft.frame.ArcadeFlight;
import ivf.aircraft.frame.MouseAim;
import ivf.aircraft.frame.MouseStickTuning;
import ivf.forge.IvfClientConfig;
import ivf.forge.aircraft.f16.F16Assembly;
import ivf.forge.aircraft.f16.F16Entity;
import ivf.forge.aircraft.f16.F16Network;
import ivf.forge.aircraft.f16.F16Registry;
import ivf.forge.aircraft.frame.client.AircraftClient;
import ivf.forge.aircraft.frame.client.AircraftGForce;
import ivf.forge.aircraft.frame.client.AircraftWarningClient;
import ivf.forge.aircraft.frame.client.CockpitKeyGuard;
import ivf.forge.aircraft.frame.client.CollimatorHud;
import ivf.forge.aircraft.frame.client.CollimatorZoom;
import ivf.forge.aircraft.frame.client.MouseAimClient;
import ivf.forge.aircraft.preflight.PreflightNetwork;
import ivf.forge.client.Bmp2Client;
import ivf.forge.client.ChaseMath;
import ivf.forge.client.ForgePhysicsModelRenderer;
import ivf.forge.client.SeatKeyMapping;
import ivf.forge.mixin.CameraPositionAccess;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.StickResponse;
import ivf.humvee.bike.BikeHeadLook;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.render.scene.RenderAssembly;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.client.Camera;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.EntityRenderersEvent.RegisterRenderers;
import net.minecraftforge.client.event.RenderLivingEvent.Pre;
import net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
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
public final class F16Client {
   private static final String CATEGORY = "key.categories.ivf_f16";
   static final KeyMapping STICK_FORWARD = key("stick_forward", 265);
   static final KeyMapping STICK_BACK = key("stick_back", 264);
   static final KeyMapping STICK_LEFT = key("stick_left", 263);
   static final KeyMapping STICK_RIGHT = key("stick_right", 262);
   static final KeyMapping PEDAL_LEFT = key("pedal_left", 65);
   static final KeyMapping PEDAL_RIGHT = key("pedal_right", 68);
   static final KeyMapping THROTTLE_UP = key("throttle_up", 87);
   static final KeyMapping THROTTLE_DOWN = key("throttle_down", 83);
   static final KeyMapping ENGINE = key("engine", 70);
   static final KeyMapping SPEEDBRAKE = key("speedbrake", 88);
   static final KeyMapping GEAR = key("gear", 78);
   static final KeyMapping BRAKES = key("brakes", 259);
   static final KeyMapping NWS = key("nws", 74);
   static final KeyMapping ALT_FLAPS = key("alt_flaps", 89);
   static final KeyMapping TRIM_DOWN = key("trim_down", 91);
   static final KeyMapping TRIM_UP = key("trim_up", 93);
   static final KeyMapping TRIM_LEFT = key("trim_left", 44);
   static final KeyMapping TRIM_RIGHT = key("trim_right", 46);
   static final KeyMapping MOUSE_STICK = key("mouse_stick", 77);
   static final KeyMapping EJECT = key("eject", 69);
   static final KeyMapping FREE_LOOK = key("free_look", 342);
   private static final List<KeyMapping> KEYS = List.of(
      STICK_FORWARD,
      STICK_BACK,
      STICK_LEFT,
      STICK_RIGHT,
      PEDAL_LEFT,
      PEDAL_RIGHT,
      THROTTLE_UP,
      THROTTLE_DOWN,
      ENGINE,
      SPEEDBRAKE,
      GEAR,
      BRAKES,
      NWS,
      ALT_FLAPS,
      TRIM_DOWN,
      TRIM_UP,
      TRIM_LEFT,
      TRIM_RIGHT,
      MOUSE_STICK,
      EJECT,
      FREE_LOOK
   );
   private static final float STICK_RATE = 2.5F;
   private static final float CENTRE_RATE = 4.0F;
   private static final float THROTTLE_RATE = 0.5F;
   private static final float AFTERBURNER_RATE = 0.8F;
   private static final float TRIM_RATE = 0.25F;
   static final int EJECT_HOLD = 10;
   private static final double FRAME_STEP = 0.012;
   private static final double MOUSE_GAIN = 0.0022222222222222222;
   private static final double MOUSE_EXPO = 0.5;
   private static final double MOUSE_SMOOTH = 0.05;
   private static volatile MouseStickTuning tuning = MouseStickTuning.DEFAULT;
   private static volatile double virtualPitch;
   private static volatile double virtualRoll;
   static float stickPitch;
   static float stickRoll;
   static float pedals;
   static float throttle;
   static float afterburner;
   static float pitchTrim;
   static float rollTrim;
   static float brakes;
   static boolean speedbrake;
   static boolean gearDown = true;
   static boolean nws;
   static boolean altFlaps;
   static boolean mouseStick;
   private static boolean detentArmed;
   static boolean engineToggle;
   static boolean eject;
   static boolean engineOn;
   private static int ejectHeld;
   private static long sequence;
   private static long stepNanos;
   private static long clientTicks;
   private static long engineAt;
   private static F16Entity active;
   private static F16Controls predicted;
   static float lookYaw;
   static float lookPitch;
   private static float lastYaw;
   private static float lastPitch;
   private static boolean slowed;
   private static final BikeHeadLook HEAD = new BikeHeadLook(BikeHeadLook.Limits.SU25_PILOT, 0.04);
   private static F16Entity headOf;
   private static long headNanos;
   private static F16Client.Sent sent;
   static final MouseAimClient.Aim AIM = new MouseAimClient.Aim(MouseAim.F16);
   private static float aimPedals;
   private static final Map<KeyMapping, Boolean> WAS_DOWN = new HashMap<>();
   private static long quickAt = -1000L;
   private static final Map<UUID, F16Network.State> PENDING = new LinkedHashMap<>();
   private static ArcadeFlight law;
   private static F16Assembly lawOf;
   private static volatile ArcadeFlight.Input arcadeInput;
   private static long lawTick = -100L;
   private static final double[] asked = new double[3];
   private static double keyPitch;
   private static double keyRoll;
   private static Vec3 lastNose;
   private static boolean throttleHeld;
   private static boolean handGear;
   private static final float DRY = 0.8F;
   private static final double CHASE_DISTANCE = 26.0;
   private static final double CHASE_PIVOT_TAU = 0.08;
   private static final double CHASE_DIRECTION_TAU = 0.25;
   private static final double CHASE_LOOK_DOWN = 6.0;
   private static F16Entity chased;
   private static Vec3 chasePoint;
   private static Vec3 chaseVelocity;
   private static Vec3 chaseOffset = Vec3.ZERO;
   private static Vec3 chaseForward;
   private static Vec3 chaseTurn = Vec3.ZERO;
   private static double chaseDistance = Double.NaN;
   private static long chaseNanos;
   static volatile Vec3[] inspect;

   private static KeyMapping key(String name, int code) {
      return new SeatKeyMapping("key.ivf_f16." + name, F16Client.Context.PILOT, Type.KEYSYM, code, "key.categories.ivf_f16");
   }

   private static boolean edge(KeyMapping k, boolean menu) {
      while (k.consumeClick()) {
      }

      boolean down = !menu && k.isDown();
      boolean was = WAS_DOWN.getOrDefault(k, false);
      WAS_DOWN.put(k, down);
      return down && !was;
   }

   static boolean arcadeOn() {
      return MouseAimClient.ARCADE && ivf.forge.aircraft.frame.client.MouseAim.on();
   }

   static boolean aiming() {
      return !arcadeOn() && MouseAimClient.mode() == MouseAimClient.Mode.AIM;
   }

   static boolean guided() {
      return !arcadeOn() && MouseAimClient.guided();
   }

   private static boolean captured() {
      return mouseStick || guided() && !aiming() && !FREE_LOOK.isDown();
   }

   private static void quickStart() {
      PreflightNetwork.send(active, PreflightNetwork.Switch.QUICK, 0);
      engineOn = true;
      engineAt = quickAt = clientTicks;
   }

   private static boolean startable() {
      return MouseAimClient.ARCADE && !engineOn && active != null && active.standsOnWheels();
   }

   static BodyState fuselage(F16Entity e, double partial) {
      if (partial >= 1.0) {
         try {
            return e.assembly().fuselagePose();
         } catch (IllegalStateException var4) {
            return null;
         }
      } else {
         return e.assembly().binding().renderFrame(partial).snapshot().bodies().get(e.assembly().fuselage().id());
      }
   }

   private F16Client() {
   }

   @SubscribeEvent
   public static void keys(RegisterKeyMappingsEvent event) {
      KEYS.forEach(event::register);
   }

   @SubscribeEvent
   public static void renderers(RegisterRenderers event) {
      event.registerEntityRenderer(
         (EntityType)F16Registry.F16.get(), c -> new ForgePhysicsModelRenderer<>(c, new ResourceLocation("ivf:textures/f16/f16_grey.png"), F16Model::view)
      );
      F16Network.clientReceiver = F16Client::receive;
   }

   @SubscribeEvent
   public static void overlays(RegisterGuiOverlaysEvent event) {
      event.registerAboveAll("f16_hud", (gui, graphics, partial, width, height) -> {
         F16Entity e = piloted();
         if (e != null && !Minecraft.getInstance().options.hideGui && !AircraftGForce.hidesHud(e)) {
            gui.setupOverlayRenderState(true, false);
            F16Hud.render(graphics, e, partial);
            graphics.flush();
         }
      });
   }

   @SubscribeEvent
   public static void setup(FMLClientSetupEvent event) {
      event.enqueueWork(() -> {
         AircraftWarningClient.register();
         F16Coach.register();
         VehicleWorld.localInput(F16Entity.class, F16Client::predictedControls);
         IEventBus bus = MinecraftForge.EVENT_BUS;
         bus.addListener(F16Client::tick);
         bus.addListener(F16Client::frame);
         bus.addListener(F16Client::camera);
         bus.addListener(F16Client::pilot);
         bus.addListener(F16Client::crosshair);
         bus.addListener(F16Client::sneak);
         bus.addListener(F16ArcadeHud::f16Vanilla);
         F16Collimator.register();
         CockpitKeyGuard.register(F16Entity.class, new CockpitKeyGuard.Exceptions() {
            @Override
            public Set<String> categories() {
               return Set.of("key.categories.ivf_f16");
            }
         });
      });
   }

   public static Vec3 riderOrigin(F16Entity e, double partial) {
      BodyState root = e.assembly().binding().renderFrame(partial).snapshot().bodies().get(e.assembly().fuselage().id());
      return root == null ? null : root.worldPoint(F16Points.SEAT).add(root.rotation().rotate(new Vec3(0.0, -0.67, 0.0)));
   }

   static void pilot(Pre<?, ?> event) {
      if (event.getEntity().getVehicle() instanceof F16Entity e) {
         BodyState root = e.assembly().binding().renderFrame(event.getPartialTick()).snapshot().bodies().get(e.assembly().fuselage().id());
         if (root != null) {
            Vec3 forward = root.rotation().rotate(Vec3.Z);
            float bodyYaw = (float)(-Math.toDegrees(Math.atan2(forward.x(), forward.z())));
            Quat tilt = root.rotation().multiply(Quat.axisAngle(Vec3.Y, -Math.toRadians(bodyYaw)).conjugate());
            LivingEntity person = event.getEntity();
            double a = event.getPartialTick();
            Vec3 seat = riderOrigin(e, a);
            if (seat != null) {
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
   }

   private static void receive(F16Network.State state) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null) {
         if (mc.level.getEntity(state.entity()) instanceof F16Entity e && e.getUUID().equals(state.uuid())) {
            e.assembly().receive(state);
         } else {
            PENDING.put(state.uuid(), state);

            while (PENDING.size() > 32) {
               PENDING.remove(PENDING.keySet().iterator().next());
            }
         }
      }
   }

   private static Object predictedControls(Entity entity) {
      F16Entity e = piloted();
      F16Controls c = predicted;
      if (e == null || e != entity || e != active || c == null) {
         return null;
      } else {
         return e.controllerUnconscious()
            ? new F16Controls(
               0.0, 0.0, 0.0, c.throttle(), c.afterburner(), c.engineOn(), c.speedbrake(), c.gearDown(), 0.0, false, c.pitchTrim(), c.rollTrim(), c.altFlaps()
            )
            : c;
      }
   }

   private static void crosshair(net.minecraftforge.client.event.RenderGuiOverlayEvent.Pre event) {
      F16Entity e = piloted();
      if (e != null
         && Minecraft.getInstance().options.getCameraType().isFirstPerson()
         && CollimatorHud.shown(e)
         && event.getOverlay().id().equals(VanillaGuiOverlay.CROSSHAIR.id())) {
         event.setCanceled(true);
      }
   }

   public static F16Entity piloted() {
      Minecraft mc = Minecraft.getInstance();
      return mc.player != null && mc.player.getVehicle() instanceof F16Entity e && mc.player.getUUID().equals(e.pilotId()) ? e : null;
   }

   private static float approach(float value, float target, float rate, double dt) {
      return StickResponse.approach(value, target, rate, dt);
   }

   public static boolean mouseTurn(Entity entity, double yaw, double pitch) {
      Minecraft mc = Minecraft.getInstance();
      if (entity != mc.player || mc.screen != null || piloted() == null) {
         return false;
      } else if (arcadeOn()) {
         ivf.forge.aircraft.frame.client.MouseAim.mouse(yaw, pitch, FREE_LOOK.isDown());
         return true;
      } else if (guided() && !FREE_LOOK.isDown()) {
         AIM.turn(yaw, pitch);
         return true;
      } else if (!mouseStick) {
         foldHead(mc);
         double k = CollimatorZoom.sensitivity();
         if (k < 0.999 && !slowed) {
            slowed = true;

            try {
               entity.turn(yaw * k, pitch * k);
            } finally {
               slowed = false;
            }

            return true;
         } else {
            return false;
         }
      } else {
         double gain = tuning.gain(0.0022222222222222222);
         virtualRoll = Mth.clamp(virtualRoll + yaw * gain, -1.0, 1.0);
         virtualPitch = Mth.clamp(virtualPitch + pitch * gain, -1.0, 1.0);
         return true;
      }
   }

   private static void takeLook(float dYaw, float dPitch, boolean first) {
      lookYaw = Mth.clamp(lookYaw + dYaw, -160.0F, 160.0F);
      lookPitch = Mth.clamp(lookPitch + dPitch, -80.0F, 80.0F);
      if (first) {
         BikeHeadLook.Angles stops = BikeHeadLook.Limits.SU25_PILOT.limit(lookYaw, lookPitch);
         lookYaw = (float)stops.yaw();
         lookPitch = (float)stops.pitch();
         float[] held = CollimatorZoom.limit(active, lookYaw, lookPitch);
         lookYaw = held[0];
         lookPitch = held[1];
      }
   }

   private static void foldHead(Minecraft mc) {
      F16Entity e = piloted();
      if (e == active && mc.options.getCameraType().isFirstPerson()) {
         LocalPlayer p = mc.player;
         float yaw = p.getYRot();
         float pitch = p.getXRot();
         takeLook(Mth.wrapDegrees(yaw - lastYaw), pitch - lastPitch, true);
         p.setYRot(e.getYRot() + lookYaw);
         p.setXRot(Mth.clamp(lookPitch, -90.0F, 90.0F));
         p.yRotO = p.yRotO + (p.getYRot() - yaw);
         p.xRotO = p.xRotO + (p.getXRot() - pitch);
         lastYaw = p.getYRot();
         lastPitch = p.getXRot();
      }
   }

   private static double expo(double x) {
      return x * 0.5 + x * x * x * 0.5;
   }

   static double virtualPitch() {
      return virtualPitch;
   }

   static double virtualRoll() {
      return virtualRoll;
   }

   static void tick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level == null) {
            PENDING.clear();
            F16Model.clear();
         } else {
            F16Thermal.tick();
            Iterator<Entry<UUID, F16Network.State>> it = PENDING.entrySet().iterator();

            while (it.hasNext()) {
               F16Network.State s = it.next().getValue();
               if (mc.level.getEntity(s.entity()) instanceof F16Entity e && e.getUUID().equals(s.uuid())) {
                  e.assembly().receive(s);
                  it.remove();
               }
            }

            F16Entity e = piloted();
            if (e != active) {
               lastNose = null;
               keyRoll = 0.0;
               keyPitch = 0.0;
               arcadeInput = null;
               handGear = false;
               throttleHeld = false;
               active = e;
               headOf = null;
               sequence = 0L;
               lookPitch = 0.0F;
               lookYaw = 0.0F;
               WAS_DOWN.clear();
               aimPedals = 0.0F;
               if (e != null) {
                  MouseAimClient.boarded();
                  BodyState root = fuselage(e, 1.0);
                  if (root != null) {
                     AIM.reset(root.rotation());
                  }

                  AIM.takeoff.reset();
                  quickAt = -1000L;
               }

               pedals = 0.0F;
               stickRoll = 0.0F;
               stickPitch = 0.0F;
               virtualRoll = 0.0;
               virtualPitch = 0.0;
               stepNanos = 0L;
               sent = null;
               ejectHeld = 0;
               detentArmed = false;
               if (e != null) {
                  F16Network.State s = e.shown();
                  gearDown = s == null || s.gearPhase() == 0 || s.gearPhase() == 3;
                  throttle = s == null ? 0.0F : s.throttle();
                  afterburner = s == null ? 0.0F : s.afterburnerLever();
                  speedbrake = s != null && s.speedbrake() > 1.0F;
                  nws = s != null && s.nws();
                  altFlaps = false;
                  rollTrim = 0.0F;
                  pitchTrim = 0.0F;
                  engineOn = s != null && s.engineOn();
                  engineAt = -100L;
                  predicted = null;
                  lastYaw = mc.player.getYRot();
                  lastPitch = mc.player.getXRot();
               }
            }

            if (e == null) {
               for (KeyMapping k : KEYS) {
                  while (k.consumeClick()) {
                  }
               }

               MouseAimClient.hide(AIM);
            } else {
               clientTicks++;
               F16Network.State told = e.shown();
               if (told != null && told.engineOn() != engineOn && clientTicks - engineAt > 40L) {
                  engineOn = told.engineOn();
               }

               boolean menu = mc.screen != null;
               toggles(menu);
               float dYaw = Mth.wrapDegrees(mc.player.getYRot() - lastYaw);
               float dPitch = mc.player.getXRot() - lastPitch;
               if (captured() && !menu) {
                  lookYaw = 0.0F;
                  lookPitch = 0.0F;
               } else if (aiming() && !menu && !FREE_LOOK.isDown()) {
                  BodyState root = fuselage(e, 1.0);
                  if (root != null) {
                     float[] l = AIM.look(root.rotation());
                     lookYaw = Mth.clamp(l[0], -160.0F, 160.0F);
                     lookPitch = Mth.clamp(l[1], -80.0F, 80.0F);
                  }
               } else {
                  takeLook(dYaw, dPitch, mc.options.getCameraType().isFirstPerson());
               }

               if (guided()) {
                  MouseAimClient.show(e, AIM, p -> fuselage(e, p));
               } else {
                  MouseAimClient.hide(AIM);
               }

               float heading = e.getYRot();
               mc.player.setYRot(heading + lookYaw);
               mc.player.yRotO = mc.player.getYRot();
               mc.player.setXRot(Mth.clamp(lookPitch, -90.0F, 90.0F));
               mc.player.setYHeadRot(mc.player.getYRot());
               lastYaw = mc.player.getYRot();
               lastPitch = mc.player.getXRot();
               if (!menu && EJECT.isDown() && e.ejection() == 0) {
                  ejectHeld++;
                  if (ejectHeld < 10) {
                     mc.gui.setOverlayMessage(Component.translatable("message.ivf_f16.eject_hold", new Object[]{ejectHeld * 100 / 10}), false);
                  } else if (ejectHeld == 10) {
                     eject = true;
                     mc.gui.setOverlayMessage(Component.translatable("message.ivf_f16.ejecting"), false);
                  }
               } else {
                  ejectHeld = 0;
               }

               controls(mc, e, true);
            }
         }
      }
   }

   static void frame(RenderTickEvent event) {
      if (event.phase == Phase.START) {
         Minecraft mc = Minecraft.getInstance();
         if (active != null && mc.level != null && mc.player != null && !mc.isPaused()) {
            F16Entity e = piloted();
            if (e != null && e == active) {
               controls(mc, e, false);
            }
         }
      }
   }

   private static void toggles(boolean menu) {
      if (edge(MOUSE_STICK, menu) && !arcadeOn()) {
         MouseAimClient.Mode m = MouseAimClient.cycle();
         virtualRoll = 0.0;
         virtualPitch = 0.0;
         if ((m == MouseAimClient.Mode.AIM || m == MouseAimClient.Mode.CURSOR) && active != null) {
            BodyState root = fuselage(active, 1.0);
            if (root != null) {
               AIM.reset(root.rotation());
            }
         }
      }

      mouseStick = !arcadeOn() && MouseAimClient.mode() == MouseAimClient.Mode.STICK;
      if (edge(ENGINE, menu)) {
         if (startable()) {
            quickStart();
         } else if (clientTicks - quickAt > 80L) {
            engineToggle = true;
            engineOn = !engineOn;
            engineAt = clientTicks;
         }
      }

      if (edge(SPEEDBRAKE, menu)) {
         speedbrake = !speedbrake;
      }

      if (edge(GEAR, menu)) {
         gearDown = !gearDown;
         handGear = true;
      }

      if (edge(NWS, menu)) {
         nws = !nws;
      }

      if (edge(ALT_FLAPS, menu)) {
         altFlaps = !altFlaps;
      }

      boolean up = edge(THROTTLE_UP, menu);
      if (up && !arcadeOn() && detentArmed && throttle >= 1.0F && afterburner == 0.0F) {
         afterburner = 0.01F;
         detentArmed = false;
      }

      if (up && guided() && startable()) {
         quickStart();
      }
   }

   static void throttle(boolean up, boolean down, double dt) {
      if (up && !down) {
         if (afterburner > 0.0F) {
            afterburner = Math.min(1.0F, afterburner + (float)(0.8F * dt));
         } else {
            throttle = Math.min(1.0F, throttle + (float)(0.5 * dt));
         }
      } else if (down && !up) {
         if (afterburner > 0.0F) {
            afterburner = Math.max(0.0F, afterburner - (float)(0.8F * dt));
         } else {
            throttle = Math.max(0.0F, throttle - (float)(0.5 * dt));
         }
      }

      if (!up && throttle >= 1.0F && afterburner == 0.0F) {
         detentArmed = true;
      }

      if (throttle < 1.0F) {
         detentArmed = false;
      }
   }

   private static void controls(Minecraft mc, F16Entity e, boolean tick) {
      long now = System.nanoTime();
      double dt = stepNanos == 0L ? 0.05 : Math.min(0.1, (now - stepNanos) / 1.0E9);
      if (tick || !(dt < 0.012)) {
         stepNanos = now;
         boolean menu = mc.screen != null;
         toggles(menu);
         MouseStickTuning feel = tuning = IvfClientConfig.aircraftMouse();
         double lag = feel.lag(0.05);
         float pitchTarget = menu ? 0.0F : (STICK_BACK.isDown() ? 1 : 0) - (STICK_FORWARD.isDown() ? 1 : 0);
         float rollTarget = menu ? 0.0F : (STICK_RIGHT.isDown() ? 1 : 0) - (STICK_LEFT.isDown() ? 1 : 0);
         boolean arcade = arcade(mc, e, menu, dt);
         boolean aim = !arcade && guided() && !menu;
         BodyState root = aim ? fuselage(e, 1.0) : null;
         if (arcade) {
            stickPitch = (float)Mth.clamp(asked[0] + pitchTarget, -1.0, 1.0);
            stickRoll = (float)Mth.clamp(asked[1] + rollTarget, -1.0, 1.0);
            nws = onWheels();
         } else if (root != null) {
            boolean ground = e.standsOnWheels();
            MouseAim.Output out = AIM.step(root, 4.0, ground, gearDown, 0.0, false, throttle, dt);
            if (AIM.takeoff.gearUp()) {
               gearDown = false;
            }

            stickPitch = pitchTarget != 0.0F ? approach(stickPitch, pitchTarget, 2.5F, dt) : (float)out.pitch();
            stickRoll = rollTarget != 0.0F ? approach(stickRoll, rollTarget, 2.5F, dt) : (float)out.roll();
            aimPedals = (float)out.pedals();
            if (ground) {
               nws = true;
            }
         } else if (mouseStick && !menu) {
            if (rollTarget != 0.0F) {
               virtualRoll = approach((float)virtualRoll, rollTarget, 2.5F, dt);
            }

            if (pitchTarget != 0.0F) {
               virtualPitch = approach((float)virtualPitch, pitchTarget, 2.5F, dt);
            }

            stickRoll = StickResponse.smooth(stickRoll, (float)expo(virtualRoll), lag, dt);
            stickPitch = StickResponse.smooth(stickPitch, (float)expo(virtualPitch), lag, dt);
         } else {
            stickPitch = approach(stickPitch, pitchTarget, pitchTarget == 0.0F ? 4.0F : 2.5F, dt);
            stickRoll = approach(stickRoll, rollTarget, rollTarget == 0.0F ? 4.0F : 2.5F, dt);
         }

         float pedalTarget = menu ? 0.0F : (PEDAL_RIGHT.isDown() ? 1 : 0) - (PEDAL_LEFT.isDown() ? 1 : 0);
         if (root != null && pedalTarget != 0.0F && e.standsOnWheels()) {
            AIM.steerByHand(root.rotation());
         }

         if (root != null && pedalTarget == 0.0F) {
            pedals = aimPedals;
         } else {
            pedals = approach(pedals, pedalTarget, pedalTarget == 0.0F ? 4.0F : 2.5F, dt);
         }

         if (arcade) {
            pedals = (float)asked[2];
         }

         if (!menu && (!arcade || !arcadeLevers(mc, dt))) {
            throttle(THROTTLE_UP.isDown(), THROTTLE_DOWN.isDown(), dt);
            if (root != null && e.standsOnWheels() && THROTTLE_UP.isDown() && throttle >= 1.0F && afterburner == 0.0F) {
               afterburner = 0.01F;
            }

            if (TRIM_UP.isDown()) {
               pitchTrim = Math.min(1.0F, pitchTrim + (float)(0.25 * dt));
            }

            if (TRIM_DOWN.isDown()) {
               pitchTrim = Math.max(-1.0F, pitchTrim - (float)(0.25 * dt));
            }

            if (TRIM_RIGHT.isDown()) {
               rollTrim = Math.min(1.0F, rollTrim + (float)(0.25 * dt));
            }

            if (TRIM_LEFT.isDown()) {
               rollTrim = Math.max(-1.0F, rollTrim - (float)(0.25 * dt));
            }
         }

         brakes = !menu && BRAKES.isDown() ? 1.0F : 0.0F;
         float sp = Mth.clamp(stickPitch, -1.0F, 1.0F);
         float sr = Mth.clamp(stickRoll, -1.0F, 1.0F);
         float pd = Mth.clamp(pedals, -1.0F, 1.0F);
         float th = Mth.clamp(throttle, 0.0F, 1.0F);
         float ab = Mth.clamp(afterburner, 0.0F, 1.0F);
         float pt = Mth.clamp(pitchTrim, -1.0F, 1.0F);
         float rt = Mth.clamp(rollTrim, -1.0F, 1.0F);
         F16Client.Sent state = new F16Client.Sent(sp, sr, pd, th, ab, speedbrake, gearDown, brakes, nws, pt, rt, altFlaps);
         predicted = new F16Controls(sp, sr, pd, th, ab, engineOn, speedbrake ? 1.0 : 0.0, gearDown, brakes, nws, pt, rt, altFlaps);
         if (tick || engineToggle || eject || !state.equals(sent)) {
            F16Network.CHANNEL
               .sendToServer(
                  new F16Network.Controls(
                     e.getId(), sequence++, sp, sr, pd, th, ab, engineToggle, speedbrake ? 1.0F : 0.0F, gearDown, brakes, nws, pt, rt, altFlaps, eject
                  )
               );
            sent = state;
            engineToggle = false;
            eject = false;
         }
      }
   }

   static ArcadeFlight flying() {
      return law != null && active != null && lawOf.entity() == active && clientTicks - lawTick < 5L && arcadeOn() ? law : null;
   }

   private static boolean onWheels() {
      ArcadeFlight l = flying();
      return l != null ? l.state() == ArcadeFlight.State.WHEELS : active != null && active.standsOnWheels();
   }

   private static boolean raw(KeyMapping k) {
      Key key = k.getKey();
      return key.getType() == Type.KEYSYM && key.getValue() > 0 && InputConstants.isKeyDown(Minecraft.getInstance().getWindow().getWindow(), key.getValue())
         || k.isDown();
   }

   private static boolean shiftThrottles() {
      F16Entity e = active;
      return e != null && flying() != null && (throttle > 0.02 || !onWheels() || e.groundSpeed() > 1.5);
   }

   private static void sneak(MovementInputUpdateEvent event) {
      if (event.getEntity() == Minecraft.getInstance().player && piloted() != null && shiftThrottles()) {
         event.getInput().shiftKeyDown = false;
      }
   }

   static float lever() {
      return throttle * 0.8F + afterburner * 0.19999999F;
   }

   private static boolean arcadeLevers(Minecraft mc, double dt) {
      ArcadeFlight l = flying();
      if (l == null) {
         throttleHeld = false;
         return false;
      } else {
         boolean ground = onWheels();
         boolean w = raw(mc.options.keyUp);
         boolean s = raw(mc.options.keyDown);
         if (ground) {
            throttleHeld = w || s;
         } else if (!w && !s) {
            throttleHeld = false;
         }

         double move = 0.0;
         if (shiftThrottles() && raw(mc.options.keyShift) || throttleHeld && w) {
            move++;
         }

         if (raw(mc.options.keySprint) || throttleHeld && s) {
            move--;
         }

         if (move != 0.0) {
            float x = (float)Mth.clamp(lever() + move * 0.7 * dt, 0.0, 1.0);
            throttle = Math.min(1.0F, x / 0.8F);
            afterburner = x <= 0.8F ? 0.0F : (x - 0.8F) / 0.19999999F;
         }

         if (ground && w && !engineOn && clientTicks - engineAt > 40L) {
            if (startable()) {
               quickStart();
            } else {
               engineToggle = true;
               engineOn = true;
               engineAt = clientTicks;
            }
         }

         if (ground) {
            handGear = false;
            if (!gearDown && l.airborne() == 0.0) {
               gearDown = true;
            }
         } else if (!handGear) {
            double v = active.assembly().fuselagePose().linearVelocity().length();
            if (gearDown && l.airborne() > 2.5 && l.height() > 12.0 && v > 22.0 && lever() > 0.4) {
               gearDown = false;
            } else if (!gearDown && l.height() < 45.0 && v < 36.0 && lever() < 0.35) {
               gearDown = true;
            }
         }

         return true;
      }
   }

   private static double ramp(double value, double target, double dt) {
      double rate = target != 0.0 && (Math.signum(target) == Math.signum(value) || value == 0.0) ? 1.6 : 3.0;
      return value < target ? Math.min(target, value + rate * dt) : Math.max(target, value - rate * dt);
   }

   private static boolean arcade(Minecraft mc, F16Entity e, boolean menu, double dt) {
      BodyState root = arcadeOn() ? fuselage(e, 1.0) : null;
      if (root == null) {
         arcadeInput = null;
         lastNose = null;
         return false;
      } else {
         Vec3 before = lastNose;
         lastNose = root.rotation().rotate(Vec3.Z);
         ivf.forge.aircraft.frame.client.MouseAim.fly(e, lastNose);
         ivf.forge.aircraft.frame.client.MouseAim.freeLook(!menu && FREE_LOOK.isDown());
         ivf.forge.aircraft.frame.client.MouseAim.status(false, false, false);
         Options o = mc.options;
         boolean wheels = onWheels();
         keyPitch = ramp(keyPitch, !menu && !wheels && !throttleHeld ? (raw(o.keyDown) ? 1 : 0) - (raw(o.keyUp) ? 1 : 0) : 0.0, dt);
         keyRoll = ramp(keyRoll, menu ? 0.0 : (raw(o.keyRight) ? 1 : 0) - (raw(o.keyLeft) ? 1 : 0), dt);
         double pitch = Mth.clamp(keyPitch + (menu ? 0 : (STICK_BACK.isDown() ? 1 : 0) - (STICK_FORWARD.isDown() ? 1 : 0)), -1.0, 1.0);
         double roll = Mth.clamp(keyRoll + (menu ? 0 : (STICK_RIGHT.isDown() ? 1 : 0) - (STICK_LEFT.isDown() ? 1 : 0)), -1.0, 1.0);
         if ((Math.abs(pitch) > 0.01 || Math.abs(roll) > 0.01) && before != null && flying() != null) {
            ivf.forge.aircraft.frame.client.MouseAim.carry(before, lastNose);
         }

         F110 engine = e.assembly().aircraft().airframe().engine();
         double power = engine.running() ? 0.8F * engine.power() + 0.19999999F * engine.afterburner() : 0.0;
         Vec3 p = root.position();
         double ground = mc.level.getHeight(Types.MOTION_BLOCKING, Mth.floor(p.x()), Mth.floor(p.z()));
         Vec3 aim = ivf.forge.aircraft.frame.client.MouseAim.flownAim(dt);
         arcadeInput = new ArcadeFlight.Input(aim, pitch, roll, 0.0, power, gearDown, !menu && BRAKES.isDown(), speedbrake, ground);
         ArcadeFlight l = flying();
         if (l != null) {
            asked[0] = Mth.clamp(l.pitchRate() / 1.0, -1.0, 1.0);
            asked[1] = Mth.clamp(l.rollRate() / 4.0, -1.0, 1.0);
            asked[2] = Mth.clamp(l.yawRate() / 0.6, -1.0, 1.0);
         } else {
            MouseAim.Output out = AIM.law
               .step(
                  new MouseAim.State(
                     root.rotation(), root.linearVelocity(), root.angularVelocity(), root.linearVelocity().length() * 4.0, wheels, gearDown, 0.0
                  ),
                  aim,
                  dt
               );
            asked[0] = out.pitch();
            asked[1] = out.roll();
            asked[2] = out.pedals();
         }

         return true;
      }
   }

   private static BikeHeadLook.Angles head(F16Entity e, float yaw, float pitch) {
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

   static void camera(ComputeCameraAngles event) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && mc.player.getVehicle() instanceof F16Entity e) {
         RenderAssembly.Frame frame = e.assembly().binding().renderFrame(event.getPartialTick());
         BodyState root = frame.snapshot().bodies().get(e.assembly().fuselage().id());
         if (root != null) {
            boolean aimView = e == active && aiming() && !FREE_LOOK.isDown() && mc.screen == null;
            boolean pilot = e == active && !captured() && !aimView;
            float yawNow = pilot ? Mth.clamp(lookYaw + Mth.wrapDegrees(mc.player.getYRot() - lastYaw), -160.0F, 160.0F) : lookYaw;
            float pitchNow = pilot ? Mth.clamp(lookPitch + mc.player.getXRot() - lastPitch, -80.0F, 80.0F) : lookPitch;
            boolean first = !event.getCamera().isDetached();
            if (e != active) {
               if (first) {
                  pitchNow = 0.0F;
                  yawNow = 0.0F;
               } else {
                  yawNow = Mth.wrapDegrees(mc.player.getYRot() - e.getYRot());
                  pitchNow = mc.player.getXRot();
               }
            }

            boolean arcade = e == active && arcadeOn() && ivf.forge.aircraft.frame.client.MouseAim.flies(e);
            if (e == active) {
               ivf.forge.aircraft.frame.client.MouseAim.cockpit(arcade && first);
            }

            if (arcade && first) {
               float[] look = ivf.forge.aircraft.frame.client.MouseAim.cockpitLook(root.rotation());
               yawNow = look[0];
               pitchNow = look[1];
            }

            if (aimView) {
               float[] l = AIM.look(root.rotation());
               yawNow = first ? Mth.clamp(l[0], -160.0F, 160.0F) : 0.0F;
               pitchNow = first ? Mth.clamp(l[1], -80.0F, 80.0F) : 0.0F;
            }

            if (first) {
               float[] held = CollimatorZoom.limit(e, yawNow, pitchNow);
               BikeHeadLook.Angles head = head(e, held[0], held[1]);
               yawNow = (float)head.yaw();
               pitchNow = (float)head.pitch();
            } else {
               headOf = null;
            }

            Quat look = Quat.axisAngle(Vec3.Y, -Math.toRadians(yawNow)).multiply(Quat.axisAngle(Vec3.X, Math.toRadians(pitchNow)));
            Quat view = root.rotation().multiply(look);
            Vec3 anchor = root.worldPoint(CollimatorZoom.eye(e, yawNow, pitchNow, F16Definition.EYE));
            if (!first) {
               boolean mirrored = mc.options.getCameraType().isMirrored();
               long now = System.nanoTime();
               boolean fresh = chased != e;
               double dt = !fresh && chaseNanos != 0L ? Math.max(0.0, Math.min(0.1, (now - chaseNanos) / 1.0E9)) : 0.016;
               chaseNanos = now;
               if (fresh) {
                  chased = e;
                  chasePoint = null;
                  chaseForward = null;
                  chaseDistance = Double.NaN;
               }

               Vec3 v = root.linearVelocity();
               Vec3 point = root.worldPoint(new Vec3(0.0, 3.4, -1.0));
               if (chasePoint == null || point.subtract(chasePoint).length() > 30.0) {
                  chaseOffset = Vec3.ZERO;
               } else if (dt > 1.0E-6) {
                  chaseOffset = ChaseMath.trailing(chaseOffset, point.subtract(chasePoint), chaseVelocity.add(v).multiply(0.5), dt, 0.08);
               }

               chasePoint = point;
               chaseVelocity = v;
               Vec3 pivot = point.add(chaseOffset);
               Vec3 forward = root.rotation().rotate(Vec3.Z);
               if (chaseForward == null) {
                  chaseTurn = Vec3.ZERO;
               } else if (dt > 1.0E-6) {
                  chaseTurn = ChaseMath.trailing(chaseTurn, forward.subtract(chaseForward), Vec3.ZERO, dt, 0.25);
               }

               chaseForward = forward;
               Vec3 turned = forward.add(chaseTurn);
               Vec3 direction = aimView ? AIM.direction() : (turned.length() < 1.0E-6 ? forward : turned.normalized());
               double heading = Math.atan2(direction.x(), direction.z());
               double climb = Math.asin(Mth.clamp(direction.y(), -1.0, 1.0));
               Quat orbit = Quat.axisAngle(Vec3.Y, -Math.toRadians(yawNow)).multiply(Quat.axisAngle(Vec3.X, Math.toRadians(pitchNow)));
               view = Quat.axisAngle(Vec3.Y, heading).multiply(Quat.axisAngle(Vec3.X, -climb + Math.toRadians(6.0))).multiply(orbit);
               double wanted = 26.0 * (Double)IvfClientConfig.CHASE_DISTANCE.get();
               chaseDistance = Double.isNaN(chaseDistance) ? wanted : chaseDistance + (wanted - chaseDistance) * -Math.expm1(-dt / 0.6);
               Vec3 back = view.rotate(Vec3.Z).multiply(mirrored ? chaseDistance : -chaseDistance);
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
               ivf.forge.aircraft.frame.client.MouseAim.Chase chase = ivf.forge.aircraft.frame.client.MouseAim.chase(
                  root.worldPoint(new Vec3(0.0, 3.4, -1.0)), 26.0 * (Double)IvfClientConfig.CHASE_DISTANCE.get(), 3.0, mc.options.getCameraType().isMirrored()
               );
               view = chase.view();
               anchor = chase.anchor();
            }

            Vec3[] look2 = inspect;
            if (look2 != null) {
               anchor = root.worldPoint(look2[0]);
               Vec3 d = root.rotation().rotate(look2[1].subtract(look2[0])).normalized();
               view = Quat.axisAngle(Vec3.Y, Math.atan2(d.x(), d.z())).multiply(Quat.axisAngle(Vec3.X, -Math.asin(Mth.clamp(d.y(), -1.0, 1.0))));
            }

            Vec3 forwardx = view.rotate(Vec3.Z);
            Vec3 up = view.rotate(Vec3.Y);
            double yaw = Math.atan2(-forwardx.x(), forwardx.z());
            double pitch = Math.asin(Mth.clamp(-forwardx.y(), -1.0, 1.0));
            Vec3 right = new Vec3(Math.cos(yaw), 0.0, Math.sin(yaw));
            double roll = Math.atan2(-up.dot(right), up.y() * Math.cos(pitch) - (up.x() * Math.sin(yaw) - up.z() * Math.cos(yaw)) * Math.sin(pitch));
            event.setYaw((float)Math.toDegrees(yaw));
            event.setPitch((float)Math.toDegrees(pitch));
            event.setRoll((float)Math.toDegrees(roll));
            Camera camera = event.getCamera();
            camera.rotation().set((float)view.x(), (float)view.y(), (float)view.z(), (float)view.w());
            camera.getLookVector().set((float)forwardx.x(), (float)forwardx.y(), (float)forwardx.z());
            camera.getUpVector().set((float)up.x(), (float)up.y(), (float)up.z());
            Vec3 left = view.rotate(Vec3.X);
            camera.getLeftVector().set((float)left.x(), (float)left.y(), (float)left.z());
            ((CameraPositionAccess)camera).ivfPosition(anchor.x(), anchor.y(), anchor.z());
         }
      }
   }

   static Component mouseStickLabel() {
      return Component.translatable("hud.ivf_f16.mouse_stick");
   }

   static {
      F16Assembly.ASSIST = assembly -> {
         ArcadeFlight.Input in = arcadeInput;
         F16Entity e = piloted();
         if (in != null && e != null && assembly.entity() == e && arcadeOn()) {
            if (lawOf != assembly) {
               lawOf = assembly;
               law = new ArcadeFlight(assembly.aircraft());
            }

            assembly.aircraft().airframe().airless(true);
            law.step(in);
            lawTick = clientTicks;
         }
      };
   }

   static enum Context implements AircraftClient.TypeContext {
      PILOT;

      public boolean isActive() {
         Minecraft mc = Minecraft.getInstance();
         return mc.screen == null && mc.player != null && mc.player.getVehicle() instanceof F16Entity e && mc.player.getUUID().equals(e.pilotId());
      }
   }

   private record Sent(
      float pitch,
      float roll,
      float pedals,
      float throttle,
      float afterburner,
      boolean speedbrake,
      boolean gear,
      float brakes,
      boolean nws,
      float pitchTrim,
      float rollTrim,
      boolean altFlaps
   ) {
   }
}
