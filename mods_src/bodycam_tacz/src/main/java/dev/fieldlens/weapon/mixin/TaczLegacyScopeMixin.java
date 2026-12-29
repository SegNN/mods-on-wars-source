package dev.fieldlens.weapon.mixin;

import dev.fieldlens.weapon.ScopeOnlyZoom;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
    targets = {"com.tacz.guns.client.model.BedrockAttachmentModel"},
    remap = false
)
public class TaczLegacyScopeMixin {
    @Inject(
        method = {"renderOcularAndDivision"},
        at = {@At(
            value = "INVOKE",
            target = "Lcom/tacz/guns/client/model/BedrockAttachmentModel;renderTempPart(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/item/ItemDisplayContext;Lnet/minecraft/client/renderer/RenderType;IILjava/util/List;)V",
            ordinal = 0
        ), @At(
            value = "INVOKE",
            target = "Lcom/tacz/guns/client/model/BedrockAttachmentModel;renderTempPart(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/item/ItemDisplayContext;Lnet/minecraft/client/renderer/RenderType;IILjava/util/List;)V",
            ordinal = 2
        )},
        require = 2
    )
    private void bodycam$inlineGlass(CallbackInfo ci) {
        ScopeOnlyZoom.cleanAndZoom();
    }
}
