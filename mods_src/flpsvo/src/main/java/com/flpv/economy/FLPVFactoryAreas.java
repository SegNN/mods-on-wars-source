package com.flpv.economy;

import com.flpv.data.FLPVTeam;
import com.flpv.data.Zone;
import com.flpv.data.ZoneType;
import com.flpv.industry.FLPVIndustry;
import com.flpv.server.FLPVSelection;
import com.flpv.server.FLPVZones;
import com.mojang.brigadier.Command;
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
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

public final class FLPVFactoryAreas {
   public static final FLPVFactoryAreas.Kind INDUSTRY = new FLPVFactoryAreas.Kind(
      ZoneType.INDUSTRY, "prom_", "Промзона", "промзоны", "promzone", "Промзона", 40
   );
   public static final FLPVFactoryAreas.Kind FACTORY = new FLPVFactoryAreas.Kind(
      ZoneType.FACTORY, "factory_", "Зона завода", "завода", "factoryzone", "Завод", 12
   );
   public static final FLPVFactoryAreas.Kind OIL = new FLPVFactoryAreas.Kind(ZoneType.OIL, "oil_", "Зона нефтекачки", "нефтекачки", "oilzone", "Нефтекачка", 40);
   public static final FLPVFactoryAreas.Kind MINE = new FLPVFactoryAreas.Kind(ZoneType.MINE, "mine_", "Зона шахты", "шахты", "minezone", "Шахта", 24);
   public static final FLPVFactoryAreas.Kind LUMBER = new FLPVFactoryAreas.Kind(
      ZoneType.LUMBER, "lumber_", "Зона лесопилки", "лесопилки", "lumberzone", "Лесопилка", 24
   );
   public static final List<FLPVFactoryAreas.Kind> KINDS = List.of(FACTORY, OIL, MINE, LUMBER);
   public static final String ID_PREFIX = FACTORY.prefix();
   public static final int MAX_RADIUS = 100;
   private static final int DOWN = 4;
   private static final int MAX_EDGE = 400;
   private static final int MAX_HEIGHT = 160;

   private FLPVFactoryAreas() {
   }

   public static FLPVFactoryAreas.Kind kindOf(ZoneType var0) {
      for (FLPVFactoryAreas.Kind var2 : KINDS) {
         if (var2.type() == var0) {
            return var2;
         }
      }

      return null;
   }

   public static boolean isSubZone(ZoneType var0) {
      return var0 == ZoneType.FACTORY || var0 == ZoneType.OIL || var0 == ZoneType.MINE || var0 == ZoneType.LUMBER;
   }

   public static boolean isIndustrial(ZoneType var0) {
      return isSubZone(var0);
   }

   public static List<Zone> all() {
      return all(FACTORY);
   }

   public static List<Zone> all(FLPVFactoryAreas.Kind var0) {
      ArrayList<Zone> var1 = new ArrayList<>();

      for (Zone var3 : FLPVZones.all()) {
         if (var3.type == var0.type()) {
            var1.add(var3);
         }
      }

      var1.sort(Comparator.comparing(var0x -> var0x.id));
      return var1;
   }

   public static String nextId() {
      return nextId(FACTORY);
   }

   public static String nextId(FLPVFactoryAreas.Kind var0) {
      int var1 = 1;

      while (FLPVZones.exists(var0.prefix() + var1)) {
         var1++;
      }

      return var0.prefix() + var1;
   }

   public static String sideOf(String var0) {
      if (var0 != null && !var0.isBlank() && !var0.equalsIgnoreCase("any") && !var0.equalsIgnoreCase("none")) {
         FLPVTeam var1 = FLPVTeam.parse(var0);
         return var1.isPlayable() ? var1.configName() : null;
      } else {
         return "";
      }
   }

   public static Zone overlapping(String var0, double var1, double var3, double var5, double var7, double var9, double var11) {
      return overlapping(FACTORY, var0, var1, var3, var5, var7, var9, var11);
   }

   public static Zone overlapping(FLPVFactoryAreas.Kind var0, String var1, double var2, double var4, double var6, double var8, double var10, double var12) {
      for (Zone var15 : FLPVZones.all()) {
         boolean var16 = var0.type() == ZoneType.INDUSTRY ? var15.type == ZoneType.INDUSTRY : isSubZone(var15.type);
         if (var16
            && (var15.dimension == null || var15.dimension.equals(var1))
            && var2 < var15.maxX
            && var8 > var15.minX
            && var4 < var15.maxY
            && var10 > var15.minY
            && var6 < var15.maxZ
            && var12 > var15.minZ) {
            return var15;
         }
      }

      return null;
   }

