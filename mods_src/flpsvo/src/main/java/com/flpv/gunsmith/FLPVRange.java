package com.flpv.gunsmith;

import com.flpv.apps.FLPVApps;
import com.flpv.data.Zone;
import com.flpv.data.ZoneType;
import com.flpv.server.FLPVRecruitPath;
import com.flpv.server.FLPVSelection;
import com.flpv.server.FLPVZones;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerChangedDimensionEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVRange {
   public static final String ID_PREFIX = "range";
   public static final int DOWN = 8;
   public static final int UP = 64;
   public static final int MAX_RADIUS = 100;

   private FLPVRange() {
   }

   public static Zone zoneAt(Entity var0) {
      if (var0 != null && !var0.level().isClientSide) {
         String var1 = var0.level().dimension().location().toString();
         return zoneAt(var1, var0.getX(), var0.getY(), var0.getZ());
      } else {
         return null;
      }
   }

   public static Zone zoneAt(String var0, double var1, double var3, double var5) {
      for (Zone var8 : FLPVZones.all()) {
         if (var8.type == ZoneType.RANGE && var8.contains(var0, var1, var3, var5)) {
            return var8;
         }
      }

      return null;
   }

   public static boolean inRange(Entity var0) {
      return zoneAt(var0) != null;
   }

   public static List<Zone> zones() {
      ArrayList var0 = new ArrayList();

      for (Zone var2 : FLPVZones.all()) {
         if (var2.type == ZoneType.RANGE) {
            var0.add(var2);
         }
      }

      return var0;
   }

   public static void syncTo(ServerPlayer var0) {
      List var1 = zones();
      FLPVApps.send(var0, "gsmith", 5, var1x -> {
         var1x.writeVarInt(Math.min(var1.size(), 32));

         for (int var2 = 0; var2 < var1.size() && var2 < 32; var2++) {
            Zone var3 = (Zone)var1.get(var2);
            var1x.writeUtf(var3.dimension == null ? "" : var3.dimension, 64);
            var1x.writeDouble(var3.minX);
            var1x.writeDouble(var3.minZ);
            var1x.writeDouble(var3.maxX);
            var1x.writeDouble(var3.maxZ);
            var1x.writeInt(var3.floorY == Integer.MIN_VALUE ? (int)var3.minY + 8 : var3.floorY);
            var1x.writeInt((int)var3.maxY);
         }
      });
   }

   public static void syncAll(MinecraftServer var0) {
      if (var0 != null) {
         for (ServerPlayer var2 : var0.getPlayerList().getPlayers()) {
            syncTo(var2);
         }
      }
   }

   @SubscribeEvent
   public static void onLogin(PlayerLoggedInEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         syncTo(var1);
      }
   }

   @SubscribeEvent
   public static void onDimension(PlayerChangedDimensionEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         syncTo(var1);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void onCommands(RegisterCommandsEvent var0) {
      var0.getDispatcher()
         .register(
            (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("fp").requires(var0x -> var0x.hasPermission(2)))
               .then(
                  ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                          "range"
                                       )
                                       .then(
                                          Commands.literal("create")
                                             .then(
                                                Commands.argument("radius", IntegerArgumentType.integer(2, 100))
                                                   .executes(
                                                      var0x -> createAround(
                                                         (CommandSourceStack)var0x.getSource(), IntegerArgumentType.getInteger(var0x, "radius")
                                                      )
                                                   )
                                             )
                                       ))
                                    .then(FLPVSelection.pos1("/fp range pos2")))
                                 .then(FLPVSelection.pos2("/fp range", "id", List.of(), false, (var0x, var1, var2, var3) -> createBox(var0x, var1, var2))))
                              .then(
                                 Commands.literal("corners")
                                    .then(
                                       Commands.argument("from", BlockPosArgument.blockPos())
                                          .then(
                                             Commands.argument("to", BlockPosArgument.blockPos())
                                                .executes(
                                                   var0x -> createBox(
                                                      (CommandSourceStack)var0x.getSource(),
                                                      BlockPosArgument.getBlockPos(var0x, "from"),
                                                      BlockPosArgument.getBlockPos(var0x, "to")
                                                   )
                                                )
                                          )
                                    )
                              ))
                           .then(
                              Commands.literal("remove")
                                 .then(
                                    Commands.argument("id", StringArgumentType.word())
                                       .suggests((var0x, var1) -> SharedSuggestionProvider.suggest(idsPlus("here"), var1))
                                       .executes(var0x -> remove((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "id")))
                                 )
                           ))
                        .then(Commands.literal("list").executes(var0x -> list((CommandSourceStack)var0x.getSource()))))
                     .then(
                        ((LiteralArgumentBuilder)Commands.literal("info").executes(var0x -> info((CommandSourceStack)var0x.getSource(), "here")))
                           .then(
                              Commands.argument("id", StringArgumentType.word())
                                 .suggests((var0x, var1) -> SharedSuggestionProvider.suggest(idsPlus("here"), var1))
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
      var0.sendFailure(Component.literal("§c[Тир] " + var1));
      return 0;
   }

   private static String nextId() {
      for (int var0 = 1; var0 < 1000; var0++) {
         if (!FLPVZones.exists("range" + var0)) {
            return "range" + var0;
         }
      }

      return "range" + System.currentTimeMillis();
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

   private static int createAround(CommandSourceStack var0, int var1) {
      if (!var0.isPlayer()) {
         return fail(var0, "Только игроком: зона ставится вокруг вас. С консоли: /fp range corners <x y z> <x y z>");
      } else {
         BlockPos var2 = var0.getPlayer().blockPosition();
         return createBox(var0, var2.offset(-var1, 0, -var1), var2.offset(var1, 0, var1));
      }
   }

   private static int createBox(CommandSourceStack var0, BlockPos var1, BlockPos var2) {
      int var3 = Math.abs(var1.getX() - var2.getX()) + 1;
      int var4 = Math.abs(var1.getZ() - var2.getZ()) + 1;
      if (var3 > 201 || var4 > 201) {
         return fail(var0, "Слишком большой тир: не больше 201 блоков в сторону.");
      } else if (var3 >= 3 && var4 >= 3) {
         int var5 = Math.min(var1.getY(), var2.getY());
         Zone var6 = FLPVZones.create(
            nextId(),
            ZoneType.RANGE,
            var0.getLevel().dimension().location().toString(),
            Math.min(var1.getX(), var2.getX()),
            var5 - 8,
            Math.min(var1.getZ(), var2.getZ()),
            Math.max(var1.getX(), var2.getX()) + 1,
            Math.max(var1.getY(), var2.getY()) + 64,
            Math.max(var1.getZ(), var2.getZ()) + 1,
            "Тир"
         );
         var6.floorY = var5;
         FLPVZones.save();
         syncAll(var0.getServer());
         FLPVRecruitPath.rangeZonesChanged(var0.getServer());
         var0.sendSuccess(
            () -> Component.literal(
               "§a[Тир] Зона §f"
                  + var6.id
                  + " §aсоздана: "
                  + boxText(var6)
                  + ". Внутри оружейник выдаёт тестовое оружие (стрельба по мишеням tacz:target, урона нет), снаружи оно пропадает. Убрать: /fp range remove "
                  + var6.id
            ),
            true
         );
         return 1;
      } else {
         return fail(var0, "Слишком маленький тир: хотя бы 3 на 3 блока.");
      }
   }

   private static Zone find(CommandSourceStack var0, String var1) {
      if ("here".equalsIgnoreCase(var1)) {
         Entity var3 = var0.getEntity();
         return var3 == null ? null : zoneAt(var3);
      } else {
         Zone var2 = FLPVZones.get(var1);
         return var2 != null && var2.type == ZoneType.RANGE ? var2 : null;
      }
   }

   private static int remove(CommandSourceStack var0, String var1) {
      Zone var2 = find(var0, var1.toLowerCase(Locale.ROOT));
      if (var2 == null) {
         return fail(var0, "Нет такого тира: " + var1 + " (список: /fp range list; here — тот, где вы стоите)");
      } else {
         String var3 = var2.id;
         FLPVZones.delete(var3);
         syncAll(var0.getServer());
         FLPVRecruitPath.rangeZonesChanged(var0.getServer());
         var0.sendSuccess(() -> Component.literal("§a[Тир] Зона §f" + var3 + " §aубрана. Тестовое оружие у игроков пропадёт в течение секунды."), true);
         return 1;
      }
   }

   private static int list(CommandSourceStack var0) {
      List<Zone> var1 = zones();
      if (var1.isEmpty()) {
         return fail(var0, "Тиров нет: /fp range create <радиус>");
      } else {
         for (Zone var3 : var1) {
            var0.sendSuccess(() -> Component.literal("§e" + var3.id + " §7" + var3.dimension + " " + boxText(var3)), false);
         }

         return var1.size();
      }
   }

   private static int info(CommandSourceStack var0, String var1) {
      Zone var2 = find(var0, var1.toLowerCase(Locale.ROOT));
      if (var2 == null) {
         return fail(var0, "here — вы не стоите в тире; или нет такого: " + var1 + " (список: /fp range list)");
      } else {
         int var3 = 0;

         for (ServerPlayer var5 : var0.getServer().getPlayerList().getPlayers()) {
            if (var2.contains(var5.level().dimension().location().toString(), var5.getX(), var5.getY(), var5.getZ())) {
               var3++;
            }
         }

         int var6 = var3;
         int var7 = FLPVRangeGun.holdersCount();
         var0.sendSuccess(() -> Component.literal("§e[Тир] §f" + var2.id + " §7(" + var2.dimension + ")"), false);
         var0.sendSuccess(() -> Component.literal("§7Размер: " + boxText(var2) + ", пол y = " + var2.floorY), false);
         var0.sendSuccess(
            () -> Component.literal(
               "§7Игроков внутри: " + var6 + ", игроков с тестовым оружием на сервере: " + var7 + ", оружейников: " + FLPVGunsmith.count(var0.getServer())
            ),
            false
         );
         return 1;
      }
   }
}
