package ru.liko.tacz_mechanics.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.liko.tacz_mechanics.client.suppression.SuppressionHandler;
import ru.liko.tacz_mechanics.client.suppression.SuppressionRenderer;

@Mixin({GameRenderer.class})
public class SuppressionGameRendererMixin {
    @Inject(
        method = {"renderLevel"},
        at = {@At("RETURN")}
    )
    private void taczMechanics$afterRenderLevel(float partialTicks, long finishTimeNano, PoseStack poseStack, CallbackInfo ci) {
        if (SuppressionHandler.isActive()) {
            if (!SuppressionRenderer.isReady()) {
                SuppressionRenderer.init();
            }

            SuppressionRenderer.render(partialTicks);
        }
    }
}
