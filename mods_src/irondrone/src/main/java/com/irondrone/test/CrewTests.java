package com.irondrone.test;

import com.irondrone.entity.ArmyTruckEntity;
import com.irondrone.entity.DerivatsiyaEntity;
import com.irondrone.entity.GepardEntity;
import com.irondrone.entity.GuidedMunition;
import com.irondrone.entity.ManpadsMissileEntity;
import com.irondrone.entity.OrionEntity;
import com.irondrone.entity.SkynexEntity;
import com.irondrone.entity.Strela10Entity;
import com.irondrone.item.CamoNetItem;
import com.irondrone.item.Carried;
import com.irondrone.item.ManpadsItem;
import com.irondrone.item.WrenchItem;
import com.irondrone.mission.AirDefenceSites;
import com.irondrone.registry.ModEntities;
import com.irondrone.registry.ModItems;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("irondrone")
@PrefixGameTestTemplate(false)
public class CrewTests {
    private static void aim(Player player, Vec3 eye, Vec3 at) {
        Vec3 d = at.subtract(eye);
        float yaw = (float)(Mth.atan2(-d.x, d.z) * 180.0F / (float)Math.PI);
        float pitch = (float)(-Mth.atan2(d.y, d.horizontalDistance()) * 180.0F / (float)Math.PI);
        player.moveTo(eye.x, eye.y - player.getEyeHeight(), eye.z, yaw, pitch);
        player.setYHeadRot(yaw);
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 40
    )
    public static void gepardTakesTheGunnerThenTheDriver(GameTestHelper helper) {
        GepardEntity gepard = (GepardEntity)((EntityType)ModEntities.GEPARD.get()).create(helper.getLevel());
        Vec3 site = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(30, 1, 30)));
        gepard.moveTo(site.x, site.y, site.z, 0.0F, 0.0F);
        gepard.setMode(Strela10Entity.Mode.OFF);
        helper.getLevel().addFreshEntity(gepard);
        Player driver = helper.makeMockPlayer(GameType.SURVIVAL);
        Player gunner = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.runAtTickTime(5L, () -> {
            gepard.boardAny(gunner);
            helper.assertTrue(gepard.operator() == gunner, "the first aboard is not at the guns");
            helper.assertTrue(gepard.controller() == gunner, "alone aboard, the gunner does not drive");
            gepard.boardAny(driver);
            helper.assertTrue(gepard.driver() == driver, "the second aboard is not at the levers");
            helper.assertTrue(gepard.controller() == driver, "the gunner drives although the driver is at the levers");
            driver.stopRiding();
            helper.assertTrue(gepard.controller() == gunner, "with the levers empty the gunner does not drive");
            gunner.stopRiding();
            helper.succeed();
        });
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 40
    )
    public static void skynexDoorsThenSeats(GameTestHelper helper) {
        SkynexEntity skynex = (SkynexEntity)((EntityType)ModEntities.SKYNEX.get()).create(helper.getLevel());
        Vec3 site = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(40, 1, 20)));
        skynex.moveTo(site.x, site.y, site.z, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(skynex);
        Player gunner = helper.makeMockPlayer(GameType.SURVIVAL);
        Player driver = helper.makeMockPlayer(GameType.SURVIVAL);
        Function<Vec3, Vec3> world = v -> skynex.position().add(skynex.onHull(v.x, v.y, v.z));
        helper.runAtTickTime(
            10L,
            () -> {
                Vec3 eye = world.apply(new Vec3(2.6, 2.4, 3.4));
                Vec3 seat = world.apply(new Vec3(0.6, 2.2, 3.3));
                Vec3 look = seat.subtract(eye).normalize();
                helper.assertTrue(skynex.useAt(gunner, eye, look) && skynex.doorOpen(1), "the right door did not open");
                helper.assertTrue(skynex.operator() == null, "got in through a shut door");
                helper.assertTrue(skynex.useAt(gunner, eye, look) && skynex.operator() == gunner, "not at the computer after clicking its seat");
                Vec3 eye2 = world.apply(new Vec3(-2.6, 2.4, 3.4));
                Vec3 seat2 = world.apply(new Vec3(-0.6, 2.2, 3.3));
                Vec3 look2 = seat2.subtract(eye2).normalize();
                helper.assertTrue(skynex.useAt(driver, eye2, look2) && skynex.doorOpen(0), "the left door did not open");
                helper.assertTrue(skynex.useAt(driver, eye2, look2) && skynex.driver() == driver, "not at the wheel after clicking its seat");
                helper.assertTrue(!skynex.board(gunner, 1) && skynex.operator() == gunner, "the gunner took the wheel from the driver");
                driver.stopRiding();
                helper.assertTrue(
                    skynex.board(gunner, 1) && skynex.driver() == gunner && skynex.operator() == null, "the gunner could not change to the empty wheel"
                );
                gunner.stopRiding();
                helper.succeed();
            }
        );
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 270
    )
    public static void skynexGunMeetsTheCab(GameTestHelper helper) {
        SkynexEntity skynex = (SkynexEntity)((EntityType)ModEntities.SKYNEX.get()).create(helper.getLevel());
        Vec3 site = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(20, 1, 40)));
        skynex.moveTo(site.x, site.y, site.z, 0.0F, 0.0F);
        skynex.setMode(Strela10Entity.Mode.OFF);
        helper.getLevel().addFreshEntity(skynex);
        Player gunner = helper.makeMockPlayer(GameType.SURVIVAL);
        BiConsumer<Float, Float> look = (yaw, pitch) -> {
            gunner.setYRot(yaw);
            gunner.setYHeadRot(yaw);
            gunner.setXRot(pitch);
        };
        helper.runAtTickTime(5L, () -> skynex.deploy(true));
        helper.runAtTickTime(95L, () -> {
            helper.assertTrue(skynex.deployed(), "not on its jacks: " + skynex.stance());
            helper.assertTrue(skynex.board(gunner, 0), "the gunner did not get in");
            look.accept(90.0F, 0.0F);
        });
        helper.runAtTickTime(130L, () -> {
            helper.assertTrue(Math.abs(skynex.turretYaw() - 90.0F) < 2.0F, "the turret did not turn to the side: " + skynex.turretYaw());
            look.accept(0.0F, 15.0F);
        });
        helper.runAtTickTime(
            165L,
            () -> {
                helper.assertTrue(
                    Math.abs(Math.abs(skynex.turretYaw()) - 38.0F) < 0.5 && skynex.gunPitch() < -9.0F,
                    "the barrel did not stop against the cab: turret " + skynex.turretYaw() + ", gun " + skynex.gunPitch()
                );
                look.accept(0.0F, -40.0F);
            }
        );
        helper.runAtTickTime(
            200L,
            () -> {
                helper.assertTrue(
                    Math.abs(skynex.turretYaw()) < 1.0F && skynex.gunPitch() > 30.0F,
                    "raised, it did not go on over the cab: turret " + skynex.turretYaw() + ", gun " + skynex.gunPitch()
                );
                look.accept(0.0F, 15.0F);
            }
        );
        helper.runAtTickTime(
            225L,
            () -> {
                helper.assertTrue(
                    Math.abs(skynex.turretYaw()) < 1.0F && Math.abs(skynex.gunPitch() - 26.0F) < 0.5,
                    "it did not come to rest on the roof: turret " + skynex.turretYaw() + ", gun " + skynex.gunPitch()
                );
                skynex.holdAim(gunner, true);
                look.accept(90.0F, 0.0F);
            }
        );
        helper.runAtTickTime(255L, () -> {
            helper.assertTrue(Math.abs(skynex.turretYaw()) < 1.0F, "the gun followed the gunner looking round from outside: " + skynex.turretYaw());
            gunner.stopRiding();
            helper.succeed();
        });
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 40
    )
    public static void kamazDoorwayClickSitsThePlayer(GameTestHelper helper) {
        ArmyTruckEntity truck = (ArmyTruckEntity)((EntityType)ModEntities.KAMAZ.get()).create(helper.getLevel());
        Vec3 site = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(30, 2, 20)));
        truck.moveTo(site.x, site.y, site.z, 45.0F, 0.0F);
        helper.getLevel().addFreshEntity(truck);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Function<Vec3, Vec3> world = v -> truck.position().add(truck.onHull(v.x, v.y, v.z));
        helper.runAtTickTime(10L, () -> {
            Vec3 eye = world.apply(new Vec3(-2.6, 1.62, 2.4));
            Vec3 door = world.apply(new Vec3(-1.18, 1.6, 2.6));
            Vec3 look = door.subtract(eye).normalize();
            helper.assertTrue(truck.useAt(player, eye, look) && truck.doorOpen(0), "the cab door did not open");
            helper.assertTrue(truck.useAt(player, eye, look) && truck.driver() == player, "a click into the open doorway did not seat the player");
            player.stopRiding();
            helper.succeed();
        });
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 60
    )
    public static void ridersGetOutByTheirDoors(GameTestHelper helper) {
        ArmyTruckEntity car = (ArmyTruckEntity)((EntityType)ModEntities.TIGR.get()).create(helper.getLevel());
        ArmyTruckEntity truck = (ArmyTruckEntity)((EntityType)ModEntities.KAMAZ.get()).create(helper.getLevel());
        Vec3 a = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(20, 2, 20)));
        Vec3 b = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(50, 2, 40)));
        car.moveTo(a.x, a.y, a.z, 30.0F, 0.0F);
        truck.moveTo(b.x, b.y, b.z, -60.0F, 0.0F);
        helper.getLevel().addFreshEntity(car);
        helper.getLevel().addFreshEntity(truck);
        Player driver = helper.makeMockPlayer(GameType.SURVIVAL);
        Player back = helper.makeMockPlayer(GameType.SURVIVAL);
        Player soldier = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.runAtTickTime(10L, () -> {
            helper.assertTrue(car.board(driver, 0) && car.board(back, 3) && truck.board(soldier, 4), "could not get them in");
            driver.stopRiding();
            back.stopRiding();
            soldier.stopRiding();
            Vec3 d = car.toHull(driver.position());
            Vec3 r = car.toHull(back.position());
            Vec3 s = truck.toHull(soldier.position());
            helper.assertTrue(d.x < -0.9 && Math.abs(d.z - 0.35) < 1.2, "the driver got out at " + d + ", not by the front left door");
            helper.assertTrue(r.x > 0.9 && Math.abs(r.z + 0.62) < 1.2, "the one behind on the right got out at " + r + ", not by their door");
            helper.assertTrue(s.z < -4.4 && Math.abs(s.x) < 1.3, "the soldier in the back got out at " + s + ", not over the tailgate");
            helper.succeed();
        });
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 40
    )
    public static void wrenchPacksAVehicleUp(GameTestHelper helper) {
        ArmyTruckEntity car = (ArmyTruckEntity)((EntityType)ModEntities.TIGR.get()).create(helper.getLevel());
        Vec3 a = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(20, 2, 20)));
        car.moveTo(a.x, a.y, a.z, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(car);
        Player driver = helper.makeMockPlayer(GameType.SURVIVAL);
        Player mechanic = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.runAtTickTime(5L, () -> {
            car.board(driver, 0);
            helper.assertFalse(Carried.has(mechanic, WrenchItem.class), "a wrench out of nothing");
            mechanic.getInventory().setItem(20, new ItemStack((ItemLike)ModItems.WRENCH.get()));
            helper.assertTrue(Carried.has(mechanic, WrenchItem.class), "the wrench in the inventory is not found");
            car.packUp();
            helper.assertTrue(car.isRemoved(), "it was not packed up");
            helper.assertFalse(driver.isPassenger(), "the driver is still aboard");
            helper.succeed();
        });
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 120
    )
    public static void camoNetTiesAVehicleDown(GameTestHelper helper) {
        ArmyTruckEntity truck = (ArmyTruckEntity)((EntityType)ModEntities.KAMAZ.get()).create(helper.getLevel());
        Vec3 site = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(30, 2, 10)));
        truck.moveTo(site.x, site.y, site.z, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(truck);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack nets = new ItemStack((ItemLike)ModItems.CAMO_NET.get(), 2);
        double[] start = new double[1];
        helper.runAtTickTime(5L, () -> {
            helper.assertTrue(CamoNetItem.cover(player, truck, nets), "the net did not go over");
            helper.assertTrue(truck.netted() && nets.getCount() == 1, "the truck is not under the net, or the net was not used up");
            start[0] = truck.getZ();
            truck.autopilot(1.0F, 0.0F);
        });
        helper.runAtTickTime(
            45L,
            () -> {
                helper.assertTrue(Math.abs(truck.getZ() - start[0]) < 0.05, "drove " + (truck.getZ() - start[0]) + " blocks under its net");
                helper.assertTrue(CamoNetItem.uncover(player, truck), "the net did not come off");
                helper.assertTrue(
                    !truck.netted() && player.getInventory().countItem((Item)ModItems.CAMO_NET.get()) == 1, "the net did not come back to the player"
                );
            }
        );
        helper.runAtTickTime(100L, () -> {
            helper.assertTrue(truck.getZ() - start[0] > 2.0, "it does not drive with the net off");
            truck.autopilot(0.0F, 0.0F);
            helper.succeed();
        });
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 20
    )
    public static void aNetHidesLessTheLongerADroneWatches(GameTestHelper helper) {
        Random random = new Random(7L);
        int n = 4000;
        int[] seconds = new int[]{1, 60, 120, 300};
        int[] hidden = new int[seconds.length];

        for (int i = 0; i < n; i++) {
            UUID drone = new UUID(random.nextLong(), random.nextLong());
            UUID target = new UUID(random.nextLong(), random.nextLong());
            helper.assertTrue(OrionEntity.netHides(drone, target, 1) == OrionEntity.netHides(drone, target, 1), "not the same answer twice");

            for (int k = 0; k < seconds.length; k++) {
                boolean hides = OrionEntity.netHides(drone, target, seconds[k]);
                helper.assertTrue(
                    k == 0 || !hides || OrionEntity.netHides(drone, target, seconds[k - 1]),
                    "made out at " + seconds[k - Math.min(k, 1)] + " s, hidden again at " + seconds[k] + " s"
                );
                hidden[k] += hides ? 1 : 0;
            }
        }

        for (int k = 0; k < seconds.length; k++) {
            double share = (double)hidden[k] / n;
            double want = 1.0 - OrionEntity.seenThrough(seconds[k]);
            helper.assertTrue(Math.abs(share - want) < 0.03, "after " + seconds[k] + " s nets hid " + share + " of the time, not " + want);
        }

        helper.assertTrue(hidden[0] > n * 0.77 && hidden[3] < n * 0.15, "first look " + hidden[0] + ", after five minutes " + hidden[3]);
        helper.succeed();
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 120,
        batch = "orionMissesNettedStrela",
        skyAccess = true
    )
    public static void orionMissesWhatIsUnderANet(GameTestHelper helper) {
        Strela10Entity open = (Strela10Entity)((EntityType)ModEntities.STRELA10.get()).create(helper.getLevel());
        Strela10Entity netted = (Strela10Entity)((EntityType)ModEntities.STRELA10.get()).create(helper.getLevel());
        Strela10Entity seen = (Strela10Entity)((EntityType)ModEntities.STRELA10.get()).create(helper.getLevel());
        OrionEntity orion = (OrionEntity)((EntityType)ModEntities.ORION.get()).create(helper.getLevel());

        while (!OrionEntity.netHides(orion.getUUID(), netted.getUUID(), 60)) {
            netted.setUUID(UUID.randomUUID());
        }

        while (OrionEntity.netHides(orion.getUUID(), seen.getUUID(), 1)) {
            seen.setUUID(UUID.randomUUID());
        }

        Vec3 a = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(30, 1, 40)));
        Vec3 b = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(60, 1, 40)));
        Vec3 c = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(45, 1, 60)));
        open.moveTo(a.x, a.y, a.z, 0.0F, 0.0F);
        netted.moveTo(b.x, b.y, b.z, 0.0F, 0.0F);
        seen.moveTo(c.x, c.y, c.z, 0.0F, 0.0F);

        for (Strela10Entity s : new Strela10Entity[]{open, netted, seen}) {
            s.setMode(Strela10Entity.Mode.OFF);
            helper.getLevel().addFreshEntity(s);
        }

        netted.setNetted(true);
        seen.setNetted(true);
        Vec3 o = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(8, 1, 8)));
        orion.moveTo(o.x, o.y, o.z, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(orion);
        UUID operator = UUID.randomUUID();
        orion.launch(List.of(), Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(60, 1, 60))), 120.0, operator);
        AirDefenceSites sites = AirDefenceSites.get(helper.getLevel().getServer());
        helper.succeedWhen(() -> {
            helper.assertTrue(sites.spotted(operator, open.getUUID()) != null, "the Strela in the open was not found");
            helper.assertTrue(sites.spotted(operator, netted.getUUID()) == null, "the Strela its net hides was found");
            helper.assertTrue(sites.spotted(operator, seen.getUUID()) != null, "the Strela its net does not hide was not found");
            sites.remove(open.getUUID());
            sites.remove(seen.getUUID());
            orion.discard();
        });
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 200,
        batch = "manpadsLocksAndLaunches",
        skyAccess = true
    )
    public static void manpadsLocksOnInFourSecondsAndLaunches(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack((ItemLike)ModItems.IGLA.get(), 2));
        GuidedMunition drone = (GuidedMunition)((EntityType)ModEntities.ORION.get()).create(helper.getLevel());
        Vec3 a = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(4, 100, 90)));
        drone.moveTo(a.x, a.y, a.z, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(drone);
        drone.launch(List.of(), Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(2000, 1, 90))), 120.0, UUID.randomUUID());
        Vec3 eye = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(44, 2, 2)));
        int[] aimedAt = new int[]{-1};
        helper.onEachTick(() -> {
            if (aimedAt[0] >= 0 && !drone.isRemoved()) {
                aim(player, eye, drone.getBoundingBox().getCenter());
                ManpadsItem.aimTick(player);
            }
        });
        helper.runAtTickTime(40L, () -> {
            aim(player, eye, drone.getBoundingBox().getCenter());
            ManpadsItem.aim(player, true);
            aimedAt[0] = (int)helper.getTick();
        });
        helper.runAtTickTime(
            60L,
            () -> {
                helper.assertTrue(
                    ManpadsItem.seeker(player) != null && ManpadsItem.seeker(player).target() == drone.getId(),
                    "the seeker lost the drone: "
                        + ManpadsItem.seeker(player)
                        + ", drone "
                        + drone.getState()
                        + " at "
                        + drone.getBoundingBox().getCenter().distanceTo(eye)
                        + " blocks"
                );
                helper.assertFalse(ManpadsItem.seeker(player).locked(), "locked on in under four seconds");
                helper.assertFalse(ManpadsItem.fire(player), "launched without a lock");
            }
        );
        helper.runAtTickTime(
            84L,
            () -> {
                helper.assertTrue(
                    ManpadsItem.seeker(player).locked(),
                    "no lock after four seconds on the target: "
                        + ManpadsItem.seeker(player)
                        + ", drone at "
                        + drone.getBoundingBox().getCenter().distanceTo(eye)
                        + " blocks"
                );
                ManpadsItem.Seeker seeker = ManpadsItem.seeker(player);
                boolean cooling = player.getCooldowns().isOnCooldown(player.getMainHandItem().getItem());
                helper.assertTrue(
                    ManpadsItem.fire(player),
                    "did not launch when locked on: "
                        + seeker
                        + ", drone "
                        + drone.getId()
                        + " "
                        + drone.getState()
                        + (drone.isRemoved() ? " removed" : "")
                        + (cooling ? ", on cooldown" : "")
                );
                helper.assertTrue(player.getMainHandItem().getCount() == 1, "the tube was not used up");
                helper.assertTrue(
                    !helper.getLevel().getEntitiesOfClass(ManpadsMissileEntity.class, new AABB(eye, eye).inflate(8.0)).isEmpty(), "no missile left the tube"
                );
                aimedAt[0] = -1;
                drone.discard();
                helper.succeed();
            }
        );
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 500,
        batch = "derivatsiyaBotShootsDownGeran2",
        skyAccess = true
    )
    public static void derivatsiyaBotShootsDownGeran2(GameTestHelper helper) {
        DerivatsiyaEntity gun = (DerivatsiyaEntity)((EntityType)ModEntities.DERIVATSIYA.get()).create(helper.getLevel());
        Vec3 site = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(48, 1, 48)));
        gun.moveTo(site.x, site.y, site.z, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(gun);
        GuidedMunition drone = (GuidedMunition)((EntityType)ModEntities.GERAN2.get()).create(helper.getLevel());
        Vec3 start = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(4, 1, 4)));
        drone.moveTo(start.x, start.y, start.z, -45.0F, 0.0F);
        helper.getLevel().addFreshEntity(drone);
        drone.launch(List.of(), Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(90, 1, 90))), 20.0, UUID.randomUUID());
        helper.succeedWhen(
            () -> {
                helper.assertTrue(gun.ammo() < 148, "the Derivatsiya never fired");
                GuidedMunition.State state = drone.getState();
                helper.assertTrue(
                    state == GuidedMunition.State.FALLING || state == GuidedMunition.State.DETONATED || drone.isRemoved(), "the drone is still flying"
                );
                gun.discard();
            }
        );
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 80,
        batch = "manpadsSeeker",
        skyAccess = true
    )
    public static void manpadsSeesWhatItIsAimedAt(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        GuidedMunition enemy = (GuidedMunition)((EntityType)ModEntities.GERAN2.get()).create(helper.getLevel());
        GuidedMunition own = (GuidedMunition)((EntityType)ModEntities.GERAN2.get()).create(helper.getLevel());
        Vec3 a = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(8, 1, 8)));
        Vec3 b = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(80, 1, 8)));
        enemy.moveTo(a.x, a.y, a.z, 0.0F, 0.0F);
        own.moveTo(b.x, b.y, b.z, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(enemy);
        helper.getLevel().addFreshEntity(own);
        enemy.launch(List.of(), Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(8, 1, 95))), 20.0, UUID.randomUUID());
        own.launch(List.of(), Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(80, 1, 95))), 20.0, player.getUUID());
        helper.runAtTickTime(
            50L,
            () -> {
                Vec3 eye = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(44, 2, 4)));
                List<GuidedMunition> flying = GuidedMunition.airborne(helper.getLevel());
                aim(player, eye, enemy.getBoundingBox().getCenter());
                helper.assertTrue(
                    ManpadsItem.seek(helper.getLevel(), player, ManpadsItem.Kind.IGLA, flying) == enemy, "the seeker does not see the drone it is aimed at"
                );
                aim(player, eye, enemy.getBoundingBox().getCenter().add(0.0, 40.0, 0.0));
                helper.assertTrue(
                    ManpadsItem.seek(helper.getLevel(), player, ManpadsItem.Kind.IGLA, flying) == null, "the seeker sees a drone well outside its view"
                );
                aim(player, eye, own.getBoundingBox().getCenter());
                helper.assertTrue(
                    ManpadsItem.seek(helper.getLevel(), player, ManpadsItem.Kind.IGLA, flying) == own, "the seeker does not see the player's own drone"
                );
                enemy.discard();
                own.discard();
                helper.succeed();
            }
        );
    }
}
