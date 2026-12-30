package com.fullfud.fullfud.common.entity;

import java.util.ArrayDeque;
import java.util.UUID;

public final class Geran5ShotContext {
   private static final ThreadLocal<ArrayDeque<UUID>> SHOTS = ThreadLocal.withInitial(ArrayDeque::new);

   private Geran5ShotContext() {
   }

   public static void begin(UUID shot) {
      SHOTS.get().push(shot);
   }

   public static void end() {
      ArrayDeque<UUID> shots = SHOTS.get();
      if (!shots.isEmpty()) {
         shots.pop();
      }

      if (shots.isEmpty()) {
         SHOTS.remove();
      }
   }

   public static UUID current() {
      ArrayDeque<UUID> shots = SHOTS.get();
      return shots.peek();
   }
}
