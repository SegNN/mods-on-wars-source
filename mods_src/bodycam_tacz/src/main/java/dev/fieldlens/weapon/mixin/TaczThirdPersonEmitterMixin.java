package dev.fieldlens.weapon.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tacz.guns.client.model.BedrockGunModel;
import dev.fieldlens.weapon.TaczLaserIntegration;
import dev.fieldlens.weapon.WeaponRenderOwner;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
    targets = {"com.tacz.guns.client.model.BedrockGunModel"},
    remap = false
)
public class TaczThirdPersonEmitterMixin {
    @Inject(
        method = {"render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;Lnet/minecraft/client/renderer/RenderType;II)V"},
        at = {@At("HEAD")}
    )
    private void bodycam$mount(PoseStack pose, ItemStack item, ItemDisplayContext context, RenderType type, int light, int overlay, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        boolean hand = context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND || context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND;
        if (hand && mc.player != null && WeaponRenderOwner.current() == mc.player) {
            TaczLaserIntegration.captureThirdMount((BedrockGunModel)(Object)this, pose);
        }
    }
}
