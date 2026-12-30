package ivf.forge.aircraft.airfield.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import ivf.aircraft.airfield.Windsock;
import ivf.forge.aircraft.airfield.WindsockBlockEntity;
import ivf.physics.math.Vec3;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

public final class WindsockRenderer implements BlockEntityRenderer<WindsockBlockEntity> {
   private static final ResourceLocation TEXTURE = new ResourceLocation("ivf", "textures/block/airfield_windsock_parts.png");
   private static final float SHEET = 64.0F;
   private static final int[] MAST = new int[]{2, 2, 2, 16};
   private static final int[] CAP = new int[]{10, 18, 2, 2};
   private static final int[] RING = new int[]{51, 3, 3, 3};
   private static final int[] ARM = new int[]{0, 21, 3, 1};
   private static final int[] LAMP = new int[]{17, 19, 1, 1};
   private static final int[][] STRIPE = new int[][]{{9, 1, 3, 8}, {17, 1, 3, 8}, {25, 1, 3, 8}, {33, 1, 3, 8}, {41, 1, 3, 8}};
   private static final int[][] INNER = new int[][]{{13, 1, 3, 8}, {21, 1, 3, 8}, {29, 1, 3, 8}, {37, 1, 3, 8}, {45, 1, 3, 8}};
   private static final double HALF = 0.0625;
   private static final double SWIVEL = 5.0;
   private static final double THROAT = 0.225;
   private static final double TAIL = 0.11;
   private static final double LENGTH = 2.4;
   private static final double OFFSET = 0.18;
   private static final int SIDES = 8;

   public WindsockRenderer(Context context) {
   }

   public boolean shouldRenderOffScreen(WindsockBlockEntity e) {
      return true;
   }

   public int getViewDistance() {
      return 256;
   }

   public void render(WindsockBlockEntity e, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
      if (e.getLevel() != null) {
         VertexConsumer out = buffers.getBuffer(RenderType.entityCutout(TEXTURE));
         Pose last = pose.last();
         int top = LevelRenderer.getLightColor(e.getLevel(), e.getBlockPos().above(5));

         for (int m = 1; m < 5; m++) {
            box(out, last, new Vec3(0.4375, m, 0.4375), new Vec3(0.5625, m + 1, 0.5625), MAST, m < 3 ? light : top);
         }

         box(out, last, new Vec3(0.4375, 5.0, 0.4375), new Vec3(0.5625, 5.06, 0.5625), CAP, top);
         box(out, last, new Vec3(0.47, 5.06, 0.47), new Vec3(0.53, 5.12, 0.53), LAMP, top);
         double knots = e.live() ? e.knots(partial) : 0.0;
         double dir = e.direction(partial);
         double phase = e.flutter(partial);
         double gust = Math.abs(e.gust());
         Vec3 down = new Vec3(Math.sin(dir), 0.0, Math.cos(dir));
         Vec3 mast = new Vec3(0.5, 4.88, 0.5);
         box(out, last, new Vec3(0.41000000000000003, 4.75, 0.41000000000000003), new Vec3(0.59, 4.95, 0.59), RING, top);
         Vec3 throat = mast.add(down.multiply(0.18));
         bar(out, last, mast, throat, 0.03, ARM, top);
         Vec3[] centres = new Vec3[6];
         Vec3[] axes = new Vec3[5];
         double[] radius = new double[6];
         centres[0] = throat;
         radius[0] = 0.225;
         double seg = 0.48;

         for (int i = 0; i < 5; i++) {
            double tail = i / 4.0;
            double fill = Windsock.fill(i, knots);
            double amp = (0.03 + 0.1 * gust + 0.05 * (1.0 - fill)) * (0.25 + 0.75 * tail) * Math.min(1.0, knots / 2.0 + 0.2);
            double yaw = dir + amp * Math.sin(phase + i * 0.9);
            double hang = Windsock.hang(i, knots) + 0.6 * amp * Math.cos(phase * 1.3 + i * 1.1);
            axes[i] = new Vec3(Math.sin(yaw) * Math.cos(hang), -Math.sin(hang), Math.cos(yaw) * Math.cos(hang));
            centres[i + 1] = centres[i].add(axes[i].multiply(seg));
            radius[i + 1] = (0.225 + -0.115 * (i + 1.0) / 5.0) * Windsock.round(Math.min(i + 1, 4), knots);
         }

         radius[0] = 0.225;
         Vec3[][] rings = new Vec3[6][];

         for (int i = 0; i <= 5; i++) {
            Vec3 axis = i == 0 ? axes[0] : (i == 5 ? axes[i - 1] : axes[i - 1].add(axes[i]).normalized());
            rings[i] = ring(centres[i], axis, radius[i], i == 0 ? 1.0 : 0.75 + 0.25 * Windsock.fill(Math.min(i, 4), knots));
         }

         for (int i = 0; i < 5; i++) {
            for (int k = 0; k < 8; k++) {
               int n = (k + 1) % 8;
               Vec3 a = rings[i][k];
               Vec3 b = rings[i][n];
               Vec3 c = rings[i + 1][n];
               Vec3 d = rings[i + 1][k];
               Vec3 normal = b.subtract(a).cross(d.subtract(a)).normalized();
               quad(out, last, a, b, c, d, STRIPE[i], top, normal, false);
               quad(out, last, a, b, c, d, INNER[i], top, normal.multiply(-1.0), true);
            }
         }

         for (int k = 0; k < 8; k++) {
            bar(out, last, rings[0][k], rings[0][(k + 1) % 8], 0.025, RING, top);
         }
      }
   }

