package ivf.forge.client.light;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import ivf.forge.client.ForgeModelResources;
import ivf.forge.client.MountedWeaponVisual;
import ivf.forge.vehicle.HumveeEntity;
import ivf.humvee.HumveeDamage;
import ivf.humvee.HumveeVariant;
import ivf.humvee.light.Lamp;
import ivf.humvee.light.LampLayout;
import ivf.physics.math.Quat;
import ivf.render.model.ObjModel;
import ivf.render.scene.RenderAssembly;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

final class LampGlow {
   private static final Map<HumveeVariant, List<LampGlow.Shape>> SHAPES = new EnumMap<>(HumveeVariant.class);
   private static long generation = -1L;
   private static final BufferBuilder BUILDER = new BufferBuilder(16384);
   private static final BufferSource BUFFERS = MultiBufferSource.immediate(BUILDER);
   private static final Matrix4f MODEL = new Matrix4f();
   private static final Matrix3f NORMAL = new Matrix3f();
   private static final Quaternionf ROTATION = new Quaternionf();
   private static final float OUT = 0.004F;

   private LampGlow() {
   }

   static void invalidate() {
      SHAPES.clear();
      generation = -1L;
   }

   static void draw(RenderLevelStageEvent event) {
      if (LightScene.litCount() != 0) {
         LightTextures.ensure();
         ForgeModelResources resources = ForgeModelResources.get();
         if (generation != resources.generation()) {
            SHAPES.clear();
            generation = resources.generation();
         }

         Camera camera = event.getCamera();
         Vec3 cam = camera.getPosition();
         Pose view = event.getPoseStack().last();
         Vector3f left = camera.getLeftVector();
         Vector3f up = camera.getUpVector();
         float darkness = LightScene.darkness;
         VertexConsumer lens = BUFFERS.getBuffer(RenderType.eyes(LightTextures.LENS));

         label104:
         for (int i = 0; i < LightScene.litCount(); i++) {
            LightScene.Lit lit = LightScene.lit(i);
            if (lit.visible) {
               List<LampGlow.Shape> shapes = shapes(lit.variant, resources);
               Quat q = lit.pose.rotation();
               ivf.physics.math.Vec3 p = lit.pose.position();
               ROTATION.set((float)q.x(), (float)q.y(), (float)q.z(), (float)q.w());
               MODEL.set(view.pose())
                  .translate((float)(p.x() - cam.x), (float)(p.y() - cam.y), (float)(p.z() - cam.z))
                  .rotate(ROTATION);
               NORMAL.set(view.normal()).rotate(ROTATION);
               boolean onGun = false;
               Iterator centre = shapes.iterator();

               while (true) {
                  LampGlow.Shape shape;
                  float b;
                  while (true) {
                     if (!centre.hasNext()) {
                        continue label104;
                     }

                     shape = (LampGlow.Shape)centre.next();
                     b = brightness(lit, shape.lamp().kind());
                     if (!(b < 0.003F)) {
                        if (onGun || shape.lamp().kind() != Lamp.Kind.GUN_SEARCH) {
                           break;
                        }

                        RenderAssembly.LocalPose gun = gunPose(lit);
                        if (gun != null) {
                           onGun = true;
                           ivf.physics.math.Vec3 o = gun.offset();
                           Quat g = gun.rotation();
                           ROTATION.set((float)g.x(), (float)g.y(), (float)g.z(), (float)g.w());
                           MODEL.translate((float)o.x(), (float)o.y(), (float)o.z()).rotate(ROTATION);
                           NORMAL.rotate(ROTATION);
                           break;
                        }
                     }
                  }

                  Lamp.Kind k = shape.lamp().kind();
                  float s = 0.7F * b;
                  ivf.physics.math.Vec3 n = shape.lamp().normal();
                  float[] v = shape.quads();

                  for (int j = 0; j < v.length; j += 5) {
                     lens.vertex(MODEL, v[j], v[j + 1], v[j + 2])
                        .color(k.red * s, k.green * s, k.blue * s, 1.0F)
                        .uv(v[j + 3], v[j + 4])
                        .overlayCoords(OverlayTexture.NO_OVERLAY)
                        .uv2(15728880)
                        .normal(NORMAL, (float)n.x(), (float)n.y(), (float)n.z())
                        .endVertex();
                  }
               }
            }
         }

         VertexConsumer halo = BUFFERS.getBuffer(RenderType.eyes(LightTextures.HALO));

         for (int ix = 0; ix < LightScene.litCount(); ix++) {
            LightScene.Lit lit = LightScene.lit(ix);
            if (lit.visible) {
               for (Lamp lamp : LampLayout.lamps(lit.variant)) {
                  float b = brightness(lit, lamp.kind());
                  if (!(b < 0.003F) && shown(lit, lamp)) {
                     ivf.physics.math.Vec3 centre = worldPoint(lit, lamp, 0.03);
                     ivf.physics.math.Vec3 normal = worldNormal(lit, lamp);
                     double tx = cam.x - centre.x();
                     double ty = cam.y - centre.y();
                     double tz = cam.z - centre.z();
                     double dist = Math.sqrt(tx * tx + ty * ty + tz * tz);
                     if (!(dist < 0.3)) {
                        tx /= dist;
                        ty /= dist;
                        tz /= dist;
                        double facing = normal.x() * tx + normal.y() * ty + normal.z() * tz;
                        if (!(facing < -0.05)) {
                           float f = (float)smooth(-0.05, 0.85, facing);
                           float strength = 0.6F * b * (0.12F + 0.88F * f * f) * (0.25F + 0.75F * darkness);
                           if (!(strength < 0.004F)) {
                              float size = (float)(haloSize(lamp.kind()) * (0.55 + 0.45 * f)) * (lit.highBeam && lamp.kind() == Lamp.Kind.HEAD ? 1.15F : 1.0F);
                              double pull = Math.min(0.6, dist * 0.3);
                              float x = (float)(centre.x() - cam.x + tx * pull);
                              float y = (float)(centre.y() - cam.y + ty * pull);
                              float z = (float)(centre.z() - cam.z + tz * pull);
                              Lamp.Kind k = lamp.kind();
                              float hr = k.red * strength;
                              float hg = k.green * strength;
                              float hb = k.blue * strength;
                              float half = size / 2.0F;
                              corner(halo, view.pose(), view.normal(), x, y, z, left, up, half, -half, 0.0F, 1.0F, hr, hg, hb);
                              corner(halo, view.pose(), view.normal(), x, y, z, left, up, -half, -half, 1.0F, 1.0F, hr, hg, hb);
                              corner(halo, view.pose(), view.normal(), x, y, z, left, up, -half, half, 1.0F, 0.0F, hr, hg, hb);
                              corner(halo, view.pose(), view.normal(), x, y, z, left, up, half, half, 0.0F, 0.0F, hr, hg, hb);
                           }
                        }
                     }
                  }
               }
            }
         }

         BUFFERS.endBatch();
      }
   }

