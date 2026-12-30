package com.flpv.economy;

import com.flpv.FLPV;
import com.flpv.apps.FLPVApps;
import com.flpv.apps.FLPVBank;
import com.flpv.apps.FLPVJson;
import com.flpv.server.FLPVAuthStorage;
import com.flpv.server.FLPVBackendClient;
import com.flpv.server.FLPVTeams;
import com.flpv.server.FLPVUserDataManager;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.server.admin.FLPVLogTypes;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVNewcomerBonus {
   static final long GRANT_MS = 259200000L;
   private static final int DELAY_SECONDS = 4;
   public static final int NEED_SECONDS = 900;
   static final String APP = "nbonus";
   static final int S_PROGRESS = 1;
   static final int S_HIDE = 2;
   private static final Map<UUID, Integer> SHOWN = new HashMap<>();
   private static boolean dirty;
   private static FLPVNewcomerBonus.State state;
   private static int tickCounter;
   private static final Map<UUID, Integer> SEEN = new HashMap<>();
   public static boolean testAuto;

   private FLPVNewcomerBonus() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("newcomer_bonus.json");
   }

   private static FLPVNewcomerBonus.State state() {
      if (state == null) {
         FLPVNewcomerBonus.State var0 = FLPVJson.read(file(), FLPVNewcomerBonus.State.class);
         if (var0 == null) {
            var0 = new FLPVNewcomerBonus.State();
         }

         if (var0.given == null) {
            var0.given = new HashMap<>();
         }

         if (var0.grants == null) {
            var0.grants = new ArrayList<>();
         }

         if (var0.played == null) {
            var0.played = new HashMap<>();
         }

         for (FLPVNewcomerBonus.Grant var2 : var0.grants) {
            if (var2.given == null) {
               var2.given = new HashSet<>();
            }
         }

         var0.nextGrant = Math.max(1, var0.nextGrant);
         var0.amount = Math.max(0L, Math.min(1000000L, var0.amount));
         var0.materials = Math.max(0, Math.min(100000, var0.materials));
         var0.season = Math.max(1, var0.season);
         state = var0;
         save();
      }

      return state;
   }

   private static void save() {
      if (state != null) {
         FLPVJson.write(file(), state, true);
      }
   }

   public static synchronized void resetForTests() {
      state = new FLPVNewcomerBonus.State();
      SEEN.clear();
      SHOWN.clear();
      save();
   }

   public static synchronized long amount() {
      return state().amount;
   }

   public static synchronized int season() {
      return state().season;
   }

   public static synchronized boolean received(UUID var0) {
      Integer var1 = state().given.get(var0.toString());
      return var1 != null && var1 >= state().season;
   }

   public static synchronized void newSeason() {
      FLPVNewcomerBonus.State var0 = state();
      var0.season++;
      var0.given.clear();
      var0.played.clear();
      var0.grants.clear();
      SHOWN.clear();
      save();
   }

   private static boolean credit(ServerPlayer var0, long var1, String var3) {
      String var4 = var0.getGameProfile().getName();
      if (!FLPVTeams.teamOf(var0).isPlayable()) {
         return false;
      } else if (FLPVUserDataManager.isProfileSyncPending(var4)) {
         return false;
      } else {
         FLPVUserDataManager.UserData var5 = FLPVUserDataManager.getUserData(var0.getUUID(), var4);
         if (var5 == null) {
            return false;
         } else {
            FLPVBank.note(var4, var3);
            var5.dollars = (int)Math.min(2147483647L, var5.dollars + var1);
            if (!FLPVUserDataManager.saveUserDataChecked(var4, var5)) {
               var5.dollars = (int)Math.max(0L, var5.dollars - var1);
               return false;
            } else {
               return true;
            }
         }
      }
   }

   private static void announce(ServerPlayer var0, String var1, String var2, String var3, String var4, long var5) {
      String var7 = var0.getGameProfile().getName();
      FLPVUserDataManager.triggerSync(var0);

      try {
         FLPVBackendClient.syncUserDataAsync(var7, FLPVUserDataManager.getUserData(var0.getUUID(), var7));
      } catch (Throwable var9) {
         FLPV.LOGGER.warn("Bonus: backend sync failed: {}", var9.toString());
      }

      var0.sendSystemMessage(Component.literal(var1));
      if (var0.connection != null) {
         var0.connection.send(new ClientboundSetTitlesAnimationPacket(10, 60, 20));
         var0.connection.send(new ClientboundSetTitleTextPacket(Component.literal(var2)));
         var0.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(var3)));
      }

      FLPVActionLog.log(FLPVLogTypes.Type.BONUS_NEWCOMER, "Сервер", var7, var4 + ": игроку начислено +" + var5 + " $.", var5, "$");
   }

   public static long tryGive(ServerPlayer var0) {
      long var1;
      synchronized (FLPVNewcomerBonus.class) {
         FLPVNewcomerBonus.State var4 = state();
         if (!var4.enabled || var4.amount <= 0L || received(var0.getUUID())) {
            return 0L;
         }

         var1 = var4.amount;
         if (!credit(var0, var1, "Бонус новобранца")) {
            return 0L;
         }

         var4.given.put(var0.getUUID().toString(), var4.season);
         var4.played.remove(var0.getUUID().toString());
         save();
      }

      byte var7 = 0;
      String var8 = "Бонус новобранца: +" + var1 + " $" + (var7 > 0 ? " и +" + var7 + " троф." : "");
      announce(var0, "§6§l" + var8 + " §7(один раз за вайп)", "§6" + var8, "§fдобро пожаловать на фронт", "Бонус новобранца", var1);
      return var1;
   }

   public static synchronized int grant(long var0, String var2, long var3) {
      FLPVNewcomerBonus.State var5 = state();
      FLPVNewcomerBonus.Grant var6 = new FLPVNewcomerBonus.Grant();
      var6.id = var5.nextGrant++;
      var6.amount = var0;
      var6.reason = var2 == null ? "" : var2.trim();
      var6.created = var3;
      var6.until = var3 + 259200000L;
      var5.grants.add(var6);
      save();
      return var6.id;
   }

   public static long giveGrants(ServerPlayer var0, long var1) {
      ArrayList<FLPVNewcomerBonus.Grant> var3 = new ArrayList<>();
      synchronized (FLPVNewcomerBonus.class) {
         FLPVNewcomerBonus.State var5 = state();
         String var6 = var0.getUUID().toString();
         boolean var7 = var5.grants.removeIf(var2 -> var1 > var2.until);

         for (FLPVNewcomerBonus.Grant var9 : var5.grants) {
            if (!var9.given.contains(var6) && var9.amount > 0L) {
               if (!credit(var0, var9.amount, "Бонус" + (var9.reason.isEmpty() ? "" : ": " + var9.reason))) {
                  break;
               }

               var9.given.add(var6);
               var3.add(var9);
               var7 = true;
            }
         }

         if (var7) {
            save();
         }
      }

      long var12 = 0L;

      for (FLPVNewcomerBonus.Grant var14 : var3) {
         var12 += var14.amount;
         announce(
            var0,
            "§6§lВыдан бонус: +" + var14.amount + " $" + (var14.reason.isEmpty() ? "" : " §7(" + var14.reason + ")"),
            "§6Выдан бонус! +" + var14.amount + " $",
            "§f" + (var14.reason.isEmpty() ? "от командования сервера" : var14.reason),
            "Бонус всем",
            var14.amount
         );
      }

      return var12;
   }

   public static synchronized boolean hasGrant(UUID var0, int var1) {
      for (FLPVNewcomerBonus.Grant var3 : state().grants) {
         if (var3.id == var1) {
            return var3.given.contains(var0.toString());
         }
      }

      return false;
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END && ++tickCounter % 20 == 0) {
         MinecraftServer var1 = var0.getServer();
         if (!(var1 instanceof GameTestServer) || testAuto) {
            try {
               for (ServerPlayer var3 : var1.getPlayerList().getPlayers()) {
                  if (!FLPVAuthStorage.isAuthenticated(var3.getUUID())) {
                     SEEN.remove(var3.getUUID());
                  } else {
                     int var4 = SEEN.merge(var3.getUUID(), 1, Integer::sum);
                     if (var4 >= 4) {
                        boolean var5;
                        boolean var6;
                        synchronized (FLPVNewcomerBonus.class) {
                           var5 = state().enabled && state().amount > 0L && !received(var3.getUUID());
                           var6 = !state().grants.isEmpty();
                        }

                        if (var5) {
                           playTick(var3);
                        } else {
                           hideBar(var3);
                        }

                        if (var6) {
                           giveGrants(var3, System.currentTimeMillis());
                        }
                     }
                  }
               }
            } catch (Throwable var10) {
               FLPV.LOGGER.warn("Newcomer bonus tick failed: {}", var10.toString());
            }
         }
      }
   }

   private static void playTick(ServerPlayer var0) {
      if (!FLPVTeams.teamOf(var0).isPlayable()) {
         hideBar(var0);
      } else {
         int var1;
         synchronized (FLPVNewcomerBonus.class) {
            var1 = state().played.merge(var0.getUUID().toString(), 1, Integer::sum);
            if (var1 % 60 == 0) {
               dirty = true;
            }
         }

         if (var1 >= 900) {
            if (tryGive(var0) > 0L) {
               hideBar(var0);
            }
         } else {
            Integer var7 = SHOWN.get(var0.getUUID());
            if (var7 == null || var1 - var7 >= 5) {
               SHOWN.put(var0.getUUID(), var1);
               FLPVApps.send(var0, "nbonus", 1, var1x -> {
                  var1x.writeInt(var1);
                  var1x.writeInt(900);
               });
            }

            if (dirty) {
               dirty = false;
               synchronized (FLPVNewcomerBonus.class) {
                  save();
               }
            }
         }
      }
   }

   private static void hideBar(ServerPlayer var0) {
      if (SHOWN.get(var0.getUUID()) == null || SHOWN.get(var0.getUUID()) >= 0) {
         SHOWN.put(var0.getUUID(), -1);
         FLPVApps.send(var0, "nbonus", 2);
      }
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent var0) {
      SEEN.remove(var0.getEntity().getUUID());
      SHOWN.remove(var0.getEntity().getUUID());
      synchronized (FLPVNewcomerBonus.class) {
         if (dirty) {
            dirty = false;
            save();
         }
      }
   }

   private static int status(CommandSourceStack var0) {
      int var1;
      synchronized (FLPVNewcomerBonus.class) {
         var1 = state().given.size();
      }

      var0.sendSuccess(
         () -> Component.literal(
            "§e[Бонус новобранца] §f" + amount() + " $, сезон " + season() + ", получили: " + var1 + ". Файл: config/flpv/newcomer_bonus.json"
         ),
         false
      );
      return 1;
   }

   private static int giveAll(CommandSourceStack var0, long var1, String var3) {
      long var4 = System.currentTimeMillis();
      int var6 = grant(var1, var3, var4);
      int var7 = 0;
      int var8 = 0;

      for (ServerPlayer var10 : var0.getServer().getPlayerList().getPlayers()) {
         var7++;
         if (FLPVAuthStorage.isAuthenticated(var10.getUUID()) && giveGrants(var10, var4) > 0L) {
            var8++;
         }
      }

      int var11 = var7;
      int var12 = var8;
      var0.sendSuccess(
         () -> Component.literal(
            "§a[Бонус] №"
               + var6
               + ": +"
               + var1
               + " $ всем. Выдано сейчас: "
               + var12
               + " из "
               + var11
               + " онлайн; остальные получат при входе в течение 3 суток (нужна сторона)."
         ),
         true
      );
      FLPVActionLog.log(
         FLPVLogTypes.Type.BONUS_ALL,
         var0.getTextName(),
         "все",
         "Бонус всем №"
            + var6
            + ": по "
            + var1
            + " $ каждому игроку"
            + (var3 != null && !var3.isBlank() ? " (" + var3.trim() + ")" : "")
            + ". Деньги каждого игрока записаны его строкой.",
         0L,
         ""
      );
      return 1;
   }

   private static int listGrants(CommandSourceStack var0) {
      StringBuilder var1 = new StringBuilder("§e[Бонус] Действующие бонусы всем:");
      long var2 = System.currentTimeMillis();
      synchronized (FLPVNewcomerBonus.class) {
         if (state().grants.isEmpty()) {
            var1.append(" §7нет");
         }

         for (FLPVNewcomerBonus.Grant var6 : state().grants) {
            var1.append("\n§f№")
               .append(var6.id)
               .append(": +")
               .append(var6.amount)
               .append(" $, получили ")
               .append(var6.given.size())
               .append(", ещё ")
               .append(Math.max(0L, (var6.until - var2) / 3600000L))
               .append(" ч")
               .append(var6.reason.isEmpty() ? "" : " §7(" + var6.reason + ")");
         }
      }

      String var9 = var1.toString();
      var0.sendSuccess(() -> Component.literal(var9), false);
      return 1;
   }

   public static synchronized boolean cancelGrant(int var0) {
      boolean var1 = state().grants.removeIf(var1x -> var1x.id == var0);
      if (var1) {
         save();
      }

      return var1;
   }

   public static void attach(LiteralArgumentBuilder<CommandSourceStack> var0) {
      var0.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("bonus")
                        .requires(var0x -> var0x.hasPermission(3)))
                     .executes(var0x -> listGrants((CommandSourceStack)var0x.getSource())))
                  .then(Commands.literal("list").executes(var0x -> listGrants((CommandSourceStack)var0x.getSource()))))
               .then(
                  Commands.literal("cancel")
                     .then(
                        Commands.argument("id", IntegerArgumentType.integer(1))
                           .executes(
                              var0x -> {
                                 int var1 = IntegerArgumentType.getInteger(var0x, "id");
                                 if (!cancelGrant(var1)) {
                                    ((CommandSourceStack)var0x.getSource()).sendFailure(Component.literal("§c[Бонус] Нет бонуса №" + var1));
                                    return 0;
                                 } else {
                                    ((CommandSourceStack)var0x.getSource())
                                       .sendSuccess(() -> Component.literal("§a[Бонус] №" + var1 + " остановлен: кто не получил, уже не получит."), true);
                                    return 1;
                                 }
                              }
                           )
                     )
               ))
            .then(
               ((RequiredArgumentBuilder)Commands.argument("amount", IntegerArgumentType.integer(1, 1000000))
                     .executes(var0x -> giveAll((CommandSourceStack)var0x.getSource(), IntegerArgumentType.getInteger(var0x, "amount"), "")))
                  .then(
                     Commands.argument("reason", StringArgumentType.greedyString())
                        .executes(
                           var0x -> giveAll(
                              (CommandSourceStack)var0x.getSource(),
                              IntegerArgumentType.getInteger(var0x, "amount"),
                              StringArgumentType.getString(var0x, "reason")
                           )
                        )
                  )
            )
      );
      var0.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("newbonus").requires(var0x -> var0x.hasPermission(3)))
                  .executes(var0x -> status((CommandSourceStack)var0x.getSource())))
               .then(Commands.literal("status").executes(var0x -> status((CommandSourceStack)var0x.getSource()))))
            .then(
               Commands.literal("newseason")
                  .executes(
                     var0x -> {
                        newSeason();
                        ((CommandSourceStack)var0x.getSource())
                           .sendSuccess(
                              () -> Component.literal("§a[Бонус новобранца] Новый сезон " + season() + ": каждый получит бонус ещё раз при входе."), true
                           );
                        return 1;
                     }
                  )
            )
      );
   }

   private static final class Grant {
      int id;
      long amount;
      String reason = "";
      long created;
      long until;
      Set<String> given = new HashSet<>();
   }

   private static final class State {
      boolean enabled = true;
      long amount = 200L;
      int materials = 100;
      int season = 1;
      Map<String, Integer> given = new HashMap<>();
      Map<String, Integer> played = new HashMap<>();
      List<FLPVNewcomerBonus.Grant> grants = new ArrayList<>();
      int nextGrant = 1;
   }
}
