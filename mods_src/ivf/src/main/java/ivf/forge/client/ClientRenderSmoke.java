package ivf.forge.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.world.WorldSnapshot;
import ivf.render.model.ObjModel;
import ivf.render.scene.RenderAssembly;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent.Render.Post;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.lwjgl.opengl.GL11C;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class ClientRenderSmoke {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.clientSmoke")
      && !Boolean.getBoolean("ivf.acousticsDemo")
      && !Boolean.getBoolean("ivf.welderSmoke")
      && !Boolean.getBoolean("ivf.predictionSweep")
      && !Boolean.getBoolean("ivf.shaderSmoke")
      && !Boolean.getBoolean("ivf.qolSmoke")
      && !Boolean.getBoolean("ivf.impactEffectsSmoke")
      && !Boolean.getBoolean("ivf.riderSmoke")
      && !Boolean.getBoolean("ivf.paintSmoke")
      && !Boolean.getBoolean("ivf.roofRideSmoke")
      && !Boolean.getBoolean("ivf.bikePoseSmoke")
      && !Boolean.getBoolean("ivf.driverPoseSmoke")
      && !Boolean.getBoolean("ivf.trackedSmoke")
      && !Boolean.getBoolean("ivf.inspectionSmoke")
      && !Boolean.getBoolean("ivf.playerContactSmoke")
      && !Boolean.getBoolean("ivf.dashboardSmoke")
      && !Boolean.getBoolean("ivf.humveeSmoke")
      && !Boolean.getBoolean("ivf.fleetSmoke")
      && !Boolean.getBoolean("ivf.interactionSmoke")
      && !Boolean.getBoolean("ivf.armamentSmoke")
      && !Boolean.getBoolean("ivf.audioSmoke")
      && !Boolean.getBoolean("ivf.audioVideo")
      && !Boolean.getBoolean("ivf.fpsBenchmark")
      && !Boolean.getBoolean("ivf.clashBenchmark")
      && !Boolean.getBoolean("ivf.wheelOffBenchmark")
      && !Boolean.getBoolean("ivf.damageBenchmark")
      && !Boolean.getBoolean("ivf.heliHudSmoke")
      && !Boolean.getBoolean("ivf.seatSmoke")
      && !Boolean.getBoolean("ivf.aimSmoke")
      && !Boolean.getBoolean("ivf.launcherSmoke");
   private static int ticks;
   private static int frames;
   private static boolean opened;
   private static boolean finished;
   private static long initialUploads;
   private static long initialGeneration;
   private static CompletableFuture<Void> reload;
   private static ShaderInstance originalShader;

   private ClientRenderSmoke() {
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent event) {
      if (ENABLED && !finished && event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         ticks++;
         if (!opened && mc.getOverlay() == null && IvfClientEvents.shader() != null) {
            while (GL11C.glGetError() != 0) {
            }

            mc.setScreen(new OcpPreviewScreen());
            opened = true;
         }

         if (ticks > 600) {
            finish("FAIL: client preview did not complete in 600 ticks", mc);
         }
      }
   }

   @SubscribeEvent
   public static void rendered(Post event) {
      if (ENABLED && !finished && event.getScreen() instanceof OcpPreviewScreen screen) {
         try {
            if (reload != null) {
               if (!reload.isDone()) {
                  return;
               }

               reload.join();
            }

            frames++;
            ForgeModelResources resources = ForgeModelResources.get();
            if (GL11C.glGetError() != 0) {
               throw new IllegalStateException("GL error in Forge preview");
            }

            if (frames == 3) {
               initialUploads = resources.uploads();
               initialGeneration = resources.generation();
               originalShader = IvfClientEvents.shader();
               if (initialUploads == 0L) {
                  throw new IllegalStateException("No GPU model buffers were created");
               }

               screen.mouseDragged(100.0, 100.0, 0, 40.0, 10.0);
            }

            if (frames == 8 && resources.uploads() != initialUploads) {
               throw new IllegalStateException("Rotation re-uploaded immutable geometry");
            }

            if (frames == 10) {
               reload = Minecraft.getInstance().reloadResourcePacks();
            }

            if (frames == 15) {
               if (resources.generation() != initialGeneration + 1L || resources.uploads() != initialUploads * 2L) {
                  throw new IllegalStateException("Reload did not replace exactly the shared buffers");
               }

               if (IvfClientEvents.shader() == originalShader) {
                  throw new IllegalStateException("Minecraft resource reload did not replace the shader");
               }

               Path output = Path.of(System.getProperty("ivf.clientSmokeReport"));
               Files.createDirectories(output);
               event.getGuiGraphics().flush();
               int visiblePaint = 0;
               NativeImage screenshot = Screenshot.takeScreenshot(Minecraft.getInstance().getMainRenderTarget());

               try {
                  for (int y = 0; y < screenshot.getHeight(); y++) {
                     for (int x = 0; x < screenshot.getWidth(); x++) {
                        int pixel = screenshot.getPixelRGBA(x, y);
                        int r = pixel & 0xFF;
                        int g = pixel >>> 8 & 0xFF;
                        int b = pixel >>> 16 & 0xFF;
                        if (r > 60 && r > g * 1.5 && r > b * 1.5) {
                           visiblePaint++;
                        }
                     }
                  }

                  screenshot.writeToFile(output.resolve("forge-preview.png"));
                  if (visiblePaint < 300) {
                     throw new IllegalStateException("Model produced too few visible paint pixels: " + visiblePaint);
                  }
               } catch (Throwable var19) {
                  if (screenshot != null) {
                     try {
                        screenshot.close();
                     } catch (Throwable var17) {
                        var19.addSuppressed(var17);
                     }
                  }

                  throw var19;
               }

               if (screenshot != null) {
                  screenshot.close();
               }

               verifyGuiDepth(output);

               for (boolean transparent : new boolean[]{false, true}) {
                  RenderAssembly.Material material = new RenderAssembly.Material(
                     "ivf:textures/ocp/fordmustang69_red.png", transparent ? RenderAssembly.Pass.TRANSLUCENT : RenderAssembly.Pass.OPAQUE, false, false
                  );
                  RenderType type = IvfRenderTypes.forMaterial(material);
                  ShaderInstance shader = IvfClientEvents.shader(transparent);
                  type.setupRenderState();

                  try {
                     shader.apply();
                     if (GL11C.glIsEnabled(3042) != transparent) {
                        throw new IllegalStateException("Shader blend mode overrides render pass");
                     }
                  } finally {
                     shader.clear();
                     type.clearRenderState();
                  }
               }

               finish(
                  "PASS: actual Forge shader registration, OBJ/PNG resources, preview drawing, GUI near/far faces, rotation without uploads, full Minecraft resource-pack reload/re-upload and shader blend states. frames="
                     + frames
                     + " meshes="
                     + initialUploads
                     + " visiblePaint="
                     + visiblePaint,
                  Minecraft.getInstance()
               );
            }
         } catch (Exception var20) {
            finish("FAIL: " + var20, Minecraft.getInstance());
         }
      }
   }

   private static void verifyGuiDepth(Path output) throws IOException {
      Minecraft mc = Minecraft.getInstance();
      ArrayList<ObjModel.Mesh> meshes = new ArrayList<>();

      for (int i = 0; i < 2; i++) {
         double z = i == 0 ? 0.25 : -0.25;
         List<ObjModel.Vertex> vertices = List.of(
            new ObjModel.Vertex(new Vec3(-0.5, -0.5, z), Vec3.Z, 0.5, 0.5),
            new ObjModel.Vertex(new Vec3(0.5, -0.5, z), Vec3.Z, 0.5, 0.5),
            new ObjModel.Vertex(new Vec3(0.0, 0.5, z), Vec3.Z, 0.5, 0.5)
         );
         meshes.add(new ObjModel.Mesh(i, "depth-plane-" + i, "", vertices, ObjModel.boundsOf(vertices.stream().map(ObjModel.Vertex::position).toList())));
      }

      ObjModel model = new ObjModel(meshes, List.of());
      UUID id = UUID.randomUUID();
      BodyHandle body = new BodyHandle(id, "probe", 1L);
      ArrayList<RenderAssembly.Binding> bindings = new ArrayList<>();

      for (int i = 0; i < 2; i++) {
         bindings.add(
            new RenderAssembly.Binding(
               model,
               i,
               body,
               Vec3.ZERO,
               Quat.IDENTITY,
               1.0,
               new RenderAssembly.Material("minecraft:textures/block/" + (i == 0 ? "red" : "blue") + "_wool.png", RenderAssembly.Pass.OPAQUE, true, true)
            )
         );
      }

      BodyState state = new BodyState(Vec3.ZERO, Quat.IDENTITY, Vec3.ZERO, Vec3.ZERO, Vec3.ZERO, false);
      RenderAssembly.Frame frame = new RenderAssembly.Frame(new WorldSnapshot(id, 0L, 0L, 0.0, Map.of("probe", state)), Set.of(body));
      RenderSystem.enableDepthTest();

      try {
         ForgeModelDraw.draw(
            new RenderAssembly(bindings).draws(frame, new Vec3(0.0, 0.0, 1000.0)),
            OcpPreviewScreen.guiPose(40.0, 75.0, 10.0),
            Vec3.ZERO,
            RenderSystem.getProjectionMatrix(),
            15728880,
            true
         );
      } finally {
         RenderSystem.disableDepthTest();
      }

      NativeImage screenshot = Screenshot.takeScreenshot(mc.getMainRenderTarget());

      try {
         screenshot.writeToFile(output.resolve("gui-depth-probe.png"));
         int pixel = screenshot.getPixelRGBA(40 * screenshot.getWidth() / mc.getWindow().getGuiScaledWidth(), 75 * screenshot.getHeight() / mc.getWindow().getGuiScaledHeight());
         int r = pixel & 0xFF;
         int g = pixel >>> 8 & 0xFF;
         int b = pixel >>> 16 & 0xFF;
         if (r < 50 || r < g * 1.4 || r < b * 1.4) {
            throw new IllegalStateException("GUI rendered the far face instead of the red near face: " + r + "," + g + "," + b);
         }
      } catch (Throwable var19) {
         if (screenshot != null) {
            try {
               screenshot.close();
            } catch (Throwable var17) {
               var19.addSuppressed(var17);
            }
         }

         throw var19;
      }

      if (screenshot != null) {
         screenshot.close();
      }
   }

   private static void finish(String result, Minecraft mc) {
      finished = true;

      try {
         Path output = Path.of(System.getProperty("ivf.clientSmokeReport"));
         Files.createDirectories(output);
         Files.writeString(output.resolve("result.txt"), result + "\n");
      } catch (IOException var3) {
         throw new UncheckedIOException(var3);
      }

      System.out.println("IVF CLIENT SMOKE " + result);
      mc.stop();
   }
}
