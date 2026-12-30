package ivf.forge.aircraft.client;

import com.mojang.blaze3d.platform.NativeImage;
import ivf.aircraft.Su25Buffet;
import ivf.aircraft.stores.Loadout;
import ivf.aircraft.stores.StoreCatalog;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.weapons.client.AircraftWeaponsClient;
import ivf.forge.client.IvfClientEvents;
import ivf.forge.client.KeyTap;
import ivf.physics.ballistics.ArmorBallistics;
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
public final class Su25BuffetSmoke {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.su25BuffetSmoke");
   private static final double FLIGHT_SPEED = 60.0;
   private static int stage;
   private static int ticks;
   private static int since;
   private static int index;
   private static int wait;
   private static UUID aircraft;
   private static boolean done;
   private static boolean flying;
   private static double wantPitch = 0.0;
   private static CompletableFuture<?> action;
   private static final List<Consumer<Minecraft>> SCRIPT = new ArrayList<>();
   private static final List<String> LOG = new ArrayList<>();
   private static double peakLevel;
   private static double peakAngle;
   private static double peakKmh;
   private static double peakStall;
   private static double peakRecoil;
   private static double peakDamage;
   private static int shaken;
   private static int calm;
   private static double lastPitch = Double.NaN;
   private static double pitchCommand;
   private static double pitchStep = 0.1;
   private static double holdSpeed;
   private static double holdThrottle = 0.8;

   private Su25BuffetSmoke() {
   }

