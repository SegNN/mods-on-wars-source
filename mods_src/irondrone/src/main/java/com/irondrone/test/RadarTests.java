package com.irondrone.test;

import com.irondrone.entity.GuidedMunition;
import com.irondrone.entity.RadarTruckEntity;
import com.irondrone.registry.ModEntities;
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
public class RadarTests {
    @GameTest(
        template = "flat",
        timeoutTicks = 600
    )
    public static void kastaSetsUpAndFolds(GameTestHelper helper) {
        cycle(helper, (EntityType<RadarTruckEntity>)ModEntities.KAMAZ_KASTA.get(), new BlockPos(20, 1, 20), 164);
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 400
    )
    public static void trmlSetsUpAndFolds(GameTestHelper helper) {
        cycle(helper, (EntityType<RadarTruckEntity>)ModEntities.MAN_TRML.get(), new BlockPos(40, 1, 40), 72);
    }

    private static void cycle(GameTestHelper helper, EntityType<RadarTruckEntity> type, BlockPos at, int fold) {
        RadarTruckEntity radar = (RadarTruckEntity)type.create(helper.getLevel());
        Vec3 site = Vec3.atBottomCenterOf(helper.absolutePos(at));
        radar.moveTo(site.x, site.y, site.z, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(radar);
        Player driver = helper.makeMockPlayer(GameType.SURVIVAL);
        int up = 70 + fold + 10;
        int fold2 = up + 10;
        int done = fold2 + 60 + fold + 10;
        helper.runAtTickTime(60L, () -> {
            helper.assertTrue(radar.stance() == RadarTruckEntity.Stance.STOWED, "set up by itself, with nobody in it: " + radar.stance());
            helper.assertTrue(radar.board(driver, 0) && radar.driver() == driver, "could not take the wheel");
            helper.assertTrue(radar.deploy(true), "would not set up, standing still");
            helper.assertTrue(radar.stance() == RadarTruckEntity.Stance.RAISING, "not rising: " + radar.stance());
        });
        helper.runAtTickTime(up, () -> {
            helper.assertTrue(radar.stance() == RadarTruckEntity.Stance.UP && radar.radarUp(), "the antenna is not up: " + radar.stance());
            helper.assertFalse(radar.canDriveNow(), "it would drive with the antenna up");
        });
        helper.runAtTickTime(up + 5, () -> {
            helper.assertTrue(radar.antennaYaw(1.0F) != radar.antennaYaw(0.0F), "the antenna does not turn");
            helper.assertTrue(radar.stance() == RadarTruckEntity.Stance.UP, "the antenna folded with someone at the wheel: " + radar.stance());
        });
        helper.runAtTickTime(
            fold2,
            () -> {
                helper.assertTrue(radar.deploy(false), "would not fold");
                helper.assertTrue(
                    radar.stance() == RadarTruckEntity.Stance.RETURNING || radar.stance() == RadarTruckEntity.Stance.LOWERING, "not folding: " + radar.stance()
                );
            }
        );
        helper.runAtTickTime(done, () -> {
            helper.assertTrue(radar.stance() == RadarTruckEntity.Stance.STOWED, "the antenna is not folded for the road: " + radar.stance());
            helper.assertTrue(radar.canDriveNow(), "it will not drive folded");
            helper.succeed();
        });
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 40
    )
    public static void radarSeesWithinItsRange(GameTestHelper helper) {
        RadarTruckEntity radar = (RadarTruckEntity)((EntityType)ModEntities.MAN_TRML.get()).create(helper.getLevel());
        Vec3 site = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(10, 1, 10)));
        radar.moveTo(site.x, site.y, site.z, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(radar);
        GuidedMunition near = (GuidedMunition)((EntityType)ModEntities.GERAN2.get()).create(helper.getLevel());
        GuidedMunition far = (GuidedMunition)((EntityType)ModEntities.GERAN2.get()).create(helper.getLevel());
        near.moveTo(site.x + 6650.0, site.y + 100.0, site.z, 0.0F, 0.0F);
        far.moveTo(site.x + 7350.0, site.y + 100.0, site.z, 0.0F, 0.0F);
        helper.assertFalse(radar.sees(near), "folded, it sees");
        radar.setRadarUp(true);
        helper.assertTrue(radar.sees(near), "it does not see a drone just within its range");
        helper.assertFalse(radar.sees(far), "it sees a drone past its range");
        radar.discard();
        helper.succeed();
    }
}
