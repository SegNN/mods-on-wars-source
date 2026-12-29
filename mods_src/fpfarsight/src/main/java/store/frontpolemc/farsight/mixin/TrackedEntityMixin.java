package store.frontpolemc.farsight.mixin;

import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import store.frontpolemc.farsight.ServerFarSight;

@Mixin(targets = "net.minecraft.server.level.ChunkMap$TrackedEntity")
public abstract class TrackedEntityMixin {
    @Shadow
    @Final
    Entity entity;

    @Redirect(
        method = "updatePlayer",
        at = @At(value = "INVOKE", target = "Ljava/lang/Math;min(II)I")
    )
    private int fpfarsight$range(int a, int b) {
        return Math.min(a, ServerFarSight.getTrackingRange(this.entity, b));
    }
}
