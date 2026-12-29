package com.raiiiden.taczadditions.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.raiiiden.taczadditions.client.GunRecoilHandler;
import com.raiiiden.taczadditions.config.TacZAdditionsConfig;
import com.tacz.guns.api.client.gameplay.IClientPlayerGunOperator;
import com.tacz.guns.api.item.gun.AbstractGunItem;
import com.tacz.guns.client.renderer.item.GunItemRendererWrapper;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
    value = {GunItemRendererWrapper.class},
    remap = false
)
public class GunMovementMixin {
    private static final float DEFAULT_PITCH_SENSITIVITY = 0.35F;
    private static final float DEFAULT_YAW_SENSITIVITY = 0.3F;
    private static final float DEFAULT_ROLL_SENSITIVITY = 1.2F;
    private static final float DEFAULT_DRAG_SMOOTHING = 0.15F;
    private static final float DEFAULT_DECAY_FACTOR = 0.84F;
    private static final float DEFAULT_MOMENTUM_FACTOR = 0.45F;
    private static final float DEFAULT_HIP_YAW_MULTIPLIER = 1.25F;
    private static final float DEFAULT_AIM_YAW_MULTIPLIER = 0.8F;
    private static final float DEFAULT_HIP_PITCH_MULTIPLIER = 1.2F;
    private static final float DEFAULT_HIP_ROLL_MULTIPLIER = 2.75F;
    private static final float DEFAULT_AIM_ROLL_MULTIPLIER = 2.75F;
    private static final float DEFAULT_MAX_ROLL_HIP = 20.0F;
    private static final float DEFAULT_MAX_ROLL_AIM = 20.0F;
    private static float smoothedPitch = 0.0F;
    private static float smoothedYaw = 0.0F;
    private static float smoothedRoll = 0.0F;
    private static float pitchVelocity = 0.0F;
    private static float yawVelocity = 0.0F;
    private static float rollVelocity = 0.0F;
    private static float smoothedStrafeYaw = 0.0F;
    private static float smoothedStrafeRoll = 0.0F;
    private static float strafeYawVelocity = 0.0F;
    private static float strafeRollVelocity = 0.0F;
    private static float lastPitch = 0.0F;
    private static float lastYaw = 0.0F;
    private static long lastFrameTime = 0L;

