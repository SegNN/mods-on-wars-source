package ivf.forge.aircraft.helictl.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Key;
import com.mojang.blaze3d.platform.InputConstants.Type;
import ivf.aircraft.helictl.HelicopterArcadeFlight;
import ivf.aircraft.helictl.HelicopterCautions;
import ivf.aircraft.helictl.HelicopterControlInput;
import ivf.aircraft.helictl.HelicopterControls;
import ivf.aircraft.helictl.HelicopterInstruments;
import ivf.aircraft.helictl.HelicopterMouseAim;
import ivf.aircraft.helictl.HelicopterRateScheme;
import ivf.aircraft.mi8.Mi8Assist;
import ivf.forge.IvfClientConfig;
import ivf.forge.aircraft.ah1z.Ah1zEntity;
import ivf.forge.aircraft.frame.AircraftEntity;
import ivf.forge.aircraft.frame.Surface;
import ivf.forge.aircraft.frame.client.AircraftClient;
import ivf.forge.aircraft.frame.client.AircraftGForce;
import ivf.forge.aircraft.frame.client.AircraftWarningClient;
import ivf.forge.aircraft.frame.client.CockpitKeyGuard;
import ivf.forge.aircraft.frame.client.FlightCoach;
import ivf.forge.aircraft.frame.client.MouseAim;
import ivf.forge.aircraft.helictl.HelicopterNetwork;
import ivf.forge.aircraft.helictl.Helicopters;
import ivf.forge.aircraft.mi8.Mi8Assembly;
import ivf.forge.aircraft.mi8.Mi8Entity;
import ivf.forge.aircraft.mi8.client.Mi8Hud;
import ivf.forge.client.SeatKeyMapping;
import ivf.forge.client.dash.DashRenderer;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.bike.BikeHeadLook;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import java.util.List;
import java.util.Set;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.InputEvent.MouseScrollingEvent;
import net.minecraftforge.client.settings.KeyModifier;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT},
   bus = Bus.MOD
)
public final class HelicopterClient {
   private static final String CATEGORY = "key.categories.ivf_helicopter";
   static final KeyMapping COLLECTIVE_UP = key("collective_up", 32);
   static final KeyMapping COLLECTIVE_DOWN = key("collective_down", 341);
   static final KeyMapping CYCLIC_FORWARD = key("cyclic_forward", 87);
   static final KeyMapping CYCLIC_AFT = key("cyclic_aft", 83);
   static final KeyMapping CYCLIC_LEFT = key("cyclic_left", 81);
   static final KeyMapping CYCLIC_RIGHT = key("cyclic_right", 69);
   static final KeyMapping PEDAL_LEFT = key("pedal_left", 65);
   static final KeyMapping PEDAL_RIGHT = key("pedal_right", 68);
   static final KeyMapping TRIM_RELEASE = key("trim_release", 82);
   static final KeyMapping TRIM_RESET = key("trim_reset", 89);
   static final KeyMapping MOUSE_STICK = key("mouse_stick", 77);
   static final KeyMapping FREE_LOOK = key("free_look", 342);
   static final KeyMapping ENGINE_1 = key("engine_1", 268);
   static final KeyMapping ENGINE_2 = key("engine_2", 269);
   static final KeyMapping LEVERS_UP = key("levers_up", 266);
   static final KeyMapping LEVERS_DOWN = key("levers_down", 267);
   static final KeyMapping ROTOR_BRAKE = key("rotor_brake", 259);
   static final KeyMapping SCAS = key("scas", 74);
   static final KeyMapping ATTITUDE_HOLD = key("attitude_hold", 88);
   static final KeyMapping HEADING_HOLD = key("heading_hold", 78);
   static final KeyMapping HOVER_HOLD = key("hover_hold", 72);
   static final List<KeyMapping> KEYS = List.of(
      COLLECTIVE_UP,
      COLLECTIVE_DOWN,
      CYCLIC_FORWARD,
      CYCLIC_AFT,
      CYCLIC_LEFT,
      CYCLIC_RIGHT,
      PEDAL_LEFT,
      PEDAL_RIGHT,
      TRIM_RELEASE,
      TRIM_RESET,
      MOUSE_STICK,
      FREE_LOOK,
      ENGINE_1,
      ENGINE_2,
      LEVERS_UP,
      LEVERS_DOWN,
      ROTOR_BRAKE,
      SCAS,
      ATTITUDE_HOLD,
      HEADING_HOLD,
      HOVER_HOLD
   );
   private static final int HELLO_EVERY = 20;
   private static final int STALE = 40;
   private static final double LOOK_RETURN = 0.15;
   private static final HelicopterControlInput.Keys HELD = new HelicopterControlInput.Keys();
   private static HelicopterControlInput input;
   private static AircraftEntity active;
   private static boolean awaiting;
   private static long sequence;
   private static long ticks;
   private static long helloAt;
   private static long shownAt;
   private static int wheel;
   private static HelicopterInstruments shown;
   private static int shownEntity = -1;
   static float lookYaw;
   static float lookPitch;
   private static float lastYaw;
   private static float lastPitch;
   private static boolean freeLook;
   private static HelicopterControls sent;
   private static long stepNanos;
   private static final HelicopterRateScheme RATES = new HelicopterRateScheme();
   private static boolean hoverKey;
   private static final double FRAME_STEP = 0.012;
   private static volatile HelicopterArcadeFlight.Input arcadeInput;
   private static double askForward;
   private static double askSide;
   private static double askUp;
   public static long warningBeepsStarted;

