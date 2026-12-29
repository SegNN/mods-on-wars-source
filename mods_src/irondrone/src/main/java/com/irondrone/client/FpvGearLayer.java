package com.irondrone.client;

import com.irondrone.IronDrone;
import com.irondrone.item.FpvControllerItem;
import com.irondrone.item.FpvGogglesItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

public class FpvGearLayer<T extends LivingEntity, M extends HumanoidModel<T>> extends RenderLayer<T, M> {
    static final ResourceLocation TEXTURE = IronDrone.id("textures/entity/drone_operator.png");
    private static final float OVER_HAT = 1.07F;
    private final ModelPart goggles;

    public FpvGearLayer(RenderLayerParent<T, M> parent, EntityModelSet models) {
        super(parent);
        ModelPart root = models.bakeLayer(DroneOperatorModel.LAYER);
        ModelPart head = root.getChild("head");
        ModelPart body = root.getChild("body");
        DroneOperatorGear.scale(head, body);
        this.goggles = head.getChild("goggles");
        this.goggles.xScale *= 1.07F;
        this.goggles.zScale *= 1.07F;
    }

    public void render(
        PoseStack pose,
        MultiBufferSource buffers,
        int light,
        T entity,
        float limbSwing,
        float limbSwingAmount,
        float partialTick,
        float ageInTicks,
        float netHeadYaw,
        float headPitch
    ) {
        boolean worn = FpvGogglesItem.worn(entity);
        boolean held = FpvControllerItem.held(entity);
        if ((worn || held) && !entity.isInvisible()) {
            VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
            if (worn) {
                pose.pushPose();
                ((HumanoidModel)this.getParentModel()).head.translateAndRotate(pose);
                this.goggles.render(pose, buffer, light, OverlayTexture.NO_OVERLAY);
                pose.popPose();
            }

            if (held) {
                FpvHold.between((HumanoidModel<?>)this.getParentModel(), entity, partialTick, pose, buffer, light);
            }
        }
    }
}
