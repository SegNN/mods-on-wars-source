package ivf.forge.client.cage;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import ivf.forge.vehicle.VehicleCages;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.render.scene.RenderAssembly;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.slf4j.LoggerFactory;

public final class CageRenderer {
   public static final ResourceLocation TEXTURE = new ResourceLocation("ivf", "textures/cages/cage.png");
   private static final RenderType TYPE = RenderType.entityCutoutNoCull(TEXTURE);
   public static final double LOD = 96.0;
   static final float TILE = 0.5F;
   static final float BAR = 0.045F;
   static final float POST = 0.035F;
   private static final float[] NET_UV = new float[]{0.0F, 0.0F, 0.5F, 0.5F};
   private static final float[] SLAT_UV = new float[]{0.5F, 0.0F, 1.0F, 0.5F};
   private static final float[] STEEL_UV = new float[]{0.1F, 0.6F, 0.4F, 0.9F};
   private static final Map<Entity, CageRenderer.Mesh> MESHES = new WeakHashMap<>();

   private CageRenderer() {
   }

   public static void draw(Entity entity, RenderAssembly.Frame frame, PoseStack stack, Vec3 anchor, Vec3 camera, MultiBufferSource buffers, int light) {
      if (entity instanceof VehicleCages.Carrier carrier) {
         List<VehicleCages.Panel> panels = CageClient.preview(entity, carrier.cages().panels());
         if (!panels.isEmpty()) {
            double dx = anchor.x() - camera.x();
            double dy = anchor.y() - camera.y();
            double dz = anchor.z() - camera.z();
            if (!(dx * dx + dy * dy + dz * dz > 9216.0)) {
               try {
                  CageRenderer.Mesh mesh = MESHES.get(entity);
                  if (mesh == null || mesh.of() != panels) {
                     mesh = build(panels);
                     MESHES.put(entity, mesh);
                  }

                  Map<String, BodyState> all = frame.snapshot().bodies();
                  Pose pose = stack.last();
                  VertexConsumer consumer = buffers.getBuffer(TYPE);
                  int chosen = CageClient.chosen(entity);
                  if (mesh.hull() != null) {
                     BodyState body = all.get(carrier.hitMarkBody(0));
                     if (body != null) {
                        emit(consumer, pose.pose(), pose.normal(), mesh.hull(), panels, 0, chosen, body, anchor, light);
                     }
                  }

                  if (mesh.turret() != null) {
                     String id = carrier.hitMarkBody(1);
                     BodyState body = id == null ? null : all.get(id);
                     if (body != null) {
                        emit(consumer, pose.pose(), pose.normal(), mesh.turret(), panels, 1, chosen, body, anchor, light);
                     }
                  }
               } catch (RuntimeException var22) {
                  LoggerFactory.getLogger("ivf-cages").debug("IVF panels not drawn: {}", var22.toString());
               }
            }
         }
      }
   }

