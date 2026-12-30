package ivf.forge.aircraft.client;

import com.mojang.blaze3d.platform.NativeImage;
import ivf.aircraft.gear.LandingGear;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.Su25Network;
import ivf.forge.client.GearOcclusionProbe;
import ivf.forge.client.IvfClientEvents;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import ivf.render.model.ObjModel;
import ivf.render.scene.RenderAssembly;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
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
import net.minecraft.world.level.levelgen.presets.WorldPreset;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.server.ServerLifecycleHooks;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class Su25GearSmoke {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.su25GearSmoke");
   private static int stage;
   private static int ticks;
   private static int since;
   private static int index;
   private static int wait;
   private static UUID aircraft;
   private static boolean done;
   private static CompletableFuture<Void> action;
   private static final List<Consumer<Minecraft>> SCRIPT = new ArrayList<>();
   private static final List<String> LOG = new ArrayList<>();

   private Su25GearSmoke() {
   }

   private static Path output() {
      return Path.of(System.getProperty("ivf.trackedReport")).resolve("su25-gear");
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

   @SubscribeEvent
   public static void suspend(ServerTickEvent event) {
      if (ENABLED && !done && aircraft != null && event.phase == Phase.START) {
         MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
         Su25Entity e = server == null ? null : serverAircraft(server);
         if (e != null) {
            e.assembly().owner().physics().freeze(e.assembly().aircraft().airframe().bodies());
         }
      }
   }

   private static void view(Vec3 eye, Vec3 at) {
      Su25Client.inspect = new Vec3[]{eye, at};
      wait = ticks + 12;
   }

   private static void capture(String name, Minecraft mc) {
      try {
         Files.createDirectories(output());
         NativeImage image = Screenshot.takeScreenshot(mc.getMainRenderTarget());

         try {
            image.writeToFile(output().resolve(name + ".png"));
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

      LOG.add("picture " + name + ".png");
   }

   private static void expect(LandingGear.Phase phase) {
      expect(phase, false);
   }

   private static void expect(LandingGear.Phase phase, boolean jammed) {
      Su25Entity e = live();
      Su25Network.State shown = e.shown();
      if (shown == null) {
         throw new IllegalStateException("no gear telemetry");
      } else {
         IntegratedServer server = Minecraft.getInstance().getSingleplayerServer();
         String state = CompletableFuture.<String>supplyAsync(() -> {
            LandingGear gear = serverAircraft(server).assembly().gear();
            if (gear.phase() != phase) {
               throw new IllegalStateException("server gear " + gear.phase() + ", expected " + phase);
            } else {
               return "server " + gear.phase() + " progress " + gear.progress();
            }
         }, server).join();
         if (shown.gearPhase() != phase.ordinal()) {
            throw new IllegalStateException("client gear " + shown.gearPhase() + ", expected " + phase);
         } else {
            String line = state + "; client " + phase + " progress " + shown.gearProgress();
            LOG.add(line);
            System.out.println("IVF SU25 GEAR " + line);
            RenderAssembly.Frame frame = e.assembly().binding().renderFrame(1.0);
            BodyState root = frame.snapshot().bodies().get(e.assembly().fuselage().id());

            for (LandingGear.Leg leg : e.assembly().gear().legs()) {
               BodyState wheel = frame.snapshot().bodies().get(leg.wheel().id());
               Vec3 p = root.rotation().conjugate().rotate(wheel.position().subtract(root.position()));
               String wheelLine = String.format(Locale.ROOT, "%s wheel in fuselage: %.4f %.4f %.4f", leg.spec().name(), p.x(), p.y(), p.z());
               LOG.add(wheelLine);
               System.out.println("IVF SU25 GEAR " + wheelLine);
            }

            HashSet<BodyHandle> gearBodies = new HashSet<>(e.assembly().gear().bodies());
            HashSet<BodyHandle> wheels = new HashSet<>(
               e.assembly().gear().legs().stream().filter(l -> l.spec().side() != 0).map(LandingGear.Leg::wheel).toList()
            );
            double wheelLow = Double.POSITIVE_INFINITY;
            double gearLow = Double.POSITIVE_INFINITY;
            int gearDraws = 0;
            int leftDraws = 0;
            LandingGear.Leg left = e.assembly().gear().legs().get(0);
            Set<BodyHandle> leftBodies = Set.of(left.strut(), left.lever(), left.wheel());

            for (RenderAssembly.Draw draw : Su25Model.assembly(e).draws(frame, root.position())) {
               if (gearBodies.contains(draw.binding().body())) {
                  gearDraws++;
                  if (leftBodies.contains(draw.binding().body())) {
                     leftDraws++;
                  }

                  for (ObjModel.Vertex v : draw.binding().model().meshes().get(draw.binding().mesh()).vertices()) {
                     double y = root.rotation().conjugate().rotate(draw.point(v.position()).subtract(root.position())).y();
                     gearLow = Math.min(gearLow, y);
                     if (wheels.contains(draw.binding().body())) {
                        wheelLow = Math.min(wheelLow, y);
                     }
                  }
               }
            }

            String meshLine = gearDraws == 0
               ? "no gear meshes drawn behind closed doors"
               : String.format(Locale.ROOT, "gear draws %d, left %d; main tyres min y %.4f; all gear min y %.4f", gearDraws, leftDraws, wheelLow, gearLow);
            LOG.add(meshLine);
            System.out.println("IVF SU25 GEAR " + meshLine);
            if (phase == LandingGear.Phase.DOWN && gearDraws == 0) {
               throw new IllegalStateException("extended gear disappeared");
            } else if (jammed && (leftDraws == 0 || leftDraws != gearDraws)) {
               throw new IllegalStateException("halfway jammed leg visibility: " + meshLine);
            } else {
               if (phase == LandingGear.Phase.UP && !jammed) {
                  try {
                     GearOcclusionProbe.verify(Su25Model.assembly(e), frame, e.assembly().fuselage(), gearBodies, output().resolve("occlusion-" + index));
                  } catch (IOException var25) {
                     throw new IllegalStateException(var25);
                  }
               }
            }
         }
      }
   }

   private static void views(String prefix) {
      SCRIPT.add(mc -> view(new Vec3(0.0, -13.0, 1.0), new Vec3(0.0, 0.0, 0.0)));
      SCRIPT.add(mc -> capture(prefix + "-bottom", mc));
      SCRIPT.add(mc -> view(new Vec3(7.0, -6.0, 6.0), new Vec3(0.0, 0.0, 1.0)));
      SCRIPT.add(mc -> capture(prefix + "-below-front", mc));
      SCRIPT.add(mc -> view(new Vec3(-7.0, -5.0, -5.0), new Vec3(0.0, 0.0, -1.0)));
      SCRIPT.add(mc -> capture(prefix + "-below-rear", mc));
      SCRIPT.add(mc -> view(new Vec3(3.0, -2.0, -1.0), new Vec3(1.0, 0.0, -1.0)));
      SCRIPT.add(mc -> capture(prefix + "-main-close", mc));
      SCRIPT.add(mc -> view(new Vec3(2.0, -2.0, 5.0), new Vec3(0.0, 0.2, 3.5)));
      SCRIPT.add(mc -> capture(prefix + "-nose-close", mc));
   }

   private static void build() {
      SCRIPT.add(mc -> expect(LandingGear.Phase.DOWN));
      views("down");
      SCRIPT.add(mc -> {
         Su25Client.gearDown = false;
         wait = ticks + 170;
      });
      SCRIPT.add(mc -> expect(LandingGear.Phase.UP));
      views("up");
      SCRIPT.add(mc -> {
         Su25Client.gearDown = true;
         wait = ticks + 170;
      });
      SCRIPT.add(mc -> expect(LandingGear.Phase.DOWN));
      views("down-again");
      SCRIPT.add(mc -> {
         Su25Client.gearDown = false;
         wait = ticks + 170;
      });
      SCRIPT.add(mc -> expect(LandingGear.Phase.UP));
      views("up-again");
      SCRIPT.add(mc -> {
         Su25Client.gearDown = true;
         wait = ticks + 50;
      });
      SCRIPT.add(mc -> {
         server(s -> {
            LandingGear g = serverAircraft(s).assembly().gear();
            g.jam(g.legs().get(0));
         });
         wait = ticks + 3;
      });
      SCRIPT.add(mc -> {
         Su25Client.gearDown = false;
         wait = ticks + 170;
      });
      SCRIPT.add(mc -> expect(LandingGear.Phase.UP, true));
      views("left-jammed");
      SCRIPT.add(
         mc -> finish(
            "PASS: actual server/client DOWN/UP/DOWN/UP cycle, closed gear occluded from four views in both cycles, extended and halfway jammed gear stays visible",
            mc
         )
      );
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

            if (ticks > 2400) {
               throw new IllegalStateException("gear smoke timeout stage " + stage + " step " + index);
            }

            if (stage == 0 && mc.getOverlay() == null && IvfClientEvents.shader() != null) {
               mc.options.renderDistance().set(5);
               mc.options.simulationDistance().set(5);
               mc.options.pauseOnLostFocus = false;
               mc.options.framerateLimit().set(60);
               mc.options.enableVsync().set(false);
               mc.getTutorial().setStep(TutorialSteps.NONE);
               GameRules rules = new GameRules();
               ((BooleanValue)rules.getRule(GameRules.RULE_DOMOBSPAWNING)).set(false, null);
               ((BooleanValue)rules.getRule(GameRules.RULE_DAYLIGHT)).set(false, null);
               LevelSettings settings = new LevelSettings(
                  "IVF Su-25 gear", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
               );
               mc.createWorldOpenFlows()
                  .createFreshLevel(
                     "ivf-su25-gear-" + System.currentTimeMillis(),
                     settings,
                     new WorldOptions(675L, false, false),
                     r -> ((WorldPreset)r.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT)).createWorldDimensions()
                  );
               stage = 1;
               build();
            } else if (stage == 1 && mc.player != null && mc.hasSingleplayerServer()) {
               server(s -> {
                  ServerLevel level = s.overworld();

                  for (int x = -3; x <= 3; x++) {
                     for (int z = -2; z <= 4; z++) {
                        level.getChunk(x, z);
                     }
                  }

                  level.setDayTime(6000L);
                  Su25Entity vehicle = Su25Entity.spawn(level, 0.0, 30.0, 8.0, 0.0F);
                  if (vehicle == null) {
                     throw new IllegalStateException("Su-25 spawn failed");
                  } else {
                     aircraft = vehicle.getUUID();
                     vehicle.assembly().owner().physics().freeze(vehicle.assembly().aircraft().airframe().bodies());
                     ServerPlayer p = s.getPlayerList().getPlayer(mc.player.getUUID());
                     p.connection.teleport(0.0, 34.0, 8.0, 0.0F, 0.0F);
                     if (!vehicle.mount(p)) {
                        throw new IllegalStateException("pilot mount failed");
                     }
                  }
               });
               mc.options.hideGui = true;
               mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
               Su25Client.gearDown = true;
               Su25Client.throttle = 0.0F;
               stage = 2;
               since = ticks;
            } else if (stage == 2 && action.isDone() && ticks - since > 80 && live() != null) {
               stage = 3;
            } else if (stage == 3 && ticks >= wait && (action == null || action.isDone()) && index < SCRIPT.size()) {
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
      Su25Client.inspect = null;

      try {
         Files.createDirectories(output());
         if (result.startsWith("FAIL")) {
            capture("failure", mc);
         }

         LOG.add(result);
         Files.writeString(output().resolve("result.txt"), String.join("\n", LOG) + "\n");
      } catch (Exception var3) {
         throw new RuntimeException(var3);
      }

      System.out.println("IVF SU25 GEAR SMOKE " + result);
      mc.stop();
   }
}
