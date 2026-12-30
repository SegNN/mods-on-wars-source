package ivf.forge;

import ivf.aircraft.frame.MouseStickTuning;
import ivf.forge.aircraft.mi8.Mi8Entity;
import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.ForgeConfigSpec.BooleanValue;
import net.minecraftforge.common.ForgeConfigSpec.Builder;
import net.minecraftforge.common.ForgeConfigSpec.ConfigValue;
import net.minecraftforge.common.ForgeConfigSpec.DoubleValue;
import net.minecraftforge.common.ForgeConfigSpec.EnumValue;
import net.minecraftforge.common.ForgeConfigSpec.IntValue;

public final class IvfClientConfig {
   public static final ForgeConfigSpec SPEC;
   public static final DoubleValue WEAPON_SHAKE;
   public static final DoubleValue HEADLIGHT_STRENGTH;
   public static final DoubleValue PILOT_CAMERA_MOTION;
   public static final DoubleValue HEAT_HAZE;
   public static final DoubleValue BODY_INERTIA;
   public static final BooleanValue SOUND_DELAY;
   public static final BooleanValue DISTANT_SOUND_FILTER;
   public static final BooleanValue RADIO_OTHERS;
   public static final BooleanValue FAR_VEHICLES;
   public static final BooleanValue DASHBOARD_VISIBLE;
   public static final BooleanValue HIT_PANEL_VISIBLE;
   public static final IntValue DASHBOARD_SCALE;
   public static final IntValue DASHBOARD_X;
   public static final IntValue DASHBOARD_Y;
   public static final EnumValue<IvfClientConfig.DashboardCorner> DASHBOARD_CORNER;
   public static final BooleanValue HOVER_HINTS;
   public static final BooleanValue BOARDING_ANIMATION;
   public static final BooleanValue BOARDING_HELP;
   public static final BooleanValue CHASE_RECENTER;
   public static final BooleanValue CHASE_FOV_KICK;
   public static final BooleanValue COCKPIT_KEY_GUARD;
   public static final ConfigValue<List<? extends String>> COCKPIT_KEYS_ALLOW;
   public static final ConfigValue<List<? extends String>> BOARDING_SEEN;
   public static final DoubleValue CHASE_DISTANCE;
   public static final DoubleValue CHASE_RECENTER_DELAY;
   public static final DoubleValue ENGINE_VOLUME;
   public static final DoubleValue WEAPON_VOLUME;
   public static final DoubleValue AIRCRAFT_MOUSE_SENSITIVITY;
   public static final DoubleValue AIRCRAFT_MOUSE_SMOOTHING;
   public static final EnumValue<IvfClientConfig.FlightMode> FLIGHT_MODE;
   public static final EnumValue<IvfClientConfig.FlightMode> HELICOPTER_FLIGHT_MODE;
   public static final EnumValue<IvfClientConfig.FlightMode> MI8_FLIGHT_MODE;
   public static final IntValue FLIGHT_REVISION;
   public static final DoubleValue ARCADE_AIM_SENSITIVITY;
   public static final DoubleValue ARCADE_G_LIMIT;
   public static final DoubleValue SUPERB_MOUSE_SENSITIVITY;
   public static final DoubleValue ARCADE_AIM_SMOOTHING;
   public static final DoubleValue ARCADE_COCKPIT_SENSITIVITY;
   public static final DoubleValue RADIO_OTHERS_VOLUME;
   public static final ConfigValue<List<? extends String>> RADIO_PRESETS;
   public static final IntValue AIRCRAFT_KEY_LAYOUT;
   public static final BooleanValue FLIGHT_HINTS;
   public static final IntValue PLANE_MOUSE_MODE;

   public static MouseStickTuning aircraftMouse() {
      try {
         return new MouseStickTuning((Double)AIRCRAFT_MOUSE_SENSITIVITY.get(), (Double)AIRCRAFT_MOUSE_SMOOTHING.get());
      } catch (IllegalStateException var1) {
         return MouseStickTuning.DEFAULT;
      }
   }

   public static EnumValue<IvfClientConfig.FlightMode> flightMode(boolean helicopter) {
      return helicopter ? HELICOPTER_FLIGHT_MODE : FLIGHT_MODE;
   }

