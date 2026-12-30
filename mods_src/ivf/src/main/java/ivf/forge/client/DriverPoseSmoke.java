package ivf.forge.client;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.InputConstants.Type;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.HumveeCabinPose;
import ivf.humvee.HumveeCabinVisual;
import ivf.humvee.HumveeLivery;
import ivf.humvee.HumveeRig;
import ivf.humvee.HumveeVariant;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import ivf.render.scene.RenderAssembly;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import net.minecraft.Util;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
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
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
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
public final class DriverPoseSmoke {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.driverPoseSmoke");
   private static int ticks;
   private static int stage;
   private static int since;
   private static int ground;
   private static int remoteId;
   private static int frame;
   private static boolean done;
   private static UUID vehicle;
   private static UUID remoteUuid;
   private static CompletableFuture<Void> action;
   private static RemotePlayer remote;
   private static int onFootHands;
   private static int passengerSeat = 1;
   private static int passengerItemHands;
   private static boolean shifted;
   private static boolean observerShifted;
   private static final ExecutorService WRITER = Executors.newSingleThreadExecutor(r -> {
      Thread t = new Thread(r, "IVF driver frames");
      t.setDaemon(true);
      return t;
   });
   private static final List<Future<?>> WRITES = new ArrayList<>();
   private static final Semaphore SLOTS = new Semaphore(8);
   private static long lastFrame;
   private static int leverFrames;
   private static double gearTravel;
   private static double transferTravel;
   private static double leverError;
   private static boolean rangeWasLow;

   private DriverPoseSmoke() {
   }

   private static Path output() {
      return Path.of(System.getProperty("ivf.driverPoseReport"));
   }

