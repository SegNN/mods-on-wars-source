package com.fpsvo.weather;

public final class SvoWeatherData {
   public static volatile int state;
   public static volatile float target;
   public static volatile float windYaw;
   public static volatile boolean snap;
   public static volatile int storm;
   public static volatile long lastPacketMs;

   private SvoWeatherData() {
   }

   public static boolean serverPresent() {
      return lastPacketMs != 0L && System.currentTimeMillis() - lastPacketMs < 30000L;
   }
}
