package com.flpv.apps;

import com.flpv.FLPV;
import com.flpv.data.FLPVRanks;
import com.flpv.data.FLPVTeam;
import com.flpv.economy.FLPVMaterials;
import com.flpv.economy.FLPVTreasury;
import com.flpv.economy.FLPVTreasuryLog;
import com.flpv.economy.FLPVUnitTreasury;
import com.flpv.faction.FLPVFactionApp;
import com.flpv.goals.FLPVSideGoals;
import com.flpv.kpz.FLPVKpz;
import com.flpv.leaderboard.FLPVGifts;
import com.flpv.org.FLPVOrgs;
import com.flpv.org.FLPVPmcFaction;
import com.flpv.server.FLPVAuthStorage;
import com.flpv.server.FLPVBackendClient;
import com.flpv.server.FLPVCommandRoles;
import com.flpv.server.FLPVTeamLeaderManager;
import com.flpv.server.FLPVTeams;
import com.flpv.server.FLPVUnits;
import com.flpv.server.FLPVUserDataManager;
import com.flpv.server.FLPVWalletOutbox;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.server.admin.FLPVLogTypes;
import com.flpv.supplier.FLPVSupplier;
import com.fpsvo.campaign.SvoCampaign;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.server.ServerLifecycleHooks;

public final class FLPVBank {
   public static final String APP = "bank";
   static final int OP_REFRESH = 1;
   static final int OP_TRANSFER = 2;
   static final int OP_EXCHANGE = 3;
   static final int OP_DEPOSIT = 4;
   static final int OP_DEPOSIT_MAT = 5;
   static final int OP_LOG = 6;
   static final int OP_UNIT_TRANSFER = 7;
   static final int OP_WITHDRAW = 8;
   public static final int S_STATE = 1;
   public static final int S_RESULT = 2;
   public static final int S_ACCESS = 3;
   public static final int S_LOG = 4;
   private static FLPVBank.Withdrawn withdrawn;
   private static FLPVBank.Config config;
   private static final Map<String, List<FLPVBank.Tx>> LOG = new HashMap<>();
   private static boolean logLoaded;
   private static boolean dirty;
   private static final Map<String, Integer> SEEN = new ConcurrentHashMap<>();
   private static final Map<String, Object[]> NOTES = new ConcurrentHashMap<>();
   private static final Map<UUID, Long> LAST_TRANSFER = new ConcurrentHashMap<>();
   public static final int LOG_LINES = 150;
   private static final Map<String, List<FLPVBank.Credit>> PENDING = new HashMap<>();
   private static boolean pendingLoaded;
   private static boolean pendingDirty;
   public static final int PMC_TARGET = 100;

   private static Path withdrawnFile() {
      return FLPVJson.dir().resolve("treasury_withdraw.json");
   }

   private static String purse(FLPVTeam var0, FLPVRanks.Subdivision var1) {
      return var1 == FLPVRanks.Subdivision.NONE ? var0.configName() : var0.configName() + ":" + var1.getId();
   }

   private static synchronized long[] takenToday(String var0) {
      if (withdrawn == null) {
         withdrawn = FLPVJson.read(withdrawnFile(), FLPVBank.Withdrawn.class);
         if (withdrawn == null || withdrawn.sides == null) {
            withdrawn = new FLPVBank.Withdrawn();
         }
      }

      long var1 = LocalDate.now(ZoneId.of("Europe/Moscow")).toEpochDay();
      long[] var3 = withdrawn.sides.get(var0);
      if (var3 == null || var3.length < 2 || var3[0] != var1) {
         withdrawn.sides.put(var0, var3 = new long[]{var1, 0L, 0L, 0L, 0L});
      } else if (var3.length < 5) {
         withdrawn.sides.put(var0, var3 = Arrays.copyOf(var3, 5));
      }

      return var3;
   }

   private static synchronized void taken(String var0, int var1, long var2) {
      long[] var4 = takenToday(var0);
      var4[var1] = Math.max(0L, var4[var1] + var2);
      FLPVJson.write(withdrawnFile(), withdrawn, true);
   }

   private static int left(int var0, String var1, int var2) {
      return var0 == 0 ? Integer.MAX_VALUE : (int)Math.max(0L, var0 - takenToday(var1)[var2]);
   }

   public static FLPVRanks.Subdivision purseOf(ServerPlayer var0) {
      FLPVTeam var1 = FLPVTeams.teamOf(var0);
      if (var1.isPlayable() && !FLPVPmcFaction.isMember(var0.getUUID())) {
         if (!var0.hasPermissions(2) && !FLPVCommandRoles.isGeneral(var0.getUUID(), var1)) {
            FLPVRanks.Subdivision var2 = FLPVUnits.commandedUnit(var0.getUUID(), var1);
            return var2 == FLPVRanks.Subdivision.NONE ? null : var2;
         } else {
            return FLPVRanks.Subdivision.NONE;
         }
      } else {
         return null;
      }
   }

   public static boolean mayWithdraw(ServerPlayer var0) {
      return purseOf(var0) != null;
   }

   private static int dollarsPerDay(ServerPlayer var0, FLPVRanks.Subdivision var1) {
      if (var1 != null && var1 != FLPVRanks.Subdivision.NONE) {
         return config().commanderWithdrawPerDay;
      } else {
         return noLimit(var0) ? 0 : config().generalWithdrawPerDay;
      }
   }

   private static boolean noLimit(ServerPlayer var0) {
      FLPVTeam var1 = FLPVTeams.teamOf(var0);
      return var0.hasPermissions(2) || FLPVCommandRoles.isGeneral(var0.getUUID(), var1) && !FLPVCommandRoles.isDeputy(var0.getUUID(), var1);
   }

   private static int trophiesPerDay(ServerPlayer var0, FLPVRanks.Subdivision var1) {
      if (var1 != null && var1 != FLPVRanks.Subdivision.NONE) {
         return config().commanderTrophiesPerDay;
      } else {
         return noLimit(var0) ? 0 : config().generalTrophiesPerDay;
      }
   }

   public static int withdrawLeft(ServerPlayer var0) {
      FLPVRanks.Subdivision var1 = purseOf(var0);
      return var1 == null ? 0 : left(dollarsPerDay(var0, var1), purse(FLPVTeams.teamOf(var0), var1), 1);
   }

