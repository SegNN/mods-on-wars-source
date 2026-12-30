package com.flpv.economy;

import com.flpv.apps.FLPVBank;
import com.flpv.data.FLPVTeam;
import com.flpv.hangar.FLPVGarageCommands;
import com.flpv.industry.FLPVFactoryCobwebs;
import com.flpv.kpz.FLPVKpz;
import com.flpv.leaderboard.FLPVGifts;
import com.flpv.server.FLPVAuthStorage;
import com.flpv.server.FLPVHelperNpc;
import com.flpv.server.FLPVTeams;
import com.flpv.server.FLPVUserDataManager;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.server.admin.FLPVLogTypes;
import com.flpv.server.interaction.FLPVDummyManager;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.HitResult.Type;

public final class FLPVEconomyCommands {
   private static final Map<UUID, Long> LAST_PAY = new ConcurrentHashMap<>();

   private FLPVEconomyCommands() {
   }

   public static void register(CommandDispatcher<CommandSourceStack> var0) {
      registerPay(var0);
      var0.register(
         (LiteralArgumentBuilder)Commands.literal("donatemat")
            .then(
               Commands.argument("amount", IntegerArgumentType.integer(1))
                  .executes(var0x -> donate((CommandSourceStack)var0x.getSource(), IntegerArgumentType.getInteger(var0x, "amount")))
            )
      );
      registerAdminMaterials(var0);
      registerAdminTools(var0);
   }

   private static void registerPay(CommandDispatcher<CommandSourceStack> var0) {
      LiteralArgumentBuilder var1 = Commands.literal("pay");

      for (String var5 : new String[]{"dollar", "dollars", "money", "material", "materials", "mat"}) {
         boolean var6 = var5.startsWith("mat");
         var1.then(
            Commands.literal(var5)
               .then(
                  Commands.argument("player", EntityArgument.player())
                     .then(
                        Commands.argument("amount", IntegerArgumentType.integer(1))
                           .executes(
                              var1x -> pay(
                                 (CommandSourceStack)var1x.getSource(),
                                 IntegerArgumentType.getInteger(var1x, "amount"),
                                 EntityArgument.getPlayer(var1x, "player"),
                                 var6
                              )
                           )
                     )
               )
         );
      }

      var1.then(
         Commands.argument("amount", IntegerArgumentType.integer(1))
            .then(
               Commands.argument("player", EntityArgument.player())
                  .executes(
                     var0x -> pay(
                        (CommandSourceStack)var0x.getSource(), IntegerArgumentType.getInteger(var0x, "amount"), EntityArgument.getPlayer(var0x, "player"), false
                     )
                  )
            )
      );
      var1.executes(
         var0x -> {
            ((CommandSourceStack)var0x.getSource())
               .sendSuccess(
                  () -> Component.literal(
                     "§e[Платёж] §f/pay dollar <игрок> <сумма> §7- передать доллары\n§e[Платёж] §f/pay material <игрок> <число> §7- передать трофеи"
                  ),
                  false
               );
            return 1;
         }
      );
      var0.register(var1);
      var0.register(
         (LiteralArgumentBuilder)Commands.literal("paymat")
            .then(
               Commands.argument("amount", IntegerArgumentType.integer(1))
                  .then(
                     Commands.argument("player", EntityArgument.player())
                        .executes(
                           var0x -> pay(
                              (CommandSourceStack)var0x.getSource(),
                              IntegerArgumentType.getInteger(var0x, "amount"),
                              EntityArgument.getPlayer(var0x, "player"),
                              true
                           )
                        )
                  )
            )
      );
   }

   private static int pay(CommandSourceStack var0, int var1, ServerPlayer var2, boolean var3) {
      ServerPlayer var4;
      try {
         var4 = var0.getPlayerOrException();
      } catch (Exception var6) {
         var0.sendFailure(Component.literal("Команду может вызывать только игрок."));
         return 0;
      }

      String var5 = transfer(var4, var2, var1, var3);
      if (var5 != null) {
         var0.sendFailure(Component.literal(var5));
         return 0;
      } else {
         return 1;
      }
   }

