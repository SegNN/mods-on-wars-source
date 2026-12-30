package com.flpv.server;

import com.flpv.apps.FLPVApps;
import com.flpv.apps.FLPVJson;
import com.flpv.data.FLPVRanks;
import com.flpv.data.FLPVTeam;
import com.flpv.faction.FLPVRoster;
import com.flpv.knock.FLPVKnockState;
import com.flpv.kpz.FLPVKpz;
import com.flpv.org.FLPVOrgs;
import com.flpv.org.FLPVPmcFaction;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.server.admin.FLPVVanish;
import com.flpv.server.network.ServerNetworkHelper;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVSideBalance {
   public static final String APP = "side";
   public static final int S_COUNTS = 1;
   public static final int S_PANEL = 2;
   public static final int C_ASK = 1;
   public static final int C_CONFIRM = 2;
   public static final int REWARD = 250;
   public static final long CONFIRM_MS = 120000L;
   public static final int CLOSE_DIFF = 25;
   public static final int OPEN_DIFF = 24;
   private static FLPVSideBalance.FileState state;
   private static final Map<UUID, Long> PENDING = new ConcurrentHashMap<>();
   private static int ticks;

   private FLPVSideBalance() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("side_switch.json");
   }

   private static synchronized FLPVSideBalance.FileState state() {
      if (state == null) {
         FLPVSideBalance.FileState var0 = FLPVJson.read(file(), FLPVSideBalance.FileState.class);
         if (var0 == null) {
            var0 = new FLPVSideBalance.FileState();
         }

         if (var0.switched == null) {
            var0.switched = new HashSet<>();
         }

         if (var0.closedSides == null) {
            var0.closedSides = new HashSet<>();
         }

         if (var0.balanceRev < 1) {
            var0.closedSides.clear();
            if (var0.manualUntil != null) {
               var0.manualUntil.remove(FLPVTeam.RED.name());
            }

            var0.balanceRev = 1;
            FLPVJson.write(file(), var0, true);
         }

         if (var0.manualUntil == null) {
            var0.manualUntil = new HashMap<>();
         }

         state = var0;
      }

      return state;
   }

   public static synchronized boolean switchedBefore(UUID var0) {
      return state().switched.contains(var0.toString());
   }

   public static synchronized void resetForTests() {
      state = new FLPVSideBalance.FileState();
      PENDING.clear();
   }

   private static FLPVTeam other(FLPVTeam var0) {
      return var0 == FLPVTeam.RED ? FLPVTeam.BLUE : FLPVTeam.RED;
   }

   public static synchronized boolean closed(FLPVTeam var0) {
      if (var0 != null && var0.isPlayable()) {
         boolean var1 = closedBy(var0, FLPVRoster.count(var0) - FLPVRoster.count(other(var0)));
         return manualUntil(var0) > 0L || var1;
      } else {
         return false;
      }
   }

   public static synchronized long manualUntil(FLPVTeam var0) {
      Long var1 = state().manualUntil.get(var0.name());
      if (var1 == null) {
         return 0L;
      } else if (var1 <= System.currentTimeMillis()) {
         state().manualUntil.remove(var0.name());
         FLPVJson.write(file(), state(), true);
         return 0L;
      } else {
         return var1;
      }
   }

   public static synchronized void setManual(FLPVTeam var0, double var1) {
      if (var1 > 0.0) {
         state().manualUntil.put(var0.name(), System.currentTimeMillis() + Math.round(var1 * 3600000.0));
      } else {
         state().manualUntil.remove(var0.name());
      }

      FLPVJson.write(file(), state(), true);
   }

   private static String mskTime(long var0) {
      return DateTimeFormatter.ofPattern("dd.MM HH:mm").format(Instant.ofEpochMilli(var0).atZone(ZoneId.of("Europe/Moscow")));
   }

   public static void attach(LiteralArgumentBuilder<CommandSourceStack> var0) {
      var0.then(
         ((LiteralArgumentBuilder)Commands.literal("sideclose").requires(var0x -> var0x.hasPermission(2)))
            .then(
               Commands.argument("side", StringArgumentType.word())
                  .then(
                     Commands.argument("hours", DoubleArgumentType.doubleArg(0.01, 720.0))
                        .executes(
                           var0x -> manualCommand(
                              (CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "side"), DoubleArgumentType.getDouble(var0x, "hours")
                           )
                        )
                  )
            )
      );
      var0.then(
         ((LiteralArgumentBuilder)Commands.literal("sideopen").requires(var0x -> var0x.hasPermission(2)))
            .then(
               Commands.argument("side", StringArgumentType.word())
                  .executes(var0x -> manualCommand((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "side"), 0.0))
            )
      );
   }

   private static int manualCommand(CommandSourceStack var0, String var1, double var2) {
      String var4 = var1.toLowerCase(Locale.ROOT);
      FLPVTeam var5 = !var4.equals("red") && !var4.equals("rf") && !var4.equals("ru")
         ? (!var4.equals("blue") && !var4.equals("nato") ? null : FLPVTeam.BLUE)
         : FLPVTeam.RED;
      if (var5 == null) {
         var0.sendFailure(Component.literal("§cСторона: red (РФ) или blue (НАТО)."));
         return 0;
      } else {
         setManual(var5, var2);
         String var6 = var2 > 0.0
            ? "Набор в «" + var5.label() + "» закрыт до " + mskTime(manualUntil(var5)) + " МСК."
            : "Набор в «" + var5.label() + "» открыт (ручное закрытие снято; правило перевеса работает как раньше).";
         var0.sendSuccess(() -> Component.literal("§a[Стороны] §f" + var6), true);
         FLPVActionLog.log(var0.getTextName(), "Стороны", var2 > 0.0 ? "закрыт набор" : "открыт набор", var5.label() + (var2 > 0.0 ? " на " + var2 + " ч" : ""));
         MinecraftServer var7 = var0.getServer();
         if (var7 != null) {
            for (ServerPlayer var9 : var7.getPlayerList().getPlayers()) {
               if (!FLPVTeams.teamOf(var9).isPlayable()) {
                  sendCounts(var9);
               }
            }
         }

         return 1;
      }
   }

   public static synchronized boolean closedBy(FLPVTeam var0, int var1) {
      boolean var2 = state().closedSides.contains(var0.name());
      boolean var3 = var1 >= 25 || var2 && var1 > 24;
      if (var3 != var2) {
         if (var3) {
            state().closedSides.add(var0.name());
         } else {
            state().closedSides.remove(var0.name());
         }

         FLPVJson.write(file(), state(), true);
      }

      return var3;
   }

   public static String closedText(FLPVTeam var0) {
      long var1 = manualUntil(var0);
      if (var1 > 0L) {
         return "Набор в «" + var0.label() + "» закрыт до " + mskTime(var1) + " МСК. Выберите другую сторону.";
      } else {
         int var3 = FLPVRoster.count(var0);
         int var4 = FLPVRoster.count(other(var0));
         return "Набор в «"
            + var0.label()
            + "» закрыт: там на "
            + Math.max(0, var3 - var4)
            + " бойцов больше ("
            + var3
            + " против "
            + var4
            + "). Откроется, когда разница станет меньше 25. Выберите другую сторону.";
      }
   }

   public static int online(MinecraftServer var0, FLPVTeam var1) {
      int var2 = 0;
      if (var0 == null) {
         return 0;
      } else {
         for (ServerPlayer var4 : var0.getPlayerList().getPlayers()) {
            if (FLPVTeams.scoreSide(var4) == var1 && !FLPVVanish.isVanished(var4.getUUID())) {
               var2++;
            }
         }

         return var2;
      }
   }

   public static void sendCounts(ServerPlayer var0) {
      MinecraftServer var1 = var0.server;
      int var2 = FLPVRoster.count(FLPVTeam.RED);
      int var3 = FLPVRoster.count(FLPVTeam.BLUE);
      int var4 = online(var1, FLPVTeam.RED);
      int var5 = online(var1, FLPVTeam.BLUE);
      FLPVApps.send(var0, "side", 1, var4x -> {
         var4x.writeVarInt(var5);
         var4x.writeVarInt(var3);
         var4x.writeBoolean(closed(FLPVTeam.BLUE));
         var4x.writeVarInt(var4);
         var4x.writeVarInt(var2);
         var4x.writeBoolean(closed(FLPVTeam.RED));
      });
   }

   public static void handle(ServerPlayer var0, int var1, FriendlyByteBuf var2) {
      if (var1 == 1) {
         sendCounts(var0);
      } else if (var1 == 2) {
         String var3 = confirm(var0);
         if (var3 != null && var3.startsWith("Панель устарела")) {
            var0.sendSystemMessage(Component.literal("§c[Смена стороны] " + var3));
         }
      }
   }

   public static String refusal(ServerPlayer var0) {
      FLPVTeam var1 = FLPVTeams.teamOf(var0);
      UUID var2 = var0.getUUID();
      if (!var1.isPlayable()) {
         return "Сначала выберите сторону у вербовщика.";
      } else if (FLPVPmcFaction.isMember(var2)) {
         return "Боец ЧВК не выбирает сторону: у ЧВК её нет. Чтобы уйти в НАТО или РФ, сначала выйдите из ЧВК.";
      } else if (switchedBefore(var2)) {
         return "Вы уже меняли сторону: второй раз сменить нельзя.";
      } else {
         FLPVTeam var3 = other(var1);
         int var4 = FLPVRoster.count(var1);
         int var5 = FLPVRoster.count(var3);
         if (var4 <= var5) {
            return "Сменить сторону можно, только если в вашей стороне бойцов больше. Сейчас: "
               + var1.label()
               + " "
               + var4
               + ", "
               + var3.label()
               + " "
               + var5
               + ".";
         } else if (FLPVCommandRoles.isGeneral(var2, var1) || FLPVCommandRoles.isDeputy(var2, var1) || FLPVTeamLeaderManager.isTeamLeader(var2)) {
            return "Генерал, заместитель и лидер стороны не могут сменить сторону: сначала сдайте пост.";
         } else if (FLPVUnits.isCommander(var2)) {
            return "Командир подразделения не может сменить сторону: сначала сдайте командование.";
         } else {
            FLPVOrgs.Org var6 = FLPVOrgs.of(var2);
            if (var6 != null && "sso".equals(var6.type) && var2.toString().equals(var6.leader)) {
               return "Командир ССО не может сменить сторону: сначала передайте командование ССО.";
            } else if (FLPVKpz.isCuffed(var2) || FLPVKpz.isJailed(var2)) {
               return "В наручниках или в КПЗ сменить сторону нельзя.";
            } else if (FLPVKnockState.isKnocked(var2) || !var0.isAlive() || var0.isSpectator()) {
               return "Сменить сторону можно только живым и на ногах.";
            } else {
               return FLPVOnboarding.isPending(var2) ? "Сначала закончите оформление у вербовщика." : null;
            }
         }
      }
   }

   public static int rewardFor(UUID var0) {
      return FLPVLevels.getRankLevel(var0) > 0 ? 250 : 0;
   }

   public static int rankAfter(UUID var0) {
      int var1 = FLPVLevels.getRankLevel(var0);
      return var1 > 0 && var1 != FLPVRanks.Rank.FIRST_SERGEANT.level() ? Math.min(FLPVRanks.Rank.COLONEL.level(), var1 + 1) : Math.max(0, var1);
   }

   public static void ask(ServerPlayer var0) {
      String var1 = refusal(var0);
      if (var1 != null) {
         var0.sendSystemMessage(Component.literal("§c[Смена стороны] " + var1));
      } else {
         PENDING.put(var0.getUUID(), System.currentTimeMillis());
         FLPVTeam var2 = other(FLPVTeams.teamOf(var0));
         int var3 = FLPVLevels.getRankLevel(var0.getUUID());
         int var4 = rankAfter(var0.getUUID());
         FLPVApps.send(var0, "side", 2, var4x -> {
            var4x.writeUtf(var2.label(), 40);
            var4x.writeBoolean(var2 == FLPVTeam.BLUE);
            var4x.writeVarInt(rewardFor(var0.getUUID()));
            var4x.writeUtf(FLPVRanks.Rank.byLevel(var3).getDisplayName(), 40);
            var4x.writeUtf(FLPVRanks.Rank.byLevel(var4).getDisplayName(), 40);
         });
      }
   }

   public static String confirm(ServerPlayer var0) {
      Long var1 = PENDING.remove(var0.getUUID());
      if (var1 != null && System.currentTimeMillis() - var1 <= 120000L) {
         String var2 = refusal(var0);
         if (var2 != null) {
            var0.sendSystemMessage(Component.literal("§c[Смена стороны] " + var2));
            return var2;
         } else {
            FLPVTeam var3 = FLPVTeams.teamOf(var0);
            FLPVTeam var4 = other(var3);
            synchronized (FLPVSideBalance.class) {
               state().switched.add(var0.getUUID().toString());
               FLPVJson.write(file(), state(), true);
            }

            FLPVSquads.disconnect(var0);
            FLPVServerEvents.changeTeam(var0, var4);
            int var13 = FLPVLevels.getRankLevel(var0.getUUID());
            int var6 = rankAfter(var0.getUUID());
            int var7 = rewardFor(var0.getUUID());
            if (var6 != var13) {
               FLPVLevels.setRankLevel(var0.getUUID(), var6);
            }

            boolean var8 = var7 > 0 && FLPVRecruitPath.credit(var0, var7, "Добровольный переход в «" + var4.label() + "»");
            FLPVSpawns.SpawnPos var9 = FLPVSpawns.getBaseSpawn(var4.name());
            if (var9 != null) {
               var0.teleportTo(var0.serverLevel(), var9.x(), var9.y() + 1.0, var9.z(), var0.getYRot(), var0.getXRot());
            }

            ServerNetworkHelper.sendTeamsToAll(var0.server);
            ServerNetworkHelper.sendSquadsToAll(var0.server);
            var0.sendSystemMessage(
               Component.literal(
                  "§a[Смена стороны] §fВы теперь в стороне §e"
                     + var4.label()
                     + "§f."
                     + (var8 ? " §a+" + var7 + " $" : "")
                     + (
                        var6 != var13
                           ? " §7Звание: " + FLPVRanks.Rank.byLevel(var13).getDisplayName() + " → " + FLPVRanks.Rank.byLevel(var6).getDisplayName() + "."
                           : ""
                     )
               )
            );

            for (ServerPlayer var11 : var0.server.getPlayerList().getPlayers()) {
               if (var11 != var0) {
                  var11.sendSystemMessage(
                     Component.literal("§e[Сторона] §f" + var0.getGameProfile().getName() + " добровольно перешёл: " + var3.label() + " → " + var4.label() + ".")
                  );
               }
            }

            FLPVActionLog.log(var0.getGameProfile().getName(), "Смена стороны", var3.label() + " → " + var4.label(), var8 ? "+" + var7 + " $" : "");
            return null;
         }
      } else {
         return "Панель устарела: наберите /changeteam ещё раз.";
      }
   }

   @SubscribeEvent
   public static void onTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END && ++ticks % 200 == 0) {
         MinecraftServer var1 = var0.getServer();
         if (var1 != null) {
            closed(FLPVTeam.RED);
            closed(FLPVTeam.BLUE);

            for (ServerPlayer var3 : var1.getPlayerList().getPlayers()) {
               if (!FLPVTeams.teamOf(var3).isPlayable()) {
                  sendCounts(var3);
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onLogin(PlayerLoggedInEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         sendCounts(var1);
      }
   }

   @SubscribeEvent
   public static void onCommands(RegisterCommandsEvent var0) {
      var0.getDispatcher().register((LiteralArgumentBuilder)Commands.literal("changeteam").executes(var0x -> {
         ask(((CommandSourceStack)var0x.getSource()).getPlayerOrException());
         return 1;
      }));
   }

   private static final class FileState {
      Set<String> switched = new HashSet<>();
      Set<String> closedSides = new HashSet<>();
      int balanceRev;
      Map<String, Long> manualUntil = new HashMap<>();
   }
}
