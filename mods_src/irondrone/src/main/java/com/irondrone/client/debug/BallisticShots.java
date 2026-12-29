package com.irondrone.client.debug;

import com.irondrone.IronDrone;
import com.irondrone.client.Glows;
import com.irondrone.entity.HimarsEntity;
import com.irondrone.entity.HimarsRocketEntity;
import com.irondrone.registry.ModEntities;
import java.util.UUID;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameRules.BooleanValue;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;

final class BallisticShots {
    private static final int FIRE_AT = 80;
    private static final int[] AFTER = new int[]{5, 15, 30, 60};

    private BallisticShots() {
    }

    static void tick(Minecraft mc, int ticks) {
        IntegratedServer server = mc.getSingleplayerServer();
        if (ticks == 30) {
            mc.options.hideGui = true;
            UUID uuid = mc.player.getUUID();
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                ServerLevel level = sp.serverLevel();
                level.setDayTime(18000L);
                level.setWeatherParameters(6000, 0, false, false);
                ((BooleanValue)level.getGameRules().getRule(GameRules.RULE_DAYLIGHT)).set(false, server);
                sp.getAbilities().flying = true;
                sp.onUpdateAbilities();
                sp.teleportTo(level, 0.5, -56.0, 0.5, 0.0F, -22.0F);
            });
        } else if (ticks == 80) {
            UUID uuid = mc.player.getUUID();
            server.execute(
                () -> {
                    ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                    ServerLevel level = sp.serverLevel();
                    Vec3 from = new Vec3(0.5, level.getHeight(Types.MOTION_BLOCKING, 0, 40) + 2, 40.5);
                    HimarsRocketEntity.launch(
                        level,
                        (EntityType<HimarsRocketEntity>)ModEntities.ATACMS.get(),
                        from,
                        new Vec3(0.0, 1.0, 0.3).normalize(),
                        from.add(0.0, 0.0, 3000.0),
                        HimarsEntity.Ammo.ATACMS,
                        uuid
                    );
                    IronDrone.LOGGER.info("BALLISTIC fired from {}", from);
                }
            );
        } else if (ticks > 80) {
            if ((ticks - 80) % 5 == 0) {
                for (Entity e : mc.level.entitiesForRendering()) {
                    if (e instanceof HimarsRocketEntity r) {
                        IronDrone.LOGGER
                            .info(
                                "BALLISTIC t+{} client {} at {} ballistic {} opened {} burning {} thrust {} glowsReady {} flown {}",
                                new Object[]{
                                    ticks - 80,
                                    r.getType().getDescriptionId(),
                                    r.position(),
                                    r.ballistic(),
                                    r.opened(),
                                    r.burning(),
                                    r.thrust(0.0F),
                                    Glows.ready(),
                                    r.flownTicks()
                                }
                            );
                    }
                }
            }

            if (ticks - 80 == 30) {
                Camera cam = mc.gameRenderer.getMainCamera();
                IronDrone.LOGGER
                    .info(
                        "BALLISTIC cam {} pitch {} yaw {} fov {} window {}x{}",
                        new Object[]{
                            cam.getPosition(), cam.getXRot(), cam.getYRot(), mc.options.fov().get(), mc.getWindow().getWidth(), mc.getWindow().getHeight()
                        }
                    );
            }

            for (int a : AFTER) {
                if (ticks == 80 + a) {
                    Screenshot.grab(mc.gameDirectory, "ballistic_" + a + ".png", mc.getMainRenderTarget(), m -> {});
                }
            }

            if (ticks == 150) {
                mc.stop();
            }
        }
    }
}