    @Inject(
        method = {"renderFirstPerson"},
        at = {@At("HEAD")}
    )
    private void applyCustomGunSway(
        LocalPlayer player,
        ItemStack stack,
        ItemDisplayContext ctx,
        PoseStack poseStack,
        MultiBufferSource bufferSource,
        int light,
        float partialTick,
        CallbackInfo ci
    ) {
        if ((Boolean)TacZAdditionsConfig.CLIENT.enableGunMovement.get()) {
            if (stack.getItem() instanceof AbstractGunItem) {
                long currentTime = System.currentTimeMillis();
                float deltaTime = lastFrameTime == 0L ? 0.016F : Math.min(0.05F, (float)(currentTime - lastFrameTime) / 1000.0F);
                lastFrameTime = currentTime;
                float timeFactor = deltaTime * 60.0F;
                float currentPitch = player.getViewXRot(partialTick);
                float currentYaw = player.getViewYRot(partialTick);
                float deltaPitch = (currentPitch - lastPitch) * timeFactor;
                float deltaYaw = (currentYaw - lastYaw) * timeFactor;
                float aimingProgress = IClientPlayerGunOperator.fromLocalPlayer(player).getClientAimingProgress(partialTick);
                float hipYaw = get("hipfireYawMultiplier", 1.25F);
                float aimYaw = get("aimingYawMultiplier", 0.8F);
                float hipFireFactor = aimYaw + (1.0F - aimingProgress) * (hipYaw - aimYaw);
                float pitchMult = get("hipfirePitchMultiplier", 1.2F);
                float hipFirePitchFactor = 1.0F + (1.0F - aimingProgress) * (pitchMult - 1.0F);
                float hipRoll = get("hipfireRollFactor", 2.75F);
                float aimRoll = get("aimingRollFactor", 2.75F);
                float hipFireRollFactor = aimRoll + (1.0F - aimingProgress) * (hipRoll - aimRoll);
                float drag = get("dragSmoothing", 0.15F);
                float decay = get("decayFactor", 0.84F);
                float momentum = get("momentumFactor", 0.45F);
                float rollSens = get("rollSensitivity", 1.2F);
                float maxRoll = get("maxTiltAngle", 20.0F + 0.0F * (1.0F - aimingProgress));
                pitchVelocity = pitchVelocity * 0.85F + deltaPitch * drag * hipFirePitchFactor;
                yawVelocity = yawVelocity * 0.85F + deltaYaw * drag * hipFireFactor;
                rollVelocity = rollVelocity * 0.85F + -yawVelocity * 0.2F * hipFireRollFactor;
                smoothedPitch = smoothedPitch + pitchVelocity * momentum;
                smoothedYaw = smoothedYaw + yawVelocity * momentum;
                smoothedRoll = smoothedRoll + rollVelocity * momentum;
                smoothedPitch = (float)(smoothedPitch * Math.pow(decay, timeFactor));
                smoothedYaw = (float)(smoothedYaw * Math.pow(decay, timeFactor));
                smoothedRoll = (float)(smoothedRoll * Math.pow(decay, timeFactor));
                float oscillation = 0.03F * (1.0F - aimingProgress);
                smoothedPitch = (float)(smoothedPitch + Math.sin(currentTime * 0.003) * oscillation);
                smoothedYaw = (float)(smoothedYaw + Math.sin(currentTime * 0.002) * oscillation);
                float maxPitch = Mth.lerp(
                    aimingProgress,
                    ((Double)TacZAdditionsConfig.CLIENT.maxHipPitch.get()).floatValue(),
                    ((Double)TacZAdditionsConfig.CLIENT.maxAimPitch.get()).floatValue()
                );
                float maxYaw = Mth.lerp(
                    aimingProgress,
                    ((Double)TacZAdditionsConfig.CLIENT.maxHipYaw.get()).floatValue(),
                    ((Double)TacZAdditionsConfig.CLIENT.maxAimYaw.get()).floatValue()
                );
                smoothedPitch = clamp(smoothedPitch, -maxPitch, maxPitch);
                smoothedYaw = Mth.lerp(0.1F, smoothedYaw, clamp(smoothedYaw, -maxYaw, maxYaw));
                smoothedRoll = clamp(smoothedRoll, -maxRoll, maxRoll);
                poseStack.mulPose(Axis.XP.rotationDegrees(-smoothedPitch * 0.35F));
                poseStack.mulPose(Axis.YP.rotationDegrees(smoothedYaw * 0.3F * hipFireFactor * 0.9F));
                poseStack.mulPose(Axis.ZP.rotationDegrees(smoothedRoll * rollSens));
                float xOffset = smoothedYaw * 0.012F * hipFireFactor * 0.9F;
                float yOffset = -smoothedPitch * 0.012F * hipFirePitchFactor;
                poseStack.translate(xOffset, yOffset, 0.0F);
                if ((Boolean)TacZAdditionsConfig.CLIENT.enableStrafeMovement.get()) {
                    float strafeInput = Mth.clamp(player.xxa, -1.0F, 1.0F);
                    float strafeYawFactor = lerp(
                        aimingProgress,
                        ((Double)TacZAdditionsConfig.CLIENT.aimStrafeYawMultiplier.get()).floatValue(),
                        ((Double)TacZAdditionsConfig.CLIENT.strafeYawMultiplier.get()).floatValue()
                    );
                    float strafeRollFactor = lerp(
                        aimingProgress,
                        ((Double)TacZAdditionsConfig.CLIENT.aimStrafeRollMultiplier.get()).floatValue(),
                        ((Double)TacZAdditionsConfig.CLIENT.strafeRollMultiplier.get()).floatValue()
                    );
                    float strafeTargetYaw = strafeInput * strafeYawFactor;
                    float strafeTargetRoll = strafeInput * strafeRollFactor;
                    float strafeDrag = get("strafeSmoothing", 0.15F);
                    strafeYawVelocity = strafeYawVelocity * 0.85F + (strafeTargetYaw - smoothedStrafeYaw) * strafeDrag * timeFactor;
                    strafeRollVelocity = strafeRollVelocity * 0.85F + (strafeTargetRoll - smoothedStrafeRoll) * strafeDrag * timeFactor;
                    smoothedStrafeYaw = smoothedStrafeYaw + strafeYawVelocity * momentum * timeFactor;
                    smoothedStrafeRoll = smoothedStrafeRoll + strafeRollVelocity * momentum * timeFactor;
                    smoothedStrafeYaw = (float)(smoothedStrafeYaw * Math.pow(decay, timeFactor));
                    smoothedStrafeRoll = (float)(smoothedStrafeRoll * Math.pow(decay, timeFactor));
                    float maxStrafeYaw = ((Double)TacZAdditionsConfig.CLIENT.maxStrafeYaw.get()).floatValue();
                    float maxStrafeRoll = ((Double)TacZAdditionsConfig.CLIENT.maxStrafeRoll.get()).floatValue();
                    smoothedStrafeYaw = clamp(smoothedStrafeYaw, -maxStrafeYaw, maxStrafeYaw);
                    smoothedStrafeRoll = clamp(smoothedStrafeRoll, -maxStrafeRoll, maxStrafeRoll);
                    poseStack.mulPose(Axis.YP.rotationDegrees(smoothedStrafeYaw));
                    poseStack.mulPose(Axis.ZP.rotationDegrees(smoothedStrafeRoll));
                }

                float recoilProgress = 1.0F - (float)(System.currentTimeMillis() - GunRecoilHandler.lastRecoilTime) / 300.0F;
                if (recoilProgress > 0.0F) {
                    recoilProgress *= recoilProgress;
                    poseStack.translate(
                        GunRecoilHandler.recoilX * recoilProgress * 0.01F,
                        GunRecoilHandler.recoilY * recoilProgress * 0.01F,
                        GunRecoilHandler.recoilZ * recoilProgress * 0.01F
                    );
                }

                lastPitch = currentPitch;
                lastYaw = currentYaw;
            }
        }
    }

