package ivf.forge.client;

import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.shaders.FogShape;
import com.mojang.blaze3d.shaders.Uniform;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.render.scene.RenderAssembly;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.lwjgl.opengl.GL31;
import org.slf4j.LoggerFactory;

final class ForgeModelDraw {
   private static final String[] SAMPLERS = new String[12];
   private static final Matrix4f VIEW;
   private static final Matrix3f NORMAL;
   private static final Quaternionf ROTATION;
   private static final float[] INSTANCE_VIEW;
   private static final float[] INSTANCE_NORMAL;
   static boolean instances;
   static long instanceDraws;
   private static boolean warnedMissingShader;

   private ForgeModelDraw() {
   }

   static void draw(List<RenderAssembly.Draw> draws, PoseStack stack, Vec3 renderAnchor, Matrix4f projection, int packedLight, boolean preview) {
      draw(draws, stack, renderAnchor, projection, packedLight, preview, true);
   }

   static void draw(List<RenderAssembly.Draw> draws, PoseStack stack, Vec3 renderAnchor, Matrix4f projection, int packedLight, boolean preview, boolean batch) {
      RenderSystem.assertOnRenderThread();
      ForgeModelResources resources = ForgeModelResources.get();
      RenderAssembly.Material active = null;
      RenderType activeType = null;
      ShaderInstance activeShader = null;
      Uniform normalUniform = null;
      Pose pose = stack.last();

      try {
         int index = 0;

         while (true) {
            if (index >= draws.size()) {
               return;
            }

            RenderAssembly.Draw draw = draws.get(index);
            int end = index + 1;
            if (batch && draw.binding().material().pass() != RenderAssembly.Pass.TRANSLUCENT) {
               while (end < draws.size() && sameTransform(draw, draws.get(end))) {
                  end++;
               }
            }

            int stride = end - index;
            int count = 1;
            if (batch && instances && IvfClientEvents.instanceShader() != null && draw.binding().material().pass() != RenderAssembly.Pass.TRANSLUCENT) {
               while (count < 16 && sameGeometry(draws, index, end, index + count * stride)) {
                  count++;
               }
            }

            RenderAssembly.Material material = draw.binding().material();
            RenderType type = IvfRenderTypes.forMaterial(material);
            ShaderInstance shader = count > 1 ? IvfClientEvents.instanceShader() : IvfClientEvents.shader(material.pass() == RenderAssembly.Pass.TRANSLUCENT);
            if (shader == null) {
               if (!warnedMissingShader) {
                  warnedMissingShader = true;
                  LoggerFactory.getLogger(ForgeModelDraw.class).warn("IVF model shader not loaded; skipping model draws");
               }
               break;
            }

            VertexBuffer buffer = resources.buffer(draws, index, end);
            if (!material.equals(active) || shader != activeShader) {
               release(activeShader);
               if (activeType != null) {
                  activeType.clearRenderState();
               }

               type.setupRenderState();
               activeType = type;
               active = material;
               activeShader = shader;
               beginBatch(shader, projection, material, packedLight, preview);
               normalUniform = shader.getUniform("NormalMat");
            }

            for (int instance = 0; instance < count; instance++) {
               RenderAssembly.Draw placed = draws.get(index + instance * stride);
               Vec3 delta = placed.relativePosition(renderAnchor);
               Quat q = placed.rotation();
               ROTATION.set((float)q.x(), (float)q.y(), (float)q.z(), (float)q.w());
               float scale = (float)draw.binding().scale();
               VIEW.set(pose.pose()).translate((float)delta.x(), (float)delta.y(), (float)delta.z()).rotate(ROTATION).scale(scale, scale, scale);
               NORMAL.set(pose.normal()).rotate(ROTATION);
               if (count > 1) {
                  VIEW.get(INSTANCE_VIEW, instance * 16);
                  NORMAL.get(INSTANCE_NORMAL, instance * 9);
               }
            }

            if (count > 1) {
               Uniform viewUniform = shader.getUniform("InstanceModelView");
               Uniform normals = shader.getUniform("InstanceNormal");
               viewUniform.set(INSTANCE_VIEW);
               viewUniform.upload();
               normals.set(INSTANCE_NORMAL);
               normals.upload();
               int vertices = 0;

               for (int i = index; i < end; i++) {
                  RenderAssembly.Binding b = draws.get(i).binding();
                  vertices += b.model().meshes().get(b.mesh()).vertices().size();
               }

               buffer.bind();
               GL31.glDrawArraysInstanced(4, 0, vertices, count);
               instanceDraws++;
            } else {
               shader.MODEL_VIEW_MATRIX.set(VIEW);
               shader.MODEL_VIEW_MATRIX.upload();
               if (normalUniform != null) {
                  normalUniform.set(NORMAL);
                  normalUniform.upload();
               }

               buffer.bind();
               buffer.draw();
            }

            index += stride * count;
         }
      } finally {
         VertexBuffer.unbind();
         release(activeShader);
         if (activeType != null) {
            activeType.clearRenderState();
         }
      }
   }

