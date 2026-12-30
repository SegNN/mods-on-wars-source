package ivf.forge.client.marking;

import ivf.forge.vehicle.VehicleMarkings;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.render.model.ObjModel;
import ivf.render.scene.RenderAssembly;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Supplier;

public final class MarkingSurfaces {
   static final float TAKES = 0.35F;
   static final float LIFT = 0.006F;
   private static final Map<Object, MarkingSurfaces> CACHE = new WeakHashMap<>();
   private final Map<String, MarkingSurfaces.Body> bodies = new HashMap<>();
   private final Map<MarkingSurfaces.LaidKey, float[]> laid = new HashMap<>();

   public static MarkingSurfaces of(Object key, Supplier<List<RenderAssembly.Binding>> bindings) {
      MarkingSurfaces s = CACHE.get(key);
      if (s == null) {
         s = build(bindings.get());
         CACHE.put(key, s);
      }

      return s;
   }

   public static MarkingSurfaces build(List<RenderAssembly.Binding> bindings) {
      MarkingSurfaces s = new MarkingSurfaces();

      for (RenderAssembly.Binding b : bindings) {
         if (b.animation() == null && b.material().pass() != RenderAssembly.Pass.TRANSLUCENT) {
            ObjModel.Mesh mesh = b.model().meshes().get(b.mesh());
            List<ObjModel.Vertex> v = mesh.vertices();
            MarkingSurfaces.Body body = s.bodies.computeIfAbsent(b.body().id(), k -> new MarkingSurfaces.Body());
            Quat q = b.rotation();
            Vec3 o = b.offset();
            double sc = b.scale();

            for (int i = 0; i + 2 < v.size(); i += 3) {
               Vec3 a = o.add(q.rotate(v.get(i).position().multiply(sc)));
               Vec3 bb = o.add(q.rotate(v.get(i + 1).position().multiply(sc)));
               Vec3 c = o.add(q.rotate(v.get(i + 2).position().multiply(sc)));
               Vec3 n = q.rotate(v.get(i).normal().add(v.get(i + 1).normal()).add(v.get(i + 2).normal()));
               body.add(
                  (float)a.x(),
                  (float)a.y(),
                  (float)a.z(),
                  (float)bb.x(),
                  (float)bb.y(),
                  (float)bb.z(),
                  (float)c.x(),
                  (float)c.y(),
                  (float)c.z(),
                  (float)n.x(),
                  (float)n.y(),
                  (float)n.z()
               );
            }
         }
      }

      return s;
   }

   public static MarkingSurfaces of(String body, float[] triangles) {
      MarkingSurfaces s = new MarkingSurfaces();
      MarkingSurfaces.Body b = s.bodies.computeIfAbsent(body, k -> new MarkingSurfaces.Body());

      for (int i = 0; i + 8 < triangles.length; i += 9) {
         b.add(
            triangles[i],
            triangles[i + 1],
            triangles[i + 2],
            triangles[i + 3],
            triangles[i + 4],
            triangles[i + 5],
            triangles[i + 6],
            triangles[i + 7],
            triangles[i + 8],
            0.0F,
            0.0F,
            0.0F
         );
      }

      return s;
   }

   public MarkingSurfaces along(String body, double x0, double x1, double y0, double y1) {
      MarkingSurfaces s = new MarkingSurfaces();
      MarkingSurfaces.Body b = this.bodies.get(body);
      MarkingSurfaces.Body part = s.bodies.computeIfAbsent(body, k -> new MarkingSurfaces.Body());
      if (b == null) {
         return s;
      } else {
         for (int t = 0; t < b.count; t++) {
            int o = t * 9;
            float[] q = b.tri;
            if (!(Math.max(q[o], Math.max(q[o + 3], q[o + 6])) < x0)
               && !(Math.min(q[o], Math.min(q[o + 3], q[o + 6])) > x1)
               && !(Math.max(q[o + 1], Math.max(q[o + 4], q[o + 7])) < y0)
               && !(Math.min(q[o + 1], Math.min(q[o + 4], q[o + 7])) > y1)) {
               part.add(q[o], q[o + 1], q[o + 2], q[o + 3], q[o + 4], q[o + 5], q[o + 6], q[o + 7], q[o + 8], b.nrm[t * 3], b.nrm[t * 3 + 1], b.nrm[t * 3 + 2]);
            }
         }

         return s;
      }
   }

