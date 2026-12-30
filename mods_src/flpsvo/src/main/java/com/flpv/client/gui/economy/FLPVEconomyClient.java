package com.flpv.client.gui.economy;

import com.flpv.client.FLPVClientData;
import com.flpv.client.hud.BattleHud;
import com.flpv.network.FLPVFactoryOrdersSyncS2CPacket;
import com.flpv.network.FLPVNpcResultS2CPacket;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

public final class FLPVEconomyClient {
   private static volatile List<FLPVFactoryOrdersSyncS2CPacket.View> orders = new ArrayList<>();
   private static volatile long ordersReceivedAtMs = 0L;
   private static List<FLPVFactoryOrdersSyncS2CPacket.View> ownOf;
   private static List<FLPVFactoryOrdersSyncS2CPacket.View> own = List.of();

   private FLPVEconomyClient() {
   }

   public static void onNpcResult(FLPVNpcResultS2CPacket var0) {
      FLPVClientData.dollars = var0.dollars();
      FLPVClientData.materials = var0.personalMaterials();
      FLPVClientData.factionMaterials = var0.factionMaterials();
      Minecraft var1 = Minecraft.getInstance();
      if (var1.screen instanceof FLPVEconomyClient.ResultListener var2) {
         var2.onResult(var0.ok(), var0.message());
      }
   }

   public static void onOrdersSync(FLPVFactoryOrdersSyncS2CPacket var0) {
      orders = new ArrayList<>(var0.orders());
      ordersReceivedAtMs = System.currentTimeMillis();
   }

   public static void clearOrders() {
      orders = new ArrayList<>();
      ordersReceivedAtMs = 0L;
   }

   public static List<FLPVFactoryOrdersSyncS2CPacket.View> orders() {
      return orders;
   }

   public static boolean mine(FLPVFactoryOrdersSyncS2CPacket.View var0) {
      LocalPlayer var1 = Minecraft.getInstance().player;
      return var0.kind() >= 2 || var1 != null && var1.getGameProfile().getName().equals(var0.owner());
   }

   public static List<FLPVFactoryOrdersSyncS2CPacket.View> own() {
      List<FLPVFactoryOrdersSyncS2CPacket.View> var0 = orders;
      if (var0 != ownOf) {
         own = var0.stream().filter(FLPVEconomyClient::mine).toList();
         ownOf = var0;
      }

      return own;
   }

   public static String ownLine(FLPVFactoryOrdersSyncS2CPacket.View var0) {
      long var1 = remainingMs(var0);
      if (var0.kind() >= 2) {
         return var1 < 1000L ? null : (var0.kind() == 3 ? "Аренда " : "Ваш заказ ") + clock(var1);
      } else {
         return var1 > 0L ? "Собирается " + clock(var1) : (var0.note() != null && !var0.note().isEmpty() ? BattleHud.sentence(var0.note()) : "Готово");
      }
   }

   public static String clock(long var0) {
      long var2 = Math.max(0L, var0) / 1000L;
      return var2 / 60L + (var2 % 60L < 10L ? ":0" : ":") + var2 % 60L;
   }

   public static long remainingMs(FLPVFactoryOrdersSyncS2CPacket.View var0) {
      return var0.remainingMs() - (System.currentTimeMillis() - ordersReceivedAtMs);
   }

   public interface ResultListener {
      void onResult(boolean var1, String var2);
   }
}
