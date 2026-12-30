package com.flpv.explosives.client.render;

import com.flpv.explosives.client.model.LepestokModel;
import com.flpv.explosives.entity.LepestokEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;

public class LepestokRenderer extends BaseMineRenderer<LepestokEntity> {
   public LepestokRenderer(Context var1) {
      super(var1, new LepestokModel());
   }
}
