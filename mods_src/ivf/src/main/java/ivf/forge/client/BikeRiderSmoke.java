package ivf.forge.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.InputConstants.Type;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.TickProfile;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.HumveeLivery;
import ivf.humvee.HumveeVariant;
import ivf.humvee.PitBikeSpec;
import ivf.humvee.bike.BikeHeadLook;
import ivf.humvee.bike.BikeRiderPose;
import ivf.humvee.bike.BikeVisual;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import ivf.physics.vehicle.WheeledVehicle;
import ivf.physics.world.WorldSnapshot;
import java.io.BufferedWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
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
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class BikeRiderSmoke {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.bikePoseSmoke");
   private static final boolean MOTION = Boolean.getBoolean("ivf.bikeMotionProfile");
   private static final List<double[]> motion = new ArrayList<>();
   private static long frameNanos;
   private static int frameStage = -1;
   private static int ticks;
   private static int stage;
   private static int since;
   private static boolean done;
   private static UUID bike;
   private static CompletableFuture<Void> action;

   @SubscribeEvent
   public static void serverLag(ServerTickEvent event) {
      if (ENABLED && Boolean.getBoolean("ivf.bikeServerLag") && event.phase == Phase.END) {
         try {
            Thread.sleep(48L);
         } catch (InterruptedException var2) {
            Thread.currentThread().interrupt();
         }
      }
   }

   private BikeRiderSmoke() {
   }

   private static Path output() {
      return Path.of(System.getProperty("ivf.bikePoseReport"));
   }

   private static void next(int value) {
      stage = value;
      since = ticks;
      System.out.println("IVF BIKE stage=" + value);
   }

   private static void server(Consumer<MinecraftServer> job) {
      IntegratedServer s = Minecraft.getInstance().getSingleplayerServer();
      action = CompletableFuture.runAsync(() -> job.accept(s), s);
   }

   private static HumveeEntity live() {
      Minecraft mc = Minecraft.getInstance();
      return mc.player != null && mc.player.getVehicle() instanceof HumveeEntity h && h.getUUID().equals(bike) ? h : null;
   }

   private static void capture(String name, Minecraft mc) throws Exception {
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

   @SubscribeEvent
   public static void frame(RenderTickEvent event) {
      if (ENABLED && MOTION && !done && event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         HumveeEntity h = live();
         long now = System.nanoTime();
         if (h != null && h.poseBuffer.ready() && (stage == 21 || stage == 7) && ticks - since > 25 && frameStage == stage) {
            WorldSnapshot snapshot = VehicleWorld.get(h.level()).rendered(h, event.renderTickTime).snapshot();
            BodyState root = snapshot.bodies().get(h.rig().car().chassis().id());
            Camera camera = mc.gameRenderer.getMainCamera();
            Vec3 eye = root.worldPoint(PitBikeSpec.SEAT.add(BikeRiderPose.eyeOffset()));
            net.minecraft.world.phys.Vec3 at = camera.getPosition();
            Vec3 f = root.rotation().rotate(Vec3.Z);
            WheeledVehicle.Wheel front = h.rig().car().wheels().stream().filter(w -> w.steering() != null).findFirst().orElseThrow();
            Vec3 fork = BikeVisual.forkRotation(snapshot.bodies(), h.rig().car().chassis().id(), front.steering().knuckle().id()).rotate(Vec3.Z);
            motion.add(
               new double[]{
                  stage,
                  ticks - since,
                  (now - frameNanos) / 1000000.0,
                  snapshot.time(),
                  root.position().y(),
                  root.linearVelocity().y(),
                  root.angularVelocity().x(),
                  root.angularVelocity().z(),
                  Math.toDegrees(Math.asin(f.y())),
                  camera.getXRot(),
                  Math.atan2(fork.x(), fork.z()),
                  eye.subtract(new Vec3(at.x, at.y, at.z)).length(),
                  root.position().x(),
                  root.position().z(),
                  h.telemetry.step() / 120.0,
                  h.poseBuffer.delay(),
                  camera.getYRot()
               }
            );
         }

         frameNanos = now;
         frameStage = stage;
      }
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent event) {
      if (ENABLED && !done && event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         ticks++;

         try {
            if (action != null && action.isCompletedExceptionally()) {
               action.join();
            }

            if (ticks > 1200 || stage > 0 && ticks - since > 300) {
               throw new IllegalStateException("Bike acceptance timeout stage=" + stage);
            }

            if (stage == 0 && mc.getOverlay() == null && IvfClientEvents.shader() != null) {
               mc.options.renderDistance().set(5);
               mc.options.simulationDistance().set(5);
               mc.options.pauseOnLostFocus = false;
               mc.options.framerateLimit().set(60);
               mc.options.enableVsync().set(false);
               mc.options.hideGui = true;
               mc.options.setCameraType(CameraType.FIRST_PERSON);
               mc.getTutorial().setStep(TutorialSteps.NONE);
               mc.getToasts().clear();
               GameRules rules = new GameRules();
               ((BooleanValue)rules.getRule(GameRules.RULE_DOMOBSPAWNING)).set(false, null);
               ((BooleanValue)rules.getRule(GameRules.RULE_DAYLIGHT)).set(false, null);
               LevelSettings settings = new LevelSettings(
                  "IVF bike rider acceptance", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
               );
               mc.createWorldOpenFlows()
                  .createFreshLevel(
                     "ivf-bike-rider-" + System.currentTimeMillis(),
                     settings,
                     new WorldOptions(100L, false, false),
                     r -> ((WorldPreset)r.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT)).createWorldDimensions()
                  );
               next(1);
            } else if (stage == 1 && mc.player != null && mc.hasSingleplayerServer()) {
               UUID id = mc.player.getUUID();
               server(s -> {
                  ServerLevel level = s.overworld();

                  for (int x = -2; x <= 2; x++) {
                     for (int z = -2; z <= 4; z++) {
                        level.getChunk(x, z);
                     }
                  }

                  int y = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 0, 8);
                  level.setDayTime(6000L);
                  HumveeEntity h = HumveeEntity.spawn(level, 0.0, y + PitBikeSpec.ROOT_GROUND + 0.03, 8.0, 0.0F, HumveeVariant.PITBIKE, HumveeLivery.GREEN);
                  if (h == null) {
                     throw new IllegalStateException("Bike spawn");
                  } else {
                     bike = h.getUUID();
                     ServerPlayer p = s.getPlayerList().getPlayer(id);
                     p.teleportTo(level, 0.0, y + 2, 8.0, 0.0F, 0.0F);
                     if (!h.mount(p, 0)) {
                        throw new IllegalStateException("Bike mount");
                     } else {
                        h.rig().engine().start();
                     }
                  }
               });
               next(2);
            } else if (stage == 2 && action.isDone() && live() != null && live().poseBuffer.ready() && ticks - since > 45) {
               if (live().telemetry != null && live().telemetry.parking()) {
                  KeyMapping.click(Type.KEYSYM.getOrCreate(32));
               }

               mc.options.fov().set(70);
               mc.player.setXRot(0.0F);
               next(21);
            } else if (stage == 21 && ticks - since > (MOTION ? 80 : 25)) {
               capture("first-person-forward", mc);
               mc.options.keyLeft.setDown(true);
               next(22);
            } else if (stage == 22 && ticks - since > 35) {
               capture("first-person-forward-left", mc);
               mc.options.keyLeft.setDown(false);
               mc.options.keyRight.setDown(true);
               next(23);
            } else if (stage == 23 && ticks - since > 50) {
               capture("first-person-forward-right", mc);
               mc.options.keyRight.setDown(false);
               mc.options.fov().set(90);
               next(24);
            } else if (stage == 24 && ticks - since > 25) {
               capture("first-person-forward-fov90", mc);
               mc.options.fov().set(70);
               mc.player.setYRot(live().getYRot() + 60.0F);
               next(25);
            } else if (stage == 25 && ticks - since > 25) {
               capture("first-person-look-side", mc);
               mc.player.setYRot(live().getYRot());
               mc.player.setXRot(-80.0F);
               next(26);
            } else if (stage == 26 && ticks - since > 25) {
               capture("first-person-look-up", mc);
               mc.player.turn(10000.0, 10000.0);
               next(27);
            } else if (stage == 27 && ticks - since > 25) {
               capture("first-person-right-down-limit", mc);
               BikeHeadLook.Angles head = HumveeClient.Events.bikeView();
               if (!(Math.abs(head.yaw() - BikeHeadLook.YAW_LIMIT) > 0.2) && !(Math.abs(head.pitch() - 15.0) > 0.2) && !(mc.player.getXRot() > 15.001)) {
                  float yaw = mc.player.getYRot();
                  float pitch = mc.player.getXRot();
                  mc.player.turn(-1.0, -1.0);
                  if (!(Math.abs(Mth.wrapDegrees(mc.player.getYRot() - yaw) + 0.15) > 0.002) && !(Math.abs(mc.player.getXRot() - pitch + 0.15) > 0.002)) {
                     mc.player.setYRot(live().getYRot());
                     mc.player.setXRot(1000.0F);
                     next(28);
                     return;
                  }

                  throw new IllegalStateException("Mouse travel accumulated beyond a neck stop");
               }

               throw new IllegalStateException("Right/down neck stops " + head);
            } else if (stage == 28 && ticks - since > 25) {
               capture("first-person-body-down", mc);
               mc.options.fov().set(90);
               next(281);
            } else if (stage == 281 && ticks - since > 25) {
               capture("first-person-body-down-fov90", mc);
               UUID id = mc.player.getUUID();
               server(s -> {
                  ServerPlayer p = s.getPlayerList().getPlayer(id);
                  p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                  p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
               });
               next(282);
            } else if (stage == 282 && action.isDone() && ticks - since > 25) {
               capture("first-person-body-armor-fov90", mc);
               mc.player.turn(10000.0, 0.0);
               next(283);
            } else if (stage == 283 && ticks - since > 25) {
               capture("first-person-body-armor-side", mc);
               UUID id = mc.player.getUUID();
               server(s -> {
                  ServerPlayer p = s.getPlayerList().getPlayer(id);
                  p.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
                  p.setItemSlot(EquipmentSlot.LEGS, ItemStack.EMPTY);
               });
               mc.options.fov().set(70);
               mc.player.turn(-10000.0, -10000.0);
               next(29);
            } else if (stage == 29 && ticks - since > 25) {
               capture("first-person-left-up-limit", mc);
               BikeHeadLook.Angles head = HumveeClient.Events.bikeView();
               if (Math.abs(head.yaw() + BikeHeadLook.YAW_LIMIT) > 0.2 || Math.abs(head.pitch() + 65.0) > 0.2) {
                  throw new IllegalStateException("Left/up neck stops " + head);
               }

               if (DriverPoseClient.diagnostics().get("firstPersonTorso") < 50L) {
                  throw new IllegalStateException("The rider's torso was not rendered");
               }

               mc.player.setYRot(live().getYRot());
               mc.player.setXRot(15.0F);
               next(3);
            } else if (stage == 3 && ticks - since > 25) {
               capture("first-person-saddle", mc);
               mc.options.keyLeft.setDown(true);
               next(4);
            } else if (stage == 4 && ticks - since > 35) {
               capture("first-person-left-grip", mc);
               mc.options.keyLeft.setDown(false);
               mc.options.keyRight.setDown(true);
               next(5);
            } else if (stage == 5 && ticks - since > 50) {
               capture("first-person-right-grip", mc);
               mc.options.keyRight.setDown(false);
               mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
               mc.player.setXRot(15.0F);
               next(6);
            } else if (stage == 6 && ticks - since > 25) {
               capture("observer-seated-rider", mc);
               Map<String, Long> d = DriverPoseClient.diagnostics();
               if (d.get("firstPerson") < 30L || d.get("observer") < 10L || d.get("arms") < 50L || d.get("legs") < 50L || d.get("maxGripErrorMm") > 20L) {
                  throw new IllegalStateException("Rider render diagnostics " + d);
               }

               mc.player.setYRot(live().getYRot() + 55.0F);
               mc.player.setXRot(12.0F);
               next(61);
            } else if (stage == 61 && ticks - since > 25) {
               capture("observer-three-quarter", mc);
               mc.player.setYRot(live().getYRot() + 90.0F);
               mc.player.setXRot(0.0F);
               next(62);
            } else if (stage == 62 && ticks - since > 25) {
               capture("observer-side-posture", mc);
               mc.options.setCameraType(CameraType.FIRST_PERSON);
               mc.player.setYRot(live().getYRot());
               mc.player.setXRot(0.0F);
               mc.options.keyUp.setDown(true);
               next(7);
            } else if (stage == 7 && ticks - since > (MOTION ? 180 : 55)) {
               mc.options.keyUp.setDown(false);
               capture("first-person-moving", mc);
               server(s -> {
                  HumveeEntity h = (HumveeEntity)s.overworld().getEntity(bike);
                  if (h == null || h.rig().speed() < 2.0 || h.rig().bike().fallen()) {
                     throw new IllegalStateException("Bike ride");
                  }
               });
               mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
               mc.player.setYRot(live().getYRot() + 55.0F);
               mc.player.setXRot(12.0F);
               next(71);
            } else if (stage == 71 && action.isDone() && ticks - since > 25) {
               capture("observer-moving-posture", mc);
               next(8);
            } else if (stage == 8 && action.isDone()) {
               finish(
                  "PASS: limited smooth neck view, both mouse stops without accumulated overshoot, closed waist behind the eye, first-person legs/hands, FOV70/90 with and without armor, both steering locks, seated observer, moving bike; "
                     + DriverPoseClient.diagnostics(),
                  mc
               );
            }
         } catch (Throwable var5) {
            var5.printStackTrace();
            finish("FAIL: " + var5 + " stage=" + stage, mc);
         }
      }
   }

   private static void finish(String result, Minecraft mc) {
      done = true;
      mc.options.keyUp.setDown(false);
      mc.options.keyLeft.setDown(false);
      mc.options.keyRight.setDown(false);

      try {
         Files.createDirectories(output());
         if (result.startsWith("FAIL")) {
            capture("failure", mc);
         }

         Files.writeString(output().resolve("result.txt"), result + "\n");
         if (MOTION) {
            try (BufferedWriter writer = Files.newBufferedWriter(output().resolve("motion.csv"))) {
               writer.write("stage,tick,frame_ms,time,y,vy,wx,wz,physical_pitch,camera_pitch,fork,eye_error,x,z,packet_time,delay,camera_yaw\n");

               for (double[] row : motion) {
                  for (int i = 0; i < row.length; i++) {
                     if (i > 0) {
                        writer.write(",");
                     }

                     writer.write(Double.toString(row[i]));
                  }

                  writer.write("\n");
               }
            }

            Files.writeString(
               output().resolve("server-phases.txt"), Arrays.toString((Object[])TickProfile.PHASES) + "\n" + Arrays.toString(TickProfile.takeMeans()) + "\n"
            );
         }
      } catch (Exception var8) {
         throw new RuntimeException(var8);
      }

      System.out.println("IVF BIKE " + result);
      mc.stop();
   }
}
