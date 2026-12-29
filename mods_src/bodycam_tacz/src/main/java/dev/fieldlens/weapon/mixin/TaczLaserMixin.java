package dev.fieldlens.weapon.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tacz.guns.client.model.bedrock.BedrockPart;
import dev.fieldlens.weapon.NativeLaserBridge;
import java.util.List;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(
    targets = {"com.tacz.guns.client.model.functional.BeamRenderer"},
    remap = false
)
public class TaczLaserMixin {
    @Inject(
        method = {"renderLaserBeam", "renderLaserBeamUnaccelerated(Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/item/ItemDisplayContext;Ljava/util/List;Lnet/minecraft/client/renderer/MultiBufferSource;)V"},
        at = {@At("HEAD")},
        cancellable = true
    )
    private static void bodycam$laser(
        ItemStack item, PoseStack pose, ItemDisplayContext context, List<BedrockPart> path, MultiBufferSource buffers, CallbackInfo ci
    ) {
        if (NativeLaserBridge.takeover(item, pose, context, path)) {
            ci.cancel();
        }
    }

    @Inject(
        method = {"renderLaserBeamUnaccelerated(Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/item/ItemDisplayContext;Lnet/minecraft/client/renderer/MultiBufferSource;)V"},
        at = {@At("HEAD")},
        cancellable = true
    )
    private static void bodycam$applied(ItemStack item, PoseStack pose, ItemDisplayContext context, MultiBufferSource buffers, CallbackInfo ci) {
        if (NativeLaserBridge.takeover(item, pose, context, null)) {
            ci.cancel();
        }
    }

    @Inject(
        method = {"renderLaserBeamAccelerated(Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/item/ItemDisplayContext;Ljava/util/List;Lnet/minecraft/client/renderer/MultiBufferSource;)Z"},
        at = {@At("HEAD")},
        cancellable = true
    )
    private static void bodycam$accelerated(
        ItemStack item, PoseStack pose, ItemDisplayContext context, List<BedrockPart> path, MultiBufferSource buffers, CallbackInfoReturnable<Boolean> ci
    ) {
        if (NativeLaserBridge.takeover(item, pose, context, path)) {
            ci.setReturnValue(true);
        }
    }

    @Inject(
        method = {"renderLaserBeamAccelerated(Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/item/ItemDisplayContext;Ljava/util/List;)Z"},
        at = {@At("HEAD")},
        cancellable = true
    )
    private static void bodycam$acceleratedDefault(
        ItemStack item, PoseStack pose, ItemDisplayContext context, List<BedrockPart> path, CallbackInfoReturnable<Boolean> ci
    ) {
        if (NativeLaserBridge.takeover(item, pose, context, path)) {
            ci.setReturnValue(true);
        }
    }
}
