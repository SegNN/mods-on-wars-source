package dev.fieldlens.weapon.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.blaze3d.vertex.PoseStack;
import com.tacz.guns.client.model.BedrockAmmoModel;
import dev.fieldlens.FieldLens;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.item.ItemDisplayContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(
    targets = {"com.tacz.guns.client.model.functional.ShellRender"},
    remap = false
)
public abstract class TaczShellCullMixin {
    @WrapWithCondition(
        method = {"renderSingleShell"},
        at = {@At(
            value = "INVOKE",
            target = "Lcom/tacz/guns/client/model/BedrockAmmoModel;render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/item/ItemDisplayContext;Lnet/minecraft/client/renderer/RenderType;IILnet/minecraft/client/renderer/MultiBufferSource;)V"
        )},
        require = 0,
        remap = false
    )
    private boolean bodycam$visibleShell(
        BedrockAmmoModel model, PoseStack pose, ItemDisplayContext display, RenderType type, int light, int overlay, MultiBufferSource buffers
    ) {
        return FieldLens.active() && (display == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND || display == ItemDisplayContext.FIRST_PERSON_LEFT_HAND)
            ? pose.last().pose().m32() < 0.15F
            : true;
    }
}
