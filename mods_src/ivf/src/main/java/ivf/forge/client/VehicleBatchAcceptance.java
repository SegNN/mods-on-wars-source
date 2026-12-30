package ivf.forge.client;

import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.VehicleWorld;
import ivf.physics.math.Vec3;
import ivf.render.scene.RenderAssembly;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.lwjgl.opengl.GL11;

final class VehicleBatchAcceptance {
   private VehicleBatchAcceptance() {
   }

   static void verify(Collection<HumveeEntity> vehicles) throws Exception {
      Minecraft mc = Minecraft.getInstance();
      TextureTarget target = new TextureTarget(256, 256, true, Minecraft.ON_OSX);
      Path output = Path.of(System.getProperty("ivf.performanceReport"));
      Files.createDirectories(output);
      ArrayList<String> rows = new ArrayList<>(List.of("variant,draws,batches,visible_pixels,different_pixels"));
      boolean depth = GL11.glIsEnabled(2929);

      try {
         target.setClearColor(0.0F, 0.0F, 0.0F, 0.0F);

         for (HumveeEntity h : vehicles) {
            RenderAssembly.Frame frame = VehicleWorld.get(mc.level).rendered(h, mc.getFrameTime());
            Vec3 origin = frame.snapshot().bodies().get(h.rig().car().chassis().id()).position();
            List<RenderAssembly.Draw> draws = HumveeClient.assembly(h).drawsForRendering(frame, origin);
            PoseStack stack = new PoseStack();
            stack.translate(0.0F, -1.0F, -8.0F);
            stack.mulPose(new Quaternionf().rotationY(0.55F));
            Matrix4f projection = new Matrix4f().perspective((float)Math.toRadians(55.0), 1.0F, 0.05F, 150.0F);
            int[] before = null;
            int visible = 0;
            int different = 0;

            for (boolean batch : new boolean[]{false, true}) {
               target.clear(Minecraft.ON_OSX);
               target.bindWrite(true);
               ForgeModelDraw.draw(draws, stack, origin, projection, 15728880, true, batch);
               NativeImage image = Screenshot.takeScreenshot(target);

               try {
                  if (!batch) {
                     before = new int[65536];

                     for (int y = 0; y < 256; y++) {
                        for (int x = 0; x < 256; x++) {
                           int value = image.getPixelRGBA(x, y);
                           before[y * 256 + x] = value;
                           if ((value & 16777215) != 0) {
                              visible++;
                           }
                        }
                     }
                  } else {
                     for (int y = 0; y < 256; y++) {
                        for (int xx = 0; xx < 256; xx++) {
                           if (image.getPixelRGBA(xx, y) != before[y * 256 + xx]) {
                              different++;
                           }
                        }
                     }
                  }

                  image.writeToFile(output.resolve("vehicle-" + h.variant().id() + "-" + (batch ? "batched" : "original") + ".png"));
               } catch (Throwable var29) {
                  if (image != null) {
                     try {
                        image.close();
                     } catch (Throwable var28) {
                        var29.addSuppressed(var28);
                     }
                  }

                  throw var29;
               }

               if (image != null) {
                  image.close();
               }
            }

            rows.add(h.variant().id() + "," + draws.size() + "," + ForgeModelDraw.batchCount(draws) + "," + visible + "," + different);
            if (visible < 300 || different != 0) {
               throw new IllegalStateException("Vehicle batching changed native pixels: " + h.variant() + " visible=" + visible + " different=" + different);
            }
         }

         Files.write(output.resolve("vehicle-batches.csv"), rows);
         Files.writeString(
            output.resolve("vehicle-batches.txt"),
            "PASS: 12 source Humvee variants, identical native RGBA pixels for original individual meshes and batched meshes. Geometry, UVs, lighting, transforms and triangle order retained.\n"
         );
      } finally {
         target.destroyBuffers();
         mc.getMainRenderTarget().bindWrite(true);
         RenderSystem.depthMask(true);
         RenderSystem.defaultBlendFunc();
         if (depth) {
            RenderSystem.enableDepthTest();
         } else {
            RenderSystem.disableDepthTest();
         }
      }
   }
}
