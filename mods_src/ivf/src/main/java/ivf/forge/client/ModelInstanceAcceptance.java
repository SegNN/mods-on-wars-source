package ivf.forge.client;

import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.math.Axis;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import ivf.render.scene.RenderAssembly;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

final class ModelInstanceAcceptance {
   private ModelInstanceAcceptance() {
   }

   static void verify(Bmp2Entity entity, Path output) throws Exception {
      Minecraft mc = Minecraft.getInstance();
      RenderAssembly.Frame frame = entity.assembly().binding().renderFrame(0.5);
      BodyState root = frame.snapshot().bodies().get(entity.rig().hull().id());
      List<RenderAssembly.Draw> draws = Bmp2Client.assembly(entity).drawsForRendering(frame, root.position().add(new Vec3(10.0, 8.0, 10.0)));
      TextureTarget target = new TextureTarget(640, 480, true, Minecraft.ON_OSX);
      target.setClearColor(0.12F, 0.16F, 0.2F, 1.0F);
      Matrix4f projection = new Matrix4f(RenderSystem.getProjectionMatrix());
      VertexSorting sorting = RenderSystem.getVertexSorting();
      PoseStack view = RenderSystem.getModelViewStack();
      view.pushPose();
      view.setIdentity();
      RenderSystem.applyModelViewMatrix();
      int different = 0;
      int visible = 0;
      long batches = ForgeModelDraw.instanceDraws;

      try {
         RenderSystem.setProjectionMatrix(new Matrix4f().perspective((float)Math.toRadians(55.0), 1.3333334F, 0.05F, 150.0F), VertexSorting.DISTANCE_TO_ORIGIN);
         mc.gameRenderer.lightTexture().turnOnLightLayer();
         RenderSystem.enableDepthTest();

         for (int angle = 0; angle < 4; angle++) {
            PoseStack stack = new PoseStack();
            stack.translate(0.0, -0.8, -12.0);
            stack.mulPose(Axis.XP.rotationDegrees(18.0F));
            stack.mulPose(Axis.YP.rotationDegrees(35 + angle * 90));
            int[] reference = null;

            for (boolean instances : new boolean[]{false, true}) {
               target.clear(Minecraft.ON_OSX);
               target.bindWrite(true);
               ForgeModelDraw.instances = instances;
               ForgeModelDraw.draw(draws, stack, root.position(), RenderSystem.getProjectionMatrix(), 15728880, true);
               NativeImage image = Screenshot.takeScreenshot(target);

               try {
                  if (!instances) {
                     reference = new int[307200];
                     int clear = image.getPixelRGBA(0, 0);

                     for (int y = 0; y < 480; y++) {
                        for (int x = 0; x < 640; x++) {
                           int color = image.getPixelRGBA(x, y);
                           reference[y * 640 + x] = color;
                           if (color != clear) {
                              visible++;
                           }
                        }
                     }
                  } else {
                     for (int y = 0; y < 480; y++) {
                        for (int xx = 0; xx < 640; xx++) {
                           if (image.getPixelRGBA(xx, y) != reference[y * 640 + xx]) {
                              different++;
                           }
                        }
                     }
                  }

                  image.writeToFile(output.resolve("bmp-instance-" + angle + "-" + instances + ".png"));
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
         }

         batches = ForgeModelDraw.instanceDraws - batches;
         int gl = GL11.glGetError();
         if (different != 0 || visible < 1000 || batches < 4L || gl != 0) {
            throw new IllegalStateException("Instancing mismatch: pixels=" + different + " visible=" + visible + " batches=" + batches + " gl=" + gl);
         }

         Files.writeString(
            output.resolve("bmp-instances.txt"),
            "PASS: 4 BMP views, "
               + visible
               + " visible pixels, 0 changed pixels, "
               + batches
               + " instanced draws; original geometry, track transforms, UV, normals and lighting.\n"
         );
      } finally {
         ForgeModelDraw.instances = true;
         target.destroyBuffers();
         mc.getMainRenderTarget().bindWrite(true);
         RenderSystem.setProjectionMatrix(projection, sorting);
         view.popPose();
         RenderSystem.applyModelViewMatrix();
         RenderSystem.enableDepthTest();
         RenderSystem.depthMask(true);
      }
   }
}
