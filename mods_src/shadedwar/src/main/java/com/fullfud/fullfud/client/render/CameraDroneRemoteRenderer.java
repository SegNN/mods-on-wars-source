package com.fullfud.fullfud.client.render;

import com.fullfud.fullfud.client.model.CameraDroneRemoteModel;
import com.fullfud.fullfud.common.item.CameraDroneControllerItem;
import software.bernie.geckolib.renderer.GeoItemRenderer;

public class CameraDroneRemoteRenderer extends GeoItemRenderer<CameraDroneControllerItem> {
   public CameraDroneRemoteRenderer() {
      super(new CameraDroneRemoteModel());
   }
}
