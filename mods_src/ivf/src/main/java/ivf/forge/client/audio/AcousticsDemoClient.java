package ivf.forge.client.audio;

import ivf.forge.client.IvfClientEvents;
import ivf.forge.client.ProjectileClient;
import ivf.forge.vehicle.VehicleAudioNetwork;
import ivf.forge.vehicle.WeaponNetwork;
import ivf.humvee.HumveeWeaponSystem;
import ivf.humvee.Su25Audio;
import ivf.humvee.VehicleAcoustics;
import ivf.physics.math.Vec3;
import ivf.render.projectile.ProjectilePath;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.GameRules.BooleanValue;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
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
public final class AcousticsDemoClient {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.acousticsDemo");
   private static final VehicleAcoustics.Kind ROCKET_MOTOR = Arrays.stream(VehicleAcoustics.Kind.values())
      .filter(k -> k.name().equals("ROCKET_MOTOR"))
      .findFirst()
      .orElse(null);
   private static final boolean NEW = ROCKET_MOTOR != null;
   private static final int[][] SPOTS = new int[][]{{0, 0}, {-600, 0}, {-600, 600}};
   private static final UUID SHOOTER = new UUID(501L, 2766L);
   private static final UUID JET = new UUID(20517L, 16384L);
   private static final UUID CAR = new UUID(1187L, 238L);
   private static final List<AcousticsDemoClient.Clip> CLIPS = List.of(
      new AcousticsDemoClient.Clip("01_m2_50m", 0, 5.5, 4.0, (t, o) -> burst(t, o.add(new Vec3(50.0, 1.5, 0.0)), 100L)),
      new AcousticsDemoClient.Clip("02_m2_200m", 0, 6.0, 4.0, (t, o) -> burst(t, o.add(new Vec3(200.0, 1.5, 0.0)), 100L)),
      new AcousticsDemoClient.Clip("03_m2_500m", 0, 7.5, 4.0, (t, o) -> burst(t, o.add(new Vec3(500.0, 1.5, 0.0)), 100L)),
      new AcousticsDemoClient.Clip("04_m2_1000m", 0, 9.5, 4.0, (t, o) -> burst(t, o.add(new Vec3(1000.0, 1.5, 0.0)), 100L)),
      new AcousticsDemoClient.Clip("05_m2_400m_at_you", 0, 6.0, 4.0, AcousticsDemoClient::atYou),
      new AcousticsDemoClient.Clip("06_open_m2_300m", 0, 6.5, 4.0, (t, o) -> burst(t, o.add(new Vec3(0.0, 1.5, -300.0)), 200L)),
      new AcousticsDemoClient.Clip("07_street_m2_300m", 1, 6.5, 4.0, (t, o) -> burst(t, o.add(new Vec3(0.0, 1.5, -300.0)), 200L)),
      new AcousticsDemoClient.Clip("08_open_m2_150m", 0, 5.5, 4.0, (t, o) -> burst(t, o.add(new Vec3(0.0, 1.5, -150.0)), 300L)),
      new AcousticsDemoClient.Clip("09_behind_wall_m2_150m", 2, 5.5, 4.0, (t, o) -> burst(t, o.add(new Vec3(0.0, 1.5, -150.0)), 300L)),
      new AcousticsDemoClient.Clip("10_fab500_60m", 0, 12.0, 14.0, (t, o) -> {
         if (t == 10) {
            once(VehicleAcoustics.Kind.BLAST_HEAVY, o.add(new Vec3(45.0, 0.0, -40.0)), 1.0F, 400L);
         }
      }),
      new AcousticsDemoClient.Clip("11_fab500_1200m", 0, 11.0, 6.0, (t, o) -> {
         if (t == 10) {
            once(VehicleAcoustics.Kind.BLAST_HEAVY, o.add(new Vec3(1200.0, 0.0, -300.0)), 1.0F, 401L);
         }
      }),
      new AcousticsDemoClient.Clip("12_s8_salvo_past", 0, 9.0, 8.0, AcousticsDemoClient::salvo),
      new AcousticsDemoClient.Clip("13_su25_low_pass", 0, 10.0, 5.0, AcousticsDemoClient::pass),
      new AcousticsDemoClient.Clip("14_humvee_90kmh", 0, 13.0, 5.0, AcousticsDemoClient::drive),
      new AcousticsDemoClient.Clip("15_s8_salvo_from_launch", 0, 12.0, 8.0, AcousticsDemoClient::ripple)
   );
   private static final List<AcousticsDemoClient.Clip> RUN = CLIPS.stream().filter(c -> {
      String only = System.getenv("IVF_ACOUSTICS_DEMO_ONLY");
      return only == null || only.isBlank() || Arrays.stream(only.split(",")).anyMatch(o -> c.name().startsWith(o.trim()));
   }).toList();
   private static volatile int stage;
   private static int ticks;
   private static int stageTick;
   private static int clip;
   private static int tick;
   private static int ground;
   private static boolean finished;
   private static Path root;
   private static CompletableFuture<Void> action;
   private static final List<String> LOG = new ArrayList<>(List.of("clip,spot,seconds,audio_seconds,scene"));
   private static boolean stopPass;
   private static boolean driven;

