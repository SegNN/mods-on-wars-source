package ivf.forge.client.dash;

import com.mojang.blaze3d.platform.NativeImage;
import ivf.forge.aircraft.frame.AircraftEntity;
import ivf.forge.api.IvfFleetApi;
import ivf.forge.client.IvfClientEvents;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.HumveeEntity;
import ivf.humvee.light.LightMode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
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
import net.minecraft.sounds.SoundSource;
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
public final class DashClientSmoke {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.dashSmoke");
   private static final ArrayDeque<DashClientSmoke.Step> STEPS = new ArrayDeque<>();
   private static final List<String> notes = new ArrayList<>();
   private static final List<String> failures = new ArrayList<>();
   private static int wait;
   private static int ticks;
   private static int ground;
   private static int face;
   private static boolean started;
   private static boolean done;
   private static boolean looking;
   private static CompletableFuture<Void> action;
   private static String pending;
   private static UUID current;

   private DashClientSmoke() {
   }

   private static Path output() {
      return Path.of(System.getProperty("ivf.dashSmokeReport", System.getProperty("user.dir") + "/dash-smoke"));
   }

   private static void server(Consumer<MinecraftServer> job) {
      IntegratedServer s = Minecraft.getInstance().getSingleplayerServer();
      action = CompletableFuture.runAsync(() -> job.accept(s), s);
   }

   private static ServerPlayer player(MinecraftServer s) {
      return s.getPlayerList().getPlayer(Minecraft.getInstance().player.getUUID());
   }

   private static void failure(String text) {
      failures.add(text);
      System.out.println("IVF DASH FAIL " + text);
   }

