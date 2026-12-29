package store.frontpolemc.farsight.mixin.embeddium;

import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import store.frontpolemc.farsight.ClientFarPlayers;

@Pseudo
@Mixin(targets = "me.jellysquid.mods.sodium.client.render.SodiumWorldRenderer", remap = false)
public abstract class SodiumWorldRendererMixin {
    @Inject(method = "isEntityVisible", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void fpfarsight$farPlayers(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (ClientFarPlayers.isFarRemotePlayer(entity)) {
            cir.setReturnValue(true);
        }
    }
}
