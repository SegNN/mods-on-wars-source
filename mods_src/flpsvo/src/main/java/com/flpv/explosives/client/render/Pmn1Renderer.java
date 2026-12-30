package com.flpv.explosives.client.render;

import com.flpv.explosives.client.model.Pmn1Model;
import com.flpv.explosives.entity.Pmn1Entity;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;

public class Pmn1Renderer extends BaseMineRenderer<Pmn1Entity> {
   public Pmn1Renderer(Context var1) {
      super(var1, new Pmn1Model());
   }
}
