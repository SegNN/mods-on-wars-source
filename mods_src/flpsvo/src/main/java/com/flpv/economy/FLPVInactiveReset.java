package com.flpv.economy;

import com.flpv.FLPV;
import com.flpv.apps.FLPVJson;
import com.flpv.data.FLPVTeam;
import com.flpv.faction.FLPVFactionLog;
import com.flpv.faction.FLPVRoster;
import com.flpv.org.FLPVOrgs;
import com.flpv.server.FLPVServerEvents;
import com.flpv.server.FLPVTeams;
import com.flpv.server.FLPVUserDataManager;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.server.network.ServerNetworkHelper;
import com.google.gson.Gson;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.io.BufferedReader;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.SimpleDateFormat;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.stream.Stream;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVInactiveReset {
   private static FLPVInactiveReset.Alive alive;
   private static final int CONFIG_VERSION = 1;
   private static final Gson GSON = new Gson();
   private static FLPVInactiveReset.Config config;
   private static final ArrayDeque<String> QUEUE = new ArrayDeque<>();
   private static Map<String, UUID> uuids = new HashMap<>();
   private static long nextSweepAt;
   private static int sweepResets;
   private static int sweepSkipped;
   private static final ArrayDeque<String> RECENT = new ArrayDeque<>();

   private static Path aliveFile() {
      return FLPVJson.dir().resolve("inactive_days.json");
   }

   private static FLPVInactiveReset.Alive alive() {
      if (alive == null) {
         alive = FLPVJson.read(aliveFile(), FLPVInactiveReset.Alive.class);
         if (alive == null) {
            alive = new FLPVInactiveReset.Alive();
         }

         if (alive.days == null) {
            alive.days = new TreeSet<>();
         }

         if (alive.came == null) {
            alive.came = new HashSet<>();
         }
      }

      return alive;
   }

   private static String day(long var0) {
      return Instant.ofEpochMilli(var0).atZone(ZoneId.systemDefault()).toLocalDate().toString();
   }

   private static synchronized void came(FLPVInactiveReset.Config var0, UUID var1, long var2) {
      FLPVInactiveReset.Alive var4 = alive();
      String var5 = day(var2);
      if (!var5.equals(var4.today)) {
         var4.today = var5;
         var4.came.clear();
      }

      if (var4.came.add(var1.toString()) && !var4.days.contains(var5)) {
         if (var4.came.size() >= var0.playersPerDay) {
            var4.days.add(var5);

            while (var4.days.size() > 90) {
               var4.days.pollFirst();
            }
         }

         FLPVJson.write(aliveFile(), var4, true);
      }
   }

   private static synchronized int missed(long var0, long var2) {
      return missed(alive().days, day(var0), day(var2));
   }

   static int missed(TreeSet<String> var0, String var1, String var2) {
      return var1.compareTo(var2) >= 0 ? 0 : var0.subSet(var1, false, var2, false).size();
   }

   private FLPVInactiveReset() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("inactive_reset.json");
   }

   public static synchronized FLPVInactiveReset.Config config() {
      if (config == null) {
         FLPVInactiveReset.Config var0 = FLPVJson.read(file(), FLPVInactiveReset.Config.class);
         if (var0 == null) {
            var0 = new FLPVInactiveReset.Config();
         }

         if (var0.exempt == null) {
            var0.exempt = new ArrayList<>();
         }

         if (var0.days < 1.0) {
            var0.days = 5.0;
         }

         if (var0.checkMinutes < 5) {
            var0.checkMinutes = 30;
         }

         if (var0.batchPerSecond < 1) {
            var0.batchPerSecond = 25;
         }

         if (var0.resetsPerSecond < 1) {
            var0.resetsPerSecond = 3;
         }

         if (var0.playersPerDay < 1) {
            var0.playersPerDay = 5;
         }

         if (var0.since <= 0L) {
            var0.since = System.currentTimeMillis();
         }

         var0.version = 1;
         FLPVJson.write(file(), var0, true);
         config = var0;
      }

      return config;
   }

   private static long limitMs(FLPVInactiveReset.Config var0) {
      return (long)(var0.days * 8.64E7);
   }

   private static long seen(FLPVInactiveReset.Config var0, long var1) {
      return Math.max(var1, var0.since);
   }

   private static boolean due(FLPVInactiveReset.Config var0, long var1, long var3, long var5) {
      long var7 = seen(var0, var1);
      return var5 - var7 > limitMs(var0) && var3 < var7 && missed(var7, var5) >= (int)Math.ceil(var0.days);
   }

   private static boolean exempt(MinecraftServer var0, FLPVInactiveReset.Config var1, UUID var2, String var3) {
      if (var3 != null) {
         for (String var5 : var1.exempt) {
            if (var5 != null && var5.equalsIgnoreCase(var3)) {
               return true;
            }
         }

         for (String var7 : var0.getPlayerList().getOpNames()) {
            if (var7 != null && var7.equalsIgnoreCase(var3)) {
               return true;
            }
         }
      }

      if (var2 == null) {
         return false;
      } else if (FLPVTeams.teamOf(var2) == FLPVTeam.ADM) {
         return true;
      } else {
         try {
            return var0.getProfilePermissions(new GameProfile(var2, var3 == null ? "" : var3)) >= var1.exemptOpLevel;
         } catch (Exception var8) {
            return false;
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void onLogin(PlayerLoggedInEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1 && !var1.hasDisconnected()) {
         try {
            login(var1);
         } catch (Throwable var3) {
            FLPV.LOGGER.warn("[FLPV] inactivity check at the login of {} failed", var1.getGameProfile().getName(), var3);
         }
      }
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         try {
            FLPVUserDataManager.UserData var4 = FLPVUserDataManager.getUserData(var1.getUUID(), var1.getGameProfile().getName());
            if (var4 == null || !owns(var4, var1.getUUID())) {
               return;
            }

            var4.lastSeenAt = System.currentTimeMillis();
            var4.profileUuid = var1.getUUID().toString();
            FLPVUserDataManager.saveUserData(var1.getGameProfile().getName(), var4);
         } catch (Throwable var3) {
            FLPV.LOGGER.warn("[FLPV] last seen of {} not saved", var1.getGameProfile().getName(), var3);
         }
      }
   }

   private static boolean owns(FLPVUserDataManager.UserData var0, UUID var1) {
      return var0.profileUuid == null || var0.profileUuid.isEmpty() || var0.profileUuid.equals(var1.toString());
   }

   private static void login(ServerPlayer var0) {
      FLPVInactiveReset.Config var1 = config();
      MinecraftServer var2 = var0.server;
      UUID var3 = var0.getUUID();
      String var4 = var0.getGameProfile().getName();
      long var5 = System.currentTimeMillis();
      came(var1, var3, var5);
      FLPVUserDataManager.UserData var7 = FLPVUserDataManager.getUserData(var3, var4);
      if (var7 != null && owns(var7, var3)) {
         boolean var8 = var7.inactiveNotice;
         if (var8 && FLPVTeams.teamOf(var3).isPlayable()) {
            var8 = var7.inactiveNotice = false;
            FLPV.LOGGER.info("[FLPV] inactivity: {} has a side again, the pending reset is dropped", var4);
         }

         if (var1.enabled && !var8 && due(var1, var7.lastSeenAt, var7.inactiveResetAt, var5) && !exempt(var2, var1, var3, var4)) {
            reset(var2, var3, var4, var0, var5, var7.lastSeenAt);
            var7 = FLPVUserDataManager.getUserData(var3, var4);
            var8 = true;
         }

         if (var8 && (var7.profileUuid == null || var7.profileUuid.isEmpty())) {
            FLPVPlayerReset.resetData(var2, var3, var4, var0, "неактивность");
            var7 = FLPVUserDataManager.getUserData(var3, var4);
         }

         if (var8) {
            FLPVServerEvents.changeTeam(var0, FLPVTeam.NONE);
            var0.getEnderChestInventory().clearContent();
            var0.setExperienceLevels(0);
            var0.setExperiencePoints(0);
            var7.inactiveNotice = false;
            var0.sendSystemMessage(
               Component.literal(
                  "§c[Сервер] §fВы не заходили больше §e"
                     + days(var1)
                     + " дней§f: прогресс обнулён, вы сняты со стороны. FP-коины и донат сохранены. Пройдите вербовщика заново."
               )
            );
         }

         var7.profileUuid = var3.toString();
         var7.lastSeenAt = var5;
         FLPVUserDataManager.saveUserData(var4, var7);
      }
   }

   private static String days(FLPVInactiveReset.Config var0) {
      return var0.days == Math.rint(var0.days) ? String.valueOf((long)var0.days) : String.valueOf(var0.days);
   }

   private static void reset(MinecraftServer var0, UUID var1, String var2, ServerPlayer var3, long var4, long var6) {
      FLPVInactiveReset.Config var8 = config();
      FLPVTeam var9 = FLPVTeams.teamOf(var1);
      List var10 = FLPVPlayerReset.resetData(var0, var1, var2, var3, "неактивность");
      FLPVUserDataManager.UserData var11 = FLPVUserDataManager.getUserData(var1, var2);
      if (var11 != null) {
         var11.inactiveResetAt = var4;
         var11.inactiveNotice = var3 == null;
         var11.lastSeenAt = var6;
         var11.profileUuid = var1.toString();
         FLPVUserDataManager.saveUserData(var2, var11);
      }

      String var12 = var6 > 0L
         ? new SimpleDateFormat("dd.MM HH:mm", Locale.ROOT).format(new Date(var6))
         : "до " + new SimpleDateFormat("dd.MM", Locale.ROOT).format(new Date(var8.since));
      String var13 = "не заходил с " + var12 + (var10.isEmpty() ? "" : "; " + String.join(" ", var10));
      if (var9.isPlayable()) {
         FLPVFactionLog.record(var9, FLPVFactionLog.Kind.KICK, "сервер", var2, "исключён: не заходил больше " + days(var8) + " дней");
      }

      FLPVActionLog.log("сервер", var2, "обнулён за неактивность (" + days(var8) + " дн.)", var13);
      FLPV.LOGGER.info("[FLPV] inactivity reset of {} ({}): {}", new Object[]{var2, var1, var13});
      synchronized (FLPVInactiveReset.class) {
         RECENT.addFirst(new SimpleDateFormat("dd.MM HH:mm", Locale.ROOT).format(new Date(var4)) + " " + var2 + " (" + var13 + ")");

         while (RECENT.size() > 15) {
            RECENT.removeLast();
         }
      }

      ServerNetworkHelper.sendUnitsToAll(var0);
   }

   @SubscribeEvent
   public static void onTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END && var0.getServer().getTickCount() % 20 == 0) {
         try {
            step(var0.getServer());
         } catch (Throwable var5) {
            FLPV.LOGGER.warn("[FLPV] inactivity sweep failed", var5);
            synchronized (FLPVInactiveReset.class) {
               QUEUE.clear();
            }
         }
      }
   }

   private static void step(MinecraftServer var0) {
      FLPVInactiveReset.Config var1 = config();
      if (var1.enabled) {
         long var2 = System.currentTimeMillis();
         if (QUEUE.isEmpty()) {
            if (var2 >= nextSweepAt) {
               nextSweepAt = var2 + var1.checkMinutes * 60000L;
               startSweep(var0);
            }
         } else {
            int var4 = 0;
            int var5 = 0;

            while (var4 < var1.batchPerSecond && var5 < var1.resetsPerSecond) {
               String var6;
               synchronized (FLPVInactiveReset.class) {
                  var6 = QUEUE.pollFirst();
               }

               if (var6 == null) {
                  break;
               }

               var4++;
               if (check(var0, var1, var6, var2)) {
                  var5++;
               }
            }

            if (QUEUE.isEmpty() && (sweepResets > 0 || sweepSkipped > 0)) {
               FLPV.LOGGER.info("[FLPV] inactivity sweep done: {} reset, {} without a known uuid (profile only)", sweepResets, sweepSkipped);
            }
         }
      }
   }

   private static void startSweep(MinecraftServer var0) {
      Path var1 = FLPVUserDataManager.dataDir();
      if (var1 != null && Files.isDirectory(var1)) {
         ArrayList<String> var2 = new ArrayList<>();

         try (Stream<Path> var3 = Files.list(var1)) {
            var3.<String>map(var0x -> var0x.getFileName().toString())
               .filter(var0x -> var0x.endsWith(".json"))
               .forEach(var1x -> var2.add(var1x.substring(0, var1x.length() - 5)));
         } catch (Exception var15) {
            FLPV.LOGGER.warn("[FLPV] inactivity sweep: the profiles could not be listed: {}", var15.toString());
            return;
         }

         HashMap var16 = new HashMap();

         for (FLPVTeam var7 : new FLPVTeam[]{FLPVTeam.RED, FLPVTeam.BLUE}) {
            for (Entry var9 : FLPVRoster.members(var7)) {
               if (((FLPVRoster.Member)var9.getValue()).name != null && !((FLPVRoster.Member)var9.getValue()).name.isEmpty()) {
                  var16.put(FLPVUserDataManager.safeKey(((FLPVRoster.Member)var9.getValue()).name), (UUID)var9.getKey());
               }
            }
         }

         for (FLPVOrgs.Org var20 : FLPVOrgs.all()) {
            for (Entry var23 : var20.members.entrySet()) {
               try {
                  if (((FLPVOrgs.Member)var23.getValue()).name != null && !((FLPVOrgs.Member)var23.getValue()).name.isEmpty()) {
                     var16.put(FLPVUserDataManager.safeKey(((FLPVOrgs.Member)var23.getValue()).name), UUID.fromString((String)var23.getKey()));
                  }
               } catch (IllegalArgumentException var13) {
               }
            }
         }

         for (Entry var21 : FLPVUserDataManager.knownPlayers().entrySet()) {
            var16.put((String)var21.getValue(), (UUID)var21.getKey());
         }

         synchronized (FLPVInactiveReset.class) {
            uuids = var16;
            QUEUE.clear();
            QUEUE.addAll(var2);
            sweepResets = 0;
            sweepSkipped = 0;
         }
      }
   }

   private static boolean check(MinecraftServer var0, FLPVInactiveReset.Config var1, String var2, long var3) {
      if (var0.getPlayerList().getPlayerByName(var2) != null) {
         return false;
      } else {
         Path var5 = FLPVUserDataManager.dataDir();
         Path var6 = var5.resolve(var2 + ".json");

         FLPVInactiveReset.Peek var7;
         try (BufferedReader var8 = Files.newBufferedReader(var6, StandardCharsets.UTF_8)) {
            var7 = (FLPVInactiveReset.Peek)GSON.fromJson(var8, FLPVInactiveReset.Peek.class);
         } catch (Exception var14) {
            return false;
         }

         if (var7 != null && due(var1, var7.lastSeenAt, var7.inactiveResetAt, var3)) {
            UUID var15 = null;
            if (var7.profileUuid != null && !var7.profileUuid.isEmpty()) {
               try {
                  var15 = UUID.fromString(var7.profileUuid);
               } catch (IllegalArgumentException var12) {
               }
            }

            if (var15 == null) {
               var15 = uuids.get(var2);
            }

            if (var15 != null && var0.getPlayerList().getPlayer(var15) != null) {
               return false;
            } else if (exempt(var0, var1, var15, var2)) {
               return false;
            } else if (var15 == null) {
               resetProfileOnly(var2, var3, var7.lastSeenAt);
               sweepSkipped++;
               return true;
            } else {
               reset(var0, var15, var2, null, var3, var7.lastSeenAt);
               sweepResets++;
               return true;
            }
         } else {
            return false;
         }
      }
   }

   private static void resetProfileOnly(String var0, long var1, long var3) {
      FLPVUserDataManager.UserData var5 = FLPVUserDataManager.getUserData(null, var0);
      if (var5 != null) {
         FLPVUserDataManager.UserData var6 = FLPVRewipe.fresh(var5, false);

         for (Field var10 : FLPVUserDataManager.UserData.class.getFields()) {
            int var11 = var10.getModifiers();
            if (!Modifier.isStatic(var11) && !Modifier.isFinal(var11)) {
               try {
                  var10.set(var5, var10.get(var6));
               } catch (IllegalAccessException var13) {
               }
            }
         }

         var5.lastSeenAt = var3;
         var5.inactiveResetAt = var1;
         var5.inactiveNotice = true;
         FLPVUserDataManager.saveUserData(var0, var5);
         FLPVActionLog.log(
            "сервер", var0, "профиль обнулён за неактивность (" + days(config()) + " дн.)", "uuid неизвестен: сторона и роли будут сняты при входе"
         );
      }
   }

   public static void attach(LiteralArgumentBuilder<CommandSourceStack> var0) {
      var0.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("inactive").requires(var0x -> var0x.hasPermission(3)))
               .executes(
                  var0x -> {
                     FLPVInactiveReset.Config var1 = config();
                     StringBuilder var2 = new StringBuilder("§e[Неактивность] ")
                        .append(var1.enabled ? "§aвключено" : "§cвыключено")
                        .append("§e: обнуление после §f")
                        .append(days(var1))
                        .append(" §eдней без входа (только дни, когда заходило от ")
                        .append(var1.playersPerDay)
                        .append(" игроков; таких дней записано §f")
                        .append(alive().days.size())
                        .append("§e), проверка раз в §f")
                        .append(var1.checkMinutes)
                        .append(" §eмин. Отсчёт для старых профилей с §f")
                        .append(new SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.ROOT).format(new Date(var1.since)))
                        .append("§e. Файл: config/flpv/inactive_reset.json.");
                     synchronized (FLPVInactiveReset.class) {
                        if (!QUEUE.isEmpty()) {
                           var2.append(" Идёт проверка: осталось профилей §f").append(QUEUE.size()).append("§e.");
                        }

                        if (RECENT.isEmpty()) {
                           var2.append("\n§7С запуска сервера никто не обнулён.");
                        }

                        for (String var5 : RECENT) {
                           var2.append("\n§7- ").append(var5);
                        }
                     }

                     String var8 = var2.toString();
                     ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal(var8), false);
                     return 1;
                  }
               ))
            .then(
               Commands.literal("run")
                  .executes(
                     var0x -> {
                        synchronized (FLPVInactiveReset.class) {
                           nextSweepAt = 0L;
                        }

                        ((CommandSourceStack)var0x.getSource())
                           .sendSuccess(
                              () -> Component.literal("§e[Неактивность] Проверка профилей начнётся в ближайшую секунду (итог: /fp inactive, лог сервера)."),
                              true
                           );
                        return 1;
                     }
                  )
            )
      );
   }

   private static final class Alive {
      TreeSet<String> days = new TreeSet<>();
      String today = "";
      HashSet<String> came = new HashSet<>();
   }

   public static final class Config {
      public int version = 1;
      public boolean enabled = true;
      public double days = 5.0;
      public int checkMinutes = 30;
      public int batchPerSecond = 25;
      public int resetsPerSecond = 3;
      public int playersPerDay = 5;
      public int exemptOpLevel = 2;
      public List<String> exempt = new ArrayList<>();
      public long since = 0L;
   }

   private static final class Peek {
      long lastSeenAt;
      long inactiveResetAt;
      String profileUuid;
   }
}
