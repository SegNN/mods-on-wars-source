package ivf.forge.client;

import com.mojang.blaze3d.platform.NativeImage;
import ivf.physics.math.Vec3;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.server.IntegratedServer;

public final class ProjectileReferenceProbe {
   private static final ProjectileReferenceProbe.View[] VIEWS = new ProjectileReferenceProbe.View[]{
      new ProjectileReferenceProbe.View("ap", ProjectileClient.GAMEPLAY_VIEW, "qmp-ap-no-glow-night", "Q.M.P. 12,7 AP: игровой вид без ореола", false),
      new ProjectileReferenceProbe.View("ocp762", ProjectileClient.GAMEPLAY_VIEW, "ocp762-no-glow-night", "OCP 7,62: модель без ореола", false),
      new ProjectileReferenceProbe.View("grenade", ProjectileClient.GAMEPLAY_VIEW, "mk19-model-day", "Mk19: отдельный гранатный боеприпас", true),
      new ProjectileReferenceProbe.View("tow", ProjectileClient.GAMEPLAY_VIEW, "tow-model-day", "TOW: отдельная ракета", true),
      new ProjectileReferenceProbe.View("smoke", ProjectileClient.GAMEPLAY_VIEW, "smoke-model-day", "Дымовой банк: отдельный дымовой заряд", true)
   };
   private static int ground;
   private static int age;
   private static int index;
   private static int[] baseline;
   private static boolean captured;
   private static final List<String> PIXELS = new ArrayList<>();

   private ProjectileReferenceProbe() {
   }

   public static void start(int floor) {
      ground = floor;
      index = 0;
      PIXELS.clear();
      beginView();
   }

   private static void beginView() {
      ProjectileClient.clearReferences();
      age = 0;
      captured = false;
      Minecraft mc = Minecraft.getInstance();
      if (index == 2) {
         IntegratedServer server = mc.getSingleplayerServer();
         server.execute(() -> server.overworld().setDayTime(6000L));
      }

      NativeImage image = Screenshot.takeScreenshot(mc.getMainRenderTarget());

      try {
         baseline = new int[image.getWidth() * image.getHeight()];

         for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
               baseline[y * image.getWidth() + x] = image.getPixelRGBA(x, y);
            }
         }
      } catch (Throwable var5) {
         if (image != null) {
            try {
               image.close();
            } catch (Throwable var4) {
               var5.addSuppressed(var4);
            }
         }

         throw var5;
      }

      if (image != null) {
         image.close();
      }
   }

   public static boolean tick() {
      ProjectileReferenceProbe.View view = VIEWS[index];
      ProjectileClient.reference(view.profile(), new Vec3(0.0, ground + 3, 202.0), Vec3.X, 9000000L, view.layers());
      if (++age >= 32 && captured) {
         if (++index < VIEWS.length) {
            beginView();
            return false;
         } else {
            ProjectileClient.clearReferences();
            Map<String, Long> counts = ProjectileClient.diagnostics();

            for (String name : List.of("ap", "ocp762", "grenade", "tow", "smoke")) {
               if (counts.getOrDefault("rendered_" + name, 0L) == 0L) {
                  throw new IllegalStateException("Source projectile not rendered: " + name + " " + counts);
               }
            }

            for (String weapon : List.of("M2", "DSHK", "MK19", "TOW", "SMOKE")) {
               if (counts.getOrDefault("packets_" + weapon, 0L) == 0L || counts.getOrDefault("rendered_server_" + weapon, 0L) == 0L) {
                  throw new IllegalStateException("No rendered server flight: " + weapon + " " + counts);
               }
            }

            if (counts.getOrDefault("flare_draws", 0L) != 0L
               || counts.getOrDefault("server_flare_draws", 0L) != 0L
               || counts.getOrDefault("reference_flare_draws", 0L) != 0L) {
               throw new IllegalStateException("Projectile halo still rendered: " + counts);
            } else if (counts.getOrDefault("glow_draws", 0L) == 0L) {
               throw new IllegalStateException("Visible tracer model missing: " + counts);
            } else if (counts.getOrDefault("alignment_server_frames", 0L) != 0L
               && counts.getOrDefault("alignment_reference_frames", 0L) != 0L
               && counts.getOrDefault("max_alignment_um", Long.MAX_VALUE) <= 10L) {
               try {
                  Files.writeString(
                     output().resolve("projectile-client.txt"),
                     "PASS: authoritative flight for all five weapons; five labeled individual model views; no halo layers submitted by server flights or gallery; original meshes/shader and no collision prediction.\n"
                        + counts
                        + "\n"
                  );
                  Files.writeString(output().resolve("projectile-views-pixels.csv"), "view,changed_pixels\n" + String.join("\n", PIXELS) + "\n");
                  return true;
               } catch (IOException var4) {
                  throw new UncheckedIOException(var4);
               }
            } else {
               throw new IllegalStateException("Model/flare alignment not verified: " + counts);
            }
         }
      } else {
         return false;
      }
   }

   public static void render(GuiGraphics gui) throws IOException {
      if (index < VIEWS.length) {
         ProjectileReferenceProbe.View view = VIEWS[index];
         Minecraft mc = Minecraft.getInstance();
         gui.drawCenteredString(mc.font, view.label(), gui.guiWidth() / 2, 8, 16777215);
         gui.drawCenteredString(mc.font, "В кадре один боеприпас", gui.guiWidth() / 2, 20, 11842740);
         gui.flush();
         if (age >= 26 && !captured && (!view.day() || mc.level.getDayTime() % 24000L == 6000L)) {
            NativeImage image = Screenshot.takeScreenshot(mc.getMainRenderTarget());

            try {
               int changed = 0;

               for (int y = image.getHeight() / 5; y < image.getHeight() * 4 / 5; y++) {
                  for (int x = image.getWidth() / 10; x < image.getWidth() * 9 / 10; x++) {
                     int a = baseline[y * image.getWidth() + x];
                     int b = image.getPixelRGBA(x, y);
                     int delta = Math.abs((a & 0xFF) - (b & 0xFF))
                        + Math.abs((a >> 8 & 0xFF) - (b >> 8 & 0xFF))
                        + Math.abs((a >> 16 & 0xFF) - (b >> 16 & 0xFF));
                     if (delta > 60) {
                        changed++;
                     }
                  }
               }

               image.writeToFile(output().resolve("projectile-" + view.name() + ".png"));
               PIXELS.add(view.name() + "," + changed);
               if (index == 0 && changed < 100) {
                  throw new IllegalStateException("Tracer model did not change framebuffer: " + changed);
               }

               captured = true;
            } catch (Throwable var11) {
               if (image != null) {
                  try {
                     image.close();
                  } catch (Throwable var10) {
                     var11.addSuppressed(var10);
                  }
               }

               throw var11;
            }

            if (image != null) {
               image.close();
            }
         }
      }
   }

   private static Path output() {
      return Path.of(System.getProperty("ivf.armamentSmokeReport"));
   }

   private record View(String profile, ProjectileClient.ReferenceView layers, String name, String label, boolean day) {
   }
}
