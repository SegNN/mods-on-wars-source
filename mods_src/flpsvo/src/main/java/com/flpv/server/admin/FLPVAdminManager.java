package com.flpv.server.admin;

import com.flpv.FLPV;
import com.flpv.apps.FLPVBank;
import com.flpv.data.FLPVTeam;
import com.flpv.donate.FLPVDonate;
import com.flpv.economy.FLPVMaterials;
import com.flpv.network.FLPVNetwork;
import com.flpv.network.OpenAdminPanelS2CPacket;
import com.flpv.server.FLPVAuthStorage;
import com.flpv.server.FLPVBackendClient;
import com.flpv.server.FLPVTeams;
import com.flpv.server.FLPVUserDataManager;
import io.netty.buffer.Unpooled;
import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.server.ServerLifecycleHooks;

public final class FLPVAdminManager {
   private FLPVAdminManager() {
   }

   public static void openAdminPanel(ServerPlayer var0) {
      if (var0 != null && var0.hasPermissions(2)) {
         try {
            ArrayList var1 = new ArrayList();
            HashSet var2 = new HashSet();
            MinecraftServer var3 = ServerLifecycleHooks.getCurrentServer();
            if (var3 != null) {
               for (ServerPlayer var5 : var3.getPlayerList().getPlayers()) {
                  if (var5 != null && var5.getGameProfile() != null) {
                     String var6 = var5.getGameProfile().getName();
                     if (var6 != null && !var6.isEmpty()) {
                        var2.add(var6.toLowerCase(Locale.ROOT));
                        FLPVUserDataManager.UserData var7 = null;

                        try {
                           var7 = FLPVUserDataManager.getUserData(var5.getUUID(), var6);
                        } catch (Throwable var14) {
                           FLPV.LOGGER.warn("[FLPVAdminManager] Failed to load data for online player " + var6, var14);
                        }

                        var1.add(buildSummary(var6, var5.getUUID() != null ? var5.getUUID().toString() : "", var7, true));
                     }
                  }
               }
            }

            File var16 = new File("player_inventories");
            if (var16.exists() && var16.isDirectory()) {
               File[] var17 = var16.listFiles((var0x, var1x) -> var1x.endsWith(".json") && !var1x.endsWith("_loadouts.json"));
               if (var17 != null) {
                  for (File var9 : var17) {
                     if (var9 != null) {
                        String var10 = var9.getName().replace(".json", "");
                        if (!var2.contains(var10.toLowerCase(Locale.ROOT))) {
                           var2.add(var10.toLowerCase(Locale.ROOT));
                           FLPVUserDataManager.UserData var11 = null;

                           try {
                              var11 = FLPVUserDataManager.getUserData(null, var10);
                           } catch (Throwable var13) {
                              FLPV.LOGGER.warn("[FLPVAdminManager] Failed to load data for offline player " + var10, var13);
                           }

                           var1.add(buildSummary(var10, "", var11, false));
                        }
                     }
                  }
               }
            }

            FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var0), new OpenAdminPanelS2CPacket(fitPayload(var1)));
         } catch (Throwable var15) {
            FLPV.LOGGER.error("[FLPVAdminManager] Failed to open admin panel for " + var0.getGameProfile().getName(), var15);
         }
      }
   }

   static List<OpenAdminPanelS2CPacket.AdminPlayerSummary> fitPayload(List<OpenAdminPanelS2CPacket.AdminPlayerSummary> var0) {
      ArrayList var1 = new ArrayList(var0);

      while (!var1.isEmpty()) {
         FriendlyByteBuf var2 = new FriendlyByteBuf(Unpooled.buffer());

         try {
            OpenAdminPanelS2CPacket.encode(new OpenAdminPanelS2CPacket(var1), var2);
            if (var2.writerIndex() <= 950000) {
               break;
            }
         } finally {
            var2.release();
         }

         int var3 = (int)(var1.size() * 0.9);
         if (var3 == var1.size()) {
            var3--;
         }

         var1 = new ArrayList(var1.subList(0, var3));
      }

      if (var1.size() < var0.size()) {
         FLPV.LOGGER.warn("[FLPVAdminManager] admin panel: {} of {} players sent (payload limit)", var1.size(), var0.size());
      }

      return var1;
   }

   private static OpenAdminPanelS2CPacket.AdminPlayerSummary buildSummary(String var0, String var1, FLPVUserDataManager.UserData var2, boolean var3) {
      ArrayList var4 = new ArrayList();
      if (var2 != null && var2.inventory != null) {
         for (FLPVUserDataManager.ItemData var6 : var2.inventory) {
            if (var6 != null && var6.name != null && !var6.name.isEmpty()) {
               var4.add(
                  new OpenAdminPanelS2CPacket.AdminItemData(
                     var6.name,
                     var6.rarity != null ? var6.rarity : "COMMON",
                     var6.type != null ? var6.type : "Снаряжение",
                     var6.patchId != null ? var6.patchId : "",
                     Math.max(1, var6.count)
                  )
               );
            }
         }
      }

      int var15 = var2 != null ? var2.dollars : 0;
      int var16 = var2 != null ? Math.max(0, var2.materials) : 0;
      int var7 = var2 != null ? var2.coins : 0;
      int var8 = var2 != null ? var2.kills : 0;
      int var9 = var2 != null ? var2.deaths : 0;
      int var10 = var2 != null ? var2.wins : 0;
      int var11 = var2 != null ? var2.playtimeSeconds : 0;
      String var12 = "";

      try {
         if (var3 && var1 != null && !var1.isEmpty()) {
            FLPVTeam var13 = FLPVTeams.teamOf(UUID.fromString(var1));
            if (var13 != null && var13.isPlayable()) {
               var12 = var13.name();
            }
         }
      } catch (Throwable var14) {
      }

      boolean var17 = var2 != null && var2.elite;
      return new OpenAdminPanelS2CPacket.AdminPlayerSummary(
         var0 != null ? var0 : "Unknown", var1 != null ? var1 : "", var15, var16, var7, var8, var9, var10, var11, var3, var17, var12, var4
      );
   }

   private static FLPVLogTypes.Type adminType(String var0) {
      String var1 = var0 == null ? "" : var0.toUpperCase(Locale.ROOT);
      return !var1.endsWith("_DOLLARS") && !var1.endsWith("_MATERIALS") && !var1.endsWith("_COINS")
         ? FLPVLogTypes.Type.ADMIN_ACTION
         : FLPVLogTypes.Type.ADMIN_MONEY;
   }

   private static long adminAmount(String var0, FLPVUserDataManager.UserData var1, int var2, int var3, int var4) {
      String var5 = var0 == null ? "" : var0.toUpperCase(Locale.ROOT);
      if (var5.endsWith("_DOLLARS")) {
         return (long)var1.dollars - var2;
      } else if (var5.endsWith("_MATERIALS")) {
         return (long)var1.materials - var3;
      } else {
         return var5.endsWith("_COINS") ? (long)var1.coins - var4 : 0L;
      }
   }

   private static String adminCurrency(String var0) {
      String var1 = var0 == null ? "" : var0.toUpperCase(Locale.ROOT);
      return var1.endsWith("_DOLLARS") ? "$" : (var1.endsWith("_MATERIALS") ? "троф" : (var1.endsWith("_COINS") ? "FP" : ""));
   }

   private static String adminDelta(String var0, FLPVUserDataManager.UserData var1, int var2, int var3, int var4) {
      String var5 = var0 == null ? "" : var0.toUpperCase(Locale.ROOT);
      if (var5.endsWith("_DOLLARS")) {
         return ". Было " + var2 + " $, стало " + var1.dollars + " $.";
      } else if (var5.endsWith("_MATERIALS")) {
         return ". Было " + var3 + " троф., стало " + var1.materials + " троф.";
      } else {
         return var5.endsWith("_COINS") ? ". Было " + var4 + " FP, стало " + var1.coins + " FP." : ".";
      }
   }

   private static String actionTitle(String var0) {
      if (var0 == null) {
         return "?";
      } else {
         String var1 = var0.toUpperCase(Locale.ROOT);

         return switch (var1) {
            case "ADD_DOLLARS" -> "выдал доллары";
            case "REMOVE_DOLLARS" -> "забрал доллары";
            case "SET_DOLLARS" -> "установил доллары";
            case "ADD_MATERIALS" -> "выдал трофеи";
            case "REMOVE_MATERIALS" -> "забрал трофеи";
            case "SET_MATERIALS" -> "установил трофеи";
            case "ADD_COINS" -> "выдал FP coin";
            case "REMOVE_COINS" -> "забрал FP coin";
            case "SET_COINS" -> "установил FP coin";
            case "DELETE_ITEM" -> "удалил предмет";
            case "TOGGLE_SSO" -> "права ССО";
            case "GIVE_CUSTOM_PATCH" -> "выдал нашивку";
            case "GIVE_CASE" -> "выдал кейс";
            case "GIVE_ITEM" -> "выдал предмет";
            default -> var0;
         };
      }
   }

   public static void handleAdminAction(ServerPlayer var0, String var1, String var2, String var3, int var4) {
      if (var0 != null && !var0.hasPermissions(2)) {
         FLPVSuspicion.report(var0, "пакеты", "админ-пакет без прав", var2 + (var1 == null ? "" : " → " + var1));
      } else if (var0 != null && var1 != null && !var1.isEmpty()) {
         if (FLPVAuthStorage.isAuthenticated(var0.getUUID())) {
            if (var3 == null || var3.length() <= 64) {
               if (var4 < 0) {
                  var4 = 0;
               }

               synchronized (FLPVUserDataManager.class) {
                  FLPVUserDataManager.UserData var6 = FLPVUserDataManager.getUserData(null, var1);
                  if (var6 == null) {
                     return;
                  }

                  int var7 = var6.dollars;
                  int var8 = var6.materials;
                  int var9 = var6.coins;
                  if (var2 != null && var2.toUpperCase(Locale.ROOT).endsWith("_DOLLARS")) {
                     FLPVBank.note(var1, "Изменение администратором");
                  }

                  if ("DELETE_ITEM".equalsIgnoreCase(var2)) {
                     if (var3 != null && !var3.isEmpty() && var6.inventory != null) {
                        var6.inventory.removeIf(var1x -> var1x.name != null && var1x.name.equalsIgnoreCase(var3));
                     }
                  } else if ("ADD_COINS".equalsIgnoreCase(var2)) {
                     var6.coins = (int)Math.max(0L, Math.min(2147483647L, (long)var6.coins + var4));
                  } else if ("REMOVE_COINS".equalsIgnoreCase(var2)) {
                     var6.coins = (int)Math.max(0L, Math.min(2147483647L, (long)var6.coins - var4));
                  } else if ("SET_COINS".equalsIgnoreCase(var2)) {
                     var6.coins = Math.max(0, var4);
                  } else if ("ADD_DOLLARS".equalsIgnoreCase(var2)) {
                     var6.dollars = (int)Math.max(0L, Math.min(2147483647L, (long)var6.dollars + var4));
                  } else if ("REMOVE_DOLLARS".equalsIgnoreCase(var2)) {
                     var6.dollars = (int)Math.max(0L, Math.min(2147483647L, (long)var6.dollars - var4));
                  } else if ("SET_DOLLARS".equalsIgnoreCase(var2)) {
                     var6.dollars = Math.max(0, var4);
                  } else if ("ADD_MATERIALS".equalsIgnoreCase(var2)) {
                     var6.materials = (int)Math.max(0L, Math.min(10000L, (long)Math.max(0, var6.materials) + var4));
                  } else if ("REMOVE_MATERIALS".equalsIgnoreCase(var2)) {
                     var6.materials = (int)Math.max(0L, Math.min(10000L, (long)Math.max(0, var6.materials) - var4));
                  } else if ("SET_MATERIALS".equalsIgnoreCase(var2)) {
                     var6.materials = Math.max(0, Math.min(10000, var4));
                  } else if ("TOGGLE_SSO".equalsIgnoreCase(var2)) {
                     var6.elite = var4 == 1;
                     var6.eliteUntil = 0L;
                     var6.ssoOff = false;
                     ServerPlayer var10 = var0.server.getPlayerList().getPlayerByName(var1);
                     if (var10 != null) {
                        FLPVDonate.applyRuntime(var10, var6);
                     }
                  } else if ("GIVE_ITEM".equalsIgnoreCase(var2) && var3 != null && !var3.isEmpty() && var6.inventory != null && var6.inventory.size() < 500) {
                     var6.inventory.add(new FLPVUserDataManager.ItemData(var3, "COVERT", "Снаряжение", null, null, Math.max(1, var4)));
                  }

                  FLPVUserDataManager.saveUserData(var1, var6);
                  FLPVBackendClient.syncUserDataAsync(var1, var6);
                  FLPVActionLog.log(
                     adminType(var2),
                     var0.getGameProfile().getName(),
                     var1,
                     "Админ "
                        + var0.getGameProfile().getName()
                        + " "
                        + actionTitle(var2)
                        + " у игрока "
                        + var1
                        + (var3 != null && !var3.isEmpty() ? ": " + var3 : "")
                        + (var4 != 0 ? " (" + var4 + ")" : "")
                        + adminDelta(var2, var6, var7, var8, var9),
                     adminAmount(var2, var6, var7, var8, var9),
                     adminCurrency(var2)
                  );
                  MinecraftServer var14 = ServerLifecycleHooks.getCurrentServer();
                  if (var14 != null) {
                     ServerPlayer var11 = var14.getPlayerList().getPlayerByName(var1);
                     if (var11 != null) {
                        FLPVUserDataManager.triggerSync(var11);
                        FLPVMaterials.sync(var11);
                     }
                  }
               }

               openAdminPanel(var0);
            }
         }
      }
   }
}
