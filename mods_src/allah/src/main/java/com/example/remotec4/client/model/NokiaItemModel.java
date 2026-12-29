package com.example.remotec4.client.model;

import com.example.remotec4.item.NokiaDetonatorItem;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class NokiaItemModel extends GeoModel<NokiaDetonatorItem> {
    public ResourceLocation getModelResource(NokiaDetonatorItem animatable) {
        return new ResourceLocation("allah", "geo/nokia.geo.json");
    }

    public ResourceLocation getTextureResource(NokiaDetonatorItem animatable) {
        return new ResourceLocation("allah", "textures/item/nokia.png");
    }

    public ResourceLocation getAnimationResource(NokiaDetonatorItem animatable) {
        return new ResourceLocation("allah", "animations/nokia.animation.json");
    }
}