   public static int withdrawTrophiesLeft(ServerPlayer var0) {
      FLPVRanks.Subdivision var1 = purseOf(var0);
      return var1 == null ? 0 : left(trophiesPerDay(var0, var1), purse(FLPVTeams.teamOf(var0), var1), 2);
   }

   public static int orderTrophiesLeft(FLPVTeam var0, FLPVRanks.Subdivision var1) {
      return left(config().commanderOrderTrophiesPerDay, purse(var0, var1), 3);
   }

   public static void orderTrophies(FLPVTeam var0, FLPVRanks.Subdivision var1, int var2) {
      if (var2 != 0) {
         taken(purse(var0, var1), 3, var2);
      }
   }

   public static int armourLeft(FLPVTeam var0, FLPVRanks.Subdivision var1) {
      return var1 == FLPVRanks.Subdivision.NONE ? Integer.MAX_VALUE : left(config().commanderArmourPerDay, purse(var0, var1), 4);
   }

   public static void armour(FLPVTeam var0, FLPVRanks.Subdivision var1, long var2) {
      if (var1 != FLPVRanks.Subdivision.NONE && var2 > 0L) {
         taken(purse(var0, var1), 4, var2);
      }
   }

   public static int orgTrophiesLeft(String var0) {
      return left(config().orgTrophiesPerDay, "org:" + var0, 2);
   }

   public static void orgTrophies(String var0, int var1) {
      if (var1 > 0) {
         taken("org:" + var0, 2, var1);
      }
   }

   public static synchronized void testResetTaken() {
      withdrawn = new FLPVBank.Withdrawn();
   }

   public static String withdraw(ServerPlayer var0, long var1, int var3) {
      UUID var4 = var0.getUUID();
      if (!FLPVKpz.isCuffed(var4) && !FLPVKpz.isJailed(var4)) {
         FLPVRanks.Subdivision var5 = purseOf(var0);
         if (var5 == null) {
            return "Снимать из казны могут генерал, его заместители и командиры подразделений";
         } else if (var1 >= 0L && var3 >= 0 && (var1 != 0L || var3 != 0)) {
            FLPVTeam var6 = FLPVTeams.teamOf(var0);
            boolean var7 = var5 == FLPVRanks.Subdivision.NONE;
            int var8 = withdrawLeft(var0);
            int var9 = withdrawTrophiesLeft(var0);
            if (var1 > var8) {
               return var8 == 0
                  ? "Деньги на сегодня уже сняты, лимит " + Math.max(0, dollarsPerDay(var0, var5)) + " $ в сутки"
                  : "Сегодня можно снять ещё " + var8 + " $";
            } else if (var3 > var9) {
               return var9 == 0
                  ? "Трофеи на сегодня уже сняты, лимит " + Math.max(0, trophiesPerDay(var0, var5)) + " в сутки"
                  : "Сегодня можно снять ещё " + var9 + " троф.";
            } else {
               long var10 = System.currentTimeMillis();
               Long var12 = LAST_TRANSFER.get(var4);
               if (var12 != null && var10 - var12 < config().transferCooldownMs) {
                  return "Не так быстро, подождите секунду";
               } else {
                  LAST_TRANSFER.put(var4, var10);
                  String var13 = var0.getGameProfile().getName();
                  if (FLPVUserDataManager.isProfileSyncPending(var13)) {
                     return "Профиль ещё загружается, подождите несколько секунд";
                  } else {
                     synchronized (FLPVBank.class) {
                        FLPVUserDataManager.UserData var15 = FLPVUserDataManager.getUserData(var4, var13);
                        if (var15 == null) {
                           return "Ошибка профиля, попробуйте позже";
                        }

                        if (var15.dollars + var1 > 2147483647L) {
                           return "На счёте нет места для такой суммы";
                        }

                        long var16 = var7 ? FLPVTreasury.dollars(var6) : FLPVUnitTreasury.dollars(var6, var5);
                        if (var16 < var1) {
                           return "В казне " + (var7 ? "фракции" : "подразделения " + var5.getTag()) + " только " + var16 + " $";
                        }

                        if (FLPVMaterials.faction(var6) < var3) {
                           return "В фонде стороны только " + FLPVMaterials.faction(var6) + " троф.";
                        }

                        int var18 = 10000 - FLPVMaterials.get(var0);
                        if (var3 > var18) {
                           return "Трофеев при себе не больше 10000: поместится ещё " + Math.max(0, var18);
                        }

                        if (var1 > 0L && (var7 ? FLPVTreasury.takeDollars(var6, var1) : FLPVUnitTreasury.take(var6, var5, var1, 0))) {
                           var15.dollars += (int)var1;
                           markSeen(var13, var15.dollars);
                           FLPVUserDataManager.saveUserData(var4, var15);
                           record(var13, (int)var1, var7 ? "Снято из казны фракции" : "Снято из казны " + var5.getTag());
                           if (var8 != Integer.MAX_VALUE) {
                              taken(purse(var6, var5), 1, var1);
                           }

                           FLPVTreasuryLog.record(var6, var5.getId(), FLPVTreasuryLog.Kind.SPEND, var13, -var1, 0, "снял на руки");
                        }

                        if (var3 > 0 && FLPVMaterials.takeFaction(var6, var3)) {
                           int var19 = FLPVMaterials.add(var0, var3);
                           if (var19 < var3) {
                              FLPVMaterials.addFaction(var6, var3 - var19);
                           }

                           if (var9 != Integer.MAX_VALUE) {
                              taken(purse(var6, var5), 2, var19);
                           }

                           FLPVTreasuryLog.record(
                              var6, 0, FLPVTreasuryLog.Kind.SPEND, var13, 0L, -var19, var7 ? "снял на руки" : "снял на руки, командир " + var5.getTag()
                           );
                        }

                        FLPVSideGoals.onSideTaken(var6, var7 ? var1 : 0L, var3);
                     }

                     FLPVUserDataManager.triggerSync(var0);

                     try {
                        FLPVBackendClient.syncUserDataAsync(var13, FLPVUserDataManager.getUserData(var4, var13));
                     } catch (Throwable var21) {
                        FLPV.LOGGER.warn("Bank: backend sync failed: {}", var21.toString());
                     }

                     FLPVTreasury.syncTeam(var0.server, var6);
                     FLPVMaterials.sync(var0);
                     FLPVActionLog.log(
                        var13, "Казна " + (var7 ? "" : var5.getTag() + ", ") + var6.label(), "снял из казны на руки", var1 + " $, " + var3 + " троф."
                     );
                     return null;
                  }
               }
            }
         } else {
            return "Введите сумму или трофеи";
         }
      } else {
         return "Задержанный (в наручниках или в КПЗ) не распоряжается деньгами";
      }
   }

