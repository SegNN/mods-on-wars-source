package ivf.forge.aircraft.frame.client;

import ivf.aircraft.Su25Points;
import ivf.aircraft.crew.AircraftAlerts;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.frame.AircraftWarnings;
import ivf.forge.client.IvfClientEvents;
import ivf.forge.client.audio.GameAudioCapture;
import ivf.forge.client.audio.VehicleAudioClient;
import ivf.forge.vehicle.VehicleAudioNetwork;
import ivf.humvee.Su25Audio;
import ivf.humvee.VehicleAcoustics;
import ivf.physics.math.Vec3;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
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
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class Su25WarningBalanceSmoke {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.aircraftWarningSmoke") && Boolean.getBoolean("ivf.warningBalance");
   private static int stage;
   private static int ticks;
   private static int since;
   private static int pass;
   private static boolean done;
   private static boolean capturing;
   private static CompletableFuture<Void> action;
   private static final List<String> log = new ArrayList<>();

   private static Path output() {
      return Path.of(System.getProperty("ivf.trackedReport")).resolve("su25-warning-balance").resolve(System.getProperty("ivf.warningBalanceTag", "capture"));
   }

   private static void check(boolean value, String message) {
      if (!value) {
         throw new IllegalStateException(message);
      }
   }

   private static void note(String s) {
      log.add(s);
      System.out.println("IVF SU25 WARNING BALANCE " + s);
   }

   private static Su25WarningBalanceSmoke.Pass current() {
      return Su25WarningBalanceSmoke.Pass.values()[pass];
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void isolate(PlaySoundEvent e) {
      if (ENABLED && stage == 3 && !done && e.getSound() != null) {
         String name = e.getSound().getLocation().getPath();
         if (current() == Su25WarningBalanceSmoke.Pass.TONE && name.startsWith("alerts.ru.")
            || current() == Su25WarningBalanceSmoke.Pass.VOICE && name.startsWith("alerts.tones.")) {
            e.setSound(null);
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void telemetry(ClientTickEvent event) {
      if (ENABLED && !done && stage == 3 && event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         if (!(mc.player.getVehicle() instanceof Su25Entity a)) {
            throw new IllegalStateException("pilot left measurement seat");
         } else {
            Su25WarningBalanceSmoke.Pass mode = current();
            boolean engines = mode == Su25WarningBalanceSmoke.Pass.IDLE
               || mode == Su25WarningBalanceSmoke.Pass.ENGINE
               || mode == Su25WarningBalanceSmoke.Pass.MIX_AOA
               || mode == Su25WarningBalanceSmoke.Pass.MIX_FIRE;
            double spool = mode == Su25WarningBalanceSmoke.Pass.IDLE ? 0.33 : 1.0;
            Vec3 at = a.trackPoint();

            for (int n = 0; n < 3; n++) {
               Vec3 offset = n == 0
                  ? Su25Points.ENGINE_LEFT.subtract(Su25Points.SEAT)
                  : (n == 1 ? Su25Points.ENGINE_RIGHT.subtract(Su25Points.SEAT) : Vec3.ZERO);
               float value = n < 2 ? (float)spool : Su25Audio.pack(mode == Su25WarningBalanceSmoke.Pass.IDLE ? 0.0 : 150.0, false);
               VehicleAudioClient.receive(
                  new VehicleAudioNetwork.Cue(
                     mc.level.dimension().location(),
                     n < 2 ? VehicleAcoustics.Kind.SU25_ENGINE : VehicleAcoustics.Kind.SU25_AIRFLOW,
                     at.add(offset),
                     1.0F,
                     10 + n,
                     Su25Audio.voice(a.getUUID(), n),
                     value,
                     engines,
                     null,
                     -1L,
                     Vec3.ZERO
                  )
               );
            }

            int flags = capturing && mode != Su25WarningBalanceSmoke.Pass.IDLE && mode != Su25WarningBalanceSmoke.Pass.ENGINE
               ? (mode == Su25WarningBalanceSmoke.Pass.MIX_FIRE ? AircraftAlerts.Alert.FIRE_LEFT : AircraftAlerts.Alert.MAX_AOA).bit()
               : 0;
            AircraftWarningClient.receive(new AircraftWarnings.State(a.getId(), flags));
         }
      }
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

            check(ticks < 2200, "balance timeout stage=" + stage);
            if (stage == 0 && mc.getOverlay() == null && IvfClientEvents.shader() != null) {
               mc.options.renderDistance().set(5);
               mc.options.simulationDistance().set(5);
               mc.options.pauseOnLostFocus = false;
               mc.options.framerateLimit().set(60);
               mc.options.enableVsync().set(false);
               mc.options.setCameraType(CameraType.FIRST_PERSON);

               for (SoundSource source : SoundSource.values()) {
                  mc.options.getSoundSourceOptionInstance(source).set(source != SoundSource.MUSIC && source != SoundSource.AMBIENT ? 1.0 : 0.0);
               }

               GameRules rules = new GameRules();
               ((BooleanValue)rules.getRule(GameRules.RULE_DOMOBSPAWNING)).set(false, null);
               ((BooleanValue)rules.getRule(GameRules.RULE_DAYLIGHT)).set(false, null);
               LevelSettings settings = new LevelSettings(
                  "IVF Su25 audio balance", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
               );
               mc.createWorldOpenFlows()
                  .createFreshLevel(
                     "ivf-warning-balance-" + System.currentTimeMillis(),
                     settings,
                     new WorldOptions(675L, false, false),
                     r -> ((WorldPreset)r.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT)).createWorldDimensions()
                  );
               stage = 1;
            } else if (stage == 1 && mc.player != null && mc.hasSingleplayerServer()) {
               UUID id = mc.player.getUUID();
               IntegratedServer server = mc.getSingleplayerServer();
               action = CompletableFuture.runAsync(() -> {
                  ServerLevel level = server.overworld();

                  for (int x = -2; x <= 2; x++) {
                     for (int z = -2; z <= 3; z++) {
                        level.setChunkForced(x, z, true);
                     }
                  }

                  int y = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 0, 8);
                  Su25Entity a = Su25Entity.spawn(level, 0.0, y, 8.0, 0.0F);
                  check(a.mount(server.getPlayerList().getPlayer(id)), "mount");
               }, server);
               stage = 2;
               since = ticks;
            } else if (stage == 2 && ticks - since > 60 && action.isDone() && mc.player.getVehicle() instanceof Su25Entity) {
               Files.createDirectories(output());
               stage = 3;
               since = ticks;
               note("scripted full-spool engine/150 m/s airflow cues; first-person cockpit; master/players/neutral sliders 100%");
            } else if (stage == 3) {
               int t = ticks - since;
               if (t == 20) {
                  check(VehicleAudioClient.cabin() > 0.98, "camera must be inside cockpit");
                  GameAudioCapture.begin(output().resolve(current().name().toLowerCase(Locale.ROOT) + ".wav"));
                  capturing = true;
                  note("begin " + current());
               }

               if (t == 40) {
                  Files.write(output().resolve(current().name().toLowerCase(Locale.ROOT) + "-voices.txt"), VehicleAudioClient.engineReport());
               }

               if (t == 100) {
                  double seconds = GameAudioCapture.end();
                  capturing = false;
                  check(seconds > 3.0, "empty mixer segment");
                  note("end " + current() + " " + seconds + " s");
                  AircraftWarningClient.clear();
                  if (++pass == Su25WarningBalanceSmoke.Pass.values().length) {
                     finish("PASS: six native mixer captures; real cockpit, production engine layers, recorded Russian intercom", mc);
                  } else {
                     since = ticks;
                  }
               }
            }
         } catch (Throwable var6) {
            var6.printStackTrace();
            finish("FAIL: " + var6, mc);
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

   private static enum Pass {
      IDLE,
      ENGINE,
      TONE,
      VOICE,
      MIX_AOA,
      MIX_FIRE;
   }
}
