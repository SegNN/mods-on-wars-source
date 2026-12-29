package com.irondrone.client.debug;

import com.irondrone.IronDrone;
import com.irondrone.client.GroundFires;
import com.irondrone.client.MunitionEffects;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameRules.BooleanValue;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;

final class GroundBlastShots {
    private static final int BLAST_AT = 110;
    private static final int[] AFTER = new int[]{1, 3, 6, 12, 30, 80, 140};
    private static volatile int ground = Integer.MIN_VALUE;
    private static int shown = -1;

    private GroundBlastShots() {
    }

    static void tick(Minecraft mc, int unused) {
        if (mc.screen == null || shown >= 0) {
            int ticks = ++shown;
            IntegratedServer server = mc.getSingleplayerServer();
            if (ticks == 30) {
                mc.options.hideGui = true;
                UUID uuid = mc.player.getUUID();
                server.execute(
                    () -> {
                        ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                        ServerLevel level = sp.serverLevel();
                        level.setDayTime(18000L);
                        level.setWeatherParameters(6000, 0, false, false);
                        ((BooleanValue)level.getGameRules().getRule(GameRules.RULE_DAYLIGHT)).set(false, server);
                        int gy = level.getHeight(Types.MOTION_BLOCKING, 0, 40);

                        for (int x = -9; x <= -2; x++) {
                            for (int z = 34; z <= 44; z++) {
                                for (int y = gy; y <= gy + 6; y++) {
                                    boolean wall = x == -9 || x == -2 || z == 34 || z == 44 || y == gy + 6;
                                    boolean door = x == -2 && (z == 38 || z == 39) && y < gy + 3;
                                    level.setBlockAndUpdate(
                                        new BlockPos(x, y, z), wall && !door ? Blocks.STONE_BRICKS.defaultBlockState() : Blocks.AIR.defaultBlockState()
                                    );
                                }
                            }
                        }

                        ground = gy;
                        sp.getAbilities().flying = true;
                        sp.onUpdateAbilities();
                        sp.teleportTo(level, 0.5, gy + 9, 0.5, 0.0F, 12.0F);
                    }
                );
            } else if (ticks == 110 && ground != Integer.MIN_VALUE) {
                Vec3 c = new Vec3(3.5, ground + 0.5, 40.5);
                IronDrone.LOGGER.info("GROUNDBLAST at {} (eye {})", c, mc.player.getEyePosition());
                MunitionEffects.blast(mc.level, c, 6.0F, null, true);
                GroundFires.start(new Vec3(-5.5, ground + 7, 39.5), 4.0F);
            } else if (ticks == 109) {
                Screenshot.grab(mc.gameDirectory, "groundblast_0.png", mc.getMainRenderTarget(), m -> {});
            } else if (ticks > 110) {
                for (int a : AFTER) {
                    if (ticks == 110 + a) {
                        Screenshot.grab(mc.gameDirectory, "groundblast_" + a + ".png", mc.getMainRenderTarget(), m -> {});
                    }
                }

                if (ticks == 260) {
                    mc.stop();
                }
            }
        }
    }
}
