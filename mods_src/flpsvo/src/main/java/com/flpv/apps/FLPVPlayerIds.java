package com.flpv.apps;

import java.nio.file.Path;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.server.level.ServerPlayer;

public final class FLPVPlayerIds {
   private static final SecureRandom RANDOM = new SecureRandom();
   private static final Map<UUID, FLPVPlayerIds.Row> BY_UUID = new HashMap<>();
   private static final Map<Integer, FLPVPlayerIds.Row> BY_ID = new HashMap<>();
   private static boolean loaded;
   private static boolean dirty;

   private FLPVPlayerIds() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("player_ids.json");
   }

   private static synchronized void ensureLoaded() {
      if (!loaded) {
         loaded = true;
         FLPVPlayerIds.FileState var0 = FLPVJson.read(file(), FLPVPlayerIds.FileState.class);
         if (var0 != null && var0.players != null) {
            for (FLPVPlayerIds.Row var2 : var0.players) {
               try {
                  if (var2 != null && var2.uuid != null && var2.id >= 10000000 && var2.id <= 99999999) {
                     UUID var3 = UUID.fromString(var2.uuid);
                     if (!BY_UUID.containsKey(var3) && !BY_ID.containsKey(var2.id)) {
                        BY_UUID.put(var3, var2);
                        BY_ID.put(var2.id, var2);
                     }
                  }
               } catch (IllegalArgumentException var4) {
               }
            }
         }
      }
   }

   public static synchronized int idOf(UUID var0, String var1) {
      ensureLoaded();
      FLPVPlayerIds.Row var2 = BY_UUID.get(var0);
      if (var2 == null) {
         var2 = new FLPVPlayerIds.Row();
         var2.uuid = var0.toString();
         var2.name = var1 == null ? "?" : var1;

         int var3;
         do {
            var3 = 10000000 + RANDOM.nextInt(90000000);
         } while (BY_ID.containsKey(var3));

         var2.id = var3;
         BY_UUID.put(var0, var2);
         BY_ID.put(var3, var2);
         dirty = true;
         flush();
      } else if (var1 != null && !var1.equals(var2.name)) {
         var2.name = var1;
         dirty = true;
      }

      return var2.id;
   }

   public static int idOf(ServerPlayer var0) {
      return idOf(var0.getUUID(), var0.getGameProfile().getName());
   }

   public static synchronized UUID uuidOf(int var0) {
      ensureLoaded();
      FLPVPlayerIds.Row var1 = BY_ID.get(var0);
      return var1 == null ? null : UUID.fromString(var1.uuid);
   }

   public static synchronized String nameOf(UUID var0) {
      ensureLoaded();
      FLPVPlayerIds.Row var1 = BY_UUID.get(var0);
      return var1 == null ? null : var1.name;
   }

   public static synchronized Map<UUID, String> all() {
      ensureLoaded();
      HashMap var0 = new HashMap();

      for (Entry var2 : BY_UUID.entrySet()) {
         if (((FLPVPlayerIds.Row)var2.getValue()).name != null) {
            var0.put((UUID)var2.getKey(), ((FLPVPlayerIds.Row)var2.getValue()).name);
         }
      }

      return var0;
   }

   public static synchronized String nameOfId(int var0) {
      ensureLoaded();
      FLPVPlayerIds.Row var1 = BY_ID.get(var0);
      return var1 == null ? null : var1.name;
   }

   public static void touch(ServerPlayer var0) {
      idOf(var0);
   }

   public static synchronized void flush() {
      if (loaded && dirty) {
         FLPVPlayerIds.FileState var0 = new FLPVPlayerIds.FileState();
         var0.players = new ArrayList<>(BY_UUID.values());
         FLPVJson.write(file(), var0, false);
         dirty = false;
      }
   }

   private static final class FileState {
      List<FLPVPlayerIds.Row> players = new ArrayList<>();
   }

   private static final class Row {
      String uuid;
      String name;
      int id;
   }
}
