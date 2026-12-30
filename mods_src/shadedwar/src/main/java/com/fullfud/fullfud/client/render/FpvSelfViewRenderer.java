package com.fullfud.fullfud.client.render;

import com.fullfud.fullfud.common.entity.FpvDroneEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.core.BlockPos;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;

public final class FpvSelfViewRenderer {
   private static boolean selfView;

   private FpvSelfViewRenderer() {
   }

   public static boolean isSelfView() {
      return selfView;
   }

   public static void onRenderLevelStage(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_ENTITIES) {
         Minecraft minecraft = Minecraft.getInstance();
         if (minecraft.getCameraEntity() instanceof FpvDroneEntity drone
            && drone.isRpgLoaded()
            && !event.getCamera().isDetached()
            && minecraft.getEntityRenderDispatcher().getRenderer(drone) instanceof FpvDroneRenderer renderer) {
            PoseStack poseStack = new PoseStack();
            poseStack.translate(0.0, -drone.getEyeHeight(), 0.0);
            poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
            BufferSource buffers = minecraft.renderBuffers().bufferSource();
            int light = LevelRenderer.getLightColor(drone.level(), BlockPos.containing(event.getCamera().getPosition()));
            selfView = true;

            try {
               renderer.renderSelfView(drone, event.getPartialTick(), poseStack, buffers, light);
            } finally {
               selfView = false;
            }

            buffers.endBatch();
         }
      }
   }
}
