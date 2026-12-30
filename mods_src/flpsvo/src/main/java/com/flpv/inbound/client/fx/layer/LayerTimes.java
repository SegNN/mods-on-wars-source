package com.flpv.inbound.client.fx.layer;

import com.flpv.inbound.Inbound;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.GlStateManager.Viewport;
import java.nio.IntBuffer;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL33;
import org.lwjgl.opengl.GLCapabilities;

public final class LayerTimes {
   private static final int RING = 4;
   private static final int MARKS = LayerTimes.Pass.values().length + 1;
   private static final int PASSES = LayerTimes.Pass.values().length;
   private static final int PARTS = FxQuads.Part.values().length;
   static final long DRAIN_EVERY_NS = 2000000000L;
   private static final boolean DRAIN_ASKED = Boolean.getBoolean("inbound.fx.drain");
   static final long READ_NS = 5000000000L;
   private static boolean always;
   private static boolean on;
   private static long lastRead;
   private static long lastDrain;
   private static int timer;
   private static final int[][] MARK = new int[4][MARKS];
   private static final boolean[] ISSUED = new boolean[4];
   private static final boolean[] DRAINED = new boolean[4];
   private static final int[] PART_SLOT = new int[4];
   private static int ring;
   private static int slot = -1;
   private static final double[] SUM = new double[PASSES];
   private static final double[] MEAN = new double[PASSES];
   private static final double[] EXACT = new double[PASSES];
   private static int frames;
   private static int lastFrames;
   private static long exactAt;
   private static String partsMissing = "no drained frame yet";
   private static final LayerTimes.PartClock CLOCK = new LayerTimes.PartClock();
   private static int copy = -1;
   private static int copyFbo = -1;
   private static int copyW;
   private static int copyH;

   private LayerTimes() {
   }

   public static void always() {
      always = true;
   }

   static boolean on() {
      return on;
   }

   static boolean begin() {
      slot = -1;
      long var0 = System.nanoTime();
      boolean var2 = Minecraft.getInstance().options.renderDebug;
      on = always || lastRead != 0L && var0 - lastRead < 5000000000L || var2;
      if (!on) {
         free();
         return false;
      } else if (!timer()) {
         return false;
      } else {
         poll(var0);
         if (ISSUED[ring]) {
            return false;
         } else {
            slot = ring;
            boolean var3 = drains(var2, DRAIN_ASKED, lastDrain, var0) && CLOCK.free();
            DRAINED[slot] = var3;
            PART_SLOT[slot] = -1;
            if (var3) {
               lastDrain = var0;
               GL11.glFinish();
            }

            GL33.glQueryCounter(MARK[slot][0], 36392);
            return var3;
         }
      }
   }

   static boolean drains(boolean var0, boolean var1, long var2, long var4) {
      return (var0 || var1) && (var2 == 0L || var4 - var2 >= 2000000000L);
   }

   static void mark(LayerTimes.Pass var0) {
      if (slot >= 0) {
         if (DRAINED[slot]) {
            GL11.glFinish();
         }

         GL33.glQueryCounter(MARK[slot][var0.ordinal() + 1], 36392);
      }
   }

   static void end() {
      if (slot >= 0) {
         ISSUED[slot] = true;
         ring = (slot + 1) % 4;
         slot = -1;
      }
   }

   static void parts(FxQuads var0, ShaderInstance var1) {
      if (slot >= 0 && DRAINED[slot]) {
         int var2 = Viewport.x();
         int var3 = Viewport.y();
         int var4 = Viewport.width();
         int var5 = Viewport.height();
         String var6 = var4 > 0 && var5 > 0
            ? (
               GL11.glGetInteger(32937) > 0
                  ? "multisampled frame"
                  : (GL11.glIsEnabled(3089) ? "scissor on" : (GL11.glGetInteger(34854) != 0 ? "several targets" : (!copy(var4, var5) ? "no frame copy" : null)))
            )
            : "empty viewport";
         if (var6 != null) {
            partsMissing = var6;
         } else {
            int var7 = GlStateManager._getInteger(36006);
            int var8 = GlStateManager._getInteger(36010);
            GlStateManager._glBindFramebuffer(36008, var7);
            GlStateManager._glBindFramebuffer(36009, copyFbo);
            GL30.glBlitFramebuffer(var2, var3, var2 + var4, var3 + var5, 0, 0, var4, var5, 16384, 9728);
            GlStateManager._glBindFramebuffer(36009, var7);
            GlStateManager._glBindFramebuffer(36008, var8);
            CLOCK.pixels = (double)var4 * var5;
            var0.drawParts(var1, CLOCK);
            PART_SLOT[slot] = CLOCK.issue();
            GlStateManager._glBindFramebuffer(36008, copyFbo);
            GL30.glBlitFramebuffer(0, 0, var4, var5, var2, var3, var2 + var4, var3 + var5, 16384, 9728);
            GlStateManager._glBindFramebuffer(36008, var8);
         }
      }
   }

