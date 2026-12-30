package ivf.forge.client;

import com.mojang.blaze3d.platform.NativeImage;
import ivf.forge.client.particle.VehicleParticleClient;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.MountedWeapons;
import ivf.humvee.HumveeLivery;
import ivf.humvee.HumveeVariant;
import ivf.humvee.HumveeWeaponSystem;
import ivf.physics.math.Vec3;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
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
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class ImpactEffectsClientSmoke {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.impactEffectsSmoke");
   private static final List<Consumer<Minecraft>> SCRIPT = new ArrayList<>();
   private static final List<String> notes = new ArrayList<>();
   private static int stage;
   private static int ticks;
   private static int since;
   private static int index;
   private static int wait;
   private static boolean done;
   private static String pending;
   private static UUID hull;
   private static UUID shooter;
   private static int ground;
   private static long destroyedAt = -1L;
   private static long restedAt = -1L;
   private static Vec3 hullPoint;
   private static double furthest;
   private static CompletableFuture<Void> action;
   static final double RANGE = 640.0;
   private static long before;
   private static long lateBefore;
   private static long deferredBefore;
   private static Vec3 watched;
   private static int watchedNear;
   private static int watchedAt = -1;
   private static int firedAt;

   private ImpactEffectsClientSmoke() {
   }

   private static Path output() {
      return Path.of(System.getProperty("ivf.impactEffectsReport"));
   }

   private static void server(Consumer<MinecraftServer> job) {
      IntegratedServer s = Minecraft.getInstance().getSingleplayerServer();
      action = CompletableFuture.runAsync(() -> job.accept(s), s);
   }

   private static <T extends Entity> T client(UUID id, Class<T> type) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null) {
         return null;
      } else {
         for (Entity e : mc.level.entitiesForRendering()) {
            if (type.isInstance(e) && e.getUUID().equals(id)) {
               return type.cast(e);
            }
         }

         return null;
      }
   }

   private static void shot(String name) {
      pending = name;
   }

   private static void check(boolean ok, String what) {
      if (!ok) {
         throw new IllegalStateException(what);
      } else {
         notes.add("ok: " + what);
      }
   }

   private static void step(int delay, Consumer<Minecraft> body) {
      SCRIPT.add(mc -> {
         body.accept(mc);
         wait = ticks + delay;
      });
   }

   private static ServerPlayer player(MinecraftServer s) {
      return s.getPlayerList().getPlayer(Minecraft.getInstance().player.getUUID());
   }

   private static long count(String key) {
      return VehicleParticleClient.diagnostics().emitted().getOrDefault(key, 0L);
   }

   private static void fire(MinecraftServer s, HumveeWeaponSystem.Weapon weapon, Vec3 target) {
      ServerLevel level = s.overworld();
      HumveeEntity v = (HumveeEntity)level.getEntity(shooter);
      Vec3 origin = new Vec3(v.getX() - 3.0, ground + 2.6, v.getZ());
      double speed = HumveeWeaponSystem.forVariant(v.variant()).spec(weapon).velocity();
      double g = 9.81;
      Vec3 flat = new Vec3(target.x() - origin.x(), 0.0, target.z() - origin.z());
      double d = flat.length();
      double h = target.y() - origin.y();
      double root = speed * speed * speed * speed - g * (g * d * d + 2.0 * h * speed * speed);
      if (root < 0.0) {
         throw new IllegalStateException("target out of range");
      } else {
         double angle = Math.atan((speed * speed - Math.sqrt(root)) / (g * d));
         Vec3 direction = flat.multiply(Math.cos(angle) / d).add(new Vec3(0.0, Math.sin(angle), 0.0));
         MountedWeapons.testRound(v, player(s), weapon, origin, direction.multiply(speed));
      }
   }

   private static void teleport(MinecraftServer s, double x, double z) {
      player(s).teleportTo(s.overworld(), x, ground, z, 0.0F, 10.0F);
   }

   private static void build() {
      step(60, mc -> server(s -> {
         HumveeEntity h = HumveeEntity.spawn(s.overworld(), 0.0, ground + 0.4, 16.0, 0.0F, HumveeVariant.M1167, HumveeLivery.GREEN);
         if (h == null) {
            throw new IllegalStateException("hull spawn");
         } else {
            hull = h.getUUID();
         }
      }));
      step(1, mc -> {
         HumveeEntity h = client(hull, HumveeEntity.class);
         check(h != null, "hull on the client");
         hullPoint = new Vec3(h.getX(), h.getY(), h.getZ());
         server(s -> MountedWeapons.destroyed((HumveeEntity)s.overworld().getEntity(hull)));
         destroyedAt = ticks;
      });
      step(100, mc -> {});
      step(
         1,
         mc -> {
            VehicleParticleClient.DebrisState d = VehicleParticleClient.referenceDebris(hullPoint, 30.0);
            check(d.burning() > 0, "burning pieces thrown from the destroyed hull (" + d.burning() + ")");
            check(restedAt > 0L, "all burning pieces at rest on the ground (" + d + ")");
            double seconds = (restedAt - destroyedAt) / 20.0;
            check(
               seconds <= 3.0,
               "the fire comes to rest "
                  + seconds
                  + " s after the hull is destroyed, furthest "
                  + String.format("%.1f", furthest)
                  + " m from where it was thrown"
            );
            check(d.fastest() < 0.01 && d.grounded() == d.burning() && d.furthest() <= furthest + 1.0E-6, "still lying where it stopped 5 s later (" + d + ")");
            check(furthest < 25.0, "no piece slides away: furthest " + String.format("%.1f", furthest) + " m");
            shot("01-hull-fire-at-rest");
         }
      );
      step(10, mc -> server(s -> s.overworld().getEntity(hull).discard()));
      step(80, mc -> server(s -> {
         ServerLevel level = s.overworld();
         int cx = (int)Math.floor(640.0) >> 4;

         for (int x = cx - 1; x <= cx + 1; x++) {
            for (int z = -1; z <= 1; z++) {
               level.setChunkForced(x, z, true);
            }
         }

         HumveeEntity v = HumveeEntity.spawn(level, 640.0, ground + 0.4, 0.0, 90.0F, HumveeVariant.M1167_MK19, HumveeLivery.GREEN);
         if (v == null) {
            throw new IllegalStateException("shooter spawn");
         } else {
            shooter = v.getUUID();
            teleport(s, 0.0, -4.0);
         }
      }));
      step(1, mc -> {
         check(client(shooter, HumveeEntity.class) == null, "the shooter 640 m away is not tracked by this client");
         notes.add("before far M2: impacts=" + VehicleParticleClient.diagnostics().impacts() + " " + new TreeMap<String, Long>(ProjectileClient.diagnostics()));
         before = VehicleParticleClient.diagnostics().impacts();
         server(s -> fire(s, HumveeWeaponSystem.Weapon.M2, new Vec3(4.0, ground, 18.0)));
      });
      step(40, mc -> {});
      step(110, mc -> {
         long after = VehicleParticleClient.diagnostics().impacts();
         notes.add("after far M2: impacts=" + after + " " + new TreeMap<String, Long>(ProjectileClient.diagnostics()));
         check(after > before, "the far M2 round's impact is seen by the player at the point (" + (after - before) + " impacts)");
         before = VehicleParticleClient.diagnostics().impacts();
         server(s -> fire(s, HumveeWeaponSystem.Weapon.MK19, new Vec3(4.0, ground, 22.0)));
      });
      step(1, mc -> {
         long after = VehicleParticleClient.diagnostics().impacts();
         notes.add("after far Mk 19: impacts=" + after + " " + new TreeMap<String, Long>(ProjectileClient.diagnostics()));
         check(after > before, "the far Mk 19 grenade's burst is seen by the player at the point");
         check(VehicleParticleClient.referenceDebris(new Vec3(4.0, ground, 22.0), 12.0).near() > 0, "burst smoke around the point");
         shot("02-far-mk19-burst");
      });
      step(60, mc -> server(s -> teleport(s, -300.0, 22.0)));
      step(100, mc -> {
         watched = new Vec3(4.0, ground, 100.0);
         watchedNear = 0;
         watchedAt = -1;
         firedAt = ticks;
         before = VehicleParticleClient.diagnostics().impacts();
         server(s -> fire(s, HumveeWeaponSystem.Weapon.MK19, new Vec3(4.0, ground, 100.0)));
      });
      step(
         60,
         mc -> {
            notes.add(
               "300 m: impacts "
                  + (VehicleParticleClient.diagnostics().impacts() - before)
                  + ", seen "
                  + (watchedAt < 0 ? "never" : watchedAt - firedAt + " ticks after the shot")
                  + ", "
                  + watchedNear
                  + " particles, "
                  + new TreeMap<String, Long>(ProjectileClient.diagnostics())
            );
            check(watchedNear > 0, "a burst 300 m away is seen as it happens");
            watched = null;
            server(s -> teleport(s, -600.0, 22.0));
         }
      );
      step(62, mc -> {
         lateBefore = count("late_effects");
         server(s -> fire(s, HumveeWeaponSystem.Weapon.MK19, new Vec3(4.0, ground, 100.0)));
      });
      step(10, mc -> server(s -> teleport(s, 0.0, 60.0)));
      step(1, mc -> {
         long late = count("late_effects") - lateBefore;
         VehicleParticleClient.DebrisState d = VehicleParticleClient.referenceDebris(new Vec3(4.0, ground, 100.0), 40.0);
         notes.add("late: effects " + late + ", particles " + count("late_particles") + ", near " + d.near());
         check(late > 0L, "the burst that landed while the player was 600 m away is sent when the player comes back");
         check(d.near() > 0, "its smoke is there, at its age (" + d.near() + " particles)");
         shot("03-late-burst-smoke");
      });
      step(60, mc -> server(s -> teleport(s, 4.0, -87.0)));
      step(30, mc -> {
         deferredBefore = count("deferred_played");
         server(s -> {
            HumveeEntity h = HumveeEntity.spawn(s.overworld(), 4.0, ground + 0.4, 58.0, 0.0F, HumveeVariant.M1167, HumveeLivery.GREEN);
            if (h == null) {
               throw new IllegalStateException("second hull spawn");
            } else {
               MountedWeapons.destroyed(h);
               h.discard();
            }
         });
      });
      step(30, mc -> {
         check(count("deferred_effects") > 0L, "the destroyed hull beyond particle range is held");
         server(s -> teleport(s, 4.0, 40.0));
      });
      step(5, mc -> {
         check(count("deferred_played") > deferredBefore, "and played when the player comes within range");
         check(VehicleParticleClient.referenceDebris(new Vec3(4.0, ground, 58.0), 30.0).near() > 0, "its fire and smoke are there");
         shot("04-deferred-hull-fire");
      });
      step(5, mc -> {
         notes.add("particle counts: " + new TreeMap<String, Long>(VehicleParticleClient.diagnostics().emitted()));
         notes.add("projectile diagnostics: " + new TreeMap<String, Long>(ProjectileClient.diagnostics()));
         finish("PASS: " + notes.stream().filter(n -> n.startsWith("ok: ")).count() + " checks", mc);
      });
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

            if (watched != null) {
               int near = VehicleParticleClient.referenceDebris(watched, 40.0).near();
               if (near > 0 && watchedAt < 0) {
                  watchedAt = ticks;
               }

               watchedNear = Math.max(watchedNear, near);
            }

            if (ticks > 6000) {
               throw new IllegalStateException("impact effects smoke timeout, step " + index);
            }

            if (destroyedAt > 0L && restedAt < 0L && hullPoint != null) {
               VehicleParticleClient.DebrisState d = VehicleParticleClient.referenceDebris(hullPoint, 30.0);
               furthest = Math.max(furthest, d.furthest());
               if (ticks > destroyedAt + 2L && d.burning() > 0 && d.grounded() == d.burning() && d.fastest() < 0.01) {
                  restedAt = ticks;
               }
            }

            if (stage == 0 && mc.getOverlay() == null && IvfClientEvents.shader() != null) {
               mc.options.renderDistance().set(6);
               mc.options.simulationDistance().set(6);
               mc.options.pauseOnLostFocus = false;
               mc.options.framerateLimit().set(60);
               mc.options.enableVsync().set(false);
               mc.options.particles().set(ParticleStatus.ALL);
               mc.getTutorial().setStep(TutorialSteps.NONE);
               GameRules rules = new GameRules();
               ((BooleanValue)rules.getRule(GameRules.RULE_DOMOBSPAWNING)).set(false, null);
               ((BooleanValue)rules.getRule(GameRules.RULE_DAYLIGHT)).set(false, null);
               LevelSettings settings = new LevelSettings(
                  "IVF impact effects", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
               );
               mc.createWorldOpenFlows()
                  .createFreshLevel(
                     "ivf-impact-" + System.currentTimeMillis(),
                     settings,
                     new WorldOptions(1167L, false, false),
                     r -> ((WorldPreset)r.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT)).createWorldDimensions()
                  );
               stage = 1;
               since = ticks;
               build();
            } else if (stage == 1 && mc.player != null && mc.hasSingleplayerServer()) {
               server(s -> {
                  ServerLevel level = s.overworld();
                  ground = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 0, 8);
                  level.setDayTime(6000L);
                  player(s).getAbilities().flying = true;
                  player(s).onUpdateAbilities();
                  teleport(s, 0.0, -6.0);
               });
               stage = 2;
               since = ticks;
            } else if (stage == 2 && action.isDone() && ticks - since > 80) {
               stage = 3;
            } else if (stage == 3 && ticks >= wait && pending == null && (action == null || action.isDone()) && index < SCRIPT.size()) {
               SCRIPT.get(index++).accept(mc);
            }
         } catch (Throwable var4) {
            var4.printStackTrace();
            finish("FAIL: " + var4 + " step=" + index, mc);
         }
      }
   }

   @SubscribeEvent
   public static void frame(RenderTickEvent event) {
      if (ENABLED && !done && pending != null && event.phase == Phase.END) {
         try {
            Files.createDirectories(output());
            NativeImage image = Screenshot.takeScreenshot(Minecraft.getInstance().getMainRenderTarget());

            try {
               image.writeToFile(output().resolve(pending + ".png"));
            } catch (Throwable var5) {
               if (image != null) {
                  try {
                     image.close();
                  } catch (Throwable var4) {
                     var5.addSuppressed(var4);
                  }
               }

               throw var5;
            }

            if (image != null) {
               image.close();
            }

            notes.add("shot: " + pending);
            pending = null;
         } catch (Exception var6) {
            finish("FAIL: " + var6, Minecraft.getInstance());
         }
      }
   }

   private static void finish(String result, Minecraft mc) {
      done = true;

      try {
         Files.createDirectories(output());
         Files.writeString(output().resolve("result.txt"), result + "\n");
         Files.write(output().resolve("notes.txt"), notes);
      } catch (Exception var3) {
         throw new RuntimeException(var3);
      }

      System.out.println("IVF IMPACT EFFECTS " + result);
      mc.stop();
   }
}
