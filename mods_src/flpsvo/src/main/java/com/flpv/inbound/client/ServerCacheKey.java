package com.flpv.inbound.client;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.world.level.storage.LevelResource;

public record ServerCacheKey(String key, List<String> legacyKeys) {
   private static final int DEFAULT_PORT = 25565;
   private static final Pattern UNSAFE = Pattern.compile("[^A-Za-z0-9._-]");

   public static ServerCacheKey current() {
      Minecraft var0 = Minecraft.getInstance();
      ServerData var1 = var0.getCurrentServer();
      if (var1 != null && var1.ip != null) {
         return fromAddress(var1.ip);
      } else {
         IntegratedServer var2 = var0.getSingleplayerServer();
         Path var3 = var2 == null ? null : var2.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize().getFileName();
         return new ServerCacheKey("local_" + (var3 == null ? "world" : safe(var3.toString())), List.of());
      }
   }

   public static ServerCacheKey fromAddress(String var0) {
      ServerAddress var1 = ServerAddress.parseString(var0);
      String var2 = var1.getHost().toLowerCase(Locale.ROOT);
      int var3 = var1.getPort();
      boolean var4 = var2.contains(":");
      String var5 = var4 ? "[" + URLEncoder.encode(var2, StandardCharsets.UTF_8) + "]" : safe(var2);
      String var6 = var5 + (var3 == 25565 ? "" : "_" + var3);
      String var7 = var4 ? "[" + var2 + "]" : var2;
      String var8 = safe(var7 + ":" + var3);
      String var9 = safe(var0);
      List var10 = var3 != 25565 ? List.of(var8, var9) : (var4 ? List.of(safe(var7), var8, safe(var2), var9) : List.of(safe(var2), var8, var9));
      return new ServerCacheKey(var6, var10);
   }

   public Path directory(Path var1) throws IOException {
      Path var2 = var1.resolve(this.key);
      if (!Files.exists(var2) && !this.legacyKeys.isEmpty()) {
         try (Stream<Path> var3 = Files.list(var1)) {
            List<Path> var4 = var3.filter(var0 -> Files.isDirectory(var0)).sorted(Comparator.comparing(var0 -> var0.getFileName().toString())).toList();

            for (String var6 : this.legacyKeys) {
               Path var7 = var1.resolve(var6);
               if (var4.contains(var7)) {
                  return var7;
               }

               for (Path var9 : var4) {
                  if (var9.getFileName().toString().equalsIgnoreCase(var6)) {
                     return var9;
                  }
               }
            }
         } catch (NoSuchFileException var13) {
         }

         return var2;
      } else {
         return var2;
      }
   }

   private static String safe(String var0) {
      return UNSAFE.matcher(var0).replaceAll("_");
   }
}
