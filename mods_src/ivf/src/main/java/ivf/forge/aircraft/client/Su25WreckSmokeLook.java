package ivf.forge.aircraft.client;

import com.mojang.blaze3d.platform.NativeImage;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.Su25Wreck;
import ivf.forge.client.IvfClientEvents;
import ivf.forge.client.particle.VehicleParticleClient;
import ivf.physics.body.BodyState;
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
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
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
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class Su25WreckSmokeLook {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.su25WreckSmoke") && !"all".equals(System.getenv("IVF_WRECK_SMOKE"));
   private static int stage;
   private static int ticks;
   private static int since;
   private static int index;
   private static int wait;
   private static UUID aircraft;
   private static boolean done;
   private static CompletableFuture<?> action;
   private static final List<Consumer<Minecraft>> SCRIPT = new ArrayList<>();
   private static final List<String> LOG = new ArrayList<>();
   private static String scene;
   private static long lastFrame;
   private static final List<Double> FRAMES = new ArrayList<>();
   private static final List<Double> SERVER = new ArrayList<>();
   private static Vec3 home;

   private Su25WreckSmokeLook() {
   }

   private static Path output() {
      return Path.of(System.getProperty("ivf.trackedReport")).resolve("su25-wreck-smoke");
   }

   private static void server(Consumer<MinecraftServer> job) {
      IntegratedServer s = Minecraft.getInstance().getSingleplayerServer();
      action = CompletableFuture.runAsync(() -> job.accept(s), s);
   }

   private static Su25Entity live() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null) {
         return null;
      } else {
         for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof Su25Entity s && s.getUUID().equals(aircraft)) {
               return s;
            }
         }

         return null;
      }
   }

   private static Su25Entity serverAircraft(MinecraftServer s) {
      return (Su25Entity)s.overworld().getEntity(aircraft);
   }

   private static void capture(String name, Minecraft mc) {
      try {
         Files.createDirectories(output());
         NativeImage image = Screenshot.takeScreenshot(mc.getMainRenderTarget());

         try {
            image.writeToFile(output().resolve("smoke-" + name + ".png"));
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
         double worst = f.isEmpty() ? Double.NaN : f.get(f.size() - 1);
         double server = SERVER.stream().mapToDouble(Double::doubleValue).average().orElse(Double.NaN);
         VehicleParticleClient.Diagnostics d = VehicleParticleClient.diagnostics();
         String line = String.format(
            Locale.ROOT,
            "%-26s frames %4d  frame ms mean %6.2f p95 %6.2f worst %6.2f  particles alive %5s (budget %5d)  server tick ms %5.2f",
            scene,
            f.size(),
            mean,
            p95,
            worst,
            mc.particleEngine.countParticles(),
            d.live(),
            server
         );
         LOG.add(line);
         System.out.println("IVF SU25 SMOKE " + line);
         scene = null;
      }
   }

   private static void look(Vec3 eye, Vec3 at) {
      Su25Client.inspect = null;
      Su25EjectionClient.watch = null;
      UUID uuid = Minecraft.getInstance().player.getUUID();
      Vec3 p = home.add(eye);
      Vec3 d = home.add(at).subtract(p).normalized();
      server(s -> {
         ServerPlayer player = s.getPlayerList().getPlayer(uuid);
         player.getAbilities().flying = true;
         player.onUpdateAbilities();
         float yaw = (float)Math.toDegrees(Math.atan2(-d.x(), d.z()));
         float pitch = (float)Math.toDegrees(-Math.asin(Math.max(-1.0, Math.min(1.0, d.y()))));
         player.connection.teleport(p.x(), p.y() - player.getEyeHeight(), p.z(), yaw, pitch);
      });
      wait = ticks + 20;
   }

   private static void alongside(Vec3 from, Vec3 to) {
      Su25EjectionClient.watch = () -> {
         Su25Entity a = live();
         if (a == null) {
            return null;
         } else {
            BodyState root = a.assembly().binding().renderFrame(Minecraft.getInstance().getFrameTime()).snapshot().bodies().get(a.assembly().fuselage().id());
            return root == null ? null : new Vec3[]{root.worldPoint(from), root.worldPoint(to)};
         }
      };
   }

   private static void waitTicks(int n) {
      SCRIPT.add(mc -> wait = ticks + n);
   }

   private static void build() {
      SCRIPT.add(mc -> {
         mc.options.hideGui = true;
         mc.options.setCameraType(CameraType.FIRST_PERSON);
         Su25Entity a = live();
         BodyState root = a.assembly().binding().renderFrame(1.0).snapshot().bodies().get(a.assembly().fuselage().id());
         home = root.position();
         look(new Vec3(-22.0, 5.0, -30.0), new Vec3(0.0, 10.0, 0.0));
      });
      SCRIPT.add(mc -> {
         scene("parked, intact");
         wait = ticks + 100;
      });
      SCRIPT.add(mc -> {
         scene("burning, near");
         server(s -> serverAircraft(s).wreck().destroy("smoke test", false));
         wait = ticks + 200;
      });
      SCRIPT.add(mc -> {
         capture("1-burning-near", mc);
         look(new Vec3(-60.0, 4.0, -60.0), new Vec3(0.0, 12.0, 0.0));
      });
      SCRIPT.add(mc -> {
         scene("burning, 85 m");
         wait = ticks + 60;
      });
      SCRIPT.add(mc -> capture("2-burning-85m", mc));
      SCRIPT.add(mc -> {
         scene("blazing, building");
         server(s -> serverAircraft(s).wreck().destroy("smoke test", true));
         look(new Vec3(-30.0, 4.0, -35.0), new Vec3(0.0, 22.0, 0.0));
      });
      waitTicks(60);
      SCRIPT.add(mc -> capture("3-blazing-3s", mc));
      waitTicks(340);
      SCRIPT.add(mc -> capture("4-blazing-near", mc));
      SCRIPT.add(mc -> {
         scene("blazing, close");
         look(new Vec3(-12.0, 2.5, -15.0), new Vec3(0.0, 6.0, 0.0));
      });
      waitTicks(40);
      SCRIPT.add(mc -> capture("5-blazing-close", mc));
      SCRIPT.add(mc -> {
         scene("blazing, 170 m");
         look(new Vec3(-120.0, 3.0, -120.0), new Vec3(0.0, 45.0, 0.0));
      });
      waitTicks(60);
      SCRIPT.add(mc -> capture("6-blazing-170m", mc));
      SCRIPT.add(mc -> {
         scene("blazing, 300 m");
         look(new Vec3(0.0, 3.0, -300.0), new Vec3(0.0, 50.0, 0.0));
         wait = ticks + 100;
      });
      SCRIPT.add(mc -> capture("7-column-300m", mc));
      SCRIPT.add(mc -> {
         look(new Vec3(300.0, 3.0, 0.0), new Vec3(0.0, 50.0, 0.0));
         wait = ticks + 60;
      });
      SCRIPT.add(mc -> capture("8-column-300m-side", mc));
      SCRIPT.add(mc -> {
         scene("blazing, 450 m");
         look(new Vec3(0.0, 3.0, -450.0), new Vec3(0.0, 60.0, 0.0));
         wait = ticks + 100;
      });
      SCRIPT.add(mc -> capture("9-column-450m", mc));
      SCRIPT.add(mc -> {
         look(new Vec3(0.0, 3.0, -450.0), new Vec3(0.0, 25.0, 0.0));
         wait = ticks + 10;
      });
      SCRIPT.add(mc -> capture("10-column-450m-horizon", mc));
      SCRIPT.add(mc -> {
         scene("smouldering, early, 300 m");
         Su25WreckEffects.force(Su25Wreck.Stage.SMOULDERING, 0);
         look(new Vec3(0.0, 3.0, -300.0), new Vec3(0.0, 50.0, 0.0));
         wait = ticks + 460;
      });
      SCRIPT.add(mc -> capture("11-smoulder-early-300m", mc));
      SCRIPT.add(mc -> {
         scene("smouldering, late, 300 m");
         Su25WreckEffects.force(Su25Wreck.Stage.SMOULDERING, 2000);
         wait = ticks + 460;
      });
      SCRIPT.add(mc -> capture("12-smoulder-late-300m", mc));
      SCRIPT.add(mc -> {
         look(new Vec3(-30.0, 4.0, -35.0), new Vec3(0.0, 15.0, 0.0));
         wait = ticks + 10;
      });
      SCRIPT.add(mc -> capture("13-smoulder-late-near", mc));
      SCRIPT.add(mc -> {
         Su25WreckEffects.force(null, 0);
         scene("flight, setup");
         UUID uuid = mc.player.getUUID();
         server(s -> {
            serverAircraft(s).discard();
            ServerLevel level = s.overworld();
            ServerPlayer p = s.getPlayerList().getPlayer(uuid);
            p.getAbilities().flying = false;
            p.onUpdateAbilities();
            Su25Entity e = Su25Entity.spawn(level, home.x() + 700.0, home.y() + 120.0, home.z(), 0.0F);
            if (e == null) {
               throw new IllegalStateException("Su-25 spawn failed");
            } else {
               aircraft = e.getUUID();
               p.teleportTo(e.getX(), e.getY() + 3.0, e.getZ());
            }
         });
         wait = ticks + 60;
      });
      SCRIPT.add(mc -> {
         UUID uuid = mc.player.getUUID();
         server(s -> {
            Su25Entity e = serverAircraft(s);
            if (!e.mount(s.getPlayerList().getPlayer(uuid))) {
               throw new IllegalStateException("mount");
            } else {
               e.assembly().launchLevel(new Vec3(0.0, 0.0, 70.0));
               e.wreck().destroy("smoke test", false);
            }
         });
         mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         alongside(new Vec3(16.0, 6.0, -30.0), new Vec3(0.0, 0.0, -25.0));
         wait = ticks + 2;
      });
      SCRIPT.add(mc -> {
         scene("flight, burning");
         wait = ticks + 40;
      });
      SCRIPT.add(mc -> capture("14-flight-behind-2s", mc));
      SCRIPT.add(mc -> wait = ticks + 50);
      SCRIPT.add(mc -> capture("15-flight-behind-4s", mc));
      SCRIPT.add(mc -> {
         alongside(new Vec3(70.0, 12.0, -15.0), new Vec3(0.0, 0.0, -40.0));
         wait = ticks + 5;
      });
      SCRIPT.add(mc -> capture("16-flight-side", mc));
      SCRIPT.add(mc -> {
         alongside(new Vec3(-20.0, 25.0, -60.0), new Vec3(0.0, 0.0, 10.0));
         wait = ticks + 5;
      });
      SCRIPT.add(mc -> capture("17-flight-above", mc));
      SCRIPT.add(mc -> {
         endScene();
         Su25EjectionClient.watch = null;
         finish("PASS: wreck smoke seen near, at 170, 300 and 450 m, smouldering and in flight", mc);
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

            if (ticks > 20000) {
               throw new IllegalStateException("Su-25 wreck smoke timeout stage " + stage + " step " + index);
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
                  "IVF Su-25 wreck smoke", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
               );
               mc.createWorldOpenFlows()
                  .createFreshLevel(
                     "ivf-su25-wreck-smoke-" + System.currentTimeMillis(),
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

                  for (int x = -3; x <= 3; x++) {
                     for (int z = -2; z <= 5; z++) {
                        level.getChunk(x, z);
                     }
                  }

                  int y = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 0, 8);
                  level.setDayTime(6000L);
                  Su25Entity vehicle = Su25Entity.spawn(level, 0.0, y, 8.0, 0.0F);
                  if (vehicle == null) {
                     throw new IllegalStateException("Su-25 spawn failed");
                  } else {
                     aircraft = vehicle.getUUID();
                  }
               });
               mc.options.hideGui = true;
               stage = 2;
               since = ticks;
            } else if (stage == 2 && action.isDone() && ticks - since > 200 && live() != null) {
               stage = 3;
            } else if (stage == 3 && ticks >= wait && (action == null || action.isDone())) {
               if (index >= SCRIPT.size()) {
                  return;
               }

               Consumer<Minecraft> step = SCRIPT.get(index++);
               step.accept(mc);
            }
         } catch (Throwable var4) {
            var4.printStackTrace();
            finish("FAIL: " + var4 + " step=" + index, mc);
         }
      }
   }

   private static void finish(String result, Minecraft mc) {
      done = true;
      Su25Client.inspect = null;
      Su25EjectionClient.watch = null;

      try {
         Files.createDirectories(output());
         if (result.startsWith("FAIL")) {
            capture("failure", mc);
         }

         LOG.add(result);
         Files.writeString(output().resolve("smoke-log.txt"), String.join("\n", LOG) + "\n");
      } catch (Exception var3) {
         throw new RuntimeException(var3);
      }

      System.out.println("IVF SU25 SMOKE " + result);
      mc.stop();
   }
}