   private FLPVBank() {
   }

   public static void testResetCooldown() {
      LAST_TRANSFER.clear();
   }

   public static synchronized FLPVBank.Config config() {
      if (config == null) {
         Path var0 = FLPVJson.dir().resolve("bank.json");
         config = FLPVJson.read(var0, FLPVBank.Config.class);
         if (config == null) {
            config = new FLPVBank.Config();
            FLPVJson.write(var0, config, true);
         }

         if (config.dollarsPerCoin < 1) {
            config.dollarsPerCoin = 15;
         }

         if (config.version < 2) {
            config.version = 2;
            config.dollarsPerCoin = 15;
            FLPVJson.write(var0, config, true);
         }

         if (config.version < 3) {
            config.version = 3;
            FLPVJson.write(var0, config, true);
         }

         if (config.version < 4) {
            config.version = 4;
            FLPVJson.write(var0, config, true);
         }

         if (config.version < 5) {
            config.version = 5;
            FLPVJson.write(var0, config, true);
         }

         if (config.keepTransactions < 5) {
            config.keepTransactions = 40;
         }
      }

      return config;
   }

   public static int rate() {
      return config().dollarsPerCoin;
   }

   private static synchronized void ensureLog() {
      if (!logLoaded) {
         logLoaded = true;
         FLPVBank.FileState var0 = FLPVJson.read(FLPVJson.dir().resolve("bank_log.json"), FLPVBank.FileState.class);
         if (var0 != null && var0.log != null) {
            LOG.putAll(var0.log);
         }
      }
   }

   public static synchronized void flush() {
      flushPending();
      if (logLoaded && dirty) {
         FLPVBank.FileState var0 = new FLPVBank.FileState();
         var0.log = new HashMap<>(LOG);
         FLPVJson.write(FLPVJson.dir().resolve("bank_log.json"), var0, false);
         dirty = false;
      }
   }

   static String key(String var0) {
      return FLPVUserDataManager.safeKey(var0);
   }

   public static synchronized void record(String var0, int var1, String var2) {
      if (var1 != 0 && var0 != null) {
         ensureLog();
         List var3 = LOG.computeIfAbsent(key(var0), var0x -> new ArrayList<>());
         var3.add(new FLPVBank.Tx(System.currentTimeMillis(), var1, var2));
         int var4 = config().keepTransactions;

         while (var3.size() > var4) {
            var3.remove(0);
         }

         dirty = true;
      }
   }

   public static synchronized Map<String, List<FLPVBank.Tx>> allHistory() {
      ensureLog();
      HashMap var0 = new HashMap();

      for (Entry var2 : LOG.entrySet()) {
         var0.put((String)var2.getKey(), new ArrayList((Collection)var2.getValue()));
      }

      return var0;
   }

   public static synchronized List<FLPVBank.Tx> history(String var0) {
      ensureLog();
      List var1 = LOG.get(key(var0));
      return var1 == null ? List.of() : new ArrayList<>((List<FLPVBank.Tx>)var1);
   }

   public static void note(String var0, String var1) {
      if (var0 != null && var1 != null) {
         NOTES.put(key(var0), new Object[]{var1, System.currentTimeMillis()});
      }
   }

   public static void seed(String var0, int var1) {
      SEEN.putIfAbsent(key(var0), var1);
   }

   static void markSeen(String var0, int var1) {
      SEEN.put(key(var0), var1);
   }

   public static void observe(String var0, int var1) {
      String var2 = key(var0);
      Integer var3 = SEEN.put(var2, var1);
      if (var3 != null && var3 != var1) {
         Object[] var4 = NOTES.remove(var2);
         String var5 = var4 != null && System.currentTimeMillis() - ((Long)var4[1]).longValue() < 15000L ? (String)var4[0] : "Операция";
         record(var0, var1 - var3, var5);
         FLPVActionLog.logAuto(var0, "Кошелёк", var5, "Баланс с " + var3 + " на " + var1 + " $. Причина: " + var5, (long)var1 - var3.intValue(), "$", false);
      }
   }

