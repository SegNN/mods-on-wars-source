package com.irondrone.mixin;

import com.irondrone.client.BlastFlash;
import com.irondrone.client.SkyGlow;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({ClientLevel.class})
public abstract class ClientLevelMixin {
    @Inject(
        method = {"getSkyColor(Lnet/minecraft/world/phys/Vec3;F)Lnet/minecraft/world/phys/Vec3;"},
        at = {@At("RETURN")},
        cancellable = true
    )
    private void irondrone$skyGlow(Vec3 pos, float partialTick, CallbackInfoReturnable<Vec3> cir) {
        cir.setReturnValue(SkyGlow.sky((Vec3)cir.getReturnValue(), partialTick));
    }

    @Inject(
        method = {"getSkyDarken(F)F"},
        at = {@At("RETURN")},
        cancellable = true
    )
    private void irondrone$blastLight(float partialTick, CallbackInfoReturnable<Float> cir) {
        float sky = cir.getReturnValueF();
        float lit = BlastFlash.skyLight(sky);
        if (lit != sky) {
            cir.setReturnValue(lit);
        }
    }

    @Inject(
        method = {"getCloudColor(F)Lnet/minecraft/world/phys/Vec3;"},
        at = {@At("RETURN")},
        cancellable = true
    )
    private void irondrone$cloudGlow(float partialTick, CallbackInfoReturnable<Vec3> cir) {
        cir.setReturnValue(SkyGlow.clouds((Vec3)cir.getReturnValue(), partialTick));
    }
}
