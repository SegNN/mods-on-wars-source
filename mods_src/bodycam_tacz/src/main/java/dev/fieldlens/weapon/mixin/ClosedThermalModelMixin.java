package dev.fieldlens.weapon.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.tacz.guns.api.item.IAttachment;
import dev.fieldlens.FieldLens;
import dev.fieldlens.ScopePassBridge;
import dev.fieldlens.weapon.ClosedThermalRender;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

@Pseudo
@Mixin(
    targets = {"com.tacz.guns.client.model.BedrockAttachmentModel"},
    remap = false
)
public abstract class ClosedThermalModelMixin {
    @WrapMethod(
        method = {"render(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/item/ItemDisplayContext;Lnet/minecraft/client/renderer/RenderType;IIFLnet/minecraft/client/renderer/MultiBufferSource;)V"},
        require = 0
    )
    private void bodycam$closedThermal(
        ItemStack attachment,
        ItemStack gun,
        PoseStack pose,
        ItemDisplayContext display,
        RenderType type,
        int light,
        int overlay,
        float alpha,
        MultiBufferSource buffers,
        Operation<Void> original
    ) {
        boolean hand = display == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND || display == ItemDisplayContext.FIRST_PERSON_LEFT_HAND;
        boolean thermal = false;
        if (hand && FieldLens.active() && ScopePassBridge.installed() && !ScopePassBridge.secondary() && !ScopePassBridge.magnifiedPassAllowed()) {
            IAttachment item = attachment == null ? null : IAttachment.getIAttachmentOrNull(attachment);
            ResourceLocation id = item == null ? null : item.getAttachmentId(attachment);
            thermal = id != null && "tacz".equals(id.getNamespace()) && "scope_reap_ir".equals(id.getPath());
        }

        boolean prior = ClosedThermalRender.active;

        try {
            ClosedThermalRender.active = thermal;
            original.call(new Object[]{attachment, gun, pose, display, type, light, overlay, alpha, buffers});
        } finally {
            ClosedThermalRender.active = prior;
        }
    }
}
