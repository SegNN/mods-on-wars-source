package ru.liko.tacz_mechanics.mixin;

import com.mojang.logging.LogUtils;
import com.tacz.guns.entity.EntityKineticBullet;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.liko.tacz_mechanics.Config;
import ru.liko.tacz_mechanics.mixininterface.EntityKineticBulletImpactState;

@Mixin(
    value = {EntityKineticBullet.class},
    remap = false
)
public abstract class RicochetEntityKineticBulletMixin implements EntityKineticBulletImpactState {
    @Unique
    private static final Logger LOGGER = LogUtils.getLogger();
    @Unique
    private int taczMechanics$ricochetCount = 0;
    @Unique
    private Vec3 taczMechanics$pendingVelocity = null;
    @Unique
    private boolean taczMechanics$skipRicochet = false;
    @Shadow
    private boolean explosion;
    @Shadow
    private ResourceLocation ammoId;
    @Shadow
    private ResourceLocation gunId;
    @Shadow
    private ResourceLocation gunDisplayId;

    @Inject(
        method = {"tick"},
        at = {@At("HEAD")},
        remap = true
    )
    private void taczMechanics$tick$applyPendingVelocity(CallbackInfo ci) {
        if (this.taczMechanics$pendingVelocity != null) {
            EntityKineticBullet bullet = (EntityKineticBullet)(Object)this;
            bullet.setDeltaMovement(this.taczMechanics$pendingVelocity);
            this.taczMechanics$pendingVelocity = null;
        }
    }

    @Inject(
        method = {"onHitBlock"},
        at = {@At("HEAD")},
        cancellable = true,
        remap = false
    )
    private void taczMechanics$onHitBlockRicochet(BlockHitResult result, Vec3 startVec, Vec3 endVec, CallbackInfo ci) {
    }

    @Unique
    private void taczMechanics$debug(String format, Object... args) {
        if (Config.debug || Config.Ricochet.debug) {
            LOGGER.debug("[Ricochet] " + format, args);
        }
    }

    @Override
    public void taczMechanics$setSkipRicochet(boolean skip) {
        this.taczMechanics$skipRicochet = skip;
    }

    @Override
    public boolean taczMechanics$consumeSkipRicochet() {
        if (!this.taczMechanics$skipRicochet) {
            return false;
        } else {
            this.taczMechanics$skipRicochet = false;
            return true;
        }
    }
}