   static void second() {
      for (int var0 = 0; var0 < PASSES; var0++) {
         MEAN[var0] = frames > 0 ? SUM[var0] / frames : 0.0;
         SUM[var0] = 0.0;
      }

      lastFrames = frames;
      frames = 0;
   }

   static void reset() {
      Arrays.fill(SUM, 0.0);
      Arrays.fill(MEAN, 0.0);
      Arrays.fill(EXACT, 0.0);
      lastFrames = 0;
      frames = 0;
      exactAt = 0L;
      partsMissing = "no drained frame yet";
      CLOCK.forget();
   }

   static String describe() {
      lastRead = System.nanoTime();
      if (timer < 0) {
         return "GPU by pass: no timer queries";
      } else if (lastFrames == 0 && exactAt == 0L) {
         return "GPU by pass: no frames yet (the probe runs while this line or F3 is read)";
      } else {
         StringBuilder var0 = new StringBuilder(
            String.format(Locale.ROOT, "GPU by pass (ms, mean of %d frames; a pass's tail may spill into the next):", lastFrames)
         );
         passes(var0, MEAN);
         if (exactAt == 0L) {
            return var0.append("; drained frame: none (F3 or -Dinbound.fx.drain=true)").toString();
         } else {
            var0.append(
               String.format(Locale.ROOT, "; drained frame (glFinish at every mark, one in %d s, %.1f s ago):", 2L, (System.nanoTime() - exactAt) / 1.0E9)
            );
            passes(var0, EXACT);
            var0.append(String.format(Locale.ROOT, ", probe itself %.2f; ", EXACT[LayerTimes.Pass.PROBE.ordinal()]));
            var0.append(partsMissing == null ? CLOCK.describe(EXACT[LayerTimes.Pass.QUADS.ordinal()]) : "quads by part: none (" + partsMissing + ")");
            return var0.toString();
         }
      }
   }

   private static void passes(StringBuilder var0, double[] var1) {
      double var2 = 0.0;

      for (LayerTimes.Pass var7 : LayerTimes.Pass.values()) {
         if (var7 != LayerTimes.Pass.PROBE) {
            var0.append(String.format(Locale.ROOT, " %s %.2f", var7.label, var1[var7.ordinal()]));
            var2 += var1[var7.ordinal()];
         }
      }

      var0.append(String.format(Locale.ROOT, " (sum %.2f)", var2));
   }

   static void debugLines(List<String> var0) {
      if (on && lastFrames != 0) {
         var0.add("");
         double var1 = 0.0;

         for (double var6 : MEAN) {
            var1 += var6;
         }

         var0.add(String.format(Locale.ROOT, "Inbound FX GPU %.2f ms (%d frames)", var1, lastFrames));
         StringBuilder var10 = new StringBuilder();

         for (LayerTimes.Pass var7 : LayerTimes.Pass.values()) {
            double var8 = MEAN[var7.ordinal()];
            if (var7 != LayerTimes.Pass.PROBE && (!(var8 < 0.005) || var7 == LayerTimes.Pass.QUADS)) {
               wrap(var0, var10);
               var10.append(String.format(Locale.ROOT, "%s %.2f ", var7.label, var8));
            }
         }

         if (!var10.isEmpty()) {
            var0.add(var10.toString().trim());
         }

         if (exactAt != 0L && partsMissing == null) {
            CLOCK.debugLines(var0, EXACT[LayerTimes.Pass.QUADS.ordinal()]);
         }
      }
   }

   private static void wrap(List<String> var0, StringBuilder var1) {
      if (var1.length() > 40) {
         var0.add(var1.toString().trim());
         var1.setLength(0);
      }
   }

