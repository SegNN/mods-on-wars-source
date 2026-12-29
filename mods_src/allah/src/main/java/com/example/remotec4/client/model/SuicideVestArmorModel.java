package com.example.remotec4.client.model;

import com.example.remotec4.item.SuicideVestItem;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public final class SuicideVestArmorModel extends GeoModel<SuicideVestItem> {
    private static final ResourceLocation MODEL = new ResourceLocation("allah", "geo/armor_smertnika.geo.json");
    private static final ResourceLocation TEXTURE = new ResourceLocation("allah", "textures/armor/armor_smertnika.png");
    private static final ResourceLocation ANIMATION = new ResourceLocation("allah", "animations/empty.animation.json");

    public ResourceLocation getModelResource(SuicideVestItem item) {
        return MODEL;
    }

    public ResourceLocation getTextureResource(SuicideVestItem item) {
        return TEXTURE;
    }

    public ResourceLocation getAnimationResource(SuicideVestItem item) {
        return ANIMATION;
    }
}
