package com.flpv.hangar;

import com.flpv.block.FLPVBlocks;
import com.flpv.block.GarageTerminalBlock;
import com.flpv.server.FLPVAreas;
import com.flpv.server.FLPVSelection;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import java.util.List;
import java.util.Locale;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public final class FLPVGarageCommands {
   private static final String SIDES_TEXT = "Сторона: red, blue или pmc (ЧВК).";

   private FLPVGarageCommands() {
   }

   private static String side(String var0) {
      return FLPVHangar.group(var0);
   }

   private static int fail(CommandSourceStack var0, String var1) {
      var0.sendFailure(Component.literal("§c" + var1));
      return 0;
   }

   private static RequiredArgumentBuilder<CommandSourceStack, String> sideArg() {
      return Commands.argument("side", StringArgumentType.word())
         .suggests((var0, var1) -> SharedSuggestionProvider.suggest(new String[]{"red", "blue", "pmc"}, var1));
   }

   public static void attach(LiteralArgumentBuilder<CommandSourceStack> var0) {
      var0.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("terminal")
                        .then(
                           Commands.literal("garage")
                              .then(
                                 sideArg()
                                    .executes(var0x -> garageTerminal((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "side")))
                              )
                        ))
                     .then(
                        Commands.literal("air")
                           .then(sideArg().executes(var0x -> airTerminal((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "side"))))
                     ))
                  .then(
                     ((LiteralArgumentBuilder)Commands.literal("field").executes(var0x -> fieldTerminal((CommandSourceStack)var0x.getSource(), "")))
                        .then(sideArg().executes(var0x -> fieldTerminal((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "side"))))
                  ))
               .then(Commands.literal("list").executes(var0x -> list((CommandSourceStack)var0x.getSource()))))
            .then(
               ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("remove")
                        .then(Commands.literal("garage").executes(var0x -> removeGarage((CommandSourceStack)var0x.getSource(), false))))
                     .then(Commands.literal("air").executes(var0x -> removeGarage((CommandSourceStack)var0x.getSource(), true))))
                  .then(Commands.literal("field").executes(var0x -> removeGarage((CommandSourceStack)var0x.getSource(), false)))
            )
      );
      var0.then(Commands.literal("garage").then(zoneNode("zone")));
      var0.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("airpad")
                     .then(
                        Commands.literal("add")
                           .then(sideArg().executes(var0x -> addAirPad((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "side"))))
                     ))
                  .then(Commands.literal("list").executes(var0x -> listAirPads((CommandSourceStack)var0x.getSource()))))
               .then(Commands.literal("remove").then(Commands.argument("id", IntegerArgumentType.integer(1)).executes(var0x -> {
                  int var1 = IntegerArgumentType.getInteger(var0x, "id");
                  if (!FLPVAirPads.remove(var1)) {
                     return fail((CommandSourceStack)var0x.getSource(), "[Ангар] Площадки авиации #" + var1 + " нет.");
                  } else {
                     ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal("§a[Ангар] Площадка авиации #" + var1 + " удалена."), true);
                     return 1;
                  }
               }))))
            .then(Commands.literal("clear").executes(var0x -> {
               int var1 = FLPVAirPads.clear();
               ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal("§a[Ангар] Удалено площадок авиации: " + var1), true);
               return var1;
            }))
      );
   }

   static int addAirPad(CommandSourceStack var0, String var1) {
      String var2 = side(var1);
      if (var2 == null) {
         return fail(var0, "Сторона: red, blue или pmc (ЧВК).");
      } else {
         ServerPlayer var3 = var0.getPlayer();
         if (var3 == null) {
            return fail(var0, "Команду вызывает игрок: встаньте на место площадки лицом туда, куда смотреть носу машины.");
         } else {
            FLPVAirPads.Pad var4 = FLPVAirPads.add(var2, var3);
            var0.sendSuccess(
               () -> Component.literal(
                  "§a[Ангар] Площадка авиации #"
                     + var4.id
                     + " «"
                     + FLPVHangar.groupLabel(var2)
                     + "»: "
                     + (int)Math.floor(var4.x)
                     + " "
                     + (int)var4.y
                     + " "
                     + (int)Math.floor(var4.z)
                     + ". Вертолёты и самолёты этого ангара теперь выезжают из ангара на свободную площадку."
               ),
               true
            );
            return 1;
         }
      }
   }

   static int listAirPads(CommandSourceStack var0) {
      List<FLPVAirPads.Pad> var1 = FLPVAirPads.all();
      if (var1.isEmpty()) {
         var0.sendSuccess(() -> Component.literal("§7[Ангар] Площадок авиации нет: авиация выезжает перед терминалом. §e/fp airpad add <red|blue|pmc>"), false);
         return 0;
      } else {
         for (FLPVAirPads.Pad var3 : var1) {
            var0.sendSuccess(
               () -> Component.literal(
                  "§7#"
                     + var3.id
                     + " §f"
                     + FLPVHangar.groupLabel(var3.side)
                     + " §7"
                     + var3.dim
                     + " §f"
                     + (int)Math.floor(var3.x)
                     + " "
                     + (int)var3.y
                     + " "
                     + (int)Math.floor(var3.z)
               ),
               false
            );
         }

         return var1.size();
      }
   }

   public static LiteralArgumentBuilder<CommandSourceStack> zoneNode(String var0) {
      return (LiteralArgumentBuilder<CommandSourceStack>)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                    var0
                                 )
                                 .then(
                                    Commands.literal("add")
                                       .then(
                                          ((RequiredArgumentBuilder)sideArg()
                                                .executes(
                                                   var0x -> addZone((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "side"), 10)
                                                ))
                                             .then(
                                                Commands.argument("radius", IntegerArgumentType.integer(3, 60))
                                                   .executes(
                                                      var0x -> addZone(
                                                         (CommandSourceStack)var0x.getSource(),
                                                         StringArgumentType.getString(var0x, "side"),
                                                         IntegerArgumentType.getInteger(var0x, "radius")
                                                      )
                                                   )
                                             )
                                       )
                                 ))
                              .then(FLPVSelection.pos1("/" + var0 + " pos2 red|blue|pmc")))
                           .then(
                              FLPVSelection.pos2(
                                 "/" + var0, "side", List.of("red", "blue", "pmc"), true, (var0x, var1, var2, var3) -> addCorners(var0x, var3, var1, var2)
                              )
                           ))
                        .then(Commands.literal("list").executes(var0x -> listZones((CommandSourceStack)var0x.getSource()))))
                     .then(
                        Commands.literal("exit")
                           .then(
                              Commands.argument("id", IntegerArgumentType.integer(1))
                                 .then(
                                    ((RequiredArgumentBuilder)Commands.argument("point", IntegerArgumentType.integer(1, 3))
                                          .executes(
                                             var0x -> setExit(
                                                (CommandSourceStack)var0x.getSource(),
                                                IntegerArgumentType.getInteger(var0x, "id"),
                                                IntegerArgumentType.getInteger(var0x, "point"),
                                                false
                                             )
                                          ))
                                       .then(
                                          Commands.literal("remove")
                                             .executes(
                                                var0x -> setExit(
                                                   (CommandSourceStack)var0x.getSource(),
                                                   IntegerArgumentType.getInteger(var0x, "id"),
                                                   IntegerArgumentType.getInteger(var0x, "point"),
                                                   true
                                                )
                                             )
                                       )
                                 )
                           )
                     ))
                  .then(
                     Commands.literal("show")
                        .then(
                           Commands.argument("id", IntegerArgumentType.integer(1))
                              .executes(var0x -> showZone((CommandSourceStack)var0x.getSource(), IntegerArgumentType.getInteger(var0x, "id")))
                        )
                  ))
               .then(
                  Commands.literal("tp")
                     .then(
                        Commands.argument("id", IntegerArgumentType.integer(1))
                           .executes(var0x -> tpZone((CommandSourceStack)var0x.getSource(), IntegerArgumentType.getInteger(var0x, "id")))
                     )
               ))
            .then(
               Commands.literal("remove")
                  .then(
                     Commands.argument("id", IntegerArgumentType.integer(1))
                        .executes(var0x -> removeZone((CommandSourceStack)var0x.getSource(), IntegerArgumentType.getInteger(var0x, "id")))
                  )
            ))
         .then(Commands.literal("clear").executes(var0x -> {
            int var1 = FLPVGarageZones.clear();
            ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal("§a[Гараж] Удалено зон: " + var1), true);
            return var1;
         }));
   }

   public static LiteralArgumentBuilder<CommandSourceStack> rootZoneNode() {
      return (LiteralArgumentBuilder<CommandSourceStack>)zoneNode("hangarzone").requires(var0 -> var0.hasPermission(2));
   }

   static int garageTerminal(CommandSourceStack var0, String var1) {
      String var2 = side(var1);
      if (var2 == null) {
         return fail(var0, "Сторона: red, blue или pmc (ЧВК).");
      } else {
         ServerPlayer var3 = var0.getPlayer();
         if (var3 == null) {
            return fail(var0, "Команду вызывает игрок: встаньте перед местом терминала.");
         } else {
            ServerLevel var4 = var3.serverLevel();
            Direction var5 = var3.getDirection();
            BlockPos var6 = var3.blockPosition().relative(var5, 2);
            if (!var4.getBlockState(var6).canBeReplaced()) {
               var6 = var6.above();
            }

            if (!var4.getBlockState(var6).canBeReplaced()) {
               return fail(var0, "[Гараж] Место занято: отойдите на открытое место.");
            } else {
               BlockState var7 = (BlockState)((Block)FLPVBlocks.GARAGE_TERMINAL.get()).defaultBlockState().setValue(GarageTerminalBlock.FACING, var5.getOpposite());
               var4.setBlock(var6, var7, 3);
               FLPVGarageTerminals.add(var4, var6, var2);
               BlockPos var8 = var6;
               var0.sendSuccess(
                  () -> Component.literal(
                     "§a[Гараж] Терминал гаража «"
                        + FLPVHangar.groupLabel(var2)
                        + "» стоит на "
                        + var8.getX()
                        + " "
                        + var8.getY()
                        + " "
                        + var8.getZ()
                        + ": экраном к вам, ПКМ открывает ангар, техника выезжает перед экраном. Чтобы можно было завезти технику, задайте зону: §e/hangarzone add "
                        + var2
                  ),
                  true
               );
               return 1;
            }
         }
      }
   }

   static int airTerminal(CommandSourceStack var0, String var1) {
      String var2 = side(var1);
      if (var2 == null) {
         return fail(var0, "Сторона: red, blue или pmc (ЧВК).");
      } else {
         ServerPlayer var3 = var0.getPlayer();
         if (var3 == null) {
            return fail(var0, "Команду вызывает игрок: встаньте перед местом терминала.");
         } else {
            ServerLevel var4 = var3.serverLevel();
            Direction var5 = var3.getDirection();
            BlockPos var6 = var3.blockPosition().relative(var5, 2);
            if (!var4.getBlockState(var6).canBeReplaced()) {
               var6 = var6.above();
            }

            if (!var4.getBlockState(var6).canBeReplaced()) {
               return fail(var0, "[Авиация] Место занято: отойдите на открытое место.");
            } else {
               var4.setBlock(
                  var6,
                  (BlockState)((BlockState)((Block)FLPVBlocks.GARAGE_TERMINAL.get()).defaultBlockState().setValue(GarageTerminalBlock.FACING, var5.getOpposite()))
                     .setValue(GarageTerminalBlock.AIR, true),
                  3
               );
               FLPVGarageTerminals.add(var4, var6, var2);
               FLPVGarageTerminals.markAir(var4, var6);
               int var7 = FLPVAirPads.of(var2).size();
               BlockPos var8 = var6;
               var0.sendSuccess(
                  () -> Component.literal(
                     "§a[Авиация] Терминал авиации «"
                        + FLPVHangar.groupLabel(var2)
                        + "» стоит на "
                        + var8.getX()
                        + " "
                        + var8.getY()
                        + " "
                        + var8.getZ()
                        + ": в нём только самолёты и вертолёты, из обычных терминалов этой стороны они пропали. "
                        + (
                           var7 == 0
                              ? "Точки появления нет, техника выедет перед экраном: встаньте на полосу носом по взлёту и введите §e/fp airpad add " + var2
                              : "Точек появления: " + var7 + ", берётся ближняя свободная."
                        )
                  ),
                  true
               );
               return 1;
            }
         }
      }
   }

   static int fieldTerminal(CommandSourceStack var0, String var1) {
      String var2 = var1.isEmpty() ? "" : side(var1);
      if (var2 == null) {
         return fail(var0, "Сторона: red, blue или pmc (ЧВК), без стороны — для всех.");
      } else {
         ServerPlayer var3 = var0.getPlayer();
         if (var3 == null) {
            return fail(var0, "Команду вызывает игрок: встаньте перед местом терминала.");
         } else {
            ServerLevel var4 = var3.serverLevel();
            Direction var5 = var3.getDirection();
            BlockPos var6 = var3.blockPosition().relative(var5, 2);
            if (!var4.getBlockState(var6).canBeReplaced()) {
               var6 = var6.above();
            }

            if (!var4.getBlockState(var6).canBeReplaced()) {
               return fail(var0, "[Терминал] Место занято: отойдите на открытое место.");
            } else {
               var4.setBlock(var6, (BlockState)((Block)FLPVBlocks.GARAGE_TERMINAL.get()).defaultBlockState().setValue(GarageTerminalBlock.FACING, var5.getOpposite()), 3);
               FLPVGarageTerminals.add(var4, var6, var2);
               FLPVGarageTerminals.markField(var4, var6);
               BlockPos var7 = var6;
               var0.sendSuccess(
                  () -> Component.literal(
                     "§a[Терминал] Терминал спавна техники стоит на "
                        + var7.getX()
                        + " "
                        + var7.getY()
                        + " "
                        + var7.getZ()
                        + " ("
                        + FLPVFieldTerminal.placeName(var4, var7)
                        + ", "
                        + (!var2.isEmpty() ? "ангар: " + FLPVHangar.groupLabel(var2) : "для всех")
                        + "§a). ПКМ: игрок летает камерой и сам ставит свою технику в радиусе 20 блоков. Убрать: §e/fp terminal remove field"
                  ),
                  true
               );
               return 1;
            }
         }
      }
   }

   static int removeGarage(CommandSourceStack var0, boolean var1) {
      ServerPlayer var2 = var0.getPlayer();
      if (var2 == null) {
         return fail(var0, "Команду вызывает игрок.");
      } else {
         ServerLevel var3 = var2.serverLevel();
         BlockPos var4 = null;
         double var5 = 36.0;

         for (FLPVGarageTerminals.Entry var8 : FLPVGarageTerminals.all()) {
            if (var8.air == var1 && var8.dim.equals(var3.dimension().location().toString())) {
               double var9 = var8.x + 0.5 - var2.getX();
               double var11 = var8.y + 0.5 - var2.getY();
               double var13 = var8.z + 0.5 - var2.getZ();
               double var15 = var9 * var9 + var11 * var11 + var13 * var13;
               if (var15 <= var5) {
                  var5 = var15;
                  var4 = new BlockPos(var8.x, var8.y, var8.z);
               }
            }
         }

         if (var4 == null) {
            return fail(var0, var1 ? "[Авиация] В шести блоках нет терминала авиации." : "[Гараж] В шести блоках нет терминала гаража.");
         } else {
            if (var3.getBlockState(var4).is((Block)FLPVBlocks.GARAGE_TERMINAL.get())) {
               var3.removeBlock(var4, false);
            }

            FLPVGarageTerminals.remove(var3, var4);
            var0.sendSuccess(() -> Component.literal("§a[Гараж] Терминал убран."), true);
            return 1;
         }
      }
   }

   static int list(CommandSourceStack var0) {
      List<FLPVGarageTerminals.Entry> var1 = FLPVGarageTerminals.all();
      var0.sendSuccess(() -> Component.literal("§6[Терминалы] Гаражей-блоков: " + var1.size()), false);

      for (FLPVGarageTerminals.Entry var3 : var1) {
         var0.sendSuccess(
            () -> Component.literal(
               (var3.air ? "  §7авиация §f" : (var3.field ? "  §7спавн §f" : "  §7гараж §f"))
                  + var3.x
                  + " "
                  + var3.y
                  + " "
                  + var3.z
                  + " §7("
                  + var3.dim
                  + ", сторона: "
                  + (var3.side != null && !var3.side.isEmpty() ? var3.side : "любая")
                  + ")"
            ),
            false
         );
      }

      return var1.size();
   }

   static int addZone(CommandSourceStack var0, String var1, int var2) {
      String var3 = side(var1);
      if (var3 == null) {
         return fail(var0, "Сторона: red, blue или pmc (ЧВК).");
      } else {
         ServerPlayer var4 = var0.getPlayer();
         if (var4 == null) {
            return fail(var0, "Команду вызывает игрок: встаньте в зоне или возьмите углы /fp area pos1 и pos2.");
         } else {
            double[] var5 = FLPVAreas.selection(var4.getUUID());
            String var6 = var4.level().dimension().location().toString();
            FLPVGarageZones.Zone var7;
            if (var5 != null) {
               var7 = FLPVGarageZones.add(
                  var3, var6, Math.floor(var5[0]), Math.floor(var5[1]), Math.floor(var5[2]), Math.floor(var5[3]), var4.getY(), 4.0, 12.0
               );
            } else {
               double var8 = Math.floor(var4.getX());
               double var10 = Math.floor(var4.getZ());
               var7 = FLPVGarageZones.add(var3, var6, var8 - var2, var10 - var2, var8 + var2, var10 + var2, var4.getY(), 4.0, 12.0);
            }

            FLPVGarageZones.Zone var12 = var7;
            var0.sendSuccess(
               () -> Component.literal(
                  "§a[Гараж] Зона "
                     + var12.describe()
                     + " "
                     + (var5 != null ? "по вашим углам." : var2 * 2 + 1 + "x" + (var2 * 2 + 1) + " вокруг вас.")
                     + " Подъезжайте на технике внутрь и выбирайте в быстром меню «Завезти технику». Посмотреть границы: §e/hangarzone show "
                     + var12.id
               ),
               true
            );
            return 1;
         }
      }
   }

   static int addCorners(CommandSourceStack var0, String var1, BlockPos var2, BlockPos var3) {
      String var4 = side(var1);
      if (var4 == null) {
         return fail(var0, "Сторона: red, blue или pmc (ЧВК).");
      } else if (Math.abs(var2.getX() - var3.getX()) <= 200 && Math.abs(var2.getZ() - var3.getZ()) <= 200) {
         String var5 = var0.getLevel().dimension().location().toString();
         FLPVGarageZones.Zone var6 = FLPVGarageZones.addBox(
            var4, var5, var2.getX(), var2.getY(), var2.getZ(), var3.getX(), var3.getY(), var3.getZ()
         );
         var0.sendSuccess(
            () -> Component.literal(
               "§a[Гараж] Зона "
                  + var6.describe()
                  + " по углам. Её никто не видит; водителю внутри приходит вопрос «Завезти технику в ангар фракции?» и пункт «Завезти технику» в быстром меню. Границы для админа: §e/hangarzone show "
                  + var6.id
            ),
            true
         );
         return 1;
      } else {
         return fail(var0, "[Гараж] Слишком большая зона: не больше 200 блоков по стороне.");
      }
   }

   static int setExit(CommandSourceStack var0, int var1, int var2, boolean var3) {
      FLPVGarageZones.Zone var4 = FLPVGarageZones.get(var1);
      if (var4 == null) {
         return fail(var0, "Нет зоны №" + var1 + " (/hangarzone list).");
      } else if (var3) {
         FLPVGarageZones.setExit(var1, var2, null);
         var0.sendSuccess(() -> Component.literal("§a[Гараж] Точка выезда " + var2 + " зоны №" + var1 + " убрана."), true);
         return 1;
      } else {
         ServerPlayer var5 = var0.getPlayer();
         if (var5 == null) {
            return fail(var0, "Команду вызывает игрок: встаньте на место выезда и смотрите туда, куда техника встанет носом.");
         } else if (!var4.dim.equals(var5.level().dimension().location().toString())) {
            return fail(var0, "Зона №" + var1 + " в другом мире (" + var4.dim + ").");
         } else {
            FLPVGarageZones.Exit var6 = new FLPVGarageZones.Exit();
            var6.x = var5.getX();
            var6.y = var5.getY();
            var6.z = var5.getZ();
            var6.yaw = Mth.wrapDegrees(var5.getYRot());
            FLPVGarageZones.setExit(var1, var2, var6);
            boolean var7 = !var4.near(var6.x, var6.y, var6.z, 16.0);
            var0.sendSuccess(
               () -> Component.literal(
                  String.format(
                     Locale.ROOT,
                     "§a[Гараж] Точка выезда %d зоны №%d: %.1f %.1f %.1f, носом на %.0f°. Техника из ангара, вызванная с терминала этой зоны, встаёт на первую свободную точку.%s",
                     var2,
                     var1,
                     var6.x,
                     var6.y,
                     var6.z,
                     var6.yaw,
                     var7 ? " §eТочка далеко от зоны — проверьте номер зоны." : ""
                  )
               ),
               true
            );
            return 1;
         }
      }
   }

   static int listZones(CommandSourceStack var0) {
      List<FLPVGarageZones.Zone> var1 = FLPVGarageZones.all();
      var0.sendSuccess(() -> Component.literal("§6[Гараж] Зон: " + var1.size()), false);

      for (FLPVGarageZones.Zone var3 : var1) {
         var0.sendSuccess(() -> Component.literal("  §7" + var3.describe()), false);
      }

      return var1.size();
   }

   static int showZone(CommandSourceStack var0, int var1) {
      ServerPlayer var2 = var0.getPlayer();
      FLPVGarageZones.Zone var3 = FLPVGarageZones.get(var1);
      if (var3 == null) {
         return fail(var0, "Нет зоны №" + var1);
      } else if (var2 == null) {
         return fail(var0, "Команду вызывает игрок.");
      } else {
         FLPVGarageZones.show(var2, var3);
         return 1;
      }
   }

   static int tpZone(CommandSourceStack var0, int var1) {
      ServerPlayer var2 = var0.getPlayer();
      FLPVGarageZones.Zone var3 = FLPVGarageZones.get(var1);
      if (var3 == null) {
         return fail(var0, "Нет зоны №" + var1);
      } else if (var2 == null) {
         return fail(var0, "Команду вызывает игрок.");
      } else {
         for (ServerLevel var5 : var0.getServer().getAllLevels()) {
            if (var5.dimension().location().toString().equals(var3.dim)) {
               var2.teleportTo(var5, (var3.minX + var3.maxX) / 2.0, var3.minY + 4.0, (var3.minZ + var3.maxZ) / 2.0, var2.getYRot(), var2.getXRot());
               return 1;
            }
         }

         return fail(var0, "Нет измерения " + var3.dim);
      }
   }

   static int removeZone(CommandSourceStack var0, int var1) {
      if (!FLPVGarageZones.remove(var1)) {
         return fail(var0, "Нет зоны №" + var1);
      } else {
         var0.sendSuccess(() -> Component.literal("§a[Гараж] Зона №" + var1 + " удалена."), true);
         return 1;
      }
   }
}
