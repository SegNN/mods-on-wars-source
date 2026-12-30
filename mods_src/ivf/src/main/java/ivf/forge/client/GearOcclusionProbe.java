package ivf.forge.client;

import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import ivf.render.scene.RenderAssembly;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11C;

public final class GearOcclusionProbe {
   private GearOcclusionProbe() {
   }

   public static void verify(RenderAssembly model, RenderAssembly.Frame frame, BodyHandle fuselage, Set<BodyHandle> gear, Path output) throws IOException {
      RenderSystem.assertOnRenderThread();
      Files.createDirectories(output);
      Files.writeString(output.resolve("pixels.txt"), "");
      TextureTarget target = new TextureTarget(512, 512, true, Minecraft.ON_OSX);
      BodyState root = frame.snapshot().bodies().get(fuselage.id());
      RenderAssembly covered = new RenderAssembly(model.bindings().stream().filter(b -> !gear.contains(b.body())).toList());
      boolean depth = GL11C.glIsEnabled(2929);
      float[] color = (float[])RenderSystem.getShaderColor().clone();

      try {
         RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
         List<Vec3[]> views = List.of(
            new Vec3[]{new Vec3(0.0, -13.0, 1.0), new Vec3(0.0, 0.0, 0.0)},
            new Vec3[]{new Vec3(7.0, -6.0, 6.0), new Vec3(0.0, 0.0, 1.0)},
            new Vec3[]{new Vec3(-7.0, -5.0, -5.0), new Vec3(0.0, 0.0, -1.0)},
            new Vec3[]{new Vec3(3.0, -2.0, -1.0), new Vec3(1.0, 0.0, -1.0)}
         );
         int leaking = 0;

         for (int i = 0; i < views.size(); i++) {
            Vec3 eye = root.rotation().rotate(views.get(i)[0]);
            Vec3 at = root.rotation().rotate(views.get(i)[1]);
            Vec3 up = root.rotation().rotate(i == 0 ? Vec3.Z : Vec3.Y);
            PoseStack stack = new PoseStack();
            stack.last().pose().lookAt(vector(eye), vector(at), vector(up));
            stack.last().normal().set(new Matrix3f(stack.last().pose()));
            int[] full = render(target, model, frame, root, eye, stack, output.resolve(i + "-gear.png"));
            int[] hidden = render(target, covered, frame, root, eye, stack, output.resolve(i + "-no-gear.png"));
            int different = 0;

            for (int p = 0; p < full.length; p++) {
               if (full[p] != hidden[p]) {
                  different++;
               }
            }

            String line = "view " + i + ": gear changes " + different + " pixels";
            System.out.println("IVF GEAR OCCLUSION " + line);
            Files.writeString(output.resolve("pixels.txt"), line + "\n", StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            leaking += different;
         }

         if (leaking > 0) {
            throw new IllegalStateException("closed gear visible in GPU probe: " + leaking + " pixels; " + output);
         }
      } finally {
         target.destroyBuffers();
         Minecraft.getInstance().getMainRenderTarget().bindWrite(true);
         RenderSystem.setShaderColor(color[0], color[1], color[2], color[3]);
         if (depth) {
            RenderSystem.enableDepthTest();
         } else {
            RenderSystem.disableDepthTest();
         }
      }
   }

   private static Vector3f vector(Vec3 p) {
      return new Vector3f((float)p.x(), (float)p.y(), (float)p.z());
   }

   private static int[] render(TextureTarget target, RenderAssembly model, RenderAssembly.Frame frame, BodyState root, Vec3 eye, PoseStack stack, Path file) throws IOException {
      target.setClearColor(0.3F, 0.5F, 0.8F, 1.0F);
      target.clear(Minecraft.ON_OSX);
      target.bindWrite(true);
      RenderSystem.enableDepthTest();
      ForgeModelDraw.draw(
         model.draws(frame, root.position().add(eye)),
         stack,
         root.position(),
         new Matrix4f().perspective((float)Math.toRadians(60.0), 1.0F, 0.05F, 100.0F),
         15728880,
         true
      );
      NativeImage image = Screenshot.takeScreenshot(target);

      int[] var13;
      try {
         image.writeToFile(file);
         int[] pixels = new int[262144];

         for (int y = 0; y < 512; y++) {
            for (int x = 0; x < 512; x++) {
               pixels[y * 512 + x] = image.getPixelRGBA(x, y);
            }
         }

         var13 = pixels;
      } catch (Throwable var12) {
         if (image != null) {
            try {
               image.close();
            } catch (Throwable var11) {
               var12.addSuppressed(var11);
            }
         }

         throw var12;
      }

      if (image != null) {
         image.close();
      }

      return var13;
   }
}
