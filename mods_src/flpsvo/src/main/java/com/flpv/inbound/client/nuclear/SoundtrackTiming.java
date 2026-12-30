package com.flpv.inbound.client.nuclear;

public final class SoundtrackTiming {
   public static final int MINIMUM_TICKS = 800;

   private SoundtrackTiming() {
   }

   public static int duration(double var0, int var2) {
      return (int)Math.min(2.147483647E9, Math.max((double)(800 + var2), Math.ceil(var0)));
   }
}