   public boolean has(String body) {
      MarkingSurfaces.Body b = this.bodies.get(body);
      return b != null && b.count > 0;
   }

   public int triangles(String body) {
      MarkingSurfaces.Body b = this.bodies.get(body);
      return b == null ? 0 : b.count;
   }

   public float[] bounds(String body) {
      MarkingSurfaces.Body b = this.bodies.get(body);
      return b != null && b.count != 0 ? new float[]{b.minX, b.minY, b.minZ, b.maxX, b.maxY, b.maxZ} : null;
   }

   static MarkingSurfaces.Frame frame(VehicleMarkings.Marking sign, float aspect) {
      float nx = sign.nx();
      float ny = sign.ny();
      float nz = sign.nz();
      float fx;
      float fy;
      float fz;
      if (Math.abs(ny) < 0.85F) {
         fx = 0.0F;
         fy = 1.0F;
         fz = 0.0F;
      } else {
         fx = 0.0F;
         fy = 0.0F;
         fz = -1.0F;
      }

      float d = fx * nx + fy * ny + fz * nz;
      float ux = fx - nx * d;
      float uy = fy - ny * d;
      float uz = fz - nz * d;
      float ul = (float)Math.sqrt(ux * ux + uy * uy + uz * uz);
      ux /= ul;
      uy /= ul;
      uz /= ul;
      if (sign.rot() != 0.0F) {
         double a = -Math.toRadians(sign.rot());
         double c = Math.cos(a);
         double s = Math.sin(a);
         float cx = ny * uz - nz * uy;
         float cy = nz * ux - nx * uz;
         float cz = nx * uy - ny * ux;
         ux = (float)(ux * c + cx * s);
         uy = (float)(uy * c + cy * s);
         uz = (float)(uz * c + cz * s);
      }

      float rx = uy * nz - uz * ny;
      float ry = uz * nx - ux * nz;
      float rz = ux * ny - uy * nx;
      float rl = (float)Math.sqrt(rx * rx + ry * ry + rz * rz);
      rx /= rl;
      ry /= rl;
      rz /= rl;
      float h = sign.size();
      return new MarkingSurfaces.Frame(sign.x(), sign.y(), sign.z(), nx, ny, nz, ux, uy, uz, rx, ry, rz, h, h * aspect, Math.max(0.09375F, 0.3F * h));
   }

   public float[] lay(String body, VehicleMarkings.Marking sign, float aspect) {
      MarkingSurfaces.LaidKey key = new MarkingSurfaces.LaidKey(body, sign, Math.round(aspect * 1000.0F));
      float[] done = this.laid.get(key);
      if (done != null) {
         return done;
      } else {
         if (this.laid.size() >= 256) {
            this.laid.clear();
         }

         done = layNow(this.bodies.get(body), frame(sign, aspect));
         this.laid.put(key, done);
         return done;
      }
   }

