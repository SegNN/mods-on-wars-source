package ivf.forge.aircraft.frame.client;

import com.mojang.blaze3d.platform.NativeImage;
import ivf.forge.aircraft.Su25Debris;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.Su25Wreck;
import ivf.forge.aircraft.ah1z.Ah1zEntity;
import ivf.forge.aircraft.client.Su25EjectionClient;
import ivf.forge.aircraft.f16.F16Entity;
import ivf.forge.aircraft.frame.AircraftEntity;
import ivf.forge.aircraft.mi8.Mi8Entity;
import ivf.forge.client.IvfClientEvents;
import ivf.forge.vehicle.VehicleWorld;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.world.PhysicsWorld;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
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
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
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
public final class AircraftBreakupSmoke {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.su25WreckSmoke") && "all".equals(System.getenv("IVF_WRECK_SMOKE"));
   private static final String[] TYPES = new String[]{"su25", "f16", "mi8", "ah1z"};
   private static int stage;
   private static int ticks;
   private static int since;
   private static int index;
   private static int wait;
   private static boolean done;
   private static UUID aircraft;
   private static int ground;
   private static CompletableFuture<?> action;
   private static final List<Consumer<Minecraft>> SCRIPT = new ArrayList<>();
   private static final List<String> LOG = Collections.synchronizedList(new ArrayList<>());
   private static volatile Vec3 at;
   private static volatile String wrong;

   private AircraftBreakupSmoke() {
   }

   private static Path output() {
      return Path.of(System.getProperty("ivf.trackedReport")).resolve("aircraft-breakup");
   }

   private static void server(Consumer<ServerLevel> job) {
      IntegratedServer s = Minecraft.getInstance().getSingleplayerServer();
      action = CompletableFuture.runAsync(() -> job.accept(s.overworld()), s);
   }

   private static void log(String line) {
      LOG.add(line);
      System.out.println("IVF BREAKUP " + line);
   }

   private static void capture(String name) {
      Minecraft mc = Minecraft.getInstance();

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
   }

   private static AircraftEntity of(ServerLevel level) {
      return level.getEntity(aircraft) instanceof AircraftEntity a ? a : null;
   }

   private static Su25Wreck.Stage stageOf(AircraftEntity e) {
      return e instanceof Su25Entity s
         ? s.wreckStage()
         : (e instanceof F16Entity f ? f.wreckStage() : (e instanceof Mi8Entity m ? m.wreckStage() : ((Ah1zEntity)e).wreckStage()));
   }

   private static void destroy(AircraftEntity e, boolean burst) {
      if (e instanceof Su25Entity s) {
         s.wreck().destroy("smoke test", burst);
      } else if (e instanceof F16Entity f) {
         f.wreck().destroy("smoke test", burst);
      } else if (e instanceof Mi8Entity m) {
         m.wreck().destroy("smoke test", burst);
      } else {
         ((Ah1zEntity)e).wreck().destroy("smoke test", burst);
      }
   }

   private static VehicleWorld.Airborne assembly(AircraftEntity e) {
      return (VehicleWorld.Airborne)(e instanceof Su25Entity s
         ? s.assembly()
         : (e instanceof F16Entity f ? f.assembly() : (e instanceof Mi8Entity m ? m.assembly() : ((Ah1zEntity)e).assembly())));
   }

   private static AircraftEntity spawn(String type, ServerLevel level, double x, double y, double z) {
      AircraftEntity e = (AircraftEntity)(switch (type) {
         case "su25" -> Su25Entity.spawn(level, x, y, z, 0.0F);
         case "f16" -> F16Entity.spawn(level, x, y, z, 0.0F);
         case "mi8" -> Mi8Entity.spawn(level, x, y, z, 0.0F);
         default -> Ah1zEntity.spawn(level, x, y, z, 0.0F);
      });
      if (e == null) {
         throw new IllegalStateException(type + " did not spawn");
      } else {
         return e;
      }
   }

   private static void launch(AircraftEntity e, Vec3 velocity) {
      VehicleWorld.Airborne a = assembly(e);
      PhysicsWorld world = VehicleWorld.get(e.level()).physics();
      BodyState root = world.state(a.bodies().get(0));
      double dive = Math.atan2(-velocity.y(), Math.hypot(velocity.x(), velocity.z()));
      Quat turn = Quat.axisAngle(Vec3.Y, Math.atan2(velocity.x(), velocity.z())).multiply(Quat.axisAngle(Vec3.X, dive)).multiply(root.rotation().conjugate());

      for (BodyHandle b : a.bodies()) {
         BodyState s = world.state(b);
         world.restoreLoosePose(
            b,
            new BodyState(
               root.position().add(turn.rotate(s.position().subtract(root.position()))),
               turn.multiply(s.rotation()),
               s.centerOfMass(),
               velocity,
               Vec3.ZERO,
               true
            )
         );
      }
   }

