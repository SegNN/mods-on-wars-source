package ivf.forge.aircraft.ah1z.client;

import com.mojang.blaze3d.platform.NativeImage;
import ivf.aircraft.ah1z.Ah1zPart;
import ivf.aircraft.helictl.HelicopterAfcs;
import ivf.forge.aircraft.ah1z.Ah1zEntity;
import ivf.forge.aircraft.frame.client.AircraftScrapeEffects;
import ivf.forge.aircraft.frame.client.CollimatorZoom;
import ivf.forge.aircraft.helictl.HelicopterControlServer;
import ivf.forge.aircraft.helictl.client.HelicopterClient;
import ivf.forge.client.IvfClientEvents;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import ivf.physics.world.PhysicsWorld;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Function;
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
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class Ah1zFlightSmoke {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.ah1zFlightSmoke");
   private static int stage;
   private static int ticks;
   private static int since;
   private static UUID aircraft;
   private static boolean done;
   private static double parkedY;
   private static double height;
   private static double heading;
   private static double x;
   private static double z;
   private static double rotorMin = 2.0;
   private static double rotorMax;
   private static CompletableFuture<Void> action;
   private static final List<String> LOG = new ArrayList<>();
   private static long helmetFrames;
   private static double coastSpeed;
   private static double brakeSpeed;
   private static int greenOn;
   private static long scrapePackets;
   private static long scrapeParticles;
   private static int scrapePixels;

   private Ah1zFlightSmoke() {
   }

   private static Path output() {
      return Path.of(System.getProperty("ivf.trackedReport")).resolve("ah1z-mouse-hmd");
   }

   private static Ah1zEntity live() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null) {
         return null;
      } else {
         for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof Ah1zEntity s && s.getUUID().equals(aircraft)) {
               return s;
            }
         }

         return null;
      }
   }

   private static void server(Consumer<MinecraftServer> job) {
      IntegratedServer s = Minecraft.getInstance().getSingleplayerServer();
      action = CompletableFuture.runAsync(() -> job.accept(s), s);
   }

   private static <T> T read(Function<Ah1zEntity, T> what) {
      IntegratedServer s = Minecraft.getInstance().getSingleplayerServer();
      return CompletableFuture.<T>supplyAsync(() -> what.apply((Ah1zEntity)s.overworld().getEntity(aircraft)), s).join();
   }

   private static void note(String line) {
      LOG.add(line);
      System.out.println("IVF AH1Z MOUSE HMD " + line);
   }

   private static void check(boolean condition, String why) {
      if (!condition) {
         throw new IllegalStateException(why);
      }
   }

   private static int capture(String name, Minecraft mc) {
      int green = 0;

      try {
         Files.createDirectories(output());
         NativeImage image = Screenshot.takeScreenshot(mc.getMainRenderTarget());

         try {
            for (int y = 60; y < image.getHeight() - 160; y++) {
               for (int x = 200; x < image.getWidth() - 200; x++) {
                  int p = image.getPixelRGBA(x, y);
                  int r = p & 0xFF;
                  int g = p >>> 8 & 0xFF;
                  int b = p >>> 16 & 0xFF;
                  if (g > 180 && r > 65 && r < 170 && b < 170) {
                     green++;
                  }
               }
            }

            image.writeToFile(output().resolve(name + ".png"));
         } catch (Throwable var11) {
            if (image != null) {
               try {
                  image.close();
               } catch (Throwable var10) {
                  var11.addSuppressed(var10);
               }
            }

            throw var11;
         }

         if (image != null) {
            image.close();
         }
      } catch (IOException var12) {
         throw new RuntimeException(var12);
      }

      note("picture " + name + ".png, centre green " + green + " px, helmet frames " + Ah1zHelmetDisplay.frames());
      return green;
   }

   private static KeyMapping key(Minecraft mc, String name) {
      for (KeyMapping k : mc.options.keyMappings) {
         if (k.getName().equals("key.ivf_helicopter." + name)) {
            return k;
         }
      }

      throw new IllegalStateException("no key " + name);
   }

   private static void press(Minecraft mc, String name) {
      KeyMapping.click(key(mc, name).getKey());
   }

   private static void hold(Minecraft mc, String name, boolean down) {
      key(mc, name).setDown(down);
   }

   private static double[] state() {
      return read(
         e -> {
            HelicopterAfcs.Sensors s = e.assembly().flightModel().sensors();
            return new double[]{
               e.getX(),
               e.getY(),
               e.getZ(),
               s.velForward,
               s.velRight,
               s.velUp,
               s.heading,
               s.r,
               s.pitch,
               s.roll,
               e.assembly().flightModel().model().rotorSpeed(),
               e.wrecked() ? 1.0 : 0.0
            };
         }
      );
   }

   private static void snapshot(String name) {
      note(name + " " + Arrays.toString(state()));
      note(
         read(
            e -> "tail lost="
               + e.assembly().flightModel().model().tailRotorLost()
               + ", broken="
               + Arrays.stream(Ah1zPart.values()).filter(p -> e.assembly().airframe().broken(p)).toList()
               + ", controls="
               + HelicopterControlServer.state(e).pilot()
         )
      );
   }

   private static void helmet() {
      check(Ah1zHelmetDisplay.frames() > 0L, "helmet symbology missing in seat " + Ah1zClient.station());
      check(live().definition().collimator() == null, "invented glass still installed");
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void tick(ClientTickEvent event) {
      if (ENABLED && !done && event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         ticks++;
         Ah1zTssClient.view(false);

         try {
            if (action != null && action.isCompletedExceptionally()) {
               action.join();
            }

            if (ticks > 4000) {
               throw new IllegalStateException("AH-1Z arcade timeout at stage " + stage);
            }

            int t = ticks - since;
            if (stage >= 5 && live() != null) {
               double nr = state()[10];
               rotorMin = Math.min(rotorMin, nr);
               rotorMax = Math.max(rotorMax, nr);
            }

            switch (stage) {
               case 0:
                  if (mc.getOverlay() == null && IvfClientEvents.shader() != null) {
                     mc.options.renderDistance().set(6);
                     mc.options.simulationDistance().set(5);
                     mc.options.pauseOnLostFocus = false;
                     mc.options.framerateLimit().set(60);
                     mc.options.enableVsync().set(false);
                     mc.getTutorial().setStep(TutorialSteps.NONE);
                     mc.options.languageCode = "ru_ru";
                     mc.getLanguageManager().setSelected("ru_ru");
                     mc.reloadResourcePacks();
                     GameRules rules = new GameRules();
                     ((BooleanValue)rules.getRule(GameRules.RULE_DOMOBSPAWNING)).set(false, null);
                     ((BooleanValue)rules.getRule(GameRules.RULE_DAYLIGHT)).set(false, null);
                     LevelSettings settings = new LevelSettings(
                        "IVF AH-1Z arcade", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
                     );
                     mc.createWorldOpenFlows()
                        .createFreshLevel(
                           "ivf-ah1z-arcade-" + System.currentTimeMillis(),
                           settings,
                           new WorldOptions(675L, false, false),
                           r -> ((WorldPreset)r.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT)).createWorldDimensions()
                        );
                     next();
                  }
                  break;
               case 1:
                  if (mc.player != null && mc.hasSingleplayerServer()) {
                     server(s -> {
                        ServerLevel level = s.overworld();

                        for (int xx = -4; xx <= 4; xx++) {
                           for (int zz = -4; zz <= 4; zz++) {
                              level.getChunk(xx, zz);
                           }
                        }

                        int y = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 0, 8);
                        level.setDayTime(6000L);
                        Ah1zEntity vehicle = Ah1zEntity.spawn(level, 0.0, y, 8.0, 0.0F);
                        check(vehicle != null, "spawn");
                        aircraft = vehicle.getUUID();
                     });
                     next();
                  }
                  break;
               case 2:
                  if (action.isDone() && t > 80 && live() != null) {
                     UUID uuid = mc.player.getUUID();
                     server(s -> {
                        ServerPlayer p = s.getPlayerList().getPlayer(uuid);
                        p.getAbilities().flying = false;
                        p.onUpdateAbilities();
                        check(((Ah1zEntity)s.overworld().getEntity(aircraft)).mount(p, 0), "mount pilot");
                     });
                     next();
                  }
                  break;
               case 3:
                  if (action.isDone() && t > 60) {
                     check(HelicopterClient.active() == live() && HelicopterClient.input() != null, "pilot input");
                     if (Boolean.getBoolean("ivf.aircraftScrapeOnly")) {
                        prepareScrape(mc);
                        stage = 22;
                        since = ticks;
                     } else {
                        parkedY = state()[1];
                        mc.options.hideGui = false;
                        mc.options.setCameraType(CameraType.FIRST_PERSON);
                        Ah1zClient.inspect = null;
                        helmet();
                        capture("01-pilot-cold", mc);
                        press(mc, "engine_1");
                        next();
                     }
                  }
                  break;
               case 4:
                  if (t == 80) {
                     double[] a = state();
                     snapshot("parked, single key start");
                     check(HelicopterClient.input().engines() == 3, "one key must start both engines");
                     check(a[10] > 0.99, "rotor did not reach 100 percent in four seconds");
                     check(Math.abs(a[1] - parkedY) < 0.3, "lift or collapse on start");
                     check(a[11] == 0.0, "wrecked on start");
                     capture("02-pilot-ready", mc);
                     hold(mc, "collective_up", true);
                     next();
                  }
                  break;
               case 5:
                  if (t == 60) {
                     hold(mc, "collective_up", false);
                     height = state()[1];
                     snapshot("released climb");
                     check(height > parkedY + 8.0, "Space did not lift off");
                     next();
                  }
                  break;
               case 6:
                  if (t == 100) {
                     double[] a = state();
                     snapshot("neutral hover");
                     check(a[1] > height && a[1] < height + 7.0 && Math.abs(a[5]) < 0.02, "vertical damping unstable");
                     check(Math.hypot(a[3], a[4]) < 0.15, "uncommanded horizontal drift");
                     check(Math.abs(a[7]) < 0.01, "uncommanded yaw");
                     helmet();
                     check(Ah1zHelmetDisplay.hover(), "hover drift cue absent");
                     greenOn = capture("03-pilot-helmet", mc);
                     Ah1zHelmetDisplay.enabled(false);
                     next();
                  }
                  break;
               case 7:
                  if (t == 5) {
                     int off = capture("04-no-helmet-symbols", mc);
                     check(greenOn - off > 1000, "helmet symbols are not visible/readable: " + greenOn + " vs " + off);
                     Ah1zHelmetDisplay.enabled(true);
                     CollimatorZoom.ZOOM.setDown(true);
                     next();
                  }
                  break;
               case 8:
                  if (t == 2) {
                     CollimatorZoom.ZOOM.setDown(false);
                  }

                  if (t == 30) {
                     helmet();
                     check(CollimatorZoom.amount() > 0.95, "Z zoom");
                     capture("05-pilot-zoom", mc);
                     CollimatorZoom.ZOOM.setDown(true);
                  }

                  if (t == 32) {
                     CollimatorZoom.ZOOM.setDown(false);
                  }

                  if (t == 60) {
                     mc.player.turn(0.0, -300.0);
                     next();
                  }
                  break;
               case 9:
                  if (t == 160) {
                     double[] a = state();
                     snapshot("mouse pitch eight seconds");
                     check(a[3] > 12.0, "mouse did not accelerate through rotor tilt");
                     check(a[8] < -0.18, "mouse did not hold pitch");
                     check(!Ah1zHelmetDisplay.hover(), "flight-path cue did not replace hover drift");
                     capture("06-mouse-forward", mc);
                     mc.player.turn(0.0, 300.0);
                     next();
                  }
                  break;
               case 10:
                  if (t == 80) {
                     double[] a = state();
                     snapshot("level cyclic, four seconds coasting");
                     check(a[3] > 7.0, "neutral cyclic applied an automatic velocity brake");
                     check(Math.abs(a[8]) < 0.03, "counter mouse did not level pitch");
                     coastSpeed = a[3];
                     heading = a[6];
                     mc.player.turn(300.0, 0.0);
                     next();
                  }
                  break;
               case 11:
                  if (t == 60) {
                     snapshot("mouse banked turn");
                     check(state()[9] > 0.15, "mouse roll");
                     check(state()[7] > 0.04, "bank did not turn in forward flight");
                     check(Math.abs(Math.IEEEremainder(state()[6] - heading, Math.PI * 2)) > 0.1, "heading did not change in mouse turn");
                     capture("07-mouse-bank", mc);
                     mc.player.turn(-300.0, 0.0);
                     next();
                  }
                  break;
               case 12:
                  if (t == 40) {
                     brakeSpeed = state()[3];
                     mc.player.turn(0.0, 300.0);
                     next();
                  }
                  break;
               case 13:
                  if (t == 60) {
                     snapshot("mouse nose-up braking");
                     check(state()[3] < brakeSpeed - 4.0, "opposite rotor tilt did not brake");
                     press(mc, "trim_reset");
                     next();
                  }
                  break;
               case 14:
                  if (t == 80) {
                     snapshot("centered cyclic after manual brake");
                     check(Math.abs(state()[8]) < 0.03 && Math.abs(state()[9]) < 0.03, "cyclic reset");
                     hold(mc, "free_look", true);
                     mc.player.turn(600.0, 0.0);
                     helmetFrames = Ah1zHelmetDisplay.frames();
                     next();
                  }
                  break;
               case 15:
                  if (t == 30) {
                     check(Math.abs(Ah1zClient.headView().yaw()) > 60.0, "free look did not turn the head");
                     check(Ah1zHelmetDisplay.frames() > helmetFrames, "helmet data must follow the head");
                     int aside = capture("08-helmet-looking-aside", mc);
                     check(aside > 1000, "helmet data disappeared when looking aside");
                     hold(mc, "free_look", false);
                     next();
                  }
                  break;
               case 16:
                  if (t == 50) {
                     helmet();
                     mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                     helmetFrames = Ah1zHelmetDisplay.frames();
                     next();
                  }
                  break;
               case 17:
                  if (t == 30) {
                     check(Ah1zHelmetDisplay.frames() == helmetFrames, "helmet visible in F5");
                     capture("09-flight-external", mc);
                     mc.options.setCameraType(CameraType.FIRST_PERSON);
                     UUID uuid = mc.player.getUUID();
                     server(s -> {
                        ServerPlayer p = s.getPlayerList().getPlayer(uuid);
                        p.stopRiding();
                        check(((Ah1zEntity)s.overworld().getEntity(aircraft)).mount(p, 1), "mount gunner");
                     });
                     next();
                  }
                  break;
               case 18:
                  if (t == 60 && action.isDone()) {
                     helmet();
                     capture("10-gunner-helmet", mc);
                     server(s -> s.overworld().setDayTime(18000L));
                     next();
                  }
                  break;
               case 19:
                  if (t == 30 && action.isDone()) {
                     helmet();
                     capture("11-night-helmet", mc);
                     mc.options.guiScale().set(3);
                     mc.resizeDisplay();
                     next();
                  }
                  break;
               case 20:
                  if (t == 20) {
                     helmet();
                     capture("12-gui-scale-3", mc);
                     mc.options.hideGui = true;
                     helmetFrames = Ah1zHelmetDisplay.frames();
                     next();
                  }
                  break;
               case 21:
                  if (t == 10) {
                     check(Ah1zHelmetDisplay.frames() == helmetFrames, "helmet visible with hidden GUI");
                     capture("13-hidden-gui", mc);
                     mc.options.hideGui = false;
                     check(rotorMin > 0.99 && rotorMax < 1.01, "unstable rotor " + rotorMin + ".." + rotorMax);
                     if (Boolean.getBoolean("ivf.aircraftDamageSmoke")) {
                        prepareScrape(mc);
                        next();
                     } else {
                        finish(
                           "PASS: mouse pitch/roll, tilted rotor acceleration, momentum without auto brake (coast "
                              + coastSpeed
                              + " m/s), coordinated mouse turn, nose-up braking, hover/flight declutter, stroke symbology in both seats, off-axis FRL, zoom, F5, night, GUI scale 3, hidden GUI, stable rotor "
                              + rotorMin
                              + ".."
                              + rotorMax,
                           mc
                        );
                     }
                  }
                  break;
               case 22:
                  if (t == 50 && action.isDone()) {
                     UUID uuid = mc.player.getUUID();
                     server(s -> {
                        ServerPlayer p = s.getPlayerList().getPlayer(uuid);
                        check(((Ah1zEntity)s.overworld().getEntity(aircraft)).mount(p, 0), "scrape crew");
                     });
                     next();
                  }
                  break;
               case 23:
                  if (t == 30 && action.isDone()) {
                     Ah1zClient.inspect = new Vec3[]{new Vec3(9.0, 3.3, 9.0), new Vec3(0.0, 0.5, 0.0)};
                     scrapePackets = AircraftScrapeEffects.packets;
                     scrapeParticles = AircraftScrapeEffects.particles;
                     server(s -> {
                        Ah1zEntity e = (Ah1zEntity)s.overworld().getEntity(aircraft);
                        PhysicsWorld w = e.assembly().owner().physics();

                        for (BodyHandle b : e.assembly().bodies()) {
                           BodyState p = w.state(b);
                           w.restoreLoosePose(b, new BodyState(p.position(), p.rotation(), p.centerOfMass(), new Vec3(0.0, 0.0, 12.0), Vec3.ZERO, true));
                        }
                     });
                     next();
                  }
                  break;
               case 24:
                  if (t == 8 || t == 16 || t == 24) {
                     capture("14-metal-scrape-" + t, mc);
                     scrapePixels = Math.max(scrapePixels, warmPixels(mc));
                  }

                  if (t == 40 && action.isDone()) {
                     long received = AircraftScrapeEffects.packets - scrapePackets;
                     long made = AircraftScrapeEffects.particles - scrapeParticles;
                     note("scrape network packets " + received + ", OCP particles " + made + ", visible spark pixels " + scrapePixels);
                     check(received > 0L && made > 0L && scrapePixels > 3, "physical scrape must reach the renderer and be visible in the captured image");
                     check(read(e -> Arrays.stream(Ah1zPart.values()).noneMatch(p -> e.assembly().airframe().broken(p))), "scraping tore off a Viper part");
                     finish(
                        "PASS: "
                           + (
                              Boolean.getBoolean("ivf.aircraftScrapeOnly")
                                 ? "metal scrape acceptance"
                                 : "flight/landing, both seats, head turns, zoom, F5, night and metal scrape"
                           )
                           + ", no structural breakup, "
                           + received
                           + " server contact patches, "
                           + made
                           + " OCP particles, "
                           + scrapePixels
                           + " visible spark pixels",
                        mc
                     );
                  }
            }
         } catch (Throwable var7) {
            var7.printStackTrace();
            finish("FAIL: " + var7 + " stage=" + stage, mc);
         }
      }
   }

   private static int warmPixels(Minecraft mc) {
      NativeImage image = Screenshot.takeScreenshot(mc.getMainRenderTarget());

      int var11;
      try {
         int found = 0;

         for (int yy = (int)(image.getHeight() * 0.36); yy < image.getHeight() * 0.72; yy++) {
            for (int xx = 200; xx < image.getWidth() - 200; xx++) {
               int c = image.getPixelRGBA(xx, yy);
               int r = c & 0xFF;
               int g = c >>> 8 & 0xFF;
               int b = c >>> 16 & 0xFF;
               if (r > 100 && r - g > 12 && g - b > 10) {
                  found++;
               }
            }
         }

         var11 = found;
      } catch (Throwable var10) {
         if (image != null) {
            try {
               image.close();
            } catch (Throwable var9) {
               var10.addSuppressed(var9);
            }
         }

         throw var10;
      }

      if (image != null) {
         image.close();
      }

      return var11;
   }

   private static void prepareScrape(Minecraft mc) {
      mc.options.hideGui = false;
      mc.options.setCameraType(CameraType.FIRST_PERSON);
      UUID uuid = mc.player.getUUID();
      server(s -> {
         ServerLevel level = s.overworld();
         ServerPlayer p = s.getPlayerList().getPlayer(uuid);
         p.stopRiding();
         Entity old = level.getEntity(aircraft);
         if (old != null) {
            old.discard();
         }

         int y = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 0, 8);

         for (int xx = -18; xx <= 18; xx++) {
            for (int zz = -14; zz <= 36; zz++) {
               level.setBlock(new BlockPos(xx, y - 1, zz), Blocks.STONE.defaultBlockState(), 3);
            }
         }

         level.setDayTime(6000L);
         Ah1zEntity e = Ah1zEntity.spawn(level, 0.0, y, 8.0, 0.0F);
         aircraft = e.getUUID();
      });
   }

   private static void next() {
      stage++;
      since = ticks;
   }

   private static void finish(String result, Minecraft mc) {
      done = true;
      Ah1zClient.inspect = null;

      for (String k : new String[]{"collective_up", "collective_down", "cyclic_forward", "cyclic_right", "pedal_right", "free_look"}) {
         try {
            hold(mc, k, false);
         } catch (RuntimeException var7) {
         }
      }

      try {
         Files.createDirectories(output());
         if (result.startsWith("FAIL")) {
            capture("failure", mc);
         }

         LOG.add(result);
         Files.writeString(output().resolve("result.txt"), String.join("\n", LOG) + "\n");
      } catch (Exception var8) {
         throw new RuntimeException(var8);
      }

      System.out.println("IVF AH1Z MOUSE HMD SMOKE " + result);
      mc.stop();
   }
}