   public static void register(CommandDispatcher<CommandSourceStack> var0) {
      var0.register((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("myid").executes(var0x -> {
         ServerPlayer var1 = ((CommandSourceStack)var0x.getSource()).getPlayerOrException();
         int var2 = FLPVPlayerIds.idOf(var1);
         ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal("§6[Банк] §fВаш ID: §e" + var2), false);
         return 1;
      })).then(((RequiredArgumentBuilder)Commands.argument("player", EntityArgument.player()).requires(var0x -> var0x.hasPermission(2))).executes(var0x -> {
         ServerPlayer var1 = EntityArgument.getPlayer(var0x, "player");
         int var2 = FLPVPlayerIds.idOf(var1);
         ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal("§6[Банк] §f" + var1.getGameProfile().getName() + ": ID §e" + var2), false);
         return 1;
      })));
   }

   static void handle(ServerPlayer var0, int var1, FriendlyByteBuf var2) {
      switch (var1) {
         case 1:
            sendState(var0);
            break;
         case 2:
            int var15 = var2.readInt();
            int var20 = var2.readInt();
            String var24 = transfer(var0, var15, var20);
            result(var0, var24 == null, var24 == null ? "Перевод выполнен" : var24);
            sendState(var0);
            break;
         case 3:
            int var14 = var2.readInt();
            String var19 = exchange(var0, var14);
            result(var0, var19 == null, var19 == null ? "Обмен выполнен" : var19);
            sendState(var0);
            break;
         case 4:
            byte var13 = var2.readByte();
            int var18 = var2.readInt();
            String var23 = deposit(var0, var13, var18);
            result(var0, var23 == null, var23 == null ? "Деньги отправлены в казну" : var23);
            sendState(var0);
            break;
         case 5:
            byte var12 = var2.readByte();
            int var17 = var2.readInt();
            String var22 = depositMaterials(var0, var12, var17);
            result(var0, var22 == null, var22 == null ? "Трофеи отправлены на склад" : var22);
            sendState(var0);
            break;
         case 6:
            sendLog(var0);
            break;
         case 7:
            byte var11 = var2.readByte();
            byte var16 = var2.readByte();
            int var21 = Math.max(0, var2.readInt());
            int var6 = Math.max(0, var2.readInt());
            long var7 = System.currentTimeMillis();
            Long var9 = LAST_TRANSFER.get(var0.getUUID());
            String var10;
            if (var9 != null && var7 - var9 < config().transferCooldownMs) {
               var10 = "Не так быстро, подождите секунду";
            } else {
               LAST_TRANSFER.put(var0.getUUID(), var7);
               var10 = FLPVUnitTreasury.transferBetween(var0, var11, var16, var21, var6);
            }

            result(var0, var10 == null, var10 == null ? "Перевод между казнами выполнен" : var10);
            sendState(var0);
            sendLog(var0);
            break;
         case 8:
            int var3 = var2.readInt();
            int var4 = var2.isReadable() ? var2.readInt() : 0;
            String var5 = withdraw(var0, var3, var4);
            result(
               var0,
               var5 == null,
               var5 == null
                  ? "Снято из казны: " + (var3 > 0 ? var3 + " $" : "") + (var3 > 0 && var4 > 0 ? " и " : "") + (var4 > 0 ? var4 + " троф." : "")
                  : var5
            );
            sendState(var0);
            sendLog(var0);
      }
   }

   private static void result(ServerPlayer var0, boolean var1, String var2) {
      FLPVApps.send(var0, "bank", 2, var2x -> {
         var2x.writeBoolean(var1);
         var2x.writeUtf(var2, 200);
      });
   }

   public static boolean treasuryControl(ServerPlayer var0) {
      return var0.hasPermissions(2) || FLPVFactionApp.isLeader(var0);
   }

   public static boolean treasuryAccess(ServerPlayer var0) {
      if (var0.hasPermissions(2)) {
         return true;
      } else {
         FLPVTeam var1 = FLPVTeams.teamOf(var0);
         return !var1.isPlayable() ? false : FLPVSupplier.buyerOf(var0) != null || FLPVTeamLeaderManager.isTeamLeader(var0.getUUID()) || purseOf(var0) != null;
      }
   }

   public static void sendLog(ServerPlayer var0) {
      boolean var1 = treasuryAccess(var0);
      FLPVApps.send(var0, "bank", 3, var1x -> var1x.writeBoolean(var1));
      if (var1) {
         FLPVTeam var2 = FLPVTeams.teamOf(var0);
         ArrayList<FLPVTreasuryLog.Entry> var3 = new ArrayList<>();
         if (var2.isPlayable()) {
            var3.addAll(FLPVTreasuryLog.latest(var2, 150));
         } else {
            var3.addAll(FLPVTreasuryLog.latest(FLPVTeam.RED, 150));
            var3.addAll(FLPVTreasuryLog.latest(FLPVTeam.BLUE, 150));
            var3.sort((var0x, var1x) -> Long.compare(var1x.ts, var0x.ts));

            while (var3.size() > 150) {
               var3.remove(var3.size() - 1);
            }
         }

         FLPVApps.send(var0, "bank", 4, var1x -> {
            var1x.writeVarInt(var3.size());

            for (FLPVTreasuryLog.Entry var3x : var3) {
               var1x.writeLong(var3x.ts);
               var1x.writeBoolean(FLPVTeam.RED.configName().equals(var3x.team));
               var1x.writeByte(var3x.scope);
               var1x.writeByte(var3x.kind);
               var1x.writeUtf(clip(var3x.actor, 32), 32);
               var1x.writeLong(var3x.dollars);
               var1x.writeInt(var3x.materials);
               var1x.writeUtf(clip(var3x.text, 70), 70);
            }
         });
      }
   }

   private static String clip(String var0, int var1) {
      if (var0 == null) {
         return "";
      } else {
         return var0.length() > var1 ? var0.substring(0, var1) : var0;
      }
   }

   public static void sendState(ServerPlayer var0) {
      FLPVApps.send(var0, "bank", 3, var1x -> var1x.writeBoolean(treasuryAccess(var0)));
      FLPVUserDataManager.UserData var1 = FLPVUserDataManager.getUserData(var0.getUUID(), var0.getGameProfile().getName());
      if (var1 != null) {
         List var2 = history(var0.getGameProfile().getName());
         int var3 = Math.max(0, var2.size() - 30);
         FLPVApps.send(var0, "bank", 1, var4 -> {
            var4.writeInt(FLPVPlayerIds.idOf(var0));
            var4.writeInt(var1.dollars);
            var4.writeInt(var1.coins);
            var4.writeInt(rate());
            var4.writeVarInt(var2.size() - var3);

            for (int var5 = var2.size() - 1; var5 >= var3; var5--) {
               FLPVBank.Tx var6 = (FLPVBank.Tx)var2.get(var5);
               var4.writeLong(var6.ts);
               var4.writeInt(var6.delta);
               var4.writeUtf(var6.text == null ? "" : var6.text, 80);
            }

            FLPVTeam var10 = FLPVPmcFaction.isMember(var0.getUUID()) ? FLPVTeam.NONE : FLPVTeams.teamOf(var0);
            var4.writeUtf(var10.isPlayable() ? var10.label() : "", 40);
            var4.writeLong(var10.isPlayable() ? FLPVTreasury.dollars(var10) : 0L);
            var4.writeByte(FLPVUnits.getUnit(var0.getUUID()).getId());

            for (FLPVRanks.Subdivision var9 : FLPVRanks.Subdivision.values()) {
               if (var9 != FLPVRanks.Subdivision.NONE) {
                  var4.writeLong(var10.isPlayable() ? FLPVUnitTreasury.dollars(var10, var9) : 0L);
               }
            }

            var4.writeInt(FLPVMaterials.get(var0));
            var4.writeInt(var10.isPlayable() ? FLPVMaterials.faction(var10) : 0);

            for (FLPVRanks.Subdivision var17 : FLPVRanks.Subdivision.values()) {
               if (var17 != FLPVRanks.Subdivision.NONE) {
                  var4.writeInt(var10.isPlayable() ? FLPVUnitTreasury.materials(var10, var17) : 0);
               }
            }

            boolean var13 = mayWithdraw(var0);
            var4.writeBoolean(var13);
            var4.writeInt(var13 ? withdrawLeft(var0) : 0);
            FLPVRanks.Subdivision var15 = purseOf(var0);
            var4.writeInt(dollarsPerDay(var0, var15));
            var4.writeByte(var15 == null ? 0 : var15.getId());
            var4.writeInt(var13 ? withdrawTrophiesLeft(var0) : 0);
            var4.writeInt(trophiesPerDay(var0, var15));
         });
      }
   }

   private static synchronized void ensurePending() {
      if (!pendingLoaded) {
         pendingLoaded = true;
         FLPVBank.PendingFile var0 = FLPVJson.read(FLPVJson.dir().resolve("bank_pending.json"), FLPVBank.PendingFile.class);
         if (var0 != null && var0.credits != null) {
            PENDING.putAll(var0.credits);
         }
      }
   }

   private static synchronized void flushPending() {
      if (pendingLoaded && pendingDirty) {
         FLPVBank.PendingFile var0 = new FLPVBank.PendingFile();
         var0.credits = new HashMap<>(PENDING);
         FLPVJson.write(FLPVJson.dir().resolve("bank_pending.json"), var0, false);
         pendingDirty = false;
      }
   }

   public static synchronized long pendingTotal(String var0) {
      ensurePending();
      long var1 = 0L;

      for (FLPVBank.Credit var4 : PENDING.getOrDefault(key(var0), List.of())) {
         var1 += var4.amount;
      }

      return var1;
   }

   private static synchronized void addPending(String var0, int var1, int var2) {
      ensurePending();
      List<FLPVBank.Credit> var3 = PENDING.computeIfAbsent(key(var0), var0x -> new ArrayList<>());

      for (FLPVBank.Credit var5 : var3) {
         if (var5.from == var1 && (long)var5.amount + var2 <= 2147483647L) {
            var5.amount += var2;
            var5.ts = System.currentTimeMillis();
            pendingDirty = true;
            flushPending();
            return;
         }
      }

      FLPVBank.Credit var6 = new FLPVBank.Credit();
      var6.from = var1;
      var6.amount = var2;
      var6.ts = System.currentTimeMillis();
      var3.add(var6);
      pendingDirty = true;
      flushPending();
   }

   public static void testAddPending(String var0, int var1, int var2) {
      addPending(var0, var1, var2);
   }

   public static synchronized long clearPending() {
      ensurePending();
      long var0 = 0L;

      for (List<FLPVBank.Credit> var3 : PENDING.values()) {
         for (FLPVBank.Credit var5 : var3) {
            var0 += Math.max(0, var5.amount);
         }
      }

      PENDING.clear();
      pendingDirty = true;
      flushPending();
      return var0;
   }

   public static synchronized void testResetPending() {
      ensurePending();
      PENDING.clear();
      pendingDirty = true;
      flushPending();
   }

   public static void onProfileReady(ServerPlayer var0) {
      if (var0 != null && !var0.hasDisconnected()) {
         applyPending(var0);

         try {
            refundBlackjack(var0);
         } catch (Throwable var2) {
            FLPV.LOGGER.warn("Bank: the blackjack refund at login failed: {}", var2.toString());
         }
      }
   }

   static void refundBlackjack(ServerPlayer var0) {
      String var1 = var0.getGameProfile().getName();
      FLPVUserDataManager.UserData var2 = FLPVUserDataManager.getUserData(var0.getUUID(), var1);
      if (var2 != null) {
         synchronized (var2) {
            if (var2.blackjackEscrow > 0L || var2.blackjackCredit > 0L) {
               long var4 = Math.max(0L, var2.blackjackEscrow) + Math.max(0L, var2.blackjackCredit);
               long var6 = Math.min(var4, 2147483647L - Math.max(0, var2.dollars));
               if (var6 > 0L) {
                  int var8 = var2.dollars;
                  long var9 = var2.blackjackEscrow;
                  long var11 = var2.blackjackCredit;
                  note(var1, "Блэкджек закрыт: возврат ставок и выигрыша");
                  var2.dollars += (int)var6;
                  var2.blackjackEscrow = 0L;
                  var2.blackjackCredit = var4 - var6;
                  if (!FLPVUserDataManager.saveUserDataChecked(var1, var2)) {
                     var2.dollars = var8;
                     var2.blackjackEscrow = var9;
                     var2.blackjackCredit = var11;
                  } else {
                     FLPVUserDataManager.triggerSync(var0);
                  }
               }
            }
         }
      }
   }

   public static void applyPending(ServerPlayer var0) {
      String var1 = var0.getGameProfile().getName();
      if (!FLPVUserDataManager.isProfileSyncPending(var1)) {
         long var3 = 0L;
         synchronized (FLPVBank.class) {
            ensurePending();
            List<FLPVBank.Credit> var2 = PENDING.get(key(var1));
            if (var2 == null || var2.isEmpty()) {
               return;
            }

            FLPVUserDataManager.UserData var6 = FLPVUserDataManager.getUserData(var0.getUUID(), var1);
            if (var6 == null) {
               return;
            }

            ArrayList var7 = new ArrayList();

            for (FLPVBank.Credit var9 : var2) {
               long var10 = 2147483647L - var6.dollars;
               int var12 = (int)Math.max(0L, Math.min(var10, (long)var9.amount));
               if (var12 > 0) {
                  var6.dollars += var12;
                  var3 += var12;
                  markSeen(var1, var6.dollars);
                  record(var1, var12, "Пополнение от ID " + var9.from);
               }

               if (var12 < var9.amount) {
                  var9.amount -= var12;
                  var7.add(var9);
               }
            }

            if (var7.isEmpty()) {
               PENDING.remove(key(var1));
            } else {
               PENDING.put(key(var1), var7);
            }

            pendingDirty = true;
            flushPending();
            FLPVUserDataManager.saveUserData(var1, var6);
         }

         if (var3 > 0L) {
            FLPVUserDataManager.triggerSync(var0);

            try {
               FLPVBackendClient.syncUserDataAsync(var1, FLPVUserDataManager.getUserData(var0.getUUID(), var1));
            } catch (Throwable var14) {
               FLPV.LOGGER.warn("Bank: backend sync failed: {}", var14.toString());
            }

            var0.sendSystemMessage(Component.literal("§a[Банк] Пока вас не было в сети, вам перевели §e" + var3 + " $"));
            sendState(var0);
         }
      }
   }

   public static void tick(MinecraftServer var0) {
      synchronized (FLPVBank.class) {
         ensurePending();
         if (PENDING.isEmpty()) {
            return;
         }
      }

      for (ServerPlayer var2 : var0.getPlayerList().getPlayers()) {
         if (FLPVAuthStorage.isAuthenticated(var2.getUUID())) {
            applyPending(var2);
         }
      }
   }

   public static String transfer(ServerPlayer var0, int var1, long var2) {
      if (FLPVKpz.isCuffed(var0.getUUID()) || FLPVKpz.isJailed(var0.getUUID())) {
         return "Задержанный (в наручниках или в КПЗ) не распоряжается деньгами.";
      } else if (var2 < 1L) {
         return "Введите сумму перевода";
      } else if (var2 > config().maxTransfer) {
         return "Слишком большая сумма (максимум " + config().maxTransfer + " $)";
      } else {
         long var4 = System.currentTimeMillis();
         Long var6 = LAST_TRANSFER.get(var0.getUUID());
         if (var6 != null && var4 - var6 < config().transferCooldownMs) {
            return "Не так быстро, подождите секунду";
         } else {
            LAST_TRANSFER.put(var0.getUUID(), var4);
            UUID var7 = FLPVPlayerIds.uuidOf(var1);
            if (var7 == null) {
               return "Игрок с таким ID не найден";
            } else if (var7.equals(var0.getUUID())) {
               return "Нельзя отправить деньги самому себе";
            } else {
               String var8 = FLPVPlayerIds.nameOf(var7);
               if (var8 == null) {
                  return "Игрок с таким ID не найден";
               } else if (FLPVUserDataManager.isProfileSyncPending(var0.getGameProfile().getName())) {
                  return "Профиль ещё загружается, подождите несколько секунд";
               } else {
                  MinecraftServer var9 = ServerLifecycleHooks.getCurrentServer();
                  ServerPlayer var10 = var9 == null ? null : var9.getPlayerList().getPlayer(var7);
                  if (var10 != null && FLPVUserDataManager.isProfileSyncPending(var8)) {
                     return "Профиль получателя ещё загружается, попробуйте через несколько секунд";
                  } else {
                     int var11 = (int)var2;
                     int var12 = FLPVPlayerIds.idOf(var0);
                     String var13 = var0.getGameProfile().getName();
                     synchronized (FLPVBank.class) {
                        FLPVUserDataManager.UserData var15 = FLPVUserDataManager.getUserData(var0.getUUID(), var13);
                        if (var15 == null) {
                           return "Ошибка профиля, попробуйте позже";
                        }

                        if (var15.dollars < var11) {
                           return "Недостаточно средств: на счёте " + var15.dollars + " $";
                        }

                        FLPVUserDataManager.UserData var16 = null;
                        if (var10 != null) {
                           var16 = FLPVUserDataManager.getUserData(var7, var8);
                           if (var16 == null) {
                              return "Ошибка профиля, попробуйте позже";
                           }

                           if ((long)var16.dollars + var11 > 2147483647L) {
                              return "У получателя переполнен счёт";
                           }
                        } else if (pendingTotal(var8) + var11 > 2147483647L) {
                           return "У получателя уже ждёт слишком много переводов";
                        }

                        var15.dollars -= var11;
                        markSeen(var13, var15.dollars);
                        FLPVGifts.moved(var0.getUUID(), var7, var11);
                        FLPVUserDataManager.saveUserData(var0.getUUID(), var15);
                        record(var13, -var11, "Перевод на ID " + var1);
                        if (var16 != null) {
                           var16.dollars += var11;
                           markSeen(var8, var16.dollars);
                           FLPVUserDataManager.saveUserData(var8, var16);
                           record(var8, var11, "Пополнение от ID " + var12);
                        } else {
                           addPending(var8, var12, var11);
                        }
                     }

                     FLPVUserDataManager.triggerSync(var0);

                     try {
                        FLPVBackendClient.syncUserDataAsync(var13, FLPVUserDataManager.getUserData(var0.getUUID(), var13));
                        if (var10 != null) {
                           FLPVBackendClient.syncUserDataAsync(var8, FLPVUserDataManager.getUserData(var7, var8));
                        }
                     } catch (Throwable var19) {
                        FLPV.LOGGER.warn("Bank: backend sync failed: {}", var19.toString());
                     }

                     try {
                        if (var10 != null) {
                           FLPVUserDataManager.triggerSync(var10);
                           var10.sendSystemMessage(Component.literal("§a[Банк] Вам поступило §e" + var11 + " $ §aот ID " + var12));
                           sendState(var10);
                        }
                     } catch (Exception var18) {
                        FLPV.LOGGER.warn("Bank: cannot notify the recipient: {}", var18.toString());
                     }

                     FLPVActionLog.log(
                        FLPVLogTypes.Type.BANK_TRANSFER,
                        var13,
                        var8,
                        String.format(
                           Locale.ROOT,
                           "Банковский перевод %d $ со счёта %s (ID %d) на счёт %s (ID %d).%s",
                           var11,
                           var13,
                           var12,
                           var8,
                           var1,
                           var10 == null ? " Получатель не в сети: деньги ждут его входа." : " Получатель в сети."
                        ),
                        -var11,
                        "$"
                     );
                     return null;
                  }
               }
            }
         }
      }
   }

   private static String toPmc(ServerPlayer var0, long var1, boolean var3) {
      FLPVOrgs.Org var4 = FLPVOrgs.of(var0.getUUID());
      if (var4 == null || !var4.isPmc()) {
         return "Вы не состоите в ЧВК";
      } else if (var1 < 1L) {
         return var3 ? "Введите количество трофеев" : "Введите сумму";
      } else if (var3 ? var1 <= 10000L : var1 <= config().maxTransfer) {
         long var5 = System.currentTimeMillis();
         Long var7 = LAST_TRANSFER.get(var0.getUUID());
         if (var7 != null && var5 - var7 < config().transferCooldownMs) {
            return "Не так быстро, подождите секунду";
         } else {
            LAST_TRANSFER.put(var0.getUUID(), var5);
            String var8 = var0.getGameProfile().getName();
            if (!var3 && FLPVUserDataManager.isProfileSyncPending(var8)) {
               return "Профиль ещё загружается, подождите несколько секунд";
            } else {
               String var9 = var3 ? FLPVOrgs.deposit(var0, 0L, (int)var1) : FLPVOrgs.deposit(var0, var1, 0);
               if (var9 != null) {
                  return var9;
               } else {
                  FLPVActionLog.log(
                     var3 ? FLPVLogTypes.Type.BANK_MATERIALS_DEPOSIT : FLPVLogTypes.Type.BANK_TREASURY_DEPOSIT,
                     var8,
                     "Казна ЧВК " + var4.name,
                     String.format(Locale.ROOT, "%s внёс %d %s в казну ЧВК «%s».", var8, var1, var3 ? "троф." : "$", var4.name),
                     -var1,
                     var3 ? "троф" : "$"
                  );
                  return null;
               }
            }
         }
      } else {
         return var3 ? "Слишком много трофеев" : "Слишком большая сумма (максимум " + config().maxTransfer + " $)";
      }
   }

   public static String deposit(ServerPlayer var0, int var1, long var2) {
      if (FLPVKpz.isCuffed(var0.getUUID()) || FLPVKpz.isJailed(var0.getUUID())) {
         return "Задержанный (в наручниках или в КПЗ) не распоряжается деньгами.";
      } else if (var1 == 100) {
         return toPmc(var0, var2, false);
      } else if (FLPVPmcFaction.isMember(var0.getUUID())) {
         return "Боец ЧВК вносит деньги в казну своей ЧВК, не стороны";
      } else {
         FLPVTeam var4 = FLPVTeams.teamOf(var0);
         if (!var4.isPlayable()) {
            return "Вы не состоите в стороне";
         } else {
            FLPVRanks.Subdivision var5 = FLPVRanks.Subdivision.byId(var1);
            if (var1 != 0 && var5 == FLPVRanks.Subdivision.NONE) {
               return "Неизвестное подразделение";
            } else if (var2 < 1L) {
               return "Введите сумму";
            } else if (var2 > config().maxTransfer) {
               return "Слишком большая сумма (максимум " + config().maxTransfer + " $)";
            } else {
               long var6 = System.currentTimeMillis();
               Long var8 = LAST_TRANSFER.get(var0.getUUID());
               if (var8 != null && var6 - var8 < config().transferCooldownMs) {
                  return "Не так быстро, подождите секунду";
               } else {
                  LAST_TRANSFER.put(var0.getUUID(), var6);
                  String var9 = var0.getGameProfile().getName();
                  if (FLPVUserDataManager.isProfileSyncPending(var9)) {
                     return "Профиль ещё загружается, подождите несколько секунд";
                  } else {
                     int var10 = (int)var2;
                     String var11 = var1 == 0 ? "фракции" : "подразделения " + var5.getTag();
                     synchronized (FLPVBank.class) {
                        FLPVUserDataManager.UserData var13 = FLPVUserDataManager.getUserData(var0.getUUID(), var9);
                        if (var13 == null) {
                           return "Ошибка профиля, попробуйте позже";
                        }

                        if (var13.dollars < var10) {
                           return "Недостаточно средств: на счёте " + var13.dollars + " $";
                        }

                        if (var1 == 0) {
                           if (FLPVTreasury.dollars(var4) + var10 > 2000000000L) {
                              return "Казна фракции переполнена";
                           }
                        } else if (FLPVUnitTreasury.dollars(var4, var5) + var10 > 2000000000L) {
                           return "Казна подразделения переполнена";
                        }

                        var13.dollars -= var10;
                        markSeen(var9, var13.dollars);
                        FLPVUserDataManager.saveUserData(var0.getUUID(), var13);
                        record(var9, -var10, "Взнос в казну " + var11);
                        if (var1 == 0) {
                           FLPVTreasury.addDollars(var4, var10);
                        } else {
                           FLPVUnitTreasury.add(var4, var5, var10, 0);
                        }

                        FLPVTreasuryLog.record(var4, var1, FLPVTreasuryLog.Kind.DEPOSIT, var9, var10, 0, "взнос из банка");
                     }

                     FLPVUserDataManager.triggerSync(var0);

                     try {
                        FLPVBackendClient.syncUserDataAsync(var9, FLPVUserDataManager.getUserData(var0.getUUID(), var9));
                     } catch (Throwable var15) {
                        FLPV.LOGGER.warn("Bank: backend sync failed: {}", var15.toString());
                     }

                     FLPVTreasury.syncTeam(var0.server, var4);
                     FLPVActionLog.log(
                        FLPVLogTypes.Type.BANK_TREASURY_DEPOSIT,
                        var9,
                        "Казна " + var11,
                        String.format(
                           Locale.ROOT,
                           "%s внёс %d $ со своего счёта в казну %s (%s): у игрока списано, в казне прибавилось.",
                           var9,
                           var10,
                           var11,
                           var4.label()
                        ),
                        -var10,
                        "$"
                     );
                     return null;
                  }
               }
            }
         }
      }
   }

   public static String depositMaterials(ServerPlayer var0, int var1, long var2) {
      if (FLPVKpz.isCuffed(var0.getUUID()) || FLPVKpz.isJailed(var0.getUUID())) {
         return "Задержанный (в наручниках или в КПЗ) не распоряжается деньгами.";
      } else if (var1 == 100) {
         return toPmc(var0, var2, true);
      } else if (FLPVPmcFaction.isMember(var0.getUUID())) {
         return "Боец ЧВК отдаёт трофеи на склад своей ЧВК, не стороны";
      } else {
         FLPVTeam var4 = FLPVTeams.teamOf(var0);
         if (!var4.isPlayable()) {
            return "Вы не состоите в стороне";
         } else {
            FLPVRanks.Subdivision var5 = FLPVRanks.Subdivision.byId(var1);
            if (var1 != 0 && var5 == FLPVRanks.Subdivision.NONE) {
               return "Неизвестное подразделение";
            } else if (var1 != 0) {
               return "Трофеи отдают только в фонд стороны";
            } else if (var2 < 1L) {
               return "Введите количество трофеев";
            } else if (var2 > 10000L) {
               return "Слишком много трофеев";
            } else {
               long var6 = System.currentTimeMillis();
               Long var8 = LAST_TRANSFER.get(var0.getUUID());
               if (var8 != null && var6 - var8 < config().transferCooldownMs) {
                  return "Не так быстро, подождите секунду";
               } else {
                  LAST_TRANSFER.put(var0.getUUID(), var6);
                  String var9 = var0.getGameProfile().getName();
                  int var10 = (int)var2;
                  synchronized (FLPVBank.class) {
                     if (FLPVMaterials.get(var0) < var10) {
                        return "Недостаточно трофеев: у вас " + FLPVMaterials.get(var0);
                     }

                     if (var1 == 0) {
                        if ((long)FLPVMaterials.faction(var4) + var10 > 350000L) {
                           return "Склад фракции заполнен";
                        }
                     } else if ((long)FLPVUnitTreasury.materials(var4, var5) + var10 > 1000000L) {
                        return "Склад подразделения заполнен";
                     }

                     if (!FLPVMaterials.take(var0, var10)) {
                        return "Ошибка профиля, попробуйте позже";
                     }

                     if (var1 == 0) {
                        FLPVMaterials.addFaction(var4, var10);
                     } else {
                        FLPVUnitTreasury.add(var4, var5, 0L, var10);
                     }

                     FLPVTreasuryLog.record(var4, var1, FLPVTreasuryLog.Kind.DEPOSIT, var9, 0L, var10, "трофеи из банка");
                  }

                  String var14 = var1 == 0 ? "фракции" : "подразделения " + var5.getTag();
                  FLPVActionLog.log(
                     FLPVLogTypes.Type.BANK_MATERIALS_DEPOSIT,
                     var9,
                     "Склад " + var14,
                     String.format(Locale.ROOT, "%s отдал %d троф. из личных запасов на склад %s (%s).", var9, var10, var14, var4.label()),
                     -var10,
                     "троф"
                  );
                  return null;
               }
            }
         }
      }
   }

   public static String exchange(ServerPlayer var0, int var1) {
      if (!SvoCampaign.fpExchange()) {
         return "Обмен FP на доллары в этом вайпе отключён: доллары зарабатываются службой.";
      } else if (var1 < 1) {
         return "Введите количество донат-валюты";
      } else {
         String var2 = var0.getGameProfile().getName();
         if (FLPVUserDataManager.isProfileSyncPending(var2)) {
            return "Профиль ещё загружается, подождите несколько секунд";
         } else {
            synchronized (FLPVBank.class) {
               FLPVUserDataManager.UserData var4 = FLPVUserDataManager.getUserData(var0.getUUID(), var2);
               if (var4 == null) {
                  return "Ошибка профиля, попробуйте позже";
               }

               if (var4.coins < var1) {
                  return "Недостаточно донат-валюты: у вас " + var4.coins + " FP";
               }

               String var5 = FLPVUserDataManager.coinSpendRefusal(var0, var4);
               if (var5 != null) {
                  return var5;
               }

               long var6 = (long)var1 * rate();
               if (var4.dollars + var6 > 2147483647L) {
                  return "Переполнение счёта: обменяйте меньше";
               }

               var4.coins -= var1;
               var4.dollars += (int)var6;
               markSeen(var2, var4.dollars);

               try (FLPVWalletOutbox.Scope var8 = FLPVWalletOutbox.reason("exchange")) {
                  FLPVUserDataManager.saveUserData(var2, var4);
               }

               record(var2, (int)var6, "Обмен " + var1 + " FP");

               try {
                  FLPVBackendClient.syncUserDataAsync(var2, var4);
               } catch (Throwable var13) {
                  FLPV.LOGGER.warn("Bank: backend sync failed: {}", var13.toString());
               }
            }

            FLPVUserDataManager.triggerSync(var0);
            FLPVActionLog.log(
               FLPVLogTypes.Type.BANK_COINS_EXCHANGE,
               var2,
               "Банк",
               "Обмен " + var1 + " FP на " + (long)var1 * rate() + " $ по курсу " + rate() + " $ за 1 FP: FP списаны с профиля, доллары зачислены на счёт.",
               (long)var1 * rate(),
               "$"
            );
            return null;
         }
      }
   }

   public static final class Config {
      public int version = 5;
      public int dollarsPerCoin = 15;
      public int transferCooldownMs = 1500;
      public int maxTransfer = 100000000;
      public int keepTransactions = 40;
      public int generalWithdrawPerDay = 5000;
      public int generalTrophiesPerDay = 500;
      public int commanderWithdrawPerDay = 2000;
      public int commanderTrophiesPerDay = 150;
      public int commanderOrderTrophiesPerDay = 350;
      public int commanderArmourPerDay = 10000;
      public int orgTrophiesPerDay = 500;
   }

   private static final class Credit {
      int from;
      int amount;
      long ts;
   }

   private static final class FileState {
      Map<String, List<FLPVBank.Tx>> log = new HashMap<>();
   }

   private static final class PendingFile {
      Map<String, List<FLPVBank.Credit>> credits = new HashMap<>();
   }

   public static final class Tx {
      public long ts;
      public int delta;
      public String text;

      Tx(long var1, int var3, String var4) {
         this.ts = var1;
         this.delta = var3;
         this.text = var4;
      }
   }

   private static final class Withdrawn {
      Map<String, long[]> sides = new HashMap<>();
   }
}
