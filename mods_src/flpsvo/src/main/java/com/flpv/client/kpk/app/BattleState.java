package com.flpv.client.kpk.app;

import net.minecraft.network.FriendlyByteBuf;

public final class BattleState {
   public static int coins;

   private BattleState() {
   }

   public static void receive(int var0, FriendlyByteBuf var1) {
      if (var0 == 1) {
         coins = var1.readInt();
      }
   }

   public static void reset() {
      coins = 0;
   }
}
