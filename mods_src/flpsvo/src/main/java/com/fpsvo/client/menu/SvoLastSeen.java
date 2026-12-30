package com.fpsvo.client.menu;

import com.flpv.client.FLPVClientData;
import com.flpv.client.hud.FLPVWipeBarHud;
import com.flpv.client.org.OrgTags;
import com.flpv.data.FLPVTeam;
import com.flpv.server.FLPVLevels;
import com.fpsvo.FPSVO;
import com.google.gson.Gson;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.loading.FMLPaths;

public final class SvoLastSeen {
   private static final long DAY = 86400000L;
   private static final Gson GSON = new Gson();
   private static SvoLastSeen.Data data;
   private static int ticks;

   private SvoLastSeen() {
   }

   private static Path file() {
      return FMLPaths.CONFIGDIR.get().resolve("fpsvo").resolve("last_seen.json");
   }

   static synchronized SvoLastSeen.Data get() {
      if (data != null) {
         return data;
      } else {
         try {
            if (Files.exists(file())) {
               data = (SvoLastSeen.Data)GSON.fromJson(Files.readString(file(), StandardCharsets.UTF_8), SvoLastSeen.Data.class);
            }
         } catch (Throwable var1) {
            FPSVO.LOGGER.warn("fpsvo: last_seen.json could not be read: {}", var1.toString());
         }

         if (data == null) {
            data = new SvoLastSeen.Data();
         }

         if (data.side == null) {
            data.side = "";
         }

         if (data.rank == null) {
            data.rank = "";
         }

         return data;
      }
   }

   static void save() {
      try {
         Files.createDirectories(file().getParent());
         Files.writeString(file(), GSON.toJson(get()), StandardCharsets.UTF_8);
      } catch (Throwable var1) {
         FPSVO.LOGGER.warn("fpsvo: last_seen.json could not be written: {}", var1.toString());
      }
   }

   public static void tick() {
      Minecraft var0 = Minecraft.getInstance();
      if (var0.level != null && var0.player != null) {
         if (++ticks % 600 == 200 && !var0.hasSingleplayerServer()) {
            SvoLastSeen.Data var1 = get();
            long var2 = System.currentTimeMillis() - FLPVWipeBarHud.serverNow();
            long var4 = 0L;
            long var6 = 0L;
            if (FLPVWipeBarHud.isActive() && FLPVWipeBarHud.startMs() > 0L) {
               var4 = FLPVWipeBarHud.startMs() + var2;
               var6 = var4 + FLPVWipeBarHud.days() * 86400000L;
            }

            FLPVTeam var8 = FLPVClientData.team();
            String var9 = OrgTags.isPmc(var0.player.getUUID()) ? "ЧВК" : (var8 == FLPVTeam.RED ? "РФ" : (var8 == FLPVTeam.BLUE ? "НАТО" : ""));
            String var10 = var9.isEmpty() ? "" : FLPVLevels.getRankNameForIndex(FLPVLevels.getRankIndex(FLPVClientData.clientRankXp)).toUpperCase(Locale.ROOT);
            OrgTags.Tag var11 = OrgTags.of(var0.player.getUUID());
            boolean var12 = var11 != null && "sso".equals(var11.type());
            if (Math.abs(var4 - var1.start) >= 60000L
               || Math.abs(var6 - var1.end) >= 60000L
               || !var9.equals(var1.side)
               || !var10.equals(var1.rank)
               || var12 != var1.sso) {
               var1.start = var4;
               var1.end = var6;
               var1.side = var9;
               var1.rank = var10;
               var1.sso = var12;
               save();
            }
         }
      } else {
         ticks = 0;
      }
   }

   static String day() {
      SvoLastSeen.Data var0 = get();
      long var1 = System.currentTimeMillis();
      return var0.start > 0L && var1 >= var0.start && var1 < var0.end
         ? (var1 - var0.start) / 86400000L + 1L + " ИЗ " + Math.max(1L, Math.round((var0.end - var0.start) / 8.64E7))
         : null;
   }

   static String who() {
      SvoLastSeen.Data var0 = get();
      return var0.side.isEmpty() ? "" : (var0.rank.isEmpty() ? var0.side : var0.rank + " · " + var0.side);
   }

   public static final class Data {
      public long start;
      public long end;
      public String side = "";
      public String rank = "";
      public boolean sso;
      public int starts;
   }
}
