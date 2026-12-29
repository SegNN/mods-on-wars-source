package com.example.remotec4.client.renderer;

import com.example.remotec4.client.model.SuicideVestArmorModel;
import com.example.remotec4.item.SuicideVestItem;
import software.bernie.geckolib.renderer.GeoArmorRenderer;

public final class SuicideVestArmorRenderer extends GeoArmorRenderer<SuicideVestItem> {
    public SuicideVestArmorRenderer() {
        super(new SuicideVestArmorModel());
    }
}
