package com.flpv.server;

import com.flpv.apps.FLPVJson;
import com.flpv.data.FLPVTeam;
import com.flpv.economy.FLPVFines;
import com.flpv.faction.FLPVFactionApp;
import com.flpv.faction.FLPVFactionLog;
import com.flpv.faction.FLPVServiceRecord;
import com.flpv.org.FLPVOrgs;
import com.flpv.org.FLPVPmcFaction;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.server.combat.FLPVFriendlyFire;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.nio.file.Path;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVLicenses {
   private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");
   private static final Map<String, Map<String, FLPVLicenses.Entry>> PLAYERS = new HashMap<>();
   private static boolean loaded;
   private static final Map<UUID, Long> LAST_ISSUE = new ConcurrentHashMap<>();

   private FLPVLicenses() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("licenses.json");
   }

   private static synchronized void ensureLoaded() {
      if (!loaded) {
         loaded = true;
         FLPVLicenses.FileState var0 = FLPVJson.read(file(), FLPVLicenses.FileState.class);
         if (var0 != null && var0.players != null) {
            PLAYERS.putAll(var0.players);
         }
      }
   }

   private static synchronized void save() {
      FLPVLicenses.FileState var0 = new FLPVLicenses.FileState();
      var0.players = new HashMap<>(PLAYERS);
      FLPVJson.write(file(), var0, true);
   }

   public static synchronized void resetForTests() {
      loaded = true;
      PLAYERS.clear();
      LAST_ISSUE.clear();
   }

   public static synchronized FLPVLicenses.Entry entry(UUID var0, FLPVLicenses.License var1) {
      ensureLoaded();
      Map var2 = var0 == null ? null : PLAYERS.get(var0.toString());
      return var2 == null ? null : (FLPVLicenses.Entry)var2.get(var1.id);
   }

   public static boolean has(UUID var0, FLPVLicenses.License var1) {
      return entry(var0, var1) != null || FLPVPmcFaction.isMember(var0);
   }

   public static synchronized boolean grant(UUID var0, FLPVLicenses.License var1, String var2) {
      ensureLoaded();
      Map var3 = PLAYERS.computeIfAbsent(var0.toString(), var0x -> new HashMap<>());
      if (var3.containsKey(var1.id)) {
         return false;
      } else {
         FLPVLicenses.Entry var4 = new FLPVLicenses.Entry();
         var4.by = var2 == null ? "" : var2;
         var4.date = DATE.format(ZonedDateTime.now(ZoneId.of("Europe/Moscow")));
         var3.put(var1.id, var4);
         save();
         FLPVLicenceGates.changed(var0);
         return true;
      }
   }

   public static synchronized boolean revoke(UUID var0, FLPVLicenses.License var1) {
      ensureLoaded();
      Map var2 = PLAYERS.get(var0.toString());
      if (var2 != null && var2.remove(var1.id) != null) {
         if (var2.isEmpty()) {
            PLAYERS.remove(var0.toString());
         }

         save();
         FLPVLicenceGates.changed(var0);
         return true;
      } else {
         return false;
      }
   }

   public static String issue(ServerPlayer var0, ServerPlayer var1, FLPVLicenses.License var2) {
      return issue(var0, var1, var2, true);
   }

   public static String issue(ServerPlayer var0, ServerPlayer var1, FLPVLicenses.License var2, boolean var3) {
      if (var2 == null) {
         return "Неизвестная лицензия.";
      } else if (!FLPVFines.isMilitaryPolice(var0) && !FLPVFactionApp.isLeader(var0)) {
         return "Выдавать лицензии могут военная полиция (ВП) и лидер стороны.";
      } else if (var0 == var1) {
         return "Себе лицензию выдать нельзя.";
      } else if (!var1.isSpectator() && var1.isAlive()) {
         FLPVTeam var4 = FLPVTeams.teamOf(var0);
         if (var0.hasPermissions(2) || var4.isPlayable() && FLPVFriendlyFire.sameFaction(var0, var1)) {
            long var5 = System.currentTimeMillis();
            Long var7 = LAST_ISSUE.get(var0.getUUID());
            if (var7 != null && var5 - var7 < 2000L) {
               return "Подождите пару секунд.";
            } else if (has(var1.getUUID(), var2)) {
               return "У игрока уже есть эта лицензия.";
            } else {
               boolean var8 = FLPVFactionApp.isLeader(var0) && !FLPVFines.inMilitaryPolice(var0);
               if (!var3 && !var8) {
                  return "Сначала проведите экзамен и отметьте «Экзамен сдан».";
               } else {
                  LAST_ISSUE.put(var0.getUUID(), var5);
                  int var9 = FLPVLicenceGates.priceNow();
                  String var10 = FLPVLicenceGates.charge(var0, var1, var2, var9);
                  if (var10 != null) {
                     return var10;
                  } else if (!grant(var1.getUUID(), var2, var0.getGameProfile().getName())) {
                     return "У игрока уже есть эта лицензия.";
                  } else {
                     FLPVServiceRecord.add(var1.getUUID(), "Выдан допуск: " + var2.label.toLowerCase(Locale.ROOT), var0.getGameProfile().getName());
                     if (var4.isPlayable()) {
                        FLPVFactionLog.record(
                           var4,
                           FLPVFactionLog.Kind.OTHER,
                           var0.getGameProfile().getName(),
                           var1.getGameProfile().getName(),
                           "лицензия: " + var2.label.toLowerCase(Locale.ROOT)
                        );
                     }

                     FLPVActionLog.log(var0.getGameProfile().getName(), var1.getGameProfile().getName(), "выдал лицензию", var2.label);
                     var1.sendSystemMessage(
                        Component.literal(
                           "§7[Взаимодействие] §aВам выдана лицензия «"
                              + var2.label
                              + "» — выдал §b"
                              + var0.getGameProfile().getName()
                              + "§a."
                              + (var9 > 0 ? " §fОплачено: §a" + var9 + " $§f." : "")
                        )
                     );
                     return null;
                  }
               }
            }
         } else {
            return "Лицензию можно выдать бойцу своей стороны.";
         }
      } else {
         return "Цель недоступна.";
      }
   }

   public static String tear(ServerPlayer var0, ServerPlayer var1, FLPVLicenses.License var2) {
      if (var2 == null) {
         return "Неизвестная лицензия.";
      } else {
         boolean var3 = var0.hasPermissions(2);
         if (!var3 && !FLPVFines.isMilitaryPolice(var0)) {
            return "Рвать лицензии может только военная полиция (ВП).";
         } else if (var0 == var1) {
            return "Свою лицензию порвать нельзя.";
         } else if (FLPVPmcFaction.isMember(var1.getUUID())) {
            return "Лицензии бойцов ЧВК порвать нельзя.";
         } else if (!var3 && !FLPVFriendlyFire.sameFaction(var0, var1)) {
            return "Можно порвать лицензию только бойцу своей стороны.";
         } else if (!revoke(var1.getUUID(), var2)) {
            return "У игрока нет этой лицензии.";
         } else {
            FLPVActionLog.log(var0.getGameProfile().getName(), var1.getGameProfile().getName(), "порвал лицензию", var2.label);
            var1.sendSystemMessage(
               Component.literal("§7[Взаимодействие] §cВоенная полиция порвала вашу лицензию «" + var2.label + "» — §b" + var0.getGameProfile().getName() + "§c.")
            );
            return null;
         }
      }
   }

   public static synchronized int revokeAll(UUID var0) {
      ensureLoaded();
      Map var1 = PLAYERS.remove(var0.toString());
      if (var1 != null && !var1.isEmpty()) {
         save();
         FLPVLicenceGates.changed(var0);
         return var1.size();
      } else {
         return 0;
      }
   }

   public static void forget(UUID var0) {
      LAST_ISSUE.remove(var0);
   }

   public static String documentPayload(UUID var0, boolean var1) {
      StringBuilder var2 = new StringBuilder("ЛИЦЕНЗИИ");
      FLPVOrgs.Org var3 = FLPVPmcFaction.isMember(var0) ? FLPVOrgs.of(var0) : null;

      for (FLPVLicenses.License var7 : FLPVLicenses.License.values()) {
         FLPVLicenses.Entry var8 = entry(var0, var7);
         boolean var9 = var1 && var8 == null && var7 != FLPVLicenses.License.WEAPON;
         boolean var10 = var8 == null && var3 != null;
         var2.append('\n')
            .append(var7.id)
            .append('|')
            .append(var8 == null && !var10 ? (var9 ? 2 : 0) : 1)
            .append('|')
            .append(var8 != null ? clean(var8.by) : (var10 ? clean("ЧВК «" + var3.name + "»") : ""))
            .append('|')
            .append(var8 == null ? "" : var8.date);
      }

      return var2.toString();
   }

   private static String clean(String var0) {
      return var0 == null ? "" : var0.replace('|', ' ').replace('\n', ' ');
   }

   @SubscribeEvent
   public static void commands(RegisterCommandsEvent var0) {
      var0.getDispatcher()
         .register(
            (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                              "license"
                           )
                           .requires(var0x -> var0x.hasPermission(2)))
                        .then(
                           Commands.literal("reload")
                              .executes(
                                 var0x -> {
                                    FLPVLicenceGates.reload();
                                    FLPVLicenceGates.Config var1 = FLPVLicenceGates.config();
                                    ((CommandSourceStack)var0x.getSource())
                                       .sendSuccess(
                                          () -> Component.literal(
                                             "Лицензии: licence_gates.json перечитан (запреты "
                                                + (var1.enabled ? "включены" : "выключены")
                                                + ", цена сейчас "
                                                + FLPVLicenceGates.priceNow()
                                                + " $)."
                                          ),
                                          true
                                       );
                                    return 1;
                                 }
                              )
                        ))
                     .then(
                        Commands.literal("give")
                           .then(
                              Commands.argument("player", EntityArgument.player())
                                 .then(
                                    Commands.argument("type", StringArgumentType.word())
                                       .executes(
                                          var0x -> change(
                                             (CommandSourceStack)var0x.getSource(),
                                             EntityArgument.getPlayer(var0x, "player"),
                                             StringArgumentType.getString(var0x, "type"),
                                             true
                                          )
                                       )
                                 )
                           )
                     ))
                  .then(
                     Commands.literal("revoke")
                        .then(
                           Commands.argument("player", EntityArgument.player())
                              .then(
                                 Commands.argument("type", StringArgumentType.word())
                                    .executes(
                                       var0x -> change(
                                          (CommandSourceStack)var0x.getSource(),
                                          EntityArgument.getPlayer(var0x, "player"),
                                          StringArgumentType.getString(var0x, "type"),
                                          false
                                       )
                                    )
                              )
                        )
                  ))
               .then(Commands.literal("list").then(Commands.argument("player", EntityArgument.player()).executes(var0x -> {
                  ServerPlayer var1 = EntityArgument.getPlayer(var0x, "player");
                  StringBuilder var2 = new StringBuilder(var1.getGameProfile().getName() + ": ");

                  for (FLPVLicenses.License var6 : FLPVLicenses.License.values()) {
                     FLPVLicenses.Entry var7 = entry(var1.getUUID(), var6);
                     var2.append(var6.id).append(var7 == null ? " нет; " : " да (" + var7.by + ", " + var7.date + "); ");
                  }

                  ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal(var2.toString()), false);
                  return 1;
               })))
         );
   }

   private static int change(CommandSourceStack var0, ServerPlayer var1, String var2, boolean var3) {
      if (!var3 && "all".equalsIgnoreCase(var2)) {
         int var7 = revokeAll(var1.getUUID());
         var1.sendSystemMessage(Component.literal("§7[Взаимодействие] §cУ вас отозваны все лицензии."));
         var0.sendSuccess(() -> Component.literal("Отозвано лицензий у " + var1.getGameProfile().getName() + ": " + var7), true);
         return 1;
      } else {
         FLPVLicenses.License var4 = FLPVLicenses.License.byId(var2);
         if (var4 == null) {
            var0.sendFailure(Component.literal("Лицензии: weapon, ground, air."));
            return 0;
         } else {
            String var5 = var0.getTextName();
            boolean var6 = var3 ? grant(var1.getUUID(), var4, var5) : revoke(var1.getUUID(), var4);
            if (!var6) {
               var0.sendFailure(Component.literal(var3 ? "У игрока уже есть «" + var4.label + "»." : "У игрока нет «" + var4.label + "»."));
               return 0;
            } else {
               var1.sendSystemMessage(
                  Component.literal(
                     var3
                        ? "§7[Взаимодействие] §aВам выдана лицензия «" + var4.label + "»."
                        : "§7[Взаимодействие] §cУ вас отозвана лицензия «" + var4.label + "»."
                  )
               );
               var0.sendSuccess(() -> Component.literal((var3 ? "Выдана" : "Отозвана") + " лицензия «" + var4.label + "»: " + var1.getGameProfile().getName()), true);
               return 1;
            }
         }
      }
   }

   public static final class Entry {
      public String by = "";
      public String date = "";
   }

   private static final class FileState {
      int version = 1;
      Map<String, Map<String, FLPVLicenses.Entry>> players = new HashMap<>();
   }

   public static enum License {
      WEAPON("weapon", "Табельное оружие", "ЛИЦЕНЗИЯ НА ОРУЖИЕ", "СТРЕЛЬБА И НОШЕНИЕ"),
      GROUND("ground", "Вождение (наземная техника)", "ЛИЦЕНЗИЯ НА ТЕХНИКУ", "НАЗЕМНЫЙ / БРОНЕТРАНСПОРТ"),
      AIR("air", "Воздушная техника", "ВОЗДУШНАЯ ТЕХНИКА", "ВЕРТОЛЁТЫ / АВИАЦИЯ");

      public final String id;
      public final String label;
      public final String title;
      public final String subtitle;

      private License(String var3, String var4, String var5, String var6) {
         this.id = var3;
         this.label = var4;
         this.title = var5;
         this.subtitle = var6;
      }

      public static FLPVLicenses.License byId(String var0) {
         if (var0 == null) {
            return null;
         } else {
            String var1 = var0.trim().toLowerCase(Locale.ROOT);

            for (FLPVLicenses.License var5 : values()) {
               if (var5.id.equals(var1)) {
                  return var5;
               }
            }

            return null;
         }
      }
   }
}
