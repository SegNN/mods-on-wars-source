package ivf.forge.client.toy;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import ivf.forge.aircraft.ah1z.client.Ah1zThermal;
import ivf.forge.api.IvfFleetApi;
import ivf.forge.client.ForgeModelResources;
import ivf.forge.client.HumveeClient;
import ivf.forge.client.IrisCompat;
import ivf.forge.client.light.GarlandRenderer;
import ivf.forge.vehicle.HumveeEntity;
import ivf.humvee.CabinGarland;
import ivf.humvee.CabinToys;
import ivf.humvee.HumveeVariant;
import ivf.humvee.VehicleKit;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.render.model.ObjModel;
import ivf.render.scene.RenderAssembly;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.CompletableFuture;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.entity.Entity;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.slf4j.LoggerFactory;

public final class ToyRenderer {
   private static final RenderType LAYER = RenderType.entityCutoutNoCull(new ResourceLocation("ivf:textures/kits/toys.png"));
   static final double REACH = 11.0;
   private static final Object[][] SANTA = new Object[][]{
      {"santa:body", -1, 0.0F, 0.0F, 0.0F},
      {"santa:santa", 0, 0.0F, 0.032F, 0.0F},
      {"santa:arm_l", 1, -0.023F, 0.098F, 0.0F},
      {"santa:arm_r", 1, 0.023F, 0.098F, 0.0F},
      {"santa:head", 1, 0.0F, 0.11F, 0.0F}
   };
   private static final Object[][] PENDANT = new Object[][]{{"pendant:body", -1, 0.0F, 0.0F, 0.0F}, {"pendant:gift", 0, 0.0F, -0.225F, 0.0F}};
   private static final Object[][] DOG = new Object[][]{{"dog:body", -1, 0.0F, 0.0F, 0.0F}, {"dog:head", 0, 0.0F, 0.082F, -0.028F}};
   private static final Object[][] TREE = new Object[][]{
      {"tree:body", -1, 0.0F, 0.0F, 0.0F}, {"tree:tier1", 0, 0.0F, 0.046F, 0.0F}, {"tree:tier2", 1, 0.0F, 0.1F, 0.0F}, {"tree:tier3", 2, 0.0F, 0.136F, 0.0F}
   };
   private static List<ToyRenderer.Toy> toys;
   private static long generation = -1L;
   private static boolean broken;
   private static int drawn;
   private static final Map<HumveeVariant, CompletableFuture<CabinToys.Layout>> LAYOUTS = new EnumMap<>(HumveeVariant.class);
   private static final CabinToys.Layout NONE = new CabinToys.Layout(Map.of(), Vec3.ZERO);
   private static final Map<Entity, ToyRenderer.State> STATES = new WeakHashMap<>();
   private static final Matrix4f HULL = new Matrix4f();
   private static final Matrix4f BASE = new Matrix4f();
   private static final Matrix3f HULL_N = new Matrix3f();
   private static final Matrix3f BASE_N = new Matrix3f();
   private static final Matrix4f[] AT = new Matrix4f[6];
   private static final Matrix3f[] TURN = new Matrix3f[6];
   private static final Quaternionf Q;
   private static final Quaternionf P;
   private static final Vector3f N;
   private static double yaw;

   private ToyRenderer() {
   }

   public static void invalidate() {
      LAYOUTS.clear();
      STATES.clear();
      toys = null;
      generation = -1L;
      broken = false;
   }

   public static int faces() {
      return drawn;
   }

