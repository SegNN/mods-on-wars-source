package com.irondrone.test;

import com.irondrone.entity.AirDefence;
import com.irondrone.entity.ArmyTruckEntity;
import com.irondrone.entity.Ballistics;
import com.irondrone.entity.BanderolEntity;
import com.irondrone.entity.GepardEntity;
import com.irondrone.entity.GuidedMunition;
import com.irondrone.entity.MunitionTypes;
import com.irondrone.entity.OrionEntity;
import com.irondrone.entity.Strela10Entity;
import com.irondrone.entity.StrelaMissileEntity;
import com.irondrone.mission.SalvoScheduler;
import com.irondrone.registry.ModEntities;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.IntSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("irondrone")
@PrefixGameTestTemplate(false)
public class MunitionTests {
    private static final BlockPos START = new BlockPos(4, 1, 4);
    private static final BlockPos TARGET = new BlockPos(56, 1, 56);
    private static final double NEAR_PASS = 6.0;

    @GameTest(
        template = "flat",
        timeoutTicks = 600
    )
    public static void geran2HitsTarget(GameTestHelper helper) {
        hitsTarget(helper, launch(helper, (GuidedMunition)((EntityType)ModEntities.GERAN2.get()).create(helper.getLevel())));
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 400
    )
    public static void banderolHitsTarget(GameTestHelper helper) {
        hitsTarget(helper, launch(helper, (GuidedMunition)((EntityType)ModEntities.BANDEROL.get()).create(helper.getLevel())));
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 600
    )
    public static void geran2SpiralsDownWithoutWing(GameTestHelper helper) {
        GuidedMunition munition = launch(helper, (GuidedMunition)((EntityType)ModEntities.GERAN2.get()).create(helper.getLevel()));
        boolean[] fell = new boolean[]{false};
        helper.runAfterDelay(50L, () -> {
            helper.assertTrue(munition.isFlying(), "should be flying before the wing is hit");
            munition.getParts()[4].hurt(helper.getLevel().damageSources().generic(), 100.0F);
            helper.assertTrue(munition.getState() == GuidedMunition.State.FALLING, "losing a wing should make it fall");
        });
        helper.onEachTick(() -> fell[0] |= munition.getState() == GuidedMunition.State.FALLING);
        helper.succeedWhen(() -> {
            helper.assertTrue(fell[0], "never fell");
            helper.assertTrue(munition.getState() == GuidedMunition.State.DETONATED || munition.isRemoved(), "has not crashed yet");
        });
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 700
    )
    public static void geran2FliesRouteThenHitsTarget(GameTestHelper helper) {
        GuidedMunition munition = (GuidedMunition)((EntityType)ModEntities.GERAN2.get()).create(helper.getLevel());
        Vec3 start = Vec3.atBottomCenterOf(helper.absolutePos(START));
        munition.moveTo(start.x, start.y, start.z, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(munition);
        Vec3 waypoint = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(56, 1, 8)));
        munition.launch(List.of(waypoint), Vec3.atBottomCenterOf(helper.absolutePos(TARGET)), 20.0, helper.makeMockPlayer(GameType.SURVIVAL).getUUID());
        double[] closest = new double[]{Double.MAX_VALUE};
        helper.onEachTick(() -> {
            if (munition.isFlying()) {
                closest[0] = Math.min(closest[0], Math.hypot(munition.getX() - waypoint.x, munition.getZ() - waypoint.z));
            }
        });
        hitsTarget(helper, munition);
        helper.onEachTick(() -> {
            if (munition.getState() == GuidedMunition.State.DETONATED) {
                helper.assertTrue(closest[0] < 10.0, "never passed the waypoint (closest " + (int)closest[0] + ")");
            }
        });
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 700
    )
    public static void geran2DivesIntoTheGroundUnderATargetGone(GameTestHelper helper) {
        GuidedMunition munition = (GuidedMunition)((EntityType)ModEntities.GERAN2.get()).create(helper.getLevel());
        Vec3 start = Vec3.atBottomCenterOf(helper.absolutePos(START));
        munition.moveTo(start.x, start.y, start.z, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(munition);
        Vec3 target = Vec3.atBottomCenterOf(helper.absolutePos(TARGET)).add(0.0, 12.0, 0.0);
        munition.launch(List.of(), target, 30.0, helper.makeMockPlayer(GameType.SURVIVAL).getUUID());
        hitsTarget(helper, munition);
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 260,
        batch = "orionTakesOff",
        skyAccess = true
    )
    public static void orionTakesOffFromAField(GameTestHelper helper) {
        OrionEntity orion = (OrionEntity)((EntityType)ModEntities.ORION.get()).create(helper.getLevel());
        Vec3 site = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(4, 2, 4)));
        Vec3 along = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(92, 2, 92))).subtract(site).normalize();
        orion.moveTo(site.x, site.y, site.z, (float)Math.toDegrees(Math.atan2(-along.x, along.z)), 0.0F);
        helper.getLevel().addFreshEntity(orion);
        double ground = site.y;
        helper.runAtTickTime(5L, () -> orion.launch(List.of(), site.add(along.scale(3000.0)), 60.0, UUID.randomUUID()));
        helper.runAtTickTime(45L, () -> {
            helper.assertTrue(orion.getState() == GuidedMunition.State.TAKEOFF, "not on its run: " + orion.getState());
            helper.assertTrue(orion.getY() - ground < 0.6, "off the ground already, " + (orion.getY() - ground) + " up");
            double run = orion.position().subtract(site).dot(along);
            helper.assertTrue(run > 3.0 && run < 15.0, "not running along the field slowly: " + run);
        });
        helper.runAtTickTime(85L, () -> {
            helper.assertTrue(orion.getState() == GuidedMunition.State.TAKEOFF, "not on its run: " + orion.getState());
            helper.assertTrue(orion.getY() - ground < 0.6, "off the ground already four seconds in, " + (orion.getY() - ground) + " up");
        });
        helper.onEachTick(() -> {
            if (helper.getTick() > 5L && orion.getState() != GuidedMunition.State.TAKEOFF) {
                helper.assertTrue(orion.getState() == GuidedMunition.State.LAUNCH, "not climbing out: " + orion.getState());
                helper.assertTrue(orion.getY() - ground > 7.0, "off its run only " + (orion.getY() - ground) + " up");
                double run = orion.position().subtract(site).dot(along);
                helper.assertTrue(run > 60.0, "off the ground and up after a run of only " + Math.round(run) + " blocks");
                orion.discard();
                helper.succeed();
            }
        });
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 60
    )
    public static void orionWillNotRunIntoAWall(GameTestHelper helper) {
        OrionEntity orion = (OrionEntity)((EntityType)ModEntities.ORION.get()).create(helper.getLevel());
        Vec3 site = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(30, 2, 10)));
        Vec3 along = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(30, 2, 60))).subtract(site).normalize();
        orion.moveTo(site.x, site.y, site.z, (float)Math.toDegrees(Math.atan2(-along.x, along.z)), 0.0F);
        helper.getLevel().addFreshEntity(orion);

        for (int x = 27; x <= 33; x++) {
            for (int y = 2; y <= 3; y++) {
                helper.setBlock(new BlockPos(x, y, 30), Blocks.STONE);
            }
        }

        helper.runAtTickTime(5L, () -> orion.launch(List.of(), site.add(along.scale(3000.0)), 60.0, UUID.randomUUID()));
        helper.runAtTickTime(12L, () -> helper.assertTrue(orion.getState() != GuidedMunition.State.TAKEOFF, "set off on a run into the wall"));
        helper.runAtTickTime(40L, () -> {
            helper.assertTrue(orion.isFlying() && orion.getState() != GuidedMunition.State.FALLING, "not up and away: " + orion.getState());
            helper.assertTrue(orion.getY() > site.y + 3.0, "not climbing over the wall: " + (orion.getY() - site.y));
            orion.discard();
            helper.succeed();
        });
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 60,
        batch = "orionCarriesRun",
        skyAccess = true
    )
    public static void orionKeepsItsBanderolsOnItsRun(GameTestHelper helper) {
        Vec3 site = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(4, 2, 4)));
        Vec3 along = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(92, 2, 92))).subtract(site).normalize();
        OrionEntity orion = (OrionEntity)((EntityType)ModEntities.ORION.get()).create(helper.getLevel());
        orion.moveTo(site.x, site.y, site.z, (float)Math.toDegrees(Math.atan2(-along.x, along.z)), 0.0F);
        helper.getLevel().addFreshEntity(orion);
        helper.assertTrue(orion.hangBanderol() && orion.hangBanderol(), "two Banderols did not go on");
        helper.assertFalse(orion.hangBanderol(), "a third Banderol went on");
        helper.assertTrue(orion.carriedCount() == 2, "the Orion carries " + orion.carriedCount() + " Banderols, not two");
        helper.runAtTickTime(5L, () -> orion.launch(List.of(), site.add(along.scale(3000.0)), 120.0, UUID.randomUUID()));
        helper.runAtTickTime(40L, () -> {
            helper.assertTrue(orion.getState() == GuidedMunition.State.TAKEOFF, "not on its run: " + orion.getState());
            helper.assertTrue(orion.carriedCount() == 2, "lost a Banderol on the ground");
            helper.assertFalse(orion.release(site.add(along.scale(60.0))), "it let one go on its run along the ground");
            orion.discard();
            helper.succeed();
        });
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 400,
        batch = "orionCarries",
        skyAccess = true
    )
    public static void orionLetsItsBanderolGo(GameTestHelper helper) {
        Vec3 site = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(8, 40, 8)));
        Vec3 floor = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(8, 2, 8)));
        Vec3 along = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(88, 40, 88))).subtract(site).normalize();
        Vec3 target = floor.add(along.scale(60.0));
        OrionEntity orion = (OrionEntity)((EntityType)ModEntities.ORION.get()).create(helper.getLevel());
        orion.moveTo(site.x, site.y, site.z, (float)Math.toDegrees(Math.atan2(-along.x, along.z)), 0.0F);
        helper.getLevel().addFreshEntity(orion);
        helper.assertTrue(orion.hangBanderol() && orion.hangBanderol(), "two Banderols did not go on");
        orion.launch(List.of(), site.add(along.scale(3000.0)), 120.0, UUID.randomUUID());
        GuidedMunition[] banderol = new GuidedMunition[]{null};
        Vec3[] last = new Vec3[]{null};
        helper.onEachTick(() -> {
            if (banderol[0] != null && banderol[0].getState() != GuidedMunition.State.DETONATED && !banderol[0].isRemoved()) {
                last[0] = banderol[0].position();
            }
        });
        helper.onEachTick(() -> {
            if (banderol[0] == null && helper.getTick() > 15L && orion.isFlying() && orion.getState() != GuidedMunition.State.TAKEOFF) {
                banderol[0] = orion.carried();
                helper.assertTrue(banderol[0] instanceof BanderolEntity, "the Orion carries no Banderol");
                helper.assertTrue(orion.release(target), "the Orion would not let it go");
                helper.assertTrue(!banderol[0].isPassenger() && banderol[0].isFlying(), "the Banderol is not flying on its own");
                helper.assertTrue(orion.carriedCount() == 1, "the other Banderol went too, or fell off");
            }
        });
        helper.succeedWhen(
            () -> {
                helper.assertTrue(
                    banderol[0] != null && (banderol[0].getState() == GuidedMunition.State.DETONATED || banderol[0].isRemoved()),
                    "has not struck yet: Orion "
                        + orion.getState()
                        + " "
                        + Math.round(orion.getY() - floor.y)
                        + " up, "
                        + Math.round(orion.position().subtract(floor).dot(along))
                        + " along; Banderol "
                        + (
                            banderol[0] == null
                                ? "not let go"
                                : banderol[0].getState()
                                    + " "
                                    + Math.round(banderol[0].getY() - floor.y)
                                    + " up, "
                                    + Math.round(banderol[0].position().subtract(floor).dot(along))
                                    + " along"
                        )
                );
                double miss = Math.hypot(last[0].x - target.x, last[0].z - target.z);
                helper.assertTrue(miss < 6.0, "struck " + (int)miss + " blocks from the spot");
                orion.discard();
            }
        );
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 120,
        batch = "orionDrops",
        skyAccess = true
    )
    public static void banderolDropsClearBeforeItsEngineLights(GameTestHelper helper) {
        Vec3 site = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(8, 60, 8)));
        Vec3 along = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(88, 60, 88))).subtract(site).normalize();
        OrionEntity orion = (OrionEntity)((EntityType)ModEntities.ORION.get()).create(helper.getLevel());
        orion.moveTo(site.x, site.y, site.z, (float)Math.toDegrees(Math.atan2(-along.x, along.z)), 0.0F);
        helper.getLevel().addFreshEntity(orion);
        helper.assertTrue(orion.hangBanderol(), "no Banderol went on");
        orion.launch(List.of(), site.add(along.scale(3000.0)), 120.0, UUID.randomUUID());
        GuidedMunition[] banderol = new GuidedMunition[]{null};
        double[] at = new double[]{0.0, 0.0};
        helper.onEachTick(() -> {
            if (banderol[0] == null && helper.getTick() > 15L && orion.isFlying() && orion.getState() != GuidedMunition.State.TAKEOFF) {
                banderol[0] = orion.carried();
                at[0] = banderol[0].getY();
                at[1] = helper.getTick();
                helper.assertTrue(orion.release(site.add(along.scale(2000.0)).subtract(0.0, 58.0, 0.0)), "the Orion would not let it go");
            }
        });
        helper.succeedWhen(
            () -> {
                helper.assertTrue(banderol[0] != null, "not let go yet");
                double since = helper.getTick() - at[1];
                helper.assertTrue(since > 33.0, "only " + since + " ticks since it was let go");
                helper.assertTrue(
                    banderol[0].getState() == GuidedMunition.State.CRUISE || banderol[0].getState() == GuidedMunition.State.DIVE,
                    "its engine did not light: " + banderol[0].getState()
                );
                helper.assertTrue(banderol[0].engineRunning(), "flying on with its engine cold");
                banderol[0].discard();
                orion.discard();
            }
        );
        helper.runAtTickTime(
            30L,
            () -> {
                helper.assertTrue(
                    banderol[0] != null && banderol[0].getState() == GuidedMunition.State.DROP,
                    "not falling clear: " + (banderol[0] == null ? "not let go" : banderol[0].getState())
                );
                helper.assertFalse(banderol[0].engineRunning(), "its engine lit at once");
                helper.assertTrue(banderol[0].getY() < at[0] - 0.5, "it is not falling: " + (banderol[0].getY() - at[0]));
                helper.assertTrue(banderol[0].getXRot() > 2.0F, "its nose is not going down: " + banderol[0].getXRot());
            }
        );
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 200,
        batch = "droneCourse",
        skyAccess = true
    )
    public static void droneTakesTheCourseLaidOnItsMap(GameTestHelper helper) {
        Vec3 site = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(8, 60, 8)));
        Vec3 along = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(88, 60, 88))).subtract(site).normalize();
        Vec3 aside = new Vec3(-along.z, 0.0, along.x);
        OrionEntity orion = (OrionEntity)((EntityType)ModEntities.ORION.get()).create(helper.getLevel());
        orion.moveTo(site.x, site.y, site.z, (float)Math.toDegrees(Math.atan2(-along.x, along.z)), 0.0F);
        helper.getLevel().addFreshEntity(orion);
        orion.launchAloft(List.of(), site.add(along.scale(3000.0)), 120.0, UUID.randomUUID());
        Vec3 waypoint = site.add(aside.scale(1500.0));
        Vec3 loiter = site.add(aside.scale(1500.0)).add(along.scale(1500.0));
        helper.runAtTickTime(10L, () -> {
            helper.assertTrue(orion.reroute(List.of(waypoint), loiter), "it would not take the new course");
            helper.assertTrue(orion.target().distanceTo(loiter) < 1.0E-6, "its target is not the new one");
        });
        helper.runAtTickTime(150L, () -> {
            Vec3 heading = orion.getDeltaMovement().multiply(1.0, 0.0, 1.0).normalize();
            Vec3 toWaypoint = waypoint.subtract(orion.position()).multiply(1.0, 0.0, 1.0).normalize();
            helper.assertTrue(heading.dot(toWaypoint) > 0.95, "not heading for the new waypoint: " + heading + " vs " + toWaypoint);
            orion.discard();
            helper.succeed();
        });
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 400,
        batch = "shotApart"
    )
    public static void onlyAGeranShotApartFliesToPieces(GameTestHelper helper) {
        GuidedMunition struck = launch(helper, (GuidedMunition)((EntityType)ModEntities.GERAN2.get()).create(helper.getLevel()));
        List<GuidedMunition> shot = new ArrayList<>();
        helper.runAtTickTime(40L, () -> {
            for (int i = 0; i < 12; i++) {
                GuidedMunition m = launch(helper, (GuidedMunition)((EntityType)ModEntities.GERAN2.get()).create(helper.getLevel()));
                m.setPos(m.getX() + i * 3, m.getY() + 30.0, m.getZ());
                m.setDeltaMovement(0.0, 0.0, 1.0);
                shot.add(m);
            }
        });
        helper.runAtTickTime(45L, () -> shot.forEach(GuidedMunition::intercept));
        helper.succeedWhen(() -> {
            helper.assertTrue(struck.getState() == GuidedMunition.State.DETONATED, "has not struck yet");
            helper.assertFalse(struck.shotApart(), "struck the ground and flew to pieces");
            long apart = shot.stream().filter(m -> m.getState() == GuidedMunition.State.DETONATED && m.shotApart()).count();
            long fell = shot.stream().filter(m -> m.getState() == GuidedMunition.State.FALLING).count();
            helper.assertTrue(apart > 0L, "none shot apart in the air");
            helper.assertTrue(apart + fell == shot.size(), "shot ones neither went off in the air nor fell");
            shot.forEach(Entity::discard);
        });
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 100,
        batch = "banderolHeight",
        skyAccess = true
    )
    public static void banderolFliesAtTheHeightSet(GameTestHelper helper) {
        Vec3 site = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(8, 60, 8)));
        Vec3 along = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(88, 60, 88))).subtract(site).normalize();
        OrionEntity orion = (OrionEntity)((EntityType)ModEntities.ORION.get()).create(helper.getLevel());
        orion.moveTo(site.x, site.y, site.z, (float)Math.toDegrees(Math.atan2(-along.x, along.z)), 0.0F);
        helper.getLevel().addFreshEntity(orion);
        helper.assertTrue(orion.hangBanderol() && orion.hangBanderol(), "two Banderols did not go on");
        orion.launchAloft(List.of(), site.add(along.scale(3000.0)), 120.0, UUID.randomUUID());
        helper.runAtTickTime(10L, () -> {
            GuidedMunition high = orion.carried();
            helper.assertTrue(orion.release(site.add(along.scale(2000.0)), 150.0), "the first would not go");
            helper.assertTrue(high.cruiseAltitude() == 150.0, "it flies at " + high.cruiseAltitude() + ", not the 150 set");
            GuidedMunition own = orion.carried();
            helper.assertTrue(orion.release(site.add(along.scale(2000.0))), "the second would not go");
            helper.assertTrue(own.cruiseAltitude() == 120.0, "one let go without a height flies at " + own.cruiseAltitude());
            high.discard();
            own.discard();
            orion.discard();
            helper.succeed();
        });
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 20
    )
    public static void mq9TakesNoBanderols(GameTestHelper helper) {
        OrionEntity mq9 = (OrionEntity)((EntityType)ModEntities.MQ9.get()).create(helper.getLevel());
        Vec3 site = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(20, 2, 20)));
        mq9.moveTo(site.x, site.y, site.z, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(mq9);
        helper.assertFalse(mq9.hangBanderol(), "a Banderol went on an MQ-9");
        mq9.discard();
        helper.succeed();
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 200
    )
    public static void salvoLaunchesOnSchedule(GameTestHelper helper) {
        long now = helper.getLevel().getGameTime();
        Vec3 site = Vec3.atBottomCenterOf(helper.absolutePos(START));
        Vec3 target = Vec3.atBottomCenterOf(helper.absolutePos(TARGET));
        UUID owner = UUID.randomUUID();

        for (int i = 0; i < 3; i++) {
            SalvoScheduler.schedule(
                new SalvoScheduler.Launch(
                    helper.getLevel().dimension(),
                    now + 20L + i * 20L,
                    owner,
                    MunitionTypes.GERAN2,
                    null,
                    site.add(i * 2, 0.0, 0.0),
                    0.0F,
                    List.of(),
                    target,
                    20
                )
            );
        }

        Set<UUID> launched = new HashSet<>();
        helper.onEachTick(
            () -> helper.getLevel()
                .getEntitiesOfClass(
                    GuidedMunition.class,
                    new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(200.0),
                    m -> m.getState() != GuidedMunition.State.IDLE && owner.equals(m.ownerId())
                )
                .forEach(m -> launched.add(m.getUUID()))
        );
        IntSupplier flying = launched::size;
        helper.runAtTickTime(15L, () -> helper.assertTrue(flying.getAsInt() == 0, "launched before the start delay"));
        helper.runAtTickTime(30L, () -> helper.assertTrue(flying.getAsInt() == 1, "expected 1 launched after 1.5 s"));
        helper.succeedWhen(
            () -> {
                helper.assertTrue(flying.getAsInt() == 3, "expected all 3 launched");
                helper.getLevel()
                    .getEntitiesOfClass(GuidedMunition.class, new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(200.0), m -> owner.equals(m.ownerId()))
                    .forEach(Entity::discard);
            }
        );
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 500,
        batch = "strelaShootsDownGeran2",
        skyAccess = true
    )
    public static void strelaShootsDownGeran2(GameTestHelper helper) {
        strelaShootsDown(helper, (GuidedMunition)((EntityType)ModEntities.GERAN2.get()).create(helper.getLevel()), 0, new BlockPos(90, 1, 90), true);
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 500,
        batch = "strelaShootsDownGeran4",
        skyAccess = true
    )
    public static void strelaShootsDownGeran4(GameTestHelper helper) {
        strelaShootsDown(helper, (GuidedMunition)((EntityType)ModEntities.GERAN4.get()).create(helper.getLevel()), 0, new BlockPos(90, 1, 90), true);
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 500,
        batch = "strelaShootsDownGeran5",
        skyAccess = true
    )
    public static void strelaShootsDownGeran5(GameTestHelper helper) {
        strelaShootsDown(helper, (GuidedMunition)((EntityType)ModEntities.GERAN5.get()).create(helper.getLevel()), 70, new BlockPos(600, 1, 600), false);
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 500,
        batch = "strelaShootsDownOrion",
        skyAccess = true
    )
    public static void strelaShootsDownOrion(GameTestHelper helper) {
        strelaShootsDown(helper, (GuidedMunition)((EntityType)ModEntities.ORION.get()).create(helper.getLevel()), 0, new BlockPos(90, 1, 90), true);
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 1100,
        batch = "orion",
        skyAccess = true
    )
    public static void orionCirclesOverTarget(GameTestHelper helper) {
        GuidedMunition orion = (GuidedMunition)((EntityType)ModEntities.ORION.get()).create(helper.getLevel());
        Vec3 start = Vec3.atBottomCenterOf(helper.absolutePos(START));
        Vec3 target = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(48, 1, 48)));
        orion.moveTo(start.x, start.y, start.z, -45.0F, 0.0F);
        helper.getLevel().addFreshEntity(orion);
        orion.launch(List.of(), target, 30.0, UUID.randomUUID());
        helper.runAfterDelay(1000L, () -> {
            helper.assertTrue(orion.getState() == GuidedMunition.State.LOITER, "should be circling, is " + orion.getState());
            double r = Math.hypot(orion.getX() - target.x, orion.getZ() - target.z);
            helper.assertTrue(r > 60.0 && r < 100.0, "should circle about 80 blocks out, is " + (int)r);
            helper.assertTrue(orion.getY() - target.y > 100.0, "should stay high, out of the guns' reach");
            orion.discard();
            helper.succeed();
        });
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 500,
        batch = "strelaOperatorShootsDownGeran2",
        skyAccess = true
    )
    public static void strelaOperatorShootsDownGeran2(GameTestHelper helper) {
        Strela10Entity strela = (Strela10Entity)((EntityType)ModEntities.STRELA10.get()).create(helper.getLevel());
        Vec3 site = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(48, 1, 48)));
        strela.moveTo(site.x, site.y, site.z, 135.0F, 0.0F);
        helper.getLevel().addFreshEntity(strela);
        Player operator = helper.makeMockPlayer(GameType.SURVIVAL);
        operator.moveTo(site.x, site.y + 2.0, site.z);
        helper.assertTrue(operator.startRiding(strela, true), "could not take the operator's seat");
        GuidedMunition drone = (GuidedMunition)((EntityType)ModEntities.GERAN2.get()).create(helper.getLevel());
        Vec3 start = Vec3.atBottomCenterOf(helper.absolutePos(START));
        drone.moveTo(start.x, start.y, start.z, -45.0F, 0.0F);
        helper.getLevel().addFreshEntity(drone);
        drone.launch(List.of(), Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(90, 1, 90))), 20.0, UUID.randomUUID());
        helper.assertFalse(strela.operatorFire(operator), "fired without a lock");
        boolean[] fired = new boolean[]{false};
        helper.onEachTick(() -> {
            if (drone.isFlying() && drone.getState() != GuidedMunition.State.FALLING) {
                Vec3 to = drone.getBoundingBox().getCenter().subtract(strela.trunnion());
                operator.setYRot((float)(Math.atan2(-to.x, to.z) * 180.0 / Math.PI));
                operator.setXRot((float)(-Math.atan2(to.y, Math.hypot(to.x, to.z)) * 180.0 / Math.PI));
                if (strela.locked() && !fired[0]) {
                    fired[0] = strela.operatorFire(operator);
                }
            }
        });
        helper.succeedWhen(
            () -> {
                helper.assertTrue(fired[0], "the operator never got a lock to fire on");
                GuidedMunition.State state = drone.getState();
                helper.assertTrue(
                    state == GuidedMunition.State.FALLING || state == GuidedMunition.State.DETONATED || drone.isRemoved(), "the drone is still flying"
                );
            }
        );
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 80
    )
    public static void strelaReloadsByItself(GameTestHelper helper) {
        Strela10Entity strela = (Strela10Entity)((EntityType)ModEntities.STRELA10.get()).create(helper.getLevel());
        Vec3 site = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(48, 1, 48)));
        strela.moveTo(site.x, site.y, site.z, 0.0F, 0.0F);
        strela.setMode(Strela10Entity.Mode.OFF);
        CompoundTag tag = strela.saveWithoutId(new CompoundTag());
        tag.putInt("Ammo", 3);
        tag.putInt("AutoReload", 280);
        strela.load(tag);
        helper.getLevel().addFreshEntity(strela);
        helper.runAtTickTime(
            5L,
            () -> helper.assertTrue(
                strela.ammo() == 3 && strela.reloadSeconds() == 1, "expected 3 rounds and 1 s to go, got " + strela.ammo() + " and " + strela.reloadSeconds()
            )
        );
        helper.runAtTickTime(60L, () -> {
            helper.assertTrue(strela.ammo() == 4, "never reloaded: " + strela.ammo());
            helper.assertTrue(strela.reloadSeconds() == 0, "still counting down with a full launcher");
            helper.succeed();
        });
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 500,
        batch = "gepardBotShootsDownGeran2"
    )
    public static void gepardBotShootsDownGeran2(GameTestHelper helper) {
        GepardEntity gepard = (GepardEntity)((EntityType)ModEntities.GEPARD.get()).create(helper.getLevel());
        Vec3 site = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(48, 1, 48)));
        gepard.moveTo(site.x, site.y, site.z, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(gepard);
        GuidedMunition drone = (GuidedMunition)((EntityType)ModEntities.GERAN2.get()).create(helper.getLevel());
        Vec3 start = Vec3.atBottomCenterOf(helper.absolutePos(START));
        drone.moveTo(start.x, start.y, start.z, -45.0F, 0.0F);
        helper.getLevel().addFreshEntity(drone);
        drone.launch(List.of(), Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(90, 1, 90))), 20.0, UUID.randomUUID());
        helper.succeedWhen(
            () -> {
                helper.assertTrue(gepard.ammo() < 640, "the Gepard never fired");
                GuidedMunition.State state = drone.getState();
                helper.assertTrue(
                    state == GuidedMunition.State.FALLING || state == GuidedMunition.State.DETONATED || drone.isRemoved(), "the drone is still flying"
                );
            }
        );
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 60
    )
    public static void gepardGunnerFiresOnTrigger(GameTestHelper helper) {
        GepardEntity gepard = (GepardEntity)((EntityType)ModEntities.GEPARD.get()).create(helper.getLevel());
        Vec3 site = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(48, 1, 48)));
        gepard.moveTo(site.x, site.y, site.z, 0.0F, 0.0F);
        gepard.setMode(Strela10Entity.Mode.OFF);
        helper.getLevel().addFreshEntity(gepard);
        Player gunner = helper.makeMockPlayer(GameType.SURVIVAL);
        gunner.moveTo(site.x, site.y + 2.0, site.z);
        helper.assertTrue(gunner.startRiding(gepard, true), "could not take the gunner's seat");
        gunner.setYRot(-90.0F);
        gunner.setXRot(-40.0F);
        int full = 640;
        helper.runAtTickTime(
            20L,
            () -> {
                helper.assertTrue(gepard.ammo() == full, "fired without the trigger");
                helper.assertTrue(
                    Math.abs(Mth.wrapDegrees(gepard.turretYaw() + 90.0F)) < 1.0F && Math.abs(gepard.gunPitch() - 40.0F) < 1.0F,
                    "the turret did not follow the aim: " + gepard.turretYaw() + " / " + gepard.gunPitch()
                );
                gepard.trigger(gunner, true);
            }
        );
        helper.runAtTickTime(40L, () -> {
            int fired = full - gepard.ammo();
            helper.assertTrue(fired >= 18 && fired <= 21, "expected about 20 rounds in a second, got " + fired);
            gepard.trigger(gunner, false);
        });
        helper.runAtTickTime(50L, () -> {
            helper.assertTrue(full - gepard.ammo() <= 22, "kept firing after release");
            float g2 = GepardEntity.killChance(2.5);
            float jet = GepardEntity.killChance(7.0);
            helper.assertTrue(g2 > 0.01F && jet > 0.0F && jet < g2, "odds " + g2 + " / " + jet);
            helper.succeed();
        });
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 260
    )
    public static void gepardGunnerKnocksOutALorry(GameTestHelper helper) {
        GepardEntity gepard = (GepardEntity)((EntityType)ModEntities.GEPARD.get()).create(helper.getLevel());
        Vec3 site = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(16, 1, 48)));
        gepard.moveTo(site.x, site.y, site.z, 0.0F, 0.0F);
        gepard.setMode(Strela10Entity.Mode.OFF);
        helper.getLevel().addFreshEntity(gepard);
        ArmyTruckEntity truck = (ArmyTruckEntity)((EntityType)ModEntities.KAMAZ.get()).create(helper.getLevel());
        Vec3 there = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(46, 1, 48)));
        truck.moveTo(there.x, there.y, there.z, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(truck);
        Player gunner = helper.makeMockPlayer(GameType.SURVIVAL);
        gunner.moveTo(site.x, site.y + 2.0, site.z);
        helper.assertTrue(gunner.startRiding(gepard, true), "could not take the gunner's seat");
        gunner.setYRot(-90.0F);
        gunner.setXRot(2.0F);
        helper.runAtTickTime(20L, () -> gepard.trigger(gunner, true));
        helper.succeedWhen(() -> {
            helper.assertTrue(truck.isWreck(), "the truck still stands: " + truck.integrity());
            gepard.trigger(gunner, false);
        });
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 400
    )
    public static void gepardKnockedOutByDrone(GameTestHelper helper) {
        GepardEntity gepard = (GepardEntity)((EntityType)ModEntities.GEPARD.get()).create(helper.getLevel());
        Vec3 site = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(60, 1, 60)));
        gepard.moveTo(site.x, site.y, site.z, 0.0F, 0.0F);
        gepard.setMode(Strela10Entity.Mode.OFF);
        helper.getLevel().addFreshEntity(gepard);
        GuidedMunition drone = (GuidedMunition)((EntityType)ModEntities.GERAN2.get()).create(helper.getLevel());
        Vec3 start = Vec3.atBottomCenterOf(helper.absolutePos(START));
        drone.moveTo(start.x, start.y, start.z, -45.0F, 0.0F);
        helper.getLevel().addFreshEntity(drone);
        drone.launch(List.of(), site, 20.0, UUID.randomUUID());
        helper.succeedWhen(() -> {
            helper.assertTrue(gepard.isWreck(), "the Gepard survived the strike");
            helper.assertFalse(gepard.isRemoved(), "the wreck vanished at once");
            helper.assertFalse(AirDefence.LOADED.contains(gepard), "a wreck is still an air defence site");
            Player p = helper.makeMockPlayer(GameType.SURVIVAL);
            helper.assertFalse(p.startRiding(gepard), "a wreck can be sat in");
        });
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 100
    )
    public static void gepardTipsOverAnEdge(GameTestHelper helper) {
        BlockPos base = helper.absolutePos(new BlockPos(48, 2, 20));

        for (int back = 1; back <= 8; back++) {
            for (int side = -4; side <= 4; side++) {
                helper.getLevel().setBlockAndUpdate(base.offset(side, 0, -back), Blocks.STONE.defaultBlockState());
            }
        }

        GepardEntity tipping = (GepardEntity)((EntityType)ModEntities.GEPARD.get()).create(helper.getLevel());
        Vec3 shelf = Vec3.atBottomCenterOf(base.offset(0, 1, 0));
        tipping.moveTo(shelf.x, shelf.y, shelf.z, 0.0F, 0.0F);
        tipping.setMode(Strela10Entity.Mode.OFF);
        helper.getLevel().addFreshEntity(tipping);
        GepardEntity level = (GepardEntity)((EntityType)ModEntities.GEPARD.get()).create(helper.getLevel());
        Vec3 flat = Vec3.atBottomCenterOf(base.offset(12, 0, 0));
        level.moveTo(flat.x, flat.y, flat.z, 0.0F, 0.0F);
        level.setMode(Strela10Entity.Mode.OFF);
        helper.getLevel().addFreshEntity(level);
        helper.runAtTickTime(
            80L,
            () -> {
                float pitch = (float)Math.toDegrees(tipping.suspension.pitch);
                double drop = shelf.y - tipping.getY();
                helper.assertTrue(drop > 0.05 && drop < 1.0, "its middle should rest between the shelf and the ground below: dropped " + drop);
                helper.assertTrue(pitch < -6.0F && pitch > -25.0F, "hull did not tip over the edge: pitch " + pitch);
                double[] t = tipping.suspension.travel;
                helper.assertTrue(Math.min(t[1], t[2]) < -0.05, "the wheels over the drop did not hang: " + Arrays.toString(t) + " pitch " + pitch);
                float still = (float)Math.toDegrees(level.suspension.pitch);
                helper.assertTrue(
                    Math.abs(still) < 0.5 && Math.abs(level.suspension.heave - level.getY()) < 0.05,
                    "not level on the level: pitch " + still + ", heave " + (level.suspension.heave - level.getY())
                );
                helper.succeed();
            }
        );
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 200
    )
    public static void gepardHullCollides(GameTestHelper helper) {
        BlockPos base = helper.absolutePos(new BlockPos(48, 2, 20));
        BlockState stone = Blocks.STONE.defaultBlockState();

        for (int up = 0; up < 2; up++) {
            for (int side = -6; side <= 6; side++) {
                helper.getLevel().setBlockAndUpdate(base.offset(side, up, 10), stone);
            }

            for (int ahead = 0; ahead <= 10; ahead++) {
                helper.getLevel().setBlockAndUpdate(base.offset(3, up, ahead), stone);
            }
        }

        GepardEntity gepard = (GepardEntity)((EntityType)ModEntities.GEPARD.get()).create(helper.getLevel());
        Vec3 site = Vec3.atBottomCenterOf(base);
        gepard.moveTo(site.x, site.y, site.z, 0.0F, 0.0F);
        gepard.setMode(Strela10Entity.Mode.OFF);
        helper.getLevel().addFreshEntity(gepard);
        Pig pig = (Pig)EntityType.PIG.create(helper.getLevel());
        pig.moveTo(site.x, site.y, site.z + 5.5, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(pig);
        float[] yaw = new float[1];
        helper.runAtTickTime(5L, () -> gepard.autopilot(1.0F, 0.0F));
        helper.runAtTickTime(110L, () -> {
            double nose = gepard.getZ() + 3.625;
            double wall = base.getZ() + 10;
            helper.assertTrue(nose < wall + 0.06, "nose inside the wall: " + (nose - wall));
            helper.assertTrue(nose > wall - 1.0, "stopped short of the wall: " + (wall - nose));
            helper.assertTrue(Math.abs(gepard.getX() - site.x) < 0.3, "slid sideways: " + (gepard.getX() - site.x));
            Vec3 p = pig.position().subtract(gepard.position());
            helper.assertTrue(pig.isAlive() && Math.abs(p.x) > 1.6875, "pig left inside the hull: " + p);
            gepard.autopilot(0.0F, 1.0F);
            yaw[0] = gepard.getYRot();
        });
        helper.runAtTickTime(150L, () -> {
            float turned = Mth.wrapDegrees(gepard.getYRot() - yaw[0]);
            helper.assertTrue(Math.abs(turned) > 10.0F, "could not turn even by backing off the wall: " + turned);
            helper.assertFalse(gepard.hullBlocked(gepard.getX(), gepard.getZ(), gepard.getYRot()), "hull ended up inside a wall");
            helper.succeed();
        });
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 260
    )
    public static void gepardDrivesOnTracks(GameTestHelper helper) {
        GepardEntity gepard = (GepardEntity)((EntityType)ModEntities.GEPARD.get()).create(helper.getLevel());
        Vec3 site = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(48, 2, 20)));
        gepard.moveTo(site.x, site.y, site.z, 0.0F, 0.0F);
        gepard.setMode(Strela10Entity.Mode.OFF);
        helper.getLevel().addFreshEntity(gepard);
        BlockPos base = BlockPos.containing(site);

        for (int ahead = 10; ahead <= 60; ahead++) {
            for (int side = -6; side <= 6; side++) {
                helper.getLevel().setBlockAndUpdate(base.offset(side, 0, ahead), Blocks.STONE.defaultBlockState());
            }
        }

        double[] start = new double[3];
        helper.runAtTickTime(5L, () -> {
            start[0] = gepard.getX();
            start[1] = gepard.getZ();
            gepard.autopilot(1.0F, 0.0F);
        });
        helper.runAtTickTime(125L, () -> {
            helper.assertTrue(gepard.getZ() - start[1] > 15.0, "drove only " + (gepard.getZ() - start[1]) + " blocks");
            helper.assertTrue(Math.abs(gepard.getX() - start[0]) < 0.5, "wandered off its heading");
            helper.assertTrue(gepard.getY() > site.y + 0.9, "did not climb the step: y " + (gepard.getY() - site.y));
            gepard.autopilot(0.0F, 0.0F);
        });
        helper.runAtTickTime(175L, () -> {
            start[0] = gepard.getX();
            start[1] = gepard.getZ();
            start[2] = gepard.getYRot();
            gepard.autopilot(0.0F, 1.0F);
        });
        helper.runAtTickTime(235L, () -> {
            float turned = Mth.wrapDegrees(gepard.getYRot() - (float)start[2]);
            helper.assertTrue(Math.abs(turned) > 60.0F, "turned only " + turned + " degrees on the spot");
            helper.assertTrue(Math.hypot(gepard.getX() - start[0], gepard.getZ() - start[1]) < 0.5, "moved while turning on the spot");
            helper.succeed();
        });
    }

    private static void strelaShootsDown(GameTestHelper helper, GuidedMunition drone, int height, BlockPos to, boolean mustDown) {
        Strela10Entity strela = (Strela10Entity)((EntityType)ModEntities.STRELA10.get()).create(helper.getLevel());
        Vec3 site = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(48, 1, 48)));
        strela.moveTo(site.x, site.y, site.z, 135.0F, 0.0F);
        helper.getLevel().addFreshEntity(strela);
        Vec3 start = Vec3.atBottomCenterOf(helper.absolutePos(START));
        Vec3 target = Vec3.atBottomCenterOf(helper.absolutePos(to));
        drone.moveTo(start.x, start.y + height, start.z, -45.0F, 0.0F);
        helper.getLevel().addFreshEntity(drone);
        drone.launch(List.of(), target, Math.max(20, height), UUID.randomUUID());
        double[] nearest = new double[]{Double.MAX_VALUE};
        helper.onEachTick(() -> {
            Vec3 centre = drone.getBoundingBox().getCenter();

            for (StrelaMissileEntity missile : helper.getLevel().getEntitiesOfClass(StrelaMissileEntity.class, drone.getBoundingBox().inflate(80.0))) {
                Vec3 rel = centre.subtract(missile.position());
                Vec3 closing = drone.getDeltaMovement().subtract(missile.getDeltaMovement());
                double t = closing.lengthSqr() < 1.0E-9 ? 0.0 : Mth.clamp(-rel.dot(closing) / closing.lengthSqr(), 0.0, 1.0);
                nearest[0] = Math.min(nearest[0], rel.add(closing.scale(t)).length());
            }
        });
        boolean[] downed = new boolean[]{false};
        helper.onEachTick(
            () -> {
                GuidedMunition.State state = drone.getState();
                boolean hit = state == GuidedMunition.State.FALLING || state == GuidedMunition.State.DETONATED || drone.isRemoved();
                if (hit && !downed[0]) {
                    helper.assertTrue(
                        !mustDown || nearest[0] < 6.0 || Math.hypot(drone.getX() - target.x, drone.getZ() - target.z) > 6.0,
                        "reached its target instead of being shot down"
                    );
                    downed[0] = true;
                }
            }
        );
        helper.succeedWhen(
            () -> {
                helper.assertTrue(strela.ammo() < 4, "the Strela never fired");
                helper.assertTrue(
                    !mustDown || downed[0] || nearest[0] < 6.0, "the munition is still flying, the nearest missile passed " + (int)nearest[0] + " blocks off"
                );
            }
        );
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 20
    )
    public static void shotDownMunitionsSometimesFall(GameTestHelper helper) {
        Vec3 start = Vec3.atBottomCenterOf(helper.absolutePos(START));
        int falls = 0;
        int total = 40;

        for (int i = 0; i < total; i++) {
            GuidedMunition drone = (GuidedMunition)((EntityType)ModEntities.GERAN2.get()).create(helper.getLevel());
            drone.moveTo(start.x, start.y + 40.0, start.z, 0.0F, 0.0F);
            helper.getLevel().addFreshEntity(drone);
            drone.launch(List.of(), Vec3.atBottomCenterOf(helper.absolutePos(TARGET)), 40.0, null);
            drone.intercept();
            Vec3 c = drone.getBoundingBox().getCenter();
            helper.getLevel().explode(null, c.x, c.y, c.z, 1.5F, ExplosionInteraction.NONE);
            if (drone.getState() == GuidedMunition.State.FALLING) {
                falls++;
            }

            drone.discard();
        }

        helper.assertTrue(falls >= 3 && falls <= 22, falls + " of " + total + " fell, expected about 30%");
        helper.succeed();
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 220
    )
    public static void strelaDrivesAndBurns(GameTestHelper helper) {
        Strela10Entity strela = (Strela10Entity)((EntityType)ModEntities.STRELA10.get()).create(helper.getLevel());
        BlockPos base = helper.absolutePos(new BlockPos(48, 2, 20));
        Vec3 site = Vec3.atBottomCenterOf(base);
        strela.moveTo(site.x, site.y, site.z, 0.0F, 0.0F);
        strela.setMode(Strela10Entity.Mode.OFF);
        helper.getLevel().addFreshEntity(strela);

        for (int ahead = 9; ahead <= 70; ahead++) {
            for (int side = -6; side <= 6; side++) {
                helper.getLevel().setBlockAndUpdate(base.offset(side, 0, ahead), Blocks.STONE.defaultBlockState());
            }
        }

        double[] start = new double[3];
        helper.runAtTickTime(5L, () -> {
            start[0] = strela.getX();
            start[1] = strela.getZ();
            strela.autopilot(1.0F, 0.0F);
        });
        helper.runAtTickTime(105L, () -> {
            helper.assertTrue(strela.getZ() - start[1] > 15.0, "drove only " + (strela.getZ() - start[1]) + " blocks");
            helper.assertTrue(Math.abs(strela.getX() - start[0]) < 0.5, "wandered off its heading");
            helper.assertTrue(strela.getY() > site.y + 0.9, "did not climb the step: y " + (strela.getY() - site.y));
            strela.autopilot(0.0F, 0.0F);
        });
        helper.runAtTickTime(150L, () -> {
            start[0] = strela.getX();
            start[1] = strela.getZ();
            start[2] = strela.getYRot();
            strela.autopilot(0.0F, 1.0F);
        });
        helper.runAtTickTime(190L, () -> {
            float turned = Mth.wrapDegrees(strela.getYRot() - (float)start[2]);
            helper.assertTrue(Math.abs(turned) > 60.0F, "turned only " + turned + " degrees on the spot");
            helper.assertTrue(Math.hypot(strela.getX() - start[0], strela.getZ() - start[1]) < 0.6, "moved while turning on the spot");
            strela.autopilot(0.0F, 0.0F);
            strela.hurt(helper.getLevel().damageSources().explosion(null, null), 500.0F);
        });
        helper.runAtTickTime(200L, () -> {
            helper.assertTrue(strela.isWreck() && !strela.isRemoved(), "knocked out it should stay as a wreck");
            Player p = helper.makeMockPlayer(GameType.SURVIVAL);
            helper.assertFalse(p.startRiding(strela), "a wreck can be climbed into");
            helper.succeed();
        });
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 60
    )
    public static void strelaHullIsSolid(GameTestHelper helper) {
        float[] headings = new float[]{0.0F, 37.0F, 100.0F, 230.0F};
        Strela10Entity[] strelas = new Strela10Entity[headings.length];
        Pig probe = (Pig)EntityType.PIG.create(helper.getLevel());

        for (int i = 0; i < headings.length; i++) {
            Vec3 site = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(16 + i * 16, 1, 48)));
            strelas[i] = (Strela10Entity)((EntityType)ModEntities.STRELA10.get()).create(helper.getLevel());
            strelas[i].setMode(Strela10Entity.Mode.OFF);
            strelas[i].moveTo(site.x, site.y + 3.0, site.z, headings[i], 0.0F);
            helper.getLevel().addFreshEntity(strelas[i]);
        }

        helper.succeedWhen(
            () -> {
                for (int ix = 0; ix < headings.length; ix++) {
                    Strela10Entity strela = strelas[ix];
                    helper.assertTrue(strela.onGround(), "the Strela at " + headings[ix] + " deg never settled");
                    Vec3 fwd = Vec3.directionFromRotation(0.0F, strela.getYRot());

                    for (double reach : new double[]{3.1, -3.0, 0.0}) {
                        Vec3 p = strela.position().add(fwd.scale(reach)).add(0.0, 0.8, 0.0);
                        boolean solid = !helper.getLevel().getEntityCollisions(probe, new AABB(p, p).inflate(0.2)).isEmpty();
                        helper.assertTrue(solid, "no hull " + reach + " blocks along the heading at " + headings[ix] + " deg");
                    }

                    Vec3 right = new Vec3(-fwd.z, 0.0, fwd.x);
                    helper.assertTrue(
                        !helper.getLevel()
                            .getEntityCollisions(
                                probe,
                                new AABB(
                                        strela.position().add(right.scale(1.4)).add(fwd.scale(2.5)).add(0.0, 0.8, 0.0),
                                        strela.position().add(right.scale(1.4)).add(fwd.scale(2.5)).add(0.0, 0.8, 0.0)
                                    )
                                    .inflate(0.1)
                            )
                            .isEmpty(),
                        "hull side missing"
                    );
                    Vec3 side = strela.position().add(right.scale(2.2)).add(0.0, 0.8, 0.0);
                    helper.assertTrue(helper.getLevel().getEntityCollisions(probe, new AABB(side, side).inflate(0.2)).isEmpty(), "hull sticks out sideways");
                }
            }
        );
    }

    @GameTest(
        template = "flat",
        skyAccess = true
    )
    public static void sightLineOverUnloadedLand(GameTestHelper helper) {
        Player viewer = helper.makeMockPlayer(GameType.SURVIVAL);
        Vec3 eye = Vec3.atCenterOf(helper.absolutePos(new BlockPos(10, 3, 10)));

        for (int y = 2; y < 8; y++) {
            helper.setBlock(new BlockPos(20, y, 10), Blocks.STONE);
        }

        helper.assertFalse(Ballistics.clearLine(helper.getLevel(), eye, eye.add(20.0, 0.0, 0.0), viewer), "seen through a stone wall");
        BlockPos mid = BlockPos.containing(eye.add(750.0, 0.0, 750.0));
        boolean loadedBefore = helper.getLevel().hasChunkAt(mid);
        helper.assertTrue(
            Ballistics.clearLine(helper.getLevel(), eye, eye.add(1500.0, 3000.0, 1500.0), viewer), "an open sky over unloaded land not seen through"
        );
        helper.assertTrue(loadedBefore || !helper.getLevel().hasChunkAt(mid), "tracing the line loaded the land under it");
        helper.succeed();
    }

    private static GuidedMunition launch(GameTestHelper helper, GuidedMunition munition) {
        Vec3 start = Vec3.atBottomCenterOf(helper.absolutePos(START));
        munition.moveTo(start.x, start.y, start.z, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(munition);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        munition.launch(Vec3.atBottomCenterOf(helper.absolutePos(TARGET)), player);
        return munition;
    }

    private static void hitsTarget(GameTestHelper helper, GuidedMunition munition) {
        Vec3 target = Vec3.atBottomCenterOf(helper.absolutePos(TARGET));
        Vec3[] lastPos = new Vec3[]{munition.position()};
        helper.onEachTick(() -> {
            if (munition.getState() != GuidedMunition.State.DETONATED && !munition.isRemoved()) {
                lastPos[0] = munition.position();
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(munition.getState() == GuidedMunition.State.DETONATED || munition.isRemoved(), "has not detonated yet");
            double miss = Math.sqrt(Math.pow(lastPos[0].x - target.x, 2.0) + Math.pow(lastPos[0].z - target.z, 2.0));
            helper.assertTrue(miss < 4.0, "detonated " + (int)miss + " blocks from the target");
        });
    }
}
