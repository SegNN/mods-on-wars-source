package ivf.render.model;

import ivf.physics.math.Vec3;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class ObjParser {
   private final ObjParser.Limits limits;
   private final ObjParser.Policy policy;

   public ObjParser() {
      this(ObjParser.Limits.defaults(), ObjParser.Policy.STRICT);
   }

   public ObjParser(ObjParser.Policy policy) {
      this(ObjParser.Limits.defaults(), policy);
   }

   public ObjParser(ObjParser.Limits limits) {
      this(limits, ObjParser.Policy.STRICT);
   }

   public ObjParser(ObjParser.Limits limits, ObjParser.Policy policy) {
      this.limits = Objects.requireNonNull(limits);
      this.policy = Objects.requireNonNull(policy);
   }

   public ObjModel parse(Reader input, String source) throws IOException {
      ArrayList<Vec3> positions = new ArrayList<>();
      ArrayList<Vec3> normals = new ArrayList<>();
      ArrayList<double[]> uvs = new ArrayList<>();
      ArrayList<ObjModel.Mesh> meshes = new ArrayList<>();
      ArrayList<String> libraries = new ArrayList<>();
      ArrayList<ObjModel.Vertex> vertices = new ArrayList<>();
      ArrayList<ObjModel.Diagnostic> diagnostics = new ArrayList<>();
      String object = "model";
      String material = "";
      int number = 0;
      int totalTriangles = 0;
      BufferedReader reader = input instanceof BufferedReader b ? b : new BufferedReader(input);

      String raw;
      while ((raw = reader.readLine()) != null) {
         if (++number > this.limits.lines() || raw.length() > this.limits.lineCharacters()) {
            throw error(source, number, "Input budget exceeded");
         }

         String line = raw.strip();
         if (!line.isEmpty() && !line.startsWith("#")) {
            int space = 0;

            while (space < line.length() && !Character.isWhitespace(line.charAt(space))) {
               space++;
            }

            String command = line.substring(0, space);
            String value = line.substring(space).strip();

            try {
               switch (command) {
                  case "o":
                  case "g":
                     flush(meshes, vertices, object, material);
                     object = value.isEmpty() ? "model" : value;
                     break;
                  case "usemtl":
                     flush(meshes, vertices, object, material);
                     material = value;
                     break;
                  case "mtllib":
                     if (!value.isEmpty()) {
                        libraries.add(value);
                     }
                     break;
                  case "v":
                     String[] tokens = numbers(value);
                     if (tokens.length >= 3 && tokens.length <= 4) {
                        double w = tokens.length == 4 ? finite(tokens[3]) : 1.0;
                        if (w == 0.0) {
                           throw new IllegalArgumentException("Zero homogeneous coordinate");
                        }

                        positions.add(new Vec3(finite(tokens[0]) / w, finite(tokens[1]) / w, finite(tokens[2]) / w));
                        if (positions.size() > this.limits.positions()) {
                           throw new IllegalArgumentException("Position budget exceeded");
                        }
                        break;
                     }

                     throw new IllegalArgumentException("v requires xyz and optional w");
                  case "vn":
                     String[] tx = numbers(value);
                     if (tx.length != 3) {
                        throw new IllegalArgumentException("vn requires xyz");
                     }

                     Vec3 normal = new Vec3(finite(tx[0]), finite(tx[1]), finite(tx[2]));
                     if (normal.length() < 1.0E-15 && this.policy == ObjParser.Policy.VISUAL_EXPORT) {
                        normals.add(Vec3.ZERO);
                        diagnostics.add(new ObjModel.Diagnostic(number, "Zero exporter normal; used vertices will receive triangle normals"));
                     } else {
                        normals.add(normal.normalized());
                     }

                     if (normals.size() > this.limits.positions()) {
                        throw new IllegalArgumentException("Normal budget exceeded");
                     }
                     break;
                  case "vt":
                     String[] t = numbers(value);
                     if (t.length >= 1 && t.length <= 3) {
                        double u = finite(t[0]);
                        double v = t.length > 1 ? finite(t[1]) : 0.0;
                        if (t.length == 3) {
                           finite(t[2]);
                        }

                        uvs.add(new double[]{u, 1.0 - v});
                        if (uvs.size() > this.limits.positions()) {
                           throw new IllegalArgumentException("UV budget exceeded");
                        }
                        break;
                     }

                     throw new IllegalArgumentException("vt requires 1..3 coordinates");
                  case "f": {
                     String[] faceTokens = numbers(value);
                     if (faceTokens.length < 3 || faceTokens.length > this.limits.faceVertices()) {
                        throw new IllegalArgumentException("Face vertex count");
                     }

                     if ((long)totalTriangles + faceTokens.length - 2L > this.limits.triangles()) {
                        throw new IllegalArgumentException("Triangle budget exceeded");
                     }

                     ArrayList<ObjParser.Corner> corners = new ArrayList<>();
                     ArrayList<Vec3> polygon = new ArrayList<>();

                     for (String token : faceTokens) {
                        String[] indices = token.split("/", -1);
                        if (indices.length > 3) {
                           throw new IllegalArgumentException("Face index syntax");
                        }

                        int p = index(indices[0], positions.size());
                        int uv = indices.length > 1 && !indices[1].isEmpty() ? index(indices[1], uvs.size()) : -1;
                        int n = indices.length > 2 && !indices[2].isEmpty() ? index(indices[2], normals.size()) : -1;
                        corners.add(new ObjParser.Corner(p, uv, n));
                        polygon.add(positions.get(p));
                     }

                     if (this.policy == ObjParser.Policy.VISUAL_EXPORT) {
                        for (int i = polygon.size() - 1; i >= 0; i--) {
                           int next = (i + 1) % polygon.size();
                           if (polygon.size() > 1 && polygon.get(i).subtract(polygon.get(next)).lengthSquared() == 0.0) {
                              polygon.remove(i);
                              corners.remove(i);
                              diagnostics.add(new ObjModel.Diagnostic(number, "Repeated adjacent/closing exporter corner omitted"));
                           }
                        }

                        if (polygon.size() < 3) {
                           diagnostics.add(new ObjModel.Diagnostic(number, "Degenerate exporter face omitted from visual geometry"));
                           continue;
                        }
                     }

                     Vec3 faceNormal = faceNormal(polygon, this.policy == ObjParser.Policy.STRICT);
                     if (faceNormal.length() < 1.0E-15) {
                        diagnostics.add(new ObjModel.Diagnostic(number, "Degenerate exporter face omitted from visual geometry"));
                     } else {
                        Vec3 first = polygon.get(0);
                        if (polygon.stream().anyMatch(px -> Math.abs(px.subtract(first).dot(faceNormal)) > 1.0E-6)) {
                           diagnostics.add(new ObjModel.Diagnostic(number, "Non-planar exporter polygon triangulated; original positions retained"));
                        }

                        for (int[] triangle : triangulate(polygon, faceNormal)) {
                           Vec3 triangleNormal = polygon.get(triangle[1])
                              .subtract(polygon.get(triangle[0]))
                              .cross(polygon.get(triangle[2]).subtract(polygon.get(triangle[0])))
                              .normalized();

                           for (int c : triangle) {
                              ObjParser.Corner corner = corners.get(c);
                              double[] uv = corner.uv() < 0 ? new double[]{0.0, 0.0} : uvs.get(corner.uv());
                              Vec3 normalVal = corner.normal() < 0 ? triangleNormal : normals.get(corner.normal());
                              if (normalVal.length() < 1.0E-15) {
                                 normalVal = triangleNormal;
                              }

                              vertices.add(new ObjModel.Vertex(positions.get(corner.position()), normalVal, uv[0], uv[1]));
                           }
                        }

                        totalTriangles += faceTokens.length - 2;
                     }
                  }
               }
            } catch (IllegalArgumentException var37) {
               throw error(source, number, var37.getMessage());
            }
         }
      }

      flush(meshes, vertices, object, material);
      if (meshes.isEmpty()) {
         throw error(source, Math.max(1, number), "Model has no faces");
      } else {
         return new ObjModel(meshes, libraries, diagnostics);
      }
   }

   private static String[] numbers(String value) {
      int comment = value.indexOf(35);
      if (comment >= 0) {
         value = value.substring(0, comment);
      }

      return value.strip().isEmpty() ? new String[0] : value.strip().split("\\s+");
   }

   private static double finite(String text) {
      double value = Double.parseDouble(text);
      if (Double.isFinite(value) && !(Math.abs(value) > 1.0E8)) {
         return value;
      } else {
         throw new IllegalArgumentException("Non-finite or excessive coordinate");
      }
   }

   private static int index(String text, int size) {
      int value = Integer.parseInt(text);
      long resolved = value > 0 ? value - 1L : (long)size + value;
      if (value != 0 && resolved >= 0L && resolved < size) {
         return (int)resolved;
      } else {
         throw new IllegalArgumentException("Invalid/forward OBJ index: " + text);
      }
   }

   private static void flush(List<ObjModel.Mesh> meshes, List<ObjModel.Vertex> vertices, String name, String material) {
      if (!vertices.isEmpty()) {
         meshes.add(new ObjModel.Mesh(meshes.size(), name, material, vertices, ObjModel.boundsOf(vertices.stream().map(ObjModel.Vertex::position).toList())));
         vertices.clear();
      }
   }

   private static Vec3 faceNormal(List<Vec3> polygon, boolean strict) {
      Vec3 normal = Vec3.ZERO;
      Vec3 origin = polygon.get(0);

      for (int i = 1; i + 1 < polygon.size(); i++) {
         normal = normal.add(polygon.get(i).subtract(origin).cross(polygon.get(i + 1).subtract(origin)));
      }

      if (normal.length() < 1.0E-12) {
         for (int i = 1; i + 1 < polygon.size(); i++) {
            Vec3 candidate = polygon.get(i).subtract(origin).cross(polygon.get(i + 1).subtract(origin));
            if (candidate.length() > 1.0E-12) {
               normal = candidate;
               break;
            }
         }

         if (normal.length() < 1.0E-12) {
            if (!strict) {
               return Vec3.ZERO;
            }

            throw new IllegalArgumentException("Degenerate face");
         }
      }

      normal = normal.normalized();
      double span = polygon.stream().mapToDouble(px -> px.subtract(origin).length()).max().orElseThrow();
      if (strict) {
         for (Vec3 p : polygon) {
            if (Math.abs(p.subtract(origin).dot(normal)) > Math.max(1.0E-6, span * 1.0E-5)) {
               throw new IllegalArgumentException("Non-planar face");
            }
         }
      }

      return normal;
   }

   private static List<int[]> triangulate(List<Vec3> polygon, Vec3 normal) {
      int drop = Math.abs(normal.x()) > Math.abs(normal.y())
         ? (Math.abs(normal.x()) > Math.abs(normal.z()) ? 0 : 2)
         : (Math.abs(normal.y()) > Math.abs(normal.z()) ? 1 : 2);
      double[][] p = new double[polygon.size()][2];
      Vec3 origin = polygon.get(0);
      double span = 0.0;

      for (int i = 0; i < p.length; i++) {
         Vec3 v = polygon.get(i).subtract(origin);
         p[i] = drop == 0 ? new double[]{v.y(), v.z()} : (drop == 1 ? new double[]{v.x(), v.z()} : new double[]{v.x(), v.y()});
         span = Math.max(span, Math.max(Math.abs(p[i][0]), Math.abs(p[i][1])));
      }

      double epsilon = Math.max(1.0E-14, span * span * 1.0E-12);
      double area = 0.0;

      for (int i = 0; i < p.length; i++) {
         double[] a = p[i];
         double[] b = p[(i + 1) % p.length];
         area += a[0] * b[1] - b[0] * a[1];
      }

      double sign = Math.signum(area);
      if (Math.abs(area) < epsilon) {
         throw new IllegalArgumentException("Degenerate polygon");
      } else {
         for (int i = 0; i < p.length; i++) {
            for (int j = i + 1; j < p.length; j++) {
               int ni = (i + 1) % p.length;
               int nj = (j + 1) % p.length;
               if (i != j && ni != j && nj != i && intersects(p[i], p[ni], p[j], p[nj], epsilon)) {
                  throw new IllegalArgumentException("Self-intersecting face");
               }
            }
         }

         ArrayList<Integer> remaining = new ArrayList<>();

         for (int i = 0; i < p.length; i++) {
            remaining.add(i);
         }

         ArrayList<int[]> result = new ArrayList<>();

         while (remaining.size() > 3) {
            boolean cut = false;

            for (int i = 0; i < remaining.size(); i++) {
               int a = remaining.get((i + remaining.size() - 1) % remaining.size());
               int b = remaining.get(i);
               int c = remaining.get((i + 1) % remaining.size());
               if (!(sign * cross(p[a], p[b], p[c]) <= epsilon)) {
                  boolean occupied = false;

                  for (int q : remaining) {
                     if (q != a
                        && q != b
                        && q != c
                        && sign * cross(p[a], p[b], p[q]) >= -epsilon
                        && sign * cross(p[b], p[c], p[q]) >= -epsilon
                        && sign * cross(p[c], p[a], p[q]) >= -epsilon) {
                        occupied = true;
                        break;
                     }
                  }

                  if (!occupied) {
                     result.add(new int[]{a, b, c});
                     remaining.remove(i);
                     cut = true;
                     break;
                  }
               }
            }

            if (!cut) {
               throw new IllegalArgumentException("Face cannot be triangulated without degenerate triangles");
            }
         }

         if (sign * cross(p[remaining.get(0)], p[remaining.get(1)], p[remaining.get(2)]) <= epsilon) {
            throw new IllegalArgumentException("Degenerate triangle");
         } else {
            result.add(new int[]{remaining.get(0), remaining.get(1), remaining.get(2)});
            return result;
         }
      }
   }

   private static double cross(double[] a, double[] b, double[] c) {
      return (b[0] - a[0]) * (c[1] - a[1]) - (b[1] - a[1]) * (c[0] - a[0]);
   }

   private static boolean intersects(double[] a, double[] b, double[] c, double[] d, double e) {
      double abC = cross(a, b, c);
      double abD = cross(a, b, d);
      double cdA = cross(c, d, a);
      double cdB = cross(c, d, b);
      return (!(abC > e) || !(abD < -e)) && (!(abC < -e) || !(abD > e)) || (!(cdA > e) || !(cdB < -e)) && (!(cdA < -e) || !(cdB > e))
         ? Math.abs(abC) <= e && between(a, b, c)
            || Math.abs(abD) <= e && between(a, b, d)
            || Math.abs(cdA) <= e && between(c, d, a)
            || Math.abs(cdB) <= e && between(c, d, b)
         : true;
   }

   private static boolean between(double[] a, double[] b, double[] c) {
      return c[0] >= Math.min(a[0], b[0]) && c[0] <= Math.max(a[0], b[0]) && c[1] >= Math.min(a[1], b[1]) && c[1] <= Math.max(a[1], b[1]);
   }

   private static ObjFormatException error(String source, int line, String message) {
      return new ObjFormatException(source, line, message);
   }

   private record Corner(int position, int uv, int normal) {
   }

   public record Limits(int lines, int lineCharacters, int positions, int triangles, int faceVertices) {
      public Limits(int lines, int lineCharacters, int positions, int triangles, int faceVertices) {
         if (lines >= 1 && lineCharacters >= 1 && positions >= 1 && triangles >= 1 && faceVertices >= 3 && faceVertices <= 256) {
            this.lines = lines;
            this.lineCharacters = lineCharacters;
            this.positions = positions;
            this.triangles = triangles;
            this.faceVertices = faceVertices;
         } else {
            throw new IllegalArgumentException("OBJ limits");
         }
      }

      public static ObjParser.Limits defaults() {
         return new ObjParser.Limits(1000000, 32768, 500000, 1000000, 256);
      }
   }

   public static enum Policy {
      STRICT,
      VISUAL_EXPORT;
   }
}
