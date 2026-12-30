package ivf.humvee;

import ivf.physics.math.Vec3;
import ivf.render.model.ObjModel;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;

public final class GlassVisual {
   public static final String PREFIX = "glass:";
   private static final int SPLIT = -1;
   private static final Map<String, Map<String, Integer>> GLASS = Map.of(
      "merc230", Map.of("wlndow", -1), "scout", Map.of("windshield", 2), "fordmustang69", Map.of("windows", -1)
   );

   private GlassVisual() {
   }

   public static int pane(String meshName) {
      if (meshName != null && meshName.startsWith("glass:")) {
         try {
            int pane = Integer.parseInt(meshName.substring("glass:".length()));
            return pane >= 0 && pane < 32 ? pane : -1;
         } catch (NumberFormatException var2) {
            return -1;
         }
      } else {
         return -1;
      }
   }

   public static String name(int pane) {
      return "glass:" + pane;
   }

   public static ObjModel separate(ObjModel source, HumveeVariant variant) {
      Map<String, Integer> glass = GLASS.get(variant.family());
      if (glass != null && !source.meshes().stream().noneMatch(m -> glass.containsKey(m.name()))) {
         List<GlassWindows.Window> windows = GlassWindows.of(variant);
         LinkedHashMap<Integer, List<ObjModel.Vertex>> panes = new LinkedHashMap<>();
         String material = null;
         ArrayList<ObjModel.Mesh> out = new ArrayList<>();
         int insertAt = -1;

         for (ObjModel.Mesh mesh : source.meshes()) {
            Integer rule = glass.get(mesh.name());
            if (rule == null) {
               out.add(mesh);
            } else {
               if (insertAt < 0) {
                  insertAt = out.size();
                  material = mesh.material();
               }

               ObjModel.Bounds bounds = mesh.bounds();
               Vec3 middle = bounds.center();
               List<ObjModel.Vertex> v = mesh.vertices();

               for (int i = 0; i + 2 < v.size(); i += 3) {
                  int pane = !windows.isEmpty()
                     ? nearest(windows, v.get(i).position(), v.get(i + 1).position(), v.get(i + 2).position())
                     : (rule != -1 ? rule : paneOf(v.get(i).position(), v.get(i + 1).position(), v.get(i + 2).position(), middle));
                  List<ObjModel.Vertex> list = panes.computeIfAbsent(pane, k -> new ArrayList<>());
                  list.add(v.get(i));
                  list.add(v.get(i + 1));
                  list.add(v.get(i + 2));
               }
            }
         }

         ArrayList<ObjModel.Mesh> glassMeshes = new ArrayList<>();

         for (Entry<Integer, List<ObjModel.Vertex>> entry : panes.entrySet()) {
            glassMeshes.add(
               new ObjModel.Mesh(
                  0, name(entry.getKey()), material, entry.getValue(), ObjModel.boundsOf(entry.getValue().stream().map(ObjModel.Vertex::position).toList())
               )
            );
         }

         out.addAll(insertAt, glassMeshes);
         ArrayList<ObjModel.Mesh> renumbered = new ArrayList<>();

         for (ObjModel.Mesh meshx : out) {
            renumbered.add(new ObjModel.Mesh(renumbered.size(), meshx.name(), meshx.material(), meshx.vertices(), meshx.bounds()));
         }

         return new ObjModel(renumbered, source.materialLibraries(), source.diagnostics());
      } else {
         return source;
      }
   }

   private static int nearest(List<GlassWindows.Window> windows, Vec3 a, Vec3 b, Vec3 c) {
      Vec3 centre = a.add(b).add(c).multiply(0.3333333333333333);
      int best = 0;
      double least = Double.POSITIVE_INFINITY;

      for (GlassWindows.Window w : windows) {
         Vec3 p = centre.subtract(w.centre());
         double u = Math.max(0.0, Math.abs(p.dot(w.right())) - w.halfWidth());
         double v = Math.max(0.0, Math.abs(p.dot(w.up())) - w.halfHeight());
         double n = p.dot(w.normal());
         double d = u * u + v * v + n * n;
         if (d < least) {
            least = d;
            best = w.index();
         }
      }

      return best;
   }

   static int paneOf(Vec3 a, Vec3 b, Vec3 c, Vec3 middle) {
      Vec3 n = b.subtract(a).cross(c.subtract(a));
      Vec3 centre = a.add(b).add(c).multiply(0.3333333333333333);
      if (Math.abs(n.x()) >= Math.abs(n.z())) {
         return centre.x() > middle.x() ? 0 : 1;
      } else {
         return centre.z() > middle.z() ? 2 : 3;
      }
   }
}