   public static String transfer(ServerPlayer var0, ServerPlayer var1, int var2, boolean var3) {
      if (FLPVKpz.isCuffed(var0.getUUID()) || FLPVKpz.isJailed(var0.getUUID())) {
         return "§cЗадержанный (в наручниках или в КПЗ) не распоряжается деньгами.";
      } else if (var2 < 1) {
         return "§cСумма должна быть больше нуля.";
      } else if (var3) {
         return "§cТрофеи нельзя передать другому бойцу: их можно только отдать в фонд своей стороны.";
      } else if (!FLPVAuthStorage.isAuthenticated(var0.getUUID())) {
         return "Сначала войдите в аккаунт.";
      } else if (var0.getUUID().equals(var1.getUUID())) {
         return "§cНельзя передать самому себе.";
      } else if (var1.isAlive() && FLPVAuthStorage.isAuthenticated(var1.getUUID())) {
         long var4 = System.currentTimeMillis();
         Long var6 = LAST_PAY.get(var0.getUUID());
         if (var6 != null && var4 - var6 < 1000L) {
            return "§cНе так быстро.";
         } else {
            LAST_PAY.put(var0.getUUID(), var4);
            String var7 = var3 ? " троф." : " $";
            synchronized (FLPVEconomyCommands.class) {
               if (var3) {
                  int var13 = FLPVMaterials.get(var0);
                  if (var13 < var2) {
                     return "§cНедостаточно трофеев: у вас " + var13 + ".";
                  }

                  int var14 = 10000 - FLPVMaterials.get(var1);
                  if (var14 < var2) {
                     return "§cУ получателя лимит трофеев: он может принять не больше " + Math.max(0, var14) + ".";
                  }

                  FLPVMaterials.take(var0, var2);
                  FLPVMaterials.add(var1, var2);
               } else {
                  FLPVUserDataManager.UserData var9 = FLPVUserDataManager.getUserData(var0.getUUID(), var0.getGameProfile().getName());
                  FLPVUserDataManager.UserData var10 = FLPVUserDataManager.getUserData(var1.getUUID(), var1.getGameProfile().getName());
                  if (var9 == null || var10 == null) {
                     return "§cДанные игрока недоступны.";
                  }

                  if (var9.dollars < var2) {
                     return "§cНедостаточно долларов: у вас " + var9.dollars + " $.";
                  }

                  if ((long)var10.dollars + var2 > 2147483647L) {
                     return "§cУ получателя переполнен баланс.";
                  }

                  FLPVBank.note(var0.getGameProfile().getName(), "Перевод игроку " + var1.getGameProfile().getName());
                  FLPVBank.note(var1.getGameProfile().getName(), "Перевод от " + var0.getGameProfile().getName());
                  var9.dollars -= var2;
                  var10.dollars += var2;
                  FLPVGifts.moved(var0.getUUID(), var1.getUUID(), var2);
                  FLPVUserDataManager.saveUserData(var0.getUUID(), var9);
                  FLPVUserDataManager.saveUserData(var1.getUUID(), var10);
                  FLPVUserDataManager.triggerSync(var0);
                  FLPVUserDataManager.triggerSync(var1);
               }
            }

            var0.sendSystemMessage(Component.literal("§a[Платёж] Вы передали §e" + var2 + var7 + " §aигроку §f" + var1.getGameProfile().getName()));
            var1.sendSystemMessage(Component.literal("§a[Платёж] Игрок §f" + var0.getGameProfile().getName() + " §aпередал вам §e" + var2 + var7));
            FLPVActionLog.log(
               FLPVLogTypes.Type.PLAYER_TRANSFER,
               var0.getGameProfile().getName(),
               var1.getGameProfile().getName(),
               var0.getGameProfile().getName()
                  + " передал игроку "
                  + var1.getGameProfile().getName()
                  + " "
                  + (var3 ? "трофеи" : "доллары")
                  + ": "
                  + var2
                  + var7
                  + " (команда /pay).",
               -var2,
               var3 ? "троф" : "$"
            );
            return null;
         }
      } else {
         return "§cПолучатель недоступен.";
      }
   }

   private static int donate(CommandSourceStack var0, int var1) {
      ServerPlayer var2;
      try {
         var2 = var0.getPlayerOrException();
      } catch (Exception var10) {
         var0.sendFailure(Component.literal("Команду может вызывать только игрок."));
         return 0;
      }

      if (!FLPVAuthStorage.isAuthenticated(var2.getUUID())) {
         return 0;
      } else if (!FLPVKpz.isCuffed(var2.getUUID()) && !FLPVKpz.isJailed(var2.getUUID())) {
         FLPVTeam var3 = FLPVTeams.teamOf(var2);
         if (!var3.isPlayable()) {
            var0.sendFailure(Component.literal("§cСначала вступите во фракцию."));
            return 0;
         } else {
            synchronized (FLPVEconomyCommands.class) {
               int var5 = FLPVMaterials.get(var2);
               if (var5 < var1) {
                  var0.sendFailure(Component.literal("§cНедостаточно трофеев: у вас " + var5 + "."));
                  return 0;
               } else {
                  int var6 = 350000 - FLPVMaterials.faction(var3);
                  if (var6 <= 0) {
                     var0.sendFailure(Component.literal("§cОбщий запас фракции заполнен."));
                     return 0;
                  } else {
                     int var7 = Math.min(var1, var6);
                     FLPVMaterials.take(var2, var7);
                     FLPVMaterials.addFaction(var3, var7);
                     FLPVTreasuryLog.record(var3, 0, FLPVTreasuryLog.Kind.DEPOSIT, var2.getGameProfile().getName(), 0L, var7, "команда");
                     var0.sendSuccess(
                        () -> Component.literal("§a[Трофеи] Передано в фонд стороны: §e" + var7 + " §7(теперь " + FLPVMaterials.faction(var3) + " / 350000)"),
                        false
                     );
                     return 1;
                  }
               }
            }
         }
      } else {
         var0.sendFailure(Component.literal("§cЗадержанный (в наручниках или в КПЗ) не распоряжается деньгами."));
         return 0;
      }
   }

