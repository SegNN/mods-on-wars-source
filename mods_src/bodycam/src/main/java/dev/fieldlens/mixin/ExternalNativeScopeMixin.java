package dev.fieldlens.mixin;

import dev.fieldlens.LensRenderer;
import dev.fieldlens.ScopePassBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
    targets = {"com.tacz.guns.client.renderer.scope.ScopeLensRenderer"},
    remap = false
)
public abstract class ExternalNativeScopeMixin {
    @Inject(
        method = {"drawLens"},
        at = {@At("HEAD")},
        remap = false,
        require = 0
    )
    private static void bodycam$cleanNative(CallbackInfo ci) {
        if (ScopePassBridge.installed()) {
            LensRenderer.captureExternalScope();
        }
    }
}
