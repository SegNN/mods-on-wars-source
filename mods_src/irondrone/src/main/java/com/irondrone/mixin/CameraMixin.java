package com.irondrone.mixin;

import com.irondrone.client.Boarding;
import com.irondrone.client.HowitzerSight;
import com.irondrone.client.JetClient;
import com.irondrone.client.M2Scope;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({Camera.class})
public abstract class CameraMixin {
    @Shadow
    public abstract Vec3 getPosition();

    @Shadow
    protected abstract void setPosition(Vec3 var1);

    @Inject(
        method = {"setup"},
        at = {@At("TAIL")}
    )
    private void irondrone$glide(BlockGetter level, Entity entity, boolean detached, boolean thirdPersonReverse, float partialTick, CallbackInfo ci) {
        Vec3 placed = this.getPosition();
        Vec3 at = Boarding.camera(JetClient.chase(HowitzerSight.eye(M2Scope.eye(placed, partialTick), partialTick), partialTick));
        if (at != placed) {
            this.setPosition(at);
        }
    }
}
