package me.cortex.voxy.client.core.model.bakery;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.systems.RenderSystem.AutoStorageIndexBuffer;
import java.nio.ByteBuffer;
import me.cortex.voxy.client.core.gl.GlBuffer;
import me.cortex.voxy.client.core.gl.GlVertexArray;
import me.cortex.voxy.client.core.gl.shader.Shader;
import me.cortex.voxy.client.core.gl.shader.ShaderType;
import me.cortex.voxy.client.core.rendering.util.UploadStream;
import net.minecraft.client.renderer.texture.AbstractTexture;
import com.mojang.blaze3d.vertex.BufferBuilder.RenderedBuffer;
import com.mojang.blaze3d.vertex.VertexFormat.IndexType;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL33;
import org.lwjgl.opengl.GL42;
import org.lwjgl.opengl.GL45;
import org.lwjgl.system.MemoryUtil;

public class BudgetBufferRenderer {
   public static final int VERTEX_FORMAT_SIZE = 24;
   private static final Shader bakeryShader = Shader.make()
      .add(ShaderType.VERTEX, "voxy:bakery/position_tex.vsh")
      .add(ShaderType.FRAGMENT, "voxy:bakery/position_tex.fsh")
      .compile();
   private static final GlBuffer indexBuffer;
   private static final int STRIDE = 24;
   private static final GlVertexArray VA;
   private static GlBuffer immediateBuffer;
   private static int quadCount;

   public static void init() {
   }

   public static void drawFast(RenderedBuffer buffer, AbstractTexture tex, Matrix4f matrix) {
      if (buffer.drawState().mode() != Mode.QUADS) {
         throw new IllegalStateException("Fast only supports quads");
      } else {
         ByteBuffer buff = buffer.vertexBuffer();
         int size = buff.remaining();
         if (size % 24 != 0) {
            throw new IllegalStateException();
         } else {
            size /= 24;
            if (size % 4 != 0) {
               throw new IllegalStateException();
            } else {
               size /= 4;
               setup(MemoryUtil.memAddress(buff), size, tex.getId());
               buffer.release();
               render(matrix);
            }
         }
      }
   }

   public static void setup(long dataPtr, int quads, int texId) {
      if (quads == 0) {
         throw new IllegalStateException();
      } else {
         quadCount = quads;
         long size = (long)quads * 4L * 24L;
         if (immediateBuffer == null || immediateBuffer.size() < size) {
            if (immediateBuffer != null) {
               immediateBuffer.free();
            }

            immediateBuffer = new GlBuffer(size * 2L);
            VA.bindBuffer(immediateBuffer.id);
         }

         long ptr = UploadStream.INSTANCE.upload(immediateBuffer, 0L, size);
         MemoryUtil.memCopy(dataPtr, ptr, size);
         UploadStream.INSTANCE.commit();
         bakeryShader.bind();
         VA.bind();
         GL42.glMemoryBarrier(1);
         GL33.glBindSampler(0, 0);
         GL45.glBindTextureUnit(0, texId);
      }
   }

   public static void render(Matrix4f matrix) {
      GL20.glUniformMatrix4fv(1, false, matrix.get(new float[16]));
      GL11.glDrawElements(4, quadCount * 2 * 3, 5123, 0L);
   }

   static {
      AutoStorageIndexBuffer i = RenderSystem.getSequentialBuffer(Mode.QUADS);
      i.bind(24576);
      int id = i.name;
      if (i.type() != IndexType.SHORT) {
         throw new IllegalStateException();
      } else {
         indexBuffer = new GlBuffer(49152L);
         GL45.glCopyNamedBufferSubData(id, indexBuffer.id, 0L, 0L, 49152L);
         VA = new GlVertexArray().setStride(24).setF(0, 5126, 4, 0).setF(1, 5126, 2, 16).bindElementBuffer(indexBuffer.id);
      }
   }
}