   private static void state(String name) {
      server(
         level -> {
            AircraftEntity e = of(level);
            if (e == null) {
               log(name + ": gone");
            } else {
               PhysicsWorld world = VehicleWorld.get(level).physics();
               List<List<BodyHandle>> groups = assembly(e).flyingGroups();
               BodyState root = world.state(assembly(e).bodies().get(0));
               int awake = 0;

               for (BodyHandle b : assembly(e).bodies()) {
                  if (!world.sleeping(b)) {
                     awake++;
                  }
               }

               StringBuilder text = new StringBuilder(
                  String.format(
                     Locale.ROOT,
                     "%s: %s, soot %d, hull at (%.1f, %.1f, %.1f) %.1f m/s, %d groups, %d of %d bodies awake;",
                     name,
                     stageOf(e),
                     e.soot(),
                     root.position().x() - at.x(),
                     root.position().y() - ground,
                     root.position().z() - at.z(),
                     root.linearVelocity().length(),
                     groups.size(),
                     awake,
                     assembly(e).bodies().size()
                  )
               );

               for (List<BodyHandle> g : groups) {
                  BodyState s = world.state(g.get(0));
                  if (!g.contains(assembly(e).bodies().get(0))) {
                     Vec3 c = s.centerOfMass();
                     text.append(
                        String.format(
                           Locale.ROOT,
                           " %s (%.1f, %.1f, %.1f)",
                           g.get(0).id().substring(e.physicsId().length()),
                           c.x() - at.x(),
                           c.y() - ground,
                           c.z() - at.z()
                        )
                     );
                  }
               }

               text.append(" | pieces:");

               for (Entity x : level.getAllEntities()) {
                  if (x instanceof Su25Debris d) {
                     text.append(
                        String.format(
                           Locale.ROOT,
                           " %s (%.1f, %.1f, %.1f)%s",
                           d.kind(),
                           d.getX() - at.x(),
                           d.getY() - ground,
                           d.getZ() - at.z(),
                           d.resting() >= 0 ? " lies" : ""
                        )
                     );
                     if (d.getY() < ground - 1) {
                        wrong = name + ": " + d.kind() + " fell through the ground";
                     }
                  }
               }

               log(text.toString());
            }
         }
      );
   }

   private static void look(Vec3 from, Vec3 to) {
      Vec3 a = at.add(from);
      Vec3 b = at.add(to);
      Su25EjectionClient.watch = () -> new Vec3[]{a, b};
   }

