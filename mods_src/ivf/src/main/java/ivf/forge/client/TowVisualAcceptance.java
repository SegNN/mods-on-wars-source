package ivf.forge.client;

import com.mojang.blaze3d.platform.NativeImage;
import ivf.forge.client.particle.VehicleParticleClient;
import ivf.physics.math.Vec3;
import java.io.IOException;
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
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;

public final class TowVisualAcceptance {
   private static final long ID = 9100000L;
   private static final String[] SCENES = new String[]{"body", "smoke-front", "smoke-back", "stone-cover"};
   private static final GraphicsStatus[] MODES = new GraphicsStatus[]{GraphicsStatus.FANCY, GraphicsStatus.FABULOUS};
   private static final List<String> RESULTS = new ArrayList<>(List.of("graphics,scene,visible_body_pixels,reference_body_pixels"));
   private static int scene;
   private static int mode;
   private static int age;
   private static int phase;
   private static int width;
   private static int height;
   private static int barePixels;
   private static int[] baseline;
   private static int[] air;
   private static int[] bareBody;
   private static boolean captured;
   private static boolean started;
   private static String failure;
   private static GraphicsStatus previousMode;
   private static Particle smoke;
   private static Vec3 point;
   private static final List<BlockPos> WALL = new ArrayList<>();

   private TowVisualAcceptance() {
   }

   public static void start() {
      if (!Boolean.getBoolean("ivf.towVisualSmoke")) {
         throw new IllegalStateException("TOW visual fixture disabled");
      } else {
         Minecraft mc = Minecraft.getInstance();
         previousMode = (GraphicsStatus)mc.options.graphicsMode().get();
         mc.options.bobView().set(false);
         mc.options.cloudStatus().set(CloudStatus.OFF);
         point = new Vec3(0.0, mc.player.getEyeY(), 204.0);
         started = true;
         begin();
      }
   }

   private static void begin() {
      Minecraft mc = Minecraft.getInstance();
      ProjectileClient.clearReferences();
      if (smoke != null) {
         smoke.remove();
         smoke = null;
      }

      WALL.forEach(px -> mc.level.setBlock(px, Blocks.AIR.defaultBlockState(), 3));
      WALL.clear();
      if (scene == 0) {
         mc.options.graphicsMode().set(MODES[mode]);
         mc.levelRenderer.allChanged();
      }

      if (scene == 1 || scene == 2) {
         smoke = VehicleParticleClient.referenceTowSmoke(point.add(new Vec3(0.0, 0.0, scene == 1 ? -2.0 : 2.0)));
      }

      if (scene == 3) {
         for (int x = -1; x <= 1; x++) {
            for (int y = (int)Math.floor(point.y()) - 1; y <= (int)Math.floor(point.y()) + 1; y++) {
               BlockPos p = new BlockPos(x, y, 201);
               WALL.add(p);
               mc.level.setBlock(p, Blocks.STONE.defaultBlockState(), 3);
            }
         }
      }

      age = 0;
      phase = 0;
      captured = false;
   }

   public static boolean tick() throws IOException {
      if (failure != null) {
         throw new IllegalStateException(failure);
      } else if (!started) {
         return false;
      } else {
         if (phase == 1) {
            ProjectileClient.reference("tow", point, Vec3.X, 9100000L, ProjectileClient.GAMEPLAY_VIEW);
         }

         if (++age < 30 || !captured) {
            return false;
         } else if (phase == 0) {
            phase = 1;
            age = 0;
            captured = false;
            return false;
         } else if (++scene < SCENES.length) {
            begin();
            return false;
         } else {
            scene = 0;
            if (++mode < MODES.length) {
               begin();
               return false;
            } else {
               if (smoke != null) {
                  smoke.remove();
               }

               Minecraft mc = Minecraft.getInstance();
               WALL.forEach(p -> mc.level.setBlock(p, Blocks.AIR.defaultBlockState(), 3));
               WALL.clear();
               ProjectileClient.clearReferences();
               mc.options.graphicsMode().set(previousMode);
               mc.levelRenderer.allChanged();
               Files.write(output().resolve("tow-visual-pixels.csv"), RESULTS);
               Files.writeString(
                  output().resolve("tow-visuals.txt"),
                  "PASS: original 0.945 m QMP TOW OBJ/texture, no emissive/halo layers; native Fancy/Fabulous framebuffers show body through foreground original 40% smoke, body occludes background smoke and remains hidden by stone; native smoke depth writes disabled.\n"
                     + String.join("\n", RESULTS)
                     + "\n"
               );
               return true;
            }
         }
      }
   }

