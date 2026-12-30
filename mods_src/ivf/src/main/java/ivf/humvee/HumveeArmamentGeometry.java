package ivf.humvee;

import ivf.physics.bridge.CompoundRaycast;
import ivf.physics.geometry.ShapeChild;
import ivf.physics.geometry.ShapeSpec;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.render.model.ObjModel;
import ivf.render.model.ObjParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public final class HumveeArmamentGeometry {
   private static final Map<HumveeVariant, HumveeArmamentGeometry.Groups> CACHE = new EnumMap<>(HumveeVariant.class);

   private HumveeArmamentGeometry() {
   }

   public static String modelName(HumveeVariant v) {
      return v.armamentModel();
   }

   public static boolean pitched(HumveeVariant v, String mesh) {
      return v.armamentPitched(mesh);
   }

   public static synchronized HumveeArmamentGeometry.Group group(HumveeVariant variant, HumveeDamage.Part part) {
      HumveeArmamentGeometry.Groups g = CACHE.computeIfAbsent(variant, HumveeArmamentGeometry::load);
      return part == HumveeDamage.Part.GUN ? g.gun() : g.mount();
   }

   private static HumveeArmamentGeometry.Groups load(HumveeVariant v) {
      String resource = "/assets/ivf/objmodels/qmp/weapons/" + modelName(v) + ".obj";

      try {
         HumveeArmamentGeometry.Groups var14;
         try (InputStream stream = HumveeArmamentGeometry.class.getResourceAsStream(resource)) {
            if (stream == null) {
               throw new IOException("Missing " + resource);
            }

            ObjModel model = new ObjParser(ObjParser.Policy.VISUAL_EXPORT).parse(new InputStreamReader(stream, StandardCharsets.UTF_8), resource);
            ArrayList<ShapeChild> gun = new ArrayList<>();
            ArrayList<ShapeChild> mount = new ArrayList<>();

            for (ObjModel.Mesh mesh : model.meshes()) {
               if (!mesh.name().startsWith("#") && GradPackage.tube(mesh.name()) <= 0) {
                  ObjModel.Bounds b = mesh.bounds();
                  Vec3 size = b.size().multiply(0.5);
                  ShapeChild shape = new ShapeChild(
                     mesh.id() + "/" + mesh.name(),
                     b.center(),
                     Quat.IDENTITY,
                     new ShapeSpec.Box(new Vec3(Math.max(0.012, size.x()), Math.max(0.012, size.y()), Math.max(0.012, size.z())))
                  );
                  (pitched(v, mesh.name()) ? gun : mount).add(shape);
               }
            }

            if (gun.isEmpty() || mount.isEmpty()) {
               throw new IOException("Weapon mesh groups " + v);
            }

            var14 = new HumveeArmamentGeometry.Groups(make(gun), make(mount));
         }

         return var14;
      } catch (IOException var13) {
         throw new IllegalStateException("Armament collision geometry", var13);
      }
   }

   private static HumveeArmamentGeometry.Group make(List<ShapeChild> shapes) {
      ArrayList<Vec3> points = new ArrayList<>();

      for (ShapeChild s : shapes) {
         Vec3 h = ((ShapeSpec.Box)s.shape()).halfExtents();
         points.add(s.position().subtract(h));
         points.add(s.position().add(h));
      }

      return new HumveeArmamentGeometry.Group(List.copyOf(shapes), new CompoundRaycast(shapes), ObjModel.boundsOf(points));
   }

   public record Group(List<ShapeChild> shapes, CompoundRaycast rays, ObjModel.Bounds bounds) {
   }

   private record Groups(HumveeArmamentGeometry.Group gun, HumveeArmamentGeometry.Group mount) {
   }
}
