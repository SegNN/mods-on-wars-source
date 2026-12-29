package com.irondrone.client;

import com.irondrone.IronDrone;
import com.irondrone.item.ManpadsItem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

public class YolkaPlayerLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    static final ResourceLocation TEXTURE = IronDrone.id("textures/entity/yolka_operator.png");
    private final ModelPart launcher;

    public YolkaPlayerLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, EntityModelSet models) {
        super(parent);
        ModelPart body = models.bakeLayer(YolkaOperatorModel.LAYER).getChild("body");
        YolkaOperatorGear.scale(body);
        this.launcher = body.getChild("launcher");
    }

    public static boolean held(LivingEntity entity) {
        return entity.getMainHandItem().getItem() instanceof ManpadsItem item && item.kind == ManpadsItem.Kind.YOLKA;
    }

    public static void arms(HumanoidModel<?> model, LivingEntity entity, float ageInTicks) {
        float pt = ageInTicks - entity.tickCount;
        YolkaOperatorModel.arms(model.rightArm, model.leftArm, ManpadsClient.raised(entity, pt), ManpadsClient.kicked(entity, pt));
        if (model.crouching) {
            model.rightArm.xRot += 0.4F;
            model.leftArm.xRot += 0.4F;
        }
    }

    public void render(
        PoseStack pose,
        MultiBufferSource buffers,
        int light,
        AbstractClientPlayer player,
        float limbSwing,
        float limbSwingAmount,
        float partialTick,
        float ageInTicks,
        float netHeadYaw,
        float headPitch
    ) {
        if (held(player) && !player.isInvisible()) {
            ModelPart body = ((PlayerModel)this.getParentModel()).body;
            YolkaOperatorModel.hold(this.launcher, ManpadsClient.raised(player, partialTick), ManpadsClient.kicked(player, partialTick));
            pose.pushPose();
            body.translateAndRotate(pose);
            this.launcher.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
            if (ManpadsClient.yolkaLoaded(player)) {
                YolkaHeldLayer.drone(pose, buffers, light, body, this.launcher, player.getMainHandItem());
            }
        }
    }
}
