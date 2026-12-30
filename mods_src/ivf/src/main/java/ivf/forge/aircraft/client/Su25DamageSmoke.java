package ivf.forge.aircraft.client;

import com.mojang.blaze3d.platform.NativeImage;
import ivf.aircraft.airframe.Su25Part;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.frame.client.AircraftHitboxRenderer;
import ivf.forge.client.IvfClientEvents;
import ivf.physics.ballistics.ArmorBallistics;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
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
public final class Su25DamageSmoke {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.su25DamageSmoke");
   private static final double K = 4.0;
   private static int stage;
   private static int ticks;
   private static int since;
   private static int index;
   private static int wait;
   private static UUID parked;
   private static UUID flying;
   private static boolean done;
   private static int groundY;
   private static CompletableFuture<?> action;
   private static final List<Consumer<Minecraft>> SCRIPT = new ArrayList<>();
   private static final List<String> LOG = new ArrayList<>();

   private Su25DamageSmoke() {
   }

   private static Path output() {
      return Path.of(System.getProperty("ivf.trackedReport")).resolve("su25-cockpit");
   }

   private static void server(Consumer<MinecraftServer> job) {
      IntegratedServer s = Minecraft.getInstance().getSingleplayerServer();
      action = CompletableFuture.runAsync(() -> job.accept(s), s);
   }

