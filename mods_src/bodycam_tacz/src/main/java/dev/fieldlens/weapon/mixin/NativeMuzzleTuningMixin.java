package dev.fieldlens.weapon.mixin;

import dev.fieldlens.FieldLens;
import dev.fieldlens.weapon.ExperimentalAim;
import dev.fieldlens.weapon.WeaponShaderPolicy;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(
    targets = {"com.tacz.guns.client.resource.pojo.display.gun.MuzzleFlash"},
    remap = false
)
public abstract class NativeMuzzleTuningMixin {
    @Inject(
        method = {"getSmokeParticleCount"},
        at = {@At("RETURN")},
        cancellable = true
    )
    private void bodycam$count(CallbackInfoReturnable<Float> ci) {
        double s = ExperimentalAim.config.muzzleSmoke;
        if (s > 0.0 && FieldLens.config.enabled) {
            ci.setReturnValue((float)Math.min(18.0, (ci.getReturnValue() > 0.0F ? (Float)ci.getReturnValue() : 6.0F) * Math.min(3.0, s)));
        }
    }

    @Inject(
        method = {"getSmokeScale"},
        at = {@At("RETURN")},
        cancellable = true
    )
    private void bodycam$smoke(CallbackInfoReturnable<Float> ci) {
        double s = ExperimentalAim.config.muzzleSmoke;
        if (s > 0.0 && FieldLens.config.enabled) {
            ci.setReturnValue((ci.getReturnValue() > 0.0F ? (Float)ci.getReturnValue() : 1.0F) * 0.75F);
        }
    }

    @Inject(
        method = {"getScale"},
        at = {@At("RETURN")},
        cancellable = true
    )
    private void bodycam$flash(CallbackInfoReturnable<Float> ci) {
        double s = ExperimentalAim.config.muzzleFlash;
        if (s > 0.0 && ExperimentalAim.config.muzzleFlashEnabled && FieldLens.config.enabled && !WeaponShaderPolicy.blocked()) {
            ci.setReturnValue((Float)ci.getReturnValue() * (float)(1.08 + 0.16 * Math.min(2.0, s)));
        }
    }
}
