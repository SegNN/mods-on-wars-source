package ivf.forge.aircraft.f16.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.NativeImage.Format;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import ivf.aircraft.f16.F110;
import ivf.aircraft.f16.F16Plume;
import ivf.aircraft.f16.F16Points;
import ivf.forge.aircraft.f16.F16Entity;
import ivf.forge.aircraft.f16.F16Network;
import ivf.forge.client.IrisCompat;
import ivf.forge.client.PackLight;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.slf4j.LoggerFactory;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class F16Afterburner {
   private static final ResourceLocation FLAME = new ResourceLocation("ivf", "dynamic/f16_flame");
   private static final ResourceLocation GLOW = new ResourceLocation("ivf", "dynamic/f16_glow");
   private static final BufferBuilder BUILDER = new BufferBuilder(32768);
   private static final BufferSource BUFFERS = MultiBufferSource.immediate(BUILDER);
   private static final Matrix4f POSE = new Matrix4f();
   private static final Matrix3f NORMAL = new Matrix3f();
   private static final double FAR = 900.0;
   private static final int SLICES = 14;
   private static final Vec3 EXIT = F16Points.NOZZLE_EXIT.add(new Vec3(0.0, 0.0, -0.05));
   private static boolean made;
   private static boolean broken;
   private static boolean pack;
   private static ResourceLocation open;
   public static double forced = Double.NaN;

   private static VertexConsumer buffer(ResourceLocation texture) {
      if (!pack) {
         return BUFFERS.getBuffer(RenderType.eyes(texture));
      } else {
         if (texture != open) {
            if (open != null) {
               PackLight.end();
            }

            PackLight.begin(texture);
            open = texture;
         }

         return null;
      }
   }

   private F16Afterburner() {
   }

   @SubscribeEvent
   public static void stage(RenderLevelStageEvent event) {
      pack = IrisCompat.shaderPackInUse();
      if (event.getStage() == (pack ? Stage.AFTER_PARTICLES : Stage.AFTER_ENTITIES) && !broken && !IrisCompat.shadowPass()) {
         try {
            draw(event);
         } catch (RuntimeException var2) {
            broken = true;
            LoggerFactory.getLogger("ivf").error("IVF F-16: the afterburner's flame failed and is off until the next start", var2);
         }
      }
   }

   private static void draw(RenderLevelStageEvent event) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null) {
         Camera camera = event.getCamera();
         net.minecraft.world.phys.Vec3 cam = camera.getPosition();
         float partial = event.getPartialTick();
         Pose view = event.getPoseStack().last();
         POSE.set(view.pose());
         NORMAL.set(view.normal());
         boolean any = false;
         double day = Math.max(0.0, Math.min(1.0, (mc.level.getSkyDarken(partial) - 0.2) / 0.8));
         double light = (1.0 - 0.35 * day) * (IrisCompat.shaderPackInUse() ? 0.8 : 1.0);

         try {
            for (Entity entity : mc.level.entitiesForRendering()) {
               if (entity instanceof F16Entity e && !e.isRemoved() && !(entity.distanceToSqr(cam) > 810000.0)) {
                  F16Network.State s = e.shown();
                  if (s != null && !e.wreckStage().destroyed()) {
                     double ab = Double.isNaN(forced) ? s.afterburner() : forced;
                     double spool = s.rpm();
                     if (s.engineOn() || !Double.isNaN(forced)) {
                        BodyState root = e.assembly().binding().renderFrame(partial).snapshot().bodies().get(e.assembly().fuselage().id());
                        if (root != null) {
                           if (!any) {
                              ensure();
                              any = true;
                           }

                           double nozzle = F110.nozzle(true, F16Plume.power(spool), ab);
                           double d = F16Plume.exitDiameter(nozzle);
                           Vec3 exit = root.worldPoint(EXIT);
                           Vec3 back = root.rotation().rotate(new Vec3(0.0, 0.0, -1.0));
                           Vec3 eye = new Vec3(cam.x, cam.y, cam.z);
                           double glow = F16Plume.nozzleGlow(spool, ab) * light;
                           if (glow > 0.01) {
                              double[] hot = ab > 0.0 ? new double[]{1.0, 0.78, 0.55} : new double[]{1.0, 0.38, 0.12};
                              disc(buffer(GLOW), exit.add(back.multiply(0.02)), back, d * 0.5, hot, glow, cam);
                           }

                           if (!(ab <= 0.0)) {
                              double length = F16Plume.length(ab, d);
                              double bright = F16Plume.brightness(ab) * light;
                              VertexConsumer flame = buffer(FLAME);
                              ribbon(flame, exit, back, length, d * 0.5, 1.0, ab, bright * 0.65, eye, cam);
                              ribbon(flame, exit, back, length * 0.8, d * 0.22, 0.9, ab, bright, eye, cam);
                              double spacing = F16Plume.diamondSpacing(d, s.mach());
                              double[] dc = F16Plume.diamondColour(ab);
                              VertexConsumer halo = buffer(GLOW);
                              int k = 0;

                              while (true) {
                                 if (k < F16Plume.diamonds(ab)) {
                                    double at = spacing * (k + 0.65);
                                    if (!(at > length * 0.85)) {
                                       double fall = 1.0 - 0.16 * k;
                                       billboard(halo, exit.add(back.multiply(at)), d * 0.42 * fall, dc, bright * 0.85 * fall, camera, cam);
                                       k++;
                                       continue;
                                    }
                                 }

                                 double behind = Math.max(0.0, back.dot(eye.subtract(exit).normalized()));
                                 billboard(
                                    halo,
                                    exit.add(back.multiply(d * 0.3)),
                                    d * (1.4 + 1.6 * ab),
                                    F16Plume.colour(ab, 0.15),
                                    bright * (0.15 + 0.35 * behind) * (1.0 - 0.5 * day),
                                    camera,
                                    cam
                                 );
                                 break;
                              }
                           }
                        }
                     }
                  }
               }
            }

            if (any && !pack) {
               BUFFERS.endBatch();
            }
         } finally {
            if (open != null) {
               open = null;
               PackLight.end();
            }
         }
      }
   }

   private static void ribbon(
      VertexConsumer out,
      Vec3 start,
      Vec3 axis,
      double length,
      double radius,
      double tipWidth,
      double ab,
      double bright,
      Vec3 eye,
      net.minecraft.world.phys.Vec3 cam
   ) {
      Vec3 side = axis.cross(eye.subtract(start.add(axis.multiply(length * 0.4)))).normalized();
      if (Double.isFinite(side.x())) {
         for (int i = 0; i < 14; i++) {
            double s0 = i / 14.0;
            double s1 = (i + 1) / 14.0;
            Vec3 a = start.add(axis.multiply(length * s0));
            Vec3 b = start.add(axis.multiply(length * s1));
            double w0 = radius * width(s0, tipWidth);
            double w1 = radius * width(s1, tipWidth);
            double[] c0 = F16Plume.colour(ab, s0);
            double[] c1 = F16Plume.colour(ab, s1);
            double f0 = bright * fade(s0);
            double f1 = bright * fade(s1);
            float v0 = (float)s0;
            float v1 = (float)s1;
            quad(
               out,
               a.add(side.multiply(w0)),
               a.subtract(side.multiply(w0)),
               b.subtract(side.multiply(w1)),
               b.add(side.multiply(w1)),
               c0,
               f0,
               c1,
               f1,
               v0,
               v1,
               cam
            );
         }
      }
   }

   private static double width(double s, double tip) {
      return (1.0 + 0.35 * Math.sin(Math.PI * Math.min(1.0, s * 2.5))) * Math.pow(1.0 - s, 0.6) * tip + 0.02;
   }

   private static double fade(double s) {
      return s < 0.04 ? s / 0.04 : Math.pow(1.0 - s, 1.3);
   }

   private static void quad(
      VertexConsumer out, Vec3 a, Vec3 b, Vec3 c, Vec3 d, double[] c0, double f0, double[] c1, double f1, float v0, float v1, net.minecraft.world.phys.Vec3 cam
   ) {
      vertex(out, a, c0, f0, 0.0F, v0, cam);
      vertex(out, b, c0, f0, 1.0F, v0, cam);
      vertex(out, c, c1, f1, 1.0F, v1, cam);
      vertex(out, d, c1, f1, 0.0F, v1, cam);
      vertex(out, d, c1, f1, 0.0F, v1, cam);
      vertex(out, c, c1, f1, 1.0F, v1, cam);
      vertex(out, b, c0, f0, 1.0F, v0, cam);
      vertex(out, a, c0, f0, 0.0F, v0, cam);
   }

   private static void vertex(VertexConsumer out, Vec3 p, double[] c, double f, float u, float v, net.minecraft.world.phys.Vec3 cam) {
      float k = (float)Math.max(0.0, Math.min(1.0, f));
      if (out == null) {
         PackLight.vertex(
            POSE,
            (float)(p.x() - cam.x),
            (float)(p.y() - cam.y),
            (float)(p.z() - cam.z),
            u,
            v,
            (float)c[0] * k,
            (float)c[1] * k,
            (float)c[2] * k
         );
      } else {
         out.vertex(POSE, (float)(p.x() - cam.x), (float)(p.y() - cam.y), (float)(p.z() - cam.z))
            .color((float)c[0] * k, (float)c[1] * k, (float)c[2] * k, 1.0F)
            .uv(u, v)
            .overlayCoords(OverlayTexture.NO_OVERLAY)
            .uv2(15728880)
            .normal(NORMAL, 0.0F, 0.0F, 1.0F)
            .endVertex();
      }
   }

   private static void billboard(VertexConsumer out, Vec3 at, double size, double[] c, double bright, Camera camera, net.minecraft.world.phys.Vec3 cam) {
      if (!(bright < 0.004)) {
         Vector3f l = camera.getLeftVector();
         Vector3f u = camera.getUpVector();
         Vec3 left = new Vec3(l.x(), l.y(), l.z()).multiply(size * 0.5);
         Vec3 up = new Vec3(u.x(), u.y(), u.z()).multiply(size * 0.5);
         quad(
            out,
            at.add(left).subtract(up),
            at.subtract(left).subtract(up),
            at.subtract(left).add(up),
            at.add(left).add(up),
            c,
            bright,
            c,
            bright,
            0.0F,
            1.0F,
            cam
         );
      }
   }

   private static void disc(VertexConsumer out, Vec3 at, Vec3 normal, double radius, double[] c, double bright, net.minecraft.world.phys.Vec3 cam) {
      Vec3 ref = Math.abs(normal.y()) > 0.9 ? Vec3.Z : Vec3.Y;
      Vec3 a = ref.cross(normal).normalized().multiply(radius);
      Vec3 b = normal.cross(a).normalized().multiply(radius);
      quad(out, at.add(a).subtract(b), at.subtract(a).subtract(b), at.subtract(a).add(b), at.add(a).add(b), c, bright, c, bright, 0.0F, 1.0F, cam);
   }

   private static void ensure() {
      if (!made) {
         made = true;
         TextureManager textures = Minecraft.getInstance().getTextureManager();
         textures.register(FLAME, texture(64, (u, v) -> {
            double x = Math.abs(u);
            return (float)(Math.pow(Math.max(0.0, 1.0 - x * x), 1.6) * (0.85 + 0.15 * Math.cos(v * Math.PI * 0.5)));
         }));
         textures.register(GLOW, texture(64, (u, v) -> {
            double r = Math.sqrt(u * u + v * v);
            return (float)Math.max(0.0, Math.min(1.0, 0.75 * Math.exp(-r * r * 9.0) + 0.35 * Math.max(0.0, 1.0 - r) * Math.max(0.0, 1.0 - r)));
         }));
      }
   }

   private static DynamicTexture texture(int size, F16Afterburner.Shade shade) {
      NativeImage image = new NativeImage(Format.RGBA, size, size, false);

      for (int y = 0; y < size; y++) {
         for (int x = 0; x < size; x++) {
            double u = (x + 0.5) / size * 2.0 - 1.0;
            double v = (y + 0.5) / size * 2.0 - 1.0;
            int a = Math.round(Math.max(0.0F, Math.min(1.0F, shade.alpha(u, v))) * 255.0F);
            image.setPixelRGBA(x, y, a << 24 | a << 16 | a << 8 | a);
         }
      }

      DynamicTexture texture = new DynamicTexture(image);
      texture.setFilter(true, false);
      return texture;
   }

   @FunctionalInterface
   private interface Shade {
      float alpha(double var1, double var3);
   }
}
