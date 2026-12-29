package dev.fieldlens.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.fieldlens.LensRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({RenderSystem.class})
abstract class WorldViewportMixin {
    @Inject(
        method = {"viewport"},
        at = {@At("HEAD")},
        cancellable = true,
        remap = false
    )
    private static void bodycam$keepWorldViewport(int x, int y, int width, int height, CallbackInfo ci) {
        if (x == 0 && y == 0 && RenderSystem.isOnRenderThread()) {
            if (LensRenderer.restoreScaledViewport(width, height)) {
                ci.cancel();
            }
        }
    }
}
