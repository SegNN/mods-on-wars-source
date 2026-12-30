package ivf.forge.client;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.platform.NativeImage;
import ivf.forge.ForgeAssemblyBinding;
import ivf.forge.client.particle.ParticleBatchAcceptance;
import ivf.forge.client.particle.ParticleCollisionAcceptance;
import ivf.forge.client.particle.VehicleParticleClient;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.MountedWeapons;
import ivf.forge.vehicle.TickProfile;
import ivf.forge.vehicle.VehicleNetwork;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.HumveeLivery;
import ivf.humvee.HumveeVariant;
import ivf.humvee.HumveeWeaponSystem;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.geometry.ShapeProjection;
import ivf.physics.mass.MassProperties;
import ivf.physics.math.Quat;
import ivf.physics.world.ChassisPresentation;
import ivf.physics.world.PhysicsWorld;
import ivf.physics.world.WorldSnapshot;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.GameRules.BooleanValue;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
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
public final class FpsClientBenchmark {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.fpsBenchmark") && !LoadClientBenchmark.ENABLED;
   private static final boolean OVERDRAW = Boolean.getBoolean("ivf.fpsSmokeOverdraw");
   private static final boolean TUMBLING = Boolean.getBoolean("ivf.interpolationSmoke");
   private static final boolean IMPACTS = Boolean.getBoolean("ivf.impactSmoke");
   private static final int REPETITIONS = Integer.getInteger("ivf.fpsRepetitions", 3);
   private static final String[] SCENES = OVERDRAW ? new String[]{"smoke_far", "smoke_near", "smoke_inside"} : new String[]{"particles", "driving", "falling"};
   private static final List<HumveeEntity> VEHICLES = new ArrayList<>();
   private static final List<ServerPlayer> DRIVERS = new ArrayList<>();
   private static final List<String> TICKS = new ArrayList<>(List.of("phase,scene,tick,server_ms,physics_steps,lowest_hull_m,mean_speed_mps"));
   private static final List<String> COSTS = new ArrayList<>(
      List.of("phase,tick,availability_ms,terrain_ms,physics_ms,bind_ms,publish_ms,mean_hull_vy,resting_precision_vehicles,time_ns")
   );
   private static volatile Map<UUID, FpsClientBenchmark.Authority> authority = Map.of();
   private static final List<String> IMPACT_POSES = new ArrayList<>(
      List.of("entity,variant,tick,packet_step,server_step,distance,source_span,origin_error_m,angle_error_deg,prediction_s,rapid,server_speed,server_omega")
   );
   private static final UUID PARTICLE_ID = UUID.fromString("48d1c950-9ff4-4082-9dc2-1d75a2164419");
   private static CompletableFuture<Void> action;
   private static boolean opened;
   private static boolean finished;
   private static boolean collisionVerified;
   private static volatile boolean ready;
   private static volatile boolean measuring;
   private static volatile boolean completed;
   private static volatile String failure;
   private static volatile int phase = -1;
   private static volatile int age;
   private static int clientTicks;
   private static int observedPhase = -2;
   private static int particleTick;
   private static volatile int warmTicks;
   private static double ground;
   private static long serverStarted;
   private static long step;
   private static final Set<Integer> CAPTURED = new HashSet<>();
   private static double maximumWheelPresentationError;
   private static long wheelChecks;
   private static double maximumOriginError;
   private static double maximumAngleError;
   private static long rootChecks;
   private static long denseChecks;
   private static long sparseRestChecks;
   private static double maximumSparseRestDisplacement;

   private FpsClientBenchmark() {
   }

   public static int stage() {
      return LoadClientBenchmark.ENABLED ? LoadClientBenchmark.stage() : (measuring ? phase : -1);
   }

   public static int stageTick() {
      return LoadClientBenchmark.ENABLED ? LoadClientBenchmark.stageTick() : age;
   }

   private static Path output() {
      return Path.of(System.getProperty("ivf.performanceReport"));
   }

