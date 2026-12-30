package ivf.forge.aircraft.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Key;
import com.mojang.blaze3d.platform.InputConstants.Type;
import com.mojang.blaze3d.vertex.PoseStack;
import ivf.aircraft.Su25Airframe;
import ivf.aircraft.Su25Controls;
import ivf.aircraft.Su25Points;
import ivf.aircraft.airframe.Su25Part;
import ivf.aircraft.engine.R95Sh;
import ivf.aircraft.frame.ArcadeFlight;
import ivf.aircraft.frame.MouseAim;
import ivf.aircraft.frame.MouseAimInstructor;
import ivf.aircraft.frame.MouseStickTuning;
import ivf.aircraft.frame.RateCommandPilot;
import ivf.aircraft.frame.SbwFlight;
import ivf.aircraft.stores.StoreCatalog;
import ivf.aircraft.stores.Su25Armament;
import ivf.forge.IvfClientConfig;
import ivf.forge.aircraft.Su25Assembly;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.Su25Network;
import ivf.forge.aircraft.Su25Registry;
import ivf.forge.aircraft.frame.client.AircraftClient;
import ivf.forge.aircraft.frame.client.AircraftGForce;
import ivf.forge.aircraft.frame.client.AircraftWarningClient;
import ivf.forge.aircraft.frame.client.CockpitKeyGuard;
import ivf.forge.aircraft.frame.client.CollimatorZoom;
import ivf.forge.aircraft.frame.client.MouseAimClient;
import ivf.forge.aircraft.preflight.PreflightNetwork;
import ivf.forge.aircraft.weapons.AircraftWeaponNetwork;
import ivf.forge.aircraft.weapons.client.AircraftWeaponsClient;
import ivf.forge.client.Bmp2Client;
import ivf.forge.client.ChaseMath;
import ivf.forge.client.ForgePhysicsModelRenderer;
import ivf.forge.client.SeatKeyMapping;
import ivf.forge.mixin.CameraPositionAccess;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.StickResponse;
import ivf.humvee.bike.BikeHeadLook;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.render.scene.RenderAssembly;
import java.util.ArrayList;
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
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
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
import net.minecraftforge.client.event.InputEvent.MouseScrollingEvent;
import net.minecraftforge.client.event.RenderLivingEvent.Pre;
import net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles;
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
public final class Su25Client {
   private static final String CATEGORY = "key.categories.ivf_su25";
   static final KeyMapping STICK_FORWARD = key("stick_forward", 265);
   static final KeyMapping STICK_BACK = key("stick_back", 264);
   static final KeyMapping STICK_LEFT = key("stick_left", 263);
   static final KeyMapping STICK_RIGHT = key("stick_right", 262);
   static final KeyMapping PEDAL_LEFT = key("pedal_left", 44);
   static final KeyMapping PEDAL_RIGHT = key("pedal_right", 46);
   static final KeyMapping THROTTLE_UP = key("throttle_up", 266);
   static final KeyMapping THROTTLE_DOWN = key("throttle_down", 267);
   static final KeyMapping ENGINES = key("engines", 268);
   static final KeyMapping FLAPS = key("flaps", 89);
   static final KeyMapping AIRBRAKE = key("airbrake", 88);
   static final KeyMapping GEAR = key("gear", 78);
   static final KeyMapping BRAKES = key("brakes", 259);
   static final KeyMapping TRIM_DOWN = key("trim_down", 91);
   static final KeyMapping TRIM_UP = key("trim_up", 93);
   static final KeyMapping MOUSE_STICK = key("mouse_stick", 77);
   static final KeyMapping RELEASE = key("release", 32);
   static final KeyMapping JETTISON = key("jettison", 261);
   static final KeyMapping GUN = mouse("gun", 0);
   static final KeyMapping WEAPON = key("weapon", 80);
   static final KeyMapping RELEASE_MODE = key("release_mode", 39);
   static final KeyMapping FUZE = key("fuze", 59);
   static final KeyMapping LOCK = mouse("lock", 2);
   static final KeyMapping FLARES = key("flares", 345);
   static final KeyMapping FREE_LOOK = key("free_look", 342);
   static final KeyMapping WEAPON_KEY = WEAPON;
   static final KeyMapping RELEASE_KEY = RELEASE;
   private static final List<KeyMapping> KEYS = List.of(
      STICK_FORWARD,
      STICK_BACK,
      STICK_LEFT,
      STICK_RIGHT,
      PEDAL_LEFT,
      PEDAL_RIGHT,
      THROTTLE_UP,
      THROTTLE_DOWN,
      ENGINES,
      FLAPS,
      AIRBRAKE,
      GEAR,
      BRAKES,
      TRIM_DOWN,
      TRIM_UP,
      MOUSE_STICK,
      RELEASE,
      JETTISON,
      GUN,
      WEAPON,
      RELEASE_MODE,
      FUZE,
      LOCK,
      FLARES,
      FREE_LOOK
   );
   private static final Map<KeyMapping, Boolean> WAS_DOWN = new HashMap<>();
   private static long weaponSequence;
   private static int lockTone;
   private static final float[] FLAP_STOPS = new float[]{0.0F, 0.25F, 1.0F};
   private static final double JETTISON_HOLD = 0.5;
   private static final double FRAME_STEP = 0.012;
   private static long stepNanos;
   private static final boolean SCRIPTED_STICK = Boolean.getBoolean("ivf.su25FlightSmoke");
   private static final float STICK_RATE = 2.5F;
   private static final float CENTRE_RATE = 4.0F;
   private static final float THROTTLE_RATE = 0.5F;
   private static final float TRIM_RATE = 0.25F;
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
   static float trim;
   static float brakes;
   static int flapStop;
   static boolean airbrake;
   static boolean gearDown = true;
   static boolean mouseStick;
   private static boolean enginesToggle;
   private static boolean release;
   private static double jettisonSeconds;
   private static long sequence;
   private static Su25Entity active;
   static boolean enginesOn;
   private static long enginesAt;
   private static long clientTicks;
   private static Su25Controls predicted;
   static float lookYaw;
   static float lookPitch;
   private static float lastYaw;
   private static float lastPitch;
   private static final BikeHeadLook HEAD = new BikeHeadLook(BikeHeadLook.Limits.SU25_PILOT, 0.04);
   private static Su25Entity headOf;
   private static long headNanos;
   static final MouseAimClient.Aim AIM = new MouseAimClient.Aim(MouseAim.SU25);
   private static float aimPedals;
   private static long quickAt = -1000L;
   private static final Map<UUID, Su25Network.State> PENDING = new LinkedHashMap<>();
   private static boolean slowed;
   private static boolean releaseMoved;
   private static Su25Client.Sent sent;
   private static boolean sentGun;
   private static boolean sentRelease;
   private static final MouseAimInstructor INSTRUCTOR = new MouseAimInstructor(4.0);
   private static MouseAimInstructor.Output instructed;
   private static boolean instructing;
   private static boolean rateLaw;
   private static double keyPitch;
   private static double keyRoll;
   private static Vec3 lastNose;
   private static final SbwFlight SBW = new SbwFlight(4.0);
   private static volatile SbwFlight.Command sbwCommand;
   private static volatile double sbwAuthority;
   private static ArcadeFlight law;
   private static Su25Assembly lawOf;
   private static volatile ArcadeFlight.Input arcadeInput;
   private static long lawTick = -100L;
   private static boolean throttleHeld;
   private static boolean handGear;
   private static final RateCommandPilot RATES = new RateCommandPilot(4.0);
   private static final double CHASE_DISTANCE = 24.0;
   private static final double CHASE_PIVOT_TAU = 0.08;
   private static final double CHASE_DIRECTION_TAU = 0.25;
   private static final double CHASE_RECENTER_TAU = 0.5;
   private static final double CHASE_LOOK_DOWN = 6.0;
   private static Su25Entity chased;
   private static Vec3 chasePivot;
   private static Vec3 chaseDirection;
   private static Vec3 chasePoint;
   private static Vec3 chaseVelocity;
   private static Vec3 chaseOffset = Vec3.ZERO;
   private static Vec3 chaseForward;
   private static Vec3 chaseTurn = Vec3.ZERO;
   private static double chaseDistance = Double.NaN;
   private static double chaseIdle;
   private static double chaseRecenter;
   private static long chaseNanos;
   private static double chaseClock = Double.NaN;
   private static float chaseYaw;
   private static float chasePitch;
   static volatile Vec3[] inspect;

