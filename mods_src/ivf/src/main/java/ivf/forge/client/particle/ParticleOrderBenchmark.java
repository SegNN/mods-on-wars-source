package ivf.forge.client.particle;

import com.google.gson.JsonObject;
import ivf.physics.math.Vec3;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;

public final class ParticleOrderBenchmark {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.particlePerf");
   private static final String[] SCENES = new String[]{"sprites", "opaque_models", "translucent_models"};
   private static final List<ParticleOrderBenchmark.Sample> ROWS = new ArrayList<>();
   private static boolean running;
   private static int phase;
   private static int ground;
   private static int frameDraws;
   private static long last;
   private static long warm;
   private static long until;

   private ParticleOrderBenchmark() {
   }

   public static void start(Minecraft mc, int floor) {
      ground = floor;
      phase = 0;
      ROWS.clear();
      running = true;
      mc.options.framerateLimit().set(260);
      mc.options.enableVsync().set(false);
      mc.options.cloudStatus().set(CloudStatus.OFF);
      next(mc);
   }

   private static boolean legacy(int value) {
      return value % 4 == 0 || value % 4 == 3;
   }

   private static JsonObject sprite() {
      JsonObject d = new JsonObject();
      d.addProperty("type", "generic");
      d.addProperty("texture", "mts:textures/particles/big_smoke_4.png");
      d.addProperty("scale", 1.5);
      d.addProperty("transparency", 0.18);
      d.addProperty("color", "999999");
      return d;
   }

   private static void next(Minecraft mc) {
      ShaderCompatibilitySmoke.clear(mc);
      SourceParticleOrder.legacy = legacy(phase);
      int count = phase / 4 == 0 ? 1200 : 720;
      JsonObject smoke = sprite();

      for (int i = 0; i < count; i++) {
         ShaderCompatibilitySmoke.fixture(mc, smoke, new Vec3(55.0 + (i % 24 - 11.5) * 0.5, ground + 0.35 + i / 24 % 10 * 0.32, 3.0 + i / 240 * 1.2));
      }

      JsonObject mark = SourceParticleDefinitions.profile("maxpro_wheel")
         .stream()
         .filter(d -> d.has("distance") && d.has("texture"))
         .findFirst()
         .orElseThrow()
         .deepCopy();
      mark.addProperty("scale", 0.8);
      mark.addProperty("transparency", 0.5);

      for (int i = 0; i < 140; i++) {
         ShaderCompatibilitySmoke.fixture(mc, mark, new Vec3(50.0 + i % 14 * 0.75, ground + 0.02, 2.0 + i / 14 * 1.1));
      }

      if (phase / 4 > 0) {
         JsonObject model = ParticleOrderAcceptance.model(phase / 4 == 1 ? 1.0 : 0.65);
         model.addProperty("scale", 0.65);

         for (int i = 0; i < 64; i++) {
            ShaderCompatibilitySmoke.fixture(mc, model, new Vec3(55.0 + (i % 8 - 3.5) * 1.1, ground + 0.5 + i / 8 % 4 * 0.5, 3 + i / 32 * 4 + i % 4 * 0.6));
         }
      }

      long now = System.nanoTime();
      last = now;
      warm = now + 1000000000L;
      until = warm + 2000000000L;
      System.out.println("IVF PARTICLE PERF " + SCENES[phase / 4] + " " + (SourceParticleOrder.legacy ? "legacy" : "fixed") + " block=" + phase);
   }

   public static void presented() {
      if (ENABLED && running) {
         long now = System.nanoTime();
         if (now >= warm) {
            ROWS.add(new ParticleOrderBenchmark.Sample(phase, (now - last) / 1000000.0, frameDraws));
         }

         last = now;
         frameDraws = 0;
         if (now >= until) {
            if (++phase < SCENES.length * 4) {
               next(Minecraft.getInstance());
            } else {
               running = false;
               SourceParticleOrder.legacy = false;

               try {
                  save();
               } catch (IOException var3) {
                  throw new RuntimeException(var3);
               }

               ShaderCompatibilitySmoke.pause(1);
            }
         }
      }
   }

   public static void draws(int count) {
      if (ENABLED && running) {
         frameDraws += count;
      }
   }

   private static void save() throws IOException {
      Path out = Path.of(System.getProperty("ivf.shaderReport")).resolve("performance");
      Files.createDirectories(out);
      StringBuilder summary = new StringBuilder(
         "Completed swaps, 1280x720, shaders disabled, vsync off, uncapped; each scene ABBA, 1 s warm-up + 2 s measurement per block.\nPure: 1200 smoke + 140 marks. Mixed: 720 smoke + 140 marks + 64 models, either opaque or alpha 0.65. Same positions/materials in both routes.\n"
      );

      try (BufferedWriter csv = Files.newBufferedWriter(out.resolve("frames.csv"))) {
         csv.write("scene,route,block,frame_ms,model_draws\n");

         for (ParticleOrderBenchmark.Sample row : ROWS) {
            csv.write(
               String.format(Locale.ROOT, "%s,%s,%d,%.6f,%d%n", SCENES[row.phase / 4], legacy(row.phase) ? "legacy" : "fixed", row.phase, row.ms, row.draws)
            );
         }
      }

      for (int scene = 0; scene < SCENES.length; scene++) {
         for (boolean old : new boolean[]{true, false}) {
            int selected = scene;
            double[] values = ROWS.stream()
               .filter(r -> r.phase / 4 == selected && legacy(r.phase) == old)
               .mapToDouble(ParticleOrderBenchmark.Sample::ms)
               .sorted()
               .toArray();
            double mean = Arrays.stream(values).average().orElseThrow();
            double draws = ROWS.stream()
               .filter(r -> r.phase / 4 == selected && legacy(r.phase) == old)
               .mapToInt(ParticleOrderBenchmark.Sample::draws)
               .average()
               .orElse(0.0);
            String line = String.format(
               Locale.ROOT,
               "%s %s: frames=%d, mean=%.4f ms (%.1f FPS), median=%.4f ms, p95=%.4f ms, model draws=%.1f%n",
               SCENES[scene],
               old ? "legacy" : "fixed",
               values.length,
               mean,
               1000.0 / mean,
               values[values.length / 2],
               values[(int)((values.length - 1) * 0.95)],
               draws
            );
            summary.append(line);
            ShaderCompatibilitySmoke.note(line.strip());
         }
      }

      Files.writeString(out.resolve("summary.txt"), summary.toString());
   }

   private record Sample(int phase, double ms, int draws) {
   }
}
