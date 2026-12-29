package com.raiiiden.ragdollifiedpr.mixin;

import com.raiiiden.ragdollifiedpr.client.ClientDownedState;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.KeyboardInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({KeyboardInput.class})
public abstract class DownedInputMixin {
    @Inject(
        method = {"tick"},
        at = {@At("TAIL")}
    )
    private void ragdollifiedpr$freezeWhileDowned(boolean isSneaking, float sneakingSpeedMultiplier, CallbackInfo ci) {
        if (ClientDownedState.localDownedEntityId() >= 0) {
            Input input = (Input)(Object)this;
            input.up = false;
            input.down = false;
            input.left = false;
            input.right = false;
            input.jumping = false;
            input.shiftKeyDown = false;
            input.forwardImpulse = 0.0F;
            input.leftImpulse = 0.0F;
        }
    }
}
