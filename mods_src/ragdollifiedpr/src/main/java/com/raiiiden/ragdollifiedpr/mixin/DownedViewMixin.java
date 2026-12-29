package com.raiiiden.ragdollifiedpr.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.raiiiden.ragdollifiedpr.client.ClientDownedState;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({GameRenderer.class})
public abstract class DownedViewMixin {
    @Inject(
        method = {"bobView"},
        at = {@At("HEAD")},
        cancellable = true
    )
    private void ragdollifiedpr$noWalkBobWhileDowned(PoseStack poseStack, float partialTick, CallbackInfo ci) {
        if (ClientDownedState.localDownedEntityId() >= 0) {
            ci.cancel();
        }
    }

    @Inject(
        method = {"bobHurt"},
        at = {@At("HEAD")},
        cancellable = true
    )
    private void ragdollifiedpr$noHurtTiltWhileDowned(PoseStack poseStack, float partialTick, CallbackInfo ci) {
        if (ClientDownedState.localDownedEntityId() >= 0) {
            ci.cancel();
        }
    }
}
