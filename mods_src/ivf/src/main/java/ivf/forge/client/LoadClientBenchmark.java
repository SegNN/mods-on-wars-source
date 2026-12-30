package ivf.forge.client;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.platform.NativeImage;
import ivf.forge.client.particle.ParticleBatchAcceptance;
import ivf.forge.client.particle.ParticleCollisionAcceptance;
import ivf.forge.client.particle.VehicleParticleClient;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.MountedWeapons;
import ivf.forge.vehicle.TickProfile;
import ivf.forge.vehicle.TrackedNetwork;
import ivf.forge.vehicle.VehicleNetwork;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.HumveeLivery;
import ivf.humvee.HumveeVariant;
import ivf.humvee.HumveeWeaponSystem;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Camera;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.Screenshot;
import net.minecraft.client.server.IntegratedServer;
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
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.levelgen.presets.WorldPreset;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class LoadClientBenchmark {
   public static final boolean ENABLED = Boolean.getBoolean("ivf.loadBenchmark");
   private static final String[] SCENES = new String[]{"particles_dense", "smoke_near", "wheels_16", "bmp_8", "bmp_16", "mixed_16_particles"};
   private static final int REPETITIONS = Integer.getInteger("ivf.loadRepetitions", 3);
   private static final int WARM_TICKS = 80;
   private static final int MEASURE_TICKS = 140;
   private static final int ONLY = Integer.getInteger("ivf.loadScene", -1);
   private static final int SCENE_COUNT = ONLY >= 0 ? 1 : SCENES.length;
   private static final boolean INSTANCE_COMPARISON = Boolean.getBoolean("ivf.loadInstanceComparison");
   private static final List<LoadClientBenchmark.Driver> FLEET = new ArrayList<>();
   private static final List<String> SERVER = new ArrayList<>(
      List.of("phase,scene,tick,server_ms,steps,mean_speed,availability_ms,terrain_ms,physics_ms,bind_ms,publish_ms")
   );
   private static final List<String> DENSITY = new ArrayList<>(List.of("phase,tick,live,source,models,emitters"));
   private static final Set<Integer> CAPTURED = new HashSet<>();
   private static CompletableFuture<Void> action;
   private static boolean opened;
   private static boolean finished;
   private static boolean checked;
   private static boolean modelsChecked;
   private static volatile boolean ready;
   private static volatile boolean measuring;
   private static volatile boolean completed;
   private static volatile String failure;
   private static volatile int phase = -1;
   private static volatile int age;
   private static volatile int warm;
   private static int clientTicks;
   private static int observed = -2;
   private static int particleTick;
   private static double ground;
   private static long start;
   private static long step;

   private static int scene() {
      return ONLY >= 0 ? ONLY : phase % SCENES.length;
   }

   private static String sceneName() {
      return SCENES[scene()] + (INSTANCE_COMPARISON ? (phase % 2 == 0 ? "_original" : "_instances") : "");
   }

   private LoadClientBenchmark() {
   }

   public static int stage() {
      return measuring ? phase : -1;
   }

   public static int stageTick() {
      return age;
   }

   private static Path output() {
      return Path.of(System.getProperty("ivf.performanceReport"));
   }

   @SubscribeEvent
   public static void client(ClientTickEvent e) {
      if (ENABLED && !finished && e.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         clientTicks++;

         try {
            if (action != null && action.isCompletedExceptionally()) {
               action.join();
            }

            if (failure != null) {
               throw new IllegalStateException(failure);
            }

            if (ready && mc.isPaused()) {
               mc.setScreen(null);
            }

            if (!opened && mc.getOverlay() == null && IvfClientEvents.shader() != null) {
               mc.options.renderDistance().set(8);
               mc.options.simulationDistance().set(8);
               mc.options.pauseOnLostFocus = false;
               mc.options.framerateLimit().set(260);
               mc.options.enableVsync().set(false);
               mc.options.particles().set(ParticleStatus.ALL);
               mc.options.hideGui = true;
               mc.options.bobView().set(false);
               mc.options.cloudStatus().set(CloudStatus.OFF);
               GameRules rules = new GameRules();
               ((BooleanValue)rules.getRule(GameRules.RULE_DOMOBSPAWNING)).set(false, null);
               ((BooleanValue)rules.getRule(GameRules.RULE_DAYLIGHT)).set(false, null);
               LevelSettings settings = new LevelSettings(
                  "IVF dense load benchmark", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
               );
               mc.createWorldOpenFlows()
                  .createFreshLevel(
                     "ivf-load-" + System.currentTimeMillis(),
                     settings,
                     new WorldOptions(1167L, false, false),
                     r -> ((WorldPreset)r.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT)).createWorldDimensions()
                  );
               opened = true;
            } else if (opened && action == null && mc.player != null && mc.hasSingleplayerServer()) {
               IntegratedServer server = mc.getSingleplayerServer();
               UUID id = mc.player.getUUID();
               action = CompletableFuture.runAsync(() -> {
                  ServerLevel level = server.overworld();

                  for (int x = -4; x <= 4; x++) {
                     for (int z = -2; z <= 10; z++) {
                        level.setChunkForced(x, z, true);
                        level.getChunk(x, z);
                     }
                  }

                  ground = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 0, 0);
                  level.setDayTime(6000L);
                  ServerPlayer p = server.getPlayerList().getPlayer(id);
                  p.teleportTo(level, 35.0, ground + 23.0, 100.0, 145.0F, 22.0F);
                  p.getAbilities().flying = true;
                  p.onUpdateAbilities();
                  ready = true;
               }, server);
            }

            if (ready && observed != phase) {
               observed = phase;
               particleTick = 0;
               VehicleParticleClient.referencePerformanceReset();
               mc.level.random.setSeed(1167 + scene());
               ForgeModelDraw.instances = !INSTANCE_COMPARISON || phase % 2 == 1;
            }

            if (ready && scene() == 0 && warm >= 25 && !checked && Boolean.getBoolean("ivf.loadChecks")) {
               ParticleCollisionAcceptance.verify(mc.level, ground);
               ParticleBatchAcceptance.verify();
               checked = true;
            }

            if (ready && scene() == 3 && warm >= 35 && !modelsChecked && Boolean.getBoolean("ivf.loadChecks")) {
               for (Entity entity : mc.level.entitiesForRendering()) {
                  if (entity instanceof Bmp2Entity bmp) {
                     ModelInstanceAcceptance.verify(bmp, output());
                     modelsChecked = true;
                     break;
                  }
               }
            }

            if (ready && phase >= 0) {
               int scene = scene();
               if (scene == 0 || scene == 1 || scene == 5) {
                  particles(scene, particleTick++);
               }

               if (measuring && age % 10 == 0) {
                  VehicleParticleClient.Diagnostics d = VehicleParticleClient.diagnostics();
                  DENSITY.add(
                     phase
                        + ","
                        + age
                        + ","
                        + d.live()
                        + ","
                        + d.emitted().getOrDefault("source", 0L)
                        + ","
                        + d.emitted().getOrDefault("model", 0L)
                        + ","
                        + d.emitters()
                  );
               }
            }

            if (completed) {
               finish(mc, "PASS: dense particle scenes, 8/16 tracked and mixed fleets, six physics steps/tick; " + REPETITIONS + " repetitions");
            }

            if (clientTicks > REPETITIONS * SCENE_COUNT * 300 + 1500) {
               throw new IllegalStateException("Load benchmark timeout " + phase + " / " + age);
            }
         } catch (Exception var5) {
            finish(mc, "FAIL: " + var5);
         }
      }
   }

   private static void particles(int scene, int tick) {
      if (scene == 1) {
         if (tick % 5 != 0) {
            return;
         }

         Camera cam = Minecraft.getInstance().gameRenderer.getMainCamera();
         Vec3 p = cam.getPosition();
         Vector3f f = cam.getLookVector();

         for (int i = 0; i < 4; i++) {
            ivf.physics.math.Vec3 at = new ivf.physics.math.Vec3(
               p.x + f.x() * 4.0F + (i % 2 - 0.5) * 1.5, p.y + f.y() * 4.0F, p.z + f.z() * 4.0F + (i / 2 - 0.5) * 1.5
            );
            VehicleParticleClient.effect(
               new MountedWeapons.Effect(
                  new UUID(1167L, i), HumveeWeaponSystem.Weapon.SMOKE.ordinal(), at, ivf.physics.math.Vec3.Z, ivf.physics.math.Vec3.ZERO, at, true, false
               )
            );
         }
      } else {
         String[] names = new String[]{"m2_mrap", "dshk_mrap", "mk19_mrap", "m2humv_turr", "towhamve"};

         for (int emitter = 0; emitter < 4; emitter++) {
            for (int i = 0; i < names.length; i++) {
               VehicleParticleClient.referenceMuzzle(names[i], new ivf.physics.math.Vec3(-10 + i * 5, ground + 1.6, 45 + emitter * 3));
            }
         }

         if (tick % 5 == 0) {
            for (int i = 0; i < 3; i++) {
               ivf.physics.math.Vec3 at = new ivf.physics.math.Vec3(-6 + i * 6, ground + 0.1, 50.0);
               VehicleParticleClient.effect(
                  new MountedWeapons.Effect(
                     new UUID(1167L, i), HumveeWeaponSystem.Weapon.SMOKE.ordinal(), at, ivf.physics.math.Vec3.Z, ivf.physics.math.Vec3.ZERO, at, true, false
                  )
               );
            }
         }
      }
   }

   private static void setup() {
      for (LoadClientBenchmark.Driver d : FLEET) {
         d.player.stopRiding();
         d.entity.discard();
      }

      FLEET.clear();
      phase++;
      age = 0;
      warm = 0;
      ServerLevel level = Minecraft.getInstance().getSingleplayerServer().overworld();
      int scene = scene();
      int count = scene < 2 ? 0 : (scene == 3 ? 8 : 16);

      for (int i = 0; i < count; i++) {
         double x = (i % 4 - 1.5) * 9.0;
         double z = 20 + i / 4 * 11;
         FakePlayer p = FakePlayerFactory.get(level, new GameProfile(UUID.nameUUIDFromBytes(("load-" + i).getBytes(StandardCharsets.UTF_8)), "Load" + i));
         p.setPos(x, ground + 2.0, z);
         Entity entity;
         BodyHandle root;
         if (scene != 3 && scene != 4 && (scene != 5 || i % 2 != 0)) {
            HumveeEntity h = HumveeEntity.spawn(level, x, ground + 0.6, z, 0.0F, HumveeVariant.M1167, HumveeLivery.GREEN);
            if (h == null || !h.mount(p, 0)) {
               throw new IllegalStateException("Truck spawn failed");
            }

            h.rig().engine().start();
            entity = h;
            root = h.rig().car().chassis();
         } else {
            Bmp2Entity b = Bmp2Entity.spawn(level, x, ground + 0.05, z, 0.0F);
            if (b == null || !b.mount(p, 0)) {
               throw new IllegalStateException("BMP spawn failed");
            }

            entity = b;
            root = b.rig().hull();
         }

         FLEET.add(new LoadClientBenchmark.Driver(entity, p, root));
      }

      System.out.println("IVF LOAD setup phase=" + phase + " scene=" + SCENES[scene] + " count=" + count);
   }

   @SubscribeEvent
   public static void server(ServerTickEvent e) {
      if (ENABLED && ready && !completed && failure == null) {
         try {
            IntegratedServer server = Minecraft.getInstance().getSingleplayerServer();
            ServerLevel level = server.overworld();
            VehicleWorld world = VehicleWorld.get(level);
            if (e.phase == Phase.START) {
               if (phase < 0) {
                  setup();
               }

               if (!measuring && ++warm >= 80) {
                  measuring = true;
                  age = 0;
                  TickProfile.takeMeans();
                  System.out.println("IVF LOAD measuring " + phase);
               }

               for (LoadClientBenchmark.Driver d : FLEET) {
                  d.command(!measuring, level.getGameTime() + 1L);
               }

               step = world.physics().snapshot().step();
               start = System.nanoTime();
            } else if (measuring) {
               double ms = (System.nanoTime() - start) / 1000000.0;
               long advanced = world.physics().snapshot().step() - step;
               if (!FLEET.isEmpty() && advanced != 6L) {
                  throw new IllegalStateException("Physics cadence changed: " + advanced);
               }

               double speed = 0.0;

               for (LoadClientBenchmark.Driver d : FLEET) {
                  BodyState s = world.physics().state(d.root);
                  speed += Math.abs(d.speed());
                  if (s.position().y() < ground - 0.4 || s.rotation().rotate(ivf.physics.math.Vec3.Y).y() < 0.5) {
                     throw new IllegalStateException("Fleet left ground/upright");
                  }
               }

               double[] c = TickProfile.takeMeans();
               SERVER.add(
                  String.format(
                     Locale.ROOT,
                     "%d,%s,%d,%.6f,%d,%.5f,%.6f,%.6f,%.6f,%.6f,%.6f",
                     phase,
                     sceneName(),
                     age,
                     ms,
                     advanced,
                     FLEET.isEmpty() ? 0.0 : speed / FLEET.size(),
                     c[0],
                     c[1],
                     c[2],
                     c[3],
                     c[4]
                  )
               );
               if (++age >= 140) {
                  if (!FLEET.isEmpty() && speed / FLEET.size() < 2.0) {
                     throw new IllegalStateException("Fleet was not driving");
                  }

                  measuring = false;
                  if (phase == REPETITIONS * SCENE_COUNT - 1) {
                     completed = true;
                  } else {
                     setup();
                  }
               }
            }
         } catch (Exception var13) {
            failure = var13.toString();
            completed = true;
         }
      }
   }

   public static void presented() {
      if (ENABLED && !finished) {
         PerformanceMetrics.frame(stage());
         if (!measuring && phase >= 0 && warm >= 40 && CAPTURED.add(phase)) {
            try {
               NativeImage image = Screenshot.takeScreenshot(Minecraft.getInstance().getMainRenderTarget());

               try {
                  Files.createDirectories(output());
                  image.writeToFile(output().resolve("scene-" + phase + "-" + sceneName() + ".png"));
               } catch (Throwable var4) {
                  if (image != null) {
                     try {
                        image.close();
                     } catch (Throwable var3) {
                        var4.addSuppressed(var3);
                     }
                  }

                  throw var4;
               }

               if (image != null) {
                  image.close();
               }
            } catch (Exception var5) {
               failure = var5.toString();
            }
         }
      }
   }

   private static void finish(Minecraft mc, String result) {
      if (!finished) {
         finished = true;

         try {
            Files.createDirectories(output());
            PerformanceMetrics.finish();
            ParticleGpuMetrics.finish(output());
            Files.write(output().resolve("server-ticks.csv"), SERVER);
            Files.write(output().resolve("particle-density.csv"), DENSITY);
            Files.writeString(output().resolve("result.txt"), result + "\n");
            Files.writeString(
               output().resolve("scenes.txt"),
               (ONLY < 0 ? String.join("\n", SCENES) : SCENES[ONLY] + (INSTANCE_COMPARISON ? "_original\n" + SCENES[ONLY] + "_instances" : "")) + "\n"
            );
            Files.writeString(
               output().resolve("environment.txt"),
               "resolution="
                  + mc.getWindow().getWidth()
                  + "x"
                  + mc.getWindow().getHeight()
                  + "\nvsync=false\nframe_limit=unlimited\nphysics_hz=120\nrepetitions="
                  + REPETITIONS
                  + "\nclock_origin_nanos="
                  + (System.nanoTime() - ManagementFactory.getRuntimeMXBean().getUptime() * 1000000L)
                  + "\ngpu="
                  + GL11.glGetString(7937)
                  + "\n"
            );
            System.out.println("IVF LOAD " + result);
         } catch (Exception var3) {
            throw new IllegalStateException(var3);
         }

         mc.stop();
      }
   }

   private record Driver(Entity entity, ServerPlayer player, BodyHandle root) {
      boolean tracked() {
         return this.entity instanceof Bmp2Entity;
      }

      double speed() {
         return this.tracked() ? ((Bmp2Entity)this.entity).rig().speed() : ((HumveeEntity)this.entity).rig().speed();
      }

      void command(boolean park, long seq) {
         float throttle = (float)Math.max(0.0, Math.min(1.0, (5.0 - this.speed()) * 0.45));
         if (this.entity instanceof Bmp2Entity b) {
            b.control(this.player, new TrackedNetwork.Controls(b.getId(), seq, park ? 0.0F : throttle, 0.0F, park, false, false, 0.0F, 0.0F, false));
         } else {
            HumveeEntity h = (HumveeEntity)this.entity;
            h.control(this.player, new VehicleNetwork.Controls(h.getId(), seq, park ? 0.0F : throttle, 0.0F, 0.0F, park, false, false));
         }
      }
   }
}
