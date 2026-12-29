package me.cortex.voxy.client.core.model.bakery;

import me.cortex.voxy.client.core.gl.GlFramebuffer;
import me.cortex.voxy.client.core.gl.GlTexture;
import me.cortex.voxy.client.core.gl.shader.Shader;
import me.cortex.voxy.client.core.gl.shader.ShaderType;
import org.lwjgl.opengl.ARBDirectStateAccess;
import org.lwjgl.opengl.ARBShaderImageLoadStore;
import org.lwjgl.opengl.GL43;
import org.lwjgl.opengl.GL45;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

public class GlViewCapture {
   private final int width;
   private final int height;
   private final GlTexture colourTex;
   private final GlTexture depthTex;
   private final GlTexture stencilTex;
   private final GlTexture metaTex;
   final GlFramebuffer framebuffer;
   private final Shader copyOutShader;

   public GlViewCapture(int width, int height) {
      this.width = width;
      this.height = height;
      this.metaTex = new GlTexture().store(33334, 1, width * 3, height * 2).name("ModelBakeryMetadata");
      this.colourTex = new GlTexture().store(32856, 1, width * 3, height * 2).name("ModelBakeryColour");
      this.depthTex = new GlTexture().store(35056, 1, width * 3, height * 2).name("ModelBakeryDepth");
      ARBDirectStateAccess.glTextureParameteri(this.depthTex.id, 37098, 6401);
      this.stencilTex = this.depthTex.createView();
      ARBDirectStateAccess.glTextureParameteri(this.depthTex.id, 37098, 6402);
      this.framebuffer = new GlFramebuffer()
         .bind(36064, this.colourTex)
         .bind(36065, this.metaTex)
         .setDrawBuffers(36064, 36065)
         .bind(33306, this.depthTex)
         .verify()
         .name("ModelFramebuffer");
      ARBDirectStateAccess.glTextureParameteri(this.stencilTex.id, 37098, 6401);
      ARBDirectStateAccess.glTextureParameteri(this.stencilTex.id, 10240, 9728);
      ARBDirectStateAccess.glTextureParameteri(this.stencilTex.id, 10241, 9728);
      ARBDirectStateAccess.glTextureParameteri(this.metaTex.id, 10240, 9728);
      ARBDirectStateAccess.glTextureParameteri(this.metaTex.id, 10241, 9728);
      this.copyOutShader = Shader.makeAuto()
         .define("WIDTH", width)
         .define("HEIGHT", height)
         .define("COLOUR_IN_BINDING", 0)
         .define("DEPTH_IN_BINDING", 1)
         .define("STENCIL_IN_BINDING", 2)
         .define("META_IN_BINDING", 3)
         .define("BUFFER_OUT_BINDING", 4)
         .add(ShaderType.COMPUTE, "voxy:bakery/bufferreorder.comp")
         .compile()
         .name("ModelBakeryOut")
         .texture("META_IN_BINDING", 0, this.metaTex)
         .texture("COLOUR_IN_BINDING", 0, this.colourTex)
         .texture("DEPTH_IN_BINDING", 0, this.depthTex)
         .texture("STENCIL_IN_BINDING", 0, this.stencilTex);
   }

   public void emitToStream(int buffer, int offset) {
      this.copyOutShader.bind();
      GL43.glBindBufferRange(37074, 4, buffer, (long)offset, (long)this.width * 3L * (long)this.height * 2L * 4L * 2L);
      ARBShaderImageLoadStore.glMemoryBarrier(1440);
      GL43.glDispatchCompute(3, 2, 1);
      GL43.glBindBufferRange(37074, 4, 0, 0L, 4L);
   }

   public void clear() {
      MemoryStack stack = MemoryStack.stackPush();

      try {
         long ptr = stack.nmalloc(16);
         MemoryUtil.memPutLong(ptr, 0L);
         MemoryUtil.memPutLong(ptr + 8L, 0L);
         ARBDirectStateAccess.nglClearNamedFramebufferfv(this.framebuffer.id, 6144, 0, ptr);
         ARBDirectStateAccess.nglClearNamedFramebufferuiv(this.framebuffer.id, 6144, 1, ptr);
      } catch (Throwable var5) {
         if (stack != null) {
            try {
               stack.close();
            } catch (Throwable var4) {
               var5.addSuppressed(var4);
            }
         }

         throw var5;
      }

      if (stack != null) {
         stack.close();
      }

      GL45.glClearNamedFramebufferfi(this.framebuffer.id, 34041, 0, 1.0F, 0);
   }

   public void free() {
      this.framebuffer.free();
      this.colourTex.free();
      this.stencilTex.free();
      this.depthTex.free();
      this.metaTex.free();
      this.copyOutShader.free();
   }
}
