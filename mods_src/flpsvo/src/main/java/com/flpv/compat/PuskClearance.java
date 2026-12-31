package com.flpv.compat;

/** Block-height offsets for the scripted Minecraft entity animation. */
final class PuskClearance {
   private final double[] offsets;
   PuskClearance(int ticks) { offsets = new double[ticks + 1]; }
   double at(int tick) { return offsets[Math.min(offsets.length-1, Math.max(0,tick))]; }

   void cover(int frame, double height, int first) {
      int end = offsets.length-1;
      if (frame <= first || frame >= end || height <= 0) return;
      int width = Math.max(100, (int)Math.ceil(height*4.0));
      // Leave enough frames for both ramps. A late obstacle that cannot be
      // cleared gently is handled as an impact, never as an instant jump.
      if (frame-first < height*4.0 || end-frame < height*4.0) return;
      int start = Math.max(first, frame-width);
      int stop = Math.min(end, frame+width);
      for (int i=start; i<=stop; i++) {
         double t = i<=frame ? (double)(i-start)/(frame-start) : (double)(stop-i)/(stop-frame);
         double fade=t*t*t*(10+t*(-15+6*t));
         offsets[i]=Math.max(offsets[i],height*fade);
      }
   }
}
