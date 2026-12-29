package dev.fieldlens.weapon.mixin;

import dev.fieldlens.weapon.ScopeOnlyZoom;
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
public class TaczScopeViewMixin {
    @Inject(
        method = {"drawLens"},
        at = {@At("HEAD")}
    )
    private static void bodycam$clearOptic(CallbackInfo ci) {
        ScopeOnlyZoom.cleanGlass();
    }

    @Inject(
        method = {"drawLens"},
        at = {@At("RETURN")}
    )
    private static void bodycam$zoomOptic(CallbackInfo ci) {
        ScopeOnlyZoom.zoomGlass();
    }
}
