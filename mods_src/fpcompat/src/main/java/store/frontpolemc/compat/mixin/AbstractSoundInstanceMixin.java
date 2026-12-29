package store.frontpolemc.compat.mixin;

import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import net.minecraft.client.resources.sounds.Sound;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractSoundInstance.class)
public abstract class AbstractSoundInstanceMixin {
    @Shadow
    protected Sound sound;
    @Shadow
    protected float volume;
    @Shadow
    protected float pitch;

    @Inject(method = "getVolume", at = @At("HEAD"), cancellable = true)
    private void fpcompat$volumeWithoutSound(CallbackInfoReturnable<Float> cir) {
        if (this.sound == null) {
            cir.setReturnValue(this.volume);
        }
    }

    @Inject(method = "getPitch", at = @At("HEAD"), cancellable = true)
    private void fpcompat$pitchWithoutSound(CallbackInfoReturnable<Float> cir) {
        if (this.sound == null) {
            cir.setReturnValue(this.pitch);
        }
    }
}
