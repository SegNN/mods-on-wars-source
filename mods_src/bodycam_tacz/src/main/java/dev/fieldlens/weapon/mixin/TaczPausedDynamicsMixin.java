package dev.fieldlens.weapon.mixin;

import dev.fieldlens.FieldLens;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(
    targets = {"com.tacz.guns.util.math.SecondOrderDynamics"},
    remap = false
)
public class TaczPausedDynamicsMixin {
    @Unique
    private float bodycam$last;
    @Unique
    private boolean bodycam$ready;

    @Inject(
        method = {"get"},
        at = {@At("RETURN")},
        cancellable = true
    )
    private void bodycam$paused(CallbackInfoReturnable<Float> result) {
        if (this.bodycam$ready && Minecraft.getInstance().isPaused() && FieldLens.active()) {
            result.setReturnValue(this.bodycam$last);
        } else {
            this.bodycam$last = (Float)result.getReturnValue();
            this.bodycam$ready = true;
        }
    }
}
