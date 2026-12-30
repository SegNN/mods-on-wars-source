package com.flpv.inbound;

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.ForgeConfigSpec.BooleanValue;
import net.minecraftforge.common.ForgeConfigSpec.Builder;
import net.minecraftforge.common.ForgeConfigSpec.DoubleValue;
import net.minecraftforge.common.ForgeConfigSpec.EnumValue;
import net.minecraftforge.common.ForgeConfigSpec.IntValue;
import org.apache.commons.lang3.tuple.Pair;

public final class InboundConfig {
   public static final int FAR_RANGE_MAX = 32000;
   public static final InboundConfig.Server SERVER;
   public static final ForgeConfigSpec SERVER_SPEC;
   public static final InboundConfig.Client CLIENT;
   public static final ForgeConfigSpec CLIENT_SPEC;
   public static final double GAME_WAVE_SPEED = 0.25;

   private InboundConfig() {
   }

   static {
      Pair var0 = new Builder().configure(InboundConfig.Server::new);
      SERVER = (InboundConfig.Server)var0.getLeft();
      SERVER_SPEC = (ForgeConfigSpec)var0.getRight();
      Pair var1 = new Builder().configure(InboundConfig.Client::new);
      CLIENT = (InboundConfig.Client)var1.getLeft();
      CLIENT_SPEC = (ForgeConfigSpec)var1.getRight();
   }

   public static final class Client {
      public final DoubleValue cameraShake;
      public final DoubleValue flash;
      public final DoubleValue screenEffects;
      public final BooleanValue hud;
      public final BooleanValue autoCamera;
      public final DoubleValue zoom;
      public final EnumValue<InboundConfig.Client.DustQuality> nukeDustQuality;
      public final EnumValue<InboundConfig.Client.Bloom> bloom;
      public final BooleanValue nukeTinnitus;
      public final BooleanValue soundMuffling;
      public final BooleanValue mapPrefetch;
      public final BooleanValue blastEffects;

      Client(Builder var1) {
         this.cameraShake = var1.comment("Camera shake strength (0: off). Aim is never disturbed: only the camera shakes.")
            .translation("inbound.config.camera_shake")
            .defineInRange("camera_shake", 1.0, 0.0, 2.0);
         this.flash = var1.comment("Brightness of the on-screen explosion flash (0: off).")
            .translation("inbound.config.flash")
            .defineInRange("flash", 1.0, 0.0, 1.0);
         this.screenEffects = var1.comment(
               new String[]{
                  "Strength of the blast concussion on screen (0: off): after a blast wave strong enough to stun, the picture blurs,",
                  "loses colour and darkens at the edges for one to three seconds. Also scaled by the vanilla Distortion Effects option."
               }
            )
            .translation("inbound.config.screen_effects")
            .defineInRange("screen_effects", 1.0, 0.0, 1.0);
         this.hud = var1.comment("Show your projectiles in flight and their time to impact.").translation("inbound.config.hud").define("hud", true);
         this.autoCamera = var1.comment(
               "The projectile camera turns on by itself at every launch: launch from the side, flight from on board, impact (Shift exits)."
            )
            .translation("inbound.config.auto_camera")
            .define("auto_camera", false);
         this.zoom = var1.comment("Designator binocular zoom.").translation("inbound.config.zoom").defineInRange("zoom", 4.0, 1.5, 10.0);
         this.nukeDustQuality = var1.comment(
               new String[]{
                  "Fireball, mushroom cloud (with the water column of a burst on water), the dust wall of a nuclear blast wave and",
                  "the dust and smoke pall after it (over water, spray and the base surge), as a volume: OFF / LOW / MEDIUM / HIGH.",
                  "LOW is lighter on a weak graphics card; MEDIUM and HIGH lower their own detail (not below LOW) while the volume takes more",
                  "than about 2 ms of graphics card time a frame, but not while Flashback exports a video.",
                  "OFF leaves only the dust close around you and falling ash: no dust wall, no pall or base surge, and it does not muffle",
                  "sounds. The fireball, the mushroom cloud and the water column stay, at LOW."
               }
            )
            .translation("inbound.config.nuke_dust_quality")
            .defineEnum("nuke_dust_quality", InboundConfig.Client.DustQuality.MEDIUM);
         this.bloom = var1.comment(
               new String[]{
                  "Glow around fire, fireballs, flashes and rocket flames: light scattered by the air around them; smoke in front",
                  "of the fire dims it. OFF / FAST / FULL. FAST works out the glow from a coarser image and is cheaper (about 0.25-0.4 ms a",
                  "frame against 0.3-0.7 ms for FULL at 2560x1600 on an RTX 4060); FULL is finer close to small and fine-detailed flames.",
                  "It does not change the light of the fire on the world and smoke."
               }
            )
            .translation("inbound.config.bloom")
            .defineEnum("bloom", InboundConfig.Client.Bloom.FAST);
         this.nukeTinnitus = var1.comment(
               new String[]{
                  "Hearing damage from a blast wave strong enough to hurt the ears (from about 0.75 psi): muffled hearing and",
                  "ringing ears that recover over game hours; from 5 psi torn eardrums, muffled for game weeks or until you die."
               }
            )
            .translation("inbound.config.nuke_tinnitus")
            .define("nuke_tinnitus", true);
         this.soundMuffling = var1.comment(
               new String[]{
                  "Strike sounds lose high tones with distance and are muffled behind hills and walls, with or without Sound Physics Remastered;",
                  "inside the nuclear dust pall, distant sounds are muffled too."
               }
            )
            .translation("inbound.config.sound_muffling")
            .define("sound_muffling", true);
         this.mapPrefetch = var1.comment(
               new String[]{
                  "Terrain of the targeting map around the player is prepared in advance (from Distant Horizons) while a designator",
                  "is in the inventory or the map was opened in this world, so the map opens instantly."
               }
            )
            .translation("inbound.config.map_prefetch")
            .define("map_prefetch", true);
         this.blastEffects = var1.comment(
               new String[]{
                  "Inbound shows and plays its own strike blasts: flash, fireball, smoke, dust, debris, the blast wave, its sound and echo,",
                  "the jolt and hearing loss, and the bunker bomb's impact, ground tremor, gas vent and collapse. Turning this off hides these",
                  "effects but does not make another mod replace them. Only",
                  "this player's picture and sound change: destruction and damage are the server's. Air defence hits and nuclear",
                  "blasts stay Inbound's."
               }
            )
            .translation("inbound.config.blast_effects")
            .define("blast_effects", true);
      }

