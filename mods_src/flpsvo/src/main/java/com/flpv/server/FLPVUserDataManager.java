package com.flpv.server;

import com.flpv.FLPV;
import com.flpv.apps.FLPVBank;
import com.flpv.apps.FLPVJson;
import com.flpv.config.FLPVConfig;
import com.flpv.diag.FLPVDiag;
import com.flpv.donate.FLPVTopDonors;
import com.flpv.economy.FLPVMaterials;
import com.flpv.gunskin.FLPVGunSkins;
import com.flpv.loadout.FLPVLoadoutManager;
import com.flpv.network.FLPVNetwork;
import com.flpv.network.FLPVSyncUserDataPacket;
import com.flpv.network.SyncCustomPatchS2CPacket;
import com.flpv.network.SyncWeaponTechS2CPacket;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.tech.FLPVWeaponTechRegistry;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.server.ServerLifecycleHooks;

public final class FLPVUserDataManager {
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static final Map<String, FLPVUserDataManager.UserData> USER_DATA = new ConcurrentHashMap<>();
   private static final Map<UUID, String> UUID_TO_NAME = new ConcurrentHashMap<>();
   private static final Map<String, Long> LAST_LOAD_TIME = new ConcurrentHashMap<>();
   private static final Map<String, Long> FILE_ASKED = new ConcurrentHashMap<>();
   private static Path dataDir;
   private static boolean loaded = false;
   private static boolean florenkaForceResetDone = false;
   public static final String GRANT_WEAPON_SKIN = "weapon_skin";
   public static final String GRANT_DOLLARS = "dollars";
   public static final int MAX_DELIVERED_GRANTS = 200;
   public static final long MAX_GRANT_DOLLARS = 1000000L;
   private static final Pattern SAFE_KEY = Pattern.compile("^(?!\\.)(?!.*\\.\\.)[a-z0-9_.-]{1,32}$");
   private static final Map<String, String> LAST_LOGGED_STATE = new ConcurrentHashMap<>();
   private static final Map<String, String> LAST_SAVED_JSON = new ConcurrentHashMap<>();
   private static final Map<String, String> UNSAVED = new ConcurrentHashMap<>();
   private static final Map<String, Object> FILE_TURN = new ConcurrentHashMap<>();
   private static final Map<String, Long> LAST_PROFILE_FETCH = new ConcurrentHashMap<>();
   private static final Map<String, Long> PROFILE_APPLIED = new ConcurrentHashMap<>();
   private static final long PROFILE_FETCH_COOLDOWN_MS = 15000L;
   public static final Map<String, Long> LAST_SYNC_DONE = new ConcurrentHashMap<>();
   public static boolean testIgnoreProfileSync;
   private static final Map<UUID, long[]> LAST_SYNC = new ConcurrentHashMap<>();
   private static final Map<String, Long> LAST_PLAYTIME_SAVE = new ConcurrentHashMap<>();
   private static final Map<String, Long> LAST_SAVE_PRINT = new ConcurrentHashMap<>();
   private static final Map<String, Long> PATCHES_SENT = new ConcurrentHashMap<>();
   private static final long RESYNC_MS = 60000L;

   private FLPVUserDataManager() {
   }

   public static String safeKey(String var0) {
      String var1 = var0 == null ? "unknown" : var0.toLowerCase(Locale.ROOT);
      if (SAFE_KEY.matcher(var1).matches()) {
         return var1;
      } else {
         try {
            byte[] var2 = MessageDigest.getInstance("SHA-256").digest(var1.getBytes(StandardCharsets.UTF_8));
            StringBuilder var3 = new StringBuilder("x_");

            for (int var4 = 0; var4 < 12; var4++) {
               var3.append(String.format("%02x", var2[var4]));
            }

            return var3.toString();
         } catch (NoSuchAlgorithmException var5) {
            return "x_invalid";
         }
      }
   }

   public static Path dataDir() {
      return dataDir;
   }

   public static synchronized void init() {
      try {
         dataDir = Path.of("player_inventories");
         if (!Files.exists(dataDir)) {
            Files.createDirectories(dataDir);
         }

         FLPVLoadoutManager.wipeAllSavedLoadouts();
         loaded = true;
      } catch (Exception var1) {
         FLPV.LOGGER.error("Failed to initialize FLPV user data manager", var1);
         loaded = false;
      }
   }

   public static FLPVUserDataManager.UserData getUserData(UUID var0, String var1) {
      if (var1 == null && var0 != null) {
         var1 = UUID_TO_NAME.get(var0);
      }

      if (var1 == null) {
         try {
            ServerPlayer var2 = ServerLifecycleHooks.getCurrentServer().getPlayerList().getPlayer(var0);
            if (var2 != null) {
               var1 = var2.getGameProfile().getName();
            }
         } catch (Exception var11) {
         }
      }

      if (var1 == null) {
         var1 = var0 != null ? var0.toString() : "unknown";
      }

      if (var0 != null) {
         UUID_TO_NAME.put(var0, safeKey(var1));
      }

      String var12 = safeKey(var1);
      long var3 = System.nanoTime();
      Long var5 = FILE_ASKED.get(var12);
      if (var5 != null && var3 - var5 < 1000000000L) {
         FLPVUserDataManager.UserData var6 = USER_DATA.get(var12);
         if (var6 != null) {
            return var6;
         }
      }

      FILE_ASKED.put(var12, var3);
      long var13 = dataDir.resolve(var12 + ".json").toFile().lastModified();
      long var8 = LAST_LOAD_TIME.getOrDefault(var12, 0L);
      if (var13 <= var8 && USER_DATA.containsKey(var12)) {
         return USER_DATA.get(var12);
      } else {
         FLPVUserDataManager.UserData var10 = loadOrCreate(var12);
         USER_DATA.put(var12, var10);
         FLPVBank.seed(var12, var10.dollars);
         FLPVDiag.seed(var12, var10);
         LAST_LOAD_TIME.put(var12, var13 > 0L ? var13 : System.currentTimeMillis());
         return var10;
      }
   }

