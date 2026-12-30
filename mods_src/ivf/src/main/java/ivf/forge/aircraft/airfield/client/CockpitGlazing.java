package ivf.forge.aircraft.airfield.client;

import com.mojang.blaze3d.platform.NativeImage;
import ivf.aircraft.Su25Points;
import ivf.aircraft.ah1z.Ah1zPoints;
import ivf.aircraft.f16.F16Definition;
import ivf.aircraft.mi8.Mi8Points;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.ah1z.Ah1zEntity;
import ivf.forge.aircraft.f16.F16Entity;
import ivf.forge.aircraft.frame.AircraftEntity;
import ivf.forge.aircraft.mi8.Mi8Entity;
import ivf.forge.client.ForgeModelResources;
import ivf.physics.math.Vec3;
import ivf.render.model.ObjModel;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class CockpitGlazing {
   private static final double CELL = 0.0625;
   private static final Map<Class<?>, CockpitGlazing.Spec> SPECS = new HashMap<>();
   private static final Map<Class<?>, CockpitGlazing> BUILT = new HashMap<>();
   private static final Set<Class<?>> FAILED = new HashSet<>();
   private static final Map<Class<?>, CompletableFuture<CockpitGlazing>> BUILDING = new HashMap<>();
   public static final double NEAR = 0.1;
   public static final double FAR = 2.4;
   public static final double SKIN = 0.07;
   public static final double BACKED = 0.3;
   private static final Vec3[] LEANS = new Vec3[]{
      Vec3.ZERO, new Vec3(0.18, 0.05, 0.1), new Vec3(-0.18, 0.05, 0.1), new Vec3(0.0, 0.12, 0.25), new Vec3(0.0, 0.1, -0.1)
   };
   final CockpitGlazing.Spec spec;
   final List<CockpitGlazing.Pane> panes;
   final int cells;
   final int runs;

   public static void register(Class<? extends AircraftEntity> type, CockpitGlazing.Spec spec) {
      SPECS.put(type, spec);
   }

   public static CockpitGlazing.Spec spec(AircraftEntity e) {
      return SPECS.get(e.getClass());
   }

   private CockpitGlazing(CockpitGlazing.Spec spec, List<CockpitGlazing.Pane> panes) {
      this.spec = spec;
      this.panes = panes;
      this.cells = panes.stream().mapToInt(p -> p.cells.size()).sum();
      this.runs = panes.stream().mapToInt(p -> p.runs.size()).sum();
   }

   public static CockpitGlazing of(AircraftEntity e) {
      Class<? extends AircraftEntity> type = (Class<? extends AircraftEntity>)e.getClass();
      CockpitGlazing built = BUILT.get(type);
      if (built == null && !FAILED.contains(type)) {
         CockpitGlazing.Spec spec = SPECS.get(type);
         if (spec == null) {
            return null;
         } else {
            Logger log = LoggerFactory.getLogger("ivf");
            CompletableFuture<CockpitGlazing> job = BUILDING.get(type);
            if (job == null) {
               try {
                  ObjModel model = ForgeModelResources.get().model(spec.model());

                  CockpitGlazing.Sheet sheet;
                  try (InputStream in = Minecraft.getInstance().getResourceManager().open(new ResourceLocation(spec.sheet()))) {
                     NativeImage image = NativeImage.read(in);

                     try {
                        sheet = CockpitGlazing.Sheet.of(image);
                     } catch (Throwable var15) {
                        if (image != null) {
                           try {
                              image.close();
                           } catch (Throwable var13) {
                              var15.addSuppressed(var13);
                           }
                        }

                        throw var15;
                     }

                     if (image != null) {
                        image.close();
                     }
                  }

                  BUILDING.put(type, CompletableFuture.supplyAsync(() -> build(spec, model, sheet)));
               } catch (Exception var17) {
                  FAILED.add(type);
                  log.warn("IVF glazing: no model for {}", type.getSimpleName(), var17);
               }

               return null;
            } else if (!job.isDone()) {
               return null;
            } else {
               BUILDING.remove(type);

               try {
                  built = job.join();
                  BUILT.put(type, built);
                  log.info(
                     "IVF glazing: {} panes, {} texels in {} runs for {}", new Object[]{built.panes.size(), built.cells, built.runs, type.getSimpleName()}
                  );
               } catch (RuntimeException var14) {
                  FAILED.add(type);
                  log.warn("IVF glazing: none for {}", type.getSimpleName(), var14);
               }

               return built;
            }
         }
      } else {
         return built;
      }
   }

   public static void clear() {
      BUILT.clear();
      FAILED.clear();
      BUILDING.clear();
   }

   private static CockpitGlazing build(CockpitGlazing.Spec spec, ObjModel model, CockpitGlazing.Sheet sheet) {
      ArrayList<CockpitGlazing.Tri> tris = new ArrayList<>();

      for (ObjModel.Mesh mesh : model.meshes()) {
         if (!"hud".equals(mesh.material())) {
            boolean glazed = spec.meshes().contains(mesh.name());
            boolean whole = glazed && spec.tinted() && "glass".equals(mesh.material());
            List<ObjModel.Vertex> v = mesh.vertices();

            for (int t = 0; t + 2 < v.size(); t += 3) {
               CockpitGlazing.Tri tri = new CockpitGlazing.Tri(v.get(t), v.get(t + 1), v.get(t + 2), mesh.name(), glazed, whole, sheet);
               if (tri.normal != null) {
                  boolean near = false;

                  for (Vec3 eye : spec.eyes()) {
                     near |= tri.a.subtract(eye).length() < 3.9 || tri.b.subtract(eye).length() < 3.9 || tri.c.subtract(eye).length() < 3.9;
                  }

                  if (near) {
                     tris.add(tri);
                  }
               }
            }
         }
      }

      ArrayList<Vec3> eyes = new ArrayList<>();

      for (Vec3 eye : spec.eyes()) {
         for (Vec3 lean : LEANS) {
            eyes.add(eye.add(lean));
         }
      }

      LinkedHashMap<String, CockpitGlazing.Pane> panes = new LinkedHashMap<>();
      HashSet<Long> seen = new HashSet<>();

      for (CockpitGlazing.Tri tri : tris) {
         if (tri.glazed) {
            double det = (tri.ub - tri.ua) * (tri.vc - tri.va) - (tri.uc - tri.ua) * (tri.vb - tri.va);
            if (!(Math.abs(det) < 1.0E-6)) {
               double u0 = Math.min(tri.ua, Math.min(tri.ub, tri.uc));
               double u1 = Math.max(tri.ua, Math.max(tri.ub, tri.uc));
               double v0 = Math.min(tri.va, Math.min(tri.vb, tri.vc));
               double v1 = Math.max(tri.va, Math.max(tri.vb, tri.vc));
               Vec3 out = tri.normal;
               Vec3 centre = tri.a.add(tri.b).add(tri.c).multiply(0.3333333333333333);
               if (out.dot(centre.subtract(nearest(spec.eyes(), centre))) < 0.0) {
                  out = out.multiply(-1.0);
               }

               CockpitGlazing.Pane pane = null;

               for (int y = (int)Math.floor(v0); y < Math.ceil(v1); y++) {
                  int from = -1;

                  for (int x = (int)Math.floor(u0); x <= Math.ceil(u1); x++) {
                     boolean on = x < Math.ceil(u1) && (tri.whole || sheet.clear(x + 0.5, y + 0.5));
                     if (on) {
                        double u = x + 0.5;
                        double v = y + 0.5;
                        double s = ((u - tri.ua) * (tri.vc - tri.va) - (tri.uc - tri.ua) * (v - tri.va)) / det;
                        double tx = ((tri.ub - tri.ua) * (v - tri.va) - (u - tri.ua) * (tri.vb - tri.va)) / det;
                        on = s >= -1.0E-6 && tx >= -1.0E-6 && s + tx <= 1.000001;
                        if (on) {
                           Vec3 p = tri.at(u, v, det);
                           on = shown(p, tri, tris, eyes, sheet, spec.tinted()) && exposed(p, tri, out, tris, spec.tinted()) && seen.add(key(p));
                        }
                     }

                     if (on) {
                        if (pane == null) {
                           pane = pane(panes, spec, tri, out);
                        }

                        boolean edge = u1 - u0 > 3.0 && (x - 1 < u0 - 0.5 || x + 2 > u1 + 0.5) || v1 - v0 > 3.0 && (y - 1 < v0 - 0.5 || y + 2 > v1 + 0.5);
                        pane.cells.add(cell(tri, det, x, x + 1, y, u0, u1, v0, v1, !sheet.clear(x + 0.5, y + 0.5) ? 1 : (edge ? 2 : 0), x * 7349 + y * 9151));
                        if (from < 0) {
                           from = x;
                        }
                     } else if (from >= 0) {
                        pane.runs.add(cell(tri, det, from, x, y, u0, u1, v0, v1, 0, 0));
                        from = -1;
                     }
                  }
               }
            }
         }
      }

      for (CockpitGlazing.Opening o : spec.openings()) {
         Vec3 out = o.c().subtract(o.a()).cross(o.d().subtract(o.b())).normalized();
         Vec3 middle = o.a().add(o.b()).add(o.c()).add(o.d()).multiply(0.25);
         if (out.dot(middle.subtract(nearest(spec.eyes(), middle))) < 0.0) {
            out = out.multiply(-1.0);
         }

         CockpitGlazing.Pane pane = new CockpitGlazing.Pane(
            o.object(),
            out,
            middle,
            Math.min(Math.min(o.a().y(), o.b().y()), Math.min(o.c().y(), o.d().y())),
            Math.max(Math.max(o.a().y(), o.b().y()), Math.max(o.c().y(), o.d().y()))
         );
         int across = (int)Math.ceil(Math.max(o.b().subtract(o.a()).length(), o.c().subtract(o.d()).length()) / 0.0625);
         int down = (int)Math.ceil(Math.max(o.d().subtract(o.a()).length(), o.c().subtract(o.b()).length()) / 0.0625);

         for (int j = 0; j < down; j++) {
            Vec3 l0 = mix(o.a(), o.d(), (double)j / down);
            Vec3 r0 = mix(o.b(), o.c(), (double)j / down);
            Vec3 l1 = mix(o.a(), o.d(), (j + 1.0) / down);
            Vec3 r1 = mix(o.b(), o.c(), (j + 1.0) / down);
            pane.runs.add(new CockpitGlazing.Cell(l0, r0, r1, l1, 0, 0));

            for (int i = 0; i < across; i++) {
               pane.cells
                  .add(
                     new CockpitGlazing.Cell(
                        mix(l0, r0, (double)i / across),
                        mix(l0, r0, (i + 1.0) / across),
                        mix(l1, r1, (i + 1.0) / across),
                        mix(l1, r1, (double)i / across),
                        0,
                        i * 7349 + j * 9151 + panes.size() * 3571
                     )
                  );
            }
         }

         panes.put("opening " + panes.size(), pane);
      }

      return new CockpitGlazing(spec, List.copyOf(panes.values()));
   }

   private static Vec3 mix(Vec3 a, Vec3 b, double t) {
      return a.add(b.subtract(a).multiply(t));
   }

   private static CockpitGlazing.Cell cell(
      CockpitGlazing.Tri t, double det, int x0, int x1, int y, double u0, double u1, double v0, double v1, int paint, int seed
   ) {
      double l = Math.max(u0, (double)x0);
      double r = Math.min(u1, (double)x1);
      double top = Math.max(v0, (double)y);
      double low = Math.min(v1, (double)(y + 1));
      return new CockpitGlazing.Cell(t.at(l, top, det), t.at(r, top, det), t.at(r, low, det), t.at(l, low, det), paint, seed);
   }

   private static CockpitGlazing.Pane pane(Map<String, CockpitGlazing.Pane> panes, CockpitGlazing.Spec spec, CockpitGlazing.Tri tri, Vec3 out) {
      String key = tri.mesh
         + "|"
         + Math.round(out.x() * 50.0)
         + "|"
         + Math.round(out.y() * 50.0)
         + "|"
         + Math.round(out.z() * 50.0)
         + "|"
         + Math.round(out.dot(tri.a) * 50.0);
      return panes.computeIfAbsent(
         key,
         k -> new CockpitGlazing.Pane(
            spec.opening().contains(tri.mesh) ? tri.mesh : null,
            out,
            tri.a.add(tri.c).multiply(0.5),
            Math.min(tri.a.y(), Math.min(tri.b.y(), tri.c.y())),
            Math.max(tri.a.y(), Math.max(tri.b.y(), tri.c.y()))
         )
      );
   }

   private static long key(Vec3 p) {
      return (Math.round(p.x() * 200.0) & 2097151L) << 42 | (Math.round(p.y() * 200.0) & 2097151L) << 21 | Math.round(p.z() * 200.0) & 2097151L;
   }

   private static Vec3 nearest(List<Vec3> eyes, Vec3 p) {
      Vec3 best = eyes.get(0);

      for (Vec3 e : eyes) {
         if (e.subtract(p).lengthSquared() < best.subtract(p).lengthSquared()) {
            best = e;
         }
      }

      return best;
   }

   private static boolean shown(Vec3 p, CockpitGlazing.Tri of, List<CockpitGlazing.Tri> tris, List<Vec3> eyes, CockpitGlazing.Sheet sheet, boolean tinted) {
      label123:
      for (Vec3 eye : eyes) {
         Vec3 d = p.subtract(eye);
         double far = d.length();
         if (!(far < 0.1) && !(far > 2.4)) {
            d = d.multiply(1.0 / far);
            if (!(Math.abs(d.dot(of.normal)) < 0.08)) {
               for (CockpitGlazing.Tri t : tris) {
                  if (t != of) {
                     double e1x = t.b.x() - t.a.x();
                     double e1y = t.b.y() - t.a.y();
                     double e1z = t.b.z() - t.a.z();
                     double e2x = t.c.x() - t.a.x();
                     double e2y = t.c.y() - t.a.y();
                     double e2z = t.c.z() - t.a.z();
                     double px = d.y() * e2z - d.z() * e2y;
                     double py = d.z() * e2x - d.x() * e2z;
                     double pz = d.x() * e2y - d.y() * e2x;
                     double det = e1x * px + e1y * py + e1z * pz;
                     if (!(Math.abs(det) < 1.0E-12)) {
                        double sx = eye.x() - t.a.x();
                        double sy = eye.y() - t.a.y();
                        double sz = eye.z() - t.a.z();
                        double u = (sx * px + sy * py + sz * pz) / det;
                        if (!(u < 0.0) && !(u > 1.0)) {
                           double qx = sy * e1z - sz * e1y;
                           double qy = sz * e1x - sx * e1z;
                           double qz = sx * e1y - sy * e1x;
                           double v = (d.x() * qx + d.y() * qy + d.z() * qz) / det;
                           if (!(v < 0.0) && !(u + v > 1.0)) {
                              double at = (e2x * qx + e2y * qy + e2z * qz) / det;
                              if (!(at < 0.02) && !(at > far + 0.3) && (!tinted || t.glazed || !(t.normal.dot(d) > 0.0))) {
                                 boolean clear = t.whole
                                    || t.glazed && sheet.clear(t.ua + u * (t.ub - t.ua) + v * (t.uc - t.ua), t.va + u * (t.vb - t.va) + v * (t.vc - t.va));
                                 double facing = d.dot(of.normal);
                                 boolean skin = t.glazed
                                    && t.normal.dot(of.normal) * Math.signum(t.normal.dot(d)) * Math.signum(facing) > 0.8
                                    && Math.abs(at - far) * Math.abs(facing) < 0.07;
                                 if (at < far - 0.001
                                    ? !skin && !clear && !empty(t, u, v, sheet)
                                       || !skin && clear && at > 0.1 && far - at > 0.07 && Math.abs(d.dot(t.normal)) > 0.3
                                    : at > far + 0.002 && (skin || !tinted && !clear && !empty(t, u, v, sheet))) {
                                    continue label123;
                                 }
                              }
                           }
                        }
                     }
                  }
               }

               return true;
            }
         }
      }

      return false;
   }

   private static boolean exposed(Vec3 p, CockpitGlazing.Tri of, Vec3 out, List<CockpitGlazing.Tri> tris, boolean tinted) {
      label49:
      for (Vec3 d : List.of(out, out.add(new Vec3(0.0, 0.6, 0.0)).normalized(), out.add(new Vec3(0.0, 0.3, 0.5)).normalized())) {
         if (!(d.dot(out) < 0.2)) {
            for (CockpitGlazing.Tri t : tris) {
               if (t != of && (!tinted || t.glazed)) {
                  double e1x = t.b.x() - t.a.x();
                  double e1y = t.b.y() - t.a.y();
                  double e1z = t.b.z() - t.a.z();
                  double e2x = t.c.x() - t.a.x();
                  double e2y = t.c.y() - t.a.y();
                  double e2z = t.c.z() - t.a.z();
                  double px = d.y() * e2z - d.z() * e2y;
                  double py = d.z() * e2x - d.x() * e2z;
                  double pz = d.x() * e2y - d.y() * e2x;
                  double det = e1x * px + e1y * py + e1z * pz;
                  if (!(Math.abs(det) < 1.0E-12)) {
                     double sx = p.x() - t.a.x();
                     double sy = p.y() - t.a.y();
                     double sz = p.z() - t.a.z();
                     double u = (sx * px + sy * py + sz * pz) / det;
                     if (!(u < 0.0) && !(u > 1.0)) {
                        double qx = sy * e1z - sz * e1y;
                        double qy = sz * e1x - sx * e1z;
                        double qz = sx * e1y - sy * e1x;
                        double v = (d.x() * qx + d.y() * qy + d.z() * qz) / det;
                        if (!(v < 0.0) && !(u + v > 1.0) && (e2x * qx + e2y * qy + e2z * qz) / det > 0.004) {
                           continue label49;
                        }
                     }
                  }
               }
            }

            return true;
         }
      }

      return false;
   }

   private static boolean empty(CockpitGlazing.Tri t, double u, double v, CockpitGlazing.Sheet sheet) {
      return sheet.clear(t.ua + u * (t.ub - t.ua) + v * (t.uc - t.ua), t.va + u * (t.vb - t.va) + v * (t.vc - t.va));
   }

   static List<CockpitGlazing.Opening> cobraWindows() {
      ArrayList<CockpitGlazing.Opening> out = new ArrayList<>();

      for (int side : new int[]{1, -1}) {
         String front = side > 0 ? "hatch1" : null;
         String rear = side < 0 ? "hatch2" : null;
         out.add(window(rear, side, 0.61, 2.48, 3.19, 0.61, 2.79, 1.88, 0.555, 3.24, 1.8, 0.55, 3.18, 3.44));
         out.add(window(rear, side, 0.55, 3.18, 3.44, 0.555, 3.24, 1.8, 0.37, 3.47, 1.5, 0.36, 3.36, 3.5));
         out.add(window(front, side, 0.62, 2.4, 3.32, 0.46, 2.21, 4.76, 0.37, 2.62, 4.79, 0.59, 2.79, 3.43));
         out.add(window(front, side, 0.59, 2.79, 3.43, 0.37, 2.62, 4.79, 0.37, 3.1, 4.2, 0.56, 3.16, 3.55));
         out.add(window(front, side, 0.56, 3.16, 3.55, 0.37, 3.1, 4.2, 0.365, 3.13, 4.16, 0.36, 3.35, 3.55));
      }

      return List.copyOf(out);
   }

   private static CockpitGlazing.Opening window(String object, int side, double... p) {
      return new CockpitGlazing.Opening(
         object, new Vec3(side * p[0], p[1], p[2]), new Vec3(side * p[3], p[4], p[5]), new Vec3(side * p[6], p[7], p[8]), new Vec3(side * p[9], p[10], p[11])
      );
   }

   public static void registerTypes() {
      Vec3 up = new Vec3(0.0, 0.95, 0.0);
      register(
         Su25Entity.class,
         new CockpitGlazing.Spec(
            "ivf:objmodels/qmp/su25/su25.obj",
            "ivf:textures/qmp/su25/su25_green.png",
            Set.of("body", "kabina"),
            List.of(Su25Points.SEAT.add(up)),
            Set.of("kabina"),
            List.of("kabina"),
            4.0,
            false
         )
      );
      register(
         F16Entity.class,
         new CockpitGlazing.Spec(
            "ivf:objmodels/f16/f16.obj",
            "ivf:textures/f16/f16_grey.png",
            Set.of("canopy"),
            List.of(F16Definition.EYE),
            Set.of("canopy"),
            List.of("canopy"),
            4.0,
            true
         )
      );
      Vec3 cobra = new Vec3(0.0, 0.95, 0.0);
      register(
         Ah1zEntity.class,
         new CockpitGlazing.Spec(
            "ivf:objmodels/qmp/ah1z/ah1z.obj",
            "ivf:textures/qmp/ah1z/ah1z_marine.png",
            Set.of("body", "hatch1", "hatch2"),
            List.of(Ah1zPoints.SEAT_REAR.add(cobra), Ah1zPoints.SEAT_FRONT.add(cobra)),
            Set.of("hatch1", "hatch2"),
            List.of("hatch2", "hatch1"),
            1.0,
            false,
            cobraWindows()
         )
      );
      Vec3 mi8 = new Vec3(0.0, 0.95, 0.0);
      register(
         Mi8Entity.class,
         new CockpitGlazing.Spec(
            "ivf:objmodels/mi8/mi8.obj",
            "ivf:textures/mi8/mi8_camo.png",
            Set.of("body", "mi8", "door", "door2"),
            List.of(Mi8Points.SEAT_LEFT.add(mi8), Mi8Points.SEAT_RIGHT.add(mi8)),
            Set.of("door", "door2"),
            List.of(),
            1.0,
            false
         )
      );
   }

   record Cell(Vec3 a, Vec3 b, Vec3 c, Vec3 d, int paint, int seed) {
   }

   public record Opening(String object, Vec3 a, Vec3 b, Vec3 c, Vec3 d) {
   }

   static final class Pane {
      final String object;
      final Vec3 normal;
      final Vec3 middle;
      final double low;
      final double high;
      final List<CockpitGlazing.Cell> cells = new ArrayList<>();
      final List<CockpitGlazing.Cell> runs = new ArrayList<>();

      Pane(String object, Vec3 normal, Vec3 middle, double low, double high) {
         this.object = object;
         this.normal = normal;
         this.middle = middle;
         this.low = low;
         this.high = high;
      }
   }

   private record Sheet(int width, int height, BitSet clear) {
      static CockpitGlazing.Sheet of(NativeImage image) {
         BitSet bits = new BitSet(image.getWidth() * image.getHeight());

         for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
               if (image.getPixelRGBA(x, y) >>> 24 < 250) {
                  bits.set(y * image.getWidth() + x);
               }
            }
         }

         return new CockpitGlazing.Sheet(image.getWidth(), image.getHeight(), bits);
      }

      boolean clear(double px, double py) {
         int x = Math.max(0, Math.min(this.width - 1, (int)Math.floor(px)));
         int y = Math.max(0, Math.min(this.height - 1, (int)Math.floor(py)));
         return this.clear.get(y * this.width + x);
      }
   }

   public record Spec(
      String model,
      String sheet,
      Set<String> meshes,
      List<Vec3> eyes,
      Set<String> opening,
      List<String> shelter,
      double airspeedScale,
      boolean tinted,
      List<CockpitGlazing.Opening> openings
   ) {
      public Spec(
         String model, String sheet, Set<String> meshes, List<Vec3> eyes, Set<String> opening, List<String> shelter, double airspeedScale, boolean tinted
      ) {
         this(model, sheet, meshes, eyes, opening, shelter, airspeedScale, tinted, List.of());
      }

      public Vec3 eye() {
         return this.eyes.get(0);
      }
   }

   private static final class Tri {
      final Vec3 a;
      final Vec3 b;
      final Vec3 c;
      final Vec3 normal;
      final double ua;
      final double va;
      final double ub;
      final double vb;
      final double uc;
      final double vc;
      final String mesh;
      final boolean glazed;
      final boolean whole;

      Tri(ObjModel.Vertex p, ObjModel.Vertex q, ObjModel.Vertex r, String mesh, boolean glazed, boolean whole, CockpitGlazing.Sheet s) {
         this.whole = whole;
         this.a = p.position();
         this.b = q.position();
         this.c = r.position();
         Vec3 n = this.b.subtract(this.a).cross(this.c.subtract(this.a));
         this.normal = n.lengthSquared() < 1.0E-14 ? null : n.normalized();
         this.ua = p.u() * s.width;
         this.va = p.v() * s.height;
         this.ub = q.u() * s.width;
         this.vb = q.v() * s.height;
         this.uc = r.u() * s.width;
         this.vc = r.v() * s.height;
         this.mesh = mesh;
         this.glazed = glazed;
      }

      Vec3 at(double u, double v, double det) {
         double s = ((u - this.ua) * (this.vc - this.va) - (this.uc - this.ua) * (v - this.va)) / det;
         double t = ((this.ub - this.ua) * (v - this.va) - (u - this.ua) * (this.vb - this.va)) / det;
         return this.a.add(this.b.subtract(this.a).multiply(s)).add(this.c.subtract(this.a).multiply(t));
      }
   }
}
