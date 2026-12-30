package ivf.forge.aircraft.airfield.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import ivf.aircraft.airfield.Papi;
import ivf.forge.aircraft.airfield.AirfieldSites;
import ivf.forge.client.IrisCompat;
import ivf.forge.client.PackLight;
import java.util.ArrayList;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.slf4j.LoggerFactory;

public final class AirfieldLights {
   private static final ResourceLocation GLOW = new ResourceLocation("ivf", "textures/effect/airfield_glow.png");
   private static final ResourceLocation GLOW_PACK = new ResourceLocation("ivf", "textures/effect/airfield_glow_pack.png");
   private static final ResourceLocation CORE = new ResourceLocation("ivf", "textures/effect/airfield_core.png");
   private static final BufferBuilder BUILDER = new BufferBuilder(65536);
   private static final BufferSource BUFFERS = MultiBufferSource.immediate(BUILDER);
   private static final Matrix4f POSE = new Matrix4f();
   private static final Matrix3f NORMAL = new Matrix3f();
   public static final double FAR = 3000.0;
   public static final double NEAR_SIZE = 0.5;
   public static final double ANGULAR = 0.005;
   public static final double PAPI_LENS = 0.47;
   public static final double PAPI_AHEAD = 0.42;
   public static final double LAMP_HEIGHT = 0.5;
   public static final double TOWARD = 0.4;
   public static final double PAPI_GLOW = 2.5;
   public static final double LAMP_GLOW = 1.5;
   public static final double CORE_NEAR = 0.25;
   public static final double CORE_ANGULAR = 0.0025;
   public static final double PAPI_CORE = 1.6;
   private static final double[] WHITE = new double[]{1.0, 1.0, 0.95};
   private static final double[] RED = new double[]{1.0, 0.05, 0.03};
   private static final double[] GREEN = new double[]{0.1, 1.0, 0.4};
   private static final double[] EDGE = new double[]{1.0, 0.95, 0.8};
   private static boolean broken;
   public static volatile int drawn;
   public static volatile double lastNight = Double.NaN;

   private AirfieldLights() {
   }

   public static void stage(RenderLevelStageEvent event) {
      boolean after = event.getStage() == Stage.AFTER_PARTICLES;
      if ((event.getStage() == Stage.AFTER_ENTITIES || after) && !broken && !AirfieldSites.Known.SITES.isEmpty()) {
         boolean pack = IrisCompat.shaderPackInUse();
         if ((!after || pack) && !IrisCompat.shadowPass()) {
            try {
               draw(event, pack, after);
            } catch (RuntimeException var4) {
               broken = true;
               LoggerFactory.getLogger("ivf").error("IVF airfield: the far lights failed and are off until the next start", var4);
            }
         }
      }
   }

