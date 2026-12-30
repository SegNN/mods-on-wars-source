package com.flpv.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import ru.liko.tacz_mechanics.movement.client.MovementClientHandler;

public final class LeanStates {
   private LeanStates() {
   }

   public static Player player(Object var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (var1.level != null && var1.player != null && var1.isSameThread()) {
         if (MovementClientHandler.getClientState() == var0) {
            return var1.player;
         } else {
            for (Player var3 : var1.level.players()) {
               if (var3 != var1.player && MovementClientHandler.getStateForPlayer(var3) == var0) {
                  return var3;
               }
            }

            return null;
         }
      } else {
         return null;
      }
   }
}
