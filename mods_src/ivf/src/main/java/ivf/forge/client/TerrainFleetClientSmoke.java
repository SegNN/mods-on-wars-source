package ivf.forge.client;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.platform.NativeImage;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.TrackedNetwork;
import ivf.forge.vehicle.VehicleMode;
import ivf.forge.vehicle.VehicleNetwork;
import ivf.forge.vehicle.VehicleSettingsService;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.HumveeLivery;
import ivf.humvee.HumveeVariant;
import ivf.humvee.PitBikeSpec;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import ivf.physics.world.PhysicsWorld;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.server.IntegratedServer;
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
import net.minecraftforge.common.util.FakePlayer;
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
public final class TerrainFleetClientSmoke {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.terrainFleetSmoke");
   private static final String[] COURSES = new String[]{"steps-1", "steps-2", "steps-3", "wall-2", "brake"};
   private static final List<TerrainFleetClientSmoke.Driver> FLEET = new ArrayList<>();
   private static final List<String> SUMMARY = new ArrayList<>(
      List.of("course,vehicle,reached,max_up,max_tilt_deg,max_y,final_z,brake_tick,active_after_brake")
   );
   private static final List<String> TRACE = new ArrayList<>(List.of("course,tick,vehicle,z,y,vy,tilt,climbing,braking,tick_ms,debug"));
   private static CompletableFuture<Void> action;
   private static boolean opened;
   private static boolean finished;
   private static volatile boolean ready;
   private static volatile boolean completed;
   private static volatile String failure;
   private static volatile int phase = -1;
   private static volatile int age;
   private static int clientTicks;
   private static int ground;
   private static long beforeStep;
   private static long serverStart;
   private static final Set<String> CAPTURED = new HashSet<>();

   private TerrainFleetClientSmoke() {
   }

   private static Path output() {
      return Path.of(System.getProperty("ivf.terrainFleetReport"));
   }

