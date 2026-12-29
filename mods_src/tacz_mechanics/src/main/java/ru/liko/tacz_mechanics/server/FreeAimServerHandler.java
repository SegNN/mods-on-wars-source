package ru.liko.tacz_mechanics.server;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import ru.liko.tacz_mechanics.Config;

public class FreeAimServerHandler {
    private static final Map<UUID, FreeAimServerHandler.FreeAimData> PLAYER_FREE_AIM = new ConcurrentHashMap<>();
    private static final float PITCH_SENSITIVITY = 0.5F;
    private static final float YAW_SENSITIVITY = 0.4F;

    public static void updatePlayerFreeAim(ServerPlayer player, float pitchOffset, float yawOffset) {
        if (player != null) {
            float maxAngle = (float)Config.FreeAim.maxAngle;
            pitchOffset = Mth.clamp(pitchOffset, -maxAngle, maxAngle);
            yawOffset = Mth.clamp(yawOffset, -maxAngle, maxAngle);
            PLAYER_FREE_AIM.put(player.getUUID(), new FreeAimServerHandler.FreeAimData(pitchOffset, yawOffset, System.currentTimeMillis()));
        }
    }

    public static float getPitchOffset(ServerPlayer player) {
        if (player != null && Config.FreeAim.enabled) {
            FreeAimServerHandler.FreeAimData data = PLAYER_FREE_AIM.get(player.getUUID());
            if (data == null) {
                return 0.0F;
            } else if (System.currentTimeMillis() - data.timestamp > 1000L) {
                PLAYER_FREE_AIM.remove(player.getUUID());
                return 0.0F;
            } else {
                return data.pitchOffset;
            }
        } else {
            return 0.0F;
        }
    }

    public static float getYawOffset(ServerPlayer player) {
        if (player != null && Config.FreeAim.enabled) {
            FreeAimServerHandler.FreeAimData data = PLAYER_FREE_AIM.get(player.getUUID());
            if (data == null) {
                return 0.0F;
            } else if (System.currentTimeMillis() - data.timestamp > 1000L) {
                PLAYER_FREE_AIM.remove(player.getUUID());
                return 0.0F;
            } else {
                return data.yawOffset;
            }
        } else {
            return 0.0F;
        }
    }

    public static float getAdjustedPitch(ServerPlayer player, float basePitch) {
        return basePitch - getPitchOffset(player) * 0.5F;
    }

    public static float getAdjustedYaw(ServerPlayer player, float baseYaw) {
        return baseYaw + getYawOffset(player) * 0.4F;
    }

    public static void removePlayer(ServerPlayer player) {
        if (player != null) {
            PLAYER_FREE_AIM.remove(player.getUUID());
        }
    }

    public static void clear() {
        PLAYER_FREE_AIM.clear();
    }

    private record FreeAimData(float pitchOffset, float yawOffset, long timestamp) {
    }
}
