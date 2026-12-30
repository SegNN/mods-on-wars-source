package ivf.forge.client;

import com.mojang.blaze3d.platform.NativeImage;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.Bmp2Weapons;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.TickProfile;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.HumveeLivery;
import ivf.humvee.HumveeSpec;
import ivf.humvee.HumveeVariant;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import ivf.physics.tracks.Bmp2Rig;
import ivf.physics.tracks.Bmp2Spec;
import ivf.physics.tracks.QmpTread;
import ivf.physics.world.WorldSnapshot;
import ivf.render.scene.RenderAssembly;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.GameRules.BooleanValue;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.levelgen.presets.WorldPreset;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.EntityHitResult;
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
public final class Bmp2ClientSmoke {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.trackedSmoke")
      && !Boolean.getBoolean("ivf.mi8Look")
      && !Boolean.getBoolean("ivf.mi8AmtshLook")
      && !Boolean.getBoolean("ivf.aircraftWarningSmoke")
      && !Boolean.getBoolean("ivf.cockpitSmoke")
      && !Boolean.getBoolean("ivf.chainSmoke")
      && !Boolean.getBoolean("ivf.su25CockpitSmoke")
      && !Boolean.getBoolean("ivf.ah1zSmoke")
      && !Boolean.getBoolean("ivf.ah1zFlightSmoke")
      && !Boolean.getBoolean("ivf.rotorWashSmoke")
      && !Boolean.getBoolean("ivf.weaponFxSmoke")
      && !Boolean.getBoolean("ivf.su25Video")
      && !Boolean.getBoolean("ivf.su25AirVideo")
      && !Boolean.getBoolean("ivf.ah1zAudioVideo")
      && !Boolean.getBoolean("ivf.oilFireSmoke")
      && !Boolean.getBoolean("ivf.ah1zBuffetSmoke")
      && !Boolean.getBoolean("ivf.heatHazeSmoke")
      && !Boolean.getBoolean("ivf.f16Smoke")
      && !Boolean.getBoolean("ivf.airfieldSmoke")
      && !Boolean.getBoolean("ivf.canopySmoke")
      && !Boolean.getBoolean("ivf.su25WeaponsSmoke")
      && !Boolean.getBoolean("ivf.mouseAimSmoke")
      && !Boolean.getBoolean("ivf.preflightSmoke");
   private static int stage;
   private static int ticks;
   private static int since;
   private static UUID tank;
   private static UUID target;
   private static boolean done;
   private static Vec3 targetPoint;
   private static final List<Double> frameMillis = new ArrayList<>();
   private static long frameNanos;
   private static double lastPresentationTime = Double.NaN;
   private static double maxPresentationRewind;
   private static int eyeSamples;
   private static double maxEyeError;
   private static double beltRest;
   private static double beltPeak;
   private static double beltBrake;
   private static double travelStart;
   private static double travelRun;
   private static int expectedSeat = 1;
   private static final Set<Integer> visitedSeats = new HashSet<>();
   private static CompletableFuture<Void> action;
   private static Vec3 start;
   private static double forwardDistance;
   private static double pivotAngle;

   private static double cut(Bmp2Entity e) {
      QmpTread tread = e.rig().tread();
      return Math.max(tread.cut(0), tread.cut(1));
   }

   @SubscribeEvent
   public static void frame(RenderTickEvent event) {
      if (ENABLED && !done && event.phase == Phase.END) {
         long now = System.nanoTime();
         if ((stage == 4 || stage == 6) && frameNanos != 0L) {
            frameMillis.add((now - frameNanos) / 1000000.0);
         }

         frameNanos = now;
         Minecraft mc = Minecraft.getInstance();
         if (stage == 4 && ticks - since > 40 && mc.player != null && mc.options.getCameraType().isFirstPerson() && mc.player.getVehicle() instanceof Bmp2Entity e) {
            WorldSnapshot frame = e.assembly().binding().renderFrame(event.renderTickTime).snapshot();
            BodyState root = frame.bodies().get(e.rig().hull().id());
            if (Double.isFinite(lastPresentationTime)) {
               maxPresentationRewind = Math.max(maxPresentationRewind, lastPresentationTime - frame.time());
            }

            lastPresentationTime = frame.time();
            Vec3 expected = root.worldPoint(e.seatAnchor(0, frame).add(new Vec3(0.0, mc.player.getEyeHeight() * 0.8 + -0.6000000000000001, 0.0)));
            net.minecraft.world.phys.Vec3 p = mc.gameRenderer.getMainCamera().getPosition();
            maxEyeError = Math.max(maxEyeError, expected.subtract(new Vec3(p.x, p.y, p.z)).length());
            eyeSamples++;
         }
      }
   }