   @SubscribeEvent
   public static void client(ClientTickEvent event) {
      if (ENABLED && !finished && event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         clientTicks++;

         try {
            if (action != null && action.isCompletedExceptionally()) {
               action.join();
            }

            if (failure != null) {
               throw new IllegalStateException(failure);
            }

            if (!opened && mc.getOverlay() == null && IvfClientEvents.shader() != null) {
               mc.options.renderDistance().set(5);
               mc.options.simulationDistance().set(6);
               mc.options.pauseOnLostFocus = false;
               mc.options.enableVsync().set(false);
               mc.options.framerateLimit().set(260);
               mc.options.particles().set(ParticleStatus.ALL);
               mc.options.bobView().set(false);
               mc.options.cloudStatus().set(CloudStatus.OFF);
               mc.options.guiScale().set(2);
               mc.options.hideGui = true;
               GameRules rules = new GameRules();
               ((BooleanValue)rules.getRule(GameRules.RULE_DOMOBSPAWNING)).set(false, null);
               ((BooleanValue)rules.getRule(GameRules.RULE_DAYLIGHT)).set(false, null);
               LevelSettings settings = new LevelSettings(
                  "IVF FPS benchmark", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
               );
               mc.createWorldOpenFlows()
                  .createFreshLevel(
                     "ivf-fps-" + System.currentTimeMillis(),
                     settings,
                     new WorldOptions(1167L, false, false),
                     access -> ((WorldPreset)access.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT)).createWorldDimensions()
                  );
               opened = true;
            } else if (opened && action == null && mc.player != null && mc.hasSingleplayerServer()) {
               IntegratedServer server = mc.getSingleplayerServer();
               UUID player = mc.player.getUUID();
               action = CompletableFuture.runAsync(() -> {
                  ServerLevel world = server.overworld();

                  for (int x = -3; x <= 3; x++) {
                     for (int z = -3; z <= 8; z++) {
                        world.getChunk(x, z);
                     }
                  }

                  ground = world.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 0, 0);
                  world.setDayTime(6000L);
                  ServerPlayer p = server.getPlayerList().getPlayer(player);
                  p.teleportTo(world, 20.0, ground + 13.0, 58.0, 145.0F, 18.0F);
                  p.getAbilities().flying = true;
                  p.onUpdateAbilities();
                  ready = true;
               }, server);
            }

            if (ready && observedPhase != phase) {
               observedPhase = phase;
               particleTick = 0;
               VehicleParticleClient.referencePerformanceReset();
            }

            if (ready && phase < 0 && clientTicks > 70 && !collisionVerified) {
               if (!IMPACTS) {
                  ParticleCollisionAcceptance.verify(mc.level, ground);
                  ParticleBatchAcceptance.verify();
                  collisionVerified = true;
                  if (TUMBLING) {
                     SubstepPoseAcceptance.verify(output());
                  }
               }

               collisionVerified = true;
            }

            if (ready && phase >= 0 && (OVERDRAW || phase % 3 == 0) && (measuring || warmTicks >= 15)) {
               particles();
               particleTick++;
            }

            if (!OVERDRAW && measuring && phase % 3 == 2 && mc.level != null) {
               VehicleWorld manager = VehicleWorld.find(mc.level);
               if (manager != null) {
                  for (Entity entity : mc.level.entitiesForRendering()) {
                     if (entity instanceof HumveeEntity h) {
                        ForgeAssemblyBinding binding = manager.ensure(h).binding();
                        double error = binding.presentationSupportError(mc.getFrameTime());
                        maximumWheelPresentationError = Math.max(maximumWheelPresentationError, error);
                        wheelChecks++;
                        if (error > 0.016) {
                           throw new IllegalStateException("Falling tire separated from presented chassis: " + error);
                        }

                        if (TUMBLING && h.poseBuffer.ready() && age > 5) {
                           ForgeAssemblyBinding.PresentationError accuracy = binding.presentationRootError(mc.getFrameTime());
                           rootChecks++;
                           long span = binding.presentationSourceStepSpan(mc.getFrameTime());
                           double displacement = span > 1L ? binding.presentationSourceDisplacement(mc.getFrameTime()) : 0.0;
                           BodyState endpoint = h.telemetry == null ? null : h.telemetry.bodies().get(h.rig().car().chassis().id());
                           boolean rapid = endpoint != null && (endpoint.angularVelocity().length() > 2.0 || Math.abs(endpoint.linearVelocity().y()) > 3.0);
                           WorldSnapshot source = manager.rendered(h, mc.getFrameTime()).snapshot();
                           double prediction = Math.max(0.0, source.time() - h.telemetry.step() / 120.0);
                           FpsClientBenchmark.Authority server = authority.get(h.getUUID());
                           if (IMPACTS) {
                              IMPACT_POSES.add(
                                 String.format(
                                    Locale.ROOT,
                                    "%d,%s,%d,%d,%d,%.6f,%d,%.9f,%.9f,%.9f,%b,%.6f,%.6f",
                                    h.getId(),
                                    h.variant(),
                                    age,
                                    h.telemetry.step(),
                                    server == null ? -1L : server.step(),
                                    server == null ? -1.0 : server.distance(),
                                    span,
                                    accuracy.originMeters(),
                                    Math.toDegrees(accuracy.angleRadians()),
                                    prediction,
                                    rapid,
                                    server == null ? 0.0 : server.speed(),
                                    server == null ? 0.0 : server.omega()
                                 )
                              );
                              if (server != null && (server.speed() > 1.0 || server.omega() > 0.8) && server.step() - h.telemetry.step() > 30L) {
                                 throw new IllegalStateException("Visible moving vehicle stopped receiving poses: " + h.variant() + " " + server);
                              }
                           }

                           BodyState drawn = source.bodies().get(h.rig().car().chassis().id());
                           boolean drawnRapid = drawn != null && (drawn.angularVelocity().length() > 2.0 || Math.abs(drawn.linearVelocity().y()) > 3.0);
                           if (h.telemetry == null || rapid && h.telemetry.poses().size() != 6 || span > 1L && displacement > 2.5E-4 && drawnRapid) {
                              throw new IllegalStateException(
                                 "Client renderer lost physics substeps: id="
                                    + h.getId()
                                    + " age="
                                    + age
                                    + " packet_poses="
                                    + (h.telemetry == null ? -1 : h.telemetry.poses().size())
                                    + " source_span="
                                    + binding.presentationSourceStepSpan(mc.getFrameTime())
                                    + " authority="
                                    + server
                                    + " packet_step="
                                    + h.telemetry.step()
                                    + " timeline_ready="
                                    + h.poseBuffer.ready(h.rig().bodies())
                                    + " drawn_time="
                                    + source.time()
                                    + " drawn_step="
                                    + source.step()
                                    + " drawn_omega="
                                    + (drawn == null ? -1.0 : drawn.angularVelocity().length())
                                    + " drawn_vy="
                                    + (drawn == null ? 0.0 : drawn.linearVelocity().y())
                              );
                           }

                           if (span <= 1L) {
                              denseChecks++;
                           } else {
                              sparseRestChecks++;
                              maximumSparseRestDisplacement = Math.max(maximumSparseRestDisplacement, displacement);
                           }

                           maximumOriginError = Math.max(maximumOriginError, accuracy.originMeters());
                           maximumAngleError = Math.max(maximumAngleError, accuracy.angleRadians());
                           if ((!h.variant().bike() || drawnRapid) && (accuracy.originMeters() > 0.025 || accuracy.angleRadians() > Math.toRadians(1.0))) {
                              throw new IllegalStateException(
                                 "Tumbling presentation drift: "
                                    + h.variant()
                                    + " age="
                                    + age
                                    + " omega="
                                    + endpoint.angularVelocity().length()
                                    + " vy="
                                    + endpoint.linearVelocity().y()
                                    + " "
                                    + accuracy
                              );
                           }
                        }
                     }
                  }
               }
            }

            if (completed) {
               finish(
                  mc,
                  "PASS: completed window-swap frame intervals, "
                     + (
                        IMPACTS
                           ? "eight thrown vehicles: pitbike, Humvee, M939, Toyota, Tigr and MaxxPro"
                           : (
                              OVERDRAW
                                 ? "original QMP smoke at 30 m, 4 m and inside its cloud"
                                 : "original source particles, eight authoritative driving vehicles and eight falling vehicles"
                           )
                     )
                     + ", "
                     + REPETITIONS
                     + " repetitions; no FPS limit or vsync; six physics steps per tick for vehicles."
               );
            }

            if (clientTicks > 3000) {
               throw new IllegalStateException("FPS benchmark timeout phase=" + phase);
            }
         } catch (Exception var22) {
            finish(mc, "FAIL: " + var22);
         }
      }
   }

   private static void particles() {
      if (OVERDRAW) {
         if (particleTick % 10 == 0) {
            Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
            Vec3 point = camera.getPosition();
            Vector3f direction = camera.getLookVector();
            double distance = new double[]{30.0, 4.0, 0.8}[phase % 3];
            ivf.physics.math.Vec3 p = new ivf.physics.math.Vec3(
               point.x + direction.x() * distance, point.y + direction.y() * distance, point.z + direction.z() * distance
            );
            VehicleParticleClient.effect(
               new MountedWeapons.Effect(
                  PARTICLE_ID,
                  HumveeWeaponSystem.Weapon.SMOKE.ordinal(),
                  p,
                  ivf.physics.math.Vec3.Z,
                  ivf.physics.math.Vec3.ZERO,
                  p,
                  true,
                  false,
                  70000 + particleTick,
                  1,
                  ivf.physics.math.Vec3.Y,
                  Block.getId(Blocks.DIRT.defaultBlockState()),
                  0,
                  false
               )
            );
         }
      } else {
         for (int i = 0; i < 5; i++) {
            VehicleParticleClient.referenceMuzzle(
               new String[]{"m2_mrap", "dshk_mrap", "mk19_mrap", "m2humv_turr", "towhamve"}[i], new ivf.physics.math.Vec3(-7 + i * 3, ground + 2.0, 25.0)
            );
         }

         if (particleTick % 10 == 0) {
            ivf.physics.math.Vec3 p = new ivf.physics.math.Vec3(0.0, ground + 0.05, 25.0);
            VehicleParticleClient.effect(
               new MountedWeapons.Effect(
                  PARTICLE_ID, HumveeWeaponSystem.Weapon.SMOKE.ordinal(), p, ivf.physics.math.Vec3.Z, ivf.physics.math.Vec3.ZERO, p, true, false
               )
            );
         }
      }
   }

   @SubscribeEvent
   public static void server(ServerTickEvent event) {
      if (ENABLED && ready && !completed && failure == null) {
         IntegratedServer server = Minecraft.getInstance().getSingleplayerServer();
         if (server != null) {
            try {
               ServerLevel level = server.overworld();
               if (event.phase == Phase.START) {
                  if (phase < 0) {
                     if (++warmTicks < 80) {
                        return;
                     }

                     setup();
                  }

                  if (!measuring) {
                     if (++warmTicks < 60) {
                        return;
                     }

                     measuring = true;
                     age = 0;
                     TickProfile.takeMeans();
                     if (!VEHICLES.isEmpty() && phase % 3 == 2) {
                        PhysicsWorld physics = VehicleWorld.get(level).physics();

                        for (int index = 0; index < VEHICLES.size(); index++) {
                           HumveeEntity h = VEHICLES.get(index);
                           physics.thaw(h.rig().physicalBodies());
                           if (TUMBLING) {
                              ivf.physics.math.Vec3 origin = physics.state(h.rig().car().chassis()).position();
                              ivf.physics.math.Vec3 velocity = new ivf.physics.math.Vec3(
                                 (index % 4 - 1.5) * (IMPACTS ? 8.0 : 1.2), -1 - index % 3, (index / 4 - 0.5) * (IMPACTS ? 8.0 : 1.5)
                              );

                              ivf.physics.math.Vec3 omega = switch (index) {
                                 case 0 -> ivf.physics.math.Vec3.ZERO;
                                 case 1 -> new ivf.physics.math.Vec3(3.0, 0.3, 0.2);
                                 case 2 -> new ivf.physics.math.Vec3(0.2, 0.4, 4.0);
                                 case 3 -> new ivf.physics.math.Vec3(2.0, 3.0, 2.5);
                                 case 4 -> new ivf.physics.math.Vec3(0.8, -1.4, 0.7);
                                 case 5 -> new ivf.physics.math.Vec3(-3.0, 0.3, -0.2);
                                 case 6 -> new ivf.physics.math.Vec3(0.2, -0.4, -4.0);
                                 default -> new ivf.physics.math.Vec3(-2.0, -3.0, 2.5);
                              };
                              if (IMPACTS) {
                                 omega = omega.multiply(2.0);
                              }

                              for (BodyHandle body : h.rig().physicalBodies()) {
                                 BodyState state = physics.state(body);
                                 MassProperties mass = physics.aggregateMass(body);
                                 ivf.physics.math.Vec3 v = velocity.add(omega.cross(state.centerOfMass().subtract(origin)));
                                 physics.addImpulse(body, v.multiply(mass.mass()), state.centerOfMass());
                                 physics.addAngularImpulse(body, mass.inertia().rotated(state.rotation()).multiply(omega));
                              }
                           }
                        }
                     }

                     System.out.println("IVF FPS measure phase=" + phase + " scene=" + SCENES[phase % 3]);
                  }

                  if (phase % 3 == 1) {
                     for (int i = 0; i < VEHICLES.size(); i++) {
                        VEHICLES.get(i)
                           .control(
                              (Player)DRIVERS.get(i),
                              new VehicleNetwork.Controls(VEHICLES.get(i).getId(), level.getGameTime(), 1.0F, 0.0F, 0.0F, false, false, false, false)
                           );
                     }
                  }

                  VehicleWorld manager = VehicleWorld.find(level);
                  step = manager == null ? 0L : manager.physics().snapshot().step();
                  serverStarted = System.nanoTime();
               } else if (measuring) {
                  double millis = (System.nanoTime() - serverStarted) / 1000000.0;
                  double lowest = Double.POSITIVE_INFINITY;
                  double speed = 0.0;
                  VehicleWorld manager = VehicleWorld.find(level);
                  long advanced = manager == null ? 0L : manager.physics().snapshot().step() - step;
                  if (!VEHICLES.isEmpty() && advanced != 6L) {
                     throw new IllegalStateException("Physics rate changed: " + advanced);
                  }

                  for (HumveeEntity h : VEHICLES) {
                     PhysicsWorld physics = manager.physics();
                     BodyHandle hull = h.rig().car().chassis();
                     lowest = Math.min(lowest, ShapeProjection.range(physics.definition(hull), physics.state(hull), ivf.physics.math.Vec3.Y).minimum() - ground);
                     speed += h.rig().speed();
                     if (manager.held(h)) {
                        throw new IllegalStateException("Benchmark vehicle terrain held");
                     }
                  }

                  if (lowest < (TUMBLING ? -0.1 : -0.05)) {
                     throw new IllegalStateException("Benchmark hull penetrated ground: " + lowest);
                  }

                  double[] costs = TickProfile.takeMeans();
                  double vy = 0.0;
                  int precision = 0;
                  HashMap<UUID, FpsClientBenchmark.Authority> observed = new HashMap<>();

                  for (HumveeEntity hx : VEHICLES) {
                     vy += manager.physics().state(hx.rig().car().chassis()).linearVelocity().y();
                     if (hx.rig().car().restingPrecision()) {
                        precision++;
                     }
                  }

                  if (IMPACTS) {
                     for (HumveeEntity hxx : VEHICLES) {
                        BodyState root = manager.physics().state(hxx.rig().car().chassis());
                        observed.put(
                           hxx.getUUID(),
                           new FpsClientBenchmark.Authority(
                              manager.physics().snapshot().step(),
                              (double)hxx.distanceTo((Entity)level.players().get(0)),
                              root.linearVelocity().length(),
                              root.angularVelocity().length()
                           )
                        );
                     }

                     authority = Map.copyOf(observed);
                  }

                  COSTS.add(
                     String.format(
                        Locale.ROOT,
                        "%d,%d,%.6f,%.6f,%.6f,%.6f,%.6f,%.6f,%d,%d",
                        phase,
                        age,
                        costs[0],
                        costs[1],
                        costs[2],
                        costs[3],
                        costs[4],
                        VEHICLES.isEmpty() ? 0.0 : vy / VEHICLES.size(),
                        precision,
                        System.nanoTime()
                     )
                  );
                  TICKS.add(
                     String.format(
                        Locale.ROOT,
                        "%d,%s,%d,%.6f,%d,%.6f,%.6f",
                        phase,
                        SCENES[phase % 3],
                        age,
                        millis,
                        advanced,
                        lowest,
                        VEHICLES.isEmpty() ? 0.0 : speed / VEHICLES.size()
                     )
                  );
                  if (++age >= 100) {
                     measuring = false;
                     if (phase == REPETITIONS * 3 - 1) {
                        completed = true;
                     } else {
                        setup();
                     }
                  }
               }
            } catch (Exception var20) {
               failure = var20.toString();
               completed = true;
            }
         }
      }
   }

   private static void setup() {
      for (ServerPlayer driver : DRIVERS) {
         driver.stopRiding();
      }

      DRIVERS.clear();

      for (HumveeEntity h : VEHICLES) {
         h.discard();
      }

      VEHICLES.clear();
      phase = IMPACTS ? 2 : phase + 1;
      warmTicks = 0;
      age = 0;
      ServerLevel level = Minecraft.getInstance().getSingleplayerServer().overworld();
      if (!OVERDRAW && phase % 3 != 0) {
         for (int i = 0; i < 8; i++) {
            double spacing = TUMBLING && phase % 3 == 2 ? 9.0 : 4.5;
            double row = TUMBLING && phase % 3 == 2 ? 12.0 : 7.0;
            double x = (i % 4 - 1.5) * spacing;
            double z = 20.0 + i / 4 * row;
            HumveeVariant variant = IMPACTS
               ? new HumveeVariant[]{
                  HumveeVariant.PITBIKE,
                  HumveeVariant.M1167_M2,
                  HumveeVariant.M939,
                  HumveeVariant.TOYOTA,
                  HumveeVariant.TIGR_M1,
                  HumveeVariant.MAXXPRO,
                  HumveeVariant.PITBIKE,
                  HumveeVariant.M1167_M2
               }[i]
               : HumveeVariant.M1167_M2;
            HumveeEntity h = HumveeEntity.spawn(level, x, ground + (phase % 3 == 2 ? 12.0 : 0.35), z, 0.0F, variant, HumveeLivery.GREEN);
            if (h == null) {
               throw new IllegalStateException("Cannot spawn FPS vehicle phase=" + phase + " index=" + i + " x=" + x + " z=" + z);
            }

            VEHICLES.add(h);
            if (phase % 3 != 2) {
               FakePlayer driver = FakePlayerFactory.get(
                  level, new GameProfile(UUID.nameUUIDFromBytes(("fps-driver-" + i).getBytes(StandardCharsets.UTF_8)), "FPS" + i)
               );
               driver.setPos(x, ground + 2.0, z);
               if (!h.mount(driver, 0)) {
                  throw new IllegalStateException("Cannot mount FPS driver");
               }

               DRIVERS.add(driver);
               h.rig().engine().start();
            } else {
               PhysicsWorld physics = VehicleWorld.get(level).physics();
               if (TUMBLING) {
                  ivf.physics.math.Vec3 origin = physics.state(h.rig().car().chassis()).position();
                  Quat q = ChassisPresentation.fromAngles(i * 0.35, i % 3 == 1 ? 1.2 : 0.25, i % 3 == 2 ? 2.8 : 0.4);
                  WorldSnapshot start = physics.snapshot();

                  for (BodyHandle body : h.rig().physicalBodies()) {
                     BodyState s = start.bodies().get(body.id());
                     ivf.physics.math.Vec3 p = origin.add(q.rotate(s.position().subtract(origin)));
                     Quat rotation = q.multiply(s.rotation());
                     ivf.physics.math.Vec3 center = p.add(rotation.rotate(s.rotation().conjugate().rotate(s.centerOfMass().subtract(s.position()))));
                     physics.restoreLoosePose(body, new BodyState(p, rotation, center, ivf.physics.math.Vec3.ZERO, ivf.physics.math.Vec3.ZERO, true));
                  }
               }

               physics.freeze(h.rig().physicalBodies());
            }
         }
      }
   }

   public static void presented() {
      if (LoadClientBenchmark.ENABLED) {
         LoadClientBenchmark.presented();
      } else if (ENABLED && !finished) {
         PerformanceMetrics.frame(measuring ? phase : -1);
         if (!measuring && phase >= 0 && warmTicks >= 40 && CAPTURED.add(phase)) {
            try {
               NativeImage image = Screenshot.takeScreenshot(Minecraft.getInstance().getMainRenderTarget());

               try {
                  Files.createDirectories(output());
                  image.writeToFile(output().resolve("scene-" + phase + "-" + SCENES[phase % 3] + ".png"));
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
         if (TUMBLING && result.startsWith("PASS:") && (rootChecks < 600L || denseChecks < 200L)) {
            result = "FAIL: too few native tumble checks: " + rootChecks + " / dense=" + denseChecks;
         }

         try {
            Files.createDirectories(output());
            PerformanceMetrics.finish();
            ParticleGpuMetrics.finish(output());
            Files.write(output().resolve("server-ticks.csv"), TICKS);
            Files.write(output().resolve("tick-costs.csv"), COSTS);
            if (IMPACTS) {
               Files.write(output().resolve("impact-poses.csv"), IMPACT_POSES);
            }

            Files.writeString(output().resolve("result.txt"), result + "\n");
            Files.writeString(
               output().resolve("wheel-presentation.txt"), "checks=" + wheelChecks + "\nmaximum_added_hub_gap_m=" + maximumWheelPresentationError + "\n"
            );
            if (TUMBLING) {
               Files.writeString(
                  output().resolve("tumbling-presentation.txt"),
                  "checks="
                     + rootChecks
                     + "\ndense_step_checks="
                     + denseChecks
                     + "\nsparse_rest_checks="
                     + sparseRestChecks
                     + "\nmaximum_sparse_rest_displacement_m="
                     + maximumSparseRestDisplacement
                     + "\nmaximum_added_origin_error_m="
                     + maximumOriginError
                     + "\nmaximum_added_angle_error_deg="
                     + Math.toDegrees(maximumAngleError)
                     + "\n"
               );
            }

            Files.writeString(
               output().resolve("environment.txt"),
               "resolution=1280x720\nwindow=visible\nvsync=false\ngui=false\nframerate_option=260 (Minecraft maximum means unlimited)\nrepetitions="
                  + REPETITIONS
                  + "\nframe_measurement=after completed Window.updateDisplay/GLFW swap\njava="
                  + System.getProperty("java.runtime.version")
                  + "\ngpu="
                  + GL11.glGetString(7937)
                  + "\n"
            );
            System.out.println("IVF FPS " + result);
         } catch (Exception var3) {
            throw new IllegalStateException(var3);
         }

         mc.stop();
      }
   }

   private record Authority(long step, double distance, double speed, double omega) {
   }
}
