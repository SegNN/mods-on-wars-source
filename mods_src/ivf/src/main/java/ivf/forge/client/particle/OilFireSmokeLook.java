package ivf.forge.client.particle;

import com.mojang.blaze3d.platform.NativeImage;
import ivf.forge.client.IvfClientEvents;
import ivf.forge.fire.OilFires;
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
import net.minecraft.core.BlockPos;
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
public final class OilFireSmokeLook {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.oilFireSmoke");
   private static int stage;
   private static int ticks;
   private static int since;
   private static int index;
   private static int wait;
   private static int ground;
   private static boolean done;
   private static CompletableFuture<?> action;
   private static final List<Consumer<Minecraft>> SCRIPT = new ArrayList<>();
   private static final List<String> LOG = new ArrayList<>();
   private static String scene;
   private static long lastFrame;
   private static final List<Double> FRAMES = new ArrayList<>();
   private static final List<Double> SERVER = new ArrayList<>();
   private static final int[] IDS = new int[6];

   private OilFireSmokeLook() {
   }

   private static Path output() {
      return Path.of(System.getProperty("ivf.trackedReport")).resolve("oil-fire");
   }

   private static void server(Consumer<MinecraftServer> job) {
      IntegratedServer s = Minecraft.getInstance().getSingleplayerServer();
      action = CompletableFuture.runAsync(() -> job.accept(s), s);
   }