   private static void follow(Vec3 from) {
      Su25EjectionClient.watch = () -> {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level == null) {
            return null;
         } else {
            for (Entity x : mc.level.entitiesForRendering()) {
               if (x.getUUID().equals(aircraft)) {
                  Vec3 p = new Vec3(
                     Mth.lerp(mc.getFrameTime(), x.xOld, x.getX()),
                     Mth.lerp(mc.getFrameTime(), x.yOld, x.getY()) + 2.0,
                     Mth.lerp(mc.getFrameTime(), x.zOld, x.getZ())
                  );
                  Vec3 eye = p.add(from);
                  return new Vec3[]{new Vec3(eye.x(), Math.max((double)(ground + 2), eye.y()), eye.z()), p};
               }
            }

            return null;
         }
      };
   }

   private static void step(Consumer<Minecraft> what) {
      SCRIPT.add(what);
   }

   private static void hold(int n) {
      SCRIPT.add(mc -> wait = ticks + n);
   }

   private static void after(String name, double ahead) {
      step(mc -> {
         look(new Vec3(-30.0, 13.0, -16.0), new Vec3(0.0, 2.0, ahead));
         wait = ticks + 4;
      });
      step(mc -> {
         capture(name + "-2-burst");
         state(name + " +0.2 s");
      });
      hold(12);
      step(mc -> {
         capture(name + "-3-scatter");
         state(name + " +0.8 s");
      });
      hold(25);
      step(mc -> {
         capture(name + "-4-charring");
         state(name + " +2 s");
      });
      hold(200);
      step(mc -> {
         capture(name + "-5-black");
         state(name + " +12 s");
      });
      hold(300);
      step(mc -> state(name + " +27 s"));
      step(mc -> {
         look(new Vec3(-15.0, 7.0, -9.0), new Vec3(0.0, 1.5, ahead * 0.6));
         wait = ticks + 6;
      });
      step(mc -> capture(name + "-6-near"));
      step(mc -> {
         look(new Vec3(-4.0, 48.0, ahead - 14.0), new Vec3(0.0, 0.0, ahead));
         wait = ticks + 6;
      });
      step(mc -> capture(name + "-7-above"));
      step(mc -> server(level -> {
         AircraftEntity e = of(level);
         if (e == null) {
            throw new IllegalStateException(name + ": the wreck is gone");
         } else {
            if (e.soot() != 8) {
               wrong = name + ": not burnt black, " + e.soot();
            }

            if (assembly(e).flyingGroups().size() < 2) {
               wrong = name + ": nothing came off";
            }
         }
      }));
      step(mc -> server(level -> {
         AircraftEntity e = of(level);
         if (e != null) {
            e.discard();
         }

         for (Entity x : level.getAllEntities()) {
            if (x instanceof Su25Debris d) {
               level.getServer().tell(new TickTask(level.getServer().getTickCount(), d::discard));
            }
         }
      }));
      hold(30);
   }

   private static void build() {
      for (int k = 0; k < TYPES.length; k++) {
         String type = TYPES[k];
         boolean plane = k < 2;
         double x = k * 60;
         step(mc -> {
            at = new Vec3(x, ground, plane ? -60.0 : -40.0);
            server(level -> {
               AircraftEntity e = spawn(type, level, x, ground + (plane ? 26 : 22), plane ? -60.0 : -40.0);
               aircraft = e.getUUID();
               launch(e, plane ? new Vec3(0.0, -14.0, 53.0) : new Vec3(0.0, -9.0, 26.0));
            });
            follow(new Vec3(-26.0, 7.0, -14.0));
            wait = ticks + 12;
         });
         step(mc -> {
            capture(type + "-crash-1-before");
            since = ticks;
         });
         step(mc -> {
            Su25Wreck.Stage[] stage = new Su25Wreck.Stage[1];
            AircraftEntity seen = null;

            for (Entity e : mc.level.entitiesForRendering()) {
               if (e.getUUID().equals(aircraft) && e instanceof AircraftEntity a) {
                  seen = a;
                  stage[0] = stageOf(a);
               }
            }

            if (stage[0] != Su25Wreck.Stage.BLAZING && ticks - since < 200) {
               index--;
               wait = ticks + 1;
            } else {
               if (stage[0] != Su25Wreck.Stage.BLAZING) {
                  log(type + ": the crash did not blow it up (" + stage[0] + "), by hand");
                  server(level -> destroy(of(level), true));
               }

               if (seen != null) {
                  at = new Vec3(seen.getX(), ground, seen.getZ());
               }
            }
         });
         after(type + "-crash", plane ? 16.0 : 7.0);
         step(mc -> {
            at = new Vec3(x, ground, 0.0);
            server(level -> {
               AircraftEntity e = spawn(type, level, x, ground, 0.0);
               aircraft = e.getUUID();
            });
            look(new Vec3(-24.0, 9.0, -14.0), new Vec3(0.0, 2.0, 0.0));
            wait = ticks + 80;
         });
         step(mc -> {
            capture(type + "-parked-1-before");
            server(level -> destroy(of(level), true));
         });
         after(type + "-parked", 0.0);
      }

      step(mc -> finish(wrong == null ? "PASS: four aircraft crashed and blown up, the pictures are to be looked at" : "FAIL: " + wrong, mc));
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

            if (ticks > 16000) {
               throw new IllegalStateException("break-up smoke timeout stage " + stage + " step " + index);
            }

            if (stage == 0 && mc.getOverlay() == null && IvfClientEvents.shader() != null) {
               mc.options.renderDistance().set(12);
               mc.options.simulationDistance().set(12);
               mc.options.pauseOnLostFocus = false;
               mc.getTutorial().setStep(TutorialSteps.NONE);
               GameRules rules = new GameRules();
               ((BooleanValue)rules.getRule(GameRules.RULE_DOMOBSPAWNING)).set(false, null);
               ((BooleanValue)rules.getRule(GameRules.RULE_DAYLIGHT)).set(false, null);
               ((BooleanValue)rules.getRule(GameRules.RULE_WEATHER_CYCLE)).set(false, null);
               LevelSettings settings = new LevelSettings(
                  "IVF aircraft break-up smoke", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
               );
               mc.createWorldOpenFlows()
                  .createFreshLevel(
                     "ivf-aircraft-breakup-smoke-" + System.currentTimeMillis(),
                     settings,
                     new WorldOptions(675L, false, false),
                     r -> ((WorldPreset)r.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT)).createWorldDimensions()
                  );
               stage = 1;
               since = ticks;
               build();
            } else if (stage == 1 && mc.player != null && mc.hasSingleplayerServer()) {
               UUID uuid = mc.player.getUUID();
               server(level -> {
                  ground = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 0, 8);
                  level.setDayTime(6000L);
                  ServerPlayer player = level.getServer().getPlayerList().getPlayer(uuid);
                  player.getAbilities().flying = true;
                  player.onUpdateAbilities();
                  player.connection.teleport(90.0, ground + 40, -60.0, 0.0F, 60.0F);
               });
               mc.options.hideGui = true;
               mc.options.setCameraType(CameraType.FIRST_PERSON);
               stage = 2;
               since = ticks;
            } else if (stage == 2 && action.isDone() && ticks - since > 200) {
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
      Su25EjectionClient.watch = null;

      try {
         Files.createDirectories(output());
         if (result.startsWith("FAIL")) {
            capture("failure");
         }

         log(result);
         Files.writeString(output().resolve("breakup-log.txt"), String.join("\n", LOG) + "\n");
      } catch (Exception var3) {
         throw new RuntimeException(var3);
      }

      mc.stop();
   }
}
