package com.flpv.haul;

import com.flpv.apps.FLPVPlayerIds;
import com.flpv.data.FLPVTeam;
import com.flpv.economy.FLPVJobIncome;
import com.flpv.entity.FLPVCrateEntity;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.List;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

public final class FLPVHaulCommands {
   private FLPVHaulCommands() {
   }

   private static FLPVTeam side(String var0) {
      String var1 = var0 == null ? "" : var0.toLowerCase();

      return switch (var1) {
         case "red" -> FLPVTeam.RED;
         case "blue" -> FLPVTeam.BLUE;
         default -> FLPVTeam.NONE;
      };
   }

   private static int spawn(CommandSourceStack var0, int var1, int var2, String var3, boolean var4) throws CommandSyntaxException {
      ServerPlayer var5 = var0.getPlayerOrException();
      ServerLevel var6 = var5.serverLevel();
      Vec3 var7 = Vec3.directionFromRotation(0.0F, var5.getYRot());
      FLPVCrateEntity var8 = FLPVHaul.spawn(
         var6, var5.position().add(var7.scale(2.0)).add(0.0, 0.2, 0.0), var1, var2 < 0 ? FLPVHaul.capacityOf(var1) : var2, side(var3), var4, false
      );
      if (var8 == null) {
         var0.sendFailure(Component.literal("§c[Груз] Ящиков в мире уже слишком много (лимит в config/flpv/haul.json)."));
         return 0;
      } else {
         var0.sendSuccess(
            () -> Component.literal(
               "§a[Груз] Ящик " + var1 + ": " + var8.getMaterials() + " троф., сторона " + var8.getSide().configName() + (var4 ? ", закрыт." : ".")
            ),
            true
         );
         return 1;
      }
   }

   private static int addPoint(CommandSourceStack var0, int var1, String var2) throws CommandSyntaxException {
      ServerPlayer var3 = var0.getPlayerOrException();
      FLPVHaul.Point var4 = FLPVHaul.addPoint(var3.serverLevel(), var3.position().add(0.0, 0.1, 0.0), var1, var2);
      var0.sendSuccess(
         () -> Component.literal(
            "§a[Груз] Точка №"
               + var4.id
               + " добавлена: лут-ящик появится здесь в ближайший PAY DAY (каждый PAY DAY активны 70 % точек, выбор случайный); забранный ящик вернётся тоже только в PAY DAY."
         ),
         true
      );
      return 1;
   }

   private static int supply(CommandSourceStack var0, String var1, int var2) throws CommandSyntaxException {
      ServerPlayer var3 = var0.getPlayerOrException();
      FLPVTeam var4 = side(var1);
      if (!var4.isPlayable()) {
         var0.sendFailure(Component.literal("§c[Груз] Сторона: red или blue."));
         return 0;
      } else {
         FLPVCrateEntity var5 = FLPVHaul.spawnSupply(var3.serverLevel(), var3.position().add(0.0, 0.2, 0.0), var4, var2);
         return var5 == null ? 0 : 1;
      }
   }

