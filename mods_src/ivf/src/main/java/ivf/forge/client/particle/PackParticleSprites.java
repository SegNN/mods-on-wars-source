package ivf.forge.client.particle;

import com.mojang.blaze3d.platform.GlStateManager.DestFactor;
import com.mojang.blaze3d.platform.GlStateManager.SourceFactor;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import ivf.forge.client.IrisCompat;
import ivf.physics.math.Vec3;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.joml.Vector3f;
import org.lwjgl.system.MemoryUtil;

final class PackParticleSprites {
   private static final int QUAD = 112;
   private static ByteBuffer kept = buffer(1024);
   private static ByteBuffer sent = buffer(1024);
   private static boolean[] additive = new boolean[1024];
   private static final List<Vector3f> POINTS = new ArrayList<>();
   private static Vector3f[] centers = new Vector3f[0];
   private static int size;
   private static boolean active;
   private static boolean mark;

   private PackParticleSprites() {
   }

   static boolean active() {
      return active;
   }

   static void begin() {
      active = true;
      size = 0;
      mark = IrisCompat.additiveMark();
   }

   private static ByteBuffer buffer(int quads) {
      return ByteBuffer.allocateDirect(quads * 112).order(ByteOrder.nativeOrder());
   }

   static void append(
      Vec3 p,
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
      if (size == additive.length) {
         ByteBuffer more = buffer(size * 2);
         kept.position(0).limit(size * 112);
         more.put(kept);
         more.clear();
         kept = more;
         sent = buffer(size * 2);
         additive = Arrays.copyOf(additive, size * 2);
      }

      if (size == POINTS.size()) {
         POINTS.add(new Vector3f());
      }

      boolean flash = (light & 256) != 0;
      additive[size] = flash;
      int shown = mark ? light : light & -257;
      int rgba = (int)(r * 255.0F) & 0xFF | ((int)(g * 255.0F) & 0xFF) << 8 | ((int)(b * 255.0F) & 0xFF) << 16 | ((int)(alpha * 255.0F) & 0xFF) << 24;
      long at = MemoryUtil.memAddress0(kept) + size * 112L;
      float x0 = 0.0F;
      float y0 = 0.0F;
      float z0 = 0.0F;

      for (int k = 0; k < 4; at += 28L) {
         int i = 3 - k;
         double x = (i >= 2 ? 0.5 : -0.5) * scale;
         double y = (i != 0 && i != 3 ? 0.5 : -0.5) * scale;
         double tx = -qz * y * 2.0;
         double ty = qz * x * 2.0;
         double tz = (qx * y - qy * x) * 2.0;
         float px = (float)(p.x() + x + tx * qw + qy * tz - qz * ty);
         float py = (float)(p.y() + y + ty * qw + qz * tx - qx * tz);
         float pz = (float)(p.z() + tz * qw + qx * ty - qy * tx);
         MemoryUtil.memPutFloat(at, px);
         MemoryUtil.memPutFloat(at + 4L, py);
         MemoryUtil.memPutFloat(at + 8L, pz);
         MemoryUtil.memPutFloat(at + 12L, i >= 2 ? u0 : u1);
         MemoryUtil.memPutFloat(at + 16L, i != 0 && i != 3 ? v0 : v1);
         MemoryUtil.memPutInt(at + 20L, rgba);
         MemoryUtil.memPutInt(at + 24L, shown);
         if (k == 0) {
            x0 = px;
            y0 = py;
            z0 = pz;
         } else if (k == 2) {
            POINTS.get(size).set((x0 + px) / 2.0F, (y0 + py) / 2.0F, (z0 + pz) / 2.0F);
         }

         k++;
      }

      size++;
   }

   static void end(Tesselator t) {
      BufferBuilder builder = t.getBuilder();

      try {
         if (centers.length != size) {
            centers = new Vector3f[size];
         }

         for (int i = 0; i < size; i++) {
            centers[i] = POINTS.get(i);
         }

         int[] order = SourceParticleOrder.sorted() ? null : RenderSystem.getVertexSorting().sort(centers);
         if (!mark) {
            int from = 0;

            while (from < size) {
               boolean flash = additive[order == null ? from : order[from]];
               int to = from + 1;

               while (to < size && additive[order == null ? to : order[to]] == flash) {
                  to++;
               }

               if (from > 0) {
                  t.end();
                  builder.begin(Mode.QUADS, DefaultVertexFormat.PARTICLE);
               }

               RenderSystem.setShader(IrisCompat::particleShader);
               RenderSystem.depthMask(!flash);
               if (flash) {
                  RenderSystem.blendFuncSeparate(SourceFactor.SRC_ALPHA, DestFactor.ONE, SourceFactor.ZERO, DestFactor.ONE);
               } else {
                  RenderSystem.defaultBlendFunc();
               }

               send(builder, order, from, to, 1, false);
               from = to;
            }

            t.end();
            return;
         }

         ours(t, builder, order);
      } finally {
         active = false;
         size = 0;
      }
   }

   private static void ours(Tesselator t, BufferBuilder builder, int[] order) {
      RenderSystem.setShader(IrisCompat::particleShader);
      RenderSystem.defaultBlendFunc();
      RenderSystem.depthMask(false);
      boolean smoke = false;

      for (int index = 0; index < size && !smoke; index++) {
         smoke = !additive[index];
      }

      send(builder, order, 0, size, 1, false);
      t.end();
      if (smoke) {
         builder.begin(Mode.QUADS, DefaultVertexFormat.PARTICLE);
         send(builder, order, size - 1, -1, -1, true);
         RenderSystem.depthMask(true);
         RenderSystem.colorMask(false, false, false, false);

         try {
            t.end();
         } finally {
            RenderSystem.colorMask(true, true, true, true);
         }
      }
   }

   private static void send(BufferBuilder builder, int[] order, int from, int to, int step, boolean smokeOnly) {
      long source = MemoryUtil.memAddress0(kept);
      long target = MemoryUtil.memAddress0(sent);
      int n = 0;
      int index = from;

      while (index != to) {
         int at = order == null ? index : order[index];
         if (!smokeOnly || !additive[at]) {
            MemoryUtil.memCopy(source + at * 112L, target + n * 112L, 112L);
            n++;
         }

         index += step;
      }

      if (n != 0) {
         sent.position(0).limit(n * 112);
         builder.putBulkData(sent);
         sent.clear();
      }
   }
}
