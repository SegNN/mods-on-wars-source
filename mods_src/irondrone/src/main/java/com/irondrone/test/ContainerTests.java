package com.irondrone.test;

import com.irondrone.entity.ContainerEntity;
import com.irondrone.item.CamoNetItem;
import com.irondrone.registry.ModEntities;
import com.irondrone.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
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
public class ContainerTests {
    @GameTest(
        template = "flat",
        timeoutTicks = 40
    )
    public static void containerIsSolidAlongIt(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 site = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(20, 1, 20)));
        ContainerEntity container = (ContainerEntity)((EntityType)ModEntities.CONTAINER_CAMO.get()).create(level);
        container.moveTo(site.x, site.y, site.z, 180.0F, 0.0F);
        level.addFreshEntity(container);
        helper.runAtTickTime(
            3L,
            () -> {
                for (double along : new double[]{-2.6, 0.0, 2.6}) {
                    helper.assertTrue(solidAt(level, site.add(0.0, 1.0, along)), "not solid " + along + " along it");
                }

                helper.assertFalse(solidAt(level, site.add(2.0, 1.0, 0.0)), "solid beside it");
                helper.assertFalse(solidAt(level, site.add(0.0, 1.0, 4.0)), "solid beyond its doors");
                container.packUp();
                helper.assertTrue(container.isRemoved(), "the wrench did not take it up");
                helper.assertFalse(
                    level.getEntitiesOfClass(ItemEntity.class, new AABB(site, site).inflate(2.0), e -> e.getItem().is((Item)ModItems.CONTAINER_CAMO.get()))
                        .isEmpty(),
                    "packed up, it did not give its item back"
                );
                helper.succeed();
            }
        );
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 20
    )
    public static void containerTakesANet(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 site = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(40, 1, 20)));
        ContainerEntity container = (ContainerEntity)((EntityType)ModEntities.CONTAINER_CAMO.get()).create(level);
        container.moveTo(site.x, site.y, site.z, 90.0F, 0.0F);
        level.addFreshEntity(container);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack nets = new ItemStack((ItemLike)ModItems.CAMO_NET.get(), 1);
        helper.assertFalse(container.netted(), "under a net from the start");
        helper.assertTrue(CamoNetItem.cover(player, container, nets), "the net did not go over");
        helper.assertTrue(container.netted() && nets.isEmpty(), "not under the net, or the net was not used up");
        helper.assertFalse(CamoNetItem.cover(player, container, new ItemStack((ItemLike)ModItems.CAMO_NET.get())), "a second net went over the first");
        helper.assertTrue(CamoNetItem.uncover(player, container), "the net did not come off");
        helper.assertTrue(
            !container.netted() && player.getInventory().countItem((Item)ModItems.CAMO_NET.get()) == 1, "still under the net, or the net was not given back"
        );
        container.setNetted(true);
        container.packUp();
        helper.assertFalse(
            level.getEntitiesOfClass(ItemEntity.class, new AABB(site, site).inflate(2.0), e -> e.getItem().is((Item)ModItems.CAMO_NET.get())).isEmpty(),
            "packed up under its net, the net was lost"
        );
        helper.succeed();
    }

    private static boolean solidAt(ServerLevel level, Vec3 p) {
        return !level.getEntities((Entity)null, new AABB(p, p).inflate(0.05), Entity::canBeCollidedWith).isEmpty();
    }
}
