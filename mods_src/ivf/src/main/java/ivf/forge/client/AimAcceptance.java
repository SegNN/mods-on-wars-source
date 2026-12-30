package ivf.forge.client;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.platform.NativeImage;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.MountedWeapons;
import ivf.forge.vehicle.TrackedNetwork;
import ivf.forge.vehicle.VehicleNetwork;
import ivf.forge.vehicle.VehicleWorld;
import ivf.forge.vehicle.WeaponNetwork;
import ivf.humvee.HumveeLivery;
import ivf.humvee.HumveeTurretAim;
import ivf.humvee.HumveeVariant;
import ivf.humvee.HumveeWeaponSystem;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import ivf.physics.tracks.TrackedSpec;
import ivf.physics.world.PhysicsWorld;
import ivf.render.scene.RenderAssembly;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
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
import java.util.function.Consumer;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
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
import net.minecraftforge.client.event.RenderGuiEvent.Post;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Vector3f;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class AimAcceptance {
   static final boolean ENABLED = Boolean.getBoolean("ivf.aimSmoke");
   private static final String LABEL = System.getProperty("ivf.aimLabel", "current");
   private static final List<String> CASES = List.of(System.getProperty("ivf.aimCases", "m2,bmp2,t72").split(","));
   private static final double[] SENSITIVITIES = Arrays.stream(System.getProperty("ivf.aimSensitivity", "0.5").split(","))
      .mapToDouble(Double::parseDouble)
      .toArray();
   private static final int[] FPS = Arrays.stream(System.getProperty("ivf.aimFps", "60").split(",")).mapToInt(Integer::parseInt).toArray();
   private static final List<String> PROFILES = List.of(System.getProperty("ivf.aimProfiles", "micro,yaw,pitch,sweep,sine,fire,hull,limit").split(","));
   private static final List<String> FRAMES = new ArrayList<>(
      List.of("case,sens,fps,profile,t,dt,int_yaw,int_pitch,cam_yaw,cam_pitch,gun_yaw,gun_pitch,hull_yaw,server_yaw,cam_x,cam_y,cam_z,mark_gap_deg,aim_cost_us")
   );
   private static final List<String> METRICS = new ArrayList<>();
   private static Method onMove;
   private static Field grabbed;
   private static int stage;
   private static int ticks;
   private static int stageTick;
   private static int ground;
   private static int caseIndex;
   private static int sensIndex;
   private static int fpsIndex;
   private static int profileIndex;
   private static CompletableFuture<Void> action;
   private static UUID vehicleId;
   private static ServerPlayer driver;
   private static long driverSequence = 1L;
   private static volatile int driverMode;
   private static boolean finished;
   private static long profileNanos;
   private static long lastFrameNanos;
   private static double cursorX;
   private static double cursorY;
   private static double injectedYaw;
   private static double injectedPitch;
   private static double remainderX;
   private static double remainderY;
   private static double startYaw;
   private static double startPitch;
   private static double previousCamYaw = Double.NaN;
   private static double previousGunYaw = Double.NaN;
   private static double previousHullYaw = Double.NaN;
   private static boolean running;
   private static double settleGap = Double.POSITIVE_INFINITY;
   private static final List<double[]> SAMPLES = new ArrayList<>();
   private static final Set<String> CAPTURED = new HashSet<>();
   private static final List<double[]> LANDED = new ArrayList<>();
   private static double predictedX = Double.NaN;
   private static double predictedY = Double.NaN;
   private static double predictedZ = Double.NaN;

   private AimAcceptance() {
   }

   private static Minecraft mc() {
      return Minecraft.getInstance();
   }

   private static Path output() {
      return Path.of(System.getProperty("ivf.aimReport"));
   }

   private static void next(int value) {
      stage = value;
      stageTick = ticks;
   }

   private static String caseName() {
      return CASES.get(caseIndex);
   }

   private static String vehicleName() {
      String c = caseName();
      return c.endsWith("-tp") ? c.substring(0, c.length() - 3) : c;
   }

   private static boolean thirdPerson() {
      return caseName().endsWith("-tp");
   }

   private static String profile() {
      return PROFILES.get(profileIndex);
   }

   private static double sensitivity() {
      return SENSITIVITIES[sensIndex];
   }

   private static double degreesPerPixel() {
      double s = sensitivity() * 0.6 + 0.2;
      return s * s * s * 8.0 * 0.15;
   }

   private static Entity vehicle() {
      Minecraft mc = mc();
      if (mc.level != null && vehicleId != null) {
         for (Entity e : mc.level.entitiesForRendering()) {
            if (e.getUUID().equals(vehicleId)) {
               return e;
            }
         }

         return null;
      } else {
         return null;
      }
   }

   private static boolean seated(Entity v) {
      Minecraft mc = mc();
      if (mc.player == null || v == null || mc.player.getVehicle() != v) {
         return false;
      } else if (v instanceof HumveeEntity h) {
         return h.isGunner(mc.player) && h.poseBuffer.ready();
      } else if (v instanceof Bmp2Entity b) {
         int seat = b.seat(mc.player);
         return seat == gunnerSeat(b.spec());
      } else {
         return false;
      }
   }

   private static int gunnerSeat(TrackedSpec spec) {
      String name = vehicleName();
      return !name.equals("nsvt") && !name.equals("crowslp") ? spec.gunner() : spec.roofGuns().get(0).seat();
   }

   private static HumveeVariant wheeled(String name) {
      return switch (name) {
         case "m2" -> HumveeVariant.M1167_M2;
         case "crows" -> HumveeVariant.M1167_CROWS;
         case "tow" -> HumveeVariant.M1036_TOW;
         case "mk19" -> HumveeVariant.M1114_MK19;
         case "dshk" -> HumveeVariant.M1167_DSHK;
         case "brdm" -> HumveeVariant.BRDM2;
         case "btr" -> HumveeVariant.BTR80UP;
         default -> null;
      };
   }

   private static TrackedSpec tracked(String name) {
      return switch (name) {
         case "bmp2", "bmp2o" -> TrackedSpec.BMP2;
         case "t72", "nsvt" -> TrackedSpec.T72A;
         case "bradley" -> TrackedSpec.M2A3;
         case "abrams", "crowslp" -> TrackedSpec.M1A2;
         default -> null;
      };
   }

   private static void mouseSetup() throws ReflectiveOperationException {
      Minecraft mc = mc();
      if (onMove == null) {
         onMove = MouseHandler.class.getDeclaredMethod("onMove", long.class, double.class, double.class);
         onMove.setAccessible(true);
         grabbed = MouseHandler.class.getDeclaredField("mouseGrabbed");
         grabbed.setAccessible(true);
      }

      long window = mc.getWindow().getWindow();
      GLFW.glfwSetCursorPosCallback(window, null);
      mc.mouseHandler.releaseMouse();
      grabbed.setBoolean(mc.mouseHandler, true);
      mc.setWindowActive(true);
      cursorX = 400.0;
      cursorY = 300.0;
      onMove.invoke(mc.mouseHandler, window, cursorX, cursorY);
   }

   private static void mouse(double wantedPixelsX, double wantedPixelsY) throws ReflectiveOperationException {
      Minecraft mc = mc();
      mc.setWindowActive(true);
      grabbed.setBoolean(mc.mouseHandler, true);
      double dx = Math.rint(wantedPixelsX) - remainderX;
      double dy = Math.rint(wantedPixelsY) - remainderY;
      if (dx != 0.0 || dy != 0.0) {
         remainderX += dx;
         remainderY += dy;
         cursorX += dx;
         cursorY += dy;
         onMove.invoke(mc.mouseHandler, mc.getWindow().getWindow(), cursorX, cursorY);
         injectedYaw = injectedYaw + dx * degreesPerPixel() * VehicleZoom.mouseScale();
         injectedPitch = injectedPitch + dy * degreesPerPixel() * VehicleZoom.mouseScale();
      }
   }

   private static double[] wanted(String profile, double t) {
      switch (profile) {
         case "micro":
            if (t > 2.5) {
               return null;
            }

            int steps = (int)Math.min(10.0, Math.floor(t / 0.1));
            return new double[]{steps * degreesPerPixel(), 0.0};
         case "yaw":
            if (t > 3.0) {
               return null;
            }

            return new double[]{30.0 * Math.min(1.0, t / 0.05), 0.0};
         case "pitch":
            if (t > 4.0) {
               return null;
            }

            return new double[]{0.0, -8.0 * Math.min(1.0, t / 0.05)};
         case "sweep":
            if (t > 3.0) {
               return null;
            }

            return new double[]{40.0 * Math.min(t, 1.5), 0.0};
         case "sine":
            if (t > 4.5) {
               return null;
            }

            return new double[]{t < 4.0 ? 15.0 * Math.sin(Math.PI * t) : 0.0, 0.0};
         case "hull":
            if (t > 4.5) {
               return null;
            }

            return new double[]{0.0, 0.0};
         case "limit":
            if (t > 2.4) {
               return null;
            }

            double down = 25.0 * Math.min(1.0, t / 0.2);
            double up = t < 1.2 ? 0.0 : 25.0 * Math.min(1.0, (t - 1.2) / 0.2);
            return new double[]{0.0, down - up};
         case "fire":
            if (t > 4.0) {
               return null;
            }

            return new double[]{0.0, 0.0};
         default:
            throw new IllegalArgumentException("Aim profile " + profile);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void frame(RenderTickEvent event) {
      if (ENABLED && !finished && event.phase == Phase.START && running) {
         try {
            long now = System.nanoTime();
            double t = (now - profileNanos) / 1.0E9;
            double[] want = wanted(profile(), t);
            if (want == null) {
               running = false;
               return;
            }

            mouse(want[0] / (degreesPerPixel() * VehicleZoom.mouseScale()), want[1] / (degreesPerPixel() * VehicleZoom.mouseScale()));
            if (profile().equals("hull")) {
               driverMode = t > 0.5 && t < 3.5 ? 1 : 0;
            }

            if (profile().equals("fire")) {
               boolean pull = t >= 1.5 && t < 1.75;
               if (pull && !Double.isFinite(predictedX)) {
                  predictedX = GunSight.impactX();
                  predictedY = GunSight.impactY();
                  predictedZ = GunSight.impactZ();
               }

               mc().options.keyAttack.setDown(pull);
            }
         } catch (Exception var7) {
            finish("FAIL: " + var7, mc());
         }
      }
   }

   private static double[] yawPitch(Vec3 d) {
      return new double[]{Math.toDegrees(Math.atan2(-d.x(), d.z())), Math.toDegrees(Math.asin(Math.max(-1.0, Math.min(1.0, -d.y()))))};
   }

   private static double unwrap(double previous, double value) {
      return Double.isNaN(previous) ? value : previous + Mth.wrapDegrees(value - previous);
   }

   private static double[] gun(Entity v, float partial) {
      Minecraft mc = mc();
      if (v instanceof HumveeEntity h) {
         BodyState root = VehicleWorld.get(mc.level).rendered(h, partial).snapshot().bodies().get(h.rig().car().chassis().id());
         HumveeTurretAim.Angles a = WeaponAimClient.sample(h);
         return yawPitch(root.rotation().rotate(HumveeWeaponSystem.direction(a.yaw(), a.elevation())));
      } else if (v instanceof Bmp2Entity b) {
         if (b.spec().roofGun(b.seat(mc.player)) != null) {
            return null;
         } else {
            RenderAssembly.Frame frame = b.assembly().binding().renderFrame(partial);
            return yawPitch(frame.snapshot().bodies().get(b.rig().gun().id()).rotation().rotate(Vec3.Z));
         }
      } else {
         return null;
      }
   }

   private static double hullYaw(Entity v, float partial) {
      Minecraft mc = mc();
      if (v instanceof HumveeEntity h) {
         return yawPitch(VehicleWorld.get(mc.level).rendered(h, partial).snapshot().bodies().get(h.rig().car().chassis().id()).rotation().rotate(Vec3.Z))[0];
      } else {
         return v instanceof Bmp2Entity b
            ? yawPitch(b.assembly().binding().renderFrame(partial).snapshot().bodies().get(b.rig().hull().id()).rotation().rotate(Vec3.Z))[0]
            : 0.0;
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void rendered(Post event) {
      if (ENABLED && !finished && (running || !SAMPLES.isEmpty())) {
         Minecraft mc = mc();
         Entity v = vehicle();
         if (v != null && mc.player != null) {
            try {
               long now = System.nanoTime();
               double dt = lastFrameNanos == 0L ? 0.0 : (now - lastFrameNanos) / 1.0E9;
               lastFrameNanos = now;
               if (!running) {
                  net.minecraft.world.phys.Vec3 at = mc.gameRenderer.getMainCamera().getPosition();
                  if (GunSight.aimFresh()) {
                     double ax = GunSight.aimX() - at.x;
                     double ay = GunSight.aimY() - at.y;
                     double az = GunSight.aimZ() - at.z;
                     double ix = GunSight.impactX() - at.x;
                     double iy = GunSight.impactY() - at.y;
                     double iz = GunSight.impactZ() - at.z;
                     double la = Math.sqrt(ax * ax + ay * ay + az * az);
                     double li = Math.sqrt(ix * ix + iy * iy + iz * iz);
                     settleGap = la > 1.0E-6 && li > 1.0E-6
                        ? Math.toDegrees(Math.acos(Math.max(-1.0, Math.min(1.0, (ax * ix + ay * iy + az * iz) / (la * li)))))
                        : settleGap;
                  }

                  return;
               }

               Camera camera = mc.gameRenderer.getMainCamera();
               Vector3f look = camera.getLookVector();
               double[] cam = yawPitch(new Vec3(look.x(), look.y(), look.z()));
               float partial = event.getPartialTick();
               double[] g = gun(v, partial);
               double hull = hullYaw(v, partial);
               double camYaw = unwrap(previousCamYaw, cam[0]);
               previousCamYaw = camYaw;
               double gunYaw = g == null ? Double.NaN : unwrap(previousGunYaw, g[0]);
               if (g != null) {
                  previousGunYaw = gunYaw;
               }

               double hullYaw = unwrap(previousHullYaw, hull);
               previousHullYaw = hullYaw;
               double server = v instanceof HumveeEntity h ? h.weaponSnapshot().yaw() : Double.NaN;
               double t = (now - profileNanos) / 1.0E9;
               net.minecraft.world.phys.Vec3 p = camera.getPosition();
               double gap = Double.NaN;
               double cost = Double.NaN;
               if (GunSight.aimFresh()) {
                  double ax = GunSight.aimX() - p.x;
                  double ay = GunSight.aimY() - p.y;
                  double az = GunSight.aimZ() - p.z;
                  double ix = GunSight.impactX() - p.x;
                  double iy = GunSight.impactY() - p.y;
                  double iz = GunSight.impactZ() - p.z;
                  double la = Math.sqrt(ax * ax + ay * ay + az * az);
                  double li = Math.sqrt(ix * ix + iy * iy + iz * iz);
                  if (la > 1.0E-6 && li > 1.0E-6) {
                     gap = Math.toDegrees(Math.acos(Math.max(-1.0, Math.min(1.0, (ax * ix + ay * iy + az * iz) / (la * li)))));
                  }

                  long began = System.nanoTime();
                  GunSight.aim(mc.level, v, p.x, p.y, p.z, look.x(), look.y(), look.z(), v instanceof HumveeEntity ? 0.0 : 0.0);
                  GunSight.impact(mc.level, v, p.x, p.y, p.z, look.x() * 460.0F, look.y() * 460.0F, look.z() * 460.0F, false);
                  cost = (System.nanoTime() - began) / 1000.0;
               }

               SAMPLES.add(
                  new double[]{
                     t,
                     dt,
                     startYaw + injectedYaw,
                     startPitch + injectedPitch,
                     camYaw,
                     cam[1],
                     gunYaw,
                     g == null ? Double.NaN : g[1],
                     hullYaw,
                     server,
                     p.x,
                     p.y,
                     p.z,
                     gap,
                     cost
                  }
               );
               if (t > 1.0 && t < 1.1 && profile().equals("sweep") && sensIndex == 0 && fpsIndex == 0) {
                  capture(LABEL + "-" + caseName() + "-sweep", event.getGuiGraphics());
               }

               if (t > 2.8 && profile().equals("yaw") && sensIndex == 0 && fpsIndex == 0) {
                  capture(LABEL + "-" + caseName() + "-yaw", event.getGuiGraphics());
               }

               if (t > 0.9 && t < 1.0 && profile().equals("limit") && sensIndex == 0 && fpsIndex == 0) {
                  capture(LABEL + "-" + caseName() + "-limit", event.getGuiGraphics());
               }
            } catch (Exception var47) {
               finish("FAIL: " + var47, mc);
            }
         }
      }
   }

   private static void capture(String name, GuiGraphics graphics) throws IOException {
      if (CAPTURED.add(name)) {
         graphics.flush();
         Files.createDirectories(output());
         NativeImage image = Screenshot.takeScreenshot(mc().getMainRenderTarget());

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
   }

   @SubscribeEvent
   public static void serverTick(ServerTickEvent event) {
      if (ENABLED && !finished && event.phase == Phase.START && driver != null && driver.getVehicle() != null) {
         Entity v = driver.getVehicle();
         boolean turn = driverMode == 1;
         if (Boolean.getBoolean("ivf.aimTrace") && running && v instanceof Bmp2Entity b && (profile().equals("yaw") || profile().equals("hull"))) {
            PhysicsWorld world = b.assembly().owner().physics();
            BodyState hull = world.state(b.rig().hull());
            BodyState turret = world.state(b.rig().turret());
            Vec3 f = hull.rotation().conjugate().multiply(turret.rotation()).rotate(Vec3.Z);
            System.out
               .println(
                  String.format(
                     Locale.ROOT,
                     "IVF AIM TRACE %s t=%.3f laid=%.3f actual=%.3f target=%s",
                     profile(),
                     (System.nanoTime() - profileNanos) / 1.0E9,
                     b.aimYaw(),
                     Math.toDegrees(Math.atan2(f.x(), f.z())),
                     b.gunTarget()
                  )
               );
         }

         if (v instanceof HumveeEntity h) {
            h.control(
               driver,
               new VehicleNetwork.Controls(
                  h.getId(), driverSequence++, turn ? 1.0F : 0.0F, turn ? 0.0F : 1.0F, turn ? 1.0F : 0.0F, false, false, false, false, false
               )
            );
            if (turn && driverSequence % 10L == 0L) {
               System.out.println("IVF AIM driver: running=" + h.rig().engine().running() + " speed=" + h.rig().speed());
            }
         } else if (v instanceof Bmp2Entity b) {
            b.control(driver, new TrackedNetwork.Controls(b.getId(), driverSequence++, 0.0F, turn ? 1.0F : 0.0F, !turn, false, false, 0.0F, 0.0F, false));
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void tick(ClientTickEvent event) {
      if (ENABLED && !finished && event.phase == Phase.END) {
         Minecraft mc = mc();
         ticks++;

         try {
            if (action != null && action.isCompletedExceptionally()) {
               action.join();
            }

            if (stage == 0 && mc.getOverlay() == null && IvfClientEvents.shader() != null) {
               mc.options.renderDistance().set(6);
               mc.options.simulationDistance().set(6);
               mc.options.pauseOnLostFocus = false;
               mc.options.enableVsync().set(false);
               mc.options.guiScale().set(2);
               mc.options.bobView().set(false);
               mc.options.getSoundSourceOptionInstance(SoundSource.MASTER).set(0.0);
               mc.options.save();
               GameRules rules = new GameRules();
               ((BooleanValue)rules.getRule(GameRules.RULE_DOMOBSPAWNING)).set(false, null);
               ((BooleanValue)rules.getRule(GameRules.RULE_DAYLIGHT)).set(false, null);
               LevelSettings settings = new LevelSettings(
                  "IVF aim acceptance", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
               );
               mc.createWorldOpenFlows()
                  .createFreshLevel(
                     "ivf-aim-" + System.currentTimeMillis(),
                     settings,
                     new WorldOptions(1114L, false, false),
                     access -> ((WorldPreset)access.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT)).createWorldDimensions()
                  );
               next(1);
            } else if (stage == 1 && mc.player != null && mc.level != null && mc.hasSingleplayerServer() && ticks - stageTick > 40) {
               IntegratedServer server = mc.getSingleplayerServer();
               UUID player = mc.player.getUUID();
               action = CompletableFuture.runAsync(() -> {
                  ServerLevel world = server.overworld();

                  for (int x = -6; x <= 6; x++) {
                     for (int z = -6; z <= 8; z++) {
                        world.getChunk(x, z);
                     }
                  }

                  ground = world.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 0, 0);
                  world.setDayTime(6000L);

                  for (int x = -20; x <= 20; x++) {
                     for (int y = ground; y <= ground + 8; y++) {
                        world.setBlockAndUpdate(new BlockPos(x, y, 60), (x + y) % 4 == 0 ? Blocks.WHITE_CONCRETE.defaultBlockState() : Blocks.STONE.defaultBlockState());
                     }
                  }

                  for (int x = -2; x <= 2; x++) {
                     for (int y = ground + 2; y <= ground + 5; y++) {
                        world.setBlockAndUpdate(new BlockPos(x, y, 59), Blocks.RED_CONCRETE.defaultBlockState());
                     }
                  }

                  for (int k = -3; k <= 3; k++) {
                     for (int y = ground; y <= ground + 4; y++) {
                        world.setBlockAndUpdate(new BlockPos(k * 12, y, 30), Blocks.OAK_LOG.defaultBlockState());
                     }
                  }

                  ServerPlayer p = server.getPlayerList().getPlayer(player);
                  p.teleportTo(world, 0.0, ground + 3, -12.0, 0.0F, 0.0F);
                  p.getAbilities().flying = true;
                  p.onUpdateAbilities();
               }, server);
               mouseSetup();
               captureImpacts();
               next(2);
            } else if (stage == 2 && action.isDone()) {
               spawnCase();
               next(3);
            } else if (stage == 3 && action.isDone()) {
               Entity v = vehicle();
               if (seated(v) && ticks - stageTick > 60) {
                  startCombination();
                  next(4);
               } else if (ticks - stageTick > 400) {
                  throw new IllegalStateException("Not seated in " + caseName() + ": vehicle=" + v + " riding=" + mc.player.getVehicle());
               }
            } else if (stage != 4 || ticks - stageTick <= 40 || !(settleGap < 1.5) && ticks - stageTick <= 400) {
               if (stage == 5 && !running) {
                  evaluate();
                  profileIndex++;
                  if (profileIndex >= PROFILES.size()) {
                     profileIndex = 0;
                     nextCombination();
                  } else {
                     recenter();
                     next(4);
                  }
               }
            } else {
               beginProfile();
               next(5);
            }
         } catch (Exception var4) {
            finish("FAIL: " + var4 + " stage=" + stage + " case=" + (caseIndex < CASES.size() ? caseName() : "-"), mc);
         }
      }
   }

   private static void spawnCase() {
      Minecraft mc = mc();
      IntegratedServer server = mc.getSingleplayerServer();
      UUID player = mc.player.getUUID();
      String name = vehicleName();
      UUID old = vehicleId;
      Bmp2Client.optics = name.equals("bmp2o");
      mc.options.setCameraType(thirdPerson() ? CameraType.THIRD_PERSON_BACK : CameraType.FIRST_PERSON);
      action = CompletableFuture.runAsync(() -> {
         ServerLevel world = server.overworld();
         ServerPlayer p = server.getPlayerList().getPlayer(player);
         p.stopRiding();
         if (driver != null) {
            driver.stopRiding();
         }

         if (old != null) {
            Entity e = world.getEntity(old);
            if (e != null) {
               e.discard();
            }
         }

         driver = FakePlayerFactory.get(world, new GameProfile(UUID.randomUUID(), "ivf-aim-driver"));
         driverMode = 0;
         HumveeVariant variant = wheeled(name);
         Entity spawned;
         if (variant != null) {
            HumveeEntity h = HumveeEntity.spawn(world, 0.0, ground + 0.35, 0.0, 0.0F, variant, HumveeLivery.values()[0]);
            if (h == null) {
               throw new IllegalStateException("Cannot spawn " + variant);
            }

            h.fuelTank().set(h.fuelTank().capacity());
            if (!h.mount(p, variant.gunnerSeat())) {
               throw new IllegalStateException("Cannot mount the gunner of " + variant);
            }

            if (!h.mount(driver, 0)) {
               throw new IllegalStateException("Cannot seat the driver of " + variant);
            }

            spawned = h;
         } else {
            TrackedSpec spec = tracked(name);
            if (spec == null) {
               throw new IllegalArgumentException("Aim case " + name);
            }

            Bmp2Entity b = Bmp2Entity.spawn(world, 0.0, ground + 0.05, 0.0, 0.0F, spec);
            if (b == null) {
               throw new IllegalStateException("Cannot spawn " + spec.modelId());
            }

            b.fuelTank().set(b.fuelTank().capacity());
            if (!b.mount(p, gunnerSeat(spec))) {
               throw new IllegalStateException("Cannot mount the gunner of " + spec.modelId());
            }

            if (!b.mount(driver, 0)) {
               throw new IllegalStateException("Cannot seat the driver of " + spec.modelId());
            }

            if (name.equals("nsvt")) {
               b.toggleSeatHatch(p);
            }

            spawned = b;
         }

         p.setYRot(0.0F);
         p.setXRot(0.0F);
         vehicleId = spawned.getUUID();
      }, server);
   }

   private static void captureImpacts() {
      Consumer<WeaponNetwork.Effects> wheeled = WeaponNetwork.effectsReceiver;
      Consumer<WeaponNetwork.Effects> tracked = TrackedNetwork.effectsReceiver;
      WeaponNetwork.effectsReceiver = p -> {
         landed(p.effect());
         wheeled.accept(p);
      };
      TrackedNetwork.effectsReceiver = p -> {
         landed(p.effect());
         tracked.accept(p);
      };
   }

   private static void landed(MountedWeapons.Effect e) {
      if (running && profile().equals("fire") && e.impact() && e.hit() != null && e.vehicle().equals(vehicleId)) {
         LANDED.add(new double[]{(System.nanoTime() - profileNanos) / 1.0E9, e.hit().x(), e.hit().y(), e.hit().z()});
      }
   }

   private static void startCombination() {
      Minecraft mc = mc();
      mc.options.sensitivity().set(sensitivity());
      mc.options.framerateLimit().set(FPS[fpsIndex]);
      recenter();
   }

   private static void nextCombination() {
      fpsIndex++;
      if (fpsIndex >= FPS.length) {
         fpsIndex = 0;
         sensIndex++;
      }

      if (sensIndex >= SENSITIVITIES.length) {
         sensIndex = 0;
         caseIndex++;
         if (caseIndex >= CASES.size()) {
            finish("PASS", mc());
         } else {
            spawnCase();
            next(3);
         }
      } else {
         startCombination();
         next(4);
      }
   }

   private static void recenter() {
      Minecraft mc = mc();
      Entity v = vehicle();
      if (v != null) {
         float hull = (float)hullYaw(v, 1.0F);
         mc.player.setYRot(hull);
         mc.player.yRotO = hull;
         mc.player.setXRot(0.0F);
         mc.player.xRotO = 0.0F;
      }
   }

   private static void beginProfile() {
      remainderY = 0.0;
      remainderX = 0.0;
      injectedPitch = 0.0;
      injectedYaw = 0.0;
      SAMPLES.clear();
      LANDED.clear();
      predictedZ = Double.NaN;
      predictedY = Double.NaN;
      predictedX = Double.NaN;
      previousHullYaw = Double.NaN;
      previousGunYaw = Double.NaN;
      previousCamYaw = Double.NaN;
      Vector3f look = mc().gameRenderer.getMainCamera().getLookVector();
      double[] cam = yawPitch(new Vec3(look.x(), look.y(), look.z()));
      startYaw = cam[0];
      startPitch = cam[1];
      profileNanos = System.nanoTime();
      lastFrameNanos = 0L;
      running = true;
   }

   private static void evaluate() throws IOException {
      String key = String.format(Locale.ROOT, "%s %s sens=%.2f fps=%d %s", LABEL, caseName(), sensitivity(), FPS[fpsIndex], profile());

      for (double[] s : SAMPLES) {
         FRAMES.add(
            String.format(
               Locale.ROOT,
               "%s,%.2f,%d,%s,%.4f,%.5f,%.4f,%.4f,%.4f,%.4f,%.4f,%.4f,%.4f,%.4f,%.4f,%.4f,%.4f,%.4f,%.1f",
               caseName(),
               sensitivity(),
               FPS[fpsIndex],
               profile(),
               s[0],
               s[1],
               s[2],
               s[3],
               s[4],
               s[5],
               s[6],
               s[7],
               s[8],
               s[9],
               s[10],
               s[11],
               s[12],
               s[13],
               s[14]
            )
         );
      }

      if (SAMPLES.size() < 10) {
         METRICS.add(key + " too few frames " + SAMPLES.size());
      } else {
         double fps = 0.0;
         int n = 0;

         for (double[] s : SAMPLES) {
            if (s[1] > 0.0) {
               fps += s[1];
               n++;
            }
         }

         fps = n / Math.max(1.0E-9, fps);
         double costSum = 0.0;
         int costCount = 0;
         double costMax = 0.0;

         for (double[] sx : SAMPLES) {
            if (!Double.isNaN(sx[14])) {
               costSum += sx[14];
               costCount++;
               costMax = Math.max(costMax, sx[14]);
            }
         }

         StringBuilder line = new StringBuilder(key)
            .append(
               String.format(
                  Locale.ROOT,
                  " frames=%d measuredFps=%.0f aimCost=%.0f/%.0fus",
                  SAMPLES.size(),
                  fps,
                  costCount > 0 ? costSum / costCount : Double.NaN,
                  costMax
               )
            );
         String var38 = profile();
         switch (var38) {
            case "micro": {
               double[] last = SAMPLES.get(SAMPLES.size() - 1);
               double expected = last[2] - startYaw;
               double actual = last[4] - SAMPLES.get(0)[4];
               line.append(
                  String.format(
                     Locale.ROOT, " pixels=10 expected=%.3f camera=%.3f ratio=%.2f gun=%.3f", expected, actual, actual / expected, last[6] - SAMPLES.get(0)[6]
                  )
               );
               break;
            }
            case "yaw":
            case "pitch":
               step(line, profile().equals("yaw") ? 4 : 5, profile().equals("yaw") ? 2 : 3, profile().equals("yaw") ? 6 : 7, 0.05);
               markSettle(line, 0.05);
               break;
            case "sweep":
               double lag = 0.0;
               double count = 0.0;
               double jitter = 0.0;
               double jn = 0.0;
               double speed = 40.0;

               for (int i = 1; i < SAMPLES.size(); i++) {
                  double[] sxx = SAMPLES.get(i);
                  double[] r = SAMPLES.get(i - 1);
                  if (sxx[0] > 1.0 && sxx[0] < 1.5) {
                     lag += sxx[2] - sxx[4];
                     count++;
                  }

                  if (sxx[0] > 0.6 && sxx[0] < 1.45 && sxx[1] > 0.0) {
                     double v = (sxx[4] - r[4]) / sxx[1];
                     jitter += (v - speed) * (v - speed);
                     jn++;
                  }
               }

               double atStop = value(1.5, 4);
               double end = SAMPLES.get(SAMPLES.size() - 1)[4];
               double intended = SAMPLES.get(SAMPLES.size() - 1)[2];
               double gunLag = 0.0;
               double gc = 0.0;

               for (double[] sxxx : SAMPLES) {
                  if (sxxx[0] > 1.0 && sxxx[0] < 1.5 && !Double.isNaN(sxxx[6])) {
                     gunLag += sxxx[2] - sxxx[6];
                     gc++;
                  }
               }

               line.append(
                  String.format(
                     Locale.ROOT,
                     " cameraLag=%.2fdeg(%.0fms) postStopTravel=%.2fdeg finalError=%.2fdeg speedJitterRms=%.1fdeg/s gunLag=%.2fdeg finalGunError=%.2fdeg",
                     lag / count,
                     lag / count / speed * 1000.0,
                     end - atStop,
                     end - intended,
                     Math.sqrt(jitter / Math.max(1.0, jn)),
                     gc > 0.0 ? gunLag / gc : Double.NaN,
                     intended - SAMPLES.get(SAMPLES.size() - 1)[6]
                  )
               );
               break;
            case "sine":
               double maxI = -1.0E9;
               double minI = 1.0E9;
               double maxC = -1.0E9;
               double minC = 1.0E9;
               double tI = 0.0;
               double tC = 0.0;

               for (double[] sxxxxxx : SAMPLES) {
                  if (sxxxxxx[0] > 2.0 && sxxxxxx[0] < 4.0) {
                     double i = sxxxxxx[2] - startYaw;
                     double c = sxxxxxx[4] - SAMPLES.get(0)[4];
                     if (i > maxI) {
                        maxI = i;
                        tI = sxxxxxx[0];
                     }

                     if (c > maxC) {
                        maxC = c;
                        tC = sxxxxxx[0];
                     }

                     minI = Math.min(minI, i);
                     minC = Math.min(minC, c);
                  }
               }

               double maxG = -1.0E9;
               double minG = 1.0E9;
               double tG = 0.0;

               for (double[] sxxxxxxx : SAMPLES) {
                  if (sxxxxxxx[0] > 2.0 && sxxxxxxx[0] < 4.0 && !Double.isNaN(sxxxxxxx[6])) {
                     double gg = sxxxxxxx[6] - SAMPLES.get(0)[6];
                     if (gg > maxG) {
                        maxG = gg;
                        tG = sxxxxxxx[0];
                     }

                     minG = Math.min(minG, gg);
                  }
               }

               line.append(
                  String.format(
                     Locale.ROOT,
                     " cameraAmplitude=%.2f cameraPhaseLag=%.0fms gunAmplitude=%.2f gunPhaseLag=%.0fms",
                     (maxC - minC) / (maxI - minI),
                     (tC - tI) * 1000.0,
                     (maxG - minG) / (maxI - minI),
                     (tG - tI) * 1000.0
                  )
               );
               break;
            case "hull": {
               double[] first = SAMPLES.get(0);
               double[] last = SAMPLES.get(SAMPLES.size() - 1);
               double maxGunError = 0.0;

               for (double[] sxxxx : SAMPLES) {
                  if (!Double.isNaN(sxxxx[6]) && sxxxx[0] > 1.0) {
                     maxGunError = Math.max(maxGunError, Math.abs(Mth.wrapDegrees(sxxxx[6] - sxxxx[4])));
                  }
               }

               double gapMax = 0.0;
               double gapSum = 0.0;
               int gapCount = 0;

               for (double[] sxxxxx : SAMPLES) {
                  if (sxxxxx[0] > 1.0 && !Double.isNaN(sxxxxx[13])) {
                     gapMax = Math.max(gapMax, sxxxxx[13]);
                     gapSum += sxxxxx[13];
                     gapCount++;
                  }
               }

               line.append(
                  String.format(
                     Locale.ROOT,
                     " hullTurn=%.1fdeg cameraDrift=%.2fdeg cameraPitchDrift=%.2fdeg gunVsCameraMax=%.2fdeg gunDriftFromStart=%.2fdeg markGapMean=%.2fdeg markGapMax=%.2fdeg",
                     last[8] - first[8],
                     last[4] - first[4],
                     last[5] - first[5],
                     maxGunError,
                     last[6] - first[6],
                     gapCount > 0 ? gapSum / gapCount : Double.NaN,
                     gapMax
                  )
               );
               break;
            }
            case "fire":
               double[] camera = SAMPLES.get(SAMPLES.size() - 1);
               if (!LANDED.isEmpty() && Double.isFinite(predictedX)) {
                  double sum = 0.0;
                  double worst = 0.0;
                  int landedCount = 0;

                  for (double[] l : LANDED) {
                     double dx = Math.sqrt(
                        (l[1] - predictedX) * (l[1] - predictedX) + (l[2] - predictedY) * (l[2] - predictedY) + (l[3] - predictedZ) * (l[3] - predictedZ)
                     );
                     sum += dx;
                     worst = Math.max(worst, dx);
                     landedCount++;
                  }

                  double range = Math.sqrt(
                     (predictedX - camera[10]) * (predictedX - camera[10])
                        + (predictedY - camera[11]) * (predictedY - camera[11])
                        + (predictedZ - camera[12]) * (predictedZ - camera[12])
                  );
                  line.append(
                     String.format(
                        Locale.ROOT,
                        " impacts=%d range=%.1fm sightToImpactMean=%.2fm (%.2fdeg) worst=%.2fm",
                        landedCount,
                        range,
                        sum / landedCount,
                        Math.toDegrees(Math.atan2(sum / landedCount, range)),
                        worst
                     )
                  );
               } else {
                  line.append(" no impact seen (predicted " + predictedX + ")");
               }
               break;
            case "limit":
               double minPitch = 1.0E9;
               double maxPitch = -1.0E9;
               int reversals = 0;
               double prev = Double.NaN;
               double prevDelta = 0.0;

               for (double[] sxxxxxx : SAMPLES) {
                  if (sxxxxxx[0] > 0.2 && sxxxxxx[0] < 1.2) {
                     maxPitch = Math.max(maxPitch, sxxxxxx[5]);
                     if (!Double.isNaN(prev)) {
                        double d = sxxxxxx[5] - prev;
                        if (Math.abs(d) > 0.05 && prevDelta != 0.0 && Math.signum(d) != Math.signum(prevDelta)) {
                           reversals++;
                        }

                        if (Math.abs(d) > 0.05) {
                           prevDelta = d;
                        }
                     }

                     prev = sxxxxxx[5];
                  }

                  minPitch = Math.min(minPitch, sxxxxxx[5]);
               }

               double settled = value(1.15, 5);
               double after = SAMPLES.get(SAMPLES.size() - 1)[5];
               line.append(
                  String.format(
                     Locale.ROOT,
                     " deepestCameraPitch=%.2f heldPitch=%.2f reversalsAtStop=%d afterBackUp=%.2f (asked: down 25 then up 25; start %.2f)",
                     maxPitch,
                     settled,
                     reversals,
                     after,
                     startPitch
                  )
               );
         }

         METRICS.add(line.toString());
         System.out.println("IVF AIM " + line);
      }
   }

   private static void step(StringBuilder line, int camera, int intended, int gun, double rampEnd) {
      double[] first = SAMPLES.get(0);
      double[] last = SAMPLES.get(SAMPLES.size() - 1);
      double asked = last[intended] - first[intended];
      double sign = Math.signum(asked);
      double c0 = first[camera];
      double g0 = first[gun];
      double t50 = Double.NaN;
      double t90 = Double.NaN;
      double g90 = Double.NaN;
      double over = 0.0;
      double gOver = 0.0;

      for (double[] s : SAMPLES) {
         double moved = (s[camera] - c0) * sign;
         if (Double.isNaN(t50) && moved >= 0.5 * Math.abs(asked)) {
            t50 = s[0] - rampEnd;
         }

         if (Double.isNaN(t90) && moved >= 0.9 * Math.abs(asked)) {
            t90 = s[0] - rampEnd;
         }

         over = Math.max(over, moved - Math.abs(asked));
         if (!Double.isNaN(s[gun])) {
            double gm = (s[gun] - g0) * sign;
            if (Double.isNaN(g90) && gm >= 0.9 * Math.abs(asked)) {
               g90 = s[0] - rampEnd;
            }

            gOver = Math.max(gOver, gm - Math.abs(asked));
         }
      }

      line.append(
         String.format(
            Locale.ROOT,
            " asked=%.2f camera(t50=%.0fms t90=%.0fms overshoot=%.2f final=%.2f) gun(t90=%.0fms overshoot=%.2f final=%.2f)",
            asked,
            t50 * 1000.0,
            t90 * 1000.0,
            over,
            last[camera] - c0,
            g90 * 1000.0,
            gOver,
            last[gun] - g0
         )
      );
   }

   private static void markSettle(StringBuilder line, double rampEnd) {
      double settled = Double.NaN;
      double end = Double.NaN;
      double peak = 0.0;

      for (double[] s : SAMPLES) {
         if (!Double.isNaN(s[13])) {
            peak = Math.max(peak, s[13]);
            end = s[13];
            if (s[0] > rampEnd && s[13] < 0.5) {
               if (Double.isNaN(settled)) {
                  settled = s[0] - rampEnd;
               }
            } else if (s[0] > rampEnd) {
               settled = Double.NaN;
            }
         }
      }

      line.append(String.format(Locale.ROOT, " marks(peakGap=%.2fdeg within0.5deg=%.0fms endGap=%.2fdeg)", peak, settled * 1000.0, end));
   }

   private static double value(double t, int column) {
      double best = Double.NaN;
      double bestDistance = 1.0E9;

      for (double[] s : SAMPLES) {
         if (Math.abs(s[0] - t) < bestDistance) {
            bestDistance = Math.abs(s[0] - t);
            best = s[column];
         }
      }

      return best;
   }

   private static void finish(String result, Minecraft mc) {
      if (!finished) {
         finished = true;
         running = false;

         try {
            Files.createDirectories(output());
            Files.write(output().resolve(LABEL + "-metrics.txt"), METRICS);
            Files.write(output().resolve(LABEL + "-frames.csv"), FRAMES);
            Files.writeString(output().resolve(LABEL + "-result.txt"), result + "\n");
         } catch (IOException var3) {
            throw new UncheckedIOException(var3);
         }

         System.out.println("IVF AIM ACCEPTANCE " + result);
         mc.stop();
      }
   }
}