   public static void draw(
      Entity entity, float partial, RenderAssembly.Frame frame, PoseStack stack, Vec3 anchor, Vec3 camera, MultiBufferSource buffers, int light
   ) {
      if (!broken && entity instanceof HumveeEntity vehicle && (vehicle.kitMask() & CabinToys.MASK) != 0) {
         if (!IrisCompat.shadowPass() && !Ah1zThermal.maskPass()) {
            try {
               BodyState hull = frame.snapshot().bodies().get(vehicle.rig().car().chassis().id());
               if (hull == null) {
                  return;
               }

               CabinToys.Layout layout = layout(vehicle.variant());
               if (layout.places().isEmpty()) {
                  return;
               }

               Vec3 eye = hull.position().add(hull.rotation().rotate(layout.eye()));
               double near = anchor.subtract(camera).length() < 22.0 ? eye.subtract(camera).length() : 1.0E9;
               if (near > 11.0 && GarlandRenderer.inWorld()) {
                  return;
               }

               ToyRenderer.State s = feel(entity, hull);
               double t = ((double)(vehicle.level().getGameTime() % 1728000L) + partial) / 20.0 + entity.getId() * 0.37 % 7.0;
               Quat q = hull.rotation();
               Vec3 p = hull.position().subtract(anchor);
               Q.set((float)q.x(), (float)q.y(), (float)q.z(), (float)q.w());
               HULL.set(stack.last().pose()).translate((float)p.x(), (float)p.y(), (float)p.z()).rotate(Q);
               HULL_N.set(stack.last().normal()).rotate(Q);
               int lit = LightTexture.pack(
                  Math.max((vehicle.kitMask() & VehicleKit.GARLAND.bit()) != 0 ? 9 : 2, LightTexture.block(light)), LightTexture.sky(light)
               );
               VertexConsumer out = buffers.getBuffer(LAYER);
               int n = 0;

               for (ToyRenderer.Toy toy : toys()) {
                  CabinToys.Place place = layout.places().get(toy.kit());
                  if (place != null && (vehicle.kitMask() & toy.kit().bit()) != 0) {
                     stand(toy, place);
                     pose(toy, s, t);
                     n += draw(toy, out, lit);
                  }
               }

               drawn = n;
            } catch (RuntimeException | IOException var25) {
               broken = true;
               LoggerFactory.getLogger(ToyRenderer.class).error("IVF toys: drawing failed, off until the next reload", var25);
            }
         }
      }
   }

   private static ToyRenderer.State feel(Entity entity, BodyState hull) {
      ToyRenderer.State s = STATES.computeIfAbsent(entity, e -> new ToyRenderer.State());
      long now = System.nanoTime();
      double dt = (now - s.nanos) * 1.0E-9;
      Vec3 at = hull.position();
      if (s.at == null || dt > 0.5 || at.subtract(s.at).length() > 4.0) {
         s.at = at;
         s.speed = Vec3.ZERO;
         s.soft.still();
         s.stiff.still();
         s.gift.still();
         s.nanos = now;
         return s;
      } else if (dt < 0.002) {
         return s;
      } else {
         Vec3 speed = at.subtract(s.at).multiply(1.0 / dt);
         double k = 1.0 - Math.exp(-dt / 0.09);
         Vec3 pull = speed.subtract(s.speed).multiply(-1.1326311020500621);
         s.speed = s.speed.add(speed.subtract(s.speed).multiply(k));
         s.at = at;
         s.nanos = now;
         double g = pull.length();
         if (g > 0.7) {
            pull = pull.multiply(0.7 / g);
         }

         Quat back = hull.rotation().conjugate();
         Vec3 down = back.rotate(new Vec3(0.0, -1.0, 0.0));
         Vec3 felt = back.rotate(pull);
         double step = Math.min(dt, 0.1);
         s.soft.step(felt.x() + down.x(), felt.y(), felt.z() + down.z(), step);
         s.gift.step(felt.x() + down.x(), felt.y(), felt.z() + down.z(), step);
         s.stiff.step(felt.x(), felt.y(), felt.z(), step);
         s.move = s.move + (Math.min(1.0, s.speed.length() / 6.0) - s.move) * (1.0 - Math.exp(-step / 0.8));
         return s;
      }
   }

   private static void stand(ToyRenderer.Toy toy, CabinToys.Place place) {
      Vec3 a = place.at();
      Vec3 up = place.up();
      P.rotationTo(0.0F, 1.0F, 0.0F, (float)up.x(), (float)up.y(), (float)up.z()).rotateY((float)place.yaw());
      float k = (float)place.size();
      BASE.set(HULL).translate((float)a.x(), (float)a.y(), (float)a.z()).rotate(P).scale(k);
      BASE_N.set(HULL_N).rotate(P);
      yaw = place.yaw();
   }

