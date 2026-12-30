package ivf.forge.client.particle;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferVertexConsumer;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import ivf.forge.client.IrisCompat;
import ivf.forge.mixin.BufferBuilderFormatAccess;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import org.lwjgl.system.MemoryUtil;

final class SourceParticleModelVertices {
   private static final ByteBuffer DATA = ByteBuffer.allocateDirect(1179648).order(ByteOrder.nativeOrder());
   private static final long ADDRESS = MemoryUtil.memAddress(DATA);
   private static BufferBuilder pending;
   private static int bytes;
   static boolean enabled = true;

   private SourceParticleModelVertices() {
   }

   static void flush() {
      if (pending != null && bytes > 0) {
         DATA.position(0).limit(bytes);
         pending.putBulkData(DATA);
         DATA.clear();
         bytes = 0;
      }

      pending = null;
   }

   static boolean appendPack(VertexConsumer output, float[] vertices, double[] uv, int[] order, float r, float g, float b, float alpha, int light) {
      if (enabled && output instanceof BufferBuilder builder && ((BufferBuilderFormatAccess)builder).ivfFormat() == DefaultVertexFormat.PARTICLE) {
         if (pending != builder) {
            flush();
         }

         int rgba = (int)(r * 255.0F) & 0xFF | ((int)(g * 255.0F) & 0xFF) << 8 | ((int)(b * 255.0F) & 0xFF) << 16 | ((int)(alpha * 255.0F) & 0xFF) << 24;
         if (ByteOrder.nativeOrder() != ByteOrder.LITTLE_ENDIAN) {
            rgba = Integer.reverseBytes(rgba);
         }

         for (int triangle : order) {
            for (int j = 0; j < 4; j++) {
               if (bytes + 28 > DATA.capacity()) {
                  flush();
               }

               pending = builder;
               int index = triangle * 3 + Math.min(j, 2);
               int at = index * 6;
               int tex = index * 8;
               long p = ADDRESS + bytes;
               MemoryUtil.memPutFloat(p, vertices[at]);
               MemoryUtil.memPutFloat(p + 4L, vertices[at + 1]);
               MemoryUtil.memPutFloat(p + 8L, vertices[at + 2]);
               MemoryUtil.memPutFloat(p + 12L, (float)uv[tex + 6]);
               MemoryUtil.memPutFloat(p + 16L, (float)uv[tex + 7]);
               MemoryUtil.memPutInt(p + 20L, rgba);
               MemoryUtil.memPutShort(p + 24L, (short)light);
               MemoryUtil.memPutShort(p + 26L, (short)(light >> 16));
               bytes += 28;
            }
         }

         return true;
      } else {
         return false;
      }
   }

   static boolean append(VertexConsumer output, float[] vertices, double[] uv, int[] order, float r, float g, float b, float alpha, int overlay, int light) {
      if (enabled
         && !IrisCompat.shaderPackInUse()
         && output instanceof BufferBuilder builder
         && ((BufferBuilderFormatAccess)builder).ivfFormat() == DefaultVertexFormat.NEW_ENTITY) {
         if (pending != builder) {
            flush();
         }

         int rgba = (int)(r * 255.0F) & 0xFF | ((int)(g * 255.0F) & 0xFF) << 8 | ((int)(b * 255.0F) & 0xFF) << 16 | ((int)(alpha * 255.0F) & 0xFF) << 24;
         if (ByteOrder.nativeOrder() != ByteOrder.LITTLE_ENDIAN) {
            rgba = Integer.reverseBytes(rgba);
         }

         for (int triangle : order) {
            for (int j = 0; j < 4; j++) {
               if (bytes + 36 > DATA.capacity()) {
                  flush();
               }

               pending = builder;
               int index = triangle * 3 + Math.min(j, 2);
               int at = index * 6;
               int tex = index * 8;
               long p = ADDRESS + bytes;
               MemoryUtil.memPutFloat(p, vertices[at]);
               MemoryUtil.memPutFloat(p + 4L, vertices[at + 1]);
               MemoryUtil.memPutFloat(p + 8L, vertices[at + 2]);
               MemoryUtil.memPutInt(p + 12L, rgba);
               MemoryUtil.memPutFloat(p + 16L, (float)uv[tex + 6]);
               MemoryUtil.memPutFloat(p + 20L, (float)uv[tex + 7]);
               MemoryUtil.memPutShort(p + 24L, (short)overlay);
               MemoryUtil.memPutShort(p + 26L, (short)(overlay >> 16));
               MemoryUtil.memPutShort(p + 28L, (short)light);
               MemoryUtil.memPutShort(p + 30L, (short)(light >> 16));
               MemoryUtil.memPutByte(p + 32L, BufferVertexConsumer.normalIntValue(vertices[at + 3]));
               MemoryUtil.memPutByte(p + 33L, BufferVertexConsumer.normalIntValue(vertices[at + 4]));
               MemoryUtil.memPutByte(p + 34L, BufferVertexConsumer.normalIntValue(vertices[at + 5]));
               MemoryUtil.memPutByte(p + 35L, (byte)0);
               bytes += 36;
            }
         }

         return true;
      } else {
         return false;
      }
   }
}
