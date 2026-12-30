package ivf.forge.client.particle;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import ivf.forge.mixin.BufferBuilderFormatAccess;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import org.lwjgl.system.MemoryUtil;

final class SourceParticleVertices {
   private static final ByteBuffer QUAD = ByteBuffer.allocateDirect(917504).order(ByteOrder.nativeOrder());
   private static final long ADDRESS = MemoryUtil.memAddress(QUAD);
   private static BufferBuilder pending;
   private static int bytes;
   private static boolean active;
   static boolean enabled = true;

   private SourceParticleVertices() {
   }

   static void begin() {
      flush();
      active = true;
   }

   static void end() {
      flush();
      active = false;
   }

   static void flush() {
      if (pending != null && bytes > 0) {
         QUAD.position(0).limit(bytes);
         pending.putBulkData(QUAD);
         QUAD.clear();
         bytes = 0;
      }

      pending = null;
   }

   static boolean sprite(
      VertexConsumer output, Vec3 center, Quat q, double scale, float u0, float u1, float v0, float v1, float r, float g, float b, float alpha, int light
   ) {
      return sprite(output, center, q.x(), q.y(), q.z(), q.w(), scale, u0, u1, v0, v1, r, g, b, alpha, light);
   }

   static boolean sprite(
      VertexConsumer output,
      Vec3 center,
      double qx,
      double qy,
      double qz,
      double qw,
      double scale,
      float u0,
      float u1,
      float v0,
      float v1,
      float r,
      float g,
      float b,
      float alpha,
      int light
   ) {
      if (PackParticleSprites.active()) {
         PackParticleSprites.append(center, qx, qy, qz, qw, scale, u0, u1, v0, v1, r, g, b, alpha, light);
         return true;
      } else if (enabled && output instanceof BufferBuilder builder && ((BufferBuilderFormatAccess)builder).ivfFormat() == DefaultVertexFormat.PARTICLE) {
         if (pending != builder || bytes + 112 > QUAD.capacity()) {
            flush();
         }

         pending = builder;
         int rgba = (int)(r * 255.0F) & 0xFF | ((int)(g * 255.0F) & 0xFF) << 8 | ((int)(b * 255.0F) & 0xFF) << 16 | ((int)(alpha * 255.0F) & 0xFF) << 24;
         if (ByteOrder.nativeOrder() != ByteOrder.LITTLE_ENDIAN) {
            rgba = Integer.reverseBytes(rgba);
         }

         for (int i = 3; i >= 0; i--) {
            double vx = (i >= 2 ? 0.5 : -0.5) * scale;
            double vy = (i != 0 && i != 3 ? 0.5 : -0.5) * scale;
            double tx = (qy * 0.0 - qz * vy) * 2.0;
            double ty = (qz * vx - qx * 0.0) * 2.0;
            double tz = (qx * vy - qy * vx) * 2.0;
            long at = ADDRESS + bytes;
            MemoryUtil.memPutFloat(at, (float)(center.x() + (vx + tx * qw + (qy * tz - qz * ty))));
            MemoryUtil.memPutFloat(at + 4L, (float)(center.y() + (vy + ty * qw + (qz * tx - qx * tz))));
            MemoryUtil.memPutFloat(at + 8L, (float)(center.z() + (0.0 + tz * qw + (qx * ty - qy * tx))));
            MemoryUtil.memPutFloat(at + 12L, i >= 2 ? u0 : u1);
            MemoryUtil.memPutFloat(at + 16L, i != 0 && i != 3 ? v0 : v1);
            MemoryUtil.memPutInt(at + 20L, rgba);
            MemoryUtil.memPutShort(at + 24L, (short)light);
            MemoryUtil.memPutShort(at + 26L, (short)(light >> 16));
            bytes += 28;
         }

         if (!active) {
            flush();
         }

         return true;
      } else {
         return false;
      }
   }
}
