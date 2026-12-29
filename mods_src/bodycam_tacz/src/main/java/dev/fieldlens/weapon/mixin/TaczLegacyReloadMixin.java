package dev.fieldlens.weapon.mixin;

import dev.fieldlens.weapon.compat.TaczReloadState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
    targets = {"com.tacz.guns.client.gameplay.LocalPlayerReload"},
    remap = false
)
public class TaczLegacyReloadMixin {
    @Inject(
        method = {"doReload"},
        at = {@At("HEAD")}
    )
    private void bodycam$beginReload(CallbackInfo ci) {
        TaczReloadState.legacyBegin();
    }

    @Inject(
        method = {"cancelReload"},
        at = {@At("HEAD")}
    )
    private void bodycam$cancelReload(CallbackInfo ci) {
        TaczReloadState.legacyCancel();
    }
}
