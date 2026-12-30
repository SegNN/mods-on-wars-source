package com.flpv.client.gui.menu;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;

public final class AdminConvoyState {
   private static volatile boolean loaded;
   private static volatile boolean enabled = true;
   private static volatile long serverNowMs;
   private static volatile long receivedAtMs;
   private static volatile int ttlMinutes = 40;
   private static volatile List<AdminConvoyState.Side> sides = List.of();
   private static volatile List<AdminConvoyState.Live> live = List.of();
   private static volatile String message = "";
   private static volatile boolean messageOk;
   private static volatile long messageAt;

   private AdminConvoyState() {
   }

   public static boolean loaded() {
      return loaded;
   }

   public static boolean enabled() {
      return enabled;
   }

   public static int ttlMinutes() {
      return ttlMinutes;
   }

   public static List<AdminConvoyState.Side> sides() {
      return sides;
   }

   public static List<AdminConvoyState.Live> live() {
      return live;
   }

   public static long serverNow() {
      return serverNowMs + (System.currentTimeMillis() - receivedAtMs);
   }

   public static String message() {
      return System.currentTimeMillis() - messageAt < 5000L ? message : "";
   }

   public static boolean messageOk() {
      return messageOk;
   }

   public static AdminConvoyState.Side side(String var0) {
      for (AdminConvoyState.Side var2 : sides) {
         if (var2.id().equals(var0)) {
            return var2;
         }
      }

      return null;
   }

   public static void receive(int var0, FriendlyByteBuf var1) {
      if (var0 == 1) {
         boolean var2 = var1.readBoolean();
         long var3 = var1.readLong();
         int var5 = var1.readVarInt();
         int var6 = Math.min(var1.readVarInt(), 4);
         ArrayList var7 = new ArrayList(var6);

         for (int var8 = 0; var8 < var6; var8++) {
            String var9 = var1.readUtf(8);
            boolean var10 = var1.readBoolean();
            double var11 = var1.readDouble();
            int var13 = Math.min(var1.readVarInt(), 64);
            ArrayList var14 = new ArrayList(var13);

            for (int var15 = 0; var15 < var13; var15++) {
               String var16 = var1.readUtf(32);
               float var17 = var1.readFloat();
               int var18 = Math.min(var1.readVarInt(), 32);
               ArrayList var19 = new ArrayList(var18);

               for (int var20 = 0; var20 < var18; var20++) {
                  var19.add(new AdminConvoyState.Vehicle(var1.readUtf(64), var1.readVarInt(), var1.readVarInt()));
               }

               var14.add(new AdminConvoyState.Klass(var16, var17, List.copyOf(var19)));
            }

            int var24 = Math.min(var1.readVarInt(), 16);
            ArrayList var25 = new ArrayList(var24);

            for (int var26 = 0; var26 < var24; var26++) {
               var25.add(
                  new AdminConvoyState.Spawn(var1.readUtf(32), var1.readBoolean(), var1.readUtf(32), var1.readVarInt(), var1.readLong(), var1.readUtf(8))
               );
            }

            var7.add(new AdminConvoyState.Side(var9, var10, var11, List.copyOf(var14), List.copyOf(var25)));
         }

         int var21 = Math.min(var1.readVarInt(), 64);
         ArrayList var22 = new ArrayList(var21);

         for (int var23 = 0; var23 < var21; var23++) {
            var22.add(
               new AdminConvoyState.Live(
                  var1.readUtf(8),
                  var1.readUtf(8),
                  var1.readUtf(32),
                  var1.readUtf(32),
                  var1.readVarInt(),
                  var1.readVarInt(),
                  var1.readVarInt(),
                  var1.readVarInt(),
                  var1.readVarInt(),
                  var1.readBoolean()
               )
            );
         }

         enabled = var2;
         serverNowMs = var3;
         receivedAtMs = System.currentTimeMillis();
         ttlMinutes = var5;
         sides = List.copyOf(var7);
         live = List.copyOf(var22);
         loaded = true;
      } else if (var0 == 2) {
         messageOk = var1.readBoolean();
         message = var1.readUtf(160);
         messageAt = System.currentTimeMillis();
      }
   }

   public record Klass(String name, float hp, List<AdminConvoyState.Vehicle> vehicles) {
   }

   public record Live(
      String id, String side, String className, String spawn, int ageSeconds, int vehiclesAlive, int vehicles, int botsAlive, int bots, boolean stalled
   ) {
   }

   public record Side(String id, boolean enabled, double intervalHours, List<AdminConvoyState.Klass> classes, List<AdminConvoyState.Spawn> spawns) {
   }

   public record Spawn(String name, boolean enabled, String className, int routePoints, long nextDueMs, String aliveId) {
   }

   public record Vehicle(String model, int slot, int bots) {
   }
}
