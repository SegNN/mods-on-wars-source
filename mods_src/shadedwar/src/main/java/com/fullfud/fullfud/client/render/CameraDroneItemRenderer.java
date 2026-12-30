package com.fullfud.fullfud.client.render;

import com.fullfud.fullfud.client.model.CameraDroneItemModel;
import com.fullfud.fullfud.common.item.CameraDroneItem;
import software.bernie.geckolib.renderer.GeoItemRenderer;

public class CameraDroneItemRenderer extends GeoItemRenderer<CameraDroneItem> {
   public CameraDroneItemRenderer() {
      super(new CameraDroneItemModel());
   }
}