   private AcousticsDemoClient() {
   }

   private static void next(int value) {
      stage = value;
      stageTick = ticks;
   }

   private static void cue(VehicleAudioNetwork.Cue cue) {
      VehicleAudioClient.receive(cue);
   }

   private static ResourceLocation dimension() {
      return Minecraft.getInstance().level.dimension().location();
   }

   private static void once(VehicleAcoustics.Kind kind, Vec3 at, float pitch, long seed) {
      cue(new VehicleAudioNetwork.Cue(dimension(), kind, at, pitch, seed, null, 0.0F, false));
   }

   private static void burst(int t, Vec3 at, long seed) {
      if (t >= 6 && t < 18 && (t - 6) % 2 == 0) {
         once(VehicleAcoustics.Kind.M2, at, 1.0F, seed + t);
      }
   }

   private static void atYou(int t, Vec3 o) {
      Vec3 muzzle = o.add(new Vec3(-4.0, 1.6, -400.0));
      Vec3 v = new Vec3(0.0, 0.0, 900.0);

      for (int i = 0; i < 6; i++) {
         int fired = 6 + 2 * i;
         int age = t - fired + 1;
         if (age >= 1 && age <= 12) {
            if (age == 1) {
               once(VehicleAcoustics.Kind.M2, muzzle, 1.0F, 500 + i);
            }

            Vec3 a = muzzle.add(v.multiply(0.05 * (age - 1)));
            Vec3 b = a.add(v.multiply(0.05));
            ProjectileClient.receive(
               new WeaponNetwork.ProjectileFrame(
                  SHOOTER,
                  7000 + i,
                  HumveeWeaponSystem.Weapon.M2.ordinal(),
                  age,
                  1L,
                  new ProjectilePath(List.of(new ProjectilePath.Node(0.0, a, v), new ProjectilePath.Node(1.0, b, v)), age < 12)
               )
            );
         }
      }
   }

   private static void salvo(int t, Vec3 o) {
      for (int i = 0; i < 4; i++) {
         int launched = 6 + 3 * i;
         if (t >= launched) {
            Vec3 from = o.add(new Vec3(25.0 + (i % 2 == 0 ? -1.2 : 1.2), 35.0, 450.0));
            Vec3 to = o.add(new Vec3(25.0, 0.0, -900.0));
            Vec3 axis = to.subtract(from).normalized();
            double length = to.subtract(from).length();
            double s = (t - launched) * 0.05;
            double end = end(length);
            long id = 8000 + i;
            if (!(s >= end) || !(s - 0.05 >= end)) {
               if (t == launched) {
                  once(VehicleAcoustics.Kind.ROCKET_LAUNCH, from, 0.95F + 0.03F * i, 600 + i);
               }

               Vec3 here = from.add(axis.multiply(Math.min(length, travelled(s))));
               Vec3 before = from.add(axis.multiply(Math.min(length, travelled(Math.max(0.0, s - 0.05)))));
               Vec3 velocity = axis.multiply(speed(s));
               boolean flying = s < end;
               ProjectileClient.receiveAircraft(
                  new WeaponNetwork.ProjectileFrame(
                     SHOOTER,
                     id,
                     HumveeWeaponSystem.Weapon.TOW.ordinal(),
                     t - launched + 1,
                     1L,
                     new ProjectilePath(List.of(new ProjectilePath.Node(0.0, before, velocity), new ProjectilePath.Node(1.0, here, velocity)), flying)
                  )
               );
               if (NEW && (flying && (t - launched) % 2 == 0 || !flying)) {
                  cue(
                     new VehicleAudioNetwork.Cue(
                        dimension(),
                        ROCKET_MOTOR,
                        here,
                        1.0F,
                        700 + i,
                        new UUID(330983L, id),
                        Su25Audio.pack(Math.min(999.0, speed(s)), s < 0.7),
                        flying,
                        null,
                        -1L,
                        flying ? velocity : Vec3.ZERO
                     )
                  );
               }

               if (!flying) {
                  once(VehicleAcoustics.Kind.BLAST_ROCKET, here, 1.0F, 650 + i);
               }
            }
         }
      }
   }

