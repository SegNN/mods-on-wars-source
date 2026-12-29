package com.irondrone.test;

import com.irondrone.entity.ArmyTruckEntity;
import com.irondrone.entity.Ballistics;
import com.irondrone.entity.GepardEntity;
import com.irondrone.entity.HullPart;
import com.irondrone.network.ImpactPayload;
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
public class ImpactTests {
    @GameTest(
        template = "flat",
        timeoutTicks = 40,
        batch = "impacts",
        skyAccess = true
    )
    public static void roundsStrikeTheGroundAndArmour(GameTestHelper helper) {
        Player gun = helper.makeMockPlayer(GameType.SURVIVAL);
        Vec3 floor = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(20, 2, 20)));
        ArmyTruckEntity truck = (ArmyTruckEntity)((EntityType)ModEntities.KAMAZ.get()).create(helper.getLevel());
        Vec3 parked = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(50, 2, 50)));
        truck.moveTo(parked.x, parked.y, parked.z, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(truck);
        helper.runAtTickTime(2L, () -> {
            Vec3 from = floor.add(0.0, 12.0, -6.0);
            Ballistics.fire(helper.getLevel(), gun, from, floor.subtract(from), 40.0, 100.0, e -> false, (e, atx) -> {}, GepardEntity.fuse(gun));
            Vec3 at = ImpactPayload.last();
            helper.assertTrue(at != null && at.distanceTo(floor) < 0.6, "the round did not strike the ground where it went in: " + at);
        });
        helper.runAtTickTime(
            6L,
            () -> {
                Vec3 side = truck.getBoundingBox().getCenter();
                Vec3 from = side.add(-30.0, 0.0, 0.0);
                boolean[] struck = new boolean[]{false};
                Ballistics.fire(
                    helper.getLevel(),
                    gun,
                    from,
                    side.subtract(from),
                    40.0,
                    100.0,
                    e -> e == truck || HullPart.of(e, truck),
                    (e, atx) -> struck[0] = true,
                    GepardEntity.fuse(gun)
                );
                Vec3 at = ImpactPayload.last();
                helper.assertTrue(struck[0], "the round missed the truck");
                helper.assertTrue(at != null && at.distanceTo(side) < 4.0 && at.x < side.x, "the round did not strike the truck's side: " + at);
                truck.discard();
                helper.succeed();
            }
        );
    }
}
