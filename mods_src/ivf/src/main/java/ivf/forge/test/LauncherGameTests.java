package ivf.forge.test;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import ivf.forge.launcher.LauncherRegistry;
import ivf.forge.launcher.LauncherSpec;
import ivf.forge.launcher.LauncherWind;
import ivf.forge.launcher.LockTargets;
import ivf.forge.launcher.RocketEntity;
import ivf.forge.launcher.TowedGunEntity;
import ivf.forge.launcher.Zu23Entity;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.HeBlockBlast;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.MountedWeapons;
import ivf.forge.vehicle.TrackedBallistics;
import ivf.forge.vehicle.VehicleAudioNetwork;
import ivf.forge.vehicle.WeaponItems;
import ivf.humvee.HumveeLivery;
import ivf.humvee.HumveeVariant;
import ivf.humvee.VehicleAcoustics;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.tracks.TrackedSpec;
import ivf.physics.world.PhysicsWorld;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("ivf")
@PrefixGameTestTemplate(false)
public final class LauncherGameTests {
   private static final List<String> TRACE = new CopyOnWriteArrayList<>();

   private static HumveeEntity humvee(GameTestHelper h) {
      BlockPos p = h.absolutePos(new BlockPos(6, 5, 6));
      HumveeEntity e = HumveeEntity.spawn(h.getLevel(), p.getX(), p.getY(), p.getZ(), 0.0F, HumveeVariant.M1167_M2, HumveeLivery.SAND);
      h.assertTrue(e != null, "Humvee spawn");
      return e;
   }

   private static void air(GameTestHelper h, Vec3 a, Vec3 b) {
      ServerLevel level = h.getLevel();
      int x0 = (int)Math.floor(Math.min(a.x, b.x));
      int x1 = (int)Math.ceil(Math.max(a.x, b.x));
      int y0 = (int)Math.floor(Math.min(a.y, b.y));
      int y1 = (int)Math.ceil(Math.max(a.y, b.y));
      int z0 = (int)Math.floor(Math.min(a.z, b.z));
      int z1 = (int)Math.ceil(Math.max(a.z, b.z));
      MutableBlockPos pos = new MutableBlockPos();

      for (int x = x0; x <= x1; x++) {
         for (int y = y0; y <= y1; y++) {
            for (int z = z0; z <= z1; z++) {
               pos.set(x, y, z);
               if (!level.getBlockState(pos).isAir()) {
                  level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
               }
            }
         }
      }
   }

   private static void forced(GameTestHelper h, Vec3 a, Vec3 b, boolean on) {
      for (int cx = (int)Math.floor(Math.min(a.x, b.x)) >> 4; cx <= (int)Math.floor(Math.max(a.x, b.x)) >> 4; cx++) {
         for (int cz = (int)Math.floor(Math.min(a.z, b.z)) >> 4; cz <= (int)Math.floor(Math.max(a.z, b.z)) >> 4; cz++) {
            h.getLevel().setChunkForced(cx, cz, on);
         }
      }
   }

