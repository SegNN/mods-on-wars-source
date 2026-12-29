package me.cortex.voxy.client.core.model.bakery;

import me.cortex.voxy.common.util.MemoryBuffer;
import net.minecraft.client.renderer.RenderType;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.block.model.BakedQuad;
import org.lwjgl.system.MemoryUtil;

public final class ReuseVertexConsumer implements VertexConsumer {
   public static final int VERTEX_FORMAT_SIZE = 24;
   private MemoryBuffer buffer = new MemoryBuffer(8192L);
   private long ptr;
   private int count;
   private int defaultMeta;
   public boolean anyShaded;
   public boolean anyDarkendTex;
   public boolean anyDiscard;
   private final int globalOrMetadata;

   public ReuseVertexConsumer() {
      this(0);
   }

   public ReuseVertexConsumer(int globalOrMetadata) {
      this.reset();
      this.globalOrMetadata = globalOrMetadata;
   }

   public ReuseVertexConsumer setDefaultMeta(int meta) {
      this.defaultMeta = meta;
      return this;
   }

   public int getDefaultMeta() {
      return this.defaultMeta;
   }

   public ReuseVertexConsumer vertex(double x, double y, double z) {
      this.ensureCanPut();
      this.ptr += 24L;
      this.count++;
      this.meta(this.defaultMeta | this.globalOrMetadata);
      MemoryUtil.memPutFloat(this.ptr, (float)x);
      MemoryUtil.memPutFloat(this.ptr + 4L, (float)y);
      MemoryUtil.memPutFloat(this.ptr + 8L, (float)z);
      return this;
   }

   public ReuseVertexConsumer meta(int metadata) {
      this.anyDiscard |= (metadata & 1) != 0;
      MemoryUtil.memPutInt(this.ptr + 12L, metadata);
      return this;
   }

   public ReuseVertexConsumer color(int red, int green, int blue, int alpha) {
      return this;
   }

   public ReuseVertexConsumer uv(float u, float v) {
      MemoryUtil.memPutFloat(this.ptr + 16L, u);
      MemoryUtil.memPutFloat(this.ptr + 20L, v);
      return this;
   }

   public ReuseVertexConsumer overlayCoords(int u, int v) {
      return this;
   }

   public ReuseVertexConsumer uv2(int u, int v) {
      return this;
   }

   public ReuseVertexConsumer normal(float x, float y, float z) {
      return this;
   }

   public ReuseVertexConsumer quad(BakedQuad quad, boolean forceSolid, RenderType layer) {
      int meta = 0;
      meta |= forceSolid ? 0 : (layer != RenderType.solid() ? 1 : 0);
      meta |= quad.isTinted() ? 4 : 0;
      return this.quad(quad, meta);
   }

   public ReuseVertexConsumer quad(BakedQuad quad, int metadata) {
      this.anyShaded = this.anyShaded | quad.isShade();
      this.anyDarkendTex |= false;
      this.ensureCanPut();
      int[] vertices = quad.getVertices();

      for (int i = 0; i < 4; i++) {
         int j = i * 8;
         this.vertex((double)Float.intBitsToFloat(vertices[j]), (double)Float.intBitsToFloat(vertices[j + 1]), (double)Float.intBitsToFloat(vertices[j + 2]));
         this.uv(Float.intBitsToFloat(vertices[j + 4]), Float.intBitsToFloat(vertices[j + 5]));
         this.meta(metadata | this.globalOrMetadata);
      }

      return this;
   }

   private void ensureCanPut() {
      if ((long)(this.count + 5) * 24L >= this.buffer.size) {
         long offset = this.ptr - this.buffer.address;
         MemoryBuffer newBuffer = new MemoryBuffer((long)(((int)(this.buffer.size * 2L) + 24 - 1) / 24 * 24));
         this.buffer.cpyTo(newBuffer.address);
         this.buffer.free();
         this.buffer = newBuffer;
         this.ptr = offset + newBuffer.address;
      }
   }

   public ReuseVertexConsumer reset() {
      this.anyShaded = false;
      this.anyDarkendTex = false;
      this.anyDiscard = false;
      this.defaultMeta = 0;
      this.count = 0;
      this.ptr = this.buffer.address - 24L;
      return this;
   }

   public void free() {
      this.ptr = 0L;
      this.count = 0;
      this.buffer.free();
      this.buffer = null;
   }

   public boolean isEmpty() {
      return this.count == 0;
   }

   public int quadCount() {
      if (this.count % 4 != 0) {
         throw new IllegalStateException();
      } else {
         return this.count / 4;
      }
   }

   public long getAddress() {
      return this.buffer.address;
   }

   public void defaultColor(int red, int green, int blue, int alpha) {
   }

   public void endVertex() {
   }

   public void unsetDefaultColor() {
   }
}
