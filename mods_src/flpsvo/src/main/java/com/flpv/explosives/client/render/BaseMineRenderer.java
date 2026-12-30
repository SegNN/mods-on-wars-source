package com.flpv.explosives.client.render;

import com.flpv.explosives.entity.BaseMineEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.util.Mth;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public abstract class BaseMineRenderer<T extends BaseMineEntity> extends GeoEntityRenderer<T> {
   private static final double SEEN = 112.0;

   protected BaseMineRenderer(Context var1, GeoModel<T> var2) {
      super(var1, var2);
      this.shadowRadius = 0.0F;
   }

   public boolean shouldRender(T var1, Frustum var2, double var3, double var5, double var7) {
      return var1.distanceToSqr(var3, var5, var7) < 12544.0 && var2.isVisible(var1.getBoundingBoxForCulling().inflate(0.5));
   }

   protected void applyRotations(T var1, PoseStack var2, float var3, float var4, float var5) {
      if (var1.isBuried()) {
         var2.translate(0.0, -0.62 * var1.plateHeight(), 0.0);
      }

      super.applyRotations(var1, var2, var3, Mth.rotLerp(var5, var1.yRotO, var1.getYRot()), var5);
   }
}
