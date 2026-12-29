package dev.fieldlens.mixin;

import dev.fieldlens.LensRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
    targets = {"com.raiiiden.taczso.inline.WorldBlur"},
    remap = false
)
public abstract class ExternalScopeBackgroundMixin {
    @Inject(
        method = {"run"},
        at = {@At("HEAD")},
        remap = false,
        require = 0
    )
    private static void bodycam$background(int pass, int color, int mask, int depth, float x, float y, CallbackInfo ci) {
        if (pass == 2) {
            LensRenderer.externalBackgroundFromScope(color);
        }
    }
}
