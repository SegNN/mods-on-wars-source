package dev.fieldlens.weapon.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.fieldlens.FieldLens;
import dev.fieldlens.weapon.SelectionOutlineRenderType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({LevelRenderer.class})
public class SelectionOutlineMixin {
    @ModifyVariable(
        method = {"renderHitOutline"},
        at = @At("HEAD"),
        argsOnly = true
    )
    private VertexConsumer bodycam$colorOnly(VertexConsumer original) {
        return FieldLens.active() ? Minecraft.getInstance().renderBuffers().bufferSource().getBuffer(SelectionOutlineRenderType.TYPE) : original;
    }

    @Inject(
        method = {"renderHitOutline"},
        at = {@At("TAIL")}
    )
    private void bodycam$flush(
        PoseStack pose, VertexConsumer consumer, Entity entity, double x, double y, double z, BlockPos pos, BlockState state, CallbackInfo ci
    ) {
        if (FieldLens.active()) {
            Minecraft.getInstance().renderBuffers().bufferSource().endBatch(SelectionOutlineRenderType.TYPE);
        }
    }
}
