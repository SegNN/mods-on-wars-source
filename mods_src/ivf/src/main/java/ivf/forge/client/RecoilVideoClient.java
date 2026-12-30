package ivf.forge.client;

import com.mojang.blaze3d.platform.NativeImage;
import ivf.forge.client.particle.VehicleParticleClient;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.MountedWeapons;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.HumveeLivery;
import ivf.humvee.HumveeRecoil;
import ivf.humvee.HumveeVariant;
import ivf.humvee.HumveeWeaponSystem;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.Semaphore;
import java.util.function.BiConsumer;
import net.minecraft.Util;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.Screenshot;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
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
import net.minecraftforge.event.TickEvent.LevelTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Quaternionf;
import org.joml.Vector3f;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class RecoilVideoClient {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.recoilVideo");
   private static volatile int stage;
   private static int ticks;
   private static int stageTick;
   private static int frames;
   private static int ground;
   private static int initialAmmo;
   private static boolean finished;
   private static UUID vehicleId;
   private static CompletableFuture<Void> action;
   private static Map<UUID, Integer> realSeats;
   private static volatile long captureStart;
   private static BiConsumer<HumveeEntity, MountedWeapons.Effect> originalEffects;
   private static volatile int serverShots;
   private static long initialConfirmed;
   private static double maxDriver;
   private static double maxGunner;
   private static double maxDriverBack;
   private static final List<String> TIMINGS = new ArrayList<>(List.of("frame,seconds,confirmed,ammo,recoil_time"));
   private static final List<String> CAMERAS = new ArrayList<>(
      List.of("frame,seat,recoil_time,back,pitch,yaw,roll,x,y,z,qx,qy,qz,qw,position_error,direction_error")
   );
   private static final List<String> SHOTS = Collections.synchronizedList(new ArrayList<>(List.of("projectile,seconds,x,y,z,dx,dy,dz")));
   private static final List<String> HULLS = Collections.synchronizedList(new ArrayList<>(List.of("scope,sample,x,y,z,qx,qy,qz,qw")));
   private static final ExecutorService WRITER = Executors.newFixedThreadPool(4, r -> {
      Thread t = new Thread(r, "ivf-split-video-png");
      t.setDaemon(true);
      return t;
   });
   private static final Semaphore SLOTS = new Semaphore(16);
   private static final List<Future<?>> WRITES = new ArrayList<>();

   private RecoilVideoClient() {
   }

   private static Path output() {
      return Path.of(System.getProperty("ivf.recoilVideoReport"));
   }

   private static HumveeEntity vehicle() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null && vehicleId != null) {
         for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof HumveeEntity h && h.getUUID().equals(vehicleId)) {
               return h;
            }
         }

         return null;
      } else {
         return null;
      }
   }

   private static void next(int value) {
      stage = value;
      stageTick = ticks;
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void tick(ClientTickEvent event) {
      if (ENABLED && !finished && event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         ticks++;

         try {
            if (action != null && action.isCompletedExceptionally()) {
               action.join();
            }

            if (stage == 0 && mc.getOverlay() == null && IvfClientEvents.shader() != null) {
               Path run = output().resolve("capture-" + System.currentTimeMillis());
               Files.createDirectories(run.resolve("driver"));
               Files.createDirectories(run.resolve("gunner"));
               System.setProperty("ivf.recoilVideoReport", run.toString());
               mc.options.renderDistance().set(5);
               mc.options.simulationDistance().set(5);
               mc.options.pauseOnLostFocus = false;
               mc.options.framerateLimit().set(60);
               mc.options.guiScale().set(2);
               mc.options.particles().set(ParticleStatus.ALL);
               mc.options.hideGui = true;
               mc.options.setCameraType(CameraType.FIRST_PERSON);
               mc.gameRenderer.setRenderHand(false);
               mc.options.keyAttack.setDown(false);
               mc.getTutorial().setStep(TutorialSteps.NONE);
               mc.getToasts().clear();
               GameRules rules = new GameRules();
               ((BooleanValue)rules.getRule(GameRules.RULE_DOMOBSPAWNING)).set(false, null);
               ((BooleanValue)rules.getRule(GameRules.RULE_DAYLIGHT)).set(false, null);
               ((BooleanValue)rules.getRule(GameRules.RULE_WEATHER_CYCLE)).set(false, null);
               LevelSettings settings = new LevelSettings(
                  "IVF two-seat firing recording", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
               );
               mc.createWorldOpenFlows()
                  .createFreshLevel(
                     "ivf-recoil-video-" + System.currentTimeMillis(),
                     settings,
                     new WorldOptions(1114L, false, false),
                     access -> ((WorldPreset)access.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT)).createWorldDimensions()
                  );
               next(1);
            } else if (stage == 1 && mc.player != null && mc.level != null && mc.hasSingleplayerServer()) {
               IntegratedServer server = mc.getSingleplayerServer();
               UUID player = mc.player.getUUID();
               action = CompletableFuture.runAsync(() -> {
                  ServerLevel world = server.overworld();

                  for (int x = -3; x <= 3; x++) {
                     for (int z = 3; z <= 10; z++) {
                        world.getChunk(x, z);
                     }
                  }

                  ground = world.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 0, 100);
                  world.setDayTime(6000L);
                  HumveeEntity hx = HumveeEntity.spawn(world, 0.0, ground + 0.35, 100.0, 0.0F, HumveeVariant.M1114_M2, HumveeLivery.GREEN);
                  if (hx == null) {
                     throw new IllegalStateException("Recording Humvee absent");
                  } else {
                     vehicleId = hx.getUUID();
                     ServerPlayer p = server.getPlayerList().getPlayer(player);
                     p.teleportTo(world, 0.0, ground + 2, 100.0, 0.0F, 0.0F);
                     if (!hx.mount(p, hx.variant().gunnerSeat())) {
                        throw new IllegalStateException("Real gunner mount failed");
                     } else {
                        p.setYRot(0.0F);
                        p.setXRot(0.0F);

                        for (int x = -8; x <= 8; x++) {
                           for (int y = 0; y <= 6; y++) {
                              world.setBlockAndUpdate(new BlockPos(x, ground + y, 138), (x % 4 != 0 && y % 3 != 0 ? Blocks.STONE_BRICKS : Blocks.POLISHED_ANDESITE).defaultBlockState());
                           }
                        }

                        for (int x = -1; x <= 1; x++) {
                           for (int y = 1; y <= 3; y++) {
                              world.setBlockAndUpdate(new BlockPos(x, ground + y, 137), (x == 0 && y == 2 ? Blocks.RED_CONCRETE : Blocks.WHITE_CONCRETE).defaultBlockState());
                           }
                        }
                     }
                  }
               }, server);
               next(2);
            } else if (stage == 2
               && action.isDone()
               && vehicle() != null
               && vehicle().poseBuffer.ready()
               && mc.player.getVehicle() == vehicle()
               && vehicle().isGunner(mc.player)
               && ticks - stageTick > 140) {
               mc.setScreen(null);
               mc.mouseHandler.releaseMouse();
               mc.options.setCameraType(CameraType.FIRST_PERSON);
               mc.player.setXRot(0.0F);
               initialAmmo = vehicle().weaponSnapshot().ammo();
               initialConfirmed = WeaponRecoilClient.confirmedShots();
               originalEffects = MountedWeapons.effects;
               MountedWeapons.effects = (hx, effect) -> {
                  originalEffects.accept(hx, effect);
                  if (hx.getUUID().equals(vehicleId) && !effect.impact() && !effect.flight() && effect.weapon() == HumveeWeaponSystem.Weapon.M2.ordinal()) {
                     serverShots++;
                     Vec3 p = effect.muzzle();
                     Vec3 d = effect.direction();
                     SHOTS.add(
                        String.format(
                           Locale.ROOT,
                           "%d,%.9f,%.6f,%.6f,%.6f,%.9f,%.9f,%.9f",
                           effect.projectile(),
                           (Util.getNanos() - captureStart) / 1.0E9,
                           p.x(),
                           p.y(),
                           p.z(),
                           d.x(),
                           d.y(),
                           d.z()
                        )
                     );
                  }
               };
               next(3);
            } else if (stage == 3 && ticks - stageTick > 30) {
               captureStart = Util.getNanos();
               next(4);
            } else if (stage == 4) {
               int age = ticks - stageTick;
               mc.options.keyAttack.setDown(age >= 25 && age < 65 || age >= 90 && age < 135);
               if (age >= 170) {
                  mc.options.keyAttack.setDown(false);
                  HumveeEntity h = vehicle();
                  long confirmed = WeaponRecoilClient.confirmedShots() - initialConfirmed;
                  VehicleParticleClient.Diagnostics particles = VehicleParticleClient.diagnostics();
                  if (frames < 150
                     || serverShots < 20
                     || confirmed != serverShots
                     || initialAmmo - h.weaponSnapshot().ammo() != serverShots
                     || maxDriver != 0.0
                     || maxDriverBack < 1.0E-4
                     || maxDriverBack > 0.001
                     || maxGunner < 2.4
                     || maxGunner > 4.1
                     || particles.emitted().get("flash") == 0L
                     || ProjectileClient.diagnostics().getOrDefault("flare_draws", 0L) != 0L
                     || Math.abs(WeaponRecoilClient.sample(h).pitch()) > 1.0E-6) {
                     throw new IllegalStateException(
                        "Incomplete split recording: frames="
                           + frames
                           + " serverShots="
                           + serverShots
                           + " confirmed="
                           + confirmed
                           + " ammo="
                           + h.weaponSnapshot().ammo()
                           + " driver="
                           + maxDriver
                           + " gunner="
                           + maxGunner
                           + " "
                           + particles
                     );
                  }

                  finish(
                     "PASS: "
                        + frames
                        + " synchronized pairs, "
                        + serverShots
                        + " normal server M2 shots, matching confirmed packets and ammo; driver="
                        + maxDriverBack
                        + " m axial tap, "
                        + maxDriver
                        + " deg; gunner="
                        + maxGunner
                        + " deg; real cameras/particles, hidden HUD, no projectile halo.\n"
                        + particles,
                     mc
                  );
               }
            }

            if (ticks > 750) {
               throw new IllegalStateException("Video fixture timeout at stage " + stage);
            }
         } catch (Exception var7) {
            finish("FAIL: " + var7, mc);
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void serverHull(LevelTickEvent event) {
      if (ENABLED && !finished && stage == 4 && event.phase == Phase.END && event.level instanceof ServerLevel world) {
         if (world.getEntity(vehicleId) instanceof HumveeEntity h) {
            recordHull("server", world.getGameTime(), VehicleWorld.get(world).root(h));
         }
      }
   }

   private static void recordHull(String scope, long sample, BodyState body) {
      Vec3 p = body.position();
      Quat q = body.rotation();
      HULLS.add(String.format(Locale.ROOT, "%s,%d,%.12f,%.12f,%.12f,%.12f,%.12f,%.12f,%.12f", scope, sample, p.x(), p.y(), p.z(), q.x(), q.y(), q.z(), q.w()));
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void render(RenderTickEvent event) {
      if (ENABLED && !finished && stage == 4) {
         Minecraft mc = Minecraft.getInstance();
         HumveeEntity h = vehicle();
         if (h != null) {
            try {
               if (event.phase == Phase.START) {
                  if (!SLOTS.tryAcquire()) {
                     return;
                  }

                  realSeats = h.seatMap();
                  HashMap<UUID, Integer> driverSeats = new HashMap<>(realSeats);
                  driverSeats.put(mc.player.getUUID(), 0);
                  h.receiveSeats(driverSeats);
               } else if (realSeats != null) {
                  NativeImage driver = null;
                  NativeImage gunner = null;

                  try {
                     double time = WeaponRecoilClient.time();
                     long shots = WeaponRecoilClient.confirmedShots();
                     double seconds = (Util.getNanos() - captureStart) / 1.0E9;
                     recordCamera(h, "driver", event.renderTickTime);
                     driver = Screenshot.takeScreenshot(mc.getMainRenderTarget());
                     h.receiveSeats(realSeats);
                     realSeats = null;
                     mc.getMainRenderTarget().clear(Minecraft.ON_OSX);
                     mc.getMainRenderTarget().bindWrite(true);
                     mc.gameRenderer.render(event.renderTickTime, Util.getNanos(), true);
                     recordCamera(h, "gunner", event.renderTickTime);
                     gunner = Screenshot.takeScreenshot(mc.getMainRenderTarget());
                     if (time != WeaponRecoilClient.time() || shots != WeaponRecoilClient.confirmedShots()) {
                        throw new IllegalStateException("World/recoil advanced between camera passes");
                     }

                     NativeImage d = driver;
                     NativeImage g = gunner;
                     int frame = frames;
                     WRITES.add(WRITER.submit(() -> {
                        try (NativeImage ex = d; NativeImage var4x = g) {
                           d.writeToFile(output().resolve(String.format(Locale.ROOT, "driver/frame-%05d.png", frame)));
                           g.writeToFile(output().resolve(String.format(Locale.ROOT, "gunner/frame-%05d.png", frame)));
                        } catch (IOException var18x) {
                           throw new UncheckedIOException(var18x);
                        } finally {
                           SLOTS.release();
                        }
                     }));
                     gunner = null;
                     driver = null;
                     TIMINGS.add(String.format(Locale.ROOT, "%d,%.9f,%d,%d,%.9f", frames++, seconds, shots - initialConfirmed, h.weaponSnapshot().ammo(), time));
                  } finally {
                     if (realSeats != null) {
                        h.receiveSeats(realSeats);
                        realSeats = null;
                     }

                     if (driver != null) {
                        driver.close();
                        SLOTS.release();
                     }

                     if (gunner != null) {
                        gunner.close();
                     }
                  }
               }
            } catch (Exception var18) {
               finish("FAIL: split framebuffer " + var18, mc);
            }
         }
      }
   }

   private static void recordCamera(HumveeEntity h, String seat, float partial) {
      Minecraft mc = Minecraft.getInstance();
      Camera camera = mc.gameRenderer.getMainCamera();
      net.minecraft.world.phys.Vec3 p = camera.getPosition();
      Quaternionf q = camera.rotation();
      HumveeRecoil.Pose recoil = WeaponRecoilClient.camera(h, false);
      boolean gunner = seat.equals("gunner");
      BodyState root = VehicleWorld.get(mc.level).rendered(h, partial).snapshot().bodies().get(h.rig().car().chassis().id());
      if (!gunner) {
         recordHull("render", frames, root);
      }

      HumveeWeaponSystem.Snapshot gun = h.weaponSnapshot();
      Quat frame = root.rotation().multiply(HumveeWeaponSystem.aimRotation(gun.yaw(), gun.elevation()));
      Vec3 anchor = root.worldPoint(
         gunner
            ? h.weaponSystem().sightPosition(h.variant().weaponMount(), gun.yaw(), gun.elevation())
            : h.seatAnchor(0).add(new Vec3(0.0, mc.player.getEyeHeight() - 0.75, 0.0))
      );
      Vec3 expected = anchor.add(frame.rotate(recoil.translation()));
      double error = new Vec3(p.x, p.y, p.z).subtract(expected).length();
      Vec3 expectedView = frame.multiply(recoil.rotation()).rotate(Vec3.Z);
      Vector3f forward = camera.getLookVector();
      double angle = Math.toDegrees(Math.acos(Math.max(-1.0, Math.min(1.0, expectedView.dot(new Vec3(forward.x, forward.y, forward.z).normalized())))));
      if (!(error > 0.005) && !(angle > 0.03)) {
         if (gunner) {
            maxGunner = Math.max(maxGunner, Math.abs(recoil.pitch()));
         } else {
            maxDriver = Math.max(maxDriver, Math.max(Math.abs(recoil.pitch()), Math.max(Math.abs(recoil.yaw()), Math.abs(recoil.roll()))));
            maxDriverBack = Math.max(maxDriverBack, Math.abs(recoil.back()));
         }

         CAMERAS.add(
            String.format(
               Locale.ROOT,
               "%d,%s,%.9f,%.9f,%.9f,%.9f,%.9f,%.9f,%.9f,%.9f,%.12f,%.12f,%.12f,%.12f,%.9f,%.9f",
               frames,
               seat,
               WeaponRecoilClient.time(),
               recoil.back(),
               recoil.pitch(),
               recoil.yaw(),
               recoil.roll(),
               p.x,
               p.y,
               p.z,
               q.x(),
               q.y(),
               q.z(),
               q.w(),
               error,
               angle
            )
         );
      } else {
         throw new IllegalStateException(seat + " production camera diverged: " + error + "m / " + angle + "deg");
      }
   }

   private static void finish(String result, Minecraft mc) {
      if (!finished) {
         finished = true;
         mc.options.keyAttack.setDown(false);
         HumveeEntity h = vehicle();
         if (h != null && realSeats != null) {
            h.receiveSeats(realSeats);
            realSeats = null;
         }

         try {
            for (Future<?> write : WRITES) {
               try {
                  write.get();
               } catch (Exception var10) {
                  result = "FAIL: PNG writer " + var10;
               }
            }

            WRITER.shutdown();
            if (originalEffects != null) {
               IntegratedServer server = mc.getSingleplayerServer();
               if (server != null) {
                  server.execute(() -> MountedWeapons.effects = originalEffects);
               }
            }

            Files.createDirectories(output());
            Files.writeString(output().resolve("result.txt"), result + "\n");
            Files.write(output().resolve("frames.csv"), TIMINGS);
            Files.write(output().resolve("camera-poses.csv"), CAMERAS);
            synchronized (SHOTS) {
               Files.write(output().resolve("server-shots.csv"), SHOTS);
            }

            synchronized (HULLS) {
               Files.write(output().resolve("hull-poses.csv"), HULLS);
            }

            Files.writeString(output().getParent().resolve("latest.txt"), output().toString());
         } catch (IOException var11) {
            throw new UncheckedIOException(var11);
         }

         System.out.println("IVF RECOIL VIDEO " + result);
         mc.stop();
      }
   }
}