   private static int status(CommandSourceStack var0, ServerPlayer var1) {
      FLPVHaul.Config var2 = FLPVHaul.config();
      String var3 = FLPVCrateEarnings.unlimited()
         ? "лимит выключен (crateHourlyCap = 0)"
         : "лимит "
            + FLPVCrateEarnings.cap(null)
            + " в час на игрока (crateHourlyCap "
            + var2.crateHourlyCap
            + " × jobIncomeFactor "
            + FLPVJobIncome.factor()
            + ", ЧВК ×1.5)";
      if (var1 != null) {
         long var10 = FLPVCrateEarnings.used(var1.getUUID());
         long var11 = FLPVCrateEarnings.cap(var1);
         double var12 = FLPVCrateEarnings.crateMultiplier(var1);
         var0.sendSuccess(
            () -> Component.literal(
               "§e[Груз] "
                  + var1.getGameProfile().getName()
                  + ": "
                  + (
                     FLPVCrateEarnings.unlimited()
                        ? "лимит выключен, за час сдано на " + var10
                        : "за час " + var10 + "/" + var11 + ", осталось " + Math.max(0L, var11 - var10)
                  )
                  + (var12 != 1.0 ? ", множитель ×" + var12 : "")
                  + (
                     FLPVCrateEarnings.endsAt(var1.getUUID()) == 0L
                        ? ", час ещё не начат (откроется первой оплаченной сдачей)"
                        : ", до нового часа " + FLPVCrateEarnings.minutesLeft(var1.getUUID()) + " мин"
                  )
            ),
            false
         );
         return (int)Math.min(2147483647L, var10);
      } else {
         var0.sendSuccess(
            () -> Component.literal(
               "§e[Груз] Ящики: "
                  + var3
                  + ", трофей = "
                  + FLPVCrateEarnings.materialValue()
                  + " $. Награда за ящик tier 1 / 2 / 3: игроку "
                  + var2.deliverDollars[0]
                  + " / "
                  + var2.deliverDollars[1]
                  + " / "
                  + var2.deliverDollars[2]
                  + " $ и "
                  + var2.deliverMaterials[0]
                  + " / "
                  + var2.deliverMaterials[1]
                  + " / "
                  + var2.deliverMaterials[2]
                  + " троф., казне "
                  + var2.deliverFactionMaterials[0]
                  + " / "
                  + var2.deliverFactionMaterials[1]
                  + " / "
                  + var2.deliverFactionMaterials[2]
                  + " троф. (до множителя работ)."
            ),
            false
         );
         List<Object[]> var4 = FLPVCrateEarnings.active();
         var0.sendSuccess(() -> Component.literal("§7Сейчас идёт час у игроков: " + var4.size()), false);

         for (Object[] var6 : var4) {
            UUID var7 = (UUID)var6[0];
            String var8 = FLPVPlayerIds.nameOf(var7);
            var0.sendSuccess(
               () -> Component.literal(
                  "§7- §f"
                     + (var8 == null ? var7.toString().substring(0, 8) : var8)
                     + " §7"
                     + var6[1]
                     + ", до нового часа "
                     + FLPVCrateEarnings.minutesLeft(var7)
                     + " мин"
               ),
               false
            );
         }

         return var4.size();
      }
   }

