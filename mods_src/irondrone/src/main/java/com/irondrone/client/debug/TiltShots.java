package com.irondrone.client.debug;

import com.irondrone.IronDrone;
import com.irondrone.entity.SkynexEntity;
import com.irondrone.registry.ModEntities;
import java.util.UUID;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;

final class TiltShots {
    private static SkynexEntity skynex;
    private static Vec3 start;

    private TiltShots() {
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
                double x = Math.floor(start.x) + 0.5;
                double z = Math.floor(start.z) - 14.5;
                int h = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, (int)Math.floor(x), (int)Math.floor(z));
                skynex = (SkynexEntity)((EntityType)ModEntities.SKYNEX.get()).create(level);
                skynex.moveTo(x, h, z, 180.0F, 0.0F);
                level.addFreshEntity(skynex);
                skynex.board(sp, 1);
            });
        } else if (ticks == 70) {
            mc.player.setYRot(140.0F);
            mc.player.setXRot(30.0F);
        } else if (ticks == 80) {
            grab(mc, "tilt_level");
        } else if (ticks > 80 && ticks < 100) {
            server.execute(() -> skynex.suspension.setRoll(Math.toRadians(40.0)));
            if (ticks == 96) {
                mc.player.setYRot(140.0F);
                mc.player.setXRot(30.0F);
            } else if (ticks == 98) {
                grab(mc, "tilt_leaning");
            }
        } else if (ticks == 100) {
            server.execute(() -> skynex.suspension.setRoll(Math.toRadians(-50.0)));
        } else if (ticks == 130) {
            mc.player.setYRot(140.0F);
            mc.player.setXRot(30.0F);
            grab(mc, "tilt_over");
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
        } else if (ticks == 140) {
            grab(mc, "tilt_over_front");
            IronDrone.LOGGER.info("UI screenshot: rider still aboard {}", mc.player.getVehicle());
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                sp.stopRiding();
                skynex.discard();
                sp.teleportTo(sp.serverLevel(), start.x, start.y, start.z, sp.getYRot(), 0.0F);
            });
        } else if (ticks == 150) {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.stop();
        }
    }

    private static void grab(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), msg -> IronDrone.LOGGER.info("UI screenshot: {}", msg.getString()));
    }
}
