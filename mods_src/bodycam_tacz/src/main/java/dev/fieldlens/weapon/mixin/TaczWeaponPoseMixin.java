package dev.fieldlens.weapon.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.tacz.guns.client.model.BedrockGunModel;
import dev.fieldlens.weapon.TaczMuzzleAlignment;
import dev.fieldlens.weapon.TaczRenderContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
    targets = {"com.tacz.guns.client.renderer.item.GunItemRendererWrapper"},
    remap = false
)
public class TaczWeaponPoseMixin {
    @Inject(
        method = {"lambda$renderFirstPerson$5"},
        at = {@At("HEAD")}
    )
    private void bodycam$beginItemRender(CallbackInfo ci, @Local(argsOnly = true) ItemStack item) {
        TaczRenderContext.push(item);
    }

    @Inject(
        method = {"lambda$renderFirstPerson$5"},
        at = {@At("RETURN")}
    )
    private void bodycam$endItemRender(CallbackInfo ci) {
        TaczRenderContext.pop();
    }

    @Inject(
        method = {"lambda$renderFirstPerson$5"},
        at = {@At(
            value = "INVOKE",
            target = "Lcom/tacz/guns/client/event/FirstPersonRenderGunEvent;applyFirstPersonGunTransform(Lnet/minecraft/client/player/LocalPlayer;Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/tacz/guns/client/model/BedrockGunModel;F)V",
            shift = Shift.AFTER
        )}
    )
    private void bodycam$align(CallbackInfo ci, @Local(argsOnly = true) ItemStack item, @Local(argsOnly = true) PoseStack pose, @Local BedrockGunModel model) {
        TaczMuzzleAlignment.align(pose, model, item);
    }
}
