package com.irondrone.client;

import com.irondrone.entity.M2GunnerEntity;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;

public class M2GunnerRenderer extends HumanoidMobRenderer<M2GunnerEntity, M2GunnerModel> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("irondrone", "textures/entity/m2_gunner.png");

    public M2GunnerRenderer(Context context) {
        super(context, new M2GunnerModel(context.bakeLayer(M2GunnerModel.LAYER)), 0.5F);
    }

    public ResourceLocation getTextureLocation(M2GunnerEntity entity) {
        return TEXTURE;
    }
}
