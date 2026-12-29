package dev.fieldlens.weapon.mixin;

import com.tacz.guns.entity.EntityKineticBullet;
import dev.fieldlens.weapon.WaterProjectile;
import dev.fieldlens.weapon.WeaponWaterEffects;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
    value = {EntityKineticBullet.class},
    remap = false
)
public abstract class BulletWaterEffectsMixin implements WaterProjectile {
    @Unique
    private Vec3 bodycam$before;
    @Unique
    private final WeaponWaterEffects.State bodycam$water = new WeaponWaterEffects.State();

    @Override
    public WeaponWaterEffects.State bodycam$waterState() {
        return this.bodycam$water;
    }

    @Inject(
        method = {"tick", "tick"},
        at = {@At("HEAD")}
    )
    private void bodycam$start(CallbackInfo ci) {
        EntityKineticBullet bullet = (EntityKineticBullet)(Object)this;
        if (bullet.level().isClientSide && WeaponWaterEffects.enabled()) {
            this.bodycam$before = bullet.position();
        }
    }

    @Inject(
        method = {"tick", "tick"},
        at = {@At("TAIL")}
    )
    private void bodycam$end(CallbackInfo ci) {
        EntityKineticBullet bullet = (EntityKineticBullet)(Object)this;
        if (this.bodycam$before != null) {
            WeaponWaterEffects.segment(this.bodycam$before, bullet.position(), this.bodycam$water);
        }

        this.bodycam$before = null;
    }
}
