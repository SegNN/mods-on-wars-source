package com.irondrone.client.debug;

import com.irondrone.IronDrone;
import com.irondrone.client.BlastLight;
import com.irondrone.client.Fires;
import com.irondrone.client.Glows;
import com.irondrone.entity.HimarsEntity;
import com.irondrone.entity.HimarsRocketEntity;
import com.irondrone.mixin.ParticleEngineAccessor;
import com.irondrone.registry.ModEntities;
import java.util.UUID;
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

final class StrikeShots {
    private static final int FIRE_AT = 80;
    private static final int GIVE_UP = 2400;
    private static final int[] AFTER = new int[]{1, 3, 6, 12, 30};
    private static boolean seen;
    private static Vec3 last;
    private static int landedAt = -1;

    private StrikeShots() {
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
                int ground = level.getHeight(Types.MOTION_BLOCKING, 0, 0);
                sp.teleportTo(level, 0.5, ground + 12, 0.5, 0.0F, 8.0F);
            });
        } else if (ticks == 80) {
            UUID uuid = mc.player.getUUID();
            server.execute(
                () -> {
                    ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                    ServerLevel level = sp.serverLevel();
                    Vec3 from = new Vec3(0.5, level.getHeight(Types.MOTION_BLOCKING, 0, -1100) + 2, -1100.5);
                    Vec3 to = new Vec3(0.5, level.getHeight(Types.MOTION_BLOCKING, 0, 150), 150.5);
                    HimarsRocketEntity.launch(
                        level,
                        (EntityType<HimarsRocketEntity>)ModEntities.ATACMS.get(),
                        from,
                        new Vec3(0.0, 1.0, 0.3).normalize(),
                        to,
                        HimarsEntity.Ammo.ATACMS,
                        uuid
                    );
                    IronDrone.LOGGER.info("STRIKE fired from {} at {}", from, to);
                }
            );
        } else if (ticks > 80 && landedAt < 0) {
            HimarsRocketEntity rocket = null;

            for (Entity e : mc.level.entitiesForRendering()) {
                if (e instanceof HimarsRocketEntity r) {
                    rocket = r;
                }
            }

            if (rocket != null) {
                if (!seen) {
                    IronDrone.LOGGER.info("STRIKE client has the rocket at t+{}", ticks - 80);
                }

                seen = true;
                last = rocket.position();
            } else if (seen) {
                landedAt = ticks;
                IronDrone.LOGGER.info("STRIKE client lost the rocket at t+{}, last at {}", ticks - 80, last);
            }

            if (ticks - 80 > 2400) {
                IronDrone.LOGGER.info("STRIKE gave up, rocket seen {}", seen);
                mc.stop();
            }
        } else if (landedAt >= 0) {
            for (int a : AFTER) {
                if (ticks == landedAt + a) {
                    Screenshot.grab(mc.gameDirectory, "strike_" + a + ".png", mc.getMainRenderTarget(), m -> {});
                    StringBuilder b = new StringBuilder();
                    ((ParticleEngineAccessor)mc.particleEngine)
                        .irondrone$particles()
                        .forEach((type, queue) -> b.append(type).append('=').append(queue.size()).append(' '));
                    IronDrone.LOGGER
                        .info(
                            "STRIKE t+{} particles {}fires ready {} glows ready {} light working {}",
                            new Object[]{a, b, Fires.ready(), Glows.ready(), BlastLight.working()}
                        );
                }
            }

            if (ticks == landedAt + 40) {
                mc.stop();
            }
        }
    }
}