   private static void corner(
      VertexConsumer out,
      Matrix4f pose,
      Matrix3f normal,
      float x,
      float y,
      float z,
      Vector3f left,
      Vector3f up,
      float l,
      float u,
      float tu,
      float tv,
      float r,
      float g,
      float b
   ) {
      out.vertex(pose, x + left.x() * l + up.x() * u, y + left.y() * l + up.y() * u, z + left.z() * l + up.z() * u)
         .color(r, g, b, 1.0F)
         .uv(tu, tv)
         .overlayCoords(OverlayTexture.NO_OVERLAY)
         .uv2(15728880)
         .normal(normal, 0.0F, 0.0F, 1.0F)
         .endVertex();
   }

   private static RenderAssembly.LocalPose gunPose(LightScene.Lit lit) {
      HumveeEntity h = lit.vehicle;
      return lit.variant.armed() && h.rig().detachedWeapon(HumveeDamage.Part.GUN) == null ? MountedWeaponVisual.cradle(h) : null;
   }

   static boolean shown(LightScene.Lit lit, Lamp lamp) {
      return lamp.kind() != Lamp.Kind.GUN_SEARCH || gunPose(lit) != null;
   }

   static ivf.physics.math.Vec3 worldPoint(LightScene.Lit lit, Lamp lamp, double out) {
      ivf.physics.math.Vec3 p = lamp.center().add(lamp.normal().multiply(out));
      RenderAssembly.LocalPose gun = lamp.kind() == Lamp.Kind.GUN_SEARCH ? gunPose(lit) : null;
      return lit.pose.worldPoint(gun == null ? p : gun.offset().add(gun.rotation().rotate(p)));
   }

   static ivf.physics.math.Vec3 worldNormal(LightScene.Lit lit, Lamp lamp) {
      RenderAssembly.LocalPose gun = lamp.kind() == Lamp.Kind.GUN_SEARCH ? gunPose(lit) : null;
      return lit.pose.rotation().rotate(gun == null ? lamp.normal() : gun.rotation().rotate(lamp.normal()));
   }

   static float brightness(LightScene.Lit lit, Lamp.Kind kind) {
      return switch (kind) {
         case HEAD -> Math.max(lit.head, lit.hazard * 0.8F);
         case AUX -> Math.min(lit.head, lit.high);
         case TAIL -> Math.max(Math.max(lit.tail * 0.45F, lit.brake), lit.hazard);
         case REVERSE -> lit.reverse;
         case MARKER -> Math.max(lit.tail * 0.7F, lit.hazard);
         case SEARCH, GUN_SEARCH -> lit.head;
      };
   }