   public static EnumValue<IvfClientConfig.FlightMode> flightMode(Entity flown, boolean winged) {
      return flown instanceof Mi8Entity ? MI8_FLIGHT_MODE : flightMode(!winged);
   }

   public static void migrateFlight() {
      try {
         if ((Integer)FLIGHT_REVISION.get() >= 218) {
            return;
         }

         HELICOPTER_FLIGHT_MODE.set(
            FLIGHT_REVISION.get() == 0
               ? (FLIGHT_MODE.get() == IvfClientConfig.FlightMode.ARCADE ? IvfClientConfig.FlightMode.SUPERB : (IvfClientConfig.FlightMode)FLIGHT_MODE.get())
               : (IvfClientConfig.FlightMode)HELICOPTER_FLIGHT_MODE.get()
         );
         FLIGHT_MODE.set(IvfClientConfig.FlightMode.ARCADE);
         FLIGHT_REVISION.set(218);
         SPEC.save();
      } catch (IllegalStateException var1) {
      }
   }

   private IvfClientConfig() {
   }

   static {
      Builder builder = new Builder();
      WEAPON_SHAKE = builder.comment(
            "Weapon and explosion camera shake strength, including handheld launchers. 0 disables it; 1 is the default. Gun and arm animation remains visible."
         )
         .defineInRange("weaponShake", 1.0, 0.0, 2.0);
      HEADLIGHT_STRENGTH = builder.comment(
            "How strong the light of the vehicle headlights is on the ground and in the air (the beams): 1 is the default, 0.2 is faint, 2 is twice as strong."
         )
         .defineInRange("headlightStrength", 1.0, 0.2, 2.0);
      HEAT_HAZE = builder.comment(
            "How strongly hot air (jet wakes, exhausts, hot engine decks, fires) makes what lies behind it shimmer: 0 turns the heat haze off, 1 is the default, 2 twice as strong."
         )
         .defineInRange("heatHaze", 1.0, 0.0, 2.0);
      SOUND_DELAY = builder.comment("Delay vehicle sounds by the distance to the listener, at 343 metres per second.").define("soundPropagationDelay", true);
      DISTANT_SOUND_FILTER = builder.comment("Progressively absorb high frequencies of distant vehicle sounds using OpenAL EFX.")
         .define("distantSoundFilter", true);
      HIT_PANEL_VISIBLE = builder.comment(
            "Show the hit panel (the replay of a shot at a vehicle) at the top left. Also a switch in the client settings of the vehicle menu."
         )
         .define("hitPanelVisible", true);
      HOVER_HINTS = builder.comment(
            "Name what a click does (open the hatch, take the wheel, a seat and its role) beside the crosshair when looking at a vehicle. Also a switch on the client page of /ivf mode."
         )
         .define("vehicleActionHints", true);
      FAR_VEHICLES = builder.comment("round 281: draw the vehicles beyond the loaded chunks on the land the Voxy mod draws.").define("farVehicles", true);
      BOARDING_ANIMATION = builder.comment(
            "round 193: draw a player climbing into his seat, the own camera with him. Only the picture: he has his seat and its controls at once."
         )
         .define("boardingAnimation", true);
      BOARDING_HELP = builder.comment(
            "Show the controls card for a few seconds the first time one takes a seat of each kind; closing it with its key turns this off (it can always be held up with its key)."
         )
         .define("boardingHelp", true);
      BOARDING_SEEN = builder.comment("The kinds of seat whose controls card was already shown once; it is not shown for them again.")
         .defineListAllowEmpty(List.of("boardingHelpSeen"), List::of, o -> o instanceof String);
      builder.push("camera");
      PILOT_CAMERA_MOTION = builder.comment("Su-25 pilot head inertia and engine vibration. 0 disables it, 1 is the default. Does not change flight physics.")
         .defineInRange("pilotMotion", 1.0, 0.0, 2.0);
      BODY_INERTIA = builder.comment(
            "round 239: how far the head goes with the brakes and the throttle of a ground vehicle. 0 turns it off, 1 is the default. Never in a sight."
         )
         .defineInRange("bodyInertia", 1.0, 0.0, 2.0);
      CHASE_DISTANCE = builder.comment(
            "Distance of the third-person vehicle camera, as a multiple of the automatic one. The mouse wheel changes it while riding in third person."
         )
         .defineInRange("distance", 1.0, 0.5, 2.5);
      CHASE_RECENTER = builder.comment("Swing the third-person camera back behind a moving vehicle after the mouse has been still for a while.")
         .define("autoRecenter", true);
      CHASE_RECENTER_DELAY = builder.comment("Seconds without mouse movement before the camera swings back behind the vehicle.")
         .defineInRange("recenterDelay", 1.2, 0.3, 10.0);
      CHASE_FOV_KICK = builder.comment("Widen the field of view a little with speed in the chase view.").define("speedFov", true);
      builder.pop();
      builder.push("audio");
      ENGINE_VOLUME = builder.comment("Volume of engines, starts, stops and doors, on top of the vanilla 'Friendly Creatures' slider.")
         .defineInRange("engineVolume", 1.0, 0.0, 2.0);
      WEAPON_VOLUME = builder.comment("Volume of mounted weapons, hits and explosions, on top of the vanilla 'Players' slider.")
         .defineInRange("weaponVolume", 1.0, 0.0, 2.0);
      RADIO_OTHERS = builder.comment(
            "round 154: hear the radio of other players' vehicles (the radio of one's own vehicle always plays). Its volume follows the vanilla 'Jukebox/Note Blocks' slider."
         )
         .define("radioOthers", true);
      RADIO_OTHERS_VOLUME = builder.comment(
            "round 168: volume of other players' vehicle radios, 0..1, on top of their own volume (the '- 60% +' under 'Other radios' on the radio panel)."
         )
         .defineInRange("radioOthersVolume", 1.0, 0.0, 1.0);
      RADIO_PRESETS = builder.comment(
            "round 168: the radio panel's presets 1-6 (a right click on a preset keeps what plays): station:NAME, a link or a YouTube link; empty = the server's station of that number."
         )
         .defineList("radioPresets", List.of("", "", "", "", "", ""), o -> o instanceof String s && s.length() <= 2000);
      builder.pop();
      builder.push("driverDashboard");
      DASHBOARD_VISIBLE = builder.define("visible", true);
      DASHBOARD_SCALE = builder.comment(
            "Physical pixels per dashboard pixel. Integer scales keep the font and stepped corners sharp; independent of Minecraft GUI scale."
         )
         .defineInRange("pixelScale", 2, 1, 4);
      DASHBOARD_CORNER = builder.defineEnum("corner", IvfClientConfig.DashboardCorner.BOTTOM_LEFT);
      DASHBOARD_X = builder.comment("Horizontal inset from the chosen screen corner, in physical pixels.").defineInRange("offsetX", 16, 0, 2048);
      DASHBOARD_Y = builder.comment("Vertical inset in physical pixels. Bottom corners avoid the vanilla hotbar when their horizontal bounds overlap.")
         .defineInRange("offsetY", 20, 0, 2048);
      builder.pop();
      builder.push("aircraft");
      COCKPIT_KEY_GUARD = builder.comment(
            "While seated in an aircraft's crew station, the keys that have nothing to do with flying do nothing (inventory, drop, swap hands, hotbar and its wheel, pick block, sprint, advancements, other mods' gameplay keys). IVF's keys, movement, attack and use, sneak, chat, the player list, the screenshot, fullscreen and perspective keys and voice chat keys always work."
         )
         .define("cockpitKeyGuard", true);
      COCKPIT_KEYS_ALLOW = builder.comment(
            "Keys that keep working in a crew station besides those: any piece of a key's name or category, any case, e.g. \"radiomod\" or \"key.tacz.aim\". Voice chat keys (voice, push to talk, mic, whisper, plasmovoice) need no entry."
         )
         .defineListAllowEmpty(List.of("cockpitKeysAllow"), List::of, o -> o instanceof String);
      AIRCRAFT_MOUSE_SENSITIVITY = builder.comment(
            "How far the mouse moves an aircraft's stick when it is flown with the mouse (the Su-25, the helicopters): 1 is the default, 0.25 a quarter as far, 3 three times. The keyboard stick is not changed."
         )
         .defineInRange("mouseSensitivity", 1.0, 0.25, 3.0);
      AIRCRAFT_MOUSE_SMOOTHING = builder.comment(
            "How smoothly an aircraft's stick follows the mouse: 0 at once, 0.5 the default (each aircraft's own lag, 0.05 s), 1 the smoothest (0.35 s lag). Does not change flight physics."
         )
         .defineInRange("mouseSmoothing", 0.5, 0.0, 1.0);
      FLIGHT_MODE = builder.comment(
            "Aircraft with wings. ARCADE (default): War Thunder's arcade: the aircraft flies to the circle the mouse moves, banks and levels by itself, without the air's physics (no stall, no sway), and lands easily; W / S pitch, A / D roll, Shift / Ctrl throttle. SUPERB: as Superb Warfare: the mouse up / down pitches and sideways turns the aircraft by as much as it moved (a still mouse holds it), A / D roll (the wings level by themselves), W / S throttle (helicopters: climb / descend, Space hover). REALISTIC: the mouse is the stick, with the air's physics. K in the cockpit switches between them."
         )
         .defineEnum("flightMode", IvfClientConfig.FlightMode.ARCADE);
      HELICOPTER_FLIGHT_MODE = builder.comment(
            "Helicopters: SUPERB (default), ARCADE (the mouse sets a direction, the instructor flies onto it) or REALISTIC; K in their cockpit."
         )
         .defineEnum("helicopterFlightMode", IvfClientConfig.FlightMode.SUPERB);
      MI8_FLIGHT_MODE = builder.comment(
            "The Mi-8 (round 268): ARCADE (default): the nose goes to the circle the mouse moves, W / S fly there and brake, A / D sideways, Space / Ctrl up and down, hands off it hangs. SUPERB and REALISTIC as for the other helicopters; K in its cockpit."
         )
         .defineEnum("mi8FlightMode", IvfClientConfig.FlightMode.ARCADE);
      FLIGHT_REVISION = builder.comment("Kept by the mod: the flight modes were last set for this round.").defineInRange("flightRevision", 0, 0, 10000);
      ARCADE_AIM_SMOOTHING = builder.comment("ARCADE: how softly the aircraft follows the circle, seconds (0 at once).")
         .defineInRange("arcadeAimSmoothing", 0.15, 0.0, 0.6);
      ARCADE_COCKPIT_SENSITIVITY = builder.comment("ARCADE: the mouse from the cockpit (first person), times the aim's sensitivity.")
         .defineInRange("arcadeCockpitSensitivity", 0.6, 0.2, 2.0);
      SUPERB_MOUSE_SENSITIVITY = builder.comment("SUPERB: how far the mouse turns the aircraft's nose, 1 = as far as it would turn the view.")
         .defineInRange("superbMouseSensitivity", 1.0, 0.25, 3.0);
      ARCADE_AIM_SENSITIVITY = builder.comment("ARCADE: how fast the mouse moves the aim, 1 as the view's own turn.")
         .defineInRange("arcadeAimSensitivity", 1.0, 0.25, 3.0);
      ARCADE_G_LIMIT = builder.comment("ARCADE: the g the instructor pulls at most in a fixed-wing aircraft.").defineInRange("arcadeGLimit", 6.0, 3.0, 8.0);
      FLIGHT_HINTS = builder.comment(
            "In the Su-25 and the F-16: a line over the hotbar that says what to do next and with which key (the start, the take-off, the gear, the weapons), and the weapons panel."
         )
         .define("flightHints", true);
      PLANE_MOUSE_MODE = builder.comment(
            "How the mouse flies the Su-25 and the F-16 (the mouse mode key, M, changes it): 0 aim, the aircraft flies where the mouse points; 1 cursor, it turns toward the cursor and flies level with it in the middle; 2 the mouse looks round, the arrows fly; 3 the mouse is the stick."
         )
         .defineInRange("planeMouseMode", 0, 0, 3);
      AIRCRAFT_KEY_LAYOUT = builder.comment(
            "The aeroplanes' key layout the keys were last moved to (1: W/S throttle, A/D pedals, F engines, Space brakes, E eject held, R weapon, Q flares). Each key still on its old default is moved once; set 0 to do it again."
         )
         .defineInRange("aircraftKeyLayout", 0, 0, 99);
      builder.pop();
      SPEC = builder.build();
   }

   public static enum DashboardCorner {
      BOTTOM_LEFT,
      BOTTOM_RIGHT,
      TOP_LEFT,
      TOP_RIGHT;
   }

   public static enum FlightMode {
      SUPERB,
      ARCADE,
      REALISTIC;
   }
}
