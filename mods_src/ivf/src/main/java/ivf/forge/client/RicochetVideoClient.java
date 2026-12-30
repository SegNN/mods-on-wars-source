package ivf.forge.client;

import com.mojang.blaze3d.platform.NativeImage;
import ivf.forge.client.particle.VehicleParticleClient;
import ivf.forge.vehicle.BallisticDamage;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.MountedWeapons;
import ivf.forge.vehicle.VehicleWorld;
import ivf.forge.vehicle.WeaponNetwork;
import ivf.humvee.HumveeLivery;
import ivf.humvee.HumveePicker;
import ivf.humvee.HumveeRig;
import ivf.humvee.HumveeVariant;
import ivf.humvee.HumveeWeaponSystem;
import ivf.physics.ballistics.ArmorBallistics;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.vehicle.WheeledVehicle;
import ivf.render.projectile.ProjectilePath;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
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
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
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

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class RicochetVideoClient {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.ricochetVideo");
   private static final boolean VEHICLE = Boolean.getBoolean("ivf.vehicleRicochetVideo");
   private static int stage;
   private static int ticks;
   private static int stageTick;
   private static int ground;
   private static int frames;
   private static int targetEntityId;
   private static boolean finished;
   private static UUID launcherId;
   private static UUID targetId;
   private static CompletableFuture<Void> action;
   private static BiConsumer<HumveeEntity, WeaponNetwork.ProjectileFrame> original;
   private static BiConsumer<HumveeEntity, MountedWeapons.Effect> originalEffects;
   private static final Map<Long, MountedWeapons.Effect> CONTACTS = new ConcurrentHashMap<>();
   private static final Set<Long> REFLECTED = new HashSet<>();
   private static final List<String> IMPACTS = Collections.synchronizedList(new ArrayList<>(List.of("projectile,age,kind,x,y,z,nx,ny,nz,vx,vy,vz")));
   private static String armorDescription = "steel wall";
   private static volatile int reflections;
   private static volatile int shots;
   private static final List<String> TIMINGS = new ArrayList<>(List.of("frame,seconds,reflections"));
   private static final List<String> PATHS = Collections.synchronizedList(new ArrayList<>(List.of("shot,age,time,x,y,z,vx,vy,vz")));
   private static final List<String> POSES = Collections.synchronizedList(new ArrayList<>(List.of("scope,sample,body,x,y,z,vx,vy,vz,wx,wy,wz,qx,qy,qz,qw")));
   private static final List<String> CAMERAS = new ArrayList<>(List.of("frame,x,y,z,yaw,pitch,qx,qy,qz,qw"));
   private static long captureStart;
   private static final ExecutorService WRITER = Executors.newFixedThreadPool(4, r -> {
      Thread thread = new Thread(r, "ivf-video-png");
      thread.setDaemon(true);
      return thread;
   });
   private static final Semaphore CAPTURE_SLOTS = new Semaphore(16);
   private static final List<Future<?>> WRITES = new ArrayList<>();

   private RicochetVideoClient() {
   }

   private static Path output() {
      return Path.of(System.getProperty("ivf.ricochetVideoReport"));
   }

   private static void next(int value) {
      stage = value;
      stageTick = ticks;
   }

   private static HumveeEntity launcher(ServerLevel world) {
      return (HumveeEntity)world.getEntity(launcherId);
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent event) {
      if (ENABLED && !finished && event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         ticks++;

         try {
            if (action != null && action.isCompletedExceptionally()) {
               action.join();
            }

            if (stage == 0 && mc.getOverlay() == null && IvfClientEvents.shader() != null) {
               Files.createDirectories(output().resolve("frames"));
               mc.options.renderDistance().set(6);
               mc.options.simulationDistance().set(6);
               mc.options.pauseOnLostFocus = false;
               mc.options.framerateLimit().set(60);
               mc.options.guiScale().set(2);
               mc.options.particles().set(ParticleStatus.ALL);
               mc.options.hideGui = true;
               mc.options.setCameraType(CameraType.FIRST_PERSON);
               GameRules rules = new GameRules();
               ((BooleanValue)rules.getRule(GameRules.RULE_DOMOBSPAWNING)).set(false, null);
               ((BooleanValue)rules.getRule(GameRules.RULE_DAYLIGHT)).set(false, null);
               LevelSettings settings = new LevelSettings(
                  "IVF ricochet recording", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
               );
               mc.createWorldOpenFlows()
                  .createFreshLevel(
                     "ivf-ricochet-video-" + System.currentTimeMillis(),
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

                  for (int x = -4; x <= 5; x++) {
                     for (int z = 3; z <= 9; z++) {
                        world.getChunk(x, z);
                     }
                  }

                  ground = world.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 0, 100);
                  world.setDayTime(6000L);
                  HumveeEntity h = HumveeEntity.spawn(world, -15.0, ground + 0.35, 95.0, 0.0F, HumveeVariant.M1167_M2, HumveeLivery.GREEN);
                  if (h == null) {
                     throw new IllegalStateException("Recording launcher absent");
                  } else {
                     launcherId = h.getUUID();
                     ServerPlayer p = server.getPlayerList().getPlayer(player);
                     if (VEHICLE) {
                        HumveeEntity target = HumveeEntity.spawn(world, 4.0, ground + 0.35, 100.0, 90.0F, HumveeVariant.M1114, HumveeLivery.SAND);
                        if (target == null) {
                           throw new IllegalStateException("Recording armored target absent");
                        }

                        targetId = target.getUUID();
                        targetEntityId = target.getId();
                        p.teleportTo(world, 4.0, ground + 2.4, 94.0, 0.0F, 23.0F);
                        RicochetVideoClient.FilesWriteScene.vehicle();
                     } else {
                        p.teleportTo(world, 2.0, ground + 16, 80.0, 0.0F, 34.0F);

                        for (int x = -6; x <= 22; x++) {
                           for (int y = ground; y <= ground + 5; y++) {
                              world.setBlockAndUpdate(new BlockPos(x, y, 100), Blocks.IRON_BLOCK.defaultBlockState());
                           }
                        }
                     }

                     p.getAbilities().flying = true;
                     p.onUpdateAbilities();
                  }
               }, server);
               next(2);
            } else if (stage == 2 && action.isDone() && ticks - stageTick > 100) {
               IntegratedServer server = mc.getSingleplayerServer();
               action = CompletableFuture.runAsync(
                  () -> {
                     ServerLevel world = server.overworld();
                     HumveeEntity h = launcher(world);
                     float[] aim = VEHICLE ? findArmorAim(world, h) : new float[]{76.0F, 0.0F};
                     h.weaponSystem().control(1L, world.getGameTime(), HumveeWeaponSystem.Weapon.M2, aim[0], aim[1], false, false);
                     originalEffects = MountedWeapons.effects;
                     MountedWeapons.effects = (vehicle, effect) -> {
                        originalEffects.accept(vehicle, effect);
                        if (vehicle.getUUID().equals(launcherId) && effect.impact() && effect.hitKind() == 2) {
                           CONTACTS.putIfAbsent(effect.projectile(), effect);
                           Vec3 p = effect.hit();
                           Vec3 n = effect.normal();
                           Vec3 v = effect.velocity();
                           IMPACTS.add(
                              String.format(
                                 Locale.ROOT,
                                 "%d,%d,%d,%.5f,%.5f,%.5f,%.7f,%.7f,%.7f,%.5f,%.5f,%.5f",
                                 effect.projectile(),
                                 effect.age(),
                                 effect.hitKind(),
                                 p.x(),
                                 p.y(),
                                 p.z(),
                                 n.x(),
                                 n.y(),
                                 n.z(),
                                 v.x(),
                                 v.y(),
                                 v.z()
                              )
                           );
                        }
                     };
                     original = MountedWeapons.projectiles;
                     MountedWeapons.projectiles = (vehicle, frame) -> {
                        original.accept(vehicle, frame);
                        if (vehicle.getUUID().equals(launcherId)) {
                           MountedWeapons.Effect contact = CONTACTS.get(frame.id());
                           boolean incoming = VEHICLE
                              ? contact != null && contact.velocity().dot(contact.normal()) < -1.0
                              : frame.path().nodes().stream().anyMatch(nx -> nx.velocity().z() > 1.0);
                           boolean outgoing = VEHICLE
                              ? contact != null && frame.path().nodes().stream().anyMatch(nx -> nx.velocity().dot(contact.normal()) > 1.0)
                              : frame.path().nodes().stream().anyMatch(nx -> nx.velocity().z() < -1.0);
                           if (incoming && outgoing && REFLECTED.add(frame.id())) {
                              reflections++;
                           }

                           for (ProjectilePath.Node n : frame.path().nodes()) {
                              PATHS.add(
                                 String.format(
                                    Locale.ROOT,
                                    "%d,%d,%.7f,%.5f,%.5f,%.5f,%.5f,%.5f,%.5f",
                                    frame.id(),
                                    frame.age(),
                                    n.time(),
                                    n.point().x(),
                                    n.point().y(),
                                    n.point().z(),
                                    n.velocity().x(),
                                    n.velocity().y(),
                                    n.velocity().z()
                                 )
                              );
                           }
                        }
                     };
                  },
                  server
               );
               next(3);
            } else if (stage == 3 && action.isDone() && ticks - stageTick > 35) {
               captureStart = Util.getNanos();
               next(4);
            } else if (stage == 4) {
               int age = ticks - stageTick;
               if (age >= 20 && age <= 100 && age % 10 == 0) {
                  IntegratedServer server = mc.getSingleplayerServer();
                  UUID player = mc.player.getUUID();
                  action = CompletableFuture.runAsync(
                     () -> {
                        ServerLevel world = server.overworld();
                        HumveeEntity h = launcher(world);
                        BodyState root = VehicleWorld.get(world).root(h);
                        HumveeWeaponSystem system = h.weaponSystem();
                        HumveeWeaponSystem.Spec spec = system.spec(HumveeWeaponSystem.Weapon.M2);
                        HumveeWeaponSystem.Snapshot aim = system.snapshot();
                        Vec3 origin = root.worldPoint(HumveeWeaponSystem.muzzle(h.variant().weaponMount(), spec, aim.yaw(), aim.elevation()));
                        Vec3 direction = root.rotation().rotate(HumveeWeaponSystem.direction(aim.yaw(), aim.elevation()));
                        MountedWeapons.testRound(
                           h, server.getPlayerList().getPlayer(player), HumveeWeaponSystem.Weapon.M2, origin, direction.multiply(spec.velocity())
                        );
                        MountedWeapons.effects
                           .accept(
                              h,
                              new MountedWeapons.Effect(h.getUUID(), HumveeWeaponSystem.Weapon.M2.ordinal(), origin, direction, Vec3.ZERO, null, false, false)
                           );
                        shots++;
                     },
                     server
                  );
               }

               if (age > 135 && action.isDone()) {
                  Map<String, Long> counts = ProjectileClient.diagnostics();
                  VehicleParticleClient.Diagnostics particles = VehicleParticleClient.diagnostics();
                  if (shots != 9
                     || reflections != 9
                     || VEHICLE && CONTACTS.size() != 9
                     || frames < 90
                     || counts.getOrDefault("rendered_server_M2", 0L) == 0L
                     || counts.getOrDefault("flare_draws", 0L) != 0L
                     || particles.emitted().get("spark") == 0L) {
                     throw new IllegalStateException(
                        "Ricochet recording incomplete: shots="
                           + shots
                           + " reflected="
                           + reflections
                           + " vehicleContacts="
                           + CONTACTS.size()
                           + " frames="
                           + frames
                           + " "
                           + counts
                           + " "
                           + particles
                     );
                  }

                  finish(
                     "PASS: "
                        + shots
                        + " actual M2 server rounds reflected by "
                        + armorDescription
                        + "; vehicle contacts="
                        + CONTACTS.size()
                        + "; original particles, no projectile halo; "
                        + frames
                        + " framebuffer frames.\n"
                        + counts
                        + "\n"
                        + particles,
                     mc
                  );
               }
            }

            if (ticks > 650) {
               throw new IllegalStateException("Video fixture timeout at " + stage);
            }
         } catch (Exception var5) {
            finish("FAIL: " + var5, mc);
         }
      }
   }

   private static float[] findArmorAim(ServerLevel world, HumveeEntity h) {
      VehicleWorld manager = VehicleWorld.get(world);
      BodyState root = manager.root(h);
      HumveeEntity target = (HumveeEntity)world.getEntity(targetId);
      HumveeWeaponSystem.Spec spec = h.weaponSystem().spec(HumveeWeaponSystem.Weapon.M2);
      double best = Double.POSITIVE_INFINITY;
      float[] chosen = null;

      for (float yaw = 70.0F; yaw <= 84.0F; yaw += 0.5F) {
         for (float pitch = -7.0F; pitch <= -2.0F; pitch += 0.5F) {
            Vec3 start = root.worldPoint(HumveeWeaponSystem.muzzle(h.variant().weaponMount(), spec, yaw, pitch));
            Vec3 direction = root.rotation().rotate(HumveeWeaponSystem.direction(yaw, pitch));
            List<HumveePicker.BallisticHit> hits = manager.ballistic(target, start, start.add(direction.multiply(60.0)));
            if (!hits.isEmpty()) {
               HumveePicker.BallisticHit hit = hits.get(0);
               if (!hit.internal() && !hit.startedInside() && hit.material() == ArmorBallistics.Material.STEEL) {
                  ArmorBallistics.Result result = ArmorBallistics.hit(
                     BallisticDamage.profile(HumveeWeaponSystem.Weapon.M2),
                     direction.multiply(spec.velocity()),
                     hit.surfaceVelocity(),
                     hit.normal(),
                     hit.material(),
                     hit.thicknessMm(),
                     0.0
                  );
                  if (result.outcome() == ArmorBallistics.Outcome.RICOCHET) {
                     double cosine = Math.abs(direction.dot(hit.normal()));
                     double score = Math.abs(cosine - 0.24) + (hit.part() != null && hit.part().panel() ? 0 : 1) + Math.abs(pitch + 5.0F) * 0.001;
                     if (!(score >= best)) {
                        best = score;
                        chosen = new float[]{yaw, pitch};
                        armorDescription = String.format(
                           Locale.ROOT,
                           "Humvee M1114 armor (%s, %s, %.0f mm gameplay plate, %.2f degrees grazing angle)",
                           hit.layer(),
                           hit.material(),
                           hit.thicknessMm(),
                           Math.toDegrees(Math.asin(cosine))
                        );
                     }
                  }
               }
            }
         }
      }

      if (chosen == null) {
         throw new IllegalStateException("No real grazing steel armor line from M2 mount");
      } else {
         System.out.println("IVF VEHICLE VIDEO AIM " + Arrays.toString(chosen) + " " + armorDescription);
         return chosen;
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void serverPose(LevelTickEvent event) {
      if (ENABLED && VEHICLE && !finished && stage == 4 && event.phase == Phase.END && event.level instanceof ServerLevel world) {
         if (world.getEntity(targetId) instanceof HumveeEntity h) {
            VehicleWorld manager = VehicleWorld.get(world);
            HumveeRig rig = h.rig();
            recordPose("server", world.getGameTime(), "hull", manager.root(h));

            for (WheeledVehicle.Wheel wheel : rig.car().wheels()) {
               recordPose("server", world.getGameTime(), wheel.definition().id(), manager.physics().state(wheel.body()));
            }
         }
      }
   }

   private static void recordPose(String scope, long sample, String body, BodyState state) {
      Vec3 p = state.position();
      Vec3 v = state.linearVelocity();
      Vec3 w = state.angularVelocity();
      Quat q = state.rotation();
      POSES.add(
         String.format(
            Locale.ROOT,
            "%s,%d,%s,%.9f,%.9f,%.9f,%.9f,%.9f,%.9f,%.9f,%.9f,%.9f,%.12f,%.12f,%.12f,%.12f",
            scope,
            sample,
            body,
            p.x(),
            p.y(),
            p.z(),
            v.x(),
            v.y(),
            v.z(),
            w.x(),
            w.y(),
            w.z(),
            q.x(),
            q.y(),
            q.z(),
            q.w()
         )
      );
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void render(RenderTickEvent event) {
      if (ENABLED && !finished && stage == 4 && event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();

         try {
            long now = Util.getNanos();
            if (!CAPTURE_SLOTS.tryAcquire()) {
               return;
            }

            if (VEHICLE && mc.level.getEntity(targetEntityId) instanceof HumveeEntity target && target.getUUID().equals(targetId)) {
               HumveeRig rig = target.rig();
               VehicleWorld manager = VehicleWorld.get(mc.level);
               Map<String, BodyState> shown = manager.rendered(target, mc.getFrameTime()).snapshot().bodies();
               recordPose("render", frames, "hull", shown.get(rig.car().chassis().id()));

               for (WheeledVehicle.Wheel wheel : rig.car().wheels()) {
                  recordPose("render", frames, wheel.definition().id(), shown.get(wheel.body().id()));
               }
            }

            Camera camera = mc.gameRenderer.getMainCamera();
            net.minecraft.world.phys.Vec3 cp = camera.getPosition();
            Quaternionf cq = camera.rotation();
            CAMERAS.add(
               String.format(
                  Locale.ROOT,
                  "%d,%.9f,%.9f,%.9f,%.7f,%.7f,%.12f,%.12f,%.12f,%.12f",
                  frames,
                  cp.x,
                  cp.y,
                  cp.z,
                  camera.getYRot(),
                  camera.getXRot(),
                  cq.x(),
                  cq.y(),
                  cq.z(),
                  cq.w()
               )
            );
            NativeImage image = Screenshot.takeScreenshot(mc.getMainRenderTarget());
            Path file = output().resolve(String.format(Locale.ROOT, "frames/frame-%05d.png", frames));
            WRITES.add(WRITER.submit(() -> {
               try {
                  NativeImage ex = image;

                  try {
                     image.writeToFile(file);
                  } catch (Throwable var11x) {
                     if (image != null) {
                        try {
                           ex.close();
                        } catch (Throwable var10x) {
                           var11x.addSuppressed(var10x);
                        }
                     }

                     throw var11x;
                  }

                  if (image != null) {
                     image.close();
                  }
               } catch (IOException var12x) {
                  throw new UncheckedIOException(var12x);
               } finally {
                  CAPTURE_SLOTS.release();
               }
            }));
            TIMINGS.add(String.format(Locale.ROOT, "%d,%.8f,%d", frames++, (now - captureStart) / 1.0E9, reflections));
         } catch (Exception var10) {
            finish("FAIL: framebuffer capture " + var10, mc);
         }
      }
   }

   private static void finish(String result, Minecraft mc) {
      finished = true;

      try {
         for (Future<?> write : WRITES) {
            try {
               write.get();
            } catch (Exception var11) {
               result = "FAIL: PNG writer " + var11;
            }
         }

         WRITER.shutdown();
         if (original != null) {
            IntegratedServer server = mc.getSingleplayerServer();
            if (server != null) {
               server.execute(() -> {
                  MountedWeapons.projectiles = original;
                  MountedWeapons.effects = originalEffects;
               });
            }
         }

         Files.createDirectories(output());
         Files.writeString(output().resolve("result.txt"), result + "\n");
         Files.write(output().resolve("frames.csv"), TIMINGS);
         synchronized (PATHS) {
            Files.write(output().resolve("server-paths.csv"), PATHS);
         }

         synchronized (IMPACTS) {
            Files.write(output().resolve("vehicle-impacts.csv"), IMPACTS);
         }

         synchronized (POSES) {
            Files.write(output().resolve("vehicle-poses.csv"), POSES);
         }

         Files.write(output().resolve("camera-poses.csv"), CAMERAS);
      } catch (IOException var12) {
         throw new UncheckedIOException(var12);
      }

      System.out.println("IVF RICOCHET VIDEO " + result);
      mc.stop();
   }

   private static final class FilesWriteScene {
      static void vehicle() {
         try {
            Files.writeString(
               RicochetVideoClient.output().resolve("scene.json"),
               "{\"title\":\"IVF · M2 · рикошет от брони Humvee · без ореола\",\"subtitle\":\"Humvee M1114 · скользящий удар · серверная баллистика\"}"
            );
         } catch (IOException var1) {
            throw new UncheckedIOException(var1);
         }
      }
   }
}
