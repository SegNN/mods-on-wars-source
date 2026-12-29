package dev.fieldlens.weapon.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tacz.guns.client.model.bedrock.BedrockPart;
import dev.fieldlens.weapon.NativeLaserBridge;
import java.util.List;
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
public class TaczLegacyLaserMixin {
    @Inject(
        method = {"renderLaserBeam"},
        at = {@At("HEAD")},
        cancellable = true
    )
    private static void bodycam$laser(ItemStack item, PoseStack pose, ItemDisplayContext context, List<BedrockPart> path, CallbackInfo ci) {
        if (NativeLaserBridge.takeover(item, pose, context, path)) {
            ci.cancel();
        }
    }

    @Inject(
        method = {"renderLaserBeamAccelerated"},
        at = {@At("HEAD")},
        cancellable = true
    )
    private static void bodycam$accelerated(
        ItemStack item, PoseStack pose, ItemDisplayContext context, List<BedrockPart> path, CallbackInfoReturnable<Boolean> ci
    ) {
        if (NativeLaserBridge.takeover(item, pose, context, path)) {
            ci.setReturnValue(true);
        }
    }
}
