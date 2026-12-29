package com.irondrone.mixin;

import com.irondrone.entity.BlastPressure;
import com.irondrone.entity.BlastRays;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.Explosion.BlockInteraction;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({Explosion.class})
public abstract class ExplosionRaysMixin {
    @Shadow
    @Final
    private Level level;
    @Shadow
    @Final
    private double x;
    @Shadow
    @Final
    private double y;
    @Shadow
    @Final
    private double z;
    @Shadow
    @Final
    private float radius;
    @Shadow
    @Final
    private boolean fire;
    @Shadow
    @Final
    private ExplosionDamageCalculator damageCalculator;
    @Shadow
    @Final
    private ObjectArrayList<BlockPos> toBlow;
    @Unique
    private byte irondrone$rays;

    @Shadow
    public abstract boolean interactsWithBlocks();

    @Shadow
    public abstract BlockInteraction getBlockInteraction();

    @Redirect(
        method = {"explode"},
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/util/RandomSource;nextFloat()F"
        ),
        require = 0
    )
    private float irondrone$ray(RandomSource random) {
        if (this.irondrone$rays == 0) {
            if (this.level instanceof ServerLevel server && this.damageCalculator instanceof BlastPressure) {
                this.irondrone$rays = 1;
                if (this.interactsWithBlocks()) {
                    BlastRays.cast((Explosion)(Object)this, server, this.x, this.y, this.z, this.radius, this.fire, this.damageCalculator, this.toBlow);
                }
            } else {
                this.irondrone$rays = 2;
            }
        }

        return this.irondrone$rays == 1 ? -2.0F : random.nextFloat();
    }

    @Inject(
        method = {"finalizeExplosion"},
        at = {@At("HEAD")},
        require = 0
    )
    private void irondrone$blowOut(boolean spawnParticles, CallbackInfo ci) {
        if (this.level instanceof ServerLevel server
            && this.damageCalculator instanceof BlastPressure
            && this.interactsWithBlocks()
            && this.getBlockInteraction() != BlockInteraction.TRIGGER_BLOCK
            && !this.toBlow.isEmpty()) {
            BlastRays.blowOut(server, (Explosion)(Object)this, this.toBlow);
        }
    }
}
