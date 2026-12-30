package ivf.forge.client;

import com.mojang.authlib.GameProfile;
import ivf.aircraft.ah1z.Ah1zDamageModel;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.ah1z.Ah1zEntity;
import ivf.forge.launcher.LauncherRegistry;
import ivf.forge.launcher.LauncherSpec;
import ivf.forge.launcher.RocketEntity;
import ivf.forge.launcher.ShellEntity;
import ivf.forge.launcher.Zu23Entity;
import ivf.forge.vehicle.BallisticDamage;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.MountedWeapons;
import ivf.forge.vehicle.TrackedBallistics;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.HumveeDamage;
import ivf.humvee.HumveeLivery;
import ivf.humvee.HumveeRig;
import ivf.humvee.HumveeVariant;
import ivf.humvee.HumveeWeaponSystem;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import ivf.physics.tracks.TrackedSpec;
import ivf.physics.vehicle.WheeledVehicle;
import ivf.physics.world.PhysicsWorld;
import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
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
import net.minecraft.world.phys.AABB;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class DamageClientBenchmark {
   public static final boolean ENABLED = Boolean.getBoolean("ivf.damageBenchmark");
   private static final String[] SCENES = System.getProperty("ivf.damageScenes", "intact,bullets,ap,he,rockets,parts,fire,destroy").split(",");
   private static final int SCENE_TICKS = Integer.getInteger("ivf.damageSceneTicks", 200);
   private static final int WARM_TICKS = Integer.getInteger("ivf.damageWarmTicks", 60);
   private static final List<String> SUBJECTS = subjects(System.getProperty("ivf.damageSubjects", "all"));
   private static final String SEAT = System.getProperty("ivf.damageSeat", "none");
   private static final Set<String> PARTS = new HashSet<>(
      Arrays.stream(System.getProperty("ivf.damageParts", "").split(",")).filter(x -> !x.isBlank()).toList()
   );
   private static double windowWorst;
   private static int windowFrames;
   private static int windowSlow;
   private static volatile double serverWindowWorst;
   private static Vec3 driveStart;
   private static int driveVehicle = -1;
   private static volatile String serverDebris = "";
   private static final int TURN_AFTER = Integer.getInteger("ivf.damageTurnAfter", -1);
   private static final int WALL_AT = Integer.getInteger("ivf.damageWallAt", 0);
   private static final int BRAKE = Integer.getInteger("ivf.damageBrake", 0);
   private static double debrisPeak;
   private static double yawPeak;
   private static String debrisPeakAt = "";
   private static final List<String> FRAMES = new ArrayList<>(List.of("subject,scene,frame_ms,time_ns"));
   private static final List<String> CLIENT = new ArrayList<>(List.of("subject,scene,tick,client_tick_ms,particles"));
   private static final List<String> SERVER = new ArrayList<>(List.of("subject,scene,tick,server_ms"));
   private static final List<String> TABLE = new ArrayList<>(
      List.of(
         "subject,scene,frames,fps_median,fps_mean,worst_ms,p99_ms,over_50,over_100,over_250,client_tick_p99,client_tick_max,server_p50,server_p99,server_max,particles_max,gc,gc_ms,warm_worst_ms,client_bodies,server_bodies,client_entities,heap_mb,state"
      )
   );
   private static final List<String> SUMMARY = new ArrayList<>();
   private static final Random RANDOM = new Random(26102026L);
   private static CompletableFuture<Void> action;
   private static boolean opened;
   private static boolean finished;
   private static volatile boolean ready;
   private static volatile boolean measuring;
   private static volatile boolean completed;
   private static volatile String failure;
   private static volatile int subject = -1;
   private static volatile int scene = -1;
   private static volatile int age;
   private static volatile int warm;
   private static volatile Entity target;
   private static HumveeEntity launcher;
   private static final List<Entity> GROUP = new ArrayList<>();
   private static final String[] BATTLE = new String[]{
      "m1167_m2", "ural4320", "bmp2", "t72a", "btr80up", "m939", "m1a2", "brdm2", "maxxpro_m2", "m2a3", "tigr_m", "bmp2d"
   };
   private static final Map<Integer, HumveeEntity> LAUNCHERS = new HashMap<>();
   private static ServerPlayer gunner;
   private static UUID player;
   private static double ground;
   private static long lastFrame;
   private static long lastWall;
   private static long clientStart;
   private static long serverStart;
   private static long gcCount;
   private static long gcMillis;
   private static double warmWorst;
   private static int clientTicks;
   private static int readyTicks;
   private static int particlesMax;
   private static volatile int clientBodiesSeen;
   private static volatile int clientEntitiesSeen;
   private static final int ORIGIN = Integer.getInteger("ivf.damageOrigin", 0);

   private DamageClientBenchmark() {
   }

   private static Path output() {
      return Path.of(System.getProperty("ivf.damageReport"));
   }

   private static List<String> subjects(String spec) {
      ArrayList<String> out = new ArrayList<>();

      for (String part : spec.split(",")) {
         String var6 = part.trim();
         switch (var6) {
            case "wheeled":
               out.addAll(
                  List.of(
                     "m1167_m2",
                     "m1114_mk19",
                     "m1036_tow",
                     "m939",
                     "ural4320",
                     "ural4320_s60",
                     "bm21",
                     "himars",
                     "btr80up",
                     "brdm2",
                     "maxxpro_m2",
                     "tigr_m",
                     "toyota",
                     "pitbike",
                     "quad",
                     "scout"
                  )
               );
               break;
            case "tracked":
               for (TrackedSpec s : TrackedSpec.all()) {
                  out.add(s.itemId());
               }
               break;
            case "air":
               out.addAll(List.of("su25", "ah1z", "zu23"));
               break;
            case "all":
               out.addAll(subjects("wheeled"));
               out.addAll(subjects("tracked"));
               out.addAll(subjects("air"));
            case "":
               break;
            default:
               out.add(part.trim());
         }
      }

      return out;
   }

   @SubscribeEvent
   public static void client(ClientTickEvent event) {
      if (ENABLED && !finished) {
         Minecraft mc = Minecraft.getInstance();
         if (event.phase == Phase.START) {
            clientStart = System.nanoTime();
         } else {
            clientTicks++;
            if (clientTicks % 10 == 0 && mc.level != null) {
               VehicleWorld world = VehicleWorld.find(mc.level);
               clientBodiesSeen = world == null ? 0 : world.physics().snapshot().bodies().size();
               clientEntitiesSeen = mc.level.getEntityCount();
            }

            if (measuring) {
               int particles = mc.particleEngine == null ? 0 : Integer.parseInt(Objects.toString(mc.particleEngine.countParticles(), "0"));
               particlesMax = Math.max(particlesMax, particles);
               CLIENT.add(String.format(Locale.ROOT, "%d,%d,%d,%.4f,%d", subject, scene, age, (System.nanoTime() - clientStart) / 1000000.0, particles));
            }

            try {
               if (action != null && action.isCompletedExceptionally()) {
                  action.join();
               }

               if (failure != null) {
                  throw new IllegalStateException(failure);
               }

               if (ready && (mc.getConnection() == null || mc.level == null)) {
                  throw new IllegalStateException("Disconnected in " + where());
               }

               if (!opened && mc.getOverlay() == null && IvfClientEvents.shader() != null) {
                  mc.options.renderDistance().set(8);
                  mc.options.simulationDistance().set(6);
                  mc.options.pauseOnLostFocus = false;
                  mc.options.enableVsync().set(false);
                  mc.options.framerateLimit().set(260);
                  mc.options.particles().set(ParticleStatus.ALL);
                  mc.options.bobView().set(false);
                  mc.options.guiScale().set(2);
                  GameRules rules = new GameRules();
                  ((BooleanValue)rules.getRule(GameRules.RULE_DOMOBSPAWNING)).set(false, null);
                  ((BooleanValue)rules.getRule(GameRules.RULE_DAYLIGHT)).set(false, null);
                  LevelSettings settings = new LevelSettings(
                     "IVF damage benchmark", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
                  );
                  mc.createWorldOpenFlows()
                     .createFreshLevel(
                        "ivf-damage-" + System.currentTimeMillis(),
                        settings,
                        new WorldOptions(2610L, false, false),
                        access -> ((WorldPreset)access.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT)).createWorldDimensions()
                     );
                  opened = true;
               } else if (opened && action == null && mc.player != null && mc.hasSingleplayerServer()) {
                  IntegratedServer server = mc.getSingleplayerServer();
                  player = mc.player.getUUID();
                  action = CompletableFuture.runAsync(() -> {
                     ServerLevel world = server.overworld();

                     for (int arena = 0; arena < 2; arena++) {
                        for (int x = -4; x <= 4; x++) {
                           for (int z = -4; z <= 4; z++) {
                              world.getChunk((ORIGIN + arena * 400 >> 4) + x, z);
                           }
                        }
                     }

                     ground = world.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 0, 0);
                     world.setDayTime(6000L);
                     ServerPlayer p = server.getPlayerList().getPlayer(player);
                     p.getAbilities().flying = true;
                     p.onUpdateAbilities();
                     if (ORIGIN != 0) {
                        p.teleportTo(world, ORIGIN, ground + 3.0, 0.0, 0.0F, 0.0F);
                     }

                     ready = true;
                  }, server);
               }

               if (scene >= 0 && (SCENES[scene].equals("drive_away") || SCENES[scene].equals("drive")) && mc.player != null) {
                  boolean turning = TURN_AFTER >= 0 && age >= TURN_AFTER;
                  boolean braking = turning && age < TURN_AFTER + BRAKE;
                  mc.options.keyUp.setDown(measuring && mc.player.getVehicle() != null && !braking);
                  mc.options.keyDown.setDown(measuring && braking);
                  mc.options.keyLeft.setDown(measuring && turning);
                  if (measuring) {
                     driveSample(mc);
                  }

                  if (measuring && clientTicks % 100 == 0) {
                     driveWindow(mc);
                  }
               } else if (SEAT.equals("driver") && mc.player != null) {
                  boolean riding = mc.player.getVehicle() != null;
                  mc.options.keyUp.setDown(riding && measuring && clientTicks / 20 % 4 == 0);
                  mc.options.keyLeft.setDown(riding && measuring);
               }

               if (completed) {
                  finish(
                     mc,
                     failure == null
                        ? "PASS: " + SUBJECTS.size() + " subjects x " + SCENES.length + " scenes of " + SCENE_TICKS + " ticks"
                        : "FAIL: " + failure
                  );
               }

               if (ready) {
                  readyTicks++;
               }

               if (readyTicks > SUBJECTS.size() * SCENES.length * (SCENE_TICKS + WARM_TICKS + 40) * 3 + 2400 || clientTicks > 400000) {
                  throw new IllegalStateException("Damage benchmark timeout in " + where());
               }
            } catch (Exception var4) {
               finish(mc, "FAIL: " + var4);
            }
         }
      }
   }

   private static void driveSample(Minecraft mc) {
      if (mc.player != null && mc.player.getVehicle() instanceof HumveeEntity h && mc.level != null) {
         VehicleWorld world = VehicleWorld.get(mc.level);
         BodyState hull = world.root(h);
         if (driveVehicle != h.getId()) {
            driveVehicle = h.getId();
            driveStart = hull.position();
            debrisPeak = 0.0;
            yawPeak = 0.0;
            debrisPeakAt = "";
         }

         yawPeak = Math.max(yawPeak, Math.abs(hull.angularVelocity().y()));

         for (BodyHandle body : h.rig().debrisBodies()) {
            if (world.physics().containsBody(body.id())) {
               BodyState s = world.physics().state(body);
               double v = s.linearVelocity().length();
               if (v > debrisPeak) {
                  debrisPeak = v;
                  debrisPeakAt = String.format(
                     Locale.ROOT,
                     "%s at %.0f m, age %d",
                     body.id().substring(body.id().lastIndexOf(47) + 1),
                     s.position().subtract(hull.position()).length(),
                     age
                  );
               }
            }
         }
      }
   }

   private static void driveWindow(Minecraft mc) {
      StringBuilder line = new StringBuilder("IVF DAMAGE drive window " + where());
      if (mc.player != null && mc.player.getVehicle() instanceof HumveeEntity h && mc.level != null) {
         VehicleWorld world = VehicleWorld.get(mc.level);
         Vec3 root = world.root(h).position();
         if (driveStart == null) {
            driveStart = root;
         }

         line.append(
            String.format(
               Locale.ROOT,
               " | gone %.0f m, speed %.1f m/s, yaw %.2f rad/s, client bodies %d | debris %d, peak v %.1f (%s), yaw peak %.2f",
               root.subtract(driveStart).length(),
               world.root(h).linearVelocity().length(),
               world.root(h).angularVelocity().y(),
               clientBodiesSeen,
               h.rig().debrisBodies().size(),
               debrisPeak,
               debrisPeakAt,
               yawPeak
            )
         );
         if (h.rig().debrisBodies().size() <= 3) {
            for (BodyHandle body : h.rig().debrisBodies()) {
               if (!world.physics().containsBody(body.id())) {
                  line.append(" | client ").append(body.id().substring(body.id().lastIndexOf(47) + 1)).append(" gone");
               } else {
                  BodyState s = world.physics().state(body);
                  line.append(
                     String.format(
                        Locale.ROOT,
                        " | client %s at %.0f m y %.1f v %.1f%s",
                        body.id().substring(body.id().lastIndexOf(47) + 1),
                        s.position().subtract(root).length(),
                        s.position().y(),
                        s.linearVelocity().length(),
                        world.physics().frozen(body) ? " frozen" : ""
                     )
                  );
               }
            }
         }

         if (h.rig().debrisBodies().size() <= 3) {
            line.append(" | server:").append(serverDebris);
         }
      }

      line.append(
         String.format(
            Locale.ROOT,
            " | frames %d (fps %.0f), worst %.1f ms, over 50 ms %d | server worst %.1f ms",
            windowFrames,
            windowFrames / 5.0,
            windowWorst,
            windowSlow,
            serverWindowWorst
         )
      );
      System.out.println(line);
      windowWorst = 0.0;
      windowFrames = 0;
      windowSlow = 0;
      serverWindowWorst = 0.0;
   }

   private static String where() {
      return subject < 0 ? "setup" : SUBJECTS.get(subject) + "/" + (scene < 0 ? "-" : SCENES[scene]) + " age " + age;
   }

   public static void presented() {
      if (ENABLED && !finished) {
         long now = System.nanoTime();
         long wall = System.currentTimeMillis();
         if (lastFrame != 0L && subject >= 0 && scene >= 0) {
            double ms = (now - lastFrame) / 1000000.0;
            if (measuring) {
               FRAMES.add(String.format(Locale.ROOT, "%d,%d,%.4f,%d", subject, scene, ms, now));
               windowWorst = Math.max(windowWorst, ms);
               windowFrames++;
               if (ms > 50.0) {
                  windowSlow++;
               }
            } else {
               warmWorst = Math.max(warmWorst, ms);
            }

            if (ms > 50.0) {
               System.out
                  .println(
                     "IVF DAMAGE long frame "
                        + String.format(Locale.ROOT, "%.1f", ms)
                        + " ms wall "
                        + lastWall
                        + ".."
                        + wall
                        + " "
                        + where()
                        + (measuring ? "" : " (warm-up)")
                  );
            }
         }

         lastFrame = now;
         lastWall = wall;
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
                  if (subject < 0) {
                     if (++warm < 40) {
                        return;
                     }

                     subject = 0;
                     setup(level, 0);
                  }

                  if (!measuring && ++warm >= WARM_TICKS) {
                     measuring = true;
                     age = 0;
                     particlesMax = 0;
                     gcMark();
                     start(level);
                     System.out.println("IVF DAMAGE measure " + where() + " " + state());
                  }

                  if (measuring) {
                     attack(level);
                  }

                  if (measuring && age % 100 == 0 && target instanceof HumveeEntity sh && !sh.isRemoved()) {
                     PhysicsWorld sw = VehicleWorld.get(level).physics();
                     Vec3 sr = sw.state(sh.rig().car().chassis()).position();
                     StringBuilder out = new StringBuilder();

                     for (BodyHandle body : sh.rig().debrisBodies()) {
                        if (sw.containsBody(body.id())) {
                           BodyState st = sw.state(body);
                           out.append(
                              String.format(
                                 Locale.ROOT,
                                 " %s at %.0f m y %.1f v %.1f%s",
                                 body.id().substring(body.id().lastIndexOf(47) + 1),
                                 st.position().subtract(sr).length(),
                                 st.position().y(),
                                 st.linearVelocity().length(),
                                 sw.frozen(body) ? " frozen" : ""
                              )
                           );
                        }
                     }

                     serverDebris = out
                        + String.format(
                           Locale.ROOT, " (client-driven %b, loaded chunks %d)", VehicleWorld.get(level).clientDriven(sh), level.getChunkSource().getLoadedChunksCount()
                        );
                  }

                  serverStart = System.nanoTime();
               } else if (measuring) {
                  double serverMs = (System.nanoTime() - serverStart) / 1000000.0;
                  serverWindowWorst = Math.max(serverWindowWorst, serverMs);
                  SERVER.add(String.format(Locale.ROOT, "%d,%d,%d,%.4f", subject, scene, age, serverMs));
                  if (++age >= SCENE_TICKS) {
                     measuring = false;
                     summarize(Minecraft.getInstance());
                     if (scene < SCENES.length - 1) {
                        setup(level, scene + 1);
                     } else if (subject < SUBJECTS.size() - 1) {
                        if (target != null && !target.isRemoved()) {
                           target.discard();
                        }

                        for (Entity m : GROUP) {
                           if (!m.isRemoved()) {
                              m.discard();
                           }
                        }

                        GROUP.clear();
                        target = null;
                        subject++;
                        setup(level, 0);
                     } else {
                        completed = true;
                     }
                  }
               }
            } catch (Exception var10) {
               failure = var10.toString();
               var10.printStackTrace();
               completed = true;
            }
         }
      }
   }

   private static int arena() {
      return subject % 2;
   }

   private static double ox() {
      return ORIGIN + arena() * 400;
   }

   private static boolean gone() {
      return GROUP.isEmpty() ? dead(target) : GROUP.stream().allMatch(DamageClientBenchmark::dead);
   }

   private static boolean dead(Entity e) {
      return e == null || e.isRemoved() || e instanceof Ah1zEntity a && a.wrecked() || e instanceof Su25Entity s && s.wreckStage().destroyed();
   }

   private static int battle() {
      String name = SUBJECTS.get(subject);
      return name.startsWith("battle") ? Integer.parseInt(name.substring(6)) : 0;
   }

   private static void each(Runnable action) {
      if (GROUP.isEmpty()) {
         action.run();
      } else {
         Entity was = target;

         try {
            for (Entity member : List.copyOf(GROUP)) {
               if (!dead(member)) {
                  target = member;
                  action.run();
               }
            }
         } finally {
            target = was;
         }
      }
   }

   private static void setup(ServerLevel level, int next) {
      scene = next;
      warm = 0;
      age = 0;
      warmWorst = 0.0;
      String name = SUBJECTS.get(subject);
      if (battle() > 0) {
         for (int i = 0; i < battle(); i++) {
            if (GROUP.size() <= i || dead(GROUP.get(i))) {
               if (GROUP.size() > i && !GROUP.get(i).isRemoved()) {
                  GROUP.get(i).discard();
               }

               double a = (Math.PI * 2) * i / battle();
               Entity member = spawn(level, BATTLE[i % BATTLE.length], ox() + Math.sin(a) * 14.0, ground, (float)Math.toDegrees(a) + 90.0F);
               if (member == null) {
                  throw new IllegalStateException("Cannot spawn " + BATTLE[i % BATTLE.length]);
               }

               if (GROUP.size() > i) {
                  GROUP.set(i, member);
               } else {
                  GROUP.add(member);
               }
            }
         }

         target = GROUP.stream().filter(e -> !dead(e)).findFirst().orElse(GROUP.get(0));
      } else if (gone()) {
         if (target != null && !target.isRemoved()) {
            target.discard();
         }

         target = spawn(level, name, ox(), ground, 0.0F);
         if (target == null) {
            throw new IllegalStateException("Cannot spawn " + name);
         }
      }

      if (gunner == null) {
         gunner = FakePlayerFactory.get(level, new GameProfile(UUID.nameUUIDFromBytes("damage-gunner".getBytes(StandardCharsets.UTF_8)), "DamageGunner"));
      }

      launcher = LAUNCHERS.computeIfAbsent(
         arena(), ax -> HumveeEntity.spawn(level, ox() - 44.0, ground + 0.6, -14.0, 90.0F, HumveeVariant.M1036_TOW, HumveeLivery.SAND)
      );
      if (launcher == null) {
         throw new IllegalStateException("Cannot spawn the launcher");
      } else {
         gunner.setPos(ox() - 30.0, ground + 1.6, 0.0);
         ServerPlayer p = level.getServer().getPlayerList().getPlayer(player);
         if (SEAT.equals("none") && p.getVehicle() != null) {
            p.stopRiding();
         }

         if (!SEAT.equals("none")) {
            seat(level, p);
            System.out.println("IVF DAMAGE scene " + where() + " " + state() + " seated " + (p.getVehicle() == target));
         } else {
            double far = battle() > 0 ? 32.0 : (!(target instanceof Su25Entity) && !(target instanceof Ah1zEntity) ? 15.0 : 22.0);
            watch(level, p, far);
            System.out.println("IVF DAMAGE scene " + where() + " " + state());
         }
      }
   }

   private static void watch(ServerLevel level, ServerPlayer p, double far) {
      net.minecraft.world.phys.Vec3 c = battle() <= 0 && target != null && !target.isRemoved()
         ? centre(target)
         : new net.minecraft.world.phys.Vec3(ox(), ground + 1.0, 0.0);
      net.minecraft.world.phys.Vec3 eye = new net.minecraft.world.phys.Vec3(ox() + far * 0.8, ground + 4.0, far * 0.6);
      net.minecraft.world.phys.Vec3 d = c.subtract(eye);
      p.teleportTo(
         level,
         eye.x,
         eye.y - 1.62,
         eye.z,
         (float)Math.toDegrees(Math.atan2(-d.x, d.z)),
         (float)(-Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z))))
      );
      if (!p.getAbilities().flying) {
         p.getAbilities().flying = true;
         p.onUpdateAbilities();
      }
   }

   private static void seat(ServerLevel level, ServerPlayer p) {
      if (p.getVehicle() != target) {
         p.stopRiding();
         net.minecraft.world.phys.Vec3 c = centre(target);
         p.teleportTo(level, c.x, c.y + 1.0, c.z, p.getYRot(), p.getXRot());
         boolean gun = SEAT.equals("gunner");
         boolean ok = target instanceof HumveeEntity h
            ? h.mount(p, gun && h.variant().gunnerSeat() >= 0 ? h.variant().gunnerSeat() : 0)
            : (
               target instanceof Bmp2Entity t
                  ? t.mount(p, gun ? 1 : 0)
                  : (
                     target instanceof Su25Entity ax
                        ? ax.mount(p)
                        : (
                           target instanceof Ah1zEntity a
                              ? a.mount(p, gun ? 1 : 0)
                              : target instanceof Zu23Entity z && z.interact(p, InteractionHand.MAIN_HAND).consumesAction()
                        )
                  )
            );
         if (!ok) {
            System.out.println("IVF DAMAGE cannot seat the player in " + where());
         }

         if (target instanceof HumveeEntity hx && !gun) {
            hx.rig().engine().start();
         }
      }
   }

   private static Entity spawn(ServerLevel level, String name, double x, double y, float yaw) {
      switch (name) {
         case "su25":
            return Su25Entity.spawn(level, x, y, 0.0, yaw);
         case "ah1z":
            return Ah1zEntity.spawn(level, x, y, 0.0, yaw);
         case "zu23":
            Zu23Entity gun = new Zu23Entity((EntityType<? extends Zu23Entity>)LauncherRegistry.ZU23_ENTITY.get(), level);
            gun.setPos(x, y, 0.0);
            gun.place(yaw, ItemStack.EMPTY);
            gun.setAmmo(100);
            level.addFreshEntity(gun);
            return gun;
         default:
            return spawn(level, name, x, y, 0.0, yaw);
      }
   }

   private static Entity spawn(ServerLevel level, String name, double x, double y, double z, float yaw) {
      for (TrackedSpec spec : TrackedSpec.all()) {
         if (spec.itemId().equals(name)) {
            return Bmp2Entity.spawn(level, x, y + 0.6, z, yaw, spec);
         }
      }

      HumveeVariant variant = HumveeVariant.valueOf(name.toUpperCase(Locale.ROOT));
      return HumveeEntity.spawn(level, x, y + 0.6, z, yaw, variant, variant.liveries().get(0));
   }

   private static net.minecraft.world.phys.Vec3 centre(Entity e) {
      AABB box = e.getBoundingBox();
      net.minecraft.world.phys.Vec3 c = box.getCenter();
      if (e instanceof HumveeEntity h && !h.isRemoved()) {
         Vec3 r = VehicleWorld.get(h.level()).root(h).position();
         return new net.minecraft.world.phys.Vec3(r.x(), r.y(), r.z());
      } else if (e instanceof Bmp2Entity t && !t.isRemoved()) {
         Vec3 r = t.hullPose().position();
         return new net.minecraft.world.phys.Vec3(r.x(), r.y() + 0.4, r.z());
      } else if (e instanceof Su25Entity a && !a.isRemoved()) {
         Vec3 r = VehicleWorld.get(a.level()).physics().state(a.assembly().fuselage()).position();
         return new net.minecraft.world.phys.Vec3(r.x(), r.y(), r.z());
      } else if (e instanceof Ah1zEntity a && !a.isRemoved()) {
         Vec3 r = VehicleWorld.get(a.level()).physics().state(a.assembly().fuselage()).position();
         return new net.minecraft.world.phys.Vec3(r.x(), r.y(), r.z());
      } else {
         return c;
      }
   }

   private static net.minecraft.world.phys.Vec3 aim() {
      net.minecraft.world.phys.Vec3 c = centre(target);
      AABB box = target.getBoundingBox();
      double w = Math.max(0.4, Math.min(box.getXsize(), box.getZsize()) * 0.35);
      double h = Math.max(0.3, box.getYsize() * 0.3);
      if (target instanceof Su25Entity || target instanceof Ah1zEntity) {
         w = 1.2;
         h = 0.5;
      }

      return c.add((RANDOM.nextDouble() * 2.0 - 1.0) * w, (RANDOM.nextDouble() * 2.0 - 1.0) * h, (RANDOM.nextDouble() * 2.0 - 1.0) * w * 1.6);
   }

   private static net.minecraft.world.phys.Vec3 muzzle() {
      return new net.minecraft.world.phys.Vec3(ox() - 30.0, ground + 1.6 + RANDOM.nextDouble(), (RANDOM.nextDouble() * 2.0 - 1.0) * 4.0);
   }

   private static void start(ServerLevel level) {
      each(() -> start(level, SCENES[scene]));
   }

   private static void start(ServerLevel level, String what) {
      DamageSource source = level.damageSources().generic();
      switch (what) {
         case "parts":
            knockOff(level);
            break;
         case "drive_away":
         case "drive":
            if (target instanceof HumveeEntity h) {
               if (WALL_AT > 0) {
                  BodyState root = VehicleWorld.get(level).root(h);
                  Vec3 ahead = root.rotation().rotate(Vec3.Z);
                  Vec3 side = root.rotation().rotate(Vec3.X);
                  Vec3 c = root.position().add(ahead.multiply(WALL_AT));

                  for (int w = -20; w <= 20; w++) {
                     for (int up = 0; up < 3; up++) {
                        level.setBlockAndUpdate(BlockPos.containing(c.x() + side.x() * w, ground + up, c.z() + side.z() * w), Blocks.STONE.defaultBlockState());
                     }
                  }

                  System.out.println("IVF DAMAGE wall " + WALL_AT + " m ahead at " + c);
               }

               if (what.equals("drive_away")) {
                  knockOff(level, true);
                  laidBehind(level, h);
               }

               ServerPlayer p = level.getServer().getPlayerList().getPlayer(player);
               if (p.getVehicle() != h) {
                  p.stopRiding();
                  net.minecraft.world.phys.Vec3 c = centre(h);
                  p.teleportTo(level, c.x, c.y + 1.0, c.z, 0.0F, 0.0F);
                  h.mount(p, 0);
               }

               h.rig().engine().start();
            }
            break;
         case "late":
         case "away":
            if (SEAT.equals("none")) {
               watch(level, level.getServer().getPlayerList().getPlayer(player), 130.0);
            }
            break;
         case "fire":
            ignite(level);
            break;
         case "destroy":
            if (target instanceof HumveeEntity h) {
               h.startCookOff(source);
            } else if (target instanceof Bmp2Entity t) {
               t.startCookOff(source);
            } else if (target instanceof Su25Entity a) {
               a.wreck().destroy("damage benchmark", true);
            } else if (target instanceof Ah1zEntity a) {
               net.minecraft.world.phys.Vec3 c = centre(a);
               a.blast(new Vec3(c.x, c.y, c.z), 10000.0, 6.0, source);
               if (!a.wrecked()) {
                  a.structureFailed();
               }
            } else if (target instanceof Zu23Entity z) {
               z.hurt(level.damageSources().explosion(null, null), 1000.0F);
            }
      }
   }

   private static void attack(ServerLevel level) {
      if ((SCENES[scene].equals("late") || SCENES[scene].equals("away")) && age == SCENE_TICKS / 2 && SEAT.equals("none")) {
         watch(level, level.getServer().getPlayerList().getPlayer(player), 15.0);
      }

      if (!gone() || SCENES[scene].equals("destroy")) {
         each(() -> fire(level));
      }
   }

   private static void fire(ServerLevel level) {
      if (target != null && !target.isRemoved()) {
         String var1 = SCENES[scene];
         switch (var1) {
            case "bullets":
               if (age % 3 == 0) {
                  round(level, age % 6 == 0 ? HumveeWeaponSystem.Weapon.M2 : HumveeWeaponSystem.Weapon.DSHK);
               }
               break;
            case "ap":
               if (age % 4 == 0) {
                  round(level, HumveeWeaponSystem.Weapon.KPVT);
               }

               if (age % 4 == 2) {
                  shell(level, false);
               }
               break;
            case "he":
               if (age % 6 == 0) {
                  round(level, HumveeWeaponSystem.Weapon.MK19);
               }

               if (age % 4 == 1) {
                  shell(level, true);
               }

               if (age % 20 == 10) {
                  round(level, HumveeWeaponSystem.Weapon.S60_HE);
               }
               break;
            case "rockets":
               if (age % 30 == 0) {
                  rocket(level, LauncherSpec.RPG26);
               }

               if (age % 60 == 15) {
                  rocket(level, LauncherSpec.RPO_A);
               }

               if (age % 50 == 25) {
                  round(level, HumveeWeaponSystem.Weapon.TOW);
               }
               break;
            case "fire":
               if (age % 100 == 99) {
                  ignite(level);
               }
               break;
            case "late":
               if (age < SCENE_TICKS / 2) {
                  if (age % 6 == 0) {
                     round(level, HumveeWeaponSystem.Weapon.MK19);
                  }

                  if (age % 4 == 1) {
                     shell(level, true);
                  }

                  if (age % 20 == 10) {
                     rocket(level, LauncherSpec.RPG26);
                  }
               }

               if (age == SCENE_TICKS / 4) {
                  start(level, "destroy");
               }
         }
      }
   }

   private static void round(ServerLevel level, HumveeWeaponSystem.Weapon weapon) {
      net.minecraft.world.phys.Vec3 from = muzzle();
      net.minecraft.world.phys.Vec3 dir = aim().subtract(from).normalize();
      double speed = HumveeWeaponSystem.forVariant(launcher.variant()).spec(weapon).velocity();
      MountedWeapons.testRound(
         launcher,
         gunner,
         weapon,
         new Vec3(from.x, from.y, from.z),
         new Vec3(dir.x * speed, dir.y * speed, dir.z * speed)
      );
   }

   private static void shell(ServerLevel level, boolean he) {
      net.minecraft.world.phys.Vec3 from = muzzle();
      net.minecraft.world.phys.Vec3 dir = aim().subtract(from).normalize();
      level.addFreshEntity(ShellEntity.fire(level, gunner, from, dir.scale(48.5), he));
   }

   private static void rocket(ServerLevel level, LauncherSpec spec) {
      net.minecraft.world.phys.Vec3 from = muzzle();
      net.minecraft.world.phys.Vec3 dir = aim().subtract(from).normalize();
      level.addFreshEntity(RocketEntity.launch(level, gunner, spec, null, from, dir.scale(spec.speed / 20.0), null, 1));
   }

   private static void ignite(ServerLevel level) {
      DamageSource source = level.damageSources().generic();
      if (target instanceof HumveeEntity h) {
         h.ignite(100);
      } else if (target instanceof Bmp2Entity t) {
         t.ignite(100);
      } else if (target instanceof Su25Entity a) {
         a.damage().engineHit(0, source);
         a.damage().engineHit(1, source);
      } else if (target instanceof Ah1zEntity a) {
         a.damage().engineHit(0);
         a.damage().engineHit(1);
      }
   }

   private static void laidBehind(ServerLevel level, HumveeEntity h) {
      PhysicsWorld world = VehicleWorld.get(level).physics();
      BodyState hull = world.state(h.rig().car().chassis());
      Vec3 back = hull.rotation().rotate(Vec3.Z).multiply(-12.0);
      Vec3 side = hull.rotation().rotate(Vec3.X);
      int i = 0;

      for (BodyHandle body : h.rig().debrisBodies()) {
         if (world.containsBody(body.id())) {
            BodyState s = world.state(body);
            Vec3 at = hull.position().add(back).add(side.multiply(1.5 * i++ - 1.5));
            at = new Vec3(at.x(), hull.position().y() + 0.5, at.z());
            world.restoreLoosePose(body, new BodyState(at, s.rotation(), at.add(s.centerOfMass().subtract(s.position())), Vec3.ZERO, Vec3.ZERO, true));
         }
      }
   }

   private static void knockOff(ServerLevel level) {
      knockOff(level, false);
   }

   private static void knockOff(ServerLevel level, boolean doorsOnly) {
      DamageSource source = level.damageSources().generic();
      if (target instanceof HumveeEntity h) {
         PhysicsWorld world = VehicleWorld.get(level).physics();
         BodyState root = world.state(h.rig().car().chassis());

         for (HumveeDamage.Part part : HumveeDamage.Part.values()) {
            if (!h.damageState().broken(part)
               && part.detachable()
               && (!doorsOnly || part.panel())
               && (!doorsOnly || PARTS.isEmpty() || PARTS.contains(part.id))) {
               Vec3 point;
               if (part.wheel()) {
                  WheeledVehicle.Wheel wheel = h.rig().car().wheels().stream().filter(w -> w.definition().id().equals(part.id)).findFirst().orElse(null);
                  if (wheel == null) {
                     continue;
                  }

                  point = world.state(wheel.body()).centerOfMass();
               } else if (part.panel()) {
                  HumveeRig.Door door = h.rig().doors().stream().filter(d -> d.spec().mesh().equals(part.id)).findFirst().orElse(null);
                  if (door == null) {
                     continue;
                  }

                  point = world.state(door.body()).position();
               } else {
                  point = root.worldPoint(h.variant().weaponMount());
               }

               Vec3 direction = point.subtract(root.position());
               if (direction.lengthSquared() < 1.0E-9) {
                  direction = Vec3.Y;
               }

               direction = direction.normalized();
               h.damagePart(part, part.failureJoules + 10.0, source, new BallisticDamage.Separation(point, direction, direction, 600.0));
            }
         }
      } else if (target instanceof Bmp2Entity t) {
         for (TrackedBallistics.Module module : List.of(
            TrackedBallistics.Module.LEFT_TRACK, TrackedBallistics.Module.RIGHT_TRACK, TrackedBallistics.Module.GUN, TrackedBallistics.Module.TURRET
         )) {
            t.damageModule(module, TrackedBallistics.threshold(t.spec(), module) + 10.0, source);
         }
      } else if (target instanceof Su25Entity a) {
         for (String id : List.of("wing_left", "wing_right", "stab_left", "fin")) {
            a.damage().strike(id, 160.0, source);
         }
      } else if (target instanceof Ah1zEntity a) {
         Ah1zDamageModel model = a.damage().model();

         for (Ah1zDamageModel.System system : List.of(
            Ah1zDamageModel.System.WING_LEFT, Ah1zDamageModel.System.WING_RIGHT, Ah1zDamageModel.System.TAIL_ROTOR, Ah1zDamageModel.System.SKID_LEFT
         )) {
            model.set(system, system.reserve);
         }

         a.damage().apply();
      } else if (target instanceof Zu23Entity z) {
         z.hurt(level.damageSources().generic(), 120.0F);
      }
   }

   private static double furthest(HumveeEntity h) {
      PhysicsWorld world = VehicleWorld.get(h.level()).physics();
      Vec3 root = world.state(h.rig().car().chassis()).position();
      double most = 0.0;

      for (BodyHandle body : h.rig().debrisBodies()) {
         if (world.containsBody(body.id())) {
            most = Math.max(most, world.state(body).position().subtract(root).length());
         }
      }

      return most;
   }

   private static String state() {
      if (GROUP.isEmpty()) {
         return state(target);
      } else {
         StringBuilder out = new StringBuilder();
         Entity was = target;

         for (Entity m : GROUP) {
            target = m;
            out.append(m.getType().toShortString()).append('[').append(state(m)).append("] ");
         }

         target = was;
         return out.toString().trim();
      }
   }

   private static String state(Entity e) {
      if (e == null) {
         return "none";
      } else if (e.isRemoved()) {
         return "destroyed (removed)";
      } else if (e instanceof HumveeEntity h) {
         return String.format(
            Locale.ROOT,
            "hull %.0f broken %s debris %d (furthest %.0f m)%s%s",
            h.hullHealth(),
            Integer.toBinaryString(h.damageState().brokenMask()),
            h.rig().debrisBodies().size(),
            furthest(h),
            h.cookingOff() ? " cooking-off" : "",
            (h.fx() & 4) != 0 ? " burning" : ""
         );
      } else if (e instanceof Bmp2Entity t) {
         return String.format(
            Locale.ROOT, "hull %.0f/%.0f mask %s%s", t.hullHealth(), t.maxHull(), Integer.toBinaryString(t.damageMask()), t.cookingOff() ? " cooking-off" : ""
         );
      } else if (e instanceof Su25Entity a) {
         return String.format(Locale.ROOT, "wreck %s hull %.0f", a.wreckStage(), a.wreck().hull());
      } else if (e instanceof Ah1zEntity a) {
         return "flags " + Integer.toBinaryString(a.damageFlags()) + (a.wrecked() ? " wreck" : "");
      } else {
         return e instanceof Zu23Entity z ? String.format(Locale.ROOT, "health %.0f", z.health()) : e.toString();
      }
   }

   private static void gcMark() {
      long count = 0L;
      long millis = 0L;

      for (GarbageCollectorMXBean gc : ManagementFactory.getGarbageCollectorMXBeans()) {
         count += Math.max(0L, gc.getCollectionCount());
         millis += Math.max(0L, gc.getCollectionTime());
      }

      gcCount = count;
      gcMillis = millis;
   }

   private static void summarize(Minecraft mc) {
      long count = 0L;
      long millis = 0L;

      for (GarbageCollectorMXBean gc : ManagementFactory.getGarbageCollectorMXBeans()) {
         count += Math.max(0L, gc.getCollectionCount());
         millis += Math.max(0L, gc.getCollectionTime());
      }

      String key = subject + "," + scene + ",";
      double[] frames = values(FRAMES, key, 2);
      double[] client = values(CLIENT, key, 3);
      double[] server = values(SERVER, key, 3);
      double sum = Arrays.stream(frames).sum();
      double median = pct(frames, 0.5);
      String name = SUBJECTS.get(subject) + "/" + SCENES[scene];
      VehicleWorld serverWorld = VehicleWorld.find(mc.getSingleplayerServer().overworld());
      int clientBodies = clientBodiesSeen;
      int serverBodies = serverWorld == null ? 0 : serverWorld.physics().snapshot().bodies().size();
      int entities = clientEntitiesSeen;
      Runtime rt = Runtime.getRuntime();
      long heap = rt.totalMemory() - rt.freeMemory() >> 20;
      String world = String.format(Locale.ROOT, "%d,%d,%d,%d", clientBodies, serverBodies, entities, heap);
      TABLE.add(
         String.format(
            Locale.ROOT,
            "%s,%s,%d,%.0f,%.0f,%.1f,%.1f,%d,%d,%d,%.2f,%.1f,%.2f,%.2f,%.1f,%d,%d,%d,%.1f,%s,%s",
            SUBJECTS.get(subject),
            SCENES[scene],
            frames.length,
            median <= 0.0 ? 0.0 : 1000.0 / median,
            sum <= 0.0 ? 0.0 : 1000 * frames.length / sum,
            pct(frames, 1.0),
            pct(frames, 0.99),
            over(frames, 50.0),
            over(frames, 100.0),
            over(frames, 250.0),
            pct(client, 0.99),
            pct(client, 1.0),
            pct(server, 0.5),
            pct(server, 0.99),
            pct(server, 1.0),
            particlesMax,
            count - gcCount,
            millis - gcMillis,
            warmWorst,
            world,
            state().replace(',', ';')
         )
      );
      SUMMARY.add(
         String.format(
            Locale.ROOT,
            "%s: frames %d, fps median %.0f mean %.0f, frame ms p50 %.2f p99 %.1f max %.1f, over 50 ms %d, over 100 ms %d | client tick ms p99 %.2f max %.1f | server ms p50 %.2f p99 %.2f max %.1f | particles max %d | gc %d (%d ms) | warm-up worst %.1f ms | bodies client %d server %d, entities %d, heap %d MB | %s",
            name,
            frames.length,
            median <= 0.0 ? 0.0 : 1000.0 / median,
            sum <= 0.0 ? 0.0 : 1000 * frames.length / sum,
            median,
            pct(frames, 0.99),
            pct(frames, 1.0),
            over(frames, 50.0),
            over(frames, 100.0),
            pct(client, 0.99),
            pct(client, 1.0),
            pct(server, 0.5),
            pct(server, 0.99),
            pct(server, 1.0),
            particlesMax,
            count - gcCount,
            millis - gcMillis,
            warmWorst,
            clientBodies,
            serverBodies,
            entities,
            heap,
            state()
         )
      );
      System.out.println("IVF DAMAGE " + SUMMARY.get(SUMMARY.size() - 1));

      try {
         Files.createDirectories(output());
         Files.write(output().resolve("table.csv"), TABLE);
         Files.write(output().resolve("summary.txt"), SUMMARY);
      } catch (Exception var23) {
      }
   }

   private static double[] values(List<String> rows, String key, int column) {
      return rows.stream().filter(r -> r.startsWith(key)).mapToDouble(r -> Double.parseDouble(r.split(",")[column])).sorted().toArray();
   }

   private static double pct(double[] sorted, double p) {
      return sorted.length == 0 ? 0.0 : sorted[Math.min(sorted.length - 1, (int)Math.floor(p * (sorted.length - 1)))];
   }

   private static long over(double[] values, double ms) {
      return Arrays.stream(values).filter(v -> v > ms).count();
   }

   private static void finish(Minecraft mc, String result) {
      if (!finished) {
         finished = true;
         mc.options.keyUp.setDown(false);
         mc.options.keyDown.setDown(false);
         mc.options.keyLeft.setDown(false);

         try {
            Files.createDirectories(output());
            Files.write(output().resolve("frames.csv"), FRAMES);
            Files.write(output().resolve("client-ticks.csv"), CLIENT);
            Files.write(output().resolve("server-ticks.csv"), SERVER);
            Files.write(output().resolve("table.csv"), TABLE);
            Files.write(output().resolve("summary.txt"), SUMMARY);
            Files.writeString(output().resolve("result.txt"), result + "\n");
            System.out.println("IVF DAMAGE " + result);
         } catch (Exception var3) {
            throw new IllegalStateException(var3);
         }

         mc.stop();
      }
   }
}
