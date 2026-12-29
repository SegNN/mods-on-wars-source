package dev.fieldlens.weapon.mixin;

import dev.fieldlens.weapon.ExperimentalAim;
import dev.fieldlens.weapon.TaczLookInput;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({MouseHandler.class})
public class TrueCamMouseMixin {
    @Unique
    private double bodycam$yaw;
    @Unique
    private double bodycam$pitch;
    @Unique
    private boolean bodycam$observe;

    @Inject(
        method = {"turnPlayer"},
        at = {@At("HEAD")}
    )
    private void start(CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        this.bodycam$observe = mc.player != null && mc.screen == null && mc.isWindowActive() && ExperimentalAim.mountEnabled();
        if (this.bodycam$observe) {
            this.bodycam$yaw = mc.player.getYRot();
            this.bodycam$pitch = mc.player.getXRot();
        }
    }

    @Inject(
        method = {"turnPlayer"},
        at = {@At("RETURN")}
    )
    private void finish(CallbackInfo ci) {
        LocalPlayer p = Minecraft.getInstance().player;
        if (this.bodycam$observe && p != null) {
            TaczLookInput.record(this.bodycam$yaw, this.bodycam$pitch, p.getYRot(), p.getXRot());
        }
    }
}