   public static Zone create(ServerLevel var0, BlockPos var1, BlockPos var2, String var3) {
      return create(var0, FACTORY, var1, var2, var3, null);
   }

   public static Zone create(ServerLevel var0, FLPVFactoryAreas.Kind var1, BlockPos var2, BlockPos var3, String var4, Vec3 var5) {
      String var6 = nextId(var1);
      Zone var7 = FLPVZones.create(
         var6,
         var1.type(),
         var0.dimension().location().toString(),
         Math.min(var2.getX(), var3.getX()),
         Math.min(var2.getY(), var3.getY()),
         Math.min(var2.getZ(), var3.getZ()),
         Math.max(var2.getX(), var3.getX()) + 1.0,
         Math.max(var2.getY(), var3.getY()) + 1.0,
         Math.max(var2.getZ(), var3.getZ()) + 1.0,
         var1.tag().toUpperCase(Locale.ROOT) + " " + var6.substring(var1.prefix().length())
      );
      var7.side = var4 == null ? "" : var4;
      FLPVZones.save();
      if (var1.type() == ZoneType.FACTORY) {
         FLPVFactoryPlant.zonesChanged();
      }

      FLPVIndustry.zoneCreated(var0, var7, var5);
      return var7;
   }

   public static BlockPos[] around(BlockPos var0, int var1) {
      return around(FACTORY, var0, var1);
   }

   public static BlockPos[] around(FLPVFactoryAreas.Kind var0, BlockPos var1, int var2) {
      return new BlockPos[]{var1.offset(-var2, -4, -var2), var1.offset(var2, var0.up() - 1, var2)};
   }

   public static String check(ServerLevel var0, BlockPos var1, BlockPos var2) {
      return check(var0, FACTORY, var1, var2);
   }

   public static String check(ServerLevel var0, FLPVFactoryAreas.Kind var1, BlockPos var2, BlockPos var3) {
      int var4 = Math.abs(var2.getX() - var3.getX()) + 1;
      int var5 = Math.abs(var2.getY() - var3.getY()) + 1;
      int var6 = Math.abs(var2.getZ() - var3.getZ()) + 1;
      if (var4 > 400 || var6 > 400) {
         return "зона слишком большая: сторона не больше 400 блоков (у вас " + var4 + "x" + var6 + ")";
      } else if (var5 > 160) {
         return "зона слишком высокая: не больше 160 блоков (у вас " + var5 + ")";
      } else {
         Zone var7 = overlapping(
            var1,
            var0.dimension().location().toString(),
            Math.min(var2.getX(), var3.getX()),
            Math.min(var2.getY(), var3.getY()),
            Math.min(var2.getZ(), var3.getZ()),
            Math.max(var2.getX(), var3.getX()) + 1.0,
            Math.max(var2.getY(), var3.getY()) + 1.0,
            Math.max(var2.getZ(), var3.getZ()) + 1.0
         );
         if (var7 != null) {
            FLPVFactoryAreas.Kind var8 = kindOf(var7.type);
            String var9 = var8 == null ? "factoryzone" : var8.root();
            return "это место уже занято зоной "
               + var7.id
               + " (зоны не могут пересекаться; завод, нефтекачка и шахта стоят внутри промзоны, но не друг в друге): уберите её (/"
               + var9
               + " remove "
               + var7.id
               + ") или сдвиньте новую";
         } else {
            return null;
         }
      }
   }

   public static boolean remove(String var0) {
      Zone var1 = FLPVZones.get(var0);
      return var1 != null && var1.type == ZoneType.FACTORY ? FLPVZones.delete(var1.id) : false;
   }

   public static LiteralArgumentBuilder<CommandSourceStack> node(String var0) {
      return node(var0, FACTORY);
   }

