package ivf.forge.test;

import io.netty.buffer.Unpooled;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.MountedWeapons;
import ivf.forge.vehicle.VehicleNetwork;
import ivf.forge.vehicle.VehicleRegistry;
import ivf.forge.vehicle.VehicleWorld;
import ivf.forge.vehicle.WeaponItems;
import ivf.forge.vehicle.WeaponNetwork;
import ivf.forge.vehicle.WeaponPersistence;
import ivf.humvee.HumveeDamage;
import ivf.humvee.HumveeLivery;
import ivf.humvee.HumveeRig;
import ivf.humvee.HumveeVariant;
import ivf.humvee.HumveeWeaponSystem;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import ivf.render.projectile.ProjectilePath;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("ivf")
@PrefixGameTestTemplate(false)
public final class ArmamentGameTests {
   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 10,
      batch = "ivf"
   )
   public static void projectileFrameRetainsRicochetCornerAndTerminalTiming(GameTestHelper h) {
      ProjectilePath path = new ProjectilePath(
         List.of(
            new ProjectilePath.Node(0.0, Vec3.ZERO, Vec3.Z.multiply(460.0)),
            new ProjectilePath.Node(0.3, Vec3.Z.multiply(7.0), Vec3.X.multiply(350.0)),
            new ProjectilePath.Node(0.8, new Vec3(8.0, 0.0, 7.0), Vec3.X.multiply(350.0))
         ),
         false
      );
      WeaponNetwork.ProjectileFrame packet = new WeaponNetwork.ProjectileFrame(UUID.randomUUID(), 123L, HumveeWeaponSystem.Weapon.M2.ordinal(), 4, 7200L, path);
      FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());

      try {
         WeaponNetwork.encodeProjectile(packet, buffer);
         WeaponNetwork.ProjectileFrame decoded = WeaponNetwork.decodeProjectile(buffer);
         h.assertTrue(packet.equals(decoded), "Flight packet preserves all collision corners and terminal timing");
         h.assertTrue(
            decoded.path().sample(0.5).direction().equals(Vec3.X) && !decoded.path().sample(0.9).visible(), "Renderer turns at impact and hides after stopping"
         );
         MountedWeapons.Effect effect = new MountedWeapons.Effect(
               UUID.randomUUID(),
               HumveeWeaponSystem.Weapon.SMOKE.ordinal(),
               Vec3.ZERO,
               Vec3.Z,
               Vec3.Y,
               new Vec3(1.0, 2.0, 3.0),
               true,
               false,
               123L,
               4,
               Vec3.Y,
               -1,
               0,
               false
            )
            .at(7200L);
         WeaponNetwork.encodeEffects(new WeaponNetwork.Effects(effect), buffer);
         MountedWeapons.Effect event = WeaponNetwork.decodeEffects(buffer).effect();
         h.assertTrue(event.equals(effect) && event.step() == 7200L && decoded.launch() == 7200L, "Effect and frame keep their physics steps");
      } finally {
         buffer.release();
      }

      h.succeed();
   }

   private ArmamentGameTests() {
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 45,
      batch = "ivf-tow"
   )
   public static void towNativeFlightWaitsForMotorThenFollowsSightAndKeepsAcceleratingAfterDismount(GameTestHelper h) {
      HumveeEntity vehicle = spawn(h, HumveeVariant.M1036_TOW);
      Player gunner = h.makeMockPlayer();
      h.assertTrue(vehicle.mount(gunner, 4), "TOW operator mount");
      Vec3 rootPosition = VehicleWorld.get(h.getLevel()).root(vehicle).position();
      Vec3 origin = new Vec3(rootPosition.x(), h.getLevel().getMaxBuildHeight() - 20, rootPosition.z());
      BlockPos base = BlockPos.containing(origin.x(), origin.y(), origin.z());
      ArrayList<ChunkPos> forced = new ArrayList<>();

      for (int x = -2; x <= 2; x++) {
         for (int z = -2; z <= 20; z++) {
            ChunkPos chunk = new ChunkPos((base.getX() >> 4) + x, (base.getZ() >> 4) + z);
            if (!h.getLevel().getForcedChunks().contains(chunk.toLong())) {
               h.getLevel().setChunkForced(chunk.x, chunk.z, true);
               forced.add(chunk);
            }

            h.getLevel().getChunk(chunk.x, chunk.z);
         }
      }

      ArrayList<WeaponNetwork.ProjectileFrame> frames = new ArrayList<>();
      BiConsumer<HumveeEntity, WeaponNetwork.ProjectileFrame> previous = MountedWeapons.projectiles;
      ArrayList<MountedWeapons.Effect> impacts = new ArrayList<>();
      BiConsumer<HumveeEntity, MountedWeapons.Effect> previousEffects = MountedWeapons.effects;
      MountedWeapons.effects = (v, e) -> {
         previousEffects.accept(v, e);
         if (v == vehicle && e.impact()) {
            impacts.add(e);
         }
      };
      MountedWeapons.projectiles = (v, f) -> {
         previous.accept(v, f);
         if (v == vehicle && f.weapon() == HumveeWeaponSystem.Weapon.TOW.ordinal()) {
            frames.add(f);
         }
      };
      vehicle.weaponControl(gunner, new WeaponNetwork.Controls(vehicle.getId(), 0L, HumveeWeaponSystem.Weapon.TOW, 40.0, 0.0F, false, false));
      h.runAtTickTime(5L, () -> {
         h.assertTrue(h.getLevel().hasChunk(base.getX() >> 4, base.getZ() >> 4), "Missile launch chunk ticket is active");
         MountedWeapons.testRound(vehicle, gunner, HumveeWeaponSystem.Weapon.TOW, origin, Vec3.Z.multiply(65.0));
      });
      h.runAtTickTime(27L, gunner::stopRiding);
      h.runAtTickTime(
         40L,
         () -> {
            try {
               h.assertTrue(
                  frames.size() >= 30,
                  "Native authoritative TOW flight continues, frames="
                     + frames.size()
                     + " first="
                     + (frames.isEmpty() ? null : frames.get(0))
                     + " impacts="
                     + impacts
               );

               for (WeaponNetwork.ProjectileFrame f : frames) {
                  Vec3 velocity = f.path().nodes().get(0).velocity();
                  if (f.age() < 3) {
                     h.assertTrue(velocity.subtract(Vec3.Z.multiply(65.0)).length() < 1.0E-9, "No guidance, gravity or acceleration before motor delay");
                  }

                  if (f.age() == 3) {
                     double pitch = Math.toDegrees(Math.asin(velocity.normalized().y()));
                     double yaw = Math.toDegrees(Math.atan2(velocity.x(), velocity.z()));
                     h.assertTrue(
                        Math.abs(pitch + 1.6) < 1.0E-5,
                        "Missile turns down toward the point under the gun sight at the QMP 1.6 degree rate: " + pitch + " (" + velocity + ")"
                     );
                     h.assertTrue(Math.abs(yaw) <= 1.6000100000000002, "QMP 1.6 degree yaw rate: " + yaw);
                  }

                  double expected = 65.0 + 168.33333333333334 * Math.max(0, Math.min(32, f.age() - 3 + 1)) / 32.0;
                  h.assertTrue(Math.abs(velocity.length() - expected) < 1.0E-5, "Motor continues after the operator leaves, age=" + f.age());
               }

               h.succeed();
            } finally {
               MountedWeapons.projectiles = previous;
               MountedWeapons.effects = previousEffects;
               gunner.stopRiding();
               vehicle.discard();
               forced.forEach(c -> h.getLevel().setChunkForced(c.x, c.z, false));
            }
         }
      );
   }

   private static HumveeEntity spawn(GameTestHelper h, HumveeVariant variant) {
      BlockPos p = h.absolutePos(new BlockPos(6, 5, 6));
      HumveeEntity e = HumveeEntity.spawn(h.getLevel(), p.getX(), p.getY(), p.getZ(), 0.0F, variant, HumveeLivery.SAND);
      h.assertTrue(e != null, "Variant spawn");
      return e;
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 80,
      batch = "ivf-armament"
   )
   public static void aVehicleWithItsGunShotOffStaysOnTheCompactWire(GameTestHelper h) {
      for (HumveeVariant variant : HumveeVariant.humvees()) {
         if (variant.armed()) {
            HumveeEntity vehicle = spawn(h, variant);

            try {
               vehicle.damagePart(HumveeDamage.Part.GUN, 10000.0, h.getLevel().damageSources().generic());
               vehicle.damagePart(HumveeDamage.Part.TURRET, 10000.0, h.getLevel().damageSources().generic());
               HumveeRig rig = vehicle.rig();
               LinkedHashMap<String, BodyState> poses = new LinkedHashMap<>();

               for (BodyHandle body : rig.bodies()) {
                  poses.put(body.id(), VehicleWorld.get(h.getLevel()).physics().state(body));
               }

               h.assertTrue(
                  rig.detachedWeapon(HumveeDamage.Part.GUN) != null && rig.detachedWeapon(HumveeDamage.Part.TURRET) != null,
                  "The gun and the turret are loose bodies " + variant
               );
               VehicleNetwork.State packet = new VehicleNetwork.State(
                  vehicle.getId(),
                  vehicle.getUUID(),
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
                  variant,
                  HumveeLivery.SAND,
                  0.0F,
                  0.0F,
                  vehicle.damageState().brokenMask(),
                  vehicle.damageState().puncturedMask()
               );
               FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());

               try {
                  VehicleNetwork.encodeState(packet, buffer);
                  int bytes = buffer.readableBytes();
                  VehicleNetwork.State decoded = VehicleNetwork.decodeState(buffer);
                  h.assertTrue(decoded.bodies().keySet().equals(poses.keySet()), "Every body comes " + variant);

                  for (Entry<String, BodyState> entry : poses.entrySet()) {
                     BodyState got = decoded.bodies().get(entry.getKey());
                     h.assertTrue(
                        got.position().subtract(entry.getValue().position()).length() < 1.0E-4
                           && got.centerOfMass().subtract(entry.getValue().centerOfMass()).length() < 1.0E-4,
                        "Pose and mass centre on the wire " + entry.getKey()
                     );
                  }

                  h.assertTrue(bytes < 64 * poses.size(), "The compact state: " + bytes + " bytes for " + poses.size() + " bodies " + variant);
               } finally {
                  buffer.release();
               }
            } finally {
               vehicle.discard();
            }
         }
      }

      h.succeed();
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 80,
      batch = "ivf-armament"
   )
   public static void allVariantsPreserveAppearanceCrewAndMassCentersOnWire(GameTestHelper h) {
      for (HumveeVariant variant : HumveeVariant.humvees()) {
         HumveeEntity vehicle = spawn(h, variant);

         try {
            HumveeRig rig = vehicle.rig();
            UUID uuid = vehicle.getUUID();
            LinkedHashMap<String, BodyState> poses = new LinkedHashMap<>();

            for (BodyHandle body : rig.bodies()) {
               poses.put(body.id(), VehicleWorld.get(h.getLevel()).physics().state(body));
            }

            Map<UUID, Integer> seats = variant.armed() ? Map.of(UUID.randomUUID(), 4) : Map.of();
            VehicleNetwork.State packet = new VehicleNetwork.State(
               vehicle.getId(),
               uuid,
               0L,
               poses,
               seats,
               false,
               0.0F,
               1,
               false,
               true,
               0.0F,
               (1 << variant.panels().size()) - 1,
               false,
               variant,
               HumveeLivery.SAND,
               0.7F,
               0.4F
            );
            FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());

            try {
               VehicleNetwork.encodeState(packet, buffer);
               VehicleNetwork.State decoded = VehicleNetwork.decodeState(buffer);
               h.assertTrue(
                  decoded.variant() == variant && decoded.livery() == HumveeLivery.SAND && decoded.seats().equals(seats),
                  "Appearance and fifth seat survive packet " + variant
               );

               for (Entry<String, BodyState> entry : poses.entrySet()) {
                  h.assertTrue(
                     entry.getValue().centerOfMass().subtract(decoded.bodies().get(entry.getKey()).centerOfMass()).length() < 1.0E-5,
                     "Variant mass origin on wire " + entry.getKey()
                  );
               }
            } finally {
               buffer.release();
            }

            CompoundTag var23 = new CompoundTag();
            vehicle.saveWithoutId(var23);
            HumveeEntity restored = new HumveeEntity((EntityType<? extends HumveeEntity>)VehicleRegistry.HUMVEE.get(), h.getLevel());
            restored.load(var23);
            h.assertTrue(restored.variant() == variant && restored.livery() == HumveeLivery.SAND, "Appearance survives NBT " + variant);
            h.assertTrue(VehicleRegistry.vehicleItem(variant, HumveeLivery.SAND) != null, "Variant item registered");
         } finally {
            vehicle.discard();
         }
      }

      h.succeed();
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 40,
      batch = "ivf-armament"
   )
   public static void onlyMountedGunnerCanControlMainWeaponAndSeatChangesReleaseTrigger(GameTestHelper h) {
      HumveeEntity vehicle = spawn(h, HumveeVariant.M1114_M2);
      Player driver = h.makeMockPlayer();
      Player gunner = h.makeMockPlayer();
      Player stranger = h.makeMockPlayer();

      try {
         h.assertTrue(vehicle.mount(driver, 0) && vehicle.mount(gunner, 4), "Driver and standing gunner can enter");
         h.assertTrue(vehicle.getControllingPassenger() == driver && vehicle.isGunner(gunner), "Independent crew roles");
         vehicle.weaponControl(stranger, new WeaponNetwork.Controls(vehicle.getId(), 0L, HumveeWeaponSystem.Weapon.M2, 0.0, 0.0F, true, false));
         vehicle.weaponControl(driver, new WeaponNetwork.Controls(vehicle.getId(), 0L, HumveeWeaponSystem.Weapon.M2, 0.0, 0.0F, true, false));
         long tick = h.getLevel().getGameTime();
         h.assertTrue(vehicle.weaponSystem().tick(tick, true).isEmpty(), "Outsider and driver cannot fire mounted gun");
         vehicle.weaponControl(gunner, new WeaponNetwork.Controls(vehicle.getId(), 1L, HumveeWeaponSystem.Weapon.M2, 0.0, 0.0F, true, false));
         h.assertTrue(vehicle.weaponSystem().tick(tick + 1L, true).isPresent(), "Validated gunner fires");
         h.assertTrue(vehicle.cycleSeat(gunner) && !vehicle.isGunner(gunner), "Gunner can leave station for a free seat");
         h.assertTrue(vehicle.weaponSystem().tick(tick + 10L, true).isEmpty(), "Held trigger cannot transfer to new occupant");
         HumveeWeaponSystem.Snapshot snapshot = vehicle.weaponSnapshot();
         FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());

         try {
            WeaponNetwork.State state = new WeaponNetwork.State(vehicle.getId(), vehicle.getUUID(), tick, snapshot);
            WeaponNetwork.encodeState(state, buffer);
            h.assertTrue(state.equals(WeaponNetwork.decodeState(buffer)), "Ammo, heat, aim and reload snapshot roundtrip");
         } finally {
            buffer.release();
         }

         h.succeed();
      } finally {
         driver.stopRiding();
         gunner.stopRiding();
         vehicle.discard();
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 20,
      batch = "ivf-armament"
   )
   public static void weaponStateIsSentOnChangeAndAsKeepAliveOnly(GameTestHelper h) {
      HumveeEntity vehicle = spawn(h, HumveeVariant.M1114_M2);

      try {
         HumveeWeaponSystem.Snapshot still = vehicle.weaponSnapshot();
         double yaw = vehicle.weaponSystem().continuousYaw();
         HumveeWeaponSystem.Snapshot moved = new HumveeWeaponSystem.Snapshot(
            still.selected(),
            still.ammo(),
            still.reserve(),
            still.reloadTicks(),
            still.cooldownTicks(),
            still.yaw() > 0.0F ? still.yaw() - 1.0F : still.yaw() + 1.0F,
            still.elevation(),
            still.heat(),
            still.overheated(),
            still.shots(),
            still.installedAmmo(),
            still.installedReloadTicks()
         );
         h.assertTrue(WeaponNetwork.plan(still, yaw, 100L, still, yaw, 101L) == 0, "An unchanged state is not repeated the next tick");
         h.assertTrue(WeaponNetwork.plan(still, yaw, 100L, still, yaw, 109L) == 0, "Nor before the keep-alive is due");
         h.assertTrue(WeaponNetwork.plan(still, yaw, 100L, still, yaw, 110L) == 1, "The keep-alive goes out");
         h.assertTrue(WeaponNetwork.plan(still, yaw, 100L, moved, yaw, 101L) == 1, "A change right after a send needs no hold state");
         h.assertTrue(WeaponNetwork.plan(still, yaw, 100L, moved, yaw, 105L) == 2, "A change after a quiet spell is preceded by the old state");
         h.assertTrue(WeaponNetwork.plan(still, yaw, 100L, still, yaw + 0.5, 105L) == 2, "A turning gun counts as a change");
         h.assertTrue(WeaponNetwork.plan(still, yaw, 100L, still, yaw, 100L) == 1, "Never silent twice in a tick");
         h.succeed();
      } finally {
         vehicle.discard();
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 40,
      batch = "ivf-armament"
   )
   public static void spentAmmoHealthAndReloadSurviveSaveAndPackedEquipment(GameTestHelper h) {
      HumveeEntity vehicle = spawn(h, HumveeVariant.M1046_TOW);
      HumveeWeaponSystem system = vehicle.weaponSystem();
      long tick = h.getLevel().getGameTime();

      try {
         system.control(0L, tick, HumveeWeaponSystem.Weapon.TOW, 0.0F, 0.0F, true, false);
         h.assertTrue(system.tick(tick, true).isPresent(), "One missile fired");
         vehicle.applyWeaponDamage(50.0F, h.getLevel().damageSources().generic());
         CompoundTag saved = new CompoundTag();
         vehicle.saveWithoutId(saved);
         HumveeEntity restored = new HumveeEntity((EntityType<? extends HumveeEntity>)VehicleRegistry.HUMVEE.get(), h.getLevel());
         restored.load(saved);
         h.assertTrue(
            restored.weaponSnapshot().ammo() == 0 && restored.weaponSnapshot().reserve() == 6 && restored.hullHealth() == vehicle.hullHealth(),
            "Spent ammunition and hull persist"
         );
         ItemStack stack = new ItemStack(VehicleRegistry.vehicleItem(vehicle.variant(), vehicle.livery()));
         stack.getOrCreateTag().put("IvfStoredWeapons", WeaponPersistence.save(system));
         stack.getOrCreateTag().putFloat("IvfStoredHealth", vehicle.hullHealth());
         restored.restoreStoredEquipment(stack);
         h.assertTrue(restored.weaponSnapshot().ammo() == 0 && restored.weaponSnapshot().reserve() == 6, "Packing cannot regenerate ammunition");
         h.succeed();
      } finally {
         vehicle.discard();
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 40,
      batch = "ivf-armament"
   )
   public static void oneInventorySmokeChargeAddsOneBankDeployment(GameTestHelper h) {
      HumveeEntity vehicle = spawn(h, HumveeVariant.M1114);
      Player driver = h.makeMockPlayer();

      try {
         h.assertTrue(vehicle.mount(driver, 0), "Unarmed armored driver mount");
         HumveeWeaponSystem system = vehicle.weaponSystem();
         system.restore(
            new HumveeWeaponSystem.Saved(
               HumveeWeaponSystem.Weapon.SMOKE,
               Map.of(HumveeWeaponSystem.Weapon.SMOKE, new HumveeWeaponSystem.Magazine(0, 0, 0, 0.0, 0.0F, false)),
               0.0F,
               0.0F,
               0L
            )
         );
         driver.getAbilities().instabuild = false;
         driver.getInventory().add(new ItemStack((ItemLike)WeaponItems.SMOKE_CHARGE.get(), 2));
         vehicle.weaponControl(driver, new WeaponNetwork.Controls(vehicle.getId(), 0L, HumveeWeaponSystem.Weapon.SMOKE, 0.0, 0.0F, false, true));
         MountedWeapons.serverTick(vehicle, system, driver);
         h.assertTrue(system.snapshot().reserve() == 1 && system.snapshot().reloadTicks() == 60, "A smoke item is one bank charge, not four");
         h.assertTrue(driver.getInventory().countItem((Item)WeaponItems.SMOKE_CHARGE.get()) == 1, "Exactly one smoke charge consumed");
         h.succeed();
      } finally {
         driver.stopRiding();
         vehicle.discard();
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 40,
      batch = "ivf-projectiles"
   )
   public static void sweptMachineGunRoundDamagesTargetAndLeavesLaunchVehicleIntact(GameTestHelper h) {
      HumveeEntity vehicle = spawn(h, HumveeVariant.M1167_M2);
      Player gunner = h.makeMockPlayer();
      h.assertTrue(vehicle.mount(gunner, 4), "Gunner mount");
      BodyState root = VehicleWorld.get(h.getLevel()).root(vehicle);
      HumveeWeaponSystem system = vehicle.weaponSystem();
      Vec3 muzzle = root.worldPoint(HumveeWeaponSystem.muzzle(vehicle.variant().weaponMount(), system.spec(HumveeWeaponSystem.Weapon.M2), 0.0F, 0.0F));
      Cow target = (Cow)EntityType.COW.create(h.getLevel());
      h.assertTrue(target != null, "Cow create");
      target.setPos(muzzle.x(), muzzle.y() - 0.7, muzzle.z() + 9.0);
      target.setNoGravity(true);
      h.getLevel().addFreshEntity(target);
      float health = target.getHealth();
      vehicle.weaponControl(gunner, new WeaponNetwork.Controls(vehicle.getId(), 0L, HumveeWeaponSystem.Weapon.M2, 0.0, 0.0F, true, false));
      MountedWeapons.serverTick(vehicle, system, gunner);
      h.runAtTickTime(3L, () -> {
         try {
            h.assertTrue(target.getHealth() < health, "Swept server projectile hits target");
            h.assertTrue(vehicle.hullHealth() == 400.0F, "Launch hull and own crew excluded");
            h.succeed();
         } finally {
            gunner.stopRiding();
            vehicle.discard();
            target.discard();
         }
      });
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 40,
      batch = "ivf-projectiles"
   )
   public static void stoneCoverStopsRoundBeforeLivingTarget(GameTestHelper h) {
      HumveeEntity vehicle = spawn(h, HumveeVariant.M1167_DSHK);
      Player gunner = h.makeMockPlayer();
      h.assertTrue(vehicle.mount(gunner, 4), "Gunner mount");
      BodyState root = VehicleWorld.get(h.getLevel()).root(vehicle);
      HumveeWeaponSystem system = vehicle.weaponSystem();
      Vec3 muzzle = root.worldPoint(HumveeWeaponSystem.muzzle(vehicle.variant().weaponMount(), system.spec(HumveeWeaponSystem.Weapon.DSHK), 0.0F, 0.0F));
      Cow target = (Cow)EntityType.COW.create(h.getLevel());
      h.assertTrue(target != null, "Cow create");
      target.setPos(muzzle.x(), muzzle.y() - 0.7, muzzle.z() + 9.0);
      target.setNoGravity(true);
      h.getLevel().addFreshEntity(target);
      float health = target.getHealth();
      BlockPos wall = BlockPos.containing(muzzle.x(), muzzle.y(), muzzle.z() + 5.0);

      for (int y = -1; y <= 1; y++) {
         for (int x = -1; x <= 1; x++) {
            h.getLevel().setBlockAndUpdate(wall.offset(x, y, 0), Blocks.STONE.defaultBlockState());
         }
      }

      BiConsumer<HumveeEntity, MountedWeapons.Effect> previous = MountedWeapons.effects;
      ArrayList<MountedWeapons.Effect> impacts = new ArrayList<>();
      MountedWeapons.effects = (v, e) -> {
         previous.accept(v, e);
         if (v == vehicle && e.impact()) {
            impacts.add(e);
         }
      };
      vehicle.weaponControl(gunner, new WeaponNetwork.Controls(vehicle.getId(), 0L, HumveeWeaponSystem.Weapon.DSHK, 0.0, 0.0F, true, false));
      MountedWeapons.serverTick(vehicle, system, gunner);
      h.runAtTickTime(
         3L,
         () -> {
            boolean var14 = false /* VF: Semaphore variable */;

            try {
               var14 = true;
               h.assertTrue(target.getHealth() == health, "Block sweep occludes living target");
               h.assertTrue(!impacts.isEmpty(), "Authoritative impact effects, count=" + impacts.size());
               h.assertTrue(
                  impacts.stream().map(MountedWeapons.Effect::projectile).distinct().count() == impacts.size(),
                  "Each server projectile emits one collision effect"
               );

               for (MountedWeapons.Effect effect : impacts) {
                  h.assertTrue(
                     effect.normal() != null
                        && effect.normal().equals(new Vec3(0.0, 0.0, -1.0))
                        && effect.blockState() == Block.getId(Blocks.STONE.defaultBlockState()),
                     "Exact hit face and original material reach particle client: " + effect
                  );
                  h.assertTrue(effect.projectile() > 0L && effect.age() > 0 && effect.hitKind() == 0, "Server projectile identity and hit kind");
                  h.assertTrue(effect.step() >= 0L, "Impact timed from the round's launch step");
               }

               h.succeed();
               var14 = false;
            } finally {
               if (var14) {
                  MountedWeapons.effects = previous;
                  gunner.stopRiding();
                  vehicle.discard();
                  target.discard();
                  int y = -1;

                  while (true) {
                     if (y > 1) {
                        ;
                     } else {
                        for (int x = -1; x <= 1; x++) {
                           h.getLevel().setBlockAndUpdate(wall.offset(x, y, 0), Blocks.AIR.defaultBlockState());
                        }

                        y++;
                     }
                  }
               }
            }

            MountedWeapons.effects = previous;
            gunner.stopRiding();
            vehicle.discard();
            target.discard();

            for (int y = -1; y <= 1; y++) {
               for (int x = -1; x <= 1; x++) {
                  h.getLevel().setBlockAndUpdate(wall.offset(x, y, 0), Blocks.AIR.defaultBlockState());
               }
            }
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 10,
      batch = "ivf"
   )
   public static void sourceParticlePacketRetainsMaterialFaceAndFlightWithoutInventingAnImpact(GameTestHelper h) {
      UUID uuid = UUID.randomUUID();

      for (MountedWeapons.Effect e : List.of(
         new MountedWeapons.Effect(
            uuid,
            HumveeWeaponSystem.Weapon.MK19.ordinal(),
            Vec3.ZERO,
            Vec3.Z,
            new Vec3(0.0, 0.0, 100.0),
            Vec3.Z,
            true,
            true,
            42L,
            7,
            Vec3.Y,
            Block.getId(Blocks.DIRT.defaultBlockState()),
            0,
            false
         ),
         new MountedWeapons.Effect(
            uuid, HumveeWeaponSystem.Weapon.TOW.ordinal(), Vec3.Z, Vec3.Z, new Vec3(0.0, 0.0, 100.0), null, false, false, 43L, 8, null, -1, 0, true
         ),
         new MountedWeapons.Effect(uuid, HumveeWeaponSystem.Weapon.M2.ordinal(), Vec3.ZERO, Vec3.Z, Vec3.ZERO, Vec3.Z, true, false, 44L, 1, null, -1, 1, false),
         new MountedWeapons.Effect(
            uuid, HumveeWeaponSystem.Weapon.DSHK.ordinal(), Vec3.ZERO, Vec3.Z, Vec3.ZERO, null, false, false, 45L, 0, null, -1, 0, false, 4
         ),
         new MountedWeapons.Effect(
            uuid,
            HumveeWeaponSystem.Weapon.M2.ordinal(),
            Vec3.ZERO,
            Vec3.X,
            Vec3.X.multiply(7.0),
            Vec3.ZERO,
            true,
            false,
            46L,
            0,
            Vec3.X,
            Block.getId(Blocks.IRON_BLOCK.defaultBlockState()),
            4,
            false,
            0,
            HumveeDamage.Part.HATCH2.ordinal()
         )
      )) {
         FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());

         try {
            WeaponNetwork.Effects packet = new WeaponNetwork.Effects(e);
            WeaponNetwork.encodeEffects(packet, buffer);
            h.assertTrue(packet.equals(WeaponNetwork.decodeEffects(buffer)), "Particle event roundtrip");
         } finally {
            buffer.release();
         }
      }

      h.succeed();
   }
}