   static boolean sameGeometry(List<RenderAssembly.Draw> draws, int from, int end, int next) {
      int size = end - from;
      if (next + size > draws.size()) {
         return false;
      } else {
         RenderAssembly.Binding a = draws.get(from).binding();
         RenderAssembly.Binding b = draws.get(next).binding();
         if (a.model() == b.model() && a.scale() == b.scale() && a.material().equals(b.material())) {
            for (int i = 0; i < size; i++) {
               RenderAssembly.Binding expected = draws.get(from + i).binding();
               RenderAssembly.Binding actual = draws.get(next + i).binding();
               if (expected.mesh() != actual.mesh() || !sameTransform(draws.get(next), draws.get(next + i))) {
                  return false;
               }
            }

            return true;
         } else {
            return false;
         }
      }
   }

   static boolean sameTransform(RenderAssembly.Draw a, RenderAssembly.Draw b) {
      return a.binding().model() == b.binding().model()
         && a.binding().scale() == b.binding().scale()
         && a.binding().material().equals(b.binding().material())
         && a.position().equals(b.position())
         && a.rotation().equals(b.rotation());
   }

   static int batchCount(List<RenderAssembly.Draw> draws) {
      int count = 0;

      for (int i = 0; i < draws.size(); count++) {
         RenderAssembly.Draw first = draws.get(i++);
         if (first.binding().material().pass() != RenderAssembly.Pass.TRANSLUCENT) {
            while (i < draws.size() && sameTransform(first, draws.get(i))) {
               i++;
            }
         }
      }

      return count;
   }

   static void beginBatch(ShaderInstance shader, Matrix4f projection, RenderAssembly.Material material, int packedLight, boolean preview) {
      for (int i = 0; i < SAMPLERS.length; i++) {
         shader.setSampler(SAMPLERS[i], RenderSystem.getShaderTexture(i));
      }

      if (shader.PROJECTION_MATRIX != null) {
         shader.PROJECTION_MATRIX.set(projection);
      }

      if (shader.COLOR_MODULATOR != null) {
         shader.COLOR_MODULATOR.set(RenderSystem.getShaderColor());
      }

      if (shader.FOG_START != null) {
         shader.FOG_START.set(RenderSystem.getShaderFogStart());
      }

      if (shader.FOG_END != null) {
         shader.FOG_END.set(RenderSystem.getShaderFogEnd());
      }

      if (shader.FOG_COLOR != null) {
         shader.FOG_COLOR.set(RenderSystem.getShaderFogColor());
      }

      if (shader.FOG_SHAPE != null) {
         FogShape fog = RenderSystem.getShaderFogShape();
         shader.FOG_SHAPE.set(fog.getIndex());
      }

      if (shader.GAME_TIME != null) {
         shader.GAME_TIME.set(RenderSystem.getShaderGameTime());
      }

      if (shader.SCREEN_SIZE != null) {
         Window window = Minecraft.getInstance().getWindow();
         shader.SCREEN_SIZE.set(window.getWidth(), window.getHeight());
      }

      RenderSystem.setupShaderLights(shader);
      shader.safeGetUniform("LightCoords").set((float)(packedLight & 65535), (float)(packedLight >>> 16 & 65535));
      shader.safeGetUniform("Emissive").set(material.emissive() ? 1.0F : 0.0F);
      shader.safeGetUniform("Preview").set(preview ? 1.0F : 0.0F);
      shader.safeGetUniform("AlphaCutoff").set(material.pass() == RenderAssembly.Pass.TRANSLUCENT ? 0.001F : 0.1F);
      shader.apply();
   }

   private static void release(ShaderInstance shader) {
      if (shader != null) {
         shader.clear();
      }
   }

   static {
      for (int i = 0; i < SAMPLERS.length; i++) {
         SAMPLERS[i] = "Sampler" + i;
      }

      VIEW = new Matrix4f();
      NORMAL = new Matrix3f();
      ROTATION = new Quaternionf();
      INSTANCE_VIEW = new float[256];
      INSTANCE_NORMAL = new float[144];
      instances = true;
   }
}