   private static void capture(String name, Minecraft mc) {
      try {
         Files.createDirectories(output());
         NativeImage image = Screenshot.takeScreenshot(mc.getMainRenderTarget());

         try {
            image.writeToFile(output().resolve("fire-" + name + ".png"));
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

   private static void scene(String name) {
      endScene();
      scene = name;
      lastFrame = 0L;
      FRAMES.clear();
      SERVER.clear();
   }

   private static void endScene() {
      if (scene != null) {
         Minecraft mc = Minecraft.getInstance();
         ArrayList<Double> f = new ArrayList<>(FRAMES);
         Collections.sort(f);
         double mean = f.stream().mapToDouble(Double::doubleValue).average().orElse(Double.NaN);
         double p95 = f.isEmpty() ? Double.NaN : f.get((int)Math.min((double)(f.size() - 1), Math.floor(f.size() * 0.95)));
         double server = SERVER.stream().mapToDouble(Double::doubleValue).average().orElse(Double.NaN);
         VehicleParticleClient.Diagnostics d = VehicleParticleClient.diagnostics();
         String line = String.format(
            Locale.ROOT,
            "%-24s frames %4d  frame ms mean %6.2f p95 %6.2f  particles alive %5s (budget %5d)  server tick ms %5.2f",
            scene,
            f.size(),
            mean,
            p95,
            mc.particleEngine.countParticles(),
            d.live(),
            server
         );
         LOG.add(line);
         System.out.println("IVF OIL FIRE " + line);
         scene = null;
      }
   }

   private static void look(double x, double y, double z, double tx, double ty, double tz) {
      UUID uuid = Minecraft.getInstance().player.getUUID();
      double dx = tx - x;
      double dy = ty - y;
      double dz = tz - z;
      double h = Math.sqrt(dx * dx + dz * dz);
      float yaw = (float)Math.toDegrees(Math.atan2(-dx, dz));
      float pitch = (float)Math.toDegrees(-Math.atan2(dy, h));
      server(s -> {
         ServerPlayer player = s.getPlayerList().getPlayer(uuid);
         player.getAbilities().flying = true;
         player.onUpdateAbilities();
         player.connection.teleport(x, ground + y - player.getEyeHeight(), z, yaw, pitch);
      });
      wait = ticks + 20;
   }

   private static void check(boolean ok, String what) {
      if (!ok) {
         throw new IllegalStateException(what);
      }
   }

   private static void build() {
      SCRIPT.add(mc -> {
         mc.options.hideGui = true;
         mc.options.setCameraType(CameraType.FIRST_PERSON);
         look(100.0, 3.0, -150.0, 100.0, 40.0, 0.0);
      });
      SCRIPT.add(mc -> {
         scene("lighting");
         server(s -> {
            ServerLevel level = s.overworld();

            for (int i = 0; i < 4; i++) {
               IDS[i] = OilFires.start(level, i * 50 + 0.5, ground, 0.5, i + 1, 0, false);
            }

            IDS[4] = OilFires.start(level, 200.5, ground, 0.5, 1, 0, true);
         });
         wait = ticks + 400;
      });
      SCRIPT.add(mc -> {
         check(OilFireEffects.fires().size() == 5, "the client knows 5 fires: " + OilFireEffects.fires().size());
         scene("plumes, 150 m");
         capture("1-row-150m", mc);
         wait = ticks + 40;
      });
      SCRIPT.add(mc -> capture("2-row-150m-later", mc));
      SCRIPT.add(mc -> {
         scene("plumes, 300 m");
         look(100.0, 3.0, -300.0, 100.0, 60.0, 0.0);
      });
      SCRIPT.add(mc -> wait = ticks + 60);
      SCRIPT.add(mc -> capture("3-row-300m", mc));
      SCRIPT.add(mc -> {
         scene("power 4, close");
         look(150.0, 2.5, -30.0, 150.0, 12.0, 0.0);
      });
      SCRIPT.add(mc -> wait = ticks + 40);
      SCRIPT.add(mc -> capture("4-power4-close", mc));
      SCRIPT.add(mc -> {
         scene("weak, close");
         look(200.0, 2.5, -25.0, 200.0, 8.0, 0.0);
      });
      SCRIPT.add(mc -> wait = ticks + 40);
      SCRIPT.add(mc -> capture("5-weak-close", mc));
      SCRIPT.add(mc -> {
         scene("power 1, close");
         look(0.0, 2.5, -25.0, 0.0, 8.0, 0.0);
      });
      SCRIPT.add(mc -> wait = ticks + 40);
      SCRIPT.add(mc -> capture("6-power1-close", mc));
      SCRIPT.add(mc -> {
         scene("put out");
         server(s -> {
            check(OilFires.stop(s.overworld(), IDS[0]), "stop");
            IDS[5] = OilFires.start(s.overworld(), 300.5, ground, 0.5, 2, 3, false);
         });
         wait = ticks + 10;
      });
      SCRIPT.add(
         mc -> {
            check(
               OilFireEffects.fires().size() == 5 && OilFireEffects.fires().stream().noneMatch(f -> f.id() == IDS[0]),
               "one out, one more: " + OilFireEffects.fires()
            );
            wait = ticks + 100;
         }
      );
      SCRIPT.add(
         mc -> {
            check(
               OilFireEffects.fires().size() == 4 && OilFireEffects.fires().stream().noneMatch(f -> f.id() == IDS[5]),
               "the 3 s fire went out by itself: " + OilFireEffects.fires()
            );
            look(100.0, 3.0, -150.0, 100.0, 40.0, 0.0);
         }
      );
      SCRIPT.add(mc -> wait = ticks + 200);
      SCRIPT.add(mc -> capture("7-after-one-out", mc));
      SCRIPT.add(mc -> {
         endScene();
         finish("PASS: five plumes near, at 150 and 300 m; the client's list follows the server's (lit, put out, timed out)", mc);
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
               throw new IllegalStateException("oil fire smoke timeout stage " + stage + " step " + index);
            }

            if (scene != null && mc.getSingleplayerServer() != null) {
               IntegratedServer s = mc.getSingleplayerServer();
               SERVER.add(s.tickTimes[Math.floorMod(s.getTickCount() - 1, 100)] / 1000000.0);
            }

            if (stage == 0 && mc.getOverlay() == null && IvfClientEvents.shader() != null) {
               mc.options.renderDistance().set(32);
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
                  "IVF oil fire", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
               );
               mc.createWorldOpenFlows()
                  .createFreshLevel(
                     "ivf-oil-fire-" + System.currentTimeMillis(),
                     settings,
                     new WorldOptions(675L, false, false),
                     r -> ((WorldPreset)r.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT)).createWorldDimensions()
                  );
               stage = 1;
               since = ticks;
               build();
            } else if (stage == 1 && mc.player != null && mc.hasSingleplayerServer()) {
               server(s -> {
                  ServerLevel level = s.overworld();

                  for (int x = -2; x <= 20; x++) {
                     for (int z = -2; z <= 2; z++) {
                        level.getChunk(x, z);
                     }
                  }

                  ground = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 0, 0);

                  for (int x = -30; x <= 330; x++) {
                     for (int z = -30; z <= 30; z++) {
                        level.setBlock(new BlockPos(x, ground - 1, z), Blocks.SAND.defaultBlockState(), 2);
                     }
                  }

                  level.setDayTime(6000L);
               });
               stage = 2;
               since = ticks;
            } else if (stage == 2 && action.isDone() && ticks - since > 100) {
               stage = 3;
            } else if (stage == 3 && ticks >= wait && (action == null || action.isDone())) {
               if (index >= SCRIPT.size()) {
                  return;
               }

               SCRIPT.get(index++).accept(mc);
            }
         } catch (Throwable var4) {
            var4.printStackTrace();
            finish("FAIL: " + var4 + " step=" + index, mc);
         }
      }
   }

   private static void finish(String result, Minecraft mc) {
      done = true;

      try {
         Files.createDirectories(output());
         if (result.startsWith("FAIL")) {
            capture("failure", mc);
         }

         LOG.add(result);
         Files.writeString(output().resolve("fire-log.txt"), String.join("\n", LOG) + "\n");
      } catch (Exception var3) {
         throw new RuntimeException(var3);
      }

      System.out.println("IVF OIL FIRE " + result);
      mc.stop();
   }
}
