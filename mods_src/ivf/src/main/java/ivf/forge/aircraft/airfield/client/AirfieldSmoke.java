package ivf.forge.aircraft.airfield.client;

import com.mojang.blaze3d.platform.NativeImage;
import ivf.aircraft.Su25Controls;
import ivf.aircraft.airfield.LandingGrade;
import ivf.aircraft.airfield.Papi;
import ivf.aircraft.f16.F16Controls;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.airfield.AircraftAirfield;
import ivf.forge.aircraft.airfield.AirfieldCommands;
import ivf.forge.aircraft.airfield.AirfieldRegistry;
import ivf.forge.aircraft.airfield.AirfieldSites;
import ivf.forge.aircraft.airfield.PapiBlock;
import ivf.forge.aircraft.airfield.RunwayLightBlock;
import ivf.forge.aircraft.airfield.ThresholdBlock;
import ivf.forge.aircraft.airfield.WindsockBlockEntity;
import ivf.forge.aircraft.client.Su25Client;
import ivf.forge.aircraft.f16.F16Entity;
import ivf.forge.aircraft.f16.client.F16Client;
import ivf.forge.aircraft.frame.AircraftEntity;
import ivf.forge.client.IvfClientEvents;
import ivf.forge.vehicle.VehicleWorld;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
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
public final class AirfieldSmoke {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.airfieldSmoke");
   private static int stage;
   private static int ticks;
   private static int since;
   private static int index;
   private static int wait;
   private static boolean done;
   private static int ground;
   private static CompletableFuture<Void> action;
   private static final List<Consumer<Minecraft>> SCRIPT = new ArrayList<>();
   private static final List<String> LOG = new ArrayList<>();
   private static UUID aircraft;
   private static final int PAPI_Z = 75;
   private static final int EDGE = 11;
   private static volatile AirfieldSmoke.Mode mode = AirfieldSmoke.Mode.PARK;
   private static double pitchI;
   private static double throttleI;
   private static double taxiThrottle;
   private static int calls;
   private static Function<Entity, Object> su25Keys;
   private static Function<Entity, Object> f16Keys;
   private static final double AIM = 75.0;
   private static final double ORIGIN_HEIGHT = 1.25;
   private static final double FLARE = 4.0;

   private AirfieldSmoke() {
   }

   private static Path output() {
      return Path.of(System.getProperty("ivf.trackedReport")).resolve("airfield");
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
         throw new RuntimeException(var7);
      }

