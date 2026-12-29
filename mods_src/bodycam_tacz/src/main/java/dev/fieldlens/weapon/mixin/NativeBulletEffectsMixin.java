package dev.fieldlens.weapon.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import dev.fieldlens.weapon.WeaponParticles;
import net.minecraft.client.particle.Particle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
    targets = {"com.tacz.guns.client.particle.BulletHoleParticle"},
    remap = false
)
public abstract class NativeBulletEffectsMixin {
    @Shadow
    @Final
    private Direction direction;
    @Shadow
    @Final
    private BlockPos pos;
    @Unique
    private boolean bodycam$replace;

    @Inject(
        method = {"<init>"},
        at = {@At("RETURN")}
    )
    private void bodycam$impact(CallbackInfo ci, @Local(argsOnly = true,ordinal = 0) String ammo, @Local(argsOnly = true,ordinal = 1) String gun) {
        this.bodycam$replace = WeaponParticles.impact(((Particle)(Object)this).getPos(), this.direction, this.pos, ammo, gun);
        if (this.bodycam$replace) {
            ((Particle)(Object)this).remove();
        }
    }

    @Inject(
        method = {"render", "render"},
        at = {@At("HEAD")},
        cancellable = true,
        require = 1
    )
    private void bodycam$mark(CallbackInfo ci) {
        if (this.bodycam$replace) {
            ci.cancel();
        }
    }
}
