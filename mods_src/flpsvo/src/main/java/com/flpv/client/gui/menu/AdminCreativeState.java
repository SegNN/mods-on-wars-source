package com.flpv.client.gui.menu;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.network.FriendlyByteBuf;

public final class AdminCreativeState {
   private static volatile List<AdminCreativeState.Session> sessions = List.of();
   private static volatile boolean loaded;
   private static final Map<Integer, List<AdminCreativeState.Line>> LINES = new HashMap<>();

   private AdminCreativeState() {
   }

   public static List<AdminCreativeState.Session> sessions() {
      return sessions;
   }

   public static boolean loaded() {
      return loaded;
   }

   public static synchronized List<AdminCreativeState.Line> lines(int var0) {
      return LINES.get(var0);
   }

   public static void receive(int var0, FriendlyByteBuf var1) {
      if (var0 == 1) {
         int var2 = var1.readVarInt();
         ArrayList var3 = new ArrayList(var2);

         for (int var4 = 0; var4 < var2; var4++) {
            var3.add(
               new AdminCreativeState.Session(
                  var1.readVarInt(),
                  var1.readUtf(40),
                  var1.readLong(),
                  var1.readLong(),
                  var1.readBoolean(),
                  var1.readUtf(80),
                  var1.readVarInt(),
                  var1.readVarInt(),
                  var1.readVarInt()
               )
            );
         }

         sessions = List.copyOf(var3);
         loaded = true;
      } else if (var0 == 2) {
         int var8 = var1.readVarInt();
         int var9 = var1.readVarInt();
         ArrayList var10 = new ArrayList(var9);

         for (int var5 = 0; var5 < var9; var5++) {
            var10.add(new AdminCreativeState.Line(var1.readLong(), var1.readUtf(8), var1.readUtf(120), var1.readUtf(80), var1.readVarInt()));
         }

         synchronized (AdminCreativeState.class) {
            LINES.put(var8, List.copyOf(var10));
         }
      }
   }

   public record Line(long time, String kind, String item, String name, int count) {
   }

   public record Session(int id, String name, long start, long end, boolean open, String how, int take, int drop, int gone) {
   }
}
