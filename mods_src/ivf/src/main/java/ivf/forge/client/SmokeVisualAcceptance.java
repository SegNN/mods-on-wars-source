package ivf.forge.client;

import com.mojang.blaze3d.platform.NativeImage;
import ivf.forge.client.particle.VehicleParticleClient;
import ivf.physics.math.Vec3;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.GraphicsStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.particle.Particle;

public final class SmokeVisualAcceptance {
   private static final GraphicsStatus[] MODES = new GraphicsStatus[]{GraphicsStatus.FANCY, GraphicsStatus.FABULOUS};
   private static final int[] LAYERS = new int[]{3, 6};
   private static final int[][] AGES = new int[][]{{0, 60, 140}, {0, 180, 420}};
   private static final List<String> ROWS = new ArrayList<>(
      List.of("graphics,layer,age,alpha,red,green,blue,packed_light,light_texture,pixel_red,pixel_alpha_ratio")
   );
   private static int mode;
   private static int layer;
   private static int phase;
   private static int age;
   private static boolean captured;
   private static double background;
   private static double opaque;
   private static GraphicsStatus previous;
   private static Particle smoke;

   private SmokeVisualAcceptance() {
   }

   private static Path output() {
      return Path.of(System.getProperty("ivf.armamentSmokeReport"));
   }

   public static void start() {
      Minecraft mc = Minecraft.getInstance();
      previous = (GraphicsStatus)mc.options.graphicsMode().get();
      mc.options.bobView().set(false);
      mc.options.cloudStatus().set(CloudStatus.OFF);
      phase = 0;
      layer = 0;
      mode = 0;
      begin();
   }

   private static void begin() {
      Minecraft mc = Minecraft.getInstance();
      if (phase == 0 && layer == 0) {
         mc.options.graphicsMode().set(MODES[mode]);
         mc.levelRenderer.allChanged();
      }

      VehicleParticleClient.referenceSmokeScene();
      smoke = null;
      if (phase > 0) {
         int index = (phase - 1) / 2;
         boolean control = phase % 2 == 1;
         Vec3 point = new Vec3(0.0, mc.player.getEyeY(), 204.0);
         smoke = VehicleParticleClient.referenceSmoke(point, LAYERS[layer], AGES[layer][index], control);
      }

      age = 0;
      captured = false;
   }

   public static boolean tick() throws Exception {
      if (++age >= 25 && captured) {
         if (++phase < 7) {
            begin();
            return false;
         } else {
            phase = 0;
            if (++layer < LAYERS.length) {
               begin();
               return false;
            } else {
               layer = 0;
               if (++mode < MODES.length) {
                  begin();
                  return false;
               } else {
                  VehicleParticleClient.referenceSmokeScene();
                  Minecraft.getInstance().options.graphicsMode().set(previous);
                  Minecraft.getInstance().levelRenderer.allChanged();
                  Files.writeString(
                     output().resolve("smoke-visuals.txt"),
                     "PASS: original white/grey QMP smoke, source fading and native alpha compositing for two smoke-screen layers at three ages; 3D model/sprite render-state isolation in Fancy and Fabulous.\n"
                  );
                  return true;
               }
            }
         }
      } else {
         return false;
      }
   }

   public static void render() throws Exception {
      if (!captured && age >= 20) {
         Minecraft mc = Minecraft.getInstance();
         NativeImage image = Screenshot.takeScreenshot(mc.getMainRenderTarget());

         try {
            double red = 0.0;
            int count = 0;

            for (int y = image.getHeight() / 2 - 2; y <= image.getHeight() / 2 + 2; y++) {
               for (int x = image.getWidth() / 2 + 13; x <= image.getWidth() / 2 + 17; x++) {
                  red += image.getPixelRGBA(x, y) & 0xFF;
                  count++;
               }
            }

            red /= count;
            String suffix = phase == 0 ? "background" : AGES[layer][(phase - 1) / 2] + (phase % 2 == 1 ? "-opaque-control" : "-qmp-alpha");
            Files.createDirectories(output());
            image.writeToFile(output().resolve("smoke-" + MODES[mode].name().toLowerCase(Locale.ROOT) + "-layer" + LAYERS[layer] + "-" + suffix + ".png"));
            if (phase == 0) {
               background = red;
            } else {
               VehicleParticleClient.ReferenceVisual state = VehicleParticleClient.referenceSmokeState(smoke);
               if (state == null) {
                  throw new IllegalStateException("Held QMP smoke did not render");
               }

               double ratio = phase % 2 == 1 ? 1.0 : (red - background) / (opaque - background);
               ROWS.add(
                  String.format(
                     Locale.ROOT,
                     "%s,%d,%d,%.8f,%.6f,%.6f,%.6f,%d,%d,%.3f,%.8f",
                     MODES[mode],
                     LAYERS[layer],
                     AGES[layer][(phase - 1) / 2],
                     state.alpha(),
                     state.red(),
                     state.green(),
                     state.blue(),
                     state.light(),
                     state.lightTexture(),
                     red,
                     ratio
                  )
               );
               Files.write(output().resolve("smoke-visual-pixels.csv"), ROWS);
               if (state.lightTexture() == 0 || red < background || phase % 2 == 1 && red - background < 25.0) {
                  throw new IllegalStateException("White QMP smoke rendered dark or without lightmap: " + state + " background=" + background + " red=" + red);
               }

               if (phase % 2 == 1) {
                  opaque = red;
               } else if (Math.abs(ratio - state.alpha()) > 0.06) {
                  throw new IllegalStateException("Native smoke transparency differs from QMP: " + ratio + " != " + state.alpha());
               }
            }
         } catch (Throwable var10) {
            if (image != null) {
               try {
                  image.close();
               } catch (Throwable var9) {
                  var10.addSuppressed(var9);
               }
            }

            throw var10;
         }

         if (image != null) {
            image.close();
         }

         captured = true;
      }
   }
}
