package ivf.forge.aircraft.client;

import com.mojang.blaze3d.platform.NativeImage;
import ivf.aircraft.frame.ArcadeFlight;
import ivf.aircraft.stores.Loadout;
import ivf.aircraft.stores.StoreCatalog;
import ivf.forge.IvfClientConfig;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.frame.client.MouseAim;
import ivf.forge.client.IvfClientEvents;
import ivf.forge.vehicle.VehicleWorld;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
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
import java.util.function.IntPredicate;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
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
import net.minecraft.world.level.levelgen.presets.WorldPreset;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class Su25ArcadeSmoke {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.su25ArcadeSmoke");
   private static final boolean CRASH = Boolean.getBoolean("ivf.su25ArcadeCrash");
   private static int stage;
   private static int ticks;
   private static int since;
   private static int index;
   private static int shots;
   private static UUID aircraft;
   private static boolean done;
   private static boolean recording;
   private static CompletableFuture<Void> action;
   private static final StringBuilder FRAMES = new StringBuilder("ms;x;y;z;nx;ny;nz;ux;uy;uz;step;cx;cy;cz\n");
   private static final StringBuilder SERVER = new StringBuilder("tick;x;y;z;nx;ny;nz\n");
   private static final List<String> LOG = new ArrayList<>();
   private static final List<Su25ArcadeSmoke.Leg> LEGS = new ArrayList<>();
   private static double startHeight;

   private Su25ArcadeSmoke() {
   }

   private static Path output() {
      return Path.of(System.getProperty("ivf.trackedReport")).resolve("su25-arcade");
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

   private static void key(KeyMapping k, boolean down) {
      KeyMapping.set(k.getKey(), down);
   }

   private static void aim(double heading, double up) {
      double h = Math.toRadians(heading);
      double u = Math.toRadians(up);
      MouseAim.aimAt(new Vec3(-Math.sin(h) * Math.cos(u), Math.sin(u), Math.cos(h) * Math.cos(u)));
   }

   private static BodyState pose() {
      return live().assembly().fuselagePose();
   }

   private static double speed() {
      return pose().linearVelocity().length();
   }

   private static double heading() {
      Vec3 n = pose().rotation().rotate(Vec3.Z);
      return Math.toDegrees(Math.atan2(-n.x(), n.z()));
   }

   private static double bank() {
      Quat r = pose().rotation();
      return Math.toDegrees(Math.atan2(r.rotate(Vec3.X).y(), r.rotate(Vec3.Y).y()));
   }

   private static double off(double want) {
      double d = heading() - want;
      return Math.abs(d - 360L * Math.round(d / 360.0));
   }

   private static ArcadeFlight law() {
      ArcadeFlight l = Su25Client.flying();
      if (l == null) {
         throw new IllegalStateException("the arcade flight is not flying the aircraft");
      } else {
         return l;
      }
   }

   private static void check(boolean ok, String what) {
      LOG.add((ok ? "ok   " : "FAIL ") + what);
      System.out.println("IVF SU25 ARCADE " + LOG.get(LOG.size() - 1));
      if (!ok) {
         throw new IllegalStateException(what);
      }
   }

   private static void state(String what) {
      Vec3 p = pose().position();
      LOG.add(
         String.format(
            Locale.ROOT,
            "%5d %-14s %s dial %4.0f km/h height %.1f pos %.0f %.0f heading %.1f bank %.1f throttle %.2f gear %s",
            ticks - since,
            what,
            law().state(),
            speed() * 14.4,
            law().height(),
            p.x(),
            p.z(),
            heading(),
            bank(),
            Su25Client.throttle,
            Su25Client.gearDown ? "down" : "up"
         )
      );
      System.out.println("IVF SU25 ARCADE " + LOG.get(LOG.size() - 1));
   }

   private static void capture(String name) {
      Minecraft mc = Minecraft.getInstance();

      try {
         Files.createDirectories(output());
         NativeImage image = Screenshot.takeScreenshot(mc.getMainRenderTarget());

         try {
            image.writeToFile(output().resolve(String.format("%02d-%s.png", shots++, name)));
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

   private static void build() {
      Options o = Minecraft.getInstance().options;
      LEGS.add(new Su25ArcadeSmoke.Leg("parked", 60, t -> {
         aim(0.0, 0.0);
         if (t == 40) {
            startHeight = pose().position().y();
         }

         if (t == 59) {
            check(speed() < 0.02 && Math.abs(pose().position().y() - startHeight) < 0.01, "parked it stands still, engines off");
         }

         return t >= 59;
      }));
      LEGS.add(new Su25ArcadeSmoke.Leg("start-and-run", 500, t -> {
         aim(0.0, 0.0);
         key(o.keyUp, true);
         return law().state() == ArcadeFlight.State.AIR;
      }));
      LEGS.add(new Su25ArcadeSmoke.Leg("climb", 300, t -> {
         if (t < 30) {
            aim(0.0, 0.0);
         } else {
            key(o.keyUp, false);
            aim(0.0, 14.0);
         }

         if (t == 20) {
            check(pose().rotation().rotate(Vec3.Z).y() > -0.05, "W held at the lift-off does not dive it");
         }

         return law().height() > 70.0;
      }));
      LEGS.add(new Su25ArcadeSmoke.Leg("gear-up", 160, t -> {
         aim(0.0, 3.0);
         return !Su25Client.gearDown && t > 40;
      }));
      if (CRASH) {
         LEGS.add(new Su25ArcadeSmoke.Leg("into-the-ground", 200, t -> {
            aim(0.0, -50.0);
            Su25Entity e = live();
            return e != null && e.wreckStage().destroyed();
         }));
         LEGS.add(new Su25ArcadeSmoke.Leg("wreck", 80, t -> t >= 79));
      } else {
         LEGS.add(new Su25ArcadeSmoke.Leg("turn-right", 160, t -> {
            aim(90.0, 0.0);
            return t > 20 && off(90.0) < 1.0 && Math.abs(bank()) < 3.0;
         }));
         LEGS.add(new Su25ArcadeSmoke.Leg("cockpit", 60, t -> {
            o.setCameraType(CameraType.FIRST_PERSON);
            aim(90.0, 0.0);
            return t >= 59;
         }));
         LEGS.add(new Su25ArcadeSmoke.Leg("turn-in-cockpit", 160, t -> {
            aim(120.0, 3.0);
            return t > 30 && off(120.0) < 1.0;
         }));
         LEGS.add(new Su25ArcadeSmoke.Leg("turn-back", 200, t -> {
            o.setCameraType(CameraType.THIRD_PERSON_BACK);
            aim(270.0, 2.0);
            return t > 30 && off(270.0) < 1.0 && Math.abs(bank()) < 3.0;
         }));
         LEGS.add(new Su25ArcadeSmoke.Leg("roll", 120, t -> {
            key(o.keyRight, t < 40);
            if (t == 39) {
               check(Math.abs(bank()) > 20.0, "D rolls it");
            }

            return t > 90 && Math.abs(bank()) < 3.0;
         }));
         LEGS.add(new Su25ArcadeSmoke.Leg("climb-high", 300, t -> {
            aim(270.0, 25.0);
            return law().height() > 190.0;
         }));
         LEGS.add(new Su25ArcadeSmoke.Leg("dive", 120, t -> {
            aim(270.0, -40.0);
            if (t == 2 || t == 4) {
               key(Su25Client.WEAPON_KEY, t == 2);
            }

            if (t == 14) {
               check(Su25Hud.last != null && Su25Hud.last.hasImpact() && Su25Hud.last.count() == 2, "the bombs chosen, their point of impact shown");
            }

            if (t == 20 || t == 22) {
               key(Su25Client.RELEASE_KEY, t == 20);
            }

            if (t == 32) {
               check(Su25Hud.last.count() < 2, "Space drops them: " + Su25Hud.last.count() + " left");
            }

            return t > 34 && law().height() < 135.0;
         }));
         LEGS.add(new Su25ArcadeSmoke.Leg("pull-out", 120, t -> {
            aim(300.0, 4.0);
            return t > 40 && off(300.0) < 2.0 && Math.abs(bank()) < 5.0;
         }));
         LEGS.add(new Su25ArcadeSmoke.Leg("slow-down", 500, t -> {
            key(Su25Client.THROTTLE_DOWN, Su25Client.throttle > 0.01);
            aim(300.0, law().height() > 42.0 ? -6.0 : 0.0);
            return Su25Client.gearDown && speed() < 24.0;
         }));
         LEGS.add(new Su25ArcadeSmoke.Leg("approach", 900, t -> {
            aim(300.0, -6.0);
            return law().state() == ArcadeFlight.State.WHEELS;
         }));
         LEGS.add(new Su25ArcadeSmoke.Leg("roll-out", 500, t -> {
            aim(300.0, 0.0);
            if (t == 0) {
               startHeight = pose().position().y();
            }

            if (pose().position().y() > startHeight + 0.5) {
               check(false, "bounced");
            }

            return speed() < 0.05;
         }));
         LEGS.add(new Su25ArcadeSmoke.Leg("out", 60, t -> {
            if (t == 5) {
               key(o.keyShift, true);
            }

            if (t == 25) {
               key(o.keyShift, false);
            }

            return Minecraft.getInstance().player.getVehicle() == null;
         }));
      }
   }

   @SubscribeEvent
   public static void frame(RenderTickEvent event) {
      if (ENABLED && recording && event.phase == Phase.END) {
         Su25Entity e = live();
         if (e != null) {
            RenderAssembly.Frame frame = e.assembly().binding().renderFrame(event.renderTickTime);
            BodyState s = frame.snapshot().bodies().get(e.assembly().fuselage().id());
            if (s != null) {
               Vec3 p = s.position();
               Vec3 n = s.rotation().rotate(Vec3.Z);
               Vec3 u = s.rotation().rotate(Vec3.Y);
               FRAMES.append(
                  String.format(
                     Locale.ROOT,
                     "%.3f;%.4f;%.4f;%.4f;%.5f;%.5f;%.5f;%.5f;%.5f;%.5f;%s;%.4f;%.4f;%.4f\n",
                     VehicleWorld.renderSeconds(Minecraft.getInstance().level, event.renderTickTime) * 1000.0,
                     p.x(),
                     p.y(),
                     p.z(),
                     n.x(),
                     n.y(),
                     n.z(),
                     u.x(),
                     u.y(),
                     u.z(),
                     index < LEGS.size() ? LEGS.get(index).name() : "end",
                     Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().x,
                     Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().y,
                     Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().z
                  )
               );
            }
         }
      }
   }

   @SubscribeEvent
   public static void serverTick(ServerTickEvent event) {
      if (ENABLED && recording && event.phase == Phase.END && aircraft != null) {
         if (event.getServer().overworld().getEntity(aircraft) instanceof Su25Entity e) {
            BodyState s = e.assembly().fuselagePose();
            Vec3 n = s.rotation().rotate(Vec3.Z);
            Vec3 p = s.position();
            SERVER.append(
               String.format(Locale.ROOT, "%d;%.4f;%.4f;%.4f;%.5f;%.5f;%.5f\n", event.getServer().getTickCount(), p.x(), p.y(), p.z(), n.x(), n.y(), n.z())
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

         try {
            if (action != null && action.isCompletedExceptionally()) {
               action.join();
            }

            if (stage == 0 && mc.getOverlay() == null && IvfClientEvents.shader() != null) {
               IvfClientConfig.FLIGHT_REVISION.set(0);
               IvfClientConfig.FLIGHT_MODE.set(IvfClientConfig.FlightMode.SUPERB);
               mc.options.renderDistance().set(12);
               mc.options.simulationDistance().set(12);
               mc.options.pauseOnLostFocus = false;
               mc.options.framerateLimit().set(60);
               mc.options.enableVsync().set(false);
               mc.getTutorial().setStep(TutorialSteps.NONE);
               GameRules rules = new GameRules();
               ((BooleanValue)rules.getRule(GameRules.RULE_DOMOBSPAWNING)).set(false, null);
               ((BooleanValue)rules.getRule(GameRules.RULE_DAYLIGHT)).set(false, null);
               LevelSettings settings = new LevelSettings(
                  "IVF Su-25 arcade", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
               );
               mc.createWorldOpenFlows()
                  .createFreshLevel(
                     "ivf-su25-arcade-" + System.currentTimeMillis(),
                     settings,
                     new WorldOptions(675L, false, false),
                     r -> ((WorldPreset)r.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT)).createWorldDimensions()
                  );
               stage = 1;
               build();
            } else if (stage == 1 && mc.player != null && mc.hasSingleplayerServer()) {
               server(s -> {
                  ServerLevel level = s.overworld();

                  for (int x = -3; x <= 3; x++) {
                     for (int z = -2; z <= 6; z++) {
                        level.getChunk(x, z);
                     }
                  }

                  level.setDayTime(3000L);
                  Su25Entity vehicle = Su25Entity.spawn(level, 0.0, -60.0, 8.0, 0.0F);
                  if (vehicle == null) {
                     throw new IllegalStateException("Su-25 spawn failed");
                  } else {
                     aircraft = vehicle.getUUID();

                     for (int station : new int[]{3, 6}) {
                        vehicle.hang(station, Loadout.Slot.full(StoreCatalog.FAB_500));
                     }

                     ServerPlayer p = s.getPlayerList().getPlayer(mc.player.getUUID());
                     p.connection.teleport(0.0, -58.0, 8.0, 0.0F, 0.0F);
                     if (!vehicle.mount(p)) {
                        throw new IllegalStateException("pilot mount failed");
                     }
                  }
               });
               mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
               stage = 2;
               since = ticks;
            } else if (stage == 2 && action.isDone() && ticks - since > 100 && live() != null) {
               check(
                  IvfClientConfig.FLIGHT_MODE.get() == IvfClientConfig.FlightMode.ARCADE
                     && IvfClientConfig.HELICOPTER_FLIGHT_MODE.get() == IvfClientConfig.FlightMode.SUPERB,
                  "an old file: aircraft to ARCADE, helicopters stay SUPERB"
               );
               stage = 3;
               since = ticks;
               recording = true;
            } else if (stage == 3) {
               if (index >= LEGS.size()) {
                  finish("PASS", mc);
                  return;
               }

               Su25ArcadeSmoke.Leg leg = LEGS.get(index);
               int t = ticks - since;
               boolean over = leg.flown().test(t);
               if ((t == 0 || t % 20 == 0 || over) && live() != null) {
                  if (mc.player.getVehicle() != null && Su25Client.flying() != null) {
                     state(leg.name());
                  }

                  capture(leg.name());
               }

               if (over) {
                  index++;
                  since = ticks + 1;
                  if (index == LEGS.size()) {
                     check(
                        CRASH == (live() != null && live().wreckStage().destroyed()), CRASH ? "flown into the ground it is a wreck" : "the aircraft is whole"
                     );
                  }
               } else if (t > leg.most()) {
                  throw new IllegalStateException("leg " + leg.name() + " took over " + leg.most() + " ticks");
               }
            } else if (ticks > 3000) {
               throw new IllegalStateException("arcade smoke timeout stage " + stage);
            }
         } catch (Throwable var5) {
            var5.printStackTrace();
            finish("FAIL: " + var5 + " leg=" + (index < LEGS.size() ? LEGS.get(index).name() : "-"), mc);
         }
      }
   }

   private static void finish(String result, Minecraft mc) {
      done = true;
      recording = false;

      try {
         Files.createDirectories(output());
         if (result.startsWith("FAIL")) {
            capture("failure");
         }

         LOG.add(result);
         Files.writeString(output().resolve("result.txt"), String.join("\n", LOG) + "\n");
         Files.writeString(output().resolve("frames.csv"), FRAMES);
         Files.writeString(output().resolve("server.csv"), SERVER);
      } catch (Exception var3) {
         throw new RuntimeException(var3);
      }

      System.out.println("IVF SU25 ARCADE SMOKE " + result);
      mc.stop();
   }

   private record Leg(String name, int most, IntPredicate flown) {
   }
}
