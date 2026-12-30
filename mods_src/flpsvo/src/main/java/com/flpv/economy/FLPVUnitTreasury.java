package com.flpv.economy;

import com.flpv.apps.FLPVJson;
import com.flpv.data.FLPVRanks;
import com.flpv.data.FLPVTeam;
import com.flpv.kpz.FLPVKpz;
import com.flpv.server.FLPVTeamLeaderManager;
import com.flpv.server.FLPVTeams;
import com.flpv.server.FLPVUnits;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.server.admin.FLPVLogTypes;
import com.flpv.supplier.FLPVSupplier;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class FLPVUnitTreasury {
   public static final long DOLLARS_CAP = 2000000000L;
   public static final int MATERIALS_CAP = 1000000;
   private static final Map<String, FLPVUnitTreasury.Balance> BALANCES = new HashMap<>();
   private static boolean loaded;
   private static final String[] UNIT_TAGS = new String[]{"ШБ", "РБ", "ЛБ", "ВС", "ТБ", "ВП"};

   private FLPVUnitTreasury() {
   }

   private static String key(FLPVTeam var0, FLPVRanks.Subdivision var1) {
      return var0.configName() + ":" + var1.name();
   }

   private static Path file() {
      return FLPVJson.dir().resolve("unit_treasury.json");
   }

   private static synchronized void ensureLoaded() {
      if (!loaded) {
         loaded = true;
         FLPVUnitTreasury.FileState var0 = FLPVJson.read(file(), FLPVUnitTreasury.FileState.class);
         if (var0 != null && var0.units != null) {
            BALANCES.putAll(var0.units);
         }
      }
   }

   private static synchronized void save() {
      FLPVUnitTreasury.FileState var0 = new FLPVUnitTreasury.FileState();
      var0.units = new HashMap<>(BALANCES);
      FLPVJson.write(file(), var0, true);
   }

   public static synchronized void resetForTests() {
      loaded = true;
      BALANCES.clear();
   }

   public static synchronized int clearAll() {
      ensureLoaded();
      int var0 = 0;

      for (FLPVUnitTreasury.Balance var2 : BALANCES.values()) {
         if (var2.dollars > 0L || var2.materials > 0) {
            var0++;
         }
      }

      BALANCES.clear();
      save();
      return var0;
   }

   private static FLPVUnitTreasury.Balance get(FLPVTeam var0, FLPVRanks.Subdivision var1) {
      ensureLoaded();
      return BALANCES.computeIfAbsent(key(var0, var1), var0x -> new FLPVUnitTreasury.Balance());
   }

   public static synchronized long dollars(FLPVTeam var0, FLPVRanks.Subdivision var1) {
      return get(var0, var1).dollars;
   }

   public static synchronized int materials(FLPVTeam var0, FLPVRanks.Subdivision var1) {
      return get(var0, var1).materials;
   }

   public static synchronized void add(FLPVTeam var0, FLPVRanks.Subdivision var1, long var2, int var4) {
      FLPVUnitTreasury.Balance var5 = get(var0, var1);
      var5.dollars = Math.max(0L, Math.min(2000000000L, var5.dollars + var2));
      var5.materials = Math.max(0, Math.min(1000000, var5.materials + var4));
      save();
   }

   public static synchronized void set(FLPVTeam var0, FLPVRanks.Subdivision var1, long var2, int var4) {
      FLPVUnitTreasury.Balance var5 = get(var0, var1);
      var5.dollars = Math.max(0L, Math.min(2000000000L, var2));
      var5.materials = Math.max(0, Math.min(1000000, var4));
      save();
   }

   public static synchronized boolean take(FLPVTeam var0, FLPVRanks.Subdivision var1, long var2, int var4) {
      FLPVUnitTreasury.Balance var5 = get(var0, var1);
      if (var2 >= 0L && var4 >= 0 && var5.dollars >= var2 && var5.materials >= var4) {
         var5.dollars -= var2;
         var5.materials -= var4;
         save();
         return true;
      } else {
         return false;
      }
   }

   private static FLPVRanks.Subdivision parseUnit(String var0) {
      return FLPVRanks.Subdivision.byName(var0);
   }

   private static SuggestionProvider<CommandSourceStack> unitSuggestions() {
      return (var0, var1) -> SharedSuggestionProvider.suggest(UNIT_TAGS, var1);
   }

   public static void register(CommandDispatcher<CommandSourceStack> var0) {
      LiteralArgumentBuilder var1 = (LiteralArgumentBuilder)Commands.literal("unitmoney").requires(var0x -> var0x.hasPermission(2));

      for (String var5 : new String[]{"give", "take", "set"}) {
         var1.then(
            Commands.literal(var5)
               .then(
                  Commands.argument("team", StringArgumentType.word())
                     .suggests((var0x, var1x) -> SharedSuggestionProvider.suggest(new String[]{"blue", "red"}, var1x))
                     .then(
                        Commands.argument("args", StringArgumentType.greedyString())
                           .suggests(unitSuggestions())
                           .executes(
                              var1x -> runText(
                                 (CommandSourceStack)var1x.getSource(),
                                 var5,
                                 StringArgumentType.getString(var1x, "team"),
                                 StringArgumentType.getString(var1x, "args")
                              )
                           )
                     )
               )
         );
      }

      var1.then(
         Commands.literal("info")
            .then(
               Commands.argument("team", StringArgumentType.word())
                  .then(
                     Commands.argument("unit", StringArgumentType.greedyString())
                        .suggests(unitSuggestions())
                        .executes(
                           var0x -> {
                              FLPVTeam var1x = FLPVTeam.parse(StringArgumentType.getString(var0x, "team"));
                              FLPVRanks.Subdivision var2 = parseUnit(StringArgumentType.getString(var0x, "unit"));
                              if (var1x.isPlayable() && var2 != FLPVRanks.Subdivision.NONE) {
                                 ((CommandSourceStack)var0x.getSource())
                                    .sendSuccess(
                                       () -> Component.literal(
                                          "§6[Казна подразделения] §f"
                                             + var2.getFullName()
                                             + " ("
                                             + var1x.label()
                                             + "): "
                                             + dollars(var1x, var2)
                                             + " $, "
                                             + materials(var1x, var2)
                                             + " троф."
                                       ),
                                       false
                                    );
                                 return 1;
                              } else {
                                 ((CommandSourceStack)var0x.getSource())
                                    .sendFailure(Component.literal("Укажите сторону (red/blue) и подразделение (ШБ, РБ, ЛБ, ВС, ТБ, ВП)"));
                                 return 0;
                              }
                           }
                        )
                  )
            )
      );
      var0.register(var1);
      var0.register(
         (LiteralArgumentBuilder)Commands.literal("unitfund")
            .then(
               Commands.argument("args", StringArgumentType.greedyString())
                  .suggests(unitSuggestions())
                  .executes(var0x -> fundText((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "args")))
            )
      );
   }

   private static Object[] words(CommandSourceStack var0, String var1, String var2) {
      String[] var3 = var1.trim().split("\\s+");
      if (var3.length >= 2 && var3.length <= 3) {
         try {
            long var4 = Long.parseLong(var3[1]);
            int var6 = var3.length == 3 ? Integer.parseInt(var3[2]) : 0;
            if (var4 >= 0L && var6 >= 0) {
               return new Object[]{var3[0], var4, var6};
            } else {
               throw new NumberFormatException();
            }
         } catch (NumberFormatException var7) {
            var0.sendFailure(Component.literal("§cСумма и трофеи - целые числа, не меньше нуля. Формат: " + var2));
            return null;
         }
      } else {
         var0.sendFailure(Component.literal("§cФормат: " + var2));
         return null;
      }
   }

   private static int runText(CommandSourceStack var0, String var1, String var2, String var3) {
      Object[] var4 = words(var0, var3, "/unitmoney " + var1 + " <red|blue> <подразделение> <доллары> [трофеи]");
      return var4 == null ? 0 : run(var0, var1, var2, (String)var4[0], (Long)var4[1], (Integer)var4[2]);
   }

   private static int fundText(CommandSourceStack var0, String var1) {
      Object[] var2 = words(var0, var1, "/unitfund <подразделение> <доллары> [трофеи]");
      return var2 == null ? 0 : fund(var0, (String)var2[0], (Long)var2[1], (Integer)var2[2]);
   }

   private static int run(CommandSourceStack var0, String var1, String var2, String var3, long var4, int var6) {
      FLPVTeam var7 = FLPVTeam.parse(var2);
      FLPVRanks.Subdivision var8 = parseUnit(var3);
      if (var7.isPlayable() && var8 != FLPVRanks.Subdivision.NONE) {
         long var9 = dollars(var7, var8);
         int var11 = materials(var7, var8);
         switch (var1) {
            case "give":
               add(var7, var8, var4, var6);
               break;
            case "take":
               FLPVUnitTreasury.Balance var14;
               synchronized (FLPVUnitTreasury.class) {
                  var14 = get(var7, var8);
               }

               add(var7, var8, -Math.min(var4, var14.dollars), -Math.min(var6, var14.materials));
               break;
            default:
               set(var7, var8, var4, var6);
         }

         FLPVTreasuryLog.record(
            var7, var8, FLPVTreasuryLog.Kind.ADMIN, var0.getTextName(), dollars(var7, var8) - var9, materials(var7, var8) - var11, "/unitmoney " + var1
         );
         var0.sendSuccess(
            () -> Component.literal(
               "§a[Казна подразделения] " + var8.getFullName() + " (" + var7.label() + "): " + dollars(var7, var8) + " $, " + materials(var7, var8) + " троф."
            ),
            true
         );
         return 1;
      } else {
         var0.sendFailure(Component.literal("Укажите сторону (red/blue) и подразделение (ШБ, РБ, ЛБ, ВС, ТБ, ВП)"));
         return 0;
      }
   }

   public static String transferBetween(ServerPlayer var0, int var1, int var2, long var3, int var5) {
      FLPVTeam var6 = FLPVTeams.teamOf(var0);
      if (!var6.isPlayable()) {
         return "Вы не состоите в стороне.";
      } else if (!FLPVKpz.isCuffed(var0.getUUID()) && !FLPVKpz.isJailed(var0.getUUID())) {
         boolean var7 = var2 == 0;
         FLPVRanks.Subdivision var8 = var7 ? FLPVRanks.Subdivision.NONE : FLPVRanks.Subdivision.byId(var2);
         if (!var7 && var8 == FLPVRanks.Subdivision.NONE) {
            return "Выберите подразделение, которому переводите.";
         } else if (var1 == var2) {
            return "Нельзя переводить в ту же казну.";
         } else if (var3 >= 0L && var5 >= 0 && (var3 != 0L || var5 != 0)) {
            if (var5 > 0 && !var7) {
               return "Трофеи лежат в фонде стороны: командиры тратят их на прокачку и заказы завода, в казну подразделения их не переводят.";
            } else if (var3 <= 2000000000L && var5 <= 1000000) {
               boolean var9 = var0.hasPermissions(2);
               FLPVRanks.Subdivision var10 = FLPVRanks.Subdivision.NONE;
               boolean var11 = FLPVTeamLeaderManager.isTeamLeader(var0.getUUID()) || FLPVSupplier.isFactionHead(var0.getUUID(), var6);
               if (var1 == 0) {
                  if (!var9 && !var11) {
                     return "Из казны фракции переводит только лидер стороны (или генерал).";
                  }
               } else {
                  var10 = FLPVRanks.Subdivision.byId(var1);
                  if (var10 == FLPVRanks.Subdivision.NONE) {
                     return "Неизвестная казна.";
                  }

                  if (!var9 && !var11 && !var0.getUUID().equals(FLPVUnits.getCommander(var6, var10))) {
                     return "Из казны подразделения переводит его командир, лидер стороны или генерал.";
                  }
               }

               String var12 = var0.getGameProfile().getName();
               String var13 = var1 == 0 ? "фракции" : var10.getTag();
               if (var7) {
                  synchronized (FLPVUnitTreasury.class) {
                     if (dollars(var6, var10) < var3 || materials(var6, var10) < var5) {
                        return "В казне " + var10.getTag() + " не хватает: " + dollars(var6, var10) + " $, " + materials(var6, var10) + " троф.";
                     }

                     if (FLPVTreasury.dollars(var6) + var3 > 2000000000L || FLPVMaterials.faction(var6) + var5 > 350000) {
                        return "В казне фракции не хватит места (трофеев до 350000).";
                     }

                     if (!take(var6, var10, var3, var5)) {
                        return "В казне " + var10.getTag() + " не хватает средств.";
                     }

                     if (var3 > 0L) {
                        FLPVTreasury.addDollars(var6, var3);
                     }

                     if (var5 > 0) {
                        FLPVMaterials.addFaction(var6, var5);
                     }

                     FLPVTreasuryLog.record(var6, var10.getId(), FLPVTreasuryLog.Kind.TRANSFER, var12, -var3, -var5, "в казну фракции");
                     FLPVTreasuryLog.record(var6, 0, FLPVTreasuryLog.Kind.TRANSFER, var12, var3, var5, "из казны " + var13);
                  }

                  FLPVTreasury.syncTeam(var0.server, var6);
                  FLPVActionLog.log(
                     FLPVLogTypes.Type.TREASURY_TRANSFER,
                     var12,
                     "Казна " + var6.label(),
                     String.format(
                        Locale.ROOT,
                        "%s перевёл %d $ и %d троф. из казны %s в казну фракции (%s). Каждая казна записана своей строкой.",
                        var12,
                        var3,
                        var5,
                        var13,
                        var6.label()
                     ),
                     0L,
                     ""
                  );
                  return null;
               } else {
                  synchronized (FLPVUnitTreasury.class) {
                     if (var1 == 0) {
                        if (FLPVTreasury.dollars(var6) < var3 || FLPVMaterials.faction(var6) < var5) {
                           return "В казне фракции не хватает: " + FLPVTreasury.dollars(var6) + " $, " + FLPVMaterials.faction(var6) + " троф.";
                        }
                     } else if (dollars(var6, var10) < var3 || materials(var6, var10) < var5) {
                        return "В казне " + var10.getTag() + " не хватает: " + dollars(var6, var10) + " $, " + materials(var6, var10) + " троф.";
                     }

                     if (dollars(var6, var8) + var3 > 2000000000L || materials(var6, var8) + var5 > 1000000) {
                        return "В казне " + var8.getTag() + " не хватит места.";
                     }

                     if (var1 == 0) {
                        FLPVTreasury.takeDollars(var6, var3);
                        FLPVMaterials.takeFaction(var6, var5);
                     } else if (!take(var6, var10, var3, var5)) {
                        return "В казне " + var10.getTag() + " не хватает средств.";
                     }

                     add(var6, var8, var3, var5);
                     FLPVTreasuryLog.record(var6, var1 == 0 ? 0 : var10.getId(), FLPVTreasuryLog.Kind.TRANSFER, var12, -var3, -var5, "в " + var8.getTag());
                     FLPVTreasuryLog.record(var6, var8, FLPVTreasuryLog.Kind.TRANSFER, var12, var3, var5, "из казны " + var13);
                  }

                  FLPVTreasury.syncTeam(var0.server, var6);
                  FLPVActionLog.log(
                     FLPVLogTypes.Type.TREASURY_TRANSFER,
                     var12,
                     "Казна " + var6.label(),
                     String.format(
                        Locale.ROOT,
                        "%s перевёл %d $ и %d троф. из казны %s в казну %s (%s). Каждая казна записана своей строкой.",
                        var12,
                        var3,
                        var5,
                        var13,
                        var8.getTag(),
                        var6.label()
                     ),
                     0L,
                     ""
                  );
                  return null;
               }
            } else {
               return "Слишком большая сумма.";
            }
         } else {
            return "Введите сумму или трофеи.";
         }
      } else {
         return "Задержанный (в наручниках или в КПЗ) не распоряжается казной.";
      }
   }

   private static int fund(CommandSourceStack var0, String var1, long var2, int var4) {
      ServerPlayer var5;
      try {
         var5 = var0.getPlayerOrException();
      } catch (Exception var11) {
         var0.sendFailure(Component.literal("Команду вызывает игрок-генерал."));
         return 0;
      }

      if (var5.hasPermissions(2) || !FLPVKpz.isCuffed(var5.getUUID()) && !FLPVKpz.isJailed(var5.getUUID())) {
         FLPVTeam var6 = FLPVTeams.teamOf(var5);
         if (!FLPVSupplier.isFactionHead(var5.getUUID(), var6)) {
            var0.sendFailure(Component.literal("§cЭто может только генерал стороны."));
            return 0;
         } else {
            FLPVRanks.Subdivision var7 = parseUnit(var1);
            if (var7 == FLPVRanks.Subdivision.NONE) {
               var0.sendFailure(Component.literal("Подразделение: ШБ, РБ, ЛБ, ВС, ТБ, ВП"));
               return 0;
            } else if (var2 <= 0L) {
               return 0;
            } else {
               synchronized (FLPVUnitTreasury.class) {
                  if (FLPVTreasury.dollars(var6) < var2 || FLPVMaterials.faction(var6) < 0) {
                     var0.sendFailure(
                        Component.literal(
                           "§cВ казне фракции не хватает средств: " + FLPVTreasury.dollars(var6) + " $, " + FLPVMaterials.faction(var6) + " троф."
                        )
                     );
                     return 0;
                  }

                  if (dollars(var6, var7) + var2 > 2000000000L || materials(var6, var7) + 0 > 1000000) {
                     var0.sendFailure(Component.literal("§cВ казне подразделения не хватит места для такой суммы."));
                     return 0;
                  }

                  FLPVTreasury.takeDollars(var6, var2);
                  FLPVMaterials.takeFaction(var6, 0);
                  add(var6, var7, var2, 0);
                  String var9 = var5.getGameProfile().getName();
                  FLPVTreasuryLog.record(var6, 0, FLPVTreasuryLog.Kind.TRANSFER, var9, -var2, 0, "в " + var7.getTag());
                  FLPVTreasuryLog.record(var6, var7, FLPVTreasuryLog.Kind.TRANSFER, var9, var2, 0, "из казны фракции");
               }

               FLPVTreasury.syncTeam(var5.server, var6);
               var0.sendSuccess(
                  () -> Component.literal(String.format(Locale.ROOT, "§a[Казна] %s получила %d $ и %d троф. из казны фракции", var7.getFullName(), var2, 0)),
                  false
               );
               return 1;
            }
         }
      } else {
         var0.sendFailure(Component.literal("Задержанный (в наручниках или в КПЗ) не распоряжается казной."));
         return 0;
      }
   }

   public static final class Balance {
      public long dollars;
      public int materials;
   }

   private static final class FileState {
      Map<String, FLPVUnitTreasury.Balance> units = new HashMap<>();
   }
}
