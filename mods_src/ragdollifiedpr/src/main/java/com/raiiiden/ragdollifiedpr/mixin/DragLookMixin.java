package com.raiiiden.ragdollifiedpr.mixin;

import com.raiiiden.ragdollifiedpr.client.ClientDownedState;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin({MouseHandler.class})
public final class DragLookMixin {
    private static final double DRAG_LOOK_MULTIPLIER = 0.45;

    @Redirect(
        method = {"turnPlayer"},
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"
        )
    )
    private void ragdollifiedpr$slowLookWhileDragging(LocalPlayer player, double yaw, double pitch) {
        double multiplier = ClientDownedState.localDraggingEntityId() >= 0 ? 0.45 : 1.0;
        player.turn(yaw * multiplier, pitch * multiplier);
    }
}