   private static void ripple(int t, Vec3 o) {
      for (int i = 0; i < 8; i++) {
         int launched = 6 + 2 * i;
         if (t >= launched) {
            double fired = (launched - 6) * 0.05;
            Vec3 from = o.add(new Vec3(-40.0 + (i % 2 == 0 ? -1.2 : 1.2), 20.0, 30.0 - 200.0 * fired));
            Vec3 to = o.add(new Vec3(-40.0, 0.0, -1500.0));
            Vec3 axis = to.subtract(from).normalized();
            double length = to.subtract(from).length();
            double s = (t - launched) * 0.05;
            double end = end(length, 200.0);
            long id = 8100 + i;
            if (!(s >= end) || !(s - 0.05 >= end)) {
               if (t == launched) {
                  once(VehicleAcoustics.Kind.ROCKET_LAUNCH, from, 0.95F + 0.02F * (i % 4), 620 + i);
               }

               Vec3 here = from.add(axis.multiply(Math.min(length, travelled(s, 200.0))));
               Vec3 before = from.add(axis.multiply(Math.min(length, travelled(Math.max(0.0, s - 0.05), 200.0))));
               Vec3 velocity = axis.multiply(speed(s, 200.0));
               boolean flying = s < end;
               ProjectileClient.receiveAircraft(
                  new WeaponNetwork.ProjectileFrame(
                     SHOOTER,
                     id,
                     HumveeWeaponSystem.Weapon.TOW.ordinal(),
                     t - launched + 1,
                     1L,
                     new ProjectilePath(List.of(new ProjectilePath.Node(0.0, before, velocity), new ProjectilePath.Node(1.0, here, velocity)), flying)
                  )
               );
               if (NEW && (flying && (t - launched) % 2 == 0 || !flying)) {
                  cue(
                     new VehicleAudioNetwork.Cue(
                        dimension(),
                        ROCKET_MOTOR,
                        here,
                        1.0F,
                        720 + i,
                        new UUID(330983L, id),
                        Su25Audio.pack(Math.min(999.0, speed(s, 200.0)), s < 0.7),
                        flying,
                        null,
                        -1L,
                        flying ? velocity : Vec3.ZERO
                     )
                  );
               }

               if (!flying) {
                  once(VehicleAcoustics.Kind.BLAST_ROCKET, here, 1.0F, 670 + i);
               }
            }
         }
      }
   }

   private static double speed(double s, double carrier) {
      return carrier + 40.0 + 420.0 * Math.min(s, 0.7);
   }

   private static double travelled(double s, double carrier) {
      double v0 = carrier + 40.0;
      return s <= 0.7 ? v0 * s + 210.0 * s * s : v0 * 0.7 + 102.89999999999999 + speed(0.7, carrier) * (s - 0.7);
   }

   private static double end(double length, double carrier) {
      double burn = travelled(0.7, carrier);
      return length <= burn ? 0.7 : 0.7 + (length - burn) / speed(0.7, carrier);
   }

   private static double speed(double s) {
      return 240.0 + 420.0 * Math.min(s, 0.7);
   }

   private static double travelled(double s) {
      return s <= 0.7 ? 240.0 * s + 210.0 * s * s : 270.9 + speed(0.7) * (s - 0.7);
   }

   private static double end(double length) {
      double burn = travelled(0.7);
      return length <= burn ? 0.7 : 0.7 + (length - burn) / speed(0.7);
   }

   private static void pass(int t, Vec3 o) {
      double s = (t - 6) * 0.05;
      if (!(s < 0.0) && !stopPass) {
         Vec3 velocity = new Vec3(0.0, 0.0, -220.0);
         Vec3 at = o.add(new Vec3(40.0, 90.0, 650.0)).add(velocity.multiply(s));
         boolean alive = at.z() - o.z() > -650.0;
         if (alive || t % 3 == 0) {
            for (int i = 0; i < 3; i++) {
               if (!alive || t <= 6 || t % 3 == i) {
                  Vec3 point = i == 0
                     ? new Vec3(0.86956, 0.84699, -4.63142)
                     : (i == 1 ? new Vec3(-0.91644, 0.84699, -4.63142) : new Vec3(0.0, 1.03729, 3.69536));
                  Vec3 where = at.add(new Vec3(-point.x(), point.y(), -point.z()));
                  VehicleAcoustics.Kind kind = i < 2 ? VehicleAcoustics.Kind.SU25_ENGINE : VehicleAcoustics.Kind.SU25_AIRFLOW;
                  float value = !alive ? 0.0F : (i < 2 ? 0.97F : Su25Audio.pack(880.0, false));
                  cue(
                     new VehicleAudioNetwork.Cue(
                        dimension(), kind, where, 1.0F, 900 + i, Su25Audio.voice(JET, i), value, alive, null, -1L, alive ? velocity : Vec3.ZERO
                     )
                  );
               }
            }

            if (!alive) {
               stopPass = true;
            }
         }
      }
   }

