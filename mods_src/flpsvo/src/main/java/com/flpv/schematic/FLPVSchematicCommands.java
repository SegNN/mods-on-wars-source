package com.flpv.schematic;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.HitResult.Type;

public final class FLPVSchematicCommands {
   private FLPVSchematicCommands() {
   }

   public static void register(CommandDispatcher<CommandSourceStack> var0) {
      var0.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                                "fpschem"
                                             )
                                             .requires(var0x -> var0x.hasPermission(2)))
                                          .then(Commands.literal("list").executes(var0x -> list((CommandSourceStack)var0x.getSource()))))
                                       .then(
                                          Commands.literal("reload")
                                             .executes(
                                                var0x -> {
                                                   FLPVSchematicStore.clearCache();
                                                   ((CommandSourceStack)var0x.getSource())
                                                      .sendSuccess(() -> Component.literal("§a[Схематики] Кэш сброшен, файлы будут прочитаны заново."), true);
                                                   return 1;
                                                }
                                             )
                                       ))
                                    .then(
                                       Commands.literal("info")
                                          .then(
                                             Commands.argument("name", StringArgumentType.word())
                                                .suggests((var0x, var1) -> SharedSuggestionProvider.suggest(FLPVSchematicStore.names(), var1))
                                                .executes(var0x -> info((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "name")))
                                          )
                                    ))
                                 .then(
                                    Commands.literal("place")
                                       .then(
                                          ((RequiredArgumentBuilder)Commands.argument("name", StringArgumentType.word())
                                                .suggests((var0x, var1) -> SharedSuggestionProvider.suggest(FLPVSchematicStore.names(), var1))
                                                .executes(
                                                   var0x -> place((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "name"), 0, 60)
                                                ))
                                             .then(
                                                ((RequiredArgumentBuilder)Commands.argument("rotation", IntegerArgumentType.integer(0, 270))
                                                      .suggests((var0x, var1) -> SharedSuggestionProvider.suggest(new String[]{"0", "90", "180", "270"}, var1))
                                                      .executes(
                                                         var0x -> place(
                                                            (CommandSourceStack)var0x.getSource(),
                                                            StringArgumentType.getString(var0x, "name"),
                                                            IntegerArgumentType.getInteger(var0x, "rotation") / 90,
                                                            60
                                                         )
                                                      ))
                                                   .then(
                                                      Commands.argument("seconds", IntegerArgumentType.integer(0, 86400))
                                                         .executes(
                                                            var0x -> place(
                                                               (CommandSourceStack)var0x.getSource(),
                                                               StringArgumentType.getString(var0x, "name"),
                                                               IntegerArgumentType.getInteger(var0x, "rotation") / 90,
                                                               IntegerArgumentType.getInteger(var0x, "seconds")
                                                            )
                                                         )
                                                   )
                                             )
                                       )
                                 ))
                              .then(Commands.literal("example").executes(var0x -> example((CommandSourceStack)var0x.getSource()))))
                           .then(
                              Commands.literal("save")
                                 .then(
                                    Commands.argument("name", StringArgumentType.word())
                                       .then(
                                          Commands.argument("from", BlockPosArgument.blockPos())
                                             .then(
                                                Commands.argument("to", BlockPosArgument.blockPos())
                                                   .executes(
                                                      var0x -> save(
                                                         (CommandSourceStack)var0x.getSource(),
                                                         StringArgumentType.getString(var0x, "name"),
                                                         BlockPosArgument.getLoadedBlockPos(var0x, "from"),
                                                         BlockPosArgument.getLoadedBlockPos(var0x, "to")
                                                      )
                                                   )
                                             )
                                       )
                                 )
                           ))
                        .then(Commands.literal("jobs").executes(var0x -> jobs((CommandSourceStack)var0x.getSource()))))
                     .then(
                        Commands.literal("progress")
                           .then(
                              Commands.argument("id", IntegerArgumentType.integer(1))
                                 .then(
                                    Commands.argument("percent", IntegerArgumentType.integer(0, 100))
                                       .executes(
                                          var0x -> progress(
                                             (CommandSourceStack)var0x.getSource(),
                                             IntegerArgumentType.getInteger(var0x, "id"),
                                             IntegerArgumentType.getInteger(var0x, "percent")
                                          )
                                       )
                                 )
                           )
                     ))
                  .then(
                     Commands.literal("finish")
                        .then(
                           Commands.argument("id", IntegerArgumentType.integer(1))
                              .executes(var0x -> progress((CommandSourceStack)var0x.getSource(), IntegerArgumentType.getInteger(var0x, "id"), 100))
                        )
                  ))
               .then(
                  Commands.literal("cancelall")
                     .executes(
                        var0x -> {
                           int var1 = FLPVBuilder.cancelAll(((CommandSourceStack)var0x.getSource()).getServer());
                           ((CommandSourceStack)var0x.getSource())
                              .sendSuccess(() -> Component.literal("§a[Постройки] Остановлено построек: " + var1 + " (поставленные блоки остались)."), true);
                           return var1;
                        }
                     )
               ))
            .then(
               Commands.literal("cancel")
                  .then(
                     Commands.argument("id", IntegerArgumentType.integer(1))
                        .executes(var0x -> cancel((CommandSourceStack)var0x.getSource(), IntegerArgumentType.getInteger(var0x, "id")))
                  )
            )
      );
   }

   private static int list(CommandSourceStack var0) {
      List var1 = FLPVSchematicStore.names();
      var0.sendSuccess(
         () -> Component.literal(
            "§e[Схематики] В папке " + FLPVSchematicStore.dir() + ": " + var1.size() + (var1.isEmpty() ? "" : "\n§7" + String.join(", ", var1))
         ),
         false
      );
      return var1.size();
   }

   private static int example(CommandSourceStack var0) {
      try {
         boolean var1 = FLPVExampleSchematics.writeIfMissing(FLPVSchematicStore.dir());
         List var2 = FLPVDefaultBuildings.writeMissing(FLPVSchematicStore.dir());
         var0.sendSuccess(
            () -> Component.literal(
               "§a[Схематики] Пример «example_guard_post» "
                  + (var1 ? "создан" : "уже лежит")
                  + " в "
                  + FLPVSchematicStore.dir()
                  + (var2.isEmpty() ? "" : "\n§7Заготовки зданий созданы: " + String.join(", ", var2))
                  + "\n§7Поставить: /fpschem place example_guard_post 0 30"
            ),
            true
         );
         return 1;
      } catch (Exception var3) {
         var0.sendFailure(Component.literal("§c[Схематики] Не удалось записать пример: " + var3.getMessage()));
         return 0;
      }
   }

   private static int save(CommandSourceStack var0, String var1, BlockPos var2, BlockPos var3) {
      Path var4 = FLPVSchematicStore.dir().resolve(var1 + ".litematic");
      if (!Files.exists(var4) && !FLPVSchematicStore.names().contains(var1)) {
         try {
            FLPVSchematic var5 = FLPVSchematicWriter.capture(var0.getLevel(), var2, var3, var1);
            FLPVSchematicWriter.write(var5, var4, var1, var0.getTextName(), "Снято командой /fpschem save");
            FLPVSchematicStore.clearCache();
            var0.sendSuccess(
               () -> Component.literal(
                  "§a[Схематики] Сохранено «"
                     + var1
                     + "»: "
                     + var5.sizeX
                     + "×"
                     + var5.sizeY
                     + "×"
                     + var5.sizeZ
                     + ", блоков "
                     + var5.nonAirCount()
                     + ", блок-сущностей "
                     + var5.blockEntities().size()
                     + "\n§7Файл: "
                     + var4
               ),
               true
            );
            return 1;
         } catch (Exception var6) {
            var0.sendFailure(Component.literal("§c[Схематики] Не удалось сохранить: " + var6.getMessage()));
            return 0;
         }
      } else {
         var0.sendFailure(Component.literal("§c[Схематики] «" + var1 + "» уже есть. Выберите другое имя или удалите файл."));
         return 0;
      }
   }

   private static int info(CommandSourceStack var0, String var1) {
      FLPVSchematic var2 = FLPVSchematicStore.get(var1);
      if (var2 == null) {
         var0.sendFailure(Component.literal("§c[Схематики] «" + var1 + "» не найдена или не читается (подробности в логе сервера)."));
         return 0;
      } else {
         var0.sendSuccess(
            () -> Component.literal(
               "§a[Схематики] «"
                  + var1
                  + "»: "
                  + var2.sizeX
                  + "×"
                  + var2.sizeY
                  + "×"
                  + var2.sizeZ
                  + ", блоков "
                  + var2.nonAirCount()
                  + ", состояний в палитре "
                  + var2.paletteSize()
                  + ", блок-сущностей "
                  + var2.blockEntities().size()
            ),
            false
         );
         return 1;
      }
   }

   private static int place(CommandSourceStack var0, String var1, int var2, int var3) {
      ServerPlayer var4;
      try {
         var4 = var0.getPlayerOrException();
      } catch (Exception var8) {
         var0.sendFailure(Component.literal("Команду может вызывать только игрок."));
         return 0;
      }

      HitResult var5 = var4.pick(8.0, 0.0F, false);
      BlockPos var6;
      if (var5 instanceof BlockHitResult var7 && var5.getType() == Type.BLOCK) {
         var6 = var7.getBlockPos().above();
      } else {
         var6 = var4.blockPosition();
      }

      FLPVBuildJob var9 = FLPVBuilder.start(var4.serverLevel(), var1, var6, var2, false, var3 * 1000L, "");
      if (var9 == null) {
         var0.sendFailure(Component.literal("§c[Схематики] «" + var1 + "» не найдена или не читается."));
         return 0;
      } else {
         var0.sendSuccess(
            () -> Component.literal(
               "§a[Постройка] №"
                  + var9.id
                  + " «"
                  + var1
                  + "»: "
                  + var9.total()
                  + " блоков за "
                  + var3
                  + " с, угол ["
                  + var6.getX()
                  + " "
                  + var6.getY()
                  + " "
                  + var6.getZ()
                  + "], поворот "
                  + var2 * 90
                  + "°"
            ),
            true
         );
         return 1;
      }
   }

   private static int jobs(CommandSourceStack var0) {
      List<FLPVBuildJob> var1 = FLPVBuilder.jobs();
      var0.sendSuccess(() -> Component.literal("§e[Постройки] Всего: " + var1.size()), false);
      long var2 = System.currentTimeMillis();

      for (FLPVBuildJob var5 : var1) {
         int var6 = var5.total() == 0 ? 0 : (int)(100L * var5.placed / var5.total());
         var0.sendSuccess(
            () -> Component.literal(
               "§7- §f№"
                  + var5.id
                  + " "
                  + var5.schematic
                  + " §7["
                  + var5.ox
                  + " "
                  + var5.oy
                  + " "
                  + var5.oz
                  + "] "
                  + (var5.finished ? "§aготово" : "§e" + var6 + "% (по времени " + (int)(var5.fraction(var2) * 100.0F) + "%)")
            ),
            false
         );
      }

      return var1.size();
   }

   private static int progress(CommandSourceStack var0, int var1, int var2) {
      FLPVBuildJob var3 = FLPVBuilder.find(var1);
      if (var3 == null) {
         var0.sendFailure(Component.literal("§c[Постройка] №" + var1 + " не найдена."));
         return 0;
      } else {
         FLPVBuilder.setFraction(var3, var2 / 100.0F);
         var0.sendSuccess(() -> Component.literal("§a[Постройка] №" + var1 + ": готовность по времени " + var2 + "%."), true);
         return 1;
      }
   }

   private static int cancel(CommandSourceStack var0, int var1) {
      if (!FLPVBuilder.cancel(var0.getServer(), var1)) {
         var0.sendFailure(Component.literal("§c[Постройка] №" + var1 + " не найдена."));
         return 0;
      } else {
         var0.sendSuccess(() -> Component.literal("§a[Постройка] №" + var1 + " остановлена (поставленные блоки остались)."), true);
         return 1;
      }
   }
}
