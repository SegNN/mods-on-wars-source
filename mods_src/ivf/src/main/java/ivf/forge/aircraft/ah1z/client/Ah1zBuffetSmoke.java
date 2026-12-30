package ivf.forge.aircraft.ah1z.client;

import com.mojang.blaze3d.platform.NativeImage;
import ivf.aircraft.helictl.HelicopterInstruments;
import ivf.aircraft.helictl.HelicopterVibration;
import ivf.forge.aircraft.ah1z.Ah1zEntity;
import ivf.forge.aircraft.helictl.client.HelicopterClient;
import ivf.forge.client.IvfClientEvents;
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
import net.minecraft.client.KeyMapping;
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
public final class Ah1zBuffetSmoke {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.ah1zBuffetSmoke");
   private static final double KT = 0.514444;
   private static int stage;
   private static int ticks;
   private static int since;
   private static UUID aircraft;
   private static boolean done;
   private static CompletableFuture<Void> action;
   private static final List<String> LOG = new ArrayList<>();
   private static double groundLevel = -1.0;
   private static double hoverLevel = -1.0;
   private static double transitionPeak;
   private static double cruiseLowest = 2.0;
   private static double fastest;
   private static double fastLevel;
   private static double peakAngle;
   private static double peakStall;
   private static double peakTip;
   private static int transitionTicks;
   private static int cruiseTicks;

   private Ah1zBuffetSmoke() {
   }