   private static Vec3 centre(HumveeEntity v) {
      return v.getBoundingBox().getCenter();
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 80,
      batch = "ivf-launcher-1"
   )
   public static void rpg29RocketCostsTheHumveeItsHull(GameTestHelper h) {
      HumveeEntity vehicle = humvee(h);
      Player shooter = h.makeMockPlayer();
      float before = vehicle.hullHealth();
      RocketEntity[] rocket = new RocketEntity[]{null};
      h.runAtTickTime(
         30L,
         () -> {
            Vec3 c = centre(vehicle);
            Vec3 from = c.add(14.0, 0.3, 0.0);
            air(h, c.add(2.0, 0.3, -2.0), from.add(2.0, 2.0, 2.0));
            Vec3 dir = c.subtract(from).normalize();
            rocket[0] = RocketEntity.launch(
               h.getLevel(), shooter, LauncherSpec.RPG29, LauncherSpec.Ammo.PG29V, from, dir.scale(LauncherSpec.RPG29.speed / 20.0), null
            );
            h.getLevel().addFreshEntity(rocket[0]);
         }
      );
      h.runAtTickTime(
         50L,
         () -> {
            try {
               h.assertTrue(
                  rocket[0].isRemoved(),
                  "The rocket burst: at " + rocket[0].position() + ", vehicle at " + vehicle.position() + " box " + vehicle.getBoundingBox() + ", trace " + TRACE
               );
               h.assertTrue(
                  vehicle.isRemoved() || vehicle.hullHealth() < before, "The tandem charge got into the Humvee: hull " + before + " -> " + vehicle.hullHealth()
               );
               h.succeed();
            } finally {
               vehicle.discard();
            }
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 100,
      batch = "ivf-launcher-track-bmp2"
   )
   public static void rocketIntoTheTrackKnocksItOffTheBmp2(GameTestHelper h) {
      trackShot(h, TrackedSpec.BMP2);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 100,
      batch = "ivf-launcher-track-t72"
   )
   public static void rocketIntoTheTrackKnocksItOffTheT72(GameTestHelper h) {
      trackShot(h, TrackedSpec.T72A);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 100,
      batch = "ivf-launcher-track-abrams"
   )
   public static void rocketIntoTheTrackKnocksItOffTheAbrams(GameTestHelper h) {
      trackShot(h, TrackedSpec.M1A2);
   }

   private static void trackShot(GameTestHelper h, TrackedSpec spec) {
      Player shooter = h.makeMockPlayer();
      BlockPos base = h.absolutePos(new BlockPos(6, 0, 6));
      h.runAtTickTime(
         10L,
         () -> {
            double x = base.getX() + 0.5;
            double z = base.getZ() + 0.5;
            double y = Math.max(base.getY() + 8, VehicleTestTerrain.surface(h.getLevel(), (int)x, (int)z) + 14);
            Bmp2Entity tank = Bmp2Entity.spawn(h.getLevel(), x, y, z, 0.0F, spec);
            h.assertTrue(tank != null, "Spawn " + spec.entityId());
            PhysicsWorld world = tank.assembly().owner().physics();
            world.freeze(tank.assembly().bodies());
            BodyState hull = world.state(tank.rig().hull());
            ivf.physics.math.Vec3 wheel = null;
            double best = Double.MAX_VALUE;

            for (BodyHandle body : tank.assembly().bodies()) {
               if (body.id().contains("/roller/0/")) {
                  ivf.physics.math.Vec3 p = world.state(body).position();
                  double d = hull.rotation().conjugate().rotate(p.subtract(hull.position())).z();
                  if (Math.abs(d) < best) {
                     best = Math.abs(d);
                     wheel = p;
                  }
               }
            }

            h.assertTrue(wheel != null, "Left road wheels of " + spec.entityId());
            ivf.physics.math.Vec3 side = hull.rotation().rotate(new ivf.physics.math.Vec3(1.0, 0.0, 0.0));
            Vec3 target = new Vec3(wheel.x(), wheel.y(), wheel.z());
            Vec3 from = target.add(side.x() * 14.0, side.y() * 14.0, side.z() * 14.0);
            forced(h, target, from, true);
            air(h, target, from);
            Vec3 dir = target.subtract(from).normalize();
            RocketEntity rocket = RocketEntity.launch(
               h.getLevel(), shooter, LauncherSpec.RPG26, null, from, dir.scale(LauncherSpec.RPG26.speed / 20.0), null
            );
            h.getLevel().addFreshEntity(rocket);
            h.runAfterDelay(
               30L,
               () -> {
                  try {
                     int mask = tank.damageMask();
                     h.assertTrue(
                        (mask & 1) != 0 && !tank.isRemoved(),
                        spec.entityId()
                           + ": the track that was hit is off, the vehicle stands: mask "
                           + mask
                           + " left "
                           + Math.round(tank.moduleDamage(TrackedBallistics.Module.LEFT_TRACK))
                           + "/"
                           + Math.round(TrackedBallistics.threshold(spec, TrackedBallistics.Module.LEFT_TRACK))
                           + " rocket "
                           + rocket.position()
                           + " removed "
                           + rocket.isRemoved()
                           + " trace "
                           + TRACE
                     );
                     h.succeed();
                  } finally {
                     tank.discard();
                     forced(h, target, from, false);
                  }
               }
            );
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 40,
      batch = "ivf-launcher-2"
   )
   public static void rocketDoesNotBurstBeforeItArms(GameTestHelper h) {
      Player shooter = h.makeMockPlayer();
      BlockPos wall = h.absolutePos(new BlockPos(6, 3, 6));
      h.getLevel().setBlockAndUpdate(wall, Blocks.STONE.defaultBlockState());
      Vec3 face = Vec3.atCenterOf(wall);
      Vec3 from = face.add(0.0, 0.0, -2.5);
      RocketEntity rocket = RocketEntity.launch(
         h.getLevel(), shooter, LauncherSpec.RPG26, null, from, new Vec3(0.0, 0.0, LauncherSpec.RPG26.speed / 20.0), null
      );
      h.getLevel().addFreshEntity(rocket);
      h.runAtTickTime(4L, () -> {
         try {
            h.assertTrue(rocket.isRemoved(), "The rocket broke on the wall");
            h.assertTrue(h.getLevel().getBlockState(wall).is(Blocks.STONE), "No burst under its arming distance: the wall stands");
            h.succeed();
         } finally {
            h.getLevel().setBlockAndUpdate(wall, Blocks.AIR.defaultBlockState());
         }
      });
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 240,
      batch = "ivf-launcher-3"
   )
   public static void javelinLocksOnTheHumveeAndDivesOntoIt(GameTestHelper h) {
      HumveeEntity vehicle = humvee(h);
      Player shooter = h.makeMockPlayer();
      RocketEntity[] rocket = new RocketEntity[]{null};
      double[] apex = new double[]{-1.0E9};
      double[] targetY = new double[]{0.0};
      float[] before = new float[]{0.0F};
      h.runAtTickTime(
         30L,
         () -> {
            try {
               Vec3 c = centre(vehicle);
               targetY[0] = c.y;
               Vec3 eye = c.add(45.0, 1.0, 0.0);
               forced(h, c.add(-8.0, 0.0, 0.0), eye.add(8.0, 0.0, 0.0), true);
               air(h, c.add(-4.0, 0.3, -4.0), c.add(48.0, 30.0, 4.0));
               Vec3 to = c.subtract(eye);
               float yaw = (float)Math.toDegrees(Math.atan2(-to.x, to.z));
               float pitch = (float)(-Math.toDegrees(Math.atan2(to.y, Math.sqrt(to.x * to.x + to.z * to.z))));
               shooter.moveTo(eye.x, eye.y - shooter.getEyeHeight(), eye.z, yaw, pitch);
               shooter.setYHeadRot(yaw);
               shooter.yHeadRotO = yaw;
               Entity found = LockTargets.find(LauncherSpec.JAVELIN, shooter);
               h.assertTrue(found == vehicle, "The CLU's seeker takes the Humvee in its field: " + found);
               h.assertTrue(!LockTargets.fits(LauncherSpec.STINGER, vehicle), "A SAM does not lock on a ground vehicle");
               before[0] = vehicle.hullHealth();
               Vec3 look = shooter.getViewVector(1.0F);
               rocket[0] = RocketEntity.launch(
                  h.getLevel(),
                  shooter,
                  LauncherSpec.JAVELIN,
                  LauncherSpec.Ammo.JAVELIN,
                  shooter.getEyePosition().add(look),
                  RocketEntity.rotateToward(look, new Vec3(0.0, 1.0, 0.0), Math.toRadians(18.0)).scale(1.4),
                  vehicle
               );
               h.getLevel().addFreshEntity(rocket[0]);
            } catch (RuntimeException var13) {
               vehicle.discard();
               throw var13;
            }
         }
      );
      h.onEachTick(
         () -> {
            if (rocket[0] != null) {
               if (!rocket[0].isRemoved()) {
                  apex[0] = Math.max(apex[0], rocket[0].getY());
                  if (h.getTick() > 200L) {
                     vehicle.discard();
                     rocket[0].discard();
                     h.fail(
                        "The Javelin did not strike by tick 200: its age "
                           + rocket[0].tickCount
                           + ", at "
                           + rocket[0].position()
                           + " vehicle "
                           + centre(vehicle)
                           + " trace "
                           + TRACE
                     );
                  }
               } else {
                  try {
                     forced(h, centre(vehicle).add(-8.0, 0.0, 0.0), centre(vehicle).add(53.0, 0.0, 0.0), false);
                     h.assertTrue(
                        apex[0] > targetY[0] + 8.0, "The Javelin climbed over its target: apex " + (apex[0] - targetY[0]) + " above it, trace " + TRACE
                     );
                     h.assertTrue(
                        vehicle.isRemoved() || vehicle.hullHealth() < before[0],
                        "Top attack got into the Humvee: hull " + before[0] + " -> " + vehicle.hullHealth() + ", trace " + TRACE
                     );
                     h.succeed();
                  } finally {
                     vehicle.discard();
                  }
               }
            }
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 120,
      batch = "ivf-launcher-4"
   )
   public static void samFlightBurstsBesideItsMovingTarget(GameTestHelper h) {
      Player shooter = h.makeMockPlayer();
      Cow target = (Cow)EntityType.COW.create(h.getLevel());
      h.assertTrue(target != null, "Target create");
      Vec3 base = Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(6, 5, 6)));
      target.setPos(base.x + 8.0, base.y + 14.0, base.z + 24.0);
      air(h, base.add(-40.0, 1.0, -2.0), base.add(12.0, 22.0, 30.0));
      target.setNoGravity(true);
      h.getLevel().addFreshEntity(target);
      float health = target.getHealth();
      RocketEntity rocket = RocketEntity.launch(
         h.getLevel(),
         shooter,
         LauncherSpec.STINGER,
         LauncherSpec.Ammo.STINGER,
         base.add(0.0, 1.6, 0.0),
         target.position().subtract(base).normalize().scale(1.4),
         target
      );
      h.getLevel().addFreshEntity(rocket);
      h.onEachTick(
         () -> {
            if (target.isAlive()) {
               target.setPos(target.getX() - 0.4, target.getY(), target.getZ());
            }

            if (rocket.isRemoved()) {
               try {
                  h.assertTrue(
                     !target.isAlive() || target.getHealth() < health,
                     "The SAM's fragments struck its target: cow at " + target.position() + " hp " + target.getHealth() + ", trace " + TRACE
                  );
                  h.succeed();
               } finally {
                  target.discard();
               }
            }
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 60,
      batch = "ivf-launcher-5"
   )
   public static void zu23GunnerFiresBothBarrelsAtATarget(GameTestHelper h) {
      ServerLevel level = h.getLevel();
      Vec3 at = Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(6, 2, 6)));
      Zu23Entity gun = new Zu23Entity((EntityType<? extends Zu23Entity>)LauncherRegistry.ZU23_ENTITY.get(), level);
      gun.setPos(at.x, at.y, at.z);
      gun.place(0.0F, ItemStack.EMPTY);
      gun.setAmmo(100);
      level.addFreshEntity(gun);
      Player gunner = h.makeMockPlayer();
      gunner.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
      gunner.setYHeadRot(0.0F);
      h.assertTrue(gunner.startRiding(gun, true), "The gunner takes the seat");
      Cow target = (Cow)EntityType.COW.create(level);
      h.assertTrue(target != null, "Target create");
      Vec3 muzzle = gun.turretPoint(Zu23Entity.MUZZLES[0], true, 1.0F);
      target.setPos(at.x, muzzle.y - 0.6, at.z + 8.0);
      target.setNoGravity(true);
      level.addFreshEntity(target);
      ArrayList<BlockPos> stop = new ArrayList<>();

      for (int x = -3; x <= 3; x++) {
         for (int y = 0; y <= 4; y++) {
            stop.add(h.absolutePos(new BlockPos(6 + x, 2 + y, 15)));
         }
      }

      for (BlockPos p : stop) {
         level.setBlockAndUpdate(p, Blocks.OBSIDIAN.defaultBlockState());
      }

      float health = target.getHealth();
      gun.setTrigger(true);
      h.runAtTickTime(
         12L,
         () -> {
            try {
               h.assertTrue(gun.ammo() < 100 && gun.shots() >= 4, "The gun fired: " + gun.shots() + " shots, " + gun.ammo() + " left");
               h.assertTrue(
                  !target.isAlive() || target.getHealth() < health,
                  "The 23 mm rounds struck the target ahead: health "
                     + target.getHealth()
                     + " at "
                     + target.position()
                     + ", bore "
                     + gun.bore()
                     + " yaw "
                     + gun.turretYaw()
                     + " pitch "
                     + gun.pitch()
                     + ", muzzle "
                     + muzzle
                     + ", rounds in flight "
                     + MountedWeapons.rounds(level)
               );
               h.succeed();
            } finally {
               gun.setTrigger(false);
               MountedWeapons.dropRounds(gun);
               gunner.stopRiding();
               gun.discard();
               target.discard();

               for (BlockPos px : stop) {
                  level.setBlockAndUpdate(px, Blocks.AIR.defaultBlockState());
               }
            }
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 130,
      batch = "ivf-launcher-6"
   )
   public static void rocketFliesThroughItsSightMarks(GameTestHelper h) {
      LauncherSpec spec = LauncherSpec.M72;
      Player shooter = h.makeMockPlayer();
      Vec3 eye = Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(6, 40, 6)));
      Vec3 look = new Vec3(0.0, 0.0, 1.0);
      Vec3 right = look.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
      Vec3 muzzle = eye.add(right.scale(0.2)).add(0.0, -0.12, 0.0).add(look.scale(1.0));
      Vec3 velocity = eye.add(look.scale(100.0)).subtract(muzzle).normalize().scale(spec.speed / 20.0);
      air(h, eye.add(-2.0, -40.0, -1.0), eye.add(2.0, 3.0, 320.0));
      forced(h, eye, eye.add(0.0, 0.0, 320.0), true);
      RocketEntity[] holder = new RocketEntity[1];
      h.runAtTickTime(60L, () -> {
         LauncherWind.calm = true;
         holder[0] = RocketEntity.launch(h.getLevel(), shooter, spec, null, muzzle, velocity, null);
         h.getLevel().addFreshEntity(holder[0]);
      });
      h.runAtTickTime(
         110L,
         () -> {
            LauncherWind.calm = false;
            if (holder[0] != null) {
               holder[0].discard();
            }

            forced(h, eye, eye.add(0.0, 0.0, 320.0), false);
            h.fail(
               "The rocket did not pass its marks: "
                  + (holder[0] == null ? "none" : holder[0].position() + " removed " + holder[0].isRemoved() + " age " + holder[0].tickCount)
                  + " "
                  + TRACE
            );
         }
      );
      int[] next = new int[]{0};
      double[] ranges = new double[]{25.0, 50.0, 75.0, 100.0, 125.0};
      Vec3[] last = new Vec3[]{muzzle};
      h.onEachTick(() -> {
         RocketEntity rocket = holder[0];
         if (rocket != null && next[0] < ranges.length) {
            Vec3 now;
            for (now = rocket.position(); next[0] < ranges.length && now.z - eye.z >= ranges[next[0]]; next[0]++) {
               double range = ranges[next[0]];
               double f = (eye.z + range - last[0].z) / Math.max(1.0E-6, now.z - last[0].z);
               double y = last[0].y + (now.y - last[0].y) * f;
               double mark = eye.y - Math.tan(RocketEntity.dropAt(spec, range)) * range;
               if (Math.abs(y - mark) > 0.05) {
                  LauncherWind.calm = false;
                  rocket.discard();
                  forced(h, eye, eye.add(0.0, 0.0, 320.0), false);
                  h.fail("At " + range + " m the rocket is " + (eye.y - y) + " below the line of sight, its mark says " + (eye.y - mark));
                  return;
               }
            }

            last[0] = now;
            if (next[0] >= ranges.length || rocket.isRemoved()) {
               LauncherWind.calm = false;
            }

            if (next[0] >= ranges.length) {
               rocket.discard();
               forced(h, eye, eye.add(0.0, 0.0, 320.0), false);
               h.succeed();
            } else if (rocket.isRemoved()) {
               forced(h, eye, eye.add(0.0, 0.0, 320.0), false);
               h.fail("The rocket ended before " + ranges[next[0]] + " m: " + TRACE);
            }
         }
      });
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 20,
      batch = "ivf-launcher-6"
   )
   public static void everyLauncherHasItsSightAndKick(GameTestHelper h) {
      Map<LauncherSpec.Sight, Integer> sights = new EnumMap<>(LauncherSpec.Sight.class);

      for (LauncherSpec spec : LauncherSpec.values()) {
         LauncherSpec.Kick k = spec.kick();
         h.assertTrue(k.pitch() > 0.0F && k.rise() > 0 && k.settle() > 0, spec + " has a kick");
         h.assertTrue(k.soft() == (spec.guidance != LauncherSpec.Guidance.NONE), spec + ": the missiles are a soft launch, the rockets are not");
         h.assertTrue(spec.guidance != LauncherSpec.Guidance.NONE || spec.sightRange() >= 200, spec + " has a range scale");
         sights.merge(spec.sight(), 1, Integer::sum);
      }

      h.assertTrue(sights.size() == LauncherSpec.Sight.values().length, "every kind of sight is used: " + sights);
      h.assertTrue(
         LauncherSpec.STINGER.sight() != LauncherSpec.IGLA_S.sight()
            && LauncherSpec.JAVELIN.sight() == LauncherSpec.Sight.CLU
            && LauncherSpec.RPG29.sight() == LauncherSpec.Sight.PGO
            && LauncherSpec.M72.sight() == LauncherSpec.Sight.FRAME,
         "each its own sight"
      );
      h.assertTrue(
         LauncherSpec.JAVELIN.kick().pitch() < LauncherSpec.AT4.kick().pitch() && LauncherSpec.JAVELIN.backblast() < LauncherSpec.AT4.backblast(),
         "the Javelin's soft launch kicks and blasts less than the AT4"
      );
      h.succeed();
   }

   private static TowedGunEntity towed(GameTestHelper h, EntityType<TowedGunEntity> type, Vec3 at, float yaw) {
      TowedGunEntity gun = (TowedGunEntity)type.create(h.getLevel());
      h.assertTrue(gun != null, "towed gun create");
      gun.setPos(at.x, at.y, at.z);
      gun.place(yaw, ItemStack.EMPTY);
      h.getLevel().addFreshEntity(gun);
      return gun;
   }

   private static void slab(GameTestHelper h, BlockPos centre, int half, BlockState state) {
      for (int x = -half; x <= half; x++) {
         for (int z = -half; z <= half; z++) {
            h.getLevel().setBlockAndUpdate(centre.offset(x, 0, z), state);
         }
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 960,
      batch = "ivf-towed-1"
   )
   public static void mortar2b14BombLandsAtTheTableRange(GameTestHelper h) {
      ServerLevel level = h.getLevel();
      BlockPos base = h.absolutePos(new BlockPos(6, 0, 6));
      BlockPos floor = new BlockPos(base.getX(), level.getMaxBuildHeight() - 21, base.getZ());
      Vec3 at = Vec3.atBottomCenterOf(floor.above());
      slab(h, floor, 1, Blocks.STONE.defaultBlockState());
      TowedGunEntity gun = towed(h, (EntityType<TowedGunEntity>)LauncherRegistry.MORTAR_2B14_ENTITY.get(), at, 0.0F);
      Player gunner = h.makeMockPlayer();
      gunner.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
      gunner.getInventory().add(new ItemStack((ItemLike)LauncherRegistry.MORTAR_82_CRATE.get()));
      h.assertTrue(gunner.startRiding(gun, true), "The gunner stands to the mortar");
      gun.lay(0.0F, 65.0F);
      gun.reload(gunner);
      h.assertTrue(gun.charge() == 1, "R chose the first charge: " + gun.charge());
      gun.setCharge(0);
      double table = gun.tableRange();
      h.assertTrue(table > 330.0 && table < 420.0, "the main charge at 65 degrees lands about 370 m off: " + table);
      Vec3 muzzle = gun.turretPoint(TowedGunEntity.Kind.MORTAR_82.muzzle(), true, 1.0F);
      BlockPos land = BlockPos.containing(muzzle.x, floor.getY(), muzzle.z + table);
      slab(h, land, 12, Blocks.STONE.defaultBlockState());
      Vec3 a = Vec3.atCenterOf(land).add(-16.0, 0.0, -16.0);
      Vec3 b = Vec3.atCenterOf(land).add(16.0, 0.0, 16.0);
      forced(h, a, b, true);
      ArrayList<MountedWeapons.Effect> hits = new ArrayList<>();
      BiConsumer<Entity, MountedWeapons.Effect> previous = MountedWeapons.aircraftEffects;
      MountedWeapons.aircraftEffects = (v, e) -> {
         previous.accept(v, e);
         if (v == gun && e.impact()) {
            hits.add(e);
         }
      };
      long[] fired = new long[]{-1L};
      h.onEachTick(
         () -> {
            if (fired[0] < 0L) {
               boolean ready = true;

               for (int cx = (int)Math.floor(a.x) >> 4; cx <= (int)Math.floor(b.x) >> 4; cx++) {
                  for (int cz = (int)Math.floor(a.z) >> 4; cz <= (int)Math.floor(b.z) >> 4; cz++) {
                     ready &= level.getChunkSource().getChunkNow(cx, cz) != null;
                  }
               }

               if (ready || h.getTick() >= 400L) {
                  fired[0] = h.getTick();
                  gun.setTrigger(true);
               }
            } else {
               if (h.getTick() == fired[0] + 3L) {
                  gun.setTrigger(false);
               }

               if (!hits.isEmpty() || h.getTick() >= fired[0] + 500L) {
                  try {
                     h.assertTrue(gun.shots() == 1, "The mortar fired once: " + gun.shots() + " (fired at tick " + fired[0] + ")");
                     Optional<ItemStack> crate = gunner.getInventory()
                        .items
                        .stream()
                        .filter(s -> s.is((Item)LauncherRegistry.MORTAR_82_CRATE.get()))
                        .findFirst();
                     h.assertTrue(
                        crate.isPresent() && crate.get().getDamageValue() == 1, "One bomb came out of the crate: " + crate.<Integer>map(s -> s.getDamageValue()).orElse(-1)
                     );
                     h.assertTrue(!hits.isEmpty(), "The bomb came down within 500 ticks; rounds in flight " + MountedWeapons.rounds(level));
                     ivf.physics.math.Vec3 hit = hits.get(0).hit();
                     double range = Math.hypot(hit.x() - muzzle.x, hit.z() - muzzle.z);
                     h.assertTrue(
                        Math.abs(hit.y() - floor.getY() - 1.0) < 0.6, "It burst on the level slab: y " + hit.y() + " floor " + (floor.getY() + 1)
                     );
                     h.assertTrue(
                        Math.abs(range - table) <= table * 0.05,
                        String.format(Locale.ROOT, "It fell at the table's range: %.1f m against %.1f m", range, table)
                     );
                     h.succeed();
                  } finally {
                     MountedWeapons.aircraftEffects = previous;
                     MountedWeapons.dropRounds(gun);
                     gunner.stopRiding();
                     gun.discard();
                     forced(h, a, b, false);
                     slab(h, land, 12, Blocks.AIR.defaultBlockState());
                     slab(h, floor, 1, Blocks.AIR.defaultBlockState());
                  }
               }
            }
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 140,
      batch = "ivf-towed-2"
   )
   public static void mortar2b11DropsABombFromTheInventory(GameTestHelper h) {
      ServerLevel level = h.getLevel();
      BlockPos base = h.absolutePos(new BlockPos(6, 0, 6));
      BlockPos floor = new BlockPos(base.getX(), level.getMaxBuildHeight() - 21, base.getZ());
      slab(h, floor, 1, Blocks.STONE.defaultBlockState());
      Vec3 at = Vec3.atBottomCenterOf(floor.above());
      TowedGunEntity gun = towed(h, (EntityType<TowedGunEntity>)LauncherRegistry.MORTAR_2B11_ENTITY.get(), at, 90.0F);
      ArrayList<Vec3> hits = new ArrayList<>();
      BiConsumer<Entity, MountedWeapons.Effect> previous = MountedWeapons.aircraftEffects;
      MountedWeapons.aircraftEffects = (v, e) -> {
         previous.accept(v, e);
         if (v == gun && e.impact()) {
            hits.add(new Vec3(e.hit().x(), e.hit().y(), e.hit().z()));
         }
      };
      Player gunner = h.makeMockPlayer();
      gunner.moveTo(at.x, at.y, at.z, 90.0F, -17.5F);
      gunner.getInventory().add(new ItemStack((ItemLike)LauncherRegistry.MORTAR_120_BOMB.get()));
      h.assertTrue(gunner.startRiding(gun, true), "The gunner stands to the mortar");
      gun.lay(90.0F, 80.0F);
      double table = gun.tableRange();
      h.assertTrue(table > 430.0 && table < 530.0, "the 2B11's shortest range is about 480 m: " + table);
      int before = MountedWeapons.rounds(level);
      gun.setTrigger(true);
      h.runAtTickTime(3L, () -> gun.setTrigger(false));
      h.runAtTickTime(
         30L,
         () -> {
            h.assertTrue(gun.shots() == 1, "The 2B11 fired its bomb: " + gun.shots());
            h.assertTrue(gunner.getInventory().countItem((Item)LauncherRegistry.MORTAR_120_BOMB.get()) == 0, "The bomb was taken from the inventory");
            h.assertTrue(
               MountedWeapons.rounds(level) > before,
               "The bomb is in flight: rounds " + MountedWeapons.rounds(level) + " before " + before + ", came down at " + hits
            );
            h.assertTrue(
               Math.abs(gun.pitch() - 80.0F) < 1.0F && Math.abs(Mth.wrapDegrees(gun.turretYaw() - 90.0F)) < 1.0F,
               "laid at 80 degrees, bearing 90: " + gun.pitch() + " " + gun.turretYaw()
            );
            MountedWeapons.dropRounds(gun);
            gun.setTrigger(true);
         }
      );
      h.runAtTickTime(33L, () -> gun.setTrigger(false));
      BlockPos drop = floor.offset(0, 0, -40);
      double[] distances = new double[]{3.0, 10.0, 18.0, 27.0, 33.0};
      ArrayList<IronGolem> golems = new ArrayList<>();
      h.runAtTickTime(1L, () -> forced(h, Vec3.atCenterOf(drop).add(-36.0, 0.0, -36.0), Vec3.atCenterOf(drop).add(36.0, 0.0, 36.0), true));
      h.runAtTickTime(36L, () -> {
         slab(h, drop, 1, Blocks.STONE.defaultBlockState());

         for (double d : distances) {
            IronGolem golem = (IronGolem)EntityType.IRON_GOLEM.create(level);
            golem.setNoAi(true);
            golem.setNoGravity(true);
            golem.moveTo(drop.getX() + 0.5 + d, drop.getY() + 1, drop.getZ() + 0.5, 0.0F, 0.0F);
            level.addFreshEntity(golem);
            golems.add(golem);
         }
      });
      h.runAtTickTime(
         40L,
         () -> {
            Vec3 top = Vec3.atBottomCenterOf(drop.above());
            h.assertTrue(
               MountedWeapons.fireMortar(
                     gun,
                     gunner,
                     true,
                     40.0,
                     new ivf.physics.math.Vec3(top.x, top.y + 8.0, top.z),
                     new ivf.physics.math.Vec3(0.0, -1.0, 0.0),
                     0.0
                  )
                  >= 0L,
               "The test bomb is dropped"
            );
         }
      );
      ArrayList<Object[]> cues = new ArrayList<>();
      int quietBefore = HeBlockBlast.quietExplosions;
      int loudBefore = HeBlockBlast.loudExplosions;
      VehicleAudioNetwork.sent = cue -> cues.add(new Object[]{cue.kind(), level.getGameTime(), cue.position()});
      BlockPos drop2 = drop.offset(0, 0, -30);
      h.runAtTickTime(36L, () -> slab(h, drop2, 1, Blocks.STONE.defaultBlockState()));
      h.runAtTickTime(
         44L,
         () -> {
            Vec3 top = Vec3.atBottomCenterOf(drop2.above());
            h.assertTrue(
               MountedWeapons.fireMortar(
                     gun,
                     gunner,
                     true,
                     8.0,
                     new ivf.physics.math.Vec3(top.x, top.y + 45.0, top.z),
                     new ivf.physics.math.Vec3(0.0, -1.0, 0.0),
                     0.0
                  )
                  >= 0L,
               "The falling test bomb is dropped"
            );
         }
      );
      h.runAtTickTime(
         70L,
         () -> {
            float[] lost = new float[distances.length];

            for (int i = 0; i < distances.length; i++) {
               lost[i] = golems.get(i).isAlive() ? golems.get(i).getMaxHealth() - golems.get(i).getHealth() : golems.get(i).getMaxHealth();
            }

            String seen = String.format(Locale.ROOT, "3 m %.1f, 10 m %.1f, 18 m %.1f, 27 m %.1f, 33 m %.1f", lost[0], lost[1], lost[2], lost[3], lost[4]);
            System.out.println("IVF R145K mortar 120 mm on golems: " + seen);

            try {
               h.assertTrue(lost[0] >= 70.0F, "120 mm: 3 m off nearly killed (about 95): " + seen);
               h.assertTrue(lost[1] >= 35.0F && lost[1] <= 70.0F, "120 mm: 10 m off badly hurt by its fragments (about 53): " + seen);
               h.assertTrue(lost[2] >= 30.0F && lost[2] <= 50.0F, "120 mm: 18 m off badly hurt (round 216, the reach is 42 m: about 39): " + seen);
               h.assertTrue(lost[3] >= 8.0F && lost[3] <= 24.0F, "120 mm: 27 m off wounded (about 15): " + seen);
               h.assertTrue(lost[4] > 0.0F && lost[4] < 12.0F, "120 mm: 33 m off scratched (about 5): " + seen);
               h.assertTrue(
                  MountedWeapons.mortarFragments(false, 8.0) >= 20.0
                     && MountedWeapons.mortarFragments(false, 25.0) == 0.0
                     && MountedWeapons.mortarFragments(false, 10.0) > 5.0,
                  "82 mm fragments: 8 m " + MountedWeapons.mortarFragments(false, 8.0) + ", 10 m " + MountedWeapons.mortarFragments(false, 10.0)
               );
            } finally {
               golems.forEach(Entity::discard);
               slab(h, drop, 1, Blocks.AIR.defaultBlockState());
               forced(h, Vec3.atCenterOf(drop).add(-36.0, 0.0, -36.0), Vec3.atCenterOf(drop).add(36.0, 0.0, 36.0), false);
            }
         }
      );
      h.runAtTickTime(
         120L,
         () -> {
            try {
               h.assertTrue(gun.shots() == 1, "No bomb left: no second shot, " + gun.shots());
               Vec3 top2 = Vec3.atBottomCenterOf(drop2.above());
               long whistle = -1L;
               long burst = -1L;
               StringBuilder seen = new StringBuilder();

               for (Object[] c : cues) {
                  ivf.physics.math.Vec3 cp = (ivf.physics.math.Vec3)c[2];
                  double off = Math.hypot(cp.x() - top2.x, cp.z() - top2.z);
                  seen.append(c[0]).append('@').append(((Long)c[1]).longValue()).append(String.format(Locale.ROOT, "(%.1f m) ", off));
                  if (!(off > 3.0)) {
                     h.assertTrue(c[0] != VehicleAcoustics.Kind.EXPLOSION, "No burst of a round is heard as vanilla's explosion: " + seen);
                     if (c[0] == VehicleAcoustics.Kind.MORTAR_INCOMING && whistle < 0L) {
                        whistle = (Long)c[1];
                     }

                     if (c[0] == VehicleAcoustics.Kind.MORTAR_BLAST && burst < 0L) {
                        burst = (Long)c[1];
                     }
                  }
               }

               System.out
                  .println(
                     "IVF R145L mortar cues: "
                        + seen
                        + " quiet explosions +"
                        + (HeBlockBlast.quietExplosions - quietBefore)
                        + ", loud +"
                        + (HeBlockBlast.loudExplosions - loudBefore)
                  );
               h.assertTrue(
                  burst > 0L && whistle > 0L && burst - whistle >= 16L && burst - whistle <= 36L,
                  "The falling bomb whistles 0.8-1.8 s before its burst: whistle " + whistle + ", burst " + burst + "; " + seen
               );
               h.assertTrue(
                  HeBlockBlast.quietExplosions > quietBefore && HeBlockBlast.loudExplosions == loudBefore,
                  "The bombs' block explosions go without vanilla's packet (its sound): quiet +"
                     + (HeBlockBlast.quietExplosions - quietBefore)
                     + ", loud +"
                     + (HeBlockBlast.loudExplosions - loudBefore)
               );
               String assets = blastSoundAssets();
               h.assertTrue(assets.isEmpty(), "IVF's burst and whistle sounds are its own mono files: " + assets);
               h.succeed();
            } finally {
               VehicleAudioNetwork.sent = null;
               slab(h, drop2, 1, Blocks.AIR.defaultBlockState());
               MountedWeapons.aircraftEffects = previous;
               MountedWeapons.dropRounds(gun);
               gunner.stopRiding();
               gun.discard();
               slab(h, floor, 1, Blocks.AIR.defaultBlockState());
            }
         }
      );
   }

   static String blastSoundAssets() {
      StringBuilder faults = new StringBuilder();

      try {
         String var28;
         try (InputStream fx = LauncherGameTests.class.getResourceAsStream("/assets/ivf/effects/weapon_fx_sounds.json")) {
            if (fx != null) {
               JsonObject kinds = JsonParser.parseReader(new InputStreamReader(fx, StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonObject("kinds");
               InputStream in = LauncherGameTests.class.getResourceAsStream("/assets/ivf/sounds.json");
               if (in == null) {
                  in = Thread.currentThread().getContextClassLoader().getResourceAsStream("assets/ivf/sounds.json");
               }

               JsonObject sounds = null;
               if (in != null) {
                  InputStream r = in;

                  try {
                     sounds = JsonParser.parseReader(new InputStreamReader(r, StandardCharsets.UTF_8)).getAsJsonObject();
                  } catch (Throwable var24) {
                     if (in != null) {
                        try {
                           r.close();
                        } catch (Throwable var23) {
                           var24.addSuppressed(var23);
                        }
                     }

                     throw var24;
                  }

                  if (in != null) {
                     in.close();
                  }
               }

               for (String kind : new String[]{"EXPLOSION", "BLAST_SMALL", "BLAST_SHELL", "BLAST_TANK", "SHELL_INCOMING", "ROCKET_INCOMING"}) {
                  if (!kinds.has(kind)) {
                     faults.append(kind).append(" has no family; ");
                  } else {
                     for (JsonElement layer : kinds.getAsJsonArray(kind)) {
                        String event = layer.getAsJsonObject().get("event").getAsString();
                        if (sounds != null) {
                           if (!sounds.has(event)) {
                              faults.append(event).append(" not in sounds.json; ");
                           } else {
                              for (JsonElement e : sounds.getAsJsonObject(event).getAsJsonArray("sounds")) {
                                 String name = e.isJsonObject() ? e.getAsJsonObject().get("name").getAsString() : e.getAsString();
                                 if (name.startsWith("ivf:") && !name.contains("explode")) {
                                    String path = "/assets/ivf/sounds/" + name.substring(4) + ".ogg";
                                    InputStream file = LauncherGameTests.class.getResourceAsStream(path);
                                    if (file == null) {
                                       file = Thread.currentThread().getContextClassLoader().getResourceAsStream(path.substring(1));
                                    }

                                    if (file == null) {
                                       faults.append(path).append(" missing; ");
                                    } else {
                                       InputStream f = file;

                                       try {
                                          byte[] head = f.readNBytes(64);
                                          int at = -1;

                                          for (int i = 0; i + 11 < head.length; i++) {
                                             if (head[i] == 1 && head[i + 1] == 118 && head[i + 2] == 111 && head[i + 3] == 114) {
                                                at = i;
                                                break;
                                             }
                                          }

                                          if (at < 0 || head[at + 11] != 1) {
                                             faults.append(path).append(" not mono; ");
                                          }
                                       } catch (Throwable var25) {
                                          if (file != null) {
                                             try {
                                                f.close();
                                             } catch (Throwable var22) {
                                                var25.addSuppressed(var22);
                                             }
                                          }

                                          throw var25;
                                       }

                                       if (file != null) {
                                          file.close();
                                       }
                                    }
                                 } else {
                                    faults.append(event).append(" plays ").append(name).append("; ");
                                 }
                              }
                           }
                        }
                     }
                  }
               }

               if (sounds == null) {
                  System.out.println("IVF R145L sounds.json not on this classpath: families checked only");
               }

               return faults.toString();
            }

            var28 = "no weapon_fx_sounds.json";
         }

         return var28;
      } catch (RuntimeException | IOException var27) {
         faults.append(var27);
         return faults.toString();
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 160,
      batch = "ivf-towed-3"
   )
   public static void towTripodMissileStrikesTheHumvee(GameTestHelper h) {
      HumveeEntity vehicle = humvee(h);
      float[] before = new float[]{0.0F};
      TowedGunEntity[] gun = new TowedGunEntity[]{null};
      Player gunner = h.makeMockPlayer();
      gunner.getInventory().add(new ItemStack((ItemLike)WeaponItems.TOW_MISSILE.get()));
      h.runAtTickTime(30L, () -> {
         Vec3 c = centre(vehicle);
         double height = TowedGunEntity.TOW_ON_BASE.y + TowedGunEntity.TOW_PIVOT.y;
         Vec3 at = new Vec3(c.x, c.y - height, c.z - 18.0);
         air(h, at.add(-2.0, 0.0, -2.0), c.add(2.0, 2.0, -2.0));
         gun[0] = towed(h, (EntityType<TowedGunEntity>)LauncherRegistry.TOW_M220_ENTITY.get(), at, 0.0F);
         gun[0].setNoGravity(true);
         gunner.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
         h.assertTrue(gunner.startRiding(gun[0], true), "The gunner sits behind the sight");
         gun[0].lay(0.0F, 0.0F);
         gun[0].reload(gunner);
         h.assertTrue(gun[0].ammo() == 1 && gunner.getInventory().countItem((Item)WeaponItems.TOW_MISSILE.get()) == 0, "R loaded the missile from the inventory");
         before[0] = vehicle.hullHealth();
      });
      h.runAtTickTime(80L, () -> gun[0].setTrigger(true));
      h.runAtTickTime(83L, () -> gun[0].setTrigger(false));
      h.runAtTickTime(
         120L,
         () -> {
            try {
               h.assertTrue(gun[0].shots() == 1 && gun[0].ammo() == 0, "The missile was launched: shots " + gun[0].shots() + ", ammo " + gun[0].ammo());
               h.assertTrue(
                  vehicle.isRemoved() || vehicle.hullHealth() < before[0],
                  "The TOW got into the Humvee: hull "
                     + before[0]
                     + " -> "
                     + vehicle.hullHealth()
                     + ", bore "
                     + gun[0].bore()
                     + ", rounds in flight "
                     + MountedWeapons.rounds(h.getLevel())
               );
               h.succeed();
            } finally {
               MountedWeapons.dropRounds(gun[0]);
               gunner.stopRiding();
               gun[0].discard();
               vehicle.discard();
            }
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 40,
      batch = "ivf-towed-2"
   )
   public static void towedGunsAreWreckedAndPickedUp(GameTestHelper h) {
      ServerLevel level = h.getLevel();
      Player player = h.makeMockPlayer();
      player.setShiftKeyDown(true);
      int n = 0;

      for (EntityType<TowedGunEntity> type : List.of(
         (EntityType)LauncherRegistry.TOW_M220_ENTITY.get(),
         (EntityType)LauncherRegistry.MORTAR_2B14_ENTITY.get(),
         (EntityType)LauncherRegistry.MORTAR_2B11_ENTITY.get()
      )) {
         Vec3 at = Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(3 + 4 * n++, 2, 4)));
         TowedGunEntity wreck = towed(h, type, at, 0.0F);
         float full = wreck.health();
         h.assertTrue(full == wreck.kind().maxHealth, wreck.kind() + " stands whole: " + full);
         wreck.hurt(level.damageSources().generic(), 10.0F);
         h.assertTrue(wreck.health() < full && !wreck.isRemoved(), wreck.kind() + " is hurt: " + wreck.health());
         wreck.hurt(level.damageSources().explosion(null, null), 1000.0F);
         h.assertTrue(wreck.isRemoved(), wreck.kind() + " is wrecked by the blast");
         TowedGunEntity gun = towed(h, type, at.add(0.0, 0.0, 4.0), 0.0F);
         gun.hurt(level.damageSources().generic(), 20.0F);
         float health = gun.health();
         h.assertTrue(gun.interact(player, InteractionHand.MAIN_HAND).consumesAction() && gun.isRemoved(), gun.kind() + " is taken up");
         Item item = gun.item();
         Optional<ItemStack> stack = player.getInventory().items.stream().filter(s -> s.is(item)).findFirst();
         h.assertTrue(
            stack.isPresent() && Math.abs(stack.get().getTag().getFloat("Health") - health) < 0.001,
            gun.kind() + " is in the player's inventory with its health " + health
         );
         player.getInventory().clearContent();
      }

      h.succeed();
   }

   static {
      RocketEntity.trace = TRACE::add;
   }
}
