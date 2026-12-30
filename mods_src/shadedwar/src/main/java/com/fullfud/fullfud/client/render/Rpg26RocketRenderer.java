package com.fullfud.fullfud.client.render;

import com.fullfud.fullfud.common.entity.Rpg26RocketEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class Rpg26RocketRenderer extends GeoEntityRenderer<Rpg26RocketEntity> {
   private static final ResourceLocation MODEL = new ResourceLocation("fullfud", "geo/rpg26_rocket.geo.json");
   private static final ResourceLocation TEXTURE = new ResourceLocation("fullfud", "textures/entity/rpg26_rocket.png");
   private static final ResourceLocation ANIMATION = new ResourceLocation("fullfud", "animations/fpv.animation.json");

   public Rpg26RocketRenderer(Context context) {
      super(context, new GeoModel<Rpg26RocketEntity>() {
         public ResourceLocation getModelResource(Rpg26RocketEntity animatable) {
            return Rpg26RocketRenderer.MODEL;
         }

         public ResourceLocation getTextureResource(Rpg26RocketEntity animatable) {
            return Rpg26RocketRenderer.TEXTURE;
         }

         public ResourceLocation getAnimationResource(Rpg26RocketEntity animatable) {
            return Rpg26RocketRenderer.ANIMATION;
         }
      });
      this.shadowRadius = 0.0F;
   }

   public void render(Rpg26RocketEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
      Vec3 motion = entity.getDeltaMovement();
      if (!(motion.lengthSqr() < 1.0E-8)) {
         poseStack.pushPose();
         Vec3 dir = motion.normalize();
         poseStack.mulPose(new Quaternionf().rotationTo(0.0F, 0.0F, 1.0F, (float)dir.x, (float)dir.y, (float)dir.z));
         poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
         super.render(
            entity,
            entityYaw,
            partialTick,
            poseStack,
            bufferSource,
            LightTexture.pack(Math.max(LightTexture.block(packedLight), 12), LightTexture.sky(packedLight))
         );
         poseStack.popPose();
      }
   }
}