      public static enum Bloom {
         OFF,
         FAST,
         FULL;
      }

      public static enum DustQuality {
         OFF,
         LOW,
         MEDIUM,
         HIGH;
      }
   }

   public static enum ScalePreset {
      GAME,
      REAL,
      CUSTOM;

      public double flight(double var1) {
         return switch (this) {
            case GAME -> 0.0;
            case REAL -> 1.0;
            case CUSTOM -> var1;
         };
      }

      public double wave(double var1) {
         return switch (this) {
            case GAME -> 0.25;
            case REAL -> 1.0;
            case CUSTOM -> var1;
         };
      }

      public double radii(double var1) {
         return this == CUSTOM ? var1 : 1.0;
      }
   }

   public static final class Server {
      public final EnumValue<InboundConfig.ScalePreset> scalePreset;
      public final DoubleValue flightSpeed;
      public final BooleanValue blockDamage;
      public final BooleanValue shatterGlass;
      public final BooleanValue fire;
      public final BooleanValue debrisStay;
      public final BooleanValue collapse;
      public final BooleanValue siren;
      public final IntValue maxSalvo;
      public final IntValue maxSpread;
      public final IntValue maxActivePerPlayer;
      public final IntValue aimRange;
      public final IntValue mapRange;
      public final BooleanValue designatorForEveryone;
      public final BooleanValue mapPlayers;
      public final BooleanValue sightRules;
      public final IntValue sightMemory;
      public final BooleanValue launchNearPlayer;
      public final IntValue droneFlightTime;
      public final IntValue missileFlightTime;
      public final IntValue bomberFlightTime;
      public final IntValue loiterTime;
      public final BooleanValue carrierNukes;
      public final BooleanValue nukeEnabled;
      public final BooleanValue nukeOpsOnly;
      public final IntValue nukeDefaultYield;
      public final IntValue nukeMaxYield;
      public final IntValue nukeLimitRevision;
      public final DoubleValue nukeEffectsScale;
      public final DoubleValue nukeWaveSpeed;
      public final BooleanValue nukeBlockDamage;
      public final BooleanValue nukeFires;
      public final BooleanValue nukeTreeFall;
      public final BooleanValue nukeCrater;
      public final BooleanValue nukeFallout;
      public final BooleanValue nukeRadiation;
      public final BooleanValue nukeMobRadiation;
      public final BooleanValue nukeBlackRain;
      public final IntValue nukeFlightTime;
      public final BooleanValue nukeFarZone;
      public final IntValue nukeRuinThreads;
      public final IntValue nukeMaxFires;
      public final IntValue nukeWarningRadius;
      public final IntValue nukeSecondKeyDistance;
      public final IntValue nukeSecondKeyWindow;
      public final BooleanValue gridEnabled;
      public final IntValue gridNodeRadius;
      public final IntValue gridMaxRadius;
      public final DoubleValue gridCascadeSpeed;
      public final IntValue gridRestoreMinutes;
      public final IntValue gridRestoreSpread;
      public final BooleanValue gridNuke;
      public final IntValue workBudgetMs;
      public final IntValue farRange;
      public final IntValue samRails;
      public final IntValue samReloadSeconds;

