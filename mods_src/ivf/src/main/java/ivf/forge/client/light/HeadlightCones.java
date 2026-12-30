package ivf.forge.client.light;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

final class HeadlightCones {
   private static final int AROUND = 20;
   private static final float[] RINGS = new float[]{0.0F, 0.06F, 0.16F, 0.3F, 0.48F, 0.7F, 1.0F};
   private static final BufferBuilder BUILDER = new BufferBuilder(65536);
   private static final BufferSource BUFFERS = MultiBufferSource.immediate(BUILDER);
   private static final float[] RX = new float[21];
   private static final float[] RY = new float[21];
   private static final float[] RZ = new float[21];
   private static final float[] BR = new float[21 * RINGS.length];
   private static final float[] PX = new float[21 * RINGS.length];
   private static final float[] PY = new float[PX.length];
   private static final float[] PZ = new float[PX.length];

   private HeadlightCones() {
   }

   static void draw(RenderLevelStageEvent event) {
      int count = LightScene.beamCount();
      if (count != 0 && !(LightScene.darkness < 0.01F)) {
         LightTextures.ensure();
         Pose view = event.getPoseStack().last();
         Matrix4f pose = view.pose();
         Matrix3f normal = view.normal();
         VertexConsumer out = BUFFERS.getBuffer(RenderType.eyes(LightTextures.LENS));
         double[] d = LightScene.data();

         for (int i = 0; i < count; i++) {
            int k = LightScene.beamOffset(i);
            double ox = d[k];
            double oy = d[k + 1];
            double oz = d[k + 2];
            double ax = d[k + 3];
            double ay = d[k + 4];
            double az = d[k + 5];
            double ux = d[k + 6];
            double uy = d[k + 7];
            double uz = d[k + 8];
            double rx = uy * az - uz * ay;
            double ry = uz * ax - ux * az;
            double rz = ux * ay - uy * ax;
            double length = d[k + 12] * 0.55;
            double tanH = d[k + 13];
            double tanV = d[k + 14];
            float cr = (float)d[k + 9];
            float cg = (float)d[k + 10];
            float cb = (float)d[k + 11];
            float strength = 0.16F * LightScene.darkness;

            for (int a = 0; a <= 20; a++) {
               double angle = (Math.PI * 2) * a / 20.0;
               double c = Math.cos(angle);
               double s = Math.sin(angle);
               RX[a] = (float)(rx * c + ux * s);
               RY[a] = (float)(ry * c + uy * s);
               RZ[a] = (float)(rz * c + uz * s);

               for (int r = 0; r < RINGS.length; r++) {
                  double along = RINGS[r] * length;
                  double px = ox + ax * along + (rx * c * tanH + ux * s * tanV) * along;
                  double py = oy + ay * along + (ry * c * tanH + uy * s * tanV) * along;
                  double pz = oz + az * along + (rz * c * tanH + uz * s * tanV) * along;
                  int v = r * 21 + a;
                  PX[v] = (float)px;
                  PY[v] = (float)py;
                  PZ[v] = (float)pz;
                  double dist = Math.sqrt(px * px + py * py + pz * pz);
                  double facing = dist < 1.0E-6 ? 0.0 : Math.abs((px * RX[a] + py * RY[a] + pz * RZ[a]) / dist);
                  double fade = Math.pow(1.0F - RINGS[r], 1.6) * Math.min(1.0F, RINGS[r] * 8.0F);
                  BR[v] = (float)(strength * fade * Math.pow(facing, 1.5));
               }
            }

            for (int r = 0; r + 1 < RINGS.length; r++) {
               for (int a = 0; a < 20; a++) {
                  int v00 = r * 21 + a;
                  int v01 = v00 + 1;
                  int v10 = v00 + 20 + 1;
                  int v11 = v10 + 1;
                  quad(out, pose, normal, v00, v10, v11, v01, cr, cg, cb);
                  quad(out, pose, normal, v00, v01, v11, v10, cr, cg, cb);
               }
            }
         }

         BUFFERS.endBatch();
      }
   }

   private static void quad(VertexConsumer out, Matrix4f pose, Matrix3f normal, int a, int b, int c, int e, float r, float g, float bl) {
      vertex(out, pose, normal, a, r, g, bl);
      vertex(out, pose, normal, b, r, g, bl);
      vertex(out, pose, normal, c, r, g, bl);
      vertex(out, pose, normal, e, r, g, bl);
   }

   private static void vertex(VertexConsumer out, Matrix4f pose, Matrix3f normal, int v, float r, float g, float b) {
      float k = BR[v];
      out.vertex(pose, PX[v], PY[v], PZ[v])
         .color(r * k, g * k, b * k, 1.0F)
         .uv(0.5F, 0.5F)
         .overlayCoords(OverlayTexture.NO_OVERLAY)
         .uv2(15728880)
         .normal(normal, 0.0F, 1.0F, 0.0F)
         .endVertex();
   }
}
