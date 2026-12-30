package com.fullfud.fullfud.client.render;

import com.fullfud.fullfud.common.entity.FpvDroneEntity;
import com.fullfud.fullfud.common.entity.Rpg26TubeEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class Rpg26TubeRenderer extends GeoEntityRenderer<Rpg26TubeEntity> {
   private static final ResourceLocation MODEL = new ResourceLocation("fullfud", "geo/rpg26_tube.geo.json");
   private static final ResourceLocation TEXTURE = new ResourceLocation("fullfud", "textures/entity/fpv_drone_rpg26.png");
   private static final ResourceLocation ANIMATION = new ResourceLocation("fullfud", "animations/fpv.animation.json");
   private static final float MODEL_SCALE = 0.6F;
   private static final float AXIS_PX = 1.5F;

   public Rpg26TubeRenderer(Context context) {
      super(context, new GeoModel<Rpg26TubeEntity>() {
         public ResourceLocation getModelResource(Rpg26TubeEntity animatable) {
            return Rpg26TubeRenderer.MODEL;
         }

         public ResourceLocation getTextureResource(Rpg26TubeEntity animatable) {
            return Rpg26TubeRenderer.TEXTURE;
         }

         public ResourceLocation getAnimationResource(Rpg26TubeEntity animatable) {
            return Rpg26TubeRenderer.ANIMATION;
         }
      });
      this.shadowRadius = 0.15F;
   }

   public boolean shouldRender(Rpg26TubeEntity entity, Frustum frustum, double x, double y, double z) {
      return entity.tickCount < 12 && Minecraft.getInstance().getCameraEntity() instanceof FpvDroneEntity drone && drone.distanceToSqr(entity) < 4.0
         ? false
         : super.shouldRender(entity, frustum, x, y, z);
   }

   public void render(Rpg26TubeEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
      poseStack.pushPose();
      poseStack.translate(0.0F, 0.056250002F, 0.0F);
      poseStack.mulPose(Axis.YP.rotationDegrees(-entity.getHeading()));
      poseStack.mulPose(Axis.XP.rotationDegrees(entity.getTumble(partialTick)));
      poseStack.scale(0.6F, 0.6F, 0.6F);
      poseStack.translate(0.0F, -0.09375F, 0.0F);
      super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
      poseStack.popPose();
   }
}
