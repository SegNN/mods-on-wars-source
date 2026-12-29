package com.irondrone.mixin;

import net.minecraft.core.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;
import software.bernie.geckolib.loading.json.raw.FaceUV.Rotation;

@Mixin(
    value = {GeoQuad.class},
    remap = false
)
public abstract class GeoQuadMixin {
    private static final float INSET = 0.05F;
    private static final ThreadLocal<Boolean> INNER = ThreadLocal.withInitial(() -> false);

    @Inject(
        method = {"build([Lsoftware/bernie/geckolib/cache/object/GeoVertex;FFFFLsoftware/bernie/geckolib/loading/json/raw/FaceUV$Rotation;FFZLnet/minecraft/core/Direction;)Lsoftware/bernie/geckolib/cache/object/GeoQuad;"},
        at = {@At("HEAD")},
        cancellable = true
    )
    private static void irondrone$inset(
        GeoVertex[] vertices,
        float u,
        float v,
        float uSize,
        float vSize,
        Rotation rotation,
        float texWidth,
        float texHeight,
        boolean mirror,
        Direction direction,
        CallbackInfoReturnable<GeoQuad> cir
    ) {
        if (!INNER.get()) {
            float du = Math.signum(uSize) * Math.min(0.05F, Math.abs(uSize) / 4.0F);
            float dv = Math.signum(vSize) * Math.min(0.05F, Math.abs(vSize) / 4.0F);
            if (du != 0.0F || dv != 0.0F) {
                INNER.set(true);

                try {
                    cir.setReturnValue(
                        GeoQuad.build(vertices, u + du, v + dv, uSize - 2.0F * du, vSize - 2.0F * dv, rotation, texWidth, texHeight, mirror, direction)
                    );
                } finally {
                    INNER.set(false);
                }
            }
        }
    }
}
