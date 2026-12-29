package com.irondrone.test;

import com.irondrone.entity.ContainerEntity;
import com.irondrone.item.BuildingItem;
import com.irondrone.registry.ModItems;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("irondrone")
@PrefixGameTestTemplate(false)
public class BuildingTests {
    private static Vec3 setUp(GameTestHelper helper, Player player, ItemStack item, BlockPos at, int turn, double doorway) {
        BuildingItem.setTurn(player, turn);
        player.setYRot(0.0F);
        player.setItemInHand(InteractionHand.MAIN_HAND, item);
        BlockPos floor = helper.absolutePos(at);
        item.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(floor), Direction.UP, floor, false)));
        return Vec3.atBottomCenterOf(floor.above()).add(0.0, 0.0, doorway);
    }

    private static float yawOf(GameTestHelper helper, Class<? extends Entity> type, Vec3 near) {
        List<? extends Entity> found = helper.getLevel().getEntitiesOfClass(type, new AABB(near, near).inflate(0.1));
        helper.assertTrue(found.size() == 1, "not set up where expected: " + found.size() + " of " + type.getSimpleName() + " by " + near);
        return found.getFirst().getYRot();
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 20,
        batch = "buildingsTurned"
    )
    public static void buildingsTurnAsChosen(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Vec3 first = setUp(helper, player, new ItemStack((ItemLike)ModItems.CONTAINER_CAMO.get()), new BlockPos(20, 1, 10), 0, 4.5);
        Vec3 second = setUp(helper, player, new ItemStack((ItemLike)ModItems.CONTAINER_CAMO.get()), new BlockPos(55, 1, 10), 67, 4.5);
        Vec3 third = setUp(helper, player, new ItemStack((ItemLike)ModItems.CONTAINER_CAMO.get()), new BlockPos(20, 1, 50), 180, 4.5);
        float[] yaws = new float[]{
            yawOf(helper, ContainerEntity.class, first), yawOf(helper, ContainerEntity.class, second), yawOf(helper, ContainerEntity.class, third)
        };
        float[] wanted = new float[]{0.0F, 67.0F, 180.0F};

        for (int i = 0; i < 3; i++) {
            helper.assertTrue(Math.abs(Mth.wrapDegrees(yaws[i] - wanted[i])) < 0.01F, "set up turned " + yaws[i] + ", not " + wanted[i]);
        }

        helper.succeed();
    }
}