   private static boolean held(KeyMapping m) {
      if (m.isDown()) {
         return true;
      } else {
         Key key = m.getKey();
         return key.getType() == Type.KEYSYM
            && key.getValue() >= 0
            && m.getKeyModifier() == KeyModifier.NONE
            && InputConstants.isKeyDown(Minecraft.getInstance().getWindow().getWindow(), key.getValue());
      }
   }

   private static KeyMapping key(String name, int code) {
      return new SeatKeyMapping("key.ivf_helicopter." + name, HelicopterClient.Context.PILOT, Type.KEYSYM, code, "key.categories.ivf_helicopter");
   }

   private HelicopterClient() {
   }

   @SubscribeEvent
   public static void keys(RegisterKeyMappingsEvent event) {
      KEYS.forEach(event::register);
   }

   @SubscribeEvent
   public static void overlays(RegisterGuiOverlaysEvent event) {
      event.registerAboveAll("helicopter_hud", (gui, graphics, partial, width, height) -> {
         Minecraft mc = Minecraft.getInstance();
         if (!mc.options.hideGui && mc.player != null && mc.player.getVehicle() instanceof AircraftEntity e && Helicopters.isHelicopter(e)) {
            if (!e.definition().helmetDisplay() && !AircraftGForce.hidesHud(e) && mc.options.getCameraType().isFirstPerson()) {
               gui.setupOverlayRenderState(true, false);
               if (!(e instanceof Mi8Entity) || !FlightCoach.drawnElsewhere || !DashRenderer.works()) {
                  if (e instanceof Mi8Entity) {
                     Mi8Hud.render(graphics, instruments(e), display(e).controls(), Helicopters.spec(e).limits(), ticks);
                  } else {
                     HelicopterHud.render(graphics, instruments(e), display(e), Helicopters.spec(e), ticks, e.definition().collimator() != null);
                  }

                  graphics.flush();
               }
            }
         }
      });
   }

   @SubscribeEvent
   public static void setup(FMLClientSetupEvent event) {
      event.enqueueWork(() -> {
         HelicopterNetwork.syncReceiver = HelicopterClient::sync;
         HelicopterNetwork.instrumentsReceiver = HelicopterClient::instruments;
         VehicleWorld.localInput(Ah1zEntity.class, HelicopterClient::predictedControls);
         VehicleWorld.localInput(Mi8Entity.class, HelicopterClient::predictedControls);
         Mi8Assembly.ARCADE = a -> a.entity() == active && mi8Arcade(active) ? arcadeInput : null;
         IEventBus bus = MinecraftForge.EVENT_BUS;
         bus.addListener(HelicopterClient::tick);
         bus.addListener(HelicopterClient::frame);
         bus.addListener(HelicopterClient::scroll);
         CockpitKeyGuard.register(Helicopters::isHelicopter, new CockpitKeyGuard.Exceptions() {
            @Override
            public Set<String> categories() {
               return Set.of("key.categories.ivf_helicopter");
            }

            @Override
            public boolean usesWheel(AircraftEntity a) {
               return Helicopters.flownBy(Minecraft.getInstance().player) == a;
            }
         });
      });
   }

   private static void sync(HelicopterNetwork.Sync s) {
      if (awaiting && active != null && active.getId() == s.entity() && input != null) {
         input.load(s.controls());
         awaiting = false;
      }
   }