   private static void registerAdminMaterials(CommandDispatcher<CommandSourceStack> var0) {
      for (String var4 : new String[]{"givemat", "takemat", "setmat"}) {
         var0.register(
            (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(var4).requires(var0x -> var0x.hasPermission(2)))
               .then(
                  Commands.argument("player", EntityArgument.player())
                     .then(
                        Commands.argument("amount", IntegerArgumentType.integer(0, 350000))
                           .executes(
                              var1 -> {
                                 ServerPlayer var2 = EntityArgument.getPlayer(var1, "player");
                                 int var3 = IntegerArgumentType.getInteger(var1, "amount");
                                 switch (var4) {
                                    case "givemat":
                                       FLPVMaterials.add(var2, var3);
                                       break;
                                    case "takemat":
                                       FLPVMaterials.take(var2, Math.min(var3, FLPVMaterials.get(var2)));
                                       break;
                                    default:
                                       FLPVMaterials.set(var2, var3);
                                 }

                                 ((CommandSourceStack)var1.getSource())
                                    .sendSuccess(
                                       () -> Component.literal("§a[Трофеи] " + var2.getGameProfile().getName() + ": " + FLPVMaterials.get(var2) + " / 10000"), true
                                    );
                                 return 1;
                              }
                           )
                     )
               )
         );
      }

      LiteralArgumentBuilder var7 = (LiteralArgumentBuilder)Commands.literal("factionmat").requires(var0x -> var0x.hasPermission(2));

      for (String var5 : new String[]{"give", "take", "set"}) {
         var7.then(
            Commands.literal(var5)
               .then(
                  Commands.argument("team", StringArgumentType.word())
                     .suggests((var0x, var1) -> SharedSuggestionProvider.suggest(new String[]{"blue", "red"}, var1))
                     .then(
                        Commands.argument("amount", IntegerArgumentType.integer(0, 350000))
                           .executes(
                              var1 -> {
                                 FLPVTeam var2 = FLPVTeam.parse(StringArgumentType.getString(var1, "team"));
                                 if (var2 != null && var2.isPlayable()) {
                                    int var3 = IntegerArgumentType.getInteger(var1, "amount");
                                    int var4x = FLPVMaterials.faction(var2);
                                    switch (var5) {
                                       case "give":
                                          FLPVMaterials.addFaction(var2, var3);
                                          break;
                                       case "take":
                                          FLPVMaterials.takeFaction(var2, Math.min(var3, FLPVMaterials.faction(var2)));
                                          break;
                                       default:
                                          FLPVMaterials.setFaction(var2, var3);
                                    }

                                    FLPVTreasuryLog.record(
                                       var2,
                                       0,
                                       FLPVTreasuryLog.Kind.ADMIN,
                                       ((CommandSourceStack)var1.getSource()).getTextName(),
                                       0L,
                                       FLPVMaterials.faction(var2) - var4x,
                                       "/factionmat " + var5
                                    );
                                    ((CommandSourceStack)var1.getSource())
                                       .sendSuccess(
                                          () -> Component.literal("§a[Фонд трофеев] " + var2.label() + ": " + FLPVMaterials.faction(var2) + " / 350000"),
                                          true
                                       );
                                    return 1;
                                 } else {
                                    ((CommandSourceStack)var1.getSource()).sendFailure(Component.literal("§cУкажите blue или red."));
                                    return 0;
                                 }
                              }
                           )
                     )
               )
         );
      }

      var0.register(var7);
      LiteralArgumentBuilder var9 = (LiteralArgumentBuilder)Commands.literal("factionmoney").requires(var0x -> var0x.hasPermission(2));

      for (String var6 : new String[]{"give", "take", "set"}) {
         var9.then(
            Commands.literal(var6)
               .then(
                  Commands.argument("team", StringArgumentType.word())
                     .suggests((var0x, var1) -> SharedSuggestionProvider.suggest(new String[]{"blue", "red"}, var1))
                     .then(
                        Commands.argument("amount", LongArgumentType.longArg(0L, 2000000000L))
                           .executes(
                              var1 -> {
                                 FLPVTeam var2 = FLPVTeam.parse(StringArgumentType.getString(var1, "team"));
                                 if (var2 != null && var2.isPlayable()) {
                                    long var3 = LongArgumentType.getLong(var1, "amount");
                                    long var5x = FLPVTreasury.dollars(var2);
                                    switch (var6) {
                                       case "give":
                                          FLPVTreasury.addDollars(var2, var3);
                                          break;
                                       case "take":
                                          FLPVTreasury.takeDollars(var2, Math.min(var3, FLPVTreasury.dollars(var2)));
                                          break;
                                       default:
                                          FLPVTreasury.setDollars(var2, var3);
                                    }

                                    FLPVTreasuryLog.record(
                                       var2,
                                       0,
                                       FLPVTreasuryLog.Kind.ADMIN,
                                       ((CommandSourceStack)var1.getSource()).getTextName(),
                                       FLPVTreasury.dollars(var2) - var5x,
                                       0,
                                       "/factionmoney " + var6
                                    );
                                    FLPVTreasury.syncTeam(((CommandSourceStack)var1.getSource()).getServer(), var2);
                                    ((CommandSourceStack)var1.getSource())
                                       .sendSuccess(() -> Component.literal("§a[Казна] " + var2.label() + ": " + FLPVTreasury.dollars(var2) + " $"), true);
                                    return 1;
                                 } else {
                                    ((CommandSourceStack)var1.getSource()).sendFailure(Component.literal("§cУкажите blue или red."));
                                    return 0;
                                 }
                              }
                           )
                     )
               )
         );
      }

      var0.register(var9);
      var0.register(
         (LiteralArgumentBuilder)Commands.literal("donatemoney")
            .then(
               Commands.argument("amount", IntegerArgumentType.integer(1))
                  .executes(var0x -> donateMoney((CommandSourceStack)var0x.getSource(), IntegerArgumentType.getInteger(var0x, "amount")))
            )
      );
   }