   private static void draw(RenderLevelStageEvent event, boolean pack, boolean after) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null) {
         Camera camera = event.getCamera();
         Vec3 cam = camera.getPosition();
         float partial = event.getPartialTick();
         Pose view = event.getPoseStack().last();
         POSE.set(view.pose());
         NORMAL.set(view.normal());
         double night = Math.max(0.0, Math.min(1.0, (1.0F - mc.level.getSkyDarken(partial)) / 0.8));
         double shader = pack ? 0.8 : 1.0;
         lastNight = night;
         ArrayList<double[]> lamps = new ArrayList<>();

         for (AirfieldSites.Site site : AirfieldSites.Known.SITES.values()) {
            double x = site.x();
            double z = site.z();
            double floor = site.pos().getY();
            double fx = Math.sin(site.course());
            double fz = Math.cos(site.course());
            double beam = 1.0;
            boolean papi = false;
            double[] colour;
            double glow;
            double y;
            switch (site.kind()) {
               case PAPI:
                  x += fx * 0.42;
                  z += fz * 0.42;
                  y = floor + 0.47;
                  papi = true;
                  double dx = cam.x - x;
                  double dz = cam.z - z;
                  double elevation = Papi.elevation(x, y, z, cam.x, cam.y, cam.z);
                  double azimuth = Math.atan2(dx * fz - dz * fx, dx * fx + dz * fz);
                  beam = Papi.coverage(azimuth, elevation);
                  if (beam <= 0.0) {
                     continue;
                  }

                  double w = Papi.white(elevation, Papi.SETTINGS[Math.max(0, Math.min(3, site.setting()))]);
                  colour = mix(RED, WHITE, w);
                  glow = 0.25 + 0.75 * night;
                  break;
               case EDGE_LIGHT:
                  y = floor + 0.5;
                  colour = EDGE;
                  glow = 0.1 + 0.9 * night;
                  break;
               case THRESHOLD_LIGHT:
                  y = floor + 0.5;
                  boolean approach = (cam.x - x) * fx + (cam.z - z) * fz > 0.0;
                  colour = approach ? GREEN : RED;
                  glow = 0.12 + 0.88 * night;
                  break;
               default:
                  continue;
            }

            double d = Math.sqrt((cam.x - x) * (cam.x - x) + (cam.y - y) * (cam.y - y) + (cam.z - z) * (cam.z - z));
            if (!(d > 3000.0) && !(d < 0.6)) {
               beam *= Math.min(1.0, (3000.0 - d) / 300.0);
               double out1 = Math.min(0.4, d * 0.5) / d;
               lamps.add(
                  new double[]{
                     x + (cam.x - x) * out1,
                     y + (cam.y - y) * out1,
                     z + (cam.z - z) * out1,
                     d,
                     papi ? 1.0 : 0.0,
                     colour[0],
                     colour[1],
                     colour[2],
                     beam,
                     glow
                  }
               );
            }
         }

         drawn = lamps.size();
         if (!lamps.isEmpty()) {
            if (after) {
               PackLight.begin(GLOW_PACK);

               try {
                  for (double[] l : lamps) {
                     packGlow(l, camera, cam);
                  }
               } finally {
                  PackLight.end();
               }
            } else {
               float start = RenderSystem.getShaderFogStart();
               float end = RenderSystem.getShaderFogEnd();
               RenderSystem.setShaderFogStart(3000.0F);
               RenderSystem.setShaderFogEnd(3600.0002F);

               try {
                  VertexConsumer core = BUFFERS.getBuffer(RenderType.entityTranslucentEmissive(CORE));

                  for (double[] l : lamps) {
                     billboard(
                        core,
                        l[0],
                        l[1],
                        l[2],
                        Math.max(0.25, l[3] * 0.0025) * (l[4] > 0.0 ? 1.6 : 1.0),
                        new double[]{l[5], l[6], l[7]},
                        1.0,
                        (float)(l[8] * shader),
                        camera,
                        cam
                     );
                  }

                  BUFFERS.endBatch();
                  if (!pack) {
                     VertexConsumer halo = BUFFERS.getBuffer(RenderType.eyes(GLOW));

                     for (double[] l : lamps) {
                        billboard(
                           halo,
                           l[0],
                           l[1],
                           l[2],
                           Math.max(0.5, l[3] * 0.005) * (l[4] > 0.0 ? 2.5 : 1.5),
                           new double[]{l[5], l[6], l[7]},
                           l[8] * l[9] * shader,
                           1.0F,
                           camera,
                           cam
                        );
                     }

                     BUFFERS.endBatch();
                     return;
                  }
               } finally {
                  RenderSystem.setShaderFogStart(start);
                  RenderSystem.setShaderFogEnd(end);
               }
            }
         }
      }
   }

   private static void packGlow(double[] lamp, Camera camera, Vec3 cam) {
      Vector3f l = camera.getLeftVector();
      Vector3f u = camera.getUpVector();
      float h = (float)(Math.max(0.5, lamp[3] * 0.005) * (lamp[4] > 0.0 ? 2.5 : 1.5) * 0.5);
      float k = (float)(lamp[8] * lamp[9]);
      float x = (float)(lamp[0] - cam.x);
      float y = (float)(lamp[1] - cam.y);
      float z = (float)(lamp[2] - cam.z);
      float r = (float)lamp[5] * k;
      float g = (float)lamp[6] * k;
      float b = (float)lamp[7] * k;

      for (int i = 0; i < 4; i++) {
         float s = i != 0 && i != 3 ? -h : h;
         float t = i < 2 ? -h : h;
         PackLight.vertex(
            POSE, x + l.x() * s + u.x() * t, y + l.y() * s + u.y() * t, z + l.z() * s + u.z() * t, i != 0 && i != 3 ? 1.0F : 0.0F, i < 2 ? 1.0F : 0.0F, r, g, b
         );
      }
   }

   private static double[] mix(double[] a, double[] b, double t) {
      return new double[]{a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t};
   }

   private static void billboard(VertexConsumer out, double x, double y, double z, double size, double[] c, double bright, float alpha, Camera camera, Vec3 cam) {
      Vector3f l = camera.getLeftVector();
      Vector3f u = camera.getUpVector();
      double h = size * 0.5;
      float lx = (float)(l.x() * h);
      float ly = (float)(l.y() * h);
      float lz = (float)(l.z() * h);
      float ux = (float)(u.x() * h);
      float uy = (float)(u.y() * h);
      float uz = (float)(u.z() * h);
      float px = (float)(x - cam.x);
      float py = (float)(y - cam.y);
      float pz = (float)(z - cam.z);
      float r = (float)(c[0] * bright);
      float g = (float)(c[1] * bright);
      float b = (float)(c[2] * bright);
      vertex(out, px + lx - ux, py + ly - uy, pz + lz - uz, r, g, b, alpha, 0.0F, 1.0F);
      vertex(out, px - lx - ux, py - ly - uy, pz - lz - uz, r, g, b, alpha, 1.0F, 1.0F);
      vertex(out, px - lx + ux, py - ly + uy, pz - lz + uz, r, g, b, alpha, 1.0F, 0.0F);
      vertex(out, px + lx + ux, py + ly + uy, pz + lz + uz, r, g, b, alpha, 0.0F, 0.0F);
      vertex(out, px + lx + ux, py + ly + uy, pz + lz + uz, r, g, b, alpha, 0.0F, 0.0F);
      vertex(out, px - lx + ux, py - ly + uy, pz - lz + uz, r, g, b, alpha, 1.0F, 0.0F);
      vertex(out, px - lx - ux, py - ly - uy, pz - lz - uz, r, g, b, alpha, 1.0F, 1.0F);
      vertex(out, px + lx - ux, py + ly - uy, pz + lz - uz, r, g, b, alpha, 0.0F, 1.0F);
   }

   private static void vertex(VertexConsumer out, float x, float y, float z, float r, float g, float b, float a, float u, float v) {
      out.vertex(POSE, x, y, z)
         .color(r, g, b, a)
         .uv(u, v)
         .overlayCoords(OverlayTexture.NO_OVERLAY)
         .uv2(15728880)
         .normal(NORMAL, 0.0F, 0.0F, 1.0F)
         .endVertex();
   }
}
