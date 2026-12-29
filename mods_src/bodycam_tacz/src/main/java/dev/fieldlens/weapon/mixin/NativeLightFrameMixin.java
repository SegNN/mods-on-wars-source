package dev.fieldlens.weapon.mixin;

import dev.fieldlens.weapon.NativeShaderLight;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({Minecraft.class})
public abstract class NativeLightFrameMixin {
    @Inject(
        method = {"runTick"},
        at = {@At("HEAD")}
    )
    private void bodycam$frame(CallbackInfo ci) {
        NativeShaderLight.beginFrame();
    }
}
