package store.frontpolemc.compat.mixin;

import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import store.frontpolemc.compat.DroneCameraHelper;

@Mixin(Entity.class)
public abstract class EntityTurnMixin {
    @Inject(method = "turn", at = @At("HEAD"), cancellable = true)
    private void fpcompat$keepOperatorFacing(double yRot, double xRot, CallbackInfo ci) {
        if (DroneCameraHelper.isViewingDrone(this)) {
            ci.cancel();
        }
    }
}
