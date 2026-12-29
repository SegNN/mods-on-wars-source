package com.example.remotec4.client.renderer;

import com.example.remotec4.client.model.NokiaItemModel;
import com.example.remotec4.item.NokiaDetonatorItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoItemRenderer;

public class NokiaItemRenderer extends GeoItemRenderer<NokiaDetonatorItem> {
    public NokiaItemRenderer() {
        super(new NokiaItemModel());
    }

    public void renderChildBones(
        PoseStack poseStack,
        NokiaDetonatorItem animatable,
        GeoBone bone,
        RenderType renderType,
        MultiBufferSource bufferSource,
        VertexConsumer buffer,
        boolean isReRender,
        float partialTick,
        int packedLight,
        int packedOverlay,
        float red,
        float green,
        float blue,
        float alpha
    ) {
        boolean firstPerson = this.renderPerspective == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND
            || this.renderPerspective == ItemDisplayContext.FIRST_PERSON_LEFT_HAND;
        LocalPlayer player = Minecraft.getInstance().player;
        if (firstPerson && player != null && "root".equals(bone.getName()) && !bone.isHidingChildren()) {
            GeoBone playerArm = null;

            for (GeoBone child : bone.getChildBones()) {
                if ("right_arm".equals(child.getName())) {
                    playerArm = child;
                    break;
                }
            }

            if (playerArm != null) {
                RenderType skinRenderType = RenderType.entityCutoutNoCull(player.getSkinTextureLocation());
                this.renderRecursively(
                    poseStack,
                    animatable,
                    playerArm,
                    skinRenderType,
                    bufferSource,
                    bufferSource.getBuffer(skinRenderType),
                    isReRender,
                    partialTick,
                    packedLight,
                    packedOverlay,
                    red,
                    green,
                    blue,
                    alpha
                );

                for (GeoBone childx : bone.getChildBones()) {
                    if (childx != playerArm) {
                        this.renderRecursively(
                            poseStack,
                            animatable,
                            childx,
                            renderType,
                            bufferSource,
                            bufferSource.getBuffer(renderType),
                            isReRender,
                            partialTick,
                            packedLight,
                            packedOverlay,
                            red,
                            green,
                            blue,
                            alpha
                        );
                    }
                }

                return;
            }
        }

        super.renderChildBones(
            poseStack, animatable, bone, renderType, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, red, green, blue, alpha
        );
    }

    public void renderRecursively(
        PoseStack poseStack,
        NokiaDetonatorItem animatable,
        GeoBone bone,
        RenderType renderType,
        MultiBufferSource bufferSource,
        VertexConsumer buffer,
        boolean isReRender,
        float partialTick,
        int packedLight,
        int packedOverlay,
        float red,
        float green,
        float blue,
        float alpha
    ) {
        boolean firstPerson = this.renderPerspective == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND
            || this.renderPerspective == ItemDisplayContext.FIRST_PERSON_LEFT_HAND;
        LocalPlayer player = Minecraft.getInstance().player;
        if (firstPerson && player != null && "right_arm".equals(bone.getName())) {
            bone.setScaleX("slim".equals(player.getModelName()) ? 0.75F : 1.0F);
            ResourceLocation skin = player.getSkinTextureLocation();
            RenderType skinRenderType = RenderType.entityCutoutNoCull(skin);
            VertexConsumer skinBuffer = bufferSource.getBuffer(skinRenderType);
            super.renderRecursively(
                poseStack,
                animatable,
                bone,
                skinRenderType,
                bufferSource,
                skinBuffer,
                isReRender,
                partialTick,
                packedLight,
                packedOverlay,
                red,
                green,
                blue,
                alpha
            );
        } else {
            super.renderRecursively(
                poseStack, animatable, bone, renderType, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, red, green, blue, alpha
            );
        }
    }
}
