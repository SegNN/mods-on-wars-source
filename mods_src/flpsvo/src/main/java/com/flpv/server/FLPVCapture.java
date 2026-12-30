package com.flpv.server;

import com.flpv.FLPV;
import com.flpv.apps.FLPVApps;
import com.flpv.apps.FLPVJson;
import com.flpv.contracts.FLPVJobUnits;
import com.flpv.data.FLPVTeam;
import com.flpv.economy.FLPVBattleCoins;
import com.flpv.economy.FLPVResearch;
import com.flpv.economy.FLPVTrophies;
import com.flpv.economy.FLPVUnitPerks;
import com.flpv.knock.FLPVKnockState;
import com.flpv.org.FLPVOrgResearch;
import com.flpv.org.FLPVOrgs;
import com.flpv.org.FLPVPmcZones;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.server.moderation.FLPVAfk;
import com.flpv.supplier.FLPVGrid;
import com.fpsvo.campaign.SvoCampaign;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVCapture {
   public static final String APP = "cap";
   public static final int S_STATE = 1;
   public static final ZoneId MOSCOW = ZoneId.of("Europe/Moscow");
   public static final long LOSER_TURN_MS = 86400000L;
   public static final List<String> DEFAULT_BASE_CELLS = List.of("A1", "B1", "C1", "F1", "G1", "G6", "F7", "G7");
   public static final Map<String, String> DEFAULT_BASE_OWNERS = Map.of("F7", "red", "G7", "red", "G6", "red", "A1", "blue", "B1", "blue", "C1", "blue");
   public static final Map<String, String> ONCE_OWNERS_R50 = Map.of();
   private static FLPVCapture.State state = new FLPVCapture.State();
   private static boolean loaded;
   private static boolean dirtySave;
   private static boolean dirtySync = true;
   private static FLPVCapture.Phase lastPhase;
   private static int secondCounter;
   private static int tickCounter;
   private static long testNow = -1L;
   private static boolean resetSquaresAtLoad;
   public static final int DECLARE_HOUR = 14;
   private static long wipeStartForTests = Long.MIN_VALUE;
   public static final int ABOVE = 15;
   public static final int BELOW = 15;
   private static final Map<UUID, Integer> HOLD_SECONDS = new HashMap<>();
   public static final int KILL_DOLLARS = 40;
   private static final Set<String> CAPTURE_PAID = new HashSet<>();
   private static final Map<String, Long> KILLS = new HashMap<>();
   static final long KILL_REPEAT_MS = 180000L;
   public static final int ENEMY_GROUND_KILL_DOLLARS = 25;
   public static final int CAPTURE_DOLLARS = 10;
   private static final Map<String, Long> GROUND_KILLS = new ConcurrentHashMap<>();
   static final long GROUND_REPEAT_MS = 1800000L;
   public static final int GROUND_HOUR_CAP = 250;
   private static final Map<UUID, long[]> GROUND_HOUR = new ConcurrentHashMap<>();
   public static final int SQUARE_HOUR_CAP = 600;
   private static final Map<String, Long> SQUARE_PAID = new ConcurrentHashMap<>();
   private static final Map<UUID, long[]> SQUARE_HOUR = new ConcurrentHashMap<>();
   private static final Map<Integer, int[]> SECTOR_HOLD = new HashMap<>();
   static final int MAX_SECTORS = 10000;
   static final long SECTOR_SHOW_DELAY_MS = 300000L;
   private static long[] SEC_AT;
   private static byte[] SEC_LAST;
   private static byte[] SEC_SHOWN;
   private static long secHiddenUntil;
   private static final Map<UUID, Boolean> MAY_CHOOSE = new ConcurrentHashMap<>();
   private static String autoPickNoted = "";
   private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd.MM.yyyy", Locale.ROOT);

   private static void noteFighter(FLPVCapture.Active var0, ServerPlayer var1, FLPVTeam var2) {
      if (var0 != null && var2.isPlayable()) {
         if (var0.fighters == null) {
            var0.fighters = new HashMap<>();
         }

         FLPVTrophies.Fighter var3 = var0.fighters.computeIfAbsent(var1.getUUID().toString(), var0x -> new FLPVTrophies.Fighter());
         var3.name = var1.getGameProfile().getName();
         var3.red = var2 == FLPVTeam.RED;
         if (++var3.seconds % 60 == 0) {
            dirtySave = true;
         }
      }
   }

   public static synchronized String loserTurnRefusal(FLPVTeam var0, long var1) {
      ensureLoaded();
      boolean var3 = state.chooser != null && !state.chooser.isEmpty();
      FLPVTeam var4 = FLPVTeam.parse(var3 ? state.chooser : (state.lastLoser == null ? "" : state.lastLoser));
      return var4.isPlayable() && var0 != var4 && var1 - state.lastEndedAt < 86400000L
         ? (
               var3
                  ? "Следующий квадрат выбирает сторона «" + var4.label() + "»: противник проиграл 2 боя подряд (до "
                  : "Следующий квадрат выбирает проигравшая сторона «" + var4.label() + "» (до "
            )
            + DateTimeFormatter.ofPattern("HH:mm 'МСК' dd.MM", Locale.ROOT).format(Instant.ofEpochMilli(state.lastEndedAt + 86400000L).atZone(MOSCOW))
            + ")."
         : null;
   }

   public static synchronized void setLastLoserForTests(FLPVTeam var0, long var1) {
      ensureLoaded();
      state.lastLoser = var0 != null && var0.isPlayable() ? var0.configName() : "";
      state.lastEndedAt = var1;
      state.chooser = "";
      state.loseStreak = var0 != null && var0.isPlayable() ? 1 : 0;
   }

   private FLPVCapture() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("capture.json");
   }

   private static synchronized void ensureLoaded() {
      if (!loaded) {
         loaded = true;
         FLPVCapture.State var0 = FLPVJson.read(file(), FLPVCapture.State.class);
         if (var0 != null) {
            if (var0.points == null) {
               var0.points = new ArrayList<>();
            }

            var0.fromHour = clamp(var0.fromHour, 0, 23);
            var0.toHour = clamp(var0.toHour, var0.fromHour + 1, 24);
            var0.days = clamp(var0.days, 1, 14);
            var0.finalHours = clamp(var0.finalHours, 0, 24);
            var0.captureSeconds = clamp(var0.captureSeconds, 3, 600);
            if (var0.neutralizeSeconds <= 0) {
               var0.neutralizeSeconds = (new FLPVCapture.State()).neutralizeSeconds;
            }

            var0.neutralizeSeconds = clamp(var0.neutralizeSeconds, 3, 1800);
            var0.scoreSeconds = clamp(var0.scoreSeconds, 1, 600);
            var0.killScore = clamp(var0.killScore, 0, 100);
            if (var0.baseCells == null) {
               var0.baseCells = new ArrayList<>(DEFAULT_BASE_CELLS);
               dirtySave = true;
            }

            if (var0.basesVersion < 166) {
               var0.baseOwners = new LinkedHashMap<>(DEFAULT_BASE_OWNERS);

               for (String var2 : DEFAULT_BASE_OWNERS.keySet()) {
                  if (!var0.baseCells.contains(var2) && var0.baseCells != null) {
                     var0.baseCells.add(var2);
                  }
               }

               FLPV.LOGGER.info("Capture: bases F7 G7 G6 are red, A1 B1 C1 blue now; {} capture points deleted (sectors)", var0.points.size());
               var0.points.clear();
               var0.sectors = true;
               var0.basesVersion = 166;
               dirtySave = true;
            }

            if (var0.baseOwners == null) {
               var0.baseOwners = new LinkedHashMap<>(DEFAULT_BASE_OWNERS);
               dirtySave = true;
            }

            if (var0.ownersVersion < 50) {
               var0.baseOwners.putIfAbsent("G6", "blue");
            }

            if (var0.windowVersion < 2) {
               var0.fromHour = 18;
               var0.toHour = 23;
               var0.windowVersion = 2;
               dirtySave = true;
            }

            if (var0.windowVersion < 3) {
               if (var0.oneDay == null || var0.oneDay.isEmpty()) {
                  var0.oneDay = "2026-11-17";
                  var0.oneDayFrom = 1290;
                  var0.oneDayTo = 1440;
               }

               var0.windowVersion = 3;
               dirtySave = true;
            }

            if (var0.windowVersion < 4) {
               var0.oneDay = "2026-11-18";
               var0.oneDayFrom = 1230;
               var0.oneDayTo = 1440;
               var0.windowVersion = 4;
               resetSquaresAtLoad = now() < LocalDate.of(2026, 11, 18).atStartOfDay(MOSCOW).plusMinutes(1230L).toInstant().toEpochMilli();
               dirtySave = true;
            }

            if (var0.windowVersion < 5) {
               var0.fromHour = 17;
               var0.toHour = 23;
               var0.windowVersion = 5;
               dirtySave = true;
            }

            if (var0.windowVersion < 6) {
               var0.fromHour = 13;
               var0.toHour = 17;
               var0.from2Hour = 19;
               var0.to2Hour = 22;
               var0.autoPickHour = 11;
               var0.windowVersion = 6;
               dirtySave = true;
            }

            if (var0.windowVersion < 7) {
               var0.fromHour = 13;
               var0.toHour = 18;
               var0.from2Hour = 19;
               var0.to2Hour = 24;
               var0.restDays = 1;
               var0.windowVersion = 7;
               dirtySave = true;
            }

            if (var0.from2Hour >= 0 && (var0.from2Hour < var0.toHour || var0.from2Hour > 23 || var0.to2Hour <= var0.from2Hour || var0.to2Hour > 24)) {
               var0.from2Hour = -1;
            }

            if (var0.sectorsVersion < 178) {
               var0.sectorSeconds = 30;
               var0.sectorEnemySeconds = 60;
               var0.sectorBlocks = 24;
               var0.sectorsVersion = 178;
               dirtySave = true;
            }

            var0.sectorEnemySeconds = clamp(var0.sectorEnemySeconds, 5, 600);
            var0.sectorBlocks = clamp(var0.sectorBlocks, 8, 128);
            if (var0.autoPickedDay == null) {
               var0.autoPickedDay = "";
            }

            if (var0.oneDay == null) {
               var0.oneDay = "";
            }

            if (var0.lastCell == null) {
               var0.lastCell = "";
            }

            if (var0.lastWinner == null) {
               var0.lastWinner = "";
            }

            if (var0.daysVersion < 1) {
               if (var0.days == 2) {
                  var0.days = 1;
               }

               if (var0.active != null && var0.active.days == 2 && var0.active.startDay != null && !var0.active.startDay.isEmpty()) {
                  try {
                     long var5 = at(LocalDate.parse(var0.active.startDay), var0.toHour);
                     if (now() < var5) {
                        var0.active.days = 1;
                     }
                  } catch (DateTimeParseException var4) {
                  }
               }

               var0.daysVersion = 1;
               dirtySave = true;
            }

            state = var0;
            double var6 = FLPVGrid.takeMigratedFrom();
            if (var6 > 0.0 && var0.active != null && var0.active.cell != null) {
               String var3 = FLPVGrid.codeAfterResize(var0.active.cell, var6);
               if (var3 != null) {
                  FLPV.LOGGER.info("The active square of the capture {} is {} now (the squares are bigger)", var0.active.cell, var3);
                  var0.active.cell = var3;
                  dirtySave = true;
               }
            }

            if (var0.active != null && var0.active.cell != null && var0.sectors && var0.active.secSize != Math.max(8, var0.sectorBlocks)) {
               initSectors(var0.active);
               dirtySave = true;
            }
         } else {
            state.daysVersion = 1;
            state.windowVersion = 7;
            state.sectorsVersion = 178;
         }

         applyBaseOwners();
         if (state.ownersVersion < 50) {
            applyOnceOwners();
         }

         if (resetSquaresAtLoad) {
            resetSquaresAtLoad = false;
            int var7 = resetSquares();
            FLPV.LOGGER.info("Capture: every square went back to the start once (round 127c), {} points are neutral", var7);
         }
      }
   }

   public static synchronized int resetSquares() {
      ensureLoaded();
      FLPVGrid.resetToStartMap();
      applyBaseOwners();
      int var0 = 0;

      for (FLPVCapture.Point var2 : state.points) {
         if (var2.ctl != 0.0 || !"neutral".equals(var2.owner)) {
            var0++;
         }

         var2.ctl = 0.0;
         var2.owner = "neutral";
      }

      state.lastLoser = "";
      state.lastEndedAt = 0L;
      state.loseStreak = 0;
      state.chooser = "";
      changed();
      dirtySync = true;
      return var0;
   }

   public static synchronized void applyOnceOwners() {
      for (Entry var1 : ONCE_OWNERS_R50.entrySet()) {
         int[] var2 = FLPVGrid.parse((String)var1.getKey());
         FLPVTeam var3 = FLPVTeam.parse((String)var1.getValue());
         if (var2 != null && var3.isPlayable() && var2[0] < FLPVGrid.columns() && var2[1] < FLPVGrid.rows()) {
            FLPVGrid.setOwner(new FLPVGrid.Cell(var2[0], var2[1]), var3);
         }
      }

      state.ownersVersion = 50;
      dirtySave = true;
      dirtySync = true;
   }

   public static synchronized void applyBaseOwners() {
      if (state.baseOwners != null) {
         for (Entry var1 : state.baseOwners.entrySet()) {
            int[] var2 = FLPVGrid.parse((String)var1.getKey());
            FLPVTeam var3 = FLPVTeam.parse((String)var1.getValue());
            if (var2 != null && var3.isPlayable() && var2[0] < FLPVGrid.columns() && var2[1] < FLPVGrid.rows()) {
               FLPVGrid.Cell var4 = new FLPVGrid.Cell(var2[0], var2[1]);
               if (FLPVGrid.ownerOf(var4) != var3) {
                  FLPVGrid.setOwner(var4, var3);
                  dirtySync = true;
               }
            }
         }
      }
   }

   private static int clamp(int var0, int var1, int var2) {
      return Math.max(var1, Math.min(var2, var0));
   }

   private static synchronized void save() {
      dirtySave = false;
      FLPVJson.write(file(), state, true);
   }

   public static synchronized void resetForTests() {
      loaded = true;
      state = new FLPVCapture.State();
      dirtySave = false;
      dirtySync = true;
      lastPhase = null;
      secondCounter = 0;
      testNow = -1L;
      wipeStartForTests = -1L;
      KILLS.clear();
      CAPTURE_PAID.clear();
      save();
   }

   public static synchronized void setNowForTests(long var0) {
      testNow = var0;
   }

   public static synchronized void setWipeStartForTests(long var0) {
      wipeStartForTests = var0;
   }

   private static long wipeStart() {
      long var0 = wipeStartForTests;
      if (var0 != Long.MIN_VALUE) {
         return Math.max(0L, var0);
      } else {
         FLPVWipe.Snapshot var2 = FLPVWipe.snapshot();
         return var2.active() ? Math.max(0L, var2.startMs()) : 0L;
      }
   }

   public static long declareOpensAt() {
      long var0 = wipeStart();
      if (var0 <= 0L) {
         return 0L;
      } else {
         LocalDate var2 = Instant.ofEpochMilli(var0).atZone(MOSCOW).toLocalDate().plusDays(1L);
         return at(var2, 14);
      }
   }

   public static String declareOpensText(long var0) {
      return DateTimeFormatter.ofPattern("HH:mm 'МСК' dd.MM.yyyy", Locale.ROOT).format(Instant.ofEpochMilli(var0).atZone(MOSCOW));
   }

   public static String declareClosed(long var0) {
      long var2 = declareOpensAt();
      return var2 > 0L && var0 < var2 ? "Объявлять захват квадратов можно с " + declareOpensText(var2) + " — на следующий день после старта вайпа." : null;
   }

   private static long now() {
      return testNow >= 0L ? testNow : System.currentTimeMillis();
   }

   private static long at(LocalDate var0, int var1) {
      return var0.atStartOfDay(MOSCOW).plusHours(var1).toInstant().toEpochMilli();
   }

   private static long fromMs(LocalDate var0) {
      return winFrom(var0, 0);
   }

   private static long toMs(LocalDate var0) {
      return winTo(var0, winCount(var0) - 1);
   }

   private static boolean ownDay(LocalDate var0) {
      return state != null && state.oneDay != null && state.oneDay.equals(var0.toString()) && state.oneDayTo > state.oneDayFrom;
   }

   private static int winCount(LocalDate var0) {
      return !ownDay(var0) && state.from2Hour >= 0 ? 2 : 1;
   }

   private static long winFrom(LocalDate var0, int var1) {
      return ownDay(var0)
         ? var0.atStartOfDay(MOSCOW).plusMinutes(state.oneDayFrom).toInstant().toEpochMilli()
         : at(var0, var1 == 0 ? state.fromHour : state.from2Hour);
   }

   private static long winTo(LocalDate var0, int var1) {
      return ownDay(var0)
         ? var0.atStartOfDay(MOSCOW).plusMinutes(state.oneDayTo).toInstant().toEpochMilli()
         : at(var0, var1 == 0 ? state.toHour : state.to2Hour);
   }

   static String windowsText(LocalDate var0) {
      long var1 = var0.atStartOfDay(MOSCOW).toInstant().toEpochMilli();
      StringBuilder var3 = new StringBuilder();

      for (int var4 = 0; var4 < winCount(var0); var4++) {
         if (var4 > 0) {
            var3.append(" и ");
         }

         var3.append(minuteText((int)((winFrom(var0, var4) - var1) / 60000L))).append("-").append(minuteText((int)((winTo(var0, var4) - var1) / 60000L)));
      }

      return var3.toString();
   }

   static String hm(long var0) {
      return Instant.ofEpochMilli(var0).atZone(MOSCOW).format(DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT));
   }

   public static synchronized int[] windowMinutes() {
      ensureLoaded();
      LocalDate var0 = windowDay();
      long var1 = var0.atStartOfDay(MOSCOW).toInstant().toEpochMilli();
      int[] var3 = new int[]{(int)((winFrom(var0, 0) - var1) / 60000L), (int)((winTo(var0, 0) - var1) / 60000L), -1, -1};
      if (winCount(var0) > 1) {
         var3[2] = (int)((winFrom(var0, 1) - var1) / 60000L);
         var3[3] = (int)((winTo(var0, 1) - var1) / 60000L);
      }

      return var3;
   }

   public static synchronized String setSecondWindow(int var0, int var1) {
      ensureLoaded();
      if (var0 < 0) {
         state.from2Hour = -1;
         changed();
         return null;
      } else if (var0 >= state.toHour && var0 <= 23 && var1 > var0 && var1 <= 24) {
         state.from2Hour = var0;
         state.to2Hour = var1;
         changed();
         return null;
      } else {
         return "Второе окно: начало не раньше конца первого (" + state.toHour + "), конец позже начала, до 24";
      }
   }

   public static synchronized int fromMinute() {
      ensureLoaded();
      LocalDate var0 = windowDay();
      return (int)((fromMs(var0) - var0.atStartOfDay(MOSCOW).toInstant().toEpochMilli()) / 60000L);
   }

   public static synchronized int toMinute() {
      ensureLoaded();
      LocalDate var0 = windowDay();
      return (int)((toMs(var0) - var0.atStartOfDay(MOSCOW).toInstant().toEpochMilli()) / 60000L);
   }

   private static LocalDate windowDay() {
      LocalDate var0 = Instant.ofEpochMilli(now()).atZone(MOSCOW).toLocalDate();
      FLPVCapture.Active var1 = state.active;
      if (var1 != null) {
         LocalDate var2 = firstDay(var1);
         if (var2.isAfter(var0)) {
            return var2;
         }
      }

      return now() >= toMs(var0) ? var0.plusDays(1L) : var0;
   }

   static String minuteText(int var0) {
      int var1 = var0 % 1440;
      return String.format(Locale.ROOT, "%02d:%02d", var1 / 60, var1 % 60);
   }

   public static synchronized String setTodayWindow(String var0) {
      ensureLoaded();
      String var1 = var0 == null ? "" : var0.trim();
      if (var1.equalsIgnoreCase("off")) {
         state.oneDay = "";
         state.oneDayFrom = 0;
         state.oneDayTo = 0;
         changed();
         return null;
      } else {
         String[] var2 = var1.split("[\\s-]+");
         int var3 = parseMinute(var2.length > 0 ? var2[0] : "");
         int var4 = parseMinute(var2.length > 1 ? var2[1] : "");
         if (var3 >= 0 && var4 >= 0 && var3 < 1440 && var4 > var3 && var4 <= 1440) {
            state.oneDay = Instant.ofEpochMilli(now()).atZone(MOSCOW).toLocalDate().toString();
            state.oneDayFrom = var3;
            state.oneDayTo = var4;
            changed();
            return null;
         } else {
            return "Формат: window today 21:30 24:00 (начало 00:00..23:59, конец позже начала, до 24:00) или window today off";
         }
      }
   }

   private static int parseMinute(String var0) {
      try {
         String[] var1 = var0.split(":");
         int var2 = Integer.parseInt(var1[0].trim());
         int var3 = var1.length > 1 ? Integer.parseInt(var1[1].trim()) : 0;
         return var2 >= 0 && var2 <= 24 && var3 >= 0 && var3 <= 59 ? var2 * 60 + var3 : -1;
      } catch (RuntimeException var4) {
         return -1;
      }
   }

   private static LocalDate firstDay(FLPVCapture.Active var0) {
      return LocalDate.parse(var0.startDay);
   }

   public static synchronized long periodEnd() {
      ensureLoaded();
      FLPVCapture.Active var0 = state.active;
      return var0 == null ? 0L : toMs(firstDay(var0).plusDays(Math.max(1, var0.days) - 1));
   }

   public static synchronized FLPVCapture.Phase phase(long var0) {
      ensureLoaded();
      FLPVCapture.Active var2 = state.active;
      if (var2 == null) {
         return FLPVCapture.Phase.NONE;
      } else {
         LocalDate var3 = firstDay(var2);
         int var4 = Math.max(1, var2.days);
         long var5 = toMs(var3.plusDays(var4 - 1));
         if (var0 >= var5) {
            return FLPVCapture.Phase.OVER;
         } else {
            for (int var7 = 0; var7 < var4; var7++) {
               LocalDate var8 = var3.plusDays(var7);

               for (int var9 = 0; var9 < winCount(var8); var9++) {
                  if (var0 >= winFrom(var8, var9) && var0 < winTo(var8, var9)) {
                     return state.finalHours > 0 && var0 >= var5 - state.finalHours * 3600000L ? FLPVCapture.Phase.FINALS : FLPVCapture.Phase.ACTIVE;
                  }
               }
            }

            return FLPVCapture.Phase.WAITING;
         }
      }
   }

   private static int windowIndex(long var0) {
      LocalDate var2 = Instant.ofEpochMilli(var0).atZone(MOSCOW).toLocalDate();

      for (int var3 = 0; var3 < winCount(var2); var3++) {
         if (var0 >= winFrom(var2, var3) && var0 < winTo(var2, var3)) {
            return var3;
         }
      }

      return -1;
   }

   public static synchronized double[] activeArea() {
      ensureLoaded();
      FLPVCapture.Active var0 = state.active;
      if (var0 != null && phase(now()) != FLPVCapture.Phase.OVER) {
         int[] var1 = FLPVGrid.parse(var0.cell);
         return var1 == null ? null : FLPVGrid.area(new FLPVGrid.Cell(var1[0], var1[1]));
      } else {
         return null;
      }
   }

   public static synchronized long phaseUntil(long var0) {
      ensureLoaded();
      FLPVCapture.Active var2 = state.active;
      if (var2 == null) {
         return 0L;
      } else {
         LocalDate var3 = firstDay(var2);
         int var4 = Math.max(1, var2.days);

         for (int var5 = 0; var5 < var4; var5++) {
            LocalDate var6 = var3.plusDays(var5);

            for (int var7 = 0; var7 < winCount(var6); var7++) {
               long var8 = winFrom(var6, var7);
               long var10 = winTo(var6, var7);
               if (var0 < var8) {
                  return var8;
               }

               if (var0 < var10) {
                  return var10;
               }
            }
         }

         return toMs(var3.plusDays(var4 - 1));
      }
   }

   public static synchronized int dayNumber(long var0) {
      ensureLoaded();
      FLPVCapture.Active var2 = state.active;
      if (var2 == null) {
         return 0;
      } else {
         long var3 = (var0 - at(firstDay(var2), 0)) / 86400000L + 1L;
         return (int)Math.max(1L, Math.min((long)Math.max(1, var2.days), var3));
      }
   }

   public static synchronized FLPVCapture.Active active() {
      ensureLoaded();
      return state.active;
   }

   public static synchronized List<FLPVCapture.Point> points() {
      ensureLoaded();
      return new ArrayList<>(state.points);
   }

   public static synchronized List<FLPVCapture.Point> pointsIn(String var0) {
      ensureLoaded();
      ArrayList var1 = new ArrayList();

      for (FLPVCapture.Point var3 : state.points) {
         if (var3.cell().equals(var0)) {
            var1.add(var3);
         }
      }

      return var1;
   }

   public static synchronized int scoreRed() {
      return state.active == null ? 0 : (int)Math.floor(state.active.red);
   }

   public static synchronized int scoreBlue() {
      return state.active == null ? 0 : (int)Math.floor(state.active.blue);
   }

   public static synchronized int fromHour() {
      ensureLoaded();
      return state.fromHour;
   }

   public static synchronized int toHour() {
      ensureLoaded();
      return state.toHour;
   }

   public static synchronized int finalHours() {
      ensureLoaded();
      return state.finalHours;
   }

   private static String freeName(String var0) {
      for (char var1 = 'A'; var1 <= 'Z'; var1++) {
         String var2 = var0 + var1;
         if (find(var2) == null) {
            return var2;
         }
      }

      return var0 + state.points.size();
   }

   private static FLPVCapture.Point find(String var0) {
      for (FLPVCapture.Point var2 : state.points) {
         if (var2.name.equalsIgnoreCase(var0)) {
            return var2;
         }
      }

      return null;
   }

   private static String cleanName(String var0) {
      String var1 = var0 == null ? "" : var0.trim().replace(' ', '_');
      return var1.length() > 12 ? var1.substring(0, 12) : var1;
   }

   public static synchronized String addCircle(String var0, double var1, double var3, double var5) {
      ensureLoaded();
      if (!FLPVGrid.inside(var1, var3)) {
         return "Точка вне карты";
      } else if (var5 >= 2.0 && var5 <= 100.0) {
         FLPVCapture.Point var7 = new FLPVCapture.Point();
         String var8 = FLPVGrid.cellAt(var1, var3).code();
         var7.name = var0 != null && !var0.isBlank() ? cleanName(var0) : freeName(var8);
         if (find(var7.name) != null) {
            return "Точка «" + var7.name + "» уже есть";
         } else {
            var7.circle = true;
            var7.x = var1;
            var7.z = var3;
            var7.r = var5;
            return put(var7);
         }
      } else {
         return "Радиус точки: от 2 до 100 блоков";
      }
   }

   public static synchronized String addBox(String var0, double var1, double var3, double var5, double var7) {
      ensureLoaded();
      double var9 = Math.min(var1, var5);
      double var11 = Math.max(var1, var5);
      double var13 = Math.min(var3, var7);
      double var15 = Math.max(var3, var7);
      if (var11 - var9 < 3.0 || var15 - var13 < 3.0) {
         return "Область слишком маленькая: нужно хотя бы 3 x 3 блока";
      } else if (!(var11 - var9 > 200.0) && !(var15 - var13 > 200.0)) {
         double var17 = (var9 + var11) / 2.0;
         double var19 = (var13 + var15) / 2.0;
         if (!FLPVGrid.inside(var17, var19)) {
            return "Точка вне карты";
         } else {
            FLPVCapture.Point var21 = new FLPVCapture.Point();
            String var22 = FLPVGrid.cellAt(var17, var19).code();
            var21.name = var0 != null && !var0.isBlank() ? cleanName(var0) : freeName(var22);
            if (find(var21.name) != null) {
               return "Точка «" + var21.name + "» уже есть";
            } else {
               var21.circle = false;
               var21.minX = var9;
               var21.minZ = var13;
               var21.maxX = var11;
               var21.maxZ = var15;
               return put(var21);
            }
         }
      } else {
         return "Область слишком большая: не больше 200 x 200 блоков";
      }
   }

   private static String put(FLPVCapture.Point var0) {
      if (state.points.size() >= 200) {
         return "Слишком много точек (200)";
      } else {
         state.points.add(var0);
         changed();
         return null;
      }
   }

   public static synchronized boolean removePoint(String var0) {
      ensureLoaded();
      FLPVCapture.Point var1 = find(var0);
      if (var1 == null) {
         return false;
      } else {
         state.points.remove(var1);
         changed();
         return true;
      }
   }

   public static synchronized FLPVCapture.Point nearest(double var0, double var2) {
      ensureLoaded();
      FLPVCapture.Point var4 = null;
      double var5 = 3600.0;

      for (FLPVCapture.Point var8 : state.points) {
         double var9 = var8.centerX() - var0;
         double var11 = var8.centerZ() - var2;
         double var13 = var9 * var9 + var11 * var11;
         if (var13 <= var5) {
            var4 = var8;
            var5 = var13;
         }
      }

      return var4;
   }

   public static synchronized int clearPoints(String var0) {
      ensureLoaded();
      int var1 = state.points.size();
      if (var0 != null && !var0.isEmpty()) {
         state.points.removeIf(var1x -> var1x.cell().equals(var0));
      } else {
         state.points.clear();
      }

      int var2 = var1 - state.points.size();
      if (var2 > 0) {
         changed();
      }

      return var2;
   }

   public static synchronized boolean setPointOwner(String var0, FLPVTeam var1) {
      ensureLoaded();
      FLPVCapture.Point var2 = find(var0);
      if (var2 == null) {
         return false;
      } else {
         var2.owner = var1.isPlayable() ? var1.configName() : "neutral";
         var2.ctl = var1 == FLPVTeam.RED ? 100.0 : (var1 == FLPVTeam.BLUE ? -100.0 : 0.0);
         changed();
         return true;
      }
   }

   public static synchronized String start(String var0, LocalDate var1) {
      ensureLoaded();
      int[] var2 = FLPVGrid.parse(var0);
      if (var2 != null && var2[0] < FLPVGrid.columns() && var2[1] < FLPVGrid.rows()) {
         String var3 = new FLPVGrid.Cell(var2[0], var2[1]).code();
         LocalDate var4 = var1;
         if (var1 == null) {
            var4 = Instant.ofEpochMilli(now()).atZone(MOSCOW).toLocalDate();
            if (now() >= toMs(var4)) {
               var4 = var4.plusDays(1L);
            }
         }

         FLPVUnitPerks.clearSquareFighters();
         CAPTURE_PAID.clear();
         FLPVCapture.Active var5 = new FLPVCapture.Active();
         var5.cell = var3;
         var5.startDay = var4.toString();
         var5.days = state.days;
         state.active = var5;
         if (!isBaseCell(var3)) {
            FLPVGrid.setOwner(new FLPVGrid.Cell(var2[0], var2[1]), FLPVTeam.NONE);
         }

         initSectors(var5);

         for (FLPVCapture.Point var7 : state.points) {
            if (var7.cell().equals(var3)) {
               var7.ctl = 0.0;
               var7.owner = "neutral";
            }
         }

         lastPhase = null;
         changed();
         return null;
      } else {
         return "Нет такого квадрата. Пример: F5 (колонки A.." + FLPVGrid.columnName(FLPVGrid.columns() - 1) + ", строки 1.." + FLPVGrid.rows() + ")";
      }
   }

   public static synchronized FLPVCapture.Forced force(String var0) {
      ensureLoaded();
      long var1 = now();
      LocalDate var3 = Instant.ofEpochMilli(var1).atZone(MOSCOW).toLocalDate();
      boolean var4 = var1 >= toMs(var3);
      LocalDate var5 = var4 ? var3.plusDays(1L) : var3;
      FLPVCapture.Active var6 = state.active;
      String var7 = var0 == null ? null : var0.trim().toUpperCase(Locale.ROOT);
      if (var7 == null || var7.isEmpty()) {
         if (var6 == null) {
            return new FLPVCapture.Forced("", FLPVCapture.Phase.NONE, 0L, false, "Активного квадрата нет: укажите его, /fp map zone force F5");
         }

         var7 = var6.cell;
      }

      int[] var8 = FLPVGrid.parse(var7);
      if (var8 != null && var8[0] < FLPVGrid.columns() && var8[1] < FLPVGrid.rows()) {
         var7 = new FLPVGrid.Cell(var8[0], var8[1]).code();
         FLPVCapture.Phase var9 = var6 == null ? FLPVCapture.Phase.NONE : phase(var1);
         if (var6 != null && var6.cell.equals(var7) && var9 != FLPVCapture.Phase.OVER) {
            if (var9.fighting()) {
               return new FLPVCapture.Forced(var7, var9, phaseUntil(var1), false, "Бой за квадрат " + var7 + " уже идёт, до " + hm(phaseUntil(var1)) + " МСК.");
            }

            var6.startDay = var5.toString();
            lastPhase = null;
            changed();
         } else {
            String var10 = start(var7, var5);
            if (var10 != null) {
               return new FLPVCapture.Forced(var7, FLPVCapture.Phase.NONE, 0L, false, var10);
            }
         }

         return new FLPVCapture.Forced(var7, phase(var1), phaseUntil(var1), var4, null);
      } else {
         return new FLPVCapture.Forced(var7, FLPVCapture.Phase.NONE, 0L, false, "Нет такого квадрата. Пример: F5");
      }
   }

   public static synchronized boolean stop() {
      ensureLoaded();
      if (state.active == null) {
         return false;
      } else {
         state.active = null;
         lastPhase = null;
         changed();
         return true;
      }
   }

   public static synchronized String setWindow(int var0, int var1) {
      ensureLoaded();
      if (var0 >= 0 && var0 <= 23 && var1 > var0 && var1 <= 24) {
         state.fromHour = var0;
         state.toHour = var1;
         if (state.from2Hour >= 0 && state.from2Hour < var1) {
            state.from2Hour = -1;
         }

         changed();
         return null;
      } else {
         return "Часы боя: начало 0..23, конец позже начала, до 24";
      }
   }

   public static synchronized String setDays(int var0) {
      ensureLoaded();
      if (var0 >= 1 && var0 <= 14) {
         state.days = var0;
         if (state.active != null) {
            state.active.days = var0;
         }

         changed();
         return null;
      } else {
         return "Дней боя: от 1 до 14";
      }
   }

   public static synchronized String setFinalHours(int var0) {
      ensureLoaded();
      if (var0 >= 0 && var0 <= 24) {
         state.finalHours = var0;
         changed();
         return null;
      } else {
         return "Финальные бои: от 0 до 24 часов";
      }
   }

   public static synchronized boolean addScore(FLPVTeam var0, double var1) {
      ensureLoaded();
      if (state.active != null && var0.isPlayable()) {
         FLPVCapture.Active var3 = state.active;
         if (var0 == FLPVTeam.RED) {
            var3.bonusRed = var3.bonusRed + Math.max(-var3.red, var1);
            var3.red = Math.max(0.0, var3.red + var1);
         } else {
            var3.bonusBlue = var3.bonusBlue + Math.max(-var3.blue, var1);
            var3.blue = Math.max(0.0, var3.blue + var1);
         }

         changed();
         return true;
      } else {
         return false;
      }
   }

   private static void changed() {
      dirtySave = true;
      dirtySync = true;
   }

   static boolean onPoint(ServerPlayer var0, FLPVCapture.Point var1) {
      if (var0.isAlive() && !var0.isSpectator() && !var0.isCreative()) {
         if (!var1.contains(var0.getX(), var0.getZ())) {
            return false;
         } else if (var0.level().dimension() != Level.OVERWORLD) {
            return false;
         } else if (!FLPVKnockState.isKnocked(var0.getUUID()) && !FLPVAfk.isAfk(var0.getUUID())) {
            int var2 = var0.level().getHeight(Types.MOTION_BLOCKING_NO_LEAVES, (int)Math.floor(var0.getX()), (int)Math.floor(var0.getZ()));
            return var0.getY() >= var2 - 15 && var0.getY() <= var2 + 15;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public static FLPVTeam captureSide(ServerPlayer var0) {
      return FLPVTeams.scoreSide(var0);
   }

   private static int[] fighters(List<ServerPlayer> var0, FLPVCapture.Point var1, Set<UUID> var2) {
      int var3 = 0;
      int var4 = 0;

      for (ServerPlayer var6 : var0) {
         if (onPoint(var6, var1)) {
            FLPVTeam var7 = captureSide(var6);
            if (var7 == FLPVTeam.RED) {
               var3++;
            } else if (var7 == FLPVTeam.BLUE) {
               var4++;
            }

            boolean var8 = var7.isPlayable() && var2.add(var6.getUUID());
            if (var8) {
               FLPVUnitPerks.noteSquareFighter(var6.getUUID());
            }

            if (var8 && state.active != null) {
               FLPVPromotion.captureSecond(var6, fightKey(state.active));
               noteFighter(state.active, var6, var7);
            }
         }
      }

      return new int[]{var3, var4};
   }

   public static synchronized void tickSecond(List<ServerPlayer> var0, MinecraftServer var1) {
      ensureLoaded();
      FLPVCapture.Active var2 = state.active;
      if (var2 != null) {
         long var3 = now();
         FLPVCapture.Phase var5 = phase(var3);
         String var6 = Instant.ofEpochMilli(var3).atZone(MOSCOW).format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH", Locale.ROOT));
         if (var2.hourKey == null) {
            var2.hourKey = "";
         }

         if (!var2.hourKey.isEmpty() && (!var2.hourKey.equals(var6) || var5 == FLPVCapture.Phase.OVER)) {
            payHour(var1, var2);
            var2.hourKey = "";
            dirtySave = true;
         }

         if (var5.fighting() && var2.hourKey.isEmpty()) {
            var2.hourKey = var6;
            dirtySave = true;
         }

         if (var5 == FLPVCapture.Phase.OVER) {
            finishLocked(var1);
         } else {
            announce(var1, var5, var2);
            if (var5.fighting()) {
               HashSet var7 = new HashSet();
               HashSet var8 = new HashSet();
               if (state.sectors) {
                  sectorsSecond(var0, var2, var7, var8);
               }

               for (FLPVCapture.Point var10 : state.points) {
                  if (!state.sectors && var10.cell().equals(var2.cell)) {
                     int[] var11 = fighters(var0, var10, var8);
                     int var12 = (int)Math.round(var10.ctl);
                     String var13 = var10.owner;
                     if (var11[0] > 0 && var11[1] == 0) {
                        if (var10.ctl < 0.0) {
                           var10.ctl = Math.min(0.0, var10.ctl + 100.0 / state.neutralizeSeconds * Math.min(3, var11[0]));
                        } else {
                           var10.ctl = Math.min(100.0, var10.ctl + 100.0 / state.captureSeconds * Math.min(3, var11[0]));
                        }
                     } else if (var11[1] > 0 && var11[0] == 0) {
                        if (var10.ctl > 0.0) {
                           var10.ctl = Math.max(0.0, var10.ctl - 100.0 / state.neutralizeSeconds * Math.min(3, var11[1]));
                        } else {
                           var10.ctl = Math.max(-100.0, var10.ctl - 100.0 / state.captureSeconds * Math.min(3, var11[1]));
                        }
                     }

                     if (Math.abs(var10.ctl) < 1.0E-9) {
                        var10.ctl = 0.0;
                     }

                     if (var10.ctl > 99.999) {
                        var10.ctl = 100.0;
                     } else if (var10.ctl < -99.999) {
                        var10.ctl = -100.0;
                     }

                     if (var10.ctl >= 100.0) {
                        var10.owner = "red";
                     } else if (var10.ctl <= -100.0) {
                        var10.owner = "blue";
                     } else if (var10.owner.equals("red") && var10.ctl <= 0.0) {
                        var10.owner = "neutral";
                     } else if (var10.owner.equals("blue") && var10.ctl >= 0.0) {
                        var10.owner = "neutral";
                     }

                     if ((int)Math.round(var10.ctl) != var12 || !var10.owner.equals(var13)) {
                        dirtySync = true;
                     }

                     if (!var10.owner.equals(var13)) {
                        dirtySave = true;
                        pointChanged(var1, var10, var13);
                        awardCapture(var0, var10, var2);
                     }

                     if (var10.owner.equals("red")) {
                        var2.red = var2.red + 1.0 / state.scoreSeconds;
                        FLPVResearch.addScore(FLPVTeam.RED, 1.0 / state.scoreSeconds);
                        creditPmcHold(var0, var10, FLPVTeam.RED, 1.0 / state.scoreSeconds);
                        holding(var0, var10, FLPVTeam.RED, var7);
                     } else if (var10.owner.equals("blue")) {
                        var2.blue = var2.blue + 1.0 / state.scoreSeconds;
                        FLPVResearch.addScore(FLPVTeam.BLUE, 1.0 / state.scoreSeconds);
                        creditPmcHold(var0, var10, FLPVTeam.BLUE, 1.0 / state.scoreSeconds);
                        holding(var0, var10, FLPVTeam.BLUE, var7);
                     }

                     if (!var10.owner.equals("neutral")) {
                        dirtySync = true;
                     }
                  }
               }

               for (ServerPlayer var15 : var0) {
                  if (inFightingSquare(var15, var2)) {
                     FLPVPromotion.squareSecond(var15, fightKey(var2));
                  }
               }

               HOLD_SECONDS.keySet().retainAll(var7);
               dirtySave = true;
            }

            lastPhase = var5;
            secondCounter++;
            if (dirtySave && secondCounter % 10 == 0) {
               save();
            }

            if (var1 != null && (dirtySync || secondCounter % 5 == 0)) {
               sendAll(var1);
            }
         }
      }
   }

   private static void holding(List<ServerPlayer> var0, FLPVCapture.Point var1, FLPVTeam var2, Set<UUID> var3) {
      FLPVBattleCoins.Config var4 = FLPVBattleCoins.config();
      int var5 = Math.max(10, var4.holdSeconds);

      for (ServerPlayer var7 : var0) {
         if (onPoint(var7, var1) && captureSide(var7) == var2 && var3.add(var7.getUUID())) {
            int var8 = HOLD_SECONDS.merge(var7.getUUID(), 1, Integer::sum);
            if (var8 >= var5) {
               HOLD_SECONDS.put(var7.getUUID(), 0);
               FLPVBattleCoins.add(var7, var4.holdCoins, "удержание точки " + var1.label());
               FLPVJobUnits.done(var7, FLPVJobUnits.Job.HOLD, 1);
            }

            FLPVPromotion.addHoldSeconds(var7, 1);
         }
      }
   }

   static boolean inFightingSquare(ServerPlayer var0, FLPVCapture.Active var1) {
      if (var1 != null && var1.cell != null && var0.isAlive() && !var0.isSpectator() && !var0.isCreative()) {
         if (var0.level().dimension() != Level.OVERWORLD || !FLPVTeams.teamOf(var0).isPlayable()) {
            return false;
         } else {
            return !FLPVKnockState.isKnocked(var0.getUUID()) && !FLPVAfk.isAfk(var0.getUUID())
               ? FLPVGrid.inside(var0.getX(), var0.getZ()) && var1.cell.equals(FLPVGrid.cellAt(var0.getX(), var0.getZ()).code())
               : false;
         }
      } else {
         return false;
      }
   }

   private static String fightKey(FLPVCapture.Active var0) {
      return var0.cell + "@" + var0.startDay;
   }

   public static synchronized void holdForTests(List<ServerPlayer> var0, FLPVCapture.Point var1, FLPVTeam var2) {
      HashSet var3 = new HashSet();
      holding(var0, var1, var2, var3);
      HOLD_SECONDS.keySet().retainAll(var3);
   }

   public static synchronized void resetHoldForTests() {
      HOLD_SECONDS.clear();
   }

   private static void creditPmcHold(List<ServerPlayer> var0, FLPVCapture.Point var1, FLPVTeam var2, double var3) {
      HashSet var5 = new HashSet();

      for (ServerPlayer var7 : var0) {
         if (onPoint(var7, var1) && captureSide(var7) == var2) {
            FLPVOrgs.Org var8 = FLPVOrgs.of(var7.getUUID());
            if (var8 != null && !var5.add(var8.id)) {
            }
         }
      }
   }

   private static void awardCapture(List<ServerPlayer> var0, FLPVCapture.Point var1, FLPVCapture.Active var2) {
      FLPVTeam var3 = "red".equals(var1.owner) ? FLPVTeam.RED : ("blue".equals(var1.owner) ? FLPVTeam.BLUE : FLPVTeam.NONE);
      if (var3.isPlayable()) {
         int var4 = FLPVBattleCoins.config().captureCoins;

         for (ServerPlayer var6 : var0) {
            if (onPoint(var6, var1) && captureSide(var6) == var3) {
               FLPVPromotion.capturePoint(var6, fightKey(var2));
               if (CAPTURE_PAID.add(fightKey(var2) + "/" + var1.name + "/" + var6.getUUID())) {
                  FLPVBattleCoins.add(var6, var4, "захват точки " + var1.label());
                  FLPVUnitPerks.payNow(var6, 10, "захват точки " + var1.name, "§6[Бой]");
               }
            }
         }
      }
   }

   private static void pointChanged(MinecraftServer var0, FLPVCapture.Point var1, String var2) {
      if (var0 != null) {
         String var3;
         if (var1.owner.equals("neutral")) {
            var3 = "§6[Захват] §fТочка §e" + var1.label() + "§f нейтрализована";
         } else {
            var3 = "§6[Захват] §fТочка §e" + var1.label() + "§f захвачена: " + ("red".equals(var1.owner) ? FLPVTeam.RED.label() : FLPVTeam.BLUE.label());
         }

         broadcast(var0, var3);
      }
   }

   private static String hours(int var0) {
      return String.format(Locale.ROOT, "%02d:00", var0);
   }

   private static void announce(MinecraftServer var0, FLPVCapture.Phase var1, FLPVCapture.Active var2) {
      if (var0 != null && lastPhase != null && lastPhase != var1) {
         long var3 = now();
         int var5 = windowIndex(var3);
         String var6 = var5 >= 0 && winCount(Instant.ofEpochMilli(var3).atZone(MOSCOW).toLocalDate()) > 1 ? " (фаза " + (var5 + 1) + ")" : "";
         if (var1 == FLPVCapture.Phase.ACTIVE && lastPhase != FLPVCapture.Phase.FINALS) {
            broadcast(
               var0,
               "§6[Захват] §aНачался бой за квадрат §e"
                  + var2.cell
                  + var6
                  + "§a! "
                  + (state.sectors ? "Захватывайте сектора" : "Удерживайте точки")
                  + ", бой до §e"
                  + hm(phaseUntil(var3))
                  + " МСК§a."
            );
         } else if (var1 == FLPVCapture.Phase.FINALS) {
            broadcast(
               var0,
               "§c§l[Захват] ФИНАЛЬНЫЕ БОИ за квадрат "
                  + var2.cell
                  + "! §r§cДо конца "
                  + Math.max(1L, Math.round((phaseUntil(var3) - var3) / 3600000.0))
                  + " ч. Счёт: "
                  + FLPVTeam.BLUE.label()
                  + " "
                  + (int)var2.blue
                  + " : "
                  + (int)var2.red
                  + " "
                  + FLPVTeam.RED.label()
            );
         } else if (var1 == FLPVCapture.Phase.WAITING && lastPhase.fighting()) {
            broadcast(
               var0,
               "§6[Захват] §fФаза боя за квадрат §e"
                  + var2.cell
                  + "§f окончена"
                  + (state.sectors ? ", сектора остаются за теми, кто их взял" : "")
                  + ". Счёт: "
                  + FLPVTeam.BLUE.label()
                  + " "
                  + (int)var2.blue
                  + " : "
                  + (int)var2.red
                  + " "
                  + FLPVTeam.RED.label()
                  + ". Следующая фаза в §e"
                  + hm(phaseUntil(var3))
                  + " МСК§f."
            );
         }
      }
   }

   private static void broadcast(MinecraftServer var0, String var1) {
      var0.getPlayerList().broadcastSystemMessage(Component.literal(var1), false);
   }

   private static void celebrate(MinecraftServer var0, FLPVTeam var1, String var2, String var3) {
      int var4 = FLPVTrophies.paid(FLPVTrophies.config().squareWinFund);
      int var5 = FLPVUnitPerks.config().sbSquareBonus;

      for (ServerPlayer var7 : var0.getPlayerList().getPlayers()) {
         FLPVTeam var8 = FLPVTeams.scoreSide(var7);
         String var9;
         String var10;
         if (!var1.isPlayable()) {
            var9 = "§eНИЧЬЯ";
            var10 = "§fКвадрат §e" + var2 + "§f остаётся за прежним владельцем · " + FLPVTeam.BLUE.label() + " " + var3 + " " + FLPVTeam.RED.label();
         } else if (var8 == var1) {
            var9 = "§6ПОБЕДА!";
            var10 = "§fКвадрат §e" + var2 + "§f теперь ваш · " + FLPVTeam.BLUE.label() + " " + var3 + " " + FLPVTeam.RED.label();
         } else if (var8.isPlayable()) {
            var9 = "§cПОРАЖЕНИЕ";
            var10 = "§fКвадрат §e" + var2 + "§f взяла сторона §e" + var1.label();
         } else {
            var9 = "§eКВАДРАТ " + var2;
            var10 = "§fпереходит к стороне §e" + var1.label();
         }

         var7.connection.send(new ClientboundSetTitlesAnimationPacket(10, 100, 30));
         var7.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(var10)));
         var7.connection.send(new ClientboundSetTitleTextPacket(Component.literal(var9)));
         if (var1.isPlayable() && var8 == var1) {
            var7.sendSystemMessage(
               Component.literal(
                  "§6[Захват] §aПоздравляем с победой! §fБонусы: §e+"
                     + var4
                     + "§f трофеев в фонд стороны (если бой состоялся)"
                     + (var5 > 0 ? "; бойцам ШБ, которые держали точки квадрата, §e+" + var5 + " $§f к ближайшему PAY DAY" : "")
                     + "."
               )
            );
            var7.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.MASTER, 1.0F, 1.0F);
         }
      }
   }

   public static synchronized boolean isBaseCell(String var0) {
      ensureLoaded();
      if (var0 == null) {
         return false;
      } else {
         for (String var2 : state.baseCells) {
            if (var2 != null && var2.trim().equalsIgnoreCase(var0.trim())) {
               return true;
            }
         }

         return false;
      }
   }

   public static synchronized int neutralizeSeconds() {
      ensureLoaded();
      return state.neutralizeSeconds;
   }

   public static synchronized List<String> baseCells() {
      ensureLoaded();
      return new ArrayList<>(state.baseCells);
   }

   public static synchronized void resetKillsForTests() {
      KILLS.clear();
   }

   public static int onEnemyGroundKill(ServerPlayer var0, ServerPlayer var1) {
      if (var0 != null && var1 != null && var0 != var1) {
         FLPVTeam var2 = FLPVTeams.scoreSide(var0);
         FLPVTeam var3 = FLPVTeams.scoreSide(var1);
         if (var2.isPlayable() && var3.isPlayable() && var2 != var3) {
            if (FLPVGrid.ownerAt(var1.getX(), var1.getZ()) != var3) {
               return 0;
            } else {
               long var4 = System.currentTimeMillis();
               GROUND_KILLS.values().removeIf(var2x -> var4 - var2x > 1800000L);
               long[] var6 = GROUND_HOUR.computeIfAbsent(var0.getUUID(), var2x -> new long[]{var4, 0L});
               synchronized (var6) {
                  if (var4 - var6[0] > 3600000L) {
                     var6[0] = var4;
                     var6[1] = 0L;
                  }

                  if (var6[1] + 25L > 250L) {
                     return 0;
                  }

                  if (GROUND_KILLS.putIfAbsent(var0.getUUID() + ">" + var1.getUUID(), var4) != null) {
                     return 0;
                  }

                  var6[1] += 25L;
               }

               FLPVUnitPerks.payNow(var0, 25, "ликвидация на земле врага", "§6[Бой]");
               return 25;
            }
         } else {
            return 0;
         }
      } else {
         return 0;
      }
   }

   public static void resetGroundKillsForTests() {
      GROUND_HOUR.clear();
      GROUND_KILLS.clear();
      SQUARE_PAID.clear();
      SQUARE_HOUR.clear();
   }

   static boolean squareKillPays(ServerPlayer var0, ServerPlayer var1, long var2) {
      SQUARE_PAID.values().removeIf(var2x -> var2 - var2x > 1800000L);
      long[] var4 = SQUARE_HOUR.computeIfAbsent(var0.getUUID(), var2x -> new long[]{var2, 0L});
      synchronized (var4) {
         if (var2 - var4[0] > 3600000L) {
            var4[0] = var2;
            var4[1] = 0L;
         }

         if (var4[1] + 40L > 600L) {
            return false;
         } else if (SQUARE_PAID.putIfAbsent(var0.getUUID() + ">" + var1.getUUID(), var2) != null) {
            return false;
         } else {
            var4[1] += 40L;
            return true;
         }
      }
   }

   public static synchronized boolean onKill(ServerPlayer var0, ServerPlayer var1) {
      ensureLoaded();
      FLPVCapture.Active var2 = state.active;
      if (var2 == null || var0 == null || var1 == null || var0 == var1 || state.killScore <= 0) {
         return false;
      } else if (!phase(now()).fighting()) {
         return false;
      } else {
         FLPVTeam var3 = FLPVTeams.scoreSide(var0);
         FLPVTeam var4 = FLPVTeams.scoreSide(var1);
         if (var3.isPlayable() && var4.isPlayable() && var3 != var4) {
            if (FLPVGrid.inside(var1.getX(), var1.getZ()) && FLPVGrid.cellAt(var1.getX(), var1.getZ()).code().equals(var2.cell)) {
               long var5 = System.currentTimeMillis();
               KILLS.values().removeIf(var2x -> var5 - var2x > 180000L);
               if (KILLS.putIfAbsent(var0.getUUID() + ">" + var1.getUUID(), var5) != null) {
                  return false;
               } else {
                  FLPVPromotion.captureKill(var0, fightKey(var2));
                  if (var3 == FLPVTeam.RED) {
                     var2.red = var2.red + state.killScore;
                  } else {
                     var2.blue = var2.blue + state.killScore;
                  }

                  FLPVResearch.addScore(var3, state.killScore);
                  FLPVOrgResearch.creditScore(var0, state.killScore);
                  if (squareKillPays(var0, var1, var5)) {
                     FLPVUnitPerks.payNow(var0, 40, "ликвидация в квадрате захвата", "§6[Бой]");
                  }

                  changed();
                  return true;
               }
            } else {
               return false;
            }
         } else {
            return false;
         }
      }
   }

   public static synchronized boolean inAnyPoint(double var0, double var2) {
      ensureLoaded();

      for (FLPVCapture.Point var5 : state.points) {
         if (var5.contains(var0, var2)) {
            return true;
         }
      }

      return false;
   }

   private static void payHour(MinecraftServer var0, FLPVCapture.Active var1) {
      FLPVResearch.Config var2 = FLPVResearch.config();
      int var3 = (int)Math.floor(var1.red);
      int var4 = (int)Math.floor(var1.blue);
      if (var3 <= var4) {
         ;
      }

      if (var4 <= var3) {
         ;
      }

      if (var0 != null) {
         broadcast(
            var0,
            "§6[Захват] §fЧас боёв за §e"
               + var1.cell
               + "§f: счёт §b"
               + FLPVTeam.BLUE.label()
               + " "
               + var4
               + "§f : §c"
               + FLPVTeam.RED.label()
               + " "
               + var3
               + "§f."
         );
      }
   }

   public static synchronized void payHourForTests(MinecraftServer var0) {
      ensureLoaded();
      if (state.active != null) {
         payHour(var0, state.active);
      }
   }

   public static synchronized void finish(MinecraftServer var0) {
      ensureLoaded();
      if (state.active != null) {
         finishLocked(var0);
      }
   }

   private static String turnText() {
      return state.autoPickHour >= 0 && state.restDays <= 1 ? "до " + hours(state.autoPickHour) + " МСК, потом квадрат выпадет сам" : "24 часа, потом — любая";
   }

   private static void finishLocked(MinecraftServer var0) {
      FLPVCapture.Active var1 = state.active;
      int var2 = (int)Math.floor(var1.red);
      int var3 = (int)Math.floor(var1.blue);
      FLPVTeam var4 = var2 > var3 ? FLPVTeam.RED : (var3 > var2 ? FLPVTeam.BLUE : FLPVTeam.NONE);
      int[] var5 = FLPVGrid.parse(var1.cell);
      if (var4.isPlayable() && var5 != null) {
         FLPVGrid.setOwner(new FLPVGrid.Cell(var5[0], var5[1]), var4);
      }

      SvoCampaign.onBattleWon(var0, var4, var1.cell);
      String var6 = var4 == FLPVTeam.RED ? FLPVTeam.BLUE.configName() : (var4 == FLPVTeam.BLUE ? FLPVTeam.RED.configName() : "");
      state.loseStreak = var6.isEmpty() ? 0 : (var6.equals(state.lastLoser) ? state.loseStreak + 1 : 1);
      boolean var7 = state.loseStreak >= 2;
      state.chooser = var7 ? var4.configName() : "";
      if (var7) {
         state.loseStreak = 0;
      }

      state.lastLoser = var6;
      state.lastEndedAt = now();
      state.lastCell = var1.cell;
      state.lastWinner = var4.isPlayable() ? var4.configName() : "";
      state.lastBlue = var3;
      state.lastRed = var2;
      FLPVResearch.Config var8 = FLPVResearch.config();
      FLPVUnitPerks.onSquareCaptured(var4, var0);
      FLPVTrophies.onSquare(var0, var4, var1.cell, var1.fighters);
      applyBaseOwners();
      String var9 = FLPVTeam.BLUE.label() + " " + var3 + " : " + var2 + " " + FLPVTeam.RED.label();
      if (var0 != null) {
         if (var4.isPlayable()) {
            broadcast(
               var0,
               "§6[Захват] §fБой за квадрат §e"
                  + var1.cell
                  + "§f окончен. Победила сторона §e"
                  + var4.label()
                  + "§f, квадрат переходит к ней. Итоговый счёт: "
                  + var9
            );
            FLPVTeam var10 = var4 == FLPVTeam.RED ? FLPVTeam.BLUE : FLPVTeam.RED;
            if (var7) {
               broadcast(
                  var0,
                  "§6[Захват] §fСторона §e"
                     + var10.label()
                     + "§f проиграла 2 боя подряд: следующий квадрат выбирает §e"
                     + var4.label()
                     + "§f ("
                     + turnText()
                     + ")."
               );
            } else {
               broadcast(var0, "§6[Захват] §fСледующий квадрат выбирает проигравшая сторона §e" + var10.label() + "§f (" + turnText() + ").");
            }
         } else {
            broadcast(var0, "§6[Захват] §fБои за квадрат §e" + var1.cell + "§f закончились вничью (" + var9 + "): квадрат остаётся нейтральным.");
         }

         celebrate(var0, var4, var1.cell, var3 + " : " + var2);
      }

      for (FLPVCapture.Point var11 : state.points) {
         if (var11.cell().equals(var1.cell)) {
            var11.ctl = 0.0;
            var11.owner = "neutral";
         }
      }

      state.active = null;
      SECTOR_HOLD.clear();
      lastPhase = null;
      changed();
      save();
      if (var0 != null) {
         sendAll(var0);
      }
   }

   static void initSectors(FLPVCapture.Active var0) {
      SECTOR_HOLD.clear();
      SEC_AT = null;
      var0.sec = null;
      int[] var1 = FLPVGrid.parse(var0.cell);
      if (var1 != null) {
         FLPVGrid.Cell var2 = new FLPVGrid.Cell(var1[0], var1[1]);
         double[] var3 = FLPVGrid.area(var2);
         int var4 = Math.max(8, state.sectorBlocks);
         var0.secSize = var4;
         var0.secOx = (int)Math.floor(var3[0]);
         var0.secOz = (int)Math.floor(var3[1]);
         var0.secMaxX = Math.max(var0.secOx + 1, (int)Math.ceil(var3[2]));
         var0.secMaxZ = Math.max(var0.secOz + 1, (int)Math.ceil(var3[3]));
         var0.secW = Math.max(1, (int)Math.round((double)(var0.secMaxX - var0.secOx) / var4));
         var0.secH = Math.max(1, (int)Math.round((double)(var0.secMaxZ - var0.secOz) / var4));
         var0.secX0 = Math.floorDiv(var0.secOx, 16);
         var0.secZ0 = Math.floorDiv(var0.secOz, 16);
         if (var0.secW * var0.secH <= 10000) {
            var0.sec = new byte[var0.secW * var0.secH];
            var0.red = 0.0;
            var0.blue = 0.0;
         }
      }
   }

   static int sectorIndex(FLPVCapture.Active var0, double var1, double var3) {
      if (var0 != null && var0.sec != null && var0.secSize > 0) {
         int var5 = (int)Math.floor(var1);
         int var6 = (int)Math.floor(var3);
         if (var5 >= var0.secOx && var6 >= var0.secOz && var5 < var0.secMaxX && var6 < var0.secMaxZ) {
            int var7 = Math.min(var0.secW - 1, (var5 - var0.secOx) / var0.secSize);
            int var8 = Math.min(var0.secH - 1, (var6 - var0.secOz) / var0.secSize);
            return var8 * var0.secW + var7;
         } else {
            return -1;
         }
      } else {
         return -1;
      }
   }

   static int sectorNeed(FLPVCapture.Active var0, int var1) {
      boolean var2 = var0 != null && var0.sec != null && var1 >= 0 && var1 < var0.sec.length && var0.sec[var1] != 0;
      return Math.max(1, var2 ? state.sectorEnemySeconds : state.sectorSeconds);
   }

   private static void noteSectorChange(FLPVCapture.Active var0, int var1, byte var2, long var3) {
      if (SEC_AT == null || SEC_AT.length != var0.sec.length) {
         SEC_AT = new long[var0.sec.length];
         SEC_LAST = new byte[var0.sec.length];
         SEC_SHOWN = new byte[var0.sec.length];
      }

      if (SEC_AT[var1] == 0L || var3 - SEC_AT[var1] >= 300000L) {
         SEC_SHOWN[var1] = var2;
      }

      SEC_LAST[var1] = var2;
      SEC_AT[var1] = var3;
      secHiddenUntil = Math.max(secHiddenUntil, var3 + 300000L);
   }

   static byte[] shownSectors(FLPVCapture.Active var0, boolean var1, FLPVTeam var2) {
      if (!var1 && var0 != null && var0.sec != null && SEC_AT != null && SEC_AT.length == var0.sec.length) {
         long var3 = now();
         if (var3 >= secHiddenUntil) {
            return var0.sec;
         } else {
            int var5 = var2 == FLPVTeam.RED ? 1 : (var2 == FLPVTeam.BLUE ? 2 : -1);
            byte[] var6 = null;

            for (int var7 = 0; var7 < var0.sec.length; var7++) {
               if (SEC_AT[var7] != 0L && var3 - SEC_AT[var7] < 300000L && (var5 <= 0 || var0.sec[var7] != var5 && SEC_LAST[var7] != var5)) {
                  if (var6 == null) {
                     var6 = (byte[])var0.sec.clone();
                  }

                  var6[var7] = SEC_SHOWN[var7];
               }
            }

            return var6 == null ? var0.sec : var6;
         }
      } else {
         return var0 == null ? null : var0.sec;
      }
   }

   private static boolean seesAllSectors(ServerPlayer var0) {
      return var0 == null || var0.hasPermissions(2);
   }

   static boolean onGround(ServerPlayer var0) {
      if (var0.isAlive() && !var0.isSpectator() && !var0.isCreative()) {
         if (var0.level().dimension() != Level.OVERWORLD) {
            return false;
         } else if (!FLPVKnockState.isKnocked(var0.getUUID()) && !FLPVAfk.isAfk(var0.getUUID())) {
            int var1 = var0.level().getHeight(Types.MOTION_BLOCKING_NO_LEAVES, (int)Math.floor(var0.getX()), (int)Math.floor(var0.getZ()));
            return var0.getY() >= var1 - 15 && var0.getY() <= var1 + 15;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private static void sectorsSecond(List<ServerPlayer> var0, FLPVCapture.Active var1, Set<UUID> var2, Set<UUID> var3) {
      if (var1.sec == null || var1.sec.length != var1.secW * var1.secH || var1.secSize != Math.max(8, state.sectorBlocks)) {
         initSectors(var1);
      }

      if (var1.sec != null) {
         HashMap<Integer, int[]> var4 = new HashMap<>();
         HashMap<UUID, Integer> var5 = new HashMap<>();

         for (ServerPlayer var7 : var0) {
            if (inFightingSquare(var7, var1) && onGround(var7)) {
               FLPVTeam var8 = captureSide(var7);
               if (var8.isPlayable()) {
                  int var9 = sectorIndex(var1, var7.getX(), var7.getZ());
                  if (var9 >= 0) {
                     var4.computeIfAbsent(var9, var0x -> new int[2])[var8 == FLPVTeam.RED ? 0 : 1]++;
                     var5.put(var7.getUUID(), var9);
                     if (var3.add(var7.getUUID())) {
                        FLPVUnitPerks.noteSquareFighter(var7.getUUID());
                        FLPVPromotion.captureSecond(var7, fightKey(var1));
                        noteFighter(var1, var7, var8);
                     }
                  }
               }
            }
         }

         SECTOR_HOLD.keySet().retainAll(var4.keySet());

         for (Entry<Integer, int[]> var20 : var4.entrySet()) {
            int var22 = var20.getKey();
            int var25 = var20.getValue()[0];
            int var10 = var20.getValue()[1];
            int var11 = var25 > 0 && var10 == 0 ? 1 : (var10 > 0 && var25 == 0 ? 2 : 0);
            if (var11 != 0 && var1.sec[var22] != var11) {
               int[] var12 = SECTOR_HOLD.computeIfAbsent(var22, var1x -> new int[]{var11, 0});
               if (var12[0] != var11) {
                  var12[0] = var11;
                  var12[1] = 0;
               }

               var12[1]++;
               dirtySync = true;
               if (var12[1] >= sectorNeed(var1, var22)) {
                  noteSectorChange(var1, var22, var1.sec[var22], now());
                  var1.sec[var22] = (byte)var11;
                  SECTOR_HOLD.remove(var22);
                  dirtySave = true;
                  double var13 = FLPVBattleCoins.config().sectorCoins;
                  if (var13 > 0.0) {
                     for (ServerPlayer var16 : var0) {
                        Integer var17 = (Integer)var5.get(var16.getUUID());
                        if (var17 != null && var17 == var22 && captureSide(var16) == (var11 == 1 ? FLPVTeam.RED : FLPVTeam.BLUE)) {
                           FLPVBattleCoins.add(var16, var13, "захват сектора " + var1.cell);
                        }
                     }
                  }
               }
            } else {
               SECTOR_HOLD.remove(var22);
            }
         }

         int var19 = 0;
         int var21 = 0;

         for (byte var29 : var1.sec) {
            if (var29 == 1) {
               var19++;
            } else if (var29 == 2) {
               var21++;
            }
         }

         var1.red = var19 + var1.bonusRed;
         var1.blue = var21 + var1.bonusBlue;
         double var24 = 3.0 / Math.max(1, state.scoreSeconds) / var1.sec.length;
         if (var19 > 0) {
            FLPVResearch.addScore(FLPVTeam.RED, var24 * var19);
         }

         if (var21 > 0) {
            FLPVResearch.addScore(FLPVTeam.BLUE, var24 * var21);
         }

         FLPVBattleCoins.Config var28 = FLPVBattleCoins.config();
         int var30 = Math.max(10, var28.holdSeconds);

         for (ServerPlayer var32 : var0) {
            Integer var14 = (Integer)var5.get(var32.getUUID());
            if (var14 != null) {
               FLPVTeam var33 = captureSide(var32);
               if (var1.sec[var14] == (var33 == FLPVTeam.RED ? 1 : 2) && var2.add(var32.getUUID())) {
                  int var34 = HOLD_SECONDS.merge(var32.getUUID(), 1, Integer::sum);
                  if (var34 >= var30) {
                     HOLD_SECONDS.put(var32.getUUID(), 0);
                     if (var28.holdCoins > 0) {
                        FLPVBattleCoins.add(var32, var28.holdCoins, "удержание сектора " + var1.cell);
                     }

                     FLPVJobUnits.done(var32, FLPVJobUnits.Job.HOLD, 1);
                  }

                  FLPVPromotion.addHoldSeconds(var32, 1);
               }
            }
         }
      }
   }

   static void writeSectors(FriendlyByteBuf var0, ServerPlayer var1) {
      FLPVCapture.Active var2 = state.active;
      boolean var3 = state.sectors && var2 != null && var2.sec != null && var2.sec.length == var2.secW * var2.secH && var2.secSize > 0;
      var0.writeBoolean(var3);
      if (var3) {
         var0.writeInt(var2.secX0);
         var0.writeInt(var2.secZ0);
         var0.writeShort(var2.secW);
         var0.writeShort(var2.secH);
         byte[] var4 = shownSectors(var2, seesAllSectors(var1), var1 == null ? FLPVTeam.NONE : captureSide(var1));
         byte[] var5 = new byte[(var2.sec.length + 3) / 4];

         for (int var6 = 0; var6 < var2.sec.length; var6++) {
            var5[var6 >> 2] = (byte)(var5[var6 >> 2] | (byte)((var4[var6] & 3) << (var6 & 3) * 2));
         }

         var0.writeByteArray(var5);
         var0.writeShort(state.sectorSeconds);
         int var10 = var1 == null ? -1 : sectorIndex(var2, var1.getX(), var1.getZ());
         int[] var7 = var10 < 0 ? null : SECTOR_HOLD.get(var10);
         FLPVTeam var8 = var1 == null ? FLPVTeam.NONE : captureSide(var1);
         boolean var9 = var7 != null && var8.isPlayable() && var7[0] == (var8 == FLPVTeam.RED ? 1 : 2);
         var0.writeInt(var10);
         var0.writeShort(var9 ? var7[1] : 0);
         var0.writeInt(var2.secOx);
         var0.writeInt(var2.secOz);
         var0.writeShort(var2.secSize);
         var0.writeInt(var2.secMaxX);
         var0.writeInt(var2.secMaxZ);
         var0.writeShort(state.sectorEnemySeconds);
      }
   }

   public static synchronized String setSectors(boolean var0, int var1, int var2) {
      ensureLoaded();
      return setSectors(var0, var1, var2, state.sectorEnemySeconds);
   }

   public static synchronized String setSectors(boolean var0, int var1, int var2, int var3) {
      ensureLoaded();
      if (var1 >= 5 && var1 <= 600 && var3 >= 5 && var3 <= 600 && var2 >= 0 && var2 <= 14) {
         state.sectors = var0;
         state.sectorSeconds = var1;
         state.sectorEnemySeconds = var3;
         state.restDays = var2;
         if (var0 && state.active != null && state.active.sec == null) {
            initSectors(state.active);
         }

         changed();
         return null;
      } else {
         return "Секунды сектора 5..600, дней отдыха 0..14";
      }
   }

   public static synchronized String sectorsInfo() {
      ensureLoaded();
      FLPVCapture.Active var0 = state.active;
      return "Сектора: "
         + (state.sectors ? "вкл" : "выкл (точки)")
         + ", "
         + state.sectorBlocks
         + "x"
         + state.sectorBlocks
         + " блоков, нейтральный "
         + state.sectorSeconds
         + " с, вражеский "
         + state.sectorEnemySeconds
         + " с, следующий квадрат через "
         + state.restDays
         + " дн. после боя; бои "
         + windowsText(Instant.ofEpochMilli(now()).atZone(MOSCOW).toLocalDate())
         + " МСК"
         + (
            var0 != null && var0.sec != null
               ? "; " + var0.cell + ": " + var0.secW + "x" + var0.secH + " секторов, красные " + (int)var0.red + ", синие " + (int)var0.blue
               : ""
         );
   }

   public static synchronized void write(FriendlyByteBuf var0) {
      write(var0, null);
   }

   public static synchronized void write(FriendlyByteBuf var0, ServerPlayer var1) {
      writeCore(var0, var1 != null && !var1.hasPermissions(2) ? FLPVTeams.teamOf(var1) : null, var1);
      int var2 = FLPVGrid.columns();
      int var3 = FLPVGrid.rows();
      var0.writeVarInt(var2);
      var0.writeVarInt(var3);

      for (int var4 = 0; var4 < var3; var4++) {
         for (int var5 = 0; var5 < var2; var5++) {
            FLPVTeam var6 = FLPVGrid.ownerOf(new FLPVGrid.Cell(var5, var4));
            var0.writeByte(var6 == FLPVTeam.BLUE ? 1 : (var6 == FLPVTeam.RED ? 2 : 0));
         }
      }
   }

   public static double shownControl(double var0, String var2, FLPVTeam var3) {
      if (var3 != null && var3.isPlayable()) {
         boolean var4 = var3 == FLPVTeam.RED;
         String var5 = var4 ? "red" : "blue";
         String var6 = var4 ? "blue" : "red";
         if (var6.equals(var2)) {
            return var0;
         } else if (var5.equals(var2)) {
            return var4 ? 100.0 : -100.0;
         } else {
            return var4 ? Math.max(var0, 0.0) : Math.min(var0, 0.0);
         }
      } else {
         return var0;
      }
   }

   private static void writeCore(FriendlyByteBuf var0, FLPVTeam var1, ServerPlayer var2) {
      ensureLoaded();
      long var3 = now();
      var0.writeLong(var3);
      var0.writeDouble(FLPVGrid.cellWire());
      FLPVCapture.Active var5 = state.active;
      FLPVCapture.Phase var6 = phase(var3);
      if (var5 != null && var6 != FLPVCapture.Phase.OVER) {
         var0.writeBoolean(true);
         var0.writeUtf(var5.cell, 8);
         int[] var7 = FLPVGrid.parse(var5.cell);
         double[] var8 = var7 == null ? new double[4] : FLPVGrid.area(new FLPVGrid.Cell(var7[0], var7[1]));

         for (double var12 : var8) {
            var0.writeDouble(var12);
         }

         var0.writeByte(var6.ordinal());
         var0.writeLong(phaseUntil(var3));
         var0.writeLong(periodEnd());
         var0.writeByte(dayNumber(var3));
         var0.writeByte(Math.max(1, var5.days));
         byte[] var18 = state.sectors && var5.sec != null ? shownSectors(var5, seesAllSectors(var2), var2 == null ? FLPVTeam.NONE : captureSide(var2)) : null;
         if (var18 != null && var18 != var5.sec) {
            int var19 = 0;
            int var21 = 0;

            for (byte var15 : var18) {
               if (var15 == 1) {
                  var21++;
               } else if (var15 == 2) {
                  var19++;
               }
            }

            var0.writeInt(var19);
            var0.writeInt(var21);
         } else {
            var0.writeInt((int)Math.floor(var5.blue));
            var0.writeInt((int)Math.floor(var5.red));
         }

         var0.writeByte(fromHour());
         var0.writeByte(toHour());
         var0.writeShort(state.captureSeconds);
         var0.writeShort(state.scoreSeconds);
         var0.writeByte(state.killScore);
         ArrayList<FLPVCapture.Point> var20 = new ArrayList<>();

         for (FLPVCapture.Point var25 : state.points) {
            if (var25.cell().equals(var5.cell)) {
               var20.add(var25);
            }
         }

         var0.writeVarInt(var20.size());

         for (FLPVCapture.Point var26 : var20) {
            var0.writeUtf(var26.name, 12);
            var0.writeUtf(var26.title == null ? "" : var26.title, 24);
            var0.writeBoolean(var26.circle);

            for (double var16 : var26.bbox()) {
               var0.writeDouble(var16);
            }

            var0.writeByte("red".equals(var26.owner) ? 2 : ("blue".equals(var26.owner) ? 1 : 0));
            var0.writeByte((int)Math.round(Math.max(-100.0, Math.min(100.0, shownControl(var26.ctl, var26.owner, var1)))));
         }
      } else {
         var0.writeBoolean(false);
      }
   }

   public static void sendTo(ServerPlayer var0) {
      FLPVApps.send(var0, "cap", 1, var1 -> {
         write(var1, var0);
         var1.writeBoolean(canChoose(var0));
         List<String> var2 = baseCells();
         var1.writeVarInt(var2.size());

         for (String var4 : var2) {
            var1.writeUtf(var4, 8);
         }

         var1.writeShort(neutralizeSeconds());
         var1.writeLong(declareOpensAt());
         var1.writeBoolean(var0.hasPermissions(2));
         int[] var5 = windowMinutes();
         var1.writeShort(var5[0]);
         var1.writeShort(var5[1]);
         writeSectors(var1, var0);
         var1.writeShort(var5[2]);
         var1.writeShort(var5[3]);
         FLPVTeam var6 = FLPVTeam.parse(state.lastWinner);
         var1.writeUtf(state.lastEndedAt > 0L ? state.lastCell : "", 8);
         var1.writeLong(state.lastEndedAt);
         var1.writeByte(var6 == FLPVTeam.BLUE ? 1 : (var6 == FLPVTeam.RED ? 2 : 0));
         var1.writeInt(state.lastBlue);
         var1.writeInt(state.lastRed);
         var1.writeLong(nextDrawAt());
      });
   }

   private static long nextDrawAt() {
      if (state.autoPickHour >= 0 && state.active == null && FLPVWipe.running()) {
         long var0 = now();
         long var2 = declareOpensAt();
         LocalDate var4 = Instant.ofEpochMilli(var0).atZone(MOSCOW).toLocalDate();
         if (state.lastEndedAt > 0L && state.restDays > 1) {
            LocalDate var5 = Instant.ofEpochMilli(state.lastEndedAt - 21600000L).atZone(MOSCOW).toLocalDate().plusDays(state.restDays);
            if (var4.isBefore(var5)) {
               var4 = var5;
            }
         }

         for (int var10 = 0; var10 < 3; var4 = var4.plusDays(1L)) {
            long var6 = Math.max(at(var4, state.autoPickHour), var2);
            long var8 = toMs(var4) - 1800000L;
            if (var6 < var8 && var0 < var8 && !var4.toString().equals(state.autoPickedDay)) {
               return var6;
            }

            var10++;
         }

         return 0L;
      } else {
         return 0L;
      }
   }

   public static boolean canChoose(ServerPlayer var0) {
      if (var0 == null) {
         return false;
      } else {
         FLPVTeam var1 = FLPVTeams.teamOf(var0);
         return var0.hasPermissions(2)
            ? true
            : var1.isPlayable()
               && (FLPVCommandRoles.isGeneral(var0.getUUID(), var1) || FLPVTeamLeaderManager.isTeamLeader(var0.getUUID()))
               && loserTurnRefusal(var1, now()) == null;
      }
   }

   public static List<FLPVGrid.Cell> neighbours(FLPVGrid.Cell var0) {
      ArrayList var1 = new ArrayList();
      int var2 = FLPVGrid.columns();
      int var3 = FLPVGrid.rows();
      int[][] var4 = new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

      for (int[] var8 : var4) {
         int var9 = var0.col() + var8[0];
         int var10 = var0.row() + var8[1];
         if (var9 >= 0 && var10 >= 0 && var9 < var2 && var10 < var3) {
            var1.add(new FLPVGrid.Cell(var9, var10));
         }
      }

      return var1;
   }

   public static boolean canAttack(FLPVTeam var0, FLPVGrid.Cell var1) {
      if (var0.isPlayable() && FLPVGrid.ownerOf(var1) != var0 && !isBaseCell(var1.code()) && FLPVPmcZones.squareHolder(var1.code()) == null) {
         boolean var2 = false;

         for (int var3 = 0; var3 < FLPVGrid.rows() && !var2; var3++) {
            for (int var4 = 0; var4 < FLPVGrid.columns(); var4++) {
               if (FLPVGrid.ownerOf(new FLPVGrid.Cell(var4, var3)) == var0) {
                  var2 = true;
                  break;
               }
            }
         }

         if (!var2) {
            return !FLPVGrid.ownerOf(var1).isPlayable();
         } else {
            for (FLPVGrid.Cell var6 : neighbours(var1)) {
               if (FLPVGrid.ownerOf(var6) == var0) {
                  return true;
               }
            }

            return false;
         }
      } else {
         return false;
      }
   }

   public static synchronized String choose(ServerPlayer var0, String var1) {
      ensureLoaded();
      FLPVTeam var2 = FLPVTeams.teamOf(var0);
      long var3 = now();
      String var5 = var0.hasPermissions(2) ? null : loserTurnRefusal(var2, var3);
      if (var5 != null) {
         return var5;
      } else if (!canChoose(var0)) {
         return "Следующий квадрат выбирает лидер стороны.";
      } else if (!var2.isPlayable()) {
         return "Сначала вступите в сторону.";
      } else {
         if (state.active != null && phase(var3) == FLPVCapture.Phase.OVER && var0.server != null) {
            finishLocked(var0.server);
         }

         if (state.active != null && phase(var3) != FLPVCapture.Phase.OVER) {
            return "Сейчас идёт захват квадрата " + state.active.cell + ": следующий можно выбрать, когда он закончится.";
         } else {
            if (!var0.hasPermissions(2)) {
               String var6 = declareClosed(var3);
               if (var6 != null) {
                  return var6;
               }
            }

            int[] var13 = FLPVGrid.parse(var1);
            if (var13 != null && var13[0] < FLPVGrid.columns() && var13[1] < FLPVGrid.rows()) {
               FLPVGrid.Cell var7 = new FLPVGrid.Cell(var13[0], var13[1]);
               if (FLPVGrid.ownerOf(var7) == var2) {
                  return "Этот квадрат уже ваш.";
               } else if (isBaseCell(var7.code())) {
                  return "Квадрат " + var7.code() + " — зона базы: его нельзя выбрать для захвата.";
               } else {
                  String var8 = FLPVPmcZones.squareHolder(var7.code());
                  if (var8 != null) {
                     return "Квадрат " + var7.code() + " — территория ЧВК «" + var8 + "»: его нельзя выбрать для захвата.";
                  } else if (!canAttack(var2, var7)) {
                     return "Захватывать можно только квадрат, который граничит с вашей зоной.";
                  } else {
                     LocalDate var9 = Instant.ofEpochMilli(var3).atZone(MOSCOW).toLocalDate();
                     LocalDate var10 = var3 >= toMs(var9) ? var9.plusDays(1L) : var9;
                     String var11 = start(var7.code(), var10);
                     if (var11 != null) {
                        return var11;
                     } else {
                        FLPVActionLog.log(var0.getGameProfile().getName(), var7.code(), "выбрал квадрат захвата", var2.label());
                        MinecraftServer var12 = var0.server;
                        if (var12 != null) {
                           broadcast(
                              var12,
                              "§6[Захват] §fЛидер стороны «"
                                 + var2.label()
                                 + "§f» выбрал следующий квадрат: §e"
                                 + var7.code()
                                 + "§f (теперь нейтральный, счёт 0 : 0). Бой "
                                 + var10.format(DateTimeFormatter.ofPattern("dd.MM", Locale.ROOT))
                                 + ": "
                                 + windowsText(var10)
                                 + " МСК, итог после последней фазы."
                           );
                        }

                        return null;
                     }
                  }
               }
            } else {
               return "Нет такого квадрата.";
            }
         }
      }
   }

   public static void handle(ServerPlayer var0, int var1, FriendlyByteBuf var2) {
      if (var1 == 3) {
         sendTo(var0);
      } else if (var1 == 1) {
         String var3 = choose(var0, var2.readUtf(8));
         var0.sendSystemMessage(Component.literal(var3 == null ? "§a[Захват] Квадрат выбран." : "§c[Захват] " + var3));
         FLPVApps.send(var0, "cap", 2, var1x -> {
            var1x.writeBoolean(var3 == null);
            var1x.writeUtf(var3 == null ? "Квадрат выбран." : var3, 160);
         });
         if (var3 == null && var0.server != null) {
            sendAll(var0.server);
         }
      }
   }

   public static void sendAll(MinecraftServer var0) {
      synchronized (FLPVCapture.class) {
         dirtySync = false;
      }

      for (ServerPlayer var2 : var0.getPlayerList().getPlayers()) {
         sendTo(var2);
      }
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent var0) {
      if (var0.phase == net.minecraftforge.event.TickEvent.Phase.END) {
         if (++tickCounter % 20 == 0) {
            MinecraftServer var1 = var0.getServer();

            try {
               for (ServerPlayer var3 : var1.getPlayerList().getPlayers()) {
                  boolean var4 = canChoose(var3);
                  Boolean var5 = MAY_CHOOSE.put(var3.getUUID(), var4);
                  if (var5 != null && var5 != var4) {
                     sendTo(var3);
                  }
               }

               if (tickCounter % 1200 == 0) {
                  MAY_CHOOSE.keySet().removeIf(var1x -> var1.getPlayerList().getPlayer(var1x) == null);
               }
            } catch (Throwable var8) {
               FLPV.LOGGER.warn("Capture: cannot resend the right to choose", var8);
            }

            try {
               tickSecond(var1.getPlayerList().getPlayers(), var1);
            } catch (Throwable var7) {
               FLPV.LOGGER.error("Capture tick failed", var7);
            }

            if (tickCounter % 1200 == 0) {
               try {
                  autoPick(var1);
               } catch (Throwable var6) {
                  FLPV.LOGGER.warn("Capture: auto pick failed", var6);
               }
            }
         }
      }
   }

   private static synchronized void autoPick(MinecraftServer var0) {
      ensureLoaded();
      if (state.autoPickHour >= 0 && state.active == null) {
         long var1 = now();
         LocalDate var3 = Instant.ofEpochMilli(var1).atZone(MOSCOW).toLocalDate();
         if (!var3.toString().equals(state.autoPickedDay)) {
            if (var1 >= at(var3, state.autoPickHour) && var1 < toMs(var3) - 1800000L) {
               String var4 = autoPickRefusal(var1, var3);
               if (var4 != null) {
                  if (!var3.toString().equals(autoPickNoted)) {
                     autoPickNoted = var3.toString();
                     FLPV.LOGGER.info("Capture: no square is drawn on {}: {}", var3, var4);
                  }
               } else {
                  FLPVTeam var5 = FLPVTeam.parse(
                     state.chooser != null && !state.chooser.isEmpty() ? state.chooser : (state.lastLoser == null ? "" : state.lastLoser)
                  );
                  ThreadLocalRandom var6 = ThreadLocalRandom.current();
                  FLPVTeam var7 = var5.isPlayable() ? var5 : (var6.nextBoolean() ? FLPVTeam.RED : FLPVTeam.BLUE);
                  FLPVTeam var8 = var7;
                  List var9 = attackable(var7);
                  if (var9.isEmpty()) {
                     var8 = var7 == FLPVTeam.RED ? FLPVTeam.BLUE : FLPVTeam.RED;
                     var9 = attackable(var8);
                  }

                  state.autoPickedDay = var3.toString();
                  dirtySave = true;
                  if (var9.isEmpty()) {
                     FLPV.LOGGER.info("Capture: no square is drawn on {}: neither side has a square it may attack", var3);
                  } else {
                     FLPVGrid.Cell var10 = (FLPVGrid.Cell)var9.get(var6.nextInt(var9.size()));
                     if (start(var10.code(), var3) == null) {
                        FLPV.LOGGER
                           .info(
                              "Capture: nobody chose a square by {}:00 MSK, drawn {} for {}", new Object[]{state.autoPickHour, var10.code(), var8.configName()}
                           );
                        broadcast(
                           var0,
                           "§6[Захват] §fДо "
                              + state.autoPickHour
                              + ":00 МСК квадрат не выбрали: выпал §e"
                              + var10.code()
                              + "§f (нейтральный, счёт 0 : 0), атакует сторона «"
                              + var8.label()
                              + "§f». Бой сегодня: "
                              + windowsText(var3)
                              + " МСК."
                        );
                        sendAll(var0);
                     }
                  }
               }
            }
         }
      }
   }

   private static String autoPickRefusal(long var0, LocalDate var2) {
      if (!FLPVWipe.running()) {
         return "no wipe is running (/wipe start)";
      } else if (declareClosed(var0) != null) {
         return "declaring opens at " + declareOpensText(declareOpensAt());
      } else if (state.lastEndedAt > 0L && state.restDays > 1) {
         LocalDate var3 = Instant.ofEpochMilli(state.lastEndedAt - 21600000L).atZone(MOSCOW).toLocalDate().plusDays(state.restDays);
         return var2.isBefore(var3) ? "a rest day after the last fight, the next draw is on " + var3 + " (/fp map zone sectors on 30 1 = every day)" : null;
      } else {
         return null;
      }
   }

   private static List<FLPVGrid.Cell> attackable(FLPVTeam var0) {
      ArrayList var1 = new ArrayList();

      for (int var2 = 0; var2 < FLPVGrid.rows(); var2++) {
         for (int var3 = 0; var3 < FLPVGrid.columns(); var3++) {
            FLPVGrid.Cell var4 = new FLPVGrid.Cell(var3, var2);
            if (canAttack(var0, var4)) {
               var1.add(var4);
            }
         }
      }

      return var1;
   }

   @SubscribeEvent
   public static void onLogin(PlayerLoggedInEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         MAY_CHOOSE.put(var1.getUUID(), canChoose(var1));
         sendTo(var1);
      }
   }

   @SubscribeEvent
   public static void onServerStopping(ServerStoppingEvent var0) {
      synchronized (FLPVCapture.class) {
         if (loaded && dirtySave) {
            save();
         }
      }
   }

   private static boolean op(CommandSourceStack var0) {
      return var0.hasPermission(2);
   }

   private static void ok(CommandSourceStack var0, String var1) {
      var0.sendSuccess(() -> Component.literal(var1), true);
   }

   private static int fail(CommandSourceStack var0, String var1) {
      var0.sendFailure(Component.literal("§c" + var1));
      return 0;
   }

   public static void attach(LiteralArgumentBuilder<CommandSourceStack> var0) {
      var0.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("map")
                     .then(Commands.literal("info").executes(var0x -> info((CommandSourceStack)var0x.getSource()))))
                  .then(
                     ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("cell").requires(FLPVCapture::op))
                           .then(
                              Commands.literal("auto")
                                 .executes(
                                    var0x -> {
                                       FLPVGrid.setCellAuto();
                                       changedByCommand((CommandSourceStack)var0x.getSource());
                                       ok(
                                          (CommandSourceStack)var0x.getSource(),
                                          String.format(
                                             Locale.ROOT,
                                             "§a[Карта] Квадраты подогнаны под карту: %.0f x %.0f блоков, квадратов %d x %d (целые, без обрезанных полос у края). Другие размеры сбросят прежние названия клеток.",
                                             FLPVGrid.cellWidth(),
                                             FLPVGrid.cellHeight(),
                                             FLPVGrid.columns(),
                                             FLPVGrid.rows()
                                          )
                                       );
                                       return 1;
                                    }
                                 )
                           ))
                        .then(
                           Commands.argument("blocks", DoubleArgumentType.doubleArg(50.0, 5000.0))
                              .executes(
                                 var0x -> {
                                    double var1 = DoubleArgumentType.getDouble(var0x, "blocks");
                                    if (!FLPVGrid.setCellSize(var1)) {
                                       return fail((CommandSourceStack)var0x.getSource(), "Сторона квадрата: от 50 до 5000 блоков");
                                    } else {
                                       changedByCommand((CommandSourceStack)var0x.getSource());
                                       double[] var3 = FLPVGrid.area();
                                       boolean var4 = Math.abs((var3[2] - var3[0]) / var1 - Math.rint((var3[2] - var3[0]) / var1)) > 1.0E-6
                                          || Math.abs((var3[3] - var3[1]) / var1 - Math.rint((var3[3] - var3[1]) / var1)) > 1.0E-6;
                                       ok(
                                          (CommandSourceStack)var0x.getSource(),
                                          String.format(
                                             Locale.ROOT,
                                             "§a[Карта] Сторона квадрата: ровно %.0f блоков, квадратов %d x %d. Квадраты других размеров сбросят прежние названия клеток.%s",
                                             var1,
                                             FLPVGrid.columns(),
                                             FLPVGrid.rows(),
                                             var4
                                                ? " §eКарта на эту сторону не делится: последний столбец и ряд обрезаны. §f/fp map cell auto§e подгоняет целые квадраты под карту."
                                                : ""
                                          )
                                       );
                                       return 1;
                                    }
                                 }
                              )
                        )
                  ))
               .then(
                  ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                                "point"
                                             )
                                             .requires(FLPVCapture::op))
                                          .executes(var0x -> addHere((CommandSourceStack)var0x.getSource(), null, 12.0)))
                                       .then(
                                          ((LiteralArgumentBuilder)Commands.literal("area")
                                                .executes(var0x -> addArea((CommandSourceStack)var0x.getSource(), null)))
                                             .then(
                                                Commands.argument("name", StringArgumentType.word())
                                                   .executes(
                                                      var0x -> addArea((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "name"))
                                                   )
                                             )
                                       ))
                                    .then(
                                       ((LiteralArgumentBuilder)Commands.literal("remove")
                                             .executes(var0x -> removeNearest((CommandSourceStack)var0x.getSource())))
                                          .then(
                                             Commands.argument("name", StringArgumentType.word())
                                                .suggests(
                                                   (var0x, var1) -> SharedSuggestionProvider.suggest(points().stream().map(var0xx -> var0xx.name), var1)
                                                )
                                                .executes(
                                                   var0x -> removeNamed((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "name"))
                                                )
                                          )
                                    ))
                                 .then(Commands.literal("list").executes(var0x -> list((CommandSourceStack)var0x.getSource()))))
                              .then(
                                 Commands.literal("title")
                                    .then(
                                       Commands.argument("text", StringArgumentType.greedyString())
                                          .suggests((var0x, var1) -> SharedSuggestionProvider.suggest(points().stream().map(var0xx -> var0xx.name), var1))
                                          .executes(var0x -> titleCommand((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "text")))
                                    )
                              ))
                           .then(
                              ((LiteralArgumentBuilder)Commands.literal("clear").executes(var0x -> clear((CommandSourceStack)var0x.getSource(), null)))
                                 .then(
                                    Commands.argument("cell", StringArgumentType.word())
                                       .executes(
                                          var0x -> clear(
                                             (CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "cell").toUpperCase(Locale.ROOT)
                                          )
                                       )
                                 )
                           ))
                        .then(
                           Commands.literal("owner")
                              .then(
                                 Commands.argument("name", StringArgumentType.word())
                                    .suggests((var0x, var1) -> SharedSuggestionProvider.suggest(points().stream().map(var0xx -> var0xx.name), var1))
                                    .then(
                                       Commands.argument("owner", StringArgumentType.word())
                                          .suggests((var0x, var1) -> SharedSuggestionProvider.suggest(new String[]{"red", "blue", "neutral"}, var1))
                                          .executes(
                                             var0x -> owner(
                                                (CommandSourceStack)var0x.getSource(),
                                                StringArgumentType.getString(var0x, "name"),
                                                StringArgumentType.getString(var0x, "owner")
                                             )
                                          )
                                    )
                              )
                        ))
                     .then(
                        ((RequiredArgumentBuilder)Commands.argument("name", StringArgumentType.word())
                              .executes(var0x -> addHere((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "name"), 12.0)))
                           .then(
                              Commands.argument("radius", DoubleArgumentType.doubleArg(2.0, 100.0))
                                 .executes(
                                    var0x -> addHere(
                                       (CommandSourceStack)var0x.getSource(),
                                       StringArgumentType.getString(var0x, "name"),
                                       DoubleArgumentType.getDouble(var0x, "radius")
                                    )
                                 )
                           )
                     )
               ))
            .then(
               ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder<CommandSourceStack>)Commands.literal(
                                                         "zone"
                                                      )
                                                      .executes(var0x -> startHere((CommandSourceStack)var0x.getSource(), null, null)))
                                                   .requires(FLPVCapture::op))
                                                .then(Commands.literal("status").executes(var0x -> status((CommandSourceStack)var0x.getSource()))))
                                             .then(Commands.literal("remove").executes(var0x -> {
                                                if (!stop()) {
                                                   return fail((CommandSourceStack)var0x.getSource(), "Активного квадрата нет");
                                                } else {
                                                   sendAllFromSource((CommandSourceStack)var0x.getSource());
                                                   ok((CommandSourceStack)var0x.getSource(), "§a[Захват] Активный квадрат снят, счёт сброшен.");
                                                   return 1;
                                                }
                                             })))
                                          .then(Commands.literal("finish").executes(var0x -> {
                                             FLPVCapture.Active var1 = active();
                                             if (var1 == null) {
                                                return fail((CommandSourceStack)var0x.getSource(), "Активного квадрата нет");
                                             } else {
                                                finish(((CommandSourceStack)var0x.getSource()).getServer());
                                                ok((CommandSourceStack)var0x.getSource(), "§a[Захват] Бои за квадрат " + var1.cell + " завершены досрочно.");
                                                return 1;
                                             }
                                          })))
                                       .then(
                                          Commands.literal("resetall")
                                             .executes(
                                                var0x -> {
                                                   int var1 = resetSquares();
                                                   changedByCommand((CommandSourceStack)var0x.getSource());
                                                   ok(
                                                      (CommandSourceStack)var0x.getSource(),
                                                      "§a[Захват] Все квадраты откатены к началу (базы и F6 на месте, точек сброшено: "
                                                         + var1
                                                         + "). Активный квадрат не тронут."
                                                   );
                                                   return 1;
                                                }
                                             )
                                       ))
                                    .then(
                                       ((LiteralArgumentBuilder)Commands.literal("force")
                                             .executes(var0x -> forceHere((CommandSourceStack)var0x.getSource(), null)))
                                          .then(
                                             Commands.argument("cell", StringArgumentType.word())
                                                .executes(
                                                   var0x -> forceHere((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "cell"))
                                                )
                                          )
                                    ))
                                 .then(
                                    ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("window")
                                             .then(
                                                ((LiteralArgumentBuilder)Commands.literal("second")
                                                      .then(
                                                         Commands.literal("off")
                                                            .executes(
                                                               var0x -> {
                                                                  setSecondWindow(-1, -1);
                                                                  changedByCommand((CommandSourceStack)var0x.getSource());
                                                                  ok(
                                                                     (CommandSourceStack)var0x.getSource(),
                                                                     "§a[Захват] Второе окно снято: бой каждый день "
                                                                        + windowsText(Instant.ofEpochMilli(now()).atZone(MOSCOW).toLocalDate())
                                                                        + " МСК."
                                                                  );
                                                                  return 1;
                                                               }
                                                            )
                                                      ))
                                                   .then(
                                                      Commands.argument("from", IntegerArgumentType.integer(0, 23))
                                                         .then(
                                                            Commands.argument("to", IntegerArgumentType.integer(1, 24))
                                                               .executes(
                                                                  var0x -> {
                                                                     String var1 = setSecondWindow(
                                                                        IntegerArgumentType.getInteger(var0x, "from"),
                                                                        IntegerArgumentType.getInteger(var0x, "to")
                                                                     );
                                                                     if (var1 != null) {
                                                                        return fail((CommandSourceStack)var0x.getSource(), var1);
                                                                     } else {
                                                                        changedByCommand((CommandSourceStack)var0x.getSource());
                                                                        ok(
                                                                           (CommandSourceStack)var0x.getSource(),
                                                                           "§a[Захват] Бой каждый день "
                                                                              + windowsText(Instant.ofEpochMilli(now()).atZone(MOSCOW).toLocalDate())
                                                                              + " МСК."
                                                                        );
                                                                        return 1;
                                                                     }
                                                                  }
                                                               )
                                                         )
                                                   )
                                             ))
                                          .then(
                                             Commands.literal("today")
                                                .then(
                                                   Commands.argument("range", StringArgumentType.greedyString())
                                                      .executes(
                                                         var0x -> {
                                                            String var1 = setTodayWindow(StringArgumentType.getString(var0x, "range"));
                                                            if (var1 != null) {
                                                               return fail((CommandSourceStack)var0x.getSource(), var1);
                                                            } else {
                                                               changedByCommand((CommandSourceStack)var0x.getSource());
                                                               ok(
                                                                  (CommandSourceStack)var0x.getSource(),
                                                                  "§a[Захват] Сегодня бой с "
                                                                     + minuteText(fromMinute())
                                                                     + " до "
                                                                     + minuteText(toMinute())
                                                                     + " МСК (дальше обычные часы)."
                                                               );
                                                               return 1;
                                                            }
                                                         }
                                                      )
                                                )
                                          ))
                                       .then(
                                          Commands.argument("from", IntegerArgumentType.integer(0, 23))
                                             .then(
                                                Commands.argument("to", IntegerArgumentType.integer(1, 24))
                                                   .executes(
                                                      var0x -> {
                                                         String var1 = setWindow(
                                                            IntegerArgumentType.getInteger(var0x, "from"), IntegerArgumentType.getInteger(var0x, "to")
                                                         );
                                                         if (var1 != null) {
                                                            return fail((CommandSourceStack)var0x.getSource(), var1);
                                                         } else {
                                                            changedByCommand((CommandSourceStack)var0x.getSource());
                                                            ok(
                                                               (CommandSourceStack)var0x.getSource(),
                                                               "§a[Захват] Бой каждый день "
                                                                  + windowsText(Instant.ofEpochMilli(now()).atZone(MOSCOW).toLocalDate())
                                                                  + " МСК."
                                                            );
                                                            return 1;
                                                         }
                                                      }
                                                   )
                                             )
                                       )
                                 ))
                              .then(
                                 ((LiteralArgumentBuilder)Commands.literal("sectors").executes(var0x -> {
                                       ok((CommandSourceStack)var0x.getSource(), "§e[Захват] " + sectorsInfo());
                                       return 1;
                                    }))
                                    .then(
                                       Commands.argument("mode", StringArgumentType.word())
                                          .then(
                                             Commands.argument("seconds", IntegerArgumentType.integer(5, 600))
                                                .then(
                                                   ((RequiredArgumentBuilder)Commands.argument("rest", IntegerArgumentType.integer(0, 14))
                                                         .executes(
                                                            var0x -> sectorsCommand(
                                                               (CommandSourceStack)var0x.getSource(),
                                                               StringArgumentType.getString(var0x, "mode"),
                                                               IntegerArgumentType.getInteger(var0x, "seconds"),
                                                               IntegerArgumentType.getInteger(var0x, "rest"),
                                                               -1
                                                            )
                                                         ))
                                                      .then(
                                                         Commands.argument("enemy", IntegerArgumentType.integer(5, 600))
                                                            .executes(
                                                               var0x -> sectorsCommand(
                                                                  (CommandSourceStack)var0x.getSource(),
                                                                  StringArgumentType.getString(var0x, "mode"),
                                                                  IntegerArgumentType.getInteger(var0x, "seconds"),
                                                                  IntegerArgumentType.getInteger(var0x, "rest"),
                                                                  IntegerArgumentType.getInteger(var0x, "enemy")
                                                               )
                                                            )
                                                      )
                                                )
                                          )
                                    )
                              ))
                           .then(Commands.literal("days").then(Commands.argument("days", IntegerArgumentType.integer(1, 14)).executes(var0x -> {
                              String var1 = setDays(IntegerArgumentType.getInteger(var0x, "days"));
                              if (var1 != null) {
                                 return fail((CommandSourceStack)var0x.getSource(), var1);
                              } else {
                                 changedByCommand((CommandSourceStack)var0x.getSource());
                                 ok(
                                    (CommandSourceStack)var0x.getSource(),
                                    "§a[Захват] Квадрат остаётся активным дней: " + IntegerArgumentType.getInteger(var0x, "days")
                                 );
                                 return 1;
                              }
                           }))))
                        .then(Commands.literal("finals").then(Commands.argument("hours", IntegerArgumentType.integer(0, 24)).executes(var0x -> {
                           String var1 = setFinalHours(IntegerArgumentType.getInteger(var0x, "hours"));
                           if (var1 != null) {
                              return fail((CommandSourceStack)var0x.getSource(), var1);
                           } else {
                              changedByCommand((CommandSourceStack)var0x.getSource());
                              ok(
                                 (CommandSourceStack)var0x.getSource(),
                                 "§a[Захват] Финальные бои: последние часов: " + IntegerArgumentType.getInteger(var0x, "hours")
                              );
                              return 1;
                           }
                        }))))
                     .then(
                        Commands.literal("score")
                           .then(
                              Commands.argument("team", StringArgumentType.word())
                                 .suggests((var0x, var1) -> SharedSuggestionProvider.suggest(new String[]{"red", "blue"}, var1))
                                 .then(
                                    Commands.argument("delta", IntegerArgumentType.integer(-100000, 100000))
                                       .executes(
                                          var0x -> {
                                             FLPVTeam var1 = FLPVTeam.parse(StringArgumentType.getString(var0x, "team"));
                                             if (!var1.isPlayable()) {
                                                return fail((CommandSourceStack)var0x.getSource(), "Сторона: red или blue");
                                             } else if (!addScore(var1, IntegerArgumentType.getInteger(var0x, "delta"))) {
                                                return fail((CommandSourceStack)var0x.getSource(), "Активного квадрата нет");
                                             } else {
                                                sendAllFromSource((CommandSourceStack)var0x.getSource());
                                                ok(
                                                   (CommandSourceStack)var0x.getSource(),
                                                   "§a[Захват] Счёт: "
                                                      + FLPVTeam.BLUE.label()
                                                      + " "
                                                      + scoreBlue()
                                                      + " : "
                                                      + scoreRed()
                                                      + " "
                                                      + FLPVTeam.RED.label()
                                                );
                                                return 1;
                                             }
                                          }
                                       )
                                 )
                           )
                     ))
                  .then(
                     ((RequiredArgumentBuilder)Commands.argument("cell", StringArgumentType.word())
                           .executes(var0x -> startHere((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "cell"), null)))
                        .then(
                           Commands.argument("date", StringArgumentType.word())
                              .executes(
                                 var0x -> startHere(
                                    (CommandSourceStack)var0x.getSource(),
                                    StringArgumentType.getString(var0x, "cell"),
                                    StringArgumentType.getString(var0x, "date")
                                 )
                              )
                        )
                  )
            )
      );
   }

   private static int sectorsCommand(CommandSourceStack var0, String var1, int var2, int var3, int var4) {
      if (!var1.equals("on") && !var1.equals("off")) {
         return fail(var0, "Режим: on или off");
      } else {
         String var5 = var4 < 0 ? setSectors(var1.equals("on"), var2, var3) : setSectors(var1.equals("on"), var2, var3, var4);
         if (var5 != null) {
            return fail(var0, var5);
         } else {
            changedByCommand(var0);
            ok(var0, "§a[Захват] " + sectorsInfo());
            return 1;
         }
      }
   }

   private static void changedByCommand(CommandSourceStack var0) {
      sendAllFromSource(var0);
   }

   private static void sendAllFromSource(CommandSourceStack var0) {
      MinecraftServer var1 = var0.getServer();
      if (var1 != null) {
         sendAll(var1);
      }
   }

   private static int forceHere(CommandSourceStack var0, String var1) {
      FLPVCapture.Forced var2 = force(var1);
      if (var2.error() != null) {
         return fail(var0, var2.error());
      } else {
         sendAllFromSource(var0);
         String var3 = var2.phase().fighting()
            ? "бой идёт сейчас, до §e" + hm(var2.until()) + " МСК"
            : (
               var2.tomorrow()
                  ? "сегодняшние бои закончились, бой завтра с §e" + hm(var2.until()) + " МСК"
                  : "бой начнётся сегодня в §e"
                     + hm(var2.until())
                     + " МСК§f ("
                     + windowsText(Instant.ofEpochMilli(var2.until()).atZone(MOSCOW).toLocalDate())
                     + ")"
            );
         broadcast(var0.getServer(), "§6[Захват] §cПринудительный захват квадрата §e" + var2.cell() + "§c: §f" + var3 + "§f. Удерживайте точки!");
         FLPVActionLog.log(var0.getTextName(), var2.cell(), "админ: принудительный захват", var3.replaceAll("§.", ""));
         return 1;
      }
   }

   private static int startHere(CommandSourceStack var0, String var1, String var2) {
      String var3 = var1;
      if (var1 == null) {
         ServerPlayer var4 = var0.getPlayer();
         if (var4 == null) {
            return fail(var0, "Укажите квадрат: /fp map zone F5");
         }

         if (!FLPVGrid.inside(var4.getX(), var4.getZ())) {
            return fail(var0, "Вы вне карты");
         }

         var3 = FLPVGrid.cellAt(var4.getX(), var4.getZ()).code();
      }

      LocalDate var9 = null;
      if (var2 != null) {
         try {
            var9 = LocalDate.parse(var2, DAY);
         } catch (DateTimeParseException var8) {
            return fail(var0, "Дата в виде 25.10.2026");
         }
      }

      String var5 = start(var3, var9);
      if (var5 != null) {
         return fail(var0, var5);
      } else {
         sendAllFromSource(var0);
         FLPVCapture.Active var6 = active();
         int var7 = pointsIn(var6.cell).size();
         broadcast(
            var0.getServer(),
            "§6[Захват] §fАктивный квадрат: §e"
               + var6.cell
               + "§f. Бои каждый день "
               + windowsText(LocalDate.parse(var6.startDay))
               + " МСК, дней: "
               + var6.days
               + ", с "
               + LocalDate.parse(var6.startDay).format(DAY)
               + ". Последние "
               + finalHours()
               + " ч - финальные бои. Точек в квадрате: "
               + var7
               + "."
         );
         if (var7 == 0) {
            var0.sendSystemMessage(
               Component.literal("§eВ квадрате нет точек активности: поставьте их командой /fp map point (круг) или /fp map point area (по выделению).")
            );
         }

         return 1;
      }
   }

   private static int addHere(CommandSourceStack var0, String var1, double var2) {
      ServerPlayer var4 = var0.getPlayer();
      if (var4 == null) {
         return fail(var0, "Команду вызывает игрок");
      } else {
         String var5 = addCircle(var1, var4.getX(), var4.getZ(), var2);
         if (var5 != null) {
            return fail(var0, var5);
         } else {
            List var6 = points();
            sendAllFromSource(var0);
            ok(
               var0,
               String.format(
                  Locale.ROOT,
                  "§a[Захват] Точка %s в квадрате %s: круг радиусом %.0f блоков.",
                  ((FLPVCapture.Point)var6.get(var6.size() - 1)).name,
                  FLPVGrid.cellAt(var4.getX(), var4.getZ()).code(),
                  var2
               )
            );
            return 1;
         }
      }
   }

   private static int addArea(CommandSourceStack var0, String var1) {
      ServerPlayer var2 = var0.getPlayer();
      if (var2 == null) {
         return fail(var0, "Команду вызывает игрок");
      } else {
         double[] var3 = FLPVAreas.selection(var2.getUUID());
         if (var3 == null) {
            return fail(var0, "Сначала выделите область: /fp area pos1 и /fp area pos2");
         } else {
            String var4 = addBox(var1, var3[0], var3[1], var3[2], var3[3]);
            if (var4 != null) {
               return fail(var0, var4);
            } else {
               sendAllFromSource(var0);
               ok(var0, "§a[Захват] Точка по выделению добавлена. Список: /fp map point list");
               return 1;
            }
         }
      }
   }

   private static int titleCommand(CommandSourceStack var0, String var1) {
      String var2 = var1 == null ? "" : var1.trim();
      String var3 = var2.contains(" ") ? var2.substring(0, var2.indexOf(32)) : var2;
      FLPVCapture.Point var4 = null;
      String var5 = var2;
      synchronized (FLPVCapture.class) {
         ensureLoaded();
         FLPVCapture.Point var7 = find(var3);
         if (var7 != null) {
            var4 = var7;
            var5 = var2.length() > var3.length() ? var2.substring(var3.length()).trim() : "";
         }
      }

      if (var4 == null) {
         ServerPlayer var10 = var0.getPlayer();
         if (var10 == null) {
            return fail(var0, "Укажите точку: /fp map point title F5A Название");
         }

         var4 = nearest(var10.getX(), var10.getZ());
         if (var4 == null) {
            return fail(var0, "Рядом (в 60 блоках) нет точек: встаньте в точку или укажите её код");
         }
      }

      String var11 = setTitle(var4.name, var5);
      if (var11 != null) {
         return fail(var0, var11);
      } else {
         sendAllFromSource(var0);
         FLPVCapture.Point var12 = find(var4.name);
         ok(
            var0,
            "§a[Захват] Точка "
               + var4.name
               + ": "
               + (var12 != null && !var12.title.isBlank() ? "название «" + var12.title + "»" : "название снято, показывается код")
         );
         return 1;
      }
   }

   public static synchronized String setTitle(String var0, String var1) {
      ensureLoaded();
      FLPVCapture.Point var2 = find(var0);
      if (var2 == null) {
         return "Нет точки «" + var0 + "»";
      } else {
         String var3 = var1 == null ? "" : var1.trim().replaceAll("[\\p{Cntrl}§]", "");
         if (var3.equals("-")) {
            var3 = "";
         }

         if (var3.length() > 24) {
            return "Название длиннее 24 знаков";
         } else {
            var2.title = var3;
            changed();
            return null;
         }
      }
   }

   private static int removeNearest(CommandSourceStack var0) {
      ServerPlayer var1 = var0.getPlayer();
      if (var1 == null) {
         return fail(var0, "Укажите имя точки: /fp map point remove F5A");
      } else {
         FLPVCapture.Point var2 = nearest(var1.getX(), var1.getZ());
         if (var2 == null) {
            return fail(var0, "Рядом (в 60 блоках) нет точек");
         } else {
            removePoint(var2.name);
            sendAllFromSource(var0);
            ok(var0, "§a[Захват] Точка " + var2.name + " удалена.");
            return 1;
         }
      }
   }

   private static int removeNamed(CommandSourceStack var0, String var1) {
      if (!removePoint(var1)) {
         return fail(var0, "Нет точки «" + var1 + "»");
      } else {
         sendAllFromSource(var0);
         ok(var0, "§a[Захват] Точка " + var1 + " удалена.");
         return 1;
      }
   }

   private static int clear(CommandSourceStack var0, String var1) {
      int var2 = clearPoints(var1);
      sendAllFromSource(var0);
      ok(var0, "§a[Захват] Удалено точек: " + var2 + (var1 == null ? "" : " в квадрате " + var1));
      return var2;
   }

   private static int owner(CommandSourceStack var0, String var1, String var2) {
      FLPVTeam var3 = var2.equalsIgnoreCase("neutral") ? FLPVTeam.NONE : FLPVTeam.parse(var2);
      if (!var2.equalsIgnoreCase("neutral") && !var3.isPlayable()) {
         return fail(var0, "Владелец: red, blue или neutral");
      } else if (!setPointOwner(var1, var3)) {
         return fail(var0, "Нет точки «" + var1 + "»");
      } else {
         sendAllFromSource(var0);
         ok(var0, "§a[Захват] Точка " + var1 + ": " + (var3.isPlayable() ? var3.label() : "нейтральная"));
         return 1;
      }
   }

   private static int list(CommandSourceStack var0) {
      List<FLPVCapture.Point> var1 = points();
      if (var1.isEmpty()) {
         var0.sendSuccess(
            () -> Component.literal(
               "§6[Захват] §fТочек активности нет. Поставить: §e/fp map point §7(круг вокруг вас) или §e/fp map point area §7(по выделению)."
            ),
            false
         );
         return 0;
      } else {
         var0.sendSuccess(() -> Component.literal("§6[Захват] §fТочки активности (" + var1.size() + "):"), false);

         for (FLPVCapture.Point var3 : var1) {
            String var4 = var3.circle
               ? String.format(Locale.ROOT, "круг r=%.0f", var3.r)
               : String.format(Locale.ROOT, "область %.0f x %.0f", var3.maxX - var3.minX, var3.maxZ - var3.minZ);
            String var5 = "red".equals(var3.owner) ? FLPVTeam.RED.label() : ("blue".equals(var3.owner) ? FLPVTeam.BLUE.label() : "нейтральная");
            var0.sendSuccess(
               () -> Component.literal(
                  String.format(
                     Locale.ROOT,
                     "§e%s §7(%s) §f%s, центр %.0f %.0f, %s",
                     var3.name + (var3.title != null && !var3.title.isBlank() ? " «" + var3.title + "»" : ""),
                     var3.cell(),
                     var4,
                     var3.centerX(),
                     var3.centerZ(),
                     var5
                  )
               ),
               false
            );
         }

         return var1.size();
      }
   }

   private static String clock(long var0) {
      return Instant.ofEpochMilli(var0).atZone(MOSCOW).format(DateTimeFormatter.ofPattern("dd.MM HH:mm", Locale.ROOT)) + " МСК";
   }

   private static int status(CommandSourceStack var0) {
      FLPVCapture.Active var1 = active();
      if (var1 == null) {
         var0.sendSuccess(
            () -> Component.literal(
               "§6[Захват] §fАктивного квадрата нет. Выбрать: §e/fp map zone [клетка] [дд.мм.гггг]§f (клетка по умолчанию - та, где вы стоите)."
            ),
            false
         );
         return 0;
      } else {
         long var2 = System.currentTimeMillis();
         FLPVCapture.Phase var4 = phase(var2);

         String var5 = switch (var4) {
            case ACTIVE -> "идёт бой до " + clock(phaseUntil(var2));
            case FINALS -> "ФИНАЛЬНЫЕ БОИ до " + clock(phaseUntil(var2));
            case WAITING -> "бой начнётся " + clock(phaseUntil(var2));
            default -> "бои закончились";
         };
         var0.sendSuccess(
            () -> Component.literal(
               "§6[Захват] §fКвадрат §e"
                  + var1.cell
                  + "§f, "
                  + var5
                  + ". Бои: "
                  + windowsText(LocalDate.parse(var1.startDay))
                  + " МСК, дней "
                  + var1.days
                  + ", с "
                  + LocalDate.parse(var1.startDay).format(DAY)
                  + ", последние "
                  + finalHours()
                  + " ч - финал. Конец: "
                  + clock(periodEnd())
            ),
            false
         );
         var0.sendSuccess(
            () -> Component.literal("§fСчёт: " + FLPVTeam.BLUE.label() + " §b" + scoreBlue() + "§f : §c" + scoreRed() + "§f " + FLPVTeam.RED.label()), false
         );
         return 1;
      }
   }

   private static int info(CommandSourceStack var0) {
      double[] var1 = FLPVGrid.area();
      var0.sendSuccess(
         () -> Component.literal(
            String.format(
               Locale.ROOT,
               "§6[Карта] §fграницы X %.0f..%.0f, Z %.0f..%.0f (%.0f x %.0f блоков); сторона квадрата §e%.0f x %.0f §fблоков (%s), квадратов %d x %d",
               var1[0],
               var1[2],
               var1[1],
               var1[3],
               var1[2] - var1[0],
               var1[3] - var1[1],
               FLPVGrid.cellWidth(),
               FLPVGrid.cellHeight(),
               FLPVGrid.isFitted() ? "подогнано под карту" : "задано точно",
               FLPVGrid.columns(),
               FLPVGrid.rows()
            )
         ),
         false
      );
      ServerPlayer var2 = var0.getPlayer();
      if (var2 != null && FLPVGrid.inside(var2.getX(), var2.getZ())) {
         FLPVGrid.Cell var3 = FLPVGrid.cellAt(var2.getX(), var2.getZ());
         FLPVTeam var4 = FLPVGrid.ownerOf(var3);
         var0.sendSuccess(
            () -> Component.literal(
               "§fВы в квадрате §e"
                  + var3.code()
                  + "§f, владелец: "
                  + (var4.isPlayable() ? var4.label() : "никто")
                  + ", точек активности в нём: "
                  + pointsIn(var3.code()).size()
            ),
            false
         );
      }

      status(var0);
      return 1;
   }

   public static final class Active {
      public String cell = "";
      public String startDay = "";
      public int days = 1;
      public double red;
      public double blue;
      public double bonusRed;
      public double bonusBlue;
      public String hourKey = "";
      public int secX0;
      public int secZ0;
      public int secW;
      public int secH;
      public byte[] sec;
      public int secOx;
      public int secOz;
      public int secMaxX;
      public int secMaxZ;
      public int secSize;
      public Map<String, FLPVTrophies.Fighter> fighters;
   }

   public record Forced(String cell, FLPVCapture.Phase phase, long until, boolean tomorrow, String error) {
   }

   public static enum Phase {
      NONE,
      WAITING,
      ACTIVE,
      FINALS,
      OVER;

      public boolean fighting() {
         return this == ACTIVE || this == FINALS;
      }
   }

   public static final class Point {
      public String name = "";
      public String title = "";
      public boolean circle = true;
      public double x;
      public double z;
      public double r = 12.0;
      public double minX;
      public double minZ;
      public double maxX;
      public double maxZ;
      public double ctl;
      public String owner = "neutral";

      boolean contains(double var1, double var3) {
         if (this.circle) {
            double var5 = var1 - this.x;
            double var7 = var3 - this.z;
            return var5 * var5 + var7 * var7 <= this.r * this.r;
         } else {
            return var1 >= this.minX && var1 <= this.maxX && var3 >= this.minZ && var3 <= this.maxZ;
         }
      }

      public double centerX() {
         return this.circle ? this.x : (this.minX + this.maxX) / 2.0;
      }

      public double centerZ() {
         return this.circle ? this.z : (this.minZ + this.maxZ) / 2.0;
      }

      public double[] bbox() {
         return this.circle
            ? new double[]{this.x - this.r, this.z - this.r, this.x + this.r, this.z + this.r}
            : new double[]{this.minX, this.minZ, this.maxX, this.maxZ};
      }

      public String label() {
         return this.title != null && !this.title.isBlank() ? this.title : this.name;
      }

      public String cell() {
         return FLPVGrid.cellAt(this.centerX(), this.centerZ()).code();
      }

      FLPVTeam ownerTeam() {
         return "red".equals(this.owner) ? FLPVTeam.RED : ("blue".equals(this.owner) ? FLPVTeam.BLUE : FLPVTeam.NONE);
      }
   }

   private static final class State {
      int fromHour = 13;
      int toHour = 18;
      int from2Hour = 19;
      int to2Hour = 24;
      int windowVersion;
      String oneDay = "";
      int oneDayFrom;
      int oneDayTo;
      int days = 1;
      int daysVersion;
      int finalHours = 2;
      int captureSeconds = 30;
      boolean sectors = true;
      int sectorSeconds = 30;
      int sectorEnemySeconds = 60;
      int sectorBlocks = 24;
      int sectorsVersion;
      int restDays = 1;
      int neutralizeSeconds = 150;
      int scoreSeconds = 10;
      int killScore = 2;
      List<String> baseCells = new ArrayList<>(FLPVCapture.DEFAULT_BASE_CELLS);
      Map<String, String> baseOwners = new LinkedHashMap<>(FLPVCapture.DEFAULT_BASE_OWNERS);
      int ownersVersion = 0;
      int autoPickHour = 11;
      String autoPickedDay = "";
      int basesVersion = 0;
      List<FLPVCapture.Point> points = new ArrayList<>();
      FLPVCapture.Active active;
      String lastLoser = "";
      long lastEndedAt;
      int loseStreak;
      String chooser = "";
      String lastCell = "";
      String lastWinner = "";
      int lastBlue;
      int lastRed;
   }
}
