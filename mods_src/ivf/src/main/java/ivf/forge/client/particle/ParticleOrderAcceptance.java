package ivf.forge.client.particle;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.NativeImage;
import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.particle.Particle;

final class ParticleOrderAcceptance {
   private static int[] empty;
   private static int[] reference;
   private static int[] mask;
   private static Particle behind;

   private ParticleOrderAcceptance() {
   }

   static JsonObject model(double alpha) {
      JsonObject d = new JsonObject();
      d.addProperty("model", "mtsofficialpack:objmodels/bullets/3dscrap/metalscrap1.obj");
      d.addProperty("texture", "mtsofficialpack:textures/bullets/3dscrap/metalscrap1.png");
      d.addProperty("scale", 4);
      d.addProperty("transparency", alpha);
      d.addProperty("renderingOrientation", "fixed");
      return d;
   }

   private static JsonObject sprite(String color, double alpha, double scale) {
      JsonObject d = new JsonObject();
      d.addProperty("type", "generic");
      d.addProperty("texture", "mts:textures/particles/big_smoke_4.png");
      d.addProperty("scale", scale);
      d.addProperty("transparency", alpha);
      d.addProperty("color", color);
      return d;
   }

   private static Particle emit(Minecraft mc, JsonObject d, double z) {
      return ShaderCompatibilitySmoke.fixture(mc, d, new Vec3(55.0, ShaderCompatibilitySmoke.floor() + 1.5, z));
   }

   private static void reset(Minecraft mc) {
      ShaderCompatibilitySmoke.clear(mc);
      SourceParticleOrder.legacy = false;
   }

   private static int[] pixels(Minecraft mc) {
      NativeImage image = Screenshot.takeScreenshot(mc.getMainRenderTarget());

      int[] var7;
      try {
         int[] p = new int[image.getWidth() * image.getHeight()];

         for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
               p[y * image.getWidth() + x] = image.getPixelRGBA(x, y);
            }
         }

