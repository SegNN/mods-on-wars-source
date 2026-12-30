package com.flpv.inbound.client.fx.layer;

import java.util.Arrays;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL33;
import org.lwjgl.opengl.GLCapabilities;

final class GpuTimer {
   private static final int RING = 4;
   private final int[] queries = new int[8];
   private final boolean[] issued = new boolean[4];
   private int ring;
   private int timer;
   private double sum;
   private double max;
   private int frames;
   double lastMean;
   double lastMax;
   int lastFrames;

   private boolean available() {
      if (this.timer == 0) {
         GLCapabilities var1 = GL.getCapabilities();
         boolean var2 = (var1.OpenGL33 || var1.GL_ARB_timer_query) && GL15.glGetQueryi(36392, 34916) > 0;
         if (var2) {
            for (int var3 = 0; var3 < this.queries.length; var3++) {
               this.queries[var3] = GL15.glGenQueries();
            }
         }

         Arrays.fill(this.issued, false);
         this.timer = var2 ? 1 : -1;
      }

      return this.timer > 0;
   }

   int begin() {
      if (LayerTimes.on() && this.available()) {
         this.poll();
         if (this.issued[this.ring]) {
            return -1;
         } else {
            GL33.glQueryCounter(this.queries[2 * this.ring], 36392);
            return this.ring;
         }
      } else {
         return -1;
      }
   }

   void end(int var1) {
      if (var1 >= 0) {
         GL33.glQueryCounter(this.queries[2 * var1 + 1], 36392);
         this.issued[var1] = true;
         this.ring = (var1 + 1) % 4;
      }
   }

   private void poll() {
      for (int var1 = 0; var1 < 4; var1++) {
         if (this.issued[var1] && GL15.glGetQueryObjecti(this.queries[2 * var1 + 1], 34919) != 0) {
            long var2 = GL33.glGetQueryObjecti64(this.queries[2 * var1], 34918);
            long var4 = GL33.glGetQueryObjecti64(this.queries[2 * var1 + 1], 34918);
            double var6 = Math.max(0L, var4 - var2) / 1000000.0;
            this.sum += var6;
            this.max = Math.max(this.max, var6);
            this.frames++;
            this.issued[var1] = false;
         }
      }
   }

   void second() {
      this.lastMean = this.frames > 0 ? this.sum / this.frames : 0.0;
      this.lastMax = this.max;
      this.lastFrames = this.frames;
      this.sum = this.max = 0.0;
      this.frames = 0;
   }
}