   private static float[] layNow(MarkingSurfaces.Body b, MarkingSurfaces.Frame f) {
      if (b != null && b.count != 0) {
         float bx0 = Float.MAX_VALUE;
         float by0 = Float.MAX_VALUE;
         float bz0 = Float.MAX_VALUE;
         float bx1 = -Float.MAX_VALUE;
         float by1 = -Float.MAX_VALUE;
         float bz1 = -Float.MAX_VALUE;

         for (int i = 0; i < 8; i++) {
            float sr = (i & 1) == 0 ? -f.width() / 2.0F : f.width() / 2.0F;
            float su = (i & 2) == 0 ? -f.height() / 2.0F : f.height() / 2.0F;
            float sn = (i & 4) == 0 ? -f.depth() : f.depth();
            float x = f.mx() + f.rx() * sr + f.ux() * su + f.nx() * sn;
            float y = f.my() + f.ry() * sr + f.uy() * su + f.ny() * sn;
            float z = f.mz() + f.rz() * sr + f.uz() * su + f.nz() * sn;
            bx0 = Math.min(bx0, x);
            by0 = Math.min(by0, y);
            bz0 = Math.min(bz0, z);
            bx1 = Math.max(bx1, x);
            by1 = Math.max(by1, y);
            bz1 = Math.max(bz1, z);
         }

         float[] poly = new float[72];
         float[] next = new float[72];
         MarkingSurfaces.FloatList out = new MarkingSurfaces.FloatList();

         for (int t = 0; t < b.count; t++) {
            float fnx = b.nrm[t * 3];
            float fny = b.nrm[t * 3 + 1];
            float fnz = b.nrm[t * 3 + 2];
            if (!(fnx * f.nx() + fny * f.ny() + fnz * f.nz() < 0.35F)) {
               int o = t * 9;
               float[] q = b.tri;
               if (!(Math.max(q[o], Math.max(q[o + 3], q[o + 6])) < bx0)
                  && !(Math.min(q[o], Math.min(q[o + 3], q[o + 6])) > bx1)
                  && !(Math.max(q[o + 1], Math.max(q[o + 4], q[o + 7])) < by0)
                  && !(Math.min(q[o + 1], Math.min(q[o + 4], q[o + 7])) > by1)
                  && !(Math.max(q[o + 2], Math.max(q[o + 5], q[o + 8])) < bz0)
                  && !(Math.min(q[o + 2], Math.min(q[o + 5], q[o + 8])) > bz1)) {
                  for (int i = 0; i < 3; i++) {
                     corner(poly, i, f, q[o + i * 3], q[o + i * 3 + 1], q[o + i * 3 + 2]);
                  }

                  int n = clipToSign(poly, 3, next, f);
                  if (n >= 3) {
                     emit(out, poly, n, f, fnx, fny, fnz);
                  }
               }
            }
         }

         return out.toArray();
      } else {
         return new float[0];
      }
   }

   private static void corner(float[] poly, int i, MarkingSurfaces.Frame f, float x, float y, float z) {
      float dx = x - f.mx();
      float dy = y - f.my();
      float dz = z - f.mz();
      poly[i * 6] = dx * f.rx() + dy * f.ry() + dz * f.rz();
      poly[i * 6 + 1] = dx * f.ux() + dy * f.uy() + dz * f.uz();
      poly[i * 6 + 2] = dx * f.nx() + dy * f.ny() + dz * f.nz();
      poly[i * 6 + 3] = x;
      poly[i * 6 + 4] = y;
      poly[i * 6 + 5] = z;
   }

   private static int clipToSign(float[] poly, int n, float[] next, MarkingSurfaces.Frame f) {
      n = clip(poly, n, next, 0, -f.width() / 2.0F, 1);
      n = clip(next, n, poly, 0, f.width() / 2.0F, -1);
      n = clip(poly, n, next, 1, -f.height() / 2.0F, 1);
      n = clip(next, n, poly, 1, f.height() / 2.0F, -1);
      n = clip(poly, n, next, 2, -f.depth(), 1);
      return clip(next, n, poly, 2, f.depth(), -1);
   }

   static int clip(float[] in, int n, float[] out, int axis, float at, int side) {
      int m = 0;

      for (int i = 0; i < n; i++) {
         int j = (i + 1) % n;
         float a = (in[i * 6 + axis] - at) * side;
         float b = (in[j * 6 + axis] - at) * side;
         if (a >= 0.0F && m < 12) {
            System.arraycopy(in, i * 6, out, m++ * 6, 6);
         }

         if (a >= 0.0F != b >= 0.0F && m < 12) {
            float t = a / (a - b);

            for (int k = 0; k < 6; k++) {
               out[m * 6 + k] = in[i * 6 + k] + (in[j * 6 + k] - in[i * 6 + k]) * t;
            }

            m++;
         }
      }

      return m;
   }

