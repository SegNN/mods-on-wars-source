package ivf.forge.client;

import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.world.WorldSnapshot;
import ivf.render.model.ObjModel;
import ivf.render.scene.RenderAssembly;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11C;

public final class CoplanarCullProbe {
   private CoplanarCullProbe() {
   }

   public static void verify(RenderAssembly.Material bodyMaterial, Path output) throws IOException {
      RenderSystem.assertOnRenderThread();
      Files.createDirectories(output);
      Minecraft mc = Minecraft.getInstance();
      TextureTarget target = new TextureTarget(128, 128, true, Minecraft.ON_OSX);
      boolean depth = GL11C.glIsEnabled(2929);
      float[] color = (float[])RenderSystem.getShaderColor().clone();

      try {
         RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
         List<Vec3> positions = List.of(new Vec3(-0.6, -0.6, 0.0), new Vec3(0.6, -0.6, 0.0), new Vec3(0.6, 0.6, 0.0), new Vec3(-0.6, 0.6, 0.0));
         ArrayList<ObjModel.Mesh> meshes = new ArrayList<>();

         for (int side = 0; side < 2; side++) {
            ArrayList<ObjModel.Vertex> vertices = new ArrayList<>();
            int[] corners = side == 0 ? new int[]{0, 1, 2, 0, 2, 3} : new int[]{2, 1, 0, 3, 2, 0};

            for (int i : corners) {
               vertices.add(new ObjModel.Vertex(positions.get(i), side == 0 ? Vec3.Z : Vec3.Z.multiply(-1.0), 0.5, 0.5));
            }

            meshes.add(new ObjModel.Mesh(side, "opposing-face-" + side, "", vertices, ObjModel.boundsOf(positions)));
         }

         ObjModel model = new ObjModel(meshes, List.of());
         UUID world = UUID.randomUUID();
         BodyHandle body = new BodyHandle(world, "probe", 1L);
         render(target, model, body, true, Quat.IDENTITY, bodyMaterial, output.resolve("culling-control-backface.png"), false);
         render(target, model, body, bodyMaterial.doubleSided(), Quat.IDENTITY, bodyMaterial, output.resolve("culling-front.png"), true);
         render(target, model, body, bodyMaterial.doubleSided(), Quat.axisAngle(Vec3.Y, Math.PI), bodyMaterial, output.resolve("culling-back.png"), false);
         System.out.println("IVF CULL PROBE PASS: disabled culling draws the wrong blue backface; actual material keeps red front / blue back");
      } finally {
         target.destroyBuffers();
         mc.getMainRenderTarget().bindWrite(true);
         RenderSystem.setShaderColor(color[0], color[1], color[2], color[3]);
         if (depth) {
            RenderSystem.enableDepthTest();
         } else {
            RenderSystem.disableDepthTest();
         }
      }
   }

   private static void render(
      TextureTarget target,
      ObjModel model,
      BodyHandle body,
      boolean doubleSided,
      Quat orientation,
      RenderAssembly.Material source,
      Path screenshot,
      boolean red
   ) throws IOException {
      target.setClearColor(0.0F, 0.0F, 0.0F, 1.0F);
      target.clear(Minecraft.ON_OSX);
      target.bindWrite(true);
      RenderSystem.enableDepthTest();
      ArrayList<RenderAssembly.Binding> bindings = new ArrayList<>();

      for (int side = 0; side < 2; side++) {
         bindings.add(
            new RenderAssembly.Binding(
               model,
               side,
               body,
               Vec3.ZERO,
               Quat.IDENTITY,
               1.0,
               new RenderAssembly.Material("minecraft:textures/block/" + (side == 0 ? "red" : "blue") + "_wool.png", source.pass(), true, doubleSided)
            )
         );
      }

      BodyState state = new BodyState(Vec3.ZERO, orientation, Vec3.ZERO, Vec3.ZERO, Vec3.ZERO, false);
      RenderAssembly.Frame frame = new RenderAssembly.Frame(new WorldSnapshot(body.worldId(), 0L, 0L, 0.0, Map.of(body.id(), state)), Set.of(body));
      PoseStack stack = new PoseStack();
      stack.translate(0.0F, 0.0F, -2.0F);
      Matrix4f projection = new Matrix4f().perspective((float)Math.toRadians(60.0), 1.0F, 0.05F, 10.0F);
      ForgeModelDraw.draw(new RenderAssembly(bindings).draws(frame, new Vec3(0.0, 0.0, 2.0)), stack, Vec3.ZERO, projection, 15728880, true);
      NativeImage image = Screenshot.takeScreenshot(target);

      try {
         image.writeToFile(screenshot);
         int checked = 0;

         for (int y = 44; y < 84; y++) {
            for (int x = 44; x < 84; x++) {
               int pixel = image.getPixelRGBA(x, y);
               int r = pixel & 0xFF;
               int g = pixel >>> 8 & 0xFF;
               int b = pixel >>> 16 & 0xFF;
               if (red ? r < 50 || r < g * 1.4 || r < b * 1.4 : b < 30 || b < r * 1.4 || b < g * 1.2) {
                  throw new IllegalStateException(
                     "Coincident face leaked through culling: " + screenshot.getFileName() + " pixel=" + x + "," + y + " rgb=" + r + "," + g + "," + b
                  );
               }

               checked++;
            }
         }

         System.out.println("IVF CULL PROBE " + screenshot.getFileName() + " checked=" + checked);
      } catch (Throwable var22) {
         if (image != null) {
            try {
               image.close();
            } catch (Throwable var21) {
               var22.addSuppressed(var21);
            }
         }

         throw var22;
      }

      if (image != null) {
         image.close();
      }
   }
}
