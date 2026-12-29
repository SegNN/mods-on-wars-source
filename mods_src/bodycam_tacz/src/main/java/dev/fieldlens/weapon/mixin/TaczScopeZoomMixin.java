package dev.fieldlens.weapon.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tacz.guns.api.client.gameplay.IClientPlayerGunOperator;
import dev.fieldlens.weapon.GunPresentation;
import dev.fieldlens.weapon.ScopeOnlyZoom;
import net.minecraftforge.client.event.ViewportEvent.ComputeFov;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
    targets = {"com.tacz.guns.client.event.CameraSetupEvent"},
    remap = false
)
public class TaczScopeZoomMixin {
    @WrapOperation(
        method = {"getFovProgress", "applyScopeMagnification", "applyGunModelFovModifying"},
        at = {@At(
            value = "INVOKE",
            target = "Lcom/tacz/guns/api/client/gameplay/IClientPlayerGunOperator;getClientAimingProgress(F)F"
        )},
        require = 0
    )
    private static float bodycam$exitFov(IClientPlayerGunOperator player, float partial, Operation<Float> original) {
        return GunPresentation.renderAds((Float)original.call(new Object[]{player, partial}));
    }

    @Inject(
        method = {"applyScopeMagnification"},
        at = {@At("HEAD")},
        cancellable = true
    )
    private static void bodycam$localZoom(ComputeFov event, CallbackInfo ci) {
        if (ScopeOnlyZoom.ownsWorld(event.usedConfiguredFov(), (float)event.getPartialTick(), event.getFOV())) {
            ci.cancel();
        }
    }

    @Inject(
        method = {"applyGunModelFovModifying"},
        at = {@At("HEAD")},
        cancellable = true
    )
    private static void bodycam$pausedHand(ComputeFov event, CallbackInfo ci) {
        if (ScopeOnlyZoom.freezeHand(event)) {
            ci.cancel();
        }
    }

    @Inject(
        method = {"applyGunModelFovModifying"},
        at = {@At("RETURN")}
    )
    private static void bodycam$handFov(ComputeFov event, CallbackInfo ci) {
        ScopeOnlyZoom.rememberHand(event);
    }
}