   private static void emit(MarkingSurfaces.FloatList list, float[] poly, int n, MarkingSurfaces.Frame f, float nx, float ny, float nz) {
      for (int i = 1; i + 1 < n; i += 2) {
         emitCorner(list, poly, 0, f, nx, ny, nz);
         emitCorner(list, poly, i, f, nx, ny, nz);
         emitCorner(list, poly, i + 1, f, nx, ny, nz);
         emitCorner(list, poly, Math.min(i + 2, n - 1), f, nx, ny, nz);
      }
   }

   private static void emitCorner(MarkingSurfaces.FloatList list, float[] poly, int i, MarkingSurfaces.Frame f, float nx, float ny, float nz) {
      float u = poly[i * 6] / f.width() + 0.5F;
      float v = 0.5F - poly[i * 6 + 1] / f.height();
      list.add(poly[i * 6 + 3] + nx * 0.006F, poly[i * 6 + 4] + ny * 0.006F, poly[i * 6 + 5] + nz * 0.006F, u, v, nx, ny, nz);
   }

   public MarkingSurfaces.Hit pick(String body, double ox, double oy, double oz, double dx, double dy, double dz) {
      MarkingSurfaces.Body b = this.bodies.get(body);
      if (b == null) {
         return null;
      } else {
         double best = Double.MAX_VALUE;
         int found = -1;

         for (int t = 0; t < b.count; t++) {
            if (!(b.nrm[t * 3] * dx + b.nrm[t * 3 + 1] * dy + b.nrm[t * 3 + 2] * dz >= 0.0)) {
               double d = triangle(b.tri, t * 9, ox, oy, oz, dx, dy, dz);
               if (d < best) {
                  best = d;
                  found = t;
               }
            }
         }

         return found < 0
            ? null
            : new MarkingSurfaces.Hit(
               body,
               best,
               (float)(ox + dx * best),
               (float)(oy + dy * best),
               (float)(oz + dz * best),
               b.nrm[found * 3],
               b.nrm[found * 3 + 1],
               b.nrm[found * 3 + 2]
            );
      }
   }

   private static double triangle(float[] q, int o, double ox, double oy, double oz, double dx, double dy, double dz) {
      double ax = q[o];
      double ay = q[o + 1];
      double az = q[o + 2];
      double e1x = q[o + 3] - ax;
      double e1y = q[o + 4] - ay;
      double e1z = q[o + 5] - az;
      double e2x = q[o + 6] - ax;
      double e2y = q[o + 7] - ay;
      double e2z = q[o + 8] - az;
      double px = dy * e2z - dz * e2y;
      double py = dz * e2x - dx * e2z;
      double pz = dx * e2y - dy * e2x;
      double det = e1x * px + e1y * py + e1z * pz;
      if (Math.abs(det) < 1.0E-12) {
         return Double.MAX_VALUE;
      } else {
         double inv = 1.0 / det;
         double tx = ox - ax;
         double ty = oy - ay;
         double tz = oz - az;
         double u = (tx * px + ty * py + tz * pz) * inv;
         if (!(u < 0.0) && !(u > 1.0)) {
            double qx = ty * e1z - tz * e1y;
            double qy = tz * e1x - tx * e1z;
            double qz = tx * e1y - ty * e1x;
            double v = (dx * qx + dy * qy + dz * qz) * inv;
            if (!(v < 0.0) && !(u + v > 1.0)) {
               double t = (e2x * qx + e2y * qy + e2z * qz) * inv;
               return t > 1.0E-6 ? t : Double.MAX_VALUE;
            } else {
               return Double.MAX_VALUE;
            }
         } else {
            return Double.MAX_VALUE;
         }
      }
   }

