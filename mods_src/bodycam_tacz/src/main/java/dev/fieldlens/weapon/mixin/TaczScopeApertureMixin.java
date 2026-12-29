package dev.fieldlens.weapon.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.fieldlens.weapon.ScopeOnlyZoom;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(
    targets = {"com.tacz.guns.client.model.BedrockAttachmentModel"},
    remap = false
)
public class TaczScopeApertureMixin {
    @ModifyExpressionValue(
        method = {"renderOcularAndDivision"},
        at = {@At(
            value = "INVOKE",
            target = "Lcom/tacz/guns/client/renderer/scope/ScopeLensRenderer;capture(FFFILcom/tacz/guns/client/resource/pojo/display/attachment/ScopeLensConfig;Ljava/util/function/Consumer;Ljava/util/function/Consumer;)Z"
        )}
    )
    private boolean bodycam$fallback(boolean deferred) {
        if (!deferred) {
            ScopeOnlyZoom.cleanAndZoom();
        }

        return deferred;
    }
}
