package com.irondrone.client.debug;

import com.irondrone.IronDrone;
import com.irondrone.entity.ContainerEntity;
import com.irondrone.registry.ModEntities;
import java.util.UUID;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

final class ContainerShots {
    private static final int HALF = 8;
    private static ContainerEntity container;
    private static Vec3 start;
    private static Vec3 site;

    private ContainerShots() {
    }

    static void tick(Minecraft mc, int ticks) {
        IntegratedServer server = mc.getSingleplayerServer();
        UUID uuid = mc.player.getUUID();
        if (ticks == 40) {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                ServerLevel level = sp.serverLevel();
                level.setDayTime(6000L);
                level.setWeatherParameters(6000, 0, false, false);
                start = sp.position();
                site = new Vec3(Mth.floor(start.x) + 0.5, Mth.floor(start.y) + 30, Mth.floor(start.z) - 8 + 0.5);
                floor(level, true);
                container = (ContainerEntity)((EntityType)ModEntities.CONTAINER_CAMO.get()).create(level);
                container.moveTo(site.x, site.y, site.z, 180.0F, 0.0F);
                level.addFreshEntity(container);
                look(sp, site.add(5.0, 0.5, 6.0), site.add(0.0, 1.2, 0.0));
            });
        } else if (ticks == 70) {
            grab(mc, "container_bare");
            server.execute(() -> container.setNetted(true));
        } else if (ticks == 105) {
            grab(mc, "container_netted");
            server.execute(() -> container.setNetted(false));
        } else if (ticks == 113) {
            grab(mc, "container_net_coming_off");
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                container.discard();
                floor(sp.serverLevel(), false);
                sp.teleportTo(sp.serverLevel(), start.x, start.y, start.z, sp.getYRot(), 0.0F);
            });
        } else if (ticks == 123) {
            mc.stop();
        }
    }

    private static void floor(ServerLevel level, boolean on) {
        BlockPos c = BlockPos.containing(site.x, site.y - 1.0, site.z);

        for (int x = -8; x <= 8; x++) {
            for (int z = -8; z <= 8; z++) {
                level.setBlock(c.offset(x, 0, z), on ? Blocks.SMOOTH_STONE.defaultBlockState() : Blocks.AIR.defaultBlockState(), 3);
            }
        }
    }

    private static void look(ServerPlayer sp, Vec3 feet, Vec3 at) {
        Vec3 d = at.subtract(feet.add(0.0, sp.getEyeHeight(), 0.0));
        float yaw = (float)(Mth.atan2(-d.x, d.z) * 180.0F / (float)Math.PI);
        float pitch = (float)(-Mth.atan2(d.y, d.horizontalDistance()) * 180.0F / (float)Math.PI);
        sp.teleportTo(sp.serverLevel(), feet.x, feet.y, feet.z, yaw, pitch);
    }

    private static void grab(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), msg -> IronDrone.LOGGER.info("UI screenshot: {}", msg.getString()));
    }
}
