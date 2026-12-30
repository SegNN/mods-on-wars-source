package com.flpv.faction;

import com.flpv.apps.FLPVJson;
import com.flpv.apps.FLPVPlayerIds;
import com.flpv.data.FLPVRanks;
import com.flpv.data.FLPVSignatureData;
import com.flpv.data.FLPVSoldierCard;
import com.flpv.data.FLPVTeam;
import com.flpv.org.FLPVOrgs;
import com.flpv.server.FLPVLevels;
import com.flpv.server.FLPVServerEvents;
import com.flpv.server.FLPVTeams;
import com.flpv.server.FLPVUnits;
import com.flpv.server.FLPVUserDataManager;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.server.ServerLifecycleHooks;

public final class FLPVServiceRecord {
   private static final ZoneId MSK = ZoneId.of("Europe/Moscow");
   private static FLPVServiceRecord.FileState state;

   private FLPVServiceRecord() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("service_records.json");
   }

   private static FLPVServiceRecord.FileState state() {
      if (state == null) {
         state = FLPVJson.read(file(), FLPVServiceRecord.FileState.class);
         if (state == null || state.players == null) {
            state = new FLPVServiceRecord.FileState();
         }
      }

      return state;
   }

   private static String clean(String var0, int var1) {
      String var2 = var0 == null ? "" : var0.replaceAll("[§\\p{Cntrl}]", "").trim();
      return var2.length() > var1 ? var2.substring(0, var1) : var2;
   }

   public static synchronized void add(UUID var0, String var1, String var2) {
      if (var0 != null) {
         FLPVServiceRecord.Line var3 = new FLPVServiceRecord.Line();
         var3.ts = System.currentTimeMillis();
         var3.text = clean(var1, 90);
         var3.by = clean(var2, 32);
         List var4 = state().players.computeIfAbsent(var0.toString(), var0x -> new ArrayList<>());
         var4.add(var3);

         while (var4.size() > 60) {
            var4.remove(0);
         }

         FLPVJson.write(file(), state(), false);
      }
   }

   public static void add(UUID var0, String var1) {
      String var2 = FLPVFactionLog.actor();
      add(var0, var1, "Администратор".equals(var2) ? "Штаб" : var2);
   }

   public static synchronized void clear(UUID var0) {
      if (var0 != null && state().players.remove(var0.toString()) != null) {
         FLPVJson.write(file(), state(), false);
      }
   }

   public static synchronized void clearAll() {
      if (!state().players.isEmpty()) {
         state().players.clear();
         FLPVJson.write(file(), state(), false);
      }
   }

   private static synchronized List<FLPVSoldierCard.Entry> lines(UUID var0, String var1) {
      ArrayList<FLPVSoldierCard.Entry> var2 = new ArrayList<>();
      List<FLPVServiceRecord.Line> var3 = state().players.get(var0.toString());
      boolean var4 = var3 != null && var3.stream().anyMatch(var0x -> var0x.text.startsWith("Зачислен"));
      if (!var4 && var1 != null && !var1.isBlank()) {
         try {
            long var5 = LocalDate.parse(var1, DateTimeFormatter.ofPattern("dd.MM.yyyy")).atTime(12, 0).atZone(MSK).toInstant().toEpochMilli();
            var2.add(new FLPVSoldierCard.Entry(var5, "Оформлен на службу", "Вербовщик"));
         } catch (RuntimeException var7) {
         }
      }

      if (var3 != null) {
         for (FLPVServiceRecord.Line var6 : var3) {
            var2.add(new FLPVSoldierCard.Entry(var6.ts, var6.text, var6.by));
         }
      }

      return var2;
   }

   private static String unitName(FLPVRanks.Subdivision var0) {
      if (var0 == FLPVRanks.Subdivision.NONE) {
         return "";
      } else if (var0 == FLPVRanks.Subdivision.VS) {
         return "ВВС";
      } else {
         String var1 = var0.getFullName().toLowerCase(Locale.ROOT);
         return Character.toUpperCase(var1.charAt(0)) + var1.substring(1);
      }
   }

   public static String unit(FLPVRanks.Subdivision var0) {
      return var0 == null ? "" : unitName(var0);
   }

   public static FLPVSoldierCard card(UUID var0, String var1, boolean var2) {
      FLPVUserDataManager.UserData var3 = FLPVUserDataManager.getUserData(var0, var1);
      FLPVTeam var4 = FLPVTeams.teamOf(var0);
      FLPVOrgs.Org var5 = FLPVOrgs.of(var0);
      boolean var6 = var5 != null && var5.isPmc();
      boolean var7 = var3 != null && var3.firstName != null && !var3.firstName.isBlank() && var3.lastName != null && !var3.lastName.isBlank();
      MinecraftServer var8 = ServerLifecycleHooks.getCurrentServer();
      boolean var9 = var8 != null && var8.getPlayerList().getPlayer(var0) != null;
      long var10 = var9 ? FLPVServerEvents.PLAYTIME_TICKS.getOrDefault(var0, 0) / 20 : 0L;
      return new FLPVSoldierCard(
         var0,
         var1,
         var7 ? var3.firstName : "",
         var7 ? var3.lastName : "",
         var7 ? var3.age : 0,
         var7 ? var3.gender : "",
         String.valueOf(FLPVPlayerIds.idOf(var0, var1)),
         var6 ? "ЧВК «" + var5.name + "»" : (var4.isPlayable() ? var4.label() : ""),
         var6 ? 0 : var4.ordinal(),
         FLPVLevels.getRankLevel(var0),
         var6 ? "Боец ЧВК" : (var4.isPlayable() ? FLPVLevels.getRank(var0).getDisplayName() : "Гражданский"),
         unitName(FLPVUnits.getUnit(var0)),
         !var4.isPlayable() && !var6 ? "" : FLPVDossier.post(var0, var4),
         (var3 == null ? 0L : var3.playtimeSeconds) + var10,
         var7 ? FLPVSignatureData.fromBase64(var3.signature) : FLPVSignatureData.EMPTY,
         var2 ? lines(var0, var3 == null ? "" : var3.factionJoinDate) : List.of()
      );
   }

   public static synchronized void resetForTests() {
      state = new FLPVServiceRecord.FileState();
   }

   private static final class FileState {
      Map<String, List<FLPVServiceRecord.Line>> players = new HashMap<>();
   }

   public static final class Line {
      public long ts;
      public String text = "";
      public String by = "";
   }
}
