package com.irondrone.client;

import com.irondrone.IronDrone;
import com.irondrone.entity.ContainerEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.util.Color;

public class ContainerRenderer extends GeoEntityRenderer<ContainerEntity> {
    private static final ResourceLocation TEXTURE = IronDrone.id("textures/entity/container_camo.png");

    public ContainerRenderer(Context context) {
        super(context, new DefaultedEntityGeoModel<ContainerEntity>(IronDrone.id("container_camo")) {
            public void setCustomAnimations(ContainerEntity entity, long instanceId, AnimationState<ContainerEntity> state) {
                super.setCustomAnimations(entity, instanceId, state);
                NetCloth.pose(this, entity);
            }
        });
        this.shadowRadius = 0.0F;
    }

    protected void applyRotations(ContainerEntity entity, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTick, float nativeScale) {
        poseStack.mulPose(Axis.YP.rotationDegrees(90.0F - entity.getYRot()));
    }

    public RenderType getRenderType(ContainerEntity animatable, ResourceLocation texture, @Nullable MultiBufferSource bufferSource, float partialTick) {
        return BuildingGhost.drawing() ? RenderType.entityTranslucent(texture) : super.getRenderType(animatable, texture, bufferSource, partialTick);
    }

    public Color getRenderColor(ContainerEntity animatable, float partialTick, int packedLight) {
        return BuildingGhost.drawing() ? BuildingGhost.tint() : super.getRenderColor(animatable, partialTick, packedLight);
    }

    public void actuallyRender(
        PoseStack poseStack,
        ContainerEntity animatable,
        BakedGeoModel model,
        RenderType renderType,
        MultiBufferSource bufferSource,
        VertexConsumer buffer,
        boolean isReRender,
        float partialTick,
        int packedLight,
        int packedOverlay,
        int colour
    ) {
        super.actuallyRender(poseStack, animatable, model, renderType, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, colour);
        BakedModels.flush();
    }

    public void renderCubesOfBone(PoseStack poseStack, GeoBone bone, VertexConsumer buffer, int packedLight, int packedOverlay, int colour) {
        if (BuildingGhost.drawing() || !NetCloth.draw(this, bone, poseStack, buffer, packedLight, packedOverlay, colour)) {
            if (BakedModels.available() && !BuildingGhost.drawing()) {
                BakedModels.drawBone(this, "container_camo", bone, poseStack, TEXTURE, packedLight);
            } else {
                super.renderCubesOfBone(poseStack, bone, buffer, packedLight, packedOverlay, colour);
            }
        }
    }
}
