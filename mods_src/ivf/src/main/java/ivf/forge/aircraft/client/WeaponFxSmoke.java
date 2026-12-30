package ivf.forge.aircraft.client;

import com.mojang.blaze3d.platform.NativeImage;
import ivf.aircraft.Su25Points;
import ivf.aircraft.stores.Loadout;
import ivf.aircraft.stores.StoreAerodynamics;
import ivf.aircraft.stores.StoreBallistics;
import ivf.aircraft.stores.StoreCatalog;
import ivf.aircraft.stores.StoreType;
import ivf.aircraft.stores.Su25Armament;
import ivf.aircraft.weapons.Blast;
import ivf.aircraft.weapons.ReleaseMode;
import ivf.aircraft.weapons.Terrain;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.Su25Weapons;
import ivf.forge.aircraft.weapons.AircraftBlast;
import ivf.forge.aircraft.weapons.WeaponFx;
import ivf.forge.aircraft.weapons.client.AircraftWeaponsClient;
import ivf.forge.client.IvfClientEvents;
import ivf.forge.client.audio.WeaponFxAudio;
import ivf.forge.client.particle.VehicleParticleClient;
import ivf.forge.mixin.CameraPositionAccess;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.GraphicsStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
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
import net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles;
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
public final class WeaponFxSmoke {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.weaponFxSmoke");
   private static final double K = 4.0;
   private static int stage;
   private static int ticks;
   private static int since;
   private static int index;
   private static int wait;
   private static int deadline;
   private static int mark;
   private static UUID current;
   private static boolean done;
   private static int groundY;
   private static volatile Vec3 impact;
   private static volatile Vec3 eye;
   private static volatile Vec3 at;
   private static CompletableFuture<?> action;
   private static final List<Consumer<Minecraft>> SCRIPT = new ArrayList<>();
   private static final List<String> LOG = new ArrayList<>();
   private static final List<Double> FRAMES = new ArrayList<>();
   private static long lastFrame;
   private static String scene = "setup";
   private static int particles0;
   private static int flashes;
   private static Map<String, Long> sounds0 = Map.of();
   private static final List<String> WARNINGS = new ArrayList<>();
   private static final double SAND_X = 160.0;
   private static final double SAND_Z = 40.0;
   private static final double POOL_X = -160.0;
   private static final double POOL_Z = 40.0;
   private static final double HALF = 20.0;

   private WeaponFxSmoke() {
   }

   private static Path output() {
      return Path.of(System.getProperty("ivf.trackedReport")).resolve("weapon-fx");
   }

   private static void server(Consumer<MinecraftServer> job) {
      IntegratedServer s = Minecraft.getInstance().getSingleplayerServer();
      action = CompletableFuture.runAsync(() -> job.accept(s), s);
   }

   private static Su25Entity aircraft(MinecraftServer s) {
      return current == null ? null : (Su25Entity)s.overworld().getEntity(current);
   }

   private static void log(String line) {
      LOG.add(line);
      System.out.println("IVF WEAPON FX " + line);
   }

   private static String f(String pattern, Object... values) {
      return String.format(Locale.ROOT, pattern, values);
   }

   private static void expect(boolean ok, String what) {
      if (!ok) {
         throw new IllegalStateException(what);
      } else {
         log("ok: " + what);
      }
   }