         var7 = p;
      } catch (Throwable var6) {
         if (image != null) {
            try {
               image.close();
            } catch (Throwable var5) {
               var6.addSuppressed(var5);
            }
         }

         throw var6;
      }

      if (image != null) {
         image.close();
      }

      return var7;
   }

   private static int delta(int a, int b) {
      int d = 0;

      for (int s = 0; s < 24; s += 8) {
         d = Math.max(d, Math.abs((a >>> s & 0xFF) - (b >>> s & 0xFF)));
      }

      return d;
   }

   private static int brightness(int a) {
      return Math.max(a & 0xFF, Math.max(a >>> 8 & 0xFF, a >>> 16 & 0xFF));
   }

   private static void remember(Minecraft mc, String name) {
      reference = pixels(mc);
      ShaderCompatibilitySmoke.capture(name, mc);
   }

   private static double compare(Minecraft mc, String name, boolean foreground, boolean negative) {
      int[] now = pixels(mc);
      long sum = 0L;
      int peak = 0;
      int count = 0;
      if (foreground) {
         for (int at : mask) {
            int d = delta(reference[at], now[at]);
            sum += d;
            peak = Math.max(peak, d);
            count++;
         }
      } else {
         for (int y = 330; y < 420; y++) {
            for (int x = 570; x < 710; x++) {
               int d = delta(reference[y * 1280 + x], now[y * 1280 + x]);
               sum += d;
               peak = Math.max(peak, d);
               count++;
            }
         }
      }

      double mean = (double)sum / count;
      String line = String.format(
         Locale.ROOT, "%s sorting %s: %d samples, mean RGB delta=%.4f, peak=%d", ShaderCompatibilitySmoke.pack(), name, count, mean, peak
      );
      ShaderCompatibilitySmoke.note(line);
      ShaderCompatibilitySmoke.capture(name, mc);
      double limit = ShaderCompatibilitySmoke.pack().equals("vanilla") ? 2.0 : 10.0;
      if (negative ? !(mean < 20.0) : !(mean > limit)) {
         return mean;
      } else {
         throw new IllegalStateException(line);
      }
   }

   private static void foregroundMask(Minecraft mc) {
      reference = pixels(mc);
      ArrayList<Integer> selected = new ArrayList<>();

      for (int y = 270; y < 440; y++) {
         for (int x = 520; x < 780; x++) {
            boolean inside = true;

            for (int dy = -2; dy <= 2 && inside; dy++) {
               for (int dx = -2; dx <= 2; dx++) {
                  int at = (y + dy) * 1280 + x + dx;
                  if (delta(empty[at], reference[at]) < 35 || brightness(reference[at]) > 128) {
                     inside = false;
                     break;
                  }
               }
            }

            if (inside) {
               selected.add(y * 1280 + x);
            }
         }
      }

      mask = selected.stream().mapToInt(Integer::intValue).toArray();
      if (mask.length < 400) {
         throw new IllegalStateException("Foreground model missing: " + mask.length + " mask pixels");
      } else {
         ShaderCompatibilitySmoke.note(ShaderCompatibilitySmoke.pack() + " foreground model mask=" + mask.length);
         ShaderCompatibilitySmoke.capture("sorting-model-front-alone", mc);
      }
   }

   private static void twoSprites(Minecraft mc, boolean reverse) {
      reset(mc);
      if (reverse) {
         emit(mc, sprite("3388FF", 0.65, 8.0), 5.0);
         emit(mc, sprite("FF6633", 0.65, 6.0), 1.0);
      } else {
         emit(mc, sprite("FF6633", 0.65, 6.0), 1.0);
         emit(mc, sprite("3388FF", 0.65, 8.0), 5.0);
      }

      ShaderCompatibilitySmoke.pause(35);
   }

   private static void mixed(Minecraft mc, boolean reverse) {
      reset(mc);
      JsonObject near = model(0.55);
      near.addProperty("color", "FF5533");
      JsonObject far = model(0.55);
      far.addProperty("color", "33FF55");
      if (reverse) {
         emit(mc, far, 8.0);
         emit(mc, sprite("3388FF", 0.55, 8.0), 5.0);
         emit(mc, near, 2.0);
      } else {
         emit(mc, near, 2.0);
         emit(mc, sprite("3388FF", 0.55, 8.0), 5.0);
         emit(mc, far, 8.0);
      }

      ShaderCompatibilitySmoke.pause(35);
   }

   static void add(List<Consumer<Minecraft>> script) {
      script.add(mc -> {
         reset(mc);
         ShaderCompatibilitySmoke.view(new Vec3(55.0, 2.0, -5.0), new Vec3(55.0, 0.2, 9.0));
      });
      script.add(mc -> {
         empty = pixels(mc);
         twoSprites(mc, false);
      });
      script.add(mc -> {
         remember(mc, "sorting-sprites-near-first");
         int visible = 0;

         for (int y = 350; y < 420; y++) {
            for (int x = 570; x < 710; x++) {
               if (delta(empty[y * 1280 + x], reference[y * 1280 + x]) > 30) {
                  visible++;
               }
            }
         }

         if (visible < 1000) {
            throw new IllegalStateException("Sorted sprites missing: " + visible);
         }
      });
      script.add(mc -> twoSprites(mc, true));
      script.add(mc -> compare(mc, "sorting-sprites-far-first", false, false));
      script.add(mc -> {
         reset(mc);
         ShaderCompatibilitySmoke.fixture(mc, model(1.0), new Vec3(55.0, ShaderCompatibilitySmoke.floor() + 1, 2.0));
         ShaderCompatibilitySmoke.pause(35);
      });
      script.add(mc -> foregroundMask(mc));
      script.add(mc -> {
         if (ShaderCompatibilitySmoke.pack().equals("vanilla")) {
            reset(mc);
            SourceParticleOrder.legacy = true;
            ShaderCompatibilitySmoke.fixture(mc, model(1.0), new Vec3(55.0, ShaderCompatibilitySmoke.floor() + 1, 2.0));
            emit(mc, sprite("CCCCCC", 1.0, 12.0), 8.0);
            ShaderCompatibilitySmoke.pause(35);
         }
      });
      script.add(mc -> {
         if (ShaderCompatibilitySmoke.pack().equals("vanilla")) {
            compare(mc, "sorting-model-front-legacy", true, true);
         }
      });
      script.add(mc -> {
         reset(mc);
         ShaderCompatibilitySmoke.fixture(mc, model(1.0), new Vec3(55.0, ShaderCompatibilitySmoke.floor() + 1, 2.0));
         emit(mc, sprite("CCCCCC", 1.0, 12.0), 8.0);
         ShaderCompatibilitySmoke.pause(35);
      });
      script.add(mc -> compare(mc, "sorting-model-front-fixed", true, false));
      script.add(mc -> {
         reset(mc);
         emit(mc, sprite("CCCCCC", 1.0, 8.0), 1.0);
         ShaderCompatibilitySmoke.pause(35);
      });
      script.add(mc -> remember(mc, "sorting-smoke-without-rear-model"));
      script.add(mc -> {
         behind = ShaderCompatibilitySmoke.fixture(mc, model(1.0), new Vec3(55.0, ShaderCompatibilitySmoke.floor() + 1, 5.0));
         ShaderCompatibilitySmoke.pause(35);
      });
      script.add(mc -> compare(mc, "sorting-model-behind-smoke", false, false));
      script.add(mc -> mixed(mc, false));
      script.add(mc -> remember(mc, "sorting-mixed-near-first"));
      script.add(mc -> mixed(mc, true));
      script.add(mc -> compare(mc, "sorting-mixed-far-first", false, false));
      script.add(
         mc -> {
            SourceParticleOrder.legacy = false;
            ShaderCompatibilitySmoke.note(
               "PASS: " + ShaderCompatibilitySmoke.pack() + " sprite/sprite, model/sprite, model/model depth order and opaque coverage"
            );
         }
      );
   }
}