   public static LiteralArgumentBuilder<CommandSourceStack> node(String var0, FLPVFactoryAreas.Kind var1) {
      return (LiteralArgumentBuilder<CommandSourceStack>)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                    var0
                                 )
                                 .then(
                                    Commands.literal("create")
                                       .then(
                                          ((RequiredArgumentBuilder)Commands.argument("radius", IntegerArgumentType.integer(2, 100))
                                                .executes(
                                                   var1x -> createAround(
                                                      (CommandSourceStack)var1x.getSource(), var1, IntegerArgumentType.getInteger(var1x, "radius"), ""
                                                   )
                                                ))
                                             .then(
                                                sideArg(
                                                   var1,
                                                   var1x -> createAround(
                                                      (CommandSourceStack)var1x.getSource(),
                                                      var1,
                                                      IntegerArgumentType.getInteger(var1x, "radius"),
                                                      StringArgumentType.getString(var1x, "side")
                                                   )
                                                )
                                             )
                                       )
                                 ))
                              .then(FLPVSelection.pos1("/" + var1.root() + " pos2" + (var1.type() == ZoneType.INDUSTRY ? " red|blue" : " [red|blue]"))))
                           .then(
                              FLPVSelection.pos2(
                                 "/" + var1.root(),
                                 "side",
                                 var1.type() == ZoneType.INDUSTRY ? List.of("red", "blue") : List.of("red", "blue", "any"),
                                 var1.type() == ZoneType.INDUSTRY,
                                 (var1x, var2, var3, var4) -> createCorners(var1x, var1, var2, var3, var4 == null ? "" : var4)
                              )
                           ))
                        .then(
                           Commands.literal("remove")
                              .then(
                                 idArg(var1).executes(var1x -> remove((CommandSourceStack)var1x.getSource(), var1, StringArgumentType.getString(var1x, "id")))
                              )
                        ))
                     .then(Commands.literal("list").executes(var1x -> list((CommandSourceStack)var1x.getSource(), var1))))
                  .then(
                     ((LiteralArgumentBuilder)Commands.literal("info").executes(var1x -> info((CommandSourceStack)var1x.getSource(), var1, "here")))
                        .then(idArg(var1).executes(var1x -> info((CommandSourceStack)var1x.getSource(), var1, StringArgumentType.getString(var1x, "id"))))
                  ))
               .then(
                  Commands.literal("rescan")
                     .then(idArg(var1).executes(var1x -> rescan((CommandSourceStack)var1x.getSource(), var1, StringArgumentType.getString(var1x, "id"))))
               ))
            .then(
               Commands.literal("repair")
                  .then(idArg(var1).executes(var1x -> repair((CommandSourceStack)var1x.getSource(), var1, StringArgumentType.getString(var1x, "id"))))
            ))
         .then(
            Commands.literal("point")
               .then(idArg(var1).executes(var1x -> point((CommandSourceStack)var1x.getSource(), var1, StringArgumentType.getString(var1x, "id"))))
         );
   }

   private static RequiredArgumentBuilder<CommandSourceStack, String> sideArg(FLPVFactoryAreas.Kind var0, Command<CommandSourceStack> var1) {
      List var2 = var0.type() == ZoneType.INDUSTRY ? List.of("red", "blue") : List.of("red", "blue", "any");
      return (RequiredArgumentBuilder<CommandSourceStack, String>)Commands.argument("side", StringArgumentType.word())
         .suggests((var1x, var2x) -> SharedSuggestionProvider.suggest(var2, var2x))
         .executes(var1);
   }

   private static RequiredArgumentBuilder<CommandSourceStack, String> idArg(FLPVFactoryAreas.Kind var0) {
      return Commands.argument("id", StringArgumentType.word()).suggests((var1, var2) -> SharedSuggestionProvider.suggest(idsPlus(var0, "here"), var2));
   }

   private static List<String> idsPlus(FLPVFactoryAreas.Kind var0, String var1) {
      ArrayList var2 = new ArrayList();

      for (Zone var4 : all(var0)) {
         var2.add(var4.id);
      }

      var2.add(var1);
      return var2;
   }

   private static int fail(CommandSourceStack var0, FLPVFactoryAreas.Kind var1, String var2) {
      var0.sendFailure(Component.literal("§c[" + var1.tag() + "] " + var2));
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
      FLPVTeam var1 = FLPVIndustry.sideOf(var0);
      return var1.isPlayable() ? var1.label() : "не задана";
   }

   private static int createAround(CommandSourceStack var0, FLPVFactoryAreas.Kind var1, int var2, String var3) {
      ServerPlayer var4;
      try {
         var4 = var0.getPlayerOrException();
      } catch (Exception var6) {
         return fail(var0, var1, "только из игры (из консоли: pos1 <x y z>, pos2 <x y z>).");
      }

      BlockPos[] var5 = around(var1, var4.blockPosition(), var2);
      return make(var0, var1, var4.serverLevel(), var5[0], var5[1], var3, var4.position());
   }

   private static int createCorners(CommandSourceStack var0, FLPVFactoryAreas.Kind var1, BlockPos var2, BlockPos var3, String var4) {
      return make(var0, var1, var0.getLevel(), var2, var3, var4, var0.isPlayer() ? var0.getPosition() : null);
   }

   private static int make(CommandSourceStack var0, FLPVFactoryAreas.Kind var1, ServerLevel var2, BlockPos var3, BlockPos var4, String var5, Vec3 var6) {
      String var7 = sideOf(var5);
      if (var7 == null) {
         return fail(var0, var1, "сторона — red или blue" + (var1.type() == ZoneType.INDUSTRY ? "" : " (или any)") + ", а не «" + var5 + "»");
      } else if (var1.type() == ZoneType.INDUSTRY && var7.isEmpty()) {
         return fail(var0, var1, "у промзоны должна быть сторона: /" + var1.root() + " create <радиус> <red|blue>");
      } else {
         if (var7.isEmpty() && isSubZone(var1.type())) {
            Zone var8 = FLPVIndustry.industryAt(
               var2.dimension().location().toString(),
               (var3.getX() + var4.getX()) / 2.0 + 0.5,
               (var3.getY() + var4.getY()) / 2.0,
               (var3.getZ() + var4.getZ()) / 2.0
            );
            if (var8 != null) {
               var7 = var8.side == null ? "" : var8.side;
            }
         }

         String var11 = check(var2, var1, var3, var4);
         if (var11 != null) {
            return fail(var0, var1, var11 + ".");
         } else {
            Zone var9 = create(var2, var1, var3, var4, var7, var6);
            String var10 = sideText(var9);
            var0.sendSuccess(
               () -> Component.literal(
                  "§a["
                     + var1.tag()
                     + "] "
                     + var1.title()
                     + " §f"
                     + var9.id
                     + " §aсоздана: "
                     + boxText(var9)
                     + ", сторона: "
                     + var10
                     + ". Блоки внутри сейчас снимаются как «целое состояние» (прочность 100 %): взрывы и пропавшие блоки снижают прочность (1 % блоков = 5 %), ремонт за доллары у NPC"
                     + (var1.type() == ZoneType.MINE ? " шахтёра" : " заводчанина")
                     + ". Посмотреть: §e/"
                     + var1.root()
                     + " info "
                     + var9.id
               ),
               true
            );
            if (FLPVIndustry.sideOf(var9) == FLPVTeam.NONE) {
               var0.sendSuccess(
                  () -> Component.literal("§e[" + var1.tag() + "] У зоны нет стороны: её никто не сможет чинить. Пересоздайте её с red|blue."), false
               );
            }

            return 1;
         }
      }
   }

   private static Zone zoneByWord(CommandSourceStack var0, FLPVFactoryAreas.Kind var1, String var2) {
      if ("here".equalsIgnoreCase(var2)) {
         if (!var0.isPlayer()) {
            return null;
         } else {
            ServerPlayer var7 = var0.getPlayer();
            String var4 = var7.level().dimension().location().toString();

            for (Zone var6 : all(var1)) {
               if (var6.contains(var4, var7.getX(), var7.getY(), var7.getZ())) {
                  return var6;
               }
            }

            return null;
         }
      } else {
         Zone var3 = FLPVZones.get(var2);
         return var3 != null && var3.type == var1.type() ? var3 : null;
      }
   }

   private static int noZone(CommandSourceStack var0, FLPVFactoryAreas.Kind var1, String var2) {
      return fail(
         var0,
         var1,
         "here".equalsIgnoreCase(var2)
            ? "Вы не стоите ни в одной зоне " + var1.of() + " (список: /" + var1.root() + " list)."
            : "Нет зоны " + var1.of() + " «" + var2 + "» (список: /" + var1.root() + " list; это не зона другого вида)."
      );
   }

   private static int remove(CommandSourceStack var0, FLPVFactoryAreas.Kind var1, String var2) {
      Zone var3 = zoneByWord(var0, var1, var2);
      if (var3 == null) {
         return noZone(var0, var1, var2);
      } else {
         String var4 = var3.id;
         FLPVZones.delete(var4);
         var0.sendSuccess(
            () -> Component.literal(
               "§a["
                  + var1.tag()
                  + "] Зона §f"
                  + var4
                  + " §aубрана (блоки в мире остались как есть"
                  + (var1.type() == ZoneType.FACTORY ? "; станки остались на местах: /machine remove" : "")
                  + ")."
            ),
            true
         );
         return 1;
      }
   }

   private static int list(CommandSourceStack var0, FLPVFactoryAreas.Kind var1) {
      List<Zone> var2 = all(var1);
      var0.sendSuccess(
         () -> Component.literal(
            "§e["
               + var1.tag()
               + "] Зон "
               + var1.of()
               + ": "
               + var2.size()
               + (var2.isEmpty() ? ". Создать: /" + var1.root() + " create <радиус>" + (var1.type() == ZoneType.INDUSTRY ? " <red|blue>" : " [red|blue]") : "")
         ),
         false
      );

      for (Zone var4 : var2) {
         var0.sendSuccess(
            () -> Component.literal(
               "§7- §f"
                  + var4.id
                  + " §7"
                  + var4.dimension
                  + " "
                  + boxText(var4)
                  + ", сторона: "
                  + sideText(var4)
                  + ", "
                  + FLPVIndustry.statusLine(var4)
                  + (var1.type() == ZoneType.FACTORY ? ", станков " + FLPVFactoryPlant.machinesIn(var4) : "")
            ),
            false
         );
      }

      return var2.size();
   }

   private static int info(CommandSourceStack var0, FLPVFactoryAreas.Kind var1, String var2) {
      Zone var3 = zoneByWord(var0, var1, var2);
      if (var3 == null) {
         return noZone(var0, var1, var2);
      } else {
         var0.sendSuccess(() -> Component.literal("§e[" + var1.tag() + "] Зона §f" + var3.id + " §7«" + var3.name + "» §7(" + var3.dimension + ")"), false);
         var0.sendSuccess(() -> Component.literal("§7Размер: " + boxText(var3) + ", сторона: " + sideText(var3)), false);
         var0.sendSuccess(
            () -> Component.literal(
               "§7" + FLPVIndustry.statusLine(var3) + (var1.type() == ZoneType.FACTORY ? ", станков внутри: " + FLPVFactoryPlant.machinesIn(var3) : "")
            ),
            false
         );
         return 1;
      }
   }

   private static int rescan(CommandSourceStack var0, FLPVFactoryAreas.Kind var1, String var2) {
      Zone var3 = zoneByWord(var0, var1, var2);
      if (var3 == null) {
         return noZone(var0, var1, var2);
      } else {
         FLPVIndustry.recapture(var0.getServer(), var3);
         var0.sendSuccess(
            () -> Component.literal(
               "§a[" + var1.tag() + "] Зона §f" + var3.id + " §aснимается заново: то, что стоит сейчас, — целое состояние, прочность 100 %."
            ),
            true
         );
         return 1;
      }
   }

   private static int repair(CommandSourceStack var0, FLPVFactoryAreas.Kind var1, String var2) {
      Zone var3 = zoneByWord(var0, var1, var2);
      if (var3 == null) {
         return noZone(var0, var1, var2);
      } else {
         int var4 = FLPVIndustry.adminRepair(var3);
         var0.sendSuccess(
            () -> Component.literal("§a[" + var1.tag() + "] Зона §f" + var3.id + " §aотремонтирована: прочность 100 %, возвращается блоков: " + var4 + "."),
            true
         );
         return 1;
      }
   }

   private static int point(CommandSourceStack var0, FLPVFactoryAreas.Kind var1, String var2) {
      Zone var3 = zoneByWord(var0, var1, var2);
      if (var3 == null) {
         return noZone(var0, var1, var2);
      } else if (!var0.isPlayer()) {
         return fail(var0, var1, "встаньте в зоне нефтекачки и вызовите команду в игре.");
      } else {
         Vec3 var4 = var0.getPosition();
         FLPVIndustry.setPoint(var3, var4);
         var0.sendSuccess(
            () -> Component.literal(
               "§a["
                  + var1.tag()
                  + "] Точка выдачи ящиков зоны §f"
                  + var3.id
                  + " §a— ["
                  + (int)Math.floor(var4.x)
                  + " "
                  + (int)Math.floor(var4.y)
                  + " "
                  + (int)Math.floor(var4.z)
                  + "]."
            ),
            true
         );
         return 1;
      }
   }

   public record Kind(ZoneType type, String prefix, String title, String of, String root, String tag, int up) {
   }
}
