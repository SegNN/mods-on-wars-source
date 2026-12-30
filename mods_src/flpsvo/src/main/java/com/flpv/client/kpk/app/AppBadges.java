package com.flpv.client.kpk.app;

public final class AppBadges {
   private AppBadges() {
   }

   public static int messenger() {
      return MessengerState.badge;
   }

   public static int supplies() {
      return SupplierState.activeOrders();
   }

   public static void reset() {
      SupplierState.clearAll();
      MessengerState.badge = 0;
   }
}