   private static FLPVUserDataManager.UserData loadOrCreate(String var0) {
      if (loaded && dataDir != null) {
         Path var1 = dataDir.resolve(safeKey(var0) + ".json");
         if (Files.exists(var1)) {
            try (BufferedReader var2 = Files.newBufferedReader(var1, StandardCharsets.UTF_8)) {
               FLPVUserDataManager.UserData var3 = (FLPVUserDataManager.UserData)GSON.fromJson(var2, FLPVUserDataManager.UserData.class);
               if (var3 != null) {
                  if (var3.inventory == null) {
                     var3.inventory = new ArrayList<>();
                  }

                  if (var3.equippedItems == null) {
                     var3.equippedItems = new ArrayList<>();
                  }

                  if (var3.equippedWeapons == null) {
                     var3.equippedWeapons = new ArrayList<>();
                  }

                  if (var3.equippedAttachments == null) {
                     var3.equippedAttachments = new ArrayList<>();
                  }

                  if (var3.unlockedWeaponNodes == null) {
                     var3.unlockedWeaponNodes = new HashSet<>();
                  }

                  if (!var3.profileWipedV6) {
                     var3.coins = 0;
                     var3.dollars = 0;
                     var3.level = 1;
                     var3.matchesPlayed = 0;
                     var3.kills = 0;
                     var3.deaths = 0;
                     var3.wins = 0;
                     var3.playtimeSeconds = 0;
                     var3.unlockedWeaponNodes.clear();
                     var3.unlockedWeaponNodes.add("start");
                     var3.unlockedWeaponNodes.add("center_hub");
                     var3.unlockedWeaponNodes.add("rf_hub");
                     var3.unlockedWeaponNodes.add("nato_hub");
                     var3.unlockedWeaponNodes.addAll(FLPVWeaponTechRegistry.getDefaultUnlockedNodeIds());
                     var3.profileWipedV6 = true;
                     var3.profileWipedV5 = true;
                     var3.profileWipedV4 = true;
                     var3.armoryWipedV3 = true;
                     saveUserData(var0, var3);
                  } else {
                     var3.unlockedWeaponNodes.add("start");
                     var3.unlockedWeaponNodes.add("center_hub");
                     var3.unlockedWeaponNodes.add("rf_hub");
                     var3.unlockedWeaponNodes.add("nato_hub");
                     var3.unlockedWeaponNodes.addAll(FLPVWeaponTechRegistry.getDefaultUnlockedNodeIds());
                  }

                  if (var3.inventory.isEmpty()) {
                     var3.inventory.add(new FLPVUserDataManager.ItemData("Дефолтный нож", "COMMON", "Нож", null, "", 1));
                  }

                  if (!var3.playtimeWipedV73) {
                     var3.playtimeSeconds = 0;
                     var3.playtimeWipedV73 = true;
                     saveUserData(var0, var3);
                  }

                  if ("florenka".equalsIgnoreCase(var0) && !var3.florenkaReset) {
                     var3.coins = 0;
                     var3.florenkaReset = true;
                     florenkaForceResetDone = true;
                     saveUserData(var0, var3);
                  }

                  return var3;
               }
            } catch (Exception var8) {
               FLPV.LOGGER.error("Failed to load user data for " + var0, var8);

               try {
                  Files.move(var1, dataDir.resolve(safeKey(var0) + ".json.corrupt-" + System.currentTimeMillis()), StandardCopyOption.REPLACE_EXISTING);
               } catch (Exception var5) {
                  FLPV.LOGGER.error("Could not back up corrupt profile of " + var0, var5);
               }
            }
         }

         FLPVUserDataManager.UserData var9 = createDefault(var0);
         saveUserData(var0, var9);
         return var9;
      } else {
         return createDefault(var0);
      }
   }

   private static FLPVUserDataManager.UserData createDefault(String var0) {
      FLPVUserDataManager.UserData var1 = new FLPVUserDataManager.UserData();
      if ("florenka".equalsIgnoreCase(var0)) {
         var1.florenkaReset = true;
      }

      var1.coins = 0;
      var1.dollars = 0;
      var1.level = 1;
      var1.armoryWipedV3 = true;
      var1.profileWipedV4 = true;
      var1.profileWipedV5 = true;
      var1.profileWipedV6 = true;
      var1.playtimeWipedV73 = true;
      if (var1.unlockedWeaponNodes == null) {
         var1.unlockedWeaponNodes = new HashSet<>();
      }

      var1.unlockedWeaponNodes.add("start");
      var1.unlockedWeaponNodes.add("center_hub");
      var1.unlockedWeaponNodes.add("rf_hub");
      var1.unlockedWeaponNodes.add("nato_hub");
      var1.unlockedWeaponNodes.addAll(FLPVWeaponTechRegistry.getDefaultUnlockedNodeIds());
      var1.inventory.add(new FLPVUserDataManager.ItemData("Дефолтный нож", "COMMON", "Нож", null, "", 1));
      return var1;
   }

   public static void saveUserData(UUID var0) {
      String var1 = UUID_TO_NAME.get(var0);
      if (var1 == null && var0 != null) {
         try {
            ServerPlayer var2 = ServerLifecycleHooks.getCurrentServer().getPlayerList().getPlayer(var0);
            if (var2 != null) {
               var1 = safeKey(var2.getGameProfile().getName());
               UUID_TO_NAME.put(var0, var1);
            }
         } catch (Exception var3) {
         }
      }

      if (var1 != null) {
         FLPVUserDataManager.UserData var4 = USER_DATA.get(var1);
         if (var4 != null) {
            saveUserData(var1, var4);
         }
      }
   }

   public static synchronized void saveUserData(UUID var0, FLPVUserDataManager.UserData var1) {
      String var2 = UUID_TO_NAME.get(var0);
      if (var2 == null && var0 != null) {
         try {
            ServerPlayer var3 = ServerLifecycleHooks.getCurrentServer().getPlayerList().getPlayer(var0);
            if (var3 != null) {
               var2 = safeKey(var3.getGameProfile().getName());
               UUID_TO_NAME.put(var0, var2);
            }
         } catch (Exception var4) {
         }
      }

      if (var2 != null) {
         saveUserData(var2, var1);
      }
   }