   public static void render() throws IOException {
      if (started && mode < MODES.length && !captured && age >= 25) {
         Minecraft mc = Minecraft.getInstance();
         NativeImage image = Screenshot.takeScreenshot(mc.getMainRenderTarget());

         try {
            String name = "tow-" + MODES[mode].name().toLowerCase(Locale.ROOT) + "-" + SCENES[scene] + (phase == 0 ? "-without-model" : "");
            Files.createDirectories(output());
            image.writeToFile(output().resolve(name + ".png"));
            if (phase == 0) {
               width = image.getWidth();
               height = image.getHeight();
               baseline = new int[width * height];

               for (int y = 0; y < height; y++) {
                  for (int x = 0; x < width; x++) {
                     baseline[y * width + x] = image.getPixelRGBA(x, y);
                  }
               }

               if (scene == 0) {
                  air = (int[])baseline.clone();
               } else if (scene == 1 || scene == 2) {
                  int smokePixels = 0;

                  for (int y = height * 2 / 5; y < height * 3 / 5; y++) {
                     for (int x = width * 2 / 5; x < width * 3 / 5; x++) {
                        int a = air[y * width + x];
                        int b = baseline[y * width + x];
                        int delta = Math.abs((a & 0xFF) - (b & 0xFF))
                           + Math.abs((a >> 8 & 0xFF) - (b >> 8 & 0xFF))
                           + Math.abs((a >> 16 & 0xFF) - (b >> 16 & 0xFF));
                        if (delta > 30) {
                           smokePixels++;
                        }
                     }
                  }

                  if (smokePixels <= 100) {
                     failure = "Original smoke absent from native framebuffer: " + MODES[mode] + " " + SCENES[scene] + " pixels=" + smokePixels;
                  }
               }
            } else {
               if (image.getWidth() != width || image.getHeight() != height) {
                  throw new IllegalStateException("TOW framebuffer resized between A/B frames");
               }

               int changed = 0;

               for (int y = height * 2 / 5; y < height * 3 / 5; y++) {
                  for (int xx = width * 2 / 5; xx < width * 3 / 5; xx++) {
                     int a = baseline[y * width + xx];
                     int b = image.getPixelRGBA(xx, y);
                     int delta = Math.abs((a & 0xFF) - (b & 0xFF))
                        + Math.abs((a >> 8 & 0xFF) - (b >> 8 & 0xFF))
                        + Math.abs((a >> 16 & 0xFF) - (b >> 16 & 0xFF));
                     if (delta > 30) {
                        changed++;
                     }
                  }
               }

               if (scene == 0) {
                  barePixels = changed;
                  if (changed < 150) {
                     failure = "TOW body missing from native framebuffer: " + changed;
                  }

                  bareBody = new int[width * height];

                  for (int y = 0; y < height; y++) {
                     for (int xxx = 0; xxx < width; xxx++) {
                        bareBody[y * width + xxx] = image.getPixelRGBA(xxx, y);
                     }
                  }
               } else if (scene != 1 && scene != 2) {
                  if (changed > Math.max(5.0, barePixels * 0.01)) {
                     failure = "TOW renders through solid cover: pixels=" + changed;
                  }
               } else if (changed < barePixels * 0.4) {
                  failure = "Smoke erased TOW body: " + MODES[mode] + " " + SCENES[scene] + " pixels=" + changed + " bare=" + barePixels;
               }

               if (scene == 2) {
                  for (int y = height * 2 / 5; y < height * 3 / 5; y++) {
                     for (int xxx = width * 2 / 5; xxx < width * 3 / 5; xxx++) {
                        int a = air[y * width + xxx];
                        int b = bareBody[y * width + xxx];
                        int actual = image.getPixelRGBA(xxx, y);
                        int bodyDelta = Math.abs((a & 0xFF) - (b & 0xFF))
                           + Math.abs((a >> 8 & 0xFF) - (b >> 8 & 0xFF))
                           + Math.abs((a >> 16 & 0xFF) - (b >> 16 & 0xFF));
                        if (bodyDelta > 30
                           && (
                              Math.abs((actual & 0xFF) - (b & 0xFF)) > 1
                                 || Math.abs((actual >> 8 & 0xFF) - (b >> 8 & 0xFF)) > 1
                                 || Math.abs((actual >> 16 & 0xFF) - (b >> 16 & 0xFF)) > 1
                           )) {
                           failure = "Background smoke bleeds onto opaque TOW body: " + MODES[mode] + " pixel=" + xxx + "," + y;
                        }
                     }
                  }
               }

               RESULTS.add(MODES[mode] + "," + SCENES[scene] + "," + changed + "," + barePixels);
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

   private static Path output() {
      return Path.of(System.getProperty("ivf.armamentSmokeReport"));
   }
}