      log("picture " + name + ".png");
   }

   private static void log(String line) {
      LOG.add(line);
      System.out.println("IVF AIRFIELD SMOKE " + line);
   }

   private static String f(String format, Object... args) {
      return String.format(Locale.ROOT, format, args);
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

   private static void runway(ServerLevel level) {
      for (int cx = -3; cx <= 3; cx++) {
         for (int cz = -26; cz <= 22; cz++) {
            level.getChunk(cx, cz);
         }
      }

      ground = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 0, 0);
      int y = ground - 1;

      for (int x = -11; x <= 11; x++) {
         for (int z = -6; z <= 330; z++) {
            level.setBlock(new BlockPos(x, y, z), (x == 0 && z % 12 < 6 && z > 10 ? Blocks.WHITE_CONCRETE : Blocks.GRAY_CONCRETE).defaultBlockState(), 2);
         }
      }

      level.setBlock(
         new BlockPos(0, ground, 0), (BlockState)((Block)AirfieldRegistry.THRESHOLD.get()).defaultBlockState().setValue(ThresholdBlock.FACING, Direction.SOUTH), 3
      );

      for (int x = -10; x <= 10; x += 2) {
         level.setBlock(
            new BlockPos(x, ground, -2),
            (BlockState)((Block)AirfieldRegistry.THRESHOLD_LIGHT.get()).defaultBlockState().setValue(RunwayLightBlock.Threshold.FACING, Direction.NORTH),
            3
         );
      }

      for (int z = 6; z <= 320; z += 12) {
         for (int x : new int[]{-12, 12}) {
            level.setBlock(new BlockPos(x, ground, z), ((Block)AirfieldRegistry.EDGE_LIGHT.get()).defaultBlockState(), 3);
         }
      }

      int[] xs = new int[]{13, 16, 19, 22};

      for (int i = 0; i < 4; i++) {
         level.setBlock(
            new BlockPos(xs[i], ground, 75),
            (BlockState)((BlockState)((Block)AirfieldRegistry.PAPI.get()).defaultBlockState().setValue(PapiBlock.FACING, Direction.NORTH))
               .setValue(PapiBlock.SETTING, 3 - i),
            3
         );
      }

      level.setBlock(new BlockPos(-20, ground, 40), ((Block)AirfieldRegistry.WINDSOCK.get()).defaultBlockState(), 3);
   }

   private static void look(Vec3 eye, Vec3 at) {
      SCRIPT.add(mc -> server(s -> {
         ServerPlayer p = s.getPlayerList().getPlayer(mc.player.getUUID());
         p.stopRiding();
         p.getAbilities().flying = true;
         p.onUpdateAbilities();
         Vec3 d = at.subtract(eye);
         float yaw = (float)(-Math.toDegrees(Math.atan2(d.x(), d.z())));
         float pitch = (float)(-Math.toDegrees(Math.atan2(d.y(), Math.hypot(d.x(), d.z()))));
         p.connection.teleport(eye.x(), eye.y() + ground - 1.62, eye.z(), yaw, pitch);
      }));
      SCRIPT.add(mc -> {
         mc.options.setCameraType(CameraType.FIRST_PERSON);
         wait = ticks + 25;
      });
   }

   private static void time(long t) {
      SCRIPT.add(mc -> server(s -> s.overworld().setDayTime(t)));
      SCRIPT.add(mc -> wait = ticks + 10);
   }

   private static Vec3 papiRow() {
      return new Vec3(17.5, 0.5, 75.5);
   }

   private static void approachView(String name, double distance, double angle) {
      Vec3 row = papiRow();
      double lens = row.y() - 0.03;
      double side = distance < 100.0 ? 10.0 : 0.0;
      look(new Vec3(side, lens + distance * Math.tan(Math.toRadians(angle)), 75.0 - distance), new Vec3(side, 0.0, 115.0));
      SCRIPT.add(
         mc -> {
            double el = Papi.elevation(
               17.5, lens + ground, 75.08, mc.player.getEyePosition().x, mc.player.getEyePosition().y, mc.player.getEyePosition().z
            );
            log(
               f(
                  "%s: %.2f deg above the lamps, %.1f white of 4 by the rule; %d lights drawn, night %.2f",
                  name,
                  Math.toDegrees(el),
                  Papi.whites(el),
                  AirfieldLights.drawn,
                  AirfieldLights.lastNight
               )
            );
            capture(name, mc);
         }
      );
   }

   private static Map<Class<?>, Function<Entity, Object>> localInputs() {
      try {
         Field field = VehicleWorld.class.getDeclaredField("LOCAL_INPUT");
         field.setAccessible(true);
         return (Map<Class<?>, Function<Entity, Object>>)field.get(null);
      } catch (ReflectiveOperationException var1) {
         throw new IllegalStateException(var1);
      }
   }

   private static void autopilot(boolean on) {
      Map<Class<?>, Function<Entity, Object>> inputs = localInputs();
      if (on) {
         if (su25Keys == null) {
            su25Keys = inputs.get(Su25Entity.class);
            f16Keys = inputs.get(F16Entity.class);
         }

         inputs.put(Su25Entity.class, e -> controls((AircraftEntity)e));
         inputs.put(F16Entity.class, e -> controls((AircraftEntity)e));
      } else if (su25Keys != null) {
         inputs.put(Su25Entity.class, su25Keys);
         inputs.put(F16Entity.class, f16Keys);
      }
   }

   private static void setStatic(Class<?> type, String name, Object value) {
      try {
         Field field = type.getDeclaredField(name);
         field.setAccessible(true);
         field.set(null, value);
      } catch (ReflectiveOperationException var4) {
         throw new IllegalStateException(var4);
      }
   }

   private static Object controls(AircraftEntity e) {
      boolean f16 = e instanceof F16Entity;
      BodyState s = f16
         ? ((F16Entity)e).assembly().owner().physics().state(((F16Entity)e).assembly().fuselage())
         : ((Su25Entity)e).assembly().owner().physics().state(((Su25Entity)e).assembly().fuselage());
      Quat q = s.rotation();
      Vec3 fwd = q.rotate(Vec3.Z);
      Vec3 left = q.rotate(new Vec3(1.0, 0.0, 0.0));
      Vec3 v = s.linearVelocity();
      Vec3 w = s.angularVelocity();
      double k = f16 ? 4.0 : 4.0;
      double dt = 0.05;
      double phi = Math.asin(Math.max(-1.0, Math.min(1.0, left.y())));
      double gamma = Math.atan2(v.y(), Math.hypot(v.x(), v.z()));
      double thetaDot = -w.dot(left);
      double phiDot = w.dot(fwd);
      double height = s.position().y() - ground - 1.25;
      double z = s.position().z();
      double x = s.position().x();
      double ias = v.length() * k;
      double ref = f16
         ? LandingGrade.F16.reference(e instanceof F16Entity a ? a.assembly().aircraft().totalMass() : 12000.0)
         : LandingGrade.SU25.reference(((Su25Entity)e).mass());
      double pitch = 0.0;
      double roll = 0.0;
      double throttle = 0.0;
      double brakes = 0.0;
      switch (mode) {
         case APPROACH:
            double want = (75.0 - z) * Math.tan(Papi.SLOPE);
            double gd = -Papi.SLOPE + Math.max(-0.05, Math.min(0.1, 0.04 * (want - height)));
            if (height < 4.0) {
               gd = Math.max(gd, -Math.atan2(0.5 + 0.08 * height, Math.hypot(v.x(), v.z())));
            }

            double track = Math.atan2(v.x(), v.z());
            if (f16) {
               double qWant = Math.max(-0.12, Math.min(0.12, 0.6 * (gd - gamma)));
               pitch = qWant / Math.toRadians(12.0) + 0.5 * (qWant - thetaDot);
               double trackWant = Math.max(-0.1, Math.min(0.1, -0.025 * x));
               double phiWant = Math.max(-0.2, Math.min(0.2, -1.5 * (trackWant - track)));
               roll = 1.2 * (phiWant - phi) - 0.3 * phiDot;
            } else {
               double qWant = Math.max(-0.3, Math.min(0.3, 0.9 * (gd - gamma)));
               double err = qWant - thetaDot;
               pitchI = Math.max(-0.8, Math.min(0.8, pitchI + 1.2 * err * dt));
               pitch = pitchI + 0.8 * err;
               double trackWant = Math.max(-0.15, Math.min(0.15, -0.04 * x));
               double phiWant = Math.max(-0.25, Math.min(0.25, -2.5 * (trackWant - track)));
               roll = 1.4 * (phiWant - phi) - 0.35 * phiDot;
            }

            double speedErr = ref * (f16 ? 1.06 : 1.03) - ias;
            throttleI = Math.max(-0.2, Math.min(0.2, throttleI + 0.02 * speedErr * dt));
            throttle = (f16 ? 0.6 : 0.55) + 0.06 * speedErr + throttleI;
            break;
         case ROLLOUT:
            brakes = 1.0;
            pitch = -0.1;
            break;
         case TAXI:
            throttle = taxiThrottle;
            roll = 0.0;
            break;
         case PARK:
            brakes = 1.0;
      }

      pitch = clamp(pitch, -1.0, 1.0);
      roll = clamp(roll, -1.0, 1.0);
      throttle = clamp(throttle, 0.0, 1.0);
      if (mode == AirfieldSmoke.Mode.APPROACH && ++calls % 20 == 0) {
         log(
            f(
               "%s final: z %.0f, height %.1f (path %.1f), gamma %.2f deg, IAS %.0f km/h (ref %.0f), x %.1f, stick %.2f, throttle %.2f",
               f16 ? "f16" : "su25",
               z,
               height,
               (75.0 - z) * Math.tan(Papi.SLOPE),
               Math.toDegrees(gamma),
               ias * 3.6,
               ref * 3.6,
               x,
               pitch,
               throttle
            )
         );
      }

      if (mode == AirfieldSmoke.Mode.PARK && ++calls % 100 == 0) {
         log(f("%s parked: fuselage origin %.2f m over the runway", f16 ? "f16" : "su25", s.position().y() - ground));
      }

      if (f16) {
         setStatic(F16Client.class, "throttle", (float)throttle);
         return new F16Controls(pitch, roll, 0.0, throttle, 0.0, true, 0.0, true, brakes, mode != AirfieldSmoke.Mode.APPROACH, 0.0, 0.0, false);
      } else {
         setStatic(Su25Client.class, "throttle", (float)throttle);
         setStatic(Su25Client.class, "flapStop", 2);
         return new Su25Controls(pitch, roll, 0.0, throttle, throttle, true, 1.0, false, true, brakes, 0.0);
      }
   }

   private static double clamp(double v, double lo, double hi) {
      return Math.max(lo, Math.min(hi, v));
   }

   private static double originHeight(AircraftEntity e) {
      BodyState s = e instanceof F16Entity a
         ? a.assembly().owner().physics().state(a.assembly().fuselage())
         : ((Su25Entity)e).assembly().owner().physics().state(((Su25Entity)e).assembly().fuselage());
      return s.position().y() - ground;
   }

   private static void approach(boolean f16, int distance) {
      SCRIPT.add(mc -> {
         mode = AirfieldSmoke.Mode.APPROACH;
         throttleI = 0.0;
         pitchI = 0.0;
         autopilot(true);
         server(s -> {
            ServerLevel level = s.overworld();
            ServerPlayer p = s.getPlayerList().getPlayer(mc.player.getUUID());
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            AircraftEntity e = AirfieldCommands.approach(level, 0.0, -20.0, 0.0, f16, distance);
            if (e == null) {
               throw new IllegalStateException("no approach spawn");
            } else {
               aircraft = e.getUUID();
               p.connection.teleport(e.getX() + 6.0, e.getY() + 3.0, e.getZ() - 10.0, 0.0F, 0.0F);
            }
         });
      });
      SCRIPT.add(mc -> wait = ticks + 20);
      SCRIPT.add(mc -> server(s -> {
         AircraftEntity e = (AircraftEntity)s.overworld().getEntity(aircraft);
         ServerPlayer p = s.getPlayerList().getPlayer(mc.player.getUUID());
         p.getAbilities().flying = false;
         p.onUpdateAbilities();
         p.teleportTo(e.getX(), e.getY() + 3.0, e.getZ());
         if (!e.mount(p)) {
            throw new IllegalStateException("mount failed");
         } else {
            log(f("on the final: z %.1f, %.1f m up", e.getZ(), e.getY() - ground));
         }
      }));
      SCRIPT.add(mc -> {
         mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         wait = ticks + 20;
      });
   }

   private static void landing(String name) {
      int[] given = new int[]{0};
      int[] start = new int[]{0};
      boolean[] touched = new boolean[]{false};
      SCRIPT.add(mc -> {
         given[0] = AircraftAirfield.GIVEN.size();
         start[0] = ticks;
      });
      SCRIPT.add(mc -> {
         AircraftEntity e = live();
         if (e != null && e.getZ() > -60.0) {
            capture(name + "-final", mc);
         } else if (ticks - start[0] > 1800) {
            throw new IllegalStateException(name + ": never reached the runway");
         } else {
            index--;
            wait = ticks + 2;
         }
      });
      SCRIPT.add(mc -> {
         AircraftEntity e = live();
         if (e == null || !e.standsOnWheels() && !(originHeight(e) < 1.55)) {
            if (ticks - start[0] > 3000) {
               throw new IllegalStateException(name + ": no touchdown");
            } else {
               index--;
               wait = ticks + 1;
            }
         } else {
            touched[0] = true;
            mode = AirfieldSmoke.Mode.ROLLOUT;
            log(f("%s: wheels on at z %.1f", name, e.getZ()));
            wait = ticks + 3;
         }
      });
      SCRIPT.add(mc -> capture(name + "-touchdown", mc));
      SCRIPT.add(mc -> {
         if (AircraftAirfield.GIVEN.size() > given[0]) {
            String g = AircraftAirfield.GIVEN.get(AircraftAirfield.GIVEN.size() - 1);
            log(name + " GRADE " + g);
            mc.options.hideGui = false;
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            wait = ticks + 10;
         } else if (ticks - start[0] > 4000) {
            throw new IllegalStateException(name + ": no grade given");
         } else {
            index--;
            wait = ticks + 2;
         }
      });
      SCRIPT.add(mc -> {
         capture(name + "-grade-chat", mc);
         mc.options.hideGui = true;
      });
   }

   private static void rain(boolean on) {
      SCRIPT.add(mc -> server(s -> s.overworld().setWeatherParameters(on ? 0 : 6000, on ? 6000 : 0, on, false)));
      SCRIPT.add(mc -> wait = ticks + 20);
   }

   private static void build() {
      look(new Vec3(-13.5, 3.2, 34.5), new Vec3(-20.0, 3.4, 40.5));
      SCRIPT.add(mc -> {
         WindsockBlockEntity.forcedKnots = 0.0;
         wait = ticks + 60;
      });
      SCRIPT.add(mc -> capture("windsock-calm", mc));
      SCRIPT.add(mc -> {
         WindsockBlockEntity.forcedKnots = 8.0;
         WindsockBlockEntity.forcedDirection = Math.toRadians(-90.0);
         wait = ticks + 80;
      });
      SCRIPT.add(mc -> capture("windsock-8kt", mc));
      SCRIPT.add(mc -> {
         WindsockBlockEntity.forcedKnots = 15.0;
         wait = ticks + 80;
      });
      SCRIPT.add(mc -> capture("windsock-15kt", mc));
      SCRIPT.add(mc -> WindsockBlockEntity.forcedKnots = Double.NaN);
      look(new Vec3(10.0, 7.0, 65.0), new Vec3(17.5, 0.0, 75.5));
      SCRIPT.add(mc -> capture("papi-above", mc));
      look(new Vec3(-25.0, 3.0, -12.0), new Vec3(5.0, 0.0, 30.0));
      SCRIPT.add(mc -> capture("runway-threshold", mc));

      for (long t : new long[]{6000L, 18000L}) {
         String when = t == 6000L ? "day" : "night";
         time(t);
         approachView("papi-on-path-" + when, 250.0, 3.0);
         approachView("papi-above-path-" + when, 250.0, 4.2);
         approachView("papi-below-path-" + when, 250.0, 1.8);
         approachView("papi-on-path-near-" + when, 60.0, 3.0);
         approachView("papi-above-path-near-" + when, 60.0, 4.2);
         approachView("papi-below-path-near-" + when, 60.0, 1.8);
      }

      time(6000L);
      approach(false, 700);
      landing("su25");
      SCRIPT.add(mc -> {
         mode = AirfieldSmoke.Mode.PARK;
         wait = ticks + 40;
      });
      rain(true);
      SCRIPT.add(mc -> {
         mc.options.setCameraType(CameraType.FIRST_PERSON);
         CockpitRain.forcedRain = Double.NaN;
         wait = ticks + 240;
      });
      SCRIPT.add(
         mc -> {
            log(
               f(
                  "rain parked: %d streams on the glass (wetness %.2f, running %.2f m/s), sheltered %b",
                  CockpitRain.count(),
                  CockpitRain.wetness(),
                  CockpitRain.flowSpeed(),
                  CockpitWeather.sheltered()
               )
            );
            if (CockpitRain.count() == 0) {
               throw new IllegalStateException("no rain on the Su-25's glass");
            } else {
               capture("rain-su25-parked", mc);
            }
         }
      );
      SCRIPT.add(mc -> {
         mode = AirfieldSmoke.Mode.TAXI;
         taxiThrottle = 0.75;
         wait = ticks + 80;
      });
      SCRIPT.add(
         mc -> {
            AircraftEntity e = live();
            log(
               f(
                  "rain rolling: %d streams, running %.2f m/s, ground speed %.1f m/s",
                  CockpitRain.count(),
                  CockpitRain.flowSpeed(),
                  e == null ? 0.0 : e.groundSpeed()
               )
            );
            capture("rain-su25-rolling", mc);
            mode = AirfieldSmoke.Mode.PARK;
         }
      );
      SCRIPT.add(mc -> {
         mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         wait = ticks + 5;
      });
      SCRIPT.add(mc -> capture("rain-su25-outside", mc));
      SCRIPT.add(mc -> server(s -> {
         ServerPlayer p = s.getPlayerList().getPlayer(mc.player.getUUID());
         p.stopRiding();
         Entity e = s.overworld().getEntity(aircraft);
         if (e != null) {
            e.discard();
         }
      }));
      SCRIPT.add(mc -> wait = ticks + 20);
      approach(true, 700);
      SCRIPT.add(mc -> {
         mc.options.setCameraType(CameraType.FIRST_PERSON);
         wait = ticks + 220;
      });
      SCRIPT.add(
         mc -> {
            log(
               f(
                  "rain in flight: %d streams, running %.2f m/s, canopy shut %b, sheltered %b",
                  CockpitRain.count(),
                  CockpitRain.flowSpeed(),
                  CockpitWeather.closed(live()),
                  CockpitWeather.sheltered()
               )
            );
            capture("rain-f16-flight", mc);
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         }
      );
      landing("f16");
      rain(false);
      SCRIPT.add(
         mc -> {
            mode = AirfieldSmoke.Mode.PARK;
            autopilot(false);
            finish(
               "PASS: windsock calm/8/15 kt, PAPI above, on, over and under the path by day and night, Su-25 and F-16 graded landings, rain on the canopy parked, rolling and in flight",
               mc
            );
         }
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
               throw new IllegalStateException("airfield smoke timeout step " + index);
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
                  "IVF airfield", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
               );
               mc.createWorldOpenFlows()
                  .createFreshLevel(
                     "ivf-airfield-" + System.currentTimeMillis(),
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
               mc.options.hideGui = true;
               stage = 2;
               since = ticks;
            } else if (stage == 2 && action.isDone() && ticks - since > 60) {
               stage = 3;
               log(f("runway built, ground y %d, %d sites known here", ground, AirfieldSites.Known.SITES.size()));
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

      try {
         autopilot(false);
      } catch (RuntimeException var3) {
      }

      try {
         Files.createDirectories(output());
         if (result.startsWith("FAIL")) {
            capture("failure", mc);
         }

         LOG.add(result);
         Files.writeString(output().resolve("result.txt"), String.join("\n", LOG) + "\n");
      } catch (Exception var4) {
         throw new RuntimeException(var4);
      }

      System.out.println("IVF AIRFIELD SMOKE " + result);
      mc.stop();
   }

   private static enum Mode {
      APPROACH,
      ROLLOUT,
      TAXI,
      PARK;
   }
}
