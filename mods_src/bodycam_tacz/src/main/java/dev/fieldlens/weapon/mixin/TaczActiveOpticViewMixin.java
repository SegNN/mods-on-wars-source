package dev.fieldlens.weapon.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tacz.guns.api.DefaultAssets;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.attachment.AttachmentType;
import com.tacz.guns.client.model.BedrockAttachmentModel;
import com.tacz.guns.client.model.BedrockGunModel;
import dev.fieldlens.ScopePassBridge;
import dev.fieldlens.weapon.OpticFrameIdentity;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
    targets = {"com.tacz.guns.client.event.FirstPersonRenderGunEvent"},
    remap = false
)
public abstract class TaczActiveOpticViewMixin {
    @Shadow
    private static int currentViewIndex;

    @Inject(
        method = {"applyFirstPersonGunTransform"},
        at = {@At("RETURN")},
        remap = false
    )
    private static void bodycam$activeOpticView(LocalPlayer player, ItemStack stack, PoseStack pose, BedrockGunModel model, float partialTick, CallbackInfo ci) {
        if (!ScopePassBridge.secondary()) {
            OpticFrameIdentity.remember(player, stack);
            ScopePassBridge.preferredOcular(currentViewIndex);
            IGun gun = IGun.getIGunOrNull(stack);
            if (gun != null) {
                ResourceLocation optic = gun.getAttachmentId(stack, AttachmentType.SCOPE);
                if (DefaultAssets.isEmptyAttachmentId(optic)) {
                    optic = gun.getBuiltInAttachmentId(stack, AttachmentType.SCOPE);
                }

                BedrockAttachmentModel attachmentModel = TimelessAPI.getClientAttachmentVariantIndex(gun.getAttachment(stack, AttachmentType.SCOPE))
                    .map(index -> index.getAttachmentModel())
                    .orElse(null);
                if (attachmentModel == null && optic != null && !DefaultAssets.isEmptyAttachmentId(optic)) {
                    attachmentModel = TimelessAPI.getClientAttachmentIndex(optic).map(index -> index.getAttachmentModel()).orElse(null);
                }

                ScopePassBridge.standaloneSight(attachmentModel != null && attachmentModel.isSight() && !attachmentModel.isScope());
                boolean reap = optic != null && "tacz".equals(optic.getNamespace()) && "scope_reap_ir".equals(optic.getPath());
                boolean vudu = optic != null && "tacz".equals(optic.getNamespace()) && "scope_vudu".equals(optic.getPath());
                ScopePassBridge.apertureTrim(vudu ? 0.9458955F : 1.0F);
                ScopePassBridge.closedRimExtension(reap);
                if (reap) {
                    ScopePassBridge.apertureScale(0.94F);
                }
            }
        }
    }
}