   public MarkingSurfaces.Hit spot(String body, int side) {
      float[] b = this.bounds(body);
      if (b == null) {
         return null;
      } else {
         double cx = (b[0] + b[3]) / 2.0F;
         double cy = b[1] + (b[4] - b[1]) * 0.55;
         double cz = (b[2] + b[5]) / 2.0F;
         double far = Math.max(b[3] - b[0], Math.max(b[4] - b[1], b[5] - b[2])) + 1.0F;

         return switch (side) {
            case 0 -> this.pick(body, b[3] + 1.0F, cy, cz, -1.0, 0.0, 0.0);
            case 1 -> this.pick(body, b[0] - 1.0F, cy, cz, 1.0, 0.0, 0.0);
            case 2 -> this.pick(body, cx, cy, b[5] + 1.0F, 0.0, 0.0, -1.0);
            case 3 -> this.pick(body, cx, cy, b[2] - 1.0F, 0.0, 0.0, 1.0);
            default -> this.pick(body, cx, b[4] + far, cz, 0.0, -1.0, 0.0);
         };
      }
   }

   static final class Body {
      float[] tri = new float[576];
      float[] nrm = new float[192];
      int count;
      float minX = Float.MAX_VALUE;
      float minY = Float.MAX_VALUE;
      float minZ = Float.MAX_VALUE;
      float maxX = -Float.MAX_VALUE;
      float maxY = -Float.MAX_VALUE;
      float maxZ = -Float.MAX_VALUE;

      void add(float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float sx, float sy, float sz) {
         float ux = bx - ax;
         float uy = by - ay;
         float uz = bz - az;
         float vx = cx - ax;
         float vy = cy - ay;
         float vz = cz - az;
         float nx = uy * vz - uz * vy;
         float ny = uz * vx - ux * vz;
         float nz = ux * vy - uy * vx;
         float l = (float)Math.sqrt(nx * nx + ny * ny + nz * nz);
         if (l > 1.0E-9F) {
            nx /= l;
            ny /= l;
            nz /= l;
            if (nx * sx + ny * sy + nz * sz < 0.0F) {
               nx = -nx;
               ny = -ny;
               nz = -nz;
            }

            if (this.count * 9 + 9 > this.tri.length) {
               this.tri = Arrays.copyOf(this.tri, this.tri.length * 2);
               this.nrm = Arrays.copyOf(this.nrm, this.nrm.length * 2);
            }

            int t = this.count * 9;
            this.tri[t] = ax;
            this.tri[t + 1] = ay;
            this.tri[t + 2] = az;
            this.tri[t + 3] = bx;
            this.tri[t + 4] = by;
            this.tri[t + 5] = bz;
            this.tri[t + 6] = cx;
            this.tri[t + 7] = cy;
            this.tri[t + 8] = cz;
            this.nrm[this.count * 3] = nx;
            this.nrm[this.count * 3 + 1] = ny;
            this.nrm[this.count * 3 + 2] = nz;
            this.count++;

            for (int k = 0; k < 9; k += 3) {
               float x = this.tri[t + k];
               float y = this.tri[t + k + 1];
               float z = this.tri[t + k + 2];
               this.minX = Math.min(this.minX, x);
               this.minY = Math.min(this.minY, y);
               this.minZ = Math.min(this.minZ, z);
               this.maxX = Math.max(this.maxX, x);
               this.maxY = Math.max(this.maxY, y);
               this.maxZ = Math.max(this.maxZ, z);
            }
         }
      }
   }

   static final class FloatList {
      private float[] data = new float[64];
      private int size;

      void add(float... v) {
         if (this.size + v.length > this.data.length) {
            this.data = Arrays.copyOf(this.data, Math.max(this.data.length * 2, this.size + v.length));
         }

         System.arraycopy(v, 0, this.data, this.size, v.length);
         this.size += v.length;
      }

      float[] toArray() {
         return Arrays.copyOf(this.data, this.size);
      }
   }

   record Frame(
      float mx,
      float my,
      float mz,
      float nx,
      float ny,
      float nz,
      float ux,
      float uy,
      float uz,
      float rx,
      float ry,
      float rz,
      float height,
      float width,
      float depth
   ) {
   }

   public record Hit(String body, double t, float x, float y, float z, float nx, float ny, float nz) {
   }

   private record LaidKey(String body, VehicleMarkings.Marking sign, int aspect) {
   }
}