   private static void logInventoryState(String var0, FLPVUserDataManager.UserData var1) {
      String var2 = safeKey(var0);
      StringBuilder var3 = new StringBuilder();
      var3.append("coins:").append(var1.coins).append(";items:");

      for (FLPVUserDataManager.ItemData var5 : var1.inventory) {
         var3.append(var5.name).append("x").append(var5.count).append(",");
      }

      String var13 = var3.toString();
      String var14 = LAST_LOGGED_STATE.get(var2);
      if (!var13.equals(var14)) {
         LAST_LOGGED_STATE.put(var2, var13);

         try {
            Path var6 = Path.of("inventory_logs");
            Path var7 = var6.resolve(var2 + ".log");
            String var8 = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
            StringBuilder var9 = new StringBuilder();
            var9.append("[").append(var8).append("] Coins: ").append(var1.coins).append(", Level: ").append(var1.level).append(", Inventory: [");

            for (int var10 = 0; var10 < var1.inventory.size(); var10++) {
               FLPVUserDataManager.ItemData var11 = var1.inventory.get(var10);
               var9.append(var11.name).append(" (x").append(var11.count).append(")");
               if (var10 < var1.inventory.size() - 1) {
                  var9.append(", ");
               }
            }

            var9.append("]");
            FLPVJson.append(var7, var9.toString());
         } catch (Exception var12) {
            FLPV.LOGGER.error("Failed to write inventory log for " + var0, var12);
         }
      }
   }

   public static synchronized void saveUserData(String var0, FLPVUserDataManager.UserData var1) {
      save(var0, var1, false);
   }

   public static synchronized boolean saveUserDataChecked(String var0, FLPVUserDataManager.UserData var1) {
      return save(var0, var1, true);
   }

   public static boolean flush(String var0) {
      String var1 = safeKey(var0);
      synchronized (FILE_TURN.computeIfAbsent(var1, var0x -> new Object())) {
         String var3 = UNSAVED.remove(var1);
         if (var3 == null) {
            return true;
         } else {
            boolean var10000;
            try {
               writeProfile(var1, var3);
               var10000 = true;
            } catch (Exception var6) {
               LAST_SAVED_JSON.remove(var1);
               FLPV.LOGGER.error("Failed to save user data for " + var1, var6);
               return false;
            }

            return var10000;
         }
      }
   }

   public static void flushAll() {
      for (String var1 : new ArrayList<>(UNSAVED.keySet())) {
         flush(var1);
      }
   }

