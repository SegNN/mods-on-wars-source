package com.flpv.economy;

import com.flpv.apps.FLPVApps;
import com.flpv.data.FLPVTeam;
import com.flpv.data.Zone;
import com.flpv.data.ZoneType;
import com.flpv.hangar.FLPVVehicleClass;
import com.flpv.org.FLPVOrgs;
import com.flpv.server.FLPVTeams;
import com.flpv.server.FLPVZones;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVDeliveryZones {
   private static final int OP_BOXES = 2;
   private static final int MAX_SPOTS = 64;
   private static final Map<UUID, String> SENT = new ConcurrentHashMap<>();
   private static volatile int version;

   private FLPVDeliveryZones() {
   }

   public static String idOf(FLPVDeliveryZones.Kind var0, FLPVTeam var1) {
      return "deliv_" + var0.word + "_" + var1.configName();
   }

   public static Zone get(FLPVDeliveryZones.Kind var0, FLPVTeam var1) {
      if (var0 != null && var1 != null && var1.isPlayable()) {
         Zone var2 = FLPVZones.get(idOf(var0, var1));
         return var2 != null && var2.type == var0.type ? var2 : null;
      } else {
         return null;
      }
   }

   public static Zone forOrder(FLPVDeliveryZones.Kind var0, FLPVTeam var1) {
      Zone var2 = get(var0, var1);
      if (var2 == null && var0 == FLPVDeliveryZones.Kind.AIR) {
         var2 = get(FLPVDeliveryZones.Kind.VEHICLES, var1);
      }

      return var2;
   }

   public static FLPVDeliveryZones.Kind kindOfVehicle(String var0, String var1) {
      return FLPVVehicleClass.of(var0, var1) == FLPVVehicleClass.Kind.AIR ? FLPVDeliveryZones.Kind.AIR : FLPVDeliveryZones.Kind.VEHICLES;
   }

   public static Zone set(ServerLevel var0, FLPVDeliveryZones.Kind var1, FLPVTeam var2, BlockPos var3, BlockPos var4, Integer var5) {
      Zone var6 = FLPVZones.create(
         idOf(var1, var2),
         var1.type,
         var0.dimension().location().toString(),
         Math.min(var3.getX(), var4.getX()),
         Math.min(var3.getY(), var4.getY()),
         Math.min(var3.getZ(), var4.getZ()),
         Math.max(var3.getX(), var4.getX()) + 1,
         Math.max(var3.getY(), var4.getY()) + 1,
         Math.max(var3.getZ(), var4.getZ()) + 1,
         "Зона " + var1.title + ": " + var2.label()
      );
      var6.side = var2.configName();
      var6.facing = var5;
      var6.floorY = (int)Math.floor(var6.minY);
      FLPVZones.save();
      version++;
      return var6;
   }

   public static boolean remove(FLPVDeliveryZones.Kind var0, FLPVTeam var1) {
      boolean var2 = get(var0, var1) != null && FLPVZones.delete(idOf(var0, var1));
      if (var2) {
         version++;
      }

      return var2;
   }

   public static void zonesChanged() {
      version++;
   }

   public static String pmcIdOf(FLPVDeliveryZones.Kind var0, String var1) {
      return "deliv_" + var0.word + "_pmc_" + var1;
   }

   public static Zone getPmc(FLPVDeliveryZones.Kind var0, String var1) {
      if (var0 != null && var1 != null) {
         Zone var2 = FLPVZones.get(pmcIdOf(var0, var1));
         return var2 != null && var2.type == var0.type ? var2 : null;
      } else {
         return null;
      }
   }

   public static Zone setPmc(ServerLevel var0, FLPVDeliveryZones.Kind var1, String var2, String var3, BlockPos var4, BlockPos var5, Integer var6) {
      Zone var7 = FLPVZones.create(
         pmcIdOf(var1, var2),
         var1.type,
         var0.dimension().location().toString(),
         Math.min(var4.getX(), var5.getX()),
         Math.min(var4.getY(), var5.getY()),
         Math.min(var4.getZ(), var5.getZ()),
         Math.max(var4.getX(), var5.getX()) + 1,
         Math.max(var4.getY(), var5.getY()) + 1,
         Math.max(var4.getZ(), var5.getZ()) + 1,
         "Зона " + var1.title + ": " + var3
      );
      var7.side = "pmc:" + var2;
      var7.facing = var6;
      var7.floorY = (int)Math.floor(var7.minY);
      FLPVZones.save();
      version++;
      return var7;
   }

   public static Zone forOrder(FLPVDeliveryZones.Kind var0, FLPVTeam var1, UUID var2) {
      FLPVOrgs.Org var3 = var2 == null ? null : FLPVOrgs.of(var2);
      if (var3 != null && var3.isPmc()) {
         Zone var4 = getPmc(var0 == FLPVDeliveryZones.Kind.AIR ? FLPVDeliveryZones.Kind.VEHICLES : var0, var3.id);
         if (var4 != null) {
            return var4;
         }
      }

      return forOrder(var0, var1);
   }

   public static List<Zone> all() {
      ArrayList<Zone> var0 = new ArrayList<>();

      for (Zone var2 : FLPVZones.all()) {
         if (var2.type == ZoneType.DELIVERY_CRATES || var2.type == ZoneType.DELIVERY_VEHICLE || var2.type == ZoneType.DELIVERY_AIR) {
            var0.add(var2);
         }
      }

      var0.sort(Comparator.comparing(var0x -> var0x.id));
      return var0;
   }

   public static FLPVDeliveryZones.Kind kindOf(Zone var0) {
      for (FLPVDeliveryZones.Kind var4 : FLPVDeliveryZones.Kind.values()) {
         if (var4.type == var0.type) {
            return var4;
         }
      }

      return null;
   }

   static double groundTop(ServerLevel var0, int var1, int var2, int var3, int var4) {
      int var5 = Math.min(var4, var0.getMaxBuildHeight() - 1);
      int var6 = Math.max(var3 - 3, var0.getMinBuildHeight());

      for (int var7 = var5; var7 >= var6; var7--) {
         BlockPos var8 = new BlockPos(var1, var7, var2);
         BlockState var9 = var0.getBlockState(var8);
         if (!var9.isAir()
            && !var9.liquid()
            && !var9.getCollisionShape(var0, var8).isEmpty()
            && var0.getBlockState(var8.above()).getCollisionShape(var0, var8.above()).isEmpty()
            && var0.getBlockState(var8.above(2)).getCollisionShape(var0, var8.above(2)).isEmpty()) {
            return var7 + 1.0;
         }
      }

      return Double.NaN;
   }

   public static List<double[]> grid(Zone var0, FLPVDeliveryZones.Kind var1) {
      double var2 = var1 == FLPVDeliveryZones.Kind.CRATES ? 0.5 : 1.5;
      double var4 = (var0.minX + var0.maxX) / 2.0;
      double var6 = (var0.minZ + var0.maxZ) / 2.0;
      double var8 = var0.minX + var2;
      double var10 = var0.maxX - var2;
      double var12 = var0.minZ + var2;
      double var14 = var0.maxZ - var2;
      ArrayList<double[]> var16 = new ArrayList<>();
      var16.add(new double[]{Math.floor(var4) + 0.5, Math.floor(var6) + 0.5});
      int var17 = (int)Math.ceil((var0.maxX - var0.minX) / var1.step);
      int var18 = (int)Math.ceil((var0.maxZ - var0.minZ) / var1.step);

      for (int var19 = -var17; var19 <= var17; var19++) {
         for (int var20 = -var18; var20 <= var18; var20++) {
            if (var19 != 0 || var20 != 0) {
               double var21 = Math.floor(var4 + var19 * var1.step) + 0.5;
               double var23 = Math.floor(var6 + var20 * var1.step) + 0.5;
               if (!(var21 < var8) && !(var21 > var10) && !(var23 < var12) && !(var23 > var14)) {
                  var16.add(new double[]{var21, var23});
               }
            }
         }
      }

      var16.sort(Comparator.comparingDouble(var4x -> (var4x[0] - var4) * (var4x[0] - var4) + (var4x[1] - var6) * (var4x[1] - var6)));
      return var16.size() > 64 ? new ArrayList<>(var16.subList(0, 64)) : var16;
   }

   public static List<double[]> spots(ServerLevel var0, Zone var1, FLPVDeliveryZones.Kind var2) {
      ArrayList<double[]> var3 = new ArrayList<>();

      for (double[] var5 : grid(var1, var2)) {
         BlockPos var6 = BlockPos.containing(var5[0], var1.minY, var5[1]);
         if (!var0.hasChunkAt(var6)) {
            var3.add(new double[]{var5[0], var1.minY, var5[1]});
         } else {
            double var7 = groundTop(var0, (int)Math.floor(var5[0]), (int)Math.floor(var5[1]), (int)Math.floor(var1.minY), (int)Math.ceil(var1.maxY) - 1);
            if (!Double.isNaN(var7)) {
               var3.add(new double[]{var5[0], var7, var5[1]});
            }
         }
      }

      return var3;
   }

   public static BlockPos chestSpot(ServerLevel var0, Zone var1, Predicate<BlockPos> var2) {
      BlockPos var3 = BlockPos.containing((var1.minX + var1.maxX) / 2.0, var1.minY, (var1.minZ + var1.maxZ) / 2.0);
      if (!var0.hasChunkAt(var3)) {
         var0.getChunk(var3.getX() >> 4, var3.getZ() >> 4);
      }

      int var4 = (int)Math.floor(var1.minX);
      int var5 = (int)Math.ceil(var1.maxX) - 1;
      int var6 = (int)Math.floor(var1.minZ);
      int var7 = (int)Math.ceil(var1.maxZ) - 1;
      ArrayList<int[]> var8 = new ArrayList<>();

      for (int var9 = var4; var9 <= var5; var9++) {
         for (int var10 = var6; var10 <= var7; var10++) {
            var8.add(new int[]{var9, var10});
         }
      }

      Collections.shuffle(var8, new Random());
      int var16 = 0;

      for (int[] var11 : var8) {
         BlockPos var12 = new BlockPos(var11[0], (int)Math.floor(var1.minY), var11[1]);
         if (var0.hasChunkAt(var12)) {
            if (++var16 > 400) {
               break;
            }

            double var13 = groundTop(var0, var11[0], var11[1], (int)Math.floor(var1.minY), (int)Math.ceil(var1.maxY) - 1);
            if (!Double.isNaN(var13)) {
               BlockPos var15 = new BlockPos(var11[0], (int)var13, var11[1]);
               if (var0.getBlockState(var15).canBeReplaced() && var0.getBlockState(var15.below()).isSolid() && !var2.test(var15) && noChestNextTo(var0, var15)) {
                  return var15;
               }
            }
         }
      }

      return null;
   }

   private static boolean noChestNextTo(ServerLevel var0, BlockPos var1) {
      if (var0.getBlockState(var1.below()).is(Blocks.CHEST)) {
         return false;
      } else {
         for (Direction var3 : Plane.HORIZONTAL) {
            if (var0.getBlockState(var1.relative(var3)).is(Blocks.CHEST)) {
               return false;
            }
         }

         return true;
      }
   }

   public static boolean visibleTo(ServerPlayer var0, Zone var1) {
      if (var0.hasPermissions(2)) {
         return true;
      } else if (var1.side != null && var1.side.startsWith("pmc:")) {
         FLPVOrgs.Org var2 = FLPVOrgs.of(var0.getUUID());
         return var2 != null && var1.side.equals("pmc:" + var2.id);
      } else {
         return var1.side != null && var1.side.equalsIgnoreCase(FLPVTeams.teamOf(var0).configName());
      }
   }

   private static String keyOf(ServerPlayer var0) {
      FLPVOrgs.Org var1 = FLPVOrgs.of(var0.getUUID());
      return version + "|" + FLPVTeams.teamOf(var0).configName() + "|" + (var0.hasPermissions(2) ? "op" : "-") + "|" + (var1 == null ? "-" : var1.id);
   }

   public static void syncTo(ServerPlayer var0) {
      ArrayList<Zone> var1 = new ArrayList<>();

      for (Zone var3 : all()) {
         if (visibleTo(var0, var3)) {
            var1.add(var3);
         }
      }

      FLPVApps.send(var0, "zn", 2, var1x -> {
         var1x.writeVarInt(var1.size());

         for (Zone var3x : var1) {
            FLPVDeliveryZones.Kind var4 = kindOf(var3x);
            var1x.writeUtf(var3x.dimension == null ? "" : var3x.dimension, 64);
            var1x.writeByte(var4 == null ? 0 : var4.code);
            var1x.writeByte("red".equalsIgnoreCase(var3x.side) ? 1 : ("blue".equalsIgnoreCase(var3x.side) ? 2 : 0));
            var1x.writeDouble(var3x.minX);
            var1x.writeDouble(var3x.minY);
            var1x.writeDouble(var3x.minZ);
            var1x.writeDouble(var3x.maxX);
            var1x.writeDouble(var3x.maxY);
            var1x.writeDouble(var3x.maxZ);
         }
      });
      SENT.put(var0.getUUID(), keyOf(var0));
   }

   public static void syncAll(MinecraftServer var0) {
      if (var0 != null) {
         for (ServerPlayer var2 : var0.getPlayerList().getPlayers()) {
            syncTo(var2);
         }
      }
   }

   @SubscribeEvent
   public static void login(PlayerLoggedInEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         syncTo(var1);
      }
   }

   @SubscribeEvent
   public static void logout(PlayerLoggedOutEvent var0) {
      SENT.remove(var0.getEntity().getUUID());
   }

   @SubscribeEvent
   public static void tick(ServerTickEvent var0) {
      if (var0.phase == Phase.END && var0.getServer().getTickCount() % 20 == 7) {
         for (ServerPlayer var2 : var0.getServer().getPlayerList().getPlayers()) {
            if (!keyOf(var2).equals(SENT.get(var2.getUUID()))) {
               syncTo(var2);
            }
         }
      }
   }

   public static LiteralArgumentBuilder<CommandSourceStack> node() {
      return (LiteralArgumentBuilder<CommandSourceStack>)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("zone")
               .then(
                  Commands.literal("set")
                     .then(
                        Commands.argument("kind", StringArgumentType.word())
                           .suggests((var0, var1) -> SharedSuggestionProvider.suggest(List.of("crates", "vehicles", "helis"), var1))
                           .then(
                              Commands.argument("side", StringArgumentType.word())
                                 .suggests((var0, var1) -> SharedSuggestionProvider.suggest(List.of("red", "blue"), var1))
                                 .then(
                                    Commands.argument("from", BlockPosArgument.blockPos())
                                       .then(
                                          ((RequiredArgumentBuilder)Commands.argument("to", BlockPosArgument.blockPos())
                                                .executes(
                                                   var0 -> set(
                                                      (CommandSourceStack)var0.getSource(),
                                                      StringArgumentType.getString(var0, "kind"),
                                                      StringArgumentType.getString(var0, "side"),
                                                      BlockPosArgument.getBlockPos(var0, "from"),
                                                      BlockPosArgument.getBlockPos(var0, "to"),
                                                      null
                                                   )
                                                ))
                                             .then(
                                                Commands.argument("facing", IntegerArgumentType.integer(-360, 360))
                                                   .executes(
                                                      var0 -> set(
                                                         (CommandSourceStack)var0.getSource(),
                                                         StringArgumentType.getString(var0, "kind"),
                                                         StringArgumentType.getString(var0, "side"),
                                                         BlockPosArgument.getBlockPos(var0, "from"),
                                                         BlockPosArgument.getBlockPos(var0, "to"),
                                                         IntegerArgumentType.getInteger(var0, "facing")
                                                      )
                                                   )
                                             )
                                       )
                                 )
                           )
                     )
               ))
            .then(
               Commands.literal("remove")
                  .then(
                     Commands.argument("kind", StringArgumentType.word())
                        .suggests((var0, var1) -> SharedSuggestionProvider.suggest(List.of("crates", "vehicles", "helis"), var1))
                        .then(
                           Commands.argument("side", StringArgumentType.word())
                              .suggests((var0, var1) -> SharedSuggestionProvider.suggest(List.of("red", "blue"), var1))
                              .executes(
                                 var0 -> remove(
                                    (CommandSourceStack)var0.getSource(),
                                    StringArgumentType.getString(var0, "kind"),
                                    StringArgumentType.getString(var0, "side")
                                 )
                              )
                        )
                  )
            ))
         .then(Commands.literal("list").executes(var0 -> list((CommandSourceStack)var0.getSource())));
   }

   private static int fail(CommandSourceStack var0, String var1) {
      var0.sendFailure(Component.literal("§c[Зоны выдачи] " + var1));
      return 0;
   }

   private static void ok(CommandSourceStack var0, String var1) {
      var0.sendSuccess(() -> Component.literal("§a[Зоны выдачи] " + var1), true);
   }

   private static FLPVTeam sideOf(String var0) {
      FLPVTeam var1 = FLPVTeam.parse(var0);
      return var1.isPlayable() ? var1 : null;
   }

   private static int set(CommandSourceStack var0, String var1, String var2, BlockPos var3, BlockPos var4, Integer var5) {
      FLPVDeliveryZones.Kind var6 = FLPVDeliveryZones.Kind.parse(var1);
      if (var6 == null) {
         return fail(var0, "что выдавать: crates (ящики с заказанным), vehicles (техника) или helis (вертолёты), а не «" + var1 + "»");
      } else {
         FLPVTeam var7 = sideOf(var2);
         if (var7 == null) {
            return fail(var0, "сторона: red или blue, а не «" + var2 + "»");
         } else {
            Zone var8 = set(var0.getLevel(), var6, var7, var3, var4, var5);
            int var9 = (int)(var8.maxX - var8.minX);
            int var10 = (int)(var8.maxY - var8.minY);
            int var11 = (int)(var8.maxZ - var8.minZ);
            ok(
               var0,
               "зона "
                  + var6.title
                  + " ("
                  + var7.label()
                  + "): x "
                  + (int)var8.minX
                  + ".."
                  + ((int)var8.maxX - 1)
                  + ", y "
                  + (int)var8.minY
                  + ".."
                  + ((int)var8.maxY - 1)
                  + ", z "
                  + (int)var8.minZ
                  + ".."
                  + ((int)var8.maxZ - 1)
                  + " ("
                  + var9
                  + "x"
                  + var10
                  + "x"
                  + var11
                  + ")"
                  + (var5 == null ? "" : ", лицом на " + var5 + "°")
                  + ". Заказы этой стороны появляются на земле внутри неё; зона светится у админов и у игроков этой стороны."
            );
            if (var6 != FLPVDeliveryZones.Kind.CRATES && (var9 < 4 || var11 < 4)) {
               var0.sendSuccess(
                  () -> Component.literal(
                     "§e[Зоны выдачи] Зона тесная для техники (" + var9 + "x" + var11 + "): большая машина не поместится и заказ будет ждать."
                  ),
                  false
               );
            }

            if (var6 != FLPVDeliveryZones.Kind.CRATES && var10 < 4) {
               var0.sendSuccess(
                  () -> Component.literal("§e[Зоны выдачи] Зона низкая (" + var10 + " блока): нижний угол - на уровне земли, верхний - выше машины."), false
               );
            }

            syncAll(var0.getServer());
            return 1;
         }
      }
   }

   private static int remove(CommandSourceStack var0, String var1, String var2) {
      FLPVDeliveryZones.Kind var3 = FLPVDeliveryZones.Kind.parse(var1);
      FLPVTeam var4 = sideOf(var2);
      if (var3 == null || var4 == null) {
         return fail(var0, "/fp factory zone remove <crates|vehicles|helis> <red|blue>");
      } else if (!remove(var3, var4)) {
         return fail(var0, "такой зоны нет (" + var3.title + ", " + var4.label() + ")");
      } else {
         ok(
            var0,
            "зона "
               + var3.title
               + " ("
               + var4.label()
               + ") убрана: заказы снова появляются "
               + (var3 == FLPVDeliveryZones.Kind.AIR ? "в зоне техники этой стороны или " : "")
               + "у терминала."
         );
         syncAll(var0.getServer());
         return 1;
      }
   }

   private static int list(CommandSourceStack var0) {
      List<Zone> var1 = all();
      if (var1.isEmpty()) {
         return fail(
            var0, "зон выдачи нет, заказы появляются у терминала. Задать: /fp factory zone set <crates|vehicles|helis> <red|blue> <x1 y1 z1> <x2 y2 z2> [угол]"
         );
      } else {
         for (Zone var3 : var1) {
            FLPVDeliveryZones.Kind var4 = kindOf(var3);
            var0.sendSuccess(
               () -> Component.literal(
                  "§e"
                     + (var4 == null ? var3.id : var4.word)
                     + " §7"
                     + var3.side
                     + "  x "
                     + (int)var3.minX
                     + ".."
                     + ((int)var3.maxX - 1)
                     + ", y "
                     + (int)var3.minY
                     + ".."
                     + ((int)var3.maxY - 1)
                     + ", z "
                     + (int)var3.minZ
                     + ".."
                     + ((int)var3.maxZ - 1)
                     + (var3.facing == null ? "" : ", угол " + var3.facing)
                     + " §7("
                     + var3.dimension
                     + ")"
               ),
               false
            );
         }

         return var1.size();
      }
   }

   public static enum Kind {
      CRATES("crates", ZoneType.DELIVERY_CRATES, "выдачи ящиков", 2, 0),
      VEHICLES("vehicles", ZoneType.DELIVERY_VEHICLE, "выдачи техники", 5, 1),
      AIR("helis", ZoneType.DELIVERY_AIR, "выдачи вертолётов", 9, 2);

      public final String word;
      public final ZoneType type;
      public final String title;
      public final int step;
      public final int code;

      private Kind(String var3, ZoneType var4, String var5, int var6, int var7) {
         this.word = var3;
         this.type = var4;
         this.title = var5;
         this.step = var6;
         this.code = var7;
      }

      public static FLPVDeliveryZones.Kind parse(String var0) {
         if (var0 == null) {
            return null;
         } else {
            String var1 = var0.trim().toLowerCase(Locale.ROOT);
            switch (var1) {
               case "crates":
               case "crate":
               case "chest":
               case "chests":
               case "box":
               case "boxes":
               case "ящики":
               case "ящик":
               case "сундуки":
                  return CRATES;
               case "vehicles":
               case "vehicle":
               case "veh":
               case "car":
               case "cars":
               case "техника":
               case "машины":
                  return VEHICLES;
               case "helis":
               case "heli":
               case "helicopter":
               case "helicopters":
               case "air":
               case "aircraft":
               case "вертолеты":
               case "вертолёты":
               case "авиация":
                  return AIR;
               default:
                  return null;
            }
         }
      }
   }
}
