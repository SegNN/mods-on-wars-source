package ivf.forge.aircraft.mi8.client;

import com.mojang.blaze3d.platform.NativeImage;
import ivf.aircraft.frame.AnimationState;
import ivf.aircraft.frame.CanopyRule;
import ivf.aircraft.mi8.Mi8Drive;
import ivf.forge.aircraft.client.Su25EjectionClient;
import ivf.forge.aircraft.mi8.Mi8Assembly;
import ivf.forge.aircraft.mi8.Mi8Entity;
import ivf.forge.client.IvfClientEvents;
import ivf.humvee.VehiclePaints;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import ivf.physics.world.PhysicsWorld;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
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
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class Mi8Look {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.mi8Look");
   private static int stage;
   private static int ticks;
   private static int since;
   private static int index;
   private static int wait;
   private static UUID heli;
   private static boolean done;
   private static CompletableFuture<?> action;
   private static final List<Consumer<Minecraft>> SCRIPT = new ArrayList<>();
   private static final List<String> LOG = new ArrayList<>();
   private static double heightAt;

   private Mi8Look() {
   }

   private static Path output() {
      return Path.of(System.getProperty("ivf.trackedReport")).resolve("mi8");
   }

   private static void server(Consumer<MinecraftServer> job) {
      IntegratedServer s = Minecraft.getInstance().getSingleplayerServer();
      action = CompletableFuture.runAsync(() -> job.accept(s), s);
   }

   private static Mi8Entity live() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null) {
         return null;
      } else {
         for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof Mi8Entity m && m.getUUID().equals(heli)) {
               return m;
            }
         }

         return null;
      }
   }

   private static Mi8Entity serverHeli(MinecraftServer s) {
      return (Mi8Entity)s.overworld().getEntity(heli);
   }

   private static BodyState root() {
      Mi8Entity a = live();
      return a == null ? null : a.assembly().binding().renderFrame(Minecraft.getInstance().getFrameTime()).snapshot().bodies().get(a.assembly().fuselage().id());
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

      log(name);
   }

   private static void log(String line) {
      LOG.add(line);
      System.out.println("IVF MI8 LOOK " + line);
   }

   private static void watch(Vec3 from, Vec3 to) {
      Su25EjectionClient.watch = () -> {
         BodyState r = root();
         return r == null ? null : new Vec3[]{r.worldPoint(from), r.worldPoint(to)};
      };
   }

   private static void shot(String name, Vec3 from, Vec3 to) {
      SCRIPT.add(mc -> {
         watch(from, to);
         wait = ticks + 6;
      });
      SCRIPT.add(mc -> capture(name, mc));
   }

   private static String state(MinecraftServer s) {
      Mi8Entity e = serverHeli(s);
      Mi8Assembly a = e.assembly();
      BodyState r = a.owner().physics().state(a.fuselage());
      Mi8Drive d = e.drive();
      Vec3 v = r.linearVelocity();
      Vec3 fwd = r.rotation().rotate(Vec3.Z);
      double pitch = Math.toDegrees(Math.asin(Math.max(-1.0, Math.min(1.0, fwd.y()))));
      double bank = Math.toDegrees(Math.asin(Math.max(-1.0, Math.min(1.0, r.rotation().rotate(Vec3.X).y()))));
      return String.format(
         Locale.ROOT,
         "y %.2f  v (%.2f %.2f %.2f) m/s  pitch %+.1f bank %+.1f  rotor %.0f rpm (%.0f %%)  tail %.0f rpm  ng %.2f/%.2f  mass %.0f kg  fuel %.0f kg  wheels %s  loads %.1f/%.1f/%.1f kN  brakes %.1f",
         r.position().y(),
         v.x(),
         v.y(),
         v.z(),
         pitch,
         bank,
         d.rotorRpm(),
         d.rotor() * 100.0,
         d.tailRpm(),
         d.gas(0),
         d.gas(1),
         e.mass(),
         a.airframe().fuel(),
         e.standsOnWheels(),
         a.airframe().wheelLoad(0) / 1000.0,
         a.airframe().wheelLoad(1) / 1000.0,
         a.airframe().wheelLoad(2) / 1000.0,
         a.airframe().brakes()
      );
   }

   private static String animation() {
      Mi8Entity e = live();
      if (e == null) {
         return "no helicopter";
      } else {
         double[] c = Mi8Animation.shown(e);
         return String.format(
            Locale.ROOT,
            "collective %.2f pitch %+.2f roll %+.2f pedals %+.2f throttle %.2f  coning %+.1f deg  castor %+.1f deg  nose roll %.2f m/s",
            c[0],
            c[1],
            c[2],
            c[3],
            c[4],
            Math.toDegrees(Mi8Animation.coning(e)),
            Math.toDegrees(Mi8Animation.castor(e)),
            Mi8Animation.noseRoll(e)
         );
      }
   }

   private static void build() {
      SCRIPT.add(mc -> {
         mc.options.hideGui = true;
         mc.options.setCameraType(CameraType.FIRST_PERSON);
         wait = ticks + 20;
      });
      SCRIPT.add(mc -> server(s -> log("parked: " + state(s))));

      for (VehiclePaints.Paint paint : VehiclePaints.of("mi8")) {
         SCRIPT.add(mc -> {
            server(s -> serverHeli(s).setPaint(paint.slot()));
            wait = ticks + 8;
         });
         shot("paint-" + paint.id(), new Vec3(17.0, 4.5, 15.0), new Vec3(0.0, 2.4, -3.0));
      }

      SCRIPT.add(mc -> {
         server(s -> serverHeli(s).setPaint(VehiclePaints.of("mi8").get(0).slot()));
         wait = ticks + 8;
      });
      shot("side-left", new Vec3(30.0, 3.0, -4.0), new Vec3(0.0, 2.6, -4.0));
      shot("rear-left", new Vec3(9.0, 5.0, -30.0), new Vec3(0.0, 3.0, -8.0));
      shot("top", new Vec3(14.0, 24.0, 10.0), new Vec3(0.0, 2.0, -4.0));
      shot("cockpit", new Vec3(0.67, 2.7, 3.82), new Vec3(0.4, 2.2, 12.0));
      shot("controls-neutral", new Vec3(0.0, 2.75, 2.7), new Vec3(0.0, 1.65, 4.6));
      shot("controls-side-neutral", new Vec3(1.3, 2.35, 3.0), new Vec3(0.6, 1.6, 4.5));
      SCRIPT.add(mc -> {
         Mi8Animation.forced = new Mi8Animation.Controls(1.0, 1.0, 1.0, 1.0, 1.0);
         wait = ticks + 15;
      });
      shot("controls-aft-right-up", new Vec3(0.0, 2.75, 2.7), new Vec3(0.0, 1.65, 4.6));
      shot("controls-side-aft-up", new Vec3(1.3, 2.35, 3.0), new Vec3(0.6, 1.6, 4.5));
      SCRIPT.add(mc -> {
         Mi8Animation.forced = new Mi8Animation.Controls(0.0, -1.0, -1.0, -1.0, 0.0);
         wait = ticks + 15;
      });
      shot("controls-forward-left-down", new Vec3(0.0, 2.75, 2.7), new Vec3(0.0, 1.65, 4.6));
      shot("controls-side-forward-down", new Vec3(1.3, 2.35, 3.0), new Vec3(0.6, 1.6, 4.5));
      shot("collective-commander-down", new Vec3(0.6, 2.2, 4.45), new Vec3(1.04, 1.65, 3.7));
      shot("collective-copilot-down", new Vec3(-0.6, 2.2, 4.45), new Vec3(-0.3, 1.65, 3.7));
      SCRIPT.add(mc -> {
         Mi8Animation.forced = new Mi8Animation.Controls(1.0, 1.0, 1.0, 1.0, 1.0);
         wait = ticks + 15;
      });
      shot("collective-commander-up", new Vec3(0.6, 2.2, 4.45), new Vec3(1.04, 1.65, 3.7));
      shot("collective-copilot-up", new Vec3(-0.6, 2.2, 4.45), new Vec3(-0.3, 1.65, 3.7));
      SCRIPT.add(mc -> {
         Mi8Animation.forced = null;
         wait = ticks + 15;
      });
      SCRIPT.add(mc -> {
         server(s -> {
            ServerPlayer p = (ServerPlayer)s.getPlayerList().getPlayers().get(0);
            if (!serverHeli(s).mount(p, 0)) {
               throw new IllegalStateException("could not take the commander's seat");
            }
         });
         Su25EjectionClient.watch = null;
         Mi8Client.inspect = new Vec3[]{new Vec3(-0.55, 2.55, 4.7), new Vec3(0.67, 1.85, 3.95)};
         mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         wait = ticks + 30;
      });
      SCRIPT.add(mc -> capture("pilot-neutral", mc));
      SCRIPT.add(mc -> {
         Mi8Animation.forced = new Mi8Animation.Controls(1.0, 1.0, 1.0, 1.0, 1.0);
         wait = ticks + 15;
      });
      SCRIPT.add(mc -> capture("pilot-aft-right-up", mc));
      SCRIPT.add(mc -> {
         Mi8Animation.forced = new Mi8Animation.Controls(0.0, -1.0, -1.0, -1.0, 0.0);
         wait = ticks + 15;
      });
      SCRIPT.add(mc -> capture("pilot-forward-left-down", mc));
      SCRIPT.add(mc -> {
         Mi8Client.inspect = new Vec3[]{new Vec3(0.2, 2.75, 2.9), new Vec3(0.75, 1.8, 4.3)};
         wait = ticks + 10;
      });
      SCRIPT.add(mc -> capture("pilot-behind-forward-left-down", mc));
      SCRIPT.add(mc -> {
         Mi8Animation.forced = null;
         Mi8Client.inspect = null;
         mc.options.setCameraType(CameraType.FIRST_PERSON);
         server(s -> ((ServerPlayer)s.getPlayerList().getPlayers().get(0)).stopRiding());
         wait = ticks + 20;
      });
      shot("rotor-stopped", new Vec3(19.0, 4.4, -1.1), new Vec3(0.0, 4.6, -1.1));
      shot("gear-left", new Vec3(5.5, 1.1, 0.8), new Vec3(2.0, 1.1, -2.4));
      shot("gear-nose", new Vec3(2.2, 0.8, 4.4), new Vec3(0.0, 0.4, 2.9));
      SCRIPT.add(mc -> log("animation at rest: " + animation()));
      SCRIPT.add(mc -> {
         server(s -> {
            for (CanopyRule r : serverHeli(s).canopyRules()) {
               r.manual(1);
            }
         });
         wait = ticks + 90;
      });
      SCRIPT.add(mc -> server(s -> {
         AnimationState a = serverHeli(s).animations();
         StringBuilder b = new StringBuilder("doors:");

         for (int i = 0; i < a.size(); i++) {
            b.append(' ').append(a.objects().get(i).object()).append(String.format(Locale.ROOT, " %.2f", a.amount(i, 1.0)));
         }

         log(b.toString());
      }));
      shot("doors-left", new Vec3(9.0, 3.2, 6.0), new Vec3(1.0, 1.8, -1.0));
      shot("doors-rear", new Vec3(6.0, 3.5, -17.0), new Vec3(0.0, 1.6, -4.5));
      shot("doors-right", new Vec3(-9.0, 3.2, 6.0), new Vec3(-1.0, 1.8, -1.0));
      SCRIPT.add(mc -> {
         server(s -> {
            for (CanopyRule r : serverHeli(s).canopyRules()) {
               r.manual(0);
            }
         });
         wait = ticks + 90;
      });
      shot("doors-shut", new Vec3(9.0, 3.2, 6.0), new Vec3(1.0, 1.8, -1.0));
      SCRIPT.add(mc -> {
         server(s -> {
            Mi8Assembly a = serverHeli(s).assembly();
            PhysicsWorld w = a.owner().physics();
            BodyState r = w.state(a.fuselage());
            Vec3 v = r.rotation().rotate(new Vec3(2.2, 0.0, 2.2));

            for (BodyHandle body : a.bodies()) {
               BodyState st = w.state(body);
               w.restoreLoosePose(body, new BodyState(st.position(), st.rotation(), st.centerOfMass(), v, Vec3.ZERO, true));
            }
         });
         wait = ticks + 5;
      });
      shot("gear-nose-castor", new Vec3(2.2, 0.8, 4.4), new Vec3(0.0, 0.4, 2.9));
      SCRIPT.add(mc -> log("animation pushed: " + animation()));
      SCRIPT.add(mc -> {
         server(s -> serverHeli(s).assembly().startEnginesForTest());
         wait = ticks + 60;
      });
      SCRIPT.add(mc -> server(s -> log("running on the ground: " + state(s))));
      shot("running", new Vec3(17.0, 6.0, 15.0), new Vec3(0.0, 3.0, -3.0));
      shot("rotor-running", new Vec3(19.0, 4.4, -1.1), new Vec3(0.0, 4.6, -1.1));
      SCRIPT.add(mc -> log("animation running: " + animation()));
      SCRIPT.add(mc -> {
         Mi8Animation.forced = new Mi8Animation.Controls(1.0, 0.0, 0.0, 0.0, 1.0);
         wait = ticks + 30;
      });
      shot("rotor-coned", new Vec3(19.0, 4.4, -1.1), new Vec3(0.0, 4.6, -1.1));
      SCRIPT.add(mc -> {
         log("animation collective up: " + animation());
         Mi8Animation.forced = null;
         wait = ticks + 20;
      });
      SCRIPT.add(mc -> {
         Mi8Model.steadyBeacon = true;
         wait = ticks + 2;
      });
      shot("lights-beacon", new Vec3(3.5, 5.4, -7.0), new Vec3(0.0, 3.6, -8.8));
      shot("lights-tail", new Vec3(3.2, 1.8, -13.0), new Vec3(0.0, 2.45, -15.5));
      SCRIPT.add(mc -> Mi8Model.steadyBeacon = false);
      shot("exhaust-haze", new Vec3(7.0, 4.6, -2.0), new Vec3(-4.0, 4.3, 1.0));
      SCRIPT.add(mc -> {
         server(s -> {
            Mi8Assembly a = serverHeli(s).assembly();
            PhysicsWorld w = a.owner().physics();
            Vec3 lift = new Vec3(0.0, 15.0, 0.0);

            for (BodyHandle b : a.bodies()) {
               BodyState st = w.state(b);
               w.restoreLoosePose(b, new BodyState(st.position().add(lift), st.rotation(), st.centerOfMass().add(lift), Vec3.ZERO, Vec3.ZERO, true));
            }

            a.launch(Vec3.ZERO);
            log("launched: " + state(s));
         });
         wait = ticks + 20;
      });
      SCRIPT.add(
         mc -> {
            server(
               s -> {
                  heightAt = s.overworld().getEntity(heli) instanceof Mi8Entity e
                     ? e.assembly().owner().physics().state(e.assembly().fuselage()).position().y()
                     : Double.NaN;
                  log("hover t=1 s: " + state(s));
               }
            );
            wait = ticks + 100;
         }
      );
      SCRIPT.add(mc -> server(s -> {
         Mi8Entity e = serverHeli(s);
         double y = e.assembly().owner().physics().state(e.assembly().fuselage()).position().y();
         log(String.format(Locale.ROOT, "hover t=6 s: %s  height change over 5 s %+.2f m", state(s), y - heightAt));
         if (!(Math.abs(y - heightAt) < 3.0)) {
            throw new IllegalStateException("the hover drifted " + (y - heightAt) + " m");
         }
      }));
      shot("hover", new Vec3(22.0, 2.0, 18.0), new Vec3(0.0, 3.0, -3.0));
      shot("hover-below", new Vec3(14.0, -12.0, 8.0), new Vec3(0.0, 3.0, -3.0));
      shot("rotor-hover", new Vec3(19.0, 4.4, -1.1), new Vec3(0.0, 4.6, -1.1));
      SCRIPT.add(mc -> log("animation hover: " + animation()));
      SCRIPT.add(mc -> {
         server(s -> {
            Mi8Entity e = serverHeli(s);
            Mi8Assembly a = e.assembly();
            BodyState r = a.owner().physics().state(a.fuselage());
            a.launch(r.rotation().rotate(new Vec3(0.0, 0.0, 25.0)));
         });
         wait = ticks + 30;
      });
      SCRIPT.add(mc -> server(s -> log("forward flight: " + state(s))));
      shot("forward-flight", new Vec3(14.0, 6.0, -26.0), new Vec3(0.0, 3.0, -2.0));
      SCRIPT.add(mc -> {
         server(s -> {
            Mi8Entity e = serverHeli(s);
            ServerPlayer p = (ServerPlayer)s.getPlayerList().getPlayers().get(0);
            if (!e.mount(p, 0)) {
               throw new IllegalStateException("could not take the commander's seat");
            }
         });
         Su25EjectionClient.watch = null;
         mc.options.hideGui = false;
         mc.options.setCameraType(CameraType.FIRST_PERSON);
         wait = ticks + 40;
      });
      SCRIPT.add(mc -> capture("cockpit-panel", mc));
      SCRIPT.add(mc -> {
         mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         wait = ticks + 10;
      });
      SCRIPT.add(mc -> {
         capture("third-person", mc);
         mc.options.setCameraType(CameraType.FIRST_PERSON);
      });
      SCRIPT.add(mc -> finish("PASS: Mi-8 look pictures", mc));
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
               throw new IllegalStateException("Mi-8 look timeout stage " + stage + " step " + index);
            }

            if (stage == 0 && mc.getOverlay() == null && IvfClientEvents.shader() != null) {
               mc.options.renderDistance().set(10);
               mc.options.simulationDistance().set(8);
               mc.options.pauseOnLostFocus = false;
               mc.options.framerateLimit().set(120);
               mc.options.fov().set(70);
               mc.options.bobView().set(false);
               mc.getTutorial().setStep(TutorialSteps.NONE);
               GameRules rules = new GameRules();
               ((BooleanValue)rules.getRule(GameRules.RULE_DOMOBSPAWNING)).set(false, null);
               ((BooleanValue)rules.getRule(GameRules.RULE_DAYLIGHT)).set(false, null);
               ((BooleanValue)rules.getRule(GameRules.RULE_WEATHER_CYCLE)).set(false, null);
               LevelSettings settings = new LevelSettings(
                  "IVF Mi-8", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
               );
               mc.createWorldOpenFlows()
                  .createFreshLevel(
                     "ivf-mi8-" + System.currentTimeMillis(),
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
                     for (int z = -3; z <= 5; z++) {
                        level.getChunk(x, z);
                     }
                  }

                  int y = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 0, 8);
                  level.setDayTime(6000L);
                  Mi8Entity e = Mi8Entity.spawn(level, 0.0, y, 8.0, 180.0F);
                  if (e == null) {
                     throw new IllegalStateException("Mi-8 spawn failed");
                  } else {
                     heli = e.getUUID();
                  }
               });
               mc.options.hideGui = true;
               stage = 2;
               since = ticks;
            } else if (stage == 2 && action.isDone() && ticks - since > 160 && live() != null && root() != null) {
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
      if (!done) {
         done = true;
         Su25EjectionClient.watch = null;

         try {
            Files.createDirectories(output());
            if (result.startsWith("FAIL")) {
               capture("failure", mc);
            }

            LOG.add(result);
            Files.writeString(output().resolve("log.txt"), String.join("\n", LOG) + "\n");
         } catch (Exception var3) {
            throw new RuntimeException(var3);
         }

         System.out.println("IVF MI8 LOOK " + result);
         mc.stop();
      }
   }
}
