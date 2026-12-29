package dev.fieldlens.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.fieldlens.FieldLens;
import dev.fieldlens.ScopePassBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(
    targets = {"com.raiiiden.taczso.inline.InlineScopePass"},
    remap = false
)
public abstract class ExternalInlineApertureMixin {
    @Shadow
    private static float lensR;

    @ModifyExpressionValue(
        method = {"captureCover"},
        at = {@At(
            value = "INVOKE",
            target = "Lcom/raiiiden/taczso/inline/InlineScopePass;coverRadius()F"
        )},
        require = 0,
        remap = false
    )
    private static float bodycam$containMagnifiedWorld(float coverRadius) {
        return FieldLens.active() && !ScopePassBridge.secondary() && ScopePassBridge.magnifiedPassAllowed() ? Math.min(coverRadius, lensR) : coverRadius;
    }
}
