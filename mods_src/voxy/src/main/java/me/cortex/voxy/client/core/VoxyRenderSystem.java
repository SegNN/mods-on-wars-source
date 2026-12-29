package me.cortex.voxy.client.core;

import com.mojang.blaze3d.platform.GlStateManager;
import java.util.Arrays;
import java.util.List;
import me.cortex.voxy.client.TimingStatistics;
import me.cortex.voxy.client.VoxyClient;
import me.cortex.voxy.client.config.VoxyConfig;
import me.cortex.voxy.client.core.gl.GlBuffer;
import me.cortex.voxy.client.core.gl.GlTexture;
import me.cortex.voxy.client.core.model.ModelBakerySubsystem;
import me.cortex.voxy.client.core.rendering.ChunkBoundRenderer;
import me.cortex.voxy.client.core.rendering.RenderDistanceTracker;
import me.cortex.voxy.client.core.rendering.Viewport;
import me.cortex.voxy.client.core.rendering.ViewportSelector;
import me.cortex.voxy.client.core.rendering.building.RenderGenerationService;
import me.cortex.voxy.client.core.rendering.hierachical.AsyncNodeManager;
import me.cortex.voxy.client.core.rendering.hierachical.HierarchicalOcclusionTraverser;
import me.cortex.voxy.client.core.rendering.hierachical.NodeCleaner;
import me.cortex.voxy.client.core.rendering.section.IUsesMeshlets;
import me.cortex.voxy.client.core.rendering.section.backend.AbstractSectionRenderer;
import me.cortex.voxy.client.core.rendering.section.backend.mdic.MDICSectionRenderer;
import me.cortex.voxy.client.core.rendering.section.geometry.BasicSectionGeometryData;
import me.cortex.voxy.client.core.rendering.section.geometry.IGeometryData;
import me.cortex.voxy.client.core.rendering.util.DownloadStream;
import me.cortex.voxy.client.core.rendering.util.PrintfDebugUtil;
import me.cortex.voxy.client.core.rendering.util.UploadStream;
import me.cortex.voxy.client.core.util.GPUTiming;
import me.cortex.voxy.client.core.util.IrisUtil;
import me.cortex.voxy.common.Logger;
import me.cortex.voxy.common.thread.ServiceManager;
import me.cortex.voxy.common.world.WorldEngine;
import me.jellysquid.mods.sodium.client.render.chunk.ChunkRenderMatrices;
import net.minecraft.network.chat.Component;
import net.minecraft.client.Minecraft;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20C;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL30C;
import org.lwjgl.opengl.GL33;

public class VoxyRenderSystem {
   private final WorldEngine worldIn;
   private final ModelBakerySubsystem modelService;
   private final RenderGenerationService renderGen;
   private final IGeometryData geometryData;
   private final AsyncNodeManager nodeManager;
   private final NodeCleaner nodeCleaner;
   private final HierarchicalOcclusionTraverser traversal;
   private final RenderDistanceTracker renderDistanceTracker;
   public final ChunkBoundRenderer chunkBoundRenderer;
   private final ViewportSelector<?> viewportSelector;
   private final AbstractRenderPipeline pipeline;

   private static AbstractSectionRenderer.Factory<?, ? extends IGeometryData> getRenderBackendFactory() {
      return MDICSectionRenderer.FACTORY;
   }

