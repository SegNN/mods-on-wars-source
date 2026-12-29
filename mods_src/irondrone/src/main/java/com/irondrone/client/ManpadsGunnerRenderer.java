package com.irondrone.client;

import com.irondrone.entity.ManpadsGunnerEntity;
import com.irondrone.item.ManpadsItem;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;

public class ManpadsGunnerRenderer extends HumanoidMobRenderer<ManpadsGunnerEntity, ManpadsGunnerModel> {
    private static final ResourceLocation IGLA = ResourceLocation.fromNamespaceAndPath("irondrone", "textures/entity/igla_gunner.png");
    private static final ResourceLocation STINGER = ResourceLocation.fromNamespaceAndPath("irondrone", "textures/entity/stinger_gunner.png");

    public ManpadsGunnerRenderer(Context context) {
        super(context, new ManpadsGunnerModel(context.bakeLayer(ManpadsGunnerModel.LAYER)), 0.5F);
        this.addLayer(new ManpadsGunnerLayer(this));
    }

    public ResourceLocation getTextureLocation(ManpadsGunnerEntity entity) {
        return entity.kind == ManpadsItem.Kind.STINGER ? STINGER : IGLA;
    }
}