   private static KeyMapping key(String name, int code) {
      return new SeatKeyMapping("key.ivf_su25." + name, Su25Client.Context.PILOT, Type.KEYSYM, code, "key.categories.ivf_su25");
   }

   private static KeyMapping mouse(String name, int button) {
      return new SeatKeyMapping("key.ivf_su25." + name, Su25Client.Context.PILOT, Type.MOUSE, button, "key.categories.ivf_su25");
   }

   private static boolean pressed(KeyMapping k, boolean menu) {
      boolean clicked = false;

      while (k.consumeClick()) {
         clicked = true;
      }

      boolean down = !menu && k.isDown();
      boolean was = WAS_DOWN.getOrDefault(k, false);
      WAS_DOWN.put(k, down);
      return !menu && !was && (clicked || down);
   }

   static boolean realistic() {
      return !ivf.forge.aircraft.frame.client.MouseAim.on() && !ivf.forge.aircraft.frame.client.MouseAim.superb();
   }

   static boolean aiming() {
      return !SCRIPTED_STICK && realistic() && MouseAimClient.mode() == MouseAimClient.Mode.AIM;
   }

   static boolean guided() {
      return !SCRIPTED_STICK && realistic() && MouseAimClient.guided();
   }

   private static boolean captured() {
      return mouseStick || guided() && !aiming() && !FREE_LOOK.isDown();
   }

   private static void quickStart() {
      PreflightNetwork.send(active, PreflightNetwork.Switch.QUICK, 0);
      enginesOn = true;
      enginesAt = quickAt = clientTicks;
   }

   private static boolean startable() {
      return MouseAimClient.ARCADE && !enginesOn && active != null && active.standsOnWheels();
   }

