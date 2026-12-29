package com.irondrone.test;

import com.irondrone.entity.Ballistics;
import com.irondrone.entity.GuidedMunition;
import com.irondrone.entity.StrelaMissileEntity;
import com.irondrone.registry.ModEntities;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("irondrone")
@PrefixGameTestTemplate(false)
public class AirburstTests {
    private static final BlockPos START = new BlockPos(4, 1, 4);
    private static final BlockPos TARGET = new BlockPos(56, 1, 56);

    private static GuidedMunition drone(GameTestHelper helper) {
        GuidedMunition drone = (GuidedMunition)((EntityType)ModEntities.GERAN2.get()).create(helper.getLevel());
        Vec3 start = Vec3.atBottomCenterOf(helper.absolutePos(START));
        drone.moveTo(start.x, start.y, start.z, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(drone);
        drone.launch(List.of(), Vec3.atBottomCenterOf(helper.absolutePos(TARGET)), 20.0, UUID.randomUUID());
        return drone;
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 200,
        batch = "strelaSelfDestruct",
        skyAccess = true
    )
    public static void strelaSelfDestructsWhenItsTargetIsGone(GameTestHelper helper) {
        GuidedMunition drone = drone(helper);
        StrelaMissileEntity[] missile = new StrelaMissileEntity[]{null};
        int[] gone = new int[]{-1};
        double[] lastY = new double[]{0.0};
        double ground = helper.absolutePos(BlockPos.ZERO).getY() + 1;
        helper.runAtTickTime(40L, () -> {
            missile[0] = (StrelaMissileEntity)((EntityType)ModEntities.STRELA_MISSILE.get()).create(helper.getLevel());
            Vec3 from = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(48, 2, 48)));
            missile[0].fire(from, drone.getBoundingBox().getCenter().subtract(from).normalize(), drone);
            helper.getLevel().addFreshEntity(missile[0]);
        });
        helper.runAtTickTime(44L, () -> {
            drone.discard();
            gone[0] = (int)helper.getTick();
        });
        helper.onEachTick(() -> {
            if (missile[0] != null && !missile[0].isRemoved()) {
                lastY[0] = missile[0].getY();
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(missile[0] != null && missile[0].isRemoved(), "the missile is still flying");
            helper.assertTrue(helper.getTick() - gone[0] >= 10L, "flew on only " + (helper.getTick() - gone[0]) + " ticks without a target");
            helper.assertTrue(lastY[0] > ground + 4.0, "it went off on the ground, not in the air");
        });
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 200,
        batch = "strelaStrikes",
        skyAccess = true
    )
    public static void strelaMissileStrikesItsDrone(GameTestHelper helper) {
        GuidedMunition drone = drone(helper);
        StrelaMissileEntity[] missile = new StrelaMissileEntity[]{null};
        helper.runAtTickTime(40L, () -> {
            missile[0] = (StrelaMissileEntity)((EntityType)ModEntities.STRELA_MISSILE.get()).create(helper.getLevel());
            Vec3 from = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(60, 2, 20)));
            missile[0].fire(from, drone.getBoundingBox().getCenter().subtract(from).normalize(), drone);
            helper.getLevel().addFreshEntity(missile[0]);
        });
        helper.succeedWhen(
            () -> {
                helper.assertTrue(missile[0] != null && missile[0].isRemoved(), "the missile is still flying");
                GuidedMunition.State st = drone.getState();
                helper.assertTrue(
                    drone.isRemoved() || st == GuidedMunition.State.FALLING || st == GuidedMunition.State.DETONATED,
                    "the missile went off and the drone flies on: " + st
                );
                drone.discard();
            }
        );
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 200,
        batch = "strelaWreck",
        skyAccess = true
    )
    public static void strelaMissileGoesOffOnAFallingDrone(GameTestHelper helper) {
        GuidedMunition drone = drone(helper);
        StrelaMissileEntity[] missile = new StrelaMissileEntity[]{null};
        Vec3[] wreck = new Vec3[]{null};
        helper.runAtTickTime(40L, () -> {
            drone.cripple();
            missile[0] = (StrelaMissileEntity)((EntityType)ModEntities.STRELA_MISSILE.get()).create(helper.getLevel());
            Vec3 from = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(60, 2, 20)));
            missile[0].fire(from, drone.getBoundingBox().getCenter().subtract(from).normalize(), drone);
            helper.getLevel().addFreshEntity(missile[0]);
        });
        helper.onEachTick(() -> {
            if (missile[0] != null && !missile[0].isRemoved() && !drone.isRemoved()) {
                wreck[0] = drone.getBoundingBox().getCenter();
            }
        });
        helper.succeedWhen(
            () -> {
                helper.assertTrue(missile[0] != null && missile[0].isRemoved(), "the missile is still flying");
                Vec3 at = StrelaMissileEntity.lastWarhead();
                helper.assertTrue(
                    at != null && wreck[0] != null && at.distanceTo(wreck[0]) < 5.0,
                    "the warhead did not go off on the falling drone: "
                        + (at != null && wreck[0] != null ? Math.round(at.distanceTo(wreck[0])) + " blocks off" : "none")
                );
                drone.discard();
            }
        );
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 120,
        batch = "airburst",
        skyAccess = true
    )
    public static void roundBurstsBesideADroneItMisses(GameTestHelper helper) {
        GuidedMunition drone = drone(helper);
        Player gun = helper.makeMockPlayer(GameType.SURVIVAL);
        boolean[] burst = new boolean[]{false};
        helper.runAtTickTime(
            40L,
            () -> {
                Vec3 c = drone.getBoundingBox().getCenter();
                Vec3 v = drone.getDeltaMovement();
                Vec3 from = c.add(12.0, 1.8, -12.0);
                Vec3 aim = c.add(v.scale(from.distanceTo(c) / 40.0)).add(0.0, 1.8, 0.0);
                Ballistics.fire(
                    helper.getLevel(),
                    gun,
                    from,
                    aim.subtract(from),
                    40.0,
                    100.0,
                    e -> false,
                    (e, at) -> {},
                    new Ballistics.Fuse(2.5, (m, at) -> burst[0] |= m == drone)
                );
            }
        );
        helper.runAtTickTime(44L, () -> {
            helper.assertTrue(burst[0], "the round flew past the drone without bursting");
            drone.discard();
            helper.succeed();
        });
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 120,
        batch = "airburstMiss",
        skyAccess = true
    )
    public static void roundThatMissesBurstsAHundredBlocksOn(GameTestHelper helper) {
        GuidedMunition drone = drone(helper);
        Player gun = helper.makeMockPlayer(GameType.SURVIVAL);
        Vec3[] from = new Vec3[]{null};
        Vec3[] passed = new Vec3[]{null};
        helper.runAtTickTime(
            40L,
            () -> {
                Vec3 c = drone.getBoundingBox().getCenter();
                Vec3 v = drone.getDeltaMovement();
                from[0] = c.add(12.0, 1.0, -12.0);
                passed[0] = c.add(v.scale(from[0].distanceTo(c) / 40.0)).add(0.0, 8.0, 0.0);
                Ballistics.fire(
                    helper.getLevel(),
                    gun,
                    from[0],
                    passed[0].subtract(from[0]),
                    40.0,
                    400.0,
                    e -> false,
                    (e, at) -> {},
                    new Ballistics.Fuse(2.5, (m, at) -> {})
                );
            }
        );
        helper.runAtTickTime(52L, () -> {
            Vec3 at = Ballistics.lastBurst();
            helper.assertTrue(at != null && at.distanceTo(from[0]) < 300.0, "the round flew on to the end of its range");
            double on = at.distanceTo(passed[0]);
            helper.assertTrue(on > 50.0 && on < 170.0, "burst " + Math.round(on) + " blocks past the drone, not about a hundred");
            drone.discard();
            helper.succeed();
        });
    }
}
