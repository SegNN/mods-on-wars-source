package com.flpv.server;

import com.flpv.FLPV;
import com.flpv.network.FLPVAuthResponsePacket;
import com.flpv.network.FLPVAuthStatusPacket;
import com.flpv.network.FLPVNetwork;
import com.flpv.server.network.ServerNetworkHelper;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.network.PacketDistributor;

public final class FLPVAuthStorage {
   private static final Map<String, String> credentials = new ConcurrentHashMap<>();
   private static final Set<UUID> authenticatedPlayers = ConcurrentHashMap.newKeySet();
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static Path credentialsFile;
   private static boolean loaded = false;
   private static final SecureRandom SECURE_RANDOM = new SecureRandom();
   private static final Map<String, long[]> LOGIN_FAILS = new ConcurrentHashMap<>();
   public static final int PBKDF2_ITERATIONS = 120000;

   public static synchronized void init() {
      try {
         Path var0 = FMLPaths.CONFIGDIR.get().resolve("flpv");
         if (!Files.exists(var0)) {
            Files.createDirectories(var0);
         }

         credentialsFile = var0.resolve("auth_credentials.json");
         if (Files.exists(credentialsFile)) {
            try (BufferedReader var1 = Files.newBufferedReader(credentialsFile, StandardCharsets.UTF_8)) {
               Map var2 = (Map)GSON.fromJson(var1, (new TypeToken<Map<String, String>>() {}).getType());
               if (var2 != null) {
                  credentials.putAll(var2);
               }
            }
         }

         loaded = true;
      } catch (Exception var6) {
         FLPV.LOGGER.error("Failed to load FLPV auth credentials", var6);
         loaded = false;
      }
   }

