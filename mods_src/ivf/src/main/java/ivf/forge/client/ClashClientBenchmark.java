package ivf.forge.client;

import com.mojang.authlib.GameProfile;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.VehicleNetwork;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.HumveeLivery;
import ivf.humvee.HumveeRig;
import ivf.humvee.HumveeVariant;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import ivf.physics.world.PhysicsWorld;
import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.player.Player;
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
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class ClashClientBenchmark {
   public static final boolean ENABLED = Boolean.getBoolean("ivf.clashBenchmark");
   private static final String[] SCENES = System.getProperty("ivf.clashScenes", "apart,head_on,t_bone,grinding,overlap,stacked,pile").split(",");
   private static final int SCENE_TICKS = Integer.getInteger("ivf.clashSceneTicks", 300);
   private static final int WARM_TICKS = 60;
   private static final List<HumveeEntity> TRUCKS = new ArrayList<>();
   private static final List<ServerPlayer> DRIVERS = new ArrayList<>();
   private static final List<String> FRAMES = new ArrayList<>(List.of("scene,frame_ms,time_ns"));
   private static final List<String> CLIENT = new ArrayList<>(List.of("scene,tick,client_tick_ms,time_ns"));
   private static final List<String> SERVER = new ArrayList<>(List.of("scene,tick,server_ms,physics_steps,contacts,time_ns,microsteps"));
   private static final List<String> SUMMARY = new ArrayList<>();
   private static CompletableFuture<Void> action;
   private static boolean opened;
   private static boolean finished;
   private static volatile boolean ready;
   private static volatile boolean measuring;
   private static volatile boolean completed;
   private static volatile String failure;
   private static volatile int scene = -1;
   private static volatile int age;
   private static volatile int warm;
   private static double ground;
   private static final boolean NATURAL = Boolean.getBoolean("ivf.clashNatural");
   private static int ox;
   private static int oz;
   private static final boolean LOCAL = Boolean.getBoolean("ivf.clashLocalDriver");
   private static volatile double localThrottle;
   private static volatile double localSteering;
   private static long lastWall;
   private static long lastFrame;
   private static long clientStart;
   private static long serverStart;
   private static long step;
   private static long gcCount;
   private static long gcMillis;
   private static int clientTicks;
   private static int readyTicks;

   private ClashClientBenchmark() {
   }

   private static Path output() {
      return Path.of(System.getProperty("ivf.clashReport"));
   }

   @SubscribeEvent
   public static void client(ClientTickEvent event) {
      if (ENABLED && !finished) {
         Minecraft mc = Minecraft.getInstance();
         if (event.phase == Phase.START) {
            clientStart = System.nanoTime();
         } else {
            clientTicks++;
            if (measuring) {
               CLIENT.add(String.format(Locale.ROOT, "%d,%d,%.4f,%d", scene, age, (System.nanoTime() - clientStart) / 1000000.0, System.nanoTime()));
            }

            try {
               if (action != null && action.isCompletedExceptionally()) {
                  action.join();
               }

               if (failure != null) {
                  throw new IllegalStateException(failure);
               }

               if (!opened && mc.getOverlay() == null && IvfClientEvents.shader() != null) {
                  mc.options.renderDistance().set(8);
                  mc.options.simulationDistance().set(6);
                  mc.options.pauseOnLostFocus = false;
                  mc.options.enableVsync().set(false);
                  mc.options.framerateLimit().set(260);
                  mc.options.particles().set(ParticleStatus.ALL);
                  mc.options.bobView().set(false);
                  mc.options.guiScale().set(2);
                  GameRules rules = new GameRules();
                  ((BooleanValue)rules.getRule(GameRules.RULE_DOMOBSPAWNING)).set(false, null);
                  ((BooleanValue)rules.getRule(GameRules.RULE_DAYLIGHT)).set(false, null);
                  LevelSettings settings = new LevelSettings(
                     "IVF clash benchmark", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
                  );
                  mc.createWorldOpenFlows()
                     .createFreshLevel(
                        "ivf-clash-" + System.currentTimeMillis(),
                        settings,
                        new WorldOptions(1167L, false, false),
                        access -> ((WorldPreset)access.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(NATURAL ? WorldPresets.NORMAL : WorldPresets.FLAT))
                           .createWorldDimensions()
                     );
                  opened = true;
               } else if (opened && action == null && mc.player != null && mc.hasSingleplayerServer()) {
                  IntegratedServer server = mc.getSingleplayerServer();
                  UUID player = mc.player.getUUID();
                  action = CompletableFuture.runAsync(() -> {
                     ServerLevel world = server.overworld();
                     if (NATURAL) {
                        origin(world);
                     }

                     for (int x = -3; x <= 3; x++) {
                        for (int z = -2; z <= 5; z++) {
                           world.getChunk((ox >> 4) + x, (oz >> 4) + z);
                        }
                     }

                     ground = world.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, ox, oz + 22);
                     world.setDayTime(6000L);
                     ServerPlayer p = server.getPlayerList().getPlayer(player);
                     p.teleportTo(world, ox + 18, ground + 5.0, oz + 27, 90.0F, 12.0F);
                     p.getAbilities().flying = true;
                     p.onUpdateAbilities();
                     ready = true;
                  }, server);
               }

               if (LOCAL && ready) {
                  VehicleWorld.localDriverInput = v -> new HumveeRig.Input(localThrottle, 0.0, localSteering, false);
               }

               if (completed) {
                  finish(mc, failure == null ? "PASS: " + SCENES.length + " scenes of " + SCENE_TICKS + " ticks" : "FAIL: " + failure);
               }

               if (ready) {
                  readyTicks++;
               }

               if (readyTicks > SCENES.length * (SCENE_TICKS + 60 + 40) * 2 + 1200 || clientTicks > 72000) {
                  throw new IllegalStateException("Clash benchmark timeout scene=" + scene);
               }
            } catch (Exception var4) {
               finish(mc, "FAIL: " + var4);
            }
         }
      }
   }

   public static void presented() {
      if (ENABLED && !finished) {
         long now = System.nanoTime();
         long wall = System.currentTimeMillis();
         if (measuring && lastFrame != 0L) {
            FRAMES.add(String.format(Locale.ROOT, "%d,%.4f,%d", scene, (now - lastFrame) / 1000000.0, now));
            if (now - lastFrame > 40000000L) {
               System.out
                  .println(
                     "IVF CLASH long frame "
                        + String.format(Locale.ROOT, "%.1f", (now - lastFrame) / 1000000.0)
                        + " ms wall "
                        + lastWall
                        + ".."
                        + wall
                        + " scene="
                        + SCENES[scene]
                  );
            }
         }

         lastFrame = now;
         lastWall = wall;
      }
   }

   @SubscribeEvent
   public static void server(ServerTickEvent event) {
      if (ENABLED && ready && !completed && failure == null) {
         IntegratedServer server = Minecraft.getInstance().getSingleplayerServer();
         if (server != null) {
            try {
               ServerLevel level = server.overworld();
               if (event.phase == Phase.START) {
                  if (scene < 0) {
                     if (++warm < 80) {
                        return;
                     }

                     setup(0);
                  }

                  if (!measuring && ++warm >= 60) {
                     measuring = true;
                     age = 0;
                     gcMark();
                     System.out.println("IVF CLASH measure scene=" + SCENES[scene]);
                  }

                  drive(level);
                  VehicleWorld manager = VehicleWorld.find(level);
                  step = manager == null ? 0L : manager.physics().snapshot().step();
                  serverStart = System.nanoTime();
               } else if (measuring) {
                  VehicleWorld manager = VehicleWorld.find(level);
                  PhysicsWorld physics = manager == null ? null : manager.physics();
                  SERVER.add(
                     String.format(
                        Locale.ROOT,
                        "%d,%d,%.4f,%d,%d,%d,%d",
                        scene,
                        age,
                        (System.nanoTime() - serverStart) / 1000000.0,
                        physics == null ? 0L : physics.snapshot().step() - step,
                        physics == null ? 0 : physics.contacts().size(),
                        System.nanoTime(),
                        physics == null ? 0 : physics.lastMicrosteps()
                     )
                  );
                  if (++age >= SCENE_TICKS) {
                     measuring = false;
                     summarize(Minecraft.getInstance());
                     if (scene == SCENES.length - 1) {
                        completed = true;
                     } else {
                        setup(scene + 1);
                     }
                  }
               }
            } catch (Exception var5) {
               failure = var5.toString();
               completed = true;
            }
         }
      }
   }

   private static void drive(ServerLevel level) {
      for (int i = 0; i < TRUCKS.size(); i++) {
         HumveeEntity h = TRUCKS.get(i);
         String sceneName = SCENES[scene];

         float throttle = switch (sceneName) {
            case "apart", "overlap", "stacked" -> 0.0F;
            case "t_bone" -> i == 0 ? 1.0F : 0.0F;
            default -> 1.0F;
         };
         float steering = SCENES[scene].equals("grinding") ? (i == 0 ? -0.6F : 0.6F) : 0.0F;
         if (LOCAL && i == 0) {
            localThrottle = throttle;
            localSteering = steering;
         } else {
            h.control((Player)DRIVERS.get(i), new VehicleNetwork.Controls(h.getId(), level.getGameTime(), throttle, 0.0F, steering, false, false, false, false));
         }
      }
   }

   private static void setup(int next) {
      for (ServerPlayer driver : DRIVERS) {
         driver.stopRiding();
      }

      DRIVERS.clear();

      for (HumveeEntity h : TRUCKS) {
         h.discard();
      }

      TRUCKS.clear();
      scene = next;
      warm = 0;
      age = 0;
      ServerLevel level = Minecraft.getInstance().getSingleplayerServer().overworld();
      String physics = SCENES[scene];

      double[][] at = switch (physics) {
         case "apart" -> new double[][]{{-6.0, 22.0, 0.0, 0.35}, {6.0, 22.0, 0.0, 0.35}};
         case "head_on" -> new double[][]{{0.0, 16.0, 0.0, 0.35}, {0.0, 38.0, 180.0, 0.35}};
         case "t_bone" -> new double[][]{{0.0, 14.0, 0.0, 0.35}, {0.0, 30.0, 90.0, 0.35}};
         case "overlap" -> new double[][]{{-1.2, 22.0, 0.0, 0.35}, {6.0, 22.0, 0.0, 0.35}};
         case "stacked" -> new double[][]{{0.0, 22.0, 0.0, 0.35}, {0.0, 22.5, 15.0, 3.6}};
         case "pile" -> new double[][]{
            {-9.0, 22.0, 90.0, 0.35},
            {9.0, 22.0, 270.0, 0.35},
            {0.0, 13.0, 0.0, 0.35},
            {0.0, 31.0, 180.0, 0.35},
            {-6.5, 15.5, 45.0, 0.35},
            {6.5, 28.5, 225.0, 0.35}
         };
         default -> new double[][]{{-1.7, 22.0, 0.0, 0.35}, {1.7, 22.0, 0.0, 0.35}};
      };

      for (int i = 0; i < at.length; i++) {
         double x = ox + at[i][0];
         double z = oz + at[i][1];
         double y = top(level, x, z) + (at[i][3] - 0.35) + 0.6;
         HumveeEntity h = HumveeEntity.spawn(level, x, y, z, (float)at[i][2], HumveeVariant.URAL4320, HumveeLivery.GREEN);
         if (h == null) {
            throw new IllegalStateException("Cannot spawn Ural scene=" + SCENES[scene] + " index=" + i);
         }

         TRUCKS.add(h);
         ServerPlayer driver = (ServerPlayer)(LOCAL && i == 0
            ? (ServerPlayer)level.getServer().getPlayerList().getPlayers().get(0)
            : FakePlayerFactory.get(level, new GameProfile(UUID.nameUUIDFromBytes(("clash-driver-" + i).getBytes(StandardCharsets.UTF_8)), "Clash" + i)));
         if (LOCAL && i == 0) {
            driver.stopRiding();
            driver.teleportTo(level, x, y + 2.0, z, 0.0F, 0.0F);
         } else {
            driver.setPos(x, y + 2.0, z);
         }

         if (!h.mount(driver, 0)) {
            throw new IllegalStateException("Cannot mount clash driver");
         }

         DRIVERS.add(driver);
         h.rig().engine().start();
      }

      if (SCENES[scene].equals("overlap")) {
         PhysicsWorld world = VehicleWorld.get(level).physics();
         Vec3 shift = new Vec3(-4.8, 0.0, 0.0);

         for (BodyHandle body : TRUCKS.get(1).rig().physicalBodies()) {
            BodyState s = world.state(body);
            world.restoreLoosePose(body, new BodyState(s.position().add(shift), s.rotation(), s.centerOfMass().add(shift), Vec3.ZERO, Vec3.ZERO, true));
         }
      }
   }

   private static void origin(ServerLevel world) {
      int trees = 0;
      int wet = 0;
      int steep = 0;
      int level = 0;

      for (int r = 0; r <= 960; r += 32) {
         for (int cx = -r; cx <= r; cx += 32) {
            for (int cz = -r; cz <= r; cz += 32) {
               if (Math.max(Math.abs(cx), Math.abs(cz)) == r) {
                  for (int x = cx - 12 >> 4; x <= cx + 12 >> 4; x++) {
                     for (int z = cz + 5 >> 4; z <= cz + 39 >> 4; z++) {
                        world.getChunk(x, z);
                     }
                  }

                  int lo = Integer.MAX_VALUE;
                  int hi = Integer.MIN_VALUE;
                  boolean dry = true;

                  for (int x = -12; x <= 12 && dry; x += 3) {
                     for (int z = 5; z <= 39 && dry; z += 3) {
                        int h = world.getHeight(Types.MOTION_BLOCKING, cx + x, cz + z);
                        int g = world.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, cx + x, cz + z);
                        BlockPos below = new BlockPos(cx + x, g - 1, cz + z);
                        if (h != g) {
                           dry = false;
                           trees++;
                        } else if (!world.getFluidState(below).isEmpty()) {
                           dry = false;
                           wet++;
                        }

                        lo = Math.min(lo, g);
                        hi = Math.max(hi, g);
                     }
                  }

                  if (dry && hi - lo > 5) {
                     steep++;
                  }

                  if (dry && hi - lo < 1) {
                     level++;
                  }

                  if (dry && hi - lo <= 5 && hi - lo >= 1) {
                     ox = cx;
                     oz = cz;
                     System.out.println("IVF CLASH natural arena at " + ox + "," + oz + " surface " + lo + ".." + hi);
                     return;
                  }
               }
            }
         }
      }

      throw new IllegalStateException("No open patch near the spawn: trees " + trees + ", water " + wet + ", steep " + steep + ", level " + level);
   }

   private static int top(ServerLevel level, double x, double z) {
      int high = Integer.MIN_VALUE;

      for (int dx = -4; dx <= 4; dx++) {
         for (int dz = -4; dz <= 4; dz++) {
            high = Math.max(high, level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, (int)Math.floor(x) + dx, (int)Math.floor(z) + dz));
         }
      }

      return high;
   }

   private static void gcMark() {
      long count = 0L;
      long millis = 0L;

      for (GarbageCollectorMXBean gc : ManagementFactory.getGarbageCollectorMXBeans()) {
         count += Math.max(0L, gc.getCollectionCount());
         millis += Math.max(0L, gc.getCollectionTime());
      }

      gcCount = count;
      gcMillis = millis;
   }

   private static void summarize(Minecraft mc) {
      long count = 0L;
      long millis = 0L;

      for (GarbageCollectorMXBean gc : ManagementFactory.getGarbageCollectorMXBeans()) {
         count += Math.max(0L, gc.getCollectionCount());
         millis += Math.max(0L, gc.getCollectionTime());
      }

      String name = SCENES[scene];
      String key = scene + ",";
      double[] frames = values(FRAMES, key, 1);
      double[] client = values(CLIENT, key, 2);
      double[] server = values(SERVER, key, 2);
      double[] contacts = values(SERVER, key, 4);
      double[] micro = values(SERVER, key, 6);
      SUMMARY.add(
         String.format(
            Locale.ROOT,
            "%s: frames %d, fps %.0f, frame ms p50 %.2f p95 %.2f p99 %.2f max %.1f, over 33 ms %d, over 50 ms %d, over 100 ms %d, over 250 ms %d | client tick ms p50 %.2f p99 %.2f max %.1f | server ms p50 %.2f p99 %.2f max %.1f | contacts max %.0f, microsteps p99 %.0f max %.0f | gc %d (%d ms) | particles %s",
            name,
            frames.length,
            frames.length == 0 ? 0.0 : 1000 * frames.length / Arrays.stream(frames).sum(),
            pct(frames, 0.5),
            pct(frames, 0.95),
            pct(frames, 0.99),
            pct(frames, 1.0),
            over(frames, 33.0),
            over(frames, 50.0),
            over(frames, 100.0),
            over(frames, 250.0),
            pct(client, 0.5),
            pct(client, 0.99),
            pct(client, 1.0),
            pct(server, 0.5),
            pct(server, 0.99),
            pct(server, 1.0),
            pct(contacts, 1.0),
            pct(micro, 0.99),
            pct(micro, 1.0),
            count - gcCount,
            millis - gcMillis,
            mc.particleEngine.countParticles()
         )
      );
      System.out.println("IVF CLASH " + SUMMARY.get(SUMMARY.size() - 1));
   }

   private static double[] values(List<String> rows, String key, int column) {
      return rows.stream().filter(r -> r.startsWith(key)).mapToDouble(r -> Double.parseDouble(r.split(",")[column])).sorted().toArray();
   }

   private static double pct(double[] sorted, double p) {
      return sorted.length == 0 ? 0.0 : sorted[Math.min(sorted.length - 1, (int)Math.floor(p * (sorted.length - 1)))];
   }

   private static long over(double[] values, double ms) {
      return Arrays.stream(values).filter(v -> v > ms).count();
   }

   private static void finish(Minecraft mc, String result) {
      if (!finished) {
         finished = true;

         try {
            Files.createDirectories(output());
            Files.write(output().resolve("frames.csv"), FRAMES);
            Files.write(output().resolve("client-ticks.csv"), CLIENT);
            Files.write(output().resolve("server-ticks.csv"), SERVER);
            Files.write(output().resolve("summary.txt"), SUMMARY);
            Files.writeString(output().resolve("result.txt"), result + "\n");
            System.out.println("IVF CLASH " + result);
         } catch (Exception var3) {
            throw new IllegalStateException(var3);
         }

         mc.stop();
      }
   }
}
