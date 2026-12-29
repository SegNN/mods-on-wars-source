package dev.fieldlens.mixin;

import dev.fieldlens.FieldLens;
import dev.fieldlens.LensRenderer;
import dev.fieldlens.ScopePassBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(
    targets = {"com.raiiiden.taczso.PipScopeRenderer"},
    remap = false
)
public abstract class ExternalScopePassMixin {
    @Unique
    private static float bodycam$pullback;
    @Unique
    private static long bodycam$pullbackTime;
    @Unique
    private static long bodycam$pullbackGeneration = -1L;

    @Inject(
        method = {"gunPullback"},
        at = {@At("RETURN")},
        cancellable = true,
        require = 0,
        remap = false
    )
    private static void bodycam$blendWeaponReturn(CallbackInfoReturnable<Float> result) {
        if (!ScopePassBridge.secondary()) {
            if (!FieldLens.active()) {
                bodycam$pullbackTime = 0L;
            } else {
                float target = result.getReturnValueF();
                if (Float.isFinite(target)) {
                    long now = System.nanoTime();
                    long generation = FieldLens.RIG.generation;
                    double dt = (now - bodycam$pullbackTime) * 1.0E-9;
                    if (bodycam$pullbackTime == 0L || dt > 0.4 || bodycam$pullbackGeneration != generation || !ScopePassBridge.canReuseInlineProjection()) {
                        bodycam$pullback = target;
                    } else if (target < bodycam$pullback) {
                        bodycam$pullback = bodycam$pullback + (target - bodycam$pullback) * (float)(-Math.expm1(-Math.min(0.05, Math.max(0.0, dt)) / 0.045));
                        if (bodycam$pullback - target < 5.0E-4F) {
                            bodycam$pullback = target;
                        }
                    } else {
                        bodycam$pullback = target;
                    }

                    bodycam$pullbackGeneration = generation;
                    bodycam$pullbackTime = now;
                    if (bodycam$pullback != target) {
                        result.setReturnValue(bodycam$pullback);
                    }
                }
            }
        }
    }

    @Inject(
        method = {"useInlinePass"},
        at = {@At("HEAD")},
        cancellable = true,
        require = 0,
        remap = false
    )
    private static void bodycam$skipClosedProjection(CallbackInfoReturnable<Boolean> result) {
        if (FieldLens.active() && !ScopePassBridge.secondary() && (!ScopePassBridge.magnifiedPassAllowed() || !ScopePassBridge.canReuseInlineProjection())) {
            result.setReturnValue(false);
        }
    }

    @Inject(
        method = {"renderZoomedView"},
        at = {@At("HEAD")},
        cancellable = true,
        remap = false
    )
    private static void bodycam$cleanScope(int reference, CallbackInfo ci) {
        if (FieldLens.active() && !ScopePassBridge.secondary() && !ScopePassBridge.magnifiedPassAllowed()) {
            ci.cancel();
        } else {
            LensRenderer.captureExternalScope(reference);
        }
    }
}
