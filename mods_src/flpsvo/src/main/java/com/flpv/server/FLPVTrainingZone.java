package com.flpv.server;

import com.flpv.data.FLPVTeam;
import com.flpv.data.Zone;
import com.flpv.data.ZoneType;
import com.flpv.economy.FLPVFactoryAreas;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVTrainingZone {
   public static final String ID_PREFIX = "training_";
   public static final int DOWN = 6;
   public static final int UP = 24;
   public static final int MAX_RADIUS = 100;
   private static final String TAG = "§c[Полигон] ";

   private FLPVTrainingZone() {
   }

   public static List<Zone> zones() {
      ArrayList<Zone> var0 = new ArrayList<>();

      for (Zone var2 : FLPVZones.all()) {
         if (var2.type == ZoneType.TRAINING) {
            var0.add(var2);
         }
      }

      var0.sort(Comparator.comparing(var0x -> var0x.id));
      return var0;
   }

   public static String nextId() {
      for (int var0 = 1; var0 < 1000; var0++) {
         if (!FLPVZones.exists("training_" + var0)) {
            return "training_" + var0;
         }
      }

      return "training_" + System.currentTimeMillis();
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void onCommands(RegisterCommandsEvent var0) {
      List var1 = List.of("red", "blue", "any");
      var0.getDispatcher()
         .register(
            (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("fp").requires(var0x -> var0x.hasPermission(2)))
               .then(
                  ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                          "trainingzone"
                                       )
                                       .then(
                                          Commands.literal("create")
                                             .then(
                                                ((RequiredArgumentBuilder)Commands.argument("radius", IntegerArgumentType.integer(2, 100))
                                                      .executes(
                                                         var0x -> createAround(
                                                            (CommandSourceStack)var0x.getSource(), IntegerArgumentType.getInteger(var0x, "radius"), ""
                                                         )
                                                      ))
                                                   .then(
                                                      Commands.argument("side", StringArgumentType.word())
                                                         .suggests((var1x, var2) -> SharedSuggestionProvider.suggest(var1, var2))
                                                         .executes(
                                                            var0x -> createAround(
                                                               (CommandSourceStack)var0x.getSource(),
                                                               IntegerArgumentType.getInteger(var0x, "radius"),
                                                               StringArgumentType.getString(var0x, "side")
                                                            )
                                                         )
                                                   )
                                             )
                                       ))
                                    .then(FLPVSelection.pos1("/fp trainingzone pos2 [red|blue|any]")))
                                 .then(
                                    FLPVSelection.pos2(
                                       "/fp trainingzone",
                                       "side",
                                       var1,
                                       false,
                                       (var0x, var1x, var2, var3) -> createBox(var0x, var1x, var2, var3 == null ? "" : var3)
                                    )
                                 ))
                              .then(
                                 Commands.literal("corners")
                                    .then(
                                       Commands.argument("from", BlockPosArgument.blockPos())
                                          .then(
                                             ((RequiredArgumentBuilder)Commands.argument("to", BlockPosArgument.blockPos())
                                                   .executes(
                                                      var0x -> createBox(
                                                         (CommandSourceStack)var0x.getSource(),
                                                         BlockPosArgument.getBlockPos(var0x, "from"),
                                                         BlockPosArgument.getBlockPos(var0x, "to"),
                                                         ""
                                                      )
                                                   ))
                                                .then(
                                                   Commands.argument("side", StringArgumentType.word())
                                                      .suggests((var1x, var2) -> SharedSuggestionProvider.suggest(var1, var2))
                                                      .executes(
                                                         var0x -> createBox(
                                                            (CommandSourceStack)var0x.getSource(),
                                                            BlockPosArgument.getBlockPos(var0x, "from"),
                                                            BlockPosArgument.getBlockPos(var0x, "to"),
                                                            StringArgumentType.getString(var0x, "side")
                                                         )
                                                      )
                                                )
                                          )
                                    )
                              ))
                           .then(
                              Commands.literal("remove")
                                 .then(
                                    Commands.argument("id", StringArgumentType.word())
                                       .suggests((var0x, var1x) -> SharedSuggestionProvider.suggest(idsPlus("here"), var1x))
                                       .executes(var0x -> remove((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "id")))
                                 )
                           ))
                        .then(Commands.literal("list").executes(var0x -> list((CommandSourceStack)var0x.getSource()))))
                     .then(
                        ((LiteralArgumentBuilder)Commands.literal("info").executes(var0x -> info((CommandSourceStack)var0x.getSource(), "here")))
                           .then(
                              Commands.argument("id", StringArgumentType.word())
                                 .suggests((var0x, var1x) -> SharedSuggestionProvider.suggest(idsPlus("here"), var1x))
                                 .executes(var0x -> info((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "id")))
                           )
                     )
               )
         );
   }

   private static List<String> idsPlus(String var0) {
      ArrayList var1 = new ArrayList();

      for (Zone var3 : zones()) {
         var1.add(var3.id);
      }

      var1.add(var0);
      return var1;
   }

   private static int fail(CommandSourceStack var0, String var1) {
      var0.sendFailure(Component.literal("§c[Полигон] " + var1));
      return 0;
   }

   private static String boxText(Zone var0) {
      return "x "
         + (int)var0.minX
         + ".."
         + ((int)var0.maxX - 1)
         + ", y "
         + (int)var0.minY
         + ".."
         + ((int)var0.maxY - 1)
         + ", z "
         + (int)var0.minZ
         + ".."
         + ((int)var0.maxZ - 1)
         + " ("
         + (int)(var0.maxX - var0.minX)
         + "x"
         + (int)(var0.maxY - var0.minY)
         + "x"
         + (int)(var0.maxZ - var0.minZ)
         + ")";
   }

   private static String sideText(Zone var0) {
      if (var0.side != null && !var0.side.isEmpty()) {
         FLPVTeam var1 = FLPVTeam.parse(var0.side);
         return var1.isPlayable() ? var1.label() : var0.side;
      } else {
         return "обе";
      }
   }

   private static int createAround(CommandSourceStack var0, int var1, String var2) {
      if (!var0.isPlayer()) {
         return fail(var0, "Только игроком: зона ставится вокруг вас. С консоли: /fp trainingzone corners <x y z> <x y z> [red|blue|any]");
      } else {
         BlockPos var3 = var0.getPlayer().blockPosition();
         return make(var0, var3.offset(-var1, -6, -var1), var3.offset(var1, 24, var1), var2);
      }
   }

   private static int createBox(CommandSourceStack var0, BlockPos var1, BlockPos var2, String var3) {
      int var4 = Math.abs(var1.getX() - var2.getX()) + 1;
      int var5 = Math.abs(var1.getZ() - var2.getZ()) + 1;
      if (var4 > 201 || var5 > 201) {
         return fail(var0, "Слишком большой полигон: не больше 201 блоков в сторону.");
      } else {
         return var4 >= 3 && var5 >= 3
            ? make(
               var0,
               new BlockPos(var1.getX(), Math.min(var1.getY(), var2.getY()) - 6, var1.getZ()),
               new BlockPos(var2.getX(), Math.max(var1.getY(), var2.getY()) + 24, var2.getZ()),
               var3
            )
            : fail(var0, "Слишком маленький полигон: хотя бы 3 на 3 блока.");
      }
   }

   private static int make(CommandSourceStack var0, BlockPos var1, BlockPos var2, String var3) {
      String var4 = FLPVFactoryAreas.sideOf(var3);
      if (var4 == null) {
         return fail(var0, "Сторона — red, blue или any (обе), а не «" + var3 + "».");
      } else {
         Zone var5 = FLPVZones.create(
            nextId(),
            ZoneType.TRAINING,
            var0.getLevel().dimension().location().toString(),
            Math.min(var1.getX(), var2.getX()),
            Math.min(var1.getY(), var2.getY()),
            Math.min(var1.getZ(), var2.getZ()),
            Math.max(var1.getX(), var2.getX()) + 1.0,
            Math.max(var1.getY(), var2.getY()) + 1.0,
            Math.max(var1.getZ(), var2.getZ()) + 1.0,
            "Полигон"
         );
         var5.side = var4;
         FLPVZones.save();
         FLPVRecruitPath.rangeZonesChanged(var0.getServer());
         var0.sendSuccess(
            () -> Component.literal(
               "§a[Полигон] Зона §f"
                  + var5.id
                  + " §aсоздана: "
                  + boxText(var5)
                  + ", сторона: "
                  + sideText(var5)
                  + ". Мишени (tacz:target, minecraft:target) поставьте внутри неё: попадания по ним считает «Путь новобранца»; в зоне оружие и лёгкая техника без лицензии. Убрать: /fp trainingzone remove "
                  + var5.id
            ),
            true
         );
         return 1;
      }
   }

   private static Zone find(CommandSourceStack var0, String var1) {
      if ("here".equalsIgnoreCase(var1)) {
         return !var0.isPlayer() ? null : FLPVZones.zoneAt(var0.getPlayer(), ZoneType.TRAINING);
      } else {
         Zone var2 = FLPVZones.get(var1);
         return var2 != null && var2.type == ZoneType.TRAINING ? var2 : null;
      }
   }

   private static int remove(CommandSourceStack var0, String var1) {
      Zone var2 = find(var0, var1.toLowerCase(Locale.ROOT));
      if (var2 == null) {
         return fail(var0, "Нет такого полигона: " + var1 + " (список: /fp trainingzone list; here — тот, где вы стоите).");
      } else {
         String var3 = var2.id;
         FLPVZones.delete(var3);
         FLPVRecruitPath.rangeZonesChanged(var0.getServer());
         var0.sendSuccess(() -> Component.literal("§a[Полигон] Зона §f" + var3 + " §aубрана."), true);
         return 1;
      }
   }

   private static int list(CommandSourceStack var0) {
      List<Zone> var1 = zones();
      if (var1.isEmpty()) {
         return fail(var0, "Полигонов нет: встаньте на полигон и введите /fp trainingzone create <радиус> [red|blue|any]");
      } else {
         for (Zone var3 : var1) {
            var0.sendSuccess(() -> Component.literal("§e" + var3.id + " §7" + var3.dimension + " " + boxText(var3) + ", сторона: " + sideText(var3)), false);
         }

         return var1.size();
      }
   }

   private static int info(CommandSourceStack var0, String var1) {
      Zone var2 = find(var0, var1.toLowerCase(Locale.ROOT));
      if (var2 == null) {
         return fail(var0, "here — вы не стоите на полигоне; или нет такого: " + var1 + " (список: /fp trainingzone list)");
      } else {
         int var3 = 0;
         int var4 = 0;

         for (ServerPlayer var6 : var0.getServer().getPlayerList().getPlayers()) {
            if (var2.contains(var6.level().dimension().location().toString(), var6.getX(), var6.getY(), var6.getZ())) {
               var3++;
            }

            if (FLPVRecruitPath.current(var6.getUUID()) == FLPVRecruitPath.Step.RANGE) {
               var4++;
            }
         }

         int var7 = var3;
         int var8 = var4;
         var0.sendSuccess(() -> Component.literal("§e[Полигон] §f" + var2.id + " §7(" + var2.dimension + "), сторона: " + sideText(var2)), false);
         var0.sendSuccess(() -> Component.literal("§7Размер: " + boxText(var2)), false);
         var0.sendSuccess(
            () -> Component.literal(
               "§7Игроков внутри: "
                  + var7
                  + ", новобранцев на шаге «Полигон» онлайн: "
                  + var8
                  + ". Засчитываются мишени внутри зоны (по высоте от -3 до +8 блоков) и мишени не дальше 128 блоков от стрелка, стоящего в зоне."
            ),
            false
         );
         return 1;
      }
   }
}
