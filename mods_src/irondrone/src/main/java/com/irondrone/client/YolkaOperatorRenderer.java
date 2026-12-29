package com.irondrone.client;

import com.irondrone.entity.YolkaOperatorEntity;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;

public class YolkaOperatorRenderer extends HumanoidMobRenderer<YolkaOperatorEntity, YolkaOperatorModel> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("irondrone", "textures/entity/yolka_operator.png");

    public YolkaOperatorRenderer(Context context) {
        super(context, new YolkaOperatorModel(context.bakeLayer(YolkaOperatorModel.LAYER)), 0.5F);
        this.addLayer(new YolkaHeldLayer(this));
    }

    public ResourceLocation getTextureLocation(YolkaOperatorEntity entity) {
        return TEXTURE;
    }
}