   @SubscribeEvent
   public static void client(ClientTickEvent e) {
      if (ENABLED && !finished && e.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         clientTicks++;
         if (ready && mc.level != null && mc.isPaused()) {
            mc.setScreen(null);
         }

         try {
            if (action != null && action.isCompletedExceptionally()) {
               action.join();
            }

            if (failure != null) {
               throw new IllegalStateException(failure);
            }

            if (!opened && mc.getOverlay() == null && IvfClientEvents.shader() != null) {
               mc.options.renderDistance().set(6);
               mc.options.simulationDistance().set(6);
               mc.options.pauseOnLostFocus = false;
               mc.options.framerateLimit().set(120);
               mc.options.enableVsync().set(false);
               mc.options.hideGui = true;
               GameRules rules = new GameRules();
               ((BooleanValue)rules.getRule(GameRules.RULE_DOMOBSPAWNING)).set(false, null);
               ((BooleanValue)rules.getRule(GameRules.RULE_DAYLIGHT)).set(false, null);
               LevelSettings settings = new LevelSettings(
                  "IVF terrain fleet", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
               );
               mc.createWorldOpenFlows()
                  .createFreshLevel(
                     "ivf-terrain-fleet-" + System.currentTimeMillis(),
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

                  for (int x = -3; x <= 3; x++) {
                     for (int z = -1; z <= 4; z++) {
                        level.setChunkForced(x, z, true);
                        level.getChunk(x, z);
                     }
                  }

                  ground = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 0, 0);
                  level.setDayTime(6000L);
                  VehicleSettingsService.apply(server, VehicleMode.ARCADE, "terrain fleet acceptance");
                  ServerPlayer p = server.getPlayerList().getPlayer(id);
                  p.teleportTo(level, 46.0, ground + 22, -14.0, 38.0F, 22.0F);
                  p.getAbilities().flying = true;
                  p.onUpdateAbilities();
                  ready = true;
               }, server);
            }

            if (phase >= 0 && age >= 100 && CAPTURED.add(phase + "-" + (age < 240 ? 100 : 240))) {
               NativeImage screenshot = Screenshot.takeScreenshot(mc.getMainRenderTarget());

               try {
                  Files.createDirectories(output());
                  screenshot.writeToFile(output().resolve(COURSES[phase] + "-" + age + ".png"));
               } catch (Throwable var6) {
                  if (screenshot != null) {
                     try {
                        screenshot.close();
                     } catch (Throwable var5) {
                        var6.addSuppressed(var5);
                     }
                  }

                  throw var6;
               }

               if (screenshot != null) {
                  screenshot.close();
               }
            }

            if (completed) {
               finish(mc, "PASS: five real-block courses; seven simultaneous vehicles; 120 Hz; brake cancels active lift.");
            }

            if (clientTicks > 6500) {
               throw new IllegalStateException("Terrain fleet timed out: " + phase + " / " + age);
            }
         } catch (Exception var7) {
            finish(mc, "FAIL: " + var7);
         }
      }
   }

   private static void setup() {
      for (TerrainFleetClientSmoke.Driver d : FLEET) {
         d.player.stopRiding();
         d.entity.discard();
      }

      FLEET.clear();
      phase++;
      age = 0;
      ServerLevel level = Minecraft.getInstance().getSingleplayerServer().overworld();
      String course = COURSES[phase];

      for (int z = 10; z < 60; z++) {
         int h = course.startsWith("steps-") ? Math.min(8, 1 + (z - 10) / Integer.parseInt(course.substring(6))) : (course.equals("wall-2") ? 2 : 1);

         for (int x = -41; x <= 41; x++) {
            for (int y = 0; y < 8; y++) {
               level.setBlock(new BlockPos(x, ground + y, z), (y < h ? Blocks.STONE : Blocks.AIR).defaultBlockState(), 3);
            }
         }
      }

      HumveeVariant[] variants = new HumveeVariant[]{
         null, HumveeVariant.M1167, HumveeVariant.M939, HumveeVariant.TOYOTA, HumveeVariant.TIGR_M1, HumveeVariant.MAXXPRO, HumveeVariant.PITBIKE
      };
      PhysicsWorld physics = VehicleWorld.get(level).physics();

      for (int i = 0; i < variants.length; i++) {
         double x = (i - 3) * 12;
         String name = variants[i] == null ? "BMP1-local" : variants[i].name();
         FakePlayer player = FakePlayerFactory.get(
            level, new GameProfile(UUID.nameUUIDFromBytes(("terrain-fleet-" + i).getBytes(StandardCharsets.UTF_8)), "Terrain" + i)
         );
         player.setPos(x, ground + 2, 0.0);
         Entity entity;
         BodyHandle root;
         if (variants[i] == null) {
            Bmp2Entity b = Bmp2Entity.spawn(level, x, ground + 0.05, 0.0, 0.0F);
            if (b == null || !b.mount(player, 0)) {
               throw new IllegalStateException("BMP spawn/mount");
            }

            entity = b;
            root = b.rig().hull();
         } else {
            HumveeEntity h = HumveeEntity.spawn(
               level, x, ground + (variants[i].bike() ? PitBikeSpec.ROOT_GROUND + 0.03 : 0.6), 0.0, 0.0F, variants[i], HumveeLivery.GREEN
            );
            if (h == null || !h.mount(player, 0)) {
               throw new IllegalStateException(name + " spawn/mount");
            }

            h.rig().engine().start();
            entity = h;
            root = h.rig().car().chassis();
         }

         if (!physics.snapshot().bodies().containsKey(root.id())) {
            throw new IllegalStateException("Fleet not sharing world");
         }

         FLEET.add(new TerrainFleetClientSmoke.Driver(entity, player, name, root, new double[]{0.0, 0.0, 0.0, -1.0, 0.0, 0.0}));
      }

      System.out.println("IVF TERRAIN FLEET starting " + course);
   }

   @SubscribeEvent
   public static void server(ServerTickEvent e) {
      if (ENABLED && ready && !completed && failure == null) {
         try {
            IntegratedServer server = Minecraft.getInstance().getSingleplayerServer();
            ServerLevel level = server.overworld();
            VehicleWorld manager = VehicleWorld.get(level);
            PhysicsWorld physics = manager.physics();
            if (e.phase == Phase.START) {
               if (phase < 0) {
                  setup();
               }

               for (TerrainFleetClientSmoke.Driver d : FLEET) {
                  BodyState s = physics.state(d.root);
                  if (age >= 40 && COURSES[phase].equals("brake") && d.stats[3] < 0.0 && d.climbing() && s.linearVelocity().y() > 0.15) {
                     d.stats[3] = age;
                  }

                  d.controls(age < 40 || d.stats[3] >= 0.0 || d.stats[5] > 0.0, level.getGameTime() + 1L);
               }

               beforeStep = physics.snapshot().step();
               serverStart = System.nanoTime();
            } else {
               if (physics.snapshot().step() - beforeStep != 6L) {
                  throw new IllegalStateException("Not six substeps per tick");
               }

               if (age >= 40) {
                  for (TerrainFleetClientSmoke.Driver d : FLEET) {
                     BodyState s = physics.state(d.root);
                     double z = s.position().z();
                     double y = s.position().y() - ground;
                     double tilt = Math.toDegrees(Math.acos(Math.max(-1.0, Math.min(1.0, s.rotation().rotate(Vec3.Y).y()))));
                     d.stats[0] = Math.max(d.stats[0], s.linearVelocity().y());
                     d.stats[1] = Math.max(d.stats[1], tilt);
                     d.stats[2] = Math.max(d.stats[2], y);
                     if (d.stats[3] >= 0.0 && d.climbing()) {
                        d.stats[4]++;
                     }

                     double goal = COURSES[phase].startsWith("steps-") ? 16 + 8 * Integer.parseInt(COURSES[phase].substring(6)) : 20.0;
                     if (z > goal && y > (COURSES[phase].startsWith("steps-") ? 7.7 : 0.0)) {
                        d.stats[5] = 1.0;
                     }

                     TRACE.add(
                        String.format(
                           Locale.ROOT,
                           "%s,%d,%s,%.4f,%.4f,%.4f,%.3f,%b,%b,%.3f,\"%s\"",
                           COURSES[phase],
                           age,
                           d.name,
                           z,
                           y,
                           s.linearVelocity().y(),
                           tilt,
                           d.climbing(),
                           d.stats[3] >= 0.0,
                           (System.nanoTime() - serverStart) / 1000000.0,
                           (d.entity instanceof Bmp2Entity b ? b.rig().climbDebug() : ((HumveeEntity)d.entity).rig().car().ledgeDebug()).replace("\"", "\"\"")
                        )
                     );
                  }
               }

               if (++age >= 840) {
                  String course = COURSES[phase];

                  for (TerrainFleetClientSmoke.Driver d : FLEET) {
                     BodyState sx = physics.state(d.root);
                     SUMMARY.add(
                        String.format(
                           Locale.ROOT,
                           "%s,%s,%b,%.4f,%.3f,%.4f,%.4f,%.0f,%.0f",
                           course,
                           d.name,
                           d.stats[5] > 0.0,
                           d.stats[0],
                           d.stats[1],
                           d.stats[2],
                           sx.position().z(),
                           d.stats[3],
                           d.stats[4]
                        )
                     );
                     if ((course.equals("steps-1") || course.equals("wall-2")) && d.stats[5] > 0.0) {
                        throw new IllegalStateException("Unclimbable course was carried: " + d.name);
                     }

                     if (course.equals("brake") && (d.stats[3] < 0.0 || d.stats[4] > 0.0)) {
                        throw new IllegalStateException("Brake did not cancel lift: " + d.name + " " + Arrays.toString(d.stats));
                     }

                     if ((course.equals("steps-2") || course.equals("steps-3")) && d.stats[5] == 0.0) {
                        throw new IllegalStateException("Gentle course stuck: " + d.name + " " + Arrays.toString(d.stats));
                     }
                  }

                  if (phase == COURSES.length - 1) {
                     completed = true;
                  } else {
                     setup();
                  }
               }
            }
         } catch (Exception var18) {
            failure = var18.toString();
            completed = true;
         }
      }
   }

   private static void finish(Minecraft mc, String result) {
      if (!finished) {
         finished = true;

         try {
            Files.createDirectories(output());
            Files.write(output().resolve("summary.csv"), SUMMARY);
            Files.write(output().resolve("trace.csv"), TRACE);
            Files.writeString(output().resolve("result.txt"), result + "\n");
            System.out.println("IVF TERRAIN FLEET " + result);
         } catch (Exception var3) {
            throw new IllegalStateException(var3);
         }

         mc.stop();
      }
   }

   private record Driver(Entity entity, ServerPlayer player, String name, BodyHandle root, double[] stats) {
      boolean climbing() {
         return this.entity instanceof Bmp2Entity b ? b.rig().climbing() : ((HumveeEntity)this.entity).rig().car().ledgeClimbing();
      }

      void controls(boolean stop, long sequence) {
         if (this.entity instanceof Bmp2Entity b) {
            b.control(this.player, new TrackedNetwork.Controls(b.getId(), sequence, stop ? 0.0F : 0.6F, 0.0F, stop, false, false, 0.0F, 0.0F, false));
         } else {
            HumveeEntity h = (HumveeEntity)this.entity;
            h.control(this.player, new VehicleNetwork.Controls(h.getId(), sequence, stop ? 0.0F : 1.0F, stop ? 1.0F : 0.0F, 0.0F, stop, false, false));
         }
      }
   }
}
