package com.irondrone.client.debug;

import com.irondrone.IronDrone;
import com.irondrone.entity.OrionEntity;
import com.irondrone.registry.ModEntities;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;

final class OrionShots {
    private static final double[][] VIEWS = new double[][]{{0.0, 1.1, -6.0}, {-3.0, 1.5, -5.0}, {4.5, 0.8, -2.3}, {2.5, 6.0, -6.0}, {-2.5, 0.25, -4.2}};
    private static final String[] NAMES = new String[]{"rear", "rear_left", "side", "above", "under"};
    private static final Vec3 TAIL = new Vec3(0.0, 0.75, -2.3);
    private static OrionEntity orion;

    private OrionShots() {
    }

    static void tick(Minecraft mc, int ticks) {
        IntegratedServer server = mc.getSingleplayerServer();
        UUID uuid = mc.player.getUUID();
        if (ticks == 40) {
            mc.options.hideGui = true;
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                sp.serverLevel().setDayTime(6000L);
                Vec3 at = sp.position().add(sp.getLookAngle().multiply(1.0, 0.0, 1.0).normalize().scale(12.0));
                int ground = sp.serverLevel().getHeight(Types.MOTION_BLOCKING, Mth.floor(at.x), Mth.floor(at.z)) + 30;
                ground = Math.min(ground, 250);

                for (int dx = -7; dx <= 7; dx++) {
                    for (int dz = -7; dz <= 7; dz++) {
                        sp.serverLevel().setBlockAndUpdate(BlockPos.containing(at.x + dx, ground - 1, at.z + dz), Blocks.BARRIER.defaultBlockState());
                    }
                }

                orion = (OrionEntity)((EntityType)ModEntities.ORION.get()).create(sp.serverLevel());
                orion.moveTo(at.x, ground, at.z, sp.getYRot(), 0.0F);
                sp.serverLevel().addFreshEntity(orion);
                orion.hangBanderol();
                orion.hangBanderol();
            });
        }

        int view = (ticks - 60) / 30;
        if (ticks >= 60 && view < VIEWS.length && (ticks - 60) % 30 == 0) {
            double[] v = VIEWS[view];
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                Vec3 eye = frame(v[0], v[1], v[2]);
                Vec3 look = frame(TAIL.x, TAIL.y, TAIL.z).subtract(eye);
                float yaw = (float)(Mth.atan2(-look.x, look.z) * 180.0F / (float)Math.PI);
                float pitch = (float)(-Mth.atan2(look.y, Math.hypot(look.x, look.z)) * 180.0F / (float)Math.PI);
                sp.teleportTo(sp.serverLevel(), eye.x, eye.y - sp.getEyeHeight(), eye.z, yaw, pitch);
            });
        } else if (ticks >= 60 && view < VIEWS.length && (ticks - 60) % 30 == 20) {
            String name = "orion_" + NAMES[view];
            Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), msg -> IronDrone.LOGGER.info("UI screenshot: {}", msg.getString()));
        } else if (ticks == 60 + VIEWS.length * 30 + 10) {
            server.execute(() -> {
                orion.getPassengers().forEach(e -> e.discard());
                orion.discard();
            });
        } else if (ticks == 60 + VIEWS.length * 30 + 20) {
            mc.stop();
        }
    }

    private static Vec3 frame(double right, double up, double forward) {
        float yaw = orion.getYRot() * (float) (Math.PI / 180.0);
        Vec3 f = new Vec3(-Mth.sin(yaw), 0.0, Mth.cos(yaw));
        Vec3 r = new Vec3(-Mth.cos(yaw), 0.0, -Mth.sin(yaw));
        return orion.position().add(r.scale(right)).add(0.0, up, 0.0).add(f.scale(forward));
    }
}
