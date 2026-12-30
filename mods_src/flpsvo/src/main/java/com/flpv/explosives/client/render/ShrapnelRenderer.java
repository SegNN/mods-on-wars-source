package com.flpv.explosives.client.render;

import com.flpv.explosives.entity.ShrapnelEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;

public class ShrapnelRenderer extends ThrownItemRenderer<ShrapnelEntity> {
   public ShrapnelRenderer(Context var1) {
      super(var1);
   }

   public void render(ShrapnelEntity var1, float var2, float var3, PoseStack var4, MultiBufferSource var5, int var6) {
      var4.pushPose();
      var4.scale(0.5F, 0.5F, 0.5F);
      super.render(var1, var2, var3, var4, var5, var6);
      var4.popPose();
   }
}
