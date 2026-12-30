package com.flpv.couple;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class CarryLink {
   private static final Map<Integer, Integer> MAN_OF = new ConcurrentHashMap<>();

   private CarryLink() {
   }

   public static void put(int var0, int var1) {
      MAN_OF.put(var0, var1);
   }

   public static void remove(int var0) {
      MAN_OF.remove(var0);
   }

   public static void clear() {
      MAN_OF.clear();
   }

   public static boolean rides(int var0, int var1) {
      Integer var2 = MAN_OF.isEmpty() ? null : MAN_OF.get(var0);
      return var2 != null && var2 == var1;
   }
}
