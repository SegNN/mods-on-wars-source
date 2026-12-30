package ivf.forge.client;

import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.TickProfile;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.HumveeRig;
import ivf.humvee.HumveeSpec;
import ivf.physics.body.BodyHandle;
import ivf.physics.bridge.CollisionBox;
import ivf.physics.geometry.ShapeProjection;
import ivf.physics.math.Vec3;
import ivf.physics.world.PhysicsWorld;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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
import net.minecraftforge.client.event.RenderGuiEvent.Post;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class FleetClientSmoke {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.fleetSmoke");
   private static final int[] COUNTS = new int[]{2, 4, 8, 16};
   private static final double PITCH_X = 3.9;
   private static final List<HumveeEntity> vehicles = new ArrayList<>();
   private static final List<double[]> serverSamples = new ArrayList<>();
   private static final List<Long> frameSamples = new ArrayList<>();
   private static final List<String> rows = new ArrayList<>();
   private static final List<String> overBudget = new ArrayList<>();
   private static CompletableFuture<Void> action;
   private static boolean opened;
   private static boolean finished;
   private static volatile boolean ready;
   private static volatile boolean measuring;
   private static volatile boolean completed;
   private static volatile String failure;
   private static volatile int phase = -1;
   private static volatile double spawnMs;
   private static int clientTicks;
   private static int warmTicks;
   private static int measuredTicks;
   private static long serverStarted;
   private static long previousStep;
   private static long lastFrame;
   private static double groundY;

   private FleetClientSmoke() {
   }

   @SubscribeEvent
   public static void clientTick(ClientTickEvent event) {
      if (ENABLED && !finished && event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         clientTicks++;

         try {
            if (action != null && action.isCompletedExceptionally()) {
               action.join();
            }

            if (failure != null) {
               throw new IllegalStateException(failure);
            }

            if (!opened && mc.getOverlay() == null && IvfClientEvents.shader() != null) {
               mc.options.renderDistance().set(4);
               mc.options.simulationDistance().set(5);
               mc.options.pauseOnLostFocus = false;
               mc.options.framerateLimit().set(60);
               GameRules rules = new GameRules();
               ((BooleanValue)rules.getRule(GameRules.RULE_DOMOBSPAWNING)).set(false, null);
               ((BooleanValue)rules.getRule(GameRules.RULE_DAYLIGHT)).set(false, null);
               LevelSettings settings = new LevelSettings(
                  "IVF fleet isolated benchmark", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
               );
               mc.createWorldOpenFlows()
                  .createFreshLevel(
                     "ivf-fleet-smoke-" + System.currentTimeMillis(),
                     settings,
                     new WorldOptions(1167L, false, false),
                     access -> ((WorldPreset)access.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT)).createWorldDimensions()
                  );
               opened = true;
            } else if (opened && action == null && mc.player != null && mc.hasSingleplayerServer()) {
               IntegratedServer server = mc.getSingleplayerServer();
               UUID player = mc.player.getUUID();
               action = CompletableFuture.runAsync(() -> {
                  ServerLevel level = server.overworld();

                  for (int x = -2; x <= 2; x++) {
                     for (int z = -2; z <= 2; z++) {
                        level.getChunk(x, z);
                     }
                  }

                  groundY = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 0, 0);
                  level.setDayTime(6000L);
                  ServerPlayer p = server.getPlayerList().getPlayer(player);
                  p.teleportTo(level, 22.0, groundY + 16.0, 22.0, 135.0F, 25.0F);
                  p.getAbilities().flying = true;
                  p.onUpdateAbilities();
                  ready = true;
               }, server);
            }

            if (completed && !measuring) {
               flushFrames();
               finish(mc);
            }

            if (clientTicks > 2400) {
               throw new IllegalStateException("Fleet smoke timeout phase=" + phase);
            }
         } catch (Exception var4) {
            failure = var4.toString();
            finish(mc);
         }
      }
   }

   @SubscribeEvent
   public static void serverTick(ServerTickEvent event) {
      if (ENABLED && ready && !completed && failure == null) {
         IntegratedServer server = Minecraft.getInstance().getSingleplayerServer();
         if (server != null) {
            try {
               ServerLevel level = server.overworld();
               if (event.phase == Phase.START) {
                  if (!measuring) {
                     if (++warmTicks < 100) {
                        return;
                     }

                     warmTicks = 0;
                     phase++;
                     measuredTicks = 0;
                     serverSamples.clear();
                     long started = System.nanoTime();
                     int count = COUNTS[phase];
                     int columns = count == 2 ? 2 : (int)Math.ceil(Math.sqrt(count));
                     int rows = (count + columns - 1) / columns;
                     ArrayList<CollisionBox> bounds = new ArrayList<>();

                     for (int i = 0; i < count; i++) {
                        double x = (i % columns - (columns - 1) / 2.0) * 3.9;
                        double z = (i / columns - (rows - 1) / 2.0) * HumveeSpec.FLEET_PITCH_Z;
                        HumveeEntity h = HumveeEntity.spawn(level, x, groundY + 8.0, z, 0.0F);
                        if (h == null) {
                           throw new IllegalStateException("Fleet spawn failed");
                        }

                        vehicles.add(h);
                        HumveeRig rig = h.rig();
                        PhysicsWorld world = VehicleWorld.get(level).physics();
                        CollisionBox box = null;

                        for (BodyHandle body : rig.bodies()) {
                           CollisionBox child = CollisionBox.of(world.definition(body), world.state(body));
                           box = box == null ? child : box.union(child);
                        }

                        for (CollisionBox other : bounds) {
                           if (box.minimum().x() < other.maximum().x()
                              && other.minimum().x() < box.maximum().x()
                              && box.minimum().z() < other.maximum().z()
                              && other.minimum().z() < box.maximum().z()) {
                              throw new IllegalStateException("Initial fleet overlap");
                           }
                        }

                        bounds.add(box);
                        Vec3 inward = new Vec3(-x, 0.0, -z);
                        if (inward.length() > 0.2) {
                           for (BodyHandle body : rig.bodies()) {
                              world.addImpulse(body, inward.normalized().multiply(1.1 * world.definition(body).mass().mass()), world.state(body).centerOfMass());
                           }
                        }
                     }

                     spawnMs = (System.nanoTime() - started) / 1000000.0;
                     measuring = true;
                     System.out.println("IVF FLEET GAME start n=" + count + " spawn_ms=" + spawnMs);
                  }

                  previousStep = VehicleWorld.get(level).physics().snapshot().step();
                  TickProfile.takeMeans();
                  serverStarted = System.nanoTime();
               } else if (measuring) {
                  double tickMs = (System.nanoTime() - serverStarted) / 1000000.0;
                  PhysicsWorld world = VehicleWorld.get(level).physics();
                  long step = world.snapshot().step();
                  if (step - previousStep != 6L) {
                     throw new IllegalStateException("Fleet did not advance six physics steps: " + (step - previousStep));
                  }

                  double lowest = Double.POSITIVE_INFINITY;

                  for (HumveeEntity hx : vehicles) {
                     HumveeRig rig = hx.rig();
                     lowest = Math.min(
                        lowest, ShapeProjection.range(world.definition(rig.car().chassis()), world.state(rig.car().chassis()), Vec3.Y).minimum() - groundY
                     );
                  }

                  double[] phases = TickProfile.takeMeans();
                  serverSamples.add(new double[]{measuredTicks, tickMs, lowest, phases[0], phases[1], phases[2], phases[3], phases[4]});
                  if (lowest < -0.05) {
                     world.setContactDiagnostics(true);
                     Files.createDirectories(output());
                     Files.writeString(
                        output().resolve("failure-states.txt"),
                        "count=" + COUNTS[phase] + " tick=" + measuredTicks + " lowest=" + lowest + "\n" + world.snapshot() + "\n"
                     );

                     try (BufferedWriter writer = Files.newBufferedWriter(output().resolve("n" + COUNTS[phase] + "-server.csv"))) {
                        writeServer(writer);
                     }

                     throw new IllegalStateException("Hull penetrated terrain: " + lowest + " tick=" + measuredTicks);
                  }

                  if (++measuredTicks == 100) {
                     Path out = output();
                     Files.createDirectories(out);

                     try (BufferedWriter writer = Files.newBufferedWriter(out.resolve("n" + COUNTS[phase] + "-server.csv"))) {
                        writeServer(writer);
                     }

                     double[] costs = serverSamples.stream().mapToDouble(s -> s[1]).sorted().toArray();
                     synchronized (FleetClientSmoke.rows) {
                        FleetClientSmoke.rows
                           .add(
                              String.format(
                                 Locale.ROOT,
                                 "%d,%.3f,%.3f,%.3f,%.3f,%d",
                                 COUNTS[phase],
                                 spawnMs,
                                 Arrays.stream(costs).average().orElseThrow(),
                                 costs[94],
                                 costs[99],
                                 Arrays.stream(costs).filter(c -> c >= 50.0).count()
                              )
                           );
                     }

                     double[] worst = serverSamples.stream().max(Comparator.comparingDouble(s -> s[1])).orElseThrow();
                     long over = Arrays.stream(costs).filter(c -> c >= 50.0).count();
                     if (over > 0L) {
                        synchronized (FleetClientSmoke.rows) {
                           overBudget.add(
                              String.format(
                                 Locale.ROOT,
                                 "n=%d max tick %.1f ms at tick %.0f of the drop (vehicle physics %.1f ms), %d tick(s) at 50 ms or more",
                                 COUNTS[phase],
                                 worst[1],
                                 worst[0],
                                 worst[5],
                                 over
                              )
                           );
                        }
                     }

                     measuring = false;

                     for (HumveeEntity hx : vehicles) {
                        hx.discard();
                     }

                     vehicles.clear();
                     if (phase == COUNTS.length - 1) {
                        completed = true;
                     }
                  }
               }
            } catch (Exception var29) {
               failure = var29.toString();
               measuring = false;
               completed = true;
            }
         }
      }
   }

   @SubscribeEvent
   public static void rendered(Post event) {
      if (ENABLED && !finished) {
         long now = System.nanoTime();
         if (measuring) {
            if (lastFrame != 0L) {
               frameSamples.add(now - lastFrame);
            }

            lastFrame = now;
         } else if (lastFrame != 0L) {
            flushFrames();
         }
      }
   }

   private static void flushFrames() {
      if (lastFrame != 0L) {
         try {
            Files.createDirectories(output());

            try (BufferedWriter writer = Files.newBufferedWriter(output().resolve("n" + COUNTS[Math.max(0, phase)] + "-frames.csv"))) {
               writer.write("frame_ms\n");

               for (long nanos : frameSamples) {
                  writer.write(nanos / 1000000.0 + "\n");
               }
            }
         } catch (IOException var6) {
            failure = var6.toString();
         }

         frameSamples.clear();
         lastFrame = 0L;
      }
   }

   private static void writeServer(BufferedWriter writer) throws IOException {
      writer.write("tick,server_ms,lowest_hull_m," + String.join(",", Arrays.stream(TickProfile.PHASES).map(p -> p.replace('+', '_') + "_ms").toList()) + "\n");

      for (double[] sample : serverSamples) {
         writer.write(
            String.format(
               Locale.ROOT, "%.0f,%.6f,%.6f,%.6f,%.6f,%.6f,%.6f,%.6f%n", sample[0], sample[1], sample[2], sample[3], sample[4], sample[5], sample[6], sample[7]
            )
         );
      }
   }

   private static Path output() {
      return Path.of(System.getProperty("ivf.fleetSmokeReport"));
   }

   private static void finish(Minecraft mc) {
      if (!finished) {
         finished = true;

         try {
            Files.createDirectories(output());
            synchronized (rows) {
               Files.writeString(
                  output().resolve("summary.csv"),
                  "vehicles,spawn_ms,mean_server_ms,p95_server_ms,max_server_ms,ticks_over50\n" + String.join("\n", rows) + "\n"
               );
            }

            boolean budget = rows.size() == 4 && rows.stream().allMatch(row -> row.endsWith(",0"));
            String run = "real Forge integrated server, 2/4/8/16 drops, complete ticks and frame intervals saved; 60 FPS limit; spawning measured separately";
            String result = failure != null
               ? "FAIL: " + failure
               : (
                  budget
                     ? "PASS: " + run
                     : "BUDGET FAIL: no initial overlap, all four phases ran, no hull went into the ground; only the 50 ms tick budget is exceeded: "
                        + String.join("; ", overBudget)
                        + ". Known limit: a heap of 8+ colliding vehicles exceeds 50 ms (docs/fleet-optimization.md), and :vehicle-humvee:fleetBenchmark fails the same budget in the same drop (3.9 m x FLEET_PITCH_Z grid, 8 m, 1.1 m/s inward). Per-tick phases: n*-server.csv. "
                        + run
               );
            Files.writeString(output().resolve("result.txt"), result + "\n");
            System.out.println("IVF FLEET GAME " + result);
         } catch (IOException var5) {
            throw new UncheckedIOException(var5);
         }

         mc.stop();
      }
   }
}
