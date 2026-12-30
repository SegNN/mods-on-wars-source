package com.fullfud.fullfud.client.render;

import com.fullfud.fullfud.client.vfx.VfxRenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexSorting;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public final class DistantModelRendering {
   private static final double HAZE_FROM = 150.0;
   private static final double HAZE_FULL = 300.0;
   private static final float MIN_PIXELS = 2.5F;
   private static final float DOT_FROM = 8.0F;
   private static final float MISSILE = 5.0F;
   private static final int MAX_FAR = 64;
   private static final List<DistantModelRendering.Far> FAR = new ArrayList<>();
   private static final Matrix4f VIEW = new Matrix4f();
   private static final Matrix3f VIEW_NORMAL = new Matrix3f();

   private DistantModelRendering() {
   }

   public static void beginPictures() {
      if (!VfxRenderPipeline.isShaderShadowPass()) {
         FAR.clear();
      }
   }

   public static void renderPicture(
      RenderLevelStageEvent event, Entity entity, double dx, double dy, double dz, float size, MultiBufferSource bufferSource, int light
   ) {
      Minecraft minecraft = Minecraft.getInstance();
      PoseStack poseStack = event.getPoseStack();
      boolean flying = size > 0.0F && !VfxRenderPipeline.isShaderShadowPass();
      double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
      float share = farPlaneShare(distance);
      float pixels = (float)(size / Math.max(1.0, distance)) * event.getProjectionMatrix().m11() * minecraft.getWindow().getHeight() * 0.5F;
      float grow = flying ? Mth.clamp(2.5F / pixels, 1.0F, 8.0F) : 1.0F;
      if (flying && !VfxRenderPipeline.isShaderPackActive() && distance > 150.0 && FAR.size() < 64) {
         VIEW.set(poseStack.last().pose());
         VIEW_NORMAL.set(poseStack.last().normal());
         float weather = 1.0F - 0.35F * minecraft.level.getRainLevel(event.getPartialTick()) - 0.35F * minecraft.level.getThunderLevel(event.getPartialTick());
         FAR.add(
            new DistantModelRendering.Far(
               entity,
               dx,
               dy,
               dz,
               share,
               grow,
               weather * (float)Math.min(1.0, (distance - 150.0) / 150.0),
               size >= 5.0F ? 0.0F : Mth.clamp((8.0F - pixels) / 4.0F, 0.0F, 1.0F),
               light
            )
         );
      }

      poseStack.pushPose();
      place(poseStack, dx, dy, dz, share, grow);
      minecraft.getEntityRenderDispatcher().render(entity, dx, dy, dz, entity.getYRot(), event.getPartialTick(), poseStack, bufferSource, light);
      poseStack.popPose();
   }

   public static void renderThroughHaze(RenderLevelStageEvent event) {
      if (!FAR.isEmpty()) {
         Minecraft minecraft = Minecraft.getInstance();
         BufferSource buffers = minecraft.renderBuffers().bufferSource();
         Matrix4f projection = RenderSystem.getProjectionMatrix();
         VertexSorting sorting = RenderSystem.getVertexSorting();
         float fogStart = RenderSystem.getShaderFogStart();
         float fogEnd = RenderSystem.getShaderFogEnd();
         PoseStack modelView = RenderSystem.getModelViewStack();
         modelView.pushPose();
         modelView.setIdentity();
         RenderSystem.applyModelViewMatrix();
         RenderSystem.setProjectionMatrix(event.getProjectionMatrix(), VertexSorting.DISTANCE_TO_ORIGIN);
         RenderSystem.setShaderFogStart(1.0E9F);
         RenderSystem.setShaderFogEnd(2.0E9F);

         try {
            for (DistantModelRendering.Far far : FAR) {
               EntityRenderer<? super Entity> renderer = minecraft.getEntityRenderDispatcher().getRenderer(far.entity);
               RenderType type = RenderType.entityTranslucent(renderer.getTextureLocation(far.entity));
               PoseStack poseStack = new PoseStack();
               poseStack.last().pose().set(VIEW);
               poseStack.last().normal().set(VIEW_NORMAL);
               place(poseStack, far.dx, far.dy, far.dz, far.share, far.grow);
               poseStack.translate(far.dx, far.dy, far.dz);
               renderer.render(
                  far.entity,
                  far.entity.getYRot(),
                  event.getPartialTick(),
                  poseStack,
                  asked -> (VertexConsumer)(asked.format() == DefaultVertexFormat.NEW_ENTITY
                     ? new DistantModelRendering.Faded(buffers.getBuffer(type), far.alpha)
                     : buffers.getBuffer(asked)),
                  far.light
               );
               if (far.dot > 0.0F) {
                  dot(event, far, buffers.getBuffer(RenderType.debugQuads()));
               }

               buffers.endBatch();
            }
         } finally {
            FAR.clear();
            RenderSystem.setShaderFogStart(fogStart);
            RenderSystem.setShaderFogEnd(fogEnd);
            RenderSystem.setProjectionMatrix(projection, sorting);
            modelView.popPose();
            RenderSystem.applyModelViewMatrix();
         }
      }
   }

   private static void dot(RenderLevelStageEvent event, DistantModelRendering.Far far, VertexConsumer to) {
      Vector3f left = event.getCamera().getLeftVector();
      Vector3f up = event.getCamera().getUpVector();
      float x = (float)far.dx * far.share;
      float y = ((float)far.dy + far.entity.getBbHeight() * 0.5F * far.grow) * far.share;
      float z = (float)far.dz * far.share;
      float pixel = 2.0F * Mth.sqrt(x * x + y * y + z * z) / (event.getProjectionMatrix().m11() * Minecraft.getInstance().getWindow().getHeight());
      int alpha = Math.round(170.0F * far.alpha * far.dot);

      for (int i = 0; i < 4; i++) {
         float a = (i != 0 && i != 3 ? -1.0F : 1.0F) * pixel;
         float b = (i < 2 ? 0.75F : -0.75F) * pixel;
         to.vertex(VIEW, x + left.x() * a + up.x() * b, y + left.y() * a + up.y() * b, z + left.z() * a + up.z() * b).color(38, 40, 44, alpha).endVertex();
      }
   }

   private static void place(PoseStack poseStack, double dx, double dy, double dz, float share, float grow) {
      poseStack.scale(share, share, share);
      if (!(grow <= 1.0F)) {
         poseStack.translate(dx, dy, dz);
         poseStack.scale(grow, grow, grow);
         poseStack.translate(-dx, -dy, -dz);
      }
   }

   public static float farPlaneShare(double distance) {
      double limit = Minecraft.getInstance().gameRenderer.getDepthFar() * 0.9;
      return distance > limit ? (float)(limit / distance) : 1.0F;
   }

   public static <T extends Entity & GeoAnimatable> void drawWithoutFog(
      GeoEntityRenderer<T> renderer, T entity, MultiBufferSource bufferSource, float partialTick
   ) {
      // Shader packs own entity fog, material routing and batch lifetime.
      if (VfxRenderPipeline.isShaderPackActive()) return;
      if (bufferSource instanceof BufferSource buffers) {
         RenderType renderType = renderer.getRenderType(entity, ((EntityRenderer<T>)renderer).getTextureLocation(entity), bufferSource, partialTick);
         if (renderType != null) {
            float fogStart = RenderSystem.getShaderFogStart();
            float fogEnd = RenderSystem.getShaderFogEnd();
            RenderSystem.setShaderFogStart(1.0E9F);
            RenderSystem.setShaderFogEnd(2.0E9F);

            try {
               buffers.endBatch(renderType);
            } finally {
               RenderSystem.setShaderFogStart(fogStart);
               RenderSystem.setShaderFogEnd(fogEnd);
            }
         }
      }
   }

   private record Faded(VertexConsumer to, float share) implements VertexConsumer {
      public VertexConsumer vertex(double x, double y, double z) {
         this.to.vertex(x, y, z);
         return this;
      }

      public VertexConsumer color(int red, int green, int blue, int alpha) {
         this.to.color(red, green, blue, Math.round(alpha * this.share));
         return this;
      }

      public VertexConsumer uv(float u, float v) {
         this.to.uv(u, v);
         return this;
      }

      public VertexConsumer overlayCoords(int u, int v) {
         this.to.overlayCoords(u, v);
         return this;
      }

      public VertexConsumer uv2(int u, int v) {
         this.to.uv2(u, v);
         return this;
      }

      public VertexConsumer normal(float x, float y, float z) {
         this.to.normal(x, y, z);
         return this;
      }

      public void endVertex() {
         this.to.endVertex();
      }

      public void defaultColor(int red, int green, int blue, int alpha) {
         this.to.defaultColor(red, green, blue, alpha);
      }

      public void unsetDefaultColor() {
         this.to.unsetDefaultColor();
      }
   }

   private record Far(Entity entity, double dx, double dy, double dz, float share, float grow, float alpha, float dot, int light) {
   }
}
