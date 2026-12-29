package dev.fieldlens.mixin;

import dev.fieldlens.CameraSignal;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({LocalPlayer.class})
public abstract class RespawnSignalMixin {
    @Inject(
        method = {"respawn"},
        at = {@At("HEAD")}
    )
    private void fieldlens$reconnect(CallbackInfo ci) {
        CameraSignal.requestRespawn();
    }
}
