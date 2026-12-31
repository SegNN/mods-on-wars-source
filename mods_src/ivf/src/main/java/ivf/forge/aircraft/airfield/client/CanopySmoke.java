package ivf.forge.aircraft.airfield.client;

import com.mojang.blaze3d.platform.NativeImage;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.ah1z.Ah1zEntity;
import ivf.forge.aircraft.f16.F16Entity;
import ivf.forge.aircraft.frame.AircraftEntity;
import ivf.forge.aircraft.mi8.Mi8Entity;
import ivf.forge.client.IvfClientEvents;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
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
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class CanopySmoke {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.canopySmoke");
   private static final Map<String, CanopySmoke.Spawn> TYPES = new LinkedHashMap<>();
   private static int stage;
   private static int ticks;
   private static int since;
   private static int index;
   private static int wait;
   private static boolean done;
   private static UUID aircraft;
   private static CompletableFuture<Void> action;
   private static final List<Consumer<Minecraft>> SCRIPT = new ArrayList<>();
   private static final List<String> LOG = new ArrayList<>();

   private CanopySmoke() {
   }

   private static Path output() {
      return Path.of(System.getProperty("ivf.trackedReport")).resolve("canopy");
   }

   private static void server(Consumer<MinecraftServer> job) {
      IntegratedServer s = Minecraft.getInstance().getSingleplayerServer();
      action = CompletableFuture.runAsync(() -> job.accept(s), s);
   }

   private static void log(String line) {
      LOG.add(line);
      System.out.println("IVF CANOPY SMOKE " + line);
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

      log(
         String.format(
            Locale.ROOT,
            "%s: glass %d, rain %d, snow %d, settled %d quads; %.0f fps",
            name,
            CockpitRain.glassQuads,
            CockpitRain.rainQuads,
            CockpitRain.snowQuads,
            CockpitRain.settledQuads,
            (double)mc.getFps()
         )
      );
   }

   private static AircraftEntity live() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null) {
         for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof AircraftEntity a && a.getUUID().equals(aircraft)) {
               return a;
            }
         }
      }

      return null;
   }

   private static void weather(double rain, double snow, double settled, double airspeed) {
      CockpitRain.forcedRain = rain;
      CockpitRain.forcedSnow = snow;
      CockpitRain.forcedSettled = settled;
      CockpitRain.forcedAirspeed = airspeed;
   }

   private static void sky(boolean rain) {
      SCRIPT.add(mc -> server(s -> s.overworld().setWeatherParameters(rain ? 0 : 6000, rain ? 6000 : 0, rain, false)));
   }

   private static void look(String name, int after, float yaw, float pitch, Runnable set) {
      SCRIPT.add(mc -> {
         set.run();
         mc.player.setYRot(yaw);
         mc.player.setXRot(pitch);
         mc.player.yRotO = yaw;
         mc.player.xRotO = pitch;
         wait = ticks + after;
      });
      SCRIPT.add(mc -> capture(name, mc));
   }

   private static void surfaceTest() {
      SCRIPT.add(mc -> {
         UUID id=mc.player.getUUID();
         server(s -> {
            ServerLevel level=s.overworld();
            int y=level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES,0,8);
            var f16=F16Entity.spawn(level,0,y,8,0);
            var truck=ivf.forge.vehicle.HumveeEntity.spawn(level,5,y+0.25,15,0);
            if(f16==null || truck==null || !f16.mount(s.getPlayerList().getPlayer(id)))
                throw new IllegalStateException("test vehicles");
            truck.setLightMode(ivf.humvee.light.LightMode.LOW);
            aircraft=truck.getUUID();
         });
         wait=ticks+64;
      });
      look("f16-closing",22,0,0,()->{});
      SCRIPT.add(mc->{wait=ticks+115;});
      look("f16-rain",12,0,0,()->{
         if(!(Minecraft.getInstance().player.getVehicle() instanceof AircraftEntity jet) || !CockpitWeather.closed(jet))
            throw new IllegalStateException("F-16 canopy must be closed before checking drainage");
         log("F-16 parked canopy shut");
      });
      look("f16-flow",19,0,0,()->{});
      look("f16-outside",30,34,25,()->Minecraft.getInstance().options.setCameraType(CameraType.THIRD_PERSON_BACK));
      SCRIPT.add(mc->{
         UUID id=mc.player.getUUID();
         server(s->{
            var p=s.getPlayerList().getPlayer(id);
            p.stopRiding();
            var truck=(ivf.forge.vehicle.HumveeEntity)s.overworld().getEntity(aircraft);
            if(!truck.mount(p,0))throw new IllegalStateException("driver");
         });
         wait=ticks+60;
      });
      look("driver-rain",35,0,0,()->Minecraft.getInstance().options.setCameraType(CameraType.FIRST_PERSON));
      SCRIPT.add(mc->{
         // Wait for a rendered upward stroke, including slower shader packs.
         float phase=WeatherPass.driverSweep;
         if(Math.abs(Math.cos(phase*2*Math.PI))>.38 && ticks-wait<48){index--;return;}
         log("driver wiper phase "+phase);
         capture("driver-sweep",mc);
      });
      look("truck-rain",40,-45,22,()->Minecraft.getInstance().options.setCameraType(CameraType.THIRD_PERSON_BACK));
      look("truck-snow",335,-45,22,()->{});
      look("driver-snow",30,0,0,()->Minecraft.getInstance().options.setCameraType(CameraType.FIRST_PERSON));
      SCRIPT.add(mc->{
         UUID id=mc.player.getUUID();
         server(s->{
            var p=s.getPlayerList().getPlayer(id);
            if(p==null)throw new IllegalStateException("no test player");
            p.stopRiding();
            int y=s.overworld().getHeight(Types.MOTION_BLOCKING_NO_LEAVES,0,8);
            p.teleportTo(s.overworld(),-8.0,y+6.0,-3.0,-35F,24F);
            p.getAbilities().flying=true;
            p.onUpdateAbilities();
            s.overworld().setDayTime(4700L);
         });
         wait=ticks+30;
      });
      look("shadows",42,-35,24,()->{});
      SCRIPT.add(mc->{
         if(WeatherPass.vertices<=0)throw new IllegalStateException("no surface pass");
         finish("PASS: vehicle weather draw submitted",mc);
      });
   }

   private static void build() {
      if(Boolean.getBoolean("ivf.weather.smoke")) { surfaceTest();return; }
      String only = System.getProperty("ivf.canopyOnly", "");

      for (Entry<String, CanopySmoke.Spawn> type : TYPES.entrySet()) {
         if (only.isEmpty() || List.of(only.split(",")).contains(type.getKey())) {
            String name = type.getKey();
            sky(false);
            SCRIPT.add(mc -> {
               weather(0.0, 0.0, 0.0, 0.0);
               mc.options.setCameraType(CameraType.FIRST_PERSON);
               UUID id = mc.player.getUUID();
               server(s -> {
                  ServerLevel level = s.overworld();
                  int y = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 0, 8);
                  AircraftEntity e = type.getValue().at(level, 0.0, y, 8.0);
                  if (e == null) {
                     throw new IllegalStateException(name + " did not spawn");
                  } else {
                     aircraft = e.getUUID();
                     if (!e.mount(s.getPlayerList().getPlayer(id))) {
                        throw new IllegalStateException(name + ": no seat");
                     }
                  }
               });
               wait = ticks + 200;
            });
            SCRIPT.add(
               mc -> {
                  AircraftEntity e = live();
                  if (e == null) {
                     throw new IllegalStateException(name + " is not here");
                  } else {
                     CockpitGlazing glass = CockpitGlazing.of(e);
                     if (glass == null) {
                        throw new IllegalStateException(name + ": no glazing");
                     } else {
                        log(
                           name
                              + ": "
                              + glass.panes.size()
                              + " panes, "
                              + glass.cells
                              + " texels, "
                              + glass.runs
                              + " runs, shut "
                              + CockpitWeather.closed(e)
                              + ", sheltered "
                              + CockpitWeather.sheltered()
                        );
                        if (glass.cells < 40) {
                           throw new IllegalStateException(name + ": hardly any glass found");
                        } else if (!CockpitWeather.closed(e)) {
                           throw new IllegalStateException(name + " did not shut");
                        }
                     }
                  }
               }
            );
            look(name + "-dry", 8, 0.0F, 0.0F, () -> {});
            look(name + "-dry-side", 8, 60.0F, 0.0F, () -> {});
            sky(true);
            look(name + "-rain-parked", 60, 0.0F, 0.0F, () -> weather(1.0, 0.0, 0.0, 0.0));
            look(name + "-rain-side", 10, 60.0F, 0.0F, () -> {});
            look(name + "-rain-flight", 40, 0.0F, 0.0F, () -> weather(1.0, 0.0, 0.0, name.length() > 3 && !name.equals("su25") ? 60.0 : 180.0));
            SCRIPT.add(mc -> {
               if (CockpitRain.rainQuads == 0) {
                  throw new IllegalStateException(name + ": no rain on the glass");
               } else {
                  mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                  wait = ticks + 5;
               }
            });
            SCRIPT.add(mc -> {
               capture(name + "-rain-outside", mc);
               mc.options.setCameraType(CameraType.FIRST_PERSON);
            });
            sky(false);
            SCRIPT.add(mc -> {
               CockpitRain.clear();
               weather(0.0, 1.0, 0.25, 0.0);
               wait = ticks + 60;
            });
            look(name + "-snow-some", 20, 0.0F, 0.0F, () -> {});
            look(name + "-snow-parked", 8, 0.0F, 0.0F, () -> weather(0.0, 1.0, 0.7, 0.0));
            SCRIPT.add(mc -> {
               if (CockpitRain.snowQuads != 0 && CockpitRain.settledQuads != 0) {
                  mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                  wait = ticks + 5;
               } else {
                  throw new IllegalStateException(name + ": no snow on the glass");
               }
            });
            SCRIPT.add(mc -> {
               capture(name + "-snow-outside", mc);
               mc.options.setCameraType(CameraType.FIRST_PERSON);
            });
            SCRIPT.add(mc -> {
               weather(0.0, 1.0, Double.NaN, 60.0);
               wait = ticks + 100;
            });
            SCRIPT.add(mc -> {
               capture(name + "-snow-flight", mc);
               if (CockpitRain.settled() > 0.0) {
                  throw new IllegalStateException(name + ": the airflow left snow on the glass: " + CockpitRain.settled());
               }
            });
            SCRIPT.add(mc -> server(s -> {
               s.getPlayerList().getPlayer(mc.player.getUUID()).stopRiding();
               Entity e = s.overworld().getEntity(aircraft);
               if (e != null) {
                  e.discard();
               }
            }));
            SCRIPT.add(mc -> wait = ticks + 20);
         }
      }

      SCRIPT.add(
         mc -> finish(
            "PASS: the glass of the F-16, and rain and snow on the glass of the F-16, the Su-25, the AH-1Z and the Mi-8, parked and in the airflow", mc
         )
      );
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent event) {
      if (ENABLED && !done && event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         ticks++;

         try {
            if (action != null && action.isCompletedExceptionally()) {
               action.join();
            }

            if (ticks > 7200) {
               throw new IllegalStateException("canopy smoke timeout step " + index);
            }

            if (stage == 0 && mc.getOverlay() == null && IvfClientEvents.shader() != null) {
               mc.options.renderDistance().set(6);
               mc.options.simulationDistance().set(5);
               mc.options.pauseOnLostFocus = false;
               mc.options.framerateLimit().set(260);
               mc.options.enableVsync().set(false);
               mc.getTutorial().setStep(TutorialSteps.NONE);
               GameRules rules = new GameRules();
               ((BooleanValue)rules.getRule(GameRules.RULE_DOMOBSPAWNING)).set(false, null);
               ((BooleanValue)rules.getRule(GameRules.RULE_DAYLIGHT)).set(false, null);
               ((BooleanValue)rules.getRule(GameRules.RULE_WEATHER_CYCLE)).set(false, null);
               LevelSettings settings = new LevelSettings(
                  "IVF canopy", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
               );
               mc.createWorldOpenFlows()
                  .createFreshLevel(
                     "ivf-canopy-" + System.currentTimeMillis(),
                     settings,
                     new WorldOptions(675L, false, false),
                     r -> ((WorldPreset)r.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT)).createWorldDimensions()
                  );
               stage = 1;
               build();
            } else if (stage == 1 && mc.player != null && mc.hasSingleplayerServer()) {
               server(s -> s.overworld().setDayTime(4000L));
               mc.options.hideGui = true;
               stage = 2;
               since = ticks;
            } else if (stage == 2 && ticks - since > 60) {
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

      System.out.println("IVF CANOPY SMOKE " + result);
      mc.stop();
   }

   static {
      TYPES.put("f16", (l, x, y, z) -> F16Entity.spawn(l, x, y, z, 0.0F));
      TYPES.put("su25", (l, x, y, z) -> Su25Entity.spawn(l, x, y, z, 0.0F));
      TYPES.put("ah1z", (l, x, y, z) -> Ah1zEntity.spawn(l, x, y, z, 0.0F));
      TYPES.put("mi8", (l, x, y, z) -> Mi8Entity.spawn(l, x, y, z, 0.0F));
   }

   private interface Spawn {
      AircraftEntity at(ServerLevel var1, double var2, double var4, double var6);
   }
}
