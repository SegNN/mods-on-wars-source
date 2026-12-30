package ivf.forge.client.particle;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.VertexConsumer;
import ivf.forge.client.IrisCompat;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Queue;
import net.minecraft.client.Camera;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Vector3f;

public final class SourceParticleModelBatch {
   private static final BufferSource BUFFERS = MultiBufferSource.immediate(new BufferBuilder(262144));
   private static final Map<SourceParticleGeometry, SourceParticleModelBatch.Scratch> SCRATCH = new IdentityHashMap<>();
   private static boolean active;
   private static boolean skipSource;
   private static RenderType pending;
   private static int draws;
   private static final boolean PERF = Boolean.getBoolean("ivf.particlePerf");

   private SourceParticleModelBatch() {
   }

   public static void begin() {
      begin(!Boolean.getBoolean("ivf.referenceParticleModels"));
   }

   public static void beginParticles(Object engine, Map<ParticleRenderType, Queue<Particle>> particles) {
      begin();
      skipSource = IrisCompat.opaqueParticlePhase(engine);
      if (!skipSource) {
         SourceParticleOrder.prepare(particles.get(SourceParticleRenderTypes.TRANSLUCENT));
      }
   }

   public static void begin(boolean enabled) {
      if (!active && pending == null) {
         active = enabled;
         skipSource = false;
         draws = 0;
         SourceParticleOrder.begin();
         SourceParticleLighting.begin();
         SourceParticleVertices.begin();
      } else {
         throw new IllegalStateException("Nested source particle model batch");
      }
   }

   public static boolean active() {
      return active;
   }

   public static int draws() {
      return draws;
   }

   static void clear() {
      SCRATCH.clear();
   }

   static void referenceDraw() {
      draws++;
   }

   public static void render(Particle particle, VertexConsumer output, Camera camera, float partial) {
      if (!skipSource || !(particle instanceof SourceParticle) || particle.getRenderType() == ParticleRenderType.CUSTOM) {
         if (SourceParticleOrder.captures() && particle instanceof SourceParticle source && source.getRenderType() == SourceParticleRenderTypes.TRANSLUCENT) {
            SourceParticleOrder.add(source, camera, partial);
         } else {
            if (!(particle instanceof SourceParticle)) {
               SourceParticleLighting.invalidate();
               flush();
            } else if (!((SourceParticle)particle).modelParticle()) {
               flushModels();
            }

            particle.render(output, camera, partial);
         }
      }
   }

   public static void flush() {
      SourceParticleOrder.flush();
      SourceParticleVertices.flush();
      flushModels();
   }

   static void flushModels() {
      SourceParticleModelVertices.flush();
      if (pending != null) {
         BUFFERS.endBatch(pending);
         pending = null;
         draws++;
      }
   }

   public static void end() {
      flush();
      active = false;
      SourceParticleLighting.end();
      SourceParticleVertices.end();
      if (PERF) {
         ParticleOrderBenchmark.draws(draws);
      }
   }

   static void append(
      ResourceLocation texture,
      SourceParticleGeometry geometry,
      Vec3 center,
      Quat q,
      double scale,
      float r,
      float g,
      float b,
      float alpha,
      int light,
      boolean opaque
   ) {
      RenderType pass = SourceParticleRenderTypes.batchedModel(texture, opaque);
      if (pending != pass) {
         flush();
         pending = pass;
      }

      VertexConsumer output = BUFFERS.getBuffer(pass);
      SourceParticleModelBatch.Scratch scratch = SCRATCH.computeIfAbsent(geometry, SourceParticleModelBatch.Scratch::new);
      double[] data = geometry.values;
      float[] transformed = scratch.vertices;

      for (int i = 0; i < geometry.vertices; i++) {
         int at = i * 8;
         int to = i * 6;
         double vx = data[at] * scale;
         double vy = data[at + 1] * scale;
         double vz = data[at + 2] * scale;
         double tx = (q.y() * vz - q.z() * vy) * 2.0;
         double ty = (q.z() * vx - q.x() * vz) * 2.0;
         double tz = (q.x() * vy - q.y() * vx) * 2.0;
         transformed[to] = (float)(center.x() + (vx + tx * q.w() + (q.y() * tz - q.z() * ty)));
         transformed[to + 1] = (float)(center.y() + (vy + ty * q.w() + (q.z() * tx - q.x() * tz)));
         transformed[to + 2] = (float)(center.z() + (vz + tz * q.w() + (q.x() * ty - q.y() * tx)));
         double nx = data[at + 3];
         double ny = data[at + 4];
         double nz = data[at + 5];
         tx = (q.y() * nz - q.z() * ny) * 2.0;
         ty = (q.z() * nx - q.x() * nz) * 2.0;
         tz = (q.x() * ny - q.y() * nx) * 2.0;
         transformed[to + 3] = (float)(nx + tx * q.w() + (q.y() * tz - q.z() * ty));
         transformed[to + 4] = (float)(ny + ty * q.w() + (q.z() * tx - q.x() * tz));
         transformed[to + 5] = (float)(nz + tz * q.w() + (q.x() * ty - q.y() * tx));
      }

      for (int i = 0; i < scratch.centers.length; i++) {
         int at = i * 18;
         scratch.centers[i]
            .set(
               (transformed[at] + transformed[at + 12]) / 2.0F,
               (transformed[at + 1] + transformed[at + 13]) / 2.0F,
               (transformed[at + 2] + transformed[at + 14]) / 2.0F
            );
      }

      int[] order = RenderSystem.getVertexSorting().sort(scratch.centers);
      boolean pack = IrisCompat.shaderPackInUse();
      if (pack
         ? !SourceParticleModelVertices.appendPack(output, transformed, data, order, r, g, b, alpha, light)
         : !SourceParticleModelVertices.append(output, transformed, data, order, r, g, b, alpha, OverlayTexture.NO_OVERLAY, light)) {
         for (int triangle : order) {
            for (int j = 0; j < 4; j++) {
               int index = triangle * 3 + Math.min(j, 2);
               int at = index * 6;
               int uv = index * 8;
               if (pack) {
                  output.vertex(transformed[at], transformed[at + 1], transformed[at + 2])
                     .uv((float)data[uv + 6], (float)data[uv + 7])
                     .color(r, g, b, alpha)
                     .uv2(light)
                     .endVertex();
               } else {
                  output.vertex(transformed[at], transformed[at + 1], transformed[at + 2])
                     .color(r, g, b, alpha)
                     .uv((float)data[uv + 6], (float)data[uv + 7])
                     .overlayCoords(OverlayTexture.NO_OVERLAY)
                     .uv2(light)
                     .normal(transformed[at + 3], transformed[at + 4], transformed[at + 5])
                     .endVertex();
               }
            }
         }
      }
   }

   private static final class Scratch {
      final float[] vertices;
      final Vector3f[] centers;

      Scratch(SourceParticleGeometry geometry) {
         this.vertices = new float[geometry.vertices * 6];
         this.centers = new Vector3f[geometry.vertices / 3];
         Arrays.setAll(this.centers, i -> new Vector3f());
      }
   }
}
