package ivf.forge.client;

import ivf.humvee.GlassVisual;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import ivf.render.model.ObjModel;
import ivf.render.scene.RenderAssembly;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

public final class PaintGeometryApi {
   public static final int VERSION = 1;

   private PaintGeometryApi() {
   }

   private static ForgePhysicsModelRenderer.View view(Entity e, float partial) {
      if (e == null) {
         return null;
      } else {
         return Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(e) instanceof ForgePhysicsModelRenderer<?> r
            ? ((ForgePhysicsModelRenderer<Entity>)r).view(e, partial)
            : null;
      }
   }

   private static BodyHandle hull(RenderAssembly assembly) {
      Map<BodyHandle, Integer> count = new HashMap<>();
      BodyHandle best = null;
      int most = 0;

      for (RenderAssembly.Binding b : assembly.bindings()) {
         int n = count.merge(b.body(), 1, Integer::sum);
         if (n > most) {
            most = n;
            best = b.body();
         }
      }

      return best;
   }

   private static boolean paintable(RenderAssembly.Binding b, BodyHandle hull) {
      if (b.body().equals(hull) && b.animation() == null && b.material().pass() != RenderAssembly.Pass.TRANSLUCENT) {
         String name = b.model().meshes().get(b.mesh()).name();
         return !name.startsWith("#") && !name.startsWith("kit:") && GlassVisual.pane(name) < 0;
      } else {
         return false;
      }
   }

   public static boolean supports(Entity e) {
      try {
         return view(e, 0.0F) != null;
      } catch (RuntimeException var2) {
         return false;
      }
   }

   public static String key(Entity e) {
      ForgePhysicsModelRenderer.View v = view(e, 0.0F);
      if (v == null) {
         return null;
      } else {
         BodyHandle hull = hull(v.assembly());
         if (hull == null) {
            return null;
         } else {
            StringBuilder sb = new StringBuilder(EntityType.getKey(e.getType()).toString());
            int h = 1;

            for (RenderAssembly.Binding b : v.assembly().bindings()) {
               if (paintable(b, hull)) {
                  h = 31 * h + System.identityHashCode(b.model());
                  h = 31 * h + b.mesh();
                  h = 31 * h + b.offset().hashCode();
                  h = 31 * h + b.rotation().hashCode();
                  h = 31 * h + Double.hashCode(b.scale());
               }
            }

            return sb.append('#').append(Integer.toHexString(h)).toString();
         }
      }
   }

   public static List<Object[]> groups(Entity e) {
      List<Object[]> out = new ArrayList<>();
      ForgePhysicsModelRenderer.View v = view(e, 0.0F);
      if (v == null) {
         return out;
      } else {
         BodyHandle hull = hull(v.assembly());
         if (hull == null) {
            return out;
         } else {
            for (RenderAssembly.Binding b : v.assembly().bindings()) {
               if (paintable(b, hull)) {
                  ObjModel.Mesh mesh = b.model().meshes().get(b.mesh());
                  List<ObjModel.Vertex> verts = mesh.vertices();
                  int tris = verts.size() / 3;
                  float[] corners = new float[tris * 9];

                  for (int i = 0; i < tris * 3; i++) {
                     Vec3 p = b.offset().add(b.rotation().rotate(verts.get(i).position().multiply(b.scale())));
                     corners[i * 3] = (float)p.x();
                     corners[i * 3 + 1] = (float)p.y();
                     corners[i * 3 + 2] = (float)p.z();
                  }

                  if (tris > 0) {
                     out.add(new Object[]{mesh.name() + "@" + out.size(), corners});
                  }
               }
            }

            return out;
         }
      }
   }

   public static double[] pose(Entity e, float partial) {
      ForgePhysicsModelRenderer.View v = view(e, partial);
      if (v == null) {
         return null;
      } else {
         BodyHandle hull = hull(v.assembly());
         if (hull == null) {
            return null;
         } else {
            BodyState s = v.frame().snapshot().bodies().get(hull.id());
            if (s == null) {
               return null;
            } else {
               Vec3 o = s.worldPoint(Vec3.ZERO);
               Vec3 x = s.rotation().rotate(Vec3.X);
               Vec3 y = s.rotation().rotate(Vec3.Y);
               Vec3 z = s.rotation().rotate(Vec3.Z);
               return new double[]{o.x(), o.y(), o.z(), x.x(), x.y(), x.z(), y.x(), y.y(), y.z(), z.x(), z.y(), z.z()};
            }
         }
      }
   }
}