   private static Path output() {
      return Path.of(System.getProperty("ivf.trackedReport")).resolve("su25-buffet");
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
      System.out.println("IVF SU25 BUFFET " + line);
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

   private static void check(boolean ok, String what) {
      if (!ok) {
         throw new IllegalStateException(what);
      }
   }

   private static double kmh(Su25Entity e) {
      return e != null && e.shown() != null ? e.shown().indicatedAirspeed() * 3.6 : 0.0;
   }

   private static double heightOf(Su25Entity e) {
      BodyState root = e.assembly().binding().renderFrame(1.0).snapshot().bodies().get(e.assembly().fuselage().id());
      return root == null ? 0.0 : root.centerOfMass().y() - 63.0;
   }

   private static void row(Su25Entity e) {
      if (e != null && e.shown() != null) {
         double speed = kmh(e);
         double mach = Su25Buffet.mach(speed / 3.6, heightOf(e));
         double angle = Math.max(
            Math.abs(Su25BuffetClient.last().pitch()), Math.max(Math.abs(Su25BuffetClient.last().yaw()), Math.abs(Su25BuffetClient.last().roll()))
         );
         peakLevel = Math.max(peakLevel, Su25BuffetClient.level());
         peakAngle = Math.max(peakAngle, angle);
         peakStall = Math.max(peakStall, Su25BuffetClient.stallPart());
         peakRecoil = Math.max(peakRecoil, Su25BuffetClient.recoilLevel());
         peakDamage = Math.max(peakDamage, Su25BuffetClient.damagePart());
         if (Su25BuffetClient.level() > 0.3) {
            shaken++;
            peakKmh = Math.max(peakKmh, speed);
         }

         if (ticks % 20 == 0) {
            log(
               String.format(
                  Locale.ROOT,
                  "IAS %.0f km/h  M %.3f  g %.2f  asked %.2f  felt %.2f  view +%.2f/%.2f/%.2f deg (pitch/yaw/roll)  height %.0f m  alpha %.1f  parts mach %.2f stall %.2f damage %.2f recoil %.2f",
                  speed,
                  mach,
                  e.shown().loadFactor(),
                  Su25BuffetClient.target(),
                  Su25BuffetClient.level(),
                  Su25BuffetClient.last().pitch(),
                  Su25BuffetClient.last().yaw(),
                  Su25BuffetClient.last().roll(),
                  heightOf(e),
                  e.shown().angleOfAttack(),
                  Su25BuffetClient.machPart(),
                  Su25BuffetClient.stallPart(),
                  Su25BuffetClient.damagePart(),
                  Su25BuffetClient.recoilLevel()
               )
            );
         }
      }
   }

   private static void shoot(MinecraftServer s, UUID id, Vec3 from, Vec3 to, double points) {
      Su25Entity e = (Su25Entity)s.overworld().getEntity(id);
      BodyState root = e.assembly().owner().physics().state(e.assembly().fuselage());
      if (!e.damage()
         .shot(
            root.worldPoint(from),
            root.worldPoint(to),
            points,
            new ArmorBallistics.Projectile(0.064, 14.5, 520.0, 32.0, ArmorBallistics.Kind.KINETIC),
            520.0,
            s.overworld().damageSources().generic()
         )) {
         throw new IllegalStateException("the shot missed the aircraft");
      }
   }

   private static void autopilot(Minecraft mc) {
      Su25Entity e = live();
      if (holdSpeed > 0.0 && e != null && e.shown() != null) {
         holdThrottle = Math.max(0.0, Math.min(1.0, holdThrottle + 5.0E-4 * (holdSpeed - e.shown().indicatedAirspeed())));
      }

      Su25Client.throttle = holdSpeed > 0.0 ? (float)holdThrottle : 1.0F;
      Su25Client.gearDown = false;
      if (e != null && e.hasPassenger(mc.player)) {
         BodyState body = e.assembly().binding().renderFrame(1.0).snapshot().bodies().get(e.assembly().fuselage().id());
         if (body != null) {
            double pitch = Math.toDegrees(Math.asin(Math.max(-1.0, Math.min(1.0, body.rotation().rotate(Vec3.Z).y()))));
            double bank = Math.toDegrees(Math.asin(Math.max(-1.0, Math.min(1.0, body.rotation().rotate(Vec3.X).y()))));
            double pitchRate = Double.isNaN(lastPitch) ? 0.0 : (pitch - lastPitch) * 20.0;
            lastPitch = pitch;
            double airSpeed = Math.max(1.0, body.linearVelocity().length() * 4.0);
            double gain = Math.min(1.0, Math.pow(200.0 / airSpeed, 2.0));
            pitchCommand = pitchCommand + Math.max(-pitchStep, Math.min(pitchStep, wantPitch - pitchCommand));
            double p = Math.max(-1.0, Math.min(1.0, gain * (0.05 * (pitchCommand - pitch) - 0.05 * pitchRate)));
            double r = Math.max(-1.0, Math.min(1.0, gain * (0.03 * (0.0 - bank) - 0.0)));
            Su25Client.stickPitch = (float)(p + 0.2 * Math.signum(p));
            Su25Client.stickRoll = (float)(r + 0.2 * Math.signum(r));
         }
      } else {
         lastPitch = Double.NaN;
      }
   }

   private static void build() {
      SCRIPT.add(mc -> {
         UUID uuid = mc.player.getUUID();
         server(s -> {
            ServerLevel level = s.overworld();

            for (int x = -3; x <= 3; x++) {
               for (int z = -2; z <= 5; z++) {
                  level.getChunk(x, z);
               }
            }

            int y = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 0, 8);
            Su25Entity e = Su25Entity.spawn(level, 0.0, y, 8.0, 0.0F);
            if (e == null) {
               throw new IllegalStateException("Su-25 spawn failed");
            } else {
               aircraft = e.getUUID();
               if (!e.mount(s.getPlayerList().getPlayer(uuid))) {
                  throw new IllegalStateException("mount");
               }
            }
         });
         mc.options.setCameraType(CameraType.FIRST_PERSON);
         Su25Client.inspect = null;
         wait = ticks + 100;
      });
      SCRIPT.add(mc -> {
         KeyTap.tap(Su25Client.ENGINES);
         wait = ticks + 200;
      });
      int[] var10000 = new int[]{0};
      SCRIPT.add(
         mc -> {
            Su25Entity e = live();
            log(
               String.format(
                  Locale.ROOT,
                  "parked, engines running: %.0f km/h, alpha %.1f deg, stall part %.2f, damage %.2f, felt %.3f, view +%.3f deg",
                  kmh(e),
                  e.shown().angleOfAttack(),
                  Su25BuffetClient.stallPart(),
                  Su25BuffetClient.damagePart(),
                  Su25BuffetClient.level(),
                  Su25BuffetClient.last().pitch()
               )
            );
            check(
               Su25BuffetClient.level() == 0.0 && Su25BuffetClient.target() == 0.0,
               "the parked aircraft shakes: felt " + Su25BuffetClient.level() + ", asked " + Su25BuffetClient.target() + ", alpha " + e.shown().angleOfAttack()
            );
            wait = ticks + 1;
         }
      );
      SCRIPT.add(mc -> wait = ticks + 100);
      SCRIPT.add(mc -> {
         Su25Entity e = live();
         check(Su25BuffetClient.level() == 0.0, "the parked aircraft shakes later: " + Su25BuffetClient.level() + " alpha " + e.shown().angleOfAttack());
         server(s -> {
            Entity e2 = s.overworld().getEntity(aircraft);
            e2.ejectPassengers();
            e2.discard();
         });
         wait = ticks + 20;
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
                  e.assembly().launchLevel(new Vec3(0.0, 0.0, 60.0));
               }
            }
         });
         mc.options.setCameraType(CameraType.FIRST_PERSON);
         Su25Client.inspect = null;
         flying = true;
         holdSpeed = 238.88888888888889;
         holdThrottle = 0.8;
         wait = ticks + 100;
      });
      int[] calm0 = new int[]{-1};
      SCRIPT.add(mc -> {
         if (calm0[0] < 0) {
            calm0[0] = ticks;
         }

         if ((Su25BuffetClient.target() > 0.0 || Su25BuffetClient.level() > 0.02 || kmh(live()) < 700.0) && ticks - calm0[0] < 400) {
            index--;
            wait = ticks + 1;
         }
      });
      SCRIPT.add(
         mc -> {
            capture("buffet-1-level", mc);
            Su25Entity e = live();
            log(
               String.format(
                  Locale.ROOT,
                  "level flight: %.0f km/h, felt %.3f, view +%.3f deg, engines %s, throttle %.2f",
                  kmh(e),
                  Su25BuffetClient.level(),
                  Su25BuffetClient.last().pitch(),
                  e.shown().enginesOn(),
                  holdThrottle
               )
            );
            check(kmh(e) > 600.0, "not flying: " + kmh(e));
            check(
               Su25BuffetClient.target() == 0.0 && Su25BuffetClient.level() < 0.05 && Math.abs(Su25BuffetClient.last().pitch()) < 0.05,
               "shaking at " + kmh(e) + " km/h"
            );
            holdSpeed = 0.0;
            wantPitch = -12.0;
            wait = ticks + 1;
         }
      );
      int[] start = new int[]{-1};
      SCRIPT.add(mc -> {
         if (start[0] < 0) {
            start[0] = ticks;
         }

         Su25Entity e = live();
         if (Su25BuffetClient.level() < 0.8 && ticks - start[0] < 600 && kmh(e) < 1150.0) {
            index--;
            wait = ticks + 1;
         }
      });
      SCRIPT.add(
         mc -> {
            Su25Entity e = live();
            log(
               String.format(
                  Locale.ROOT,
                  "diving: %.0f km/h, felt %.2f, asked %.2f; peak so far %.2f at %.0f km/h, angle %.2f deg",
                  kmh(e),
                  Su25BuffetClient.level(),
                  Su25BuffetClient.target(),
                  peakLevel,
                  peakKmh,
                  peakAngle
               )
            );
            check(peakLevel > 0.5, "the dive did not shake: peak " + peakLevel + " at " + kmh(e) + " km/h");
            capture("buffet-2-dive-a", mc);
            wait = ticks;
         }
      );
      SCRIPT.add(mc -> {
         capture("buffet-2-dive-b", mc);
         wait = ticks;
      });
      SCRIPT.add(mc -> {
         capture("buffet-2-dive-c", mc);
         wait = ticks + 1;
      });
      SCRIPT.add(mc -> {
         mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         wait = ticks + 20;
      });
      SCRIPT.add(
         mc -> {
            check(
               Su25BuffetClient.last().pitch() == 0.0 && Su25BuffetClient.last().yaw() == 0.0 && Su25BuffetClient.last().roll() == 0.0,
               "the chase view shakes: " + Su25BuffetClient.last()
            );
            log("chase view: steady");
            capture("buffet-3-chase", mc);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            wantPitch = 8.0;
            wait = ticks + 1;
         }
      );
      int[] out = new int[]{-1};
      SCRIPT.add(mc -> {
         if (out[0] < 0) {
            out[0] = ticks;
         }

         Su25Entity e = live();
         if (kmh(e) > 900.0 && ticks - out[0] < 600) {
            index--;
            wait = ticks + 1;
         }
      });
      SCRIPT.add(mc -> {
         Su25Entity e = live();
         log(String.format(Locale.ROOT, "slowed to %.0f km/h: felt %.2f", kmh(e), Su25BuffetClient.level()));
         wait = ticks + 60;
      });
      SCRIPT.add(mc -> {
         Su25Entity e = live();
         log(String.format(Locale.ROOT, "then %.0f km/h: felt %.3f", kmh(e), Su25BuffetClient.level()));
         check(kmh(e) > 925.0 || Su25BuffetClient.level() < 0.3, "still shaking at " + kmh(e) + " km/h");
         check(shaken >= 10, "too few shaken ticks: " + shaken);
         check(peakAngle > 0.15, "the view hardly moved: " + peakAngle);
         wait = ticks + 1;
      });
      int[] up = new int[]{-1};
      SCRIPT.add(mc -> {
         wantPitch = 55.0;
         pitchStep = 0.5;
         up[0] = ticks;
         wait = ticks + 1;
      });
      SCRIPT.add(mc -> {
         if (Su25BuffetClient.stallPart() < 0.25 && ticks - up[0] < 1200) {
            index--;
            wait = ticks + 1;
         }
      });
      SCRIPT.add(
         mc -> {
            Su25Entity e = live();
            log(
               String.format(
                  Locale.ROOT,
                  "nose up: %.0f km/h, alpha %.1f deg, stall part %.2f, felt %.2f",
                  kmh(e),
                  e.shown().angleOfAttack(),
                  Su25BuffetClient.stallPart(),
                  Su25BuffetClient.level()
               )
            );
            check(peakStall > 0.2, "the stall did not shake: alpha " + e.shown().angleOfAttack());
            wantPitch = 0.0;
            pitchStep = 0.5;
            wait = ticks + 1;
         }
      );
      int[] muzzles = new int[]{0};
      SCRIPT.add(mc -> {
         muzzles[0] = AircraftWeaponsClient.muzzles();
         KeyMapping.set(Su25Client.GUN.getKey(), true);
         wait = ticks + 30;
      });
      SCRIPT.add(mc -> {
         KeyMapping.set(Su25Client.GUN.getKey(), false);
         int fired = AircraftWeaponsClient.muzzles() - muzzles[0];
         log(String.format(Locale.ROOT, "cannon: %d muzzle flashes drawn, recoil at most %.2f", fired, peakRecoil));
         check(fired > 0, "the cannon did not fire");
         check(peakRecoil >= 0.3, "the cannon's recoil was not felt: " + peakRecoil);
         wait = ticks + 20;
      });
      SCRIPT.add(mc -> {
         check(Su25BuffetClient.recoilLevel() < 0.02, "the recoil lingers: " + Su25BuffetClient.recoilLevel());

         for (int k = 0; k < 3; k++) {
            Su25BuffetClient.kick(aircraft, 0.12);
         }

         double kick = Su25BuffetClient.recoilLevel();
         log(String.format(Locale.ROOT, "three rockets: recoil %.2f", kick));
         check(kick > 0.3 && kick < 0.45, "three rockets' kick: " + kick);
         wait = ticks + 40;
      });
      SCRIPT.add(mc -> {
         check(Su25BuffetClient.recoilLevel() < 0.02, "the kick lingers: " + Su25BuffetClient.recoilLevel());
         wait = ticks + 1;
      });
      SCRIPT.add(mc -> {
         check(Arrays.equals(Su25BuffetClient.damage(0), new int[]{0, 0, 0}), "no flags");
         check(Arrays.equals(Su25BuffetClient.damage(4194304), new int[]{0, 1, 0}), "a burning nacelle");
         check(Arrays.equals(Su25BuffetClient.damage(33554432), new int[]{0, 1, 0}), "a smoking nacelle");
         check(Arrays.equals(Su25BuffetClient.damage(29360128), new int[]{0, 2, 0}), "two on fire, one smoking too");
         check(Arrays.equals(Su25BuffetClient.damage(163841), new int[]{1, 0, 2}), "an engine out and two panels lost");
         log("damage flags read as expected");
      });
      SCRIPT.add(mc -> server(s -> {
         shoot(s, aircraft, new Vec3(1.15, 1.1, 6.0), new Vec3(1.15, 1.1, 0.0), 40.0);
         shoot(s, aircraft, new Vec3(1.15, 1.1, 6.0), new Vec3(1.15, 1.1, 0.0), 40.0);
      }));
      SCRIPT.add(mc -> wait = ticks + 60);
      SCRIPT.add(
         mc -> {
            Su25Entity e = live();
            int[] d = Su25BuffetClient.damage(e.damageFlags());
            log(
               String.format(
                  Locale.ROOT,
                  "engine hit: out %d, burning %d, parts %d, damage part %.2f, felt %.2f",
                  d[0],
                  d[1],
                  d[2],
                  Su25BuffetClient.damagePart(),
                  Su25BuffetClient.level()
               )
            );
            check(d[0] + d[1] >= 1, "the client sees no engine damage");
            check(peakDamage >= 0.25, "the damaged engine does not shake: " + peakDamage);
            wait = ticks + 1;
         }
      );
      SCRIPT.add(
         mc -> finish(
            String.format(
               Locale.ROOT,
               "PASS: Su-25 buffet: felt %.2f at most (%.0f km/h), the view moved %.2f deg at most, %d shaken ticks; stall %.2f, recoil %.2f, damage %.2f",
               peakLevel,
               peakKmh,
               peakAngle,
               shaken,
               peakStall,
               peakRecoil,
               peakDamage
            ),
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

            if (ticks > 9000) {
               throw new IllegalStateException("Su-25 buffet smoke timeout stage " + stage + " step " + index);
            }

            if (flying && stage == 3) {
               autopilot(mc);
               row(live());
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
                  "IVF Su-25 buffet", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
               );
               mc.createWorldOpenFlows()
                  .createFreshLevel(
                     "ivf-su25-buffet-" + System.currentTimeMillis(),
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

                  level.setDayTime(6000L);
               });
               mc.options.hideGui = true;
               stage = 2;
               since = ticks;
            } else if (stage == 2 && action.isDone() && ticks - since > 40) {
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
            capture("buffet-failure", mc);
         }

         LOG.add(result);
         Files.writeString(output().resolve("buffet-result.txt"), String.join("\n", LOG) + "\n");
      } catch (Exception var3) {
         throw new RuntimeException(var3);
      }

      System.out.println("IVF SU25 BUFFET " + result);
      mc.stop();
   }
}
