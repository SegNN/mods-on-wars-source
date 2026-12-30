package ivf.forge.test;

import com.mojang.authlib.GameProfile;
import io.netty.buffer.Unpooled;
import io.netty.channel.ChannelHandler;
import io.netty.channel.embedded.EmbeddedChannel;
import ivf.aircraft.ah1z.Ah1zArmament;
import ivf.aircraft.ah1z.Ah1zDamageModel;
import ivf.aircraft.ah1z.Ah1zPoints;
import ivf.aircraft.ah1z.Ah1zStores;
import ivf.aircraft.ah1z.Ah1zTss;
import ivf.aircraft.heli.Turboshaft;
import ivf.aircraft.stores.Loadout;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.ah1z.Ah1zAssembly;
import ivf.forge.aircraft.ah1z.Ah1zEntity;
import ivf.forge.aircraft.ah1z.Ah1zRegistry;
import ivf.forge.aircraft.ah1z.Ah1zWeaponNetwork;
import ivf.forge.aircraft.frame.AircraftHitboxes;
import ivf.forge.aircraft.frame.MtsAircraftHits;
import ivf.forge.aircraft.frame.MtsWeaponHit;
import ivf.forge.aircraft.loadout.LoadoutItems;
import ivf.forge.aircraft.loadout.StoreItem;
import ivf.forge.aircraft.weapons.AircraftBlast;
import ivf.forge.aircraft.weapons.AircraftLock;
import ivf.forge.aircraft.weapons.LaunchedWeapons;
import ivf.forge.vehicle.CrewProtection;
import ivf.forge.vehicle.VehicleRegistry;
import ivf.forge.vehicle.VehicleWorld;
import ivf.forge.vehicle.WeaponDamage;
import ivf.physics.ballistics.ArmorBallistics;
import ivf.physics.body.BodyState;
import ivf.physics.geometry.ConvexPolyhedron;
import ivf.physics.geometry.ShapeChild;
import ivf.physics.math.Vec3;
import java.lang.reflect.Constructor;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("ivf")
@PrefixGameTestTemplate(false)
public final class Ah1zWeaponsGameTests {
   private Ah1zWeaponsGameTests() {
   }

   private static void run(GameTestHelper h, int length, Consumer<Ah1zWeaponsGameTests.Rig> test) {
      BlockPos pad = VehicleTestTerrain.track(h, length, 0, false, 24);
      VehicleTestTerrain.whenReady(h, () -> {
         try (Ah1zWeaponsGameTests.Rig r = new Ah1zWeaponsGameTests.Rig(h, pad)) {
            test.accept(r);
            h.succeed();
         }
      });
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 600,
      batch = "ivf-ah1z-weapons-authority"
   )
   public static void frontGunnerOwnsWeaponsAndReplayCannotResumeAFireCommand(GameTestHelper h) {
      run(h, 40, r -> {
         ServerPlayer pilot = r.person(0);
         ServerPlayer gunner = r.person(1);
         ServerPlayer outside = r.person(-1);
         r.input(pilot, Ah1zTss.Weapon.M197, null, true, false, false, true);
         r.input(outside, Ah1zTss.Weapon.M197, null, true, false, false, true);
         r.tick();
         h.assertTrue(r.e.weapons().gunFired() == 0, "pilot and outsider cannot override a seated gunner");

         for (int n = 0; n < 40; n++) {
            r.input(gunner, Ah1zTss.Weapon.M197, null, true, false, false, true);
            r.tick();
         }

         int fired = r.e.weapons().gunFired();
         h.assertTrue(fired >= 16 && fired <= 26, "real M197 fires at 730 rpm after spinning up: " + fired);
         r.input(gunner, Ah1zTss.Weapon.M197, null, false, false, false, true);
         r.tick();
         r.e.weapons().input(gunner, new Ah1zWeaponNetwork.Input(r.e.getId(), 0L, 0.0F, 0.0F, 0, true, true, false, false, true));

         for (int n = 0; n < 6; n++) {
            r.tick();
         }

         h.assertTrue(r.e.weapons().gunFired() == fired, "replayed old packet cannot restart the trigger");
      });
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 600,
      batch = "ivf-ah1z-solo-weapons"
   )
   public static void soloPilotCanUseGunButSafeAndEmptyAmmoAreAuthoritative(GameTestHelper h) {
      run(h, 40, r -> {
         ServerPlayer pilot = r.person(0);

         for (int n = 0; n < 10; n++) {
            r.input(pilot, Ah1zTss.Weapon.M197, null, true, false, false, false);
            r.tick();
         }

         h.assertTrue(r.e.weapons().gunFired() == 0, "master SAFE blocks firing");

         for (int n = 0; n < 20; n++) {
            r.input(pilot, Ah1zTss.Weapon.M197, null, true, false, false, true);
            r.tick();
         }

         h.assertTrue(r.e.weapons().gunFired() > 5, "solo pilot has weapon control");
         CompoundTag saved = new CompoundTag();
         r.e.saveWithoutId(saved);
         Ah1zEntity loaded = (Ah1zEntity)((EntityType)Ah1zRegistry.AH1Z.get()).create(h.getLevel());
         h.assertTrue(loaded != null, "saved aircraft created");
         loaded.load(saved);
         h.assertTrue(loaded.weapons().gunRounds() == r.e.weapons().gunRounds(), "reload does not refill the cannon");
      });
   }

