package com.flpv.weed;

import com.flpv.apps.FLPVApps;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.ForgeRegistries;

public final class WeedNotes {
   public static final int S_NOTE = 11;
   public static final int OK = 0;
   public static final int BAD = 1;
   public static final int INFO = 2;

   private WeedNotes() {
   }

   public static void ok(Player var0, Item var1, String var2, String var3, String var4) {
      send(var0, 0, var1, var2, var3, var4);
   }

   public static void bad(Player var0, Item var1, String var2, String var3, String var4) {
      send(var0, 1, var1, var2, var3, var4);
   }

   public static void info(Player var0, Item var1, String var2, String var3, String var4) {
      send(var0, 2, var1, var2, var3, var4);
   }

   private static void send(Player var0, int var1, Item var2, String var3, String var4, String var5) {
      if (var0 instanceof ServerPlayer var6) {
         FLPVApps.send(var6, "weed", 11, var5x -> {
            var5x.writeByte(var1);
            var5x.writeUtf(String.valueOf(ForgeRegistries.ITEMS.getKey(var2)), 80);
            var5x.writeUtf(var3, 60);
            var5x.writeUtf(var4, 120);
            var5x.writeUtf(var5 == null ? "" : var5, 120);
         });
      }
   }
}
