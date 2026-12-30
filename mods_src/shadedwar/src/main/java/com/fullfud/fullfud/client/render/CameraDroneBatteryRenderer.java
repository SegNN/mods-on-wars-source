package com.fullfud.fullfud.client.render;

import com.fullfud.fullfud.client.model.CameraDroneBatteryModel;
import com.fullfud.fullfud.common.item.CameraDroneBatteryItem;
import software.bernie.geckolib.renderer.GeoItemRenderer;

public class CameraDroneBatteryRenderer extends GeoItemRenderer<CameraDroneBatteryItem> {
   public CameraDroneBatteryRenderer() {
      super(new CameraDroneBatteryModel());
   }
}
