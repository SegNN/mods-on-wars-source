package ivf.forge.test;

import io.netty.buffer.Unpooled;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.Bmp2Interaction;
import ivf.forge.vehicle.Bmp2Weapons;
import ivf.forge.vehicle.IvfSettings;
import ivf.forge.vehicle.MountedWeapons;
import ivf.forge.vehicle.TrackMode;
import ivf.forge.vehicle.TrackedAssembly;
import ivf.forge.vehicle.TrackedBallistics;
import ivf.forge.vehicle.TrackedNetwork;
import ivf.forge.vehicle.VehicleNetwork;
import ivf.forge.vehicle.VehicleRegistry;
import ivf.forge.vehicle.VehicleSettingsService;
import ivf.forge.vehicle.VehicleWorld;
import ivf.forge.vehicle.WeaponItems;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.tracks.Bmp2Boarding;
import ivf.physics.tracks.Bmp2Rig;
import ivf.physics.tracks.Bmp2Spec;
import ivf.physics.world.WorldSnapshot;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("ivf")
@PrefixGameTestTemplate(false)
public final class TrackedGameTests {
   private TrackedGameTests() {
   }

   private static Bmp2Entity spawn(GameTestHelper h) {
      BlockPos p = h.absolutePos(new BlockPos(6, 8, 6));
      Bmp2Entity v = Bmp2Entity.spawn(h.getLevel(), p.getX(), p.getY(), p.getZ(), 37.0F);
      h.assertTrue(v != null, "BMP-2 spawn");
      return v;
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 10,
      batch = "ivf-bmp2"
   )
   public static void unoccupiedCoversCloseImmediatelyAndAWrenchDoesNotOperateThem(GameTestHelper h) {
      Bmp2Entity v = spawn(h);
      Player p = h.makeMockPlayer();

      try {
         for (int i = 0; i < 10; i++) {
            v.crew().toggle(i);
         }

         for (int n = 0; n < 60; n++) {
            v.tick();
         }

         for (int i = 0; i < 10; i++) {
            v.crew().toggle(i);
         }

         v.tick();

         for (int i = 0; i < 10; i++) {
            h.assertTrue(v.crew().lid(i, 1.0) < 1.0, "Empty cover " + i + " closes on the first tick");
         }

         int mask = v.crew().mask();
         p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack((ItemLike)VehicleRegistry.WRENCH.get()));
         v.interact(p, InteractionHand.MAIN_HAND);
         h.assertTrue(v.crew().mask() == mask && v.getPassengers().isEmpty(), "Wrench interaction follows the Humvee rule");
         h.succeed();
      } finally {
         v.discard();
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 10,
      batch = "ivf-bmp2"
   )
   public static void sneakingWithTheWrenchPacksTheBmpIntoItsItemAndItIsPutDownAsItWas(GameTestHelper h) {
      Bmp2Entity v = spawn(h);
      Player p = h.makeMockPlayer();

      try {
         v.damageModule(TrackedBallistics.Module.ENGINE, 1.0E12);
         int mask = v.damageMask();
         h.assertTrue(mask != 0, "The engine module is damaged");
         BodyState root = v.assembly().owner().physics().state(v.rig().hull());
         Vec3 eye = root.worldPoint(new Vec3(5.0, 1.5, 0.0));
         Vec3 aim = root.worldPoint(new Vec3(0.0, 1.5, 0.0));
         p.setPos(eye.x(), eye.y() - p.getEyeHeight(), eye.z());
         double dx = aim.x() - eye.x();
         double dy = aim.y() - eye.y();
         double dz = aim.z() - eye.z();
         p.setYRot((float)Math.toDegrees(Math.atan2(-dx, dz)));
         p.setXRot((float)(-Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)))));
         DamageSource attack = h.getLevel().damageSources().playerAttack(p);
         p.setShiftKeyDown(true);
         p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
         h.assertTrue(!v.hurt(attack, 1.0F) && !v.isRemoved(), "A fist does not pack the vehicle");
         p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack((ItemLike)VehicleRegistry.WRENCH.get()));
         p.setShiftKeyDown(false);
         h.assertTrue(!v.hurt(attack, 1.0F) && !v.isRemoved(), "The wrench without sneaking does not pack it");
         p.setShiftKeyDown(true);
         h.assertTrue(v.hurt(attack, 1.0F) && v.isRemoved(), "Sneaking and punching with the wrench packs the BMP-2");
         ItemStack item = null;

         for (ItemStack stack : p.getInventory().items) {
            if (stack.is((Item)VehicleRegistry.BMP2_ITEM.get())) {
               item = stack;
            }
         }

         h.assertTrue(
            item != null && item.getTag() != null && item.getTag().getInt("IvfBmp2DamageMask") == mask, "The item holds the BMP-2 and its damage"
         );
         Bmp2Entity again = spawn(h);

         try {
            again.restoreStored(item.getTag());
            h.assertTrue(again.damageMask() == mask, "The damage comes back with the vehicle");
         } finally {
            again.discard();
         }

         h.succeed();
      } finally {
         if (!v.isRemoved()) {
            v.discard();
         }
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 10,
      batch = "ivf-bmp2"
   )
   public static void boardingRequiresAnOpenEntryAndAnActualRayThroughItsAperture(GameTestHelper h) {
      Bmp2Entity v = spawn(h);
      Player p = h.makeMockPlayer();

      try {
         BodyState root = v.assembly().owner().physics().state(v.rig().hull());
         Vec3 center = Bmp2Boarding.PORTALS.get(0).center();
         Vec3 eye = root.worldPoint(center.add(new Vec3(0.0, 1.5, 0.0)));
         p.setPos(eye.x(), eye.y() - p.getEyeHeight(), eye.z());
         p.setXRot(90.0F);
         v.interact(p, InteractionHand.MAIN_HAND);
         h.assertTrue(v.crew().open(0) && v.getPassengers().isEmpty(), "Closed lid opens instead of mounting through it");
         LinkedHashMap<String, BodyState> poses = new LinkedHashMap<>(v.assembly().owner().physics().snapshot().bodies());
         Bmp2Rig.Hatch panel = v.rig().hatches().get(0);
         BodyState original = poses.get(panel.body().id());
         Quat rotation = root.rotation().multiply(Quat.axisAngle(panel.spec().axis(), panel.spec().angle()));
         poses.put(panel.body().id(), new BodyState(original.position(), rotation, original.position(), Vec3.ZERO, Vec3.ZERO, true));

         for (int i = 0; i < 50; i++) {
            v.crew().tick();
         }

         Bmp2Interaction.Hit hit = Bmp2Interaction.pick(v, poses, eye, root.worldPoint(center.subtract(new Vec3(0.0, 2.0, 0.0))));
         h.assertTrue(hit != null && hit.seat() == 0, "The open aperture selects the driver, not nearby armour");
         v.crew().toggle(0);
         hit = Bmp2Interaction.pick(v, poses, eye, root.worldPoint(center.subtract(new Vec3(0.0, 2.0, 0.0))));
         h.assertTrue(hit == null || hit.seat() < 0, "An entry that is closing cannot accept another passenger");
         Vec3 side = root.worldPoint(new Vec3(4.0, 1.2, 2.45));
         hit = Bmp2Interaction.pick(v, poses, side, root.worldPoint(new Vec3(0.0, 1.2, 2.45)));
         h.assertTrue(hit != null && hit.seat() < 0, "Side armour cannot select any seat");
         h.succeed();
      } finally {
         p.stopRiding();
         v.discard();
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 10,
      batch = "ivf-bmp2"
   )
   public static void everyCrewSeatCanBeOccupiedAndOpenHatchLiftSurvivesSaveAndPacket(GameTestHelper h) {
      Bmp2Entity v = spawn(h);
      ArrayList<Player> crew = new ArrayList<>();

      try {
         for (int i = 0; i < 10; i++) {
            Player p = h.makeMockPlayer();
            crew.add(p);
            h.assertTrue(v.mount(p, i), "Seat " + i + " is accessible");
         }

         h.assertTrue(!v.mount(h.makeMockPlayer(), 0) && v.getPassengers().size() == 10, "No duplicate seats or eleventh passenger");
         Player outsider = h.makeMockPlayer();
         v.toggleSeatHatch(outsider);
         h.assertTrue(v.crew().mask() == 0, "An outsider cannot operate a seated hatch packet");
         v.toggleSeatHatch(crew.get(0));

         for (int i = 0; i < 50; i++) {
            v.tick();
         }

         v.positionPassengers();
         h.assertTrue(
            v.crew().mask() == 1 && Math.abs(v.seatAnchor(0).y() - Bmp2Spec.SEATS.get(0).y() - 0.55) < 1.0E-6, "Driver rises smoothly through the opening"
         );
         CompoundTag tag = v.saveWithoutId(new CompoundTag());
         h.assertTrue(tag.getInt("Hatches") == 1 && tag.getList("HatchTimes", 5).getFloat(0) == 50.0F, "Hatch state and motion persist");
         TrackedNetwork.State packet = v.assembly().packet(List.of());
         FriendlyByteBuf b = new FriendlyByteBuf(Unpooled.buffer());

         try {
            TrackedNetwork.encodeState(packet, b);
            TrackedNetwork.State read = TrackedNetwork.decodeState(b);
            h.assertTrue(read.seats().size() == 10 && read.hatches() == 1 && read.hatchTimes().get(0) == 50.0F, "All seats and hatch phase replicate");
         } finally {
            b.release();
         }

         h.succeed();
      } finally {
         for (Player p : crew) {
            p.stopRiding();
         }

         v.discard();
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 10,
      batch = "ivf-bmp2"
   )
   public static void externalHatchClickUsesTheActualPanelAndRejectsAnUnrelatedEyeRay(GameTestHelper h) {
      Bmp2Entity v = spawn(h);
      Player p = h.makeMockPlayer();

      try {
         BodyState root = v.assembly().owner().physics().state(v.rig().hull());
         Vec3 eye = root.worldPoint(new Vec3(0.94, 4.0, 2.6));
         p.setPos(eye.x(), eye.y() - p.getEyeHeight(), eye.z());
         p.setXRot(90.0F);
         p.setShiftKeyDown(true);
         Bmp2Interaction.Hit hit = Bmp2Interaction.target(v, p);
         h.assertTrue(hit != null && hit.hatch() == 0, "Eye ray selects the original driver lid");
         v.interactAt(p, net.minecraft.world.phys.Vec3.ZERO, InteractionHand.MAIN_HAND);
         h.assertTrue(v.crew().open(0), "Shift-right-click toggles the selected lid");
         p.setXRot(-90.0F);
         v.interactAt(p, net.minecraft.world.phys.Vec3.ZERO, InteractionHand.MAIN_HAND);
         h.assertTrue(v.crew().mask() == 1 && v.getPassengers().isEmpty(), "A forged hit position cannot operate or mount the vehicle");
         h.succeed();
      } finally {
         p.stopRiding();
         v.discard();
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 10,
      batch = "ivf-bmp2"
   )
   public static void fullHistoryPacketIsBoundedAndPreservesEveryPhysicalPart(GameTestHelper h) {
      Bmp2Entity v = spawn(h);

      try {
         TrackedAssembly assembly = v.assembly();
         WorldSnapshot snapshot = assembly.owner().physics().snapshot();
         TrackedNetwork.State packet = assembly.packet(List.of(snapshot));
         ArrayList<TrackedNetwork.Pose> frames = new ArrayList<>();
         TrackedNetwork.Pose first = packet.poses().get(0);

         for (int i = 0; i < 7; i++) {
            frames.add(new TrackedNetwork.Pose(i, first.velocity(), first.omega(), first.parts()));
         }

         TrackedNetwork.State original = new TrackedNetwork.State(v.getId(), v.getUUID(), frames, Map.of(UUID.randomUUID(), 1), true, false, 158, 5);
         FriendlyByteBuf b = new FriendlyByteBuf(Unpooled.buffer());

         try {
            TrackedNetwork.encodeState(original, b);
            h.assertTrue(b.readableBytes() < 4500, "Seven physical boundaries fit in 4.5 KB without per-shoe replication");
            TrackedNetwork.State decoded = TrackedNetwork.decodeState(b);
            h.assertTrue(
               decoded.poses().size() == 7
                  && decoded.seats().equals(original.seats())
                  && decoded.ammunition() == 158
                  && decoded.loads().equals(original.loads())
                  && decoded.reloads().equals(original.reloads())
                  && decoded.damage() == 5,
               "Telemetry and all substeps retained"
            );

            for (int n = 0; n < 7; n++) {
               for (int i = 0; i < first.parts().size(); i++) {
                  TrackedNetwork.Part expected = original.poses().get(n).parts().get(i);
                  TrackedNetwork.Part actual = decoded.poses().get(n).parts().get(i);
                  h.assertTrue(expected.position().subtract(actual.position()).length() < 0.002, "Root-relative part origin error under 2 mm");
                  h.assertTrue(
                     expected.rotation().rotate(Vec3.Z).subtract(actual.rotation().rotate(Vec3.Z)).length() < 2.0E-4, "Physical part orientation retained"
                  );
               }
            }

            h.assertTrue(!b.isReadable(), "No trailing packet data");
         } finally {
            b.release();
         }

         h.succeed();
      } finally {
         v.discard();
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 10,
      batch = "ivf-bmp2"
   )
   public static void gunnerReloadTakesOneBeltFromTheInventoryAndWaitsOutTheBeltChange(GameTestHelper h) {
      Bmp2Entity v = spawn(h);
      Player gunner = h.makeMockPlayer();
      Player driver = h.makeMockPlayer();

      try {
         h.assertTrue(v.mount(gunner, 1) && v.mount(driver, 0), "Gunner and driver seats");
         Bmp2Weapons w = v.weapons();
         Bmp2Weapons.Ammo AP = Bmp2Weapons.Ammo.AP;
         Bmp2Weapons.Ammo HE = Bmp2Weapons.Ammo.HE;
         CompoundTag tag = w.save();
         tag.putInt("AP", 3);
         tag.putInt("HE", 0);
         tag.putInt("PKT", 0);
         w.load(tag);
         long[] seq = new long[]{0L};
         BiConsumer<Integer, Boolean> gun = (ammo, fire) -> v.control(
            gunner, new TrackedNetwork.Controls(v.getId(), (long)(seq[0]++), 0.0F, 0.0F, false, false, false, 0.0F, 0.0F, fire, ammo, true)
         );
         gun.accept(0, false);
         h.assertTrue(w.reloadTicks(AP) == 0 && w.rounds(AP) == 3, "No belt in the inventory: no belt change");
         gunner.getInventory().add(new ItemStack((ItemLike)WeaponItems.AP30_BELT.get(), 2));
         gunner.getInventory().add(new ItemStack((ItemLike)WeaponItems.HE30_BELT.get(), 1));
         v.control(driver, new TrackedNetwork.Controls(v.getId(), 0L, 0.0F, 0.0F, true, false, false, 0.0F, 0.0F, false, 0, true));
         h.assertTrue(
            w.reloadTicks(AP) == 0 && gunner.getInventory().countItem((Item)WeaponItems.AP30_BELT.get()) == 2, "The driver cannot change the gunner's belts"
         );
         gun.accept(0, false);
         h.assertTrue(
            w.reloadTicks(AP) == AP.reloadTicks && gunner.getInventory().countItem((Item)WeaponItems.AP30_BELT.get()) == 1 && w.rounds(AP) == 3,
            "One belt goes in; its rounds wait for the belt change"
         );
         gun.accept(0, true);
         h.assertTrue(gunner.getInventory().countItem((Item)WeaponItems.AP30_BELT.get()) == 1, "A belt being changed takes no second belt");
         v.tick();
         h.assertTrue(w.rounds(AP) == 3 && w.reloadTicks(AP) == AP.reloadTicks - 1, "The feed being changed does not fire");
         v.control(gunner, new TrackedNetwork.Controls(v.getId(), (long)(seq[0]++), 0.0F, 0.0F, false, false, false, 0.0F, 0.0F, false, 1, true));
         h.assertTrue(
            w.selected() == HE && w.reloadTicks(HE) == HE.reloadTicks && gunner.getInventory().countItem((Item)WeaponItems.HE30_BELT.get()) == 0,
            "The other box changes alongside"
         );
         Bmp2Weapons copy = new Bmp2Weapons();
         copy.load(w.save());
         h.assertTrue(copy.reloadTicks(AP) == w.reloadTicks(AP) && copy.reloadTicks(HE) == HE.reloadTicks, "A belt change survives saving");

         for (int i = 0; i < HE.reloadTicks; i++) {
            w.tick();
            copy.tick();
         }

         h.assertTrue(
            w.rounds(AP) == AP.capacity
               && w.rounds(HE) == HE.capacity
               && w.reloading() == 0
               && copy.rounds(AP) == AP.capacity
               && copy.rounds(HE) == HE.capacity,
            "Full loads after the belt changes"
         );
         gun.accept(0, false);
         h.assertTrue(w.reloadTicks(AP) == 0 && gunner.getInventory().countItem((Item)WeaponItems.AP30_BELT.get()) == 1, "A full load takes no belt");
         gun.accept(2, false);
         h.assertTrue(w.reloadTicks(Bmp2Weapons.Ammo.PKT) == 0, "No PKT belt: no belt change");
         gunner.getAbilities().instabuild = true;
         gun.accept(2, false);
         h.assertTrue(w.reloadTicks(Bmp2Weapons.Ammo.PKT) == Bmp2Weapons.Ammo.PKT.reloadTicks, "Creative refills free");
         TrackedNetwork.State packet = v.assembly().packet(List.of());
         h.assertTrue(packet.reloads().equals(w.reloads()) && packet.reloads().get(2) > 0, "The packet carries the belt changes");
         h.succeed();
      } finally {
         gunner.stopRiding();
         driver.stopRiding();
         v.discard();
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 10,
      batch = "ivf-bmp2"
   )
   public static void independentCrewSequencesAndPermissionsProtectCannon(GameTestHelper h) {
      Bmp2Entity v = spawn(h);
      Player driver = h.makeMockPlayer();
      Player gunner = h.makeMockPlayer();
      Player outsider = h.makeMockPlayer();

      try {
         h.assertTrue(v.mount(driver, 0) && v.mount(gunner, 1), "Independent driver and gunner seats");
         v.control(driver, new TrackedNetwork.Controls(v.getId(), 100L, 0.0F, 0.0F, true, false, false, 0.0F, 0.0F, false));
         v.control(gunner, new TrackedNetwork.Controls(v.getId(), 0L, 1.0F, 1.0F, false, true, false, 0.0F, 0.0F, true));
         h.assertTrue(v.running() && v.parking(), "Gunner cannot change driver controls or engine");
         int ammo = v.ammunition();
         v.tick();
         h.assertTrue(v.ammunition() == ammo - 1, "Gunner sequence zero remains valid after driver sequence 100");
         v.control(outsider, new TrackedNetwork.Controls(v.getId(), 999L, 0.0F, 0.0F, true, true, false, 0.0F, 0.0F, true));
         h.assertTrue(
            v.running() && !MountedWeapons.fireTracked(v, outsider) && !MountedWeapons.fireTracked(v, driver), "Unseated player and driver cannot fire cannon"
         );
         v.control(driver, new TrackedNetwork.Controls(v.getId(), 99L, 0.0F, 0.0F, true, true, false, 0.0F, 0.0F, false));
         h.assertTrue(v.running(), "Replayed driver packet rejected");
         v.control(driver, new TrackedNetwork.Controls(v.getId(), 101L, 0.0F, 0.0F, true, true, false, 0.0F, 0.0F, false));
         h.assertTrue(!v.running(), "Fresh driver engine command accepted");
         h.succeed();
      } finally {
         driver.stopRiding();
         gunner.stopRiding();
         v.discard();
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 10,
      batch = "ivf-bmp2"
   )
   public static void fullChainAndModuleFailuresSurviveReloadAndUninitializedResave(GameTestHelper h) {
      Bmp2Entity v = spawn(h);
      Bmp2Entity fresh = null;

      try {
         v.damageModule(TrackedBallistics.Module.LEFT_TRACK, 6001.0);
         v.damageModule(TrackedBallistics.Module.ENGINE, 6001.0);
         v.damageModule(TrackedBallistics.Module.GUN, 9001.0);
         CompoundTag original = v.saveWithoutId(new CompoundTag());
         LinkedHashMap<String, BodyState> before = new LinkedHashMap<>();

         for (BodyHandle b : v.rig().bodies()) {
            before.put(b.id(), v.assembly().owner().physics().state(b));
         }

         v.discard();
         fresh = new Bmp2Entity((EntityType<? extends Bmp2Entity>)VehicleRegistry.BMP2.get(), h.getLevel());
         fresh.load(original);
         CompoundTag resaved = fresh.saveWithoutId(new CompoundTag());
         h.assertTrue(original.getCompound("Physics").equals(resaved.getCompound("Physics")), "Immediate resave cannot erase an uninitialized chain");
         h.getLevel().addFreshEntity(fresh);
         Bmp2Rig rig = fresh.rig();
         h.assertTrue(fresh.damageMask() == 13, "Per-module failures persist without hull HP");

         for (BodyHandle b : rig.bodies()) {
            BodyState prior = before.get(b.id());
            BodyState after = fresh.assembly().owner().physics().state(b);
            h.assertTrue(
               prior != null
                  && after.position().subtract(prior.position()).length() < 1.0E-6
                  && after.linearVelocity().subtract(prior.linearVelocity()).length() < 1.0E-6,
               "Full rigid-body state restored before first tick"
            );
         }

         h.assertTrue(rig.pinError() < 1.0E-5, "Restored hinge anchors remain closed");
         h.succeed();
      } finally {
         v.discard();
         if (fresh != null) {
            fresh.discard();
         }
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 10,
      batch = "ivf-bmp2"
   )
   public static void exactArmorQueriesFindTheInternalEngineAndIgnoreEmptyAir(GameTestHelper h) {
      Bmp2Entity v = spawn(h);

      try {
         BodyState root = v.assembly().owner().physics().state(v.rig().hull());
         TrackedBallistics query = v.assembly().ballistics();
         List<TrackedBallistics.Hit> hits = query.cast(root.worldPoint(new Vec3(-0.27963, 1.33862, 5.0)), root.worldPoint(new Vec3(-0.27963, 1.33862, 1.5)));
         h.assertTrue(hits.stream().anyMatch(hit -> hit.module() == TrackedBallistics.Module.ENGINE), "Engine exists behind the actual front plates");
         h.assertTrue(
            hits.stream().filter(hit -> hit.module() == TrackedBallistics.Module.STRUCTURE).findFirst().map(hit -> hit.thicknessMm() == 19.0).orElse(false),
            "The first plate from the front is the 19 mm lower glacis"
         );
         h.assertTrue(
            query.cast(root.worldPoint(new Vec3(0.0, 5.0, -8.0)), root.worldPoint(new Vec3(0.0, 5.0, 8.0))).isEmpty(), "No vehicle-wide phantom armor box"
         );
         h.succeed();
      } finally {
         v.discard();
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 10,
      batch = "ivf-bmp2"
   )
   public static void oldTrackInventoryRebuildsAClosedChainOnceAndThenRestoresExactly(GameTestHelper h) {
      Bmp2Entity v = spawn(h);
      Bmp2Entity fresh = null;
      Bmp2Entity again = null;

      try {
         CompoundTag tag = v.saveWithoutId(new CompoundTag());
         CompoundTag poses = tag.getCompound("Physics");

         for (String key : new ArrayList<>(poses.getAllKeys())) {
            if (key.equals("/barrel") || key.startsWith("/link/") && Integer.parseInt(key.substring(key.lastIndexOf(47) + 1)) >= 53) {
               poses.remove(key);
            }
         }

         CompoundTag oldHull = poses.getCompound("/hull");
         double oldY = oldHull.getDouble("py");
         Quat rolled = Quat.axisAngle(Vec3.Z, Math.PI);
         oldHull.putDouble("qx", rolled.x());
         oldHull.putDouble("qy", rolled.y());
         oldHull.putDouble("qz", rolled.z());
         oldHull.putDouble("qw", rolled.w());
         v.discard();
         fresh = new Bmp2Entity((EntityType<? extends Bmp2Entity>)VehicleRegistry.BMP2.get(), h.getLevel());
         fresh.load(tag);
         Bmp2Rig rig = fresh.rig();
         h.assertTrue(
            rig.lightweight() && rig.bodies().size() == 36 && rig.shoes().isEmpty(),
            "Legacy world migrates to wheel contacts and retains the source visual belt"
         );
         BodyState root = fresh.assembly().owner().physics().state(rig.hull());
         h.assertTrue(Math.abs(root.position().y() - oldY - 0.16) < 1.0E-6, "Inverted legacy vehicle is lifted in world space, never pushed into the ground");
         CompoundTag migrated = fresh.saveWithoutId(new CompoundTag());
         fresh.discard();
         again = new Bmp2Entity((EntityType<? extends Bmp2Entity>)VehicleRegistry.BMP2.get(), h.getLevel());
         again.load(migrated);
         BodyState restored = again.assembly().owner().physics().state(again.rig().hull());
         h.assertTrue(root.position().subtract(restored.position()).length() < 1.0E-6, "Migration height correction is not repeated on reload");
         h.succeed();
      } finally {
         if (again != null) {
            again.discard();
         }

         if (fresh != null) {
            fresh.discard();
         }

         v.discard();
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 10,
      batch = "ivf-bmp2"
   )
   public static void chainModeBuildsTheFullChainReplicatesItAndSwitchesBackKeepingTheHull(GameTestHelper h) {
      MinecraftServer server = h.getLevel().getServer();
      TrackMode original = VehicleSettingsService.tracks(server);
      Bmp2Entity v = null;
      Bmp2Entity fresh = null;

      try {
         h.assertTrue(VehicleSettingsService.applyTracks(server, TrackMode.CHAIN, "game test") || original == TrackMode.CHAIN, "The track mode is accepted");
         v = spawn(h);
         Bmp2Rig rig = v.rig();
         h.assertTrue(
            v.chain() && !rig.lightweight() && rig.shoes().size() == 170 && rig.bodies().size() == Bmp2Rig.bodyCount(false),
            "Chain mode builds 170 shoes on their own pins"
         );
         h.assertTrue(rig.pinError() < 1.0E-5, "The assembled chain is closed");
         TrackedNetwork.State packet = v.assembly().packet(List.of());
         FriendlyByteBuf b = new FriendlyByteBuf(Unpooled.buffer());

         try {
            TrackedNetwork.encodeState(packet, b);
            int size = b.readableBytes();
            TrackedNetwork.State read = TrackedNetwork.decodeState(b);
            h.assertTrue(
               read.poses().get(0).parts().size() == Bmp2Rig.bodyCount(false) && size < 16000,
               "Every shoe replicates inside one bounded packet (" + size + " bytes)"
            );
         } finally {
            b.release();
         }

         CompoundTag var22 = v.saveWithoutId(new CompoundTag());
         LinkedHashMap var23 = new LinkedHashMap();

         for (BodyHandle body : v.rig().bodies()) {
            var23.put(body.id(), v.assembly().owner().physics().state(body));
         }

         v.discard();
         fresh = new Bmp2Entity((EntityType<? extends Bmp2Entity>)VehicleRegistry.BMP2.get(), h.getLevel());
         fresh.load(var22);
         h.getLevel().addFreshEntity(fresh);
         Bmp2Rig reloaded = fresh.rig();
         h.assertTrue(fresh.chain() && reloaded.shoes().size() == 170, "A saved chain reloads as a chain");

         for (BodyHandle body : reloaded.bodies()) {
            BodyState prior = (BodyState)var23.get(body.id());
            BodyState now = fresh.assembly().owner().physics().state(body);
            h.assertTrue(prior != null && now.position().subtract(prior.position()).length() < 1.0E-6, "Every shoe returns to its saved place");
         }

         v = fresh;
         fresh = null;
         VehicleWorld world = v.assembly().owner();
         BodyState before = world.physics().state(v.rig().hull());
         VehicleSettingsService.applyTracks(server, TrackMode.SIMPLE, "game test");
         world.tick();
         h.assertTrue(
            !v.chain() && v.rig().lightweight() && v.rig().bodies().size() == 36 && v.rig().shoes().isEmpty(), "Back to wheel contacts on the next tick"
         );
         BodyState after = world.physics().state(v.rig().hull());
         h.assertTrue(
            after.position().subtract(before.position()).length() < 0.1
               && after.rotation().rotate(Vec3.Z).subtract(before.rotation().rotate(Vec3.Z)).length() < 0.01,
            "The hull keeps its place and heading"
         );
         VehicleSettingsService.applyTracks(server, TrackMode.CHAIN, "game test");
         world.tick();
         h.assertTrue(
            v.chain() && v.rig().shoes().size() == 170 && world.physics().state(v.rig().hull()).position().subtract(before.position()).length() < 0.2,
            "...and forth again, on the same spot"
         );
         h.succeed();
      } finally {
         VehicleSettingsService.applyTracks(server, original, "game test");
         if (fresh != null) {
            fresh.discard();
         }

         if (v != null) {
            v.discard();
         }
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 10,
      batch = "ivf-bmp2"
   )
   public static void trackModeIsSavedAndTheMenuRequestIsValidated(GameTestHelper h) {
      MinecraftServer server = h.getLevel().getServer();
      TrackMode original = VehicleSettingsService.tracks(server);
      boolean guard = IvfSettings.get(server).guard();

      try {
         VehicleSettingsService.applyTracks(server, TrackMode.CHAIN, "game test");
         IvfSettings.get(server).setGuard(false);
         CompoundTag tag = IvfSettings.get(server).save(new CompoundTag());
         IvfSettings loaded = IvfSettings.load(tag);
         h.assertTrue(loaded.tracks() == TrackMode.CHAIN && !loaded.guard(), "The chain choice and the guard are saved");
         h.assertTrue(
            IvfSettings.load(new CompoundTag()).tracks() == TrackMode.SIMPLE && IvfSettings.load(new CompoundTag()).guard(),
            "A world without the file gets the simple tracks and the guard"
         );
         CompoundTag damaged = new CompoundTag();
         damaged.putString("TrackMode", "tank-treads");
         h.assertTrue(IvfSettings.load(damaged).tracks() == TrackMode.SIMPLE, "An unknown track mode is not a failure");
         boolean rejected = false;

         try {
            new VehicleNetwork.SetTracks(5);
         } catch (IllegalArgumentException var12) {
            rejected = true;
         }

         h.assertTrue(rejected, "A forged track index is rejected");
         FakePlayer player = FakePlayerFactory.getMinecraft(h.getLevel());
         h.assertTrue(
            !VehicleSettingsService.changeTracks(player, TrackMode.SIMPLE) && VehicleSettingsService.tracks(server) == TrackMode.CHAIN,
            "A player who is not an operator cannot change the tracks"
         );
         h.succeed();
      } finally {
         IvfSettings.get(server).setGuard(guard);
         VehicleSettingsService.applyTracks(server, original, "game test");
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 10,
      batch = "ivf-bmp2"
   )
   public static void removalCallbacksReleaseBodiesBeforeSameUuidRespawn(GameTestHelper h) {
      Bmp2Entity v = spawn(h);
      Bmp2Entity fresh = null;

      try {
         CompoundTag tag = v.saveWithoutId(new CompoundTag());
         v.onClientRemoval();
         h.assertTrue(!VehicleWorld.get(h.getLevel()).hasAuxiliary(v), "Client removal hook releases physics immediately");
         fresh = new Bmp2Entity((EntityType<? extends Bmp2Entity>)VehicleRegistry.BMP2.get(), h.getLevel());
         fresh.load(tag);
         fresh.assembly();
         h.assertTrue(fresh.rig().bodies().size() == 36, "Same UUID can construct its replacement assembly");
         h.succeed();
      } finally {
         if (fresh != null) {
            fresh.discard();
         }

         v.discard();
      }
   }
}
