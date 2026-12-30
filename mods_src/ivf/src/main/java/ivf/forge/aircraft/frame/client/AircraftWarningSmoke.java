package ivf.forge.aircraft.frame.client;

import ivf.aircraft.crew.AircraftAlerts;
import ivf.aircraft.stores.Su25Armament;
import ivf.aircraft.weapons.Blast;
import ivf.aircraft.weapons.Rocket;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.ah1z.Ah1zEntity;
import ivf.forge.aircraft.helictl.client.HelicopterClient;
import ivf.forge.aircraft.weapons.AircraftLock;
import ivf.forge.aircraft.weapons.LaunchedWeapons;
import ivf.forge.client.IvfClientEvents;
import ivf.forge.client.audio.GameAudioCapture;
import ivf.physics.math.Vec3;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.GameRules.BooleanValue;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.levelgen.presets.WorldPreset;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class AircraftWarningSmoke {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.aircraftWarningSmoke") && !Boolean.getBoolean("ivf.warningBalance");
   private static int stage;
   private static int ticks;
   private static int since;
   private static boolean done;
   private static boolean capturing;
   private static UUID aircraft;
   private static long legacyBeeps;
   private static CompletableFuture<Void> action;
   private static final List<String> log = new ArrayList<>();

   private AircraftWarningSmoke() {
   }

   private static Path output() {
      return Path.of(System.getProperty("ivf.trackedReport")).resolve("aircraft-warnings");
   }

   private static void server(Consumer<MinecraftServer> work) {
      IntegratedServer s = Minecraft.getInstance().getSingleplayerServer();
      action = CompletableFuture.runAsync(() -> work.accept(s), s);
   }

   private static void next() {
      stage++;
      since = ticks;
   }

   private static void check(boolean c, String message) {
      if (!c) {
         throw new IllegalStateException(message);
      }
   }

   private static void note(String s) {
      log.add(s);
      System.out.println("IVF AIRCRAFT WARNING " + s);
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void tick(ClientTickEvent event) {
      if (ENABLED && !done && event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         ticks++;

         try {
            if (action != null && action.isCompletedExceptionally()) {
               action.join();
            }

            if (ticks > 1600) {
               throw new IllegalStateException("warning smoke timeout, stage " + stage);
            }

            int t = ticks - since;
            switch (stage) {
               case 0:
                  if (mc.getOverlay() == null && IvfClientEvents.shader() != null) {
                     mc.options.renderDistance().set(6);
                     mc.options.simulationDistance().set(5);
                     mc.options.pauseOnLostFocus = false;
                     mc.options.framerateLimit().set(60);
                     mc.options.enableVsync().set(false);
                     mc.options.getSoundSourceOptionInstance(SoundSource.MASTER).set(1.0);
                     mc.options.getSoundSourceOptionInstance(SoundSource.PLAYERS).set(1.0);
                     GameRules rules = new GameRules();
                     ((BooleanValue)rules.getRule(GameRules.RULE_DOMOBSPAWNING)).set(false, null);
                     ((BooleanValue)rules.getRule(GameRules.RULE_DAYLIGHT)).set(false, null);
                     LevelSettings settings = new LevelSettings(
                        "IVF aircraft warning audio", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
                     );
                     mc.createWorldOpenFlows()
                        .createFreshLevel(
                           "ivf-aircraft-warnings-" + System.currentTimeMillis(),
                           settings,
                           new WorldOptions(675L, false, false),
                           r -> ((WorldPreset)r.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT)).createWorldDimensions()
                        );
                     next();
                  }
                  break;
               case 1:
                  if (mc.player != null && mc.hasSingleplayerServer()) {
                     UUID id = mc.player.getUUID();
                     server(s -> {
                        ServerLevel level = s.overworld();

                        for (int x = -4; x <= 4; x++) {
                           for (int z = -4; z <= 24; z++) {
                              level.setChunkForced(x, z, true);
                           }
                        }

                        int y = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 0, 8);
                        level.setDayTime(6000L);
                        Su25Entity ex = Su25Entity.spawn(level, 0.0, y, 8.0, 0.0F);
                        aircraft = ex.getUUID();
                        check(ex.mount(s.getPlayerList().getPlayer(id)), "Su-25 crew mount");
                     });
                     next();
                  }
                  break;
               case 2:
                  if (t > 60 && action.isDone() && mc.player.getVehicle() instanceof Su25Entity) {
                     check(AircraftWarningClient.playingFlags == 0, "parked cold Su-25 should be quiet");
                     check(AircraftWarningClient.activeTone().isEmpty(), "no phantom cold horn");
                     Files.createDirectories(output());
                     GameAudioCapture.begin(output().resolve("warnings-mixer.wav"));
                     capturing = true;
                     note("cold cockpit quiet");
                     server(s -> {
                        Su25Entity ex = (Su25Entity)s.overworld().getEntity(aircraft);
                        ex.damage().strike("nacelle-left", 70.0, s.overworld().damageSources().generic());
                     });
                     next();
                  }
                  break;
               case 3:
                  if (t == 18 && action.isDone()) {
                     check(
                        (AircraftWarningClient.playingFlags & AircraftAlerts.Alert.FIRE_LEFT.bit()) != 0,
                        "server fire warning packet did not reach crew: flags="
                           + AircraftWarningClient.playingFlags
                           + ", packets="
                           + AircraftWarningClient.receivedPackets
                           + ", ticks="
                           + AircraftWarningClient.clientTicks
                     );
                     check(
                        AircraftWarningClient.activeTone().equals("master") && AircraftWarningClient.voicePlaying(),
                        "fire voice/tone not playing in real sound engine"
                     );
                     note("left engine fire: Russian voice and master tone playing");
                     mc.setScreen(new PauseScreen(true));
                     next();
                  }
                  break;
               case 4:
                  if (t == 12) {
                     check(mc.screen instanceof PauseScreen && mc.isPaused(), "real Escape pause screen");
                     check(
                        AircraftWarningClient.activeTone().isEmpty() && !AircraftWarningClient.voicePlaying(),
                        "Escape must stop an already playing intercom tone and phrase"
                     );
                     note("Escape: active fire tone and voice stopped");
                     mc.setScreen(null);
                     next();
                  }
                  break;
               case 5:
                  if (t == 12) {
                     check(
                        AircraftWarningClient.activeTone().equals("master") && AircraftWarningClient.voicePlaying(),
                        "active warning must resume after Escape closes"
                     );
                     mc.setScreen(new PauseScreen(true) {
                        public boolean isPauseScreen() {
                           return false;
                        }
                     });
                     next();
                     stage = 50;
                  }
                  break;
               case 6:
                  if (t == 12 && action.isDone()) {
                     check((AircraftWarningClient.playingFlags & AircraftAlerts.Alert.MISSILE.bit()) != 0, "actual missile approach did not reach client");
                     check(
                        AircraftWarningClient.activeTone().equals("maws") && AircraftWarningClient.voicePlaying(),
                        "missile must interrupt fire with audible warning"
                     );
                     note("real guided missile interrupts fire voice; approach tone playing");
                  }

                  if (t == 45) {
                     UUID id = mc.player.getUUID();
                     server(s -> s.getPlayerList().getPlayer(id).stopRiding());
                     next();
                  }
                  break;
               case 7:
                  if (t > 12 && action.isDone()) {
                     check(
                        AircraftWarningClient.playingFlags == 0 && AircraftWarningClient.activeTone().isEmpty() && !AircraftWarningClient.voicePlaying(),
                        "dismount must silence intercom"
                     );
                     note("dismount silences warning loops and voice");
                     UUID id = mc.player.getUUID();
                     server(s -> {
                        Entity old = s.overworld().getEntity(aircraft);
                        if (old != null) {
                           old.discard();
                        }

                        ServerLevel level = s.overworld();
                        int y = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 0, 8);
                        Ah1zEntity ex = Ah1zEntity.spawn(level, 0.0, y + 25, 8.0, 0.0F);
                        aircraft = ex.getUUID();
                        check(ex.mount(s.getPlayerList().getPlayer(id), 1), "Viper gunner mount");
                     });
                     next();
                  }
                  break;
               case 8:
                  if (t == 18 && action.isDone()) {
                     check(mc.player.getVehicle() instanceof Ah1zEntity e && e.crewStation(mc.player) == 1, "gunner seat");
                     check(
                        (AircraftWarningClient.playingFlags & AircraftAlerts.Alert.ROTOR_LOW.bit()) != 0
                           && AircraftWarningClient.activeTone().equals("rotor")
                           && !AircraftWarningClient.voicePlaying(),
                        "Viper gunner must hear low rotor tone without an unverified TTS voice"
                     );
                     note("Viper gunner: rotor horn playing, unverified TTS speech removed");
                     UUID id = mc.player.getUUID();
                     server(s -> {
                        ServerPlayer p = s.getPlayerList().getPlayer(id);
                        p.stopRiding();
                        check(((Ah1zEntity)s.overworld().getEntity(aircraft)).mount(p, 0), "Viper pilot mount");
                     });
                     next();
                  }
                  break;
               case 9:
                  if (t == 12 && action.isDone()) {
                     check(mc.player.getVehicle() instanceof Ah1zEntity e && e.crewStation(mc.player) == 0, "pilot seat");
                     check(AircraftWarningClient.activeTone().equals("rotor"), "Viper pilot must also hear warning");
                     note("Viper pilot receives same intercom warning");
                     legacyBeeps = HelicopterClient.warningBeepsStarted;
                     mc.setScreen(new PauseScreen(true) {
                        public boolean isPauseScreen() {
                           return false;
                        }
                     });
                     next();
                  }
                  break;
               case 10:
                  if (t > 12 && action.isDone()) {
                     check(
                        AircraftWarningClient.activeTone().isEmpty() && !AircraftWarningClient.voicePlaying(),
                        "Viper Escape must silence the new warning layer"
                     );
                     check(HelicopterClient.warningBeepsStarted == legacyBeeps, "Viper legacy warning beeps must not keep restarting in Escape");
                     note("Viper non-pausing Escape: both new warning and legacy beep are silent");
                     mc.setScreen(null);
                     UUID id = mc.player.getUUID();
                     server(s -> s.getPlayerList().getPlayer(id).stopRiding());
                     next();
                  }
                  break;
               case 11:
                  if (t > 12 && action.isDone()) {
                     check(AircraftWarningClient.activeTone().isEmpty() && !AircraftWarningClient.voicePlaying(), "no sound after leaving aircraft");
                     double seconds = GameAudioCapture.end();
                     capturing = false;
                     check(seconds > 3.0, "mixer recording is empty");
                     finish(
                        "PASS: real server fire and missile events, recorded Russian speech, Escape silence/resume, both Viper seats without TTS, dismount silence; native mixer "
                           + seconds
                           + " s",
                        mc
                     );
                  }
               case 12:
               case 13:
               case 14:
               case 15:
               case 16:
               case 17:
               case 18:
               case 19:
               case 20:
               case 21:
               case 22:
               case 23:
               case 24:
               case 25:
               case 26:
               case 27:
               case 28:
               case 29:
               case 30:
               case 31:
               case 32:
               case 33:
               case 34:
               case 35:
               case 36:
               case 37:
               case 38:
               case 39:
               case 40:
               case 41:
               case 42:
               case 43:
               case 44:
               case 45:
               case 46:
               case 47:
               case 48:
               case 49:
               default:
                  break;
               case 50:
                  if (t == 12) {
                     check(!mc.isPaused(), "non-pausing menu leaves world running");
                     check(
                        AircraftWarningClient.activeTone().isEmpty() && !AircraftWarningClient.voicePlaying(),
                        "Escape must mute the headset even when the world is not paused"
                     );
                     note("non-pausing Escape: warning sounds stopped while world keeps running");
                     mc.setScreen(null);
                     server(
                        s -> {
                           Su25Entity ex = (Su25Entity)s.overworld().getEntity(aircraft);
                           Vec3 at = ex.trackPoint();
                           ArmorStand source = new ArmorStand(s.overworld(), at.x() + 400.0, at.y(), at.z());
                           LaunchedWeapons.launch(
                              s.overworld(),
                              new LaunchedWeapons.Launch(
                                 source,
                                 source,
                                 new Rocket(100.0, 0.0, 1.0, 0.0, 1.0, 1.5, 5.0, 0.3, 0.0),
                                 new Blast(1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0),
                                 at.add(new Vec3(0.0, 0.0, 300.0)),
                                 Vec3.Z.multiply(-1.0),
                                 Vec3.ZERO,
                                 AircraftLock.Lock.of(ex, true),
                                 Su25Armament.R73_SEEKER
                              )
                           );
                        }
                     );
                     stage = 6;
                     since = ticks;
                  }
            }
         } catch (Throwable var5) {
            var5.printStackTrace();
            finish("FAIL stage " + stage + ": " + var5, mc);
         }
      }
   }

   private static void finish(String result, Minecraft mc) {
      done = true;
      note(result);

      try {
         if (capturing) {
            GameAudioCapture.end();
         }

         Files.createDirectories(output());
         Files.write(output().resolve("result.txt"), log);
      } catch (Exception var3) {
         var3.printStackTrace();
      }

      mc.stop();
   }
}