   private static void pose(ToyRenderer.Toy toy, ToyRenderer.State s, double t) {
      double c = Math.cos(yaw);
      double n = Math.sin(yaw);
      double sx = s.soft.x * c - s.soft.z * n;
      double sz = s.soft.x * n + s.soft.z * c;
      double qx = s.stiff.x * c - s.stiff.z * n;
      double qz = s.stiff.x * n + s.stiff.z * c;
      double qy = s.stiff.y;
      double live = 0.62 + 0.38 * s.move;
      switch (toy.kit()) {
         case TOY_SANTA: {
            double beat = t * 3.1;
            turn(toy, 0, 0.0, 0.0, 0.0);
            turn(
               toy,
               1,
               limit(qz * 0.55, 0.35) + 0.025 * Math.sin(beat * 2.0),
               0.1 * Math.sin(beat * 0.5),
               live * 0.085 * Math.sin(beat) - limit(qx * 0.55, 0.35)
            );
            double wave = Math.max(0.0, Math.sin(t * 0.55));
            wave *= wave;
            turn(toy, 2, 0.0, 0.0, live * (0.2 * Math.sin(beat) - 0.05));
            turn(toy, 3, 0.0, 0.0, live * (0.2 * Math.sin(beat + 1.1) + 0.05) + wave * 0.34 * Math.sin(t * 9.0));
            turn(toy, 4, limit(qz * 0.6, 0.4) - qy * 0.5, 0.12 * Math.sin(beat * 0.5 + 0.6), -live * 0.07 * Math.sin(beat - 0.7));
            break;
         }
         case TOY_TREE: {
            double beat = t * 3.6;
            turn(toy, 0, 0.0, 0.0, 0.0);

            for (int i = 1; i < 4; i++) {
               double a = (0.055 + 0.02 * i) * live;
               turn(toy, i, limit(qz * 0.28, 0.2), a * 1.4 * Math.sin(beat * 0.5 - i * 0.8), a * Math.sin(beat - i * 0.95) - limit(qx * 0.28, 0.2));
            }
            break;
         }
         case TOY_DOG:
            turn(toy, 0, 0.0, 0.0, 0.0);
            turn(
               toy,
               1,
               limit(qz * 1.1 - qy * 1.5, 0.5) + (0.05 + 0.07 * s.move) * Math.sin(t * (4.2 + 2.6 * s.move)),
               (0.05 + 0.03 * s.move) * Math.sin(t * 2.3),
               0.045 * Math.sin(t * 3.1 + 1.0) - limit(qx * 0.9, 0.4)
            );
            break;
         default:
            double drift = 0.018 * (1.0 + s.move * 1.6);
            turn(
               toy,
               0,
               -Math.atan(sz) + drift * Math.sin(t * 1.7),
               0.16 * Math.sin(t * 0.43) + 0.05 * Math.sin(t * 1.1),
               Math.atan(sx) + drift * Math.sin(t * 1.25 + 1.0)
            );
            double gx = s.gift.x * c - s.gift.z * n - sx;
            double gz = s.gift.x * n + s.gift.z * c - sz;
            turn(
               toy,
               1,
               -limit(gz * 1.3, 0.6) + drift * 2.2 * Math.sin(t * 2.6 + 0.8),
               0.3 * Math.sin(t * 0.6 + 2.0),
               limit(gx * 1.3, 0.6) + drift * 2.0 * Math.sin(t * 2.1)
            );
      }
   }

   private static double limit(double v, double most) {
      return v / (1.0 + Math.abs(v) / most);
   }

   private static void turn(ToyRenderer.Toy toy, int part, double x, double y, double z) {
      ToyRenderer.Part p = toy.parts().get(part);
      Matrix4f m = AT[part].set(p.parent() < 0 ? BASE : AT[p.parent()]);
      Matrix3f n = TURN[part].set(p.parent() < 0 ? BASE_N : TURN[p.parent()]);
      if (x != 0.0 || y != 0.0 || z != 0.0) {
         P.rotationYXZ((float)y, (float)x, (float)z);
         m.translate(p.x(), p.y(), p.z()).rotate(P).translate(-p.x(), -p.y(), -p.z());
         n.rotate(P);
      }
   }

   private static int draw(ToyRenderer.Toy toy, VertexConsumer out, int light) {
      int faces = 0;

      for (int i = 0; i < toy.parts().size(); i++) {
         Matrix4f m = AT[i];
         Matrix3f r = TURN[i];
         float[] d = toy.parts().get(i).data();
         faces += d.length / 32;

         for (int k = 0; k < d.length; k += 8) {
            float x = d[k];
            float y = d[k + 1];
            float z = d[k + 2];
            if ((k & 31) == 0) {
               r.transform(N.set(d[k + 3], d[k + 4], d[k + 5])).normalize();
            }

            out.vertex(
               m.m00() * x + m.m10() * y + m.m20() * z + m.m30(),
               m.m01() * x + m.m11() * y + m.m21() * z + m.m31(),
               m.m02() * x + m.m12() * y + m.m22() * z + m.m32(),
               1.0F,
               1.0F,
               1.0F,
               1.0F,
               d[k + 6],
               d[k + 7],
               OverlayTexture.NO_OVERLAY,
               light,
               N.x,
               N.y,
               N.z
            );
         }
      }

      return faces;
   }

