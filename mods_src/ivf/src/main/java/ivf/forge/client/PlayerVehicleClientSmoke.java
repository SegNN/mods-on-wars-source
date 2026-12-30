package ivf.forge.client;

import com.mojang.blaze3d.platform.NativeImage;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.HumveeDamage;
import ivf.humvee.HumveeLivery;
import ivf.humvee.HumveeRig;
import ivf.humvee.HumveeVariant;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.world.PhysicsWorld;
import ivf.physics.world.WorldSnapshot;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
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
public final class PlayerVehicleClientSmoke {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.playerContactSmoke");
   private static String worldName;
   private static UUID vehicleId;
   private static Map<String, BodyState> saved = Map.of();
   private static CompletableFuture<Void> action;
   private static int ticks;
   private static int stage;
   private static int stageTick;
   private static int firstFrames;
   private static boolean finished;
   private static boolean beforeCaptured;
   private static double maximumPoseError;

   private PlayerVehicleClientSmoke() {
   }

   private static Path output() {
      return Path.of(System.getProperty("ivf.playerContactReport"));
   }

   private static void next(int s) {
      stage = s;
      stageTick = ticks;
      System.out.println("IVF CONTACT stage=" + s);
   }

   private static HumveeEntity vehicle() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null) {
         return null;
      } else {
         for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof HumveeEntity h && h.getUUID().equals(vehicleId)) {
               return h;
            }
         }

         return null;
      }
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

            if (ticks > 1800) {
               throw new IllegalStateException("Timeout stage=" + stage);
            }

            if (stage == 0 && mc.getOverlay() == null && IvfClientEvents.shader() != null) {
               mc.options.renderDistance().set(6);
               mc.options.simulationDistance().set(5);
               mc.options.pauseOnLostFocus = false;
               mc.options.framerateLimit().set(60);
               mc.options.enableVsync().set(false);
               GameRules rules = new GameRules();
               ((BooleanValue)rules.getRule(GameRules.RULE_DOMOBSPAWNING)).set(false, null);
               ((BooleanValue)rules.getRule(GameRules.RULE_DAYLIGHT)).set(false, null);
               LevelSettings settings = new LevelSettings(
                  "IVF contact rejoin acceptance", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
               );
               worldName = "ivf-contact-" + System.currentTimeMillis();
               mc.createWorldOpenFlows()
                  .createFreshLevel(
                     worldName,
                     settings,
                     new WorldOptions(1167L, false, false),
                     r -> ((WorldPreset)r.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT)).createWorldDimensions()
                  );
               next(1);
            } else if (stage == 1 && mc.player != null && mc.hasSingleplayerServer()) {
               IntegratedServer server = mc.getSingleplayerServer();
               UUID player = mc.player.getUUID();
               action = CompletableFuture.runAsync(
                  () -> {
                     ServerLevel level = server.overworld();

                     for (int x = -3; x <= 3; x++) {
                        for (int z = -3; z <= 3; z++) {
                           level.getChunk(x, z);
                        }
                     }

                     int ground = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 0, 8);
                     level.setDayTime(6000L);
                     HumveeEntity h = HumveeEntity.spawn(
                        level, 0.0, ground + 0.036283750000000003 + 0.04, 8.0, 0.0F, HumveeVariant.M1167_M2, HumveeLivery.GREEN
                     );
                     if (h == null) {
                        throw new IllegalStateException("spawn");
                     } else {
                        vehicleId = h.getUUID();

                        for (HumveeDamage.Part part : List.of(
                           HumveeDamage.Part.LEFT_FRONT, HumveeDamage.Part.HATCH1, HumveeDamage.Part.GUN, HumveeDamage.Part.TURRET
                        )) {
                           h.damagePart(part, 10000.0, level.damageSources().generic());
                        }

                        ServerPlayer p = server.getPlayerList().getPlayer(player);
                        p.getAbilities().flying = true;
                        p.onUpdateAbilities();
                        p.teleportTo(level, 6.0, ground + 6, 14.0, 135.0F, 30.0F);
                     }
                  },
                  server
               );
               next(2);
            } else if (stage == 2 && ticks - stageTick > 180 && vehicle() != null && beforeCaptured) {
               IntegratedServer server = mc.getSingleplayerServer();
               action = CompletableFuture.runAsync(() -> {
                  HumveeEntity h = (HumveeEntity)server.overworld().getEntity(vehicleId);
                  PhysicsWorld world = VehicleWorld.get(server.overworld()).physics();
                  LinkedHashMap<String, BodyState> poses = new LinkedHashMap<>();

                  for (BodyHandle body : h.rig().debrisBodies()) {
                     poses.put(body.id(), world.state(body));
                  }

                  saved = Map.copyOf(poses);
                  if (saved.size() != 4) {
                     throw new IllegalStateException("saved loose inventory");
                  } else {
                     server.saveEverything(false, true, false);
                  }
               }, server);
               next(3);
            } else if (stage == 3 && action.isDone()) {
               mc.level.disconnect();
               mc.clearLevel();
               mc.setScreen(new TitleScreen());
               next(4);
            } else if (stage == 4 && ticks - stageTick > 12 && mc.level == null) {
               mc.createWorldOpenFlows().loadLevel(new TitleScreen(), worldName);
               next(5);
            } else if (stage == 5 && firstFrames >= 12 && ticks - stageTick > 20) {
               finish(
                  "PASS: actual save/quit/rejoin; wheel, door, gun and turret detached in the first visible frame; first 12 render frames match authoritative loose poses; maximum render/snapshot position difference="
                     + maximumPoseError
                     + " m",
                  mc
               );
            }
         } catch (Throwable var4) {
            finish("FAIL: " + var4 + " stage=" + stage, mc);
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void rendered(RenderTickEvent event) {
      if (ENABLED && !finished && event.phase == Phase.END && (stage == 2 || stage == 5)) {
         Minecraft mc = Minecraft.getInstance();
         HumveeEntity h = vehicle();
         if (h != null && mc.screen == null && mc.getOverlay() == null) {
            try {
               if (h.telemetry == null) {
                  throw new IllegalStateException("Vehicle rendered before initial authoritative state");
               }

               HumveeRig rig = h.rig();
               if (rig.debrisBodies().size() != 4) {
                  throw new IllegalStateException("Attached geometry in first visible frame");
               }

               WorldSnapshot frame = VehicleWorld.get(h.level()).rendered(h, event.renderTickTime).snapshot();
               if (stage == 2 && ticks - stageTick > 170 && !beforeCaptured) {
                  capture("before-save", mc);
                  beforeCaptured = true;
               }

               if (stage == 5 && firstFrames < 12) {
                  for (BodyHandle body : rig.debrisBodies()) {
                     if (!saved.containsKey(body.id())) {
                        throw new IllegalStateException("changed saved body id");
                     }

                     BodyState reference = h.telemetry.bodies().get(body.id());
                     BodyState pose = frame.bodies().get(body.id());
                     double error = pose.position().subtract(reference.position()).length();
                     maximumPoseError = Math.max(maximumPoseError, error);
                     if (error > 0.25 + reference.linearVelocity().length() * 0.35) {
                        throw new IllegalStateException("Loose part replayed from its mounting: " + body.id() + " error=" + error);
                     }
                  }

                  if (firstFrames == 0) {
                     capture("first-frame-after-rejoin", mc);
                  }

                  firstFrames++;
               }
            } catch (Throwable var11) {
               finish("FAIL: " + var11 + " stage=" + stage, mc);
            }
         }
      }
   }

   private static void capture(String name, Minecraft mc) throws IOException {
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
   }

   private static void finish(String result, Minecraft mc) {
      finished = true;

      try {
         Files.createDirectories(output());
         Files.writeString(output().resolve("result.txt"), result + "\n");
      } catch (Exception var3) {
         throw new RuntimeException(var3);
      }

      System.out.println("IVF CONTACT " + result);
      mc.stop();
   }
}
