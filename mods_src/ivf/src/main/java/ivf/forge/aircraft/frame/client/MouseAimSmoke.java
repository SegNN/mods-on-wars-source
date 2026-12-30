package ivf.forge.aircraft.frame.client;

import com.mojang.blaze3d.platform.NativeImage;
import ivf.forge.IvfClientConfig;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.f16.F16Entity;
import ivf.forge.aircraft.f16.F16Network;
import ivf.forge.aircraft.frame.AircraftEntity;
import ivf.forge.aircraft.preflight.Preflight;
import ivf.forge.aircraft.preflight.PreflightState;
import ivf.forge.client.IvfClientEvents;
import ivf.forge.client.KeyTap;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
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
import net.minecraft.world.entity.Entity;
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
import net.minecraftforge.common.ForgeConfigSpec.EnumValue;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class MouseAimSmoke {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.mouseAimSmoke");
   private static int stage;
   private static int ticks;
   private static int since;
   private static int index;
   private static int wait;
   private static int ground;
   private static boolean done;
   private static CompletableFuture<Void> action;
   private static final List<Consumer<Minecraft>> SCRIPT = new ArrayList<>();
   private static final List<String> LOG = new ArrayList<>();
   private static UUID aircraft;
   private static double startZ;
   private static double liftZ;
   private static double liftHeight;
   private static int mark;
   private static IvfClientConfig.FlightMode chosen;

   private MouseAimSmoke() {
   }

   private static Path output() {
      return Path.of(System.getProperty("ivf.trackedReport")).resolve("mouse-aim");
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
         throw new UncheckedIOException(var7);
      }

      log("picture " + name + ": hint [" + FlightCoach.lastHint + "] panel [" + FlightCoach.lastPanel + "] card " + FlightCoach.cardDrawn);
   }

   private static void log(String line) {
      LOG.add(line);
      System.out.println("IVF MOUSE AIM SMOKE " + line);
   }

   private static String f(String format, Object... args) {
      return String.format(Locale.ROOT, format, args);
   }

   private static void check(boolean ok, String why) {
      if (!ok) {
         throw new IllegalStateException(why);
      }
   }

   private static AircraftEntity live() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null && aircraft != null) {
         for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof AircraftEntity a && a.getUUID().equals(aircraft)) {
               return a;
            }
         }

         return null;
      } else {
         return null;
      }
   }

   private static KeyMapping named(String name) {
      for (KeyMapping k : Minecraft.getInstance().options.keyMappings) {
         if (k.getName().equals(name)) {
            return k;
         }
      }

      throw new IllegalStateException("no key " + name);
   }

   private static Object get(String type, String field) {
      try {
         Field f = Class.forName(type).getDeclaredField(field);
         f.setAccessible(true);
         return f.get(null);
      } catch (ReflectiveOperationException var3) {
         throw new IllegalStateException(var3);
      }
   }

   private static BodyState body(AircraftEntity e) {
      return e instanceof F16Entity a
         ? a.assembly().owner().physics().state(a.assembly().fuselage())
         : ((Su25Entity)e).assembly().owner().physics().state(((Su25Entity)e).assembly().fuselage());
   }

   private static double heading(AircraftEntity e) {
      Vec3 fwd = body(e).rotation().rotate(Vec3.Z);
      return Math.toDegrees(-Math.atan2(fwd.x(), fwd.z()));
   }

   private static double height(AircraftEntity e) {
      return body(e).position().y() - ground;
   }

   private static double kmh(AircraftEntity e) {
      double k = e instanceof F16Entity ? 4.0 : 4.0;
      return body(e).linearVelocity().length() * k * 3.6;
   }

   private static String state(AircraftEntity e) {
      return f("z %.1f x %.1f, %.1f m up, %.0f km/h, heading %.1f, wheels %b", e.getZ(), e.getX(), height(e), kmh(e), heading(e), e.standsOnWheels());
   }

   private static double wrap(double a) {
      a %= 360.0;
      if (a > 180.0) {
         a -= 360.0;
      }

      if (a < -180.0) {
         a += 360.0;
      }

      return a;
   }

   private static void runway(ServerLevel level) {
      for (int cx = -4; cx <= 4; cx++) {
         for (int cz = -2; cz <= 48; cz++) {
            level.getChunk(cx, cz);
         }
      }

      ground = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 0, 0);
      int y = ground - 1;

      for (int x = -15; x <= 15; x++) {
         for (int z = -10; z <= 760; z++) {
            level.setBlock(new BlockPos(x, y, z), (x == 0 && z % 12 < 6 && z > 20 ? Blocks.WHITE_CONCRETE : Blocks.GRAY_CONCRETE).defaultBlockState(), 2);
         }
      }
   }

   private static void until(String what, double seconds, BooleanSupplier ready, Consumer<Minecraft> then) {
      int[] start = new int[]{-1};
      SCRIPT.add(mc -> {
         if (start[0] < 0) {
            start[0] = ticks;
         }

         if (ready.getAsBoolean()) {
            start[0] = -1;
            then.accept(mc);
         } else if (ticks - start[0] > seconds * 20.0) {
            throw new IllegalStateException(what + " never came: " + (live() == null ? "no aircraft" : state(live())) + " hint [" + FlightCoach.lastHint + "]");
         } else {
            index--;
            wait = ticks + 1;
         }
      });
   }

   private static void boardAt(boolean f16, boolean cold) {
      SCRIPT.add(mc -> server(s -> {
         ServerLevel level = s.overworld();
         ServerPlayer p = s.getPlayerList().getPlayer(mc.player.getUUID());
         p.stopRiding();
         AircraftEntity e = (AircraftEntity)(f16 ? F16Entity.spawn(level, 0.5, ground, 20.5, 0.0F) : Su25Entity.spawn(level, 0.5, ground, 20.5, 0.0F));
         check(e != null, "no spawn");
         if (cold) {
            Preflight.parkFromItem(e);
         }

         aircraft = e.getUUID();
         p.getAbilities().flying = false;
         p.onUpdateAbilities();
         p.connection.teleport(7.5, ground, 12.5, 40.0F, 15.0F);
      }));
      SCRIPT.add(mc -> {
         mc.options.setCameraType(CameraType.FIRST_PERSON);
         mc.options.hideGui = false;
         wait = ticks + 40;
      });
   }

   private static void mount() {
      SCRIPT.add(mc -> server(s -> {
         AircraftEntity e = (AircraftEntity)s.overworld().getEntity(aircraft);
         ServerPlayer p = s.getPlayerList().getPlayer(mc.player.getUUID());
         p.teleportTo(e.getX(), e.getY() + 2.0, e.getZ());
         check(e.mount(p), "mount failed");
      }));
      SCRIPT.add(mc -> wait = ticks + 10);
      SCRIPT.add(mc -> {
         MouseAimClient.set(MouseAimClient.Mode.AIM);
         AircraftEntity e = live();
         check(e != null && mc.player.getVehicle() == e, "not seated");
         startZ = e.getZ();
         log("seated: " + state(e));
         wait = ticks + 10;
      });
   }

   private static String client(String name) {
      return name.equals("f16") ? "ivf.forge.aircraft.f16.client.F16Client" : "ivf.forge.aircraft.client.Su25Client";
   }

   private static void takeOff(String name, String throttleKey) {
      SCRIPT.add(mc -> {
         named(throttleKey).setDown(true);
         mark = ticks;
         log(name + ": throttle held, the mouse untouched");
      });
      until(name + " the take-off run", 30.0, () -> {
         AircraftEntity e = live();
         return e != null && kmh(e) > 90.0;
      }, mc -> {
         capture(name + "-run", mc);
         log(name + " run: " + state(live()) + ", hint: " + FlightCoach.lastHint);
         check(FlightCoach.lastHint.contains(FlightCoach.t("coach.ivf.auto_run").getString()), "the run's hint is not shown: " + FlightCoach.lastHint);
      });
      until(
         name + " lift-off",
         45.0,
         () -> {
            AircraftEntity e = live();
            if (e != null && (ticks - mark) % 10 == 0) {
               Vec3 fwd = body(e).rotation().rotate(Vec3.Z);
               log(
                  f(
                     "%s roll: %.0f km/h, pitch %.1f deg, stick %.2f, wheels %b, %.1f m up",
                     name,
                     kmh(e),
                     Math.toDegrees(Math.asin(fwd.y())),
                     (Float)get(client(name), "stickPitch"),
                     e.standsOnWheels(),
                     height(e)
                  )
               );
            }

            return e != null && !e.standsOnWheels() && height(e) > 4.0;
         },
         mc -> {
            AircraftEntity e = live();
            liftZ = e.getZ();
            liftHeight = height(e);
            log(f("%s LIFT-OFF after %.1f m of run, %.1f s: %s", name, liftZ - startZ, (ticks - mark) / 20.0, state(e)));
            check(Math.abs(e.getX()) < 15.0, "left the runway on the run: x " + e.getX());
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            wait = ticks + 4;
         }
      );
      SCRIPT.add(mc -> capture(name + "-liftoff", mc));
      until(
         name + " the gear up by itself",
         15.0,
         () -> !(Boolean)get(client(name), "gearDown"),
         mc -> log(name + " gear lever up at " + f("%.1f", height(live())) + " m")
      );
      until(name + " 45 m up", 30.0, () -> height(live()) > 45.0, mc -> {
         named(throttleKey).setDown(false);
         log(name + " climbed: " + state(live()));
         mc.options.setCameraType(CameraType.FIRST_PERSON);
         wait = ticks + 3;
      });
      SCRIPT.add(mc -> capture(name + "-climb-cockpit", mc));
   }

   private static void cursor(String name) {
      double[] h = new double[]{0.0};
      SCRIPT.add(mc -> {
         MouseAimClient.set(MouseAimClient.Mode.CURSOR);
         h[0] = heading(live());
         mc.player.turn(200.0, -33.333333333333336);
         mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         wait = ticks + 80;
      });
      SCRIPT.add(mc -> {
         capture(name + "-cursor-turn", mc);
         double d = wrap(heading(live()) - h[0]);
         log(f("%s cursor right for 4 s: turned %.1f deg, %s", name, d, state(live())));
         check(d > 25.0, "the cursor did not turn the aircraft: " + d);
         mc.player.turn(-200.0, 33.333333333333336);
         mc.options.setCameraType(CameraType.FIRST_PERSON);
         wait = ticks + 100;
      });
      SCRIPT.add(mc -> {
         h[0] = heading(live());
         wait = ticks + 60;
      });
      SCRIPT.add(mc -> {
         capture(name + "-cursor-straight", mc);
         double d = wrap(heading(live()) - h[0]);
         Quat r = body(live()).rotation();
         double bank = Math.toDegrees(Math.asin(r.rotate(Vec3.X).y()));
         double pitch = Math.toDegrees(Math.asin(r.rotate(Vec3.Z).y()));
         log(f("%s cursor in the middle: heading moved %.2f deg in 3 s, bank %.1f, pitch %.1f", name, d, bank, pitch));
         check(Math.abs(d) < 3.0 && Math.abs(bank) < 8.0 && Math.abs(pitch) < 12.0, "not straight and level with the cursor in the middle");
         MouseAimClient.set(MouseAimClient.Mode.AIM);
      });
   }

   private static void aimAt(Minecraft mc, double to, double up) {
      MouseAimClient.Aim aim = (MouseAimClient.Aim)get(client(live() instanceof F16Entity ? "f16" : "su25"), "AIM");
      aim.reset(body(live()).rotation());
      Vec3 d = aim.direction();
      double yaw = Math.toDegrees(Math.atan2(-d.x(), d.z()));
      double pitch = Math.toDegrees(Math.asin(d.y()));
      mc.player.turn(wrap(to - yaw) / 0.15, (pitch - up) / 0.15);
   }

   private static void turn(String name, double seconds) {
      double[] target = new double[]{0.0};
      int[] start = new int[]{0};
      SCRIPT.add(mc -> {
         AircraftEntity e = live();
         target[0] = wrap(heading(e) + 90.0);
         start[0] = ticks;
         aimAt(mc, target[0], 5.0);
         log(f("%s: aim to %.1f, %s", name, target[0], state(e)));
         mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         wait = ticks + 80;
      });
      SCRIPT.add(mc -> {
         capture(name + "-turn-chase", mc);
         mc.options.setCameraType(CameraType.FIRST_PERSON);
         wait = ticks + 60;
      });
      SCRIPT.add(mc -> {
         capture(name + "-turn-cockpit", mc);
         log(name + " turning: " + state(live()));
      });
      SCRIPT.add(mc -> {
         AircraftEntity e = live();
         double off = Math.abs(wrap(heading(e) - target[0]));
         if (ticks - start[0] < seconds * 20.0) {
            if ((ticks - start[0]) % 40 == 0) {
               log(f("%s %.0f s: %.1f deg off the aim, %s", name, (ticks - start[0]) / 20.0, off, state(e)));
            }

            index--;
            wait = ticks + 1;
         } else {
            log(f("%s TURN: %.1f deg off the aim after %.0f s, %s", name, off, seconds, state(e)));
            check(off < 12.0, name + ": not on the aim's heading after the turn (" + off + " deg off)");
            check(height(e) > liftHeight + 15.0, name + ": did not climb (" + height(e) + " m)");
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            wait = ticks + 3;
         }
      });
      SCRIPT.add(mc -> capture(name + "-after-turn", mc));
   }

   private static void leave() {
      SCRIPT.add(mc -> server(s -> {
         ServerPlayer p = s.getPlayerList().getPlayer(mc.player.getUUID());
         p.stopRiding();
         Entity e = s.overworld().getEntity(aircraft);
         if (e != null) {
            e.discard();
         }

         p.connection.teleport(7.5, ground, 12.5, 40.0F, 15.0F);
      }));
      SCRIPT.add(mc -> {
         mc.options.setCameraType(CameraType.FIRST_PERSON);
         wait = ticks + 30;
      });
   }

   private static void build() {
      SCRIPT.add(mc -> {
         EnumValue<IvfClientConfig.FlightMode> mode = IvfClientConfig.flightMode(false);
         chosen = (IvfClientConfig.FlightMode)mode.get();
         mode.set(IvfClientConfig.FlightMode.REALISTIC);
      });
      if (!Boolean.getBoolean("ivf.mouseAimF16")) {
         boardAt(false, true);
         SCRIPT.add(mc -> {
            capture("su25-cold-outside", mc);
            check(!FlightCoach.lastHint.isEmpty(), "no hint on foot by a cold aircraft");
         });
         mount();
         SCRIPT.add(mc -> {
            capture("su25-cold-seated", mc);
            String want = FlightCoach.t("coach.ivf.start_all", FlightCoach.key(named("key.ivf_su25.engines"))).getString();
            check(FlightCoach.lastHint.contains(want), "the seat's hint does not name the start: " + FlightCoach.lastHint);
            check(!Preflight.state(live()).covers.clear(), "the covers are off already");
            KeyTap.tap(named("key.ivf_su25.engines"));
            mark = ticks;
         });
         until("the Su-25's engines", 8.0, () -> {
            PreflightState s = Preflight.state(live());
            return s != null && (s.running & 3) == 3;
         }, mc -> {
            PreflightState s = Preflight.state(live());
            log(f("engines running %.1f s after F, covers off %b, master %s", (ticks - mark) / 20.0, s.covers.clear(), Preflight.armLabel(live())));
            check(s.covers.clear() && "ARM".equals(Preflight.armLabel(live())), "the start left something undone");
            wait = ticks + 10;
         });
         SCRIPT.add(mc -> {
            capture("su25-ready-hint", mc);
            String want = FlightCoach.t("coach.ivf.auto_takeoff", FlightCoach.key(named("key.ivf_su25.throttle_up"))).getString();
            check(FlightCoach.lastHint.contains(want), "the take-off's hint is not shown: " + FlightCoach.lastHint);
            named("key.ivf_aircraft.controls_card").setDown(true);
            wait = ticks + 3;
         });
         SCRIPT.add(mc -> {
            capture("su25-card-and-panel", mc);
            named("key.ivf_aircraft.controls_card").setDown(false);
            check(FlightCoach.cardDrawn, "the card was not drawn");
            check(!FlightCoach.lastPanel.isEmpty(), "no weapons panel");
            wait = ticks + 3;
         });
         takeOff("su25", "key.ivf_su25.throttle_up");
         turn("su25", 20.0);
         cursor("su25");
         SCRIPT.add(mc -> {
            int stop = (Integer)get(client("su25"), "flapStop");
            log("flap stop in flight: " + stop + ", " + state(live()));
            check(stop == 0, "the take-off flaps did not go up");
         });
         leave();
      }

      boardAt(true, true);
      mount();
      SCRIPT.add(mc -> {
         MouseAimClient.set(MouseAimClient.Mode.CURSOR);
         capture("f16-seated", mc);
         F16Network.State shown = ((F16Entity)live()).shown();
         log("F-16 engine on before W: " + (shown != null && shown.engineOn()));
      });
      takeOff("f16", "key.ivf_f16.throttle_up");
      SCRIPT.add(mc -> {
         float ab = (Float)get(client("f16"), "afterburner");
         log(f("F-16 afterburner lever %.2f after the held W", ab));
         check(ab > 0.0F, "the held W did not go into the afterburner");
         MouseAimClient.set(MouseAimClient.Mode.AIM);
      });
      turn("f16", 12.0);
      cursor("f16");
      SCRIPT.add(
         mc -> finish(
            "PASS: one press starts a cold Su-25, W alone starts and takes off the F-16, both take off with the mouse untouched, turn on the aim and on the cursor",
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

            if (ticks > 14400) {
               throw new IllegalStateException("mouse aim smoke timeout step " + index);
            }

            if (stage == 0 && mc.getOverlay() == null && IvfClientEvents.shader() != null) {
               mc.options.renderDistance().set(8);
               mc.options.simulationDistance().set(6);
               mc.options.pauseOnLostFocus = false;
               mc.options.framerateLimit().set(60);
               mc.options.enableVsync().set(false);
               mc.getTutorial().setStep(TutorialSteps.NONE);
               GameRules rules = new GameRules();
               ((BooleanValue)rules.getRule(GameRules.RULE_DOMOBSPAWNING)).set(false, null);
               ((BooleanValue)rules.getRule(GameRules.RULE_DAYLIGHT)).set(false, null);
               ((BooleanValue)rules.getRule(GameRules.RULE_WEATHER_CYCLE)).set(false, null);
               LevelSettings settings = new LevelSettings(
                  "IVF mouse aim", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
               );
               mc.createWorldOpenFlows()
                  .createFreshLevel(
                     "ivf-mouse-aim-" + System.currentTimeMillis(),
                     settings,
                     new WorldOptions(675L, false, false),
                     r -> ((WorldPreset)r.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT)).createWorldDimensions()
                  );
               stage = 1;
               build();
            } else if (stage == 1 && mc.player != null && mc.hasSingleplayerServer()) {
               server(s -> {
                  ServerLevel level = s.overworld();
                  level.setDayTime(6000L);
                  runway(level);
               });
               stage = 2;
               since = ticks;
            } else if (stage == 2 && action.isDone() && ticks - since > 60) {
               stage = 3;
               log(f("runway built, ground y %d", ground));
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
      if (chosen != null) {
         IvfClientConfig.flightMode(false).set(chosen);
      }

      for (KeyMapping k : mc.options.keyMappings) {
         k.setDown(false);
      }

      try {
         Files.createDirectories(output());
         if (result.startsWith("FAIL")) {
            capture("failure", mc);
         }

         LOG.add(result);
         Files.writeString(output().resolve("result.txt"), String.join("\n", LOG) + "\n");
      } catch (Exception var6) {
         throw new RuntimeException(var6);
      }

      System.out.println("IVF MOUSE AIM SMOKE " + result);
      mc.stop();
   }
}