   private static Vec3 wall(Ah1zWeaponsGameTests.Rig r) {
      for (int x = 11; x <= 13; x++) {
         for (int y = 0; y <= 7; y++) {
            r.h.getLevel().setBlockAndUpdate(r.pad.offset(x, y, 140), Blocks.STONE.defaultBlockState());
         }
      }

      return new Vec3(r.pad.getX() + 12.5, r.pad.getY() + 3.5, r.pad.getZ() + 140);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 900,
      batch = "ivf-ah1z-hellfire-guidance"
   )
   public static void hellfireFollowsTheLaserAndRemovesOnlyOneRound(GameTestHelper h) {
      run(h, 180, r -> {
         ServerPlayer gunner = r.person(1);
         Vec3 goal = wall(r);
         r.e.hang(1, Loadout.Slot.full(Ah1zStores.HELLFIRE_X4));
         r.tick();
         double mass = r.e.mass();
         r.input(gunner, Ah1zTss.Weapon.HELLFIRE, goal, false, true, true, true);
         r.tick();
         h.assertTrue(r.e.weapons().designation() != null, "server acquired a visible laser point");
         r.input(gunner, Ah1zTss.Weapon.HELLFIRE, goal, true, false, true, true);
         r.tick();
         long id = r.e.weapons().lastLaunch();
         h.assertTrue(id >= 0L, "Hellfire launched");
         h.assertTrue(r.e.loadout().slot(1).rounds() == 3, "one of four rails is expended");
         h.assertTrue(Math.abs(mass - r.e.mass() - 45.4) < 0.1, "missile mass leaves the aircraft");

         for (int n = 0; n < 200 && LaunchedWeapons.fate(id) == LaunchedWeapons.Fate.FLYING; n++) {
            r.input(gunner, Ah1zTss.Weapon.HELLFIRE, goal, false, false, true, true);
            r.e.weapons().tick();
            LaunchedWeapons.advance(h.getLevel());
         }

         Vec3 end = LaunchedWeapons.end(id);
         h.assertTrue(end != null && end.subtract(goal).length() < 5.0, "live SAL guidance reaches the off-axis stone target: " + end);
      });
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 900,
      batch = "ivf-ah1z-hellfire-loss"
   )
   public static void laserOffStopsGuidanceInsteadOfRememberingTheTarget(GameTestHelper h) {
      run(h, 180, r -> {
         ServerPlayer gunner = r.person(1);
         Vec3 goal = wall(r);
         r.e.hang(1, Loadout.Slot.full(Ah1zStores.HELLFIRE_X4));
         r.input(gunner, Ah1zTss.Weapon.HELLFIRE, goal, false, true, true, true);
         r.tick();
         r.input(gunner, Ah1zTss.Weapon.HELLFIRE, goal, true, false, true, true);
         r.tick();
         long id = r.e.weapons().lastLaunch();
         h.assertTrue(id >= 0L, "Hellfire launched before losing light");
         r.input(gunner, Ah1zTss.Weapon.HELLFIRE, goal, false, false, false, true);
         r.e.weapons().tick();
         h.assertTrue(r.e.weapons().designation() == null, "laser light is gone");

         for (int n = 0; n < 720 && LaunchedWeapons.fate(id) == LaunchedWeapons.Fate.FLYING; n++) {
            LaunchedWeapons.advance(h.getLevel());
         }

         Vec3 end = LaunchedWeapons.end(id);
         h.assertTrue(end != null && end.subtract(goal).length() > 10.0, "unilluminated missile coasts past the off-axis target: " + end);
      });
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 600,
      batch = "ivf-ah1z-hellfire-inhibits"
   )
   public static void noLaserAndARealWallPreventAGuidedLaunch(GameTestHelper h) {
      run(h, 180, r -> {
         ServerPlayer gunner = r.person(1);
         Vec3 goal = wall(r);
         r.e.hang(1, Loadout.Slot.full(Ah1zStores.HELLFIRE_X4));
         r.input(gunner, Ah1zTss.Weapon.HELLFIRE, goal, true, true, false, true);
         r.tick();
         h.assertTrue(r.e.weapons().lastLaunch() < 0L, "no laser, no Hellfire release");

         for (int x = 4; x <= 8; x++) {
            for (int y = 0; y <= 7; y++) {
               h.getLevel().setBlockAndUpdate(r.pad.offset(x, y, 70), Blocks.STONE.defaultBlockState());
            }
         }

         r.input(gunner, Ah1zTss.Weapon.HELLFIRE, goal, false, false, true, true);
         r.tick();
         h.assertTrue(r.e.weapons().designation() == null, "closer solid wall masks the tracked laser point");
         r.input(gunner, Ah1zTss.Weapon.HELLFIRE, goal, true, false, true, true);
         r.tick();
         h.assertTrue(r.e.weapons().lastLaunch() < 0L, "masked target cannot launch a guided missile");
      });
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 900,
      batch = "ivf-ah1z-sidewinder"
   )
   public static void sidewinderUsesAnInfraredAirLockWithoutTheLaser(GameTestHelper h) {
      run(
         h,
         180,
         r -> {
            ServerPlayer gunner = r.person(1);
            Su25Entity target = Su25Entity.spawn(h.getLevel(), r.pad.getX() + 0.5, r.pad.getY() + 12, r.pad.getZ() + 150, 0.0F);
            h.assertTrue(target != null, "target Su-25");

            try {
               target.assembly().aircraft().airframe().startEngines(1.0);
               r.world.physics().freeze(target.assembly().bodies());
               r.e.hang(0, Loadout.Slot.full(Ah1zStores.AIM9));
               Vec3 at = target.trackPoint();
               r.input(gunner, Ah1zTss.Weapon.SIDEWINDER, at, false, true, false, true);
               r.tick();
               h.assertTrue(r.e.weapons().state().tracked() && r.e.weapons().state().visible(), "IR seeker acquires the real engine heat");
               r.input(gunner, Ah1zTss.Weapon.SIDEWINDER, at, true, false, false, true);
               r.tick();
               long id = r.e.weapons().lastLaunch();
               h.assertTrue(id >= 0L && r.e.loadout().slot(0).rounds() == 0, "AIM-9 leaves its wingtip rail without laser illumination");

               for (int n = 0; n < 150 && LaunchedWeapons.fate(id) == LaunchedWeapons.Fate.FLYING; n++) {
                  LaunchedWeapons.advance(h.getLevel());
               }

               h.assertTrue(
                  LaunchedWeapons.fate(id) == LaunchedWeapons.Fate.PROXIMITY || LaunchedWeapons.fate(id) == LaunchedWeapons.Fate.CONTACT,
                  "IR missile reaches the aircraft: " + LaunchedWeapons.fate(id)
               );
            } finally {
               target.discard();
            }
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 600,
      batch = "ivf-ah1z-ground-armament"
   )
   public static void inventoryStoresAndBeltWorkOnTheGroundAndPreserveRemainingRounds(GameTestHelper h) {
      run(h, 40, r -> {
         ServerPlayer person = r.person(-1);
         BodyState root = r.world.physics().state(r.e.assembly().fuselage());
         Vec3 point = root.worldPoint(Ah1zPoints.PYLONS.get(1)).add(new Vec3(0.0, -0.2, 0.0));
         person.setPos(point.x() + 1.0, point.y() - person.getEyeHeight(), point.z());
         person.setYRot(90.0F);
         person.setXRot(0.0F);
         person.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(LoadoutItems.item(Ah1zStores.HELLFIRE_X4)));
         h.assertTrue(r.e.interact(person, InteractionHand.MAIN_HAND).consumesAction(), "normal pylon interaction installs a launcher");
         h.assertTrue(r.e.loadout().slot(1).rounds() == 4 && person.getMainHandItem().isEmpty(), "survival consumes the store item");
         r.e.hang(1, new Loadout.Slot(Ah1zStores.HELLFIRE_X4, 2, 0.0));
         person.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack((ItemLike)VehicleRegistry.WRENCH.get()));
         r.e.interact(person, InteractionHand.MAIN_HAND);
         boolean returned = false;

         for (ItemStack stack : person.getInventory().items) {
            if (stack.getItem() instanceof StoreItem item && item.type() == Ah1zStores.HELLFIRE_X4) {
               returned |= StoreItem.slot(stack).rounds() == 2;
            }
         }

         h.assertTrue(returned && r.e.loadout().slot(1).empty(), "removal returns the partially spent launcher");
         CompoundTag empty = new CompoundTag();
         empty.putInt("Gun", 10);
         r.e.weapons().load(empty);
         person.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack((ItemLike)Ah1zRegistry.GUN_BELT.get()));
         r.e.interact(person, InteractionHand.MAIN_HAND);
         h.assertTrue(r.e.weapons().gunRounds() == 750 && person.getMainHandItem().isEmpty(), "physical belt item reloads and is consumed");
      });
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 600,
      batch = "ivf-ah1z-weapon-codec"
   )
   public static void boundedInputAndStatusRoundTrip(GameTestHelper h) {
      FriendlyByteBuf b = new FriendlyByteBuf(Unpooled.buffer());

      try {
         Ah1zWeaponNetwork.Input input = new Ah1zWeaponNetwork.Input(12, 99L, 45.0F, -20.0F, 1, true, true, true, true, true, true);
         Ah1zWeaponNetwork.encodeInput(input, b);
         h.assertTrue(input.equals(Ah1zWeaponNetwork.decodeInput(b)), "input codec including cage");
         b.clear();
         Ah1zWeaponNetwork.State state = new Ah1zWeaponNetwork.State(
            12, UUID.randomUUID(), 1, 650, 16, true, true, true, true, false, new Vec3(4.0, 80.0, 900.0), 45.0F, -20.0F, 0
         );
         Ah1zWeaponNetwork.encodeState(state, b);
         h.assertTrue(state.equals(Ah1zWeaponNetwork.decodeState(b)), "state codec");
         boolean rejected = false;

         try {
            new Ah1zWeaponNetwork.Input(1, 0L, Float.NaN, 0.0F, 0, true, true, false, false, true);
         } catch (IllegalArgumentException var9) {
            rejected = true;
         }

         h.assertTrue(rejected, "NaN aim rejected");
         h.succeed();
      } finally {
         b.release();
      }
   }

   private static Vec3 component(Ah1zWeaponsGameTests.Rig r, String prefix) {
      Ah1zAssembly a = r.e.assembly();
      Map<String, BodyState> poses = r.world.physics().snapshot().bodies();
      Vec3 aft = null;

      for (AircraftHitboxes.Region region : AircraftHitboxes.regions(r.e)) {
         if (region.id().startsWith(prefix)) {
            BodyState pose = AircraftHitboxes.place(r.e, region, poses.get(region.body().id()), 1.0);

            for (ShapeChild shape : region.spec().shapes()) {
               Vec3 centre = shape.shape() instanceof ConvexPolyhedron poly ? poly.center() : Vec3.ZERO;
               Vec3 point = pose.worldPoint(shape.position().add(shape.rotation().rotate(centre)));
               if (!prefix.equals("tail_boom")) {
                  return point;
               }

               if (aft == null || point.z() < aft.z()) {
                  aft = point;
               }
            }
         }
      }

      if (aft != null) {
         return aft;
      } else {
         throw new IllegalStateException("Missing component " + prefix);
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 600,
      batch = "ivf-ah1z-rotor-damage"
   )
   public static void hitsOnBothRotorDiscsDisableTheirActualFlightSystems(GameTestHelper h) {
      run(
         h,
         40,
         r -> {
            Vec3 main = component(r, "rotor").add(new Vec3(5.0, 0.0, 0.0));
            r.e.round(main, new Vec3(0.0, -800.0, 0.0), null, 110.0F, h.getLevel().damageSources().generic());
            Vec3 tail = component(r, "tail_rotor").add(new Vec3(0.0, 0.7, 0.0));
            r.e.round(tail, new Vec3(800.0, 0.0, 0.0), null, 50.0F, h.getLevel().damageSources().generic());
            h.assertTrue(!r.e.assembly().airframe().rotorIntact(), "main disc hit removes lift");
            h.assertTrue(
               !r.e.assembly().airframe().tailRotorIntact() && r.e.assembly().flightModel().model().tailRotorLost(), "tail disc hit removes anti-torque thrust"
            );
            CompoundTag packed = r.e.packedState();
            h.assertTrue(packed.getCompound("CombatDamage").getDouble("ROTOR") == 100.0, "packing keeps failed rotor reserve");
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 600,
      batch = "ivf-ah1z-cabin-hit"
   )
   public static void roundThroughTheFrontCabinWoundsItsGunnerInsteadOfGivingCrewImmunity(GameTestHelper h) {
      run(h, 40, r -> {
         Player pilot = h.makeMockPlayer();
         Player gunner = h.makeMockPlayer();
         pilot.setHealth(20.0F);
         gunner.setHealth(20.0F);
         h.getLevel().addFreshEntity(pilot);
         h.getLevel().addFreshEntity(gunner);
         r.e.mount(pilot, 0);
         r.e.mount(gunner, 1);
         r.tick();
         BodyState root = r.world.physics().state(r.e.assembly().fuselage());
         Vec3 at = r.e.seatPoint(root, 1).add(new Vec3(0.0, 0.5, 0.0));
         ArmorBallistics.Projectile profile = new ArmorBallistics.Projectile(0.008, 7.62, 800.0, 10.0, ArmorBallistics.Kind.KINETIC);
         r.e.round(at, new Vec3(800.0, 0.0, 0.0), profile, 10.0F, WeaponDamage.projectile(h.getLevel(), null, null));
         h.assertTrue(gunner.getHealth() < 20.0F, "intersected front crew member takes carried damage");
         h.assertTrue(pilot.getHealth() == 20.0F, "a front-cabin hit does not wound the rear pilot");
         pilot.discard();
         gunner.discard();
      });
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 900,
      batch = "ivf-ah1z-incoming-ir"
   )
   public static void infraredMissileProximityFuseDamagesAnActualAh1zTarget(GameTestHelper h) {
      run(
         h,
         180,
         r -> {
            Ah1zEntity target = Ah1zEntity.spawn(h.getLevel(), r.pad.getX() + 0.5, r.pad.getY() + 55, r.pad.getZ() + 140, 0.0F);
            h.assertTrue(target != null, "airborne AH-1Z target");

            try {
               target.assembly().flightModel().model().startEngines();
               r.world.physics().freeze(target.assembly().bodies());
               BodyState root = r.world.physics().state(r.e.assembly().fuselage());
               Vec3 from = root.worldPoint(Ah1zTss.SENSOR);
               Vec3 axis = target.trackPoint().subtract(from).normalized();
               long id = LaunchedWeapons.launch(
                  h.getLevel(),
                  new LaunchedWeapons.Launch(
                     r.e,
                     null,
                     Ah1zArmament.SIDEWINDER,
                     Ah1zArmament.AIM9_BLAST,
                     from.add(axis.multiply(6.0)),
                     axis,
                     axis.multiply(120.0),
                     AircraftLock.Lock.of(target, true),
                     Ah1zArmament.AIM9_SEEKER
                  )
               );

               for (int n = 0; n < 160 && LaunchedWeapons.fate(id) == LaunchedWeapons.Fate.FLYING; n++) {
                  LaunchedWeapons.advance(h.getLevel());
               }

               h.assertTrue(
                  LaunchedWeapons.fate(id) == LaunchedWeapons.Fate.PROXIMITY || LaunchedWeapons.fate(id) == LaunchedWeapons.Fate.CONTACT,
                  "IR missile reaches AH-1Z: " + LaunchedWeapons.fate(id)
               );
               h.assertTrue(target.damage().model().damage(Ah1zDamageModel.System.FUSELAGE) > 0.0, "real missile contact/proximity damages the target airframe");
            } finally {
               target.discard();
            }
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 600,
      batch = "ivf-ah1z-stinger-damage"
   )
   public static void qmpStingerStrengthVanillaExplosionActuallyDamagesTheAircraft(GameTestHelper h) {
      run(h, 40, r -> {
         Vec3 at = component(r, "nacelle-left").add(new Vec3(1.5, 0.0, 0.0));
         h.getLevel().explode(null, at.x(), at.y(), at.z(), 3.5F, false, ExplosionInteraction.NONE);
         double left = r.e.damage().model().damage(Ah1zDamageModel.System.ENGINE_LEFT);
         double right = r.e.damage().model().damage(Ah1zDamageModel.System.ENGINE_RIGHT);
         h.assertTrue(left > 5.0, "QMP Stinger strength 3.5 registers real explosion damage: " + left);
         h.assertTrue(left > right, "near engine is hurt more than the shielded far engine: " + left + " / " + right);
         h.assertTrue(h.getLevel().getBlockState(r.pad.below()).is(Blocks.STONE), "weapon does not destroy terrain");
      });
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 600,
      batch = "ivf-ah1z-igla-damage"
   )
   public static void qmpIglaStrengthExplosionAndSavedEngineFailureDoNotGiveImmunity(GameTestHelper h) {
      run(
         h,
         40,
         r -> {
            Vec3 at = component(r, "nacelle-right").add(new Vec3(-1.0, 0.0, 0.0));
            h.getLevel().explode(null, at.x(), at.y(), at.z(), 3.5F, false, ExplosionInteraction.NONE);
            h.assertTrue(r.e.damage().model().damage(Ah1zDamageModel.System.ENGINE_RIGHT) > 5.0, "Igla strength 3.5 reaches the right engine");
            r.e.damage().engineHit(1);
            CompoundTag saved = new CompoundTag();
            r.e.saveWithoutId(saved);
            Ah1zEntity loaded = (Ah1zEntity)((EntityType)Ah1zRegistry.AH1Z.get()).create(h.getLevel());
            h.assertTrue(loaded != null, "saved airframe");

            try {
               loaded.load(saved);
               loaded.setUUID(UUID.randomUUID());
               h.assertTrue(
                  loaded.damage().failed(Ah1zDamageModel.System.ENGINE_RIGHT) && loaded.damage().burning(1), "damage and individual fire survive save/load"
               );
               loaded.damage().apply();
               h.assertTrue(
                  loaded.assembly().flightModel().model().engine(1).phase() == Turboshaft.Phase.FAILED, "failed engine stays failed after rebuilding physics"
               );
            } finally {
               loaded.discard();
            }
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 600,
      batch = "ivf-ah1z-missile-blast"
   )
   public static void ownMissileBurstUsesTheSameAircraftDamageRoute(GameTestHelper h) {
      run(h, 40, r -> {
         Vec3 at = component(r, "nacelle-left").add(new Vec3(1.0, 0.0, 0.0));
         AircraftBlast.detonate(h.getLevel(), null, null, at, Ah1zArmament.AIM9_BLAST, 0.0, false);
         h.assertTrue(r.e.damage().model().damage(Ah1zDamageModel.System.ENGINE_LEFT) > 0.0, "native air-to-air warhead reaches AH-1Z components");
         double before = r.e.damage().model().damage(Ah1zDamageModel.System.WING_RIGHT);
         r.e.blast(at.add(new Vec3(100.0, 0.0, 0.0)), 100.0, 6.0, h.getLevel().damageSources().generic());
         h.assertTrue(before == r.e.damage().model().damage(Ah1zDamageModel.System.WING_RIGHT), "out-of-radius miss adds no damage");
      });
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 600,
      batch = "ivf-ah1z-component-rounds"
   )
   public static void cannonHitsTailHitboxesAndOneRoundCannotChargeTheHullTwice(GameTestHelper h) {
      run(h, 40, r -> {
         WeaponDamage.Source source = WeaponDamage.projectile(h.getLevel(), null, null);
         Vec3 at = component(r, "tail_boom");
         ArmorBallistics.Projectile profile = new ArmorBallistics.Projectile(0.1, 20.0, 800.0, 30.0, ArmorBallistics.Kind.KINETIC);
         r.e.round(at, new Vec3(800.0, 0.0, 0.0), profile, 40.0F, source);
         double before = r.e.damage().model().damage(Ah1zDamageModel.System.FUSELAGE);
         h.assertTrue(r.e.damage().model().damage(Ah1zDamageModel.System.TAIL) > 0.0, "cannon round intersects real tail geometry");
         r.e.round(at, new Vec3(800.0, 0.0, 0.0), profile, 40.0F, source);
         h.assertTrue(before == r.e.damage().model().damage(Ah1zDamageModel.System.FUSELAGE), "duplicate contact/jet of one round is not another hull hit");
      });
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 600,
      batch = "ivf-ah1z-systems-fail"
   )
   public static void damagedSensorAndDetachedWingPreventGhostWeaponLaunches(GameTestHelper h) {
      run(h, 40, r -> {
         ServerPlayer p = r.person(1);
         r.e.hang(1, Loadout.Slot.full(Ah1zStores.HELLFIRE_X4));
         r.input(p, Ah1zTss.Weapon.HELLFIRE, null, false, false, true, true);
         r.tick();
         h.assertTrue(r.e.weapons().state().missiles() == 4, "intact wing has four missiles");
         r.e.damage().model().set(Ah1zDamageModel.System.WING_LEFT, 85.0);
         r.e.damage().apply();
         r.tick();
         h.assertTrue(r.e.weapons().state().missiles() == 0, "detached wing cannot supply ammunition");
         r.e.damage().model().set(Ah1zDamageModel.System.SENSOR, 35.0);
         r.e.damage().apply();
         r.tick();
         h.assertTrue(r.e.weapons().refusal() == 9 && r.e.weapons().designation() == null, "dead TSS disables laser and guided fire");
      });
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 600,
      batch = "ivf-ah1z-cage"
   )
   public static void cageDropsDesignationEvenIfAnOldLaserFlagIsStillHeld(GameTestHelper h) {
      run(h, 180, r -> {
         ServerPlayer p = r.person(1);
         Vec3 goal = wall(r);
         r.input(p, Ah1zTss.Weapon.HELLFIRE, goal, false, true, true, true);
         r.tick();
         h.assertTrue(r.e.weapons().designation() != null, "designation acquired");
         r.e.weapons().input(p, new Ah1zWeaponNetwork.Input(r.e.getId(), r.sequence++, 0.0F, 0.0F, 1, true, false, true, true, true, true));
         r.tick();
         h.assertTrue(!r.e.weapons().state().tracked() && !r.e.weapons().state().laser(), "cage wins over stale track/laser buttons");
      });
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 600,
      batch = "ivf-ah1z-track-coast"
   )
   public static void lostLineOfSightCoastsBrieflyThenDropsTheTarget(GameTestHelper h) {
      run(
         h,
         180,
         r -> {
            ServerPlayer p = r.person(1);
            Vec3 goal = wall(r);
            r.input(p, Ah1zTss.Weapon.HELLFIRE, goal, false, true, true, true);
            r.tick();
            r.input(p, Ah1zTss.Weapon.M197, goal, false, false, true, true);
            r.tick();
            h.assertTrue(r.e.weapons().state().tracked(), "switching cannon/Hellfire retains the sensor track");

            for (int x = 4; x <= 8; x++) {
               for (int y = 0; y <= 7; y++) {
                  h.getLevel().setBlockAndUpdate(r.pad.offset(x, y, 70), Blocks.STONE.defaultBlockState());
               }
            }

            for (int n = 0; n < 4; n++) {
               r.input(p, Ah1zTss.Weapon.M197, goal, false, false, true, true);
               r.e.weapons().tick();
            }

            h.assertTrue(
               r.e.weapons().state().tracked() && !r.e.weapons().state().visible() && r.e.weapons().designation() == null,
               "brief coast is marked invalid for laser guidance"
            );

            for (int n = 0; n < 12; n++) {
               r.input(p, Ah1zTss.Weapon.M197, goal, false, false, true, true);
               r.e.weapons().tick();
            }

            h.assertTrue(!r.e.weapons().state().tracked(), "no continuous tracking behind a solid wall");
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 600,
      batch = "ivf-ah1z-mts-hit"
   )
   public static void actualMtsGenericProjectileSourceRetainsItsImpactBox(GameTestHelper h) {
      String jar = System.getProperty("ivf.mtsJar");
      if (jar == null) {
         h.succeed();
      } else {
         run(
            h,
            40,
            r -> {
               try {
                  try (URLClassLoader loader = new URLClassLoader(new URL[]{Path.of(jar).toUri().toURL()}, Ah1zWeaponsGameTests.class.getClassLoader())) {
                     MtsWeaponHit.verify(loader);
                     Class<?> pointType = loader.loadClass("minecrafttransportsimulator.baseclasses.Point3D");
                     Class<?> boxType = loader.loadClass("minecrafttransportsimulator.baseclasses.BoundingBox");
                     Class<?> damageType = loader.loadClass("minecrafttransportsimulator.baseclasses.Damage");
                     Vec3 at = component(r, "nacelle-left");
                     Object point = pointType.getConstructor(double.class, double.class, double.class).newInstance(at.x(), at.y(), at.z());
                     Object box = boxType.getConstructor(pointType, double.class).newInstance(point, 0.1);
                     Constructor<?> ctor = Arrays.stream(damageType.getConstructors()).filter(c -> c.getParameterCount() == 5).findFirst().orElseThrow();
                     Object d = ctor.newInstance(125.0, box, null, null, null);
                     Constructor<?> sourceCtor = loader.loadClass("mcinterface1201.WrapperEntity$1").getDeclaredConstructors()[0];
                     sourceCtor.setAccessible(true);
                     ServerPlayer shooter = r.person(-1);
                     shooter.setPos(at.x() + 20.0, at.y(), at.z());
                     DamageSource source = (DamageSource)sourceCtor.newInstance(null, h.getLevel().damageSources().generic().typeHolder(), shooter, d);
                     MtsWeaponHit.Hit read = MtsWeaponHit.read(source);
                     h.assertTrue(read != null && read.point().subtract(at).length() < 0.001, "MTS hit carries projectile origin, not shooter position");
                     h.assertTrue(r.e.hurt(source, 125.0F), "generic MTS weapon damage accepted");
                     h.assertTrue(r.e.damage().model().damage(Ah1zDamageModel.System.ENGINE_LEFT) > 0.0, "QMP direct hit damages the intersected nacelle");
                     ServerPlayer gunner = r.person(1);
                     h.assertTrue(
                        CrewProtection.carried(gunner, source) && !CrewProtection.carried(gunner, source), "one MTS projectile wounds a crew member once"
                     );
                     Object second = ctor.newInstance(125.0, box, null, null, null);
                     DamageSource next = (DamageSource)sourceCtor.newInstance(null, h.getLevel().damageSources().generic().typeHolder(), shooter, second);
                     h.assertTrue(CrewProtection.carried(gunner, next), "next projectile from the same shooter is an independent attack");
                     pointType.getField("x").setDouble(point, at.x() + 3.0);
                     Object motion = pointType.getConstructor(double.class, double.class, double.class).newInstance(-6.0, 0.0, 0.0);
                     List<?> results = MtsAircraftHits.append(h.getLevel(), second, motion, List.of());
                     h.assertTrue(results.size() == 1, "MTS query adds an Entity-based airframe on its exact geometry");
                     Class<?> wrapper = loader.loadClass("minecrafttransportsimulator.mcinterface.IWrapperEntity");
                     h.assertTrue(
                        r.e.getUUID().equals(wrapper.getMethod("getID").invoke(results.get(0))),
                        "MTS proxy retains target identity for ordinary external-hit packets"
                     );
                     Object impact = wrapper.getMethod("getPosition").invoke(results.get(0));
                     h.assertTrue(
                        Math.abs(pointType.getField("x").getDouble(impact) - at.x()) < 2.0,
                        "MTS explosion is placed on the contacted nacelle, not at fuselage origin"
                     );
                  }
               } catch (LinkageError | Exception var25) {
                  throw new GameTestAssertException("MTS hit adapter: " + var25);
               }
            }
         );
      }
   }

   private static final class Rig implements AutoCloseable {
      final GameTestHelper h;
      final BlockPos pad;
      final Ah1zEntity e;
      final VehicleWorld world;
      final List<ServerPlayer> people = new ArrayList<>();
      final List<EmbeddedChannel> channels = new ArrayList<>();
      long sequence;

      Rig(GameTestHelper h, BlockPos pad) {
         this.h = h;
         this.pad = pad;
         this.e = Ah1zEntity.spawn(h.getLevel(), pad.getX() + 0.5, pad.getY(), pad.getZ() + 8, 0.0F);
         h.assertTrue(this.e != null, "AH-1Z spawned");
         this.world = VehicleWorld.get(h.getLevel());

         for (int n = 0; n < 30; n++) {
            this.world.tick();
         }
      }

      ServerPlayer person(int station) {
         ServerLevel level = this.h.getLevel();
         Connection connection = new Connection(PacketFlow.SERVERBOUND);
         EmbeddedChannel channel = new EmbeddedChannel(new ChannelHandler[]{connection});
         connection.setProtocol(ConnectionProtocol.PLAY);
         this.channels.add(channel);
         ServerPlayer p = new ServerPlayer(level.getServer(), level, new GameProfile(UUID.randomUUID(), "weapon-test-" + this.people.size()));
         p.connection = new ServerGamePacketListenerImpl(level.getServer(), connection, p);
         p.setPos(this.e.getX(), this.e.getY(), this.e.getZ());
         level.addNewPlayer(p);
         this.people.add(p);
         if (station >= 0) {
            this.h.assertTrue(this.e.mount(p, station), "crew takes station " + station);
         }

         return p;
      }

      void input(ServerPlayer p, Ah1zTss.Weapon weapon, Vec3 at, boolean fire, boolean track, boolean laser, boolean arm) {
         BodyState root = this.world.physics().state(this.e.assembly().fuselage());
         Vec3 d = at == null ? root.rotation().rotate(Vec3.Z) : at.subtract(root.worldPoint(Ah1zTss.SENSOR));
         double[] angles = Ah1zTss.worldAngles(d);
         this.e
            .weapons()
            .input(
               p,
               new Ah1zWeaponNetwork.Input(
                  this.e.getId(), this.sequence++, (float)angles[0], (float)angles[1], weapon.ordinal(), true, fire, track, laser, arm
               )
            );
      }

      void tick() {
         this.world.tick();
         this.e.tick();
      }

      @Override
      public void close() {
         this.e.discard();

         for (ServerPlayer p : this.people) {
            p.discard();
         }

         for (EmbeddedChannel c : this.channels) {
            c.finishAndReleaseAll();
         }

         VehicleTestTerrain.release();
      }
   }
}