   private static List<ToyRenderer.Toy> toys() throws IOException {
      if (toys != null) {
         return toys;
      } else {
         ObjModel model = ForgeModelResources.get().model("ivf:objmodels/kits/toys.obj");
         ArrayList<ToyRenderer.Toy> made = new ArrayList<>();

         for (VehicleKit kit : CabinToys.TOYS) {
            ArrayList<ToyRenderer.Part> parts = new ArrayList<>();

            Object[][] var5 = switch (kit) {
               case TOY_SANTA -> SANTA;
               case TOY_TREE -> TREE;
               case TOY_DOG -> DOG;
               default -> PENDANT;
            };
            int var6 = var5.length;

            for (int var7 = 0; var7 < var6; var7++) {
               Object[] d = var5[var7];
               parts.add(new ToyRenderer.Part((Integer)d[1], (Float)d[2], (Float)d[3], (Float)d[4], quads(model, (String)d[0])));
            }

            made.add(new ToyRenderer.Toy(kit, parts));
         }

         return toys = List.copyOf(made);
      }
   }

   private static float[] quads(ObjModel model, String name) {
      ArrayList<ObjModel.Vertex> out = new ArrayList<>();

      for (ObjModel.Mesh mesh : model.meshes()) {
         if (mesh.name().equals(name)) {
            List<ObjModel.Vertex> v = mesh.vertices();

            for (int i = 0; i < v.size(); i += 3) {
               List<ObjModel.Vertex> q = i + 6 <= v.size() ? quad(v.subList(i, i + 3), v.subList(i + 3, i + 6)) : null;
               if (q != null) {
                  out.addAll(q);
                  i += 3;
               } else {
                  out.addAll(v.subList(i, i + 3));
                  out.add(v.get(i + 2));
               }
            }
         }
      }

      if (out.isEmpty()) {
         throw new IllegalStateException("No piece " + name + " in ivf:objmodels/kits/toys.obj");
      } else {
         float[] data = new float[out.size() * 8];
         int n = 0;

         for (ObjModel.Vertex v : out) {
            for (double x : new double[]{v.position().x(), v.position().y(), v.position().z(), v.normal().x(), v.normal().y(), v.normal().z(), v.u(), v.v()}) {
               data[n++] = (float)x;
            }
         }

         return data;
      }
   }

   private static List<ObjModel.Vertex> quad(List<ObjModel.Vertex> a, List<ObjModel.Vertex> b) {
      for (int k = 0; k < 3; k++) {
         ObjModel.Vertex p = a.get(k);
         ObjModel.Vertex q = a.get((k + 1) % 3);
         if (b.contains(p) && b.contains(q)) {
            for (ObjModel.Vertex d : b) {
               if (!d.equals(p) && !d.equals(q)) {
                  return d.normal().dot(p.normal()) < 0.999 ? null : List.of(p, d, q, a.get((k + 2) % 3));
               }
            }
         }
      }

      return null;
   }

   private static CabinToys.Layout layout(HumveeVariant variant) {
      ForgeModelResources resources = ForgeModelResources.get();
      if (generation != resources.generation()) {
         LAYOUTS.clear();
         toys = null;
         generation = resources.generation();
      }

      CompletableFuture<CabinToys.Layout> found = LAYOUTS.get(variant);
      if (found == null) {
         ObjModel body = HumveeClient.body(variant);
         if (body == null) {
            return NONE;
         }

         ResourceLocation texture = ResourceLocation.tryParse(variant.texture(variant.liveries().get(0)));
         ResourceManager files = Minecraft.getInstance().getResourceManager();
         found = CompletableFuture.supplyAsync(
            () -> {
               try {
                  CabinToys.Layout var8;
                  try (InputStream in = files.open(texture)) {
                     NativeImage image = NativeImage.read(in);

                     try {
                        int w = image.getWidth();
                        int h = image.getHeight();
                        var8 = CabinToys.layout(
                           variant,
                           body,
                           (u, v) -> image.getPixelRGBA(Math.floorMod((int)Math.floor(u * w), w), Math.floorMod((int)Math.floor(v * h), h)) >>> 24 < 26
                        );
                     } catch (Throwable var11) {
                        if (image != null) {
                           try {
                              image.close();
                           } catch (Throwable var10) {
                              var11.addSuppressed(var10);
                           }
                        }

                        throw var11;
                     }

                     if (image != null) {
                        image.close();
                     }
                  }

                  return var8;
               } catch (RuntimeException | IOException var13) {
                  LoggerFactory.getLogger(ToyRenderer.class).warn("IVF toys: no place for them in {}", variant, var13);
                  return NONE;
               }
            },
            Util.backgroundExecutor()
         );
         LAYOUTS.put(variant, found);
      }

      return found.getNow(NONE);
   }