   public static synchronized void save() {
      if (credentialsFile != null) {
         if (!loaded) {
            FLPV.LOGGER.warn("Skipped saving auth credentials because loading failed or was not initialized. This prevents database corruption!");
         } else {
            Path var0 = credentialsFile.getParent().resolve("auth_credentials.json.tmp");

            try {
               try (BufferedWriter var1 = Files.newBufferedWriter(var0, StandardCharsets.UTF_8)) {
                  GSON.toJson(credentials, var1);
               }

               Files.move(var0, credentialsFile, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (Exception var7) {
               FLPV.LOGGER.error("Failed to save FLPV auth credentials", var7);

               try {
                  Files.deleteIfExists(var0);
               } catch (Exception var4) {
               }
            }
         }
      }
   }

   public static synchronized boolean isRegistered(String var0) {
      return var0 == null ? false : credentials.containsKey(var0.trim().toLowerCase());
   }

   public static synchronized boolean checkPassword(String var0, String var1) {
      if (var0 != null && var1 != null) {
         String var2 = credentials.get(var0.trim().toLowerCase());
         if (var2 == null) {
            return false;
         } else if (var2.startsWith("$S3$")) {
            String[] var10 = var2.split("\\$");
            if (var10.length == 5 && "S3".equals(var10[1])) {
               try {
                  int var12 = Integer.parseInt(var10[3]);
                  if (var12 >= 1000 && var12 <= 5000000) {
                     String var13 = pbkdf2(var10[2], var1, var12);
                     return MessageDigest.isEqual(var10[4].getBytes(StandardCharsets.UTF_8), var13.getBytes(StandardCharsets.UTF_8));
                  } else {
                     return false;
                  }
               } catch (NumberFormatException var8) {
                  return false;
               }
            } else {
               return false;
            }
         } else if (var2.startsWith("$S2$")) {
            String[] var9 = var2.split("\\$");
            if (var9.length == 4 && "S2".equals(var9[1])) {
               String var11 = var9[2];
               String var5 = var9[3];
               String var6 = computeSaltedHash(var11, var1);
               boolean var7 = MessageDigest.isEqual(var5.getBytes(StandardCharsets.UTF_8), var6.getBytes(StandardCharsets.UTF_8));
               if (var7) {
                  credentials.put(var0.trim().toLowerCase(), hash(var1));
                  save();
               }

               return var7;
            } else {
               return false;
            }
         } else {
            String var3 = legacyHash(var1);
            boolean var4 = MessageDigest.isEqual(var2.toLowerCase().getBytes(StandardCharsets.UTF_8), var3.toLowerCase().getBytes(StandardCharsets.UTF_8));
            if (var4) {
               credentials.put(var0.trim().toLowerCase(), hash(var1));
               save();
               FLPV.LOGGER.info("Transparently upgraded password for player {} to $S2$ salted format", var0);
            }

            return var4;
         }
      } else {
         return false;
      }
   }

   public static synchronized void register(String var0, String var1) {
      if (var0 != null && var1 != null) {
         credentials.put(var0.trim().toLowerCase(), hash(var1));
         save();
      }
   }

   public static synchronized boolean resetPassword(String var0) {
      if (var0 == null) {
         return false;
      } else {
         String var1 = var0.trim().toLowerCase();
         if (credentials.remove(var1) != null) {
            save();
            return true;
         } else {
            return false;
         }
      }
   }

   public static synchronized void setPassword(String var0, String var1) {
      if (var0 != null && var1 != null) {
         credentials.put(var0.trim().toLowerCase(), hash(var1));
         save();
      }
   }

   public static boolean isAuthenticated(UUID var0) {
      return authenticatedPlayers.contains(var0);
   }

   public static void setAuthenticated(UUID var0, boolean var1) {
      if (var1) {
         authenticatedPlayers.add(var0);
      } else {
         authenticatedPlayers.remove(var0);
      }
   }

   public static synchronized void handlePlayerJoin(ServerPlayer var0) {
      if (var0.getServer() != null && !var0.getServer().isDedicatedServer()) {
         setAuthenticated(var0.getUUID(), true);
         FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var0), new FLPVAuthResponsePacket(true, "Успешный вход!"));
      } else {
         setAuthenticated(var0.getUUID(), false);
         boolean var1 = isRegistered(var0.getGameProfile().getName());
         FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var0), new FLPVAuthStatusPacket(var1));
      }
   }

   public static void handlePlayerLeave(UUID var0) {
      setAuthenticated(var0, false);
   }

   public static synchronized void handleAuthRequest(ServerPlayer var0, String var1) {
      String var2 = var0.getGameProfile().getName();
      boolean var3 = isRegistered(var2);
      if (var1 != null && !var1.isEmpty() && !"__REQUEST_STATUS__".equals(var1)) {
         if (isAuthenticated(var0.getUUID())) {
            FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var0), new FLPVAuthResponsePacket(true, "Успешный вход!"));
         } else {
            if (var3) {
               long var4 = System.currentTimeMillis();
               long[] var6 = LOGIN_FAILS.get(var2.toLowerCase(Locale.ROOT));
               if (var6 != null && var4 < var6[1]) {
                  long var9 = (var6[1] - var4) / 1000L + 1L;
                  FLPVNetwork.CHANNEL
                     .send(PacketDistributor.PLAYER.with(() -> var0), new FLPVAuthResponsePacket(false, "Слишком много попыток. Подождите " + var9 + " сек."));
                  return;
               }

               if (checkPassword(var2, var1)) {
                  LOGIN_FAILS.remove(var2.toLowerCase(Locale.ROOT));
                  setAuthenticated(var0.getUUID(), true);
                  FLPVServerEvents.restoreAfterLogin(var0, FLPVServerEvents.preAuthGameModes.remove(var0.getUUID()));
                  FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var0), new FLPVAuthResponsePacket(true, "Успешный вход!"));
                  FLPV.LOGGER.info("Player {} successfully logged in.", var2);
                  FLPVUserDataManager.refreshCoinsFromProfileApi(var0, true);
                  FLPVUserDataManager.triggerSync(var0);
                  ServerNetworkHelper.sendPointsTo(var0);
                  ServerNetworkHelper.sendScoresTo(var0);
                  ServerNetworkHelper.sendEconomyTo(var0);
                  ServerNetworkHelper.sendGameStateTo(var0);
                  FLPVAirstrike.syncToPlayer(var0);
               } else {
                  if (LOGIN_FAILS.size() > 2048) {
                     LOGIN_FAILS.clear();
                  }

                  long[] var7 = LOGIN_FAILS.computeIfAbsent(var2.toLowerCase(Locale.ROOT), var0x -> new long[2]);
                  var7[0]++;
                  var7[1] = System.currentTimeMillis() + Math.min(60000L, 1000L << (int)Math.min(var7[0], 6L));
                  FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var0), new FLPVAuthResponsePacket(false, "Неверный пароль!"));
                  if (var7[0] >= 10L) {
                     var7[0] = 5L;
                     var0.connection.disconnect(Component.literal("Слишком много неверных попыток входа."));
                  }
               }
            } else {
               register(var2, var1);
               setAuthenticated(var0.getUUID(), true);
               FLPVServerEvents.restoreAfterLogin(var0, FLPVServerEvents.preAuthGameModes.remove(var0.getUUID()));
               FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var0), new FLPVAuthResponsePacket(true, "Регистрация успешна!"));
               FLPV.LOGGER.info("Player {} successfully registered and logged in.", var2);
               FLPVUserDataManager.refreshCoinsFromProfileApi(var0, true);
               FLPVUserDataManager.triggerSync(var0);
               ServerNetworkHelper.sendPointsTo(var0);
               ServerNetworkHelper.sendScoresTo(var0);
               ServerNetworkHelper.sendEconomyTo(var0);
               ServerNetworkHelper.sendGameStateTo(var0);
               FLPVAirstrike.syncToPlayer(var0);
            }
         }
      } else {
         if (isAuthenticated(var0.getUUID())) {
            FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var0), new FLPVAuthResponsePacket(true, "Успешный вход!"));
         } else {
            FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var0), new FLPVAuthStatusPacket(var3));
         }
      }
   }

   private static String bytesToHex(byte[] var0) {
      StringBuilder var1 = new StringBuilder();

      for (byte var5 : var0) {
         String var6 = Integer.toHexString(255 & var5);
         if (var6.length() == 1) {
            var1.append('0');
         }

         var1.append(var6);
      }

      return var1.toString();
   }

   private static String legacyHash(String var0) {
      try {
         MessageDigest var1 = MessageDigest.getInstance("SHA-256");
         byte[] var2 = var1.digest(var0.getBytes(StandardCharsets.UTF_8));
         return bytesToHex(var2);
      } catch (Exception var3) {
         throw new RuntimeException(var3);
      }
   }

   private static String computeSaltedHash(String var0, String var1) {
      try {
         MessageDigest var2 = MessageDigest.getInstance("SHA-256");
         var2.update(var0.getBytes(StandardCharsets.UTF_8));
         byte[] var3 = var2.digest(var1.getBytes(StandardCharsets.UTF_8));
         return bytesToHex(var3);
      } catch (Exception var4) {
         throw new RuntimeException(var4);
      }
   }

   private static String pbkdf2(String var0, String var1, int var2) {
      try {
         SecretKeyFactory var3 = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
         PBEKeySpec var4 = new PBEKeySpec(var1.toCharArray(), var0.getBytes(StandardCharsets.UTF_8), var2, 256);
         return bytesToHex(var3.generateSecret(var4).getEncoded());
      } catch (GeneralSecurityException var5) {
         throw new RuntimeException(var5);
      }
   }

   public static String hash(String var0) {
      byte[] var1 = new byte[16];
      SECURE_RANDOM.nextBytes(var1);
      String var2 = bytesToHex(var1);
      return "$S3$" + var2 + "$120000$" + pbkdf2(var2, var0, 120000);
   }
}