   private static void warn(boolean ok, String what) {
      if (ok) {
         log("ok: " + what);
      } else {
         WARNINGS.add(what);
         log("WARN: " + what);
      }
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

   private static Vec3 ground(double x, double z) {
      return new Vec3(x, groundY, z);
   }

   private static void begin(String name) {
      scene = name;
      FRAMES.clear();
      particles0 = AircraftWeaponsClient.burstParticles();
      sounds0 = WeaponFxAudio.diagnostics();
      log("== " + name);
   }

   private static void view(Vec3 e, Vec3 a) {
      eye = e;
      at = a;
      Su25Client.inspect = null;
   }

   private static void capture(String name, Minecraft mc) {
      report(name);

      try {
         Files.createDirectories(output());
         NativeImage image = Screenshot.takeScreenshot(mc.getMainRenderTarget());

         try {
            image.writeToFile(output().resolve("fx-" + name + ".png"));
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

   private static int alive() {
      try {
         return Integer.parseInt(Minecraft.getInstance().particleEngine.countParticles().trim());
      } catch (RuntimeException var1) {
         return -1;
      }
   }

   private static void report(String name) {
      ArrayList<Double> f = new ArrayList<>(FRAMES);
      Collections.sort(f);
      double mean = f.stream().mapToDouble(Double::doubleValue).average().orElse(Double.NaN);
      double p95 = f.isEmpty() ? Double.NaN : f.get((int)Math.min((double)(f.size() - 1), Math.floor(f.size() * 0.95)));
      double max = f.isEmpty() ? Double.NaN : f.get(f.size() - 1);
      VehicleParticleClient.Diagnostics d = VehicleParticleClient.diagnostics();
      Map<String, Long> now = WeaponFxAudio.diagnostics();
      TreeMap<String, Long> played = new TreeMap<>();

      for (Entry<String, Long> e : now.entrySet()) {
         long was = sounds0.getOrDefault(e.getKey(), 0L);
         if (e.getValue() > was) {
            played.put(e.getKey().replace("ivf:weaponfx.", ""), e.getValue() - was);
         }
      }

      log(
         f(
            "picture fx-%s.png: particles alive %d (source budget %d live), made by bursts this scene %d, trails %d, flares %d, bursts %d (late %d), muzzles %d, splashes %d, LOD skipped %d; frames %d mean %.1f ms p95 %.1f max %.1f; shake %.2f; sounds %s",
            name,
            alive(),
            d.live(),
            AircraftWeaponsClient.burstParticles() - particles0,
            VehicleParticleClient.weaponTrails(),
            AircraftWeaponsClient.flares(),
            AircraftWeaponsClient.bursts(),
            AircraftWeaponsClient.lateBursts(),
            AircraftWeaponsClient.muzzles(),
            AircraftWeaponsClient.splashes(),
            d.emitted().getOrDefault("weapon_lod_skipped", 0L),
            f.size(),
            mean,
            p95,
            max,
            AircraftWeaponsClient.shake(),
            played
         )
      );
   }

   private static long played(String key) {
      return WeaponFxAudio.diagnostics().getOrDefault(key, 0L);
   }

   private static boolean waitBurst() {
      if (AircraftWeaponsClient.bursts() <= mark && ticks < deadline) {
         index--;
         return true;
      } else {
         return false;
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

            if (!e.mount(player)) {
               throw new IllegalStateException("mount");
            } else {
               e.assembly().launchAlong(direction.normalized().multiply(25.0));
               e.weapons().select(selected);
               e.weapons().mode(mode);
            }
         }
      });
      mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
      wait = ticks + 20;
   }

   private static void stand(Vec3 e, Vec3 a) {
      Minecraft mc = Minecraft.getInstance();
      UUID uuid = mc.player.getUUID();
      view(e, a);
      mc.options.setCameraType(CameraType.FIRST_PERSON);
      server(s -> {
         ServerPlayer player = s.getPlayerList().getPlayer(uuid);
         player.stopRiding();
         player.getAbilities().flying = true;
         player.onUpdateAbilities();
         load(s.overworld(), e.x() - 48.0, e.z() - 48.0, e.x() + 48.0, e.z() + 48.0);
         player.connection.teleport(e.x(), e.y() - player.getEyeHeight(), e.z(), 0.0F, 0.0F);
      });
      wait = ticks + 4;
   }

   private static void drop() {
      server(s -> {
         Su25Entity old = aircraft(s);
         if (old != null) {
            old.getPassengers().forEach(Entity::stopRiding);
            old.discard();
            current = null;
         }
      });
   }

   private static void blast(Vec3 p, Blast blast, WeaponFx.Warhead look, boolean ground) {
      server(s -> {
         load(s.overworld(), p.x() - 24.0, p.z() - 24.0, p.x() + 24.0, p.z() + 24.0);
         AircraftBlast.detonate(s.overworld(), null, null, p, blast, 0.0, ground, look);
      });
   }

   private static void pictures(String name, boolean twenty) {
      SCRIPT.add(mc -> {
         if (!waitBurst()) {
            wait = ticks + 2;
         }
      });
      SCRIPT.add(mc -> {
         capture(name + "-0.1s", mc);
         wait = ticks + 18;
      });
      SCRIPT.add(mc -> {
         capture(name + "-1s", mc);
         wait = ticks + 80;
      });
      SCRIPT.add(mc -> {
         capture(name + "-5s", mc);
         wait = ticks + (twenty ? 300 : 2);
      });
      if (twenty) {
         SCRIPT.add(mc -> {
            capture(name + "-20s", mc);
            wait = ticks + 2;
         });
      }
   }

   private static void build() {
      SCRIPT.add(mc -> {
         begin("bomb-near-grass");
         scene(0.0, 150.0, -300.0, new Vec3(0.0, 0.0, 1.0), Map.of(4, StoreCatalog.FAB_500, 5, StoreCatalog.FAB_500), StoreCatalog.FAB_500, ReleaseMode.SINGLE);
         view(null, null);
         Su25Client.inspect = new Vec3[]{new Vec3(-9.0, 3.0, -22.0), new Vec3(1.0, -2.0, 0.0)};
      });
      SCRIPT.add(
         mc -> server(
            s -> {
               Su25Entity e = aircraft(s);
               ServerLevel level = s.overworld();
               BodyState root = e.assembly().owner().physics().state(e.assembly().fuselage());
               int station = Su25Weapons.next(e.loadout(), StoreCatalog.FAB_500, ReleaseMode.SINGLE);
               Vec3 centre = e.assembly().storeCentre(station);
               Vec3 v = root.pointVelocity(centre).add(root.rotation().rotate(new Vec3(0.0, -1.5, 0.0)));
               load(level, -48.0, -300.0, 48.0, 700.0);
               StoreBallistics.Fall fall = StoreBallistics.fall(
                  StoreCatalog.FAB_500, StoreCatalog.FAB_500.roundMass(), centre, v, StoreAerodynamics.isa(63.0), terrain(level), 30.0, 0.25
               );
               if (!fall.lands()) {
                  throw new IllegalStateException("no impact predicted");
               } else {
                  impact = fall.impact();
                  if (e.weapons().release() != 1) {
                     throw new IllegalStateException("the bomb did not go");
                  }
               }
            }
         )
      );
      SCRIPT.add(mc -> {
         mark = AircraftWeaponsClient.bursts();
         capture("bomb-release", mc);
         Vec3 p = impact;
         log(f("bomb: lands at %.0f, %.0f", p.x(), p.z()));
         stand(p.add(new Vec3(-62.0, 9.0, -42.0)), p.add(new Vec3(0.0, 9.0, 0.0)));
         deadline = ticks + 400;
      });
      SCRIPT.add(mc -> wait = ticks + 40);
      SCRIPT.add(mc -> report("bomb-falling"));
      pictures("bomb-near-grass", true);
      SCRIPT.add(
         mc -> {
            expect(AircraftWeaponsClient.bursts() > mark, "the FAB-500's burst is drawn");
            expect(
               AircraftWeaponsClient.burstParticles() - particles0 > 150,
               "the FAB-500's burst has its layers: " + (AircraftWeaponsClient.burstParticles() - particles0)
            );
            warn(played("voice:ivf:weaponfx.bomb_whistle") > 0L, "the falling bomb's whistle is heard");
            warn(played("played:ivf:weaponfx.blast_heavy_close") > 0L || played("played:ivf:weaponfx.blast_heavy_body") > 0L, "the heavy blast is heard near");
            drop();
         }
      );
      SCRIPT.add(mc -> {
         begin("bomb-far");
         stand(new Vec3(0.0, groundY + 6, 0.0), new Vec3(-60.0, groundY + 12, -222.0));
         mark = AircraftWeaponsClient.bursts();
         wait = ticks + 30;
      });
      SCRIPT.add(mc -> {
         blast(ground(-60.0, -222.0), Su25Armament.FAB_250, WeaponFx.Warhead.FAB250, true);
         deadline = ticks + 60;
      });
      pictures("bomb-far", false);
      SCRIPT.add(
         mc -> warn(played("played:ivf:weaponfx.blast_heavy_far") + played("played:ivf:weaponfx.blast_far") > 0L, "the far burst is heard as a distant one")
      );
      SCRIPT.add(mc -> {
         begin("bomb-sand");
         Vec3 c = ground(160.0, 40.0);
         stand(c.add(new Vec3(-55.0, 9.0, -40.0)), c.add(new Vec3(0.0, 8.0, 0.0)));
         mark = AircraftWeaponsClient.bursts();
         wait = ticks + 30;
      });
      SCRIPT.add(mc -> {
         blast(ground(160.0, 40.0), Su25Armament.FAB_250, WeaponFx.Warhead.FAB250, true);
         deadline = ticks + 60;
      });
      pictures("bomb-sand", false);
      SCRIPT.add(mc -> {
         begin("bomb-water");
         Vec3 c = ground(-160.0, 40.0);
         stand(c.add(new Vec3(62.0, 10.0, -50.0)), c.add(new Vec3(0.0, 9.0, 0.0)));
         mark = AircraftWeaponsClient.bursts();
         wait = ticks + 30;
      });
      SCRIPT.add(mc -> {
         blast(ground(-160.0, 40.0), Su25Armament.FAB_500, WeaponFx.Warhead.FAB500, true);
         deadline = ticks + 60;
      });
      pictures("bomb-water", false);
      SCRIPT.add(mc -> warn(played("played:ivf:weaponfx.water_impact") > 0L, "the burst in water is heard as one"));
      SCRIPT.add(mc -> {
         begin("gun-run");
         scene(-160.0, 60.0, -125.0, new Vec3(0.0, -59.0, 165.0), Map.of(), null, ReleaseMode.PAIR);
         view(null, null);
         Su25Client.inspect = new Vec3[]{new Vec3(-5.0, 1.2, 13.0), new Vec3(0.38, 0.09, 6.8)};
      });
      SCRIPT.add(mc -> server(s -> {
         Su25Entity e = aircraft(s);
         ServerLevel level = s.overworld();
         BodyState root = e.assembly().owner().physics().state(e.assembly().fuselage());
         Vec3 muzzle = root.worldPoint(Su25Points.CANNON);
         Vec3 v = root.rotation().rotate(Su25Armament.GUN_AXIS).multiply(870.0).add(root.pointVelocity(muzzle));
         Vec3 hit = StoreBallistics.roundImpact(muzzle, v, terrain(level), 3.0, 0.05);
         if (hit == null) {
            throw new IllegalStateException("the rounds meet no ground");
         } else {
            impact = hit;

            for (int x = -12; x < 12; x++) {
               for (int z = -12; z < 16; z++) {
                  for (int y = 1; y <= 3; y++) {
                     level.setBlock(new BlockPos((int)Math.floor(hit.x()) + x, groundY - y, (int)Math.floor(hit.z()) + z), Blocks.WATER.defaultBlockState(), 2);
                  }
               }
            }
         }
      }));
      SCRIPT.add(mc -> {
         log(f("gun run: the rounds fall at %.0f, %.0f", impact.x(), impact.z()));
         Su25Client.GUN.setDown(true);
         wait = ticks + 5;
      });
      SCRIPT.add(mc -> {
         capture("gun-muzzle", mc);
         Vec3 c = ground(impact.x(), impact.z());
         view(c.add(new Vec3(-34.0, 6.0, -16.0)), c.add(new Vec3(0.0, 1.0, 2.0)));
         wait = ticks + 12;
      });
      SCRIPT.add(mc -> {
         capture("gun-impacts", mc);
         wait = ticks + 12;
      });
      SCRIPT.add(mc -> {
         capture("gun-impacts-late", mc);
         Su25Client.GUN.setDown(false);
         wait = ticks + 8;
      });
      SCRIPT.add(mc -> {
         drop();
         wait = ticks + 22;
      });
      SCRIPT.add(mc -> {
         capture("gun-smoke", mc);
         expect(AircraftWeaponsClient.muzzles() > 0, "the gun's muzzle is drawn: " + AircraftWeaponsClient.muzzles());
         warn(AircraftWeaponsClient.splashes() > 0, "rounds splash in the pool: " + AircraftWeaponsClient.splashes());
         warn(played("voice:ivf:weaponfx.gsh30_loop") > 0L, "the GSh-30-2's burst is heard as its loop");
      });
      SCRIPT.add(mc -> {
         begin("rocket-salvo");
         scene(160.0, 90.0, -130.0, new Vec3(0.0, -0.466, 1.0), Map.of(1, StoreCatalog.B_8M1, 8, StoreCatalog.B_8M1), StoreCatalog.B_8M1, ReleaseMode.SALVO);
         view(null, null);
         Su25Client.inspect = new Vec3[]{new Vec3(-12.0, 4.0, -14.0), new Vec3(0.0, -2.0, 25.0)};
      });
      SCRIPT.add(mc -> {
         mark = AircraftWeaponsClient.bursts();
         Su25Client.RELEASE.setDown(true);
         wait = ticks + 7;
      });
      SCRIPT.add(mc -> {
         capture("rocket-launch", mc);
         Vec3 c = ground(160.0, 40.0);
         view(c.add(new Vec3(-75.0, 22.0, -95.0)), c.add(new Vec3(0.0, 28.0, -60.0)));
         wait = ticks + 6;
      });
      SCRIPT.add(mc -> {
         capture("rocket-trails", mc);
         wait = ticks + 12;
      });
      SCRIPT.add(mc -> {
         capture("rocket-impacts", mc);
         Su25Client.RELEASE.setDown(false);
         drop();
         wait = ticks + 40;
      });
      SCRIPT.add(mc -> {
         capture("rocket-smoke", mc);
         expect(AircraftWeaponsClient.bursts() > mark + 6, "the rockets' bursts are drawn: " + (AircraftWeaponsClient.bursts() - mark));
         wait = ticks + 100;
      });
      SCRIPT.add(mc -> capture("rocket-smoke-7s", mc));
      SCRIPT.add(mc -> {
         begin("missile");
         scene(0.0, 90.0, -160.0, new Vec3(0.0, 0.0, 1.0), Map.of(3, StoreCatalog.KH_25ML), StoreCatalog.KH_25ML, ReleaseMode.SINGLE);
         view(null, null);
         Su25Client.inspect = new Vec3[]{new Vec3(-8.0, 3.0, -16.0), new Vec3(1.0, -2.0, 10.0)};
      });
      SCRIPT.add(mc -> {
         server(s -> aircraft(s).weapons().lockPoint(ground(0.0, 120.0)));
         wait = ticks + 4;
      });
      SCRIPT.add(mc -> {
         mark = AircraftWeaponsClient.bursts();
         server(s -> {
            if (aircraft(s).weapons().release() != 1) {
               throw new IllegalStateException("the missile did not go");
            }
         });
         wait = ticks + 4;
      });
      SCRIPT.add(mc -> {
         capture("missile-launch", mc);
         wait = ticks + 10;
      });
      SCRIPT.add(mc -> {
         capture("missile-plume", mc);
         view(new Vec3(-60.0, groundY + 28, -30.0), new Vec3(0.0, groundY + 32, 50.0));
         wait = ticks + 6;
      });
      SCRIPT.add(mc -> {
         capture("missile-trail", mc);
         view(new Vec3(-50.0, groundY + 14, 70.0), new Vec3(0.0, groundY + 8, 120.0));
         deadline = ticks + 200;
      });
      SCRIPT.add(mc -> {
         if (!waitBurst()) {
            wait = ticks + 3;
         }
      });
      SCRIPT.add(mc -> {
         capture("missile-hit", mc);
         wait = ticks + 60;
      });
      SCRIPT.add(mc -> {
         capture("missile-smoke", mc);
         drop();
      });
      SCRIPT.add(mc -> {
         begin("air-burst");
         stand(new Vec3(-34.0, groundY + 96, 112.0), new Vec3(5.0, groundY + 106, 145.0));
         mark = AircraftWeaponsClient.bursts();
         wait = ticks + 20;
      });
      SCRIPT.add(mc -> {
         blast(new Vec3(0.0, groundY + 110, 150.0), Su25Armament.R73, WeaponFx.Warhead.R73, false);
         deadline = ticks + 60;
      });
      pictures("air-burst", false);
      SCRIPT.add(mc -> {
         mark = AircraftWeaponsClient.bursts();
         blast(new Vec3(30.0, groundY + 95, 130.0), Su25Armament.R60, WeaponFx.Warhead.R60, false);
         deadline = ticks + 60;
      });
      SCRIPT.add(mc -> {
         if (!waitBurst()) {
            wait = ticks + 3;
         }
      });
      SCRIPT.add(mc -> {
         capture("air-burst-r60", mc);
         warn(played("played:ivf:weaponfx.air_far") > 0L, "an air burst is heard as one");
      });
      SCRIPT.add(mc -> {
         begin("flares");
         scene(0.0, 150.0, -300.0, new Vec3(0.0, 0.0, 1.0), Map.of(), null, ReleaseMode.PAIR);
         view(null, null);
         Su25Client.inspect = new Vec3[]{new Vec3(-22.0, -6.0, -46.0), new Vec3(0.0, -8.0, -8.0)};
      });
      SCRIPT.add(mc -> {
         server(s -> aircraft(s).weapons().dropFlares());
         wait = ticks + 6;
      });
      SCRIPT.add(mc -> {
         server(s -> aircraft(s).weapons().dropFlares());
         wait = ticks + 8;
      });
      SCRIPT.add(mc -> {
         capture("flares", mc);
         wait = ticks + 25;
      });
      SCRIPT.add(mc -> {
         capture("flares-later", mc);
         expect(AircraftWeaponsClient.flares() > 0, "the flares burn: " + AircraftWeaponsClient.flares());
         warn(played("played:ivf:weaponfx.flare_pop") > 0L, "the dispenser's pop is heard");
         wait = ticks + 50;
      });
      SCRIPT.add(mc -> {
         capture("flares-trails", mc);
         drop();
      });
      SCRIPT.add(mc -> {
         begin("fancy");
         mc.options.graphicsMode().set(GraphicsStatus.FANCY);
         stand(new Vec3(120.0, groundY + 10, -140.0), new Vec3(120.0, groundY + 8, -220.0));
         mark = AircraftWeaponsClient.bursts();
         wait = ticks + 20;
      });
      SCRIPT.add(mc -> {
         blast(ground(100.0, -220.0), Su25Armament.FAB_250, WeaponFx.Warhead.FAB250, true);
         deadline = ticks + 60;
      });
      SCRIPT.add(mc -> {
         if (!waitBurst()) {
            wait = ticks + 20;
         }
      });
      SCRIPT.add(mc -> {
         capture("fancy", mc);
         flashes = AircraftWeaponsClient.burstParticles() - particles0;
         begin("fast");
         mc.options.graphicsMode().set(GraphicsStatus.FAST);
         mark = AircraftWeaponsClient.bursts();
         wait = ticks + 10;
      });
      SCRIPT.add(mc -> {
         blast(ground(140.0, -220.0), Su25Armament.FAB_250, WeaponFx.Warhead.FAB250, true);
         deadline = ticks + 60;
      });
      SCRIPT.add(mc -> {
         if (!waitBurst()) {
            wait = ticks + 20;
         }
      });
      SCRIPT.add(mc -> {
         capture("fast", mc);
         int fast = AircraftWeaponsClient.burstParticles() - particles0;
         mc.options.graphicsMode().set(GraphicsStatus.FANCY);
         log(f("fancy %d particles, fast %d", flashes, fast));
         warn(fast < flashes, "the fast graphics draw a burst thinner");
      });
      SCRIPT.add(mc -> {
         List<String> missing = WeaponFxAudio.diagnostics().keySet().stream().filter(k -> k.startsWith("missing:")).sorted().toList();
         warn(missing.isEmpty(), "every sound the families name is shipped " + missing);
      });
      SCRIPT.add(
         mc -> finish(
            "PASS: bombs near and far on grass, sand and water, a gun run, a rocket salvo, a missile, air bursts, flares, fast graphics; bursts drawn "
               + AircraftWeaponsClient.bursts()
               + (WARNINGS.isEmpty() ? "" : "; warnings: " + WARNINGS),
            mc
         )
      );
   }

   @SubscribeEvent
   public static void frame(RenderTickEvent event) {
      if (ENABLED && event.phase == Phase.START) {
         long now = System.nanoTime();
         if (lastFrame != 0L && stage == 3) {
            FRAMES.add((now - lastFrame) / 1000000.0);
         }

         lastFrame = now;
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void camera(ComputeCameraAngles event) {
      Vec3 e = eye;
      Vec3 a = at;
      if (ENABLED && e != null && a != null) {
         Vec3 d = a.subtract(e).normalized();
         float yaw = (float)Math.toDegrees(Math.atan2(-d.x(), d.z()));
         float pitch = (float)Math.toDegrees(-Math.asin(Math.max(-1.0, Math.min(1.0, d.y()))));
         event.setYaw(yaw);
         event.setPitch(pitch);
         event.setRoll(0.0F);
         Camera camera = event.getCamera();
         camera.rotation().rotationYXZ((float)Math.toRadians(-yaw), (float)Math.toRadians(pitch), 0.0F);
         camera.getLookVector().set(0.0F, 0.0F, 1.0F).rotate(camera.rotation());
         camera.getUpVector().set(0.0F, 1.0F, 0.0F).rotate(camera.rotation());
         camera.getLeftVector().set(1.0F, 0.0F, 0.0F).rotate(camera.rotation());
         ((CameraPositionAccess)camera).ivfPosition(e.x(), e.y(), e.z());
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

            if (ticks > 12000) {
               throw new IllegalStateException("weapon effects smoke timeout stage " + stage + " step " + index);
            }

            if (stage == 0 && mc.getOverlay() == null && IvfClientEvents.shader() != null) {
               mc.options.renderDistance().set(16);
               mc.options.simulationDistance().set(10);
               mc.options.pauseOnLostFocus = false;
               mc.options.framerateLimit().set(60);
               mc.options.enableVsync().set(false);
               mc.getTutorial().setStep(TutorialSteps.NONE);
               mc.options.graphicsMode().set(GraphicsStatus.FANCY);
               mc.options.particles().set(ParticleStatus.ALL);
               GameRules rules = new GameRules();
               ((BooleanValue)rules.getRule(GameRules.RULE_DOMOBSPAWNING)).set(false, null);
               ((BooleanValue)rules.getRule(GameRules.RULE_DAYLIGHT)).set(false, null);
               ((BooleanValue)rules.getRule(GameRules.RULE_WEATHER_CYCLE)).set(false, null);
               LevelSettings settings = new LevelSettings(
                  "IVF weapon effects", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
               );
               mc.createWorldOpenFlows()
                  .createFreshLevel(
                     "ivf-weapon-fx-" + System.currentTimeMillis(),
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
                  load(level, -200.0, -320.0, 200.0, 160.0);
                  groundY = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 0, 0);
                  level.setDayTime(6000L);

                  for (int x = -20; x < 20.0; x++) {
                     for (int z = -20; z < 20.0; z++) {
                        for (int y = 1; y <= 2; y++) {
                           level.setBlock(new BlockPos(160 + x, groundY - y, 40 + z), Blocks.SAND.defaultBlockState(), 2);
                        }

                        for (int y = 1; y <= 3; y++) {
                           level.setBlock(new BlockPos(-160 + x, groundY - y, 40 + z), Blocks.WATER.defaultBlockState(), 2);
                        }
                     }
                  }
               });
               mc.options.hideGui = false;
               stage = 2;
               since = ticks;
            } else if (stage == 2 && action.isDone() && ticks - since > 60) {
               stage = 3;
               log(f("ground at y %d", groundY));
            } else if (stage == 3 && ticks >= wait && (action == null || action.isDone())) {
               if (index >= SCRIPT.size()) {
                  return;
               }

               Consumer<Minecraft> step = SCRIPT.get(index++);
               step.accept(mc);
            }
         } catch (Throwable var4) {
            var4.printStackTrace();
            finish("FAIL: " + var4 + " step=" + index + " scene=" + scene, mc);
         }
      }
   }

   private static void finish(String result, Minecraft mc) {
      done = true;
      Su25Client.GUN.setDown(false);
      Su25Client.RELEASE.setDown(false);
      at = null;
      eye = null;
      Su25Client.inspect = null;

      try {
         Files.createDirectories(output());
         if (result.startsWith("FAIL")) {
            capture("failure", mc);
         }

         LOG.add(result);
         Files.writeString(output().resolve("weapon-fx-log.txt"), String.join("\n", LOG) + "\n");
      } catch (Exception var3) {
         throw new RuntimeException(var3);
      }

      System.out.println("IVF WEAPON FX " + result);
      mc.stop();
   }
}
