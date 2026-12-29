package com.irondrone.client.debug;

import com.irondrone.IronDrone;
import com.irondrone.client.BuildingGhost;
import com.irondrone.entity.Building;
import com.irondrone.registry.ModItems;
import java.util.UUID;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class GhostShots {
    private static final int HALF = 13;
    private static Vec3 start;
    private static Vec3 site;
    private static ItemStack held = ItemStack.EMPTY;

    private GhostShots() {
    }

    static void tick(Minecraft mc, int ticks) {
        IntegratedServer server = mc.getSingleplayerServer();
        UUID uuid = mc.player.getUUID();
        if (ticks == 40) {
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                ServerLevel level = sp.serverLevel();
                level.setDayTime(6000L);
                level.setWeatherParameters(6000, 0, false, false);
                start = sp.position();
                site = new Vec3(Mth.floor(start.x) + 0.5, Mth.floor(start.y) + 30, Mth.floor(start.z) - 12 + 0.5);
                floor(level, true);
                held = sp.getMainHandItem().copy();
                sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack((ItemLike)ModItems.CONTAINER_CAMO.get()));
                sp.teleportTo(level, site.x, site.y, site.z + 9.0, 180.0F, 42.0F);
            });
        } else if (ticks == 75) {
            grab(mc, "ghost_container");
            BuildingGhost.debugTurn(67);
        } else if (ticks == 85) {
            grab(mc, "ghost_container_67");
            server.execute(() -> wall(server.getPlayerList().getPlayer(uuid).serverLevel(), true));
        } else if (ticks == 95) {
            grab(mc, "ghost_blocked");
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                wall(sp.serverLevel(), false);
                sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack((ItemLike)ModItems.CONTAINER_CAMO.get(), 2));
            });
            BuildingGhost.debugTurn(30);
        } else if (ticks == 105) {
            grab(mc, "ghost_container_30");
            KeyMapping.click(mc.options.keyUse.getKey());
        } else if (ticks == 115) {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                sp.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                sp.teleportTo(sp.serverLevel(), site.x + 6.0, site.y + 6.0, site.z + 10.0, 155.0F, 35.0F);
            });
        } else if (ticks == 125) {
            grab(mc, "ghost_container_set_up");
            BuildingGhost.debugTurn(0);
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                ServerLevel level = sp.serverLevel();
                level.getEntitiesOfClass(Entity.class, new AABB(site, site).inflate(21.0), e -> e instanceof Building).forEach(e -> {
                    IronDrone.LOGGER.info("UI screenshot: set up {} turned {}", e.getType().toShortString(), e.getYRot());
                    e.discard();
                });
                floor(level, false);
                sp.setItemInHand(InteractionHand.MAIN_HAND, held);
                sp.teleportTo(level, start.x, start.y, start.z, sp.getYRot(), 0.0F);
            });
        } else if (ticks == 135) {
            mc.stop();
        }
    }

    private static void floor(ServerLevel level, boolean on) {
        BlockPos c = BlockPos.containing(site.x, site.y - 1.0, site.z);

        for (int x = -13; x <= 13; x++) {
            for (int z = -13; z <= 13; z++) {
                level.setBlock(c.offset(x, 0, z), on ? Blocks.SMOOTH_STONE.defaultBlockState() : Blocks.AIR.defaultBlockState(), 3);
            }
        }
    }

    private static void wall(ServerLevel level, boolean on) {
        BlockPos c = BlockPos.containing(site.x, site.y, site.z);

        for (int x = -6; x <= 6; x++) {
            for (int y = 0; y < 2; y++) {
                level.setBlock(c.offset(x, y, 0), on ? Blocks.STONE_BRICKS.defaultBlockState() : Blocks.AIR.defaultBlockState(), 3);
            }
        }
    }

    private static void grab(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), msg -> IronDrone.LOGGER.info("UI screenshot: {}", msg.getString()));
    }
}
