package com.example.remotec4.client.model;

import com.example.remotec4.entity.C4ChargeEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class C4EntityModel extends GeoModel<C4ChargeEntity> {
    public ResourceLocation getModelResource(C4ChargeEntity animatable) {
        return new ResourceLocation("allah", "geo/c4.geo.json");
    }

    public ResourceLocation getTextureResource(C4ChargeEntity animatable) {
        return new ResourceLocation("allah", "textures/entity/c4.png");
    }

    public ResourceLocation getAnimationResource(C4ChargeEntity animatable) {
        return new ResourceLocation("allah", "animations/empty.animation.json");
    }
}
