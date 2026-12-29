package dev.fieldlens.weapon.mixin;

import dev.fieldlens.weapon.ScopeOnlyZoom;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
    targets = {"com.tacz.guns.client.model.BedrockAttachmentModel"},
    remap = false
)
public class TaczSightApertureMixin {
    @Inject(
        method = {"renderDivisionOnly"},
        at = {@At(
            value = "INVOKE",
            target = "Lcom/mojang/blaze3d/systems/RenderSystem;stencilFunc(III)V",
            shift = Shift.AFTER
        )}
    )
    private void bodycam$sight(CallbackInfo ci) {
        ScopeOnlyZoom.cleanAndZoom();
    }
}
