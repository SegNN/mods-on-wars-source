package com.flpv.inbound.compat;

import java.util.concurrent.ConcurrentLinkedQueue;

public final class Forge120ChunkSendRetry {
   private static final ConcurrentLinkedQueue<Runnable> QUEUE = new ConcurrentLinkedQueue<>();

   private Forge120ChunkSendRetry() {
   }

   public static void later(Runnable var0) {
      QUEUE.add(var0);
   }

   public static void tick() {
      int var0 = QUEUE.size();

      for (int var1 = 0; var1 < var0; var1++) {
         Runnable var2 = QUEUE.poll();
         if (var2 != null) {
            var2.run();
         }
      }
   }
}
