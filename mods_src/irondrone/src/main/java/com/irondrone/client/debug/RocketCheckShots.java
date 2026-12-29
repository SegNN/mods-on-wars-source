package com.irondrone.client.debug;

import com.irondrone.client.SmokeTrails;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameRules.BooleanValue;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;

final class RocketCheckShots {
    private static final float[][] RUNS = new float[][]{
        {60.0F, 0.5F, -0.6F, -2.0F, 180.0F, -8.0F, 180.0F, 5.0F, 3.0F, 8.0F, 16.0F, 30.0F, 70.0F},
        {200.0F, -45.0F, 4.0F, -30.0F, -90.0F, -4.0F, 180.0F, 5.0F, 4.0F, 6.0F, 9.0F, 25.0F, 80.0F, 200.0F},
        {440.0F, -5.0F, 0.0F, -9.0F, -90.0F, -3.0F, 180.0F, 5.0F, 1.0F, 2.0F, 3.0F},
        {520.0F, 6.0F, -1.2F, -10.0F, 150.0F, -40.0F, 180.0F, -12.0F, 1.0F, 2.0F, 4.0F, 7.0F}
    };
    private static final int BURN = 45;
    private static ArmorStand rocket;
    private static int run = -1;
    private static double speed;
    private static Vec3 eye;

    private RocketCheckShots() {
    }

    static void tick(Minecraft mc, int ticks) {
        IntegratedServer server = mc.getSingleplayerServer();
        if (ticks == 30) {
            mc.options.hideGui = true;
            UUID uuid = mc.player.getUUID();
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                ServerLevel level = sp.serverLevel();
                level.setDayTime(Integer.getInteger("irondrone.rocketTime", 4000).intValue());
                level.setWeatherParameters(6000, 0, false, false);
                ((BooleanValue)level.getGameRules().getRule(GameRules.RULE_DAYLIGHT)).set(false, server);
                sp.getAbilities().flying = true;
                sp.onUpdateAbilities();
                int top = level.getHeight(Types.MOTION_BLOCKING, Mth.floor(sp.getX()), Mth.floor(sp.getZ()));
                sp.teleportTo(level, sp.getX(), top + 3, sp.getZ(), 180.0F, 5.0F);
            });
        } else {
            for (int i = 0; i < RUNS.length; i++) {
                float[] r = RUNS[i];
                int start = (int)r[0];
                if (ticks == start - 3) {
                    look(mc, r[6], r[7]);
                } else if (ticks == start) {
                    run = i;
                    eye = mc.player.getEyePosition();
                    rocket = new ArmorStand(mc.level, eye.x + r[1], eye.y + r[2], eye.z + r[3]);
                    rocket.setYRot(r[4]);
                    rocket.setXRot(r[5]);
                    rocket.yRotO = r[4];
                    rocket.xRotO = r[5];
                    rocket.setYHeadRot(r[4]);
                    rocket.yHeadRotO = r[4];
                    speed = 1.5;
                }

                if (run == i && ticks >= start && ticks < start + 45 + 30) {
                    int t = ticks - start;
                    if (t > 0) {
                        speed = t < 45 ? Math.min(26.0, speed + 0.9) : Math.max(15.0, speed * 0.97);
                        rocket.setOldPosAndRot();
                        rocket.setPos(rocket.position().add(Vec3.directionFromRotation(r[5], r[4]).scale(speed)));
                    }

                    if (t < 45) {
                        SmokeTrails.feed(
                            rocket, SmokeTrails.Style.MISSILE, 0, 0.0, 0.0, 0.0, i == 1 ? 2.5 : 1.0, Math.min(1.0, (45 - t) / 4.0), i == 1 ? 2.8 : 1.0
                        );
                    }
                }

                for (int k = 8; k < r.length; k++) {
                    if (ticks == start + (int)r[k]) {
                        String name = "rocket_" + i + "_t" + (int)r[k] + ".png";
                        Screenshot.grab(mc.gameDirectory, name, mc.getMainRenderTarget(), m -> {});
                    }
                }
            }

            if (ticks == 700) {
                mc.stop();
            }
        }
    }

    private static void look(Minecraft mc, float yaw, float pitch) {
        mc.player.setYRot(yaw);
        mc.player.yRotO = yaw;
        mc.player.setYHeadRot(yaw);
        mc.player.yHeadRotO = yaw;
        mc.player.setXRot(pitch);
        mc.player.xRotO = pitch;
    }
}
