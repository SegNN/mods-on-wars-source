package ivf.forge.aircraft.client;

import com.mojang.blaze3d.platform.NativeImage;
import ivf.aircraft.Su25Points;
import ivf.aircraft.Su25SightPicture;
import ivf.aircraft.stores.Loadout;
import ivf.aircraft.stores.StoreAerodynamics;
import ivf.aircraft.stores.StoreBallistics;
import ivf.aircraft.stores.StoreCatalog;
import ivf.aircraft.stores.StoreType;
import ivf.aircraft.stores.Su25Armament;
import ivf.aircraft.weapons.ReleaseMode;
import ivf.aircraft.weapons.Terrain;
import ivf.forge.IvfClientConfig;
import ivf.forge.aircraft.Su25Assembly;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.Su25Weapons;
import ivf.forge.aircraft.weapons.AircraftLock;
import ivf.forge.aircraft.weapons.AircraftWeaponNetwork;
import ivf.forge.aircraft.weapons.client.AircraftWeaponsClient;
import ivf.forge.client.IvfClientEvents;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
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
import net.minecraftforge.common.ForgeConfigSpec.EnumValue;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class Su25WeaponsSmoke {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.su25WeaponsSmoke");
   private static final double K = 4.0;
   private static int stage;
   private static int ticks;
   private static int since;
   private static int index;
   private static int wait;
   private static int deadline;
   private static int mark;
   private static int throttleUntil;
   private static int boardAt = -1;
   private static UUID current;
   private static UUID target;
   private static boolean done;
   private static int groundY;
   private static volatile Vec3 impact;
   private static volatile float hull0 = -1.0F;
   private static volatile float hull1 = -1.0F;
   private static CompletableFuture<?> action;
   private static final List<Consumer<Minecraft>> SCRIPT = new ArrayList<>();
   private static final List<String> LOG = new ArrayList<>();
   private static IvfClientConfig.FlightMode chosen;

   private Su25WeaponsSmoke() {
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
      if (mc.level != null && current != null) {
         for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof Su25Entity s && s.getUUID().equals(current)) {
               return s;
            }
         }

         return null;
      } else {
         return null;
      }
   }

   private static Su25Entity aircraft(MinecraftServer s) {
      return current == null ? null : (Su25Entity)s.overworld().getEntity(current);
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
      System.out.println("IVF SU25 WEAPONS " + line);
   }

   private static String f(String pattern, Object... values) {
      return String.format(Locale.ROOT, pattern, values);
   }

   private static Terrain terrain(ServerLevel level) {
      return (x, z) -> {
         int bx = (int)Math.floor(x);
         int bz = (int)Math.floor(z);
         return level.hasChunk(bx >> 4, bz >> 4) ? level.getHeight(Types.MOTION_BLOCKING, bx, bz) : Double.NaN;
      };
   }

   private static void load(ServerLevel level, double x0, double z0, double x1, double z1) {
      for (int cx = (int)Math.floor(Math.min(x0, x1)) >> 4; cx <= (int)Math.floor(Math.max(x0, x1)) >> 4; cx++) {
         for (int cz = (int)Math.floor(Math.min(z0, z1)) >> 4; cz <= (int)Math.floor(Math.max(z0, z1)) >> 4; cz++) {
            level.getChunk(cx, cz);
         }
      }
   }

   private static void scene(double x, double height, double z, Vec3 direction, Map<Integer, StoreType> stores, StoreType selected, ReleaseMode mode) {
      Minecraft mc = Minecraft.getInstance();
      UUID uuid = mc.player.getUUID();
      server(s -> {
         ServerLevel level = s.overworld();
         Su25Entity old = aircraft(s);
         ServerPlayer player = s.getPlayerList().getPlayer(uuid);
         if (old != null) {
            player.stopRiding();
            old.discard();
         }

         load(level, x - 32.0, z - 32.0, x + 32.0, z + 220.0);
         player.connection.teleport(x, groundY + height + 4.0, z, 0.0F, 0.0F);
         Su25Entity e = Su25Entity.spawn(level, x, groundY + height, z, 0.0F);
         if (e == null) {
            throw new IllegalStateException("Su-25 spawn failed");
         } else {
            current = e.getUUID();

            for (Entry<Integer, StoreType> hung : stores.entrySet()) {
               e.hang(hung.getKey(), Loadout.Slot.full(hung.getValue()));
            }

            e.assembly().launchAlong(direction.normalized().multiply(25.0));
            e.weapons().select(selected);
            e.weapons().mode(mode);
         }
      });
      boardAt = ticks + 5;
      mc.options.setCameraType(CameraType.FIRST_PERSON);
      Su25Client.inspect = null;
      wait = ticks + 20;
      throttleUntil = ticks + 20;
   }

   private static void stand(Vec3 eye, Vec3 at) {
      Minecraft mc = Minecraft.getInstance();
      UUID uuid = mc.player.getUUID();
      Su25Client.inspect = null;
      mc.options.setCameraType(CameraType.FIRST_PERSON);
      server(s -> {
         ServerPlayer player = s.getPlayerList().getPlayer(uuid);
         player.stopRiding();
         player.getAbilities().flying = true;
         player.onUpdateAbilities();
         Vec3 d = at.subtract(eye).normalized();
         float yaw = (float)Math.toDegrees(Math.atan2(-d.x(), d.z()));
         float pitch = (float)Math.toDegrees(-Math.asin(Math.max(-1.0, Math.min(1.0, d.y()))));
         player.connection.teleport(eye.x(), eye.y() - player.getEyeHeight(), eye.z(), yaw, pitch);
      });
      wait = ticks + 4;
   }

   private static Bmp2Entity bmp(ServerLevel level, double x, double z) {
      load(level, x - 16.0, z - 16.0, x + 16.0, z + 16.0);
      Bmp2Entity b = Bmp2Entity.spawn(level, x, groundY, z, 0.0F);
      if (b == null) {
         throw new IllegalStateException("BMP-2 spawn failed");
      } else {
         target = b.getUUID();
         return b;
      }
   }

   private static float hull(MinecraftServer s) {
      return (target == null ? null : s.overworld().getEntity(target)) instanceof Bmp2Entity v ? v.hullHealth() : -1.0F;
   }

   private static boolean waitBurst() {
      if (AircraftWeaponsClient.bursts() <= mark && ticks < deadline) {
         index--;
         return true;
      } else {
         return false;
      }
   }

   private static void expect(boolean ok, String what) {
      if (!ok) {
         throw new IllegalStateException(what);
      } else {
         log("ok: " + what);
      }
   }

   private static Su25SightPicture sight() {
      return Su25Hud.last;
   }

   private static void build() {
      SCRIPT.add(mc -> {
         EnumValue<IvfClientConfig.FlightMode> mode = IvfClientConfig.flightMode(false);
         chosen = (IvfClientConfig.FlightMode)mode.get();
         mode.set(IvfClientConfig.FlightMode.REALISTIC);
      });
      SCRIPT.add(mc -> scene(0.0, 60.0, -125.0, new Vec3(0.0, -59.0, 165.0), Map.of(), null, ReleaseMode.PAIR));
      SCRIPT.add(mc -> server(s -> {
         Su25Entity e = aircraft(s);
         BodyState root = e.assembly().owner().physics().state(e.assembly().fuselage());
         Vec3 muzzle = root.worldPoint(Su25Points.CANNON);
         Vec3 v = root.rotation().rotate(Su25Armament.GUN_AXIS).multiply(870.0).add(root.pointVelocity(muzzle));
         Vec3 at = StoreBallistics.roundImpact(muzzle, v, terrain(s.overworld()), 3.0, 0.05);
         if (at == null) {
            throw new IllegalStateException("the rounds meet no ground");
         } else {
            Vec3 nose = root.rotation().rotate(Vec3.Z);
            Vec3 d = new Vec3(nose.x(), 0.0, nose.z()).normalized();
            Bmp2Entity b = bmp(s.overworld(), at.x() + d.x() * 14.0, at.z() + d.z() * 14.0);
            hull0 = b.hullHealth();
         }
      }));
      SCRIPT.add(mc -> wait = ticks + 10);
      SCRIPT.add(
         mc -> {
            Su25SightPicture p = sight();
            log(
               "gun run: sight "
                  + (
                     p == null
                        ? "none"
                        : p.mode() + f(" pipper %.0f/%.0f mrad at %.0f m, rounds %d", p.gunAzimuth(), p.gunElevation(), p.gunRange(), p.gunRounds())
                  )
            );
            capture("weapons-gun-pipper", mc);
            expect(p != null && p.mode() == Su25SightPicture.Mode.GUN && p.hasGunPipper(), "the gun's pipper is on the sight");
            Su25Client.GUN.setDown(true);
            wait = ticks + 8;
         }
      );
      SCRIPT.add(mc -> {
         capture("weapons-gun-run", mc);
         wait = ticks + 8;
      });
      SCRIPT.add(mc -> {
         capture("weapons-gun-impacts", mc);
         Su25Client.GUN.setDown(false);
         wait = ticks + 10;
      });
      SCRIPT.add(
         mc -> {
            AircraftWeaponNetwork.Status st = AircraftWeaponsClient.status(live().getId());
            log("gun run: status " + st);
            expect(
               st != null && st.gunRounds() < 250 && st.gunRounds() > 150, "the rounds fired are counted on the client: " + (st == null ? "?" : st.gunRounds())
            );
            server(s -> hull1 = hull(s));
            wait = ticks + 2;
         }
      );
      SCRIPT.add(mc -> log(f("gun run: the BMP-2 under the pipper %.0f -> %.0f", hull0, hull1)));
      SCRIPT.add(
         mc -> scene(
            0.0, 170.0, -110.0, new Vec3(0.0, -1.0, 1.0), Map.of(4, StoreCatalog.FAB_500, 5, StoreCatalog.FAB_500), StoreCatalog.FAB_500, ReleaseMode.SINGLE
         )
      );
      SCRIPT.add(
         mc -> {
            Su25SightPicture p = sight();
            log(
               "ccip: sight "
                  + (
                     p == null
                        ? "none"
                        : p.mode()
                           + f(
                              " impact %.0f/%.0f mrad at %.0f m in %.1f s, fall line %d points, fuze arms %s",
                              p.impactAzimuth(),
                              p.impactElevation(),
                              p.impactRange(),
                              p.impactTime(),
                              p.fallPoints(),
                              p.fuzeArms()
                           )
                  )
            );
            capture("weapons-ccip", mc);
            expect(
               p != null && p.mode() == Su25SightPicture.Mode.BOMB && p.hasImpact() && p.fuzeArms() && p.fallPoints() > 2,
               "the CCIP and its fall line are on the sight"
            );
            server(
               s -> {
                  Su25Entity e = aircraft(s);
                  ServerLevel level = s.overworld();
                  BodyState root = e.assembly().owner().physics().state(e.assembly().fuselage());
                  int station = Su25Weapons.next(e.loadout(), StoreCatalog.FAB_500, ReleaseMode.SINGLE);
                  Vec3 centre = e.assembly().storeCentre(station);
                  Vec3 v = root.pointVelocity(centre).add(root.rotation().rotate(new Vec3(0.0, -1.5, 0.0)));
                  StoreBallistics.Fall fall = StoreBallistics.fall(
                     StoreCatalog.FAB_500, StoreCatalog.FAB_500.roundMass(), centre, v, StoreAerodynamics.isa(63.0), terrain(level), 30.0, 0.25
                  );
                  if (!fall.lands()) {
                     throw new IllegalStateException("no impact predicted");
                  } else {
                     impact = fall.impact();
                     bmp(level, impact.x() + 8.0, impact.z());
                     hull0 = hull(s);
                     if (e.weapons().release() != 1) {
                        throw new IllegalStateException("the bomb did not go");
                     }
                  }
               }
            );
            mark = AircraftWeaponsClient.bursts();
            wait = ticks + 6;
         }
      );
      SCRIPT.add(mc -> {
         Su25Client.inspect = new Vec3[]{new Vec3(-9.0, 3.0, -22.0), new Vec3(1.0, -2.0, 0.0)};
         mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         wait = ticks + 4;
      });
      SCRIPT.add(mc -> {
         capture("weapons-bomb-release", mc);
         Vec3 at = impact;
         stand(at.add(new Vec3(-55.0, 18.0, -35.0)), at.add(new Vec3(4.0, 2.0, 0.0)));
         deadline = ticks + 200;
      });
      SCRIPT.add(mc -> {
         if (!waitBurst()) {
            wait = ticks + 2;
         }
      });
      SCRIPT.add(mc -> {
         capture("weapons-bomb-explosion", mc);
         wait = ticks + 20;
      });
      SCRIPT.add(mc -> {
         capture("weapons-bomb-smoke", mc);
         expect(AircraftWeaponsClient.bursts() > mark, "the bomb's burst is drawn");
         server(s -> hull1 = hull(s));
         wait = ticks + 2;
      });
      SCRIPT.add(mc -> {
         log(f("bomb: the BMP-2 8 m beside the impact %.0f -> %.0f", hull0, hull1));
         expect(hull1 >= 0.0F && hull1 < hull0, "the BMP-2 beside the burst is hurt");
      });
      SCRIPT.add(
         mc -> scene(0.0, 50.0, -60.0, new Vec3(0.0, -0.466, 1.0), Map.of(1, StoreCatalog.B_8M1, 8, StoreCatalog.B_8M1), StoreCatalog.B_8M1, ReleaseMode.SALVO)
      );
      SCRIPT.add(mc -> {
         Su25SightPicture p = sight();
         log("rockets: sight " + (p == null ? "none" : p.mode() + f(" impact at %.0f m in %.1f s, %d rockets", p.impactRange(), p.impactTime(), p.count())));
         expect(p != null && p.mode() == Su25SightPicture.Mode.ROCKET && p.count() == 40, "the rockets are selected, 40 of them");
         mark = AircraftWeaponsClient.bursts();
         Su25Client.RELEASE.setDown(true);
         wait = ticks + 5;
      });
      SCRIPT.add(mc -> {
         capture("weapons-rocket-salvo", mc);
         Su25Client.inspect = new Vec3[]{new Vec3(-12.0, 4.0, -14.0), new Vec3(0.0, -2.0, 25.0)};
         mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         wait = ticks + 4;
      });
      SCRIPT.add(mc -> {
         capture("weapons-rocket-trails", mc);
         Su25Client.RELEASE.setDown(false);
         deadline = ticks + 120;
      });
      SCRIPT.add(mc -> {
         if (!waitBurst()) {
            wait = ticks + 8;
         }
      });
      SCRIPT.add(mc -> {
         capture("weapons-rocket-impacts", mc);
         AircraftWeaponNetwork.Status st = AircraftWeaponsClient.status(live().getId());
         log("rockets: status " + st);
         expect(st != null && st.count() < 40 && st.count() >= 20, "the pods' count went down: " + (st == null ? "?" : st.count()));
         expect(AircraftWeaponsClient.bursts() > mark, "the rockets' bursts are drawn");
      });
      SCRIPT.add(mc -> server(s -> {
         Su25Entity old = aircraft(s);
         if (old != null) {
            old.getPassengers().forEach(Entity::stopRiding);
            old.discard();
            current = null;
         }

         bmp(s.overworld(), 20.0, 70.0);
         hull0 = hull(s);
      }));
      SCRIPT.add(mc -> scene(0.0, 90.0, -160.0, new Vec3(0.0, 0.0, 1.0), Map.of(3, StoreCatalog.KH_25ML), StoreCatalog.KH_25ML, ReleaseMode.SINGLE));
      SCRIPT.add(mc -> {
         server(s -> {
            Entity b = s.overworld().getEntity(target);
            aircraft(s).weapons().lock(AircraftLock.Lock.of(b, false));
         });
         wait = ticks + 6;
      });
      SCRIPT.add(
         mc -> {
            Su25SightPicture p = sight();
            log(
               "guided: sight "
                  + (p == null ? "none" : p.mode() + " lock " + p.lock() + f(" at %.0f/%.0f mrad, %.0f m", p.lockAzimuth(), p.lockElevation(), p.lockRange()))
            );
            capture("weapons-guided-lock", mc);
            expect(
               p != null && p.mode() == Su25SightPicture.Mode.GUIDED_GROUND && p.lock() == Su25SightPicture.Lock.GROUND && p.hasLockMarker(),
               "the lock is on the sight"
            );
            mark = AircraftWeaponsClient.bursts();
            server(s -> {
               if (aircraft(s).weapons().release() != 1) {
                  throw new IllegalStateException("the missile did not go");
               }
            });
            wait = ticks + 5;
         }
      );
      SCRIPT.add(mc -> {
         Su25Client.inspect = new Vec3[]{new Vec3(-8.0, 3.0, -16.0), new Vec3(1.0, -2.0, 10.0)};
         mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         wait = ticks + 3;
      });
      SCRIPT.add(mc -> {
         capture("weapons-guided-launch", mc);
         stand(new Vec3(-18.0, groundY + 14, 40.0), new Vec3(20.0, groundY + 1.5, 70.0));
         deadline = ticks + 200;
      });
      SCRIPT.add(mc -> {
         if (!waitBurst()) {
            wait = ticks + 2;
         }
      });
      SCRIPT.add(mc -> {
         capture("weapons-guided-hit", mc);
         wait = ticks + 15;
      });
      SCRIPT.add(mc -> {
         capture("weapons-guided-smoke", mc);
         server(s -> hull1 = hull(s));
         wait = ticks + 2;
      });
      SCRIPT.add(mc -> {
         log(f("guided: the locked BMP-2 %.0f -> %.0f", hull0, hull1));
         expect(hull1 < hull0, "the Kh-25ML hits the locked BMP-2");
      });
      SCRIPT.add(
         mc -> finish("PASS: gun run, CCIP, a bomb's release and burst, a rocket salvo and a guided hit; bursts drawn " + AircraftWeaponsClient.bursts(), mc)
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

            if (ticks > 8000) {
               throw new IllegalStateException("Su-25 weapons smoke timeout stage " + stage + " step " + index);
            }

            if (boardAt >= 0 && ticks >= boardAt && action.isDone() && live() != null) {
               boardAt = -1;
               UUID uuid = mc.player.getUUID();
               server(s -> {
                  Su25Entity e = aircraft(s);
                  if (e == null || !e.mount(s.getPlayerList().getPlayer(uuid))) {
                     throw new IllegalStateException("mount");
                  }
               });
            }

            if (stage == 3 && ticks <= wait && live() != null && ticks % 2 == 0) {
               Su25Entity c = live();
               IntegratedServer s = mc.getSingleplayerServer();
               UUID id = current;
               log("trace c " + trace(c) + " realistic " + Su25Client.realistic() + " ground " + groundY);
               s.execute(() -> {
                  if (s.overworld().getEntity(id) instanceof Su25Entity v) {
                     System.out.println("IVF SU25 WEAPONS trace s " + trace(v));
                  }
               });
            }

            if (stage == 0 && mc.getOverlay() == null && IvfClientEvents.shader() != null) {
               mc.options.renderDistance().set(10);
               mc.options.simulationDistance().set(10);
               mc.options.pauseOnLostFocus = false;
               mc.options.framerateLimit().set(60);
               mc.options.enableVsync().set(false);
               mc.getTutorial().setStep(TutorialSteps.NONE);
               GameRules rules = new GameRules();
               ((BooleanValue)rules.getRule(GameRules.RULE_DOMOBSPAWNING)).set(false, null);
               ((BooleanValue)rules.getRule(GameRules.RULE_DAYLIGHT)).set(false, null);
               LevelSettings settings = new LevelSettings(
                  "IVF Su-25 weapons", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
               );
               mc.createWorldOpenFlows()
                  .createFreshLevel(
                     "ivf-su25-weapons-" + System.currentTimeMillis(),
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
                  load(level, -64.0, -200.0, 64.0, 120.0);
                  groundY = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 0, 0);
                  level.setDayTime(6000L);
               });
               mc.options.hideGui = false;
               stage = 2;
               since = ticks;
            } else if (stage == 2 && action.isDone() && ticks - since > 60) {
               stage = 3;
            } else if (stage == 3 && ticks >= wait && (action == null || action.isDone())) {
               if (index >= SCRIPT.size()) {
                  return;
               }

               Consumer<Minecraft> step = SCRIPT.get(index++);
               step.accept(mc);
            }
         } catch (Throwable var5) {
            var5.printStackTrace();
            finish("FAIL: " + var5 + " step=" + index, mc);
         }
      }
   }

   private static String trace(Su25Entity e) {
      Su25Assembly a = e.assembly();
      if (a == null) {
         return "no assembly";
      } else {
         BodyState r = a.owner().physics().state(a.fuselage());
         Vec3 n = r.rotation().rotate(Vec3.Z);
         Vec3 v = r.linearVelocity();
         return f(
            "y %.1f nose %.1f path %.1f speed %.1f",
            r.position().y(),
            Math.toDegrees(Math.asin(n.y())),
            Math.toDegrees(Math.atan2(v.y(), Math.hypot(v.x(), v.z()))),
            v.length()
         );
      }
   }

   private static void finish(String result, Minecraft mc) {
      done = true;
      if (chosen != null) {
         IvfClientConfig.flightMode(false).set(chosen);
      }

      Su25Client.inspect = null;
      Su25Client.GUN.setDown(false);
      Su25Client.RELEASE.setDown(false);
      Su25Client.THROTTLE_UP.setDown(false);

      try {
         Files.createDirectories(output());
         if (result.startsWith("FAIL")) {
            capture("weapons-failure", mc);
         }

         LOG.add(result);
         Files.writeString(output().resolve("weapons-result.txt"), String.join("\n", LOG) + "\n");
      } catch (Exception var3) {
         throw new RuntimeException(var3);
      }

      System.out.println("IVF SU25 WEAPONS " + result);
      mc.stop();
   }
}
