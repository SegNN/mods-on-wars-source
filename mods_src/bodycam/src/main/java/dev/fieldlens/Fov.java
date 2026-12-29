package dev.fieldlens;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

public final class Fov {
    public static void apply(CallbackInfoReturnable<Double> cir, boolean worldProjection) {
        if (!ScopePassBridge.secondary()) {
            if (worldProjection) {
                FieldLens.RIG.opticalFov = (Double)cir.getReturnValue();
                if (FieldLens.active() && GunCompatibility.precisionView()) {
                    double nativeFov = (Double)cir.getReturnValue();
                    double hip = 1.0 - GunCompatibility.adsWeight();
                    if (nativeFov >= 35.0) {
                        nativeFov += Math.min(
                                115.0 - nativeFov, FieldLens.profile().fovBonus * FieldLens.settings().wideAngle * Math.min(1.0, nativeFov / 70.0)
                            )
                            * hip;
                    }

                    cir.setReturnValue(nativeFov);
                    FieldLens.RIG.opticalFov = nativeFov;
                } else if (FieldLens.active() && !Minecraft.getInstance().player.isScoping()) {
                    double value = (Double)cir.getReturnValue();
                    int base = (Integer)Minecraft.getInstance().options.fov().get();
                    if (value >= base * 0.72) {
                        value = base;
                    }

                    if (value >= 35.0) {
                        value = Math.max(
                            value, Math.min(115.0, value + FieldLens.profile().fovBonus * FieldLens.settings().wideAngle * Math.min(1.0, value / 70.0))
                        );
                    }

                    cir.setReturnValue(value);
                    FieldLens.RIG.opticalFov = value;
                }
            }
        }
    }
}
