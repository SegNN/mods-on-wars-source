package com.flpv.client.atmo;

import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL33;

public final class GpuTimer {
   private static final int RING = 8;
   private static boolean enabled;
   private static int[] queries;
   private static boolean[] pending;
   private static int next;
   private static boolean open;
   private static long totalNs;
   private static long frames;

   private GpuTimer() {
   }

   public static void testEnable(boolean var0) {
      enabled = var0;
      totalNs = 0L;
      frames = 0L;
   }

   public static double testAverageMs() {
      poll();
      return frames == 0L ? 0.0 : totalNs / 1000000.0 / frames;
   }

   public static long testFrames() {
      return frames;
   }

   public static long testTotalNs() {
      poll();
      return totalNs;
   }

   static void begin() {
      if (enabled && !open) {
         if (queries == null) {
            queries = new int[8];
            pending = new boolean[8];

            for (int var0 = 0; var0 < 8; var0++) {
               queries[var0] = GL15.glGenQueries();
            }
         }

         poll();
         if (!pending[next]) {
            GL15.glBeginQuery(35007, queries[next]);
            open = true;
         }
      }
   }

   static void end() {
      if (open) {
         GL15.glEndQuery(35007);
         pending[next] = true;
         next = (next + 1) % 8;
         open = false;
      }
   }

   private static void poll() {
      if (queries != null) {
         for (int var0 = 0; var0 < 8; var0++) {
            if (pending[var0] && GL15.glGetQueryObjecti(queries[var0], 34919) != 0) {
               totalNs = totalNs + GL33.glGetQueryObjecti64(queries[var0], 34918);
               frames++;
               pending[var0] = false;
            }
         }
      }
   }
}
