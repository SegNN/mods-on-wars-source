package com.irondrone.test;

import com.irondrone.entity.ArmyTruckEntity;
import com.irondrone.entity.GuidedMunition;
import com.irondrone.entity.SkynexEntity;
import com.irondrone.entity.Suspension;
import com.irondrone.registry.ModEntities;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("irondrone")
@PrefixGameTestTemplate(false)
public class VehicleTests {
    @GameTest(
        template = "flat",
        timeoutTicks = 120
    )
    public static void kamazWithAFlatTyrePullsAsideAndLags(GameTestHelper helper) {
        ArmyTruckEntity flat = (ArmyTruckEntity)((EntityType)ModEntities.KAMAZ.get()).create(helper.getLevel());
        ArmyTruckEntity sound = (ArmyTruckEntity)((EntityType)ModEntities.KAMAZ.get()).create(helper.getLevel());
        Vec3 a = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(12, 2, 6)));
        Vec3 b = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(40, 2, 6)));
        flat.moveTo(a.x, a.y, a.z, 0.0F, 0.0F);
        sound.moveTo(b.x, b.y, b.z, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(flat);
        helper.getLevel().addFreshEntity(sound);
        helper.runAtTickTime(5L, () -> {
            flat.puncture(0);
            flat.autopilot(1.0F, 0.0F);
            sound.autopilot(1.0F, 0.0F);
        });
        helper.runAtTickTime(
            15L, () -> helper.assertTrue(flat.suspension.roll > 0.003, "the flat corner did not sag: roll " + Math.toDegrees(flat.suspension.roll))
        );
        helper.runAtTickTime(70L, () -> {
            float turned = Mth.wrapDegrees(flat.getYRot());
            helper.assertTrue(turned < -3.0F, "the flat tyre pulled it only " + turned + " degrees");
            helper.assertTrue(Math.abs(Mth.wrapDegrees(sound.getYRot())) < 0.5, "the sound truck wandered off its heading");
            double went = flat.position().subtract(a).horizontalDistance();
            double soundWent = sound.position().subtract(b).horizontalDistance();
            helper.assertTrue(went < soundWent * 0.95, "with a flat tyre it went " + went + " blocks, the sound one " + soundWent);
            flat.autopilot(0.0F, 0.0F);
            sound.autopilot(0.0F, 0.0F);
            helper.succeed();
        });
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 180
    )
    public static void kamazDrivesClimbsAndSteers(GameTestHelper helper) {
        ArmyTruckEntity truck = (ArmyTruckEntity)((EntityType)ModEntities.KAMAZ.get()).create(helper.getLevel());
        Vec3 site = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(30, 2, 10)));
        truck.moveTo(site.x, site.y, site.z, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(truck);
        BlockPos base = BlockPos.containing(site);

        for (int ahead = 6; ahead <= 80; ahead++) {
            for (int side = -24; side <= 12; side++) {
                helper.getLevel().setBlockAndUpdate(base.offset(side, 0, ahead), Blocks.STONE.defaultBlockState());
            }
        }

        double[] start = new double[3];
        helper.runAtTickTime(5L, () -> {
            start[0] = truck.getX();
            start[1] = truck.getZ();
            truck.autopilot(1.0F, 0.0F);
        });
        helper.runAtTickTime(70L, () -> {
            helper.assertTrue(truck.getZ() - start[1] > 10.0, "drove only " + (truck.getZ() - start[1]) + " blocks");
            helper.assertTrue(Math.abs(truck.getX() - start[0]) < 0.5, "wandered off its heading");
            helper.assertTrue(truck.getY() > site.y + 0.9, "did not climb the step: y " + (truck.getY() - site.y));
            truck.autopilot(-1.0F, 0.0F);
        });
        helper.runAtTickTime(78L, () -> {
            start[0] = truck.getX();
            start[1] = truck.getZ();
            start[2] = truck.getYRot();
            truck.autopilot(0.0F, 1.0F);
        });
        helper.runAtTickTime(125L, () -> {
            helper.assertFalse(truck.overturned(), "rolled over in a slow turn");
            float turned = Mth.wrapDegrees(truck.getYRot() - (float)start[2]);
            helper.assertTrue(turned < -30.0F, "turned " + turned + " degrees at full left lock");
            helper.assertTrue(truck.getX() - start[0] > 1.0, "did not swing left: x " + (truck.getX() - start[0]));
            helper.assertTrue(Math.hypot(truck.getX() - start[0], truck.getZ() - start[1]) > 4.0, "turned on the spot like a tank");
            truck.autopilot(0.0F, 0.0F);
            helper.succeed();
        });
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 200
    )
    public static void kamazStaysUpOverSlantedSteps(GameTestHelper helper) {
        ArmyTruckEntity truck = (ArmyTruckEntity)((EntityType)ModEntities.KAMAZ.get()).create(helper.getLevel());
        Vec3 site = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(10, 2, 8)));
        truck.moveTo(site.x, site.y, site.z, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(truck);
        BlockPos base = BlockPos.containing(site);

        for (int k = 0; k < 4; k++) {
            for (int i = -30; i <= 30; i++) {
                for (int w = 0; w < 4; w++) {
                    helper.getLevel().setBlockAndUpdate(base.offset(i, 0, 20 + k * 14 + i + w), Blocks.STONE.defaultBlockState());
                }
            }
        }

        float[] worst = new float[]{0.0F};
        helper.runAtTickTime(5L, () -> truck.autopilot(1.0F, 0.0F));
        helper.onEachTick(() -> worst[0] = Math.max(worst[0], Math.abs(truck.rollDegrees())));
        helper.runAtTickTime(160L, () -> {
            helper.assertFalse(truck.overturned(), "went over on rough ground (rolled " + worst[0] + " degrees)");
            helper.assertTrue(truck.getZ() - site.z > 30.0, "did not get across: " + (truck.getZ() - site.z));
            truck.autopilot(0.0F, 0.0F);
            helper.succeed();
        });
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 200
    )
    public static void kamazHoldsAHardTurn(GameTestHelper helper) {
        ArmyTruckEntity truck = (ArmyTruckEntity)((EntityType)ModEntities.KAMAZ.get()).create(helper.getLevel());
        Vec3 site = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(48, 2, 40)));
        truck.moveTo(site.x, site.y, site.z, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(truck);
        helper.runAtTickTime(5L, () -> truck.autopilot(1.0F, 0.0F));
        helper.runAtTickTime(55L, () -> truck.autopilot(1.0F, 1.0F));
        helper.runAtTickTime(180L, () -> {
            helper.assertTrue(!truck.overturned(), "went over in the turn: roll " + truck.rollDegrees());
            helper.succeed();
        });
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 160
    )
    public static void kamazRollsOverOnceTipped(GameTestHelper helper) {
        ArmyTruckEntity truck = (ArmyTruckEntity)((EntityType)ModEntities.KAMAZ.get()).create(helper.getLevel());
        Vec3 site = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(48, 2, 10)));
        truck.moveTo(site.x, site.y, site.z, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(truck);
        Player rider = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.runAtTickTime(5L, () -> helper.assertTrue(truck.board(rider, 1), "could not get in"));
        helper.runAtTickTime(20L, () -> truck.suspension.setRoll(Math.toRadians(-50.0)));
        helper.succeedWhen(() -> {
            helper.assertTrue(truck.overturned(), "still on its wheels");
            helper.assertTrue(truck.rollDegrees() < -60.0F, "went over the wrong way: " + truck.rollDegrees());
            helper.assertFalse(truck.hasPassenger(rider), "the rider stayed in");
            helper.assertTrue(truck.integrity() < 1.0F, "no damage");
            helper.assertFalse(truck.canBeCollidedWith(), "its own box still stands in the middle");
            double out = 0.0;
            Vec3 right = Vec3.directionFromRotation(0.0F, truck.getYRot() + 90.0F);

            for (PartEntity<?> part : truck.getParts()) {
                helper.assertTrue(part.getBoundingBox().maxY < truck.getY() + 2.9, "a block stands as high as an upright truck");
                Vec3 off = part.getBoundingBox().getCenter().subtract(truck.position());
                out += (off.x * right.x + off.z * right.z) / truck.getParts().length;
            }

            helper.assertTrue(out > 0.3, "its blocks are not out on its right side: " + out);
            truck.putBackUp();
            helper.assertFalse(truck.overturned(), "it was not put back on its wheels");
        });
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 80
    )
    public static void kamazDoorOpensThenSeatTakes(GameTestHelper helper) {
        ArmyTruckEntity truck = (ArmyTruckEntity)((EntityType)ModEntities.KAMAZ.get()).create(helper.getLevel());
        Vec3 site = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(20, 2, 20)));
        truck.moveTo(site.x, site.y, site.z, 30.0F, 0.0F);
        helper.getLevel().addFreshEntity(truck);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Function<Vec3, Vec3> world = v -> truck.position().add(truck.onHull(v.x, v.y, v.z));
        helper.runAtTickTime(10L, () -> {
            Vec3 eye = world.apply(new Vec3(-2.2, 2.0, 2.8));
            Vec3 seat = world.apply(new Vec3(-0.65, 1.75, 2.85625));
            Vec3 look = seat.subtract(eye).normalize();
            helper.assertTrue(truck.useAt(player, eye, look), "the click reached nothing");
            helper.assertTrue(truck.doorOpen(0), "the driver's door did not open");
            helper.assertTrue(truck.driver() == null, "got in through a shut door");
            helper.assertTrue(truck.useAt(player, eye, look), "the second click reached nothing");
            helper.assertTrue(truck.driver() == player, "not at the wheel after clicking the seat");
        });
        helper.runAtTickTime(40L, () -> {
            helper.assertFalse(truck.doorOpen(0), "the door did not shut behind the driver");
            player.stopRiding();
            helper.succeed();
        });
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 500,
        batch = "skynexDeploysAndShootsDownGeran2"
    )
    public static void skynexDeploysAndShootsDownGeran2(GameTestHelper helper) {
        SkynexEntity skynex = (SkynexEntity)((EntityType)ModEntities.SKYNEX.get()).create(helper.getLevel());
        Vec3 site = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(48, 1, 48)));
        skynex.moveTo(site.x, site.y, site.z, 135.0F, 0.0F);
        helper.getLevel().addFreshEntity(skynex);
        helper.runAtTickTime(5L, () -> {
            skynex.deploy(true);
            skynex.autopilot(1.0F, 0.0F);
        });
        helper.runAtTickTime(
            60L,
            () -> helper.assertTrue(
                Math.hypot(skynex.getX() - site.x, skynex.getZ() - site.z) < 0.2, "drove off while going onto its jacks: " + skynex.position().subtract(site)
            )
        );
        GuidedMunition drone = (GuidedMunition)((EntityType)ModEntities.GERAN2.get()).create(helper.getLevel());
        helper.runAtTickTime(90L, () -> {
            skynex.autopilot(0.0F, 0.0F);
            helper.assertTrue(skynex.deployed(), "not on its jacks after four seconds: " + skynex.stance());
            Vec3 start = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(4, 1, 4)));
            drone.moveTo(start.x, start.y, start.z, -45.0F, 0.0F);
            helper.getLevel().addFreshEntity(drone);
            drone.launch(List.of(), Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(90, 1, 90))), 20.0, UUID.randomUUID());
        });
        helper.succeedWhen(
            () -> {
                helper.assertTrue(helper.getTick() > 90L, "not yet");
                helper.assertTrue(skynex.ammo() < 252, "the Skynex never fired");
                GuidedMunition.State state = drone.getState();
                helper.assertTrue(
                    state == GuidedMunition.State.FALLING || state == GuidedMunition.State.DETONATED || drone.isRemoved(), "the drone is still flying"
                );
            }
        );
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 220
    )
    public static void carsTakeHardTurnsUpright(GameTestHelper helper) {
        ArmyTruckEntity tigr = (ArmyTruckEntity)((EntityType)ModEntities.TIGR.get()).create(helper.getLevel());
        ArmyTruckEntity hmmwv = (ArmyTruckEntity)((EntityType)ModEntities.HMMWV.get()).create(helper.getLevel());
        Vec3 a = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(24, 1, 70)));
        Vec3 b = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(70, 1, 70)));
        tigr.moveTo(a.x, a.y, a.z, 0.0F, 0.0F);
        hmmwv.moveTo(b.x, b.y, b.z, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(tigr);
        helper.getLevel().addFreshEntity(hmmwv);
        helper.runAtTickTime(5L, () -> {
            tigr.autopilot(1.0F, 1.0F);
            hmmwv.autopilot(1.0F, -1.0F);
        });
        helper.runAtTickTime(200L, () -> {
            helper.assertTrue(!tigr.overturned(), "the Tigr went over in a turn: roll " + tigr.rollDegrees());
            helper.assertTrue(!hmmwv.overturned(), "the HMMWV went over in a turn: roll " + hmmwv.rollDegrees());
            helper.succeed();
        });
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 160
    )
    public static void carsRideOverBlocksOnOneSideUpright(GameTestHelper helper) {
        ArmyTruckEntity tigr = (ArmyTruckEntity)((EntityType)ModEntities.TIGR.get()).create(helper.getLevel());
        ArmyTruckEntity hmmwv = (ArmyTruckEntity)((EntityType)ModEntities.HMMWV.get()).create(helper.getLevel());
        ArmyTruckEntity[] cars = new ArmyTruckEntity[]{tigr, hmmwv};
        int[] columns = new int[]{30, 60};

        for (int i = 0; i < 2; i++) {
            ArmyTruckEntity car = cars[i];
            Vec3 site = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(columns[i], 1, 4)));
            car.moveTo(site.x, site.y, site.z, 0.0F, 0.0F);
            helper.getLevel().addFreshEntity(car);
            int x = Mth.floor(site.x + car.axles.halfTrack());

            for (int z = Mth.floor(site.z) + 6; z < Mth.floor(site.z) + 30; z++) {
                helper.getLevel().setBlockAndUpdate(new BlockPos(x, Mth.floor(site.y), z), Blocks.STONE.defaultBlockState());
            }
        }

        helper.runAtTickTime(5L, () -> {
            tigr.autopilot(1.0F, 0.0F);
            hmmwv.autopilot(1.0F, 0.0F);
        });
        helper.runAtTickTime(150L, () -> {
            helper.assertTrue(!tigr.overturned(), "the Tigr went over on the blocks: roll " + tigr.rollDegrees());
            helper.assertTrue(!hmmwv.overturned(), "the HMMWV went over on the blocks: roll " + hmmwv.rollDegrees());
            helper.succeed();
        });
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 100
    )
    public static void overturnedCarNotInTheGround(GameTestHelper helper) {
        ArmyTruckEntity car = (ArmyTruckEntity)((EntityType)ModEntities.TIGR.get()).create(helper.getLevel());
        BlockPos at = helper.absolutePos(new BlockPos(60, 1, 20));
        double ground = helper.getLevel().getHeight(Types.MOTION_BLOCKING, at.getX(), at.getZ());
        double roofOff = 2.0 * car.kind.massHeight - car.body.height();
        car.moveTo(at.getX() + 0.5, ground - 0.6 - roofOff, at.getZ() + 0.5, 0.0F, 0.0F);
        car.suspension.setRoll(Math.PI);
        helper.getLevel().addFreshEntity(car);
        helper.runAtTickTime(60L, () -> {
            double roofY = car.getY() + roofOff - ground;
            helper.assertTrue(car.overturned(), "it did not stay on its roof");
            helper.assertTrue(roofY > -0.2 && roofY < 0.4, "its roof " + String.format(Locale.ROOT, "%.2f", roofY) + " from the top of the ground");
            helper.succeed();
        });
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 200
    )
    public static void carsOverAnEdgeComeToRest(GameTestHelper helper) {
        ArmyTruckEntity tigr = (ArmyTruckEntity)((EntityType)ModEntities.TIGR.get()).create(helper.getLevel());
        ArmyTruckEntity hmmwv = (ArmyTruckEntity)((EntityType)ModEntities.HMMWV.get()).create(helper.getLevel());
        ArmyTruckEntity[] cars = new ArmyTruckEntity[]{tigr, hmmwv};
        int[] rows = new int[]{16, 50};

        for (int i = 0; i < 2; i++) {
            for (int x = 20; x < 35; x++) {
                for (int z = rows[i] - 6; z < rows[i] + 7; z++) {
                    for (int y = 1; y <= 5; y++) {
                        helper.setBlock(new BlockPos(x, y, z), Blocks.STONE);
                    }
                }
            }

            Vec3 site = Vec3.atLowerCornerOf(helper.absolutePos(new BlockPos(35, 6, rows[i]))).add(0.25, 0.0, 0.5);
            cars[i].moveTo(site.x, site.y, site.z, 0.0F, 0.0F);
            helper.getLevel().addFreshEntity(cars[i]);
        }

        float[][] turned = new float[2][1];
        helper.onEachTick(
            () -> {
                if (helper.getTick() > 140L) {
                    for (int i = 0; i < 2; i++) {
                        Suspension s = cars[i].suspension;
                        turned[i][0] = Math.max(
                            turned[i][0],
                            (float)Math.toDegrees(Math.abs(Mth.wrapDegrees(Math.toDegrees(s.roll - s.rollO)) * (float) (Math.PI / 180.0)))
                                + (float)Math.toDegrees(Math.abs(s.pitch - s.pitchO))
                        );
                    }
                }
            }
        );
        helper.runAtTickTime(
            180L,
            () -> {
                for (int i = 0; i < 2; i++) {
                    String name = i == 0 ? "the Tigr" : "the HMMWV";
                    double floor = helper.absolutePos(new BlockPos(35, 1, rows[i])).getY();
                    helper.assertTrue(
                        turned[i][0] < 1.0F, name + " still turns over at the edge: " + turned[i][0] + " degrees a tick, roll " + cars[i].rollDegrees()
                    );
                    helper.assertTrue(cars[i].suspension.rests(), name + " rests on nothing");
                    helper.assertTrue(cars[i].getY() < floor + 2.5, name + " did not come down off the ledge: y " + (cars[i].getY() - floor));
                }

                helper.succeed();
            }
        );
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 60
    )
    public static void manWheelRidesOverABlock(GameTestHelper helper) {
        ArmyTruckEntity truck = (ArmyTruckEntity)((EntityType)ModEntities.MAN.get()).create(helper.getLevel());
        Vec3 site = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(48, 2, 40)));
        truck.moveTo(site.x, site.y, site.z, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(truck);
        double forward = truck.axles.forward()[0];
        double half = truck.axles.halfTrack();
        helper.getLevel().setBlockAndUpdate(BlockPos.containing(site.x + half, site.y, site.z + forward), Blocks.STONE.defaultBlockState());
        helper.runAtTickTime(50L, () -> {
            double[] t = truck.suspension.travel;
            helper.assertTrue(t[0] - t[1] > 0.1, "the front left wheel did not ride up: " + Arrays.toString(t));
            helper.assertTrue(truck.suspension.grounded(), "not standing on its wheels");
            helper.assertTrue(Math.abs(truck.getY() - site.y) < 0.6, "the body jumped onto the block: y " + (truck.getY() - site.y));
            helper.succeed();
        });
    }
}
