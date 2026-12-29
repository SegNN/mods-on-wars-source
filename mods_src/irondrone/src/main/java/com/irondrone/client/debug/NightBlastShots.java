package com.irondrone.client.debug;

import com.irondrone.IronDrone;
import com.irondrone.client.MunitionEffects;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameRules.BooleanValue;
import net.minecraft.world.phys.Vec3;

final class NightBlastShots {
    private static final int BLAST_AT = 90;
    private static final int[] AFTER = new int[]{1, 2, 4, 8, 20, 60};

    private NightBlastShots() {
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
                sp.teleportTo(level, 0.5, 200.0, 0.5, 0.0F, 0.0F);
            });
        } else if (ticks == 90) {
            Vec3 eye = mc.player.getEyePosition();
            Vec3 c = eye.add(mc.player.getLookAngle().scale(60.0));
            IronDrone.LOGGER.info("NIGHTBLAST at {} (eye {})", c, eye);
            MunitionEffects.blast(mc.level, c, 6.0F, null, false);
        } else if (ticks == 89) {
            Screenshot.grab(mc.gameDirectory, "nightblast_0.png", mc.getMainRenderTarget(), m -> {});
        } else if (ticks > 90) {
            for (int a : AFTER) {
                if (ticks == 90 + a) {
                    Screenshot.grab(mc.gameDirectory, "nightblast_" + a + ".png", mc.getMainRenderTarget(), m -> {});
                }
            }

            if (ticks == 160) {
                mc.stop();
            }
        }
    }
}
