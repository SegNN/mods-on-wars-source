package com.flpv.kit.client;

import com.flpv.client.look.LookEditorScreen;
import com.flpv.kit.KitNetwork;
import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

public final class KitClient {
   private static KitNetwork.Open last;
   private static final Map<String, Integer> STOCK = new HashMap<>();
   private static KitNetwork.Donate donate;

   private KitClient() {
   }

   public static void stock(Map<String, Integer> var0) {
      STOCK.clear();
      if (var0 != null) {
         STOCK.putAll(var0);
      }
   }

   public static int stock(String var0) {
      return STOCK.getOrDefault(var0, 0);
   }

   public static int stockAll(String var0) {
      String var1 = var0 + "|";
      int var2 = 0;

      for (Entry<String, Integer> var4 : STOCK.entrySet()) {
         if (var4.getKey().startsWith(var1)) {
            var2 += var4.getValue();
         }
      }

      return var2;
   }

   public static void donate(KitNetwork.Donate var0) {
      donate = var0;
   }

   public static boolean donateKnown() {
      return donate != null;
   }

   public static boolean owns(String var0) {
      return donate != null && donate.owned().contains(var0);
   }

   public static int donatePrice(String var0) {
      return donate == null ? 0 : donate.prices().getOrDefault(var0, 0);
   }

   public static int coins() {
      return donate == null ? 0 : donate.coins();
   }

   public static void openLocker(KitNetwork.Open var0) {
      last = var0;
      stock(var0.stock());
      if (var0.show() && Minecraft.getInstance().screen instanceof LookEditorScreen var1 && var1.wardrobePos().equals(var0.pos())) {
         var1.openKit();
      }
   }

   public static KitNetwork.Open at(BlockPos var0) {
      return last != null && var0 != null && last.pos().equals(var0) ? last : null;
   }

   public static void closed(BlockPos var0) {
      if (var0 != null) {
         if (at(var0) != null) {
            last = null;
         }

         KitNetwork.toServer(new KitNetwork.Action(var0, 5, "", null, null, null));
      }
   }
}
