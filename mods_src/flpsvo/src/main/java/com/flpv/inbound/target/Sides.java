package com.flpv.inbound.target;

import com.flpv.server.combat.FLPVFriendlyFire;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

public final class Sides {
   private Sides() {
   }

   public static boolean friendly(Entity var0, Entity var1) {
      if (var0 == var1) {
         return true;
      } else {
         return var0 instanceof Player && var1 instanceof Player ? same(var0.getUUID(), var1.getUUID()) : var0.isAlliedTo(var1);
      }
   }

   public static boolean friendly(MinecraftServer var0, @Nullable UUID var1, @Nullable UUID var2) {
      return var1 != null && var2 != null && (var1.equals(var2) || same(var1, var2));
   }

   public static String side(MinecraftServer var0, UUID var1) {
      return key(var1);
   }

   public static String side(ServerPlayer var0) {
      return key(var0.getUUID());
   }

   private static boolean same(UUID var0, UUID var1) {
      String var2 = faction(var0);
      return !var2.isEmpty() && var2.equals(faction(var1));
   }

   private static String key(UUID var0) {
      String var1 = faction(var0);
      return var1.isEmpty() ? "player:" + var0 : "flpv:" + var1;
   }

   private static String faction(UUID var0) {
      try {
         return FLPVFriendlyFire.factionOf(var0);
      } catch (RuntimeException var2) {
         return "";
      }
   }
}