   private static void writeProfile(String var0, String var1) throws IOException {
      Path var2 = dataDir.resolve(var0 + ".json");
      Path var3 = dataDir.resolve(var0 + ".json.tmp");

      try {
         Files.writeString(var3, var1, StandardCharsets.UTF_8);
         LAST_LOAD_TIME.put(var0, var3.toFile().lastModified());
         Files.move(var3, var2, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
      } catch (IOException var7) {
         try {
            Files.deleteIfExists(var3);
         } catch (Exception var6) {
         }

         throw var7;
      }
   }

   private static boolean save(String var0, FLPVUserDataManager.UserData var1, boolean var2) {
      if (loaded && dataDir != null) {
         String var3 = safeKey(var0);
         FLPVBank.observe(var3, var1.dollars);
         FLPVDiag.money(var3, var1);
         Path var4 = dataDir.resolve(var3 + ".json");

         try {
            String var5 = GSON.toJson(var1);
            if (var5.equals(LAST_SAVED_JSON.get(var3))) {
               if (var2) {
                  if (flush(var3) && Files.exists(var4)) {
                     return true;
                  }
               } else if (UNSAVED.containsKey(var3) || Files.exists(var4)) {
                  return true;
               }
            }

            LAST_SAVED_JSON.put(var3, var5);
            boolean var6 = UNSAVED.put(var3, var5) != null;
            if (var2) {
               if (!flush(var3)) {
                  return false;
               }
            } else if (!var6) {
               FLPVJson.later(() -> flush(var3));
            }

            logInventoryState(var3, var1);
            FLPVWalletOutbox.note(var0, var1);
            return true;
         } catch (Exception var7) {
            FLPV.LOGGER.error("Failed to save user data for " + var0, var7);
            return false;
         }
      } else {
         return false;
      }
   }

   public static int mergeBalance(int var0, int var1, int var2) {
      long var3 = var0 + ((long)var1 - var2);
      return (int)Math.max(0L, Math.min(2147483647L, var3));
   }

   public static int applyRemoteDelta(int var0, int var1, int var2) {
      long var3 = var0 + ((long)var1 - var2);
      return (int)Math.max(0L, Math.min(2147483647L, var3));
   }

   public static int mergeRemoteCoins(String var0, int var1, int var2, int var3, int var4) {
      if (var3 < 0) {
         return Math.max(var1, mergeBalance(var2, var1, var4));
      } else if (var2 < var3) {
         FLPV.LOGGER
            .warn("[FLPVUserDataManager] {}: the database has {} FP < last known {} FP: the balance {} FP is kept", new Object[]{var0, var2, var3, var1});
         return var1;
      } else {
         return applyRemoteDelta(var1, var2, var3);
      }
   }

   public static int lastKnownCoinsAfterSync(int var0, int var1) {
      return var0 < 0 ? var0 : Math.max(var0, var1);
   }

   public static String coinSpendRefusal(ServerPlayer var0, FLPVUserDataManager.UserData var1) {
      if (var0 != null && var1 != null && !testIgnoreProfileSync && var1.coins > 0 && var1.lastKnownRemoteCoins < 0) {
         try {
            if (!(Boolean)FLPVConfig.PROFILE_API_ENABLED.get()) {
               return null;
            }
         } catch (Throwable var3) {
            return null;
         }

         refreshCoinsFromProfileApi(var0, false);
         return "Баланс FP ещё не сверен с сайтом: подождите несколько секунд и повторите.";
      } else {
         return null;
      }
   }

   public static void persistAfterSync(String var0, FLPVUserDataManager.UserData var1) {
      if (var0 != null && var1 != null) {
         if (USER_DATA.get(safeKey(var0)) == var1) {
            saveUserData(var0, var1);
         }
      }
   }

   public static boolean isProfileSyncPending(String var0) {
      if (testIgnoreProfileSync) {
         return false;
      } else {
         try {
            if (!(Boolean)FLPVConfig.PROFILE_API_ENABLED.get()) {
               return false;
            }
         } catch (Throwable var4) {
            return false;
         }

         String var1 = safeKey(var0);
         long var2 = LAST_PROFILE_FETCH.getOrDefault(var1, 0L);
         return var2 == 0L ? false : PROFILE_APPLIED.getOrDefault(var1, 0L) < var2 && System.currentTimeMillis() - var2 < 20000L;
      }
   }

   public static void refreshCoinsFromProfileApi(ServerPlayer var0, boolean var1) {
      if (var0 != null && (Boolean)FLPVConfig.PROFILE_API_ENABLED.get()) {
         String var2 = var0.getGameProfile().getName();
         String var3 = safeKey(var2);
         long var4 = System.currentTimeMillis();
         if (var1 || var4 - LAST_PROFILE_FETCH.getOrDefault(var3, 0L) >= 15000L) {
            LAST_PROFILE_FETCH.put(var3, var4);
            FLPVUserDataManager.UserData var6 = getUserData(var0.getUUID(), var2);
            int var7 = var6.coins;
            int var8 = var6.dollars;
            CompletableFuture.<FLPVUserDataManager.UserData>supplyAsync(() -> FLPVBackendClient.fetchUserData(var2))
               .thenAccept(
                  var7x -> {
                     if (var7x == null) {
                        PROFILE_APPLIED.put(var3, System.currentTimeMillis());
                        MinecraftServer var9 = var0.getServer();
                        if (var9 != null) {
                           var9.execute(() -> FLPVBank.onProfileReady(var0));
                        }
                     } else {
                        MinecraftServer var8x = var0.getServer();
                        if (var8x != null) {
                           var8x.execute(
                              () -> {
                                 PROFILE_APPLIED.put(var3, System.currentTimeMillis());
                                 if (!var0.hasDisconnected()) {
                                    FLPVUserDataManager.UserData var8xx = getUserData(var0.getUUID(), var2);
                                    if (var7x.unknownOnSite) {
                                       if (var8xx.lastKnownRemoteCoins < 0) {
                                          var8xx.lastKnownRemoteCoins = 0;
                                       }

                                       saveUserData(var2, var8xx);
                                       FLPV.LOGGER
                                          .info(
                                             "[FLPVUserDataManager] {}: no account on the site (404): the local balance {} FP is kept and may be spent",
                                             var2,
                                             var8xx.coins
                                          );
                                       FLPVBank.onProfileReady(var0);
                                    } else {
                                       boolean var9x = var8xx.remoteResetPending;
                                       int var10 = var8xx.coins;
                                       if (FLPVWalletOutbox.enabled()) {
                                          if (FLPVWalletOutbox.applyRemote(var2, var8xx, var7x.coins, var7x.dollars, var4)) {
                                             var8xx.lastKnownRemoteCoins = Math.max(0, var7x.coins);
                                          }
                                       } else if (LAST_SYNC_DONE.getOrDefault(var3, 0L) < var4) {
                                          var8xx.coins = mergeRemoteCoins(var2, var8xx.coins, var7x.coins, var8xx.lastKnownRemoteCoins, var7);
                                          if (var9x) {
                                             var8xx.remoteResetPending = false;
                                          } else if (var8xx.lastKnownRemoteDollars >= 0) {
                                             if (var7x.dollars < var8xx.lastKnownRemoteDollars) {
                                                FLPV.LOGGER
                                                   .warn(
                                                      "[FLPVUserDataManager] {}: the database has {} $ < last known {} $: the balance {} $ is kept",
                                                      new Object[]{var2, var7x.dollars, var8xx.lastKnownRemoteDollars, var8xx.dollars}
                                                   );
                                             } else if (var7x.dollars > var8xx.lastKnownRemoteDollars) {
                                                FLPVBank.note(var2, "Пополнение с сайта");
                                                var8xx.dollars = applyRemoteDelta(var8xx.dollars, var7x.dollars, var8xx.lastKnownRemoteDollars);
                                             }
                                          } else {
                                             var8xx.dollars = Math.max(var8xx.dollars, mergeBalance(var7x.dollars, var8xx.dollars, var8));
                                          }

                                          var8xx.lastKnownRemoteCoins = var7x.coins;
                                          var8xx.lastKnownRemoteDollars = var7x.dollars;
                                       }

                                       if (var8xx.coins > var10) {
                                          FLPVTopDonors.bought(var2, var0.getUUID(), (long)var8xx.coins - var10);
                                       }

                                       var8xx.level = Math.max(var8xx.level, var7x.level);
                                       if (!var9x && FLPVWipeEpoch.adopted() == null) {
                                          var8xx.kills = Math.max(var8xx.kills, var7x.kills);
                                          var8xx.deaths = Math.max(var8xx.deaths, var7x.deaths);
                                          var8xx.wins = Math.max(var8xx.wins, var7x.wins);
                                          var8xx.matchesPlayed = Math.max(var8xx.matchesPlayed, var7x.matchesPlayed);
                                       }

                                       if (var7x.unlockedWeaponNodes != null && !var7x.unlockedWeaponNodes.isEmpty()) {
                                          if (var8xx.unlockedWeaponNodes == null) {
                                             var8xx.unlockedWeaponNodes = new HashSet<>();
                                          }

                                          var8xx.unlockedWeaponNodes.addAll(var7x.unlockedWeaponNodes);
                                       }

                                       if (var7x.inventory != null && !var7x.inventory.isEmpty()) {
                                          for (FLPVUserDataManager.ItemData var12 : var7x.inventory) {
                                             if (var12 != null && var12.name != null) {
                                                boolean var13 = false;

                                                for (FLPVUserDataManager.ItemData var15 : var8xx.inventory) {
                                                   if (var15 != null && var15.name != null && var15.name.equalsIgnoreCase(var12.name)) {
                                                      var15.count = Math.max(var15.count, var12.count);
                                                      var13 = true;
                                                      break;
                                                   }
                                                }

                                                if (!var13) {
                                                   var8xx.inventory.add(var12);
                                                }
                                             }
                                          }
                                       }

                                       saveUserData(var2, var8xx);
                                       applyPendingGrants(var0, var2, var8xx, var7x.fpPending, var7x.fpWipeId);
                                       FLPVPassBadge.fromSite(var0, var7x.fpHasPrivate, var7x.fpPassTier);
                                       triggerSync(var0);
                                       FLPV.LOGGER
                                          .info(
                                             "[FLPVUserDataManager] Authoritative user profile loaded for {}: coins={}, dollars={}, level={}",
                                             new Object[]{var2, var8xx.coins, var8xx.dollars, var8xx.level}
                                          );
                                       FLPVBank.onProfileReady(var0);
                                    }
                                 }
                              }
                           );
                        }
                     }
                  }
               );
         }
      }
   }

   static void applyPendingGrants(ServerPlayer var0, String var1, FLPVUserDataManager.UserData var2, List<FLPVUserDataManager.PendingGrant> var3, Integer var4) {
      if (var0 != null && var2 != null && var3 != null && !var3.isEmpty()) {
         if (var2.deliveredGrantIds == null) {
            var2.deliveredGrantIds = new ArrayList<>();
         }

         FLPVWipeEpoch.Epoch var5 = FLPVWipeEpoch.adopted();
         int var6 = var5 == null ? FLPVWipeEpoch.BASELINE.wipeId() : var5.wipeId();
         ArrayList var7 = new ArrayList();
         ArrayList var8 = new ArrayList();
         HashSet var9 = new HashSet();
         long var10 = 0L;
         int var12 = 0;

         for (FLPVUserDataManager.PendingGrant var14 : var3) {
            if (var14 != null && var14.id != null && var9.add(var14.id)) {
               if (var2.deliveredGrantIds.contains(var14.id)) {
                  var7.add(var14.id);
               } else if ((var14.wipeId == null || var14.wipeId <= var6) && (var4 == null || var4 <= var6)) {
                  if ("weapon_skin".equals(var14.kind)) {
                     if (!FLPVGunSkins.giveVoucherCoupon(var0.getUUID(), var14.id, var14.wipeId)) {
                        FLPV.LOGGER
                           .error("[Grants] {}: the coupon of the voucher {} is not on the disk: not acked, tried again at the next fetch", var1, var14.id);
                     } else {
                        var8.add(var14.id);
                        var12++;
                     }
                  } else if (!"dollars".equals(var14.kind)) {
                     FLPV.LOGGER.warn("[Grants] {}: grant {} of an unknown kind '{}': not credited, not acked", new Object[]{var1, var14.id, var14.kind});
                  } else if (var14.amount >= 1L && var14.amount <= 1000000L && var2.dollars + var14.amount <= 2147483647L) {
                     if (var10 == 0L) {
                        FLPVBank.note(var1, "Бонус проходки");
                     }

                     var2.dollars = var2.dollars + (int)var14.amount;
                     var10 += var14.amount;
                     var8.add(var14.id);
                  } else {
                     FLPV.LOGGER
                        .warn("[Grants] {}: grant {} of {} $ refused (out of range): not credited, not acked", new Object[]{var1, var14.id, var14.amount});
                  }
               } else {
                  FLPV.LOGGER
                     .info(
                        "[Grants] {}: grant {} (wipe #{}, site in #{}) waits: the server is in #{} until its next start",
                        new Object[]{var1, var14.id, var14.wipeId == null ? "-" : var14.wipeId, var4 == null ? "-" : var4, var6}
                     );
               }
            }
         }

         if (!var8.isEmpty()) {
            var2.deliveredGrantIds.addAll(var8);
            trimDeliveredGrants(var2, var9);
            if (!saveUserDataChecked(var1, var2)) {
               if (var10 > 0L) {
                  FLPVBank.note(var1, "Бонус проходки: отмена (профиль не записан)");
                  var2.dollars = (int)Math.max(0L, var2.dollars - var10);
                  FLPVBank.observe(var1, var2.dollars);
               }

               var2.deliveredGrantIds.removeAll(var8);
               FLPV.LOGGER.error("[Grants] {}: the profile could not be saved: {} grant(s) not credited, not acked", var1, var8.size());
               return;
            }

            var7.addAll(var8);
            FLPVActionLog.log(
               var1,
               "Проходка",
               "бонус",
               (var10 > 0L ? var10 + " $" : "")
                  + (var10 > 0L && var12 > 0 ? ", " : "")
                  + (var12 > 0 ? "ваучер на скин оружия ×" + var12 : "")
                  + " ("
                  + String.join(", ", var8)
                  + ")"
            );
            if (var10 > 0L) {
               var0.sendSystemMessage(Component.literal("§6[Проходка] §fЗачислен бонус: §e" + var10 + " $§f."));
            }

            if (var12 > 0) {
               FLPVGunSkins.sendState(var0);
               var0.sendSystemMessage(
                  Component.literal(
                     "§6[Проходка] §fВам выдан ваучер на скин оружия" + (var12 > 1 ? " ×" + var12 : "") + " до конца вайпа. Он в «Инвентаре» планшета."
                  )
               );
            }
         }

         if (!var7.isEmpty()) {
            FLPVBackendClient.ackPendingAsync(var1, var7);
         }
      }
   }

   static void trimDeliveredGrants(FLPVUserDataManager.UserData var0, Set<String> var1) {
      if (var0.deliveredGrantIds != null) {
         Iterator var2 = var0.deliveredGrantIds.iterator();
         int var3 = var0.deliveredGrantIds.size() - 200;

         while (var3 > 0 && var2.hasNext()) {
            String var4 = (String)var2.next();
            if (var1 == null || !var1.contains(var4)) {
               var2.remove();
               var3--;
            }
         }
      }
   }

   private static long fingerprint(FLPVUserDataManager.UserData var0) {
      long var1 = 17L;
      var1 = var1 * 31L + var0.coins;
      var1 = var1 * 31L + var0.dollars;
      var1 = var1 * 31L + var0.materials;
      var1 = var1 * 31L + var0.level;
      var1 = var1 * 31L + var0.kills;
      var1 = var1 * 31L + var0.deaths;
      var1 = var1 * 31L + var0.wins;
      var1 = var1 * 31L + (var0.elite ? 1 : 0);
      var1 = var1 * 31L + var0.inventory.size();
      var1 = var1 * 31L + (var0.unlockedWeaponNodes == null ? 0 : var0.unlockedWeaponNodes.hashCode());
      var1 = var1 * 31L + var0.equippedItems.hashCode();
      var1 = var1 * 31L + (var0.equippedPatch == null ? 0 : var0.equippedPatch.hashCode());
      var1 = var1 * 31L + (var0.equippedKnife == null ? 0 : var0.equippedKnife.hashCode());
      var1 = var1 * 31L + (var0.firstName == null ? 0 : var0.firstName.hashCode());
      var1 = var1 * 31L + (var0.lastName == null ? 0 : var0.lastName.hashCode());
      var1 = var1 * 31L + (var0.signature == null ? 0 : var0.signature.length());

      for (FLPVUserDataManager.ItemData var4 : var0.inventory) {
         var1 = var1 * 31L + (var4.name == null ? 0 : var4.name.hashCode());
         var1 = var1 * 31L + var4.count;
         var1 = var1 * 31L + var4.durationDays;
      }

      return var1;
   }

   public static void forgetSync(UUID var0) {
      LAST_SYNC.remove(var0);
      String var1 = var0 + "/";
      PATCHES_SENT.keySet().removeIf(var1x -> var1x.startsWith(var1));
   }

   public static synchronized int zeroBattleCoinsAll() {
      TreeSet<String> var0 = new TreeSet<>(USER_DATA.keySet());
      if (loaded && dataDir != null) {
         try (Stream<Path> var1 = Files.list(dataDir)) {
            var1.<String>map(var0x -> var0x.getFileName().toString())
               .filter(var0x -> var0x.endsWith(".json"))
               .forEach(var1x -> var0.add(var1x.substring(0, var1x.length() - 5)));
         } catch (Exception var10) {
            FLPV.LOGGER.warn("Battle points reset: the profiles could not be listed: {}", var10.toString());
         }
      }

      int var11 = 0;

      for (String var3 : var0) {
         FLPVUserDataManager.UserData var4 = getUserData(null, var3);
         if (var4 != null) {
            synchronized (var4) {
               if (var4.battleCoins > 0) {
                  var11++;
                  var4.battleCoins = 0;
                  saveUserDataChecked(var3, var4);
               }
            }
         }
      }

      return var11;
   }

   public static synchronized long[] convertMaterialsAll(int var0) {
      TreeSet<String> var1 = new TreeSet<>(USER_DATA.keySet());
      if (loaded && dataDir != null) {
         try (Stream<Path> var2 = Files.list(dataDir)) {
            var2.<String>map(var0x -> var0x.getFileName().toString())
               .filter(var0x -> var0x.endsWith(".json"))
               .forEach(var1x -> var1.add(var1x.substring(0, var1x.length() - 5)));
         } catch (Exception var11) {
            FLPV.LOGGER.warn("Trophies: the profiles could not be listed: {}", var11.toString());
         }
      }

      long[] var12 = new long[2];

      for (String var4 : var1) {
         FLPVUserDataManager.UserData var5 = getUserData(null, var4);
         if (var5 != null) {
            synchronized (var5) {
               if (var5.materials > 0) {
                  var12[0]++;
                  var12[1] += var5.materials;
                  var5.materials = var5.materials / Math.max(1, var0);
                  saveUserDataChecked(var4, var5);
               }
            }
         }
      }

      return var12;
   }

   public static synchronized long[] wipeBalancesAndStats() {
      return wipeBalancesAndStats(false);
   }

   public static synchronized int clearResearchedVehicles() {
      TreeSet<String> var0 = new TreeSet<>(USER_DATA.keySet());
      if (loaded && dataDir != null) {
         try (Stream<Path> var1 = Files.list(dataDir)) {
            var1.<String>map(var0x -> var0x.getFileName().toString())
               .filter(var0x -> var0x.endsWith(".json"))
               .forEach(var1x -> var0.add(var1x.substring(0, var1x.length() - 5)));
         } catch (Exception var10) {
            FLPV.LOGGER.warn("Research rollback: the profiles could not be listed: {}", var10.toString());
         }
      }

      int var11 = 0;

      for (String var3 : var0) {
         FLPVUserDataManager.UserData var4 = getUserData(null, var3);
         if (var4 != null && var4.researchedVehicles != null && !var4.researchedVehicles.isEmpty()) {
            synchronized (var4) {
               var4.researchedVehicles.clear();
               saveUserDataChecked(var3, var4);
               var11++;
            }
         }
      }

      return var11;
   }

   public static synchronized long[] wipeBalancesAndStats(boolean var0) {
      long[] var1 = new long[4];
      TreeSet<String> var2 = new TreeSet<>(USER_DATA.keySet());
      if (loaded && dataDir != null) {
         try (Stream<Path> var3 = Files.list(dataDir)) {
            var3.<String>map(var0x -> var0x.getFileName().toString())
               .filter(var0x -> var0x.endsWith(".json"))
               .forEach(var1x -> var2.add(var1x.substring(0, var1x.length() - 5)));
         } catch (Exception var16) {
            FLPV.LOGGER.warn("Full reset: the profiles could not be listed: {}", var16.toString());
         }
      }

      for (String var4 : var2) {
         FLPVUserDataManager.UserData var5 = getUserData(null, var4);
         if (var5 != null) {
            synchronized (var5) {
               var1[0]++;
               var1[1] += Math.max(0, var5.dollars);
               var1[2] += Math.max(0, var5.materials);
               var1[3] += Math.max(0, var5.battleCoins);
               FLPVBank.note(var4, "Сброс экономики");
               var5.dollars = 0;
               var5.materials = 0;
               var5.battleCoins = 0;
               if (var5.researchedVehicles != null) {
                  var5.researchedVehicles.clear();
               }

               var5.blackjackEscrow = 0L;
               var5.blackjackCredit = 0L;
               var5.kills = 0;
               var5.deaths = 0;
               var5.wins = 0;
               var5.matchesPlayed = 0;
               var5.playtimeSeconds = 0;
               var5.kpzSeconds = 0L;
               var5.kpzCount = 0;
               var5.remoteResetPending = true;
               if (var0) {
                  var5.level = 1;
               }

               try (FLPVWalletOutbox.Scope var7 = FLPVWalletOutbox.reason("wipe")) {
                  saveUserDataChecked(var4, var5);
               }
            }
         }
      }

      return var1;
   }

   public static synchronized int wipeStats() {
      TreeSet<String> var0 = new TreeSet<>(USER_DATA.keySet());
      if (loaded && dataDir != null) {
         try (Stream<Path> var1 = Files.list(dataDir)) {
            var1.<String>map(var0x -> var0x.getFileName().toString())
               .filter(var0x -> var0x.endsWith(".json"))
               .forEach(var1x -> var0.add(var1x.substring(0, var1x.length() - 5)));
         } catch (Exception var10) {
            FLPV.LOGGER.warn("Statistics reset: the profiles could not be listed: {}", var10.toString());
         }
      }

      int var11 = 0;

      for (String var3 : var0) {
         FLPVUserDataManager.UserData var4 = getUserData(null, var3);
         if (var4 != null) {
            synchronized (var4) {
               var11++;
               var4.kills = 0;
               var4.deaths = 0;
               var4.wins = 0;
               var4.matchesPlayed = 0;
               var4.playtimeSeconds = 0;
               var4.level = 1;
               saveUserDataChecked(var3, var4);
            }
         }
      }

      return var11;
   }

   public static Map<UUID, String> knownPlayers() {
      return new HashMap<>(UUID_TO_NAME);
   }

   public static FLPVUserDataManager.UserData cachedUserData(String var0) {
      return var0 == null ? null : USER_DATA.get(safeKey(var0));
   }

   public static void triggerSync(ServerPlayer var0) {
      if (var0 != null) {
         FLPVUserDataManager.UserData var1 = getUserData(var0.getUUID(), var0.getGameProfile().getName());
         int var2 = FLPVServerEvents.PLAYTIME_TICKS.getOrDefault(var0.getUUID(), 0);
         if (var2 > 0) {
            var1.playtimeSeconds += var2 / 20;
            FLPVNewbies.addLifetime(var1, var2 / 20);
            FLPVServerEvents.PLAYTIME_TICKS.put(var0.getUUID(), 0);
         }

         var1.level = FLPVLevels.getPlayerLevelNumber(var0.getUUID());
         String var3 = safeKey(var0.getGameProfile().getName());
         long var4 = fingerprint(var1);
         long var6 = System.currentTimeMillis();
         Long var8 = LAST_SAVE_PRINT.get(var3);
         Long var9 = LAST_PLAYTIME_SAVE.get(var3);
         if (var8 == null || var8 != var4 || var9 == null || var6 - var9 >= 60000L) {
            LAST_SAVE_PRINT.put(var3, var4);
            LAST_PLAYTIME_SAVE.put(var3, var6);
            saveUserData(var0.getGameProfile().getName(), var1);
         }

         ArrayList var10 = new ArrayList();
         boolean var11 = false;
         Iterator var12 = var1.inventory.iterator();

         while (var12.hasNext()) {
            FLPVUserDataManager.ItemData var13 = (FLPVUserDataManager.ItemData)var12.next();
            if (var13.name == null) {
               var12.remove();
               var11 = true;
            } else {
               if (var13.expiryTimestamp == 0L && var13.durationDays > 0) {
                  var13.expiryTimestamp = System.currentTimeMillis() + var13.durationDays * 86400000L;
                  var11 = true;
               }

               if (var13.expiryTimestamp > 0L) {
                  long var14 = var13.expiryTimestamp - System.currentTimeMillis();
                  if (var14 <= 0L) {
                     var1.equippedItems.remove(var13.name);
                     if (var13.name.equals(var1.equippedKnife)) {
                        var1.equippedKnife = "";
                        FLPVServerEvents.EQUIPPED_KNIVES.remove(var0.getUUID());
                     }

                     if (var13.name.equals(var1.equippedPatch)) {
                        var1.equippedPatch = "";
                        FLPVServerEvents.EQUIPPED_PATCHES.remove(var0.getUUID());
                     }

                     var12.remove();
                     var11 = true;
                     continue;
                  }

                  int var16 = (int)Math.max(1.0, Math.ceil(var14 / 8.64E7));
                  if (var13.durationDays != var16) {
                     var13.durationDays = var16;
                     var11 = true;
                  }
               }

               var10.add(
                  new FLPVSyncUserDataPacket.ItemData(
                     var13.name,
                     var13.rarity == null ? "COMMON" : var13.rarity,
                     var13.type == null ? "" : var13.type,
                     var13.patchId,
                     var13.knifeId,
                     var13.count,
                     var13.durationDays
                  )
               );
            }
         }

         if (var11) {
            saveUserData(var0.getGameProfile().getName(), var1);
         }

         long var25 = var4 * 31L + var10.hashCode() * 7L + FLPVMaterials.get(var0) * 13L + FLPVMaterials.faction(FLPVTeams.teamOf(var0)) * 17L;
         long[] var15 = LAST_SYNC.get(var0.getUUID());
         if (var15 == null || var15[0] != var25 || var6 - var15[1] >= 60000L) {
            LAST_SYNC.put(var0.getUUID(), new long[]{var25, var6});
            FLPVMaterials.sync(var0);
            FLPVNetwork.CHANNEL
               .send(
                  PacketDistributor.PLAYER.with(() -> var0),
                  new FLPVSyncUserDataPacket(
                     var1.coins, var1.level, var1.kills, var1.deaths, var1.wins, var1.playtimeSeconds, var1.elite, new ArrayList<>(var1.equippedItems), var10
                  )
               );
            FLPVNetwork.CHANNEL
               .send(
                  PacketDistributor.PLAYER.with(() -> var0),
                  new SyncWeaponTechS2CPacket(
                     var1.dollars,
                     new ArrayList<>((Collection<? extends String>)(var1.unlockedWeaponNodes != null ? var1.unlockedWeaponNodes : Collections.emptyList()))
                  )
               );

            for (FLPVUserDataManager.ItemData var17 : var1.inventory) {
               if (var17.patchId != null && var17.patchId.startsWith("custom_patch_")) {
                  try {
                     File var18 = new File("config/flpv/custom_patches/" + var0.getUUID() + "/" + var17.patchId + ".png");
                     if (!var18.exists()) {
                        var18 = new File("config/flpv/custom_patches/" + var17.patchId + ".png");
                     }

                     if (var18.exists()) {
                        String var19 = var0.getUUID() + "/" + var17.patchId;
                        long var20 = var18.lastModified();
                        Long var22 = PATCHES_SENT.get(var19);
                        if (var22 == null || var22 != var20) {
                           PATCHES_SENT.put(var19, var20);
                           byte[] var23 = Files.readAllBytes(var18.toPath());
                           if (var23.length > 0) {
                              FLPVNetwork.CHANNEL
                                 .send(PacketDistributor.PLAYER.with(() -> var0), new SyncCustomPatchS2CPacket(var0.getUUID(), var17.patchId, var23));
                           }
                        }
                     }
                  } catch (Throwable var24) {
                  }
               }
            }
         }
      }
   }

   public static class ItemData {
      public String name;
      public String rarity;
      public String type;
      public String patchId;
      public String knifeId;
      public int count = 1;
      public int durationDays = 0;
      public long expiryTimestamp = 0L;
      public boolean painted = false;

      public ItemData() {
      }

      public ItemData(String var1, String var2, String var3, String var4, String var5, int var6) {
         this.name = var1;
         this.rarity = var2;
         this.type = var3;
         this.patchId = var4;
         this.knifeId = var5;
         this.count = var6;
      }

      public ItemData(String var1, String var2, String var3, String var4, String var5, int var6, int var7) {
         this(var1, var2, var3, var4, var5, var6);
         this.durationDays = var7;
         if (var7 > 0) {
            this.expiryTimestamp = System.currentTimeMillis() + var7 * 86400000L;
         }
      }
   }

   public static final class PendingGrant {
      public final String id;
      public final String kind;
      public final long amount;
      public final Integer wipeId;

      public PendingGrant(String var1, String var2, long var3, Integer var5) {
         this.id = var1;
         this.kind = var2;
         this.amount = var3;
         this.wipeId = var5;
      }
   }

   public static class UserData {
      public int coins = 0;
      public int lastKnownRemoteCoins = -1;
      public transient boolean unknownOnSite;
      public int lastKnownRemoteDollars = -1;
      public int level = 1;
      public int matchesPlayed = 0;
      public int kills = 0;
      public int deaths = 0;
      public int wins = 0;
      public int playtimeSeconds = 0;
      public int lifetimeSeconds = 0;
      public boolean lifetimeInit = false;
      public String equippedPatch = "";
      public String equippedKnife = "";
      public boolean elite = false;
      public boolean pmc = false;
      public boolean ssoOff = false;
      public boolean pmcOff = false;
      public boolean unitFree = false;
      public long pmcUntil = 0L;
      public long eliteUntil = 0L;
      public long ssoGraffitiAt = 0L;
      public long blackjackEscrow = 0L;
      public long blackjackCredit = 0L;
      public String blackjackLastSettlement = "";
      public int battleCoins = 0;
      public List<String> researchedVehicles = new ArrayList<>();
      public int machineShifts = 0;
      public int machineMode = 0;
      public long kpzSeconds = 0L;
      public int kpzCount = 0;
      public List<String> equippedItems = new ArrayList<>();
      public List<FLPVUserDataManager.ItemData> inventory = new ArrayList<>();
      public List<String> equippedWeapons = new ArrayList<>();
      public List<String> equippedAttachments = new ArrayList<>();
      public int dollars = 0;
      public int materials = 0;
      public Set<String> unlockedWeaponNodes = new HashSet<>();
      public String firstName = "";
      public String lastName = "";
      public int age = 25;
      public String gender = "МУЖСКОЙ";
      public String factionJoinDate = "";
      public String signature = "";
      public boolean florenkaReset = false;
      public boolean armoryWipedV3 = false;
      public boolean profileWipedV4 = false;
      public boolean profileWipedV5 = false;
      public boolean profileWipedV6 = false;
      public boolean playtimeWipedV73 = false;
      public boolean remoteResetPending = false;
      public List<String> deliveredGrantIds = new ArrayList<>();
      public long lastSeenAt = 0L;
      public String profileUuid = "";
      public long inactiveResetAt = 0L;
      public boolean inactiveNotice = false;
      public transient boolean fpPresent;
      public transient Integer fpWipeId;
      public transient Integer fpStatsSeq;
      public transient Boolean fpHasPrivate;
      public transient String fpPassTier;
      public transient List<FLPVUserDataManager.PendingGrant> fpPending;
   }
}