   public static double[] view(Entity entity, String kit, float partial) {
      if (entity instanceof HumveeEntity vehicle && CabinGarland.FAMILIES.contains(vehicle.variant().family())) {
         double[] pose = IvfFleetApi.renderedPose(entity, partial);
         if (pose != null && pose.length >= 7) {
            CabinToys.Layout layout = layout(vehicle.variant());
            if (layout == NONE) {
               return null;
            } else {
               Vec3 eye = layout.eye();
               CabinToys.Place place = VehicleKit.parse(kit == null ? "" : kit).map(layout.places()::get).orElse(null);
               Vec3 from;
               Vec3 to;
               if (place != null) {
                  boolean hangs = place.at().y() > eye.y();
                  to = place.at().add(new Vec3(0.0, (hangs ? -0.15 : 0.085) * place.size(), 0.0));
                  Vec3 back = eye.add(new Vec3(0.0, hangs ? -0.04 : 0.02, 0.0)).subtract(to);
                  double far = back.length();
                  from = to.add(back.multiply(Math.min(1.0, (hangs ? 0.6 : 0.66) / far)));
               } else if ("garland".equals(kit)) {
                  from = eye.add(new Vec3(0.0, -0.02, -0.3));
                  to = eye.add(new Vec3(-0.1, 0.04, 1.0));
               } else {
                  from = eye.add(new Vec3(0.06, 0.04, -0.1));
                  to = eye.add(new Vec3(-0.22, -0.24, 0.9));
               }

               Quat q = new Quat(pose[3], pose[4], pose[5], pose[6]);
               Vec3 at = new Vec3(pose[0], pose[1], pose[2]);
               from = at.add(q.rotate(from));
               to = at.add(q.rotate(to));
               return new double[]{from.x(), from.y(), from.z(), to.x(), to.y(), to.z()};
            }
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   static {
      for (int i = 0; i < AT.length; i++) {
         AT[i] = new Matrix4f();
         TURN[i] = new Matrix3f();
      }

      Q = new Quaternionf();
      P = new Quaternionf();
      N = new Vector3f();
   }

   private record Part(int parent, float x, float y, float z, float[] data) {
   }

   private static final class Spring {
      final double w;
      final double damp;
      double x;
      double y;
      double z;
      double vx;
      double vy;
      double vz;

      Spring(double w, double damp) {
         this.w = w;
         this.damp = damp;
      }

      void step(double px, double py, double pz, double dt) {
         for (double left = dt; left > 1.0E-6; left -= 0.01) {
            double h = Math.min(left, 0.01);
            double k = this.w * this.w * h;
            double d = Math.exp(-2.0 * this.damp * h);
            this.vx = (this.vx + (px - this.x) * k) * d;
            this.vy = (this.vy + (py - this.y) * k) * d;
            this.vz = (this.vz + (pz - this.z) * k) * d;
            this.x = this.x + this.vx * h;
            this.y = this.y + this.vy * h;
            this.z = this.z + this.vz * h;
         }
      }

      void still() {
         this.x = this.y = this.z = this.vx = this.vy = this.vz = 0.0;
      }
   }

   private static final class State {
      Vec3 at;
      Vec3 speed = Vec3.ZERO;
      final ToyRenderer.Spring soft = new ToyRenderer.Spring(8.5, 1.6);
      final ToyRenderer.Spring stiff = new ToyRenderer.Spring(17.0, 3.2);
      final ToyRenderer.Spring gift = new ToyRenderer.Spring(13.0, 1.7);
      long nanos;
      double move;
   }

   private record Toy(VehicleKit kit, List<ToyRenderer.Part> parts) {
   }
}