   private static int donateMoney(CommandSourceStack var0, int var1) {
      ServerPlayer var2;
      try {
         var2 = var0.getPlayerOrException();
      } catch (Exception var10) {
         var0.sendFailure(Component.literal("Команду может вызывать только игрок."));
         return 0;
      }

      if (!FLPVAuthStorage.isAuthenticated(var2.getUUID())) {
         return 0;
      } else if (!FLPVKpz.isCuffed(var2.getUUID()) && !FLPVKpz.isJailed(var2.getUUID())) {
         FLPVTeam var3 = FLPVTeams.teamOf(var2);
         if (!var3.isPlayable()) {
            var0.sendFailure(Component.literal("§cСначала вступите во фракцию."));
            return 0;
         } else {
            synchronized (FLPVEconomyCommands.class) {
               FLPVUserDataManager.UserData var5 = FLPVUserDataManager.getUserData(var2.getUUID(), var2.getGameProfile().getName());
               if (var5 != null && var5.dollars >= var1) {
                  long var6 = FLPVTreasury.addDollars(var3, var1);
                  if (var6 <= 0L) {
                     var0.sendFailure(Component.literal("§cКазна фракции заполнена."));
                     return 0;
                  } else {
                     var5.dollars -= (int)var6;
                     FLPVUserDataManager.saveUserData(var2.getUUID(), var5);
                     FLPVUserDataManager.triggerSync(var2);
                     FLPVTreasury.syncTeam(var2.server, var3);
                     FLPVTreasuryLog.record(var3, 0, FLPVTreasuryLog.Kind.DEPOSIT, var2.getGameProfile().getName(), var6, 0, "пожертвование");
                     FLPVActionLog.log(
                        FLPVLogTypes.Type.TREASURY_DONATE,
                        var2.getGameProfile().getName(),
                        "Казна " + var3.label(),
                        var2.getGameProfile().getName()
                           + " пожертвовал в казну фракции "
                           + var3.label()
                           + " "
                           + var6
                           + " $ из личного счёта; в казне стало "
                           + FLPVTreasury.dollars(var3)
                           + " $.",
                        var6,
                        "$"
                     );
                     var0.sendSuccess(
                        () -> Component.literal("§a[Казна] Передано в казну фракции: §e" + var6 + " $ §7(теперь " + FLPVTreasury.dollars(var3) + " $)"),
                        false
                     );
                     return 1;
                  }
               } else {
                  var0.sendFailure(Component.literal("§cНедостаточно долларов: у вас " + (var5 == null ? 0 : var5.dollars) + " $."));
                  return 0;
               }
            }
         }
      } else {
         var0.sendFailure(Component.literal("§cЗадержанный (в наручниках или в КПЗ) не распоряжается деньгами."));
         return 0;
      }
   }

