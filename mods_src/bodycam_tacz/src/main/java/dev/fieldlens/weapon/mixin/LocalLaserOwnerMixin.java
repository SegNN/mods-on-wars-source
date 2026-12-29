package dev.fieldlens.weapon.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.fieldlens.weapon.WeaponRenderOwner;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;

@Mixin({ItemRenderer.class})
public abstract class LocalLaserOwnerMixin {
    @WrapMethod(
        method = {"renderStatic(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;ZLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/world/level/Level;III)V"}
    )
    private void bodycam$owner(
        LivingEntity entity,
        ItemStack item,
        ItemDisplayContext context,
        boolean left,
        PoseStack pose,
        MultiBufferSource buffers,
        Level level,
        int light,
        int overlay,
        int seed,
        Operation<Void> original
    ) {
        Object previous = WeaponRenderOwner.swap(entity);

        try {
            original.call(new Object[]{entity, item, context, left, pose, buffers, level, light, overlay, seed});
        } finally {
            WeaponRenderOwner.swap(previous);
        }
    }
}
