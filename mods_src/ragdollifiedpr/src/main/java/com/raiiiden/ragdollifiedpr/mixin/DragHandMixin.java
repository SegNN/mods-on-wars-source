package com.raiiiden.ragdollifiedpr.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.raiiiden.ragdollifiedpr.client.ClientDownedState;
import com.raiiiden.ragdollifiedpr.client.DragArmPose;
import com.raiiiden.ragdollifiedpr.config.ReviveConfig;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
    value = {ItemInHandRenderer.class},
    priority = 1500
)
public abstract class DragHandMixin {
    @Inject(
        method = {"renderHandsWithItems"},
        at = {@At("HEAD")},
        cancellable = true
    )
    private void ragdollifiedpr$renderGrip(float partialTick, PoseStack poseStack, BufferSource buffer, LocalPlayer player, int light, CallbackInfo ci) {
        if (ragdollifiedpr$handsHidden()) {
            ci.cancel();
        } else if (DragArmPose.renderFirstPerson(poseStack, buffer, player, light, partialTick)) {
            buffer.endBatch();
            ci.cancel();
        }
    }

    private static boolean ragdollifiedpr$handsHidden() {
        return ClientDownedState.localDownedEntityId() >= 0 && ReviveConfig.hideHudWhenDowned();
    }
}
