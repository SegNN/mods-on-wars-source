package com.flpv.client.kpk.app;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;

public final class SupplierState {
   static boolean canOrder;
   static String buyerTitle = "";
   static String reason = "";
   static long dollars;
   static int materials;
   static final List<SupplierState.Entry> CATALOG = new ArrayList<>();
   static boolean catalogKnown;
   static List<SupplierState.OrderInfo> orders = List.of();
   private static volatile List<SupplierState.Mark> marks = List.of();
   static String toast = "";
   static boolean toastOk;
   static long toastAt;

   private SupplierState() {
   }

   public static List<SupplierState.Mark> marks() {
      return marks;
   }

   public static int activeOrders() {
      int var0 = 0;

      for (SupplierState.OrderInfo var2 : orders) {
         if (var2.state().equals("PENDING") || var2.state().equals("WORLD")) {
            var0++;
         }
      }

      return var0;
   }

   public static void clearAll() {
      marks = List.of();
      orders = List.of();
      catalogKnown = false;
      CATALOG.clear();
      canOrder = false;
   }

   static void receive(int var0, FriendlyByteBuf var1) {
      switch (var0) {
         case 1:
            canOrder = var1.readBoolean();
            buyerTitle = var1.readUtf(60);
            reason = var1.readUtf(120);
            dollars = var1.readLong();
            materials = var1.readInt();
            int var8 = var1.readVarInt();
            ArrayList var10 = new ArrayList();

            for (int var12 = 0; var12 < var8; var12++) {
               var10.add(
                  new SupplierState.Entry(
                     var1.readUtf(80),
                     var1.readUtf(16),
                     var1.readUtf(60),
                     var1.readUtf(80),
                     var1.readUtf(700),
                     var1.readInt(),
                     var1.readInt(),
                     var1.readInt(),
                     var1.readInt(),
                     var1.readInt()
                  )
               );
            }

            CATALOG.clear();
            CATALOG.addAll(var10);
            catalogKnown = true;
            break;
         case 2:
            int var7 = var1.readVarInt();
            ArrayList var9 = new ArrayList();

            for (int var11 = 0; var11 < var7; var11++) {
               var9.add(
                  new SupplierState.Mark(
                     var1.readInt(), var1.readFloat(), var1.readFloat(), var1.readFloat(), var1.readByte(), var1.readUtf(8), var1.readByte()
                  )
               );
            }

            marks = var9;
            break;
         case 3:
            int var2 = var1.readVarInt();
            ArrayList var3 = new ArrayList();
            long var4 = System.currentTimeMillis();

            for (int var6 = 0; var6 < var2; var6++) {
               var3.add(
                  new SupplierState.OrderInfo(var1.readInt(), var1.readUtf(12), var1.readLong(), var1.readUtf(8), var1.readInt(), var1.readUtf(60), var4)
               );
            }

            orders = var3;
            break;
         case 4:
            toastOk = var1.readBoolean();
            toast = var1.readUtf(200);
            toastAt = System.currentTimeMillis();
      }
   }

   record Entry(String id, String category, String name, String itemId, String nbt, int count, int priceD, int priceM, int stock, int priceQ) {
   }

   public record Mark(int id, float x, float y, float z, int kind, String cell, int tier) {
   }

   record OrderInfo(int id, String state, long eta, String cell, int items, String title, long at) {
   }
}
