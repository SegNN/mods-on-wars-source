package com.irondrone.client;

import com.irondrone.entity.ManpadsGunnerEntity;
import com.irondrone.entity.ManpadsGunnerPose;
import com.irondrone.item.ManpadsItem;
import com.irondrone.registry.ModItems;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

public class ManpadsGunnerLayer extends RenderLayer<ManpadsGunnerEntity, ManpadsGunnerModel> {
    private ItemStack igla;
    private ItemStack stinger;

    public ManpadsGunnerLayer(RenderLayerParent<ManpadsGunnerEntity, ManpadsGunnerModel> parent) {
        super(parent);
    }

    public void render(
        PoseStack pose,
        MultiBufferSource buffers,
        int light,
        ManpadsGunnerEntity entity,
        float limbSwing,
        float limbSwingAmount,
        float partialTick,
        float ageInTicks,
        float netHeadYaw,
        float headPitch
    ) {
        ManpadsGunnerModel model = (ManpadsGunnerModel)this.getParentModel();
        ManpadsGunnerPose.Kit kit = model.kit;
        if (kit != null) {
            if (this.igla == null) {
                this.igla = new ItemStack((ItemLike)ModItems.IGLA.get());
                this.stinger = new ItemStack((ItemLike)ModItems.STINGER.get());
            }

            boolean st = entity.kind == ManpadsItem.Kind.STINGER;
            float s = 0.6F;
            float[] grip = kit.grip();
            pose.pushPose();
            pose.translate(model.grip.x / 16.0F, model.grip.y / 16.0F, model.grip.z / 16.0F);
            pose.mulPose(model.turn);
            pose.mulPose(Axis.ZP.rotation((float) Math.PI));
            pose.scale(s, s, s);
            pose.translate(-grip[0] / 16.0F, -grip[1] / 16.0F, -grip[2] / 16.0F);
            pose.translate(-0.5, -0.51, -0.5);
            ManpadsClient.renderer(entity.kind)
                .renderByItem(st ? this.stinger : this.igla, ItemDisplayContext.NONE, pose, buffers, light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
    }
}
