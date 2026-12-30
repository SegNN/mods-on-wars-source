package ivf.forge.client;

import com.mojang.blaze3d.platform.NativeImage;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.HumveeRig;
import ivf.humvee.HumveeSpec;
import ivf.humvee.HumveeSteeringVisual;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.vehicle.WheeledVehicle;
import ivf.physics.world.PhysicsWorld;
import ivf.render.model.ObjModel;
import ivf.render.scene.RenderAssembly;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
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
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent.Post;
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
public final class HumveeClientSmoke {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.humveeSmoke");
   private static final boolean RIDING = Boolean.getBoolean("ivf.ridingInterpolationSmoke");
   private static int ticks;
   private static int stage;
   private static int stageTick;
   private static UUID vehicleId;
   private static CompletableFuture<Void> action;
   private static double initialZ;
   private static long driveStep;
   private static long uploads;
   private static double maximumNativeHubError;
   private static double maximumRenderedHubError;
   private static Quat driveRotation;
   private static Vec3 driveOrigin;
   private static double maximumYaw;
   private static double maximumSide;
   private static double timeToSixty = Double.POSITIVE_INFINITY;
   private static double maximumCabinSteer;
   private static double maximumCabinAngle;
   private static long steeringStartStep;
   private static double cabinTimeTo360 = Double.POSITIVE_INFINITY;
   private static HumveeClientSmoke.RimGeometry rimGeometry;
   private static final List<String> steeringTrace = new ArrayList<>(List.of("stage,physics_age_seconds,step,partial,rim_degrees"));
   private static final List<String> hubTrace = new ArrayList<>(List.of("step,partial,wheel,native_error_m,rendered_error_m"));
   private static boolean finished;
   private static boolean captured;
   private static boolean cameraVerified;
   private static boolean steeringCaptured;
   private static boolean cullingVerified;
   private static final int[] STALL = stall(System.getProperty("ivf.ridingServerStall", ""));
   private static int serverTicks;

   @SubscribeEvent
   public static void drivingFrame(RenderTickEvent e) {
      if (RIDING && !finished && stage == 4 && e.phase == Phase.START && vehicle() != null) {
         RidingInterpolationAcceptance.mouse(vehicle(), driveStep);
      }
   }

   private HumveeClientSmoke() {
   }

   private static int[] stall(String value) {
      if (value.isBlank()) {
         return null;
      } else {
         String[] parts = value.split("[,:]");
         return new int[]{Integer.parseInt(parts[0]), Integer.parseInt(parts[1])};
      }
   }

   @SubscribeEvent
   public static void serverStall(ServerTickEvent event) {
      if (STALL != null && RIDING && !finished && stage == 4 && event.phase == Phase.END && ++serverTicks % STALL[1] == 0) {
         try {
            Thread.sleep(STALL[0]);
         } catch (InterruptedException var2) {
            Thread.currentThread().interrupt();
         }
      }
   }

