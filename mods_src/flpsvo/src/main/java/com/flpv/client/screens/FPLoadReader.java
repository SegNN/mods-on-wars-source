package com.flpv.client.screens;

import com.fpsvo.client.menu.SvoLoadFacts;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class FPLoadReader {
   private static final Logger LOG = LoggerFactory.getLogger("FLPV/Screens");
   private static FPLoadArt done;
   private static boolean busy;
   private static boolean none;

   private FPLoadReader() {
   }

   static synchronized void ask() {
      if (!busy && !none && done == null) {
         busy = true;
         Thread var0 = new Thread(FPLoadReader::read, "fpsvo-road");
         var0.setDaemon(true);
         var0.start();
      }
   }

   static synchronized FPLoadArt take() {
      FPLoadArt var0 = done;
      done = null;
      return var0;
   }

   private static void read() {
      FPLoadArt var0 = null;

      try {
         long var1 = System.nanoTime();
         SvoLoadFacts.Side var3 = SvoLoadFacts.side();
         var0 = FPLoadArt.read(mood(var3), car(var3));
         LOG.info("[Screens] the loading road ({}, {}) was read in {} ms", new Object[]{var0.mood, var0.car, (System.nanoTime() - var1) / 1000000L});
      } catch (Throwable var6) {
         LOG.warn("[Screens] the pictures of the loading road could not be read, the loading screens stay without them", var6);
      }

      synchronized (FPLoadReader.class) {
         busy = false;
         done = var0;
         none = var0 == null;
      }
   }

   static FPLoadArt.Mood mood(SvoLoadFacts.Side var0) {
      return switch (var0) {
         case PMC -> FPLoadArt.Mood.NIGHT;
         case SSO_RF, SSO_NATO -> FPLoadArt.Mood.STORM;
         case NATO -> FPLoadArt.Mood.DAWN;
         default -> FPLoadArt.Mood.DUSK;
      };
   }

   static FPLoadArt.Car car(SvoLoadFacts.Side var0) {
      return switch (var0) {
         case PMC -> FPLoadArt.Car.SCORPION;
         case SSO_RF -> FPLoadArt.Car.TIGR;
         case SSO_NATO -> FPLoadArt.Car.HUMVEE;
         case NATO -> FPLoadArt.Car.MAXX;
         default -> FPLoadArt.Car.BTR;
      };
   }
}