   private static Vec3[] ring(Vec3 centre, Vec3 axis, double r, double flat) {
      Vec3 u = axis.cross(Vec3.Y);
      if (u.lengthSquared() < 1.0E-8) {
         u = new Vec3(1.0, 0.0, 0.0);
      }

      u = u.normalized();
      Vec3 v = u.cross(axis).normalized();
      Vec3[] out = new Vec3[8];

      for (int k = 0; k < 8; k++) {
         double t = (Math.PI * 2) * (k + 0.5) / 8.0;
         out[k] = centre.add(u.multiply(Math.cos(t) * r)).add(v.multiply(Math.sin(t) * r * flat));
      }

      return out;
   }

   private static void quad(VertexConsumer out, Pose pose, Vec3 a, Vec3 b, Vec3 c, Vec3 d, int[] uv, int light, Vec3 n, boolean reversed) {
      float u0 = uv[0] / 64.0F;
      float v0 = uv[1] / 64.0F;
      float u1 = (uv[0] + uv[2]) / 64.0F;
      float v1 = (uv[1] + uv[3]) / 64.0F;
      if (!reversed) {
         vertex(out, pose, a, u0, v0, light, n);
         vertex(out, pose, d, u0, v1, light, n);
         vertex(out, pose, c, u1, v1, light, n);
         vertex(out, pose, b, u1, v0, light, n);
      } else {
         vertex(out, pose, a, u0, v0, light, n);
         vertex(out, pose, b, u1, v0, light, n);
         vertex(out, pose, c, u1, v1, light, n);
         vertex(out, pose, d, u0, v1, light, n);
      }
   }

   private static void vertex(VertexConsumer out, Pose pose, Vec3 p, float u, float v, int light, Vec3 n) {
      out.vertex(pose.pose(), (float)p.x(), (float)p.y(), (float)p.z())
         .color(255, 255, 255, 255)
         .uv(u, v)
         .overlayCoords(OverlayTexture.NO_OVERLAY)
         .uv2(light)
         .normal(pose.normal(), (float)n.x(), (float)n.y(), (float)n.z())
         .endVertex();
   }

   static void box(VertexConsumer out, Pose pose, Vec3 lo, Vec3 hi, int[] uv, int light) {
      double x0 = lo.x();
      double y0 = lo.y();
      double z0 = lo.z();
      double x1 = hi.x();
      double y1 = hi.y();
      double z1 = hi.z();
      face(out, pose, new Vec3(x0, y1, z0), new Vec3(x1, y1, z0), new Vec3(x1, y0, z0), new Vec3(x0, y0, z0), uv, light, new Vec3(0.0, 0.0, -1.0));
      face(out, pose, new Vec3(x1, y1, z1), new Vec3(x0, y1, z1), new Vec3(x0, y0, z1), new Vec3(x1, y0, z1), uv, light, new Vec3(0.0, 0.0, 1.0));
      face(out, pose, new Vec3(x0, y1, z1), new Vec3(x0, y1, z0), new Vec3(x0, y0, z0), new Vec3(x0, y0, z1), uv, light, new Vec3(-1.0, 0.0, 0.0));
      face(out, pose, new Vec3(x1, y1, z0), new Vec3(x1, y1, z1), new Vec3(x1, y0, z1), new Vec3(x1, y0, z0), uv, light, new Vec3(1.0, 0.0, 0.0));
      face(out, pose, new Vec3(x0, y1, z1), new Vec3(x1, y1, z1), new Vec3(x1, y1, z0), new Vec3(x0, y1, z0), uv, light, new Vec3(0.0, 1.0, 0.0));
      face(out, pose, new Vec3(x0, y0, z0), new Vec3(x1, y0, z0), new Vec3(x1, y0, z1), new Vec3(x0, y0, z1), uv, light, new Vec3(0.0, -1.0, 0.0));
   }

   private static void face(VertexConsumer out, Pose pose, Vec3 a, Vec3 b, Vec3 c, Vec3 d, int[] uv, int light, Vec3 n) {
      float u0 = uv[0] / 64.0F;
      float v0 = uv[1] / 64.0F;
      float u1 = (uv[0] + uv[2]) / 64.0F;
      float v1 = (uv[1] + uv[3]) / 64.0F;
      if (b.subtract(a).cross(d.subtract(a)).dot(n) > 0.0) {
         vertex(out, pose, a, u0, v0, light, n);
         vertex(out, pose, d, u0, v1, light, n);
         vertex(out, pose, c, u1, v1, light, n);
         vertex(out, pose, b, u1, v0, light, n);
      } else {
         vertex(out, pose, a, u0, v0, light, n);
         vertex(out, pose, b, u1, v0, light, n);
         vertex(out, pose, c, u1, v1, light, n);
         vertex(out, pose, d, u0, v1, light, n);
      }
   }

   static void bar(VertexConsumer out, Pose pose, Vec3 a, Vec3 b, double width, int[] uv, int light) {
      Vec3 axis = b.subtract(a);
      double len = axis.length();
      if (!(len < 1.0E-6)) {
         axis = axis.multiply(1.0 / len);
         Vec3 u = Math.abs(axis.y()) > 0.9 ? axis.cross(new Vec3(1.0, 0.0, 0.0)).normalized() : axis.cross(Vec3.Y).normalized();
         Vec3 v = u.cross(axis).normalized();
         u = u.multiply(width / 2.0);
         v = v.multiply(width / 2.0);
         Vec3[] s = new Vec3[]{u.add(v), u.subtract(v), u.multiply(-1.0).subtract(v), v.subtract(u)};

         for (int k = 0; k < 4; k++) {
            Vec3 p = s[k];
            Vec3 q = s[(k + 1) % 4];
            Vec3 n = p.add(q).normalized();
            face(out, pose, a.add(p), a.add(q), b.add(q), b.add(p), uv, light, n);
         }
      }
   }
}
