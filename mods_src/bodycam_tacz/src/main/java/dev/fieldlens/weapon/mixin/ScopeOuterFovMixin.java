package dev.fieldlens.weapon.mixin;

import dev.fieldlens.weapon.ScopeOnlyZoom;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(
    targets = {"dev.fieldlens.Fov"},
    remap = false
)
public class ScopeOuterFovMixin {
    @Inject(
        method = {"apply"},
        at = {@At("RETURN")}
    )
    private static void bodycam$outer(CallbackInfoReturnable<Double> result, boolean world, CallbackInfo ci) {
        ScopeOnlyZoom.outerFov(result, world);
    }
}
