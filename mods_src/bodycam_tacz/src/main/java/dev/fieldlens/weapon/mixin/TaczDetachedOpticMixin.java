package dev.fieldlens.weapon.mixin;

import dev.fieldlens.FieldLens;
import dev.fieldlens.weapon.ClosedThermalRender;
import dev.fieldlens.weapon.TaczRenderContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(
    targets = {"com.tacz.guns.client.renderer.scope.ScopeLensRenderer"},
    remap = false
)
public abstract class TaczDetachedOpticMixin {
    @Inject(
        method = {"capture"},
        at = {@At("HEAD")},
        cancellable = true,
        require = 0,
        remap = false
    )
    private static void bodycam$detachedGlass(CallbackInfoReturnable<Boolean> cir) {
        if (ClosedThermalRender.active || FieldLens.active() && !TaczRenderContext.currentItemIsGunOrHeld()) {
            cir.setReturnValue(false);
        }
    }
}
