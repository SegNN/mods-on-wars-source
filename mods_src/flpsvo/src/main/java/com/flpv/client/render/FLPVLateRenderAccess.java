package com.flpv.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraftforge.client.event.RenderLevelStageEvent;

public final class FLPVLateRenderAccess {
   private FLPVLateRenderAccess() {
   }

   public static PoseStack viewPose(RenderLevelStageEvent var0) {
      return FLPVLateRender.viewPose(var0);
   }

   public static Object begin(RenderLevelStageEvent var0) {
      return FLPVLateRender.begin(var0);
   }

   public static void end(Object var0) {
      if (var0 instanceof FLPVLateRender.Saved var1) {
         FLPVLateRender.end(var1);
      }
   }
}
