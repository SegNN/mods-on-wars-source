package com.flpv.org;

import com.flpv.data.FLPVRanks;
import com.flpv.server.FLPVCommandRoles;
import com.flpv.server.FLPVTeams;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class FLPVOrgCommands {
   private FLPVOrgCommands() {
   }

   private static List<String> names() {
      ArrayList var0 = new ArrayList();

      for (FLPVOrgs.Org var2 : FLPVOrgs.all()) {
         var0.add(var2.name);
      }

      return var0;
   }

   private static List<String> deputyNames() {
      ArrayList var0 = new ArrayList();

      for (FLPVOrgs.Org var2 : FLPVOrgs.all()) {
         for (Entry var4 : var2.members.entrySet()) {
            if (var2.isDeputy((String)var4.getKey())) {
               var0.add(((FLPVOrgs.Member)var4.getValue()).name);
            }
         }
      }

      return var0;
   }

   private static RequiredArgumentBuilder<CommandSourceStack, String> nameArg() {
      return Commands.argument("name", StringArgumentType.greedyString()).suggests((var0, var1) -> SharedSuggestionProvider.suggest(names(), var1));
   }

   private static int unitCmd(CommandContext<CommandSourceStack> var0, boolean var1) {
      String var2 = StringArgumentType.getString(var0, "nick");
      UUID var3 = FLPVOrgs.pmcMemberByName(var2);
      if (var3 == null) {
         return fail((CommandSourceStack)var0.getSource(), "[ЧВК] Бойца ЧВК с таким ником нет.");
      } else {
         String var4 = FLPVOrgs.setPmcUnitCommander(
            ((CommandSourceStack)var0.getSource()).getServer(), null, ((CommandSourceStack)var0.getSource()).getTextName(), var3, var1
         );
         if (var4 != null) {
            return fail((CommandSourceStack)var0.getSource(), "[ЧВК] " + var4);
         } else {
            ((CommandSourceStack)var0.getSource())
               .sendSuccess(
                  () -> Component.literal("§a[ЧВК] §e" + var2 + (var1 ? " §a— командир своего подразделения" : " §a— больше не командир подразделения")),
                  true
               );
            return 1;
         }
      }
   }

   private static int fail(CommandSourceStack var0, String var1) {
      var0.sendFailure(Component.literal("§c" + var1));
      return 0;
   }

   private static LiteralArgumentBuilder<CommandSourceStack> teamGreece(String var0) {
      return (LiteralArgumentBuilder<CommandSourceStack>)Commands.literal(var0).executes(var0x -> giveOrg(var0x, "pmc", greeceName()));
   }

   static String greeceName() {
      for (FLPVOrgs.Org var1 : FLPVOrgs.all()) {
         if (var1.isPmc() && FLPVOrgs.isGreeceName(var1.name)) {
            return var1.name;
         }
      }

      return "Свобода";
   }

   private static LiteralArgumentBuilder<CommandSourceStack> teamSet(String var0, String var1) {
      return (LiteralArgumentBuilder<CommandSourceStack>)Commands.literal(var0)
         .then(
            Commands.argument("name", StringArgumentType.greedyString())
               .suggests((var0x, var1x) -> SharedSuggestionProvider.suggest(names(), var1x))
               .executes(var1x -> giveOrg(var1x, var1, StringArgumentType.getString(var1x, "name")))
         );
   }

   private static int giveOrg(CommandContext<CommandSourceStack> var0, String var1, String var2) throws CommandSyntaxException {
      ServerPlayer var3 = EntityArgument.getPlayer(var0, "player");
      FLPVOrgs.Org var4 = FLPVOrgs.byName(FLPVOrgs.cleanName(var2));
      FLPVOrgs.Org var5 = FLPVOrgs.of(var3.getUUID());
      boolean var6 = "pmc".equals(var1) && var4 != null && FLPVOrgs.of(var3.getUUID()) == var4 && !FLPVTeams.teamOf(var3).isPlayable();
      String var7 = var6 ? null : FLPVOrgs.adminSet(var3, var1, var2);
      if (var7 != null) {
         return fail((CommandSourceStack)var0.getSource(), "[Организации] " + var7);
      } else {
         FLPVOrgs.Org var8 = FLPVOrgs.of(var3.getUUID());
         boolean var9 = "pmc".equals(var1) && FLPVPmcFaction.assign(var3);
         boolean var10 = "pmc".equals(var1) && FLPVCommandRoles.dropSidePosts(((CommandSourceStack)var0.getSource()).getServer(), var3);
         ((CommandSourceStack)var0.getSource())
            .sendSuccess(
               () -> Component.literal(
                  "§a[Организации] §e"
                     + var3.getGameProfile().getName()
                     + " §a— в "
                     + (var8 == null ? "" : var8.tag() + " «" + var8.name + "»")
                     + (
                        var5 != null && var8 != null && var5 != var8
                           ? " (был в «" + var5.name + "»: вышел оттуда)"
                           : (var5 != null && var5 == var8 ? " (уже был в ней: выдано заново)" : "")
                     )
                     + (var9 ? ", без стороны: выбрана ЧВК, отправлен на её базу" : "")
                     + (var10 ? ", пост командира подразделения стороны снят" : "")
               ),
               true
            );
         return 1;
      }
   }

   public static void registerRoot(CommandDispatcher<CommandSourceStack> var0) {
      var0.register(
         (LiteralArgumentBuilder)Commands.literal("orgfund")
            .then(
               Commands.argument("args", StringArgumentType.greedyString())
                  .suggests((var0x, var1) -> SharedSuggestionProvider.suggest(sso(), var1))
                  .executes(var0x -> {
                     ServerPlayer var1 = ((CommandSourceStack)var0x.getSource()).getPlayerOrException();
                     String var2 = StringArgumentType.getString(var0x, "args").trim();
                     String[] var3 = var2.split("\\s+");
                     if (var3.length < 2) {
                        return fail((CommandSourceStack)var0x.getSource(), "Формат: /orgfund <название ССО> <доллары> [трофеи]");
                     } else {
                        int var6 = 0;

                        long var4;
                        int var7;
                        try {
                           if (var3.length >= 3 && var3[var3.length - 2].matches("\\d+") && var3[var3.length - 1].matches("\\d+")) {
                              var4 = Long.parseLong(var3[var3.length - 2]);
                              var6 = Integer.parseInt(var3[var3.length - 1]);
                              var7 = var3.length - 2;
                           } else {
                              var4 = Long.parseLong(var3[var3.length - 1]);
                              var7 = var3.length - 1;
                           }
                        } catch (NumberFormatException var10) {
                           return fail(
                              (CommandSourceStack)var0x.getSource(), "Сумма и трофеи - целые числа. Формат: /orgfund <название ССО> <доллары> [трофеи]"
                           );
                        }

                        String var8 = String.join(" ", Arrays.copyOf(var3, var7));
                        String var9 = FLPVOrgs.fundSso(var1, var8, var4, var6);
                        if (var9 != null) {
                           return fail((CommandSourceStack)var0x.getSource(), "[ССО] " + var9);
                        } else {
                           ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal("§a[ССО] Казна ССО пополнена."), false);
                           return 1;
                        }
                     }
                  })
            )
      );
   }

   private static List<String> sso() {
      ArrayList var0 = new ArrayList();

      for (FLPVOrgs.Org var2 : FLPVOrgs.all()) {
         if (!var2.isPmc()) {
            var0.add(var2.name);
         }
      }

      return var0;
   }

   public static void attach(LiteralArgumentBuilder<CommandSourceStack> var0) {
      var0.then(
         Commands.literal("team")
            .then(
               Commands.literal("set")
                  .then(
                     ((RequiredArgumentBuilder)((RequiredArgumentBuilder)((RequiredArgumentBuilder)((RequiredArgumentBuilder)((RequiredArgumentBuilder)((RequiredArgumentBuilder)((RequiredArgumentBuilder)((RequiredArgumentBuilder)Commands.argument(
                                                   "player", EntityArgument.player()
                                                )
                                                .then(teamGreece("greece")))
                                             .then(teamGreece("греция")))
                                          .then(teamGreece("svoboda")))
                                       .then(teamGreece("свобода")))
                                    .then(teamSet("чвк", "pmc")))
                                 .then(teamSet("chvk", "pmc")))
                              .then(teamSet("pmc", "pmc")))
                           .then(teamSet("ссо", "sso")))
                        .then(teamSet("sso", "sso"))
                  )
            )
      );
      var0.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                                      "org"
                                                   )
                                                   .requires(var0x -> var0x.hasPermission(2)))
                                                .then(Commands.literal("list").executes(var0x -> {
                                                   List<FLPVOrgs.Org> var1 = FLPVOrgs.all();
                                                   ((CommandSourceStack)var0x.getSource())
                                                      .sendSuccess(() -> Component.literal("§6[Организации] ЧВК и ССО: " + var1.size()), false);

                                                   for (FLPVOrgs.Org var3 : var1) {
                                                      ((CommandSourceStack)var0x.getSource())
                                                         .sendSuccess(() -> Component.literal(FLPVOrgs.describe(var3)), false);
                                                   }

                                                   return var1.size();
                                                })))
                                             .then(
                                                Commands.literal("info")
                                                   .then(
                                                      nameArg()
                                                         .executes(
                                                            var0x -> {
                                                               FLPVOrgs.Org var1 = FLPVOrgs.byName(StringArgumentType.getString(var0x, "name"));
                                                               if (var1 == null) {
                                                                  return fail((CommandSourceStack)var0x.getSource(), "Такой организации нет.");
                                                               } else {
                                                                  ((CommandSourceStack)var0x.getSource())
                                                                     .sendSuccess(() -> Component.literal(FLPVOrgs.describe(var1)), false);

                                                                  for (String var3 : var1.members.keySet()) {
                                                                     FLPVOrgs.Member var4 = var1.members.get(var3);
                                                                     ((CommandSourceStack)var0x.getSource())
                                                                        .sendSuccess(
                                                                           () -> Component.literal(
                                                                              "   §7"
                                                                                 + var4.name
                                                                                 + (
                                                                                    var3.equals(var1.leader)
                                                                                       ? " §6(командир)"
                                                                                       : (var1.isDeputy(var3) ? " §b(зам)" : "")
                                                                                 )
                                                                           ),
                                                                           false
                                                                        );
                                                                  }

                                                                  return 1;
                                                               }
                                                            }
                                                         )
                                                   )
                                             ))
                                          .then(
                                             ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("deputy")
                                                      .then(
                                                         Commands.literal("give")
                                                            .then(
                                                               Commands.argument("player", EntityArgument.player())
                                                                  .executes(
                                                                     var0x -> {
                                                                        ServerPlayer var1 = EntityArgument.getPlayer(var0x, "player");
                                                                        FLPVOrgs.Org var2x = FLPVOrgs.of(var1.getUUID());
                                                                        if (var2x == null) {
                                                                           return fail((CommandSourceStack)var0x.getSource(), "Он не состоит в организации.");
                                                                        } else {
                                                                           String var3 = FLPVOrgs.setDeputy(
                                                                              ((CommandSourceStack)var0x.getSource()).getServer(),
                                                                              ((CommandSourceStack)var0x.getSource()).getTextName(),
                                                                              var2x,
                                                                              var1.getUUID(),
                                                                              true
                                                                           );
                                                                           if (var3 != null) {
                                                                              return fail(
                                                                                 (CommandSourceStack)var0x.getSource(), "[" + var2x.tag() + "] " + var3
                                                                              );
                                                                           } else {
                                                                              ((CommandSourceStack)var0x.getSource())
                                                                                 .sendSuccess(
                                                                                    () -> Component.literal(
                                                                                       "§a["
                                                                                          + var2x.tag()
                                                                                          + "] §e"
                                                                                          + var1.getGameProfile().getName()
                                                                                          + " §a— зам командира «"
                                                                                          + var2x.name
                                                                                          + "» (замов: "
                                                                                          + var2x.deputies()
                                                                                          + " из 2)"
                                                                                    ),
                                                                                    true
                                                                                 );
                                                                              return 1;
                                                                           }
                                                                        }
                                                                     }
                                                                  )
                                                            )
                                                      ))
                                                   .then(
                                                      Commands.literal("take")
                                                         .then(
                                                            Commands.argument("nick", StringArgumentType.word())
                                                               .suggests((var0x, var1) -> SharedSuggestionProvider.suggest(deputyNames(), var1))
                                                               .executes(
                                                                  var0x -> {
                                                                     String var1 = StringArgumentType.getString(var0x, "nick");

                                                                     for (FLPVOrgs.Org var3 : FLPVOrgs.all()) {
                                                                        for (Entry var5 : var3.members.entrySet()) {
                                                                           if (((FLPVOrgs.Member)var5.getValue()).name.equalsIgnoreCase(var1)
                                                                              && var3.isDeputy((String)var5.getKey())) {
                                                                              String var6 = FLPVOrgs.setDeputy(
                                                                                 ((CommandSourceStack)var0x.getSource()).getServer(),
                                                                                 ((CommandSourceStack)var0x.getSource()).getTextName(),
                                                                                 var3,
                                                                                 UUID.fromString((String)var5.getKey()),
                                                                                 false
                                                                              );
                                                                              if (var6 != null) {
                                                                                 return fail(
                                                                                    (CommandSourceStack)var0x.getSource(), "[" + var3.tag() + "] " + var6
                                                                                 );
                                                                              }

                                                                              ((CommandSourceStack)var0x.getSource())
                                                                                 .sendSuccess(
                                                                                    () -> Component.literal(
                                                                                       "§a["
                                                                                          + var3.tag()
                                                                                          + "] §e"
                                                                                          + ((FLPVOrgs.Member)var5.getValue()).name
                                                                                          + " §aбольше не зам «"
                                                                                          + var3.name
                                                                                          + "»"
                                                                                    ),
                                                                                    true
                                                                                 );
                                                                              return 1;
                                                                           }
                                                                        }
                                                                     }

                                                                     return fail(
                                                                        (CommandSourceStack)var0x.getSource(), "[ЧВК/ССО] Зама с ником «" + var1 + "» нет."
                                                                     );
                                                                  }
                                                               )
                                                         )
                                                   ))
                                                .then(Commands.literal("list").executes(var0x -> {
                                                   int var1 = 0;

                                                   for (FLPVOrgs.Org var3 : FLPVOrgs.all()) {
                                                      StringBuilder var4 = new StringBuilder();

                                                      for (Entry<String, FLPVOrgs.Member> var6 : var3.members.entrySet()) {
                                                         if (var3.isDeputy(var6.getKey())) {
                                                            var4.append(var4.length() == 0 ? "" : ", ").append(var6.getValue().name);
                                                            var1++;
                                                         }
                                                      }

                                                      String var7 = "§e" + var3.name + " §7(" + var3.deputies() + "/2): §f" + (var4.length() == 0 ? "—" : var4);
                                                      ((CommandSourceStack)var0x.getSource())
                                                         .sendSuccess(() -> Component.literal("§6[Замы " + var3.tag() + "] " + var7), false);
                                                   }

                                                   return var1;
                                                }))
                                          ))
                                       .then(
                                          Commands.literal("rank")
                                             .then(
                                                Commands.argument("nick", StringArgumentType.word())
                                                   .suggests((var0x, var1) -> SharedSuggestionProvider.suggest(FLPVOrgs.pmcMemberNames(), var1))
                                                   .then(
                                                      Commands.argument("rank", StringArgumentType.greedyString())
                                                         .suggests((var0x, var1) -> SharedSuggestionProvider.suggest(Arrays.asList(PmcRanks.NAMES), var1))
                                                         .executes(
                                                            var0x -> {
                                                               UUID var1 = FLPVOrgs.pmcMemberByName(StringArgumentType.getString(var0x, "nick"));
                                                               if (var1 == null) {
                                                                  return fail((CommandSourceStack)var0x.getSource(), "[ЧВК] Бойца ЧВК с таким ником нет.");
                                                               } else {
                                                                  int var2x = FLPVOrgs.parsePmcRank(StringArgumentType.getString(var0x, "rank"));
                                                                  if (var2x < 0) {
                                                                     return fail(
                                                                        (CommandSourceStack)var0x.getSource(),
                                                                        "[ЧВК] Звания нет. Есть: "
                                                                           + String.join(", ", PmcRanks.NAMES)
                                                                           + " (или номер 0-"
                                                                           + PmcRanks.MAX
                                                                           + ")."
                                                                     );
                                                                  } else {
                                                                     String var3 = FLPVOrgs.setPmcRank(
                                                                        ((CommandSourceStack)var0x.getSource()).getServer(),
                                                                        null,
                                                                        ((CommandSourceStack)var0x.getSource()).getTextName(),
                                                                        var1,
                                                                        var2x
                                                                     );
                                                                     if (var3 != null) {
                                                                        return fail((CommandSourceStack)var0x.getSource(), "[ЧВК] " + var3);
                                                                     } else {
                                                                        ((CommandSourceStack)var0x.getSource())
                                                                           .sendSuccess(
                                                                              () -> Component.literal(
                                                                                 "§a[ЧВК] §e"
                                                                                    + StringArgumentType.getString(var0x, "nick")
                                                                                    + " §a— звание «"
                                                                                    + PmcRanks.name(var2x)
                                                                                    + "»"
                                                                              ),
                                                                              true
                                                                           );
                                                                        return 1;
                                                                     }
                                                                  }
                                                               }
                                                            }
                                                         )
                                                   )
                                             )
                                       ))
                                    .then(
                                       Commands.literal("unit")
                                          .then(
                                             Commands.argument("nick", StringArgumentType.word())
                                                .suggests((var0x, var1) -> SharedSuggestionProvider.suggest(FLPVOrgs.pmcMemberNames(), var1))
                                                .then(
                                                   Commands.argument("unit", StringArgumentType.greedyString())
                                                      .suggests(
                                                         (var0x, var1) -> SharedSuggestionProvider.suggest(
                                                            List.of("ШБ", "РБ", "ЛБ", "ВС", "ТБ", "ВП", "нет"), var1
                                                         )
                                                      )
                                                      .executes(
                                                         var0x -> {
                                                            UUID var1 = FLPVOrgs.pmcMemberByName(StringArgumentType.getString(var0x, "nick"));
                                                            if (var1 == null) {
                                                               return fail((CommandSourceStack)var0x.getSource(), "[ЧВК] Бойца ЧВК с таким ником нет.");
                                                            } else {
                                                               String var2x = StringArgumentType.getString(var0x, "unit").trim();
                                                               boolean var3 = var2x.equalsIgnoreCase("нет")
                                                                  || var2x.equalsIgnoreCase("none")
                                                                  || var2x.equals("0")
                                                                  || var2x.equals("-")
                                                                  || var2x.equals("—");
                                                               FLPVRanks.Subdivision var4 = var3
                                                                  ? FLPVRanks.Subdivision.NONE
                                                                  : FLPVRanks.Subdivision.byName(var2x);
                                                               if (!var3 && var4 == FLPVRanks.Subdivision.NONE) {
                                                                  return fail(
                                                                     (CommandSourceStack)var0x.getSource(),
                                                                     "[ЧВК] Такого подразделения нет. Есть: ШБ, РБ, ЛБ, ВС, ТБ, ВП (или «нет», чтобы снять)."
                                                                  );
                                                               } else {
                                                                  String var5 = FLPVOrgs.setPmcUnit(
                                                                     ((CommandSourceStack)var0x.getSource()).getServer(),
                                                                     null,
                                                                     ((CommandSourceStack)var0x.getSource()).getTextName(),
                                                                     var1,
                                                                     var4
                                                                  );
                                                                  if (var5 != null) {
                                                                     return fail((CommandSourceStack)var0x.getSource(), "[ЧВК] " + var5);
                                                                  } else {
                                                                     ((CommandSourceStack)var0x.getSource())
                                                                        .sendSuccess(
                                                                           () -> Component.literal(
                                                                              "§a[ЧВК] §e"
                                                                                 + StringArgumentType.getString(var0x, "nick")
                                                                                 + " §a— "
                                                                                 + (var3 ? "без подразделения" : "подразделение " + var4.getTag())
                                                                           ),
                                                                           true
                                                                        );
                                                                     return 1;
                                                                  }
                                                               }
                                                            }
                                                         }
                                                      )
                                                )
                                          )
                                    ))
                                 .then(
                                    ((LiteralArgumentBuilder)Commands.literal("unitcmd")
                                          .then(
                                             Commands.literal("give")
                                                .then(
                                                   Commands.argument("nick", StringArgumentType.word())
                                                      .suggests((var0x, var1) -> SharedSuggestionProvider.suggest(FLPVOrgs.pmcMemberNames(), var1))
                                                      .executes(var0x -> unitCmd(var0x, true))
                                                )
                                          ))
                                       .then(
                                          Commands.literal("take")
                                             .then(
                                                Commands.argument("nick", StringArgumentType.word())
                                                   .suggests((var0x, var1) -> SharedSuggestionProvider.suggest(FLPVOrgs.pmcMemberNames(), var1))
                                                   .executes(var0x -> unitCmd(var0x, false))
                                             )
                                       )
                                 ))
                              .then(
                                 Commands.literal("kick")
                                    .then(
                                       Commands.argument("player", EntityArgument.player())
                                          .executes(
                                             var0x -> {
                                                ServerPlayer var1 = EntityArgument.getPlayer(var0x, "player");
                                                FLPVOrgs.Org var2x = FLPVOrgs.of(var1.getUUID());
                                                boolean var3 = var2x != null && var1.getUUID().toString().equals(var2x.leader) && var2x.members.size() == 1;
                                                String var4 = FLPVOrgs.kickAdmin(
                                                   ((CommandSourceStack)var0x.getSource()).getServer(),
                                                   ((CommandSourceStack)var0x.getSource()).getTextName(),
                                                   var1.getUUID()
                                                );
                                                if (var4 != null) {
                                                   return fail((CommandSourceStack)var0x.getSource(), "[Организации] " + var4);
                                                } else {
                                                   ((CommandSourceStack)var0x.getSource())
                                                      .sendSuccess(
                                                         () -> Component.literal(
                                                            var3
                                                               ? "§a[Организации] Он был один в «"
                                                                  + var2x.name
                                                                  + "»: организация распущена. Выдать заново: /fp team set <ник> greece"
                                                               : "§a[Организации] Игрок исключён. Выдать заново: /fp team set <ник> greece (или чвк <название>); если сторона не нужна: /fp team set <ник> none"
                                                         ),
                                                         true
                                                      );
                                                   return 1;
                                                }
                                             }
                                          )
                                    )
                              ))
                           .then(
                              Commands.literal("disband")
                                 .then(
                                    nameArg()
                                       .executes(
                                          var0x -> {
                                             FLPVOrgs.Org var1 = FLPVOrgs.byName(StringArgumentType.getString(var0x, "name"));
                                             if (var1 == null) {
                                                return fail((CommandSourceStack)var0x.getSource(), "Такой организации нет.");
                                             } else {
                                                String var2x = FLPVOrgs.disbandAdmin(
                                                   ((CommandSourceStack)var0x.getSource()).getServer(), ((CommandSourceStack)var0x.getSource()).getTextName(), var1
                                                );
                                                if (var2x != null) {
                                                   return fail((CommandSourceStack)var0x.getSource(), "[Организации] " + var2x);
                                                } else {
                                                   ((CommandSourceStack)var0x.getSource())
                                                      .sendSuccess(() -> Component.literal("§a[Организации] «" + var1.name + "» распущена."), true);
                                                   return 1;
                                                }
                                             }
                                          }
                                       )
                                 )
                           ))
                        .then(
                           Commands.literal("points")
                              .then(
                                 Commands.argument("amount", IntegerArgumentType.integer(-1000000, 1000000))
                                    .then(
                                       nameArg()
                                          .executes(
                                             var0x -> {
                                                FLPVOrgs.Org var1 = FLPVOrgs.byName(StringArgumentType.getString(var0x, "name"));
                                                if (var1 == null) {
                                                   return fail((CommandSourceStack)var0x.getSource(), "Такой организации нет.");
                                                } else {
                                                   FLPVOrgResearch.addPoints(var1, IntegerArgumentType.getInteger(var0x, "amount"));
                                                   ((CommandSourceStack)var0x.getSource())
                                                      .sendSuccess(
                                                         () -> Component.literal(
                                                            "§a[" + var1.tag() + "] Трофеи «" + var1.name + "»: " + FLPVOrgResearch.points(var1)
                                                         ),
                                                         true
                                                      );
                                                   return 1;
                                                }
                                             }
                                          )
                                    )
                              )
                        ))
                     .then(
                        Commands.literal("research")
                           .then(
                              Commands.literal("all")
                                 .then(
                                    nameArg()
                                       .executes(
                                          var0x -> {
                                             FLPVOrgs.Org var1 = FLPVOrgs.byName(StringArgumentType.getString(var0x, "name"));
                                             if (var1 == null) {
                                                return fail((CommandSourceStack)var0x.getSource(), "Такой организации нет.");
                                             } else {
                                                int var2x = FLPVOrgResearch.openAll(var1);
                                                ((CommandSourceStack)var0x.getSource())
                                                   .sendSuccess(
                                                      () -> Component.literal(
                                                         "§a[" + var1.tag() + "] «" + var1.name + "»: открыто позиций прокачки: " + var2x
                                                      ),
                                                      true
                                                   );
                                                return var2x;
                                             }
                                          }
                                       )
                                 )
                           )
                     ))
                  .then(
                     Commands.literal("payday")
                        .executes(
                           var0x -> {
                              int var1 = FLPVOrgs.payNow(((CommandSourceStack)var0x.getSource()).getServer());
                              ((CommandSourceStack)var0x.getSource())
                                 .sendSuccess(() -> Component.literal("§a[Организации] Выплата: " + var1 + " бойцов, которые сейчас в игре."), true);
                              return var1;
                           }
                        )
                  ))
               .then(
                  ((LiteralArgumentBuilder)Commands.literal("contracts").executes(var0x -> {
                        List<FLPVContracts.Contract> var1 = FLPVContracts.all();
                        ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal("§6[Контракты] Всего: " + var1.size()), false);

                        for (FLPVContracts.Contract var3 : var1) {
                           ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal(FLPVContracts.describe(var3)), false);
                        }

                        return var1.size();
                     }))
                     .then(
                        Commands.literal("clear")
                           .executes(
                              var0x -> {
                                 int var1 = FLPVContracts.wipeAll(((CommandSourceStack)var0x.getSource()).getServer());
                                 ((CommandSourceStack)var0x.getSource())
                                    .sendSuccess(
                                       () -> Component.literal(
                                          "§a[Контракты] Удалено контрактов: " + var1 + " (действующие отменены, залог вернулся в казну)."
                                       ),
                                       true
                                    );
                                 return Math.max(1, var1);
                              }
                           )
                     )
               ))
            .then(Commands.literal("cancel").then(Commands.argument("id", IntegerArgumentType.integer(1)).executes(var0x -> {
               String var1 = FLPVContracts.cancelAdmin(((CommandSourceStack)var0x.getSource()).getServer(), IntegerArgumentType.getInteger(var0x, "id"));
               if (var1 != null) {
                  return fail((CommandSourceStack)var0x.getSource(), "[Контракты] " + var1);
               } else {
                  ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal("§a[Контракты] Контракт отменён, залог возвращён."), true);
                  return 1;
               }
            })))
      );

      for (LiteralArgumentBuilder var2 : FLPVPmcZones.nodes()) {
         var0.then(((LiteralArgumentBuilder)Commands.literal("org").requires(var0x -> var0x.hasPermission(2))).then(var2));
      }
   }
}