   private static void instruments(HelicopterNetwork.Instruments s) {
      shown = s.instruments();
      shownEntity = s.entity();
      shownAt = ticks;
   }

   public static HelicopterInstruments instruments(AircraftEntity e) {
      if (e instanceof Ah1zEntity a && a == active) {
         HelicopterInstruments own = a.assembly().predictedInstruments();
         if (own != null) {
            return own;
         }
      }

      if (e instanceof Mi8Entity ax && ax == active) {
         HelicopterInstruments own = ax.assembly().predictedInstruments();
         if (own != null) {
            return own;
         }
      }

      return shown != null && shownEntity == e.getId() && ticks - shownAt <= 40L ? shown : null;
   }

   private static Object predictedControls(Entity entity) {
      Minecraft mc = Minecraft.getInstance();
      return entity == active
            && input != null
            && !awaiting
            && mc.player != null
            && Helicopters.flownBy(mc.player) == entity
            && ((AircraftEntity)entity).canActFromSeat(mc.player)
         ? input.snapshot()
         : null;
   }

   static HelicopterHud.Display display(AircraftEntity e) {
      if (e == active && input != null && !awaiting) {
         return new HelicopterHud.Display(input.snapshot(), input.virtualPitch(), input.virtualRoll(), input.mouseStick, freeLook);
      } else {
         HelicopterInstruments i = instruments(e);
         return new HelicopterHud.Display(i == null ? null : i.controls(), Double.NaN, Double.NaN, false, false);
      }
   }

   public static boolean mouseTurn(Entity entity, double yaw, double pitch) {
      Minecraft mc = Minecraft.getInstance();
      if (entity != mc.player || mc.screen != null || input == null || active == null || Helicopters.flownBy(mc.player) != active) {
         return false;
      } else if (!input.mouseStick) {
         return false;
      } else if (input.assisted() && MouseAim.on()) {
         MouseAim.mouse(yaw, pitch, FREE_LOOK.isDown());
         return true;
      } else if (input.assisted() && MouseAim.superb()) {
         MouseAim.rate(yaw, pitch, FREE_LOOK.isDown());
         return true;
      } else if (FREE_LOOK.isDown()) {
         return false;
      } else {
         input.mouse(yaw, pitch);
         return true;
      }
   }

   public static void freeLook(boolean held) {
      FREE_LOOK.setDown(held);
   }

