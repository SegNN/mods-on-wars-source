package ivf.forge.test;

import ivf.forge.vehicle.BallisticDamage;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.ModuleHits;
import ivf.forge.vehicle.MountedWeapons;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.HumveeDamage;
import ivf.humvee.HumveeVariant;
import ivf.humvee.HumveeWeaponSystem;
import ivf.humvee.PitBikeSpec;
import ivf.physics.body.BodyHandle;
import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiConsumer;
import java.util.function.DoubleSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("ivf")
@PrefixGameTestTemplate(false)
public final class VehicleDamageCrashGameTests {
   private VehicleDamageCrashGameTests() {
   }

   private static HumveeEntity spawn(GameTestHelper h, HumveeVariant variant, int x) {
      BlockPos base = h.absolutePos(BlockPos.ZERO);
      int y = base.getY() + 12;

      for (int dx = -4; dx <= 28; dx += 4) {
         for (int dz = -4; dz <= 16; dz += 4) {
            y = Math.max(y, h.getLevel().getHeight(Types.MOTION_BLOCKING, base.getX() + dx, base.getZ() + dz) + 8);
         }
      }

      HumveeEntity vehicle = HumveeEntity.spawn(h.getLevel(), base.getX() + x, y, base.getZ() + 6, 0.0F, variant, variant.liveries().get(0));
      h.assertTrue(vehicle != null, "Spawn " + variant);
      return vehicle;
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 20,
      batch = "ivf-crash-bike-blast"
   )
   public static void pitbikeBlastKeepsStandAndDamagesRealModulesAndWheels(GameTestHelper h) {
      HumveeEntity bike = spawn(h, HumveeVariant.PITBIKE, 6);

      try {
         VehicleWorld world = VehicleWorld.get(h.getLevel());
         Vec3 origin = world.root(bike).worldPoint(new Vec3(0.0, 0.7, 0.0));
         BallisticDamage.blast(bike, origin, 100000.0, h.getLevel().damageSources().generic());
         h.assertTrue(bike.damageState().broken(HumveeDamage.Part.ENGINE), "Blast damages the bike engine");
         h.assertTrue(bike.damageState().broken(HumveeDamage.Part.FUEL), "Blast damages the fuel tank");
         h.assertTrue(bike.rig().car().wheels().stream().noneMatch(bike.rig().car()::attached), "Both wheel mounts break");
         h.assertTrue(!bike.rig().detached("stand"), "The stand has no damage slot and remains a physical fixture");
         int broken = bike.damageState().brokenMask();
         BallisticDamage.blast(bike, origin, 100000.0, h.getLevel().damageSources().generic());
         h.assertTrue(
            bike.damageState().brokenMask() == broken && bike.hullHealth() == 400.0F, "Repeated blast handles detached wheels without changing hull reserve"
         );
         h.succeed();
      } finally {
         bike.discard();
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 40,
      batch = "ivf-crash-tow-bike"
   )
   public static void towHitsPitbikeAndDetonatesOnce(GameTestHelper h) {
      projectile(h, HumveeWeaponSystem.Weapon.TOW);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 40,
      batch = "ivf-crash-mk19-bike"
   )
   public static void mk19HitsPitbikeAndDetonatesOnce(GameTestHelper h) {
      projectile(h, HumveeWeaponSystem.Weapon.MK19);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 40,
      batch = "ivf-crash-orphan-tow"
   )
   public static void towStillHitsAfterLauncherAndShooterAreRemoved(GameTestHelper h) {
      projectile(h, HumveeWeaponSystem.Weapon.TOW, true);
   }

   private static void projectile(GameTestHelper h, HumveeWeaponSystem.Weapon weapon) {
      projectile(h, weapon, false);
   }

   private static void projectile(GameTestHelper h, HumveeWeaponSystem.Weapon weapon, boolean removeLauncher) {
      HumveeEntity launcher = spawn(h, HumveeVariant.M1036_TOW, 24);
      HumveeEntity bike = spawn(h, HumveeVariant.PITBIKE, 6);
      VehicleWorld world = VehicleWorld.get(h.getLevel());
      world.physics().freeze(bike.rig().physicalBodies());
      Vec3 point = world.root(bike).worldPoint(PitBikeSpec.ENGINE_CENTER);
      AtomicInteger impacts = new AtomicInteger();
      BiConsumer<HumveeEntity, MountedWeapons.Effect> previous = MountedWeapons.effects;
      MountedWeapons.effects = (vehicle, effect) -> {
         previous.accept(vehicle, effect);
         if (vehicle == launcher && effect.impact()) {
            impacts.incrementAndGet();
         }
      };
      Player shooter = h.makeMockPlayer();
      MountedWeapons.testRound(
         launcher, shooter, weapon, point.subtract(Vec3.Z.multiply(6.0)), Vec3.Z.multiply(weapon == HumveeWeaponSystem.Weapon.TOW ? 65.0 : 300.0)
      );
      if (removeLauncher) {
         launcher.discard();
         shooter.discard();
      }

      h.runAfterDelay(12L, () -> {
         try {
            h.assertTrue(impacts.get() == 1, "One actual " + weapon + " projectile impact: " + impacts.get());
            h.assertTrue(bike.damageState().brokenMask() != 0, "The projectile damages the bike");
            h.succeed();
         } finally {
            MountedWeapons.effects = previous;
            bike.discard();
            launcher.discard();
         }
      });
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 40,
      batch = "ivf-crash-all-variants"
   )
   public static void repeatedBlastsAcrossEveryWheeledVariant(GameTestHelper h) {
      for (HumveeVariant variant : HumveeVariant.values()) {
         HumveeEntity vehicle = spawn(h, variant, 6);

         try {
            Vec3 origin = VehicleWorld.get(h.getLevel()).root(vehicle).worldPoint(new Vec3(0.0, 1.0, 0.0));

            for (int i = 0; i < 3; i++) {
               BallisticDamage.blast(vehicle, origin, 1.0E7, h.getLevel().damageSources().generic());
            }

            h.assertTrue(vehicle.damageState().broken(HumveeDamage.Part.ENGINE), "Engine blast damage on " + variant);
            h.assertTrue(vehicle.rig().car().wheels().stream().noneMatch(vehicle.rig().car()::attached), "Detached wheels on " + variant);
         } finally {
            vehicle.discard();
         }
      }

      h.succeed();
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 20,
      batch = "ivf-crash-neighbour-blast"
   )
   public static void destroyedNeighbourExplodesBesideOccupiedPitbike(GameTestHelper h) {
      HumveeEntity bike = spawn(h, HumveeVariant.PITBIKE, 6);
      HumveeEntity neighbour = spawn(h, HumveeVariant.M1167, 9);
      Player driver = h.makeMockPlayer();
      Player passenger = h.makeMockPlayer();

      try {
         h.assertTrue(bike.mount(driver, 0) && bike.mount(passenger, 1), "Two riders on bike");
         neighbour.applyWeaponDamage(400.0F, h.getLevel().damageSources().generic());
         h.assertTrue(neighbour.isRemoved(), "Neighbour destroyed and detached from physics");
         h.assertTrue(Arrays.stream(bike.damageState().snapshot().energy()).sum() > 0.0, "Neighbour explosion reaches the occupied bike");
         bike.applyWeaponDamage(400.0F, h.getLevel().damageSources().generic());
         h.assertTrue(bike.isRemoved() && bike.getPassengers().isEmpty(), "Destroyed bike ejects both riders");
         h.succeed();
      } finally {
         driver.stopRiding();
         passenger.stopRiding();
         bike.discard();
         neighbour.discard();
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 20,
      batch = "ivf-crash-external-blast"
   )
   public static void externalExplosionDamagesPitbikeAndCanBeRepeated(GameTestHelper h) {
      HumveeEntity bike = spawn(h, HumveeVariant.PITBIKE, 6);

      try {
         DamageSource source = h.getLevel().damageSources().explosion(null, null);
         h.assertTrue(bike.hurt(source, 100.0F), "External explosion is accepted");
         h.assertTrue(bike.damageState().brokenMask() != 0, "External explosion damages real bike parts");
         bike.hurt(source, 100.0F);
         h.succeed();
      } finally {
         bike.discard();
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 20,
      batch = "ivf-crash-stopped-projectile"
   )
   public static void stoppedProjectileAtDamageAimPointHasAFiniteDirection(GameTestHelper h) {
      for (HumveeVariant variant : List.of(HumveeVariant.PITBIKE, HumveeVariant.M1167)) {
         HumveeEntity vehicle = spawn(h, variant, 6);
         Vec3 point = VehicleWorld.get(h.getLevel()).root(vehicle).worldPoint(new Vec3(0.0, 1.0, 0.0));
         Arrow arrow = new Arrow(h.getLevel(), point.x(), point.y(), point.z());
         arrow.setDeltaMovement(0.0, 0.0, 0.0);

         try {
            vehicle.hurt(h.getLevel().damageSources().arrow(arrow, h.makeMockPlayer()), 5.0F);
            h.assertTrue(!vehicle.isRemoved() && Float.isFinite(vehicle.hullHealth()), "Stopped projectile keeps vehicle state valid: " + variant);
         } finally {
            arrow.discard();
            vehicle.discard();
         }
      }

      h.succeed();
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 20,
      batch = "ivf-crash-unloaded-debris"
   )
   public static void chunkRemovalFreesDamagedBikeBodiesBeforeNextPhysicsTick(GameTestHelper h) {
      HumveeEntity keeper = spawn(h, HumveeVariant.M1167, 24);
      HumveeEntity bike = spawn(h, HumveeVariant.PITBIKE, 6);

      try {
         VehicleWorld world = VehicleWorld.get(h.getLevel());
         Vec3 origin = world.root(bike).worldPoint(PitBikeSpec.ENGINE_CENTER);
         BallisticDamage.blast(bike, origin, 100000.0, h.getLevel().damageSources().generic());
         List<BodyHandle> bodies = List.copyOf(bike.rig().bodies());
         bike.setRemoved(RemovalReason.UNLOADED_TO_CHUNK);
         bike.onRemovedFromWorld();
         h.assertTrue(!world.contains(bike), "Chunk removal detaches damaged bike immediately");

         for (BodyHandle body : bodies) {
            boolean released = false;

            try {
               world.physics().definition(body);
            } catch (IllegalArgumentException var13) {
               released = true;
            }

            h.assertTrue(released, "Native damaged-bike body released: " + body.id());
         }

         bike.onClientRemoval();
         bike.onClientRemoval();
         h.assertTrue(world.contains(keeper), "Repeated removal leaves other vehicles intact");
         h.succeed();
      } finally {
         bike.discard();
         keeper.discard();
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 300,
      batch = "ivf-crash-bike-fuel"
   )
   public static void fuelFireDestroysBikeAfterWheelsDetachAndRidersDismount(GameTestHelper h) {
      ServerLevel level = h.getLevel();
      BlockPos base = h.absolutePos(BlockPos.ZERO);
      ChunkPos centre = new ChunkPos(base.offset(6, 0, 6));
      ArrayList<ChunkPos> around = new ArrayList<>();
      ArrayList<ChunkPos> forced = new ArrayList<>();

      for (int dx = -1; dx <= 1; dx++) {
         for (int dz = -1; dz <= 1; dz++) {
            ChunkPos chunk = new ChunkPos(centre.x + dx, centre.z + dz);
            around.add(chunk);
            if (!level.getForcedChunks().contains(chunk.toLong())) {
               level.setChunkForced(chunk.x, chunk.z, true);
               forced.add(chunk);
            }
         }
      }

      Runnable unforce = () -> {
         for (ChunkPos chunkx : forced) {
            level.setChunkForced(chunkx.x, chunkx.z, false);
         }

         forced.clear();
      };
      VehicleTestTerrain.readyChunks(level);
      VehicleTestTerrain.whenReady(
         h,
         level,
         around,
         base.getY(),
         () -> {
            HumveeEntity bike = null;

            try {
               bike = spawn(h, HumveeVariant.PITBIKE, 6);
               Player driver = h.makeMockPlayer();
               Player passenger = h.makeMockPlayer();
               h.assertTrue(bike.mount(driver, 0) && bike.mount(passenger, 1), "Two riders before blast");
               VehicleWorld world = VehicleWorld.get(level);
               Vec3 origin = world.root(bike).worldPoint(PitBikeSpec.FUEL_CENTER);
               DoubleSupplier rolls = ModuleHits.rolls;
               ModuleHits.rolls = () -> 0.0;

               try {
                  BallisticDamage.blast(bike, origin, 100000.0, level.damageSources().generic());
               } finally {
                  ModuleHits.rolls = rolls;
               }

               driver.stopRiding();
               passenger.stopRiding();
               var finalBike = bike;
               h.runAfterDelay(
                  110L,
                  () -> {
                     try {
                        h.assertTrue(
                           finalBike.isRemoved() && !world.contains(finalBike),
                           "Fuel fire destroys bike and removes native bodies: hull "
                              + finalBike.hullHealth()
                              + " at "
                              + finalBike.blockPosition()
                              + ", ticking "
                              + level.isPositionEntityTicking(finalBike.blockPosition())
                              + ", held "
                              + world.held(finalBike)
                        );
                        h.assertTrue(finalBike.getPassengers().isEmpty(), "Riders stay dismounted after destruction");
                        h.succeed();
                     } finally {
                        finalBike.discard();
                        unforce.run();
                     }
                  }
               );
            } catch (Error | RuntimeException var13) {
               if (bike != null) {
                  bike.discard();
               }

               unforce.run();
               throw var13;
            }
         }
      );
   }
}
