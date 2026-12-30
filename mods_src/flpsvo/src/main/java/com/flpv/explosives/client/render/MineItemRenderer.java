package com.flpv.explosives.client.render;

import com.flpv.explosives.client.model.MineItemModel;
import com.flpv.explosives.item.BaseMineItem;
import software.bernie.geckolib.renderer.GeoItemRenderer;

public class MineItemRenderer extends GeoItemRenderer<BaseMineItem> {
   public MineItemRenderer() {
      super(new MineItemModel());
   }
}