   public VoxyRenderSystem(WorldEngine world, ServiceManager sm) {
      world.acquireRef();
      Logger.info("Creating Voxy render system");
      System.gc();
      if ((Integer)Minecraft.getInstance().options.renderDistance().get() < 3) {
         String msg = "Voxy: Having a vanilla render distance of 2 can cause rare culling near the edge of your screen issues, please use 3 or more";
         Logger.warn(msg);
         Minecraft.getInstance().getChatListener().handleSystemMessage(Component.literal(msg), false);
      }

      int[] oldBufferBindings = new int[10];

      for (int i = 0; i < oldBufferBindings.length; i++) {
         oldBufferBindings[i] = GL30.glGetIntegeri(37075, i);
      }

      try {
         GL11.glFinish();
         GL11.glFinish();
         this.worldIn = world;
         AbstractSectionRenderer.Factory<? extends Viewport<?>, ?> backendFactory = (AbstractSectionRenderer.Factory<? extends Viewport<?>, ?>)getRenderBackendFactory();
         this.modelService = new ModelBakerySubsystem(world.getMapper());
         this.renderGen = new RenderGenerationService(world, this.modelService, sm, IUsesMeshlets.class.isAssignableFrom(backendFactory.clz()));
         this.geometryData = new BasicSectionGeometryData(1048576, RenderResourceReuse.getOrCreateGeometryBuffer());
         this.nodeManager = new AsyncNodeManager(2097152, this.geometryData, this.renderGen);
         this.nodeCleaner = new NodeCleaner(this.nodeManager);
         this.traversal = new HierarchicalOcclusionTraverser(this.nodeManager, this.nodeCleaner, this.renderGen);
         world.setDirtyCallback(this.nodeManager::worldEvent);
         Arrays.stream(world.getMapper().getBiomeEntries()).forEach(this.modelService::addBiome);
         world.getMapper().setBiomeCallback(this.modelService::addBiome);
         this.nodeManager.start();
         this.pipeline = RenderPipelineFactory.createPipeline(this.nodeManager, this.nodeCleaner, this.traversal, this::frexStillHasWork);
         this.pipeline.setupExtraModelBakeryData(this.modelService);
         this.traversal.lateStageCompile(this.pipeline);
         AbstractSectionRenderer<? extends Viewport<?>, ?> sectionRenderer = (AbstractSectionRenderer<? extends Viewport<?>, ?>)backendFactory.create(
            this.pipeline, this.modelService.getStore(), this.geometryData
         );
         this.pipeline.setSectionRenderer(sectionRenderer);
         this.viewportSelector = new ViewportSelector<>(sectionRenderer::createViewport);
         int minSec = Minecraft.getInstance().level.getMinSection() >> 5;
         int maxSec = Minecraft.getInstance().level.getMaxSection() - 1 >> 5;
         this.renderDistanceTracker = new RenderDistanceTracker(40, minSec, maxSec, this.nodeManager::addTopLevel, this.nodeManager::removeTopLevel);
         this.setRenderDistance((float)VoxyConfig.CONFIG.sectionRenderDistance);
         this.chunkBoundRenderer = new ChunkBoundRenderer(this.pipeline);
         Logger.info(
            "Voxy render system created with "
               + this.geometryData.getMaxCapacity()
               + " geometry capacity, using pipeline '"
               + this.pipeline.getClass().getSimpleName()
               + "' with renderer '"
               + sectionRenderer.getClass().getSimpleName()
               + "'"
         );
      } catch (RuntimeException var8) {
         world.releaseRef();
         throw var8;
      }

      for (int i = 0; i < oldBufferBindings.length; i++) {
         GL30C.glBindBufferBase(37074, i, oldBufferBindings[i]);
      }

      for (int i = 0; i < 12; i++) {
         GlStateManager._activeTexture(33984 + i);
         GlStateManager._bindTexture(0);
         GL33.glBindSampler(i, 0);
      }
   }

   public Viewport<?> setupViewport(ChunkRenderMatrices matrices, double cameraX, double cameraY, double cameraZ) {
      Viewport<? extends Viewport<?>> viewport = (Viewport<? extends Viewport<?>>)this.getViewport();
      if (viewport == null) {
         return null;
      } else {
         Matrix4f voxyProjection = computeProjectionMat(matrices.projection());
         int[] dims = new int[4];
         GL11.glGetIntegerv(2978, dims);
         int width = dims[2];
         int height = dims[3];
         float[] factor = this.pipeline.getRenderScalingFactor();
         if (factor != null) {
            width = (int)((float)width * factor[0]);
            height = (int)((float)height * factor[1]);
         }

         viewport.setVanillaProjection(matrices.projection())
            .setProjection(voxyProjection)
            .setModelView(new Matrix4f(matrices.modelView()))
            .setCamera(cameraX, cameraY, cameraZ)
            .setScreenSize(width, height)
            .update();
         if (VoxyClient.getOcclusionDebugState() == 0) {
            viewport.frameId++;
         }

         return viewport;
      }
   }

