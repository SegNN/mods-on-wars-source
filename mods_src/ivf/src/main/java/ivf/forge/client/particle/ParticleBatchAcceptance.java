package ivf.forge.client.particle;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.blaze3d.vertex.BufferBuilder.RenderedBuffer;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import ivf.physics.math.Quat;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Random;
import java.util.Map.Entry;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public final class ParticleBatchAcceptance {
   private ParticleBatchAcceptance() {
   }

   public static void verify() throws Exception {
      verifySpriteVertices();
      verifyModelVertices();
      verifyLighting();
      Minecraft mc = Minecraft.getInstance();
      Camera camera = mc.gameRenderer.getMainCamera();
      Vec3 c = camera.getPosition();
      ivf.physics.math.Vec3 origin = new ivf.physics.math.Vec3(c.x, c.y, c.z);
      LinkedHashMap<String, JsonObject> models = new LinkedHashMap<>();
      SourceParticleDefinitions.profiles.entrySet().stream().sorted(Entry.comparingByKey()).forEach(e -> {
         for (JsonObject d : e.getValue()) {
            if (d.has("model")) {
               models.putIfAbsent(d.get("model").getAsString(), d);
            }
         }
      });
      ArrayList<SourceParticle> particles = new ArrayList<>();
      int index = 0;

      for (JsonObject definition : models.values()) {
         for (int overlap = 0; overlap < 4; overlap++) {
            JsonObject d = definition.deepCopy();
            d.addProperty("renderingOrientation", "fixed");
            d.addProperty("scale", 1);
            d.addProperty("toScale", 0);
            d.addProperty("transparency", 0.55);
            d.addProperty("toTransparency", 0);
            d.addProperty("fadeInTransparencyTime", 0);
            d.addProperty("fadeOutTransparencyTime", 0);
            d.addProperty("randomTexture", false);
            d.addProperty("randomColor", false);
            ivf.physics.math.Vec3 point = origin.add(new ivf.physics.math.Vec3((index % 2 - 0.5) * 1.5, 0.3 - index / 2 * 0.5, -6.0 - overlap * 0.07));
            VehicleParticleClient.Context context = new VehicleParticleClient.Context(
               point, Quat.IDENTITY, ivf.physics.math.Vec3.ZERO, 1.0, BlockPos.containing(c), Blocks.AIR.defaultBlockState(), null, k -> 0.0
            );
            particles.add(
               new SourceParticle(
                  mc.level,
                  d,
                  context,
                  point,
                  Quat.IDENTITY,
                  Quat.axisAngle(ivf.physics.math.Vec3.Y, 0.4 + overlap * 0.2).multiply(Quat.axisAngle(ivf.physics.math.Vec3.Z, 0.1)),
                  200,
                  null
               )
            );
            if (overlap == 3) {
               index++;
            }
         }
      }

      TextureTarget target = new TextureTarget(512, 512, true, Minecraft.ON_OSX);
      target.setClearColor(0.12F, 0.16F, 0.2F, 1.0F);
      Matrix4f projection = new Matrix4f(RenderSystem.getProjectionMatrix());
      VertexSorting sorting = RenderSystem.getVertexSorting();
      PoseStack view = RenderSystem.getModelViewStack();
      view.pushPose();
      view.setIdentity();
      RenderSystem.applyModelViewMatrix();
      Path output = Path.of(System.getProperty("ivf.performanceReport"));
      Files.createDirectories(output);
      int[] reference = null;
      int different = 0;
      int visible = 0;
      int referenceDraws = particles.size();
      int batchDraws = 0;

      try {
         RenderSystem.setProjectionMatrix(new Matrix4f().perspective((float)Math.toRadians(55.0), 1.0F, 0.05F, 150.0F), VertexSorting.DISTANCE_TO_ORIGIN);
         mc.gameRenderer.lightTexture().turnOnLightLayer();

         for (boolean batch : new boolean[]{false, true}) {
            target.clear(Minecraft.ON_OSX);
            target.bindWrite(true);
            SourceParticleModelBatch.begin(batch);

            for (SourceParticle particle : particles) {
               particle.render(Tesselator.getInstance().getBuilder(), camera, 0.5F);
            }

            SourceParticleModelBatch.end();
            if (batch) {
               batchDraws = SourceParticleModelBatch.draws();
            }

            NativeImage image = Screenshot.takeScreenshot(target);

            try {
               if (!batch) {
                  reference = new int[262144];
                  int clear = image.getPixelRGBA(0, 0);

                  for (int y = 0; y < 512; y++) {
                     for (int x = 0; x < 512; x++) {
                        int color = image.getPixelRGBA(x, y);
                        reference[y * 512 + x] = color;
                        if (color != clear) {
                           visible++;
                        }
                     }
                  }
               } else {
                  for (int y = 0; y < 512; y++) {
                     for (int xx = 0; xx < 512; xx++) {
                        if (image.getPixelRGBA(xx, y) != reference[y * 512 + xx]) {
                           different++;
                        }
                     }
                  }
               }

               image.writeToFile(output.resolve("particle-models-" + (batch ? "batched" : "original") + ".png"));
            } catch (Throwable var31) {
               if (image != null) {
                  try {
                     image.close();
                  } catch (Throwable var30) {
                     var31.addSuppressed(var30);
                  }
               }

               throw var31;
            }

            if (image != null) {
               image.close();
            }
         }

         if (visible < 100 || different != 0 || batchDraws >= referenceDraws) {
            throw new IllegalStateException(
               "Particle batching changed pixels or did not batch: visible="
                  + visible
                  + " different="
                  + different
                  + " draws="
                  + batchDraws
                  + "/"
                  + referenceDraws
            );
         }

         Files.writeString(
            output.resolve("particle-batches.txt"),
            "PASS: "
               + particles.size()
               + " overlapping particles, all "
               + models.size()
               + " source models, "
               + visible
               + " visible pixels, "
               + different
               + " different pixels; "
               + referenceDraws
               + " -> "
               + batchDraws
               + " draws. Original transparency, per-particle triangle sorting and texture changes retained.\n"
         );
      } finally {
         SourceParticleModelBatch.end();
         target.destroyBuffers();
         mc.getMainRenderTarget().bindWrite(true);
         RenderSystem.setProjectionMatrix(projection, sorting);
         view.popPose();
         RenderSystem.applyModelViewMatrix();
         RenderSystem.depthMask(true);
         RenderSystem.defaultBlendFunc();
         RenderSystem.enableDepthTest();
      }
   }

   private static void verifySpriteVertices() throws Exception {
      Random random = new Random(417L);
      SourceParticleRotation rotation = new SourceParticleRotation();
      BufferBuilder builder = new BufferBuilder(256);

      for (int sample = 0; sample < 1200; sample++) {
         ivf.physics.math.Vec3 center = new ivf.physics.math.Vec3(
            random.nextDouble() * 100.0 - 50.0, random.nextDouble() * 100.0 - 50.0, random.nextDouble() * 100.0 - 50.0
         );
         Quat q = Quat.axisAngle(
            new ivf.physics.math.Vec3(random.nextDouble(), random.nextDouble(), random.nextDouble()).normalized(), random.nextDouble() * 6.0
         );
         rotation.facing(center.x(), center.y(), center.z());
         Quat original = SourceParticleDefinitions.facing(center);
         checkRotation(rotation, original);
         float partial = random.nextFloat();
         rotation.slerp(q, original, partial);
         original = q.slerp(original, partial);
         rotation.multiply(q);
         original = original.multiply(q);
         checkRotation(rotation, original);
         double scale = sample % 17 == 0 ? 0.0 : random.nextDouble() * 8.0;
         float u0 = random.nextFloat();
         float u1 = random.nextFloat();
         float v0 = random.nextFloat();
         float v1 = random.nextFloat();
         float r = random.nextFloat();
         float g = random.nextFloat();
         float b = random.nextFloat();
         float a = random.nextFloat();
         int light = random.nextInt(16) * 16 << 16 | random.nextInt(16) * 16;
         byte[] reference = new byte[112];

         for (boolean packed : new boolean[]{false, true}) {
            builder.begin(Mode.QUADS, DefaultVertexFormat.PARTICLE);
            if (packed) {
               SourceParticleVertices.sprite(builder, center, q, scale, u0, u1, v0, v1, r, g, b, a, light);
            } else {
               for (int i = 3; i >= 0; i--) {
                  double vx = (i >= 2 ? 0.5 : -0.5) * scale;
                  double vy = (i != 0 && i != 3 ? 0.5 : -0.5) * scale;
                  double tx = (q.y() * 0.0 - q.z() * vy) * 2.0;
                  double ty = (q.z() * vx - q.x() * 0.0) * 2.0;
                  double tz = (q.x() * vy - q.y() * vx) * 2.0;
                  builder.vertex(
                        center.x() + (vx + tx * q.w() + (q.y() * tz - q.z() * ty)),
                        center.y() + (vy + ty * q.w() + (q.z() * tx - q.x() * tz)),
                        center.z() + (0.0 + tz * q.w() + (q.x() * ty - q.y() * tx))
                     )
                     .uv(i >= 2 ? u0 : u1, i != 0 && i != 3 ? v0 : v1)
                     .color(r, g, b, a)
                     .uv2(light)
                     .endVertex();
               }
            }

            RenderedBuffer rendered = builder.end();
            ByteBuffer data = rendered.vertexBuffer();
            if (data.remaining() != 112) {
               throw new IllegalStateException("Invalid source quad size");
            }

            if (!packed) {
               data.get(reference);
            } else {
               for (int i = 0; i < 112; i++) {
                  if (data.get() != reference[i]) {
                     throw new IllegalStateException("Source sprite vertex changed: sample=" + sample + " byte=" + i);
                  }
               }
            }

            rendered.release();
         }
      }

      for (ivf.physics.math.Vec3 direction : List.of(
         ivf.physics.math.Vec3.ZERO,
         ivf.physics.math.Vec3.X,
         ivf.physics.math.Vec3.Y,
         ivf.physics.math.Vec3.Z,
         ivf.physics.math.Vec3.X.multiply(-1.0),
         ivf.physics.math.Vec3.Y.multiply(-1.0),
         ivf.physics.math.Vec3.Z.multiply(-1.0),
         new ivf.physics.math.Vec3(0.0, 0.0, -0.0),
         new ivf.physics.math.Vec3(1.0E-10, 0.0, 0.0)
      )) {
         rotation.facing(direction.x(), direction.y(), direction.z());
         checkRotation(rotation, SourceParticleDefinitions.facing(direction));
      }

      byte[] quad = new byte[112];
      builder.begin(Mode.QUADS, DefaultVertexFormat.PARTICLE);
      SourceParticleVertices.sprite(builder, ivf.physics.math.Vec3.ZERO, Quat.IDENTITY, 1.0, 0.0F, 1.0F, 0.0F, 1.0F, 1.0F, 0.5F, 0.3F, 0.7F, 15728768);
      RenderedBuffer one = builder.end();
      one.vertexBuffer().get(quad);
      one.release();
      builder.begin(Mode.QUADS, DefaultVertexFormat.PARTICLE);
      SourceParticleVertices.begin();

      try {
         for (int ix = 0; ix < 8225; ix++) {
            SourceParticleVertices.sprite(builder, ivf.physics.math.Vec3.ZERO, Quat.IDENTITY, 1.0, 0.0F, 1.0F, 0.0F, 1.0F, 1.0F, 0.5F, 0.3F, 0.7F, 15728768);
            if (ix == 12) {
               SourceParticleVertices.flush();
            }
         }
      } finally {
         SourceParticleVertices.end();
      }

      RenderedBuffer batch = builder.end();
      ByteBuffer datax = batch.vertexBuffer();
      if (datax.remaining() != 921200) {
         throw new IllegalStateException("Packed source sprite batch lost vertices");
      } else {
         for (int ixx = 0; ixx < 921200; ixx++) {
            if (datax.get() != quad[ixx % 112]) {
               throw new IllegalStateException("Packed source sprite batch changed vertex order");
            }
         }

         batch.release();
         Path output = Path.of(System.getProperty("ivf.performanceReport"));
         Files.createDirectories(output);
         Files.writeString(
            output.resolve("particle-sprite-vertices.txt"),
            "PASS: 1200 quads / 134400 identical bytes, including winding, UV, colours, alpha, light, rotations and zero scale; 8225-quad batch identical across manual flush and capacity rollover.\n"
         );
      }
   }

   private static void verifyModelVertices() throws Exception {
      Random random = new Random(831L);
      BufferBuilder builder = new BufferBuilder(256);
      int checks = 0;

      for (int sample = 0; sample < 240; sample++) {
         int triangles = sample == 239 ? 8300 : 1 + random.nextInt(40);
         float[] vertices = new float[triangles * 18];
         double[] uv = new double[triangles * 24];
         int[] order = new int[triangles];

         for (int i = 0; i < vertices.length; i++) {
            vertices[i] = (random.nextFloat() - 0.5F) * (i % 6 < 3 ? 100 : 3);
         }

         for (int i = 0; i < uv.length; i++) {
            uv[i] = random.nextFloat();
         }

         for (int i = 0; i < triangles; i++) {
            order[i] = triangles - i - 1;
         }

         float r = random.nextFloat();
         float g = random.nextFloat();
         float b = random.nextFloat();
         float a = random.nextFloat();
         int light = random.nextInt();
         int overlay = random.nextInt();
         byte[] reference = null;

         for (boolean packed : new boolean[]{false, true}) {
            builder.begin(Mode.QUADS, DefaultVertexFormat.NEW_ENTITY);
            if (packed) {
               SourceParticleModelVertices.append(builder, vertices, uv, order, r, g, b, a, overlay, light);
               SourceParticleModelVertices.flush();
            } else {
               for (int triangle : order) {
                  for (int j = 0; j < 4; j++) {
                     int index = triangle * 3 + Math.min(j, 2);
                     int at = index * 6;
                     int tex = index * 8;
                     builder.vertex(
                        vertices[at],
                        vertices[at + 1],
                        vertices[at + 2],
                        r,
                        g,
                        b,
                        a,
                        (float)uv[tex + 6],
                        (float)uv[tex + 7],
                        overlay,
                        light,
                        vertices[at + 3],
                        vertices[at + 4],
                        vertices[at + 5]
                     );
                  }
               }
            }

            RenderedBuffer rendered = builder.end();
            ByteBuffer data = rendered.vertexBuffer();
            if (!packed) {
               reference = new byte[data.remaining()];
               data.get(reference);
            } else {
               if (data.remaining() != reference.length) {
                  throw new IllegalStateException("Model vertex count changed");
               }

               for (int i = 0; i < reference.length; i++) {
                  byte value = data.get();
                  if (i % 36 != 35 && value != reference[i]) {
                     throw new IllegalStateException("Model vertex changed sample=" + sample + " byte=" + i);
                  }
               }
            }

            rendered.release();
         }

         checks += triangles * 4;
      }

      Files.writeString(
         Path.of(System.getProperty("ivf.performanceReport")).resolve("particle-model-vertices.txt"),
         "PASS: "
            + checks
            + " model vertices identical to BufferBuilder (all 35 attribute bytes; unused padding excluded), including clamped normals, overlay, random light/colour/UV, order and 8300-quad capacity rollover.\n"
      );
   }

   private static void checkRotation(SourceParticleRotation rotation, Quat reference) {
      if (Double.doubleToLongBits(rotation.x) != Double.doubleToLongBits(reference.x())
         || Double.doubleToLongBits(rotation.y) != Double.doubleToLongBits(reference.y())
         || Double.doubleToLongBits(rotation.z) != Double.doubleToLongBits(reference.z())
         || Double.doubleToLongBits(rotation.w) != Double.doubleToLongBits(reference.w())) {
         throw new IllegalStateException("Sprite quaternion changed, including signed zeros");
      }
   }

   private static void verifyLighting() throws Exception {
      Minecraft mc = Minecraft.getInstance();
      Random random = new Random(524L);
      Vec3 c = mc.gameRenderer.getMainCamera().getPosition();
      JsonObject definition = new JsonObject();
      definition.addProperty("type", "generic");
      int checks = 0;
      int embedded = 0;

      try {
         for (int pass = 0; pass < 2; pass++) {
            SourceParticleLighting.begin();

            for (int i = 0; i < 1200; i++) {
               ivf.physics.math.Vec3 point = new ivf.physics.math.Vec3(
                  Math.floor(c.x) + random.nextInt(12) - 6.0 + 0.2,
                  Math.floor(c.y) + random.nextInt(8) - 4.0 + 0.7,
                  Math.floor(c.z) + random.nextInt(12) - 6.0 + 0.3
               );
               BlockPos block = BlockPos.containing(point.x(), point.y(), point.z());
               VehicleParticleClient.Context context = new VehicleParticleClient.Context(
                  point, Quat.IDENTITY, ivf.physics.math.Vec3.ZERO, 1.0, block, Blocks.AIR.defaultBlockState(), null, k -> 0.0
               );
               SourceParticle particle = new SourceParticle(mc.level, definition, context, point, Quat.IDENTITY, Quat.IDENTITY, 100, null);
               int original = mc.level.hasChunkAt(block) ? LevelRenderer.getLightColor(mc.level, block) : 0;
               int corrected = particle.getLightColor(0.5F);
               if (!mc.level.getBlockState(block).isSolidRender(mc.level, block)) {
                  if (corrected != original) {
                     throw new IllegalStateException("Source particle changed light outside opaque blocks");
                  }

                  checks++;
               } else {
                  embedded++;
               }

               if (corrected != particle.getLightColor(0.5F)) {
                  throw new IllegalStateException("Repeated source light lookup changed within a frame");
               }
            }

            SourceParticleLighting.end();
         }
      } finally {
         SourceParticleLighting.end();
      }

      verifyEmbeddedLighting();
      Path output = Path.of(System.getProperty("ivf.performanceReport"));
      Files.createDirectories(output);
      Files.writeString(
         output.resolve("particle-lighting.txt"),
         "PASS: "
            + checks
            + " exact vanilla packed-light comparisons outside opaque blocks; "
            + embedded
            + " embedded samples; repeated cells and independent frames. Native light-engine fixtures: sunlit stone surface (sky 15), buried stone (0), sealed lamp-lit surface (block 14, sky 0), lamp removal (0), source isBright unchanged. Cached and uncached paths match. No forced ambient light.\n"
      );
   }

   private static void updateLighting() {
      LevelLightEngine engine = Minecraft.getInstance().level.getLightEngine();

      for (int i = 0; engine.hasLightWork() && i < 100; i++) {
         engine.runLightUpdates();
      }

      if (engine.hasLightWork()) {
         throw new IllegalStateException("Lighting fixture did not settle");
      } else {
         SourceParticleLighting.invalidate();
      }
   }

   private static void verifyEmbeddedLighting() {
      Minecraft mc = Minecraft.getInstance();
      Vec3 c = mc.gameRenderer.getMainCamera().getPosition();
      BlockPos center = BlockPos.containing(c.x, c.y + 12.0, c.z);
      LinkedHashMap<BlockPos, BlockState> saved = new LinkedHashMap<>();

      for (BlockPos p : BlockPos.betweenClosed(center.offset(-2, -2, -2), center.offset(2, 2, 2))) {
         saved.put(p.immutable(), mc.level.getBlockState(p));
      }

      try {
         for (BlockPos p : saved.keySet()) {
            mc.level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
         }

         mc.level.setBlock(center, Blocks.STONE.defaultBlockState(), 3);
         updateLighting();
         int vanilla = LevelRenderer.getLightColor(mc.level, center);
         if (vanilla != 0) {
            throw new IllegalStateException("Sunlit opaque stone should reproduce the vanilla black cell: " + vanilla);
         }

         checkEmbeddedLight(center, 15728640);

         for (BlockPos p : saved.keySet()) {
            mc.level.setBlock(p, Blocks.STONE.defaultBlockState(), 3);
         }

         updateLighting();
         checkEmbeddedLight(center, 0);
         mc.level.setBlock(center.east(), Blocks.AIR.defaultBlockState(), 3);
         mc.level.setBlock(center.east(2), Blocks.GLOWSTONE.defaultBlockState(), 3);
         updateLighting();
         checkEmbeddedLight(center, 224);
         mc.level.setBlock(center.east(2), Blocks.STONE.defaultBlockState(), 3);
         updateLighting();
         checkEmbeddedLight(center, 0);
      } finally {
         SourceParticleLighting.end();
         saved.forEach((px, state) -> mc.level.setBlock(px, state, 3));
         updateLighting();
      }
   }

   private static void checkEmbeddedLight(BlockPos block, int expected) {
      Minecraft mc = Minecraft.getInstance();
      ivf.physics.math.Vec3 point = new ivf.physics.math.Vec3(block.getX() + 0.5, block.getY() + 0.5, block.getZ() + 0.5);
      JsonObject definition = new JsonObject();
      definition.addProperty("type", "generic");
      VehicleParticleClient.Context context = new VehicleParticleClient.Context(
         point, Quat.IDENTITY, ivf.physics.math.Vec3.ZERO, 1.0, block, Blocks.STONE.defaultBlockState(), null, k -> 0.0
      );

      for (boolean cached : new boolean[]{false, true}) {
         if (cached) {
            SourceParticleLighting.begin();
         }

         try {
            SourceParticle particle = new SourceParticle(mc.level, definition, context, point, Quat.IDENTITY, Quat.IDENTITY, 100, null);

            for (int i = 0; i < 4; i++) {
               if (particle.getLightColor(0.5F) != expected) {
                  throw new IllegalStateException(
                     "Embedded particle illumination: expected=" + expected + " actual=" + particle.getLightColor(0.5F) + " cached=" + cached
                  );
               }
            }

            JsonObject bright = definition.deepCopy();
            bright.addProperty("isBright", true);
            SourceParticle flare = new SourceParticle(mc.level, bright, context, point, Quat.IDENTITY, Quat.IDENTITY, 100, null);
            if (flare.getLightColor(0.5F) != 15728880) {
               throw new IllegalStateException("Source flare brightness changed");
            }
         } finally {
            SourceParticleLighting.end();
         }
      }
   }
}
