package ivf.forge.client.marking;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import ivf.forge.client.IrisCompat;
import ivf.forge.vehicle.VehicleMarkings;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.render.scene.RenderAssembly;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.Entity;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.slf4j.LoggerFactory;

public final class MarkingRenderer {
   private MarkingRenderer() {
   }

   public static void draw(
      Entity entity,
      Object key,
      Supplier<List<RenderAssembly.Binding>> bindings,
      RenderAssembly.Frame frame,
      PoseStack stack,
      Vec3 anchor,
      MultiBufferSource buffers,
      int light
   ) {
      if (entity instanceof VehicleMarkings.Carrier carrier) {
         List<VehicleMarkings.Marking> signs = MarkingClient.preview(entity, carrier.markings().signs());
         if (!signs.isEmpty() && !IrisCompat.shadowPass()) {
            try {
               MarkingSurfaces surfaces = MarkingSurfaces.of(key, bindings);
               Map<String, BodyState> all = frame.snapshot().bodies();
               Pose pose = stack.last();

               for (VehicleMarkings.Marking sign : signs) {
                  String id = carrier.hitMarkBody(sign.body());
                  if (id != null) {
                     BodyState body = all.get(id);
                     if (body != null) {
                        MarkingTextures.Picture picture = MarkingTextures.picture(sign.text(), sign.frame(), sign.color());
                        VertexConsumer consumer = buffers.getBuffer(picture.type());
                        one(consumer, pose.pose(), pose.normal(), surfaces, id, sign, picture.aspect(), body.rotation(), body.position(), anchor, light);
                        if (sign.twinned()) {
                           one(
                              consumer,
                              pose.pose(),
                              pose.normal(),
                              surfaces,
                              id,
                              sign.twin(),
                              picture.aspect(),
                              body.rotation(),
                              body.position(),
                              anchor,
                              light
                           );
                        }
                     }
                  }
               }
            } catch (RuntimeException var19) {
               LoggerFactory.getLogger("ivf-markings").debug("IVF signs not drawn: {}", var19.toString());
            }
         }
      }
   }

   private static void one(
      VertexConsumer c,
      Matrix4f m,
      Matrix3f normals,
      MarkingSurfaces s,
      String body,
      VehicleMarkings.Marking sign,
      float aspect,
      Quat q,
      Vec3 p,
      Vec3 anchor,
      int light
   ) {
      float[] v = s.lay(body, sign, aspect);
      if (v.length == 0) {
         flat(c, m, normals, sign, aspect, q, p, anchor, light);
      } else {
         for (int i = 0; i + 7 < v.length; i += 8) {
            vertex(c, m, normals, q, p, anchor, v[i], v[i + 1], v[i + 2], v[i + 3], v[i + 4], v[i + 5], v[i + 6], v[i + 7], light);
         }
      }
   }

   private static void flat(VertexConsumer c, Matrix4f m, Matrix3f normals, VehicleMarkings.Marking sign, float aspect, Quat q, Vec3 p, Vec3 anchor, int light) {
      MarkingSurfaces.Frame f = MarkingSurfaces.frame(sign, aspect);
      float hw = f.width() / 2.0F;
      float hh = f.height() / 2.0F;
      float l = 0.012F;
      float cx = f.mx() + f.nx() * l;
      float cy = f.my() + f.ny() * l;
      float cz = f.mz() + f.nz() * l;

      for (int k = 0; k < 4; k++) {
         float sr = k != 0 && k != 3 ? hw : -hw;
         float su = k < 2 ? -hh : hh;
         vertex(
            c,
            m,
            normals,
            q,
            p,
            anchor,
            cx + f.rx() * sr + f.ux() * su,
            cy + f.ry() * sr + f.uy() * su,
            cz + f.rz() * sr + f.uz() * su,
            sr < 0.0F ? 0.0F : 1.0F,
            su < 0.0F ? 1.0F : 0.0F,
            f.nx(),
            f.ny(),
            f.nz(),
            light
         );
      }
   }

   private static void vertex(
      VertexConsumer c,
      Matrix4f m,
      Matrix3f normals,
      Quat q,
      Vec3 p,
      Vec3 anchor,
      float x,
      float y,
      float z,
      float u,
      float v,
      float nx,
      float ny,
      float nz,
      int light
   ) {
      double qx = q.x();
      double qy = q.y();
      double qz = q.z();
      double qw = q.w();
      float wx = (float)(p.x() + rx(qx, qy, qz, qw, x, y, z) - anchor.x());
      float wy = (float)(p.y() + ry(qx, qy, qz, qw, x, y, z) - anchor.y());
      float wz = (float)(p.z() + rz(qx, qy, qz, qw, x, y, z) - anchor.z());
      c.vertex(m, wx, wy, wz)
         .color(255, 255, 255, 255)
         .uv(u, v)
         .overlayCoords(OverlayTexture.NO_OVERLAY)
         .uv2(light)
         .normal(normals, (float)rx(qx, qy, qz, qw, nx, ny, nz), (float)ry(qx, qy, qz, qw, nx, ny, nz), (float)rz(qx, qy, qz, qw, nx, ny, nz))
         .endVertex();
   }

   private static double rx(double qx, double qy, double qz, double qw, double x, double y, double z) {
      double tx = 2.0 * (qy * z - qz * y);
      double ty = 2.0 * (qz * x - qx * z);
      double tz = 2.0 * (qx * y - qy * x);
      return x + qw * tx + (qy * tz - qz * ty);
   }

   private static double ry(double qx, double qy, double qz, double qw, double x, double y, double z) {
      double tx = 2.0 * (qy * z - qz * y);
      double ty = 2.0 * (qz * x - qx * z);
      double tz = 2.0 * (qx * y - qy * x);
      return y + qw * ty + (qz * tx - qx * tz);
   }

   private static double rz(double qx, double qy, double qz, double qw, double x, double y, double z) {
      double tx = 2.0 * (qy * z - qz * y);
      double ty = 2.0 * (qz * x - qx * z);
      double tz = 2.0 * (qx * y - qy * x);
      return z + qw * tz + (qx * ty - qy * tx);
   }
}
