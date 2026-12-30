package ivf.forge.aircraft.client;

import com.mojang.blaze3d.platform.NativeImage;
import ivf.aircraft.stores.Loadout;
import ivf.aircraft.stores.StoreCatalog;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.frame.client.AircraftGForce;
import ivf.forge.aircraft.frame.client.CollimatorHud;
import ivf.forge.aircraft.frame.client.CollimatorZoom;
import ivf.forge.client.IvfClientEvents;
import ivf.forge.client.KeyTap;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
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
import net.minecraftforge.client.event.InputEvent.MouseScrollingEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class Su25CollimatorSmoke {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.su25CollimatorSmoke");
   private static final double FLIGHT_SPEED = 50.0;
   private static int stage;
   private static int ticks;
   private static int since;
   private static int index;
   private static int wait;
   private static UUID aircraft;
   private static boolean done;
   private static boolean flying;
   private static double wantPitch = 4.0;
   private static double wantBank;
   private static CompletableFuture<?> action;
   private static final List<Consumer<Minecraft>> SCRIPT = new ArrayList<>();
   private static final List<String> LOG = new ArrayList<>();
   private static int[] counts;
   private static double lastPitch = Double.NaN;
   private static double lastBank;
   private static double pitchCommand = 4.0;
   private static double bankCommand;

   private Su25CollimatorSmoke() {
   }

   private static Path output() {
      return Path.of(System.getProperty("ivf.trackedReport")).resolve("su25-cockpit");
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

   private static void log(String line) {
      LOG.add(line);
      System.out.println("IVF SU25 COLLIMATOR " + line);
   }

   private static void capture(String name, Minecraft mc) {
      try {
         Files.createDirectories(output());
         NativeImage image = Screenshot.takeScreenshot(mc.getMainRenderTarget());

         try {
            int green = 0;

            for (int y = 0; y < image.getHeight(); y++) {
               for (int x = 0; x < image.getWidth(); x++) {
                  int c = image.getPixelRGBA(x, y);
                  int r = c & 0xFF;
                  int g = c >> 8 & 0xFF;
                  int b = c >> 16 & 0xFF;
                  if (g > 215 && r < 175 && b < 185 && g - r > 60) {
                     green++;
                  }
               }
            }

            int[] n = CollimatorHud.lastCounts();
            log(
               String.format(
                  Locale.ROOT,
                  "%s: shown %s, segments %d (wholly off the glass %d), glyphs %d (cut by its edge %d), green pixels %d, zoom %.2f, mouse x%.2f, head %s",
                  name,
                  CollimatorHud.shown(live()),
                  n[0],
                  n[1],
                  n[2],
                  n[3],
                  green,
                  CollimatorZoom.amount(),
                  CollimatorZoom.sensitivity(),
                  Su25Client.headView()
               )
            );
            log("  " + CollimatorHud.debug());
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
   }

   private static void check(boolean ok, String what) {
      if (!ok) {
         throw new IllegalStateException(what);
      }
   }

   private static void build() {
      SCRIPT.add(mc -> {
         server(s -> {
            Su25Entity e = (Su25Entity)s.overworld().getEntity(aircraft);
            e.hang(3, Loadout.Slot.full(StoreCatalog.FAB_250));
            e.hang(6, Loadout.Slot.full(StoreCatalog.FAB_250));
         });
         wait = ticks + 10;
      });
      SCRIPT.add(mc -> {
         UUID uuid = mc.player.getUUID();
         server(s -> {
            Su25Entity e = (Su25Entity)s.overworld().getEntity(aircraft);
            if (!e.mount(s.getPlayerList().getPlayer(uuid))) {
               throw new IllegalStateException("mount");
            }
         });
         Su25Client.inspect = null;
         mc.options.setCameraType(CameraType.FIRST_PERSON);
         wait = ticks + 60;
      });
      SCRIPT.add(mc -> {
         KeyTap.tap(Su25Client.ENGINES);
         wait = ticks + 100;
      });
      SCRIPT.add(mc -> {
         capture("coll-1-seat", mc);
         check(CollimatorHud.shown(live()), "the picture is not on the glass");
         counts = CollimatorHud.lastCounts();
         check(counts[0] > 40 && counts[2] > 10, "too little drawn: " + Arrays.toString(counts));
         Su25Client.lookYaw = -20.0F;
         wait = ticks + 20;
      });
      SCRIPT.add(mc -> {
         capture("coll-2-head-left", mc);
         int[] left = CollimatorHud.lastCounts();
         Su25Client.lookYaw = 20.0F;
         wait = ticks + 20;
         log("head left: off the glass " + left[1] + " vs " + counts[1] + " ahead, glyphs cut " + left[3] + " vs " + counts[3]);
      });
      SCRIPT.add(mc -> {
         capture("coll-3-head-right", mc);
         int[] right = CollimatorHud.lastCounts();
         Su25Client.lookYaw = 0.0F;
         wait = ticks + 20;
         log("head right: off the glass " + right[1] + " vs " + counts[1] + " ahead, glyphs cut " + right[3] + " vs " + counts[3]);
      });
      SCRIPT.add(mc -> {
         CollimatorZoom.set(true);
         wait = ticks + 30;
      });
      SCRIPT.add(mc -> {
         check(CollimatorZoom.amount() > 0.99, "not leant in: " + CollimatorZoom.amount());
         check(CollimatorZoom.sensitivity() < 0.6, "the mouse is not slowed: " + CollimatorZoom.sensitivity());
         capture("coll-4-zoomed", mc);
         float before = mc.player.getYRot();
         mc.player.turn(100.0, 0.0);
         float turned = mc.player.getYRot() - before;
         double k = CollimatorZoom.sensitivity();
         log(String.format(Locale.ROOT, "zoomed: 100 mouse units turned the head %.2f deg (x%.2f of 15)", turned, k));
         check(Math.abs(turned - 15.0 * k) < 0.5, "mouse not scaled: " + turned);
         Su25Client.lookYaw = 40.0F;
         wait = ticks + 10;
      });
      SCRIPT.add(mc -> {
         log("zoomed, the head pushed 40 deg right: held at " + Su25Client.lookYaw);
         check(Su25Client.lookYaw < 12.0F, "the head is not held round the glass: " + Su25Client.lookYaw);
         Su25Client.lookYaw = 0.0F;
         wait = ticks + 10;
      });
      SCRIPT.add(mc -> {
         CollimatorZoom.set(false);
         wait = ticks + 30;
      });
      SCRIPT.add(mc -> {
         check(CollimatorZoom.amount() < 0.01, "not back: " + CollimatorZoom.amount());
         capture("coll-5-zoomed-out", mc);
         KeyMapping.set(CollimatorZoom.ZOOM.getKey(), true);
         wait = ticks + 12;
      });
      SCRIPT.add(mc -> {
         check(CollimatorZoom.zoomed(), "held key: not zoomed");
         KeyMapping.set(CollimatorZoom.ZOOM.getKey(), false);
         wait = ticks + 2;
      });
      SCRIPT.add(mc -> {
         check(!CollimatorZoom.zoomed(), "held key let go: still zoomed");
         KeyMapping.set(CollimatorZoom.ZOOM.getKey(), true);
         wait = ticks + 2;
      });
      SCRIPT.add(mc -> {
         KeyMapping.set(CollimatorZoom.ZOOM.getKey(), false);
         wait = ticks + 2;
      });
      SCRIPT.add(mc -> {
         check(CollimatorZoom.zoomed(), "a tap did not toggle the zoom on");
         KeyMapping.set(CollimatorZoom.ZOOM.getKey(), true);
         wait = ticks + 2;
      });
      SCRIPT.add(mc -> {
         KeyMapping.set(CollimatorZoom.ZOOM.getKey(), false);
         wait = ticks + 20;
      });
      SCRIPT.add(mc -> {
         check(!CollimatorZoom.zoomed(), "a second tap did not toggle the zoom off");
         log("zoom key: hold and tap work");

         for (int i = 0; i < 2; i++) {
            MouseScrollingEvent scroll = new MouseScrollingEvent(1.0, false, false, false, 640.0, 360.0);
            MinecraftForge.EVENT_BUS.post(scroll);
            check(scroll.isCanceled(), "the wheel's scroll was left to the hotbar");
         }

         check(Math.abs(CollimatorZoom.level() - 0.5) < 1.0E-9, "two notches: level " + CollimatorZoom.level());
         wait = ticks + 30;
      });
      SCRIPT.add(mc -> {
         capture("coll-5b-wheel-half", mc);
         check(Math.abs(CollimatorZoom.amount() - 0.5) < 0.02, "half way: " + CollimatorZoom.amount());
         MouseScrollingEvent scroll = new MouseScrollingEvent(-1.0, false, false, false, 640.0, 360.0);
         MinecraftForge.EVENT_BUS.post(scroll);
         check(Math.abs(CollimatorZoom.level() - 0.25) < 1.0E-9, "a notch out: level " + CollimatorZoom.level());
         log("wheel: two notches in, half way; one out, a quarter");
         CollimatorZoom.set(false);
         wait = ticks + 30;
      });
      SCRIPT.add(mc -> {
         mc.options.hideGui = false;
         mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         wait = ticks + 20;
      });
      SCRIPT.add(mc -> {
         check(!CollimatorHud.shown(live()), "the glass picture in third person");
         capture("coll-6-third-person", mc);
         mc.options.hideGui = true;
         mc.options.setCameraType(CameraType.FIRST_PERSON);
         server(s -> {
            ServerLevel level = s.overworld();
            int y = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 0, 40) - 1;

            for (int x = -30; x <= 30; x++) {
               for (int z = 14; z <= 90; z++) {
                  level.setBlockAndUpdate(new BlockPos(x, y, z), Blocks.COAL_BLOCK.defaultBlockState());
               }
            }
         });
         wait = ticks + 40;
      });
      SCRIPT.add(mc -> {
         capture("coll-6b-dark-ground", mc);
         CollimatorZoom.set(true);
         wait = ticks + 30;
      });
      SCRIPT.add(mc -> {
         capture("coll-6c-dark-ground-zoomed", mc);
         server(s -> s.overworld().setDayTime(18000L));
         wait = ticks + 20;
      });
      SCRIPT.add(mc -> {
         capture("coll-6d-night-zoomed", mc);
         server(s -> s.overworld().setDayTime(6000L));
         CollimatorZoom.set(false);
         wait = ticks + 30;
      });
      SCRIPT.add(mc -> {
         UUID uuid = mc.player.getUUID();
         server(s -> {
            ServerPlayer p = s.getPlayerList().getPlayer(uuid);
            Su25Entity e = Su25Entity.spawn(s.overworld(), p.getX() + 30.0, p.getY() + 300.0, p.getZ() - 60.0, 0.0F);
            if (e == null) {
               throw new IllegalStateException("Su-25 spawn failed");
            } else {
               aircraft = e.getUUID();
               e.hang(3, Loadout.Slot.full(StoreCatalog.FAB_250));
               e.hang(6, Loadout.Slot.full(StoreCatalog.FAB_250));
               if (!e.mount(p)) {
                  throw new IllegalStateException("mount");
               } else {
                  e.assembly().launchLevel(new Vec3(0.0, 0.0, 50.0));
               }
            }
         });
         flying = true;
         Su25Client.throttle = 1.0F;
         wait = ticks + 200;
      });
      SCRIPT.add(mc -> {
         capture("coll-7-flight-level", mc);
         check(CollimatorHud.shown(live()), "no picture in flight");
         CollimatorZoom.set(true);
         wait = ticks + 20;
      });
      SCRIPT.add(mc -> {
         capture("coll-8-flight-level-zoomed", mc);
         wantBank = 30.0;
         wait = ticks + 80;
      });
      SCRIPT.add(mc -> {
         capture("coll-9-flight-bank-zoomed", mc);
         wantBank = 0.0;
         wantPitch = 18.0;
         wait = ticks + 60;
      });
      until(() -> lastPitch > 12.0, 300);
      SCRIPT.add(mc -> {
         capture("coll-10-bright-sky-zoomed", mc);
         CollimatorZoom.set(false);
         wait = ticks + 20;
      });
      SCRIPT.add(mc -> {
         capture("coll-11-bright-sky", mc);
         wantPitch = 4.0;
         wait = ticks + 10;
      });
      SCRIPT.add(mc -> finish("PASS: Su-25 collimated HUD, " + CollimatorHud.drawn() + " frames drawn", mc));
   }

   private static void until(BooleanSupplier done, int most) {
      int[] start = new int[]{-1};
      SCRIPT.add(mc -> {
         if (start[0] < 0) {
            start[0] = ticks;
         }

         if (!done.getAsBoolean() && ticks - start[0] < most) {
            index--;
            wait = ticks + 1;
         }
      });
   }

   private static void autopilot(Minecraft mc) {
      Su25Client.throttle = 1.0F;
      Su25Client.gearDown = false;
      Su25Entity e = live();
      if (e != null && e.hasPassenger(mc.player)) {
         BodyState body = e.assembly().binding().renderFrame(1.0).snapshot().bodies().get(e.assembly().fuselage().id());
         if (body != null) {
            double pitch = Math.toDegrees(Math.asin(Math.max(-1.0, Math.min(1.0, body.rotation().rotate(Vec3.Z).y()))));
            double bank = Math.toDegrees(Math.asin(Math.max(-1.0, Math.min(1.0, body.rotation().rotate(Vec3.X).y()))));
            double pitchRate = Double.isNaN(lastPitch) ? 0.0 : (pitch - lastPitch) * 20.0;
            double bankRate = Double.isNaN(lastPitch) ? 0.0 : (bank - lastBank) * 20.0;
            lastPitch = pitch;
            lastBank = bank;
            double airSpeed = Math.max(1.0, body.linearVelocity().length() * 4.0);
            double gain = Math.min(1.0, Math.pow(200.0 / airSpeed, 2.0));
            pitchCommand = pitchCommand + Math.max(-0.1, Math.min(0.1, wantPitch - pitchCommand));
            bankCommand = bankCommand + Math.max(-0.5, Math.min(0.5, wantBank - bankCommand));
            double p = Math.max(-1.0, Math.min(1.0, gain * (0.05 * (pitchCommand - pitch) - 0.05 * pitchRate)));
            double r = Math.max(-1.0, Math.min(1.0, gain * (0.03 * (bankCommand - bank) - 0.02 * bankRate)));
            if (ticks % 20 == 0) {
               log(
                  String.format(
                     Locale.ROOT,
                     "flight: pitch %.1f bank %.1f up.y %.2f (want %.1f %.1f) y %.0f vy %.1f v %.1f stick %.2f %.2f g %.1f vision %.2f",
                     pitch,
                     bank,
                     body.rotation().rotate(Vec3.Y).y(),
                     pitchCommand,
                     bankCommand,
                     body.position().y(),
                     body.linearVelocity().y(),
                     body.linearVelocity().length(),
                     p,
                     r,
                     e.shown() == null ? 0.0F : e.shown().loadFactor(),
                     AircraftGForce.vision()
                  )
               );
            }

            Su25Client.stickPitch = (float)(p + 0.2 * Math.signum(p));
            Su25Client.stickRoll = (float)(r + 0.2 * Math.signum(r));
         }
      } else {
         lastPitch = Double.NaN;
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
            if (action != null && action.isCompletedExceptionally()) {
               action.join();
            }

            if (ticks > 6000) {
               throw new IllegalStateException("Su-25 collimator smoke timeout stage " + stage + " step " + index);
            }

            if (flying && stage == 3) {
               autopilot(mc);
            }

            if (stage == 0 && mc.getOverlay() == null && IvfClientEvents.shader() != null) {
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
                  "IVF Su-25 collimator", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
               );
               mc.createWorldOpenFlows()
                  .createFreshLevel(
                     "ivf-su25-collimator-" + System.currentTimeMillis(),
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
            } else if (stage == 2 && action.isDone() && ticks - since > 80 && live() != null) {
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

      try {
         Files.createDirectories(output());
         if (result.startsWith("FAIL")) {
            capture("coll-failure", mc);
         }

         LOG.add(result);
         Files.writeString(output().resolve("collimator-result.txt"), String.join("\n", LOG) + "\n");
      } catch (Exception var3) {
         throw new RuntimeException(var3);
      }

      System.out.println("IVF SU25 COLLIMATOR " + result);
      mc.stop();
   }
}
