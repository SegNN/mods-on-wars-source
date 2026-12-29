package me.cortex.voxy.client.core.rendering;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import me.cortex.voxy.client.core.AbstractRenderPipeline;
import me.cortex.voxy.client.core.gl.GlBuffer;
import me.cortex.voxy.client.core.gl.GlVertexArray;
import me.cortex.voxy.client.core.gl.shader.AutoBindingShader;
import me.cortex.voxy.client.core.gl.shader.Shader;
import me.cortex.voxy.client.core.gl.shader.ShaderLoader;
import me.cortex.voxy.client.core.gl.shader.ShaderType;
import me.cortex.voxy.client.core.rendering.util.SharedIndexBuffer;
import me.cortex.voxy.client.core.rendering.util.UploadStream;
import me.cortex.voxy.common.Logger;
import net.minecraft.client.Minecraft;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector3i;
import org.lwjgl.opengl.ARBDirectStateAccess;
import org.lwjgl.opengl.GL11C;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL31;
import org.lwjgl.opengl.GL42;
import org.lwjgl.system.MemoryUtil;

public class ChunkBoundRenderer {
   private static final int INIT_MAX_CHUNK_COUNT = 4096;
   private GlBuffer chunkPosBuffer = new GlBuffer(32768L);
   private final GlBuffer uniformBuffer = new GlBuffer(128L);
   private final Long2IntOpenHashMap chunk2idx = new Long2IntOpenHashMap(4096);
   private long[] idx2chunk = new long[4096];
   private final Shader rasterShader;
   private final LongOpenHashSet addQueue = new LongOpenHashSet();
   private final LongOpenHashSet remQueue = new LongOpenHashSet();
   private final AbstractRenderPipeline pipeline;

   public ChunkBoundRenderer(AbstractRenderPipeline pipeline) {
      this.chunk2idx.defaultReturnValue(-1);
      String vert = ShaderLoader.parse("voxy:chunkoutline/outline.vsh");
      String taa = pipeline.taaFunction("getTAA");
      if (taa != null) {
         this.pipeline = pipeline;
         vert = vert + "\n\n\n" + taa;
      } else {
         this.pipeline = null;
      }

      this.rasterShader = Shader.makeAuto()
         .addSource(ShaderType.VERTEX, vert)
         .defineIf("TAA", taa != null)
         .add(ShaderType.FRAGMENT, "voxy:chunkoutline/outline.fsh")
         .compile()
         .ubo(0, this.uniformBuffer)
         .ssbo(1, this.chunkPosBuffer);
   }

   public void addSection(long pos) {
      if (!this.remQueue.remove(pos)) {
         this.addQueue.add(pos);
      }
   }

   public void removeSection(long pos) {
      if (!this.addQueue.remove(pos)) {
         this.remQueue.add(pos);
      }
   }