      public double flightSpeed() {
         return ((InboundConfig.ScalePreset)this.scalePreset.get()).flight((Double)this.flightSpeed.get());
      }

      public double waveSpeed() {
         return ((InboundConfig.ScalePreset)this.scalePreset.get()).wave((Double)this.nukeWaveSpeed.get());
      }

      public double effectsScale() {
         return ((InboundConfig.ScalePreset)this.scalePreset.get()).radii((Double)this.nukeEffectsScale.get());
      }

      Server(Builder var1) {
         var1.translation("inbound.config.scale").push("scale");
         this.scalePreset = var1.comment(
               new String[]{
                  "GAME (default): game flight speeds and heights, full nuclear radii, distant nuclear wave at 0.25 of sound speed.",
                  "REAL: reference flight speeds and heights, full nuclear radii and physical wave timing. Flight and air defense use a game model.",
                  "CUSTOM uses flight_speed, nuclear.wave_speed and nuclear.effects_scale as set; effects_scale below 1 shrinks nuclear effects."
               }
            )
            .translation("inbound.config.scale_preset")
            .defineEnum("scale_preset", InboundConfig.ScalePreset.GAME);
         this.flightSpeed = var1.comment(
               new String[]{
                  "Works with scale_preset = CUSTOM. Flight speeds and altitudes: 0 is the game values (not true to life: slower",
                  "and lower, so that the approach is seen within a few hundred blocks), 1 is true to life, in between each weapon",
                  "goes the same share of the way on a log scale. Changes cruise and dive speed, route altitude, B-2 release",
                  "altitude, SAM missile speed and the Grad launch speed (a Grad launched from afar starts further away); turns and climb rates stay game values, the flight time",
                  "settings stay, so a faster weapon starts further away."
               }
            )
            .translation("inbound.config.flight_speed")
            .defineInRange("flight_speed", 0.0, 0.0, 1.0);
         var1.pop();
         var1.translation("inbound.config.world").push("world");
         this.blockDamage = var1.comment("Blasts destroy blocks. Off: they still hurt players and mobs. Nuclear strikes use nuclear.block_damage.")
            .translation("inbound.config.block_damage")
            .define("block_damage", false);
         this.shatterGlass = var1.comment("The blast wave breaks glass beyond the crater wherever outside air reaches it.")
            .translation("inbound.config.shatter_glass")
            .define("shatter_glass", false);
         this.fire = var1.comment("Conventional blasts and burning debris start fires.").translation("inbound.config.fire").define("fire", false);
         this.debrisStay = var1.comment(
               "Ground clods stay as blocks on loose ground; large airframe parts and burning debris can also remain. Small chips disperse. Off: all debris disappears on landing. Fire still needs fuel."
            )
            .translation("inbound.config.debris_stay")
            .define("debris_stay", true);
         this.collapse = var1.comment("An underground blast brings down the roof of the cavity above it.")
            .translation("inbound.config.collapse")
            .define("collapse", true);
         this.siren = var1.comment("Air raid siren and on-screen warning for players within 350 blocks of the target.")
            .translation("inbound.config.siren")
            .define("siren", true);
         var1.pop();
         var1.translation("inbound.config.launch").push("launch");
         this.maxSalvo = var1.comment("Largest number of rounds in one salvo.").translation("inbound.config.max_salvo").defineInRange("max_salvo", 30, 1, 100);
         this.maxSpread = var1.comment("Largest salvo spread, blocks.").translation("inbound.config.max_spread").defineInRange("max_spread", 150, 0, 500);
         this.maxActivePerPlayer = var1.comment(
               new String[]{
                  "How many rounds one player may have in progress (in flight and not yet fired in salvos) for a new order",
                  "to be accepted; operators are not limited. 0: no limit."
               }
            )
            .translation("inbound.config.max_active_per_player")
            .defineInRange("max_active_per_player", 0, 0, 100000);
         this.aimRange = var1.comment("Designator binoculars range, blocks.").translation("inbound.config.aim_range").defineInRange("aim_range", 400, 32, 1024);
         this.mapRange = var1.comment(
               new String[]{
                  "Range of strikes at a place picked on the targeting map, blocks (horizontal distance from the player).",
                  "The server loads the target area and generates it where nobody has been: the larger the range, the more new terrain."
               }
            )
            .translation("inbound.config.map_range")
            .defineInRange("map_range", 10000, 256, 1000000);
         this.designatorForEveryone = var1.comment("The designator works for every player, not only operators.")
            .translation("inbound.config.designator_for_everyone")
            .define("designator_for_everyone", true);
         this.mapPlayers = var1.comment(
               new String[]{
                  "The targeting map shows players in the same dimension (within map_range, except invisible players and spectators):",
                  "teammates (/team) always, others where they were last seen (with sight_rules) or all of them (without).",
                  "Off: the map does not draw them; the player target list on the console stays."
               }
            )
            .translation("inbound.config.map_players")
            .define("map_players", true);
         this.sightRules = var1.comment(
               new String[]{
                  "Spotting: the designator strikes another player or aircraft only if the shooter or their /team sees it now or saw it",
                  "within sight_memory, directly or through their projectile camera; one seen earlier is struck at its last known place.",
                  "The map shows others the same way. /inbound from operators and the console ignores these rules."
               }
            )
            .translation("inbound.config.sight_rules")
            .define("sight_rules", true);
         this.sightMemory = var1.comment("How many seconds a player and their team remember a spotted player or aircraft.")
            .translation("inbound.config.sight_memory")
            .defineInRange("sight_memory", 30, 0, 600);
         this.launchNearPlayer = var1.comment(
               "Shaheds and missiles take off from a mobile launcher near the player who launched them (off: they come in from afar)."
            )
            .translation("inbound.config.launch_near_player")
            .define("launch_near_player", true);
         this.droneFlightTime = var1.comment(
               "Shahed flight from launch to target, seconds: a detour and an attack run from behind (never shorter than the direct path)."
            )
            .translation("inbound.config.drone_flight_time")
            .defineInRange("drone_flight_time", 50, 5, 600);
         this.missileFlightTime = var1.comment("Cruise missile flight from launch to target, seconds (never shorter than the direct path).")
            .translation("inbound.config.missile_flight_time")
            .defineInRange("missile_flight_time", 30, 5, 600);
         this.bomberFlightTime = var1.comment("B-2 approach until bomb release, seconds.")
            .translation("inbound.config.bomber_flight_time")
            .defineInRange("bomber_flight_time", 40, 5, 600);
         this.loiterTime = var1.comment("How long a Lancet circles over the target before diving, seconds (±20% for each one in a salvo).")
            .translation("inbound.config.loiter_time")
            .defineInRange("loiter_time", 25, 0, 600);
         var1.pop();
         var1.translation("inbound.config.nuclear").push("nuclear");
         this.nukeEnabled = var1.comment("Nuclear weapons are available: the ICBM, nuclear warheads and /inbound nuke.")
            .translation("inbound.config.nuke_enabled")
            .define("enabled", true);
         this.nukeOpsOnly = var1.comment("Only operators can launch nuclear strikes. Off: other players need a second key from a player nearby.")
            .translation("inbound.config.nuke_ops_only")
            .define("ops_only", true);
         this.nukeDefaultYield = var1.comment(
               "Yield of /inbound nuke without a number, kt (15 is Hiroshima). On the console the yield is chosen with a button."
            )
            .translation("inbound.config.nuke_default_yield")
            .defineInRange("default_yield", 15, 1, 25);
         this.nukeMaxYield = var1.comment("Largest yield, kt.").translation("inbound.config.nuke_max_yield").defineInRange("max_yield", 25, 1, 25);
         this.nukeLimitRevision = var1.comment("Warhead limit migration revision. The former default of 15 kt is raised once to 25 kt.")
            .defineInRange("limits_revision", 1, 1, 2);
         this.nukeEffectsScale = var1.comment(
               "Works with scale.scale_preset = CUSTOM. Scale of all radii: 1.0 is true to life (1 block = 1 m); lower for small worlds."
            )
            .translation("inbound.config.nuke_effects_scale")
            .defineInRange("effects_scale", 1.0, 0.005, 1.0);
         this.nukeWaveSpeed = var1.comment(
               new String[]{
                  "Works with scale.scale_preset = CUSTOM. Speed of the blast wave and its dust wall away from the fireball,",
                  "as a share of the speed of sound (1.0 is true to life, 0.25 is the GAME preset). Lower is not true to life: it",
                  "gives the server more time to build ruins ahead of the wave and lets players watch the wall roll in. Near the",
                  "fireball the wave is always true to life; beyond the dust wall only the sound travels on, at the speed of sound."
               }
            )
            .translation("inbound.config.nuke_wave_speed")
            .defineInRange("wave_speed", 0.25, 0.15, 1.0);
         this.nukeBlockDamage = var1.comment("The blast wave destroys buildings and trees. Off: no ruins and no crater.")
            .translation("inbound.config.nuke_block_damage")
            .define("block_damage", false);
         this.nukeFires = var1.comment("Legacy option. Nuclear detonations no longer ignite fires.")
            .translation("inbound.config.nuke_fires")
            .define("fires", false);
         this.nukeTreeFall = var1.comment("Tree trunks fall whole, away from ground zero.")
            .translation("inbound.config.nuke_tree_fall")
            .define("tree_fall", true);
         this.nukeCrater = var1.comment("A ground burst digs a crater.").translation("inbound.config.nuke_crater").define("crater", true);
         this.nukeFallout = var1.comment("Radioactive fallout: the trail downwind of a ground burst and what black rain washes down after any burst.")
            .translation("inbound.config.nuke_fallout")
            .define("fallout", true);
         this.nukeRadiation = var1.comment("Radiation dose and radiation sickness for players.")
            .translation("inbound.config.nuke_radiation")
            .define("radiation", true);
         this.nukeMobRadiation = var1.comment(
               new String[]{
                  "Radiation dose and sickness for mobs (except the undead): a dose at the burst and in the fallout trail,",
                  "sickness in the same stages as players. Off: prompt radiation kills mobs at once (from 1000 rem) or takes",
                  "half their health (from 400 rem), and fallout does not affect them."
               }
            )
            .translation("inbound.config.nuke_mob_radiation")
            .define("mob_radiation", true);
         this.nukeBlackRain = var1.comment("Black rain from the fires contaminates skin and clothes until washed off with water.")
            .translation("inbound.config.nuke_black_rain")
            .define("black_rain", true);
         this.nukeFlightTime = var1.comment(
               "ICBM flight from launch to detonation, ticks (about 30 minutes in reality). A non-operator strike takes at least 1800 (90 s of alarm)."
            )
            .translation("inbound.config.nuke_flight_time")
            .defineInRange("flight_time", 1800, 200, 72000);
         this.nukeFarZone = var1.comment(
               new String[]{
                  "When players use Distant Horizons: the heavy-damage zone that is not fully generated on disk (the edge of the explored",
                  "world) is generated in the background behind the wave (at most two 5×5 squares at a time), so the ruins are",
                  "visible from afar at once. Off: ruins appear there only when a player gets there."
               }
            )
            .comment("Existing final-block chunks throughout the ruin zone are always settled in the background, independently of this setting.")
            .translation("inbound.config.nuke_far_zone")
            .define("far_zone", true);
         this.nukeRuinThreads = var1.comment(
               new String[]{
                  "How many background threads build ruin plans (breaks, collapse and fill from chunk snapshots, parsing chunks",
                  "from disk). 0: automatic, all cores but three (server thread, rendering, world I/O and generation;",
                  "on a dedicated server all but two), at least one. The mod adjusts how many of them work",
                  "to the server tick. The server thread only snapshots chunks and places finished ruins."
               }
            )
            .translation("inbound.config.nuke_ruin_threads")
            .defineInRange("ruin_threads", 0, 0, 256);
         this.nukeMaxFires = var1.comment(
               "Largest number of fires from one detonation that burn on after the blast wave (the flash also lights the ones the wave blows out)."
            )
            .translation("inbound.config.nuke_max_fires")
            .defineInRange("fires_per_detonation", 20000, 0, 100000);
         this.nukeWarningRadius = var1.comment("Players within this many blocks of the target hear the nuclear alarm.")
            .translation("inbound.config.nuke_warning_radius")
            .defineInRange("warning_radius", 20000, 100, 1000000);
         this.nukeSecondKeyDistance = var1.comment(
               new String[]{
                  "A nuclear strike by a non-operator (ops_only = false) needs a second key: another player within this many blocks",
                  "of the launching player presses their Second key. Alone online: no key needed."
               }
            )
            .translation("inbound.config.nuke_second_key_distance")
            .defineInRange("second_key_distance", 16, 2, 128);
         this.nukeSecondKeyWindow = var1.comment("How many seconds to wait for the second key; without it there is no launch and the munitions are returned.")
            .translation("inbound.config.nuke_second_key_window")
            .defineInRange("second_key_window", 30, 5, 300);
         this.carrierNukes = var1.comment("A nuclear warhead on the cruise missile and the B-2 bomb as well as the ICBM.")
            .translation("inbound.config.carrier_nukes")
            .define("carrier_nukes", true);
         var1.pop();
         var1.translation("inbound.config.grid").push("grid");
         this.gridEnabled = var1.comment(
               new String[]{
                  "Blackout: a strike on a substation cuts power to its area, and electric lights go out district by district.",
                  "Torches, candles, campfires and furnaces keep burning: they are not on the grid."
               }
            )
            .translation("inbound.config.grid_enabled")
            .define("enabled", true);
         this.gridNodeRadius = var1.comment("Radius of the area a substation powers, blocks.")
            .translation("inbound.config.grid_node_radius")
            .defineInRange("node_radius", 512, 16, 4096);
         this.gridMaxRadius = var1.comment("Largest radius of one outage, blocks (a nuclear strike goes no further).")
            .translation("inbound.config.grid_max_radius")
            .defineInRange("max_radius", 4096, 64, 16384);
         this.gridCascadeSpeed = var1.comment("How fast the outage spreads from the substation across districts, blocks per second.")
            .translation("inbound.config.grid_cascade_speed")
            .defineInRange("cascade_speed", 60.0, 1.0, 10000.0);
         this.gridRestoreMinutes = var1.comment("Minutes until power starts coming back (0: only with /inbound grid restore).")
            .translation("inbound.config.grid_restore_minutes")
            .defineInRange("restore_minutes", 15, 0, 10080);
         this.gridRestoreSpread = var1.comment("Seconds over which power returns to all districts, in random order.")
            .translation("inbound.config.grid_restore_spread")
            .defineInRange("restore_spread_seconds", 90, 0, 3600);
         this.gridNuke = var1.comment(
               "Nuclear blackout requires grid.enabled and works without a substation; radius is the smaller of the damage radius and grid.max_radius."
            )
            .translation("inbound.config.grid_nuke")
            .define("nuke_blackout", true);
         var1.pop();
         var1.translation("inbound.config.performance").push("performance");
         this.workBudgetMs = var1.comment(
               new String[]{
                  "At most how many milliseconds of each tick the server spends on the mod's heavy work in total (5–45):",
                  "strike destruction first, then the nuke (building ruins ahead while an ICBM flies takes at most 4/15 of the",
                  "budget), then blackout lights (at most 2/15; the nuke leaves them that while they have work). The full budget",
                  "comes only from time left free in the tick: a server behind schedule gets 2 ms for each of the three, and",
                  "6 ms more for nuclear ruins in a player's view. More: salvo damage and nuclear ruins appear sooner; less: a",
                  "steadier tick, craters and ruins take longer to finish."
               }
            )
            .translation("inbound.config.work_budget")
            .defineInRange("work_ms_per_tick", 30, 5, 45);
         var1.pop();
         var1.translation("inbound.config.visibility").push("visibility");
         this.farRange = var1.comment(
               new String[]{
                  "How far players see and hear projectiles in flight (horizontally, at any altitude) and conventional blasts, blocks. Beyond render distance they show",
                  "as a model (a dot when smaller than a couple of pixels), flame, trail, fireball and smoke column; sound arrives with",
                  "the speed-of-sound delay. Haze hides them anyway further out; a lower value sends fewer packets to players.",
                  "A blast is also sent as far as its sound carries on a quiet night, which depends on its charge, up to 32000 blocks."
               }
            )
            .translation("inbound.config.far_range")
            .defineInRange("far_range", 8000, 640, 32000);
         var1.pop();
         var1.translation("inbound.config.air_defense").push("air_defense");
         this.samRails = var1.comment("How many missiles stand on the SAM rails ready to fire.")
            .translation("inbound.config.sam_rails")
            .defineInRange("rails", 4, 1, 16);
         this.samReloadSeconds = var1.comment("Seconds to put the next missile from the SAM stock on a free rail.")
            .translation("inbound.config.sam_reload")
            .defineInRange("reload_seconds", 8, 0, 600);
         var1.pop();
      }
   }
}