   private static HumveeEntity live() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null) {
         return null;
      } else {
         for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof HumveeEntity h && h.getUUID().equals(vehicle)) {
               return h;
            }
         }

         return null;
      }
   }

   private static void next(int value) {
      stage = value;
      since = ticks;
      System.out.println("IVF DRIVER stage=" + value);
   }

   private static void server(Consumer<MinecraftServer> job) {
      IntegratedServer s = Minecraft.getInstance().getSingleplayerServer();
      action = CompletableFuture.runAsync(() -> job.accept(s), s);
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void tick(ClientTickEvent event) {
      if (ENABLED && !done && event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         ticks++;

         try {
            if (action != null && action.isCompletedExceptionally()) {
               action.join();
            }

            if (ticks > 1600 || stage > 0 && ticks - since > 300) {
               throw new IllegalStateException("Driver acceptance timeout stage=" + stage);
            }

            if (stage == 0 && mc.getOverlay() == null && IvfClientEvents.shader() != null) {
               Files.createDirectories(output().resolve("frames"));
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
                  "IVF driver pose acceptance", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
               );
               mc.createWorldOpenFlows()
                  .createFreshLevel(
                     "ivf-driver-pose-" + System.currentTimeMillis(),
                     settings,
                     new WorldOptions(100L, false, false),
                     r -> ((WorldPreset)r.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT)).createWorldDimensions()
                  );
               next(1);
            } else if (stage == 1 && mc.player != null && mc.hasSingleplayerServer()) {
               UUID uuid = mc.player.getUUID();
               server(s -> {
                  ServerLevel level = s.overworld();

                  for (int x = -2; x <= 2; x++) {
                     for (int z = -2; z <= 4; z++) {
                        level.getChunk(x, z);
                     }
                  }

                  ground = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 0, 8);
                  level.setDayTime(6000L);
                  HumveeEntity h = HumveeEntity.spawn(level, 0.0, ground + 0.036283750000000003 + 0.02, 8.0, 0.0F, HumveeVariant.M1114_M2, HumveeLivery.SAND);
                  if (h == null) {
                     throw new IllegalStateException("driver spawn");
                  } else {
                     vehicle = h.getUUID();
                     ServerPlayer p = s.getPlayerList().getPlayer(uuid);
                     p.teleportTo(level, 0.0, ground + 2, 8.0, 0.0F, 0.0F);
                     p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                     p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                     p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
                     if (!h.mount(p, 0)) {
                        throw new IllegalStateException("driver mount");
                     } else {
                        h.rig().engine().start();
                     }
                  }
               });
               next(2);
            } else if (stage == 2 && action.isDone() && mc.player.getVehicle() == live() && live().poseBuffer.ready() && ticks - since > 45) {
               if (live().telemetry != null && live().telemetry.parking()) {
                  KeyMapping.click(Type.KEYSYM.getOrCreate(32));
               }

               mc.player.setYRot(live().getYRot());
               mc.player.setYHeadRot(mc.player.getYRot());
               mc.player.setXRot(40.0F);
               next(21);
            } else if (stage == 21 && ticks - since > 12) {
               capture("driver-hands", mc);
               mc.player.setXRot(55.0F);
               mc.options.keyUp.setDown(true);
               next(22);
            } else if (stage == 22) {
               HumveeCabinPose.State shift = DriverPoseClient.gearState(live());
               if (!shifted && shift.lever() == HumveeCabinPose.Lever.GEAR && Math.abs(shift.stroke()) > 0.75) {
                  capture("driver-shift-lever", mc);
                  shifted = true;
               }

               if (shifted && live().telemetry != null && live().telemetry.gear() > 1) {
                  mc.options.keyUp.setDown(false);
                  mc.options.keyDown.setDown(true);
                  next(23);
               }
            } else if (stage == 23 && live().telemetry != null && Math.abs(live().telemetry.speed()) < 0.6) {
               mc.options.keyDown.setDown(false);
               mc.player.setXRot(40.0F);
               mc.options.keyLeft.setDown(true);
               next(3);
            } else if (stage == 3 && ticks - since > 30) {
               capture("driver-left-lock", mc);
               System.out.println("IVF DRIVER steering " + DriverPoseClient.diagnostics());
               server(s -> {
                  HumveeEntity h = (HumveeEntity)s.overworld().getEntity(vehicle);
                  System.out.println("IVF DRIVER server input=" + h.rig().input());
               });
               mc.options.keyLeft.setDown(false);
               mc.options.keyRight.setDown(true);
               next(4);
            } else if (stage == 4 && ticks - since > 55) {
               capture("driver-right-lock", mc);
               mc.options.keyRight.setDown(false);
               mc.player.setXRot(75.0F);
               next(5);
            } else if (stage == 5 && ticks - since > 15) {
               capture("driver-legs", mc);
               mc.player.setXRot(15.0F);
               mc.player.setYRot(live().getYRot() + 70.0F);
               mc.player.setYHeadRot(mc.player.getYRot());
               mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
               next(6);
            } else if (stage == 6 && ticks - since > 20) {
               capture("driver-third-person-look", mc);
               UUID uuid = mc.player.getUUID();
               String otherSkin = mc.player.getModelName().equals("slim") ? "default" : "slim";
               server(
                  s -> {
                     HumveeEntity h = (HumveeEntity)s.overworld().getEntity(vehicle);
                     ServerPlayer p = s.getPlayerList().getPlayer(uuid);
                     p.stopRiding();

                     for (HumveeRig.Door d : h.rig().doors()) {
                        if (d.spec().mesh().matches("hatch[1-4]")) {
                           h.rig().setDoor(d.spec().mesh(), true);
                        }
                     }

                     int seed = 0;

                     UUID skin;
                     do {
                        skin = new UUID(1167L, ++seed);
                     } while (!DefaultPlayerSkin.getSkinModelName(skin).equals(otherSkin));

                     remoteUuid = skin;
                     FakePlayer fake = FakePlayerFactory.get(s.overworld(), new GameProfile(skin, "IVFDriver"));
                     remoteId = fake.getId();
                     if (!h.mount(fake, 0)) {
                        throw new IllegalStateException("observer driver mount");
                     } else {
                        BodyState root = VehicleWorld.get(h.level()).root(h);
                        Vec3 position = root.worldPoint(new Vec3(3.2, 0.4, 0.5));
                        Vec3 target = root.worldPoint(h.seatAnchor(0).add(new Vec3(0.0, 0.4, 0.0)));
                        Vec3 delta = target.subtract(position.add(new Vec3(0.0, p.getEyeHeight(), 0.0)));
                        p.teleportTo(
                           s.overworld(),
                           position.x(),
                           position.y(),
                           position.z(),
                           (float)(-Math.toDegrees(Math.atan2(delta.x(), delta.z()))),
                           (float)(-Math.toDegrees(Math.atan2(delta.y(), Math.hypot(delta.x(), delta.z()))))
                        );
                     }
                  }
               );
               mc.options.setCameraType(CameraType.FIRST_PERSON);
               next(7);
            } else if (stage == 7 && action.isDone() && ticks - since > 15) {
               remote = new RemotePlayer(mc.level, new GameProfile(remoteUuid, "IVFDriver"));
               mc.level.addPlayer(remoteId, remote);
               live().receiveSeats(Map.of(remoteUuid, 0));
               remote.startRiding(live(), true);
               remote.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
               remote.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
               remote.setYRot(75.0F);
               remote.setYHeadRot(75.0F);
               remote.yHeadRotO = 75.0F;
               next(8);
            } else if (stage == 8 && ticks - since > 25) {
               capture("observer-driver", mc);
               rangeWasLow = DriverPoseClient.gearState(live()).range() > 0.5;
               remote.setYRot(-75.0F);
               remote.setYHeadRot(-75.0F);
               remote.yHeadRotO = -75.0F;
               server(s -> {
                  HumveeEntity h = (HumveeEntity)s.overworld().getEntity(vehicle);
                  h.rig().input(HumveeRig.Input.parked());
                  h.rig().engine().range(!h.rig().engine().lowRange(), h.rig().speed());
               });
               next(9);
            } else if (stage == 9
               && !observerShifted
               && DriverPoseClient.gearState(live()).lever() == HumveeCabinPose.Lever.TRANSFER
               && Math.abs(DriverPoseClient.gearState(live()).range() - (rangeWasLow ? 1 : 0)) > 0.4
               && DriverPoseClient.gearReach(live()) > 0.9) {
               capture("observer-shift-lever", mc);
               observerShifted = true;
            } else if (stage == 9 && ticks - since > 30) {
               capture("observer-look-other-way", mc);
               Map<String, Long> d = DriverPoseClient.diagnostics();
               if (d.get("firstPerson") >= 60L && d.get("observer") >= 15L && d.get("arms") >= 100L && d.get("legs") >= 100L) {
                  if (d.get("yawLocks") >= 60L && d.get("maxGripErrorMm") <= 6L && d.get("headMinimumMilli") <= -400L && d.get("headMaximumMilli") >= 400L) {
                     if (d.get("maximumWheelDegrees") >= 300L && d.get("minimumWheelDegrees") <= -300L) {
                        if (d.get("wide") >= 5L && d.get("slim") >= 5L) {
                           if (!observerShifted) {
                              throw new IllegalStateException("Observer gear/range gesture was not rendered");
                           }

                           if (leverFrames >= 60 && !(gearTravel < 0.04) && !(transferTravel < 0.06) && !(leverError > 0.002)) {
                              HumveeCabinPose.State settled = DriverPoseClient.gearState(live());
                              if (!(Math.abs(settled.range() - (rangeWasLow ? 0 : 1)) > 0.001) && settled.reach() == 0.0) {
                                 capture("observer-range-settled", mc);
                                 UUID uuid = mc.player.getUUID();
                                 server(s -> {
                                    HumveeEntity h = (HumveeEntity)s.overworld().getEntity(vehicle);
                                    if (!h.mount(s.getPlayerList().getPlayer(uuid), 1)) {
                                       throw new IllegalStateException("Passenger seat");
                                    }
                                 });
                                 next(10);
                                 return;
                              }

                              throw new IllegalStateException("Transfer selector did not stay in its selected range: " + settled);
                           }

                           throw new IllegalStateException("Actual lever meshes failed: " + leverDiagnostics());
                        }

                        throw new IllegalStateException("Both skin widths not rendered: " + d);
                     }

                     throw new IllegalStateException("Actual rim did not traverse both directions: " + d);
                  }

                  throw new IllegalStateException("Driver torso/grip/head invariants failed: " + d);
               }

               throw new IllegalStateException("Native body/observer/skin/armor passes not exercised: " + d);
            } else if (stage == 10 && action.isDone() && mc.player.getVehicle() == live() && live().seat(mc.player) == 1 && ticks - since > 10) {
               mc.player.setXRot(75.0F);
               next(11);
            } else if (stage == 11 && ticks - since > 15) {
               capture("passenger-" + passengerSeat + "-first", mc);
               mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
               mc.player.setXRot(15.0F);
               next(30);
            } else if (stage == 30 && ticks - since > 15) {
               capture("passenger-" + passengerSeat + "-third", mc);
               UUID uuid = mc.player.getUUID();
               if (passengerSeat < 3) {
                  passengerSeat++;
                  server(s -> {
                     HumveeEntity h = (HumveeEntity)s.overworld().getEntity(vehicle);
                     ServerPlayer p = s.getPlayerList().getPlayer(uuid);
                     p.stopRiding();
                     if (!h.mount(p, passengerSeat)) {
                        throw new IllegalStateException("Rear passenger seat " + passengerSeat);
                     }
                  });
                  next(31);
               } else {
                  server(s -> s.getPlayerList().getPlayer(uuid).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK)));
                  mc.options.hideGui = false;
                  mc.options.setCameraType(CameraType.FIRST_PERSON);
                  mc.player.setXRot(45.0F);
                  next(32);
               }
            } else if (stage == 31 && action.isDone() && live().seat(mc.player) == passengerSeat && ticks - since > 10) {
               mc.options.setCameraType(CameraType.FIRST_PERSON);
               mc.player.setXRot(70.0F);
               next(11);
            } else if (stage == 32 && action.isDone() && ticks - since > 20) {
               capture("passenger-held-item", mc);
               if (passengerItemHands < 5) {
                  throw new IllegalStateException("Passenger held-item view was suppressed");
               }

               Map<String, Long> d = DriverPoseClient.diagnostics();
               if (!shifted || d.get("shifting") < 5L || d.get("cabPassengers") < 30L || d.get("maxGripErrorMm") > 6L) {
                  throw new IllegalStateException("Cabin animation diagnostics " + d);
               }

               mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
               mc.player.setXRot(15.0F);
               next(33);
            } else if (stage == 33 && ticks - since > 15) {
               capture("passenger-held-item-third", mc);
               UUID uuid = mc.player.getUUID();
               server(s -> {
                  ServerPlayer p = s.getPlayerList().getPlayer(uuid);
                  p.stopRiding();
                  p.teleportTo(s.overworld(), 5.0, ground, 10.0, 0.0F, 0.0F);
               });
               mc.player.setXRot(0.0F);
               mc.options.hideGui = false;
               next(12);
               mc.options.setCameraType(CameraType.FIRST_PERSON);
            } else if (stage == 12 && action.isDone() && ticks - since > 20) {
               if (onFootHands < 5) {
                  throw new IllegalStateException("Vanilla hands did not return after dismount");
               }

               finish(
                  "PASS: actual independent gear and transfer lever draws, persistent range, lever hand contact, real acceleration and gear change, native first/third-person, steering both locks, standard/slim skins and armor, observer driver, all three passenger seats, passenger held item, default hands after dismount; "
                     + leverDiagnostics()
                     + " diagnostics="
                     + DriverPoseClient.diagnostics()
                     + " frames="
                     + frame
                     + " onFootHands="
                     + onFootHands,
                  mc
               );
            }
         } catch (Throwable var5) {
            var5.printStackTrace();
            finish("FAIL: " + var5 + " stage=" + stage, mc);
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST,
      receiveCanceled = true
   )
   public static void hand(RenderHandEvent event) {
      if (ENABLED && !done && !event.isCanceled()) {
         if (stage == 12 && Minecraft.getInstance().player != null && !Minecraft.getInstance().player.isPassenger()) {
            onFootHands++;
         }

         if (stage == 32) {
            passengerItemHands++;
         }
      }
   }

   @SubscribeEvent
   public static void record(RenderTickEvent event) {
      if (ENABLED && !done && event.phase == Phase.END) {
         try {
            checkLevers();
         } catch (Throwable var5) {
            var5.printStackTrace();
            finish("FAIL: " + var5 + " stage=" + stage, Minecraft.getInstance());
            return;
         }

         if (stage >= 3 && stage <= 4 || stage == 22 || stage == 9) {
            long now = Util.getNanos();
            if (now - lastFrame >= 30000000L && SLOTS.tryAcquire()) {
               lastFrame = now;
               NativeImage image = Screenshot.takeScreenshot(Minecraft.getInstance().getMainRenderTarget());
               Path path = output().resolve(String.format(Locale.ROOT, "frames/frame-%05d.png", frame++));
               WRITES.add(WRITER.submit(() -> {
                  try {
                     NativeImage e = image;

                     try {
                        image.writeToFile(path);
                     } catch (Throwable var11) {
                        if (image != null) {
                           try {
                              e.close();
                           } catch (Throwable var10) {
                              var11.addSuppressed(var10);
                           }
                        }

                        throw var11;
                     }

                     if (image != null) {
                        image.close();
                     }
                  } catch (Exception var12) {
                     throw new RuntimeException(var12);
                  } finally {
                     SLOTS.release();
                  }
               }));
            }
         }
      }
   }

   private static void checkLevers() {
      if (stage >= 21 || stage == 3 || stage == 4 || stage == 8 || stage == 9) {
         HumveeEntity h = live();
         if (h != null && h.poseBuffer.ready()) {
            Minecraft mc = Minecraft.getInstance();
            RenderAssembly.Frame rendered = VehicleWorld.get(h.level()).rendered(h, mc.getFrameTime());
            BodyState root = rendered.snapshot().bodies().get(h.rig().car().chassis().id());
            int found = 0;

            for (RenderAssembly.Draw draw : HumveeClient.assembly(h).drawsForRendering(rendered, Vec3.ZERO)) {
               RenderAssembly.Binding binding = draw.binding();
               HumveeCabinPose.Lever lever = HumveeCabinVisual.lever(binding.model().meshes().get(binding.mesh()).name());
               if (lever != null) {
                  if (binding.animation() == null) {
                     throw new IllegalStateException("Static selector binding: " + lever);
                  }

                  Vec3 grip = lever == HumveeCabinPose.Lever.GEAR ? HumveeCabinPose.LEVER_GRIP : HumveeCabinPose.TRANSFER_GRIP;
                  Vec3 actual = draw.point(grip.multiply(1.0));
                  Vec3 expected = root.worldPoint(HumveeCabinPose.leverGrip(DriverPoseClient.gearState(h), lever));
                  leverError = Math.max(leverError, actual.subtract(expected).length());
                  double travel = actual.subtract(root.worldPoint(grip)).length();
                  if (lever == HumveeCabinPose.Lever.GEAR) {
                     gearTravel = Math.max(gearTravel, travel);
                  } else {
                     transferTravel = Math.max(transferTravel, travel);
                  }

                  found++;
               }
            }

            if (found != 2) {
               throw new IllegalStateException("Actual Humvee render lost a selector: " + found);
            } else {
               leverFrames++;
            }
         }
      }
   }

   private static String leverDiagnostics() {
      return String.format(
         Locale.ROOT,
         "leverFrames=%d gearTravelMm=%.3f transferTravelMm=%.3f leverErrorMm=%.6f",
         leverFrames,
         gearTravel * 1000.0,
         transferTravel * 1000.0,
         leverError * 1000.0
      );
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

   private static void finish(String result, Minecraft mc) {
      done = true;
      mc.options.keyLeft.setDown(false);
      mc.options.keyRight.setDown(false);
      mc.options.keyUp.setDown(false);
      mc.options.keyDown.setDown(false);

      try {
         for (Future<?> f : WRITES) {
            f.get(10L, TimeUnit.SECONDS);
         }

         WRITER.shutdown();
         if (result.startsWith("FAIL")) {
            capture("failure", mc);
         }

         Files.createDirectories(output());
         Files.writeString(output().resolve("result.txt"), result + "\n");
      } catch (Exception var4) {
         throw new RuntimeException(var4);
      }

      System.out.println("IVF DRIVER " + result);
      mc.stop();
   }
}
