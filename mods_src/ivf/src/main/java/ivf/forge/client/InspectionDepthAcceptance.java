package ivf.forge.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.nbt.CompoundTag;
import org.joml.Matrix4f;

final class InspectionDepthAcceptance {
   static void verify(Map<Integer, CompoundTag> crew, Path output) throws Exception {
      Minecraft mc = Minecraft.getInstance();
      Matrix4f oldProjection = new Matrix4f(RenderSystem.getProjectionMatrix());
      VertexSorting sorting = RenderSystem.getVertexSorting();
      PoseStack stack = RenderSystem.getModelViewStack();
      stack.pushPose();
      stack.setIdentity();
      RenderSystem.applyModelViewMatrix();
      TextureTarget target = new TextureTarget(256, 256, true, Minecraft.ON_OSX);
      InspectionCrew renderer = new InspectionCrew();
      int pixels = 0;
      int cases = 0;
      Matrix4f projection = new Matrix4f().setOrtho(-1.1F, 1.1F, -1.1F, 1.1F, -10.0F, 10.0F);

      try {
         Files.createDirectories(output);

         for (Entry<Integer, CompoundTag> entry : crew.entrySet()) {
            for (int yaw : new int[]{0, 45, 90, 135, 180, 225, 270, 315}) {
               CompoundTag tag = entry.getValue().copy();
               tag.putBoolean("Standing", true);
               tag.putFloat("BodyYaw", 0.0F);
               tag.putFloat("HeadYaw", 0.0F);
               tag.putFloat("Pitch", 0.0F);
               Matrix4f transform = new Matrix4f().rotateX(0.12F).rotateY((float)Math.toRadians(yaw)).translate(0.0F, -0.9F, 0.0F);
               clear(target, projection);
               renderer.draw(tag, transform, projection, target, 1.0F, false);
               NativeImage opaque = read(target);

               try {
                  clear(target, projection);
                  renderer.draw(tag, transform, projection, target, 0.28F, false);
                  NativeImage ghost = read(target);

                  try {
                     int covered = 0;

                     for (int y = 0; y < 256; y++) {
                        for (int x = 0; x < 256; x++) {
                           int a = opaque.getPixelRGBA(x, y);
                           int b = ghost.getPixelRGBA(x, y);
                           int aa = a >>> 24;
                           int ba = b >>> 24;
                           if (aa == 0) {
                              if (ba != 0) {
                                 throw new IllegalStateException("Crew silhouette differs at " + x + "," + y);
                              }
                           } else {
                              if (Math.abs(ba - Math.round(aa * 0.28F)) > 1) {
                                 throw new IllegalStateException("Crew layers accumulated opacity at " + x + "," + y + ": " + ba);
                              }

                              for (int shift : new int[]{0, 8, 16}) {
                                 if (Math.abs((b >> shift & 0xFF) - Math.round((a >> shift & 0xFF) * 0.28F)) > 2) {
                                    throw new IllegalStateException("Hidden body part changed ghost color at " + x + "," + y);
                                 }
                              }

                              covered++;
                           }
                        }
                     }

                     if (covered < 1000) {
                        throw new IllegalStateException("Crew regression did not cover actual player geometry");
                     }

                     pixels += covered;
                     cases++;
                     if (yaw == 45) {
                        opaque.writeToFile(output.resolve("seat-" + entry.getKey() + "-opaque.png"));
                        ghost.writeToFile(output.resolve("seat-" + entry.getKey() + "-ghost.png"));
                     }
                  } catch (Throwable var44) {
                     if (ghost != null) {
                        try {
                           ghost.close();
                        } catch (Throwable var42) {
                           var44.addSuppressed(var42);
                        }
                     }

                     throw var44;
                  }

                  if (ghost != null) {
                     ghost.close();
                  }
               } catch (Throwable var45) {
                  if (opaque != null) {
                     try {
                        opaque.close();
                     } catch (Throwable var41) {
                        var45.addSuppressed(var41);
                     }
                  }

                  throw var45;
               }

               if (opaque != null) {
                  opaque.close();
               }

               clear(target, projection);
               RenderSystem.setProjectionMatrix(new Matrix4f(), VertexSorting.ORTHOGRAPHIC_Z);
               RenderSystem.setShader(GameRenderer::getPositionColorShader);
               RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
               RenderSystem.enableDepthTest();
               RenderSystem.depthMask(true);
               RenderSystem.disableBlend();
               RenderSystem.disableCull();
               BufferBuilder b = Tesselator.getInstance().getBuilder();
               b.begin(Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);

               for (float[] p : new float[][]{{-1.0F, -1.0F}, {0.0F, -1.0F}, {0.0F, 1.0F}, {-1.0F, 1.0F}}) {
                  b.vertex(p[0], p[1], -0.5).color(255, 0, 0, 255).endVertex();
               }

               BufferUploader.drawWithShader(b.end());
               RenderSystem.setProjectionMatrix(projection, VertexSorting.ORTHOGRAPHIC_Z);
               renderer.draw(tag, transform, projection, target, 0.28F, false);
               NativeImage covered = read(target);

               try {
                  for (int y = 2; y < 254; y++) {
                     for (int xx = 2; xx < 126; xx++) {
                        if (covered.getPixelRGBA(xx, y) != -16776961) {
                           throw new IllegalStateException("Crew ignored existing scene depth at " + xx + "," + y);
                        }
                     }
                  }
               } catch (Throwable var43) {
                  if (covered != null) {
                     try {
                        covered.close();
                     } catch (Throwable var40) {
                        var43.addSuppressed(var40);
                     }
                  }

                  throw var43;
               }

               if (covered != null) {
                  covered.close();
               }
            }
         }

         Files.writeString(
            output.resolve("result.txt"),
            "PASS: "
               + cases
               + " native player rotations; "
               + pixels
               + " covered pixels; ghost colors equal opaque silhouette times 0.28; single alpha; opaque scene occlusion retained\n"
         );
      } finally {
         renderer.clear();
         target.destroyBuffers();
         mc.getMainRenderTarget().bindWrite(true);
         stack.popPose();
         RenderSystem.applyModelViewMatrix();
         RenderSystem.setProjectionMatrix(oldProjection, sorting);
         RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
         RenderSystem.depthMask(true);
         RenderSystem.enableDepthTest();
         RenderSystem.enableCull();
         RenderSystem.defaultBlendFunc();
         RenderSystem.disableBlend();
      }
   }

   private static void clear(RenderTarget target, Matrix4f projection) {
      RenderSystem.depthMask(true);
      target.setClearColor(0.0F, 0.0F, 0.0F, 0.0F);
      target.clear(Minecraft.ON_OSX);
      target.bindWrite(true);
      RenderSystem.setProjectionMatrix(projection, VertexSorting.ORTHOGRAPHIC_Z);
   }

   private static NativeImage read(RenderTarget target) {
      RenderSystem.bindTexture(target.getColorTextureId());
      NativeImage image = new NativeImage(target.width, target.height, false);
      image.downloadTexture(0, false);
      return image;
   }
}
