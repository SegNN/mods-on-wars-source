package ru.liko.tacz_mechanics.client.suppression;

import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import ru.liko.tacz_mechanics.Config;

public class SuppressionHandler {
    private static float currentLevel = 0.0F;
    private static float prevLevel = 0.0F;
    private static float kickYaw = 0.0F;
    private static float kickPitch = 0.0F;
    private static float prevKickYaw = 0.0F;
    private static float prevKickPitch = 0.0F;
    private static final RandomSource RANDOM = RandomSource.create();

    public static void addSuppression(float intensity) {
        float max = (float)Config.Suppression.maxIntensity;
        currentLevel = Math.min(max, currentLevel + intensity);
        if (intensity > 0.01F) {
            applyCameraKick(intensity);
        }
    }

    private static void applyCameraKick(float intensity) {
        float shakeBase = (float)Config.Suppression.shakeIntensity;
        float angle = RANDOM.nextFloat() * (float) (Math.PI * 2);
        float kickMagnitude = intensity * shakeBase * 3.0F;
        kickYaw = kickYaw + Mth.cos(angle) * kickMagnitude;
        kickPitch = kickPitch + Mth.sin(angle) * kickMagnitude * 0.6F;
        float maxKick = 8.0F * shakeBase;
        kickYaw = Mth.clamp(kickYaw, -maxKick, maxKick);
        kickPitch = Mth.clamp(kickPitch, -maxKick * 0.7F, maxKick * 0.7F);
    }

    public static void tick() {
        prevLevel = currentLevel;
        prevKickYaw = kickYaw;
        prevKickPitch = kickPitch;
        if (currentLevel > 0.0F) {
            float decayFactor = (float)Config.Suppression.decayRate;
            float adjustedDecay = decayFactor * (0.5F + 0.5F * (1.0F - currentLevel));
            currentLevel = Math.max(0.0F, currentLevel * (1.0F - adjustedDecay));
        }

        if (currentLevel <= 0.001F && (kickYaw != 0.0F || kickPitch != 0.0F)) {
            kickYaw = 0.0F;
            kickPitch = 0.0F;
        }
    }

    public static float getLevel(float partialTick) {
        return Mth.lerp(partialTick, prevLevel, currentLevel);
    }

    public static float getRawLevel() {
        return currentLevel;
    }

    public static float getKickYaw(float partialTick) {
        return Mth.lerp(partialTick, prevKickYaw, kickYaw);
    }

    public static float getKickPitch(float partialTick) {
        return Mth.lerp(partialTick, prevKickPitch, kickPitch);
    }

    public static boolean isActive() {
        return currentLevel > 0.001F || prevLevel > 0.001F;
    }

    public static void reset() {
        currentLevel = 0.0F;
        prevLevel = 0.0F;
        kickYaw = 0.0F;
        kickPitch = 0.0F;
        prevKickYaw = 0.0F;
        prevKickPitch = 0.0F;
    }
}
