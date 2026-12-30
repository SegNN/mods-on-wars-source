package ivf.forge.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import ivf.forge.vehicle.HitMarks;
import ivf.forge.vehicle.WeaponNetwork;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.render.scene.RenderAssembly;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public final class HitMarkRenderer {
   private static final RenderType TYPE = RenderType.entityCutout(new ResourceLocation("ivf", "textures/effect/hit_marks.png"));
   private static final double SCORCH_LIFT = 0.014;
   private static final double HOLE_LIFT = 0.02;
   private static final double DENT_LIFT = 0.017;
   private static final int[] ORDER = new int[]{1, 2, 0};
   private static final float CELL = 0.33333334F;
   private static final double RANGE = 96.0;

   private HitMarkRenderer() {
   }

   static void receive(WeaponNetwork.Marks marks) {
      ClientLevel level = Minecraft.getInstance().level;
      if (level != null) {
         if (level.getEntity(marks.entity()) instanceof HitMarks.Carrier carrier) {
            carrier.hitMarks().replace(marks.marks());
         }
      }
   }

   static void draw(Entity entity, RenderAssembly.Frame frame, PoseStack stack, Vec3 anchor, MultiBufferSource buffers, int light) {
      if (entity instanceof HitMarks.Carrier carrier) {
         List<HitMarks.Mark> marks = carrier.hitMarks().marks();
         if (!marks.isEmpty()) {
            if (!(entity.distanceToSqr(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition()) > 9216.0) && !IrisCompat.shadowPass()) {
               Map<String, BodyState> bodies = frame.snapshot().bodies();
               BodyState hull = bodies.get(carrier.hitMarkBody(0));
               BodyState turret = bodies.get(carrier.hitMarkBody(1));
               VertexConsumer consumer = buffers.getBuffer(TYPE);
               Pose pose = stack.last();
               Matrix4f matrix = pose.pose();
               Matrix3f normals = pose.normal();

               for (int kind : ORDER) {
                  for (int i = 0; i < marks.size(); i++) {
                     HitMarks.Mark m = marks.get(i);
                     if (m.kind() == kind) {
                        String panel = m.body() >= 2 ? carrier.hitMarkBody(m.body()) : null;
                        BodyState body = m.body() == 0 ? hull : (m.body() == 1 ? turret : (panel == null ? null : bodies.get(panel)));
                        if (body != null) {
                           Quat q = body.rotation();
                           Vec3 p = body.position();
                           double nx = m.nx();
                           double ny = m.ny();
                           double nz = m.nz();
                           double nl = Math.sqrt(nx * nx + ny * ny + nz * nz);
                           if (!(nl < 1.0E-6)) {
                              nx /= nl;
                              ny /= nl;
                              nz /= nl;
                              double ux;
                              double uy;
                              double uz;
                              if (Math.abs(ny) < 0.9) {
                                 ux = nz;
                                 uy = 0.0;
                                 uz = -nx;
                              } else {
                                 ux = 0.0;
                                 uy = -nz;
                                 uz = ny;
                              }

                              double ul = Math.sqrt(ux * ux + uy * uy + uz * uz);
                              ux /= ul;
                              uy /= ul;
                              uz /= ul;
                              double vx = ny * uz - nz * uy;
                              double vy = nz * ux - nx * uz;
                              double vz = nx * uy - ny * ux;
                              double turn = i * 2.399963 + m.x() * 7.1 + m.z() * 3.3;
                              double c = Math.cos(turn);
                              double s = Math.sin(turn);
                              double r = m.radius();
                              double ax = (ux * c + vx * s) * r;
                              double ay = (uy * c + vy * s) * r;
                              double az = (uz * c + vz * s) * r;
                              double bx = (vx * c - ux * s) * r;
                              double by = (vy * c - uy * s) * r;
                              double bz = (vz * c - uz * s) * r;
                              double lift = kind == 0 ? 0.02 : (kind == 2 ? 0.017 : 0.014);
                              double cx = m.x() + nx * lift;
                              double cy = m.y() + ny * lift;
                              double cz = m.z() + nz * lift;
                              double wx = rx(q.x(), q.y(), q.z(), q.w(), nx, ny, nz);
                              double wy = ry(q.x(), q.y(), q.z(), q.w(), nx, ny, nz);
                              double wz = rz(q.x(), q.y(), q.z(), q.w(), nx, ny, nz);
                              float u0 = kind * 0.33333334F;
                              float u1 = u0 + 0.33333334F;
                              corner(consumer, matrix, normals, q, p, anchor, cx - ax - bx, cy - ay - by, cz - az - bz, u0, 1.0F, light, wx, wy, wz);
                              corner(consumer, matrix, normals, q, p, anchor, cx + ax - bx, cy + ay - by, cz + az - bz, u1, 1.0F, light, wx, wy, wz);
                              corner(consumer, matrix, normals, q, p, anchor, cx + ax + bx, cy + ay + by, cz + az + bz, u1, 0.0F, light, wx, wy, wz);
                              corner(consumer, matrix, normals, q, p, anchor, cx - ax + bx, cy - ay + by, cz - az + bz, u0, 0.0F, light, wx, wy, wz);
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static void corner(
      VertexConsumer consumer,
      Matrix4f matrix,
      Matrix3f normals,
      Quat q,
      Vec3 p,
      Vec3 anchor,
      double x,
      double y,
      double z,
      float u,
      float v,
      int light,
      double nx,
      double ny,
      double nz
   ) {
      double qx = q.x();
      double qy = q.y();
      double qz = q.z();
      double qw = q.w();
      float wx = (float)(p.x() + rx(qx, qy, qz, qw, x, y, z) - anchor.x());
      float wy = (float)(p.y() + ry(qx, qy, qz, qw, x, y, z) - anchor.y());
      float wz = (float)(p.z() + rz(qx, qy, qz, qw, x, y, z) - anchor.z());
      consumer.vertex(matrix, wx, wy, wz)
         .color(255, 255, 255, 255)
         .uv(u, v)
         .overlayCoords(OverlayTexture.NO_OVERLAY)
         .uv2(light)
         .normal(normals, (float)nx, (float)ny, (float)nz)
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