   private static Su25Entity live(UUID id) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null) {
         return null;
      } else {
         for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof Su25Entity s && s.getUUID().equals(id)) {
               return s;
            }
         }

         return null;
      }
   }

   private static Su25Entity serverAircraft(MinecraftServer s, UUID id) {
      return (Su25Entity)s.overworld().getEntity(id);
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

   private static void log(String line) {
      LOG.add(line);
      System.out.println("IVF SU25 DAMAGE " + line);
   }

   private static void stand(Vec3 eye, Vec3 at) {
      UUID uuid = Minecraft.getInstance().player.getUUID();
      server(s -> {
         Su25Entity e = serverAircraft(s, parked);
         BodyState root = e.assembly().owner().physics().state(e.assembly().fuselage());
         Vec3 p = root.worldPoint(eye);
         Vec3 d = root.worldPoint(at).subtract(p).normalized();
         ServerPlayer player = s.getPlayerList().getPlayer(uuid);
         player.getAbilities().flying = true;
         player.onUpdateAbilities();
         float yaw = (float)Math.toDegrees(Math.atan2(-d.x(), d.z()));
         float pitch = (float)Math.toDegrees(-Math.asin(Math.max(-1.0, Math.min(1.0, d.y()))));
         player.connection.teleport(p.x(), p.y() - player.getEyeHeight(), p.z(), yaw, pitch);
      });
      wait = ticks + 12;
   }

   private static void shoot(MinecraftServer s, UUID id, Vec3 from, Vec3 to, double points) {
      Su25Entity e = serverAircraft(s, id);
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

   private static void build() {
      SCRIPT.add(mc -> server(s -> {
         shoot(s, parked, new Vec3(1.15, 1.1, 6.0), new Vec3(1.15, 1.1, 0.0), 40.0);
         shoot(s, parked, new Vec3(1.15, 1.1, 6.0), new Vec3(1.15, 1.1, 0.0), 40.0);
      }));
      SCRIPT.add(mc -> wait = ticks + 60);
      SCRIPT.add(mc -> {
         Su25Entity e = live(parked);
         int f = e.damageFlags();
         log("parked: flags " + Integer.toBinaryString(f));
         if ((f & 4194304) == 0 || (f & 8388608) != 0) {
            throw new IllegalStateException("the client should see the left nacelle burning alone: " + Integer.toBinaryString(f));
         }
      });
      SCRIPT.add(mc -> stand(new Vec3(9.0, 4.0, -16.0), new Vec3(1.0, 1.2, -3.0)));
      SCRIPT.add(mc -> wait = ticks + 20);
      SCRIPT.add(mc -> capture("damage-nacelle-fire-rear", mc));
      SCRIPT.add(mc -> stand(new Vec3(12.0, 3.0, 4.0), new Vec3(1.0, 1.2, -2.0)));
      SCRIPT.add(mc -> wait = ticks + 10);
      SCRIPT.add(mc -> capture("damage-nacelle-fire-side", mc));
      SCRIPT.add(mc -> {
         mc.getEntityRenderDispatcher().setRenderHitBoxes(true);
         stand(new Vec3(14.0, 8.0, 15.0), new Vec3(0.0, 1.2, -1.0));
      });
      SCRIPT.add(mc -> {
         if (AircraftHitboxRenderer.draws() == 0L) {
            throw new IllegalStateException("F3+B never drew the Su-25's hitboxes");
         } else {
            capture("damage-f3b", mc);
            mc.getEntityRenderDispatcher().setRenderHitBoxes(false);
         }
      });
      SCRIPT.add(mc -> {
         UUID uuid = mc.player.getUUID();
         server(s -> {
            ServerLevel level = s.overworld();
            Su25Entity e = Su25Entity.spawn(level, 0.0, groundY + 70, 60.0, 0.0F);
            if (e == null) {
               throw new IllegalStateException("second Su-25 spawn failed");
            } else {
               flying = e.getUUID();
               if (!e.mount(s.getPlayerList().getPlayer(uuid))) {
                  throw new IllegalStateException("mount");
               } else {
                  Vec3 nose = e.assembly().owner().physics().state(e.assembly().fuselage()).rotation().rotate(Vec3.Z);
                  e.assembly().launchLevel(new Vec3(nose.x(), 0.0, nose.z()).normalized().multiply(25.0));
               }
            }
         });
         wait = ticks + 30;
      });
      SCRIPT.add(mc -> {
         Su25Client.inspect = new Vec3[]{new Vec3(12.0, 8.0, -30.0), new Vec3(0.0, 1.2, -2.0)};
         mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         wait = ticks + 10;
      });
      SCRIPT.add(mc -> capture("damage-flight-before", mc));
      SCRIPT.add(mc -> server(s -> {
         for (int i = 0; i < 4; i++) {
            shoot(s, flying, new Vec3(4.6, 4.5, -1.0), new Vec3(4.6, -2.0, -1.0), 40.0);
         }
      }));
      SCRIPT.add(mc -> wait = ticks + 5);
      SCRIPT.add(mc -> {
         Su25Entity e = live(flying);
         int f = e.damageFlags();
         log("flying: flags " + Integer.toBinaryString(f) + ", bank " + String.format(Locale.ROOT, "%.1f", bank(e)) + " deg");
         if ((f & 1 << 15 + Su25Part.WING_LEFT.ordinal()) == 0) {
            throw new IllegalStateException("the client should know the left wing is gone");
         } else {
            capture("damage-wing-off-1", mc);
            wait = ticks + 12;
         }
      });
      SCRIPT.add(mc -> {
         Su25Entity e = live(flying);
         log("flying: bank " + String.format(Locale.ROOT, "%.1f", bank(e)) + " deg, wreck " + e.wreckStage());
         capture("damage-wing-off-2", mc);
         wait = ticks + 20;
      });
      SCRIPT.add(mc -> {
         Su25Client.inspect = new Vec3[]{new Vec3(-6.0, 9.0, 4.0), new Vec3(1.0, 1.0, -1.0)};
         wait = ticks + 6;
      });
      SCRIPT.add(mc -> {
         log("flying: bank " + String.format(Locale.ROOT, "%.1f", bank(live(flying))) + " deg");
         capture("damage-wing-off-above", mc);
      });
      SCRIPT.add(mc -> finish("PASS: a shot nacelle burns alone, F3+B drawn " + AircraftHitboxRenderer.draws() + " times, a wing panel shot off in flight", mc));
   }

   private static double bank(Su25Entity e) {
      BodyState root = e.assembly().binding().renderFrame(1.0).snapshot().bodies().get(e.assembly().fuselage().id());
      return Math.toDegrees(Math.asin(Math.max(-1.0, Math.min(1.0, root.rotation().rotate(Vec3.X).y()))));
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
               throw new IllegalStateException("Su-25 damage smoke timeout stage " + stage + " step " + index);
            }

            if (stage == 0 && mc.getOverlay() == null && IvfClientEvents.shader() != null) {
               mc.options.renderDistance().set(6);
               mc.options.simulationDistance().set(6);
               mc.options.pauseOnLostFocus = false;
               mc.options.framerateLimit().set(60);
               mc.options.enableVsync().set(false);
               mc.getTutorial().setStep(TutorialSteps.NONE);
               GameRules rules = new GameRules();
               ((BooleanValue)rules.getRule(GameRules.RULE_DOMOBSPAWNING)).set(false, null);
               ((BooleanValue)rules.getRule(GameRules.RULE_DAYLIGHT)).set(false, null);
               LevelSettings settings = new LevelSettings(
                  "IVF Su-25 damage", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
               );
               mc.createWorldOpenFlows()
                  .createFreshLevel(
                     "ivf-su25-damage-" + System.currentTimeMillis(),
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
                     for (int z = -2; z <= 8; z++) {
                        level.getChunk(x, z);
                     }
                  }

                  int y = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 0, 8);
                  groundY = y;
                  level.setDayTime(6000L);
                  Su25Entity vehicle = Su25Entity.spawn(level, 0.0, y, 8.0, 0.0F);
                  if (vehicle == null) {
                     throw new IllegalStateException("Su-25 spawn failed");
                  } else {
                     parked = vehicle.getUUID();
                  }
               });
               mc.options.hideGui = true;
               stage = 2;
               since = ticks;
            } else if (stage == 2 && action.isDone() && ticks - since > 80 && live(parked) != null) {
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
            capture("damage-failure", mc);
         }

         LOG.add(result);
         Files.writeString(output().resolve("damage-result.txt"), String.join("\n", LOG) + "\n");
      } catch (Exception var3) {
         throw new RuntimeException(var3);
      }

      System.out.println("IVF SU25 DAMAGE " + result);
      mc.stop();
   }
}