   static BodyState fuselage(Su25Entity e, double partial) {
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

   private Su25Client() {
   }

   @SubscribeEvent
   public static void keys(RegisterKeyMappingsEvent event) {
      KEYS.forEach(event::register);
   }

   @SubscribeEvent
   public static void renderers(RegisterRenderers event) {
      event.registerEntityRenderer(
         (EntityType)Su25Registry.SU25.get(),
         c -> new ForgePhysicsModelRenderer<>(c, new ResourceLocation("ivf:textures/qmp/su25/su25_green.png"), Su25Model::view)
      );
      Su25Network.clientReceiver = Su25Client::receive;
   }

   @SubscribeEvent
   public static void overlays(RegisterGuiOverlaysEvent event) {
      event.registerAboveAll("su25_hud", (gui, graphics, partial, width, height) -> {
         Su25Entity e = piloted();
         if (e != null && !Minecraft.getInstance().options.hideGui && !AircraftGForce.hidesHud(e)) {
            gui.setupOverlayRenderState(true, false);
            Su25Hud.render(graphics, e, partial);
            graphics.flush();
         }
      });
   }

   @SubscribeEvent
   public static void setup(FMLClientSetupEvent event) {
      event.enqueueWork(() -> {
         AircraftWarningClient.register();
         Su25Coach.register();
         VehicleWorld.localInput(Su25Entity.class, Su25Client::predictedControls);
         IEventBus bus = MinecraftForge.EVENT_BUS;
         bus.addListener(Su25Client::tick);
         bus.addListener(Su25Client::frame);
         bus.addListener(Su25Client::camera);
         bus.addListener(Su25Client::pilot);
         bus.addListener(Su25Client::scroll);
         bus.addListener(Su25Client::sneak);
         bus.addListener(Su25ArcadeHud::vanilla);
         Su25Collimator.register();
         Su25Collimator.sight = Su25WeaponsHud.LAYER;
         CockpitKeyGuard.register(Su25Entity.class, new CockpitKeyGuard.Exceptions() {
            @Override
            public Set<String> categories() {
               return Set.of("key.categories.ivf_su25");
            }
         });
      });
   }

   public static Vec3 riderOrigin(Su25Entity e, double partial) {
      BodyState root = e.assembly().binding().renderFrame(partial).snapshot().bodies().get(e.assembly().fuselage().id());
      return root == null ? null : e.seatPoint(root).add(root.rotation().rotate(new Vec3(0.0, -0.67, 0.0)));
   }

   static void pilot(Pre<?, ?> event) {
      if (event.getEntity().getVehicle() instanceof Su25Entity e) {
         BodyState root = e.assembly().binding().renderFrame(event.getPartialTick()).snapshot().bodies().get(e.assembly().fuselage().id());
         if (root != null) {
            Vec3 forward = root.rotation().rotate(Vec3.Z);
            float bodyYaw = (float)(-Math.toDegrees(Math.atan2(forward.x(), forward.z())));
            Quat tilt = root.rotation().multiply(Quat.axisAngle(Vec3.Y, -Math.toRadians(bodyYaw)).conjugate());
            LivingEntity person = event.getEntity();
            double a = event.getPartialTick();
            Vec3 seat = riderOrigin(e, a);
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

   private static void receive(Su25Network.State state) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null) {
         if (mc.level.getEntity(state.entity()) instanceof Su25Entity e && e.getUUID().equals(state.uuid())) {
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
      Su25Entity e = piloted();
      Su25Controls c = predicted;
      if (e == null || e != entity || e != active || c == null) {
         return null;
      } else {
         return e.controllerUnconscious()
            ? new Su25Controls(0.0, 0.0, 0.0, c.throttleLeft(), c.throttleRight(), c.enginesOn(), c.flaps(), c.airbrake(), c.gearDown(), 0.0, c.pitchTrim())
            : c;
      }
   }

   static Su25Entity piloted() {
      Minecraft mc = Minecraft.getInstance();
      return mc.player != null && mc.player.getVehicle() instanceof Su25Entity e && mc.player.getUUID().equals(e.pilotId()) ? e : null;
   }

   private static float approach(float value, float target, float rate, double dt) {
      return StickResponse.approach(value, target, rate, dt);
   }

   public static boolean mouseTurn(Entity entity, double yaw, double pitch) {
      Minecraft mc = Minecraft.getInstance();
      if (entity != mc.player || mc.screen != null || piloted() == null) {
         return false;
      } else if (ivf.forge.aircraft.frame.client.MouseAim.on()) {
         ivf.forge.aircraft.frame.client.MouseAim.mouse(yaw, pitch, FREE_LOOK.isDown());
         return true;
      } else if (ivf.forge.aircraft.frame.client.MouseAim.superb()) {
         ivf.forge.aircraft.frame.client.MouseAim.rate(yaw, pitch, FREE_LOOK.isDown());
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
      Su25Entity e = piloted();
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
            Su25Model.clear();
         } else {
            Iterator<Entry<UUID, Su25Network.State>> it = PENDING.entrySet().iterator();

            while (it.hasNext()) {
               Su25Network.State s = it.next().getValue();
               if (mc.level.getEntity(s.entity()) instanceof Su25Entity e && e.getUUID().equals(s.uuid())) {
                  e.assembly().receive(s);
                  it.remove();
               }
            }

            Su25Entity e = piloted();
            if (e != active) {
               active = e;
               headOf = null;
               sequence = 0L;
               lookPitch = 0.0F;
               lookYaw = 0.0F;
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
               jettisonSeconds = 0.0;
               if (e != null) {
                  Su25Network.State s = e.shown();
                  gearDown = s == null || s.gearPhase() == 0 || s.gearPhase() == 3;
                  throttle = s == null ? 0.0F : s.throttle();
                  flapStop = 0;
                  airbrake = s != null && s.airbrake() > 0.0F;
                  trim = 0.0F;
                  enginesOn = s != null && s.enginesOn();
                  enginesAt = -100L;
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

               WAS_DOWN.clear();
               MouseAimClient.hide(AIM);
            } else {
               clientTicks++;
               Su25Network.State told = e.shown();
               if (told != null && told.enginesOn() != enginesOn && clientTicks - enginesAt > 40L) {
                  enginesOn = told.enginesOn();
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
               controls(mc, e, true);
               lockTone(mc, e);
            }
         }
      }
   }

   static void frame(RenderTickEvent event) {
      if (event.phase == Phase.START && !SCRIPTED_STICK) {
         Minecraft mc = Minecraft.getInstance();
         if (active != null && mc.level != null && mc.player != null && !mc.isPaused()) {
            Su25Entity e = piloted();
            if (e != null && e == active) {
               controls(mc, e, false);
            }
         }
      }
   }

   private static boolean fast() {
      BodyState root = active == null ? null : fuselage(active, 1.0);
      return root != null && root.linearVelocity().length() * 4.0 * 3.6 > 380.0;
   }

   private static void toggles(boolean menu) {
      if (!releaseMoved) {
         releaseMoved = true;
         if (RELEASE.getKey().equals(Type.MOUSE.getOrCreate(1))) {
            RELEASE.setKey(Type.KEYSYM.getOrCreate(32));
            KeyMapping.resetMapping();
            Minecraft.getInstance().options.save();
         }
      }

      if (active != null) {
         if (pressed(MOUSE_STICK, menu) && realistic()) {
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

         mouseStick = realistic() && MouseAimClient.mode() == MouseAimClient.Mode.STICK && !SCRIPTED_STICK;
         if (pressed(ENGINES, menu)) {
            if (startable()) {
               quickStart();
            } else if (clientTicks - quickAt > 80L) {
               enginesToggle = true;
               enginesOn = !enginesOn;
               enginesAt = clientTicks;
            }
         }

         if (pressed(THROTTLE_UP, menu) && guided() && startable()) {
            quickStart();
         }

         if (pressed(FLAPS, menu)) {
            flapStop = flapStop > 0 && fast() ? 0 : (flapStop + 1) % FLAP_STOPS.length;
            AIM.takeoff.flapsByHand();
         }

         if (pressed(AIRBRAKE, menu)) {
            airbrake = !airbrake;
         }

         if (pressed(GEAR, menu)) {
            gearDown = !gearDown;
            handGear = true;
         }

         if (pressed(RELEASE, menu)) {
            release = true;
         }

         while (JETTISON.consumeClick()) {
         }
      }
   }

   private static void controls(Minecraft mc, Su25Entity e, boolean tick) {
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
         if (arcade && rateLaw) {
            stickPitch = (float)instructed.stick();
            stickRoll = (float)instructed.roll();
         } else if (arcade) {
            stickPitch = (float)Mth.clamp(instructed.stick() + pitchTarget, -1.0, 1.0);
            stickRoll = (float)Mth.clamp(instructed.roll() + rollTarget, -1.0, 1.0);
         } else if (root != null) {
            MouseAim.Output out = AIM.step(root, 4.0, e.standsOnWheels(), gearDown, FLAP_STOPS[flapStop], flapStop == 0, throttle, dt);
            if (AIM.takeoff.gearUp()) {
               gearDown = false;
            }

            if (AIM.takeoff.flapsOut()) {
               flapStop = 1;
            }

            if (AIM.takeoff.flapsIn()) {
               flapStop = 0;
            }

            stickPitch = pitchTarget != 0.0F ? approach(stickPitch, pitchTarget, 2.5F, dt) : (float)out.pitch();
            stickRoll = rollTarget != 0.0F ? approach(stickRoll, rollTarget, 2.5F, dt) : (float)out.roll();
            aimPedals = (float)out.pedals();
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
            pedals = (float)Mth.clamp(instructed.pedals() + (rateLaw ? 0.0F : pedalTarget), -1.0, 1.0);
         }

         boolean up = THROTTLE_UP.isDown();
         boolean down = THROTTLE_DOWN.isDown();
         if (arcade) {
            arcadeLevers(mc, menu, dt);
         }

         if (!menu) {
            if (up) {
               throttle = Math.min(1.0F, throttle + (float)(0.5 * dt));
            }

            if (down) {
               throttle = Math.max(0.0F, throttle - (float)(0.5 * dt));
            }

            if (TRIM_UP.isDown()) {
               trim = Math.min(1.0F, trim + (float)(0.25 * dt));
            }

            if (TRIM_DOWN.isDown()) {
               trim = Math.max(-1.0F, trim - (float)(0.25 * dt));
            }
         }

         brakes = !menu && BRAKES.isDown() ? 1.0F : 0.0F;
         double heldBefore = jettisonSeconds;
         jettisonSeconds = !menu && JETTISON.isDown() ? jettisonSeconds + dt : 0.0;
         boolean jettison = heldBefore < 0.5 && jettisonSeconds >= 0.5;
         float sp = Mth.clamp(stickPitch, -1.0F, 1.0F);
         float sr = Mth.clamp(stickRoll, -1.0F, 1.0F);
         float pd = Mth.clamp(pedals, -1.0F, 1.0F);
         float th = Mth.clamp(throttle, 0.0F, 1.0F);
         float tr = Mth.clamp(trim, -1.0F, 1.0F);
         Su25Client.Sent state = new Su25Client.Sent(sp, sr, pd, th, FLAP_STOPS[flapStop], airbrake, gearDown, brakes, tr);
         predicted = new Su25Controls(sp, sr, pd, th, th, enginesOn, FLAP_STOPS[flapStop], airbrake, gearDown, brakes, tr);
         if (tick || enginesToggle || release || jettison || !state.equals(sent)) {
            Su25Network.CHANNEL
               .sendToServer(
                  new Su25Network.Controls(
                     e.getId(), sequence++, sp, sr, pd, th, enginesToggle, FLAP_STOPS[flapStop], airbrake, gearDown, brakes, tr, release, jettison
                  )
               );
            sent = state;
            enginesToggle = false;
            release = false;
         }

         boolean first = mc.options.getCameraType().isFirstPerson() && !mouseStick && !arcade;
         boolean gun = !menu && GUN.isDown();
         boolean releaseHeld = !menu && RELEASE.isDown();
         int weapon = pressed(WEAPON, menu) ? 1 : 0;
         int releaseMode = pressed(RELEASE_MODE, menu) ? 1 : 0;
         int fuze = pressed(FUZE, menu) ? 1 : 0;
         boolean lock = pressed(LOCK, menu);
         boolean flares = pressed(FLARES, menu);
         if (tick || weapon + releaseMode + fuze > 0 || lock || flares || gun != sentGun || releaseHeld != sentRelease) {
            AircraftWeaponNetwork.CHANNEL
               .sendToServer(
                  new AircraftWeaponNetwork.Input(
                     e.getId(),
                     weaponSequence++,
                     gun,
                     releaseHeld,
                     weapon,
                     releaseMode,
                     fuze,
                     lock,
                     flares,
                     first ? lookYaw : 0.0F,
                     first ? lookPitch : 0.0F
                  )
               );
            sentGun = gun;
            sentRelease = releaseHeld;
         }
      }
   }

   private static ArcadeFlight law(Su25Assembly a) {
      if (lawOf != a) {
         lawOf = a;
         law = new ArcadeFlight(a.aircraft());
      }

      return law;
   }

   static ArcadeFlight flying() {
      return law != null && active != null && lawOf.entity() == active && clientTicks - lawTick < 5L && ivf.forge.aircraft.frame.client.MouseAim.on()
         ? law
         : null;
   }

   private static boolean raw(KeyMapping k) {
      Key key = k.getKey();
      return key.getType() == Type.KEYSYM && key.getValue() > 0 && InputConstants.isKeyDown(Minecraft.getInstance().getWindow().getWindow(), key.getValue())
         || k.isDown();
   }

   private static boolean onWheels() {
      ArcadeFlight l = flying();
      return l != null && l.state() == ArcadeFlight.State.WHEELS;
   }

   private static boolean shiftThrottles() {
      Su25Entity e = active;
      return e != null && flying() != null && (throttle > 0.02 || !onWheels() || e.groundSpeed() > 1.5);
   }

   private static void sneak(MovementInputUpdateEvent event) {
      if (event.getEntity() == Minecraft.getInstance().player && piloted() != null && shiftThrottles()) {
         event.getInput().shiftKeyDown = false;
      }
   }

   private static void arcadeLevers(Minecraft mc, boolean menu, double dt) {
      ArcadeFlight l = flying();
      if (l == null) {
         throttleHeld = false;
      } else {
         boolean ground = onWheels();
         boolean w = !menu && raw(mc.options.keyUp);
         boolean s = !menu && raw(mc.options.keyDown);
         if (ground) {
            throttleHeld = w || s;
         } else if (!w && !s) {
            throttleHeld = false;
         }

         double move = 0.0;
         if (!menu) {
            if (shiftThrottles() && raw(mc.options.keyShift) || throttleHeld && w) {
               move++;
            }

            if (raw(mc.options.keySprint) || throttleHeld && s) {
               move--;
            }
         }

         if (move != 0.0) {
            throttle = (float)Mth.clamp(throttle + move * 0.7 * dt, 0.0, 1.0);
         }

         if (ground && w && !enginesOn && clientTicks - enginesAt > 40L) {
            if (startable()) {
               quickStart();
            } else {
               enginesToggle = true;
               enginesOn = true;
               enginesAt = clientTicks;
            }
         }

         if (ground) {
            handGear = false;
            if (!gearDown && l.airborne() == 0.0) {
               gearDown = true;
            }
         } else if (!handGear) {
            double v = active.assembly().fuselagePose().linearVelocity().length();
            if (gearDown && l.airborne() > 2.5 && l.height() > 12.0 && v > 22.0 && throttle > 0.4) {
               gearDown = false;
            } else if (!gearDown && l.height() < 45.0 && v < 34.0 && throttle < 0.35) {
               gearDown = true;
            }
         }
      }
   }

   private static double ramp(double value, double target, double dt) {
      double rate = target != 0.0 && (Math.signum(target) == Math.signum(value) || value == 0.0) ? 1.6 : 3.0;
      return value < target ? Math.min(target, value + rate * dt) : Math.max(target, value - rate * dt);
   }

   private static boolean arcade(Minecraft mc, Su25Entity e, boolean menu, double dt) {
      BodyState root;
      try {
         root = e.assembly().fuselagePose();
      } catch (IllegalStateException var25) {
         root = null;
      }

      Vec3 noseBefore = lastNose;
      if (root != null) {
         lastNose = root.rotation().rotate(Vec3.Z);
         ivf.forge.aircraft.frame.client.MouseAim.fly(e, lastNose);
      }

      ivf.forge.aircraft.frame.client.MouseAim.freeLook(!menu && FREE_LOOK.isDown());
      Options o = mc.options;
      keyPitch = ramp(keyPitch, menu ? 0.0 : (o.keyDown.isDown() ? 1 : 0) - (o.keyUp.isDown() ? 1 : 0), dt);
      keyRoll = ramp(keyRoll, menu ? 0.0 : (o.keyRight.isDown() ? 1 : 0) - (o.keyLeft.isDown() ? 1 : 0), dt);
      boolean superb = ivf.forge.aircraft.frame.client.MouseAim.superb();
      rateLaw = superb;
      double[] mouse = superb ? ivf.forge.aircraft.frame.client.MouseAim.takeTravel() : null;
      if (root != null && (superb || ivf.forge.aircraft.frame.client.MouseAim.on()) && (!superb || !e.controllerUnconscious())) {
         if (!instructing) {
            INSTRUCTOR.reset();
            RATES.resetAll();
            SBW.reset();
            instructing = true;
         }

         if (e.standsOnWheels()) {
            INSTRUCTOR.reset();
         }

         Su25Airframe a = e.assembly().aircraft().airframe();
         Vec3 p = root.position();
         double ground = mc.level.getHeight(Types.MOTION_BLOCKING, Mth.floor(p.x()), Mth.floor(p.z()));
         MouseAimInstructor.Limits limits = MouseAimInstructor.Limits.SU25.withMaxG((Double)IvfClientConfig.ARCADE_G_LIMIT.get());
         MouseAimInstructor.Sensors sensors = new MouseAimInstructor.Sensors(
            root.rotation(),
            root.angularVelocity(),
            root.linearVelocity(),
            a.trueAirspeed(),
            a.loadFactor(),
            a.angleOfAttack(),
            a.sideslip(),
            Double.POSITIVE_INFINITY
         );
         if (superb) {
            double roll = Mth.clamp(keyRoll + (STICK_RIGHT.isDown() ? 1 : 0) - (STICK_LEFT.isDown() ? 1 : 0), -1.0, 1.0);
            double pitchKey = Mth.clamp(keyPitch + (STICK_BACK.isDown() ? 1 : 0) - (STICK_FORWARD.isDown() ? 1 : 0), -1.0, 1.0);
            double yawKey = (PEDAL_RIGHT.isDown() ? 1 : 0) - (PEDAL_LEFT.isDown() ? 1 : 0);
            SbwFlight.Command c = SBW.step(dt, sensors, mouse[1], mouse[0] + 0.6 * yawKey * dt, pitchKey, roll, e.standsOnWheels(), limits);
            double wantAuthority = Mth.clamp((a.trueAirspeed() - 45.0) / 35.0, 0.0, 1.0);
            sbwAuthority = sbwAuthority + Mth.clamp(wantAuthority - sbwAuthority, -dt, dt);
            sbwCommand = c;
            instructed = new MouseAimInstructor.Output(c.stick(), c.roll(), c.pedals(), false, c.gLimited(), false);
         } else if (flown(mc, e, menu, dt, a, ground, noseBefore)) {
            ArcadeFlight l = law;
            instructed = new MouseAimInstructor.Output(
               Mth.clamp(l.pitchRate() / 0.8, -1.0, 1.0),
               Mth.clamp(l.rollRate() / 3.0, -1.0, 1.0),
               Mth.clamp(l.yawRate() / 0.5, -1.0, 1.0),
               false,
               false,
               false
            );
         } else if (e.standsOnWheels()) {
            Vec3 body = root.rotation().conjugate().rotate(ivf.forge.aircraft.frame.client.MouseAim.aim());
            Vec3 v = root.linearVelocity();
            double rolling = Mth.clamp(Math.hypot(v.x(), v.z()) / 5.0, 0.0, 1.0);
            double rotate = a.trueAirspeed() > 45.0 ? Mth.clamp(2.0 * Math.atan2(body.y(), Math.max(1.0E-6, body.z())), 0.0, 1.0) : 0.0;
            instructed = new MouseAimInstructor.Output(
               Mth.clamp(keyPitch + rotate, -1.0, 1.0),
               0.5 * keyRoll,
               Mth.clamp(3.0 * Math.atan2(-body.x(), body.z()), -1.0, 1.0) * rolling,
               false,
               false,
               false
            );
         } else {
            MouseAimInstructor.Output out = INSTRUCTOR.step(dt, sensors, ivf.forge.aircraft.frame.client.MouseAim.flownAim(dt), limits);
            double w = Math.max(Math.abs(keyPitch), Math.abs(keyRoll));
            if (w > 0.01) {
               if (noseBefore != null) {
                  ivf.forge.aircraft.frame.client.MouseAim.carry(noseBefore, lastNose);
               }

               RateCommandPilot.Output r = RATES.step(dt, sensors, 0.7 * keyPitch, 0.6 * keyRoll, 0.0, false, RateCommandPilot.Rates.SU25, limits, 150.0, 250.0);
               out = new MouseAimInstructor.Output(
                  w * r.stick() + (1.0 - w) * out.stick(),
                  w * r.roll() + (1.0 - w) * out.roll(),
                  (1.0 - w) * out.pedals(),
                  false,
                  out.gLimited() || r.gLimited(),
                  out.stallLimited() || r.stallLimited()
               );
            } else {
               RATES.reset();
            }

            instructed = out;
         }

         if (gearDown && !e.standsOnWheels() && flying() == null) {
            double h = p.y() - ground;
            double sink = -root.linearVelocity().y();
            if (h < 12.0 && sink > 1.5) {
               instructed = new MouseAimInstructor.Output(
                  Mth.clamp(instructed.stick() + Mth.clamp(0.25 * (sink - 1.5) * (1.0 - h / 12.0), 0.0, 0.5), -1.0, 1.0),
                  instructed.roll(),
                  instructed.pedals(),
                  false,
                  instructed.gLimited(),
                  instructed.stallLimited()
               );
            }
         }

         ivf.forge.aircraft.frame.client.MouseAim.status(instructed.pullUp(), instructed.gLimited(), instructed.stallLimited());
         return true;
      } else {
         if (instructing) {
            INSTRUCTOR.reset();
            RATES.resetAll();
            SBW.reset();
            instructing = false;
         }

         arcadeInput = null;
         sbwCommand = null;
         sbwAuthority = 0.0;
         rateLaw = false;
         ivf.forge.aircraft.frame.client.MouseAim.status(false, false, false);
         return false;
      }
   }

   private static boolean flown(Minecraft mc, Su25Entity e, boolean menu, double dt, Su25Airframe a, double ground, Vec3 noseBefore) {
      boolean air = !onWheels();
      double pitch = air && !throttleHeld ? keyPitch : 0.0;
      double roll = keyRoll;
      pitch = Mth.clamp(pitch + (menu ? 0 : (STICK_BACK.isDown() ? 1 : 0) - (STICK_FORWARD.isDown() ? 1 : 0)), -1.0, 1.0);
      roll = Mth.clamp(roll + (menu ? 0 : (STICK_RIGHT.isDown() ? 1 : 0) - (STICK_LEFT.isDown() ? 1 : 0)), -1.0, 1.0);
      double yaw = menu ? 0.0 : (PEDAL_RIGHT.isDown() ? 1 : 0) - (PEDAL_LEFT.isDown() ? 1 : 0);
      if ((Math.abs(pitch) > 0.01 || Math.abs(yaw) > 0.01 || Math.abs(roll) > 0.01) && noseBefore != null && flying() != null) {
         ivf.forge.aircraft.frame.client.MouseAim.carry(noseBefore, lastNose);
      }

      double power = 0.0;

      for (int i = 0; i < 2; i++) {
         R95Sh engine = a.engine(i);
         if (engine.running()) {
            power += 0.5 * Mth.clamp((engine.spool() - 0.33) / 0.6699999999999999, 0.0, 1.0);
         }
      }

      arcadeInput = new ArcadeFlight.Input(
         ivf.forge.aircraft.frame.client.MouseAim.flownAim(dt), pitch, roll, yaw, power, gearDown, !menu && BRAKES.isDown(), airbrake, ground
      );
      return flying() != null;
   }

   private static void lockTone(Minecraft mc, Su25Entity e) {
      if (!mc.isPaused() && mc.screen == null) {
         AircraftWeaponNetwork.Status s = AircraftWeaponsClient.status(e.getId());
         if (s != null) {
            boolean air = s.lockKind() == 3;
            boolean searching = !air
               && !s.selected().isEmpty()
               && StoreCatalog.exists(s.selected())
               && Su25Armament.use(StoreCatalog.byId(s.selected())) == Su25Armament.Use.GUIDED_AIR;
            if (!air && !searching) {
               lockTone = 0;
            } else if (lockTone++ % (air ? 3 : 12) == 0) {
               mc.getSoundManager().play(SimpleSoundInstance.forUI((SoundEvent)SoundEvents.NOTE_BLOCK_BIT.value(), air ? 2.0F : 0.7F, air ? 0.35F : 0.2F));
            }
         }
      } else {
         lockTone = 0;
      }
   }

   static void scroll(MouseScrollingEvent event) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null
         && mc.player.getVehicle() instanceof Su25Entity
         && mc.screen == null
         && !mc.options.getCameraType().isFirstPerson()
         && event.getScrollDelta() != 0.0) {
         double next = Math.max(0.5, Math.min(2.5, Math.round(((Double)IvfClientConfig.CHASE_DISTANCE.get() - event.getScrollDelta() * 0.1) * 10.0) / 10.0));
         IvfClientConfig.CHASE_DISTANCE.set(next);
         IvfClientConfig.SPEC.save();
         event.setCanceled(true);
         mc.gui.setOverlayMessage(Component.translatable("message.ivf.camera_distance", new Object[]{Math.round(next * 100.0)}), false);
      }
   }

   private static BikeHeadLook.Angles head(Su25Entity e, float yaw, float pitch) {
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
      if (mc.player != null && mc.player.getVehicle() instanceof Su25Entity e) {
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

            boolean arcade = e == active && ivf.forge.aircraft.frame.client.MouseAim.flies(e);
            if (e == active) {
               ivf.forge.aircraft.frame.client.MouseAim.cockpit((arcade || ivf.forge.aircraft.frame.client.MouseAim.rates(e)) && first);
            }

            if (arcade && first) {
               float[] look = ivf.forge.aircraft.frame.client.MouseAim.cockpitLook(root.rotation());
               yawNow = look[0];
               pitchNow = look[1];
            }

            boolean superb = e == active && ivf.forge.aircraft.frame.client.MouseAim.rates(e);
            if (superb && first) {
               float[] look = ivf.forge.aircraft.frame.client.MouseAim.freeLookAngles();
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
            Vec3 anchor = root.worldPoint(CollimatorZoom.eye(e, yawNow, pitchNow, Su25Points.SEAT.add(new Vec3(0.0, 0.95, 0.0))));
            if (event.getCamera().isDetached()) {
               boolean mirrored = mc.options.getCameraType().isMirrored();
               long now = System.nanoTime();
               boolean fresh = chased != e;
               double clock = VehicleWorld.renderSeconds(mc.level, event.getPartialTick());
               double dt = fresh || chaseNanos == 0L
                  ? 0.016
                  : (!Double.isNaN(clock) && !Double.isNaN(chaseClock) ? clock - chaseClock : (now - chaseNanos) / 1.0E9);
               dt = Math.max(0.0, Math.min(0.1, dt));
               chaseNanos = now;
               chaseClock = clock;
               if (fresh) {
                  chased = e;
                  chasePivot = null;
                  chaseDirection = null;
                  chaseDistance = Double.NaN;
                  chaseIdle = 0.0;
                  chaseRecenter = 0.0;
                  chaseYaw = yawNow;
                  chasePitch = pitchNow;
               }

               Vec3 v = root.linearVelocity();
               Vec3 point = root.worldPoint(new Vec3(0.0, 2.2, -1.0));
               if (chasePivot == null || chasePoint == null || point.subtract(chasePoint).length() > 30.0) {
                  chaseOffset = Vec3.ZERO;
               } else if (dt > 1.0E-6) {
                  chaseOffset = ChaseMath.trailing(chaseOffset, point.subtract(chasePoint), chaseVelocity.add(v).multiply(0.5), dt, 0.08);
               }

               chasePoint = point;
               chaseVelocity = v;
               chasePivot = point.add(chaseOffset);
               Vec3 forward = root.rotation().rotate(Vec3.Z);
               if (chaseDirection == null || chaseForward == null) {
                  chaseTurn = Vec3.ZERO;
               } else if (dt > 1.0E-6) {
                  chaseTurn = ChaseMath.trailing(chaseTurn, forward.subtract(chaseForward), Vec3.ZERO, dt, 0.25);
               }

               chaseForward = forward;
               Vec3 turned = forward.add(chaseTurn);
               chaseDirection = turned.length() < 1.0E-6 ? forward : turned.normalized();
               if (aimView) {
                  chaseDirection = AIM.direction();
                  pitchNow = 0.0F;
                  yawNow = 0.0F;
                  chaseIdle = 0.0;
                  chaseRecenter = 0.0;
               }

               boolean moved = Math.abs(yawNow - chaseYaw) > 0.05 || Math.abs(pitchNow - chasePitch) > 0.05;
               chaseYaw = yawNow;
               chasePitch = pitchNow;
               chaseIdle = moved ? 0.0 : chaseIdle + dt;
               chaseRecenter = chaseRecenter
                  + ((IvfClientConfig.CHASE_RECENTER.get() && chaseIdle > IvfClientConfig.CHASE_RECENTER_DELAY.get() ? 1 : 0) - chaseRecenter)
                     * -Math.expm1(-dt / 0.5);
               if (chaseRecenter > 0.995 && e == active) {
                  lookPitch = 0.0F;
                  lookYaw = 0.0F;
                  chaseRecenter = 0.0;
                  chasePitch = 0.0F;
                  chaseYaw = 0.0F;
               }

               double keep = 1.0 - chaseRecenter;
               double heading = Math.atan2(chaseDirection.x(), chaseDirection.z());
               double climb = Math.asin(Mth.clamp(chaseDirection.y(), -1.0, 1.0));
               Quat orbit = Quat.axisAngle(Vec3.Y, -Math.toRadians(yawNow * keep)).multiply(Quat.axisAngle(Vec3.X, Math.toRadians(pitchNow * keep)));
               view = Quat.axisAngle(Vec3.Y, heading).multiply(Quat.axisAngle(Vec3.X, -climb + Math.toRadians(6.0))).multiply(orbit);
               double wanted = 24.0 * (Double)IvfClientConfig.CHASE_DISTANCE.get();
               chaseDistance = Double.isNaN(chaseDistance) ? wanted : chaseDistance + (wanted - chaseDistance) * -Math.expm1(-dt / 0.6);
               Vec3 pivot = chasePivot;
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

            if (arcade && event.getCamera().isDetached()) {
               ivf.forge.aircraft.frame.client.MouseAim.Chase chase = ivf.forge.aircraft.frame.client.MouseAim.chase(
                  root.worldPoint(new Vec3(0.0, 2.2, -1.0)), 24.0 * (Double)IvfClientConfig.CHASE_DISTANCE.get(), 3.0, mc.options.getCameraType().isMirrored()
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
      return Component.translatable("hud.ivf_su25.mouse_stick");
   }

   static {
      Su25Assembly.ASSIST = assembly -> {
         SbwFlight.Command c = sbwCommand;
         Su25Entity e = piloted();
         if (e != null && assembly.entity() == e && arcadeInput != null && ivf.forge.aircraft.frame.client.MouseAim.on()) {
            ArcadeFlight law = law(assembly);
            assembly.aircraft().airframe().airless(true);
            law.step(arcadeInput);
            lawTick = clientTicks;
         } else if (c != null && e != null && assembly.entity() == e && ivf.forge.aircraft.frame.client.MouseAim.superb()) {
            Su25Airframe af = assembly.aircraft().airframe();
            ArrayList<BodyHandle> bodies = new ArrayList<>(assembly.aircraft().bodies());

            for (Su25Part part : Su25Part.values()) {
               if (af.broken(part)) {
                  bodies.remove(af.body(part));
               }
            }

            SBW.assist(af.world(), bodies, assembly.fuselage(), c, sbwAuthority);
         }
      };
   }

   static enum Context implements AircraftClient.TypeContext {
      PILOT;

      public boolean isActive() {
         Minecraft mc = Minecraft.getInstance();
         return mc.screen == null && mc.player != null && mc.player.getVehicle() instanceof Su25Entity e && mc.player.getUUID().equals(e.pilotId());
      }
   }

   private record Sent(float pitch, float roll, float pedals, float throttle, float flaps, boolean airbrake, boolean gear, float brakes, float trim) {
   }
}
