package ivf.forge.client.particle;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.Tesselator;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import org.joml.Vector3f;

final class SourceParticleOrder {
   private static final List<SourceParticle> QUEUED = new ArrayList<>();
   private static final List<Vector3f> POINTS = new ArrayList<>();
   private static Vector3f[] centers = new Vector3f[0];
   private static Camera camera;
   private static float partial;
   private static boolean models;
   private static boolean replaying;
   private static boolean sorted;
   private static boolean capture;
   private static boolean[] opaque = new boolean[0];
   static boolean legacy;

   private SourceParticleOrder() {
   }

   static void begin() {
      QUEUED.clear();
      models = false;
      sorted = false;
      replaying = false;
      capture = false;
   }

   static void prepare(Collection<? extends Particle> particles) {
      if (!legacy && particles != null) {
         for (Particle p : particles) {
            if (p instanceof SourceParticle source && source.modelParticle()) {
               capture = true;
               break;
            }
         }
      }
   }

   static boolean captures() {
      return capture;
   }

   static boolean sorted() {
      return sorted;
   }

   static void add(SourceParticle source, Camera view, float fraction) {
      QUEUED.add(source);
      models = models | source.modelParticle();
      camera = view;
      partial = fraction;
   }

   static void flush() {
      if (!replaying && !QUEUED.isEmpty()) {
         replaying = true;
         sorted = false;
         Minecraft mc = Minecraft.getInstance();
         Tesselator tess = Tesselator.getInstance();
         BufferBuilder builder = tess.getBuilder();
         ParticleRenderType sprites = SourceParticleRenderTypes.TRANSLUCENT;
         boolean spriteBatch = true;

         try {
            boolean transparentModel = false;
            int solid = 0;
            if (opaque.length != QUEUED.size()) {
               opaque = new boolean[QUEUED.size()];
            }

            for (int i = 0; i < opaque.length; i++) {
               SourceParticle p = QUEUED.get(i);
               opaque[i] = p.opaqueModel(partial);
               if (opaque[i]) {
                  solid++;
               } else {
                  transparentModel |= p.modelParticle();
               }
            }

            sorted = transparentModel;
            if (solid > 0) {
               SourceParticleVertices.flush();
               sprites.end(tess);

               for (int ix = 0; ix < opaque.length; ix++) {
                  if (opaque[ix]) {
                     QUEUED.get(ix).render(builder, camera, partial);
                  }
               }

               SourceParticleModelBatch.flushModels();
               sprites.begin(builder, mc.getTextureManager());
            }

            int[] order = null;
            if (transparentModel) {
               while (POINTS.size() < QUEUED.size()) {
                  POINTS.add(new Vector3f());
               }

               if (centers.length != QUEUED.size()) {
                  centers = new Vector3f[QUEUED.size()];
               }

               for (int ixx = 0; ixx < centers.length; ixx++) {
                  centers[ixx] = POINTS.get(ixx);
                  QUEUED.get(ixx).sortPoint(centers[ixx], camera, partial);
               }

               order = RenderSystem.getVertexSorting().sort(centers);
            }

            for (int ixx = 0; ixx < QUEUED.size(); ixx++) {
               int at = order == null ? ixx : order[ixx];
               if (!opaque[at]) {
                  SourceParticle source = QUEUED.get(at);
                  if (source.modelParticle()) {
                     if (spriteBatch) {
                        SourceParticleVertices.flush();
                        sprites.end(tess);
                        spriteBatch = false;
                     }
                  } else if (!spriteBatch) {
                     SourceParticleModelBatch.flushModels();
                     sprites.begin(builder, mc.getTextureManager());
                     spriteBatch = true;
                  }

                  source.render(builder, camera, partial);
               }
            }

            if (!spriteBatch) {
               SourceParticleModelBatch.flushModels();
               sprites.begin(builder, mc.getTextureManager());
            }
         } finally {
            QUEUED.clear();
            models = false;
            replaying = false;
         }
      }
   }
}