   private static void registerAdminTools(CommandDispatcher<CommandSourceStack> var0) {
      var0.register((LiteralArgumentBuilder)npcNode("dummyhelper").requires(var0x -> var0x.hasPermission(2)));
      var0.register((LiteralArgumentBuilder)Commands.literal("helper").executes(var0x -> {
         if (!((CommandSourceStack)var0x.getSource()).isPlayer()) {
            return 0;
         } else {
            FLPVHelperNpc.openWithoutNpc(((CommandSourceStack)var0x.getSource()).getPlayer());
            return 1;
         }
      }));
      var0.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("dummymine").requires(var0x -> var0x.hasPermission(2)))
               .executes(var0x -> FLPVDummyManager.spawnMine((CommandSourceStack)var0x.getSource(), "", "none")))
            .then(
               Commands.argument("name", StringArgumentType.word())
                  .executes(var0x -> FLPVDummyManager.spawnMine((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "name"), "none"))
            )
      );
      var0.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("dummysklad").requires(var0x -> var0x.hasPermission(2)))
               .executes(var0x -> FLPVDummyManager.spawnWarehouseFor((CommandSourceStack)var0x.getSource(), "", "")))
            .then(
               ((RequiredArgumentBuilder)((RequiredArgumentBuilder)Commands.argument("side", StringArgumentType.word())
                        .suggests((var0x, var1x) -> SharedSuggestionProvider.suggest(List.of("red", "blue"), var1x))
                        .executes(
                           var0x -> FLPVDummyManager.spawnWarehouseFor((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "side"), "")
                        ))
                     .then(
                        Commands.literal("unit")
                           .then(
                              ((RequiredArgumentBuilder)unitArg()
                                    .executes(
                                       var0x -> FLPVDummyManager.spawnUnitWarehouse(
                                          (CommandSourceStack)var0x.getSource(),
                                          StringArgumentType.getString(var0x, "side"),
                                          StringArgumentType.getString(var0x, "unit"),
                                          ""
                                       )
                                    ))
                                 .then(
                                    Commands.argument("name", StringArgumentType.word())
                                       .executes(
                                          var0x -> FLPVDummyManager.spawnUnitWarehouse(
                                             (CommandSourceStack)var0x.getSource(),
                                             StringArgumentType.getString(var0x, "side"),
                                             StringArgumentType.getString(var0x, "unit"),
                                             StringArgumentType.getString(var0x, "name")
                                          )
                                       )
                                 )
                           )
                     ))
                  .then(
                     Commands.argument("name", StringArgumentType.word())
                        .executes(
                           var0x -> FLPVDummyManager.spawnWarehouseFor(
                              (CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "side"), StringArgumentType.getString(var0x, "name")
                           )
                        )
                  )
            )
      );
      var0.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("dummyzavod").requires(var0x -> var0x.hasPermission(2)))
               .executes(var0x -> FLPVDummyManager.spawnPlant((CommandSourceStack)var0x.getSource(), "", "")))
            .then(
               ((RequiredArgumentBuilder)Commands.argument("side", StringArgumentType.word())
                     .suggests((var0x, var1x) -> SharedSuggestionProvider.suggest(List.of("red", "blue"), var1x))
                     .executes(var0x -> FLPVDummyManager.spawnPlant((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "side"), "")))
                  .then(
                     Commands.argument("name", StringArgumentType.word())
                        .executes(
                           var0x -> FLPVDummyManager.spawnPlant(
                              (CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "side"), StringArgumentType.getString(var0x, "name")
                           )
                        )
                  )
            )
      );
      var0.register(FLPVGarageCommands.rootZoneNode());
      var0.register((LiteralArgumentBuilder)FLPVFactoryAreas.node("factoryzone").requires(var0x -> var0x.hasPermission(2)));
      LiteralArgumentBuilder var1 = (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                           "factory"
                        )
                        .then(FLPVFactoryAreas.node("area")))
                     .then(
                        ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("testzone")
                                       .then(
                                          ((LiteralArgumentBuilder)Commands.literal("create")
                                                .executes(var0x -> FLPVFactoryPlant.createTestZone((CommandSourceStack)var0x.getSource(), 12)))
                                             .then(
                                                Commands.argument("radius", IntegerArgumentType.integer(4, 60))
                                                   .executes(
                                                      var0x -> FLPVFactoryPlant.createTestZone(
                                                         (CommandSourceStack)var0x.getSource(), IntegerArgumentType.getInteger(var0x, "radius")
                                                      )
                                                   )
                                             )
                                       ))
                                    .then(Commands.literal("remove").executes(var0x -> FLPVFactoryPlant.removeTestZone((CommandSourceStack)var0x.getSource()))))
                                 .then(Commands.literal("info").executes(var0x -> FLPVFactoryPlant.info((CommandSourceStack)var0x.getSource()))))
                              .then(
                                 ((LiteralArgumentBuilder)Commands.literal("damage")
                                       .executes(var0x -> FLPVFactoryPlant.damage((CommandSourceStack)var0x.getSource(), 3)))
                                    .then(
                                       Commands.argument("count", IntegerArgumentType.integer(1, 12))
                                          .executes(
                                             var0x -> FLPVFactoryPlant.damage(
                                                (CommandSourceStack)var0x.getSource(), IntegerArgumentType.getInteger(var0x, "count")
                                             )
                                          )
                                    )
                              ))
                           .then(Commands.literal("repair").executes(var0x -> FLPVFactoryPlant.repairAll((CommandSourceStack)var0x.getSource())))
                     ))
                  .then(machineNode("machine")))
               .then(FLPVDeliveryZones.node()))
            .then(FLPVFactoryCobwebs.node()))
         .then(
            Commands.literal("pending")
               .executes(
                  var0x -> {
                     ((CommandSourceStack)var0x.getSource())
                        .sendSuccess(() -> Component.literal("§e[Завод] Активных заказов: " + FLPVFactoryManager.pendingCount()), false);
                     return 1;
                  }
               )
         );
      LiteralArgumentBuilder var2 = (LiteralArgumentBuilder)Commands.literal("mine")
         .then(
            ((LiteralArgumentBuilder)Commands.literal("spawn")
                  .executes(var0x -> FLPVDummyManager.spawnMine((CommandSourceStack)var0x.getSource(), "", "none")))
               .then(
                  Commands.argument("name", StringArgumentType.word())
                     .executes(var0x -> FLPVDummyManager.spawnMine((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "name"), "none"))
               )
         );
      LiteralArgumentBuilder var3 = (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                     "warehouse"
                  )
                  .then(
                     Commands.literal("spawn")
                        .then(
                           ((RequiredArgumentBuilder)Commands.argument("side", StringArgumentType.word())
                                 .suggests((var0x, var1x) -> SharedSuggestionProvider.suggest(List.of("red", "blue"), var1x))
                                 .executes(
                                    var0x -> FLPVDummyManager.spawnWarehouse(
                                       (CommandSourceStack)var0x.getSource(), "", StringArgumentType.getString(var0x, "side")
                                    )
                                 ))
                              .then(
                                 Commands.argument("name", StringArgumentType.word())
                                    .executes(
                                       var0x -> FLPVDummyManager.spawnWarehouse(
                                          (CommandSourceStack)var0x.getSource(),
                                          StringArgumentType.getString(var0x, "name"),
                                          StringArgumentType.getString(var0x, "side")
                                       )
                                    )
                              )
                        )
                  ))
               .then(
                  Commands.literal("unit")
                     .then(
                        Commands.argument("side", StringArgumentType.word())
                           .suggests((var0x, var1x) -> SharedSuggestionProvider.suggest(List.of("red", "blue"), var1x))
                           .then(
                              ((RequiredArgumentBuilder)unitArg()
                                    .executes(
                                       var0x -> FLPVDummyManager.spawnUnitWarehouse(
                                          (CommandSourceStack)var0x.getSource(),
                                          StringArgumentType.getString(var0x, "side"),
                                          StringArgumentType.getString(var0x, "unit"),
                                          ""
                                       )
                                    ))
                                 .then(
                                    Commands.argument("name", StringArgumentType.word())
                                       .executes(
                                          var0x -> FLPVDummyManager.spawnUnitWarehouse(
                                             (CommandSourceStack)var0x.getSource(),
                                             StringArgumentType.getString(var0x, "side"),
                                             StringArgumentType.getString(var0x, "unit"),
                                             StringArgumentType.getString(var0x, "name")
                                          )
                                       )
                                 )
                           )
                     )
               ))
            .then(
               ((LiteralArgumentBuilder)Commands.literal("pmc")
                     .executes(var0x -> FLPVDummyManager.spawnPmcWarehouse((CommandSourceStack)var0x.getSource(), "")))
                  .then(
                     Commands.argument("name", StringArgumentType.word())
                        .executes(
                           var0x -> FLPVDummyManager.spawnPmcWarehouse((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "name"))
                        )
                  )
            ))
         .then(
            Commands.literal("list")
               .executes(
                  var0x -> {
                     for (FLPVTeam var4x : new FLPVTeam[]{FLPVTeam.RED, FLPVTeam.BLUE}) {
                        List<FLPVWarehouse.Entry> var5x = FLPVWarehouse.entries(var4x);
                        long var6 = 0L;

                        for (FLPVWarehouse.Entry var9 : var5x) {
                           var6 += var9.count;
                        }

                        long var10 = var6;
                        ((CommandSourceStack)var0x.getSource())
                           .sendSuccess(
                              () -> Component.literal(
                                 "§b[Склад] §f"
                                    + var4x.label()
                                    + "§7: позиций "
                                    + var5x.size()
                                    + " из "
                                    + FLPVWarehouse.config().maxEntries
                                    + ", предметов "
                                    + var10
                              ),
                              false
                           );
                     }

                     return 1;
                  }
               )
         );
      LiteralArgumentBuilder var4 = (LiteralArgumentBuilder)Commands.literal("helper").then(npcNode("spawn"));
      LiteralArgumentBuilder var5 = (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("ore")
                  .then(
                     Commands.literal("add")
                        .then(
                           ((RequiredArgumentBuilder)((RequiredArgumentBuilder)Commands.argument("type", StringArgumentType.word())
                                    .suggests((var0x, var1x) -> SharedSuggestionProvider.suggest(FLPVOreNodes.TYPES.keySet(), var1x))
                                    .executes(var0x -> addOre((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "type"), 90)))
                                 .then(
                                    Commands.argument("respawnSeconds", IntegerArgumentType.integer(10, 3600))
                                       .executes(
                                          var0x -> addOre(
                                             (CommandSourceStack)var0x.getSource(),
                                             StringArgumentType.getString(var0x, "type"),
                                             IntegerArgumentType.getInteger(var0x, "respawnSeconds")
                                          )
                                       )
                                 ))
                              .then(
                                 ((RequiredArgumentBuilder)Commands.argument("pos", BlockPosArgument.blockPos())
                                       .executes(
                                          var0x -> addOreAt(
                                             (CommandSourceStack)var0x.getSource(),
                                             StringArgumentType.getString(var0x, "type"),
                                             BlockPosArgument.getLoadedBlockPos(var0x, "pos"),
                                             90
                                          )
                                       ))
                                    .then(
                                       Commands.argument("respawnSeconds", IntegerArgumentType.integer(10, 3600))
                                          .executes(
                                             var0x -> addOreAt(
                                                (CommandSourceStack)var0x.getSource(),
                                                StringArgumentType.getString(var0x, "type"),
                                                BlockPosArgument.getLoadedBlockPos(var0x, "pos"),
                                                IntegerArgumentType.getInteger(var0x, "respawnSeconds")
                                             )
                                          )
                                    )
                              )
                        )
                  ))
               .then(Commands.literal("remove").executes(var0x -> removeOre((CommandSourceStack)var0x.getSource()))))
            .then(
               Commands.literal("list")
                  .executes(
                     var0x -> {
                        List<FLPVOreNodes.Node> var1x = FLPVOreNodes.list();
                        ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal("§e[Жилы] Всего: " + var1x.size()), false);

                        for (FLPVOreNodes.Node var3x : var1x) {
                           ((CommandSourceStack)var0x.getSource())
                              .sendSuccess(
                                 () -> Component.literal(
                                    "§7- §f"
                                       + var3x.type
                                       + " §7["
                                       + var3x.x
                                       + " "
                                       + var3x.y
                                       + " "
                                       + var3x.z
                                       + "] "
                                       + var3x.dim
                                       + (var3x.depletedUntil > 0L ? " §c(истощена)" : "")
                                 ),
                                 false
                              );
                        }

                        return var1x.size();
                     }
                  )
            ))
         .then(
            Commands.literal("types")
               .executes(
                  var0x -> {
                     for (FLPVOreNodes.OreType var2x : FLPVOreNodes.TYPES.values()) {
                        ((CommandSourceStack)var0x.getSource())
                           .sendSuccess(
                              () -> Component.literal(
                                 "§7- §f"
                                    + var2x.id()
                                    + " §7— "
                                    + var2x.title()
                                    + ": блок «"
                                    + var2x.blockId()
                                    + "», бонус "
                                    + var2x.materials()
                                    + " троф., ударов "
                                    + var2x.strikes()
                              ),
                              false
                           );
                     }

                     return 1;
                  }
               )
         );
      var0.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                    "fp"
                                 )
                                 .requires(var0x -> var0x.hasPermission(2)))
                              .then(var1))
                           .then(var2))
                        .then(var3))
                     .then(var4))
                  .then(
                     Commands.literal("npcside")
                        .then(
                           Commands.argument("side", StringArgumentType.word())
                              .suggests((var0x, var1x) -> SharedSuggestionProvider.suggest(List.of("red", "blue", "none"), var1x))
                              .executes(
                                 var0x -> FLPVDummyManager.setNearestSide((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "side"))
                              )
                        )
                  ))
               .then(var5))
            .then(machineNode("machine"))
      );
      var0.register((LiteralArgumentBuilder)machineNode("machine").requires(var0x -> var0x.hasPermission(2)));
      var0.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("dummymachine").requires(var0x -> var0x.hasPermission(2)))
               .executes(var0x -> FLPVFactoryPlant.createMachine((CommandSourceStack)var0x.getSource(), "")))
            .then(
               Commands.argument("name", StringArgumentType.word())
                  .executes(var0x -> FLPVFactoryPlant.createMachine((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "name")))
            )
      );
   }

   private static RequiredArgumentBuilder<CommandSourceStack, String> unitArg() {
      return Commands.argument("unit", StringArgumentType.word())
         .suggests((var0, var1) -> SharedSuggestionProvider.suggest(List.of("sb", "rb", "lb", "vs", "tb", "vp"), var1));
   }

   public static LiteralArgumentBuilder<CommandSourceStack> npcNode(String var0) {
      return (LiteralArgumentBuilder<CommandSourceStack>)((LiteralArgumentBuilder)Commands.literal(var0)
            .executes(var0x -> FLPVDummyManager.spawnWithSide((CommandSourceStack)var0x.getSource(), "", "")))
         .then(
            ((RequiredArgumentBuilder)Commands.argument("name", StringArgumentType.word())
                  .suggests((var0x, var1) -> SharedSuggestionProvider.suggest(List.of("red", "blue"), var1))
                  .executes(var0x -> FLPVDummyManager.spawnWithSide((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "name"), "")))
               .then(
                  Commands.argument("side", StringArgumentType.word())
                     .suggests((var0x, var1) -> SharedSuggestionProvider.suggest(List.of("red", "blue", "none"), var1))
                     .executes(
                        var0x -> FLPVDummyManager.spawnWithSide(
                           (CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "name"), StringArgumentType.getString(var0x, "side")
                        )
                     )
               )
         );
   }

   private static LiteralArgumentBuilder<CommandSourceStack> machineNode(String var0) {
      LiteralArgumentBuilder var1 = Commands.literal(var0);

      for (String var5 : new String[]{"place", "create", "add", "set"}) {
         var1.then(
            ((LiteralArgumentBuilder)Commands.literal(var5).executes(var0x -> FLPVFactoryPlant.createMachine((CommandSourceStack)var0x.getSource(), "")))
               .then(
                  Commands.argument("name", StringArgumentType.word())
                     .executes(var0x -> FLPVFactoryPlant.createMachine((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "name")))
               )
         );
      }

      var1.then(
         ((LiteralArgumentBuilder)Commands.literal("remove").executes(var0x -> FLPVFactoryPlant.removeMachine((CommandSourceStack)var0x.getSource())))
            .then(
               Commands.argument("id", IntegerArgumentType.integer(0))
                  .executes(var0x -> FLPVFactoryPlant.removeMachineById((CommandSourceStack)var0x.getSource(), IntegerArgumentType.getInteger(var0x, "id")))
            )
      );
      var1.then(Commands.literal("list").executes(var0x -> FLPVFactoryPlant.listMachines((CommandSourceStack)var0x.getSource())));
      var1.then(
         ((LiteralArgumentBuilder)Commands.literal("model").executes(var0x -> FLPVFactoryPlant.modelMachines((CommandSourceStack)var0x.getSource(), false)))
            .then(Commands.literal("all").executes(var0x -> FLPVFactoryPlant.modelMachines((CommandSourceStack)var0x.getSource(), true)))
      );
      var1.then(Commands.literal("turn").executes(var0x -> FLPVFactoryPlant.turnMachine((CommandSourceStack)var0x.getSource())));
      return var1;
   }

   private static int addOre(CommandSourceStack var0, String var1, int var2) {
      ServerPlayer var3;
      try {
         var3 = var0.getPlayerOrException();
      } catch (Exception var6) {
         var0.sendFailure(Component.literal("Команду может вызывать только игрок."));
         return 0;
      }

      HitResult var4 = var3.pick(6.0, 0.0F, false);
      if (var4 instanceof BlockHitResult var5 && var4.getType() == Type.BLOCK) {
         return addOreAt(var0, var1, var5.getBlockPos(), var2);
      } else {
         var0.sendFailure(Component.literal("§cНаведите прицел на блок руды (до 6 блоков)."));
         return 0;
      }
   }

   private static int addOreAt(CommandSourceStack var0, String var1, BlockPos var2, int var3) {
      if (!FLPVOreNodes.addNode(var0.getLevel(), var2, var1, var3)) {
         var0.sendFailure(Component.literal("§cНеизвестный тип жилы. Типы: coal (уголь), iron (железо), gold (золото); список: /fp ore types"));
         return 0;
      } else {
         var0.sendSuccess(
            () -> Component.literal(
               "§a[Жилы] На месте ["
                  + var2.getX()
                  + " "
                  + var2.getY()
                  + " "
                  + var2.getZ()
                  + "] поставлена жила «"
                  + var1
                  + "» (на вид обычная руда). Добыча: ПКМ киркой (игра 20–30 секунд), потом жила пустая и возвращается через "
                  + Math.max(var3, 600)
                  + " с."
            ),
            true
         );
         return 1;
      }
   }

   private static int removeOre(CommandSourceStack var0) {
      ServerPlayer var1;
      try {
         var1 = var0.getPlayerOrException();
      } catch (Exception var4) {
         var0.sendFailure(Component.literal("Команду может вызывать только игрок."));
         return 0;
      }

      HitResult var2 = var1.pick(6.0, 0.0F, false);
      if (var2 instanceof BlockHitResult var3 && var2.getType() == Type.BLOCK && FLPVOreNodes.removeNode(var1.serverLevel(), var3.getBlockPos())) {
         var0.sendSuccess(() -> Component.literal("§a[Жилы] Жила удалена, блок восстановлен."), true);
         return 1;
      } else {
         var0.sendFailure(Component.literal("§cЭто не жила."));
         return 0;
      }
   }
}
