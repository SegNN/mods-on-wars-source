package com.flpv.item;

import software.bernie.geckolib.renderer.GeoItemRenderer;

public class WalkieTalkieItemRenderer extends GeoItemRenderer<WalkieTalkieItem> {
   public WalkieTalkieItemRenderer() {
      super(new WalkieTalkieItemModel());
   }
}