    private static float get(String key, float def) {
        try {
            return switch (key) {
                case "hipfireRollFactor" -> ((Double)TacZAdditionsConfig.CLIENT.hipfireRollFactor.get()).floatValue();
                case "aimingRollFactor" -> ((Double)TacZAdditionsConfig.CLIENT.aimingRollFactor.get()).floatValue();
                case "rollSensitivity" -> ((Double)TacZAdditionsConfig.CLIENT.rollSensitivity.get()).floatValue();
                case "maxTiltAngle" -> ((Double)TacZAdditionsConfig.CLIENT.maxTiltAngle.get()).floatValue();
                case "hipfireYawMultiplier" -> ((Double)TacZAdditionsConfig.CLIENT.hipfireYawMultiplier.get()).floatValue();
                case "aimingYawMultiplier" -> ((Double)TacZAdditionsConfig.CLIENT.aimingYawMultiplier.get()).floatValue();
                case "hipfirePitchMultiplier" -> ((Double)TacZAdditionsConfig.CLIENT.hipfirePitchMultiplier.get()).floatValue();
                case "dragSmoothing" -> ((Double)TacZAdditionsConfig.CLIENT.dragSmoothing.get()).floatValue();
                case "decayFactor" -> ((Double)TacZAdditionsConfig.CLIENT.decayFactor.get()).floatValue();
                case "momentumFactor" -> ((Double)TacZAdditionsConfig.CLIENT.momentumFactor.get()).floatValue();
                case "strafeSmoothing" -> ((Double)TacZAdditionsConfig.CLIENT.strafeSmoothing.get()).floatValue();
                default -> def;
            };
        } catch (Exception var4) {
            return def;
        }
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    private static float lerp(float alpha, float from, float to) {
        return from + (to - from) * (1.0F - alpha);
    }
}