   public void renderOpaque(Viewport<?> viewport) {
      if (viewport != null) {
         if (viewport.width > 0 && viewport.height > 0) {
            TimingStatistics.resetSamplers();
            TimingStatistics.all.start();
            GPUTiming.INSTANCE.marker();
            TimingStatistics.main.start();
            int[] oldBufferBindings = new int[10];

            for (int i = 0; i < oldBufferBindings.length; i++) {
               oldBufferBindings[i] = GL30.glGetIntegeri(37075, i);
            }

            int oldFB = GL11.glGetInteger(36006);
            int[] dims = new int[4];
            GL11.glGetIntegerv(2978, dims);
            GL11.glViewport(0, 0, viewport.width, viewport.height);
            if (oldFB == 0) {
               throw new IllegalStateException("Cannot use the default framebuffer as cannot source from it");
            } else {
               this.pipeline.preSetup(viewport);
               TimingStatistics.E.start();
               if (!VoxyClient.disableSodiumChunkRender() && !IrisUtil.irisShadowActive()) {
                  this.chunkBoundRenderer.render(viewport);
               } else {
                  viewport.depthBoundingBuffer.clear(0.0F);
               }

               TimingStatistics.E.stop();
               GPUTiming.INSTANCE.marker();
               this.pipeline.runPipeline(viewport, oldFB, dims[2], dims[3]);
               GPUTiming.INSTANCE.marker();
               TimingStatistics.main.stop();
               TimingStatistics.postDynamic.start();
               PrintfDebugUtil.tick();
               UploadStream.INSTANCE.tick();

               while (this.renderDistanceTracker.setCenterAndProcess(viewport.cameraX, viewport.cameraZ) && VoxyClient.isFrexActive()) {
               }

               TimingStatistics.H.start();

               do {
                  this.modelService.tick(900000L);
               } while (VoxyClient.isFrexActive() && !this.modelService.areQueuesEmpty());

               TimingStatistics.H.stop();
               GPUTiming.INSTANCE.marker();
               TimingStatistics.postDynamic.stop();
               GPUTiming.INSTANCE.tick();
               GL30C.glBindFramebuffer(36160, oldFB);
               GL11.glViewport(dims[0], dims[1], dims[2], dims[3]);
               GL20C.glUseProgram(0);
               GL11.glEnable(2929);
               GL30C.glDisable(2960);
               GlStateManager._glBindVertexArray(0);
               GlStateManager._activeTexture(33985);

               for (int i = 0; i < 12; i++) {
                  GlStateManager._activeTexture(33984 + i);
                  GlStateManager._bindTexture(0);
                  GL33.glBindSampler(i, 0);
               }

               IrisUtil.clearIrisSamplers();

               for (int i = 0; i < oldBufferBindings.length; i++) {
                  GL30C.glBindBufferBase(37074, i, oldBufferBindings[i]);
               }

               TimingStatistics.all.stop();
            }
         }
      }
   }

   private void autoBalanceSubDivSize() {
      boolean canDecreaseSize = this.renderGen.getTaskCount() < 300;
      int MIN_FPS = 55;
      int MAX_FPS = 65;
      float INCREASE_PER_SECOND = 60.0F;
      float DECREASE_PER_SECOND = 30.0F;
      if (Minecraft.getInstance().getFps() < MIN_FPS) {
         VoxyConfig.CONFIG.subDivisionSize = Math.min(
            VoxyConfig.CONFIG.subDivisionSize + INCREASE_PER_SECOND / Math.max(1.0F, (float)Minecraft.getInstance().getFps()), 256.0F
         );
      }

      if (MAX_FPS < Minecraft.getInstance().getFps() && canDecreaseSize) {
         VoxyConfig.CONFIG.subDivisionSize = Math.max(
            VoxyConfig.CONFIG.subDivisionSize - DECREASE_PER_SECOND / Math.max(1.0F, (float)Minecraft.getInstance().getFps()), 28.0F
         );
      }
   }

   public static float getRenderDistance() {
      return (float)(Minecraft.getInstance().options.getEffectiveRenderDistance() * 16);
   }

