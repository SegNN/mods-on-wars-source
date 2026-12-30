package com.flpv.breach;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

final class BreachBudget {
   static final int IMPACT = 0;
   static final int MUZZLE = 1;
   static final int ARMOR = 2;
   static final int BLOOD = 3;
   private static final int[] LIMIT = new int[]{48, 40, 24, 24};
   private static final Map<ResourceKey<Level>, BreachBudget.State> STATES = new HashMap<>();

   private BreachBudget() {
   }

   static boolean allow(ServerLevel var0, int var1) {
      BreachBudget.State var2 = STATES.computeIfAbsent(var0.dimension(), var0x -> new BreachBudget.State());
      long var3 = var0.getGameTime();
      if (var2.tick != var3) {
         var2.tick = var3;
         Arrays.fill(var2.used, 0);
      }

      return var2.used[var1]++ < LIMIT[var1];
   }

   private static final class State {
      long tick = Long.MIN_VALUE;
      final int[] used = new int[BreachBudget.LIMIT.length];
   }
}
