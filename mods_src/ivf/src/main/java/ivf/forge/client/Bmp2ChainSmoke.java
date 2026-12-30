package ivf.forge.client;

import com.mojang.blaze3d.platform.NativeImage;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.IvfSettings;
import ivf.forge.vehicle.TickProfile;
import ivf.forge.vehicle.TrackMode;
import ivf.forge.vehicle.VehicleSettingsService;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import ivf.render.scene.RenderAssembly;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Predicate;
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
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class Bmp2ChainSmoke {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.chainSmoke");
   private static final List<Bmp2ChainSmoke.Step> SCRIPT = new ArrayList<>();
   private static int stage;
   private static int ticks;
   private static int since;
   private static int index;
   private static int stepSince;
   private static UUID tank;
   private static boolean done;
   private static CompletableFuture<Void> action;
   private static final StringBuilder REPORT = new StringBuilder();
   private static double standing;
   private static double driving;
   private static double turning;
   private static boolean guardFired;

   private Bmp2ChainSmoke() {
   }

   private static Path output() {
      return Path.of(System.getProperty("ivf.trackedReport")).resolve("chain");
   }

   private static void server(Consumer<MinecraftServer> job) {
      IntegratedServer s = Minecraft.getInstance().getSingleplayerServer();
      action = CompletableFuture.runAsync(() -> job.accept(s), s);
   }

   private static Bmp2Entity live() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null) {
         return null;
      } else {
         for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof Bmp2Entity b && b.getUUID().equals(tank)) {
               return b;
            }
         }

         return null;
      }
   }

   private static void look(ServerPlayer player, Vec3 position, Vec3 target) {
      Vec3 d = target.subtract(position.add(new Vec3(0.0, player.getEyeHeight(), 0.0)));
      player.teleportTo(
         player.serverLevel(),
         position.x(),
         position.y(),
         position.z(),
         (float)(-Math.toDegrees(Math.atan2(d.x(), d.z()))),
         (float)(-Math.toDegrees(Math.atan2(d.y(), Math.hypot(d.x(), d.z()))))
      );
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
   }

   private static void at(Minecraft mc, Vec3 from, Vec3 to) {
      UUID uuid = mc.player.getUUID();
      server(s -> {
         Bmp2Entity e = (Bmp2Entity)s.overworld().getEntity(tank);
         BodyState root = e.assembly().owner().physics().state(e.rig().hull());
         Vec3 p = root.worldPoint(from);
         look(s.getPlayerList().getPlayer(uuid), new Vec3(p.x(), p.y() - 1.62, p.z()), root.worldPoint(to));
      });
   }

   private static void note(String line) {
      REPORT.append(line).append('\n');
      System.out.println("IVF CHAIN " + line);
   }

   private static boolean waiting(int ticksToWait) {
      return ticks - stepSince < ticksToWait;
   }

   private static double physicsMs() {
      return TickProfile.takeMeans()[2];
   }

   private static void build() {
      SCRIPT.add(new Bmp2ChainSmoke.Step("settle", 400, mc -> {
         if (!waiting(150) && live() != null && (action == null || action.isDone())) {
            Bmp2Entity e = live();
            if (e.chain() && e.rig().shoes().size() == 170 && e.rig().bodies().size() == 206) {
               physicsMs();
               return true;
            } else {
               throw new IllegalStateException("The client did not build the chain: " + e.chain() + " " + e.rig().bodies().size());
            }
         } else {
            return false;
         }
      }));
      SCRIPT.add(new Bmp2ChainSmoke.Step("standing", 100, mc -> {
         if (waiting(60)) {
            return false;
         } else {
            standing = physicsMs();
            note(String.format(Locale.ROOT, "standing awake: %.1f ms of physics per tick", standing));
            return true;
         }
      }));
      SCRIPT.add(new Bmp2ChainSmoke.Step("view-low", 100, mc -> {
         if (waiting(1)) {
            return false;
         } else {
            at(mc, new Vec3(4.0, 1.72, -0.1), new Vec3(1.65, 0.6, -0.2));
            return true;
         }
      }));
      SCRIPT.add(new Bmp2ChainSmoke.Step("shot-low", 100, mc -> {
         if (!waiting(25) && action.isDone()) {
            capture("01-chain-low", mc);
            at(mc, new Vec3(6.0, 3.2, 0.3), new Vec3(1.7, 1.4, 0.3));
            return true;
         } else {
            return false;
         }
      }));
      SCRIPT.add(new Bmp2ChainSmoke.Step("shot-side", 100, mc -> {
         if (!waiting(25) && action.isDone()) {
            capture("02-chain-side", mc);
            return true;
         } else {
            return false;
         }
      }));
      SCRIPT.add(new Bmp2ChainSmoke.Step("menu", 100, mc -> {
         mc.options.hideGui = false;
         UUID uuid = mc.player.getUUID();
         server(s -> VehicleSettingsService.open(s.getPlayerList().getPlayer(uuid)));
         return true;
      }));
      SCRIPT.add(new Bmp2ChainSmoke.Step("shot-menu", 100, mc -> {
         if (!waiting(20) && mc.screen != null) {
            capture("03-menu-chain", mc);
            mc.setScreen(null);
            mc.options.hideGui = true;
            return true;
         } else {
            return false;
         }
      }));
      SCRIPT.add(new Bmp2ChainSmoke.Step("mount", 100, mc -> {
         UUID uuid = mc.player.getUUID();
         server(s -> {
            Bmp2Entity e = (Bmp2Entity)s.overworld().getEntity(tank);
            if (!e.mount(s.getPlayerList().getPlayer(uuid), 0)) {
               throw new IllegalStateException("Driver mount failed");
            }
         });
         return true;
      }));
      SCRIPT.add(new Bmp2ChainSmoke.Step("drive", 100, mc -> {
         if (mc.player.getVehicle() instanceof Bmp2Entity && action.isDone() && !waiting(5)) {
            mc.options.hideGui = false;
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            mc.player.setYRot(mc.player.getVehicle().getYRot() + 90.0F);
            mc.player.setXRot(12.0F);
            mc.options.keyUp.setDown(true);
            physicsMs();
            return true;
         } else {
            return false;
         }
      }));
      SCRIPT.add(
         new Bmp2ChainSmoke.Step(
            "driving",
            200,
            mc -> {
               if ((ticks - stepSince) % 20 == 0 && live() != null) {
                  note(
                     String.format(
                        Locale.ROOT, "  drive t=%d: %.1f m/s, %.1f ms of physics per tick so far", ticks - stepSince, live().rig().speed(), physicsMs()
                     )
                  );
               }

               if (waiting(100)) {
                  return false;
               } else {
                  driving = physicsMs();
                  Bmp2Entity e = live();
                  note(
                     String.format(
                        Locale.ROOT,
                        "driving (guard off): %.1f ms of physics per tick, %.1f m/s, pin error %.1f mm",
                        driving,
                        e.rig().speed(),
                        e.rig().pinError() * 1000.0
                     )
                  );
                  capture("04-chain-driving", mc);
                  mc.options.keyRight.setDown(true);
                  physicsMs();
                  return true;
               }
            }
         )
      );
      SCRIPT.add(
         new Bmp2ChainSmoke.Step(
            "turning",
            200,
            mc -> {
               if (waiting(60)) {
                  return false;
               } else {
                  turning = physicsMs();
                  Bmp2Entity e = live();
                  note(
                     String.format(
                        Locale.ROOT, "turning: %.1f ms per tick, speed %.1f m/s, end wheels kept %s", turning, e.rig().speed(), e.rig().retainsEndWheels()
                     )
                  );
                  capture("05-chain-turning", mc);
                  mc.options.keyRight.setDown(false);
                  server(s -> {
                     if (!((Bmp2Entity)s.overworld().getEntity(tank)).rig().retainsEndWheels()) {
                        throw new IllegalStateException("The chain left its end wheels");
                     } else {
                        IvfSettings.get(s).setGuard(true);
                     }
                  });
                  return true;
               }
            }
         )
      );
      SCRIPT.add(
         new Bmp2ChainSmoke.Step(
            "governor",
            600,
            mc -> {
               Bmp2Entity e = live();
               if (!action.isDone()) {
                  return false;
               } else {
                  int t = ticks - stepSince;
                  if (!e.chain()) {
                     guardFired = true;
                     note("guard: the world went back to the simple tracks by itself after " + t + " ticks");
                     return true;
                  } else {
                     if (t == 160) {
                        physicsMs();
                     }

                     if (t < 220) {
                        return false;
                     } else {
                        note(
                           String.format(
                              Locale.ROOT,
                              "governor: %.1f m/s held, %.1f ms of physics per tick (limit %.0f), chain kept %s",
                              e.rig().speed(),
                              physicsMs(),
                              40.0,
                              e.chain()
                           )
                        );
                        capture("05b-governed", mc);
                        return true;
                     }
                  }
               }
            }
         )
      );
      SCRIPT.add(new Bmp2ChainSmoke.Step("to-simple", 300, mc -> {
         Bmp2Entity e = live();
         if (guardFired) {
            if (!e.chain() && e.rig().bodies().size() == 36) {
               note("client followed the guard: wheel contacts, 36 bodies");
               return true;
            } else {
               return false;
            }
         } else if (!action.isDone()) {
            return false;
         } else if (stepSince != ticks - 1 && (mc.getSingleplayerServer() == null || VehicleSettingsService.tracks(mc.getSingleplayerServer()) != TrackMode.CHAIN || !e.chain())) {
            if (!e.chain() && e.rig().bodies().size() == 36) {
               note("client followed a manual switch: wheel contacts, 36 bodies");
               return true;
            } else {
               return false;
            }
         } else {
            server(s -> VehicleSettingsService.applyTracks(s, TrackMode.SIMPLE, "chain smoke"));
            return false;
         }
      }));
      SCRIPT.add(new Bmp2ChainSmoke.Step("shot-simple", 100, mc -> {
         if (waiting(30)) {
            return false;
         } else {
            RenderAssembly model = Bmp2Client.assembly(live());
            if (model.bindings().size() < 120) {
               throw new IllegalStateException("The simple belt did not bind after the switch");
            } else {
               capture("06-after-switch", mc);
               server(s -> {
                  IvfSettings.get(s).setGuard(false);
                  VehicleSettingsService.applyTracks(s, TrackMode.CHAIN, "chain smoke");
               });
               return true;
            }
         }
      }));
      SCRIPT.add(new Bmp2ChainSmoke.Step("to-chain", 300, mc -> {
         Bmp2Entity e = live();
         if (action.isDone() && e.chain() && e.rig().bodies().size() == 206) {
            RenderAssembly model = Bmp2Client.assembly(e);
            long shoes = model.bindings().stream().filter(b -> b.body().id().contains("/link/")).count();
            if (shoes != 170L) {
               throw new IllegalStateException("The chain shoes did not bind to their bodies after the switch: " + shoes);
            } else {
               note("client followed the switch back: 206 bodies, 170 shoes drawn from their own bodies");
               return true;
            }
         } else {
            return false;
         }
      }));
      SCRIPT.add(new Bmp2ChainSmoke.Step("shot-chain", 100, mc -> {
         if (waiting(40)) {
            return false;
         } else {
            capture("07-back-to-chain", mc);
            mc.options.keyUp.setDown(false);
            mc.options.keyJump.setDown(true);
            return true;
         }
      }));
      SCRIPT.add(new Bmp2ChainSmoke.Step("brake", 300, mc -> {
         if (waiting(100)) {
            return false;
         } else {
            Bmp2Entity e = live();
            if (Math.abs(e.rig().speed()) > 0.8) {
               return ticks - stepSince > 250 ? fail("The chain did not stop: " + e.rig().speed()) : false;
            } else {
               mc.options.keyJump.setDown(false);
               server(s -> {
                  IvfSettings.get(s).setGuard(true);
                  VehicleSettingsService.applyTracks(s, TrackMode.SIMPLE, "chain smoke");
               });
               return true;
            }
         }
      }));
      SCRIPT.add(new Bmp2ChainSmoke.Step("finish", 100, mc -> {
         if (action.isDone() && !waiting(5)) {
            finish("PASS: chain mode " + (guardFired ? "(guard fired)" : "(guard stayed quiet)") + "; " + REPORT.toString().replace('\n', ';'), mc);
            return true;
         } else {
            return false;
         }
      }));
   }

   private static boolean fail(String message) {
      throw new IllegalStateException(message);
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

            if (ticks > 9000) {
               throw new IllegalStateException("Chain smoke timeout, step " + index);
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
                  "IVF BMP-2 chain", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
               );
               mc.createWorldOpenFlows()
                  .createFreshLevel(
                     "ivf-chain-" + System.currentTimeMillis(),
                     settings,
                     new WorldOptions(675L, false, false),
                     r -> ((WorldPreset)r.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT)).createWorldDimensions()
                  );
               stage = 1;
               since = ticks;
               build();
            } else if (stage == 1 && mc.player != null && mc.hasSingleplayerServer()) {
               UUID uuid = mc.player.getUUID();
               server(s -> {
                  IvfSettings.get(s).setGuard(false);
                  VehicleSettingsService.applyTracks(s, TrackMode.CHAIN, "chain smoke");
                  ServerLevel level = s.overworld();

                  for (int x = -3; x <= 3; x++) {
                     for (int z = -8; z <= 12; z++) {
                        level.getChunk(x, z);
                     }
                  }

                  int y = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 0, 8);
                  level.setDayTime(6000L);
                  Bmp2Entity vehicle = Bmp2Entity.spawn(level, 0.0, y + 0.05, 8.0, 0.0F);
                  if (vehicle == null) {
                     throw new IllegalStateException("BMP-2 spawn failed");
                  } else {
                     tank = vehicle.getUUID();
                     look(s.getPlayerList().getPlayer(uuid), new Vec3(8.0, y + 2.2, 12.0), new Vec3(0.0, y + 1.2, 8.7));
                  }
               });
               mc.options.hideGui = true;
               stage = 2;
               since = ticks;
               stepSince = ticks;
            } else if (stage == 2 && action.isDone() && live() != null) {
               if (index >= SCRIPT.size()) {
                  return;
               }

               Bmp2ChainSmoke.Step step = SCRIPT.get(index);
               if (ticks - stepSince > step.timeout()) {
                  throw new IllegalStateException("Step '" + step.name() + "' timed out");
               }

               if (step.run().test(mc)) {
                  index++;
                  stepSince = ticks;
                  System.out.println("IVF CHAIN step done: " + step.name());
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
      mc.options.keyUp.setDown(false);
      mc.options.keyRight.setDown(false);
      mc.options.keyJump.setDown(false);

      try {
         Files.createDirectories(output());
         if (result.startsWith("FAIL")) {
            capture("failure", mc);
         }

         Files.writeString(output().resolve("result.txt"), result + "\n");
      } catch (Exception var3) {
         throw new RuntimeException(var3);
      }

      System.out.println("IVF CHAIN " + result);
      mc.stop();
   }

   private record Step(String name, int timeout, Predicate<Minecraft> run) {
   }
}
