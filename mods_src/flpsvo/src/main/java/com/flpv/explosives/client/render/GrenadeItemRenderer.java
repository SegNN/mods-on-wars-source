package com.flpv.explosives.client.render;

import com.flpv.explosives.client.model.GrenadeItemModel;
import com.flpv.explosives.item.GrenadeItem;
import software.bernie.geckolib.renderer.GeoItemRenderer;

public class GrenadeItemRenderer extends GeoItemRenderer<GrenadeItem> {
   public GrenadeItemRenderer() {
      super(new GrenadeItemModel());
   }
}