   private static boolean timer() {
      if (timer == 0) {
         GLCapabilities var0 = GL.getCapabilities();
         boolean var1 = (var0.OpenGL33 || var0.GL_ARB_timer_query) && GL15.glGetQueryi(36392, 34916) > 0;
         if (var1) {
            for (int[] var5 : MARK) {
               for (int var6 = 0; var6 < MARKS; var6++) {
                  var5[var6] = GL15.glGenQueries();
               }
            }

            CLOCK.create();
         }

         timer = var1 ? 1 : -1;
      }

      return timer > 0;
   }

   private static void poll(long var0) {
      for (int var2 = 0; var2 < 4; var2++) {
         if (ISSUED[var2] && GL15.glGetQueryObjecti(MARK[var2][MARKS - 1], 34919) != 0) {
            long var3 = GL33.glGetQueryObjecti64(MARK[var2][0], 34918);

            for (LayerTimes.Pass var8 : LayerTimes.Pass.values()) {
               long var9 = GL33.glGetQueryObjecti64(MARK[var2][var8.ordinal() + 1], 34918);
               double var11 = Math.max(0L, var9 - var3) / 1000000.0;
               var3 = var9;
               if (DRAINED[var2]) {
                  EXACT[var8.ordinal()] = var11;
               } else {
                  double[] var13 = SUM;
                  int var14 = (var8 == LayerTimes.Pass.PROBE ? LayerTimes.Pass.QUADS : var8).ordinal();
                  var13[var14] += var11;
               }
            }

            if (DRAINED[var2]) {
               exactAt = var0;
               if (PART_SLOT[var2] >= 0) {
                  CLOCK.read(PART_SLOT[var2]);
                  partsMissing = null;
               }
            } else {
               frames++;
            }

            ISSUED[var2] = false;
         }
      }
   }

   private static boolean copy(int var0, int var1) {
      if (copyFbo >= 0 && copyW == var0 && copyH == var1) {
         return true;
      } else {
         int var2 = GlStateManager._getInteger(36006);
         if (copy < 0) {
            copy = GlStateManager._genTexture();
            GlStateManager._bindTexture(copy);
            GlStateManager._texParameter(3553, 10241, 9728);
            GlStateManager._texParameter(3553, 10240, 9728);
         }

         GlStateManager._bindTexture(copy);
         GlStateManager._texImage2D(3553, 0, 34842, var0, var1, 0, 6408, 5126, (IntBuffer)null);
         if (copyFbo < 0) {
            copyFbo = GlStateManager.glGenFramebuffers();
         }

         GlStateManager._glBindFramebuffer(36009, copyFbo);
         GlStateManager._glFramebufferTexture2D(36009, 36064, 3553, copy, 0);
         boolean var3 = GL30.glCheckFramebufferStatus(36009) == 36053;
         GlStateManager._glBindFramebuffer(36009, var2);
         copyW = var0;
         copyH = var1;
         if (!var3) {
            Inbound.LOG.warn("Effects layer probe: frame copy {}×{} not created, no times by part", var0, var1);
            free();
         }

         return var3;
      }
   }

   private static void free() {
      if (copyFbo >= 0) {
         GlStateManager._glDeleteFramebuffers(copyFbo);
      }

      if (copy >= 0) {
         GlStateManager._deleteTexture(copy);
      }

      copyFbo = -1;
      copy = -1;
      copyH = 0;
      copyW = 0;
   }

   static final class PartClock {
      private static final int SLOTS = 2;
      private final int[][] marks = new int[2][LayerTimes.PARTS + 1];
      private final int[][] samples = new int[2][LayerTimes.PARTS];
      private final int[][] halfSamples = new int[2][LayerTimes.PARTS];
      private final boolean[][] halved = new boolean[2][LayerTimes.PARTS];
      private boolean counting;
      private final boolean[] issued = new boolean[2];
      private final int[][] quads = new int[2][LayerTimes.PARTS];
      private final int[][] runs = new int[2][LayerTimes.PARTS];
      private final double[] slotPixels = new double[2];
      private int at;
      double pixels;
      private final double[] ms = new double[LayerTimes.PARTS];
      private final double[] screens = new double[LayerTimes.PARTS];
      private final int[] lastQuads = new int[LayerTimes.PARTS];
      private final int[] lastRuns = new int[LayerTimes.PARTS];
      private boolean any;