   private static void script() {
      STEPS.add(
         mc -> {
            mc.options.renderDistance().set(6);
            mc.options.simulationDistance().set(5);
            mc.options.pauseOnLostFocus = false;
            mc.options.framerateLimit().set(60);
            mc.options.enableVsync().set(false);
            mc.options.bobView().set(false);
            mc.getTutorial().setStep(TutorialSteps.NONE);
            mc.options.getSoundSourceOptionInstance(SoundSource.MASTER).set(0.0);
            mc.options.save();
            GameRules rules = new GameRules();
            ((BooleanValue)rules.getRule(GameRules.RULE_DOMOBSPAWNING)).set(false, null);
            ((BooleanValue)rules.getRule(GameRules.RULE_DAYLIGHT)).set(false, null);
            ((BooleanValue)rules.getRule(GameRules.RULE_WEATHER_CYCLE)).set(false, null);
            LevelSettings settings = new LevelSettings(
               "IVF dash smoke", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
            );
            mc.createWorldOpenFlows()
               .createFreshLevel(
                  "ivf-dash-smoke-" + System.currentTimeMillis(),
                  settings,
                  new WorldOptions(1167L, false, false),
                  r -> ((WorldPreset)r.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT)).createWorldDimensions()
               );
            return 20;
         }
      );
      STEPS.add(mc -> {
         if (mc.player != null && mc.hasSingleplayerServer() && mc.level != null) {
            server(s -> {
               ServerLevel level = s.overworld();

               for (int x = -3; x <= 3; x++) {
                  for (int z = -3; z <= 5; z++) {
                     level.getChunk(x, z);
                  }
               }

               ground = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 0, 8);
            });
            return 40;
         } else {
            return -1;
         }
      });
      String[] only = System.getProperty("ivf.dashOnly", "").split(",");
      HashSet<String> bodies = new HashSet<>();
      boolean full = Boolean.getBoolean("ivf.dashFull");

      for (String model : IvfFleetApi.modelIds()) {
         if (!Arrays.stream(only).noneMatch(model::startsWith)) {
            String base = model.replaceFirst("_(m2|dshk|mk19|tow|kord|ags|m1)$", "");
            if (full || bodies.add(base)) {
               String name = model.replace(':', '_');
               boolean air = model.startsWith("su25") || model.startsWith("f16") || model.startsWith("mi8") || model.startsWith("ah1z");
               STEPS.add(mc -> {
                  spawn(model);
                  return 50;
               });
               STEPS.add(mc -> {
                  mount(model);
                  mc.options.hideGui = true;
                  mc.options.setCameraType(CameraType.FIRST_PERSON);
                  face = 0;
                  looking = true;
                  return 30;
               });
               STEPS.add(mc -> {
                  if (DashRenderer.look(0) == null) {
                     failure(model + ": no instruments drawn");
                  }

                  shot(name + "-0idle");
                  return 2;
               });
               STEPS.add(mc -> {
                  mc.options.keyUp.setDown(true);
                  return air ? 60 : 55;
               });
               STEPS.add(mc -> {
                  shot(name + "-1day");
                  note(mc, model);
                  return 2;
               });

               for (int f = 1; f < 3; f++) {
                  int k = f;
                  STEPS.add(mc -> {
                     if (DashRenderer.look(k) == null) {
                        return 0;
                     } else {
                        face = k;
                        return 4;
                     }
                  });
                  STEPS.add(mc -> {
                     if (face == k) {
                        shot(name + "-1day-face" + k);
                     }

                     return 2;
                  });
               }

               STEPS.add(mc -> {
                  face = 0;
                  server(s -> {
                     s.overworld().setDayTime(18000L);
                     if (s.overworld().getEntity(current) instanceof HumveeEntity h) {
                        h.setLightMode(LightMode.LOW);
                     }
                  });
                  return 25;
               });
               STEPS.add(mc -> {
                  shot(name + "-2night");
                  return 2;
               });
               STEPS.add(mc -> {
                  mc.options.keyUp.setDown(false);
                  looking = false;
                  mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                  server(s -> s.overworld().setDayTime(6000L));
                  return 10;
               });
               STEPS.add(mc -> {
                  shot(name + "-3back");
                  return 2;
               });
               STEPS.add(mc -> {
                  mc.options.setCameraType(CameraType.FIRST_PERSON);
                  discard();
                  return 8;
               });
            }
         }
      }
   }

   private static void spawn(String model) {
      server(s -> {
         ServerLevel level = s.overworld();
         level.setDayTime(6000L);
         ServerPlayer p = player(s);
         p.stopRiding();
         p.getAbilities().mayfly = p.getAbilities().flying = true;
         p.onUpdateAbilities();
         p.teleportTo(level, -6.0, ground + 1, 8.0, 0.0F, 0.0F);
         Entity e = IvfFleetApi.spawn(level, model, null, null, 0.0, ground, 8.0, 0.0F, null);
         if (e == null) {
            throw new IllegalStateException("spawn " + model);
         } else {
            current = e.getUUID();
         }
      });
   }

   private static void mount(String model) {
      server(s -> {
         ServerPlayer p = player(s);
         Entity e = s.overworld().getEntity(current);
         boolean ok = e instanceof HumveeEntity h ? h.mount(p, 0) : (e instanceof Bmp2Entity b ? b.mount(p, 0) : e instanceof AircraftEntity a && a.mount(p));
         if (!ok) {
            throw new IllegalStateException("mount " + model);
         }
      });
   }

   private static void discard() {
      UUID id = current;
      current = null;
      if (id != null) {
         server(s -> {
            player(s).stopRiding();
            Entity e = s.overworld().getEntity(id);
            if (e != null) {
               e.getPassengers().forEach(Entity::stopRiding);
               e.discard();
            }
         });
      }
   }

   private static void note(Minecraft mc, String model) {
      String line = String.format(Locale.ROOT, "%-28s quads %3d fps %d %s", model, DashRenderer.quads(), mc.getFps(), DashRenderer.lastReadings());
      notes.add(line);
      System.out.println("IVF DASH " + line);
   }

   private static void shot(String name) {
      pending = name;
   }

   @SubscribeEvent
   public static void frame(RenderTickEvent event) {
      if (ENABLED && !done) {
         Minecraft mc = Minecraft.getInstance();
         if (event.phase == Phase.START) {
            if (looking && mc.player != null && mc.player.getVehicle() != null) {
               double[] at = DashRenderer.look(face);
               if (at != null) {
                  float yaw = mc.player.getVehicle().getYRot() - (float)at[0];
                  float pitch = -((float)at[1]);
                  mc.player.setYRot(yaw);
                  mc.player.setXRot(pitch);
                  mc.player.yRotO = yaw;
                  mc.player.xRotO = pitch;
               }
            }
         } else if (pending != null) {
            try {
               Files.createDirectories(output());
               NativeImage image = Screenshot.takeScreenshot(mc.getMainRenderTarget());

               try {
                  image.writeToFile(output().resolve(pending + ".png"));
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
            } catch (Exception var7) {
               failure("shot " + pending + ": " + var7);
            }

            pending = null;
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
            if (!started) {
               if (mc.getOverlay() != null || IvfClientEvents.shader() == null) {
                  return;
               }

               started = true;
               script();
            }

            if (action != null && !action.isDone() || pending != null) {
               return;
            }

            if (wait > 0) {
               wait--;
               return;
            }

            if (action != null && action.isCompletedExceptionally()) {
               CompletableFuture<Void> broken = action;
               action = null;

               try {
                  broken.join();
               } catch (RuntimeException var4) {
                  failure(String.valueOf(var4.getCause()));
               }
            }

            DashClientSmoke.Step step = STEPS.poll();
            if (step == null) {
               finish(mc);
               return;
            }

            wait = step.run(mc);
            if (wait < 0) {
               STEPS.addFirst(step);
               wait = 5;
            }

            if (ticks > 54000) {
               throw new IllegalStateException("dash smoke timeout");
            }
         } catch (Throwable var5) {
            var5.printStackTrace();
            failure("exception: " + var5);
            finish(mc);
         }
      }
   }

   private static void finish(Minecraft mc) {
      if (!done) {
         done = true;
         mc.options.keyUp.setDown(false);
         String result = (failures.isEmpty() ? "PASS" : "FAIL " + failures.size()) + "\n" + String.join("\n", failures) + "\n";

         try {
            Files.createDirectories(output());
            Files.write(output().resolve("notes.txt"), notes);
            Files.writeString(output().resolve("result.txt"), result);
         } catch (Exception var3) {
            var3.printStackTrace();
         }

         System.out.println("IVF DASH SMOKE " + result);
         mc.stop();
      }
   }

   private interface Step {
      int run(Minecraft var1) throws Exception;
   }
}
