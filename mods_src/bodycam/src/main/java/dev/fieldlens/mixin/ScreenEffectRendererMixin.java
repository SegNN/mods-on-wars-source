package dev.fieldlens.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.fieldlens.FieldLens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({ScreenEffectRenderer.class})
public abstract class ScreenEffectRendererMixin {
    @Inject(
        method = {"renderFire"},
        at = {@At("HEAD")}
    )
    private static void bodycam$lower(Minecraft mc, PoseStack pose, CallbackInfo ci) {
        pose.pushPose();
        if (FieldLens.active()) {
            pose.translate(0.0, -0.12, 0.0);
            pose.scale(1.0F, 0.72F, 1.0F);
        }
    }

    @Inject(
        method = {"renderFire"},
        at = {@At("RETURN")}
    )
    private static void bodycam$restore(Minecraft mc, PoseStack pose, CallbackInfo ci) {
        pose.popPose();
    }

    @ModifyArg(
        method = {"renderFire"},
        at = @At(
            value = "INVOKE",
            target = "Lcom/mojang/blaze3d/vertex/VertexConsumer;color(FFFF)Lcom/mojang/blaze3d/vertex/VertexConsumer;"
        ),
        index = 3
    )
    private static float bodycam$alpha(float alpha) {
        return FieldLens.active()
            ? alpha * (float)(0.56 + 0.035 * Math.sin(FieldLens.RIG.seconds * 7.3) + 0.025 * Math.sin(FieldLens.RIG.seconds * 11.7))
            : alpha;
    }
}
