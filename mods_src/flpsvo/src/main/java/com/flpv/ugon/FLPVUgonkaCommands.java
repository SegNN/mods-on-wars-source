package com.flpv.ugon;

import com.flpv.ivf.IvfFleet;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

public final class FLPVUgonkaCommands {
   public static final String[] REPAINT_ROOTS = new String[]{"repaint", "перекрасить"};

   private FLPVUgonkaCommands() {
   }

   private static void registerRepaint(CommandDispatcher<CommandSourceStack> var0) {
      for (String var4 : REPAINT_ROOTS) {
         var0.register(
            (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(var4).requires(var0x -> var0x.hasPermission(2)))
                  .executes(var0x -> repaint((CommandSourceStack)var0x.getSource(), "")))
               .then(
                  Commands.argument("color", StringArgumentType.greedyString())
                     .executes(var0x -> repaint((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "color")))
               )
         );
      }
   }

   private static int repaint(CommandSourceStack var0, String var1) throws CommandSyntaxException {
      ServerPlayer var2 = var0.getPlayerOrException();
      String var3 = FLPVUgonka.repaint(var2, var1);
      if (var3 != null) {
         var0.sendFailure(Component.literal("§c[Угонка] " + var3));
         return 0;
      } else {
         return 1;
      }
   }

   public static void register(CommandDispatcher<CommandSourceStack> var0) {
      registerRepaint(var0);
      var0.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                       "ugonka"
                                    )
                                    .requires(var0x -> var0x.hasPermission(2)))
                                 .executes(var0x -> list((CommandSourceStack)var0x.getSource())))
                              .then(
                                 ((LiteralArgumentBuilder)Commands.literal("add").executes(var0x -> add((CommandSourceStack)var0x.getSource(), "")))
                                    .then(
                                       Commands.argument("name", StringArgumentType.greedyString())
                                          .executes(var0x -> add((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "name")))
                                    )
                              ))
                           .then(
                              Commands.literal("remove")
                                 .then(
                                    Commands.argument("name", StringArgumentType.greedyString())
                                       .suggests((var0x, var1) -> SharedSuggestionProvider.suggest(FLPVUgonka.names(), var1))
                                       .executes(var0x -> remove((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "name")))
                                 )
                           ))
                        .then(Commands.literal("list").executes(var0x -> list((CommandSourceStack)var0x.getSource()))))
                     .then(
                        Commands.literal("rotate")
                           .executes(
                              var0x -> {
                                 int var1 = FLPVUgonka.rotate(((CommandSourceStack)var0x.getSource()).getServer());
                                 ((CommandSourceStack)var0x.getSource())
                                    .sendSuccess(
                                       () -> Component.literal(
                                          "§a[Угонка] Невзломанные машины убраны, новые встанут на " + var1 + " из " + FLPVUgonka.points().size() + " точек."
                                       ),
                                       true
                                    );
                                 return var1;
                              }
                           )
                     ))
                  .then(
                     ((LiteralArgumentBuilder)Commands.literal("share")
                           .executes(
                              var0x -> {
                                 ((CommandSourceStack)var0x.getSource())
                                    .sendSuccess(
                                       () -> Component.literal(
                                          "§6[Угонка] §7Машины на §e"
                                             + Math.round(FLPVUgonka.config().activeShare * 100.0)
                                             + " %§7 точек ("
                                             + FLPVUgonka.target()
                                             + " из "
                                             + FLPVUgonka.points().size()
                                             + "), набор точек меняется каждый PAY DAY."
                                       ),
                                       false
                                    );
                                 return 1;
                              }
                           ))
                        .then(
                           Commands.argument("percent", IntegerArgumentType.integer(1, 100))
                              .executes(
                                 var0x -> {
                                    int var1 = IntegerArgumentType.getInteger(var0x, "percent");
                                    FLPVUgonka.setActiveShare(var1 / 100.0);
                                    ((CommandSourceStack)var0x.getSource())
                                       .sendSuccess(
                                          () -> Component.literal(
                                             "§a[Угонка] Машины на " + var1 + " % точек (" + FLPVUgonka.target() + " из " + FLPVUgonka.points().size() + ")."
                                          ),
                                          true
                                       );
                                    return 1;
                                 }
                              )
                        )
                  ))
               .then(
                  Commands.literal("spawn")
                     .then(
                        Commands.argument("name", StringArgumentType.greedyString())
                           .suggests((var0x, var1) -> SharedSuggestionProvider.suggest(FLPVUgonka.names(), var1))
                           .executes(var0x -> spawn((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "name")))
                     )
               ))
            .then(
               ((LiteralArgumentBuilder)Commands.literal("cooldown")
                     .executes(
                        var0x -> {
                           ((CommandSourceStack)var0x.getSource())
                              .sendSuccess(
                                 () -> Component.literal(
                                    "§6[Угонка] §7Новая машина через §e"
                                       + FLPVUgonka.config().cooldownMinutes
                                       + " мин§7 после того, как старую угнали (дальше "
                                       + (int)FLPVUgonka.config().leaveRadius
                                       + " блоков от точки), уничтожили или убрали."
                                 ),
                                 false
                              );
                           return 1;
                        }
                     ))
                  .then(
                     Commands.argument("minutes", IntegerArgumentType.integer(0, 1440))
                        .executes(
                           var0x -> {
                              int var1 = IntegerArgumentType.getInteger(var0x, "minutes");
                              FLPVUgonka.setCooldownMinutes(var1);
                              ((CommandSourceStack)var0x.getSource())
                                 .sendSuccess(() -> Component.literal("§a[Угонка] Новая машина на точке через " + var1 + " мин после старой."), true);
                              return 1;
                           }
                        )
                  )
            )
      );
   }

   private static int add(CommandSourceStack var0, String var1) {
      ServerPlayer var2 = var0.getPlayer();
      if (var2 == null) {
         var0.sendFailure(Component.literal("Только игроком: точка ставится там, где вы стоите."));
         return 0;
      } else {
         FLPVUgonka.Point var3 = FLPVUgonka.addPoint(
            var1, var2.level().dimension().location().toString(), var2.getX(), var2.getY(), var2.getZ(), var2.getYRot()
         );
         if (var3 == null) {
            var0.sendFailure(Component.literal("Точка с таким именем уже есть: /ugonka list"));
            return 0;
         } else {
            Entity var4 = FLPVUgonka.forceSpawn(var0.getServer(), var3.name);
            String var5 = var4 != null
               ? "машина уже стоит: " + IvfFleet.name(IvfFleet.modelId(var4)) + " (заперта)"
               : (IvfFleet.available() ? "машина появится, когда место освободится" : "IVF не найден: машин не будет, пока его нет");
            var0.sendSuccess(
               () -> Component.literal(
                  "§a[Угонка] Точка §6"
                     + var3.name
                     + "§a поставлена ("
                     + (int)var3.x
                     + " "
                     + (int)var3.y
                     + " "
                     + (int)var3.z
                     + "): "
                     + var5
                     + ". §7Модели: Ford Mustang '69, Mercedes-Benz 230, International Scout, случайный цвет, полбака; взлом — отмычкой."
               ),
               true
            );
            return 1;
         }
      }
   }

   private static int remove(CommandSourceStack var0, String var1) {
      if (!FLPVUgonka.removePoint(var1)) {
         var0.sendFailure(Component.literal("Нет такой точки: /ugonka list"));
         return 0;
      } else {
         var0.sendSuccess(() -> Component.literal("§a[Угонка] Точка §6" + var1.trim() + "§a убрана (машина, если стоит, остаётся)."), true);
         return 1;
      }
   }

   private static int list(CommandSourceStack var0) {
      List<FLPVUgonka.Point> var1 = FLPVUgonka.points();
      if (var1.isEmpty()) {
         var0.sendSuccess(() -> Component.literal("§6[Угонка] §7Точек нет. §e/ugonka add [имя]§7 — точка там, где вы стоите."), false);
         return 0;
      } else {
         var0.sendSuccess(
            () -> Component.literal("§6[Угонка] §7Точек: " + var1.size() + ", новая машина через " + FLPVUgonka.config().cooldownMinutes + " мин:"), false
         );

         for (FLPVUgonka.Point var3 : var1) {
            String var4 = FLPVUgonka.describe(var0.getServer(), var3);
            var0.sendSuccess(() -> Component.literal(var4), false);
         }

         return var1.size();
      }
   }

   private static int spawn(CommandSourceStack var0, String var1) {
      if (FLPVUgonka.point(var1) == null) {
         var0.sendFailure(Component.literal("Нет такой точки: /ugonka list"));
         return 0;
      } else {
         Entity var2 = FLPVUgonka.forceSpawn(var0.getServer(), var1);
         if (var2 == null) {
            var0.sendFailure(
               Component.literal(IvfFleet.available() ? "Машина не встала: место занято или IVF не знает моделей угонок." : "IVF не найден: машин нет.")
            );
            return 0;
         } else {
            var0.sendSuccess(
               () -> Component.literal("§a[Угонка] На точке §6" + var1.trim() + "§a новая машина: " + IvfFleet.name(IvfFleet.modelId(var2)) + " (заперта)."),
               true
            );
            return 1;
         }
      }
   }
}
