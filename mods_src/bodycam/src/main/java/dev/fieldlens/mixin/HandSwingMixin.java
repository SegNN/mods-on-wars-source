package dev.fieldlens.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.fieldlens.FieldLens;
import dev.fieldlens.HandSwing;
import dev.fieldlens.MotionModel;
import dev.fieldlens.ScopePassBridge;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin({ItemInHandRenderer.class})
public class HandSwingMixin {
    @WrapMethod(
        method = {"renderHandsWithItems"}
    )
    private void fieldlens$breath(float partial, PoseStack pose, BufferSource submit, LocalPlayer player, int light, Operation<Void> original) {
        MotionModel.Pose breath = FieldLens.RIG.handBreathing;
        if (FieldLens.active() && !ScopePassBridge.secondary() && !breath.equals(MotionModel.Pose.ZERO)) {
            pose.pushPose();

            try {
                pose.translate(breath.lateral(), breath.vertical(), 0.0);
                pose.mulPose(new Quaternionf().rotationXYZ((float)Math.toRadians(breath.pitch()), 0.0F, (float)Math.toRadians(breath.roll())));
                original.call(new Object[]{partial, pose, submit, player, light});
            } finally {
                pose.popPose();
            }
        } else {
            original.call(new Object[]{partial, pose, submit, player, light});
        }
    }

    @ModifyExpressionValue(
        method = {"renderHandsWithItems"},
        at = {@At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;getAttackAnim(F)F"
        )}
    )
    private float fieldlens$swing(float phase) {
        return FieldLens.active() ? HandSwing.curve(phase) : phase;
    }
}
