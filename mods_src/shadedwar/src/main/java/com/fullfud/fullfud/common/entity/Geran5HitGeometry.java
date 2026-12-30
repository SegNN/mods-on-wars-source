package com.fullfud.fullfud.common.entity;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class Geran5HitGeometry {
   private static final Geran5HitGeometry.Mesh[] MESHES = new Geran5HitGeometry.Mesh[5];
   private static final int[][] FACES = new int[][]{{3, 2, 0, 1}, {4, 5, 7, 6}, {2, 4, 6, 0}, {5, 3, 1, 7}, {3, 5, 4, 2}, {0, 6, 7, 1}};
   private static final String[] NAMES = new String[]{"west", "east", "north", "south", "up", "down"};
   public static final double MTS_BODY_PADDING = 0.6;
   public static final double MTS_WING_PADDING = 0.8;
   public static final double MTS_QUERY_PADDING = 0.8 * Math.sqrt(3.0) + 0.01;
   private static final AABB MTS_BODY = new AABB(-0.3, -0.29, -2.741, 0.3, 0.726, 2.429);

   private Geran5HitGeometry() {
   }

   public static Geran5HitGeometry.Hit clipMts(Geran5Entity entity, Vec3 start, Vec3 end) {
      return clipMts(
         entity.position(),
         entity.getYRot(),
         entity.getXRot(),
         entity.isOnLauncher() ? 0.0F : entity.getVisualRoll(1.0F),
         entity.getDamageVariant(),
         start,
         end
      );
   }

   public static Geran5HitGeometry.Hit clipMts(Vec3 position, float yaw, float pitch, float roll, int variant, Vec3 start, Vec3 end) {
      if (finite(position)
         && finite(start)
         && finite(end)
         && Float.isFinite(yaw)
         && Float.isFinite(pitch)
         && Float.isFinite(roll)
         && Double.isFinite(start.distanceToSqr(end))
         && !(start.distanceToSqr(end) < 1.0E-14)) {
         Geran5HitGeometry.Hit exact = clip(position, yaw, pitch, roll, variant, start, end);
         if (exact != null) {
            return exact;
         } else {
            Vec3 localStart = AirframeGeometry.unrotate(start.subtract(position), 1.2574528F, yaw, pitch, roll);
            Vec3 localEnd = AirframeGeometry.unrotate(end.subtract(position), 1.2574528F, yaw, pitch, roll);
            int safeVariant = Mth.clamp(variant, 0, 4);
            Geran5HitGeometry.Mesh mesh = mesh(safeVariant);
            AABB[] boxes = new AABB[]{
               MTS_BODY.inflate(0.4771550695615844),
               safeVariant != 2 && safeVariant != 4 ? mesh.wings[0].inflate(0.6362067594154459) : null,
               safeVariant != 3 && safeVariant != 4 ? mesh.wings[1].inflate(0.6362067594154459) : null
            };
            Geran5HitGeometry.Part[] parts = new Geran5HitGeometry.Part[]{
               Geran5HitGeometry.Part.BODY, Geran5HitGeometry.Part.LEFT_WING, Geran5HitGeometry.Part.RIGHT_WING
            };
            double nearest = Double.POSITIVE_INFINITY;
            Geran5HitGeometry.Part part = null;
            Vec3 direction = localEnd.subtract(localStart);

            for (int i = 0; i < boxes.length; i++) {
               if (boxes[i] != null) {
                  Vec3 entry = boxes[i].contains(localStart) ? localStart : (Vec3)boxes[i].clip(localStart, localEnd).orElse(null);
                  if (entry != null) {
                     double fraction = Mth.clamp(entry.subtract(localStart).dot(direction) / direction.lengthSqr(), 0.0, 1.0);
                     if (fraction < nearest) {
                        nearest = fraction;
                        part = parts[i];
                     }
                  }
               }
            }

            return part == null ? null : new Geran5HitGeometry.Hit(start.lerp(end, nearest), part, nearest);
         }
      } else {
         return null;
      }
   }

   public static Vec3 wingAnchor(int variant, boolean left, boolean debris) {
      Geran5HitGeometry.Mesh mesh = mesh(Mth.clamp(variant, 0, 4));
      return (debris ? mesh.wingCenters : mesh.wingRoots)[left ? 0 : 1];
   }

   public static boolean finite(Vec3 point) {
      return point != null && Double.isFinite(point.x) && Double.isFinite(point.y) && Double.isFinite(point.z);
   }

   public static Geran5HitGeometry.Hit clip(Geran5Entity entity, Vec3 start, Vec3 end) {
      return clip(
         entity.position(),
         entity.getYRot(),
         entity.getXRot(),
         entity.isOnLauncher() ? 0.0F : entity.getVisualRoll(1.0F),
         entity.getDamageVariant(),
         start,
         end
      );
   }

   public static Geran5HitGeometry.Hit clip(Vec3 position, float yaw, float pitch, float roll, int variant, Vec3 start, Vec3 end) {
      if (finite(position)
         && finite(start)
         && finite(end)
         && Float.isFinite(yaw)
         && Float.isFinite(pitch)
         && Float.isFinite(roll)
         && Double.isFinite(start.distanceToSqr(end))
         && !(start.distanceToSqr(end) < 1.0E-14)) {
         Vec3 localStart = AirframeGeometry.unrotate(start.subtract(position), 1.2574528F, yaw, pitch, roll);
         Vec3 localEnd = AirframeGeometry.unrotate(end.subtract(position), 1.2574528F, yaw, pitch, roll);
         Vec3 direction = localEnd.subtract(localStart);
         Geran5HitGeometry.Mesh mesh = mesh(Mth.clamp(variant, 0, 4));
         double nearest = Double.POSITIVE_INFINITY;
         Geran5HitGeometry.Part part = null;

         for (Geran5HitGeometry.Triangle triangle : mesh.triangles) {
            Vec3 edge1 = triangle.b.point.subtract(triangle.a.point);
            Vec3 edge2 = triangle.c.point.subtract(triangle.a.point);
            Vec3 cross = direction.cross(edge2);
            double determinant = edge1.dot(cross);
            if (!(Math.abs(determinant) < 1.0E-12)) {
               double inverse = 1.0 / determinant;
               Vec3 offset = localStart.subtract(triangle.a.point);
               double u = offset.dot(cross) * inverse;
               if (!(u < -1.0E-8) && !(u > 1.00000001)) {
                  Vec3 secondCross = offset.cross(edge1);
                  double v = direction.dot(secondCross) * inverse;
                  if (!(v < -1.0E-8) && !(u + v > 1.00000001)) {
                     double distance = edge2.dot(secondCross) * inverse;
                     if (!(distance < -1.0E-8) && !(distance > 1.00000001) && !(distance >= nearest)) {
                        double texU = triangle.a.u * (1.0 - u - v) + triangle.b.u * u + triangle.c.u * v;
                        double texV = triangle.a.v * (1.0 - u - v) + triangle.b.v * u + triangle.c.v * v;
                        int pixelX = Mth.clamp((int)Math.floor(texU), 0, mesh.texture.getWidth() - 1);
                        int pixelY = Mth.clamp((int)Math.floor(texV), 0, mesh.texture.getHeight() - 1);
                        if (mesh.texture.getRGB(pixelX, pixelY) >>> 24 >= 26) {
                           nearest = Math.max(0.0, distance);
                           part = triangle.part;
                        }
                     }
                  }
               }
            }
         }

         return part == null ? null : new Geran5HitGeometry.Hit(start.lerp(end, nearest), part, nearest);
      } else {
         return null;
      }
   }

   private static synchronized Geran5HitGeometry.Mesh mesh(int variant) {
      if (MESHES[variant] != null) {
         return MESHES[variant];
      } else {
         String name = "geran5" + (variant == 0 ? "" : "-" + variant);

         try {
            Geran5HitGeometry.Mesh var53;
            try (
               InputStream geometry = resource("geo/" + name + ".geo.json");
               InputStream texture = resource("textures/entity/" + name + ".png");
            ) {
               JsonObject model = JsonParser.parseReader(new InputStreamReader(geometry, StandardCharsets.UTF_8))
                  .getAsJsonObject()
                  .getAsJsonArray("minecraft:geometry")
                  .get(0)
                  .getAsJsonObject();
               JsonArray cubes = model.getAsJsonArray("bones").get(0).getAsJsonObject().getAsJsonArray("cubes");
               List<Geran5HitGeometry.Triangle> triangles = new ArrayList<>();
               Vec3[] roots = new Vec3[2];
               Vec3[] centers = new Vec3[2];
               AABB[] wings = new AABB[2];

               for (int index = 0; index < cubes.size(); index++) {
                  JsonObject cube = cubes.get(index).getAsJsonObject();
                  Vec3 origin = vector(cube, "origin");
                  Vec3 size = vector(cube, "size");
                  Vec3 pivot = vector(cube, "pivot");
                  Vec3 rotation = vector(cube, "rotation");
                  double x0 = origin.x;
                  double x1 = x0 + size.x;
                  double y0 = origin.y;
                  double y1 = y0 + size.y;
                  double z0 = origin.z;
                  double z1 = z0 + size.z;
                  Vec3[] corners = new Vec3[]{
                     new Vec3(x1, y0, z0),
                     new Vec3(x1, y0, z1),
                     new Vec3(x1, y1, z0),
                     new Vec3(x1, y1, z1),
                     new Vec3(x0, y1, z0),
                     new Vec3(x0, y1, z1),
                     new Vec3(x0, y0, z0),
                     new Vec3(x0, y0, z1)
                  };

                  for (int i = 0; i < corners.length; i++) {
                     corners[i] = AirframeGeometry.cubePoint(corners[i], pivot, rotation);
                  }

                  Geran5HitGeometry.Part part = index != 1 && index != 2
                     ? Geran5HitGeometry.Part.BODY
                     : (origin.x > 0.0 ? Geran5HitGeometry.Part.LEFT_WING : Geran5HitGeometry.Part.RIGHT_WING);
                  if (part != Geran5HitGeometry.Part.BODY) {
                     int side = part == Geran5HitGeometry.Part.LEFT_WING ? 0 : 1;
                     roots[side] = AirframeGeometry.cubePoint(new Vec3(side == 0 ? x0 : x1, (y0 + y1) / 2.0, (z0 + z1) / 2.0), pivot, rotation);
                     centers[side] = AirframeGeometry.cubePoint(new Vec3((x0 + x1) / 2.0, (y0 + y1) / 2.0, (z0 + z1) / 2.0), pivot, rotation);

                     for (Vec3 corner : corners) {
                        AABB point = new AABB(corner, corner);
                        wings[side] = wings[side] == null ? point : wings[side].minmax(point);
                     }
                  }

                  JsonObject faces = cube.getAsJsonObject("uv");
                  boolean mirror = cube.has("mirror") && cube.get("mirror").getAsBoolean();

                  for (int face = 0; face < NAMES.length; face++) {
                     if (faces.has(NAMES[face])) {
                        JsonObject uv = faces.getAsJsonObject(NAMES[face]);
                        JsonArray coords = uv.getAsJsonArray("uv");
                        JsonArray uvSize = uv.getAsJsonArray("uv_size");
                        double u0 = coords.get(0).getAsDouble();
                        double v0 = coords.get(1).getAsDouble();
                        double u1 = u0 + uvSize.get(0).getAsDouble();
                        double v1 = v0 + uvSize.get(1).getAsDouble();
                        double[][] tex = mirror
                           ? new double[][]{{u0, v0}, {u1, v0}, {u1, v1}, {u0, v1}}
                           : new double[][]{{u1, v0}, {u0, v0}, {u0, v1}, {u1, v1}};
                        int actualFace = !mirror || face >= 2 && face < 4 ? face : face ^ 1;
                        Geran5HitGeometry.Vertex[] vertices = new Geran5HitGeometry.Vertex[4];

                        for (int i = 0; i < 4; i++) {
                           vertices[i] = new Geran5HitGeometry.Vertex(corners[FACES[actualFace][i]], tex[i][0], tex[i][1]);
                        }

                        triangles.add(new Geran5HitGeometry.Triangle(vertices[0], vertices[1], vertices[2], part));
                        triangles.add(new Geran5HitGeometry.Triangle(vertices[0], vertices[2], vertices[3], part));
                     }
                  }
               }

               var53 = MESHES[variant] = new Geran5HitGeometry.Mesh(List.copyOf(triangles), ImageIO.read(texture), roots, centers, wings);
            }

            return var53;
         } catch (RuntimeException | IOException var52) {
            throw new IllegalStateException("Cannot load Geran-5 hit geometry " + name, var52);
         }
      }
   }

   private static InputStream resource(String path) throws IOException {
      InputStream stream = Geran5HitGeometry.class.getResourceAsStream("/assets/fullfud/" + path);
      if (stream == null) {
         throw new FileNotFoundException(path);
      } else {
         return stream;
      }
   }

   private static Vec3 vector(JsonObject cube, String key) {
      if (!cube.has(key)) {
         return Vec3.ZERO;
      } else {
         JsonArray vector = cube.getAsJsonArray(key);
         return new Vec3(vector.get(0).getAsDouble(), vector.get(1).getAsDouble(), vector.get(2).getAsDouble());
      }
   }

   public record Hit(Vec3 position, Geran5HitGeometry.Part part, double fraction) {
   }

   private record Mesh(List<Geran5HitGeometry.Triangle> triangles, BufferedImage texture, Vec3[] wingRoots, Vec3[] wingCenters, AABB[] wings) {
   }

   public static enum Part {
      BODY,
      LEFT_WING,
      RIGHT_WING;
   }

   private record Triangle(Geran5HitGeometry.Vertex a, Geran5HitGeometry.Vertex b, Geran5HitGeometry.Vertex c, Geran5HitGeometry.Part part) {
   }

   private record Vertex(Vec3 point, double u, double v) {
   }
}
