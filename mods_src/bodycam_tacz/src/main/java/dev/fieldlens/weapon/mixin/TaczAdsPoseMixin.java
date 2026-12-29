package dev.fieldlens.weapon.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tacz.guns.api.client.gameplay.IClientPlayerGunOperator;
import dev.fieldlens.weapon.GunPresentation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(
    targets = {"com.tacz.guns.client.event.FirstPersonRenderGunEvent"},
    remap = false
)
public abstract class TaczAdsPoseMixin {
    @WrapOperation(
        method = {"applyFirstPersonGunTransform"},
        at = {@At(
            value = "INVOKE",
            target = "Lcom/tacz/guns/api/client/gameplay/IClientPlayerGunOperator;getClientAimingProgress(F)F"
        )},
        require = 0
    )
    private static float bodycam$exitPose(IClientPlayerGunOperator player, float partial, Operation<Float> original) {
        return GunPresentation.renderAds((Float)original.call(new Object[]{player, partial}));
    }
}