   public static void register(CommandDispatcher<CommandSourceStack> var0) {
      String[] var1 = new String[]{"red", "blue", "none"};
      var0.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                          "crate"
                                       )
                                       .requires(var0x -> var0x.hasPermission(2)))
                                    .then(
                                       Commands.literal("spawn")
                                          .then(
                                             ((RequiredArgumentBuilder)Commands.argument("tier", IntegerArgumentType.integer(1, 3))
                                                   .executes(
                                                      var0x -> spawn(
                                                         (CommandSourceStack)var0x.getSource(),
                                                         IntegerArgumentType.getInteger(var0x, "tier"),
                                                         -1,
                                                         "none",
                                                         false
                                                      )
                                                   ))
                                                .then(
                                                   ((RequiredArgumentBuilder)Commands.argument("materials", IntegerArgumentType.integer(0, 100000))
                                                         .executes(
                                                            var0x -> spawn(
                                                               (CommandSourceStack)var0x.getSource(),
                                                               IntegerArgumentType.getInteger(var0x, "tier"),
                                                               IntegerArgumentType.getInteger(var0x, "materials"),
                                                               "none",
                                                               false
                                                            )
                                                         ))
                                                      .then(
                                                         ((RequiredArgumentBuilder)Commands.argument("side", StringArgumentType.word())
                                                               .suggests((var1x, var2) -> SharedSuggestionProvider.suggest(var1, var2))
                                                               .executes(
                                                                  var0x -> spawn(
                                                                     (CommandSourceStack)var0x.getSource(),
                                                                     IntegerArgumentType.getInteger(var0x, "tier"),
                                                                     IntegerArgumentType.getInteger(var0x, "materials"),
                                                                     StringArgumentType.getString(var0x, "side"),
                                                                     false
                                                                  )
                                                               ))
                                                            .then(
                                                               Commands.literal("locked")
                                                                  .executes(
                                                                     var0x -> spawn(
                                                                        (CommandSourceStack)var0x.getSource(),
                                                                        IntegerArgumentType.getInteger(var0x, "tier"),
                                                                        IntegerArgumentType.getInteger(var0x, "materials"),
                                                                        StringArgumentType.getString(var0x, "side"),
                                                                        true
                                                                     )
                                                                  )
                                                            )
                                                      )
                                                )
                                          )
                                    ))
                                 .then(
                                    Commands.literal("supply")
                                       .then(
                                          Commands.argument("side", StringArgumentType.word())
                                             .suggests((var0x, var1x) -> SharedSuggestionProvider.suggest(new String[]{"red", "blue"}, var1x))
                                             .then(
                                                Commands.argument("tier", IntegerArgumentType.integer(1, 3))
                                                   .executes(
                                                      var0x -> supply(
                                                         (CommandSourceStack)var0x.getSource(),
                                                         StringArgumentType.getString(var0x, "side"),
                                                         IntegerArgumentType.getInteger(var0x, "tier")
                                                      )
                                                   )
                                             )
                                       )
                                 ))
                              .then(
                                 ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("point")
                                          .then(
                                             ((LiteralArgumentBuilder)Commands.literal("add")
                                                   .executes(var0x -> addPoint((CommandSourceStack)var0x.getSource(), 0, "any")))
                                                .then(
                                                   ((RequiredArgumentBuilder)Commands.argument("tier", IntegerArgumentType.integer(0, 3))
                                                         .executes(
                                                            var0x -> addPoint(
                                                               (CommandSourceStack)var0x.getSource(), IntegerArgumentType.getInteger(var0x, "tier"), "any"
                                                            )
                                                         ))
                                                      .then(
                                                         Commands.argument("side", StringArgumentType.word())
                                                            .suggests(
                                                               (var0x, var1x) -> SharedSuggestionProvider.suggest(new String[]{"any", "red", "blue"}, var1x)
                                                            )
                                                            .executes(
                                                               var0x -> addPoint(
                                                                  (CommandSourceStack)var0x.getSource(),
                                                                  IntegerArgumentType.getInteger(var0x, "tier"),
                                                                  StringArgumentType.getString(var0x, "side")
                                                               )
                                                            )
                                                      )
                                                )
                                          ))
                                       .then(Commands.literal("remove").then(Commands.argument("id", IntegerArgumentType.integer(1)).executes(var0x -> {
                                          boolean var1x = FLPVHaul.removePoint(IntegerArgumentType.getInteger(var0x, "id"));
                                          if (var1x) {
                                             ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal("§a[Груз] Точка удалена."), true);
                                          } else {
                                             ((CommandSourceStack)var0x.getSource()).sendFailure(Component.literal("§c[Груз] Нет такой точки."));
                                          }

                                          return var1x ? 1 : 0;
                                       }))))
                                    .then(
                                       Commands.literal("list")
                                          .executes(
                                             var0x -> {
                                                List<FLPVHaul.Point> var1x = FLPVHaul.points();
                                                ((CommandSourceStack)var0x.getSource())
                                                   .sendSuccess(() -> Component.literal("§e[Груз] Точек лут-ящиков: " + var1x.size()), false);

                                                for (FLPVHaul.Point var3 : var1x) {
                                                   ((CommandSourceStack)var0x.getSource())
                                                      .sendSuccess(
                                                         () -> Component.literal(
                                                            "§7№"
                                                               + var3.id
                                                               + " §f"
                                                               + (int)var3.x
                                                               + " "
                                                               + (int)var3.y
                                                               + " "
                                                               + (int)var3.z
                                                               + " §7размер "
                                                               + (var3.tier == 0 ? "случайный" : var3.tier)
                                                               + ", сторона "
                                                               + var3.side
                                                               + ", через "
                                                               + var3.respawnSeconds
                                                               + " с"
                                                         ),
                                                         false
                                                      );
                                                }

                                                return var1x.size();
                                             }
                                          )
                                    )
                              ))
                           .then(
                              Commands.literal("list")
                                 .executes(
                                    var0x -> {
                                       int var1x = 0;
                                       int var2 = 0;
                                       int var3 = 0;
                                       List<FLPVCrateEntity> var4 = FLPVHaul.crates();

                                       for (FLPVCrateEntity var6 : var4) {
                                          if (var6.isLocked()) {
                                             var1x++;
                                          }

                                          if (var6.getCarrierId() >= 0) {
                                             var2++;
                                          }

                                          if (var6.getVehicleId() >= 0) {
                                             var3++;
                                          }
                                       }

                                       int var9 = var4.size();
                                       int var10 = var1x;
                                       int var7 = var2;
                                       int var8 = var3;
                                       ((CommandSourceStack)var0x.getSource())
                                          .sendSuccess(
                                             () -> Component.literal(
                                                "§e[Груз] Ящиков: " + var9 + " (закрытых " + var10 + ", в руках " + var7 + ", в кузовах " + var8 + ")"
                                             ),
                                             false
                                          );
                                       return var9;
                                    }
                                 )
                           ))
                        .then(Commands.literal("clear").executes(var0x -> {
                           int var1x = 0;

                           for (FLPVCrateEntity var3 : FLPVHaul.crates()) {
                              var3.discard();
                              var1x++;
                           }

                           int var4 = var1x;
                           ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal("§a[Груз] Убрано ящиков: " + var4), true);
                           return var4;
                        })))
                     .then(Commands.literal("reload").executes(var0x -> {
                        FLPVHaul.reloadConfig();
                        ((CommandSourceStack)var0x.getSource())
                           .sendSuccess(() -> Component.literal("§a[Груз] Настройки перечитаны из config/flpv/haul.json."), true);
                        return 1;
                     })))
                  .then(
                     ((LiteralArgumentBuilder)Commands.literal("status").executes(var0x -> status((CommandSourceStack)var0x.getSource(), null)))
                        .then(
                           Commands.argument("player", EntityArgument.player())
                              .executes(var0x -> status((CommandSourceStack)var0x.getSource(), EntityArgument.getPlayer(var0x, "player")))
                        )
                  ))
               .then(
                  Commands.literal("limit")
                     .then(
                        Commands.literal("reset")
                           .then(
                              Commands.argument("player", EntityArgument.player())
                                 .executes(
                                    var0x -> {
                                       ServerPlayer var1x = EntityArgument.getPlayer(var0x, "player");
                                       boolean var2 = FLPVCrateEarnings.reset(var1x.getUUID());
                                       ((CommandSourceStack)var0x.getSource())
                                          .sendSuccess(
                                             () -> Component.literal(
                                                "§a[Груз] Счётчик ящиков за час у " + var1x.getGameProfile().getName() + (var2 ? " обнулён." : " и так был пуст.")
                                             ),
                                             true
                                          );
                                       return 1;
                                    }
                                 )
                           )
                     )
               ))
            .then(
               ((LiteralArgumentBuilder)Commands.literal("hackwindow").then(Commands.literal("always").executes(var0x -> {
                     FLPVHaul.config().enemyHackAnytime = true;
                     FLPVHaul.saveConfig();
                     ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal("§a[Груз] Враги могут взламывать в любое время."), true);
                     return 1;
                  })))
                  .then(
                     Commands.literal("msk")
                        .executes(
                           var0x -> {
                              FLPVHaul.config().enemyHackAnytime = false;
                              FLPVHaul.saveConfig();
                              ((CommandSourceStack)var0x.getSource())
                                 .sendSuccess(
                                    () -> Component.literal(
                                       "§a[Груз] Враги взламывают только в окне "
                                          + FLPVHaul.config().enemyHackFromHourMsk
                                          + ":00-"
                                          + FLPVHaul.config().enemyHackToHourMsk
                                          + ":00 МСК."
                                    ),
                                    true
                                 );
                              return 1;
                           }
                        )
                  )
            )
      );
   }
}
