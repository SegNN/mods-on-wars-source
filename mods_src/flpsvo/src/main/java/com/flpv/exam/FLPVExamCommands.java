package com.flpv.exam;

import com.flpv.apps.FLPVApps;
import com.flpv.data.FLPVTeam;
import com.flpv.entity.FLPVDummyEntity;
import com.flpv.server.interaction.FLPVDummyManager;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVExamCommands {
   private static final String[] ROUTE_KINDS = new String[]{"drive", "air", "obstacle"};
   private static final String[] SPOT_KINDS = new String[]{"weapon", "drive", "air"};
   private static final String[] RADIUS_KINDS = new String[]{"weapon", "drive", "air", "obstacle"};

   private FLPVExamCommands() {
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void onCommands(RegisterCommandsEvent var0) {
      LiteralArgumentBuilder var1 = Commands.literal("exam");
      var1.then(
         ((LiteralArgumentBuilder)Commands.literal("npc").executes(var0x -> spawn((CommandSourceStack)var0x.getSource(), "")))
            .then(
               Commands.argument("args", StringArgumentType.greedyString())
                  .executes(var0x -> spawn((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "args")))
            )
      );
      var1.then(
         ((LiteralArgumentBuilder)Commands.literal("remove").executes(var0x -> remove((CommandSourceStack)var0x.getSource(), false)))
            .then(Commands.literal("all").executes(var0x -> remove((CommandSourceStack)var0x.getSource(), true)))
      );
      var1.then(Commands.literal("list").executes(var0x -> list((CommandSourceStack)var0x.getSource())));
      var1.then(Commands.literal("info").executes(var0x -> info((CommandSourceStack)var0x.getSource())));
      var1.then(Commands.literal("reload").executes(var0x -> {
         FLPVExamConfig.reload();
         ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal("§a[Экзамены] config/flpv/licence_exams.json перечитан."), true);
         return 1;
      }));
      LiteralArgumentBuilder var2 = Commands.literal("spot");

      for (String var6 : SPOT_KINDS) {
         var2.then(sided(var6, var1x -> var2x -> setSpot((CommandSourceStack)var2x.getSource(), var6, var1x)));
      }

      LiteralArgumentBuilder var16 = Commands.literal("remove");

      for (String var7 : SPOT_KINDS) {
         var16.then(sided(var7, var1x -> var2x -> removeSpot((CommandSourceStack)var2x.getSource(), var7, var1x)));
      }

      var2.then(var16);
      var1.then(var2);
      LiteralArgumentBuilder var18 = Commands.literal("point");
      LiteralArgumentBuilder var20 = Commands.literal("undo");
      LiteralArgumentBuilder var22 = Commands.literal("clear");
      LiteralArgumentBuilder var23 = Commands.literal("final");
      LiteralArgumentBuilder var8 = Commands.literal("show");

      for (String var12 : ROUTE_KINDS) {
         var18.then(sided(var12, var1x -> var2x -> addPoint((CommandSourceStack)var2x.getSource(), var12, false, var1x)));
         var23.then(sided(var12, var1x -> var2x -> addPoint((CommandSourceStack)var2x.getSource(), var12, true, var1x)));
         var20.then(sided(var12, var1x -> var2x -> undo((CommandSourceStack)var2x.getSource(), var12, var1x)));
         var22.then(sided(var12, var1x -> var2x -> clear((CommandSourceStack)var2x.getSource(), var12, var1x)));
         var8.then(sided(var12, var1x -> var2x -> show((CommandSourceStack)var2x.getSource(), var12, var1x)));
      }

      LiteralArgumentBuilder var24 = Commands.literal("remove");

      for (String var13 : ROUTE_KINDS) {
         var24.then(sided(var13, var1x -> var2x -> removePoint((CommandSourceStack)var2x.getSource(), var13, var1x)));
      }

      var18.then(var24);
      ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)var1.then(var18)).then(var20)).then(var22))
            .then(var23))
         .then(var8);
      LiteralArgumentBuilder var26 = Commands.literal("radius");

      for (String var14 : RADIUS_KINDS) {
         var26.then(
            Commands.literal(var14)
               .then(
                  Commands.argument("blocks", DoubleArgumentType.doubleArg(2.0, 300.0))
                     .executes(var1x -> setRadius((CommandSourceStack)var1x.getSource(), var14, DoubleArgumentType.getDouble(var1x, "blocks")))
               )
         );
      }

      var1.then(var26);
      LiteralArgumentBuilder var29 = Commands.literal("price");

      for (String var15 : SPOT_KINDS) {
         var29.then(
            Commands.literal(var15)
               .then(
                  Commands.argument("dollars", IntegerArgumentType.integer(0, 1000000))
                     .executes(var1x -> setPrice((CommandSourceStack)var1x.getSource(), var15, IntegerArgumentType.getInteger(var1x, "dollars")))
               )
         );
      }

      var1.then(var29);
      var1.then(
         Commands.literal("stop")
            .then(
               ((RequiredArgumentBuilder)Commands.argument("player", EntityArgument.player())
                     .executes(var0x -> stop((CommandSourceStack)var0x.getSource(), EntityArgument.getPlayer(var0x, "player"), false)))
                  .then(
                     Commands.literal("refund").executes(var0x -> stop((CommandSourceStack)var0x.getSource(), EntityArgument.getPlayer(var0x, "player"), true))
                  )
            )
      );
      var0.getDispatcher().register((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("fp").requires(var0x -> var0x.hasPermission(2))).then(var1));
      var0.getDispatcher().register((LiteralArgumentBuilder)Commands.literal("exitexam").executes(var0x -> {
         ServerPlayer var1x = ((CommandSourceStack)var0x.getSource()).getPlayerOrException();
         if (!FLPVExams.exit(var1x)) {
            ((CommandSourceStack)var0x.getSource()).sendFailure(Component.literal("§c[Экзамен] Вы не сдаёте экзамен."));
            return 0;
         } else {
            return 1;
         }
      }));
   }

   private static int fail(CommandSourceStack var0, String var1) {
      var0.sendFailure(Component.literal("§c[Экзамены] " + var1));
      return 0;
   }

   private static int ok(CommandSourceStack var0, String var1) {
      var0.sendSuccess(() -> Component.literal("§a[Экзамены] " + var1), true);
      return 1;
   }

   private static int spawn(CommandSourceStack var0, String var1) {
      String var2 = var1 == null ? "" : var1.trim();
      String var3 = "none";
      int var4 = var2.lastIndexOf(32);
      String var5 = var4 < 0 ? var2 : var2.substring(var4 + 1);
      if (var5.equalsIgnoreCase("red") || var5.equalsIgnoreCase("blue") || var5.equalsIgnoreCase("none")) {
         var3 = var5.toLowerCase(Locale.ROOT);
         var2 = var4 < 0 ? "" : var2.substring(0, var4).trim();
      }

      return var2.length() > 24 ? fail(var0, "Имя длиннее 24 знаков.") : FLPVDummyManager.spawnLicenser(var0, var2, var3);
   }

   public static List<FLPVDummyEntity> all(MinecraftServer var0) {
      ArrayList var1 = new ArrayList();

      for (ServerLevel var3 : var0.getAllLevels()) {
         for (Entity var5 : var3.getAllEntities()) {
            if (var5 instanceof FLPVDummyEntity var6 && var6.npcRole() == 11 && var6.isAlive()) {
               var1.add(var6);
            }
         }
      }

      return var1;
   }

   private static int remove(CommandSourceStack var0, boolean var1) {
      List<FLPVDummyEntity> var2 = all(var0.getServer());
      ArrayList<FLPVDummyEntity> var3 = new ArrayList<>();
      if (var1) {
         var3.addAll(var2);
      } else {
         if (!var0.isPlayer()) {
            return fail(var0, "Только игроком: убирается ближайший (8 блоков). Все: /fp exam remove all");
         }

         ServerPlayer var4 = var0.getPlayer();
         FLPVDummyEntity var5 = null;
         double var6 = 64.0;

         for (FLPVDummyEntity var9 : var2) {
            double var10 = var9.distanceToSqr(var4);
            if (var9.level() == var4.level() && var10 < var6) {
               var5 = var9;
               var6 = var10;
            }
         }

         if (var5 != null) {
            var3.add(var5);
         }
      }

      if (var3.isEmpty()) {
         return fail(var0, var1 ? "Лицензиаров нет." : "Рядом (8 блоков) нет лицензиара.");
      } else {
         for (FLPVDummyEntity var13 : var3) {
            var13.discard();
         }

         return ok(var0, "Убрано лицензиаров: " + var3.size());
      }
   }

   private static int list(CommandSourceStack var0) {
      List<FLPVDummyEntity> var1 = all(var0.getServer());

      for (FLPVDummyEntity var3 : var1) {
         FLPVTeam var4 = FLPVTeam.byId(var3.getFactionId());
         var0.sendSuccess(
            () -> Component.literal(
               "§e"
                  + var3.getSkinName()
                  + " §7"
                  + var3.level().dimension().location()
                  + " "
                  + Math.round(var3.getX())
                  + " "
                  + Math.round(var3.getY())
                  + " "
                  + Math.round(var3.getZ())
                  + ", сторона: "
                  + (var4.isPlayable() ? var4.label() : "обе")
            ),
            false
         );
      }

      List<String> var5 = FLPVExams.describe();

      for (String var7 : var5) {
         var0.sendSuccess(() -> Component.literal("§b" + var7), false);
      }

      return var1.isEmpty() && var5.isEmpty() ? fail(var0, "Лицензиаров нет: /fp exam npc [имя] [red|blue]") : Math.max(1, var1.size());
   }

   private static FLPVExamConfig.Point here(ServerPlayer var0) {
      return new FLPVExamConfig.Point(var0.level().dimension().location().toString(), var0.getX(), var0.getY(), var0.getZ(), var0.getYRot());
   }

   private static LiteralArgumentBuilder<CommandSourceStack> sided(String var0, Function<String, Command<CommandSourceStack>> var1) {
      return (LiteralArgumentBuilder<CommandSourceStack>)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(var0)
               .executes((Command)var1.apply(null)))
            .then(Commands.literal("red").executes((Command)var1.apply("red"))))
         .then(Commands.literal("blue").executes((Command)var1.apply("blue")));
   }

   private static String whose(String var0) {
      return var0 == null ? "" : " [" + FLPVExamConfig.sideName(var0) + "]";
   }

   private static List<FLPVExamConfig.Point> route(FLPVExamConfig.Data var0, String var1, String var2) {
      if (var2 != null) {
         FLPVExamConfig.Places var3 = FLPVExamConfig.sideOf(var0, var2, true);

         return switch (var1) {
            case "drive" -> var3.driveRoute;
            case "air" -> var3.airRoute;
            default -> var3.obstacleRoute;
         };
      } else {
         return switch (var1) {
            case "drive" -> var0.driveRoute;
            case "air" -> var0.airRoute;
            default -> var0.obstacleRoute;
         };
      }
   }

   private static int setSpot(CommandSourceStack var0, String var1, String var2) {
      if (!var0.isPlayer()) {
         return fail(var0, "Только игроком: место ставится там, где вы стоите, и смотрит туда, куда вы смотрите.");
      } else {
         FLPVExamConfig.Data var3 = FLPVExamConfig.get();
         FLPVExamConfig.Point var4 = here(var0.getPlayer());
         FLPVExamConfig.Places var5 = FLPVExamConfig.sideOf(var3, var2, true);
         if (var5 != null) {
            switch (var1) {
               case "weapon":
                  var5.weaponSpot = var4;
                  break;
               case "drive":
                  var5.driveStart = var4;
                  break;
               default:
                  var5.airStart = var4;
            }
         } else {
            switch (var1) {
               case "weapon":
                  var3.weaponSpot = var4;
                  break;
               case "drive":
                  var3.driveStart = var4;
                  break;
               default:
                  var3.airStart = var4;
            }
         }

         FLPVExamConfig.save();
         return ok(
            var0,
            "Старт экзамена «"
               + var1
               + "»"
               + whose(var2)
               + ": "
               + Math.round(var4.x)
               + " "
               + Math.round(var4.y)
               + " "
               + Math.round(var4.z)
               + (
                  var1.equals("weapon")
                     ? ". Мишени ставьте в " + Math.round(var3.weaponRadius) + " блоках отсюда (это зона экзамена)."
                     : ". Техника встанет носом туда, куда вы смотрите."
               )
         );
      }
   }

   private static int addPoint(CommandSourceStack var0, String var1, boolean var2, String var3) {
      if (!var0.isPlayer()) {
         return fail(var0, "Только игроком: точка ставится там, где вы стоите.");
      } else {
         FLPVExamConfig.Data var4 = FLPVExamConfig.get();
         List var5 = route(var4, var1, var3);
         if (var5.size() >= 64) {
            return fail(var0, "Не больше 64 точек на маршруте.");
         } else {
            FLPVExamConfig.Point var6 = here(var0.getPlayer());
            if (!var5.isEmpty() && !((FLPVExamConfig.Point)var5.get(0)).dim.equals(var6.dim)) {
               return fail(var0, "Маршрут в другом мире: сначала /fp exam clear " + var1);
            } else {
               var5.add(var6);
               FLPVExamConfig.save();
               int var7 = var5.size();
               String var8 = var1.equals("air")
                  ? (var2 ? "посадка (площадка на земле)" : "кольцо на высоте " + Math.round(var6.y))
                  : (var2 ? "финиш" : "метка");
               return ok(
                  var0,
                  "Маршрут «"
                     + var1
                     + "»"
                     + whose(var3)
                     + ": точка "
                     + var7
                     + " — "
                     + var8
                     + ". Последняя точка маршрута всегда финиш."
                     + (var1.equals("obstacle") && var7 == 1 ? " Первая точка полосы — старт." : "")
               );
            }
         }
      }
   }

   private static int removeSpot(CommandSourceStack var0, String var1, String var2) {
      FLPVExamConfig.Data var3 = FLPVExamConfig.get();
      FLPVExamConfig.Places var4 = FLPVExamConfig.sideOf(var3, var2, false);
      boolean var5;
      if (var2 != null) {
         if (var4 == null) {
            return fail(var0, "У стороны нет своих мест экзамена.");
         }
         var5 = switch (var1) {
            case "weapon" -> var4.weaponSpot != null;
            case "drive" -> var4.driveStart != null;
            default -> var4.airStart != null;
         };
         switch (var1) {
            case "weapon":
               var4.weaponSpot = null;
               break;
            case "drive":
               var4.driveStart = null;
               break;
            default:
               var4.airStart = null;
         }
      } else {
         var5 = switch (var1) {
            case "weapon" -> var3.weaponSpot != null;
            case "drive" -> var3.driveStart != null;
            default -> var3.airStart != null;
         };
         switch (var1) {
            case "weapon":
               var3.weaponSpot = null;
               break;
            case "drive":
               var3.driveStart = null;
               break;
            default:
               var3.airStart = null;
         }
      }

      if (!var5) {
         return fail(var0, "Старта экзамена «" + var1 + "»" + whose(var2) + " нет.");
      } else {
         FLPVExamConfig.save();
         return ok(var0, "Старт экзамена «" + var1 + "»" + whose(var2) + " убран." + (var2 != null ? " Сторона сдаёт на общем месте, если оно есть." : ""));
      }
   }

   private static int removePoint(CommandSourceStack var0, String var1, String var2) {
      if (!var0.isPlayer()) {
         return fail(var0, "Только игроком: убирается точка маршрута ближе всего к вам.");
      } else {
         ServerPlayer var3 = var0.getPlayer();
         FLPVExamConfig.Data var4 = FLPVExamConfig.get();
         List var5 = route(var4, var1, var2);
         String var6 = var3.level().dimension().location().toString();
         int var7 = -1;
         double var8 = 1600.0;

         for (int var10 = 0; var10 < var5.size(); var10++) {
            FLPVExamConfig.Point var11 = (FLPVExamConfig.Point)var5.get(var10);
            if (var11.dim.equals(var6)) {
               double var12 = var11.x - var3.getX();
               double var14 = var11.y - var3.getY();
               double var16 = var11.z - var3.getZ();
               double var18 = var12 * var12 + var14 * var14 + var16 * var16;
               if (var18 < var8) {
                  var8 = var18;
                  var7 = var10;
               }
            }
         }

         if (var7 < 0) {
            return fail(
               var0,
               "Рядом (40 блоков) нет точек маршрута «"
                  + var1
                  + "»"
                  + whose(var2)
                  + ". Метки покажет /fp exam show "
                  + var1
                  + (var2 == null ? "" : " " + var2)
                  + "."
            );
         } else {
            FLPVExamConfig.Point var20 = (FLPVExamConfig.Point)var5.remove(var7);
            FLPVExamConfig.save();
            return ok(
               var0,
               "Маршрут «"
                  + var1
                  + "»"
                  + whose(var2)
                  + ": точка "
                  + (var7 + 1)
                  + " ("
                  + Math.round(var20.x)
                  + " "
                  + Math.round(var20.y)
                  + " "
                  + Math.round(var20.z)
                  + ") убрана, осталось "
                  + var5.size()
                  + "."
            );
         }
      }
   }

   private static int undo(CommandSourceStack var0, String var1, String var2) {
      FLPVExamConfig.Data var3 = FLPVExamConfig.get();
      List var4 = route(var3, var1, var2);
      if (var4.isEmpty()) {
         return fail(var0, "Маршрут «" + var1 + "» пуст.");
      } else {
         var4.remove(var4.size() - 1);
         FLPVExamConfig.save();
         return ok(var0, "Маршрут «" + var1 + "»: последняя точка убрана, осталось " + var4.size() + ".");
      }
   }

   private static int clear(CommandSourceStack var0, String var1, String var2) {
      FLPVExamConfig.Data var3 = FLPVExamConfig.get();
      route(var3, var1, var2).clear();
      FLPVExamConfig.Places var4 = FLPVExamConfig.sideOf(var3, var2, false);
      if (var4 != null && var1.equals("drive")) {
         var4.driveStart = null;
      }

      if (var4 != null && var1.equals("air")) {
         var4.airStart = null;
      }

      FLPVExamConfig.save();
      return ok(var0, "Маршрут «" + var1 + "» очищен.");
   }

   private static int setRadius(CommandSourceStack var0, String var1, double var2) {
      FLPVExamConfig.Data var4 = FLPVExamConfig.get();
      switch (var1) {
         case "weapon":
            var4.weaponRadius = var2;
            break;
         case "drive":
            var4.driveRadius = var2;
            break;
         case "air":
            var4.airRadius = var2;
            break;
         default:
            var4.obstacleRadius = var2;
      }

      FLPVExamConfig.normalize();
      FLPVExamConfig.save();

      double var5 = switch (var1) {
         case "weapon" -> var4.weaponRadius;
         case "drive" -> var4.driveRadius;
         case "air" -> var4.airRadius;
         default -> var4.obstacleRadius;
      };
      return ok(var0, "Радиус зоны экзамена «" + var1 + "»: " + var5 + " бл." + (var5 != var2 ? " (пределы конфига)" : ""));
   }

   private static int setPrice(CommandSourceStack var0, String var1, int var2) {
      FLPVExamConfig.Data var3 = FLPVExamConfig.get();
      switch (var1) {
         case "weapon":
            var3.priceWeapon = var2;
            break;
         case "drive":
            var3.priceDrive = var2;
            break;
         default:
            var3.priceAir = var2;
      }

      FLPVExamConfig.save();
      return ok(var0, "Цена экзамена «" + var1 + "»: " + var2 + " $.");
   }

   private static int show(CommandSourceStack var0, String var1, String var2) {
      if (!var0.isPlayer()) {
         return fail(var0, "Только игроком.");
      } else {
         FLPVExamConfig.Data var3 = FLPVExamConfig.get();
         List<FLPVExamConfig.Point> var4 = FLPVExamConfig.route(var3, var1, var2);
         if (var4.isEmpty()) {
            return fail(var0, "Маршрут «" + var1 + "» пуст: /fp exam point " + var1);
         } else {
            FLPVExams.Kind var5 = FLPVExams.Kind.byWord(var1);
            ServerPlayer var6 = var0.getPlayer();
            FLPVApps.send(
               var6,
               "exam",
               4,
               var5x -> {
                  var5x.writeByte(var5.id);
                  var5x.writeVarInt(var4.size());

                  for (FLPVExamConfig.Point var7 : var4) {
                     var5x.writeDouble(var7.x);
                     var5x.writeDouble(var7.y);
                     var5x.writeDouble(var7.z);
                  }

                  var5x.writeVarInt(0);
                  var5x.writeFloat(
                     (float)(var5 == FLPVExams.Kind.AIR ? var3.airRing : (var5 == FLPVExams.Kind.OBSTACLE ? var3.obstacleMarker : var3.driveMarker))
                  );
                  var5x.writeFloat(
                     (float)(var5 == FLPVExams.Kind.AIR ? var3.landRadius : (var5 == FLPVExams.Kind.OBSTACLE ? var3.obstacleFinal : var3.finalRadius))
                  );
                  var5x.writeBoolean(true);
                  var5x.writeUtf("ЭКЗАМЕН · " + FLPVExamConfig.sideName(FLPVExamConfig.ownPlaces(var3, var1, var2) ? var2 : null), 60);
               }
            );
            return ok(var0, "Маршрут «" + var1 + "» показан вам на минуту (" + var4.size() + " точек).");
         }
      }
   }

   private static String pt(FLPVExamConfig.Point var0) {
      return var0 == null ? "§cне задан§r" : Math.round(var0.x) + " " + Math.round(var0.y) + " " + Math.round(var0.z) + " (" + var0.dim + ")";
   }

   private static int info(CommandSourceStack var0) {
      FLPVExamConfig.Data var1 = FLPVExamConfig.get();
      ArrayList<String> var2 = new ArrayList<>();
      var2.add(
         "§e[Экзамены] "
            + (var1.enabled ? "§aвключены" : "§cвыключены")
            + "§e, пауза после провала "
            + var1.failCooldownSeconds
            + " с, лицензиаров: "
            + all(var0.getServer()).size()
      );
      var2.add(
         "§fОружие: §7"
            + var1.priceWeapon
            + " $, мест "
            + var1.slotsWeapon
            + ", старт "
            + pt(var1.weaponSpot)
            + ", радиус "
            + var1.weaponRadius
            + ", попаданий "
            + var1.hitsPerGun
            + "+"
            + var1.hitsPerGun
      );
      var2.add(
         "§fВождение: §7"
            + var1.priceDrive
            + " $, мест "
            + var1.slotsDrive
            + ", старт "
            + pt(var1.driveStart)
            + ", точек "
            + var1.driveRoute.size()
            + ", коридор "
            + var1.driveRadius
            + ", машины "
            + var1.driveVehicle
      );
      var2.add(
         "§fВВС: §7"
            + var1.priceAir
            + " $, мест "
            + var1.slotsAir
            + ", старт "
            + pt(var1.airStart)
            + ", точек "
            + var1.airRoute.size()
            + " (последняя — посадка), коридор "
            + var1.airRadius
            + ", вертолёты "
            + var1.airVehicle
      );
      var2.add("§fПолоса: §7точек " + var1.obstacleRoute.size() + " (первая — старт, последняя — финиш), коридор " + var1.obstacleRadius);

      for (String var6 : new String[]{"red", "blue"}) {
         FLPVExamConfig.Places var7 = FLPVExamConfig.sideOf(var1, var6, false);
         if (var7 != null) {
            var2.add(
               "§6["
                  + FLPVExamConfig.sideName(var6)
                  + "] §7стрельба "
                  + pt(var7.weaponSpot)
                  + ", вождение "
                  + pt(var7.driveStart)
                  + " / "
                  + var7.driveRoute.size()
                  + " т., ВВС "
                  + pt(var7.airStart)
                  + " / "
                  + var7.airRoute.size()
                  + " т., полоса "
                  + var7.obstacleRoute.size()
                  + " т. (чего нет — общее)"
            );
         }
      }

      for (FLPVExams.Kind var14 : FLPVExams.Kind.values()) {
         String var15 = FLPVExams.ready(var14, FLPVTeam.RED) ? "§aготов" : "§cнет";
         String var8 = FLPVExams.ready(var14, FLPVTeam.BLUE) ? "§aготов" : "§cнет";
         var2.add("§7  " + var14.label + ": РФ " + var15 + "§7, НАТО " + var8 + "§7, идёт " + FLPVExams.running(var14));
      }

      for (String var12 : var2) {
         var0.sendSuccess(() -> Component.literal(var12), false);
      }

      return 1;
   }

   private static int stop(CommandSourceStack var0, ServerPlayer var1, boolean var2) {
      return !FLPVExams.stop(var1, var2)
         ? fail(var0, var1.getGameProfile().getName() + " не сдаёт экзамен.")
         : ok(var0, "Экзамен " + var1.getGameProfile().getName() + " остановлен" + (var2 ? " с возвратом денег." : "."));
   }
}