   private static Matrix4f computeProjectionMat(Matrix4fc base) {
      Matrix4f proj = new Matrix4f(base);
      float near = getRenderDistance() <= 32.0F ? 8.0F : 16.0F;
      near = VoxyClient.disableSodiumChunkRender() ? 0.1F : near;
      float far = 48000.0F;
      return proj.m22((far + near) / (near - far)).m32((far + far) * near / (near - far));
   }

   private boolean frexStillHasWork() {
      if (!VoxyClient.isFrexActive()) {
         return false;
      } else {
         UploadStream.INSTANCE.tick();
         this.modelService.tick(100000000L);
         GL11.glFinish();
         return this.nodeManager.hasWork() || this.renderGen.getTaskCount() != 0 || !this.modelService.areQueuesEmpty();
      }
   }

   public void setRenderDistance(float renderDistance) {
      this.renderDistanceTracker.setRenderDistance((int)Math.ceil((double)(renderDistance + 1.0F)));
   }

   public Viewport<?> getViewport() {
      return IrisUtil.irisShadowActive() ? null : this.viewportSelector.getViewport();
   }

   public void addDebugInfo(List<String> debug) {
      debug.add(
         "Buf/Tex [#/Mb]: ["
            + GlBuffer.getCount()
            + "/"
            + GlBuffer.getTotalSize() / 1000000L
            + "],["
            + GlTexture.getCount()
            + "/"
            + GlTexture.getEstimatedTotalSize() / 1000000L
            + "]"
      );
      this.modelService.addDebugData(debug);
      this.renderGen.addDebugData(debug);
      this.nodeManager.addDebug(debug);
      this.pipeline.addDebug(debug);
      TimingStatistics.update();
      debug.add(
         "Voxy frame runtime (millis): "
            + TimingStatistics.dynamic.pVal()
            + ", "
            + TimingStatistics.main.pVal()
            + ", "
            + TimingStatistics.postDynamic.pVal()
            + ", "
            + TimingStatistics.all.pVal()
      );
      debug.add(
         "Extra time: " + TimingStatistics.A.pVal() + ", " + TimingStatistics.B.pVal() + ", " + TimingStatistics.C.pVal() + ", " + TimingStatistics.D.pVal()
      );
      debug.add(
         "Extra 2 time: "
            + TimingStatistics.E.pVal()
            + ", "
            + TimingStatistics.F.pVal()
            + ", "
            + TimingStatistics.G.pVal()
            + ", "
            + TimingStatistics.H.pVal()
            + ", "
            + TimingStatistics.I.pVal()
      );
      debug.add(GPUTiming.INSTANCE.getDebug());
      PrintfDebugUtil.addToOut(debug);
   }

   public boolean isUsingPipelineData(Object pipelineData) {
      return this.pipeline.isUsingPipelineData(pipelineData);
   }

   public void shutdown() {
      Logger.info("Flushing download stream");
      DownloadStream.INSTANCE.flushWaitClear();
      Logger.info("Shutting down rendering");

      try {
         this.worldIn.setDirtyCallback(null);
         this.worldIn.getMapper().setBiomeCallback(null);
         this.worldIn.getMapper().setStateCallback(null);
         this.nodeManager.stop();
         this.modelService.shutdown();
         this.renderGen.shutdown();
         this.traversal.free();
         this.nodeCleaner.free();
         this.geometryData.free();
         if (((BasicSectionGeometryData)this.geometryData).isExternalGeometryBuffer) {
            RenderResourceReuse.giveBackGeometryBuffer(((BasicSectionGeometryData)this.geometryData).getGeometryBuffer());
         }

         this.chunkBoundRenderer.free();
         this.viewportSelector.free();
      } catch (Exception var3) {
         Logger.error("Error shutting down renderer components", var3);
      }

      Logger.info("Shutting down render pipeline");

      try {
         this.pipeline.free();
      } catch (Exception var2) {
         Logger.error("Error releasing render pipeline", var2);
      }

      Logger.info("Flushing download stream");
      DownloadStream.INSTANCE.flushWaitClear();
      this.worldIn.releaseRef();
      Logger.info("Render shutdown completed");
   }

   public WorldEngine getEngine() {
      return this.worldIn;
   }
}
