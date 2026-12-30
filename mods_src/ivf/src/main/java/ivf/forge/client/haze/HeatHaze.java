package ivf.forge.client.haze;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexBuffer.Usage;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import ivf.forge.IvfClientConfig;
import java.io.IOException;
import java.nio.FloatBuffer;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.event.level.LevelEvent.Unload;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL33;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class HeatHaze {
   private static final Logger LOGGER = LoggerFactory.getLogger(HeatHaze.class);
   private static ShaderInstance shader;
   private static ShaderInstance copy;
   private static TextureTarget target;
   private static VertexBuffer triangle;
   private static int sourceTexture;
   private static boolean broken;
   private static boolean hardwareBlit = true;
   private static final FloatBuffer TEXELS = BufferUtils.createFloatBuffer(512);
   private static final Vector4f CORNER = new Vector4f();
   private static final Matrix4f VIEW = new Matrix4f();
   private static final Matrix4f PROJECTION = new Matrix4f();
   private static final Matrix4f VIEW_PROJ = new Matrix4f();
   private static final Matrix4f INV_VIEW_PROJ = new Matrix4f();
   private static List<HeatHazeSources.Source> frame = List.of();
   private static Vec3 camera = Vec3.ZERO;
   static boolean debugNow = Boolean.getBoolean("ivf.haze.debug");
   private static final long START = System.nanoTime();
   private static int timerQuery;
   private static long lastGpuNanos = -1L;
   private static int lastSources;
   private static long cpuNanos;
   private static final boolean FORCED_OFF = System.getenv("IVF_HAZE_OFF") != null;
   private static final int UNPACK_EVERY = 30;
   private static int unpackAsk;
   private static int unpackBound;
   private static boolean blitVerified;

   private HeatHaze() {
   }

   public static long lastCpuNanos() {
      return cpuNanos;
   }

   public static long lastGpuNanos() {
      return lastGpuNanos;
   }

   public static int lastSources() {
      return lastSources;
   }

   public static void fire(ivf.physics.math.Vec3 point, double size) {
      if (strength() > 0.0F) {
         HeatHazeSources.fire(point, size);
      }
   }

   private static float strength() {
      return FORCED_OFF ? 0.0F : (float)((Double)IvfClientConfig.HEAT_HAZE.get()).doubleValue();
   }

   static void release() {
      if (target != null) {
         target.destroyBuffers();
      }

      if (triangle != null) {
         triangle.close();
      }

      if (sourceTexture != 0) {
         GlStateManager._deleteTexture(sourceTexture);
      }

      target = null;
      triangle = null;
      sourceTexture = 0;
      broken = false;
      HeatHazeSources.clear();
      frame = List.of();
   }

   @SubscribeEvent
   public static void unload(Unload event) {
      if (event.getLevel().isClientSide()) {
         if (RenderSystem.isOnRenderThread()) {
            release();
         } else {
            RenderSystem.recordRenderCall(HeatHaze::release);
         }
      }
   }

   @SubscribeEvent
   public static void stage(RenderLevelStageEvent event) {
      if (!broken) {
         Stage stage = event.getStage();
         if (stage == Stage.AFTER_ENTITIES) {
            frame = List.of();
            cpuNanos = 0L;
            if (strength() <= 0.0F || shader == null) {
               return;
            }

            long t0 = System.nanoTime();
            VIEW.set(event.getPoseStack().last().pose());
            PROJECTION.set(event.getProjectionMatrix());
            camera = event.getCamera().getPosition();

            try {
               frame = HeatHazeSources.gather(event.getPartialTick(), camera);
            } catch (RuntimeException var5) {
               broken = true;
               LOGGER.error("IVF heat haze: gathering the hot air failed; the haze is off until the next resource reload", var5);
            }

            cpuNanos = cpuNanos + (System.nanoTime() - t0);
         } else if (stage == Stage.AFTER_LEVEL) {
            lastSources = frame.size();
            if (frame.isEmpty()) {
               return;
            }

            long t0 = System.nanoTime();
            render(frame);
            cpuNanos = cpuNanos + (System.nanoTime() - t0);
         }
      }
   }

   private static void render(List<HeatHazeSources.Source> sources) {
      Minecraft mc = Minecraft.getInstance();
      RenderTarget main = mc.getMainRenderTarget();

      try {
         VIEW_PROJ.set(PROJECTION).mul(VIEW);
         VIEW_PROJ.invert(INV_VIEW_PROJ);
         int[] box = screenBox(sources, main.width, main.height);
         if (box == null) {
            return;
         }

         ensure(main);
         boolean timing = Boolean.getBoolean("ivf.haze.timer");
         if (timing) {
            if (timerQuery == 0) {
               timerQuery = GL15.glGenQueries();
            }

            GL15.glBeginQuery(35007, timerQuery);
         }

         upload(sources);
         double fov = ((Integer)mc.options.fov().get()).intValue();
         float focal = (float)(main.height * 0.5 * PROJECTION.m11());
         if (!(focal > 0.0F)) {
            focal = (float)(main.height / (2.0 * Math.tan(Math.toRadians(fov) / 2.0)));
         }

         float seconds = (float)((System.nanoTime() - START) * 1.0E-9 % 3600.0);
         shader.setSampler("SceneSampler", main.getColorTextureId());
         shader.setSampler("DepthSampler", main.getDepthTextureId());
         shader.setSampler("SourceSampler", sourceTexture);
         shader.safeGetUniform("InvViewProj").set(INV_VIEW_PROJ);
         shader.safeGetUniform("SourceCount").set(sources.size());
         shader.safeGetUniform("ScreenSize").set((float)main.width, (float)main.height);
         shader.safeGetUniform("Params").set(seconds, focal, strength(), debugNow ? 1.0F : 0.0F);
         shader.safeGetUniform("CameraPos").set((float)wrap(camera.x), (float)wrap(camera.y), (float)wrap(camera.z));
         target.bindWrite(true);
         RenderSystem.disableDepthTest();
         RenderSystem.depthMask(false);
         RenderSystem.disableBlend();
         RenderSystem.disableCull();
         RenderSystem.colorMask(true, true, true, true);
         RenderSystem.enableScissor(box[0], box[1], box[2], box[3]);
         shader.apply();
         triangle.bind();
         triangle.draw();
         VertexBuffer.unbind();
         shader.clear();
         copyBack(box, main);
         RenderSystem.disableScissor();
         main.bindWrite(true);
         RenderSystem.enableCull();
         RenderSystem.depthMask(true);
         RenderSystem.enableDepthTest();
         if (timing) {
            GL15.glEndQuery(35007);
            lastGpuNanos = GL33.glGetQueryObjecti64(timerQuery, 34918);
         }
      } catch (Error | RuntimeException var10) {
         broken = true;
         LOGGER.error("IVF heat haze pass failed; the haze is off until the next resource reload", var10);

         try {
            RenderSystem.disableScissor();
            main.bindWrite(true);
            RenderSystem.enableCull();
            RenderSystem.depthMask(true);
            RenderSystem.enableDepthTest();
         } catch (RuntimeException var9) {
         }
      }
   }

   private static double wrap(double v) {
      return v - Math.floor(v / 1024.0) * 1024.0;
   }

   private static int[] screenBox(List<HeatHazeSources.Source> sources, int width, int height) {
      float minX = 2.0F;
      float minY = 2.0F;
      float maxX = -2.0F;
      float maxY = -2.0F;
      Vector4f v = CORNER;

      for (HeatHazeSources.Source s : sources) {
         double r = Math.max(s.ra(), s.rb());
         double x0 = Math.min(s.a().x(), s.b().x()) - r - camera.x;
         double x1 = Math.max(s.a().x(), s.b().x()) + r - camera.x;
         double y0 = Math.min(s.a().y(), s.b().y()) - r - camera.y;
         double y1 = Math.max(s.a().y(), s.b().y()) + r - camera.y;
         double z0 = Math.min(s.a().z(), s.b().z()) - r - camera.z;
         double z1 = Math.max(s.a().z(), s.b().z()) + r - camera.z;

         for (int k = 0; k < 8; k++) {
            v.set((float)((k & 1) == 0 ? x0 : x1), (float)((k & 2) == 0 ? y0 : y1), (float)((k & 4) == 0 ? z0 : z1), 1.0F);
            VIEW_PROJ.transform(v);
            if (v.w < 0.05F) {
               return new int[]{0, 0, width, height};
            }

            float nx = v.x / v.w;
            float ny = v.y / v.w;
            minX = Math.min(minX, nx);
            maxX = Math.max(maxX, nx);
            minY = Math.min(minY, ny);
            maxY = Math.max(maxY, ny);
         }
      }

      minX = Math.max(minX, -1.0F);
      minY = Math.max(minY, -1.0F);
      maxX = Math.min(maxX, 1.0F);
      maxY = Math.min(maxY, 1.0F);
      if (!(minX >= maxX) && !(minY >= maxY)) {
         int pad = 12;
         int x = Math.max(0, (int)Math.floor((minX * 0.5 + 0.5) * width) - pad);
         int y = Math.max(0, (int)Math.floor((minY * 0.5 + 0.5) * height) - pad);
         int x2 = Math.min(width, (int)Math.ceil((maxX * 0.5 + 0.5) * width) + pad);
         int y2 = Math.min(height, (int)Math.ceil((maxY * 0.5 + 0.5) * height) + pad);
         return x2 > x && y2 > y ? new int[]{x, y, x2 - x, y2 - y} : null;
      } else {
         return null;
      }
   }

   private static void ensure(RenderTarget main) {
      if (target == null) {
         target = new TextureTarget(main.width, main.height, false, Minecraft.ON_OSX);
         target.setClearColor(0.0F, 0.0F, 0.0F, 0.0F);
      } else if (target.width != main.width || target.height != main.height) {
         target.resize(main.width, main.height, Minecraft.ON_OSX);
      }

      if (triangle == null) {
         BufferBuilder builder = new BufferBuilder(64);
         builder.begin(Mode.TRIANGLES, DefaultVertexFormat.POSITION);
         builder.vertex(-1.0, -1.0, 0.0).endVertex();
         builder.vertex(3.0, -1.0, 0.0).endVertex();
         builder.vertex(-1.0, 3.0, 0.0).endVertex();
         triangle = new VertexBuffer(Usage.STATIC);
         triangle.bind();
         triangle.upload(builder.end());
         VertexBuffer.unbind();
      }

      if (sourceTexture == 0) {
         sourceTexture = GlStateManager._genTexture();
         GlStateManager._bindTexture(sourceTexture);
         GlStateManager._texParameter(3553, 10241, 9728);
         GlStateManager._texParameter(3553, 10240, 9728);
         GlStateManager._texParameter(3553, 10242, 33071);
         GlStateManager._texParameter(3553, 10243, 33071);
         GlStateManager._texImage2D(3553, 0, 34836, 4, 32, 0, 6408, 5126, null);
      }
   }

   private static void upload(List<HeatHazeSources.Source> sources) {
      TEXELS.clear();

      for (HeatHazeSources.Source s : sources) {
         TEXELS.put((float)(s.a().x() - camera.x))
            .put((float)(s.a().y() - camera.y))
            .put((float)(s.a().z() - camera.z))
            .put((float)s.ra());
         TEXELS.put((float)(s.b().x() - camera.x))
            .put((float)(s.b().y() - camera.y))
            .put((float)(s.b().z() - camera.z))
            .put((float)s.rb());
         TEXELS.put((float)s.flow().x()).put((float)s.flow().y()).put((float)s.flow().z()).put((float)s.strength());
         TEXELS.put((float)s.frequency()).put((float)s.fadeIn()).put((float)s.fadeOut()).put(0.0F);
      }

      TEXELS.flip();
      if (--unpackAsk <= 0) {
         unpackAsk = 30;
         unpackBound = GL11.glGetInteger(35055);
      }

      int unpack = unpackBound;
      if (unpack != 0) {
         GL15.glBindBuffer(35052, 0);
      }

      GlStateManager._bindTexture(sourceTexture);
      GlStateManager._pixelStore(3314, 0);
      GlStateManager._pixelStore(3316, 0);
      GlStateManager._pixelStore(3315, 0);
      GlStateManager._pixelStore(3317, 4);
      GL11.glTexSubImage2D(3553, 0, 0, 0, 4, sources.size(), 6408, 5126, TEXELS);
      GlStateManager._bindTexture(0);
      if (unpack != 0) {
         GL15.glBindBuffer(35052, unpack);
      }
   }

   private static void copyBack(int[] box, RenderTarget to) {
      if (hardwareBlit) {
         GlStateManager._glBindFramebuffer(36008, target.frameBufferId);
         GlStateManager._glBindFramebuffer(36009, to.frameBufferId);
         if (!blitVerified) {
            while (GL11.glGetError() != 0) {
            }
         }

         GL30.glBlitFramebuffer(box[0], box[1], box[0] + box[2], box[1] + box[3], box[0], box[1], box[0] + box[2], box[1] + box[3], 16384, 9728);
         int error = blitVerified ? 0 : GL11.glGetError();
         GlStateManager._glBindFramebuffer(36160, 0);
         if (error == 0) {
            blitVerified = true;
            return;
         }

         hardwareBlit = false;
         LOGGER.warn("IVF heat haze: the hardware copy was refused (GL error 0x{}), a shader copy is used instead", Integer.toHexString(error));
      }

      if (copy == null) {
         throw new IllegalStateException("No copy shader");
      } else {
         to.bindWrite(true);
         copy.setSampler("Source", target.getColorTextureId());
         copy.apply();
         triangle.bind();
         triangle.draw();
         VertexBuffer.unbind();
         copy.clear();
      }
   }

   @EventBusSubscriber(
      modid = "ivf",
      value = {Dist.CLIENT},
      bus = Bus.MOD
   )
   public static final class Setup {
      private Setup() {
      }

      @SubscribeEvent
      public static void shaders(RegisterShadersEvent event) throws IOException {
         event.registerShader(
            new ShaderInstance(event.getResourceProvider(), new ResourceLocation("ivf", "heat_haze"), DefaultVertexFormat.POSITION), s -> {
               HeatHaze.shader = s;
               HeatHaze.broken = false;
            }
         );
         event.registerShader(
            new ShaderInstance(event.getResourceProvider(), new ResourceLocation("ivf", "headlight_copy"), DefaultVertexFormat.POSITION),
            s -> HeatHaze.copy = s
         );
      }

      @SubscribeEvent
      public static void reload(RegisterClientReloadListenersEvent event) {
         event.registerReloadListener((ResourceManagerReloadListener)manager -> HeatHaze.release());
      }
   }
}
