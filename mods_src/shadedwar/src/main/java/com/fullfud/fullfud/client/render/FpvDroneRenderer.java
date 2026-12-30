package com.fullfud.fullfud.client.render;

import com.fullfud.fullfud.client.FpvDroneHover;
import com.fullfud.fullfud.client.model.FpvDroneModel;
import com.fullfud.fullfud.common.entity.FpvDroneEntity;
import com.fullfud.fullfud.core.config.FullfudClientConfig;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Set;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import org.joml.Quaternionf;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class FpvDroneRenderer extends GeoEntityRenderer<FpvDroneEntity> {
   private static final float MODEL_SCALE = 0.6F;
   private static final double FRAME_OFFSET_Y = -0.05;
   private static final double WARHEAD_OFFSET_Y = 0.04;
   private static final Set<String> SELF_VIEW_BONES = Set.of("root", "Body", "launcher", "rpg_caps");
   private final P1SunRenderer p1SunRenderer;

   public FpvDroneRenderer(Context context) {
      super(context, new FpvDroneModel());
      this.withScale(0.6F);
      this.shadowRadius = 0.0F;
      this.p1SunRenderer = new P1SunRenderer(context);
   }

   public void render(FpvDroneEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
      if (entity.isP1Sun()) {
         this.p1SunRenderer.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
      } else {
         poseStack.pushPose();
         Quaternionf attitude = entity.getBodyQuaternion(partialTick);
         poseStack.translate(0.0, entity.getLauncherGroundLift(attitude), 0.0);
         poseStack.mulPose(attitude);
         float scale = entity.getModelScale();
         poseStack.scale(scale, scale, scale);
         poseStack.translate(0.0, entity.isRpgLoaded() ? 0.03 : (entity.carriesWarhead() ? 0.04 : -0.05), 0.0);
         int skyLight = Math.max(LightTexture.sky(packedLight), 11);
         int blockLight = Math.max(LightTexture.block(packedLight), 4);
         int effectiveLight = LightTexture.pack(blockLight, skyLight);
         super.render(entity, entityYaw, partialTick, poseStack, bufferSource, effectiveLight);
         poseStack.popPose();
      }
   }

   public void renderSelfView(FpvDroneEntity entity, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
      poseStack.pushPose();
      poseStack.translate(0.0, 0.03, 0.0);
      super.render(entity, 0.0F, partialTick, poseStack, bufferSource, packedLight);
      poseStack.popPose();
   }

   public void renderRecursively(
      PoseStack poseStack,
      FpvDroneEntity animatable,
      GeoBone bone,
      RenderType renderType,
      MultiBufferSource bufferSource,
      VertexConsumer buffer,
      boolean isReRender,
      float partialTick,
      int packedLight,
      int packedOverlay,
      float red,
      float green,
      float blue,
      float alpha
   ) {
      if (!FpvSelfViewRenderer.isSelfView() || SELF_VIEW_BONES.contains(bone.getName())) {
         int overlay = packedOverlay;
         FpvDroneHover.Action action = FpvDroneHover.action(animatable);
         if (action == FpvDroneHover.Action.INSERT_BATTERY && "battery".equals(bone.getName()) && bone.isHidden()) {
            bone.setHidden(false);
            super.renderRecursively(
               poseStack,
               animatable,
               bone,
               renderType,
               bufferSource,
               buffer,
               isReRender,
               partialTick,
               packedLight,
               FpvDroneHover.ghostOverlay(partialTick),
               red,
               green,
               blue,
               alpha
            );
            bone.setHidden(true);
         } else {
            if (action == FpvDroneHover.Action.REMOVE_BATTERY && "battery".equals(bone.getName())
               || action == FpvDroneHover.Action.INSERT_BATTERY && "battery_strap".equals(bone.getName())) {
               overlay = FpvDroneHover.highlightOverlay(partialTick);
            }

            super.renderRecursively(
               poseStack, animatable, bone, renderType, bufferSource, buffer, isReRender, partialTick, packedLight, overlay, red, green, blue, alpha
            );
         }
      }
   }

   public boolean shouldRender(FpvDroneEntity entity, Frustum frustum, double x, double y, double z) {
      if (super.shouldRender(entity, frustum, x, y, z)) {
         return true;
      } else {
         double distSq = entity.distanceToSqr(x, y, z);
         double max = Math.max(1.0, (double)((Integer)FullfudClientConfig.CLIENT.fpvRenderDistanceCap.get()).intValue());
         return distSq <= max * max && frustum.isVisible(entity.getBoundingBoxForCulling().inflate(4.0));
      }
   }
}