   private static void emit(
      VertexConsumer c,
      Matrix4f m,
      Matrix3f normals,
      CageRenderer.Part part,
      List<VehicleCages.Panel> panels,
      int body,
      int chosen,
      BodyState pose,
      Vec3 anchor,
      int light
   ) {
      Quat q = pose.rotation();
      Vec3 p = pose.position();
      double qx = q.x();
      double qy = q.y();
      double qz = q.z();
      double qw = q.w();
      double px = p.x() - anchor.x();
      double py = p.y() - anchor.y();
      double pz = p.z() - anchor.z();
      int litFrom = -1;
      int litTo = -1;
      if (chosen >= 0 && chosen < panels.size() && panels.get(chosen).body() == body) {
         int k = 0;

         for (int i = 0; i < chosen; i++) {
            if (panels.get(i).body() == body) {
               k++;
            }
         }

         litFrom = part.starts()[k];
         litTo = part.starts()[k + 1];
      }

      float[] v = part.v();

      for (int ix = 0; ix < part.count(); ix++) {
         int o = ix * 8;
         double x = v[o];
         double y = v[o + 1];
         double z = v[o + 2];
         double nx = v[o + 5];
         double ny = v[o + 6];
         double nz = v[o + 7];
         double tx = 2.0 * (qy * z - qz * y);
         double ty = 2.0 * (qz * x - qx * z);
         double tz = 2.0 * (qx * y - qy * x);
         float wx = (float)(px + x + qw * tx + (qy * tz - qz * ty));
         float wy = (float)(py + y + qw * ty + (qz * tx - qx * tz));
         float wz = (float)(pz + z + qw * tz + (qx * ty - qy * tx));
         double sx = 2.0 * (qy * nz - qz * ny);
         double sy = 2.0 * (qz * nx - qx * nz);
         double sz = 2.0 * (qx * ny - qy * nx);
         float mx = (float)(nx + qw * sx + (qy * sz - qz * sy));
         float my = (float)(ny + qw * sy + (qz * sx - qx * sz));
         float mz = (float)(nz + qw * sz + (qx * sy - qy * sx));
         boolean lit = ix >= litFrom && ix < litTo;
         c.vertex(m, wx, wy, wz)
            .color(255, lit ? 215 : 255, lit ? 110 : 255, 255)
            .uv(v[o + 3], v[o + 4])
            .overlayCoords(OverlayTexture.NO_OVERLAY)
            .uv2(light)
            .normal(normals, mx, my, mz)
            .endVertex();
      }
   }

   private static CageRenderer.Mesh build(List<VehicleCages.Panel> panels) {
      return new CageRenderer.Mesh(panels, part(panels, 0), part(panels, 1));
   }

   private static CageRenderer.Part part(List<VehicleCages.Panel> panels, int body) {
      CageRenderer.Buffer out = new CageRenderer.Buffer();
      ArrayList<Integer> starts = new ArrayList<>();

      for (VehicleCages.Panel p : panels) {
         if (p.body() == body) {
            starts.add(out.size / 8);
            panel(out, p);
         }
      }

      if (starts.isEmpty()) {
         return null;
      } else {
         starts.add(out.size / 8);
         int[] s = new int[starts.size()];

         for (int i = 0; i < s.length; i++) {
            s[i] = starts.get(i);
         }

         return new CageRenderer.Part(Arrays.copyOf(out.data, out.size), out.size / 8, s);
      }
   }

   private static void panel(CageRenderer.Buffer out, VehicleCages.Panel p) {
      VehicleCages.Frame f = VehicleCages.frame(p);
      float hw = f.hw();
      float hh = f.hh();
      float[] uv = p.type() == VehicleCages.Kind.SLAT ? SLAT_UV : NET_UV;

      for (float s0 = -hw; s0 < hw - 1.0E-4F; s0 += 0.5F) {
         for (float t0 = -hh; t0 < hh - 1.0E-4F; t0 += 0.5F) {
            float s1 = Math.min(hw, s0 + 0.5F);
            float t1 = Math.min(hh, t0 + 0.5F);
            float u0 = uv[0];
            float u1 = uv[0] + (uv[2] - uv[0]) * (s1 - s0) / 0.5F;
            float v0 = uv[3];
            float v1 = uv[3] - (uv[3] - uv[1]) * (t1 - t0) / 0.5F;
            quad(out, f, s0, t0, u0, v0, s1, t0, u1, v0, s1, t1, u1, v1, s0, t1, u0, v1);
         }
      }

      box(out, f, 0.0F, -hh, 0.0F, hw + 0.0225F, 0.0225F, 0.0225F);
      box(out, f, 0.0F, hh, 0.0F, hw + 0.0225F, 0.0225F, 0.0225F);
      box(out, f, -hw, 0.0F, 0.0F, 0.0225F, hh, 0.0225F);
      box(out, f, hw, 0.0F, 0.0F, 0.0225F, hh, 0.0225F);
      float o = p.offset();
      if (o > 0.05F) {
         float is = Math.max(0.0F, hw - 0.08F);
         float it = Math.max(0.0F, hh - 0.08F);

         for (int k = 0; k < 4; k++) {
            box(out, f, (k != 0 && k != 3 ? 1 : -1) * is, (k < 2 ? -1 : 1) * it, -o / 2.0F, 0.0175F, 0.0175F, o / 2.0F);
         }
      }
   }

