package dev.fieldlens.weapon.mixin;

import dev.fieldlens.weapon.DecalBatch;
import dev.fieldlens.weapon.DecalOrder;
import java.util.List;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.ParticleRenderType;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({ParticleEngine.class})
public abstract class DecalOrderMixin {
    @Shadow
    @Final
    @Mutable
    private static List<ParticleRenderType> RENDER_ORDER;

    @Inject(
        method = {"<clinit>"},
        at = {@At("RETURN")}
    )
    private static void bodycam$order(CallbackInfo ci) {
        RENDER_ORDER = DecalOrder.before(RENDER_ORDER, DecalBatch.TYPE, ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT);
    }
}
