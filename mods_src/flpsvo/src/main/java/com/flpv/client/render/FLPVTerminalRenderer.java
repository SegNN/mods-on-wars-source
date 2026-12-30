package com.flpv.client.render;

import com.flpv.entity.FLPVTerminalEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import javax.annotation.Nullable;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class FLPVTerminalRenderer extends GeoEntityRenderer<FLPVTerminalEntity> {
   public FLPVTerminalRenderer(Context var1) {
      super(var1, new FLPVTerminalModel());
      this.shadowRadius = 0.3F;
   }

   public RenderType getRenderType(FLPVTerminalEntity var1, ResourceLocation var2, @Nullable MultiBufferSource var3, float var4) {
      return RenderType.entityCutoutNoCull(var2);
   }

   protected void applyRotations(FLPVTerminalEntity var1, PoseStack var2, float var3, float var4, float var5) {
      var2.mulPose(Axis.YP.rotationDegrees(180.0F - Mth.rotLerp(var5, var1.yRotO, var1.getYRot())));
   }
}
