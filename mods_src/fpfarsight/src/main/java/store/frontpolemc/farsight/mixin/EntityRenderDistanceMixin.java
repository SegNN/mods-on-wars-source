package store.frontpolemc.farsight.mixin;

import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import store.frontpolemc.farsight.ClientFarPlayers;

@Mixin(Entity.class)
public abstract class EntityRenderDistanceMixin {
    @Inject(method = "shouldRenderAtSqrDistance", at = @At("HEAD"), cancellable = true)
    private void fpfarsight$farPlayers(double distanceSqr, CallbackInfoReturnable<Boolean> cir) {
        double farSqr = ClientFarPlayers.farRenderDistanceSqr((Entity)(Object)this);
        if (farSqr > 0.0 && distanceSqr < farSqr) {
            cir.setReturnValue(true);
        }
    }
}
