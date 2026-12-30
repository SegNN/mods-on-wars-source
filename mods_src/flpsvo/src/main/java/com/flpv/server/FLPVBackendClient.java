package com.flpv.server;

import com.flpv.FLPV;
import com.flpv.config.FLPVConfig;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.google.gson.reflect.TypeToken;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpRequest.Builder;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.regex.Pattern;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.server.ServerLifecycleHooks;

public final class FLPVBackendClient {
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static String cachedSecret = null;
   private static boolean warnedNoSecret;
   private static final HttpClient CLIENT = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10L)).build();
   private static final ScheduledExecutorService ASYNC_WORKER = Executors.newScheduledThreadPool(1, var0 -> {
      Thread var1 = new Thread(var0, "flpv-backend-worker");
      var1.setDaemon(true);
      return var1;
   });
   private static final ConcurrentHashMap<String, Long> RATE_LIMIT_CACHE = new ConcurrentHashMap<>();
   private static final long FORBIDDEN_BACKOFF_MS = 120000L;
   private static volatile long blockedUntil;
   private static volatile long lastForbiddenLog;
   private static boolean warnedBase;
   private static final Pattern GRANT_ID = Pattern.compile("[A-Za-z0-9_-]{1,24}");
   static final int MAX_PENDING = 100;
   static final int MAX_ACK = 100;
   private static final Gson COPIER = new Gson();
   public static final int NOT_CONFIGURED = -1;
   private static final HttpClient ALERT_CLIENT = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3L)).build();

   private static synchronized String getGameServerSecret() {
      try {
         if (FMLEnvironment.dist.isClient()) {
            return null;
         }
      } catch (Throwable var8) {
      }

      if (cachedSecret != null && !cachedSecret.isBlank()) {
         return cachedSecret;
      } else {
         String var0 = System.getenv("GAME_SERVER_SECRET");
         if (var0 == null || var0.isBlank()) {
            var0 = System.getenv("FLPV_GAME_SERVER_SECRET");
         }

         if (var0 != null && !var0.isBlank()) {
            cachedSecret = var0.trim();
            return cachedSecret;
         } else {
            String var1 = System.getProperty("flpv.game_server_secret");
            if (var1 != null && !var1.isBlank()) {
               cachedSecret = var1.trim();
               return cachedSecret;
            } else {
               try {
                  Path[] var2 = new Path[]{
                     FMLPaths.CONFIGDIR.get().resolve("flpv").resolve("server_secret.txt"),
                     FMLPaths.CONFIGDIR.get().resolve("server_secret.txt"),
                     Path.of("config", "flpv", "server_secret.txt"),
                     Path.of("config", "server_secret.txt"),
                     Path.of("server_secret.txt")
                  };

                  for (Path var6 : var2) {
                     if (Files.exists(var6)) {
                        String var7 = Files.readString(var6, StandardCharsets.UTF_8).trim();
                        if (!var7.isBlank()) {
                           cachedSecret = var7;
                           return cachedSecret;
                        }
                     }
                  }
               } catch (Exception var9) {
               }

               if (!warnedNoSecret) {
                  warnedNoSecret = true;
                  FLPV.LOGGER
                     .warn(
                        "[FLPVBackendClient] No server secret: the profile API of the site is NOT used (coins and dollars stay local). Put the value of GAME_SERVER_SECRET of the site into config/flpv/server_secret.txt (or the env variable GAME_SERVER_SECRET) and restart."
                     );
               }

               return null;
            }
         }
      }
   }

   private FLPVBackendClient() {
   }

   private static boolean isBlocked() {
      return System.currentTimeMillis() < blockedUntil;
   }

   private static void onForbidden(String var0, HttpResponse<String> var1) {
      long var2 = System.currentTimeMillis();
      blockedUntil = var2 + 120000L;
      if (var2 - lastForbiddenLog >= 600000L) {
         lastForbiddenLog = var2;
         String var4 = var1 != null && var1.body() != null ? (String)var1.body() : "";
         boolean var5 = var4.toLowerCase(Locale.ROOT).contains("antibot") || var4.contains("Antibot");
         if (var5) {
            FLPV.LOGGER
               .error(
                  "[FLPVBackendClient] {}: HTTP 403 from the anti-bot of the website host: the profile API {} is treated as a robot, so coins, dollars and the stats are NOT synced with the site. Fix: in the anti-bot settings of the hosting of the site allow the IP of this game server (or the path /api/game/) and the header X-Game-Server-Secret. Until then the server works with its local profiles; it asks the site again every {} s.",
                  new Object[]{var0, getApiBase(), 120L}
               );
         } else {
            FLPV.LOGGER
               .error(
                  "[FLPVBackendClient] {}: HTTP 403 from {}: the site does not accept the secret of this server. Fix: put the value of GAME_SERVER_SECRET of the site into config/flpv/server_secret.txt (or the env variable GAME_SERVER_SECRET). It asks again every {} s.",
                  new Object[]{var0, getApiBase(), 120L}
               );
         }
      }
   }

   public static String getApiBase() {
      String var0 = null;

      try {
         var0 = (String)FLPVConfig.PROFILE_API_BASE.get();
      } catch (Exception var4) {
      }

      String var1 = var0 == null ? "" : var0.trim().toLowerCase(Locale.ROOT);
      boolean var2 = var1.matches("^http://(127\\.0\\.0\\.1|localhost|\\[::1\\])(:\\d+)?(/.*)?$");
      String var3 = var0 != null && !var0.isBlank() ? (!var1.startsWith("https://") && !var2 ? "is not an https address" : null) : "is empty";
      if (var3 != null) {
         if (!warnedBase) {
            warnedBase = true;
            FLPV.LOGGER
               .error(
                  "[FLPVBackendClient] profile_api_base {} ({}): NOTHING is sent to the site until it is fixed in the server config (flpv-server.toml)",
                  var3,
                  var0
               );
         }

         return null;
      } else {
         return var0.trim().replaceAll("/+$", "");
      }
   }

   public static void validateConfig() {
      String var0 = getApiBase();
      if (var0 != null) {
         FLPV.LOGGER.info("[FLPVBackendClient] the site is {}", var0);
      }
   }

   public static FLPVUserDataManager.UserData fetchUserData(String var0) {
      if (var0 == null || var0.isBlank()) {
         return null;
      } else if (!isBlocked() && getApiBase() != null) {
         String var1 = getGameServerSecret();
         if (var1 == null) {
            return null;
         } else {
            try {
               String var2 = getApiBase() + "/api/game/user/" + URLEncoder.encode(var0.trim(), StandardCharsets.UTF_8);
               HttpRequest var3 = HttpRequest.newBuilder()
                  .uri(URI.create(var2))
                  .timeout(Duration.ofSeconds(4L))
                  .header("X-Game-Server-Secret", var1)
                  .header("User-Agent", "FLPV-Forge-1.20.1/1.0.1")
                  .GET()
                  .build();
               HttpResponse var4 = CLIENT.send(var3, BodyHandlers.ofString(StandardCharsets.UTF_8));
               if (var4.statusCode() == 403) {
                  onForbidden("fetch of the profile of " + var0, var4);
                  return null;
               } else if (var4.statusCode() == 404) {
                  FLPVUserDataManager.UserData var14 = new FLPVUserDataManager.UserData();
                  var14.unknownOnSite = true;
                  return var14;
               } else if (var4.statusCode() != 200) {
                  FLPV.LOGGER.warn("Failed to fetch user data for {}: HTTP {}", var0, var4.statusCode());
                  return null;
               } else {
                  JsonObject var5 = JsonParser.parseString((String)var4.body()).getAsJsonObject();
                  if (var5.has("success") && var5.get("success").getAsBoolean()) {
                     JsonObject var6 = var5.getAsJsonObject("user");
                     FLPVUserDataManager.UserData var7 = new FLPVUserDataManager.UserData();
                     var7.coins = var6.has("coins") ? var6.get("coins").getAsInt() : 0;
                     var7.dollars = var6.has("dollars") ? var6.get("dollars").getAsInt() : 0;
                     var7.level = var6.has("level") ? var6.get("level").getAsInt() : 1;
                     var7.kills = var6.has("kills") ? var6.get("kills").getAsInt() : 0;
                     var7.deaths = var6.has("deaths") ? var6.get("deaths").getAsInt() : 0;
                     var7.wins = var6.has("wins") ? var6.get("wins").getAsInt() : 0;
                     var7.matchesPlayed = var6.has("matchesPlayed") ? var6.get("matchesPlayed").getAsInt() : var7.kills + var7.deaths;
                     if (var6.has("inventory") && var6.get("inventory").isJsonArray()) {
                        JsonArray var8 = var6.getAsJsonArray("inventory");
                        var7.inventory = new ArrayList<>();

                        for (JsonElement var10 : var8) {
                           if (var10.isJsonObject()) {
                              JsonObject var11 = var10.getAsJsonObject();
                              FLPVUserDataManager.ItemData var12 = new FLPVUserDataManager.ItemData();
                              var12.name = var11.has("name") ? var11.get("name").getAsString() : (var11.has("id") ? var11.get("id").getAsString() : "Предмет");
                              var12.type = var11.has("type") ? var11.get("type").getAsString() : "ITEM";
                              var12.rarity = var11.has("rarity") ? var11.get("rarity").getAsString() : "COMMON";
                              var12.count = var11.has("count") ? var11.get("count").getAsInt() : 1;
                              var7.inventory.add(var12);
                           }
                        }
                     }

                     if (var6.has("equipped") && var6.get("equipped").isJsonObject()) {
                        JsonObject var15 = var6.getAsJsonObject("equipped");
                        if (var15.has("patch")) {
                           var7.equippedPatch = var15.get("patch").getAsString();
                        }

                        if (var15.has("knife")) {
                           var7.equippedKnife = var15.get("knife").getAsString();
                        }
                     }

                     if (var6.has("unlockedWeaponNodes") && var6.get("unlockedWeaponNodes").isJsonArray()) {
                        var7.unlockedWeaponNodes = new HashSet<>();

                        for (JsonElement var17 : var6.getAsJsonArray("unlockedWeaponNodes")) {
                           if (var17.isJsonPrimitive()) {
                              var7.unlockedWeaponNodes.add(var17.getAsString());
                           }
                        }
                     }

                     parseFpBlock(var5, var7, var0);
                     return var7;
                  } else {
                     return null;
                  }
               }
            } catch (Exception var13) {
               FLPV.LOGGER.error("Error fetching user data from backend for {}: {}", var0, var13.getMessage());
               return null;
            }
         }
      } else {
         return null;
      }
   }

   static void parseFpBlock(JsonObject var0, FLPVUserDataManager.UserData var1, String var2) {
      if (var0 != null && var1 != null && var0.has("fp") && var0.get("fp").isJsonObject()) {
         try {
            JsonObject var3 = var0.getAsJsonObject("fp");
            if (!var3.has("v") || !var3.get("v").isJsonPrimitive() || var3.get("v").getAsInt() != 1) {
               return;
            }

            Integer var4 = null;
            Integer var5 = null;
            JsonElement var6 = var3.get("wipe");
            if (var6 != null && var6.isJsonObject()) {
               var4 = intOrNull(var6.getAsJsonObject(), "id");
               var5 = intOrNull(var6.getAsJsonObject(), "statsSeq");
            }

            Boolean var7 = null;
            String var8 = null;
            JsonElement var9 = var3.get("access");
            if (var9 != null && var9.isJsonObject()) {
               JsonObject var10 = var9.getAsJsonObject();
               if (var10.has("hasPrivate") && var10.get("hasPrivate").isJsonPrimitive()) {
                  var7 = var10.get("hasPrivate").getAsBoolean();
               }

               if (var10.has("passTier") && var10.get("passTier").isJsonPrimitive()) {
                  var8 = var10.get("passTier").getAsString();
               }
            }

            ArrayList var20 = new ArrayList();
            JsonElement var11 = var3.get("pending");
            if (var11 != null && var11.isJsonArray()) {
               for (JsonElement var13 : var11.getAsJsonArray()) {
                  if (var20.size() >= 100) {
                     break;
                  }

                  if (var13.isJsonObject()) {
                     JsonObject var14 = var13.getAsJsonObject();
                     String var15 = var14.has("id") && var14.get("id").isJsonPrimitive() ? var14.get("id").getAsString() : null;
                     String var16 = var14.has("kind") && var14.get("kind").isJsonPrimitive() ? var14.get("kind").getAsString() : null;
                     if (var15 != null && var16 != null && GRANT_ID.matcher(var15).matches()) {
                        long var17 = var14.has("amount") && var14.get("amount").isJsonPrimitive() && var14.get("amount").getAsJsonPrimitive().isNumber()
                           ? var14.get("amount").getAsLong()
                           : 0L;
                        var20.add(new FLPVUserDataManager.PendingGrant(var15, var16, var17, intOrNull(var14, "wipeId")));
                     }
                  }
               }
            }

            var1.fpPresent = true;
            var1.fpWipeId = var4;
            var1.fpStatsSeq = var5;
            var1.fpHasPrivate = var7;
            var1.fpPassTier = var8;
            var1.fpPending = var20;
         } catch (Exception var19) {
            var1.fpPresent = false;
            var1.fpWipeId = null;
            var1.fpStatsSeq = null;
            var1.fpHasPrivate = null;
            var1.fpPassTier = null;
            var1.fpPending = null;
            FLPV.LOGGER.warn("[FLPVBackendClient] {}: the block fp of the site is malformed and ignored ({})", var2, var19.getClass().getSimpleName());
         }
      }
   }

   private static Integer intOrNull(JsonObject var0, String var1) {
      if (var0 != null && var0.has(var1)) {
         JsonElement var2 = var0.get(var1);
         if (var2 != null && var2.isJsonPrimitive() && var2.getAsJsonPrimitive().isNumber()) {
            long var3 = var2.getAsLong();
            return var3 >= -2147483648L && var3 <= 2147483647L ? (int)var3 : null;
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   public static FLPVBackendClient.WipeInfo fetchWipe() {
      String var0 = getApiBase();
      String var1 = getGameServerSecret();
      if (var0 != null && var1 != null) {
         FLPVBackendClient.Reply var2 = gameCall(ALERT_CLIENT, var0, var1, "GET", "/api/game/wipe", null, 6);
         if (var2.code() != 200) {
            FLPV.LOGGER.warn("[FLPVBackendClient] the wipe of the site is unknown: HTTP {} {}", var2.code(), var2.error());
            return null;
         } else {
            return parseWipe(var2.body());
         }
      } else {
         return null;
      }
   }

   static FLPVBackendClient.WipeInfo parseWipe(String var0) {
      try {
         JsonObject var1 = JsonParser.parseString(var0).getAsJsonObject();
         if (var1.has("success") && var1.get("success").isJsonPrimitive() && var1.get("success").getAsBoolean()) {
            JsonElement var2 = var1.get("wipe");
            if (var2 != null && var2.isJsonObject()) {
               Integer var3 = intOrNull(var2.getAsJsonObject(), "id");
               Integer var4 = intOrNull(var2.getAsJsonObject(), "statsSeq");
               if (var3 != null && var4 != null && var3 >= 1 && var4 >= 1) {
                  JsonElement var5 = var2.getAsJsonObject().get("label");
                  String var6 = var5 != null && var5.isJsonPrimitive() ? var5.getAsString() : "";
                  return new FLPVBackendClient.WipeInfo(var3, var4, var6.length() > 64 ? var6.substring(0, 64) : var6);
               } else {
                  return null;
               }
            } else {
               return null;
            }
         } else {
            return null;
         }
      } catch (Exception var7) {
         FLPV.LOGGER.warn("[FLPVBackendClient] the answer about the wipe of the site is malformed ({})", var7.getClass().getSimpleName());
         return null;
      }
   }

   public static void ackPendingAsync(String var0, Collection<String> var1) {
      if (var0 != null && !var0.isBlank() && var1 != null && !var1.isEmpty()) {
         String var2 = getApiBase();
         String var3 = getGameServerSecret();
         if (var2 != null && var3 != null) {
            ArrayList<String> var4 = new ArrayList<>(new LinkedHashSet<>(var1));
            ASYNC_WORKER.submit(
               () -> {
                  for (byte var4x = 0; var4x < var4.size(); var4x += 100) {
                     List<String> var5 = var4.subList(var4x, Math.min(var4.size(), var4x + 100));
                     JsonObject var6 = new JsonObject();
                     var6.addProperty("nickname", var0);
                     JsonArray var7 = new JsonArray();

                     for (String var9 : var5) {
                        var7.add(new JsonPrimitive(var9));
                     }

                     var6.add("ids", var7);
                     FLPVBackendClient.Reply var10 = gameCall(CLIENT, var2, var3, "POST", "/api/game/pending/ack", var6.toString(), 6);
                     if (var10.code() == 200) {
                        FLPV.LOGGER.info("[FLPVBackendClient] {}: {} grant(s) acked", var0, var5.size());
                     } else {
                        FLPV.LOGGER
                           .warn(
                              "[FLPVBackendClient] {}: the ack of {} grant(s) failed: HTTP {} {} (sent again at the next fetch)",
                              new Object[]{var0, var5.size(), var10.code(), var10.error()}
                           );
                     }
                  }
               }
            );
         }
      }
   }

   private static FLPVUserDataManager.UserData copyOf(FLPVUserDataManager.UserData var0) {
      return (FLPVUserDataManager.UserData)COPIER.fromJson(COPIER.toJson(var0), FLPVUserDataManager.UserData.class);
   }

   public static void syncUserDataAsync(String var0, FLPVUserDataManager.UserData var1) {
      if (var0 != null && !var0.isBlank() && var1 != null && getApiBase() != null) {
         String var2 = getGameServerSecret();
         if (var2 != null) {
            FLPVUserDataManager.UserData var3 = copyOf(var1);
            FLPVWipeEpoch.Epoch var4 = FLPVWipeEpoch.adopted();
            ASYNC_WORKER.submit(
               () -> {
                  try {
                     JsonObject var5 = new JsonObject();
                     var5.addProperty("nickname", var0);
                     if (!FLPVWalletOutbox.enabled()) {
                        var5.addProperty("coins", var3.coins);
                     }

                     if (!FLPVWalletOutbox.dollarsOn()) {
                        var5.addProperty("dollars", var3.dollars);
                     }

                     var5.addProperty("kills", var3.kills);
                     var5.addProperty("deaths", var3.deaths);
                     var5.addProperty("matchesPlayed", var3.matchesPlayed);
                     var5.addProperty("wins", var3.wins);
                     var5.addProperty("level", var3.level);
                     if (var4 != null) {
                        var5.addProperty("wipeId", var4.wipeId());
                        var5.addProperty("statsSeq", var4.statsSeq());
                        var5.addProperty("playtimeSeconds", Math.max(0, var3.playtimeSeconds));
                     }

                     JsonArray var6 = new JsonArray();
                     if (var3.inventory != null) {
                        for (FLPVUserDataManager.ItemData var8 : var3.inventory) {
                           JsonObject var9 = new JsonObject();
                           var9.addProperty("name", var8.name);
                           var9.addProperty("type", var8.type);
                           var9.addProperty("rarity", var8.rarity);
                           var9.addProperty("count", var8.count);
                           var6.add(var9);
                        }
                     }

                     var5.add("inventory", var6);
                     JsonObject var14 = new JsonObject();
                     var14.addProperty("patch", var3.equippedPatch != null ? var3.equippedPatch : "");
                     var14.addProperty("knife", var3.equippedKnife != null ? var3.equippedKnife : "");
                     var5.add("equipped", var14);
                     JsonArray var15 = new JsonArray();
                     if (var3.unlockedWeaponNodes != null) {
                        for (String var10 : var3.unlockedWeaponNodes) {
                           var15.add(new JsonPrimitive(var10));
                        }
                     }

                     var5.add("unlockedWeaponNodes", var15);
                     String var17 = getApiBase() + "/api/game/user/sync";
                     Builder var18 = HttpRequest.newBuilder()
                        .uri(URI.create(var17))
                        .timeout(Duration.ofSeconds(5L))
                        .header("Content-Type", "application/json")
                        .header("User-Agent", "FLPV-Forge-1.20.1/1.0.1")
                        .POST(BodyPublishers.ofString(var5.toString(), StandardCharsets.UTF_8));
                     if (var2 != null && !var2.isBlank()) {
                        var18.header("X-Game-Server-Secret", var2);
                     }

                     HttpResponse var11 = CLIENT.send(var18.build(), BodyHandlers.ofString(StandardCharsets.UTF_8));
                     if (var11.statusCode() == 200) {
                        var1.lastKnownRemoteCoins = FLPVUserDataManager.lastKnownCoinsAfterSync(var1.lastKnownRemoteCoins, var3.coins);
                        var1.lastKnownRemoteDollars = var3.dollars;
                        FLPVUserDataManager.LAST_SYNC_DONE.put(FLPVUserDataManager.safeKey(var0), System.currentTimeMillis());
                        MinecraftServer var12 = ServerLifecycleHooks.getCurrentServer();
                        if (var12 != null) {
                           var12.execute(() -> FLPVUserDataManager.persistAfterSync(var0, var1));
                        }
                     } else if (var11.statusCode() == 403) {
                        onForbidden("sync of the profile of " + var0, var11);
                     } else {
                        FLPV.LOGGER.warn("Backend user sync returned status {} for {}", var11.statusCode(), var0);
                     }
                  } catch (Exception var13) {
                     FLPV.LOGGER.error("Async user sync error for {}: {}", var0, var13.getMessage());
                  }
               }
            );
         }
      }
   }

   public static FLPVBackendClient.Reply postWalletOp(String var0, String var1, long var2, long var4, String var6) {
      String var7 = getApiBase();
      if (var7 == null) {
         return new FLPVBackendClient.Reply(0, "", "no https address of the site");
      } else {
         String var8 = getGameServerSecret();
         if (var8 == null) {
            return new FLPVBackendClient.Reply(0, "", "no secret of the site");
         } else {
            try {
               JsonObject var9 = new JsonObject();
               var9.addProperty("opId", var0);
               var9.addProperty("nickname", var1);
               var9.addProperty("coins", var2);
               var9.addProperty("dollars", var4);
               var9.addProperty("reason", var6 == null ? "" : var6);
               String var10 = var7 + "/api/game/wallet/op";
               HttpRequest var11 = HttpRequest.newBuilder()
                  .uri(URI.create(var10))
                  .timeout(Duration.ofSeconds(6L))
                  .header("Content-Type", "application/json")
                  .header("X-Game-Server-Secret", var8)
                  .header("User-Agent", "FLPV-Forge-1.20.1/1.0.1")
                  .POST(BodyPublishers.ofString(var9.toString(), StandardCharsets.UTF_8))
                  .build();
               HttpResponse var12 = CLIENT.send(var11, BodyHandlers.ofString(StandardCharsets.UTF_8));
               if (var12.statusCode() == 403) {
                  FLPVWalletOutbox.onForbidden(var10, var12.statusCode(), (String)var12.body());
               }

               return new FLPVBackendClient.Reply(var12.statusCode(), var12.body() == null ? "" : (String)var12.body(), "");
            } catch (Exception var13) {
               return new FLPVBackendClient.Reply(0, "", var13.getClass().getSimpleName() + ": " + var13.getMessage());
            }
         }
      }
   }

   public static String headsSecret() {
      return getGameServerSecret();
   }

   public static FLPVBackendClient.Reply headsCall(String var0, String var1, String var2, String var3, String var4, int var5) {
      return gameCall(CLIENT, var0, var1, var2, var3, var4, var5);
   }

   private static FLPVBackendClient.Reply gameCall(HttpClient var0, String var1, String var2, String var3, String var4, String var5, int var6) {
      if (var1 == null || var1.isBlank()) {
         return new FLPVBackendClient.Reply(-1, "", "no https address of the site");
      } else if (var2 != null && !var2.isBlank()) {
         try {
            Builder var7 = HttpRequest.newBuilder()
               .uri(URI.create(var1 + var4))
               .timeout(Duration.ofSeconds(Math.max(2, var6)))
               .header("X-Game-Server-Secret", var2)
               .header("Accept", "application/json")
               .header("User-Agent", "FLPV-Forge-1.20.1/1.0.1");
            if (var5 != null) {
               var7.header("Content-Type", "application/json").POST(BodyPublishers.ofString(var5, StandardCharsets.UTF_8));
            } else {
               var7.GET();
            }

            HttpResponse var8 = var0.send(var7.build(), BodyHandlers.ofString(StandardCharsets.UTF_8));
            return new FLPVBackendClient.Reply(var8.statusCode(), var8.body() == null ? "" : (String)var8.body(), "");
         } catch (InterruptedException var9) {
            Thread.currentThread().interrupt();
            return new FLPVBackendClient.Reply(0, "", "interrupted");
         } catch (Exception var10) {
            return new FLPVBackendClient.Reply(0, "", var10.getClass().getSimpleName());
         }
      } else {
         return new FLPVBackendClient.Reply(-1, "", "no secret of the site");
      }
   }

   public static FLPVBackendClient.Reply headsBatch(String var0) {
      return headsCall(getApiBase(), getGameServerSecret(), "POST", "/api/game/heads/batch", var0, 8);
   }

   public static FLPVBackendClient.Reply headsChanges(long var0, int var2) {
      return headsCall(getApiBase(), getGameServerSecret(), "GET", "/api/game/heads/changes?cursor=" + var0 + "&wait=" + var2, null, var2 + 10);
   }

   public static FLPVBackendClient.Reply alertsCall(String var0, String var1, String var2, String var3, String var4, int var5) {
      return gameCall(ALERT_CLIENT, var0, var1, var2, var3, var4, var5);
   }

   public static FLPVBackendClient.Reply alertsPending(long var0, int var2) {
      return alertsCall(getApiBase(), getGameServerSecret(), "GET", "/api/game/alerts/pending?cursor=" + var0 + "&wait=" + var2, null, var2 + 10);
   }

   public static FLPVBackendClient.Reply alertsAck(String var0) {
      return alertsCall(getApiBase(), getGameServerSecret(), "POST", "/api/game/alerts/ack", var0, 8);
   }

   public static List<FLPVVehicleTerminalManager.VehicleConfig> fetchVehicleConfigs() {
      String var0 = getGameServerSecret();
      if (var0 != null && getApiBase() != null) {
         try {
            String var1 = getApiBase() + "/api/game/vehicles";
            HttpRequest var2 = HttpRequest.newBuilder()
               .uri(URI.create(var1))
               .timeout(Duration.ofSeconds(4L))
               .header("X-Game-Server-Secret", var0)
               .header("User-Agent", "FLPV-Forge-1.20.1/1.0.1")
               .GET()
               .build();
            HttpResponse var3 = CLIENT.send(var2, BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (var3.statusCode() != 200) {
               FLPV.LOGGER.warn("Failed to fetch vehicles from backend: HTTP {}", var3.statusCode());
               return Collections.emptyList();
            } else {
               JsonObject var4 = JsonParser.parseString((String)var3.body()).getAsJsonObject();
               return var4.has("vehicles") && var4.get("vehicles").isJsonArray()
                  ? (List)GSON.fromJson(var4.getAsJsonArray("vehicles"), (new TypeToken<List<FLPVVehicleTerminalManager.VehicleConfig>>() {}).getType())
                  : Collections.emptyList();
            }
         } catch (Exception var5) {
            FLPV.LOGGER.error("Error fetching vehicles from backend: {}", var5.getMessage());
            return Collections.emptyList();
         }
      } else {
         return Collections.emptyList();
      }
   }

   public static void updateShopPricesFromBackend() {
      if (getApiBase() != null) {
         try {
            String var0 = getApiBase() + "/api/shop/items";
            HttpRequest var1 = HttpRequest.newBuilder()
               .uri(URI.create(var0))
               .timeout(Duration.ofSeconds(4L))
               .header("User-Agent", "FLPV-Forge-1.20.1/1.0.1")
               .GET()
               .build();
            HttpResponse var2 = CLIENT.send(var1, BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (var2.statusCode() == 200) {
               JsonObject var3 = JsonParser.parseString((String)var2.body()).getAsJsonObject();
               JsonArray var4 = null;
               if (var3.has("items") && var3.get("items").isJsonArray()) {
                  var4 = var3.getAsJsonArray("items");
               } else if (var3.has("shopItems") && var3.get("shopItems").isJsonArray()) {
                  var4 = var3.getAsJsonArray("shopItems");
               }

               if (var4 != null) {
                  for (JsonElement var6 : var4) {
                     if (var6.isJsonObject()) {
                        JsonObject var7 = var6.getAsJsonObject();
                        String var8 = var7.has("item_id") ? var7.get("item_id").getAsString() : "";
                        int var9 = var7.has("price_coins") ? var7.get("price_coins").getAsInt() : 0;
                        if (var9 > 0) {
                           if ("case_knife".equals(var8)) {
                              ShopPriceRegistry.setPrice(2, var9);
                           } else if ("case_attachment".equals(var8)) {
                              ShopPriceRegistry.setPrice(0, var9);
                           } else if ("case_tech".equals(var8)) {
                              ShopPriceRegistry.setPrice(1, var9);
                           } else if ("case_secondary".equals(var8)) {
                              ShopPriceRegistry.setPrice(3, var9);
                           } else if ("offer_sso".equals(var8)) {
                              ShopPriceRegistry.setPrice(10, var9);
                           } else if ("offer_custom_patch".equals(var8)) {
                              ShopPriceRegistry.setPrice(11, var9);
                           }
                        }
                     }
                  }

                  FLPV.LOGGER.info("Successfully synchronized FLPV Shop prices from MariaDB: {}", ShopPriceRegistry.getAllPrices());
               }
            } else {
               FLPV.LOGGER.warn("Failed to fetch shop items from backend: HTTP {}", var2.statusCode());
            }
         } catch (Exception var10) {
            FLPV.LOGGER.error("Error fetching shop items from backend: {}", var10.getMessage());
         }
      }
   }

   public record Reply(int code, String body, String error) {
   }

   public record WipeInfo(int id, int statsSeq, String label) {
   }
}