   private static void drive(int t, Vec3 o) {
      double s = (t - 6) * 0.05;
      if (!(s < 0.0) && t % 5 == 0) {
         Vec3 velocity = new Vec3(0.0, 0.0, 25.0);
         Vec3 at = o.add(new Vec3(8.0, 1.1, -150.0)).add(velocity.multiply(s));
         boolean running = at.z() - o.z() < 150.0;
         if (running || !driven) {
            cue(
               new VehicleAudioNetwork.Cue(
                  dimension(),
                  VehicleAcoustics.Kind.ENGINE,
                  at,
                  1.0F,
                  950L,
                  CAR,
                  running ? 2400.0F : 0.0F,
                  running,
                  null,
                  -1L,
                  NEW && running ? velocity : Vec3.ZERO
               )
            );
            driven = !running;
         }
      }
   }

   private static Vec3 listener() {
      int[] s = SPOTS[RUN.get(clip).spot()];
      return new Vec3(s[0] + 0.5, ground, s[1] + 0.5);
   }

   private static void look() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null) {
         mc.player.setYRot(180.0F);
         mc.player.yRotO = 180.0F;
         mc.player.setYHeadRot(180.0F);
         mc.player.yHeadRotO = 180.0F;
         mc.player.setXRot(0.0F);
         mc.player.xRotO = 0.0F;
      }
   }

   private static void place(int spot) {
      Minecraft mc = Minecraft.getInstance();
      IntegratedServer server = mc.getSingleplayerServer();
      UUID id = mc.player.getUUID();
      int[] s = SPOTS[spot];
      action = CompletableFuture.runAsync(() -> server.getPlayerList().getPlayer(id).teleportTo(server.overworld(), s[0] + 0.5, ground, s[1] + 0.5, 180.0F, 0.0F), server);
   }

   private static void build(ServerLevel world) {
      BlockState brick = Blocks.STONE_BRICKS.defaultBlockState();
      BlockState concrete = Blocks.GRAY_CONCRETE.defaultBlockState();
      int[] street = SPOTS[1];
      int[] wall = SPOTS[2];

      for (int z = street[1] - 60; z <= street[1] + 60; z++) {
         for (int y = 0; y < 12; y++) {
            world.setBlock(new BlockPos(street[0] - 7, ground + y, z), brick, 2);
            world.setBlock(new BlockPos(street[0] + 7, ground + y, z), brick, 2);
         }
      }

      for (int x = wall[0] - 15; x <= wall[0] + 15; x++) {
         for (int y = 0; y < 5; y++) {
            world.setBlock(new BlockPos(x, ground + y, wall[1] - 6), concrete, 2);
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void tick(ClientTickEvent event) {
      if (ENABLED && !finished && event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         ticks++;

         try {
            if (GameAudioCapture.failure() != null) {
               throw new IllegalStateException(GameAudioCapture.failure());
            }

            if (action != null && action.isCompletedExceptionally()) {
               action.join();
            }

            if (stage == 0 && mc.getOverlay() == null && IvfClientEvents.shader() != null) {
               root = Path.of(System.getProperty("ivf.acousticsDemoReport")).resolve(NEW ? "after" : "before");
               Files.createDirectories(root);
               mc.options.renderDistance().set(8);
               mc.options.simulationDistance().set(8);
               mc.options.pauseOnLostFocus = false;
               mc.options.framerateLimit().set(60);
               mc.options.hideGui = true;
               mc.options.setCameraType(CameraType.FIRST_PERSON);
               mc.options.bobView().set(false);

               for (SoundSource category : SoundSource.values()) {
                  mc.options.getSoundSourceOptionInstance(category).set(1.0);
               }

               for (SoundSource quiet : new SoundSource[]{
                  SoundSource.MUSIC, SoundSource.RECORDS, SoundSource.WEATHER, SoundSource.AMBIENT, SoundSource.BLOCKS, SoundSource.HOSTILE
               }) {
                  mc.options.getSoundSourceOptionInstance(quiet).set(0.0);
               }

               mc.options.getSoundSourceOptionInstance(SoundSource.MASTER).set(0.85);
               mc.getTutorial().setStep(TutorialSteps.NONE);
               mc.getToasts().clear();
               GameRules rules = new GameRules();
               ((BooleanValue)rules.getRule(GameRules.RULE_DOMOBSPAWNING)).set(false, null);
               ((BooleanValue)rules.getRule(GameRules.RULE_DAYLIGHT)).set(false, null);
               ((BooleanValue)rules.getRule(GameRules.RULE_WEATHER_CYCLE)).set(false, null);
               LevelSettings settings = new LevelSettings(
                  "IVF acoustics demo", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
               );
               mc.createWorldOpenFlows()
                  .createFreshLevel(
                     "ivf-acoustics-demo-" + System.currentTimeMillis(),
                     settings,
                     new WorldOptions(343L, false, false),
                     access -> ((WorldPreset)access.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT)).createWorldDimensions()
                  );
               next(1);
            } else if (stage == 1 && mc.player != null && mc.hasSingleplayerServer() && mc.level != null) {
               IntegratedServer server = mc.getSingleplayerServer();
               action = CompletableFuture.runAsync(() -> {
                  ServerLevel world = server.overworld();
                  world.setDayTime(6000L);
                  ground = world.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 0, 0);

                  for (int[] s : SPOTS) {
                     world.getChunk(s[0] >> 4, s[1] - 8 >> 4);
                  }

                  build(world);
               }, server);
               next(2);
            } else if (stage == 2 && action.isDone() && ticks - stageTick > 60) {
               place(RUN.get(clip).spot());
               next(3);
            } else if (stage == 3 && action.isDone() && ticks - stageTick > (clip != 0 && RUN.get(clip).spot() == RUN.get(clip - 1).spot() ? 20 : 140)) {
               mc.setScreen(null);
               look();
               tick = 0;
               stopPass = false;
               driven = false;
               GameAudioCapture.begin(root.resolve(RUN.get(clip).name() + ".wav"));
               next(4);
            } else if (stage == 4) {
               AcousticsDemoClient.Clip c = RUN.get(clip);
               c.script().at(tick, listener());
               tick++;
               if (tick >= c.seconds() * 20.0) {
                  double audio = GameAudioCapture.end();
                  LOG.add(String.format(Locale.ROOT, "%s,%d,%.1f,%.3f,\"%s\"", c.name(), c.spot(), c.seconds(), audio, extra()));
                  next(5);
               }
            } else if (stage == 5 && ticks - stageTick > RUN.get(clip).rest() * 20.0) {
               if (++clip == RUN.size()) {
                  finish("PASS: " + RUN.size() + " clips, " + (NEW ? "new" : "old") + " acoustics" + extra(), mc);
                  return;
               }

               if (RUN.get(clip).spot() != RUN.get(clip - 1).spot()) {
                  place(RUN.get(clip).spot());
               }

               next(3);
            }

            if (stage >= 3) {
               look();
            }

            if (ticks > 12000) {
               throw new IllegalStateException("Demo timeout stage=" + stage + " clip=" + clip);
            }
         } catch (Throwable var6) {
            finish("FAIL: " + var6, mc);
         }
      }
   }

   private static String extra() {
      try {
         Object reverb = Class.forName("ivf.forge.client.audio.EfxReverb").getMethod("state").invoke(null);
         Object scene = Class.forName("ivf.forge.client.audio.AcousticScene").getMethod("report").invoke(null);
         return "; reverb " + reverb + "; scene " + scene;
      } catch (ReflectiveOperationException var2) {
         return "";
      }
   }

   private static void finish(String result, Minecraft mc) {
      if (!finished) {
         finished = true;

         try {
            if (root != null) {
               Files.writeString(root.resolve("result.txt"), result + "\n");
               Files.write(root.resolve("clips.csv"), LOG);
            }
         } catch (IOException var3) {
            throw new UncheckedIOException(var3);
         }

         System.out.println("IVF ACOUSTICS DEMO " + result);
         mc.stop();
      }
   }

   private record Clip(String name, int spot, double seconds, double rest, AcousticsDemoClient.Script script) {
   }

   private interface Script {
      void at(int var1, Vec3 var2);
   }
}
