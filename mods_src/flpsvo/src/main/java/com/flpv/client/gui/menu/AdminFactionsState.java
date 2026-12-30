package com.flpv.client.gui.menu;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.network.FriendlyByteBuf;

public final class AdminFactionsState {
   private static volatile List<AdminFactionsState.Row> rows = List.of();
   private static final Map<String, List<AdminFactionsState.Member>> MEMBERS = new HashMap<>();
   private static volatile String message = "";
   private static volatile boolean messageOk;
   private static volatile long messageAt;

   private AdminFactionsState() {
   }

   public static List<AdminFactionsState.Row> rows() {
      return rows;
   }

   public static synchronized List<AdminFactionsState.Member> members(String var0) {
      return MEMBERS.getOrDefault(var0, List.of());
   }

   public static String message() {
      return System.currentTimeMillis() - messageAt < 4000L ? message : "";
   }

   public static boolean messageOk() {
      return messageOk;
   }

   public static void receive(int var0, FriendlyByteBuf var1) {
      switch (var0) {
         case 1:
            int var8 = Math.min(var1.readVarInt(), 300);
            ArrayList var9 = new ArrayList(var8);

            for (int var10 = 0; var10 < var8; var10++) {
               var9.add(
                  new AdminFactionsState.Row(
                     var1.readUtf(40),
                     var1.readByte(),
                     var1.readUtf(60),
                     var1.readUtf(20),
                     var1.readUtf(8),
                     var1.readInt(),
                     var1.readInt(),
                     var1.readLong(),
                     var1.readInt(),
                     var1.readUtf(40),
                     var1.readBoolean()
                  )
               );
            }

            rows = List.copyOf(var9);
            break;
         case 2:
            String var2 = var1.readUtf(40);
            int var3 = Math.min(var1.readVarInt(), 80);
            ArrayList var4 = new ArrayList(var3);

            for (int var5 = 0; var5 < var3; var5++) {
               var4.add(new AdminFactionsState.Member(var1.readUtf(40), var1.readUtf(40), var1.readBoolean(), var1.readBoolean()));
            }

            synchronized (AdminFactionsState.class) {
               MEMBERS.put(var2, List.copyOf(var4));
               break;
            }
         case 3:
            messageOk = var1.readBoolean();
            message = var1.readUtf(160);
            messageAt = System.currentTimeMillis();
      }
   }

   public record Member(String uuid, String name, boolean online, boolean leader) {
   }

   public record Row(
      String id, int kind, String name, String tag, String side, int members, int online, long dollars, int materials, String leader, boolean deletable
   ) {
   }
}