   static void scroll(MouseScrollingEvent event) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.screen == null
         && active != null
         && Helicopters.flownBy(mc.player) == active
         && mc.options.getCameraType().isFirstPerson()
         && event.getScrollDelta() != 0.0) {
         if (input == null || !input.assisted()) {
            wheel = wheel + (int)Math.signum(event.getScrollDelta());
            event.setCanceled(true);
         }
      }
   }

   public static float lookYaw() {
      return lookYaw;
   }

   public static float lookPitch() {
      return lookPitch;
   }

   public static AircraftEntity active() {
      return active;
   }

   public static HelicopterControlInput input() {
      return input;
   }

   static void tick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         ticks++;
         if (mc.level != null && mc.player != null) {
            AircraftEntity e = Helicopters.flownBy(mc.player);
            if (e != active) {
               active = e;
               input = e == null ? null : new HelicopterControlInput(Helicopters.engineCount(e), e instanceof Ah1zEntity || e instanceof Mi8Entity);
               awaiting = e != null;
               helloAt = -4611686018427387904L;
               wheel = 0;
               lookPitch = 0.0F;
               lookYaw = 0.0F;
               lastYaw = mc.player.getYRot();
               lastPitch = mc.player.getXRot();
               stepNanos = 0L;
               sent = null;
               if (input != null) {
                  input.tuning = IvfClientConfig.aircraftMouse();
                  input.assistedLevers = e instanceof Mi8Entity;
               }
            }

            if (e != null) {
               boolean menu = mc.screen != null;
               mouseToggle(menu);
               look(mc, e, menu);
               control(mc, e, true);
               tone(mc, e);
            } else {
               for (KeyMapping k : KEYS) {
                  while (k.consumeClick()) {
                  }
               }
            }
         } else {
            active = null;
            input = null;
            shown = null;
         }
      }
   }

   static void frame(RenderTickEvent event) {
      if (event.phase == Phase.START) {
         Minecraft mc = Minecraft.getInstance();
         if (active != null && input != null && mc.level != null && mc.player != null && !mc.isPaused() && Helicopters.flownBy(mc.player) == active) {
            control(mc, active, false);
         }
      }
   }

   private static void mouseToggle(boolean menu) {
      while (MOUSE_STICK.consumeClick()) {
         if (!menu) {
            input.mouseStick(!input.mouseStick);
         }
      }
   }

   private static void control(Minecraft mc, AircraftEntity e, boolean tick) {
      long now = System.nanoTime();
      double dt = stepNanos == 0L ? 0.05 : Math.min(0.1, (now - stepNanos) / 1.0E9);
      if (tick || !(dt < 0.012)) {
         stepNanos = now;
         boolean menu = mc.screen != null;
         HelicopterControlInput.Keys k = HELD;
         k.clear();
         mouseToggle(menu);
         int start1 = 0;
         int start2 = 0;

         while (ENGINE_1.consumeClick()) {
            start1++;
         }

         while (ENGINE_2.consumeClick()) {
            start2++;
         }

         if (!menu) {
            if (input.assisted()) {
               int presses = ENGINE_1.same(ENGINE_2) ? Math.max(start1, start2) : start1 + start2;
               if (presses % 2 == 1) {
                  input.toggleEngine(0);
               }
            } else {
               for (int i = 0; i < start1; i++) {
                  input.toggleEngine(0);
               }

               for (int i = 0; i < start2; i++) {
                  input.toggleEngine(1);
               }
            }
         }

         while (SCAS.consumeClick()) {
            if (!menu) {
               input.toggleAid(1);
            }
         }

         while (ATTITUDE_HOLD.consumeClick()) {
            if (!menu) {
               input.toggleAid(2);
            }
         }

         while (HEADING_HOLD.consumeClick()) {
            if (!menu) {
               input.toggleAid(4);
            }
         }

         while (HOVER_HOLD.consumeClick()) {
            if (!menu) {
               input.toggleAid(8);
            }
         }

         while (TRIM_RESET.consumeClick()) {
            if (!menu) {
               k.trimReset = true;
            }
         }

         for (KeyMapping m : KEYS) {
            if (m != TRIM_RESET
               && m != MOUSE_STICK
               && m != ENGINE_1
               && m != ENGINE_2
               && m != SCAS
               && m != ATTITUDE_HOLD
               && m != HEADING_HOLD
               && m != HOVER_HOLD) {
               while (m.consumeClick()) {
               }
            }
         }

         if (!menu) {
            k.collectiveUp = held(COLLECTIVE_UP);
            k.collectiveDown = held(COLLECTIVE_DOWN);
            k.cyclicForward = held(CYCLIC_FORWARD);
            k.cyclicAft = held(CYCLIC_AFT);
            k.cyclicLeft = held(CYCLIC_LEFT);
            k.cyclicRight = held(CYCLIC_RIGHT);
            k.pedalLeft = held(PEDAL_LEFT);
            k.pedalRight = held(PEDAL_RIGHT);
            k.trimRelease = held(TRIM_RELEASE);
            k.leversUp = held(LEVERS_UP);
            k.leversDown = held(LEVERS_DOWN);
            k.rotorBrake = held(ROTOR_BRAKE);
            k.wheel = wheel;
            if (input.assisted() && MouseAim.superb()) {
               Options o = mc.options;
               k.collectiveUp = o.keyUp.isDown();
               k.collectiveDown = o.keyDown.isDown() || held(COLLECTIVE_DOWN);
               k.cyclicForward = k.cyclicAft = k.cyclicLeft = k.cyclicRight = k.pedalLeft = k.pedalRight = false;
               boolean jump = o.keyJump.isDown();
               if (jump && !hoverKey) {
                  RATES.hover = !RATES.hover;
                  mc.gui.setOverlayMessage(Component.translatable(RATES.hover ? "message.ivf_aircraft.hover_on" : "message.ivf_aircraft.hover_off"), false);
               }

               hoverKey = jump;
            }
         }

         wheel = 0;
         if (awaiting) {
            if (tick && ticks - helloAt >= 20L) {
               helloAt = ticks;
               HelicopterNetwork.CHANNEL.sendToServer(new HelicopterNetwork.Controls(e.getId(), sequence++, true, input.snapshot()));
            }
         } else {
            input.tuning = IvfClientConfig.aircraftMouse();
            if (mi8Arcade(e)) {
               BodyState root = root(e);
               if (root != null) {
                  MouseAim.fly(e, root.rotation().rotate(Vec3.Z));
               }

               MouseAim.freeLook(!menu && FREE_LOOK.isDown());
               mi8Keys(mc, e, k, menu, dt);
            } else {
               arcadeInput = null;
               askUp = 0.0;
               askSide = 0.0;
               askForward = 0.0;
               arcade(e, menu, dt);
            }

            input.step(dt, k);
            HelicopterControls state = input.snapshot();
            if (tick || !state.equals(sent)) {
               HelicopterNetwork.CHANNEL.sendToServer(new HelicopterNetwork.Controls(e.getId(), sequence++, false, state));
               sent = state;
            }
         }
      }
   }

   private static void arcade(AircraftEntity e, boolean menu, double dt) {
      BodyState root = root(e);
      if (root != null) {
         MouseAim.fly(e, root.rotation().rotate(Vec3.Z));
      }

      MouseAim.freeLook(!menu && FREE_LOOK.isDown());
      if (MouseAim.superb()) {
         double[] mouse = MouseAim.takeTravel();
         if (root != null && !menu && input.assisted() && input.mouseStick) {
            Options o = Minecraft.getInstance().options;
            double roll = (o.keyRight.isDown() ? 1 : 0) - (o.keyLeft.isDown() ? 1 : 0);
            boolean mi8 = e instanceof Mi8Entity;
            double maxPitch = mi8 ? Mi8Assist.MAX_PITCH : 0.55;
            double maxRoll = mi8 ? Mi8Assist.MAX_BANK : 0.65;
            double yawRate = mi8 ? Mi8Assist.YAW_RATE : 0.85;
            HelicopterRateScheme.Command c = RATES.step(
               dt, mouse[1], roll, mouse[0], e.standsOnWheels(), root.rotation(), root.angularVelocity(), root.linearVelocity(), maxPitch, maxRoll, yawRate
            );
            input.aim(c.pitch(), c.roll(), c.pedals());
         } else {
            input.clearAim();
            RATES.reset();
         }
      } else if (root != null && !menu && input.assisted() && input.mouseStick && MouseAim.on()) {
         double maxPitch = e instanceof Mi8Entity ? Mi8Assist.MAX_PITCH : 0.55;
         HelicopterMouseAim.Command c = HelicopterMouseAim.command(root.rotation(), root.linearVelocity(), MouseAim.aim(), maxPitch);
         input.aim(c.pitch(), c.roll(), c.pedals());
      } else {
         input.clearAim();
      }
   }

   private static boolean mi8Arcade(AircraftEntity e) {
      return e instanceof Mi8Entity && input != null && input.assisted() && input.mouseStick && MouseAim.on();
   }

   private static double ramp(double v, double to, double dt) {
      double d = dt / 0.16;
      return Math.abs(to - v) < d ? to : v + Math.signum(to - v) * d;
   }

   private static void mi8Keys(Minecraft mc, AircraftEntity e, HelicopterControlInput.Keys k, boolean menu, double dt) {
      Options o = mc.options;
      int yaw = 0;
      int f = 0;
      int s = 0;
      int u = 0;
      if (!menu) {
         f = (!o.keyUp.isDown() && !held(CYCLIC_FORWARD) ? 0 : 1) - (!o.keyDown.isDown() && !held(CYCLIC_AFT) ? 0 : 1);
         s = (!o.keyRight.isDown() && !held(PEDAL_RIGHT) ? 0 : 1) - (!o.keyLeft.isDown() && !held(PEDAL_LEFT) ? 0 : 1);
         u = (!o.keyJump.isDown() && !held(COLLECTIVE_UP) ? 0 : 1) - (held(COLLECTIVE_DOWN) ? 1 : 0);
         yaw = (held(CYCLIC_RIGHT) ? 1 : 0) - (held(CYCLIC_LEFT) ? 1 : 0);
      }

      askForward = ramp(askForward, f, dt);
      askSide = ramp(askSide, s, dt);
      askUp = ramp(askUp, u, dt);
      if (yaw != 0) {
         MouseAim.turn(yaw * 55 * dt);
      }

      k.collectiveUp = u > 0;
      k.collectiveDown = u < 0;
      k.cyclicForward = k.cyclicAft = k.cyclicLeft = k.cyclicRight = k.pedalLeft = k.pedalRight = false;
      BodyState root = root(e);
      if (root == null) {
         arcadeInput = null;
         input.clearAim();
      } else {
         arcadeInput = new HelicopterArcadeFlight.Input(MouseAim.flownAim(dt), askForward, askSide, askUp, ahead(mc, root));
         HelicopterMouseAim.Command c = HelicopterMouseAim.command(root.rotation(), root.linearVelocity(), MouseAim.aim(), 1.0);
         boolean ground = e.standsOnWheels();
         input.aim(
            -0.75 * askForward, ground ? 0.0 : Mth.clamp(c.roll() + 0.5 * askSide, -1.0, 1.0), ground && f == 0 ? 0.0 : c.pedals() * (ground ? 0.35 : 1.0)
         );
      }
   }

   private static double ahead(Minecraft mc, BodyState root) {
      Vec3 v = root.linearVelocity();
      double speed = Math.hypot(v.x(), v.z());
      double top = Double.NEGATIVE_INFINITY;
      if (!(speed < 6.0) && mc.level != null) {
         Vec3 p = root.position();

         for (double t = 0.3; t <= 2.5; t += 0.55) {
            double g = Surface.top(mc.level, p.x() + v.x() * t, p.z() + v.z() * t);
            if (g > top) {
               top = g;
            }
         }

         return top;
      } else {
         return top;
      }
   }

   private static BodyState root(AircraftEntity e) {
      try {
         return rootOf(e);
      } catch (IllegalStateException var2) {
         return null;
      }
   }

   private static BodyState rootOf(AircraftEntity e) {
      if (e instanceof Ah1zEntity a) {
         return a.assembly().owner().physics().state(a.assembly().fuselage());
      } else {
         return e instanceof Mi8Entity m ? m.assembly().owner().physics().state(m.assembly().fuselage()) : null;
      }
   }

   private static void look(Minecraft mc, AircraftEntity e, boolean menu) {
      LocalPlayer p = mc.player;
      freeLook = !menu && (!input.mouseStick || FREE_LOOK.isDown());
      if (freeLook) {
         lookYaw = Mth.clamp(lookYaw + Mth.wrapDegrees(p.getYRot() - lastYaw), -160.0F, 160.0F);
         lookPitch = Mth.clamp(lookPitch + p.getXRot() - lastPitch, -80.0F, 80.0F);
         BikeHeadLook.Angles stops = BikeHeadLook.Limits.SU25_PILOT.limit(lookYaw, lookPitch);
         lookYaw = (float)stops.yaw();
         lookPitch = (float)stops.pitch();
      } else {
         float keep = (float)Math.exp(-0.33333333333333337);
         lookYaw *= keep;
         lookPitch *= keep;
         if (Math.abs(lookYaw) < 0.05F) {
            lookYaw = 0.0F;
         }

         if (Math.abs(lookPitch) < 0.05F) {
            lookPitch = 0.0F;
         }
      }

      p.setYRot(e.getYRot() + lookYaw);
      p.yRotO = p.getYRot();
      p.setXRot(Mth.clamp(lookPitch, -90.0F, 90.0F));
      p.xRotO = p.getXRot();
      p.setYHeadRot(p.getYRot());
      lastYaw = p.getYRot();
      lastPitch = p.getXRot();
   }

   private static void tone(Minecraft mc, AircraftEntity e) {
      if (!mc.isPaused() && mc.screen == null) {
         if (!(e instanceof Ah1zEntity) || AircraftWarningClient.playingFlags == 0) {
            HelicopterInstruments i = instruments(e);
            if (i != null) {
               int bits = HelicopterCautions.evaluate(i, Helicopters.spec(e).limits());
               SoundEvent sound = (SoundEvent)SoundEvents.NOTE_BLOCK_BIT.value();
               if ((bits & 1) != 0) {
                  if (ticks % 4L == 0L) {
                     mc.getSoundManager().play(SimpleSoundInstance.forUI(sound, ticks % 8L == 0L ? 0.6F : 0.75F, 0.45F));
                     warningBeepsStarted++;
                  }
               } else if (HelicopterCautions.warning(bits)) {
                  long t = ticks % 10L;
                  if (t == 0L || t == 3L) {
                     mc.getSoundManager().play(SimpleSoundInstance.forUI(sound, 1.4F, 0.4F));
                     warningBeepsStarted++;
                  }
               }
            }
         }
      }
   }

   static enum Context implements AircraftClient.TypeContext {
      PILOT;

      public boolean isActive() {
         Minecraft mc = Minecraft.getInstance();
         return mc.screen == null && mc.player != null && Helicopters.flownBy(mc.player) != null;
      }
   }
}