   private static void quad(
      CageRenderer.Buffer out,
      VehicleCages.Frame f,
      float s0,
      float t0,
      float u0,
      float v0,
      float s1,
      float t1,
      float u1,
      float v1,
      float s2,
      float t2,
      float u2,
      float v2,
      float s3,
      float t3,
      float u3,
      float v3
   ) {
      corner(out, f, s0, t0, 0.0F, u0, v0, f.nx(), f.ny(), f.nz());
      corner(out, f, s1, t1, 0.0F, u1, v1, f.nx(), f.ny(), f.nz());
      corner(out, f, s2, t2, 0.0F, u2, v2, f.nx(), f.ny(), f.nz());
      corner(out, f, s3, t3, 0.0F, u3, v3, f.nx(), f.ny(), f.nz());
   }

   private static void corner(CageRenderer.Buffer out, VehicleCages.Frame f, float s, float t, float n, float u, float v, float nx, float ny, float nz) {
      out.add(
         f.cx() + f.rx() * s + f.ux() * t + f.nx() * n,
         f.cy() + f.ry() * s + f.uy() * t + f.ny() * n,
         f.cz() + f.rz() * s + f.uz() * t + f.nz() * n,
         u,
         v,
         nx,
         ny,
         nz
      );
   }

   private static void box(CageRenderer.Buffer out, VehicleCages.Frame f, float s, float t, float n, float hs, float ht, float hn) {
      float[] a = new float[]{f.rx(), f.ry(), f.rz()};
      float[] b = new float[]{f.ux(), f.uy(), f.uz()};
      float[] c = new float[]{f.nx(), f.ny(), f.nz()};
      float[] h = new float[]{hs, ht, hn};
      float[][] axes = new float[][]{a, b, c};

      for (int axis = 0; axis < 3; axis++) {
         for (int side = -1; side <= 1; side += 2) {
            float[] na = axes[axis];
            float[] ea = axes[(axis + 1) % 3];
            float[] eb = axes[(axis + 2) % 3];
            float ha = h[axis];
            float hea = h[(axis + 1) % 3];
            float heb = h[(axis + 2) % 3];
            float cx = f.cx() + f.rx() * s + f.ux() * t + f.nx() * n + na[0] * ha * side;
            float cy = f.cy() + f.ry() * s + f.uy() * t + f.ny() * n + na[1] * ha * side;
            float cz = f.cz() + f.rz() * s + f.uz() * t + f.nz() * n + na[2] * ha * side;

            for (int k = 0; k < 4; k++) {
               float pa = (k != 0 && k != 3 ? 1 : -1) * hea;
               float pb = (k < 2 ? -1 : 1) * heb;
               out.add(
                  cx + ea[0] * pa + eb[0] * pb,
                  cy + ea[1] * pa + eb[1] * pb,
                  cz + ea[2] * pa + eb[2] * pb,
                  k != 0 && k != 3 ? STEEL_UV[2] : STEEL_UV[0],
                  k < 2 ? STEEL_UV[3] : STEEL_UV[1],
                  na[0] * side,
                  na[1] * side,
                  na[2] * side
               );
            }
         }
      }
   }

   private static final class Buffer {
      float[] data = new float[2048];
      int size;

      void add(float x, float y, float z, float u, float v, float nx, float ny, float nz) {
         if (this.size + 8 > this.data.length) {
            this.data = Arrays.copyOf(this.data, this.data.length * 2);
         }

         this.data[this.size] = x;
         this.data[this.size + 1] = y;
         this.data[this.size + 2] = z;
         this.data[this.size + 3] = u;
         this.data[this.size + 4] = v;
         this.data[this.size + 5] = nx;
         this.data[this.size + 6] = ny;
         this.data[this.size + 7] = nz;
         this.size += 8;
      }
   }

   private record Mesh(List<VehicleCages.Panel> of, CageRenderer.Part hull, CageRenderer.Part turret) {
   }

   private record Part(float[] v, int count, int[] starts) {
   }
}
