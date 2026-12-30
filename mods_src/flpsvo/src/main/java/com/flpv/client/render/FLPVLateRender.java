package com.flpv.client.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexSorting;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
final class FLPVLateRender {
   private static final List<FLPVLateRender.Beam> BEAMS = new ArrayList<>();
   private static final Matrix4f VIEW = new Matrix4f();
   private static final Matrix3f WANTED = new Matrix3f();
   private static long viewAt;
   private static volatile float roll;

   private FLPVLateRender() {
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void captureView(RenderLevelStageEvent var0) {
      if (var0.getStage() != Stage.AFTER_LEVEL) {
         Matrix4f var1 = var0.getPoseStack().last().pose();
         if (!(Math.abs(var1.m33() - 1.0F) > 0.001F)
            && !(Math.abs(var1.m23()) > 0.001F)
            && !(Math.abs(var1.m13()) > 0.001F)
            && !(Math.abs(var1.m03()) > 0.001F)) {
            WANTED.rotationZ(roll * (float) (Math.PI / 180.0))
               .rotateX(var0.getCamera().getXRot() * (float) (Math.PI / 180.0))
               .rotateY((var0.getCamera().getYRot() + 180.0F) * (float) (Math.PI / 180.0));
            if (!(Math.abs(var1.m00() - WANTED.m00) > 0.3F)
               && !(Math.abs(var1.m11() - WANTED.m11) > 0.3F)
               && !(Math.abs(var1.m22() - WANTED.m22) > 0.3F)
               && !(Math.abs(var1.m01() - WANTED.m01) > 0.3F)
               && !(Math.abs(var1.m10() - WANTED.m10) > 0.3F)
               && !(Math.abs(var1.m20() - WANTED.m20) > 0.3F)
               && !(Math.abs(var1.m02() - WANTED.m02) > 0.3F)
               && !(Math.abs(var1.m21() - WANTED.m21) > 0.3F)
               && !(Math.abs(var1.m12() - WANTED.m12) > 0.3F)) {
               VIEW.set(var1);
               viewAt = System.nanoTime();
            }
         }
      }
   }

   static PoseStack viewPose(RenderLevelStageEvent var0) {
      PoseStack var1 = new PoseStack();
      if (System.nanoTime() - viewAt < 250000000L) {
         var1.last().pose().set(VIEW);
      } else {
         var1.last()
            .pose()
            .rotationZ(roll * (float) (Math.PI / 180.0))
            .rotateX(var0.getCamera().getXRot() * (float) (Math.PI / 180.0))
            .rotateY((var0.getCamera().getYRot() + 180.0F) * (float) (Math.PI / 180.0));
      }

      return var1;
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST,
      receiveCanceled = true
   )
   public static void captureRoll(ComputeCameraAngles var0) {
      roll = var0.getRoll();
   }

   static FLPVLateRender.Saved begin(RenderLevelStageEvent var0) {
      FLPVLateRender.Saved var1 = new FLPVLateRender.Saved(
         RenderSystem.getProjectionMatrix(), RenderSystem.getVertexSorting(), RenderSystem.getShaderFogStart(), RenderSystem.getShaderFogEnd()
      );
      RenderSystem.setProjectionMatrix(var0.getProjectionMatrix(), VertexSorting.DISTANCE_TO_ORIGIN);
      PoseStack var2 = RenderSystem.getModelViewStack();
      var2.pushPose();
      var2.setIdentity();
      RenderSystem.applyModelViewMatrix();
      RenderSystem.setShaderFogStart(Float.MAX_VALUE);
      RenderSystem.setShaderFogEnd(Float.MAX_VALUE);
      return var1;
   }

   static void queueBeam(Vec3 var0, float[] var1, int var2, float var3, float var4) {
      if (BEAMS.size() < 64) {
         BEAMS.add(new FLPVLateRender.Beam(var0, var1, var2, var3, var4));
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void drawBeams(RenderLevelStageEvent var0) {
      if (var0.getStage() == Stage.AFTER_LEVEL) {
         if (!BEAMS.isEmpty()) {
            Minecraft var1 = Minecraft.getInstance();
            ArrayList<FLPVLateRender.Beam> var2 = new ArrayList<>(BEAMS);
            BEAMS.clear();
            if (var1.level != null) {
               Vec3 var3 = var0.getCamera().getPosition();
               PoseStack var4 = viewPose(var0);
               BufferSource var5 = var1.renderBuffers().bufferSource();
               FLPVLateRender.Saved var6 = begin(var0);

               for (FLPVLateRender.Beam var8 : var2) {
                  var4.pushPose();
                  var4.translate(var8.at().x - var3.x, var8.at().y - var3.y, var8.at().z - var3.z);
                  BeaconRenderer.renderBeaconBeam(
                     var4,
                     var5,
                     BeaconRenderer.BEAM_LOCATION,
                     var0.getPartialTick(),
                     1.0F,
                     var1.level.getGameTime(),
                     0,
                     var8.height(),
                     var8.color(),
                     var8.inner(),
                     var8.outer()
                  );
                  var4.popPose();
               }

               var5.endBatch();
               end(var6);
            }
         }
      }
   }

   static void end(FLPVLateRender.Saved var0) {
      RenderSystem.getModelViewStack().popPose();
      RenderSystem.applyModelViewMatrix();
      RenderSystem.setProjectionMatrix(var0.projection(), var0.sorting());
      RenderSystem.setShaderFogStart(var0.fogStart());
      RenderSystem.setShaderFogEnd(var0.fogEnd());
   }

   private record Beam(Vec3 at, float[] color, int height, float inner, float outer) {
   }

   record Saved(Matrix4f projection, VertexSorting sorting, float fogStart, float fogEnd) {
   }
}
