package com.irondrone.mixin;

import com.irondrone.client.AfterShaders;
import com.irondrone.client.BlastLight;
import com.irondrone.client.OrionCameraView;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({GameRenderer.class})
public abstract class GameRendererMixin {
    @ModifyConstant(
        method = {"getProjectionMatrix"},
        constant = {@Constant(
            floatValue = 0.05F
        )}
    )
    private float irondrone$nearPlane(float near) {
        return OrionCameraView.throughLens() ? 2.0F : near;
    }

    @Inject(
        method = {"renderLevel"},
        at = {@At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/LevelRenderer;renderLevel(Lnet/minecraft/client/DeltaTracker;ZLnet/minecraft/client/Camera;Lnet/minecraft/client/renderer/GameRenderer;Lnet/minecraft/client/renderer/LightTexture;Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;)V",
            shift = Shift.AFTER
        )}
    )
    private void irondrone$afterLevel(CallbackInfo ci) {
        BlastLight.afterLevel();
        AfterShaders.flush();
    }
}