   private static double haloSize(Lamp.Kind kind) {
      return switch (kind) {
         case HEAD -> 1.15;
         case AUX -> 0.8;
         case TAIL -> 0.55;
         case REVERSE -> 0.6;
         case MARKER -> 0.4;
         case SEARCH, GUN_SEARCH -> 0.95;
      };
   }

   private static double smooth(double a, double b, double x) {
      double t = Math.max(0.0, Math.min(1.0, (x - a) / (b - a)));
      return t * t * (3.0 - 2.0 * t);
   }

   private static List<LampGlow.Shape> shapes(HumveeVariant variant, ForgeModelResources resources) {
      List<LampGlow.Shape> shapes = SHAPES.get(variant);
      if (shapes != null) {
         return shapes;
      } else {
         ObjModel model = null;

         try {
            model = resources.model(variant.model());
         } catch (RuntimeException | IOException var7) {
         }

         ArrayList<LampGlow.Shape> list = new ArrayList<>();

         for (Lamp lamp : LampLayout.lamps(variant)) {
            list.add(new LampGlow.Shape(lamp, quads(lamp, model)));
         }

         shapes = List.copyOf(list);
         SHAPES.put(variant, shapes);
         return shapes;
      }
   }

   static float[] quads(Lamp lamp, ObjModel model) {
      ivf.physics.math.Vec3 n = lamp.normal();
      ivf.physics.math.Vec3 c = lamp.center();
      ivf.physics.math.Vec3 ref = Math.abs(n.y()) > 0.9 ? ivf.physics.math.Vec3.Z : ivf.physics.math.Vec3.Y;
      ivf.physics.math.Vec3 right = ref.cross(n).normalized();
      ivf.physics.math.Vec3 up = n.cross(right).normalized();
      ivf.physics.math.Vec3 out = n.multiply(0.004F);
      if (lamp.object() != null && model != null) {
         Optional<ObjModel.Mesh> mesh = model.meshes().stream().filter(m -> m.name().equals(lamp.object())).findFirst();
         if (mesh.isPresent()) {
            List<ObjModel.Vertex> vs = mesh.get().vertices();
            float[] data = new float[vs.size() / 3 * 4 * 5];
            int w = 0;

            for (int i = 0; i + 2 < vs.size(); i += 3) {
               ivf.physics.math.Vec3 a = vs.get(i).position();
               ivf.physics.math.Vec3 b = vs.get(i + 1).position();
               ivf.physics.math.Vec3 d = vs.get(i + 2).position();
               ivf.physics.math.Vec3 fn = b.subtract(a).cross(d.subtract(a));
               if (!(fn.length() < 1.0E-12) && !(fn.normalized().dot(n) < 0.3)) {
                  for (int k = 0; k < 4; k++) {
                     ivf.physics.math.Vec3 p = vs.get(i + Math.min(k, 2)).position().add(out);
                     ivf.physics.math.Vec3 rel = p.subtract(c);
                     data[w++] = (float)p.x();
                     data[w++] = (float)p.y();
                     data[w++] = (float)p.z();
                     data[w++] = (float)(0.5 + rel.dot(right) / lamp.width());
                     data[w++] = (float)(0.5 - rel.dot(up) / lamp.height());
                  }
               }
            }

            if (w > 0) {
               return Arrays.copyOf(data, w);
            }
         }
      }

      ivf.physics.math.Vec3 base = c.add(out);
      ivf.physics.math.Vec3 ex;
      ivf.physics.math.Vec3 ey;
      if (lamp.diamond()) {
         ex = right.add(up).normalized().multiply(lamp.width() / 2.0);
         ey = up.subtract(right).normalized().multiply(lamp.width() / 2.0);
      } else {
         ex = right.multiply(lamp.width() / 2.0);
         ey = up.multiply(lamp.height() / 2.0);
      }

      ivf.physics.math.Vec3[] corners = new ivf.physics.math.Vec3[]{
         base.subtract(ex).subtract(ey), base.add(ex).subtract(ey), base.add(ex).add(ey), base.subtract(ex).add(ey)
      };
      float[][] uv = new float[][]{{1.0F, 1.0F}, {0.0F, 1.0F}, {0.0F, 0.0F}, {1.0F, 0.0F}};
      float[] data = new float[20];
      int w = 0;

      for (int k = 0; k < 4; k++) {
         ivf.physics.math.Vec3 p = corners[k];
         data[w++] = (float)p.x();
         data[w++] = (float)p.y();
         data[w++] = (float)p.z();
         data[w++] = uv[k][0];
         data[w++] = uv[k][1];
      }

      return data;
   }

   private record Shape(Lamp lamp, float[] quads) {
   }
}
