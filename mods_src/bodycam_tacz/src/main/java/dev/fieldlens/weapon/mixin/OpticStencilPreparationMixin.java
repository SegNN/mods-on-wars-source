package dev.fieldlens.weapon.mixin;

import dev.fieldlens.FieldLens;
import dev.fieldlens.ScopePassBridge;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({GameRenderer.class})
public class OpticStencilPreparationMixin {
    @Inject(
        method = {"renderLevel"},
        at = {@At("HEAD")}
    )
    private void bodycam$prepareStencil(CallbackInfo ci) {
        if (FieldLens.active() && !ScopePassBridge.secondary()) {
            Minecraft.getInstance().getMainRenderTarget().enableStencil();
        }
    }
}
