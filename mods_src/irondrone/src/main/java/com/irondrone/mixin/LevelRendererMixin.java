package com.irondrone.mixin;

import com.irondrone.client.ModelShadows;
import com.irondrone.client.light.DynamicLights;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({LevelRenderer.class})
public abstract class LevelRendererMixin {
    @Inject(
        method = {"getLightColor(Lnet/minecraft/world/level/BlockAndTintGetter;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;)I"},
        at = {@At("RETURN")},
        cancellable = true
    )
    private static void irondrone$dynamicLight(BlockAndTintGetter level, BlockState state, BlockPos pos, CallbackInfoReturnable<Integer> cir) {
        int dynamic = DynamicLights.level(pos);
        if (dynamic > 0) {
            int packed = cir.getReturnValueI();
            int block = (packed & 65535) >> 4;
            if (dynamic > block) {
                cir.setReturnValue(packed & -65536 | dynamic << 4);
            }
        }
    }

    @Redirect(
        method = {"renderEntity"},
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/EntityRenderDispatcher;render(Lnet/minecraft/world/entity/Entity;DDDFFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"
        )
    )
    private void irondrone$shadow(
        EntityRenderDispatcher dispatcher,
        Entity entity,
        double x,
        double y,
        double z,
        float yaw,
        float partial,
        PoseStack pose,
        MultiBufferSource buffers,
        int light
    ) {
        ModelShadows.render(dispatcher, entity, x, y, z, yaw, partial, pose, buffers, light);
    }
}