   public void render(Viewport<?> viewport) {
      if (!this.remQueue.isEmpty()) {
         boolean wasEmpty = this.chunk2idx.isEmpty();
         this.remQueue.forEach(this::_remPos);
         this.remQueue.clear();
         if (this.chunk2idx.isEmpty() && !wasEmpty) {
            viewport.depthBoundingBuffer.clear(0.0F);
         }
      }

      if (!this.addQueue.isEmpty()) {
         this.addQueue.forEach(this::_addPos);
         this.addQueue.clear();
         UploadStream.INSTANCE.commit();
      }

      if (!this.chunk2idx.isEmpty()) {
         viewport.depthBoundingBuffer.clear(0.0F);
         long ptr = UploadStream.INSTANCE.upload(this.uniformBuffer, 0L, 128L);
         long var12 = ptr + 64L;
         float renderDistance = (float)(Minecraft.getInstance().options.getEffectiveRenderDistance() * 16);
         int bx = (int)viewport.cameraX;
         int by = (int)viewport.cameraY;
         int bz = (int)viewport.cameraZ;
         new Vector3i(bx, by, bz).getToAddress(var12);
         long var13 = var12 + 16L;
         Vector3f negInnerBlock = new Vector3f(
            (float)(viewport.cameraX - (double)bx), (float)(viewport.cameraY - (double)by), (float)(viewport.cameraZ - (double)bz)
         );
         negInnerBlock.getToAddress(var13);
         long var14 = var13 + 12L;
         viewport.MVP.translate(negInnerBlock.negate(), new Matrix4f()).getToAddress(ptr);
         MemoryUtil.memPutFloat(var14, renderDistance);
         ptr = var14 + 4L;
         UploadStream.INSTANCE.commit();
         GL11C.glFrontFace(2304);
         GL11C.glEnable(2884);
         GL11C.glEnable(2929);
         GL11C.glDepthFunc(516);
         GL30.glBindVertexArray(GlVertexArray.STATIC_VAO);
         viewport.depthBoundingBuffer.bind();
         this.rasterShader.bind();
         GL15.glBindBuffer(34963, SharedIndexBuffer.INSTANCE_BB_BYTE.id());
         if (this.pipeline != null) {
            this.pipeline.bindUniforms();
         }

         bx = this.chunk2idx.size();
         if (bx >= 32) {
            GL31.glDrawElementsInstanced(4, 1152, 5121, 0L, bx / 32);
         }

         if (bx % 32 != 0) {
            GL42.glDrawElementsInstancedBaseInstance(4, 36 * (bx % 32), 5121, 0L, 1, bx / 32 * 32);
         }

         GL11C.glFrontFace(2305);
         GL11C.glDepthFunc(515);
         GL11C.glEnable(2884);
         GL11C.glEnable(2929);
      }
   }

   private void _remPos(long pos) {
      int idx = this.chunk2idx.remove(pos);
      if (idx == -1) {
         Logger.warn("Chunk not in map: " + pos);
      } else if (idx != this.chunk2idx.size()) {
         if (this.idx2chunk[idx] != pos) {
            throw new IllegalStateException();
         } else {
            long ePos = this.idx2chunk[this.chunk2idx.size()];
            if (this.chunk2idx.put(ePos, idx) == -1) {
               throw new IllegalStateException();
            } else {
               this.idx2chunk[idx] = ePos;
               this.put(idx, ePos);
            }
         }
      }
   }

   private void _addPos(long pos) {
      if (this.chunk2idx.containsKey(pos)) {
         Logger.warn("Chunk already in map: " + pos);
      } else {
         this.ensureSize1();
         int idx = this.chunk2idx.size();
         this.chunk2idx.put(pos, idx);
         this.idx2chunk[idx] = pos;
         this.put(idx, pos);
      }
   }

   private void ensureSize1() {
      if (this.chunk2idx.size() >= this.idx2chunk.length) {
         UploadStream.INSTANCE.commit();
         int size = (int)((double)this.idx2chunk.length * 1.5);
         Logger.info("Resizing chunk position buffer to: " + size);
         GlBuffer old = this.chunkPosBuffer;
         this.chunkPosBuffer = new GlBuffer((long)size * 8L);
         ARBDirectStateAccess.glCopyNamedBufferSubData(old.id, this.chunkPosBuffer.id, 0L, 0L, old.size());
         old.free();
         long[] old2 = this.idx2chunk;
         this.idx2chunk = new long[size];
         System.arraycopy(old2, 0, this.idx2chunk, 0, old2.length);
         ((AutoBindingShader)this.rasterShader).ssbo(1, this.chunkPosBuffer);
      }
   }

   private void put(int idx, long pos) {
      long ptr2 = UploadStream.INSTANCE.upload(this.chunkPosBuffer, 8L * (long)idx, 8L);
      MemoryUtil.memPutInt(ptr2, (int)(pos & 4294967295L));
      ptr2 += 4L;
      MemoryUtil.memPutInt(ptr2, (int)(pos >>> 32 & 4294967295L));
   }

   public void reset() {
      this.chunk2idx.clear();
   }

   public void free() {
      this.rasterShader.free();
      this.uniformBuffer.free();
      this.chunkPosBuffer.free();
   }
}
