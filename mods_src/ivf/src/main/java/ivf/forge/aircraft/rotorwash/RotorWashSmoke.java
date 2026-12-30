package ivf.forge.aircraft.rotorwash;

import com.mojang.blaze3d.platform.NativeImage;
import ivf.forge.client.IvfClientEvents;
import ivf.forge.client.particle.VehicleParticleClient;
import ivf.forge.client.particle.WreckSmokeDefinitions;
import ivf.physics.math.Vec3;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.GameRules.BooleanValue;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.levelgen.presets.WorldPreset;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class RotorWashSmoke {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.rotorWashSmoke");
   private static final double R = 7.32;
   private static final double THRUST = 78453.2;
   private static final double RHO = 1.225;
   private static int stage;
   private static int ticks;
   private static int since;
   private static int index;
   private static int wait;
   private static boolean done;
   private static CompletableFuture<?> action;
   private static final List<Consumer<Minecraft>> SCRIPT = new ArrayList<>();
   private static final List<String> LOG = new ArrayList<>();
   private static final List<Double> FRAMES = new ArrayList<>();
   private static String scene;
   private static String expect;
   private static long lastFrame;
   private static long emitted0;
   private static Vec3 home;
   private static double hubHeight = 14.0;
   private static double hubX;
   private static double hubZ;
   private static double flight;
   private static int flown;
   private static boolean blowing;
   private static boolean smoke;
   private static int top;
   private static boolean reported;

   private RotorWashSmoke() {
   }

   private static Path output() {
      return Path.of(System.getProperty("ivf.trackedReport")).resolve("rotor-wash");
   }

   private static void server(Consumer<MinecraftServer> job) {
      IntegratedServer s = Minecraft.getInstance().getSingleplayerServer();
      action = CompletableFuture.runAsync(() -> job.accept(s), s);
   }

   private static void capture(String name, Minecraft mc) {
      report();

      try {
         Files.createDirectories(output());
         NativeImage image = Screenshot.takeScreenshot(mc.getMainRenderTarget());

         try {
            image.writeToFile(output().resolve("wash-" + name + ".png"));
         } catch (Throwable var6) {
            if (image != null) {
               try {
                  image.close();
               } catch (Throwable var5) {
                  var6.addSuppressed(var5);
               }
            }

            throw var6;
         }

         if (image != null) {
            image.close();
         }
      } catch (IOException var7) {
         throw new RuntimeException(var7);
      }
   }

   @SubscribeEvent
   public static void frame(RenderTickEvent event) {
      if (ENABLED && event.phase == Phase.START && scene != null) {
         long now = System.nanoTime();
         if (lastFrame != 0L) {
            FRAMES.add((now - lastFrame) / 1000000.0);
         }

         lastFrame = now;
      }
   }

   private static void report() {
      if (scene != null && !reported) {
         reported = true;
         Minecraft mc = Minecraft.getInstance();
         ArrayList<Double> f = new ArrayList<>(FRAMES);
         Collections.sort(f);
         double mean = f.stream().mapToDouble(Double::doubleValue).average().orElse(Double.NaN);
         double p95 = f.isEmpty() ? Double.NaN : f.get((int)Math.min((double)(f.size() - 1), Math.floor(f.size() * 0.95)));
         VehicleParticleClient.Diagnostics d = VehicleParticleClient.diagnostics();
         long made = d.emitted().getOrDefault("wash", 0L) - emitted0;
         String field = "inactive";

         for (RotorWash.Source s : RotorWash.clientSources()) {
            if (s.level == mc.level && s.field.active) {
               field = String.format(
                  Locale.ROOT,
                  "peak %.1f m/s, foot %.1f m from hub, reach %.0f m",
                  s.field.peak,
                  Math.hypot(s.field.footX - s.field.hubX, s.field.footZ - s.field.hubZ),
                  s.field.reach
               );
            }
         }

         String line = String.format(
            Locale.ROOT,
            "%-24s ground %-7s (wanted %-7s) wash particles made %5d (ripples so far %d)  alive %5s (budget %5d)  frame ms mean %6.2f p95 %6.2f  field: %s",
            scene,
            groundClass(mc),
            expect,
            made,
            RotorWashClient.ripplesMade,
            mc.particleEngine.countParticles(),
            d.live(),
            mean,
            p95,
            field
         );
         LOG.add(line);
         System.out.println("IVF ROTORWASH SMOKE " + line);
         if (expect != null && !expect.equals(groundClass(mc))) {
            throw new IllegalStateException("scene " + scene + ": the ground was classed " + groundClass(mc) + ", not " + expect);
         } else if (expect != null && made < 150L) {
            throw new IllegalStateException("scene " + scene + ": only " + made + " wash particles");
         }
      }
   }

   private static void endScene() {
      scene = null;
   }

   private static String groundClass(Minecraft mc) {
      return mc.level != null && home != null ? RotorWashClient.describe(mc.level, home.x() + 7.32, home.z()) : "-";
   }

   private static void begin(String name, String wanted) {
      endScene();
      scene = name;
      expect = wanted;
      reported = false;
      lastFrame = 0L;
      FRAMES.clear();
      emitted0 = VehicleParticleClient.diagnostics().emitted().getOrDefault("wash", 0L);
   }

   private static void look(Vec3 eye, Vec3 at) {
      UUID uuid = Minecraft.getInstance().player.getUUID();
      Vec3 p = home.add(eye);
      Vec3 d = home.add(at).subtract(p).normalized();
      server(s -> {
         ServerPlayer pl = s.getPlayerList().getPlayer(uuid);
         pl.getAbilities().flying = true;
         pl.onUpdateAbilities();
         float yaw = (float)Math.toDegrees(Math.atan2(-d.x(), d.z()));
         float pitch = (float)Math.toDegrees(-Math.asin(Math.max(-1.0, Math.min(1.0, d.y()))));
         pl.connection.teleport(p.x(), p.y() - pl.getEyeHeight(), p.z(), yaw, pitch);
      });
      wait = ticks + 20;
   }

   private static void waitTicks(int n) {
      SCRIPT.add(mc -> wait = ticks + n);
   }

   private static void ground(ServerLevel level, String kind) {
      BlockState surface = switch (kind) {
         case "sand" -> Blocks.SAND.defaultBlockState();
         case "snow" -> Blocks.SNOW_BLOCK.defaultBlockState();
         case "water" -> Blocks.WATER.defaultBlockState();
         default -> Blocks.GRASS_BLOCK.defaultBlockState();
      };
      BlockState under = kind.equals("water")
         ? Blocks.WATER.defaultBlockState()
         : (!kind.equals("grass") && !kind.equals("leaves") ? surface : Blocks.DIRT.defaultBlockState());
      int r = 48;
      MutableBlockPos pos = new MutableBlockPos();

      for (int dx = -r; dx <= r; dx++) {
         for (int dz = -r; dz <= r; dz++) {
            if (dx * dx + dz * dz <= r * r) {
               int x = (int)Math.floor(home.x()) + dx;
               int z = (int)Math.floor(home.z()) + dz;
               level.setBlock(pos.set(x, top - 1, z), surface, 18);
               level.setBlock(pos.set(x, top - 2, z), under, 18);

               for (int y = top; y < top + 6; y++) {
                  if (!level.getBlockState(pos.set(x, y, z)).isAir()) {
                     level.setBlock(pos, Blocks.AIR.defaultBlockState(), 18);
                  }
               }
            }
         }
      }

      if (kind.equals("leaves")) {
         BlockState leaf = (BlockState)Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
         double[][] mounds = new double[][]{{13.0, 0.0}, {-14.0, 6.0}, {4.0, -17.0}, {-8.0, -24.0}, {24.0, 12.0}, {-27.0, -8.0}};

         for (double[] m : mounds) {
            for (int dx = -2; dx <= 2; dx++) {
               for (int dzx = -2; dzx <= 2; dzx++) {
                  for (int h = 0; h < 3; h++) {
                     if (h != 2 || Math.abs(dx) != 2 && Math.abs(dzx) != 2) {
                        level.setBlock(pos.set((int)Math.floor(home.x() + m[0]) + dx, top + h, (int)Math.floor(home.z() + m[1]) + dzx), leaf, 18);
                     }
                  }
               }
            }
         }
      }
   }

   private static void ground(String name) {
      SCRIPT.add(mc -> {
         blowing = false;
         smoke = false;
         server(s -> ground(s.overworld(), name));
         wait = ticks + 70;
      });
   }

   private static void build() {
      SCRIPT.add(mc -> {
         mc.options.hideGui = true;
         mc.options.setCameraType(CameraType.FIRST_PERSON);
         hubHeight = 14.0;
         hubX = home.x();
         hubZ = home.z();
         look(new Vec3(-30.0, 5.0, -42.0), new Vec3(0.0, 3.0, 0.0));
      });

      for (String[] spec : new String[][]{{"grass", "GRASS"}, {"sand", "SAND"}, {"snow", "SNOW"}, {"water", "WATER"}}) {
         String kind = spec[0];
         String wanted = spec[1];
         ground(kind);
         SCRIPT.add(mc -> {
            begin("hover over " + kind, wanted);
            hubX = home.x();
            hubZ = home.z();
            flight = 0.0;
            hubHeight = 14.0;
            blowing = true;
            look(new Vec3(-30.0, 5.0, -42.0), new Vec3(0.0, 3.0, 0.0));
            wait = ticks + 100;
         });
         SCRIPT.add(mc -> capture("1-" + kind + "-far", mc));
         SCRIPT.add(mc -> {
            look(new Vec3(-17.0, 2.6, -20.0), new Vec3(0.0, 2.5, 0.0));
            wait = ticks + 10;
         });
         SCRIPT.add(mc -> capture("2-" + kind + "-near", mc));
         SCRIPT.add(mc -> {
            look(new Vec3(-26.0, 1.7, -3.0), new Vec3(0.0, 4.0, 0.0));
            wait = ticks + 10;
         });
         SCRIPT.add(mc -> capture("3-" + kind + "-low", mc));
         SCRIPT.add(mc -> {
            look(new Vec3(-4.0, 34.0, -14.0), new Vec3(0.0, 0.0, 2.0));
            wait = ticks + 10;
         });
         SCRIPT.add(mc -> capture("4-" + kind + "-top", mc));
      }

      ground("leaves");
      SCRIPT.add(mc -> {
         begin("hover over leaves", "GRASS");
         hubX = home.x();
         hubZ = home.z();
         blowing = true;
         look(new Vec3(-34.0, 9.0, -44.0), new Vec3(2.0, 3.0, 2.0));
         wait = ticks + 110;
      });
      SCRIPT.add(mc -> capture("4-leaves", mc));
      SCRIPT.add(mc -> {
         look(new Vec3(-4.0, 3.0, -12.0), new Vec3(10.0, 3.0, 0.0));
         wait = ticks + 20;
      });
      SCRIPT.add(mc -> capture("4-leaves-near", mc));
      ground("grass");
      SCRIPT.add(mc -> {
         begin("forward flight 14 m/s", "GRASS");
         flown = 0;
         blowing = true;
         hubX = home.x();
         hubZ = home.z() - 34.0;
         flight = 14.0;
         hubHeight = 12.0;
         look(new Vec3(44.0, 7.0, -8.0), new Vec3(0.0, 3.0, -8.0));
         wait = ticks + 60;
      });
      SCRIPT.add(mc -> capture("5-forward-flight", mc));
      waitTicks(20);
      SCRIPT.add(mc -> capture("5-forward-flight-b", mc));
      SCRIPT.add(mc -> {
         begin("hover at 25 m", "GRASS");
         flight = 0.0;
         hubHeight = 25.0;
         hubX = home.x();
         hubZ = home.z();
         look(new Vec3(-30.0, 6.0, -42.0), new Vec3(0.0, 6.0, 0.0));
         wait = ticks + 100;
      });
      SCRIPT.add(mc -> capture("6-high-25m", mc));
      SCRIPT.add(mc -> {
         begin("hover seen from 200 m", "GRASS");
         hubHeight = 14.0;
         look(new Vec3(0.0, 6.0, -200.0), new Vec3(0.0, 6.0, 0.0));
         wait = ticks + 100;
      });
      SCRIPT.add(mc -> capture("7-far-200m", mc));
      SCRIPT.add(mc -> {
         begin("wreck smoke, no wash", null);
         blowing = false;
         smoke = true;
         look(new Vec3(-2.0, 8.0, -40.0), new Vec3(-9.0, 8.0, 0.0));
         wait = ticks + 200;
      });
      SCRIPT.add(mc -> capture("8-smoke-still", mc));
      SCRIPT.add(mc -> {
         begin("wreck smoke in the wash", "GRASS");
         hubX = home.x();
         hubZ = home.z();
         hubHeight = 12.0;
         blowing = true;
         wait = ticks + 200;
      });
      SCRIPT.add(mc -> capture("9-smoke-washed", mc));
      SCRIPT.add(mc -> {
         endScene();
         finish("PASS: wash dust over grass, sand, snow and water, ripples, torn leaves, forward flight, height, distance and a wreck's smoke", mc);
      });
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

            if (ticks > 12000) {
               throw new IllegalStateException("rotor wash smoke timeout stage " + stage + " step " + index);
            }

            if (stage == 0 && mc.getOverlay() == null && IvfClientEvents.shader() != null) {
               mc.options.renderDistance().set(16);
               mc.options.simulationDistance().set(8);
               mc.options.pauseOnLostFocus = false;
               mc.options.framerateLimit().set(260);
               mc.options.enableVsync().set(false);
               mc.getTutorial().setStep(TutorialSteps.NONE);
               GameRules rules = new GameRules();
               ((BooleanValue)rules.getRule(GameRules.RULE_DOMOBSPAWNING)).set(false, null);
               ((BooleanValue)rules.getRule(GameRules.RULE_DAYLIGHT)).set(false, null);
               ((BooleanValue)rules.getRule(GameRules.RULE_WEATHER_CYCLE)).set(false, null);
               LevelSettings settings = new LevelSettings(
                  "IVF rotor wash", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
               );
               mc.createWorldOpenFlows()
                  .createFreshLevel(
                     "ivf-rotorwash-smoke-" + System.currentTimeMillis(),
                     settings,
                     new WorldOptions(675L, false, false),
                     r -> ((WorldPreset)r.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT)).createWorldDimensions()
                  );
               stage = 1;
               since = ticks;
            } else if (stage == 1 && mc.player != null && mc.hasSingleplayerServer()) {
               server(s -> {
                  ServerLevel level = s.overworld();

                  for (int x = -6; x <= 6; x++) {
                     for (int z = -6; z <= 7; z++) {
                        level.getChunk(x, z);
                     }
                  }

                  top = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 0, 8);
                  level.setDayTime(6000L);
               });
               stage = 2;
               since = ticks;
            } else if (stage == 2 && action.isDone() && ticks - since > 100) {
               home = new Vec3(0.5, top, 8.5);
               build();
               stage = 3;
            } else if (stage == 3) {
               if (blowing && mc.level != null) {
                  if (flight > 0.0) {
                     flown++;
                  }

                  double z = hubZ + flight * 0.05 * flown;
                  RotorWash.emit(
                     mc.level,
                     new Vec3(hubX, top + hubHeight, flight > 0.0 ? z : hubZ),
                     flight > 0.0 ? new Vec3(0.0, Math.cos(0.12), Math.sin(0.12)) : Vec3.Y,
                     7.32,
                     78453.2,
                     1.225,
                     new Vec3(0.0, 0.0, flight)
                  );
               }

               if (smoke && mc.level != null) {
                  VehicleParticleClient.wreckSmoke(home.add(new Vec3(-9.0, 0.0, 0.0)), WreckSmokeDefinitions.Puff.BLAZE, 2);
               }

               if (ticks >= wait && (action == null || action.isDone())) {
                  if (index >= SCRIPT.size()) {
                     return;
                  }

                  Consumer<Minecraft> step = SCRIPT.get(index++);
                  step.accept(mc);
               }
            }
         } catch (Throwable var4) {
            var4.printStackTrace();
            finish("FAIL: " + var4 + " step=" + index, mc);
         }
      }
   }

   private static void finish(String result, Minecraft mc) {
      done = true;
      blowing = false;
      smoke = false;

      try {
         Files.createDirectories(output());
         if (result.startsWith("FAIL")) {
            capture("failure", mc);
         }

         LOG.add(result);
         Files.writeString(output().resolve("wash-log.txt"), String.join("\n", LOG) + "\n");
      } catch (Exception var3) {
         throw new RuntimeException(var3);
      }

      System.out.println("IVF ROTORWASH SMOKE " + result);
      mc.stop();
   }
}