      void create() {
         for (int var1 = 0; var1 < 2; var1++) {
            for (int var2 = 0; var2 <= LayerTimes.PARTS; var2++) {
               this.marks[var1][var2] = GL15.glGenQueries();
            }

            for (int var3 = 0; var3 < LayerTimes.PARTS; var3++) {
               this.samples[var1][var3] = GL15.glGenQueries();
               this.halfSamples[var1][var3] = GL15.glGenQueries();
            }
         }
      }

      boolean free() {
         return !this.issued[this.at];
      }

      void start() {
         GL11.glFinish();
         GL33.glQueryCounter(this.marks[this.at][0], 36392);
      }

      void begin(int var1) {
         GL15.glBeginQuery(35092, this.samples[this.at][var1]);
         this.counting = true;
         this.halved[this.at][var1] = false;
      }

      void half(int var1) {
         GL15.glEndQuery(35092);
         GL15.glBeginQuery(35092, this.halfSamples[this.at][var1]);
         this.halved[this.at][var1] = true;
      }

      void halfDone(int var1) {
         GL15.glEndQuery(35092);
         this.counting = false;
      }

      void end(int var1, int var2, int var3) {
         if (this.counting) {
            GL15.glEndQuery(35092);
         }

         this.counting = false;
         GL11.glFinish();
         GL33.glQueryCounter(this.marks[this.at][var1 + 1], 36392);
         this.quads[this.at][var1] = var2;
         this.runs[this.at][var1] = var3;
      }

      int issue() {
         int var1 = this.at;
         this.slotPixels[var1] = this.pixels;
         this.issued[var1] = true;
         this.at = (var1 + 1) % 2;
         return var1;
      }

      void read(int var1) {
         if (this.issued[var1]) {
            long var2 = GL33.glGetQueryObjecti64(this.marks[var1][0], 34918);

            for (int var4 = 0; var4 < LayerTimes.PARTS; var4++) {
               long var5 = GL33.glGetQueryObjecti64(this.marks[var1][var4 + 1], 34918);
               this.ms[var4] = Math.max(0L, var5 - var2) / 1000000.0;
               var2 = var5;
               long var7 = GL33.glGetQueryObjecti64(this.samples[var1][var4], 34918);
               if (this.halved[var1][var4]) {
                  var7 += 4L * GL33.glGetQueryObjecti64(this.halfSamples[var1][var4], 34918);
               }

               this.screens[var4] = var7 / Math.max(1.0, this.slotPixels[var1]);
               this.lastQuads[var4] = this.quads[var1][var4];
               this.lastRuns[var4] = this.runs[var1][var4];
            }

            this.any = true;
            this.issued[var1] = false;
         }
      }

      void forget() {
         this.any = false;
      }

      String describe(double var1) {
         if (!this.any) {
            return "quads by part: none yet";
         } else {
            double var3 = 0.0;

            for (double var8 : this.ms) {
               var3 += var8;
            }

            StringBuilder var11 = new StringBuilder(
               String.format(Locale.ROOT, "quads by part (same frame, each part alone; together %.2f ms, alone %.2f ms):", var1, var3)
            );

            for (FxQuads.Part var9 : FxQuads.Part.values()) {
               int var10 = var9.ordinal();
               var11.append(
                  String.format(
                     Locale.ROOT,
                     " %s %.2f ms %.2f scr %d q %d runs,",
                     var9.label,
                     this.ms[var10],
                     this.screens[var10],
                     this.lastQuads[var10],
                     this.lastRuns[var10]
                  )
               );
            }

            var11.setLength(var11.length() - 1);
            return var11.toString();
         }
      }

      void debugLines(List<String> var1, double var2) {
         if (this.any) {
            var1.add(String.format(Locale.ROOT, "quads %.2f ms by part, ms/screens:", var2));
            StringBuilder var4 = new StringBuilder();

            for (FxQuads.Part var8 : FxQuads.Part.values()) {
               int var9 = var8.ordinal();
               if (this.lastQuads[var9] != 0) {
                  LayerTimes.wrap(var1, var4);
                  var4.append(String.format(Locale.ROOT, "%s %.2f/%.2f ", var8.label, this.ms[var9], this.screens[var9]));
               }
            }

            if (!var4.isEmpty()) {
               var1.add(var4.toString().trim());
            }
         }
      }
   }

   static enum Pass {
      MODELS,
      DEPTH,
      WATER,
      PALL,
      HEAT,
      PROBES,
      QUADS,
      PROBE,
      BLOOM;

      final String label = this.name().toLowerCase(Locale.ROOT);
   }
}
