package ivf.forge.client.light;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.NativeImage;
import ivf.forge.client.LightBridge;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.VehicleLights;
import ivf.forge.vehicle.VehicleNetwork;
import ivf.forge.vehicle.VehicleRegistry;
import ivf.humvee.HumveeLivery;
import ivf.humvee.HumveeVariant;
import ivf.humvee.light.LampLayout;
import ivf.humvee.light.LightMode;
import ivf.physics.math.Vec3;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.Villager;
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
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWVidMode;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class LightAcceptance {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.lightSmoke");
   private static final boolean QUICK = Boolean.getBoolean("ivf.lightSmoke.quick");
   private static final boolean DEBUG = Boolean.getBoolean("ivf.lightSmoke.debug");
   private static final boolean PERF = Boolean.getBoolean("ivf.lightSmoke.perf");
   private static final List<LightAcceptance.Named> STEPS = new ArrayList<>();
   private static final List<String> REPORT = new ArrayList<>();
   private static final List<String> SHOTS = new ArrayList<>(List.of("shot,mean_luma,centre_luma,lower_luma,ivf_beams,post_gpu_ms"));
   private static final Map<String, double[]> LUMA = new HashMap<>();
   private static int index;
   private static int stepTick;
   private static int ticks;
   private static int ground;
   private static int failures;
   private static boolean finished;
   private static boolean built;
   private static String pendingShot;
   private static int pendingFrames;
   private static CompletableFuture<Void> action;
   private static UUID vehicleId;
   private static volatile HumveeEntity serverVehicle;
   private static volatile ServerPlayer fakeDriver;
   private static long driveSequence;
   private static final List<Entity> EXTRA_ENTITIES = new ArrayList<>();
   private static final int AX = 320;
   private static final int AZ = 320;
   private static long frameNanos;
   private static long lastFrame;
   private static int frameCount;
   private static final double[] FRAMES = new double[20000];
   private static final List<String> PERF_ROWS = new ArrayList<>(
      List.of(
         "scene,lights,beams,frames,frame_median_ms,frame_mean_ms,frame_p90_ms,fps_mean,glow_gpu_median_ms,glow_gpu_p90_ms,post_gpu_median_ms,post_gpu_p90_ms,scene_cpu_median_ms,glow_cpu_median_ms,post_cpu_median_ms,gpu_samples,scene_cpu_mean_ms,scene_cpu_max_ms"
      )
   );
   private static final double[] HELD = new double[5];
   private static boolean held;
   private static final double[] LAMP = new double[9];
   private static boolean placed;

   private LightAcceptance() {
   }

   private static Path output() {
      String dir = System.getProperty("ivf.lightSmokeReport");
      return dir != null ? Path.of(dir) : Minecraft.getInstance().gameDirectory.toPath().resolve("ivf-light-smoke");
   }

   private static synchronized void log(String line) {
      System.out.println("IVF LIGHT SMOKE " + line);
      REPORT.add(line);
   }

   private static void check(boolean ok, String what) {
      if (!ok) {
         failures++;
      }

      log((ok ? "PASS " : "FAIL ") + what);
   }

   private static void add(String name, LightAcceptance.Step step) {
      STEPS.add(new LightAcceptance.Named(name, step));
   }

   private static void server(Minecraft mc, Consumer<ServerLevel> work) {
      IntegratedServer server = mc.getSingleplayerServer();
      action = CompletableFuture.runAsync(() -> work.accept(server.overworld()), server);
   }

   private static boolean idle() {
      if (action == null) {
         return true;
      } else {
         if (action.isCompletedExceptionally()) {
            action.join();
         }

         return action.isDone();
      }
   }

   private static HumveeEntity clientVehicle(Minecraft mc) {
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

   private static boolean ready(Minecraft mc) {
      HumveeEntity h = clientVehicle(mc);
      return h != null && h.poseBuffer.ready();
   }

   private static void look(Minecraft mc, double x, double y, double z, double tx, double ty, double tz) {
      mc.options.hideGui = true;
      double dx = tx - x;
      double dy = ty - y;
      double dz = tz - z;
      double h = Math.sqrt(dx * dx + dz * dz);
      float yaw = (float)Math.toDegrees(Math.atan2(-dx, dz));
      float pitch = (float)(-Math.toDegrees(Math.atan2(dy, h)));
      HELD[0] = x + 320.0;
      HELD[1] = y - 1.62;
      HELD[2] = z + 320.0;
      HELD[3] = yaw;
      HELD[4] = pitch;
      held = true;
      UUID id = mc.player.getUUID();
      server(mc, level -> {
         ServerPlayer p = level.getServer().getPlayerList().getPlayer(id);
         p.stopRiding();
         p.getAbilities().flying = true;
         p.onUpdateAbilities();
         p.teleportTo(level, x + 320.0, y - 1.62, z + 320.0, yaw, pitch);
      });
      mc.player.setYRot(yaw);
      mc.player.setXRot(pitch);
      mc.player.yRotO = yaw;
      mc.player.xRotO = pitch;
   }

   private static void vehicle(Minecraft mc, HumveeVariant variant, LightMode mode) {
      server(mc, level -> {
         for (HumveeEntity e : level.getEntitiesOfClass(HumveeEntity.class, arena())) {
            e.discard();
         }

         HumveeEntity h = HumveeEntity.spawn(level, 320.5, ground + variant.rootGround() + 0.12, 320.5, 0.0F, variant, HumveeLivery.GREEN);
         if (h == null) {
            throw new IllegalStateException("cannot spawn " + variant);
         } else {
            h.rig().engine().start();
            h.setLightMode(mode);
            vehicleId = h.getUUID();
            serverVehicle = h;
         }
      });
   }

   private static void lights(Minecraft mc, LightMode mode) {
      UUID id = vehicleId;
      server(mc, level -> {
         HumveeEntity h = serverVehicle;
         if (h != null && !h.isRemoved()) {
            h.rig().engine().start();
            h.setLightMode(mode);
         }
      });
   }

   private static LightAcceptance.Step shot(String name, int settle) {
      return (mc, t) -> {
         if (t == settle) {
            pendingShot = name;
            pendingFrames = 0;
         }

         return t > settle && pendingShot == null;
      };
   }

   private static AABB arena() {
      return new AABB(240.0, ground - 20, 240.0, 400.0, ground + 40, 440.0);
   }

   private static void drive(Minecraft mc, float throttle, float brake, boolean reverseToggle) {
      server(mc, level -> {
         HumveeEntity h = serverVehicle;
         ServerPlayer d = fakeDriver;
         if (h != null && d != null) {
            h.control(d, new VehicleNetwork.Controls(h.getId(), ++driveSequence, throttle, brake, 0.0F, false, false, reverseToggle, false));
         }
      });
   }

   private static double frontZ(HumveeVariant v) {
      return LampLayout.beamOrigins(v).get(0).z();
   }

   private static void build() {
      built = true;
      add(
         "world",
         (mc, t) -> {
            if (mc.getOverlay() == null && LightClientSetup.postShader() != null) {
               mc.options.renderDistance().set(8);
               mc.options.simulationDistance().set(6);
               mc.options.pauseOnLostFocus = false;
               mc.options.framerateLimit().set(260);
               mc.options.enableVsync().set(false);
               mc.options.bobView().set(false);
               GameRules rules = new GameRules();
               ((BooleanValue)rules.getRule(GameRules.RULE_DOMOBSPAWNING)).set(false, null);
               ((BooleanValue)rules.getRule(GameRules.RULE_DAYLIGHT)).set(false, null);
               ((BooleanValue)rules.getRule(GameRules.RULE_WEATHER_CYCLE)).set(false, null);
               LevelSettings settings = new LevelSettings(
                  "IVF headlights", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
               );
               mc.createWorldOpenFlows()
                  .createFreshLevel(
                     "ivf-lights-" + System.currentTimeMillis(),
                     settings,
                     new WorldOptions(606L, false, false),
                     r -> ((WorldPreset)r.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT)).createWorldDimensions()
                  );
               return true;
            } else {
               return false;
            }
         }
      );
      add("join", (mc, t) -> {
         if (mc.player == null || !mc.hasSingleplayerServer() || mc.level == null) {
            return false;
         } else if (t < 40) {
            return false;
         } else {
            server(mc, level -> {
               for (int x = -5; x <= 5; x++) {
                  for (int z = -5; z <= 7; z++) {
                     level.getChunk(20 + x, 20 + z);
                  }
               }

               ground = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 320, 320);
               ServerPlayer p = level.getServer().getPlayerList().getPlayer(mc.player.getUUID());
               p.teleportTo(level, 320.5, ground + 3, 314.0, 0.0F, 10.0F);
               level.getServer().getPlayerList().op(p.getGameProfile());
               level.setDayTime(18000L);
               level.setWeatherParameters(6000, 0, false, false);
            });
            return true;
         }
      });
      add("hide", (mc, t) -> {
         if (!idle()) {
            return false;
         } else {
            mc.setScreen(null);
            mc.options.hideGui = true;
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            log("ground y=" + ground);
            return true;
         }
      });
      if (PERF) {
         perf();
         add("finish", (mc, t) -> {
            finish(mc);
            return true;
         });
      } else {
         add("drive", (mc, t) -> {
            if (t == 0) {
               vehicle(mc, HumveeVariant.M1167, LightMode.OFF);
               return false;
            } else if (t == 1) {
               UUID idx = mc.player.getUUID();
               action = action.thenRunAsync(() -> {
                  ServerLevel level = mc.getSingleplayerServer().overworld();
                  ServerPlayer p = level.getServer().getPlayerList().getPlayer(idx);
                  HumveeEntity h = serverVehicle;
                  p.getAbilities().flying = false;
                  p.teleportTo(level, h.getX(), h.getY() + 1.0, h.getZ(), 0.0F, 0.0F);
                  if (!h.mount(p, 0)) {
                     throw new IllegalStateException("mount driver");
                  }
               }, mc.getSingleplayerServer());
               return false;
            } else {
               return idle() && ready(mc) && mc.player.getVehicle() == clientVehicle(mc) && t > 60;
            }
         });

         for (LightMode expected : new LightMode[]{LightMode.LOW, LightMode.HIGH, LightMode.OFF}) {
            add("key-" + expected, (mc, t) -> {
               if (t == 0) {
                  mc.setScreen(null);
                  KeyMapping.click(LightClientSetup.LIGHTS.getKey());
                  return false;
               } else {
                  HumveeEntity h = clientVehicle(mc);
                  if (h != null && h.lightMode() == expected) {
                     check(true, "light key from the driver's seat -> " + expected + " on the client after " + t + " ticks");
                     check(!(mc.screen instanceof AdvancementsScreen), "the advancements screen stays shut while driving");
                     mc.setScreen(null);
                     return true;
                  } else if (t > 40) {
                     check(false, "light key -> " + expected + " (client sees " + (h == null ? "no vehicle" : h.lightMode()) + ")");
                     return true;
                  } else {
                     return false;
                  }
               }
            });
            if (expected != LightMode.OFF) {
               add("driver-" + expected, (mc, t) -> {
                  mc.options.setCameraType(CameraType.FIRST_PERSON);
                  return shot("driver_" + expected.name().toLowerCase(Locale.ROOT), 25).run(mc, t);
               });
            }
         }

         add("auto-off", (mc, t) -> {
            if (t == 0) {
               KeyMapping.click(LightClientSetup.LIGHTS.getKey());
               return false;
            } else {
               if (t == 20) {
                  UUID idx = vehicleId;
                  server(mc, level -> serverVehicle.rig().engine().stop());
               }

               HumveeEntity h = clientVehicle(mc);
               if (t > 20 && h != null && h.lightMode() == LightMode.OFF) {
                  check(t - 20 >= 1 && t - 20 <= 41, "lights off by themselves " + (t - 20) + " ticks after the engine stopped (rule: 1)");
                  return true;
               } else if (t > 200) {
                  check(false, "lights still " + (h == null ? "?" : h.lightMode()) + " 9 s after the engine stopped");
                  return true;
               } else {
                  return false;
               }
            }
         });
         add(
            "persist",
            (mc, t) -> {
               if (t == 0) {
                  UUID idx = vehicleId;
                  server(
                     mc,
                     level -> {
                        HumveeEntity h = serverVehicle;
                        h.rig().engine().start();
                        h.setLightMode(LightMode.HIGH);
                        CompoundTag tag = new CompoundTag();
                        h.saveWithoutId(tag);
                        HumveeEntity copy = new HumveeEntity((EntityType<? extends HumveeEntity>)VehicleRegistry.HUMVEE.get(), level);
                        copy.load(tag);
                        check(
                           copy.lightMode() == LightMode.HIGH && tag.getByte("IvfLights") == LightMode.HIGH.id(),
                           "light mode survives save/load (" + copy.lightMode() + ")"
                        );
                        h.setLightMode(LightMode.OFF);
                        CompoundTag off = new CompoundTag();
                        h.saveWithoutId(off);
                        check(!off.contains("IvfLights") && VehicleLights.load(off) == LightMode.OFF, "an unlit vehicle saves no light key and loads as OFF");
                        ServerPlayer p = level.getServer().getPlayerList().getPlayer(mc.player.getUUID());
                        p.stopRiding();
                     }
                  );
                  return false;
               } else {
                  return idle() && t > 5;
               }
            }
         );

         for (HumveeVariant v : QUICK
            ? List.of(HumveeVariant.M1167)
            : List.of(HumveeVariant.M1167, HumveeVariant.M1114, HumveeVariant.MAXXPRO, HumveeVariant.TIGR_M1, HumveeVariant.M939, HumveeVariant.TOYOTA)) {
            String id = v.id();
            double zf = frontZ(v);
            double far = v == HumveeVariant.M939 ? 3.0 : 0.0;
            add("scene-" + id, (mc, t) -> {
               if (t == 0) {
                  vehicle(mc, v, LightMode.LOW);
               }

               return idle() && ready(mc) && t > 30;
            });
            add("front-" + id, (mc, t) -> {
               if (t == 0) {
                  look(mc, 4.0 + far * 0.3, ground + 1.7, zf + 10.0 + far, 0.5, ground + 1.0, zf);
               }

               return shot("front_" + id, 35).run(mc, t);
            });
            add("side-" + id, (mc, t) -> {
               if (t == 0) {
                  look(mc, 13.0, ground + 2.2, zf + 9.0, 0.5, ground + 0.6, zf + 11.0);
               }

               return shot("side_" + id, 30).run(mc, t);
            });
            if (DEBUG && v == HumveeVariant.M1167) {
               for (int view = 1; view <= 5; view++) {
                  int debug = view;
                  add("debug-" + view, (mc, t) -> {
                     if (t == 0) {
                        HeadlightPost.debugView = debug;
                     }

                     boolean done = shot("debug" + debug + "_side_" + id, 8).run(mc, t);
                     if (done) {
                        HeadlightPost.debugView = 0;
                     }

                     return done;
                  });
               }
            }

            if (v == HumveeVariant.M1167 || v == HumveeVariant.M939) {
               add("off-" + id, (mc, t) -> {
                  if (t == 0) {
                     lights(mc, LightMode.OFF);
                     look(mc, 4.0 + far * 0.3, ground + 1.7, zf + 10.0 + far, 0.5, ground + 1.0, zf);
                  }

                  return shot("front_off_" + id, 35).run(mc, t);
               });
               add(
                  "compare-" + id,
                  (mc, t) -> {
                     double[] on = LUMA.get("front_" + id);
                     double[] off = LUMA.get("front_off_" + id);
                     check(
                        on != null && off != null && on[2] > off[2] * 1.35 + 0.01,
                        "low beam lights the ground in front of the "
                           + id
                           + ": lower-third luma "
                           + (off == null ? "?" : String.format(Locale.ROOT, "%.3f", off[2]))
                           + " -> "
                           + (on == null ? "?" : String.format(Locale.ROOT, "%.3f", on[2]))
                     );
                     return true;
                  }
               );
            }
         }

         double zh = frontZ(HumveeVariant.M1167);
         if (!QUICK) {
            for (HumveeVariant v : HumveeVariant.values()) {
               double zf = frontZ(v);
               double far = v == HumveeVariant.M939 ? 3.0 : 0.0;
               add("each-" + v.id(), (mc, t) -> {
                  if (t == 0) {
                     vehicle(mc, v, LightMode.LOW);
                     return false;
                  } else {
                     if (t == 1) {
                        look(mc, -4.5 - far * 0.3, ground + 1.9, zf + 9.0 + far, 0.5, ground + 1.0, zf);
                     }

                     return idle() && ready(mc) && t > 30 || t > 400;
                  }
               });
               add("each-shot-" + v.id(), shot("each_" + v.id(), 12));
            }
         }

         add("props", (mc, t) -> {
            if (t == 0) {
               vehicle(mc, HumveeVariant.M1167, LightMode.LOW);
               action = action.thenRunAsync(() -> {
                  ServerLevel level = mc.getSingleplayerServer().overworld();

                  for (int y = 0; y < 3; y++) {
                     level.setBlockAndUpdate(new BlockPos(320, ground + y, 320 + (int)Math.floor(zh + 6.0)), Blocks.GRASS_BLOCK.defaultBlockState());
                  }

                  int hz = 320 + (int)Math.floor(zh + 30.0);

                  for (int x = -4; x <= 4; x++) {
                     for (int y = 0; y < 4; y++) {
                        for (int dz = 0; dz < 6; dz++) {
                           boolean wall = x == -4 || x == 4 || dz == 0 || dz == 5 || y == 3;
                           if (wall) {
                              level.setBlockAndUpdate(new BlockPos(320 + x, ground + y, hz + dz), y == 3 ? Blocks.DARK_OAK_PLANKS.defaultBlockState() : Blocks.COBBLESTONE.defaultBlockState());
                           }
                        }
                     }
                  }

                  level.setBlockAndUpdate(new BlockPos(320, ground + 1, hz), Blocks.AIR.defaultBlockState());
               }, mc.getSingleplayerServer());
            }

            return idle() && ready(mc) && t > 30;
         });
         add("far", (mc, t) -> {
            if (t == 0) {
               look(mc, -1.5, ground + 2.8, zh - 7.5, 0.5, ground + 0.6, zh + 26.0);
            }

            return shot("far_haze", 40).run(mc, t);
         });
         add("far-low", (mc, t) -> {
            if (t == 0) {
               look(mc, -6.0, ground + 1.1, zh - 2.0, 0.5, ground + 0.8, zh + 30.0);
            }

            return shot("far_low_angle", 30).run(mc, t);
         });
         add("pillar", (mc, t) -> {
            if (t == 0) {
               look(mc, -6.5, ground + 5.5, zh + 2.5, 1.0, ground, zh + 12.0);
            }

            return shot("shadow_pillar", 35).run(mc, t);
         });
         add("pillar-front", (mc, t) -> {
            if (t == 0) {
               look(mc, 1.5, ground + 3.2, zh + 16.0, 0.5, ground, zh + 6.0);
            }

            return shot("shadow_pillar_front", 30).run(mc, t);
         });
         add("high", (mc, t) -> {
            if (t == 0) {
               lights(mc, LightMode.HIGH);
               look(mc, -1.5, ground + 2.8, zh - 7.5, 0.5, ground + 0.6, zh + 26.0);
            }

            return shot("far_haze_high", 35).run(mc, t);
         });
         add("villager", (mc, t) -> {
            if (t == 0) {
               lights(mc, LightMode.LOW);
               action = action.thenRunAsync(() -> {
                  ServerLevel level = mc.getSingleplayerServer().overworld();
                  Villager villager = (Villager)EntityType.VILLAGER.create(level);
                  villager.setNoAi(true);
                  villager.moveTo(321.12, ground, 320.0 + zh + 1.9, 180.0F, 0.0F);
                  villager.setYBodyRot(180.0F);
                  villager.setYHeadRot(180.0F);
                  level.addFreshEntity(villager);
                  EXTRA_ENTITIES.add(villager);
               }, mc.getSingleplayerServer());
               look(mc, 3.6, ground + 1.5, zh + 0.4, 1.1, ground + 1.0, zh + 1.9);
            }

            return shot("close_overexposure", 40).run(mc, t);
         });
         if (DEBUG) {
            add("close-debug", (mc, t) -> {
               if (t == 0) {
                  HeadlightPost.debugView = 1;
               }

               boolean done = shot("debug1_close", 8).run(mc, t);
               if (done) {
                  HeadlightPost.debugView = 0;
               }

               return done;
            });
         }

         if (DEBUG) {
            add("close-debug6", (mc, t) -> {
               if (t == 0) {
                  HeadlightPost.debugView = 6;
               }

               boolean done = shot("debug6_close_noshadow", 8).run(mc, t);
               if (done) {
                  HeadlightPost.debugView = 0;
               }

               return done;
            });
         }

         if (DEBUG) {
            add("close-debug4", (mc, t) -> {
               if (t == 0) {
                  HeadlightPost.debugView = 4;
               }

               boolean done = shot("debug4_close_position", 8).run(mc, t);
               if (done) {
                  HeadlightPost.debugView = 0;
               }

               return done;
            });
         }

         add("rear", (mc, t) -> {
            if (t == 0) {
               UUID idx = vehicleId;
               server(mc, level -> {
                  for (Entity e : EXTRA_ENTITIES) {
                     e.discard();
                  }

                  EXTRA_ENTITIES.clear();
               });
               look(mc, -3.5, ground + 1.8, -9.0, 0.5, ground + 1.0, -2.5);
               if (idx == null) {
                  return true;
               }
            }

            return shot("rear_tail", 30).run(mc, t);
         });

         for (HumveeVariant v : List.of(HumveeVariant.MAXXPRO, HumveeVariant.TIGR_M1)) {
            double back = v == HumveeVariant.MAXXPRO ? -2.97 : -3.0;
            add("brake-scene-" + v.id(), (mc, t) -> {
               if (t == 0) {
                  vehicle(mc, v, LightMode.LOW);
                  return false;
               } else {
                  if (t == 1) {
                     action = action.thenRunAsync(() -> {
                        ServerLevel level = mc.getSingleplayerServer().overworld();
                        HumveeEntity h = serverVehicle;
                        FakePlayer fake = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "IVFLightDriver"));
                        fake.setPos(h.getX(), h.getY() + 1.0, h.getZ());
                        if (!h.mount(fake, 0)) {
                           throw new IllegalStateException("mount fake driver");
                        } else {
                           fakeDriver = fake;
                        }
                     }, mc.getSingleplayerServer());
                  }

                  if (t == 2) {
                     mc.options.setCameraType(CameraType.FIRST_PERSON);
                     look(mc, -3.2, ground + 1.7, back - 8.5, 0.5, ground + 1.0, back + 0.5);
                  }

                  return t > 3 && idle() && ready(mc) && t > 50;
               }
            });
            add(
               "brake-" + v.id(),
               (mc, t) -> {
                  drive(mc, 0.0F, 1.0F, false);
                  HumveeEntity h = clientVehicle(mc);
                  if (t == 40) {
                     check(
                        h != null && h.telemetry != null && h.telemetry.brake() > 0.05F, "the driver's brake reaches every client's telemetry (" + v.id() + ")"
                     );
                  }

                  return shot("brake_" + v.id(), 40).run(mc, t);
               }
            );
            add("reverse-" + v.id(), (mc, t) -> {
               drive(mc, 0.0F, 0.0F, t == 0);
               HumveeEntity h = clientVehicle(mc);
               if (t == 40) {
                  check(h != null && h.telemetry != null && h.telemetry.reverse(), "reverse gear reaches every client's telemetry (" + v.id() + ")");
               }

               return shot("reverse_" + v.id(), 40).run(mc, t);
            });
            add("brake-leave-" + v.id(), (mc, t) -> {
               if (t == 0) {
                  server(mc, level -> {
                     if (fakeDriver != null) {
                        fakeDriver.stopRiding();
                     }

                     fakeDriver = null;
                  });
               }

               return idle() && t > 5;
            });
         }

         add("day", (mc, t) -> {
            if (t == 0) {
               vehicle(mc, HumveeVariant.M1167, LightMode.LOW);
               server(mc, level -> level.setDayTime(6000L));
               look(mc, 4.0, ground + 1.7, zh + 10.0, 0.5, ground + 1, zh);
            }

            return shot("day_front", 40).run(mc, t);
         });
         add("night", (mc, t) -> {
            if (t == 0) {
               server(mc, level -> level.setDayTime(18000L));
            }

            return idle() && t > 5;
         });
         add("perf-scene", (mc, t) -> {
            if (t == 0) {
               server(mc, level -> {
                  for (HumveeEntity e : level.getEntitiesOfClass(HumveeEntity.class, arena())) {
                     e.discard();
                  }

                  int i = 0;

                  for (HumveeVariant vx : List.of(HumveeVariant.M1167, HumveeVariant.MAXXPRO, HumveeVariant.TIGR_M1, HumveeVariant.M939)) {
                     HumveeEntity h = HumveeEntity.spawn(level, 307.5 + i * 8.3, ground + vx.rootGround() + 0.12, 320.5, 0.0F, vx, HumveeLivery.GREEN);
                     i++;
                     if (h != null) {
                        h.rig().engine().start();
                        h.setLightMode(LightMode.LOW);
                        if (i == 1) {
                           vehicleId = h.getUUID();
                           serverVehicle = h;
                        }
                     }
                  }
               });
            }

            if (t == 2) {
               look(mc, 0.0, ground + 3, -10.0, 0.0, ground, 25.0);
            }

            return idle() && t > 60;
         });
         add(
            "perf-on",
            (mc, t) -> {
               if (t == 0) {
                  frameNanos = 0L;
                  frameCount = 0;
               }

               if (t == 100) {
                  log(
                     String.format(
                        Locale.ROOT,
                        "frame time with %d lit beams: %.3f ms (%d frames)",
                        LightScene.beamCount(),
                        frameNanos / 1000000.0 / Math.max(1, frameCount),
                        frameCount
                     )
                  );
                  return true;
               } else {
                  return false;
               }
            }
         );
         add(
            "perf-gpu",
            (mc, t) -> {
               if (t == 0) {
                  System.setProperty("ivf.lights.timer", "true");
               }

               if (t == 40) {
                  System.setProperty("ivf.lights.timer", "false");
                  RenderTarget w = mc.getMainRenderTarget();
                  log(
                     String.format(
                        Locale.ROOT,
                        "screen pass GPU time %.3f ms at %dx%d with %d beams (GL timer query)",
                        HeadlightPost.lastGpuNanos() / 1000000.0,
                        w.width,
                        w.height,
                        LightScene.beamCount()
                     )
                  );
                  return true;
               } else {
                  return false;
               }
            }
         );
         add("perf-shot", shot("perf_eight_beams", 5));
         add(
            "perf-off",
            (mc, t) -> {
               if (t == 0) {
                  server(mc, level -> {
                     for (HumveeEntity e : level.getEntitiesOfClass(HumveeEntity.class, arena())) {
                        e.setLightMode(LightMode.OFF);
                     }
                  });
               }

               if (t == 20) {
                  frameNanos = 0L;
                  frameCount = 0;
               }

               if (t == 120) {
                  log(
                     String.format(
                        Locale.ROOT,
                        "frame time with no lit beam: %.3f ms (%d frames), beams %d",
                        frameNanos / 1000000.0 / Math.max(1, frameCount),
                        frameCount,
                        LightScene.beamCount()
                     )
                  );
                  return true;
               } else {
                  return false;
               }
            }
         );
         if (Boolean.getBoolean("ivf.lightSmoke.pack")) {
            add("pack-on", (mc, t) -> {
               if (t == 0) {
                  boolean ok = iris(true);
                  log("shader pack switched on: " + ok);
                  if (!ok) {
                     index = STEPS.size() - 2;
                     return true;
                  }
               }

               return t > 240 && LightBridge.shaderPackInUse();
            });
            add("pack-scene", (mc, t) -> {
               if (t == 0) {
                  vehicle(mc, HumveeVariant.M1167, LightMode.LOW);
                  mc.setScreen(null);
               }

               return idle() && ready(mc) && t > 60;
            });
            add("pack-front", (mc, t) -> {
               if (t == 0) {
                  look(mc, 4.0, ground + 1.7, zh + 10.0, 0.5, ground + 1, zh);
               }

               return shot("pack_front", 60).run(mc, t);
            });
            add("pack-side", (mc, t) -> {
               if (t == 0) {
                  look(mc, 13.0, ground + 2.2, zh + 9.0, 0.5, ground + 0.6, zh + 11.0);
               }

               return shot("pack_side", 50).run(mc, t);
            });
            add("pack-far", (mc, t) -> {
               if (t == 0) {
                  look(mc, -1.5, ground + 2.8, zh - 7.5, 0.5, ground + 0.6, zh + 26.0);
               }

               return shot("pack_far_haze", 50).run(mc, t);
            });
            add("pack-pillar", (mc, t) -> {
               if (t == 0) {
                  look(mc, -6.5, ground + 5.5, zh + 2.5, 1.0, ground, zh + 12.0);
               }

               return shot("pack_shadow_pillar", 50).run(mc, t);
            });
            add(
               "pack-perf",
               (mc, t) -> {
                  if (t == 0) {
                     System.setProperty("ivf.lights.timer", "true");
                     frameNanos = 0L;
                     frameCount = 0;
                  }

                  if (t == 100) {
                     System.setProperty("ivf.lights.timer", "false");
                     log(
                        String.format(
                           Locale.ROOT,
                           "shader pack: frame time %.3f ms, beams %d, screen pass GPU %.3f ms",
                           frameNanos / 1000000.0 / Math.max(1, frameCount),
                           LightScene.beamCount(),
                           HeadlightPost.lastGpuNanos() / 1000000.0
                        )
                     );
                     return true;
                  } else {
                     return false;
                  }
               }
            );
            add("pack-off-lights", (mc, t) -> {
               if (t == 0) {
                  lights(mc, LightMode.OFF);
               }

               return shot("pack_front_off", 40).run(mc, t);
            });
            add("pack-off", (mc, t) -> {
               if (t == 0) {
                  log("shader pack switched off: " + iris(false));
               }

               return t > 200;
            });
         }

         add("finish", (mc, t) -> {
            finish(mc);
            return true;
         });
      }
   }

   private static boolean lamp(HumveeVariant v) {
      LightScene.Lit lit = null;

      for (int i = 0; i < LightScene.litCount(); i++) {
         if (LightScene.lit(i).vehicle != null && LightScene.lit(i).vehicle.getUUID().equals(vehicleId)) {
            lit = LightScene.lit(i);
         }
      }

      if (lit == null) {
         return false;
      } else {
         Vec3 o = lit.pose.worldPoint(LampLayout.beamOrigins(v).get(0));
         Vec3 f = lit.pose.rotation().rotate(Vec3.Z);
         Vec3 l = lit.pose.rotation().rotate(Vec3.X);
         LAMP[0] = o.x();
         LAMP[1] = o.y();
         LAMP[2] = o.z();
         LAMP[3] = f.x();
         LAMP[4] = f.y();
         LAMP[5] = f.z();
         LAMP[6] = l.x();
         LAMP[7] = l.y();
         LAMP[8] = l.z();
         return true;
      }
   }

   private static void lookWorld(Minecraft mc, double x, double y, double z, double tx, double ty, double tz) {
      look(mc, x - 320.0, y, z - 320.0, tx - 320.0, ty, tz - 320.0);
   }

   private static void place(Minecraft mc, LightAcceptance.Camera c) {
      double x = LAMP[0] + LAMP[3] * c.forward() + LAMP[6] * c.left();
      double y = LAMP[1] + c.up();
      double z = LAMP[2] + LAMP[5] * c.forward() + LAMP[8] * c.left();
      lookWorld(mc, x, y, z, LAMP[0] + LAMP[3] * c.lookForward(), LAMP[1] + c.lookUp(), LAMP[2] + LAMP[5] * c.lookForward());
   }

   private static void perfFleet(Minecraft mc, int count) {
      server(mc, level -> {
         for (HumveeEntity e : level.getEntitiesOfClass(HumveeEntity.class, arena())) {
            e.discard();
         }

         List<HumveeVariant> list = List.of(HumveeVariant.M1167, HumveeVariant.MAXXPRO, HumveeVariant.TIGR_M1, HumveeVariant.M939);

         for (int i = 0; i < count; i++) {
            HumveeVariant v = list.get(i);
            HumveeEntity h = HumveeEntity.spawn(level, 320.5 + i * 4.2, ground + v.rootGround() + 0.12, 320.5, 0.0F, v, HumveeLivery.GREEN);
            if (h != null) {
               h.rig().engine().start();
               h.setLightMode(LightMode.LOW);
               if (i == 0) {
                  vehicleId = h.getUUID();
                  serverVehicle = h;
               }
            }
         }
      });
   }

   private static void allLights(Minecraft mc, LightMode mode) {
      server(mc, level -> {
         for (HumveeEntity e : level.getEntitiesOfClass(HumveeEntity.class, arena())) {
            e.rig().engine().start();
            e.setLightMode(mode);
         }
      });
   }

   private static void perfCell(String scene, LightMode mode) {
      int n = Math.min(frameCount, FRAMES.length);
      double mean = frameNanos / 1000000.0 / Math.max(1, frameCount);
      LightProfiler.Part post = LightProfiler.Part.POST;
      LightProfiler.Part glow = LightProfiler.Part.GLOW;
      LightProfiler.Part gather = LightProfiler.Part.SCENE;
      String row = String.format(
         Locale.ROOT,
         "%s,%s,%d,%d,%.3f,%.3f,%.3f,%.0f,%.3f,%.3f,%.3f,%.3f,%.3f,%.3f,%.3f,%d,%.3f,%.3f",
         scene,
         mode.name().toLowerCase(Locale.ROOT),
         LightScene.beamCount(),
         frameCount,
         LightProfiler.quantile(FRAMES, n, 0.5),
         mean,
         LightProfiler.quantile(FRAMES, n, 0.9),
         1000.0 / Math.max(1.0E-6, mean),
         LightProfiler.gpuMedian(glow),
         LightProfiler.gpuP90(glow),
         LightProfiler.gpuMedian(post),
         LightProfiler.gpuP90(post),
         LightProfiler.cpuMedian(gather),
         LightProfiler.cpuMedian(glow),
         LightProfiler.cpuMedian(post),
         LightProfiler.gpuSamples(post),
         LightProfiler.cpuMean(gather),
         LightProfiler.cpuMax(gather)
      );
      PERF_ROWS.add(row);
      log("PERF " + row);
   }

   private static void perf() {
      int rounds = Integer.getInteger("ivf.lightSmoke.perfRounds", 2);
      List<LightAcceptance.Camera> cameras = List.of(
         new LightAcceptance.Camera("far_12m", 12.0, -1.5, 0.6, 0.0, 0.0),
         new LightAcceptance.Camera("mid_5m", 5.0, -0.6, 0.3, 0.0, 0.0),
         new LightAcceptance.Camera("near_2m", 2.0, -0.2, 0.1, 0.0, 0.0),
         new LightAcceptance.Camera("lamp_1m", 1.0, 0.0, 0.0, 0.0, 0.0),
         new LightAcceptance.Camera("lamp_0.5m", 0.5, 0.0, 0.0, 0.0, 0.0),
         new LightAcceptance.Camera("chase_behind", -8.5, -0.6, 2.4, 20.0, -0.8),
         new LightAcceptance.Camera("side_6m", 5.0, 7.0, 1.0, 5.0, -0.5)
      );
      Set<String> full = Set.of("far_12m", "lamp_1m", "chase_behind");
      Set<String> only = Set.of(System.getProperty("ivf.lightSmoke.perfCameras", "").split(","));
      int[] fleets = Arrays.stream(System.getProperty("ivf.lightSmoke.perfFleets", "1,4").split(",")).mapToInt(Integer::parseInt).toArray();
      String[] variants = System.getProperty("ivf.lightSmoke.perfVariants", "normal").split(",");
      float haze = HeadlightPost.hazeDensity;

      for (int round = 0; round < rounds; round++) {
         for (String variant : variants) {
            for (int fleet : fleets) {
               int r = round;
               String prefix = (variant.equals("normal") ? "" : variant + "_") + (fleet == 1 ? "one_car_" : "four_cars_");
               add("perf-variant-" + variant + "-" + fleet + "-" + round, (mc, t) -> {
                  HeadlightPost.hazeDensity = variant.equals("nohaze") ? 0.0F : haze;
                  HeadlightPost.shadows = !variant.equals("noshadows");
                  return true;
               });
               add("perf-fleet-" + fleet + "-" + round, (mc, t) -> {
                  if (t == 0) {
                     LightProfiler.enabled = true;
                     perfFleet(mc, fleet);
                     UUID id = mc.player.getUUID();
                     server(mc, level -> level.getServer().getPlayerList().getPlayer(id).setGameMode(GameType.SPECTATOR));
                  }

                  return idle() && ready(mc) && t > 40 && lamp(HumveeVariant.M1167);
               });

               for (LightAcceptance.Camera c : cameras) {
                  if ((fleet != 4 || full.contains(c.name())) && (only.contains("") || only.contains(c.name()))) {
                     for (LightMode mode : full.contains(c.name())
                        ? List.of(LightMode.OFF, LightMode.LOW, LightMode.HIGH)
                        : List.of(LightMode.OFF, LightMode.LOW)) {
                        String scene = prefix + c.name();
                        boolean shotIt = r == 0 && mode != LightMode.OFF;
                        add("perf-" + scene + "-" + mode + "-" + round, (mc, t) -> {
                           if (t == 0) {
                              allLights(mc, mode);
                              place(mc, c);
                           }

                           if (t == 25) {
                              LightProfiler.reset();
                              frameNanos = 0L;
                              frameCount = 0;
                           }

                           if (t == 85) {
                              perfCell(scene, mode);
                              if (!shotIt) {
                                 return true;
                              }

                              pendingShot = "perf_" + scene + "_" + mode.name().toLowerCase(Locale.ROOT);
                              pendingFrames = 0;
                           }

                           return t > 85 && pendingShot == null;
                        });
                     }

                     add("perf-relamp-" + prefix + c.name() + "-" + round, (mc, t) -> {
                        if (t == 0) {
                           allLights(mc, LightMode.LOW);
                        }

                        return t > 8 && lamp(HumveeVariant.M1167);
                     });
                  }
               }
            }
         }
      }

      add("perf-write", (mc, t) -> {
         try {
            Files.createDirectories(output());
            Files.write(output().resolve("perf.csv"), PERF_ROWS);
         } catch (Exception var3x) {
            failures++;
            log("FAIL perf.csv: " + var3x);
         }

         LightProfiler.enabled = false;
         return true;
      });
   }

   private static void keepOutOfTheWay(Minecraft mc) {
      if (!Boolean.getBoolean("ivf.lightSmoke.onScreen")) {
         long window = mc.getWindow().getWindow();
         boolean iconified = GLFW.glfwGetWindowAttrib(window, 131074) != 0;
         if (!placed || iconified) {
            GLFW.glfwSetWindowAttrib(window, 131084, 0);
            if (iconified) {
               log("the window was minimized: restored off the screen");
               GLFW.glfwRestoreWindow(window);
            }

            if (GLFW.glfwGetWindowAttrib(window, 131080) != 0) {
               GLFW.glfwRestoreWindow(window);
            }

            GLFWVidMode mode = GLFW.glfwGetVideoMode(GLFW.glfwGetPrimaryMonitor());
            int x = mode == null ? 4000 : mode.width() + 400;
            GLFW.glfwSetWindowSize(window, Integer.getInteger("ivf.lightSmoke.width", 1600), Integer.getInteger("ivf.lightSmoke.height", 900));
            GLFW.glfwSetWindowPos(window, x, 60);
            placed = true;
         }
      }
   }

   private static boolean iris(boolean on) {
      try {
         Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
         Object instance = api.getMethod("getInstance").invoke(null);
         Object config = api.getMethod("getConfig").invoke(instance);
         Class<?> configType = Class.forName("net.irisshaders.iris.api.v0.IrisApiConfig");
         configType.getMethod("setShadersEnabledAndApply", boolean.class).invoke(config, on);
         return true;
      } catch (LinkageError | RuntimeException | ReflectiveOperationException var5) {
         log("no shader pack API: " + var5);
         return false;
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void tick(ClientTickEvent event) {
      if (ENABLED && !finished && event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         if (!built) {
            build();
         }

         ticks++;
         keepOutOfTheWay(mc);
         if (mc.mouseHandler.isMouseGrabbed()) {
            mc.mouseHandler.releaseMouse();
         }

         if (mc.screen instanceof PauseScreen) {
            log("the pause menu was opened: closed");
            mc.setScreen(null);
         }

         if (held && mc.player != null && mc.player.getVehicle() == null) {
            mc.player.setPos(HELD[0], HELD[1], HELD[2]);
            mc.player.xo = HELD[0];
            mc.player.yo = HELD[1];
            mc.player.zo = HELD[2];
            mc.player.setDeltaMovement(0.0, 0.0, 0.0);
            mc.player.setYRot((float)HELD[3]);
            mc.player.setXRot((float)HELD[4]);
            mc.player.yRotO = (float)HELD[3];
            mc.player.xRotO = (float)HELD[4];
         }

         try {
            if (ticks > 18000) {
               throw new IllegalStateException("timeout in step " + STEPS.get(index).name());
            }

            if (index >= STEPS.size()) {
               return;
            }

            LightAcceptance.Named step = STEPS.get(index);
            int t = ticks - stepTick;
            if (step.step().run(mc, t)) {
               index++;
               stepTick = ticks + 1;
            }
         } catch (Throwable var4) {
            failures++;
            log("FAIL exception in " + (index < STEPS.size() ? STEPS.get(index).name() : "?") + ": " + var4);
            var4.printStackTrace();
            finish(mc);
         }
      }
   }

   @SubscribeEvent
   public static void frame(RenderTickEvent event) {
      if (ENABLED && !finished) {
         if (event.phase == Phase.START) {
            long now = System.nanoTime();
            if (lastFrame != 0L) {
               if (frameCount < FRAMES.length) {
                  FRAMES[frameCount] = (now - lastFrame) / 1000000.0;
               }

               frameNanos = frameNanos + (now - lastFrame);
               frameCount++;
            }

            lastFrame = now;
         } else if (pendingShot != null && ++pendingFrames >= 4) {
            Minecraft mc = Minecraft.getInstance();

            try {
               Files.createDirectories(output());
               NativeImage image = Screenshot.takeScreenshot(mc.getMainRenderTarget());

               try {
                  image.writeToFile(output().resolve(pendingShot + ".png"));
                  double[] luma = luma(image);
                  LUMA.put(pendingShot, luma);
                  SHOTS.add(
                     String.format(
                        Locale.ROOT,
                        "%s,%.4f,%.4f,%.4f,%d,%.3f",
                        pendingShot,
                        luma[0],
                        luma[1],
                        luma[2],
                        LightScene.beamCount(),
                        HeadlightPost.lastGpuNanos() / 1000000.0
                     )
                  );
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

               log("shot " + pendingShot);
            } catch (Exception var7) {
               failures++;
               log("FAIL shot " + pendingShot + ": " + var7);
            }

            pendingShot = null;
         }
      }
   }

   private static double[] luma(NativeImage image) {
      int w = image.getWidth();
      int h = image.getHeight();
      double all = 0.0;
      double mid = 0.0;
      double low = 0.0;
      int na = 0;
      int nm = 0;
      int nl = 0;

      for (int y = 0; y < h; y += 2) {
         for (int x = 0; x < w; x += 2) {
            int p = image.getPixelRGBA(x, y);
            double l = (0.2126 * (p & 0xFF) + 0.7152 * (p >> 8 & 0xFF) + 0.0722 * (p >> 16 & 0xFF)) / 255.0;
            all += l;
            na++;
            if (x > w / 3 && x < 2 * w / 3 && y > h / 3 && y < 2 * h / 3) {
               mid += l;
               nm++;
            }

            if (y > 2 * h / 3 && x > w / 6 && x < 5 * w / 6) {
               low += l;
               nl++;
            }
         }
      }

      return new double[]{all / Math.max(1, na), mid / Math.max(1, nm), low / Math.max(1, nl)};
   }

   private static void finish(Minecraft mc) {
      finished = true;

      try {
         Files.createDirectories(output());
         log((failures == 0 ? "PASS" : "FAIL") + ": " + failures + " failure(s), " + (SHOTS.size() - 1) + " screenshots");
         Files.write(output().resolve("result.txt"), REPORT);
         Files.write(output().resolve("shots.csv"), SHOTS);
      } catch (Exception var2) {
         var2.printStackTrace();
      }

      mc.options.hideGui = false;
      if (!Boolean.getBoolean("ivf.lightSmoke.stay")) {
         mc.stop();
      }
   }

   private record Camera(String name, double forward, double left, double up, double lookForward, double lookUp) {
   }

   private record Named(String name, LightAcceptance.Step step) {
   }

   @FunctionalInterface
   private interface Step {
      boolean run(Minecraft var1, int var2) throws Exception;
   }
}