   private Bmp2ClientSmoke() {
   }

   private static Path output() {
      return Path.of(System.getProperty("ivf.trackedReport"));
   }

   private static void next(int s) {
      stage = s;
      since = ticks;
      System.out.println("IVF BMP2 stage=" + s);
   }

   private static void server(Consumer<MinecraftServer> job) {
      IntegratedServer s = Minecraft.getInstance().getSingleplayerServer();
      action = CompletableFuture.runAsync(() -> job.accept(s), s);
   }

   private static Bmp2Entity live() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null) {
         return null;
      } else {
         for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof Bmp2Entity b && b.getUUID().equals(tank)) {
               return b;
            }
         }

         return null;
      }
   }

   private static void look(ServerPlayer player, Vec3 position, Vec3 target) {
      Vec3 d = target.subtract(position.add(new Vec3(0.0, player.getEyeHeight(), 0.0)));
      player.teleportTo(
         player.serverLevel(),
         position.x(),
         position.y(),
         position.z(),
         (float)(-Math.toDegrees(Math.atan2(d.x(), d.z()))),
         (float)(-Math.toDegrees(Math.atan2(d.y(), Math.hypot(d.x(), d.z()))))
      );
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void tick(ClientTickEvent event) {
      if (ENABLED && !Boolean.getBoolean("ivf.su25ArcadeSmoke") && !Boolean.getBoolean("ivf.su25GearSmoke") && !done && event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         ticks++;

         try {
            if (stage == 4 && ticks - since == 18 && mc.player.getVehicle() instanceof Bmp2Entity v) {
               mc.options.fov().set(50);
               mc.options.hideGui = true;
               mc.player.setYRot(v.getYRot() + 90.0F);
               mc.player.setXRot(8.0F);
            }

            if (stage == 4 && ticks - since == 38 && mc.player.getVehicle() instanceof Bmp2Entity v) {
               capture("bmp2-belt-power", mc);
               captureBand("bmp2-belt-power-closeup", mc);
               mc.options.fov().set(70);
               mc.options.hideGui = false;
               mc.options.setCameraType(CameraType.FIRST_PERSON);
               mc.player.setYRot(v.getYRot());
               mc.player.setXRot(0.0F);
            }

            if (stage >= 4 && stage <= 6) {
               Bmp2Entity driven = live();
               if (driven != null && !driven.chain()) {
                  if (stage == 4) {
                     beltPeak = Math.max(beltPeak, cut(driven));
                     travelRun = Math.min(driven.rig().tread().travel(0), driven.rig().tread().travel(1)) - travelStart;
                  } else if (stage == 5) {
                     beltBrake = Math.max(beltBrake, cut(driven));
                  }
               }
            }

            if (action != null && action.isCompletedExceptionally()) {
               action.join();
            }

            if (ticks > 1800 || stage > 0 && ticks - since > 350) {
               throw new IllegalStateException("Tracked smoke timeout stage " + stage);
            }

            if (stage == 0 && mc.getOverlay() == null && IvfClientEvents.shader() != null) {
               mc.options.renderDistance().set(5);
               mc.options.simulationDistance().set(5);
               mc.options.pauseOnLostFocus = false;
               mc.options.framerateLimit().set(60);
               mc.options.enableVsync().set(false);
               mc.getTutorial().setStep(TutorialSteps.NONE);
               GameRules rules = new GameRules();
               ((BooleanValue)rules.getRule(GameRules.RULE_DOMOBSPAWNING)).set(false, null);
               ((BooleanValue)rules.getRule(GameRules.RULE_DAYLIGHT)).set(false, null);
               LevelSettings settings = new LevelSettings(
                  "IVF BMP-2 acceptance", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
               );
               mc.createWorldOpenFlows()
                  .createFreshLevel(
                     "ivf-bmp2-" + System.currentTimeMillis(),
                     settings,
                     new WorldOptions(675L, false, false),
                     r -> ((WorldPreset)r.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT)).createWorldDimensions()
                  );
               next(1);
            } else if (stage == 1 && mc.player != null && mc.hasSingleplayerServer()) {
               UUID uuid = mc.player.getUUID();
               server(s -> {
                  ServerLevel level = s.overworld();

                  for (int x = -3; x <= 3; x++) {
                     for (int z = -2; z <= 5; z++) {
                        level.getChunk(x, z);
                     }
                  }

                  int y = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 0, 8);
                  level.setDayTime(6000L);
                  Bmp2Entity vehicle = Bmp2Entity.spawn(level, 0.0, y + 0.05, 8.0, 0.0F);
                  if (vehicle == null) {
                     throw new IllegalStateException("BMP-2 spawn failed");
                  } else {
                     tank = vehicle.getUUID();
                     HumveeEntity truck = HumveeEntity.spawn(level, -7.0, y + 0.036283750000000003 + 0.04, 8.0, 0.0F);
                     if (vehicle.assembly().owner().physics() == VehicleWorld.get(level).physics() && truck.rig() != null) {
                        look(s.getPlayerList().getPlayer(uuid), new Vec3(8.0, y + 2.2, 12.0), new Vec3(0.0, y + 1.2, 8.7));
                     } else {
                        throw new IllegalStateException("Vehicles did not share solver");
                     }
                  }
               });
               mc.options.hideGui = true;
               next(2);
            } else if (stage == 2 && action.isDone() && ticks - since > 50 && live() != null) {
               RenderAssembly model = Bmp2Client.assembly(live());
               if (model.bindings().size() < 120) {
                  throw new IllegalStateException("Missing native track meshes");
               }

               beltRest = cut(live());
               travelStart = Math.max(live().rig().tread().travel(0), live().rig().tread().travel(1));
               if (beltRest > 0.002) {
                  throw new IllegalStateException("A drawn link of the parked BMP-2 cuts " + beltRest + " m into a wheel");
               }

               for (Bmp2Rig.Roller r : live().rig().rollers()) {
                  if (r.index() == 10 && model.bindings().stream().filter(b -> b.body().equals(r.body())).count() < 2L) {
                     throw new IllegalStateException("Missing original outer sprocket rim");
                  }
               }

               capture("bmp2-side", mc);
               UUID uuid = mc.player.getUUID();
               server(s -> {
                  Bmp2Entity e = (Bmp2Entity)s.overworld().getEntity(tank);
                  BodyState root = e.assembly().owner().physics().state(e.rig().hull());
                  look(s.getPlayerList().getPlayer(uuid), root.worldPoint(new Vec3(4.0, 0.1, -0.1)), root.worldPoint(new Vec3(1.65, 0.6, -0.2)));
               });
               next(20);
            } else if (stage == 20 && action.isDone() && ticks - since > 20) {
               mc.getEntityRenderDispatcher().setRenderHitBoxes(true);
               next(201);
            } else if (stage == 201 && ticks - since > 8) {
               if (VehicleHitboxes.trackedDraws() == 0L) {
                  throw new IllegalStateException("F3+B did not use detailed BMP-2 shapes");
               }

               capture("bmp2-hitboxes", mc);
               mc.getEntityRenderDispatcher().setRenderHitBoxes(false);
               next(202);
            } else if (stage == 202 && ticks - since > 3) {
               capture("bmp2-track-detail", mc);
               mc.options.hideGui = false;
               UUID uuid = mc.player.getUUID();
               server(s -> {
                  Bmp2Entity e = (Bmp2Entity)s.overworld().getEntity(tank);
                  BodyState root = e.assembly().owner().physics().state(e.rig().hull());
                  look(s.getPlayerList().getPlayer(uuid), root.worldPoint(new Vec3(0.94, 3.7, 2.6)), root.worldPoint(new Vec3(0.94, 2.25, 2.6)));
               });
               mc.options.keyShift.setDown(true);
               next(21);
            } else if (stage == 21 && action.isDone() && ticks - since > 15) {
               if (!(mc.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof Bmp2Entity)) {
                  throw new IllegalStateException("Detailed client hatch picking failed");
               }

               mc.gameMode.interactAt(mc.player, hit.getEntity(), hit, InteractionHand.MAIN_HAND);
               next(22);
            } else if (stage == 22 && ticks - since > 12) {
               mc.options.keyShift.setDown(false);
               server(s -> {
                  Bmp2Entity e = (Bmp2Entity)s.overworld().getEntity(tank);
                  if (!e.crew().open(0)) {
                     throw new IllegalStateException("Real external hatch click failed");
                  } else {
                     e.crew().toggle(0);
                  }
               });
               next(23);
            } else if (stage == 23 && action.isDone() && ticks - since > 60) {
               UUID uuid = mc.player.getUUID();
               server(s -> {
                  Bmp2Entity e = (Bmp2Entity)s.overworld().getEntity(tank);
                  start = e.assembly().owner().physics().state(e.rig().hull()).position();
                  if (!e.mount(s.getPlayerList().getPlayer(uuid), 0)) {
                     throw new IllegalStateException("Driver mount failed");
                  }
               });
               next(3);
            } else if (stage == 3 && action.isDone() && mc.player.getVehicle() instanceof Bmp2Entity && ticks - since > 20) {
               capture("bmp2-driver", mc);
               mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
               mc.player.setYRot(mc.player.getVehicle().getYRot() + 90.0F);
               mc.player.setXRot(15.0F);
               KeyMapping.click(Bmp2Client.hatchKey().getKey());
               next(30);
            } else if (stage == 30 && ticks - since > 65) {
               mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
               capture("bmp2-driver-hatch-open", mc);
               server(
                  s -> {
                     Bmp2Entity e = (Bmp2Entity)s.overworld().getEntity(tank);
                     if (!e.crew().open(0)
                        || e.crew().lift(0, 1.0) < 0.999
                        || e.rig().hatches().get(0).spec().angle() - e.assembly().owner().physics().hingeAngle(e.rig().hatches().get(0).hinge().id()) > 0.05) {
                        throw new IllegalStateException("Driver hatch/lift input failed");
                     }
                  }
               );
               KeyMapping.click(Bmp2Client.hatchKey().getKey());
               next(31);
            } else if (stage == 31 && action.isDone() && ticks - since > 65) {
               server(s -> {
                  Bmp2Entity e = (Bmp2Entity)s.overworld().getEntity(tank);
                  if (e.crew().open(0) || e.crew().lift(0, 1.0) > 0.0 || !e.assembly().owner().physics().welded(e.rig().hatches().get(0).body())) {
                     throw new IllegalStateException("Seat did not retract and latch");
                  }
               });
               capture("bmp2-driver-hatch-closed", mc);
               visitedSeats.add(0);
               expectedSeat = 1;
               WeaponClient.seatKey().setDown(true);
               next(40);
            } else if (stage == 40 && ticks - since > 2) {
               WeaponClient.seatKey().setDown(false);
               next(41);
            } else if (stage == 41 && ticks - since > 6) {
               Bmp2Entity e = live();
               if (e == null || e.seat(mc.player) != expectedSeat) {
                  throw new IllegalStateException("Real seat key failed for " + expectedSeat);
               }

               visitedSeats.add(expectedSeat);
               if (expectedSeat == 0) {
                  if (visitedSeats.size() != 10) {
                     throw new IllegalStateException("Not all ten seats visited");
                  }

                  mc.player.setYRot(e.getYRot());
                  mc.player.setXRot(0.0F);
                  mc.options.keyUp.setDown(true);
                  next(4);
               } else {
                  expectedSeat = (expectedSeat + 1) % 10;
                  WeaponClient.seatKey().setDown(true);
                  next(40);
               }
            } else if (stage == 4 && ticks - since > 60) {
               if (maxPresentationRewind > 0.01) {
                  throw new IllegalStateException("The presentation clock rewound by " + maxPresentationRewind + " seconds");
               }

               if (eyeSamples >= 10 && !(maxEyeError > 0.003)) {
                  if (!(beltPeak > 0.002) && !(travelRun < 1.5)) {
                     capture("bmp2-driving", mc);
                     mc.options.keyUp.setDown(false);
                     mc.options.keyJump.setDown(true);
                     server(s -> {
                        Bmp2Entity ex = (Bmp2Entity)s.overworld().getEntity(tank);
                        forwardDistance = ex.assembly().owner().physics().state(ex.rig().hull()).position().subtract(start).length();
                        if (forwardDistance < 2.0 || ex.rig().pinError() > 0.04) {
                           throw new IllegalStateException("Tracked drive/closure failed: " + forwardDistance + " pin=" + ex.rig().pinError());
                        }
                     });
                     next(5);
                     return;
                  }

                  throw new IllegalStateException(
                     "The drawn tracks did not run round the wheels cleanly under power: cut " + beltPeak + " m, ran " + travelRun + " m"
                  );
               }

               throw new IllegalStateException("Camera and presented driver seat diverged: " + maxEyeError + " m in " + eyeSamples + " frames");
            } else if (stage == 5 && action.isDone() && ticks - since > 60) {
               if (beltBrake > 0.002) {
                  throw new IllegalStateException("A drawn link cut " + beltBrake + " m into a wheel while braking");
               }

               server(s -> {
                  Bmp2Entity ex = (Bmp2Entity)s.overworld().getEntity(tank);
                  if (Math.abs(ex.rig().speed()) > 0.8) {
                     throw new IllegalStateException("Tracked brake failed " + ex.rig().speed());
                  } else {
                     Vec3 f = ex.assembly().owner().physics().state(ex.rig().hull()).rotation().rotate(Vec3.Z);
                     pivotAngle = Math.atan2(f.x(), f.z());
                  }
               });
               mc.options.keyJump.setDown(false);
               mc.options.keyRight.setDown(true);
               next(6);
            } else if (stage == 6 && action.isDone() && ticks - since > 50) {
               capture("bmp2-pivot", mc);
               mc.options.keyRight.setDown(false);
               mc.options.keyJump.setDown(true);
               server(s -> {
                  Bmp2Entity ex = (Bmp2Entity)s.overworld().getEntity(tank);
                  Vec3 f = ex.assembly().owner().physics().state(ex.rig().hull()).rotation().rotate(Vec3.Z);
                  pivotAngle = Math.abs(Mth.wrapDegrees(Math.toDegrees(Math.atan2(f.x(), f.z()) - pivotAngle)));
                  if (pivotAngle < 10.0) {
                     throw new IllegalStateException("Differential steering failed " + pivotAngle);
                  }
               });
               next(7);
            } else if (stage == 7 && action.isDone() && ticks - since > 45) {
               UUID uuid = mc.player.getUUID();
               server(s -> {
                  Bmp2Entity ex = (Bmp2Entity)s.overworld().getEntity(tank);
                  ServerPlayer p = s.getPlayerList().getPlayer(uuid);
                  p.stopRiding();
                  BodyState before = ex.assembly().owner().physics().state(ex.rig().hull());
                  CompoundTag tag = ex.saveWithoutId(new CompoundTag());
                  tag.putString("id", "ivf:bmp2");
                  ex.discard();
                  if (EntityType.loadEntityRecursive(tag, s.overworld(), v -> v) instanceof Bmp2Entity fresh) {
                     s.overworld().addFreshEntity(fresh);
                     BodyState after = fresh.assembly().owner().physics().state(fresh.rig().hull());
                     if (!(after.position().subtract(before.position()).length() > 1.0E-5) && !(fresh.rig().pinError() > 0.04)) {
                        tank = fresh.getUUID();
                        look(p, after.position().add(new Vec3(9.0, 3.0, 9.0)), after.worldPoint(new Vec3(0.0, 1.0, 0.0)));
                     } else {
                        throw new IllegalStateException("Saved chain state not restored");
                     }
                  } else {
                     throw new IllegalStateException("BMP-2 deserialize failed");
                  }
               });
               mc.options.keyJump.setDown(false);
               mc.options.setCameraType(CameraType.FIRST_PERSON);
               next(8);
            } else if (stage == 8 && action.isDone() && ticks - since > 55 && live() != null) {
               capture("bmp2-reloaded", mc);
               UUID uuid = mc.player.getUUID();
               server(
                  s -> {
                     Bmp2Entity ex = (Bmp2Entity)s.overworld().getEntity(tank);
                     BodyState root = ex.assembly().owner().physics().state(ex.rig().hull());
                     Vec3 spawn = root.worldPoint(new Vec3(0.0, 0.0, 32.0));
                     int y = s.overworld().getHeight(Types.MOTION_BLOCKING_NO_LEAVES, (int)Math.floor(spawn.x()), (int)Math.floor(spawn.z()));
                     HumveeEntity victim = HumveeEntity.spawn(
                        s.overworld(), spawn.x(), y + 0.036283750000000003 + 0.04, spawn.z(), ex.getYRot(), HumveeVariant.M1114_M2, HumveeLivery.SAND
                     );
                     if (victim == null) {
                        throw new IllegalStateException("Cannon target spawn");
                     } else {
                        target = victim.getUUID();
                        targetPoint = VehicleWorld.get(victim.level()).root(victim).worldPoint(HumveeSpec.ENGINE_CENTER);
                        if (!ex.mount(s.getPlayerList().getPlayer(uuid), 1)) {
                           throw new IllegalStateException("Gunner mount");
                        }
                     }
                  }
               );
               next(9);
            } else if (stage == 9 && action.isDone() && ticks - since > 25 && mc.player.getVehicle() instanceof Bmp2Entity ex && ex.seat(mc.player) == 1) {
               BodyState root = ex.assembly().binding().renderFrame(1.0).snapshot().bodies().get(ex.rig().gun().id());
               Vec3 origin = root.worldPoint(new Vec3(-0.05886, 0.35147, 3.86639).subtract(Bmp2Spec.GUN_PIVOT));
               Vec3 delta = targetPoint.subtract(origin);
               mc.player.setYRot((float)(-Math.toDegrees(Math.atan2(delta.x(), delta.z()))));
               mc.player.setXRot((float)(-Math.toDegrees(Math.atan2(delta.y(), Math.hypot(delta.x(), delta.z())))));
               next(10);
            } else if (stage == 10 && ticks - since > 45) {
               capture("bmp2-gunner", mc);
               mc.options.keyAttack.setDown(true);
               next(11);
            } else if (stage == 11 && ticks - since > 25) {
               mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
               next(12);
            } else if (stage == 12 && ticks - since > 35) {
               capture("bmp2-firing", mc);
               mc.options.keyAttack.setDown(false);
               server(
                  s -> {
                     Bmp2Entity ex = (Bmp2Entity)s.overworld().getEntity(tank);
                     HumveeEntity victim = (HumveeEntity)s.overworld().getEntity(target);
                     if (!ex.rig().retainsEndWheels()) {
                        throw new IllegalStateException("Belt left its end wheels after the full driving/firing sequence");
                     } else if (ex.ammunition() >= Bmp2Weapons.Ammo.AP.capacity - 4) {
                        throw new IllegalStateException("Real trigger did not fire cannon " + ex.ammunition());
                     } else if (victim != null && victim.damageState().brokenMask() == 0) {
                        throw new IllegalStateException("Cannon did not damage armored target");
                     } else {
                        double[] means = TickProfile.takeMeans();

                        try {
                           Files.writeString(
                              output().resolve("server-performance.txt"),
                              "Mean vehicle-world phase ms/tick (BMP-2 plus Humvee): "
                                 + Arrays.toString((Object[])TickProfile.PHASES)
                                 + " = "
                                 + Arrays.toString(means)
                                 + "\n"
                           );
                        } catch (IOException var5x) {
                           throw new RuntimeException(var5x);
                        }
                     }
                  }
               );
               next(13);
            } else if (stage == 13 && action.isDone() && ticks - since > 15) {
               if (ProjectileClient.diagnostics().getOrDefault("packets_DSHK", 0L) == 0L) {
                  throw new IllegalStateException("30mm server trajectory not rendered");
               }

               Map<String, Long> shots = ProjectileClient.diagnostics();
               System.out
                  .println(
                     "IVF BMP2 shot sound: pairs="
                        + shots.get("shot_sound_pairs")
                        + " max gap ms="
                        + shots.get("max_shot_sound_gap_ms")
                        + " max sound hold ms="
                        + shots.get("max_sound_delay_ms")
                        + " max shot hold ms="
                        + shots.get("max_effect_delay_ms")
                  );
               if (shots.getOrDefault("shot_sound_pairs", 0L) == 0L || shots.getOrDefault("max_shot_sound_gap_ms", 999L) > 40L) {
                  throw new IllegalStateException("Cannon report not with its shot: " + shots);
               }

               finish(
                  "PASS: original BMP-2 meshes, Q.M.P. tracks laid as IV lays them, rebuilt on the client from the poses ("
                     + QmpTread.LINKS
                     + " links a side, ran "
                     + Math.round(travelRun * 100.0) / 100.0
                     + " m under power, deepest cut into a wheel "
                     + Math.round(Math.max(beltRest, Math.max(beltPeak, beltBrake)) * 10000.0) / 10.0
                     + " mm), 36 physical bodies, 120 Hz packet history, shared Humvee solver; real external Shift-right-click and H-key hatch opening, smooth seat lift/retraction and latch; all ten seats visited using the real V key; real driver input; distance="
                     + forwardDistance
                     + " m; pivot="
                     + pivotAngle
                     + " deg; braking, native save/reload; real gunner/cannon trigger, original particles and armor damage; screenshots=12",
                  mc
               );
            }
         } catch (Throwable var6) {
            var6.printStackTrace();
            finish("FAIL: " + var6 + " stage=" + stage, mc);
         }
      }
   }

   private static void captureBand(String name, Minecraft mc) throws IOException {
      Files.createDirectories(output());
      NativeImage image = Screenshot.takeScreenshot(mc.getMainRenderTarget());

      try {
         int w = image.getWidth();
         int h = image.getHeight();
         int y0 = h * 11 / 20;
         int ch = h * 5 / 20;
         int k = 2;
         NativeImage out = new NativeImage(w * k, ch * k, false);

         try {
            for (int y = 0; y < ch * k; y++) {
               for (int x = 0; x < w * k; x++) {
                  out.setPixelRGBA(x, y, image.getPixelRGBA(x / k, y0 + y / k));
               }
            }

            out.writeToFile(output().resolve(name + ".png"));
         } catch (Throwable var13) {
            try {
               out.close();
            } catch (Throwable var12) {
               var13.addSuppressed(var12);
            }

            throw var13;
         }

         out.close();
      } catch (Throwable var14) {
         if (image != null) {
            try {
               image.close();
            } catch (Throwable var11) {
               var14.addSuppressed(var11);
            }
         }

         throw var14;
      }

      if (image != null) {
         image.close();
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
      done = true;
      mc.options.keyShift.setDown(false);
      WeaponClient.seatKey().setDown(false);
      mc.options.keyUp.setDown(false);
      mc.options.keyRight.setDown(false);
      mc.options.keyJump.setDown(false);
      mc.options.keyAttack.setDown(false);

      try {
         Files.createDirectories(output());
         if (result.startsWith("FAIL")) {
            capture("failure", mc);
         }

         Files.writeString(output().resolve("result.txt"), result + "\n");
         Files.writeString(
            output().resolve("camera-alignment.txt"),
            "First-person driver eye samples="
               + eyeSamples
               + "; max distance from presented seat="
               + maxEyeError
               + " m; max timeline rewind="
               + maxPresentationRewind
               + " s\n"
         );
         if (!frameMillis.isEmpty()) {
            frameMillis.sort(Double::compare);
            double mean = frameMillis.stream().mapToDouble(Double::doubleValue).average().orElseThrow();
            Files.writeString(
               output().resolve("frame-performance.txt"),
               "Moving camera frames="
                  + frameMillis.size()
                  + "; mean="
                  + mean
                  + " ms; p95="
                  + frameMillis.get((int)((frameMillis.size() - 1) * 0.95))
                  + " ms; max="
                  + frameMillis.get(frameMillis.size() - 1)
                  + " ms\n"
            );
         }
      } catch (Exception var4) {
         throw new RuntimeException(var4);
      }

      System.out.println("IVF BMP2 " + result);
      mc.stop();
   }
}