   private static HumveeEntity vehicle() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null && vehicleId != null) {
         for (Entity entity : mc.level.entitiesForRendering()) {
            if (entity instanceof HumveeEntity h && h.getUUID().equals(vehicleId)) {
               return h;
            }
         }

         return null;
      } else {
         return null;
      }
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
               mc.options.renderDistance().set(4);
               mc.options.simulationDistance().set(5);
               mc.options.pauseOnLostFocus = false;
               mc.options.framerateLimit().set(RIDING ? 120 : 60);
               if (RIDING) {
                  mc.options.enableVsync().set(false);
               }

               GameRules rules = new GameRules();
               ((BooleanValue)rules.getRule(GameRules.RULE_DOMOBSPAWNING)).set(false, null);
               ((BooleanValue)rules.getRule(GameRules.RULE_DAYLIGHT)).set(false, null);
               LevelSettings settings = new LevelSettings(
                  "IVF Humvee isolated smoke", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
               );
               mc.createWorldOpenFlows()
                  .createFreshLevel(
                     "ivf-humvee-smoke-" + System.currentTimeMillis(),
                     settings,
                     new WorldOptions(1167L, false, false),
                     access -> ((WorldPreset)access.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT)).createWorldDimensions()
                  );
               stage = 1;
               stageTick = ticks;
            } else if (stage == 1 && mc.player != null && mc.level != null && mc.hasSingleplayerServer()) {
               UUID player = mc.player.getUUID();
               IntegratedServer server = mc.getSingleplayerServer();
               action = CompletableFuture.runAsync(() -> {
                  ServerLevel level = server.overworld();

                  for (int x = -2; x <= 2; x++) {
                     for (int z = -2; z <= 5; z++) {
                        level.getChunk(x, z);
                     }
                  }

                  int ground = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 0, 8);
                  level.setDayTime(6000L);
                  ServerPlayer p = server.getPlayerList().getPlayer(player);
                  p.teleportTo(level, 6.0, ground + 2.3, 4.0, 60.0F, 10.0F);
                  p.getAbilities().flying = true;
                  p.onUpdateAbilities();
                  HumveeEntity h = HumveeEntity.spawn(level, 0.0, ground + 0.4, 8.0, 0.0F);
                  if (h == null) {
                     throw new IllegalStateException("Humvee spawn failed");
                  } else {
                     vehicleId = h.getUUID();
                     VehicleWorld.get(level).physics().setStepProfiling(true);
                  }
               }, server);
               stage = 2;
               stageTick = ticks;
            } else if (stage == 2 && action.isDone() && vehicle() != null && vehicle().poseBuffer.ready() && ticks - stageTick > 100 && captured) {
               HumveeEntity h = vehicle();
               List<RenderAssembly.Binding> bindings = HumveeClient.assembly(h).bindings();
               Set<String> renderedNames = bindings.stream().map(b -> b.model().meshes().get(b.mesh()).name()).collect(Collectors.toSet());
               if (!renderedNames.containsAll(HumveeSpec.PANELS.stream().map(HumveeSpec.Panel::mesh).toList())
                  || !renderedNames.contains("body")
                  || !renderedNames.contains("rul")
                  || bindings.stream().filter(b -> b.model().meshes().get(b.mesh()).name().equals("tire")).count() != 4L) {
                  throw new IllegalStateException("Incomplete batched body/door/wheel renderer");
               }

               RenderAssembly.Binding rim = bindings.stream().filter(b -> b.model().meshes().get(b.mesh()).name().equals("rul")).findFirst().orElseThrow();
               rimGeometry = measureRim(rim.model().meshes().get(rim.mesh()));
               initialZ = h.getZ();
               driveStep = h.telemetry.step();
               System.out.println("HUMVEE DRIVE START physicsStep=" + driveStep);
               uploads = ForgeModelResources.get().uploads();
               IntegratedServer server = mc.getSingleplayerServer();
               UUID player = mc.player.getUUID();
               action = CompletableFuture.runAsync(() -> {
                  ServerPlayer p = server.getPlayerList().getPlayer(player);
                  HumveeEntity entity = (HumveeEntity)server.overworld().getEntity(vehicleId);
                  if (!entity.mount(p, 0)) {
                     throw new IllegalStateException("Cannot mount driver");
                  }
               }, server);
               stage = 3;
               stageTick = ticks;
            } else if (stage == 3 && mc.player.getVehicle() instanceof HumveeEntity h && h.seat(mc.player) == 0) {
               mc.setScreen(null);
               mc.options.setCameraType(CameraType.FIRST_PERSON);
               stage = 8;
               stageTick = ticks;
            } else if (stage == 8 && ticks - stageTick > 20) {
               if (!cameraVerified) {
                  throw new IllegalStateException("Cabin camera check did not run");
               }

               steeringStartStep = vehicle().telemetry.step();
               mc.options.keyLeft.setDown(true);
               stage = 9;
               stageTick = ticks;
            } else if (stage == 9 && ticks - stageTick > 30) {
               mc.options.keyLeft.setDown(false);
               stage = 10;
               stageTick = ticks;
            } else if (stage == 10 && ticks - stageTick > 40) {
               if (maximumCabinSteer < 0.1 || maximumCabinAngle < Math.toRadians(360.0)) {
                  throw new IllegalStateException(
                     "Cabin steering wheel did not complete a turn with physical front knuckles: " + Math.toDegrees(maximumCabinAngle)
                  );
               }

               if (cabinTimeTo360 < 0.9 || cabinTimeTo360 > 1.7) {
                  throw new IllegalStateException("Cabin key steering snapped or stalled: 360 degrees in " + cabinTimeTo360 + " seconds");
               }

               HumveeEntity h = vehicle();
               BodyState hull = h.telemetry.bodies().get(h.rig().car().chassis().id());
               driveRotation = hull.rotation();
               driveOrigin = hull.position();
               driveStep = h.telemetry.step();
               mc.options.keyUp.setDown(true);
               mc.options.setCameraType(RIDING ? CameraType.FIRST_PERSON : CameraType.THIRD_PERSON_BACK);
               stage = 4;
               stageTick = ticks;
            } else if (stage == 4 && vehicle() != null && vehicle().telemetry.step() - driveStep < 2400L) {
               mc.options.keyUp.setDown(true);
               if (RIDING) {
                  double age = (vehicle().telemetry.step() - driveStep) / 120.0;
                  boolean left = age > 8.0 && age < 8.3;
                  boolean right = age > 13.0 && age < 13.3;
                  if (left != mc.options.keyLeft.isDown()) {
                     RidingInterpolationAcceptance.key("left", left);
                  }

                  if (right != mc.options.keyRight.isDown()) {
                     RidingInterpolationAcceptance.key("right", right);
                  }

                  mc.options.keyLeft.setDown(left);
                  mc.options.keyRight.setDown(right);
                  if (Boolean.getBoolean("ivf.ridingTimeCorrections")) {
                     int phase = (ticks - stageTick) % 40;
                     if (phase == 10 || phase == 30) {
                        mc.level.setGameTime(mc.level.getGameTime() + (phase == 10 ? -1 : 1));
                     }
                  }
               }

               if (ticks - stageTick == 40) {
                  HumveeEntity h = vehicle();
                  System.out
                     .println(
                        "HUMVEE INPUT DIAG key="
                           + mc.options.keyUp.isDown()
                           + " paused="
                           + mc.isPaused()
                           + " rpm="
                           + (h == null ? 0.0F : h.telemetry.rpm())
                           + " speed="
                           + (h == null ? 0.0F : h.telemetry.speed())
                     );
                  IntegratedServer server = mc.getSingleplayerServer();
                  server.execute(
                     () -> {
                        HumveeEntity entity = (HumveeEntity)server.overworld().getEntity(vehicleId);
                        PhysicsWorld w = VehicleWorld.get(entity.level()).physics();
                        System.out
                           .println(
                              "HUMVEE SERVER INPUT "
                                 + entity.rig().input()
                                 + " driver="
                                 + entity.getControllingPassenger()
                                 + " output="
                                 + entity.rig().output()
                                 + " physicsStep="
                                 + w.snapshot().step()
                                 + " bodies="
                                 + w.snapshot().bodies().size()
                                 + " profile="
                                 + w.lastStepProfile()
                           );
                     }
                  );
               }
            } else if (stage == 4) {
               mc.options.keyUp.setDown(false);
               HumveeEntity h = vehicle();
               if (h == null || h.getZ() - initialZ < 1.0 || h.telemetry == null || h.telemetry.rpm() < 500.0F) {
                  throw new IllegalStateException("Actual driver controls did not move Humvee; z=" + (h == null ? "missing" : h.getZ() - initialZ));
               }

               if (!RIDING && (!Double.isFinite(timeToSixty) || maximumYaw > 0.02 || maximumSide > 2.0)) {
                  throw new IllegalStateException("Driving regression: 0-60=" + timeToSixty + " yaw=" + maximumYaw + " lateral=" + maximumSide);
               }

               if (ForgeModelResources.get().uploads() != uploads) {
                  throw new IllegalStateException("Moving vehicle re-uploaded static model buffers");
               }

               UUID player = mc.player.getUUID();
               IntegratedServer server = mc.getSingleplayerServer();
               server.execute(
                  () -> {
                     HumveeEntity entity = (HumveeEntity)server.overworld().getEntity(vehicleId);
                     PhysicsWorld w = VehicleWorld.get(entity.level()).physics();
                     System.out
                        .println(
                           "HUMVEE SERVER INPUT end-drive speed="
                              + entity.rig().speed()
                              + " physicsStep="
                              + w.snapshot().step()
                              + " bodies="
                              + w.snapshot().bodies().size()
                              + " profile="
                              + w.lastStepProfile()
                        );
                  }
               );
               action = CompletableFuture.runAsync(() -> server.getPlayerList().getPlayer(player).stopRiding(), server);
               stage = 5;
               stageTick = ticks;
            } else if (stage == 5 && ticks - stageTick > 130) {
               HumveeEntity hx = vehicle();
               if (hx == null || hx.telemetry == null || Math.abs(hx.telemetry.speed()) > 0.2 || !hx.telemetry.parking()) {
                  throw new IllegalStateException("Vehicle kept driving after dismount");
               }

               if (!cullingVerified) {
                  throw new IllegalStateException("GPU culling regression did not run");
               }

               if (RIDING) {
                  RidingInterpolationAcceptance.verify();
               }

               finish(
                  "PASS: actual Forge world, full-size QMP Humvee, original OBJ/PNG and matching round wheels, opposing coplanar faces and roof aperture GPU regressions with negative controls, interpolated cabin steering around fixed pivot, articulated doors, seat tracking, cabin camera within 2 mm, driver-only network controls, 20 seconds of 5103 kg native vehicle driving, departure braking, pose buffering and static GPU buffers. displacement="
                     + (hx.getZ() - initialZ)
                     + " uploads="
                     + uploads
                     + " maxNativeHubError="
                     + maximumNativeHubError
                     + " maxRenderedHubError="
                     + maximumRenderedHubError
                     + " timeToSixty="
                     + timeToSixty
                     + " maximumYaw="
                     + maximumYaw
                     + " maximumSide="
                     + maximumSide
                     + " maximumCabinSteer="
                     + maximumCabinSteer,
                  mc
               );
            }

            if (ticks > 1800) {
               throw new IllegalStateException("Humvee client smoke timeout at stage " + stage);
            }
         } catch (Exception var9) {
            finish("FAIL: " + var9 + " stage=" + stage, mc);
         }
      }
   }

   @SubscribeEvent
   public static void rendered(Post event) {
      if (ENABLED && !finished && !cullingVerified && stage == 2 && vehicle() != null && vehicle().poseBuffer.ready() && ticks - stageTick > 30) {
         try {
            event.getGuiGraphics().flush();
            RenderAssembly.Material material = HumveeClient.assembly(vehicle())
               .bindings()
               .stream()
               .filter(b -> b.model().meshes().get(b.mesh()).name().equals("body"))
               .findFirst()
               .orElseThrow()
               .material();
            Path output = Path.of(System.getProperty("ivf.humveeSmokeReport"));
            CoplanarCullProbe.verify(material, output);
            cullingVerified = true;
         } catch (Exception var14) {
            finish("FAIL: " + var14, Minecraft.getInstance());
            return;
         }
      }

      if (ENABLED && !finished && (stage == 4 || stage == 5 || stage == 9 || stage == 10) && vehicle() != null && vehicle().poseBuffer.ready()) {
         try {
            verifyHubs(vehicle());
            if (RIDING && stage == 4) {
               RidingInterpolationAcceptance.frame(vehicle());
            }
         } catch (Exception var13) {
            finish("FAIL: " + var13, Minecraft.getInstance());
            return;
         }
      }

      if (ENABLED && !finished && !steeringCaptured && stage == 9 && ticks - stageTick >= 20 && maximumCabinSteer > 0.1) {
         try {
            Path out = Path.of(System.getProperty("ivf.humveeSmokeReport"));
            Files.createDirectories(out);
            NativeImage image = Screenshot.takeScreenshot(Minecraft.getInstance().getMainRenderTarget());

            try {
               image.writeToFile(out.resolve("camera-steering.png"));
            } catch (Throwable var19) {
               if (image != null) {
                  try {
                     image.close();
                  } catch (Throwable var12) {
                     var19.addSuppressed(var12);
                  }
               }

               throw var19;
            }

            if (image != null) {
               image.close();
            }

            steeringCaptured = true;
         } catch (Exception var20) {
            finish("FAIL: " + var20, Minecraft.getInstance());
         }
      }

      if (ENABLED && !finished && !cameraVerified && stage == 8 && ticks - stageTick >= 15 && vehicle() != null) {
         Minecraft mc = Minecraft.getInstance();
         HumveeEntity h = vehicle();
         BodyState root = VehicleWorld.get(mc.level).rendered(h, mc.getPartialTick()).snapshot().bodies().get(h.rig().car().chassis().id());
         Vec3 expected = root.worldPoint(HumveeSpec.SEATS.get(0).add(new Vec3(0.0, mc.player.getEyeHeight() - 0.75, 0.0)));
         net.minecraft.world.phys.Vec3 camera = mc.gameRenderer.getMainCamera().getPosition();
         if (expected.subtract(new Vec3(camera.x, camera.y, camera.z)).length() > 0.002) {
            finish("FAIL: camera and physics seat use different frames", mc);
            return;
         }

         try {
            Path out = Path.of(System.getProperty("ivf.humveeSmokeReport"));
            Files.createDirectories(out);
            NativeImage image = Screenshot.takeScreenshot(mc.getMainRenderTarget());

            try {
               image.writeToFile(out.resolve("camera-in-cabin.png"));
            } catch (Throwable var17) {
               if (image != null) {
                  try {
                     image.close();
                  } catch (Throwable var11) {
                     var17.addSuppressed(var11);
                  }
               }

               throw var17;
            }

            if (image != null) {
               image.close();
            }

            cameraVerified = true;
         } catch (Exception var18) {
            finish("FAIL: " + var18, mc);
         }
      }

      if (ENABLED && !finished && !captured && stage == 2 && vehicle() != null && vehicle().poseBuffer.ready() && ticks - stageTick >= 80) {
         try {
            Path out = Path.of(System.getProperty("ivf.humveeSmokeReport"));
            Files.createDirectories(out);
            NativeImage image = Screenshot.takeScreenshot(Minecraft.getInstance().getMainRenderTarget());

            try {
               image.writeToFile(out.resolve("humvee-in-world.png"));
            } catch (Throwable var15) {
               if (image != null) {
                  try {
                     image.close();
                  } catch (Throwable var10) {
                     var15.addSuppressed(var10);
                  }
               }

               throw var15;
            }

            if (image != null) {
               image.close();
            }

            captured = true;
         } catch (Exception var16) {
            finish("FAIL: " + var16, Minecraft.getInstance());
         }
      }
   }

   private static HumveeClientSmoke.RimGeometry measureRim(ObjModel.Mesh mesh) {
      List<Vec3> points = mesh.vertices().stream().map(ObjModel.Vertex::position).distinct().toList();
      Vec3 center = points.stream().reduce(Vec3.ZERO, Vec3::add).multiply(1.0 / points.size());
      Vec3 normal = Vec3.ZERO;
      double largest = 0.0;

      for (int i = 0; i < mesh.vertices().size(); i += 3) {
         Vec3 a = mesh.vertices().get(i).position();
         Vec3 b = mesh.vertices().get(i + 1).position();
         Vec3 c = mesh.vertices().get(i + 2).position();
         Vec3 cross = b.subtract(a).cross(c.subtract(a));
         if (cross.length() > largest) {
            largest = cross.length();
            normal = cross.normalized();
         }
      }

      return new HumveeClientSmoke.RimGeometry(center, normal);
   }

   private static void verifyHubs(HumveeEntity h) {
      Minecraft mc = Minecraft.getInstance();
      HumveeRig rig = h.rig();
      RenderAssembly.Frame frame = VehicleWorld.get(mc.level).rendered(h, mc.getPartialTick());
      BodyState shownHull = frame.snapshot().bodies().get(rig.car().chassis().id());
      BodyState actualHull = h.telemetry.bodies().get(rig.car().chassis().id());
      if (stage == 4 && driveRotation != null) {
         Vec3 direction = driveRotation.conjugate().rotate(actualHull.rotation().rotate(Vec3.Z));
         maximumYaw = Math.max(maximumYaw, Math.abs(Math.atan2(direction.x(), direction.z())));
         maximumSide = Math.max(maximumSide, Math.abs(driveRotation.conjugate().rotate(actualHull.position().subtract(driveOrigin)).x()));
         if (h.telemetry.speed() >= 16.666666666666668 && !Double.isFinite(timeToSixty)) {
            timeToSixty = (h.telemetry.step() - driveStep) / 120.0;
         }
      }

      List<RenderAssembly.Draw> draws = HumveeClient.assembly(h).draws(frame, Vec3.ZERO);
      RenderAssembly.Draw cabin = draws.stream()
         .filter(d -> d.binding().model().meshes().get(d.binding().mesh()).name().equals("rul"))
         .findFirst()
         .orElseThrow();
      Quat cabinLocal = shownHull.rotation().conjugate().multiply(cabin.rotation());
      maximumCabinSteer = Math.max(maximumCabinSteer, cabinLocal.rotate(Vec3.X).subtract(Vec3.X).length());
      List<HumveeSteeringVisual.Knuckle> knuckles = rig.car()
         .wheels()
         .stream()
         .filter(w -> w.steering() != null)
         .map(w -> new HumveeSteeringVisual.Knuckle(w.steering().knuckle().id(), w.definition().hub().x()))
         .toList();
      double angle = HumveeSteeringVisual.angle(frame.snapshot(), rig.car().chassis().id(), knuckles);
      maximumCabinAngle = Math.max(maximumCabinAngle, Math.abs(angle));
      if (!(Math.abs(angle) > 7.853981643974483)
         && !(cabinLocal.rotate(Vec3.X).subtract(Quat.axisAngle(HumveeSteeringVisual.AXIS, angle).rotate(Vec3.X)).length() > 1.0E-6)) {
         double age = (h.telemetry.step() - steeringStartStep) / 120.0;
         if (stage == 9) {
            if (age < 0.5 && Math.abs(angle) > Math.toRadians(200.0)) {
               throw new IllegalStateException("Held key immediately snapped the rim to lock");
            }

            if (Math.abs(angle) >= Math.toRadians(360.0) && !Double.isFinite(cabinTimeTo360)) {
               cabinTimeTo360 = age;
            }
         }

         steeringTrace.add(String.format(Locale.ROOT, "%d,%.6f,%d,%.6f,%.9f", stage, age, h.telemetry.step(), mc.getPartialTick(), Math.toDegrees(angle)));
         if (cabin.point(HumveeSteeringVisual.PIVOT.multiply(1.0)).subtract(shownHull.worldPoint(HumveeSteeringVisual.PIVOT)).length() > 1.0E-6) {
            throw new IllegalStateException("Cabin steering pivot moved relative to its dashboard");
         } else if (!(cabin.point(rimGeometry.center()).subtract(shownHull.worldPoint(rimGeometry.center().multiply(1.0))).length() > 1.0E-6)
            && !(cabinLocal.rotate(rimGeometry.normal()).subtract(rimGeometry.normal()).length() > 2.0E-6)) {
            for (WheeledVehicle.Wheel wheel : rig.car().wheels()) {
               BodyState actual = h.telemetry.bodies().get(wheel.body().id());
               Vec3 local = actualHull.rotation().conjugate().rotate(actual.position().subtract(actualHull.position())).subtract(wheel.definition().hub());
               double nativeError = Math.hypot(local.x(), local.z());
               RenderAssembly.Draw draw = draws.stream().filter(d -> d.binding().body().equals(wheel.body())).findFirst().orElseThrow();
               Vec3 center = draw.point(draw.binding().model().meshes().get(draw.binding().mesh()).bounds().center());
               Vec3 rendered = shownHull.rotation().conjugate().rotate(center.subtract(shownHull.position())).subtract(wheel.definition().hub());
               double shownError = Math.hypot(rendered.x(), rendered.z());
               maximumNativeHubError = Math.max(maximumNativeHubError, nativeError);
               maximumRenderedHubError = Math.max(maximumRenderedHubError, shownError);
               hubTrace.add(
                  String.format(Locale.ROOT, "%d,%.6f,%s,%.9f,%.9f", h.telemetry.step(), mc.getPartialTick(), wheel.definition().id(), nativeError, shownError)
               );
               if (nativeError > 0.01 || shownError > 0.015) {
                  throw new IllegalStateException("Wheel left its arch: " + wheel.definition().id() + " native=" + nativeError + " rendered=" + shownError);
               }
            }
         } else {
            throw new IllegalStateException("Actual OBJ rim center or plane wobbles relative to the dashboard");
         }
      } else {
         throw new IllegalStateException("Cabin rim and rendered physical knuckles use different steering angles");
      }
   }

   private static void finish(String result, Minecraft mc) {
      finished = true;
      mc.options.keyUp.setDown(false);
      mc.options.keyLeft.setDown(false);
      mc.options.keyRight.setDown(false);

      try {
         Path out = Path.of(System.getProperty("ivf.humveeSmokeReport"));
         Files.createDirectories(out);
         Files.writeString(
            out.resolve("result.txt"), result + " maximumCabinAngleDegrees=" + Math.toDegrees(maximumCabinAngle) + " cabinTimeTo360=" + cabinTimeTo360 + "\n"
         );
         Files.write(out.resolve("wheel-hubs.csv"), hubTrace);
         Files.write(out.resolve("steering-rim.csv"), steeringTrace);
         if (RIDING) {
            RidingInterpolationAcceptance.finish(out);
         }
      } catch (IOException var3) {
         throw new UncheckedIOException(var3);
      }

      System.out.println("IVF HUMVEE CLIENT SMOKE " + result);
      mc.stop();
   }

   private record RimGeometry(Vec3 center, Vec3 normal) {
   }
}
