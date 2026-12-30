package ivf.forge.test;

import io.netty.buffer.Unpooled;
import ivf.forge.vehicle.BallisticDamage;
import ivf.forge.vehicle.DamagePersistence;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.LingeringEffects;
import ivf.forge.vehicle.MountedWeapons;
import ivf.forge.vehicle.VehicleNetwork;
import ivf.forge.vehicle.VehicleRegistry;
import ivf.forge.vehicle.VehicleWorld;
import ivf.forge.vehicle.WeaponNetwork;
import ivf.humvee.HumveeDamage;
import ivf.humvee.HumveeLivery;
import ivf.humvee.HumveePicker;
import ivf.humvee.HumveeRig;
import ivf.humvee.HumveeVariant;
import ivf.humvee.HumveeWeaponSystem;
import ivf.physics.ballistics.ArmorBallistics;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import ivf.physics.vehicle.WheeledVehicle;
import ivf.physics.world.PhysicsWorld;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiConsumer;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("ivf")
@PrefixGameTestTemplate(false)
public final class BallisticsGameTests {
   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 10,
      batch = "ivf-ballistics-debris"
   )
   public static void projectileReleasesDoorWithDirectionalKickAndExactlyOneMetalEvent(GameTestHelper h) {
      HumveeEntity target = spawn(h, HumveeVariant.M1167_M2, 6);
      HumveeDamage.Part part = HumveeDamage.Part.HATCH2;
      PhysicsWorld world = VehicleWorld.get(h.getLevel()).physics();
      HumveeRig.Door door = target.rig().doors().stream().filter(d -> d.spec().mesh().equals(part.id)).findFirst().orElseThrow();
      Vec3 point = world.state(door.body()).position();
      Vec3 direction = new Vec3(-1.0, 0.12, 0.3).normalized();
      ArrayList<MountedWeapons.Effect> events = new ArrayList<>();
      BiConsumer<HumveeEntity, MountedWeapons.Effect> previous = MountedWeapons.effects;
      MountedWeapons.effects = (vehicle, effect) -> {
         if (vehicle == target && effect.hitKind() == 4) {
            events.add(effect);
         }
      };

      try {
         target.damageState().absorb(part, part.failureJoules - 1.0);
         HumveePicker.BallisticHit hit = new HumveePicker.BallisticHit(
            part, "test-door", 0.0, 0.0, point, Vec3.X.multiply(-1.0), Vec3.ZERO, ArmorBallistics.Material.STEEL, 20.0, false, false
         );
         ArmorBallistics.Projectile profile = BallisticDamage.profile(HumveeWeaponSystem.Weapon.M2);
         Vec3 incoming = direction.multiply(460.0);
         ArmorBallistics.Result result = ArmorBallistics.hit(profile, incoming, Vec3.ZERO, hit.normal(), hit.material(), hit.thicknessMm(), 0.0);
         BallisticDamage.apply(target, hit, result, incoming, profile, h.getLevel().damageSources().generic());
         BodyState state = world.state(door.body());
         h.assertTrue(
            target.rig().detached(part.id) && state.linearVelocity().length() > 3.0 && state.linearVelocity().dot(direction) > 3.0,
            "Door released with projectile-directed separation velocity"
         );
         h.assertTrue(state.angularVelocity().length() <= 18.1 && target.hullHealth() == 400.0F, "Bounded spin and no catastrophe damage");
         h.assertTrue(
            events.size() == 1
               && events.get(0).detachedPart() == part.ordinal()
               && !events.get(0).explosive()
               && events.get(0).blockState() == BallisticDamage.surfaceState(hit.material()),
            "One tear burst with the armor's metal material"
         );
         BallisticDamage.apply(target, hit, result, incoming, profile, h.getLevel().damageSources().generic());
         h.assertTrue(events.size() == 1, "Hitting an already detached door never repeats release effects");
         h.succeed();
      } finally {
         MountedWeapons.effects = previous;
         target.discard();
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 10,
      batch = "ivf-ballistics-blast-debris"
   )
   public static void blastKicksReleasedPartsAwayAndSharesTurretFailureEnergy(GameTestHelper h) {
      HumveeEntity target = spawn(h, HumveeVariant.M1167_M2, 6);
      VehicleWorld manager = VehicleWorld.get(h.getLevel());
      BodyState root = manager.root(target);
      Vec3 origin = root.worldPoint(new Vec3(2.0, 1.2, 0.0));
      ArrayList<MountedWeapons.Effect> events = new ArrayList<>();
      BiConsumer<HumveeEntity, MountedWeapons.Effect> previous = MountedWeapons.effects;
      MountedWeapons.effects = (vehicle, effect) -> {
         if (vehicle == target && effect.hitKind() == 4) {
            events.add(effect);
         }
      };

      try {
         BallisticDamage.blast(target, origin, 100000.0, h.getLevel().damageSources().generic());
         h.assertTrue(events.size() >= 4, "Blast released several independent physical parts");
         h.assertTrue(
            events.stream().map(e -> e.detachedPart()).distinct().count() == events.size(),
            "One event for every new part, including the gun released by turret failure"
         );

         for (MountedWeapons.Effect event : events) {
            h.assertTrue(
               event.velocity().length() <= 14.5 && event.velocity().dot(event.hit().subtract(origin)) > 0.0,
               "Blast kick is bounded and travels away from its origin"
            );
         }

         h.assertTrue(target.hullHealth() == 400.0F, "Localized blast strain leaves catastrophe reserve intact until fuel burns");
         h.succeed();
      } finally {
         MountedWeapons.effects = previous;
         target.discard();
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 40,
      batch = "ivf-ballistics-heat"
   )
   public static void towJetPenetratesRearArmorAndTheCarrierDetonatesOnlyOnce(GameTestHelper h) {
      HumveeEntity launcher = spawn(h, HumveeVariant.M1036_TOW, 20);
      HumveeEntity target = spawn(h, HumveeVariant.M1114, 6);
      VehicleWorld manager = VehicleWorld.get(h.getLevel());
      manager.physics().freeze(target.rig().physicalBodies());
      BodyState root = manager.root(target);
      Vec3 fuel = root.worldPoint(new Vec3(0.0, 0.52, -0.9));
      AtomicInteger impacts = new AtomicInteger();
      BiConsumer<HumveeEntity, MountedWeapons.Effect> previous = MountedWeapons.effects;
      MountedWeapons.effects = (vehicle, effect) -> {
         previous.accept(vehicle, effect);
         if (vehicle == launcher && effect.impact()) {
            impacts.incrementAndGet();
         }
      };
      MountedWeapons.testRound(launcher, h.makeMockPlayer(), HumveeWeaponSystem.Weapon.TOW, fuel.subtract(Vec3.Z.multiply(6.0)), Vec3.Z.multiply(65.0));
      h.runAfterDelay(12L, () -> {
         try {
            h.assertTrue(target.damageState().broken(HumveeDamage.Part.FUEL), "Bounded jet reaches fuel behind the armor");
            h.assertTrue(target.hitMarks().marks().stream().anyMatch(m -> m.kind() == 0), "The jet leaves a hole in the plate: " + target.hitMarks().marks());
            h.assertTrue(target.isRemoved() && target.hullHealth() == 0.0F, "A TOW that gets inside destroys the vehicle: " + target.hullHealth());
            h.assertTrue(impacts.get() == 1, "Carrier detonates once instead of continuing as a guided projectile");
            h.succeed();
         } finally {
            MountedWeapons.effects = previous;
            target.discard();
            launcher.discard();
         }
      });
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 80,
      batch = "ivf-ballistics-far"
   )
   public static void roundFromBeyondLoadedChunksArrivesAndItsBurstLingers(GameTestHelper h) {
      HumveeEntity launcher = spawn(h, HumveeVariant.M1167_MK19, 20);
      ServerLevel level = h.getLevel();
      BlockPos base = h.absolutePos(new BlockPos(6, 5, 8));
      double range = 400.0;
      int y = (int)launcher.getY() + 12;

      for (int dz = 0; dz <= range; dz += 8) {
         if (level.hasChunk(base.getX() >> 4, base.getZ() + dz >> 4)) {
            y = Math.max(y, level.getHeight(Types.MOTION_BLOCKING, base.getX(), base.getZ() + dz) + 12);
         }
      }

      Vec3 origin = new Vec3(base.getX() + 0.5, y, base.getZ() + range);
      ChunkPos far = new ChunkPos((int)origin.x() >> 4, (int)origin.z() >> 4);
      if (level.hasChunk(far.x, far.z)) {
         launcher.discard();
         throw new GameTestAssertException(
            "The grenade leaves from an unloaded chunk: "
               + far
               + " from the test at "
               + base
               + ", forced "
               + level.getForcedChunks().contains(far.toLong())
               + ", "
               + level.getChunkSource().getChunkDebugData(far)
         );
      } else {
         ArrayList<BlockPos> wall = new ArrayList<>();

         for (int dy = -4; dy <= 4; dy++) {
            for (int dx = -3; dx <= 3; dx++) {
               BlockPos b = new BlockPos(base.getX() + dx, y + dy, base.getZ());
               level.setBlockAndUpdate(b, Blocks.STONE.defaultBlockState());
               wall.add(b);
            }
         }

         double speed = HumveeWeaponSystem.forVariant(launcher.variant()).spec(HumveeWeaponSystem.Weapon.MK19).velocity();
         double time = (range - 1.0) / speed;
         ArrayList<MountedWeapons.Effect> impacts = new ArrayList<>();
         BiConsumer<HumveeEntity, MountedWeapons.Effect> previous = MountedWeapons.effects;
         int held = LingeringEffects.held(level);
         MountedWeapons.effects = (vehicle, effect) -> {
            previous.accept(vehicle, effect);
            if (vehicle == launcher && effect.impact()) {
               impacts.add(effect);
            }
         };
         MountedWeapons.testRound(launcher, h.makeMockPlayer(), HumveeWeaponSystem.Weapon.MK19, origin, new Vec3(0.0, 9.81 * time / 2.0, -speed));
         h.runAfterDelay(
            50L,
            () -> {
               try {
                  h.assertTrue(impacts.size() == 1, "One impact from the far grenade (" + impacts.size() + ")");
                  Vec3 hit = impacts.get(0).hit();
                  h.assertTrue(Math.abs(hit.z() - base.getZ() - 1.0) < 0.05 && impacts.get(0).explosive(), "It bursts on the face of the wall: " + hit);
                  h.assertTrue(
                     impacts.get(0).lingerTicks() > 0 && LingeringEffects.holds(level, impacts.get(0).projectile()),
                     "The burst is kept for players who come near later (held " + held + " -> " + LingeringEffects.held(level) + ")"
                  );
                  h.succeed();
               } finally {
                  MountedWeapons.effects = previous;
                  launcher.discard();

                  for (BlockPos b : wall) {
                     level.removeBlock(b, false);
                  }
               }
            }
         );
      }
   }

   private static HumveeEntity spawn(GameTestHelper h, HumveeVariant v, int x) {
      return spawn(h, v, x, 6);
   }

   private static HumveeEntity spawn(GameTestHelper h, HumveeVariant v, int x, int z) {
      BlockPos base = h.absolutePos(BlockPos.ZERO);
      int y = base.getY() + 5;

      for (int dx = -4; dx <= 32; dx += 4) {
         for (int dz = -4; dz <= 32; dz += 4) {
            y = Math.max(y, h.getLevel().getHeight(Types.MOTION_BLOCKING, base.getX() + dx, base.getZ() + dz) + 8);
         }
      }

      BlockPos p = h.absolutePos(new BlockPos(x, 5, z));
      HumveeEntity e = HumveeEntity.spawn(h.getLevel(), p.getX(), y, p.getZ(), 0.0F, v, HumveeLivery.SAND);
      h.assertTrue(e != null, "Ballistics fixture spawned " + v + " at " + p.getX() + "," + y + "," + p.getZ());
      return e;
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 40,
      batch = "ivf-ballistics-wheel"
   )
   public static void wheelHitsHaveTheSameResultAtFullAndNearlyZeroHullReserve(GameTestHelper h) {
      HumveeEntity launcher = spawn(h, HumveeVariant.M1167_M2, 25);
      HumveeEntity full = spawn(h, HumveeVariant.M1167, 6);
      HumveeEntity low = spawn(h, HumveeVariant.M1167, 14, 22);
      PhysicsWorld physics = VehicleWorld.get(h.getLevel()).physics();
      physics.freeze(full.rig().physicalBodies());
      physics.freeze(low.rig().physicalBodies());
      low.applyWeaponDamage(300.0F, h.getLevel().damageSources().generic());

      for (HumveeEntity target : List.of(full, low)) {
         HumveeDamage.Part part = HumveeDamage.Part.named(target.rig().car().wheels().get(0).definition().id());
         target.damageState().absorb(part, part.failureJoules * 0.85);
      }

      ArrayList<Integer> materials = new ArrayList<>();
      BiConsumer<HumveeEntity, MountedWeapons.Effect> previous = MountedWeapons.effects;
      MountedWeapons.effects = (vehicle, effect) -> {
         previous.accept(vehicle, effect);
         if (vehicle == launcher && effect.hitKind() == 2) {
            materials.add(effect.blockState());
         }
      };
      Player shooter = h.makeMockPlayer();

      for (HumveeEntity target : List.of(full, low)) {
         WheeledVehicle.Wheel wheel = target.rig().car().wheels().get(0);
         Vec3 point = VehicleWorld.get(h.getLevel()).physics().state(wheel.body()).position();

         for (int i = 0; i < 2; i++) {
            MountedWeapons.testRound(launcher, shooter, HumveeWeaponSystem.Weapon.M2, point.add(new Vec3(-1.0, 0.0, 0.0)), Vec3.X.multiply(460.0));
         }
      }

      h.runAfterDelay(
         5L,
         () -> {
            try {
               h.assertTrue(
                  full.damageState().brokenMask() == low.damageState().brokenMask() && full.damageState().brokenMask() != 0,
                  "HP never decides penetration or wheel failure"
               );
               h.assertTrue(
                  Math.abs(400.0F - full.hullHealth() - (100.0F - low.hullHealth())) < 0.001 && low.hullHealth() > 0.0F,
                  "The reserve left does not change what the rounds take: " + full.hullHealth() + " / " + low.hullHealth()
               );
               h.assertTrue(!full.rig().car().attached(full.rig().car().wheels().get(0)), "Wheel's native mount released");
               h.assertTrue(
                  materials.contains(Block.getId(Blocks.BLACK_WOOL.defaultBlockState())) && materials.stream().noneMatch(id -> id < 0),
                  "Real swept vehicle hits report rubber/armor material instead of air"
               );
               h.succeed();
            } finally {
               MountedWeapons.effects = previous;
               full.discard();
               low.discard();
               launcher.discard();
            }
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 40,
      batch = "ivf-ballistics-persistence"
   )
   public static void detachedTopologyAndLocalWearSurviveWireNbtAndPackedItem(GameTestHelper h) {
      HumveeEntity target = spawn(h, HumveeVariant.M1167_M2, 6);
      DamageSource source = h.getLevel().damageSources().generic();

      try {
         for (HumveeDamage.Part part : List.of(
            HumveeDamage.Part.LEFT_FRONT, HumveeDamage.Part.HATCH1, HumveeDamage.Part.GUN, HumveeDamage.Part.TURRET, HumveeDamage.Part.ENGINE
         )) {
            target.damagePart(part, 10000.0, source);
         }

         h.assertTrue(target.hullHealth() == 400.0F && !target.mainWeaponOperational(), "No HP drain; weapon disabled");
         VehicleWorld manager = VehicleWorld.get(h.getLevel());
         LinkedHashMap<String, BodyState> poses = new LinkedHashMap<>();

         for (BodyHandle body : target.rig().bodies()) {
            poses.put(body.id(), manager.physics().state(body));
         }

         VehicleNetwork.State state = new VehicleNetwork.State(
            target.getId(),
            target.getUUID(),
            0L,
            poses,
            Map.of(),
            false,
            0.0F,
            1,
            false,
            true,
            0.0F,
            0,
            false,
            target.variant(),
            target.livery(),
            0.0F,
            0.0F,
            target.damageState().brokenMask(),
            target.damageState().puncturedMask()
         );
         FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());

         try {
            VehicleNetwork.encodeState(state, buffer);
            VehicleNetwork.State decoded = VehicleNetwork.decodeState(buffer);
            h.assertTrue(
               decoded.broken() == state.broken() && decoded.punctured() == state.punctured() && decoded.bodies().keySet().equals(poses.keySet()),
               "Atomic topology and damage packet"
            );

            for (Entry<String, BodyState> pose : poses.entrySet()) {
               h.assertTrue(
                  pose.getValue().centerOfMass().subtract(decoded.bodies().get(pose.getKey()).centerOfMass()).length() < 1.0E-7, "Loose body COM on wire"
               );
            }
         } finally {
            buffer.release();
         }

         CompoundTag var22 = new CompoundTag();
         target.saveWithoutId(var22);
         HumveeEntity restored = new HumveeEntity((EntityType<? extends HumveeEntity>)VehicleRegistry.HUMVEE.get(), h.getLevel());
         restored.load(var22);
         restored.setUUID(UUID.randomUUID());
         h.assertTrue(
            restored.damageState().brokenMask() == target.damageState().brokenMask() && restored.damageState().absorbed(HumveeDamage.Part.GUN) == 10000.0,
            "NBT wear and failures"
         );
         h.assertTrue(var22.getCompound("IvfDebris").getAllKeys().size() == 4, "Actual loose poses persisted");
         ItemStack stack = new ItemStack(VehicleRegistry.vehicleItem(target.variant(), target.livery()));
         stack.getOrCreateTag().put("IvfStoredDamage", DamagePersistence.save(target.damageState()));
         restored.restoreStoredEquipment(stack);
         h.assertTrue(!restored.mainWeaponOperational(), "Packing cannot repair failed components");
         restored.discard();
         h.succeed();
      } finally {
         target.discard();
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 60,
      batch = "ivf-ballistics-glass"
   )
   public static void kineticRoundTraversesGlassAndRetainsDamageBehindIt(GameTestHelper h) {
      HumveeEntity launcher = spawn(h, HumveeVariant.M1167_M2, 20);
      Player shooter = h.makeMockPlayer();
      BlockPos p = h.absolutePos(new BlockPos(6, 7, 12));
      Cow target = (Cow)EntityType.COW.create(h.getLevel());
      target.setPos(p.getX() + 0.5, p.getY() - 0.7, p.getZ() + 2.5);
      target.setNoGravity(true);
      target.setNoAi(true);
      h.getLevel().addFreshEntity(target);
      h.getLevel().setBlockAndUpdate(p, Blocks.GLASS_PANE.defaultBlockState());
      float health = target.getHealth();
      MountedWeapons.testRound(
         launcher, shooter, HumveeWeaponSystem.Weapon.M2, new Vec3(p.getX() + 0.5, p.getY() + 0.5, p.getZ() - 3), Vec3.Z.multiply(460.0)
      );
      h.runAfterDelay(5L, () -> {
         try {
            h.assertTrue(target.getHealth() < health, "Residual projectile reaches a living target through glass");
            h.succeed();
         } finally {
            target.discard();
            launcher.discard();
            h.getLevel().removeBlock(p, false);
         }
      });
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 60,
      batch = "ivf-ballistics-ricochet"
   )
   public static void shallowSteelHitReflectsTowardASecondTarget(GameTestHelper h) {
      HumveeEntity launcher = spawn(h, HumveeVariant.M1167_M2, 20);
      Player shooter = h.makeMockPlayer();
      BlockPos p = h.absolutePos(new BlockPos(6, 7, 12));

      for (int x = -3; x <= 6; x++) {
         h.getLevel().setBlockAndUpdate(p.offset(x, 0, 0), Blocks.IRON_BLOCK.defaultBlockState());
      }

      Cow target = (Cow)EntityType.COW.create(h.getLevel());
      target.setPos(p.getX() + 3, p.getY() - 0.7, p.getZ() - 0.35);
      target.setNoGravity(true);
      target.setNoAi(true);
      h.getLevel().addFreshEntity(target);
      float health = target.getHealth();
      ArrayList<WeaponNetwork.ProjectileFrame> frames = new ArrayList<>();
      BiConsumer<HumveeEntity, WeaponNetwork.ProjectileFrame> previous = MountedWeapons.projectiles;
      MountedWeapons.projectiles = (vehicle, frame) -> {
         previous.accept(vehicle, frame);
         if (vehicle == launcher) {
            frames.add(frame);
         }
      };
      MountedWeapons.testRound(
         launcher,
         shooter,
         HumveeWeaponSystem.Weapon.M2,
         new Vec3(p.getX() - 2.3, p.getY() + 0.5, p.getZ() - 0.2),
         new Vec3(1.0, 0.0, 0.1).normalized().multiply(460.0)
      );
      h.runAfterDelay(
         5L,
         () -> {
            boolean var11 = false /* VF: Semaphore variable */;

            try {
               var11 = true;
               h.assertTrue(target.getHealth() < health, "Reflected round follows its new path and hits another target");
               h.assertTrue(
                  frames.stream()
                     .anyMatch(
                        f -> f.path().nodes().stream().anyMatch(n -> n.velocity().z() > 0.0) && f.path().nodes().stream().anyMatch(n -> n.velocity().z() < 0.0)
                     ),
                  "Actual sweep transmits incoming and reflected segments within the same tick: "
                     + frames.stream()
                        .map(
                           f -> f.age()
                              + ":"
                              + f.path()
                                 .nodes()
                                 .stream()
                                 .map(
                                    n -> String.format(
                                       Locale.ROOT,
                                       "(%.2f,%.2f,%.2f v%.1f)",
                                       n.point().x() - p.getX(),
                                       n.point().y() - p.getY(),
                                       n.point().z() - p.getZ(),
                                       n.velocity().z()
                                    )
                                 )
                                 .toList()
                        )
                        .toList()
                     + " iron="
                     + IntStream.rangeClosed(-3, 6).filter(xx -> h.getLevel().getBlockState(p.offset(xx, 0, 0)).is(Blocks.IRON_BLOCK)).count()
                     + " cow="
                     + String.format(
                        Locale.ROOT, "%.2f,%.2f,%.2f", target.getX() - p.getX(), target.getY() - p.getY(), target.getZ() - p.getZ()
                     )
                     + " hp="
                     + target.getHealth()
                     + "/"
                     + health
               );
               h.succeed();
               var11 = false;
            } finally {
               if (var11) {
                  MountedWeapons.projectiles = previous;
                  target.discard();
                  launcher.discard();

                  for (int x = -3; x <= 6; x++) {
                     h.getLevel().removeBlock(p.offset(x, 0, 0), false);
                  }
               }
            }

            MountedWeapons.projectiles = previous;
            target.discard();
            launcher.discard();

            for (int x = -3; x <= 6; x++) {
               h.getLevel().removeBlock(p.offset(x, 0, 0), false);
            }
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 160,
      batch = "ivf-ballistics-fuel"
   )
   public static void engineFailureLeavesHullIntactAndFuelFireUsesCatastropheReserve(GameTestHelper h) {
      HumveeEntity target = spawn(h, HumveeVariant.M1167, 6);
      DamageSource source = h.getLevel().damageSources().generic();
      target.rig().engine().start();
      target.damagePart(HumveeDamage.Part.ENGINE, 3000.0, source);
      h.assertTrue(target.hullHealth() == 400.0F && !target.rig().engine().running(), "Destroyed engine is a mobility kill, not an explosion");
      target.damagePart(HumveeDamage.Part.FUEL, 2000.0, source);
      h.runAfterDelay(110L, () -> {
         h.assertTrue(target.isRemoved() && target.hullHealth() == 0.0F, "Fuel fire consumes catastrophe reserve and explodes");
         h.succeed();
      });
   }
}
