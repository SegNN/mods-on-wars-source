package com.irondrone.client;

import com.irondrone.entity.DroneOperatorEntity;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;

public class DroneOperatorRenderer extends HumanoidMobRenderer<DroneOperatorEntity, DroneOperatorModel> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("irondrone", "textures/entity/drone_operator.png");

    public DroneOperatorRenderer(Context context) {
        super(context, new DroneOperatorModel(context.bakeLayer(DroneOperatorModel.LAYER)), 0.5F);
    }

    public ResourceLocation getTextureLocation(DroneOperatorEntity entity) {
        return TEXTURE;
    }
}
