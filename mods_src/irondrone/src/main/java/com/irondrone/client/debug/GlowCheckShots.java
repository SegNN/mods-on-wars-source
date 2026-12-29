package com.irondrone.client.debug;

import com.irondrone.IronDrone;
import com.irondrone.client.MunitionEffects;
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

final class GlowCheckShots {
    private static final int BLAST_AT = 80;
    private static final float[][] VIEWS = new float[][]{
        {6.0F, 0.0F, 10.0F},
        {20.0F, 0.0F, 10.0F},
        {30.0F, 45.0F, 10.0F},
        {40.0F, 90.0F, 10.0F},
        {50.0F, 135.0F, 10.0F},
        {60.0F, 180.0F, 10.0F},
        {70.0F, -90.0F, 10.0F},
        {80.0F, -45.0F, 10.0F},
        {90.0F, 0.0F, -35.0F},
        {100.0F, 0.0F, 35.0F},
        {110.0F, 90.0F, -35.0F}
    };
    private static float baseYaw;
    private static ArmorStand rocket;

    private GlowCheckShots() {
    }

    static void tick(Minecraft mc, int ticks) {
        IntegratedServer server = mc.getSingleplayerServer();
        if (ticks == 30) {
            mc.options.hideGui = true;
            UUID uuid = mc.player.getUUID();
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                ServerLevel level = sp.serverLevel();
                level.setDayTime(Integer.getInteger("irondrone.glowTime", 18000).intValue());
                level.setWeatherParameters(6000, 0, false, false);
                ((BooleanValue)level.getGameRules().getRule(GameRules.RULE_DAYLIGHT)).set(false, server);
                sp.getAbilities().flying = true;
                sp.onUpdateAbilities();
                int top = level.getHeight(Types.MOTION_BLOCKING, Mth.floor(sp.getX()), Mth.floor(sp.getZ()));
                sp.teleportTo(level, sp.getX(), top + 4, sp.getZ(), 180.0F, 10.0F);
            });
        } else if (ticks == 50 && "off".equals(System.getProperty("irondrone.shaderToggle"))) {
            try {
                Class<?> c = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
                Object config = c.getMethod("getConfig").invoke(c.getMethod("getInstance").invoke(null));
                Class.forName("net.irisshaders.iris.api.v0.IrisApiConfig").getMethod("setShadersEnabledAndApply", boolean.class).invoke(config, false);
                IronDrone.LOGGER.info("GLOWCHECK shaders switched off");
            } catch (ReflectiveOperationException var10) {
                IronDrone.LOGGER.error("GLOWCHECK could not switch the shaders off", var10);
            }
        } else if (ticks >= 40 && ticks < 80) {
            Vec3 eye = mc.player.getEyePosition();
            double t = (ticks - 40) / 40.0;
            if (rocket == null) {
                rocket = new ArmorStand(mc.level, eye.x - 30.0, eye.y + 12.0, eye.z - 40.0);
                rocket.setYRot(-90.0F);
                rocket.setXRot(-10.0F);
            }

            rocket.setOldPosAndRot();
            rocket.setPos(eye.x - 30.0 + 60.0 * t, eye.y + 12.0 + 8.0 * t, eye.z - 40.0);
            SmokeTrails.feed(rocket, SmokeTrails.Style.MISSILE, 0, 0.0, 0.0, 0.0, 1.5, 1.0, 1.0);
            if (ticks == 60) {
                int x = Mth.floor(eye.x) - 18;
                int z = Mth.floor(eye.z) - 22;
                Vec3 ground = new Vec3(x + 0.5, mc.level.getHeight(Types.MOTION_BLOCKING, x, z), z + 0.5);
                MunitionEffects.missileLaunch(mc.level, ground.add(0.0, 2.0, 0.0), new Vec3(0.3, 0.5, -0.8).normalize(), ground);
            }
        } else if (ticks == 80) {
            Vec3 eyex = mc.player.getEyePosition();
            int x = Mth.floor(eyex.x);
            int z = Mth.floor(eyex.z) - 25;
            Vec3 near = new Vec3(x + 0.5, mc.level.getHeight(Types.MOTION_BLOCKING, x, z) + 0.2, z + 0.5);
            int fx = Mth.floor(eyex.x) + 200;
            int fz = Mth.floor(eyex.z);
            Vec3 far = new Vec3(fx + 0.5, mc.level.getHeight(Types.MOTION_BLOCKING, fx, fz) + 0.2, fz + 0.5);
            IronDrone.LOGGER.info("GLOWCHECK blast near {} far {} (eye {})", new Object[]{near, far, eyex});
            MunitionEffects.blast(mc.level, near, 6.0F, null, true);
            MunitionEffects.blast(mc.level, far, 6.0F, null, true);
            baseYaw = 180.0F;
        } else if (ticks > 80) {
            for (int i = 0; i < VIEWS.length; i++) {
                float[] v = VIEWS[i];
                int at = 80 + (int)v[0];
                if (ticks == at - 3) {
                    float yaw = baseYaw + v[1];
                    float pitch = v[2];
                    mc.player.setYRot(yaw);
                    mc.player.yRotO = yaw;
                    mc.player.setYHeadRot(yaw);
                    mc.player.yHeadRotO = yaw;
                    mc.player.setXRot(pitch);
                    mc.player.xRotO = pitch;
                } else if (ticks == at) {
                    String name = "glow_" + i + "_yaw" + (int)v[1] + "_pitch" + (int)v[2] + ".png";
                    Screenshot.grab(mc.gameDirectory, name, mc.getMainRenderTarget(), m -> {});
                }
            }

            if (ticks == 200) {
                mc.stop();
            }
        }
    }
}
