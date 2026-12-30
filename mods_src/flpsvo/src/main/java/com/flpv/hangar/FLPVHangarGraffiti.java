package com.flpv.hangar;

import com.flpv.FLPV;
import com.flpv.apps.FLPVApps;
import com.flpv.apps.FLPVJson;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;
import java.util.zip.CRC32;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVHangarGraffiti {
   public static final int MAX_BYTES = 3000000;
   public static final int MAX_SIDE = 2048;
   public static final int CHUNK = 200000;
   private static final Map<UUID, FLPVHangarGraffiti.Upload> UPLOADS = new HashMap<>();
   private static final Map<String, long[]> VERSIONS = new HashMap<>();
   private static long lastIndex;
   private static int lastIndexHash;
   private static long lastIndexSent;
   private static boolean dirty = true;

   private FLPVHangarGraffiti() {
   }

   private static Path dir() {
      return FLPVJson.dir().resolve("hangar_graffiti");
   }

   private static boolean safeId(String var0) {
      return var0 != null && var0.matches("[a-zA-Z0-9]{1,16}");
   }

   public static synchronized byte[] read(String var0) {
      if (!safeId(var0)) {
         return null;
      } else {
         try {
            Path var1 = dir().resolve(var0 + ".png");
            return Files.isRegularFile(var1) ? Files.readAllBytes(var1) : null;
         } catch (IOException var2) {
            return null;
         }
      }
   }

   public static synchronized long version(String var0) {
      if (!safeId(var0)) {
         return 0L;
      } else {
         try {
            Path var1 = dir().resolve(var0 + ".png");
            if (!Files.isRegularFile(var1)) {
               return 0L;
            } else {
               long var2 = Files.getLastModifiedTime(var1).toMillis() ^ Files.size(var1);
               long[] var4 = VERSIONS.get(var0);
               if (var4 != null && var4[0] == var2) {
                  return var4[1];
               } else {
                  CRC32 var5 = new CRC32();
                  var5.update(Files.readAllBytes(var1));
                  VERSIONS.put(var0, new long[]{var2, var5.getValue()});
                  return var5.getValue();
               }
            }
         } catch (IOException var6) {
            return 0L;
         }
      }
   }

   public static synchronized void resetForTests() {
      UPLOADS.clear();
      VERSIONS.clear();
      dirty = true;

      try {
         Path var0 = dir();
         if (Files.isDirectory(var0)) {
            try (Stream<Path> var1 = Files.list(var0)) {
               for (Path var3 : (Iterable<Path>)var1::iterator) {
                  Files.deleteIfExists(var3);
               }
            }
         }
      } catch (IOException var6) {
      }
   }

   public static void markDirty() {
      dirty = true;
   }

   private static boolean isContainer(byte[] var0) {
      return var0.length > 6 && var0[0] == 70 && var0[1] == 80 && var0[2] == 84 && var0[3] == 49;
   }

   private static String checkPng(byte[] var0, int var1, int var2) {
      if (var2 < 33) {
         return "Рисунок пустой.";
      } else if ((var0[var1] & 255) == 137 && var0[var1 + 1] == 80 && var0[var1 + 2] == 78 && var0[var1 + 3] == 71) {
         int var3 = (var0[var1 + 16] & 255) << 24 | (var0[var1 + 17] & 255) << 16 | (var0[var1 + 18] & 255) << 8 | var0[var1 + 19] & 255;
         int var4 = (var0[var1 + 20] & 255) << 24 | (var0[var1 + 21] & 255) << 16 | (var0[var1 + 22] & 255) << 8 | var0[var1 + 23] & 255;
         return var3 >= 16 && var4 >= 16 && var3 <= 2048 && var4 <= 2048 ? null : "Размер рисунка вне допустимого: " + var3 + " x " + var4;
      } else {
         return "Это не PNG.";
      }
   }

   public static String check(byte[] var0) {
      if (var0 == null || var0.length < 33) {
         return "Рисунок пустой.";
      } else if (var0.length > 3000000) {
         return "Рисунок слишком большой.";
      } else if (!isContainer(var0)) {
         return checkPng(var0, 0, var0.length);
      } else {
         try {
            DataInputStream var1 = new DataInputStream(new ByteArrayInputStream(var0, 4, var0.length - 4));
            int var2 = var1.readUnsignedShort();
            if (var2 >= 1 && var2 <= 16) {
               int var3 = 6;

               for (int var4 = 0; var4 < var2; var4++) {
                  String var5 = var1.readUTF();
                  var3 += 2 + var5.getBytes(StandardCharsets.UTF_8).length;
                  if (!var5.matches("[a-zA-Z0-9]{1,16}")) {
                     return "У части рисунка неверное имя.";
                  }

                  int var6 = var1.readInt();
                  var3 += 4;
                  if (var6 < 33 || var3 + var6 > var0.length) {
                     return "Рисунок повреждён.";
                  }

                  String var7 = checkPng(var0, var3, var6);
                  if (var7 != null) {
                     return var7;
                  }

                  if (var1.skipBytes(var6) != var6) {
                     return "Рисунок повреждён.";
                  }

                  var3 += var6;
               }

               return null;
            } else {
               return "В рисунке неверное число частей.";
            }
         } catch (IOException var8) {
            return "Рисунок повреждён.";
         }
      }
   }

   public static synchronized String save(String var0, byte[] var1) {
      if (!safeId(var0)) {
         return "Неверная машина.";
      } else {
         String var2 = check(var1);
         if (var2 != null) {
            return var2;
         } else {
            try {
               Files.createDirectories(dir());
               Path var3 = dir().resolve(var0 + ".png");
               Path var4 = dir().resolve(var0 + ".png.tmp");
               Files.write(var4, var1);
               Files.move(var4, var3, StandardCopyOption.REPLACE_EXISTING);
               VERSIONS.remove(var0);
               dirty = true;
               return null;
            } catch (IOException var5) {
               FLPV.LOGGER.warn("Graffiti: cannot save {}", var0, var5);
               return "Не удалось сохранить рисунок.";
            }
         }
      }
   }

   public static synchronized void delete(String var0) {
      if (safeId(var0)) {
         try {
            Files.deleteIfExists(dir().resolve(var0 + ".png"));
         } catch (IOException var2) {
         }

         VERSIONS.remove(var0);
         dirty = true;
      }
   }

   public static synchronized String begin(ServerPlayer var0, String var1, int var2) {
      if (var2 >= 33 && var2 <= 3000000) {
         FLPVHangarGraffiti.Upload var3 = new FLPVHangarGraffiti.Upload();
         var3.vehicleId = var1;
         var3.total = var2;
         UPLOADS.put(var0.getUUID(), var3);
         return null;
      } else {
         return "Рисунок слишком большой.";
      }
   }

   public static synchronized String chunk(ServerPlayer var0, byte[] var1) {
      FLPVHangarGraffiti.Upload var2 = UPLOADS.get(var0.getUUID());
      if (var2 == null) {
         return "Загрузка не начата.";
      } else if (var2.data.size() + var1.length > var2.total) {
         UPLOADS.remove(var0.getUUID());
         return "Рисунок больше, чем заявлено.";
      } else {
         var2.data.write(var1, 0, var1.length);
         return null;
      }
   }

   public static synchronized Map.Entry<String, byte[]> finish(ServerPlayer var0, String[] var1) {
      FLPVHangarGraffiti.Upload var2 = UPLOADS.remove(var0.getUUID());
      if (var2 == null) {
         var1[0] = "Загрузка не начата.";
         return null;
      } else if (var2.data.size() != var2.total) {
         var1[0] = "Рисунок пришёл не целиком.";
         return null;
      } else {
         byte[] var3 = var2.data.toByteArray();
         String var4 = check(var3);
         if (var4 != null) {
            var1[0] = var4;
            return null;
         } else {
            return Map.entry(var2.vehicleId, var3);
         }
      }
   }

   public static List<FLPVHangarGraffiti.Entry> index(MinecraftServer var0) {
      ArrayList var1 = new ArrayList();

      for (Map.Entry var3 : FLPVHangarStore.allWithGraffiti()) {
         FLPVHangarStore.Vehicle var4 = (FLPVHangarStore.Vehicle)var3.getValue();
         if ("OUT".equals(var4.status) && !var4.outEntity.isEmpty()) {
            long var5 = version(var4.id);
            if (var5 != 0L) {
               var1.add(new FLPVHangarGraffiti.Entry(var4.outEntity, var4.id, var5));
            }
         }
      }

      for (UUID var9 : FLPVHangarSessions.players()) {
         FLPVHangarSessions.Session var10 = FLPVHangarSessions.get(var9);
         if (var10 != null && !var10.showroomUuid.isEmpty() && var10.selected != null && var10.selected.startsWith("p:")) {
            FLPVHangarStore.Vehicle var11 = FLPVHangarStore.findPersonal(var9, var10.selected.substring(2));
            if (var11 != null && !var11.graffiti.isEmpty()) {
               long var6 = version(var11.graffiti);
               if (var6 != 0L) {
                  var1.add(new FLPVHangarGraffiti.Entry(var10.showroomUuid, var11.graffiti, var6));
               }
            }
         }
      }

      return var1;
   }

   private static void writeIndex(FriendlyByteBuf var0, List<FLPVHangarGraffiti.Entry> var1) {
      var0.writeVarInt(var1.size());

      for (FLPVHangarGraffiti.Entry var3 : var1) {
         var0.writeUtf(var3.entityUuid(), 40);
         var0.writeUtf(var3.id(), 16);
         var0.writeLong(var3.version());
      }
   }

   public static void sendIndex(ServerPlayer var0, List<FLPVHangarGraffiti.Entry> var1) {
      FLPVApps.send(var0, "hangar", 5, var1x -> writeIndex(var1x, var1));
   }

   public static void sendData(ServerPlayer var0, String var1) {
      byte[] var2 = read(var1);
      if (var2 != null) {
         long var3 = version(var1);
         int var5 = (var2.length + 200000 - 1) / 200000;

         for (int var6 = 0; var6 < var5; var6++) {
            int var7 = var6 * 200000;
            int var8 = Math.min(var2.length, var7 + 200000);
            byte[] var9 = Arrays.copyOfRange(var2, var7, var8);
            int var10 = var6;
            FLPVApps.send(var0, "hangar", 6, var6x -> {
               var6x.writeUtf(var1, 16);
               var6x.writeLong(var3);
               var6x.writeVarInt(var5);
               var6x.writeVarInt(var10);
               var6x.writeByteArray(var9);
            });
         }
      }
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END) {
         long var1 = System.currentTimeMillis();
         if (var1 - lastIndex >= (dirty ? 400L : 5000L)) {
            lastIndex = var1;
            boolean var3 = dirty;
            dirty = false;
            MinecraftServer var4 = var0.getServer();

            try {
               List var5 = index(var4);
               int var6 = var5.hashCode();
               if (!var3 && var6 == lastIndexHash && var1 - lastIndexSent < 60000L) {
                  return;
               }

               lastIndexHash = var6;
               lastIndexSent = var1;

               for (ServerPlayer var8 : var4.getPlayerList().getPlayers()) {
                  sendIndex(var8, var5);
               }
            } catch (Throwable var9) {
               FLPV.LOGGER.warn("Graffiti: the index failed", var9);
            }
         }
      }
   }

   @SubscribeEvent
   public static void onLogin(PlayerLoggedInEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         dirty = true;
      }
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent var0) {
      synchronized (FLPVHangarGraffiti.class) {
         UPLOADS.remove(var0.getEntity().getUUID());
      }
   }

   public record Entry(String entityUuid, String id, long version) {
   }

   private static final class Upload {
      String vehicleId;
      int total;
      final ByteArrayOutputStream data = new ByteArrayOutputStream();
      long startedAt = System.currentTimeMillis();
   }
}