   private static Path output() {
      return Path.of(System.getProperty("ivf.trackedReport")).resolve("ah1z-buffet");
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

   private static void note(String line) {
      LOG.add(line);
      System.out.println("IVF AH1Z BUFFET " + line);
   }

   private static void check(boolean condition, String why) {
      if (!condition) {
         throw new IllegalStateException(why);
      }
   }

   private static void next() {
      stage++;
      since = ticks;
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

   private static void sample() {
      Ah1zEntity e = live();
      HelicopterInstruments i = e == null ? null : HelicopterClient.instruments(e);
      if (i != null) {
         double kt = i.indicatedAirspeed() / 0.514444;
         double level = Ah1zBuffetClient.level();
         double parts = Ah1zBuffetClient.asked();
         HelicopterVibration.Angles a = Ah1zBuffetClient.last();
         double angle = Math.max(Math.abs(a.pitch()), Math.max(Math.abs(a.yaw()), Math.abs(a.roll())));
         peakAngle = Math.max(peakAngle, angle);
         peakStall = Math.max(peakStall, (double)i.rotorStall());
         peakTip = Math.max(peakTip, (double)i.tipMach());
         if (stage >= 7 && !i.onGround()) {
            if (kt >= 10.0 && kt <= 40.0) {
               transitionTicks++;
               transitionPeak = Math.max(transitionPeak, level);
            }

            if (kt >= 55.0 && kt <= 100.0) {
               cruiseTicks++;
               cruiseLowest = Math.min(cruiseLowest, level);
            }

            if (kt > fastest) {
               fastest = kt;
               fastLevel = level;
            }
         }

         if (ticks % 20 == 0) {
            note(
               String.format(
                  Locale.ROOT,
                  "%5.0f kt  Nr %3.0f%%  stalled %.3f  tip M %.3f  vortex %.2f  asked %.2f  felt %.2f  view +%.2f/%.2f/%.2f deg  %s",
                  kt,
                  i.rotorRpm(),
                  i.rotorStall(),
                  i.tipMach(),
                  i.vortexRing(),
                  parts,
                  level,
                  a.pitch(),
                  a.yaw(),
                  a.roll(),
                  i.onGround() ? "on the ground" : "airborne"
               )
            );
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
         Ah1zTssClient.view(false);

         try {
            if (action != null && action.isCompletedExceptionally()) {
               action.join();
            }

            if (ticks > 5000) {
               throw new IllegalStateException("AH-1Z buffet smoke timeout at stage " + stage);
            }

            int t = ticks - since;
            if (stage >= 4) {
               sample();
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
                     GameRules rules = new GameRules();
                     ((BooleanValue)rules.getRule(GameRules.RULE_DOMOBSPAWNING)).set(false, null);
                     ((BooleanValue)rules.getRule(GameRules.RULE_DAYLIGHT)).set(false, null);
                     LevelSettings settings = new LevelSettings(
                        "IVF AH-1Z buffet", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
                     );
                     mc.createWorldOpenFlows()
                        .createFreshLevel(
                           "ivf-ah1z-buffet-" + System.currentTimeMillis(),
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
                     mc.options.hideGui = true;
                     mc.options.setCameraType(CameraType.FIRST_PERSON);
                     Ah1zClient.inspect = null;
                     press(mc, "engine_1");
                     next();
                  }
                  break;
               case 4:
                  if (t == 100) {
                     HelicopterInstruments i = HelicopterClient.instruments(live());
                     check(i != null && i.rotorRpm() > 95.0F, "the rotor is not up");
                     check(i.onGround(), "not on the ground");
                     groundLevel = Ah1zBuffetClient.level();
                     note(String.format(Locale.ROOT, "on the ground, rotor %.0f%%: felt %.3f (tip M %.3f)", i.rotorRpm(), groundLevel, i.tipMach()));
                     check(
                        groundLevel == 0.0 && Ah1zBuffetClient.asked() == 0.0,
                        "the warming-up rotor on the skids shakes: felt " + groundLevel + ", asked " + Ah1zBuffetClient.asked()
                     );
                     check(i.tipMach() > 0.6 && i.tipMach() < 0.8, "the rotor's tip Mach does not arrive: " + i.tipMach());
                     capture("buffet-ah1z-1-ground", mc);
                     hold(mc, "collective_up", true);
                     next();
                  }
                  break;
               case 5:
                  if (t == 60) {
                     hold(mc, "collective_up", false);
                     next();
                  }
                  break;
               case 6:
                  if (t == 100) {
                     HelicopterInstruments i = HelicopterClient.instruments(live());
                     check(!i.onGround(), "not airborne");
                     hoverLevel = Ah1zBuffetClient.level();
                     note(String.format(Locale.ROOT, "hover: %.0f kt, felt %.3f", i.indicatedAirspeed() / 0.514444, hoverLevel));
                     check(hoverLevel < 0.15, "the hover shakes: " + hoverLevel);
                     mc.player.turn(0.0, -300.0);
                     next();
                  }
                  break;
               case 7:
                  if (t == 240) {
                     mc.player.turn(0.0, -300.0);
                     capture("buffet-ah1z-2-transition-done", mc);
                     next();
                  }
                  break;
               case 8:
                  if (t == 400) {
                     HelicopterInstruments i = HelicopterClient.instruments(live());
                     note(
                        String.format(
                           Locale.ROOT, "at the end: %.0f kt, stalled %.3f, tip M %.3f", i.indicatedAirspeed() / 0.514444, i.rotorStall(), i.tipMach()
                        )
                     );
                     capture("buffet-ah1z-3-fast", mc);
                     next();
                  }
                  break;
               case 9:
                  note(
                     String.format(
                        Locale.ROOT,
                        "transition (10..40 kt): %d ticks, felt %.2f at most; cruise (55..100 kt): %d ticks, %.3f at least; fastest %.0f kt, felt %.2f; peak view +-%.2f deg, stalled %.3f, tip M %.3f",
                        transitionTicks,
                        transitionPeak,
                        cruiseTicks,
                        cruiseLowest,
                        fastest,
                        fastLevel,
                        peakAngle,
                        peakStall,
                        peakTip
                     )
                  );
                  check(transitionTicks >= 10, "the climb through the transition was too fast to read: " + transitionTicks);
                  check(transitionPeak > 0.25, "no hump in the transition: " + transitionPeak);
                  check(cruiseTicks < 10 || cruiseLowest < 0.2, "the cruise is not smooth: " + cruiseLowest);
                  check(peakAngle > 0.12, "the view hardly moved: " + peakAngle);
                  check(fastest > 60.0, "never got up to speed: " + fastest);
                  finish(
                     "PASS: AH-1Z cabin shake: ground "
                        + String.format(Locale.ROOT, "%.2f", groundLevel)
                        + ", hover "
                        + String.format(Locale.ROOT, "%.2f", hoverLevel)
                        + ", transition peak "
                        + String.format(Locale.ROOT, "%.2f", transitionPeak)
                        + ", "
                        + String.format(Locale.ROOT, "%.0f", fastest)
                        + " kt: "
                        + String.format(Locale.ROOT, "%.2f", fastLevel),
                     mc
                  );
            }
         } catch (Throwable var5) {
            var5.printStackTrace();
            finish("FAIL: " + var5 + " stage=" + stage, mc);
         }
      }
   }

   private static void finish(String result, Minecraft mc) {
      done = true;
      Ah1zClient.inspect = null;

      try {
         Files.createDirectories(output());
         if (result.startsWith("FAIL")) {
            capture("buffet-ah1z-failure", mc);
         }

         LOG.add(result);
         Files.writeString(output().resolve("ah1z-buffet-result.txt"), String.join("\n", LOG) + "\n");
      } catch (Exception var3) {
         throw new RuntimeException(var3);
      }

      System.out.println("IVF AH1Z BUFFET " + result);
      mc.stop();
   }
}
