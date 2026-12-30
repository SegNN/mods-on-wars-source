package com.flpv.economy;

import com.flpv.data.FLPVTeam;
import com.flpv.donate.FLPVDonate;
import com.flpv.donate.FLPVGearKeep;
import com.flpv.donate.FLPVRentPass;
import com.flpv.hangar.FLPVHangar;
import com.flpv.hangar.FLPVVehicleClass;
import com.flpv.org.FLPVOrgResearch;
import com.flpv.org.FLPVOrgs;
import com.flpv.server.FLPVUserDataManager;
import com.fpsvo.campaign.SvoPhases;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class FLPVResearchCommands {
   private static final String[] SIDES = new String[]{"red", "blue"};
   private static final String[] CLOSE = new String[]{"red", "blue", "all"};
   private static final String[] CLASSES = new String[]{"light", "heavy", "air", "auto"};
   private static final String[] STATUSES = new String[]{"sso", "pmc", "unit", "gear", "toyota"};

   private FLPVResearchCommands() {
   }

   private static int fail(CommandSourceStack var0, String var1) {
      var0.sendFailure(Component.literal("§c" + var1));
      return 0;
   }

   private static int ok(CommandSourceStack var0, String var1) {
      var0.sendSuccess(() -> Component.literal("§a" + var1), true);
      return 1;
   }

   private static FLPVTeam side(String var0) {
      FLPVTeam var1 = FLPVTeam.parse(var0);
      return var1 != null && var1.isPlayable() ? var1 : null;
   }

   public static void attach(LiteralArgumentBuilder<CommandSourceStack> var0) {
      var0.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                                "research"
                                             )
                                             .then(Commands.literal("status").executes(var0x -> status((CommandSourceStack)var0x.getSource()))))
                                          .then(Commands.literal("attachments").executes(var0x -> {
                                             for (String var2 : FLPVAttachmentTree.report()) {
                                                ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal("§7" + var2), false);
                                             }

                                             return 1;
                                          })))
                                       .then(
                                          ((LiteralArgumentBuilder)Commands.literal("rollback")
                                                .executes(
                                                   var0x -> fail(
                                                      (CommandSourceStack)var0x.getSource(),
                                                      "Закроет всё изученное у сторон, ЧВК, ССО и личную технику игроков, обнулит трофеи. Подтвердите: /fp research rollback confirm"
                                                   )
                                                ))
                                             .then(
                                                Commands.literal("confirm")
                                                   .executes(
                                                      var0x -> {
                                                         int[] var1 = FLPVResearch.rollbackAll();
                                                         return ok(
                                                            (CommandSourceStack)var0x.getSource(),
                                                            "[Прокачка] Откат: у сторон закрыто "
                                                               + var1[0]
                                                               + ", у ЧВК/ССО "
                                                               + var1[1]
                                                               + ", личная техника снята у "
                                                               + var1[2]
                                                               + " игроков; трофеи 0."
                                                         );
                                                      }
                                                   )
                                             )
                                       ))
                                    .then(Commands.literal("on").executes(var0x -> toggle((CommandSourceStack)var0x.getSource(), true))))
                                 .then(Commands.literal("off").executes(var0x -> toggle((CommandSourceStack)var0x.getSource(), false))))
                              .then(
                                 ((LiteralArgumentBuilder)Commands.literal("weaponlock")
                                       .then(Commands.literal("on").executes(var0x -> weaponLock((CommandSourceStack)var0x.getSource(), true))))
                                    .then(Commands.literal("off").executes(var0x -> weaponLock((CommandSourceStack)var0x.getSource(), false)))
                              ))
                           .then(
                              Commands.literal("open")
                                 .then(
                                    Commands.argument("side", StringArgumentType.word())
                                       .suggests((var0x, var1) -> SharedSuggestionProvider.suggest(SIDES, var1))
                                       .then(
                                          Commands.argument("what", StringArgumentType.greedyString())
                                             .executes(
                                                var0x -> open(
                                                   (CommandSourceStack)var0x.getSource(),
                                                   StringArgumentType.getString(var0x, "side"),
                                                   StringArgumentType.getString(var0x, "what")
                                                )
                                             )
                                       )
                                 )
                           ))
                        .then(Commands.literal("early").executes(var0x -> early((CommandSourceStack)var0x.getSource()))))
                     .then(
                        Commands.literal("close")
                           .then(
                              Commands.argument("side", StringArgumentType.word())
                                 .suggests((var0x, var1) -> SharedSuggestionProvider.suggest(CLOSE, var1))
                                 .then(
                                    Commands.argument("what", StringArgumentType.greedyString())
                                       .executes(
                                          var0x -> close(
                                             (CommandSourceStack)var0x.getSource(),
                                             StringArgumentType.getString(var0x, "side"),
                                             StringArgumentType.getString(var0x, "what")
                                          )
                                       )
                                 )
                           )
                     ))
                  .then(
                     Commands.literal("reset")
                        .then(
                           Commands.argument("side", StringArgumentType.word())
                              .suggests((var0x, var1) -> SharedSuggestionProvider.suggest(SIDES, var1))
                              .executes(var0x -> reset((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "side")))
                        )
                  ))
               .then(
                  Commands.literal("givepoints")
                     .then(
                        Commands.argument("side", StringArgumentType.word())
                           .suggests((var0x, var1) -> SharedSuggestionProvider.suggest(SIDES, var1))
                           .then(
                              Commands.argument("amount", IntegerArgumentType.integer(-100000, 100000))
                                 .executes(
                                    var0x -> givePoints(
                                       (CommandSourceStack)var0x.getSource(),
                                       StringArgumentType.getString(var0x, "side"),
                                       IntegerArgumentType.getInteger(var0x, "amount")
                                    )
                                 )
                           )
                     )
               ))
            .then(
               Commands.literal("points")
                  .then(
                     Commands.argument("side", StringArgumentType.word())
                        .suggests((var0x, var1) -> SharedSuggestionProvider.suggest(SIDES, var1))
                        .then(
                           Commands.argument("value", IntegerArgumentType.integer(0))
                              .executes(
                                 var0x -> points(
                                    (CommandSourceStack)var0x.getSource(),
                                    StringArgumentType.getString(var0x, "side"),
                                    IntegerArgumentType.getInteger(var0x, "value")
                                 )
                              )
                        )
                  )
            )
      );
      var0.then(
         Commands.literal("vehicleclass")
            .then(
               Commands.argument("registry", StringArgumentType.word())
                  .then(
                     Commands.argument("class", StringArgumentType.word())
                        .suggests((var0x, var1) -> SharedSuggestionProvider.suggest(CLASSES, var1))
                        .executes(
                           var0x -> vehicleClass(
                              (CommandSourceStack)var0x.getSource(),
                              StringArgumentType.getString(var0x, "registry"),
                              StringArgumentType.getString(var0x, "class")
                           )
                        )
                  )
            )
      );
      var0.then(
         ((LiteralArgumentBuilder)Commands.literal("donate")
               .then(
                  Commands.literal("give")
                     .then(
                        Commands.argument("player", EntityArgument.player())
                           .then(
                              Commands.argument("what", StringArgumentType.word())
                                 .suggests((var0x, var1) -> SharedSuggestionProvider.suggest(STATUSES, var1))
                                 .executes(
                                    var0x -> donate(
                                       (CommandSourceStack)var0x.getSource(),
                                       EntityArgument.getPlayer(var0x, "player"),
                                       StringArgumentType.getString(var0x, "what"),
                                       true
                                    )
                                 )
                           )
                     )
               ))
            .then(
               Commands.literal("take")
                  .then(
                     Commands.argument("player", EntityArgument.player())
                        .then(
                           Commands.argument("what", StringArgumentType.word())
                              .suggests((var0x, var1) -> SharedSuggestionProvider.suggest(STATUSES, var1))
                              .executes(
                                 var0x -> donate(
                                    (CommandSourceStack)var0x.getSource(),
                                    EntityArgument.getPlayer(var0x, "player"),
                                    StringArgumentType.getString(var0x, "what"),
                                    false
                                 )
                              )
                        )
                  )
            )
      );
   }

   private static int status(CommandSourceStack var0) {
      FLPVResearch.Config var1 = FLPVResearch.config();
      StringBuilder var2 = new StringBuilder("§6[Прокачка] §f" + (var1.enabled ? "включена" : "выключена (всё открыто)"));

      for (FLPVTeam var6 : new FLPVTeam[]{FLPVTeam.RED, FLPVTeam.BLUE}) {
         List<FLPVResearch.Node> var7 = FLPVResearch.nodes(var6);
         int var8 = 0;
         int var9 = 0;

         for (FLPVResearch.Node var11 : var7) {
            if (!var11.free()) {
               var9++;
               if (FLPVResearch.isOpen(var6, var11.key())) {
                  var8++;
               }
            }
         }

         var2.append("\n§7")
            .append(var6.label())
            .append(": §fтрофеев в фонде ")
            .append(FLPVResearch.points(var6))
            .append(", открыто ")
            .append(var8)
            .append(" из ")
            .append(var9);
      }

      var2.append("\n§7Неизученное оружие своей стороны: §f")
         .append(var1.blockUnresearchedUse ? "нельзя применять" : "можно применять")
         .append(" §7(/fp research weaponlock on|off)");
      var2.append("\n§7Настройки: config/flpv/research.json (цены, что бесплатно сразу, очки за бой).");
      var0.sendSuccess(() -> Component.literal(var2.toString()), false);
      return 1;
   }

   private static int toggle(CommandSourceStack var0, boolean var1) {
      FLPVResearch.setEnabled(var1);
      return ok(var0, "[Прокачка] " + (var1 ? "включена: закрытое нужно изучить в КПК (Фракции, Прокачка)." : "выключена: всё доступно сразу."));
   }

   private static int weaponLock(CommandSourceStack var0, boolean var1) {
      FLPVResearch.setBlockUnresearchedUse(var1);
      return ok(
         var0,
         "[Прокачка] неизученное оружие своей стороны " + (var1 ? "нельзя применять (вражеское трофейное можно)." : "можно применять: закрыта только покупка.")
      );
   }

   private static int open(CommandSourceStack var0, String var1, String var2) {
      FLPVTeam var3 = side(var1);
      if (var3 == null) {
         return fail(var0, "Сторона: red или blue");
      } else {
         String var4 = var2.trim().toLowerCase(Locale.ROOT);
         if (!var4.equals("all") && !var4.equals("все") && !var4.equals("всё")) {
            for (FLPVResearch.Node var6 : FLPVResearch.nodes(var3)) {
               if (var6.name().toLowerCase(Locale.ROOT).contains(var4) || var6.key().contains(var4)) {
                  if (var6.free()) {
                     return fail(var0, "«" + var6.name() + "» и так открыто с самого начала");
                  } else {
                     return FLPVResearch.open(var3, var6.key())
                        ? ok(var0, "[Прокачка] " + var3.label() + ": открыто «" + var6.name() + "»")
                        : fail(var0, "«" + var6.name() + "» уже открыто");
                  }
               }
            }

            return fail(var0, "Нет такой позиции (часть названия или all)");
         } else {
            int var5 = FLPVResearch.openAll(var3);
            return ok(var0, "[Прокачка] " + var3.label() + ": открыто позиций " + var5);
         }
      }
   }

   private static String earlyNames(List<FLPVResearch.Node> var0, Predicate<FLPVResearch.Node> var1) {
      StringBuilder var2 = new StringBuilder();

      for (FLPVResearch.Node var4 : var0) {
         if (!var4.free() && var1.test(var4) && SvoPhases.blocked(var4) != null) {
            var2.append(var2.length() == 0 ? "" : ", ").append(var4.name()).append(" (").append(SvoPhases.dayOf(var4)).append("-й день)");
         }
      }

      return var2.toString();
   }

   private static int early(CommandSourceStack var0) {
      int var1 = SvoPhases.wipeDay(System.currentTimeMillis());
      int var2 = 0;
      StringBuilder var3 = new StringBuilder("§6[Прокачка] §fОткрыто раньше своего дня (сейчас день " + var1 + "), до него не продаётся:");

      for (FLPVTeam var7 : new FLPVTeam[]{FLPVTeam.RED, FLPVTeam.BLUE}) {
         String var8 = earlyNames(FLPVResearch.nodes(var7), var1x -> FLPVResearch.isOpen(var7, var1x.key()));
         if (!var8.isEmpty()) {
            var3.append("\n§e").append(var7.label()).append("§f: ").append(var8);
            var2++;
         }
      }

      for (FLPVOrgs.Org var10 : FLPVOrgs.all()) {
         String var11 = var10.unlocked == null ? "" : earlyNames(FLPVOrgResearch.nodesOf(var10), var1x -> var10.unlocked.contains(var1x.key()));
         if (!var11.isEmpty()) {
            var3.append("\n§e").append(var10.tag()).append(" «").append(var10.name).append("»§f: ").append(var11);
            var2++;
         }
      }

      var3.append(var2 == 0 ? "\n§7Ничего." : "\n§7Закрыть совсем: /fp research close <red|blue|all> <часть названия>");
      var0.sendSuccess(() -> Component.literal(var3.toString()), false);
      return var2;
   }

   private static int close(CommandSourceStack var0, String var1, String var2) {
      boolean var3 = var1.equalsIgnoreCase("all");
      FLPVTeam var4 = var3 ? null : side(var1);
      if (!var3 && var4 == null) {
         return fail(var0, "Кому закрыть: red, blue или all (обе стороны, все ЧВК и ССО)");
      } else {
         String var5 = var2.trim().toLowerCase(Locale.ROOT);

         for (FLPVResearch.Node var7 : var3 ? FLPVOrgResearch.nodes() : FLPVResearch.nodes(var4)) {
            if (!var7.free() && (var7.name().toLowerCase(Locale.ROOT).contains(var5) || var7.key().contains(var5))) {
               ArrayList var8 = new ArrayList();

               for (FLPVTeam var10 : var3 ? List.of(FLPVTeam.RED, FLPVTeam.BLUE) : List.of(var4)) {
                  if (FLPVResearch.close(var10, var7.key())) {
                     var8.add(var10.label());
                  }
               }

               if (var3) {
                  for (FLPVOrgs.Org var12 : FLPVOrgs.all()) {
                     if (FLPVOrgResearch.close(var12, var7.key())) {
                        var8.add("«" + var12.name + "»");
                     }
                  }
               }

               if (!var8.isEmpty()) {
                  return ok(var0, "[Прокачка] закрыто «" + var7.name() + "»: " + String.join(", ", var8) + ". Трофеи за неё не возвращаются.");
               }
            }
         }

         return fail(var0, "Среди открытого нет позиции с таким названием");
      }
   }

   private static int reset(CommandSourceStack var0, String var1) {
      FLPVTeam var2 = side(var1);
      if (var2 == null) {
         return fail(var0, "Сторона: red или blue");
      } else {
         FLPVResearch.closeAll(var2);
         return ok(var0, "[Прокачка] " + var2.label() + ": всё изученное закрыто снова");
      }
   }

   private static int givePoints(CommandSourceStack var0, String var1, int var2) {
      FLPVTeam var3 = side(var1);
      if (var3 == null) {
         return fail(var0, "Сторона: red или blue");
      } else {
         int var4 = FLPVResearch.points(var3);
         int var5 = FLPVResearch.givePoints(var3, var2);
         FLPVResearch.flush();
         return ok(var0, "[Прокачка] " + var3.label() + ": трофеев " + var4 + " " + (var2 >= 0 ? "+" : "") + var2 + " = " + var5);
      }
   }

   private static int points(CommandSourceStack var0, String var1, int var2) {
      FLPVTeam var3 = side(var1);
      if (var3 == null) {
         return fail(var0, "Сторона: red или blue");
      } else {
         FLPVResearch.setPoints(var3, var2);
         FLPVResearch.flush();
         return ok(var0, "[Прокачка] " + var3.label() + ": трофеев " + var2);
      }
   }

   private static int vehicleClass(CommandSourceStack var0, String var1, String var2) {
      String var3 = var1.toLowerCase(Locale.ROOT);
      String var4 = var2.toLowerCase(Locale.ROOT);
      FLPVHangar.Config var5 = FLPVHangar.config();
      if (var4.equals("auto")) {
         var5.classOverrides.remove(var3);
      } else {
         if (!var4.equals("light") && !var4.equals("heavy") && !var4.equals("air")) {
            return fail(var0, "Класс: light, heavy, air или auto");
         }

         var5.classOverrides.put(var3, var4.toUpperCase(Locale.ROOT));
      }

      FLPVHangar.saveConfig();
      FLPVVehicleClass.clearCache();
      return ok(var0, "[Ангар] Класс «" + var3 + "»: " + var4 + (var4.equals("auto") ? " (по описанию машины)" : ""));
   }

   private static int donate(CommandSourceStack var0, ServerPlayer var1, String var2, boolean var3) {
      FLPVUserDataManager.UserData var4 = FLPVUserDataManager.getUserData(var1.getUUID(), var1.getGameProfile().getName());
      if (var4 == null) {
         return fail(var0, "Нет данных игрока");
      } else {
         String var5 = var2.toLowerCase(Locale.ROOT);
         switch (var5) {
            case "sso":
               var4.elite = var3;
               var4.eliteUntil = 0L;
               var4.ssoOff = false;
               break;
            case "pmc":
               var4.pmc = var3;
               var4.pmcUntil = 0L;
               var4.pmcOff = false;
               break;
            case "unit":
               var4.unitFree = var3;
               break;
            case "gear":
               if (var3) {
                  FLPVGearKeep.extend(var1.getUUID(), FLPVDonate.config().gearKeepDays);
               } else {
                  FLPVGearKeep.end(var1.getUUID());
               }
               break;
            case "toyota":
               if (var3) {
                  FLPVRentPass.extend(var1.getUUID(), FLPVDonate.config().toyotaRentDays);
               } else {
                  FLPVRentPass.end(var1.getUUID());
               }
               break;
            default:
               return fail(var0, "Что: sso, pmc, unit, gear или toyota");
         }

         FLPVUserDataManager.saveUserData(var1.getUUID(), var4);
         FLPVDonate.applyRuntime(var1, var4);
         FLPVDonate.sendInventory(var1);
         FLPVUserDataManager.triggerSync(var1);
         return ok(var0, "[Донат] " + var1.getGameProfile().getName() + ": " + var2 + (var3 ? " выдано" : " забрано"));
      }
   }
}
