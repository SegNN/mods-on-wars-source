package com.flpv.explosives.client.render;

import com.flpv.explosives.client.model.Tm62MModel;
import com.flpv.explosives.entity.Tm62MEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;

public class Tm62MRenderer extends BaseMineRenderer<Tm62MEntity> {
   public Tm62MRenderer(Context var1) {
      super(var1, new Tm62MModel());
   }
}
