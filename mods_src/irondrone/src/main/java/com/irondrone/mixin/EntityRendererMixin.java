package com.irondrone.mixin;

import com.irondrone.client.light.DynamicLights;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({EntityRenderer.class})
public abstract class EntityRendererMixin<T extends Entity> {
    @Inject(
        method = {"getBlockLightLevel"},
        at = {@At("RETURN")},
        cancellable = true
    )
    private void irondrone$dynamicLight(T entity, BlockPos pos, CallbackInfoReturnable<Integer> cir) {
        int dynamic = DynamicLights.level(pos);
        if (dynamic > cir.getReturnValueI()) {
            cir.setReturnValue(dynamic);
        }
    }
}
