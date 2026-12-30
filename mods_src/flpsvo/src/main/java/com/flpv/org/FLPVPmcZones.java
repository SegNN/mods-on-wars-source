package com.flpv.org;

import com.flpv.FLPV;
import com.flpv.apps.FLPVApps;
import com.flpv.data.Zone;
import com.flpv.data.ZoneType;
import com.flpv.economy.FLPVDeliveryZones;
import com.flpv.economy.FLPVFactoryAreas;
import com.flpv.haul.FLPVCrateZone;
import com.flpv.server.FLPVAreas;
import com.flpv.server.FLPVPoi;
import com.flpv.server.FLPVZones;
import com.flpv.server.interaction.FLPVDummyManager;
import com.flpv.supplier.FLPVGrid;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.server.ServerLifecycleHooks;

public final class FLPVPmcZones {
   public static final String MARK = "pmc:";
   private static final int S_ZONES = 7;
   private static final Map<UUID, String> SENT = new ConcurrentHashMap<>();
   private static volatile int version;
   private static long basesTick = Long.MIN_VALUE;
   private static List<Zone> basesCache = List.of();

   private FLPVPmcZones() {
   }

   public static String idOf(FLPVPmcZones.Kind var0, String var1) {
      return "pmc_" + var0.word + "_" + var1;
   }

   public static Zone get(FLPVPmcZones.Kind var0, String var1) {
      if (var0 != null && var0 != FLPVPmcZones.Kind.NOGO && var0 != FLPVPmcZones.Kind.KPP && var0 != FLPVPmcZones.Kind.SQUARE && var1 != null) {
         Zone var2 = switch (var0) {
            case VEHICLES -> FLPVDeliveryZones.getPmc(FLPVDeliveryZones.Kind.VEHICLES, var1);
            case CRATES -> FLPVDeliveryZones.getPmc(FLPVDeliveryZones.Kind.CRATES, var1);
            default -> {
               Zone var3 = FLPVZones.get(idOf(var0, var1));
               if (var3 != null) {
                  yield var3;
               } else {
                  Zone var6 = null;

                  for (Zone var5 : FLPVZones.all()) {
                     if (var5.type == var0.type && ("pmc:" + var1).equals(var5.side)) {
                        var6 = var5;
                        break;
                     }
                  }

                  yield var6;
               }
            }
         };
         return var2 != null && var2.type == var0.type && ("pmc:" + var1).equals(var2.side) ? var2 : null;
      } else {
         return null;
      }
   }

   public static FLPVPmcZones.Kind kindOf(Zone var0) {
      if (var0 != null && var0.side != null && var0.side.startsWith("pmc:")) {
         for (FLPVPmcZones.Kind var4 : FLPVPmcZones.Kind.values()) {
            if (var4.type == var0.type) {
               return var4;
            }
         }

         return null;
      } else {
         return null;
      }
   }

   public static boolean inAnyBase(String var0, double var1, double var3, double var5) {
      MinecraftServer var7 = ServerLifecycleHooks.getCurrentServer();
      long var8 = var7 == null ? System.nanoTime() : var7.getTickCount();
      if (var8 != basesTick) {
         ArrayList var10 = new ArrayList();

         for (Zone var12 : FLPVZones.all()) {
            if (var12.type == ZoneType.PMC_BASE) {
               var10.add(var12);
            }
         }

         basesCache = var10;
         basesTick = var8;
      }

      for (Zone var14 : basesCache) {
         if (var14.contains(var0, var1, var3, var5)) {
            return true;
         }
      }

      return false;
   }

   public static List<Zone> zonesOf(String var0) {
      ArrayList<Zone> var1 = new ArrayList<>();

      for (Zone var3 : FLPVZones.all()) {
         if (kindOf(var3) != null && ("pmc:" + var0).equals(var3.side)) {
            var1.add(var3);
         }
      }

      var1.sort(Comparator.comparing(var0x -> var0x.id));
      return var1;
   }

   public static synchronized String set(ServerLevel var0, FLPVPmcZones.Kind var1, FLPVOrgs.Org var2, BlockPos var3, BlockPos var4) {
      if (var2 == null || !var2.isPmc()) {
         return "Такой ЧВК нет.";
      } else if (var1 == FLPVPmcZones.Kind.SQUARE) {
         return "Квадрат задаётся клеткой карты: /fp org square <клетка> <название ЧВК>";
      } else {
         String var5 = var0.dimension().location().toString();
         double var6 = Math.min(var3.getX(), var4.getX());
         double var8 = Math.max(var3.getX(), var4.getX()) + 1.0;
         double var10 = Math.min(var3.getZ(), var4.getZ());
         double var12 = Math.max(var3.getZ(), var4.getZ()) + 1.0;
         if (var1 != FLPVPmcZones.Kind.NOGO && var1 != FLPVPmcZones.Kind.KPP) {
            Zone var14;
            switch (var1) {
               case VEHICLES:
                  var14 = FLPVDeliveryZones.setPmc(var0, FLPVDeliveryZones.Kind.VEHICLES, var2.id, var2.name, var3, var4, null);
                  break;
               case CRATES:
               default:
                  var14 = FLPVDeliveryZones.setPmc(var0, FLPVDeliveryZones.Kind.CRATES, var2.id, var2.name, var3, var4, null);
                  break;
               case BASE:
               case SAFE:
                  Zone var19 = get(var1, var2.id);
                  if (var19 != null) {
                     FLPVZones.delete(var19.id);
                  }

                  var14 = FLPVZones.create(
                     idOf(var1, var2.id),
                     var1.type,
                     var5,
                     var6,
                     var0.getMinBuildHeight(),
                     var10,
                     var8,
                     var0.getMaxBuildHeight(),
                     var12,
                     var1.title.substring(0, 1).toUpperCase(Locale.ROOT) + var1.title.substring(1) + ": " + var2.name
                  );
                  var14.side = "pmc:" + var2.id;
                  if (var1 == FLPVPmcZones.Kind.BASE) {
                     var14.floorY = Math.min(var3.getY(), var4.getY());
                  }

                  FLPVZones.save();
                  break;
               case DROP:
                  Zone var18 = get(var1, var2.id);
                  if (var18 != null) {
                     FLPVZones.delete(var18.id);
                  }

                  var14 = FLPVZones.create(
                     idOf(var1, var2.id), var1.type, var5, var6, var0.getMinBuildHeight(), var10, var8, var0.getMaxBuildHeight(), var12, "Сдача ЧВК: " + var2.name
                  );
                  var14.side = "pmc:" + var2.id;
                  var14.floorY = Math.min(var3.getY(), var4.getY());
                  FLPVZones.save();
                  syncDrops();
                  break;
               case FACTORY:
                  if (get(var1, var2.id) != null) {
                     return "Промзона этой ЧВК уже есть: сначала /fp org zone remove factory " + var2.name;
                  }

                  String var17 = FLPVFactoryAreas.check(var0, var3, var4);
                  if (var17 != null) {
                     return var17;
                  }

                  var14 = FLPVFactoryAreas.create(var0, FLPVFactoryAreas.FACTORY, var3, var4, "pmc:" + var2.id, null);
                  break;
               case OIL:
               case MINE:
                  FLPVFactoryAreas.Kind var15 = var1 == FLPVPmcZones.Kind.OIL ? FLPVFactoryAreas.OIL : FLPVFactoryAreas.MINE;
                  if (get(var1, var2.id) != null) {
                     return "Зона «" + var1.title + "» у этой ЧВК уже есть: сначала /fp org zone remove " + var1.word + " " + var2.name;
                  }

                  String var16 = FLPVFactoryAreas.check(var0, var15, var3, var4);
                  if (var16 != null) {
                     return var16;
                  }

                  var14 = FLPVFactoryAreas.create(var0, var15, var3, var4, "pmc:" + var2.id, null);
            }

            version++;
            return var14 == null ? "Зона не создана." : null;
         } else {
            FLPVAreas.setPmc(var1 == FLPVPmcZones.Kind.KPP ? FLPVAreas.Kind.CHECKPOINT : FLPVAreas.Kind.NOGO, var2.id, var5, var6, var10, var8, var12);
            version++;
            return null;
         }
      }
   }

   public static synchronized boolean remove(FLPVPmcZones.Kind var0, FLPVOrgs.Org var1) {
      if (var0 == null || var1 == null) {
         return false;
      } else if (var0 != FLPVPmcZones.Kind.NOGO && var0 != FLPVPmcZones.Kind.KPP) {
         if (var0 == FLPVPmcZones.Kind.SQUARE) {
            boolean var5 = false;

            for (Zone var4 : zonesOf(var1.id)) {
               if (var4.type == ZoneType.PMC_SQUARE) {
                  var5 |= FLPVZones.delete(var4.id);
               }
            }

            if (var5) {
               version++;
            }

            return var5;
         } else {
            Zone var2 = get(var0, var1.id);
            if (var2 == null) {
               return false;
            } else {
               boolean var3 = FLPVZones.delete(var2.id);
               if (var3) {
                  version++;
                  FLPVDeliveryZones.zonesChanged();
                  if (var0 == FLPVPmcZones.Kind.DROP) {
                     syncDrops();
                  }
               }

               return var3;
            }
         }
      } else {
         return FLPVAreas.removePmc(var0 == FLPVPmcZones.Kind.KPP ? FLPVAreas.Kind.CHECKPOINT : FLPVAreas.Kind.NOGO, var1.id);
      }
   }

   private static void syncDrops() {
      MinecraftServer var0 = ServerLifecycleHooks.getCurrentServer();
      if (var0 != null) {
         FLPVCrateZone.syncAll(var0);
      }
   }

   public static double[] spawnOf(ServerPlayer var0) {
      FLPVOrgs.Org var1 = FLPVPoi.pmcOf(var0);
      if (var1 == null) {
         return null;
      } else if (var1.spawnDim != null && !var1.spawnDim.isEmpty() && var1.spawnDim.equals(var0.level().dimension().location().toString())) {
         return new double[]{var1.spawnX, var1.spawnY, var1.spawnZ};
      } else {
         Zone var2 = get(FLPVPmcZones.Kind.BASE, var1.id);
         if (var2 != null && (var2.dimension == null || var2.dimension.equals(var0.level().dimension().location().toString()))) {
            double var3 = (var2.minX + var2.maxX) / 2.0;
            double var5 = (var2.minZ + var2.maxZ) / 2.0;
            double var7;
            if (var2.floorY != Integer.MIN_VALUE) {
               var7 = var2.floorY + 1.0;
            } else {
               LevelChunk var9 = var0.serverLevel().getChunkSource().getChunkNow((int)Math.floor(var3) >> 4, (int)Math.floor(var5) >> 4);
               if (var9 == null) {
                  return null;
               }

               var7 = var0.serverLevel().getHeight(Types.MOTION_BLOCKING_NO_LEAVES, (int)Math.floor(var3), (int)Math.floor(var5)) + 1.0;
            }

            return new double[]{var3, var7, var5};
         } else {
            return null;
         }
      }
   }

   public static String squareId(String var0, String var1) {
      return "pmc_square_" + var0 + "_" + var1;
   }

   public static String squareCode(String var0) {
      int[] var1 = FLPVGrid.parse(var0);
      return var1 != null && var1[0] < FLPVGrid.columns() && var1[1] < FLPVGrid.rows() ? new FLPVGrid.Cell(var1[0], var1[1]).code() : null;
   }

   public static synchronized String setSquare(ServerLevel var0, String var1, FLPVOrgs.Org var2) {
      if (var2 != null && var2.isPmc()) {
         String var3 = squareCode(var1);
         if (var3 == null) {
            return "Такого квадрата на карте нет: «" + var1 + "» (пример: C4).";
         } else {
            for (FLPVOrgs.Org var5 : FLPVOrgs.all()) {
               if (var5.isPmc() && !var5.id.equals(var2.id) && FLPVZones.get(squareId(var5.id, var3)) != null) {
                  return "Квадрат " + var3 + " уже выделен за ЧВК «" + var5.name + "».";
               }
            }

            int[] var8 = FLPVGrid.parse(var3);
            double[] var9 = FLPVGrid.area(new FLPVGrid.Cell(var8[0], var8[1]));
            String var6 = squareId(var2.id, var3);
            if (FLPVZones.get(var6) != null) {
               FLPVZones.delete(var6);
            }

            Zone var7 = FLPVZones.create(
               var6,
               ZoneType.PMC_SQUARE,
               var0.dimension().location().toString(),
               var9[0],
               var0.getMinBuildHeight(),
               var9[1],
               var9[2],
               var0.getMaxBuildHeight(),
               var9[3],
               "Квадрат " + var3 + ": " + var2.name
            );
            if (var7 == null) {
               return "Зона не создана.";
            } else {
               var7.side = "pmc:" + var2.id;
               FLPVZones.save();
               version++;
               return null;
            }
         }
      } else {
         return "Такой ЧВК нет.";
      }
   }

   public static String squareHolder(String var0) {
      if (var0 == null) {
         return null;
      } else {
         for (FLPVOrgs.Org var2 : FLPVOrgs.all()) {
            if (var2.isPmc() && FLPVZones.get(squareId(var2.id, var0)) != null) {
               return var2.name;
            }
         }

         return null;
      }
   }

   public static synchronized boolean removeSquare(String var0, FLPVOrgs.Org var1) {
      String var2 = squareCode(var0);
      if (var2 != null && var1 != null) {
         boolean var3 = FLPVZones.delete(squareId(var1.id, var2));
         if (var3) {
            version++;
         }

         return var3;
      } else {
         return false;
      }
   }

   public static synchronized void orgGone(FLPVOrgs.Org var0) {
      if (var0 != null) {
         if (!"o900".equals(var0.id)) {
            for (Zone var2 : zonesOf(var0.id)) {
               FLPVZones.delete(var2.id);
            }

            FLPVAreas.removePmc(var0.id);
            version++;
            FLPVDeliveryZones.zonesChanged();
            syncDrops();
         }
      }
   }

   private static boolean visibleTo(ServerPlayer var0, Zone var1, FLPVOrgs.Org var2) {
      return visibleTo(var0.hasPermissions(2), var1, var2);
   }

   public static boolean visibleTo(boolean var0, Zone var1, FLPVOrgs.Org var2) {
      return var0 ? true : var2 != null && var1.side != null && var1.side.equals("pmc:" + var2.id);
   }

   private static String keyOf(ServerPlayer var0) {
      FLPVOrgs.Org var1 = FLPVOrgs.of(var0.getUUID());
      return version + "|" + (var1 == null ? "-" : var1.id) + "|" + (var0.hasPermissions(2) ? "op" : "-");
   }

   public static void syncTo(ServerPlayer var0) {
      FLPVOrgs.Org var1 = FLPVOrgs.of(var0.getUUID());
      ArrayList<Object[]> var2 = new ArrayList<>();

      for (Zone var4 : FLPVZones.all()) {
         FLPVPmcZones.Kind var5 = kindOf(var4);
         if (var5 != null && var5.onMap() && visibleTo(var0, var4, var1)) {
            FLPVOrgs.Org var6 = FLPVOrgs.byId(var4.side.substring("pmc:".length()));
            var2.add(new Object[]{var5, var6 == null ? "" : var6.name, var4});
         }
      }

      FLPVApps.send(var0, "org", 7, var1x -> {
         var1x.writeVarInt(var2.size());

         for (Object[] var3 : var2) {
            Zone var4x = (Zone)var3[2];
            var1x.writeByte(((FLPVPmcZones.Kind)var3[0]).code);
            var1x.writeUtf((String)var3[1], 40);
            var1x.writeUtf(var4x.dimension == null ? "" : var4x.dimension, 64);
            var1x.writeDouble(var4x.minX);
            var1x.writeDouble(var4x.minZ);
            var1x.writeDouble(var4x.maxX);
            var1x.writeDouble(var4x.maxZ);
         }
      });
      SENT.put(var0.getUUID(), keyOf(var0));
   }

   @SubscribeEvent
   public static void started(ServerStartedEvent var0) {
      try {
         migrateFloors(var0.getServer());
      } catch (Throwable var2) {
         FLPV.LOGGER.warn("PmcZones: the floors of the old bases were not found: {}", var2.toString());
      }
   }

   public static int migrateFloors(MinecraftServer var0) {
      int var1 = 0;

      for (Zone var3 : FLPVZones.all()) {
         if (kindOf(var3) == FLPVPmcZones.Kind.BASE && var3.floorY == Integer.MIN_VALUE) {
            ServerLevel var4 = null;

            try {
               var4 = var3.dimension == null
                  ? var0.overworld()
                  : var0.getLevel(ResourceKey.create(Registries.DIMENSION, new ResourceLocation(var3.dimension)));
            } catch (Throwable var7) {
            }

            if (var4 != null) {
               int var5 = (int)Math.floor((var3.minX + var3.maxX) / 2.0);
               int var6 = (int)Math.floor((var3.minZ + var3.maxZ) / 2.0);
               var3.floorY = var4.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, var5, var6);
               var1++;
            }
         }
      }

      if (var1 > 0) {
         FLPVZones.save();
         FLPV.LOGGER.info("PmcZones: {} old base(s) of a ЧВК got their floor", var1);
      }

      return var1;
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
      if (var0.phase == Phase.END && var0.getServer().getTickCount() % 20 == 11) {
         for (ServerPlayer var2 : var0.getServer().getPlayerList().getPlayers()) {
            if (!keyOf(var2).equals(SENT.get(var2.getUUID()))) {
               syncTo(var2);
            }
         }
      }
   }

   private static List<String> names() {
      ArrayList var0 = new ArrayList();

      for (FLPVOrgs.Org var2 : FLPVOrgs.all()) {
         if (var2.isPmc()) {
            var0.add(var2.name);
         }
      }

      return var0;
   }

   private static int fail(CommandSourceStack var0, String var1) {
      var0.sendFailure(Component.literal("§c[Зоны ЧВК] " + var1));
      return 0;
   }

   private static String describe(Zone var0) {
      FLPVPmcZones.Kind var1 = kindOf(var0);
      return "§e"
         + (var1 == null ? var0.id : var1.word)
         + " §7("
         + (var1 == null ? "" : var1.title)
         + ") x "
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
         + ((int)var0.maxZ - 1);
   }

   public static List<LiteralArgumentBuilder<CommandSourceStack>> nodes() {
      RequiredArgumentBuilder var0 = Commands.argument("kind", StringArgumentType.word())
         .suggests(
            (var0x, var1x) -> SharedSuggestionProvider.suggest(
               List.of("base", "safe", "nogo", "kpp", "oil", "mine", "drop", "factory", "vehicles", "crates"), var1x
            )
         );
      LiteralArgumentBuilder var1 = (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("zone")
                  .then(
                     Commands.literal("set")
                        .then(
                           var0.then(
                              Commands.argument("from", BlockPosArgument.blockPos())
                                 .then(
                                    Commands.argument("to", BlockPosArgument.blockPos())
                                       .then(
                                          Commands.argument("name", StringArgumentType.greedyString())
                                             .suggests((var0x, var1x) -> SharedSuggestionProvider.suggest(names(), var1x))
                                             .executes(
                                                var0x -> set(
                                                   (CommandSourceStack)var0x.getSource(),
                                                   StringArgumentType.getString(var0x, "kind"),
                                                   BlockPosArgument.getBlockPos(var0x, "from"),
                                                   BlockPosArgument.getBlockPos(var0x, "to"),
                                                   StringArgumentType.getString(var0x, "name")
                                                )
                                             )
                                       )
                                 )
                           )
                        )
                  ))
               .then(
                  Commands.literal("add")
                     .then(
                        Commands.argument("kind", StringArgumentType.word())
                           .suggests((var0x, var1x) -> SharedSuggestionProvider.suggest(List.of("nogo", "kpp"), var1x))
                           .then(
                              Commands.argument("from", BlockPosArgument.blockPos())
                                 .then(
                                    Commands.argument("to", BlockPosArgument.blockPos())
                                       .then(
                                          Commands.argument("name", StringArgumentType.greedyString())
                                             .suggests((var0x, var1x) -> SharedSuggestionProvider.suggest(names(), var1x))
                                             .executes(
                                                var0x -> add(
                                                   (CommandSourceStack)var0x.getSource(),
                                                   StringArgumentType.getString(var0x, "kind"),
                                                   BlockPosArgument.getBlockPos(var0x, "from"),
                                                   BlockPosArgument.getBlockPos(var0x, "to"),
                                                   StringArgumentType.getString(var0x, "name")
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
                        .suggests(
                           (var0x, var1x) -> SharedSuggestionProvider.suggest(
                              List.of("base", "safe", "nogo", "kpp", "oil", "mine", "drop", "factory", "vehicles", "crates"), var1x
                           )
                        )
                        .then(
                           Commands.argument("name", StringArgumentType.greedyString())
                              .suggests((var0x, var1x) -> SharedSuggestionProvider.suggest(names(), var1x))
                              .executes(
                                 var0x -> remove(
                                    (CommandSourceStack)var0x.getSource(),
                                    StringArgumentType.getString(var0x, "kind"),
                                    StringArgumentType.getString(var0x, "name")
                                 )
                              )
                        )
                  )
            ))
         .then(
            ((LiteralArgumentBuilder)Commands.literal("list").executes(var0x -> list((CommandSourceStack)var0x.getSource(), null)))
               .then(
                  Commands.argument("name", StringArgumentType.greedyString())
                     .suggests((var0x, var1x) -> SharedSuggestionProvider.suggest(names(), var1x))
                     .executes(var0x -> list((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "name")))
               )
         );
      LiteralArgumentBuilder var2 = (LiteralArgumentBuilder)Commands.literal("leader")
         .then(
            Commands.argument("player", EntityArgument.player())
               .executes(
                  var0x -> {
                     ServerPlayer var1x = EntityArgument.getPlayer(var0x, "player");
                     FLPVOrgs.Org var2x = FLPVOrgs.of(var1x.getUUID());
                     if (var2x == null) {
                        return fail((CommandSourceStack)var0x.getSource(), "Он не состоит в организации.");
                     } else {
                        String var3x = FLPVOrgs.adminSetLeader(
                           ((CommandSourceStack)var0x.getSource()).getServer(), var2x, var1x.getUUID(), ((CommandSourceStack)var0x.getSource()).getTextName()
                        );
                        if (var3x != null) {
                           return fail((CommandSourceStack)var0x.getSource(), var3x);
                        } else {
                           ((CommandSourceStack)var0x.getSource())
                              .sendSuccess(
                                 () -> Component.literal("§a[" + var2x.tag() + "] Командир «" + var2x.name + "»: " + var1x.getGameProfile().getName()), true
                              );
                           return 1;
                        }
                     }
                  }
               )
         );
      LiteralArgumentBuilder var3 = (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("square")
            .then(
               Commands.literal("remove")
                  .then(
                     Commands.argument("args", StringArgumentType.greedyString())
                        .suggests((var0x, var1x) -> suggestSquareArgs(var1x))
                        .executes(var0x -> squareRemove((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "args")))
                  )
            ))
         .then(
            Commands.argument("args", StringArgumentType.greedyString())
               .suggests((var0x, var1x) -> suggestSquareArgs(var1x))
               .executes(var0x -> squareSet((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "args")))
         );
      LiteralArgumentBuilder var4 = (LiteralArgumentBuilder)Commands.literal("npc")
         .then(
            Commands.argument("kind", StringArgumentType.word())
               .suggests((var0x, var1x) -> SharedSuggestionProvider.suggest(List.of("plant", "mine", "helper", "trucker"), var1x))
               .then(
                  Commands.argument("name", StringArgumentType.greedyString())
                     .suggests((var0x, var1x) -> SharedSuggestionProvider.suggest(names(), var1x))
                     .executes(
                        var0x -> npcSpawn(
                           (CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "kind"), StringArgumentType.getString(var0x, "name")
                        )
                     )
               )
         );
      LiteralArgumentBuilder var5 = (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("spawn")
            .then(
               Commands.literal("remove")
                  .then(
                     Commands.argument("name", StringArgumentType.greedyString())
                        .suggests((var0x, var1x) -> SharedSuggestionProvider.suggest(names(), var1x))
                        .executes(var0x -> spawnRemove((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "name")))
                  )
            ))
         .then(
            Commands.argument("name", StringArgumentType.greedyString())
               .suggests((var0x, var1x) -> SharedSuggestionProvider.suggest(names(), var1x))
               .executes(var0x -> spawnSet((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "name")))
         );
      return List.of(var1, var2, var3, var4, var5);
   }

   private static int set(CommandSourceStack var0, String var1, BlockPos var2, BlockPos var3, String var4) {
      FLPVPmcZones.Kind var5 = FLPVPmcZones.Kind.parse(var1);
      if (var5 == null) {
         return fail(var0, "вид зоны: base, safe, nogo, kpp, oil, mine, drop, factory, vehicles или crates, а не «" + var1 + "»");
      } else {
         FLPVOrgs.Org var6 = FLPVOrgs.byName(var4);
         if (var6 != null && var6.isPmc()) {
            String var7 = set(var0.getLevel(), var5, var6, var2, var3);
            if (var7 != null) {
               return fail(var0, var7);
            } else {
               var0.sendSuccess(() -> Component.literal("§a[Зоны ЧВК] §e" + var6.name + "§a: " + var5.title + " задана."), true);
               return 1;
            }
         } else {
            return fail(var0, "такой ЧВК нет: «" + var4 + "»");
         }
      }
   }

   private static int add(CommandSourceStack var0, String var1, BlockPos var2, BlockPos var3, String var4) {
      FLPVPmcZones.Kind var5 = FLPVPmcZones.Kind.parse(var1);
      if (var5 != FLPVPmcZones.Kind.NOGO && var5 != FLPVPmcZones.Kind.KPP) {
         return fail(var0, "несколько зон бывает у nogo (непроходимая) и kpp, остальные ставятся одной: /fp org zone set");
      } else {
         FLPVOrgs.Org var6 = FLPVOrgs.byName(var4);
         if (var6 != null && var6.isPmc()) {
            int var7 = FLPVAreas.addPmc(
               var5 == FLPVPmcZones.Kind.KPP ? FLPVAreas.Kind.CHECKPOINT : FLPVAreas.Kind.NOGO,
               var6.id,
               var0.getLevel().dimension().location().toString(),
               Math.min(var2.getX(), var3.getX()),
               Math.min(var2.getZ(), var3.getZ()),
               Math.max(var2.getX(), var3.getX()) + 1.0,
               Math.max(var2.getZ(), var3.getZ()) + 1.0
            );
            version++;
            var0.sendSuccess(() -> Component.literal("§a[Зоны ЧВК] §e" + var6.name + "§a: " + var5.title + " №" + var7 + " добавлена."), true);
            return 1;
         } else {
            return fail(var0, "такой ЧВК нет: «" + var4 + "»");
         }
      }
   }

   private static int npcSpawn(CommandSourceStack var0, String var1, String var2) {
      FLPVOrgs.Org var3 = FLPVOrgs.byName(var2);
      boolean var4 = var1 != null && List.of("plant", "zavod", "завод", "заводчанин").contains(var1.trim().toLowerCase(Locale.ROOT));
      return var3 == null || !var3.isPmc() && !var4
         ? fail(var0, "такой ЧВК нет: «" + var2 + "»" + (var3 != null ? " (у ССО бывает только заводчанин: /fp org npc plant " + var3.name + ")" : ""))
         : FLPVDummyManager.spawnPmcNpc(var0, var1, var3, "");
   }

   static String[] squareArgs(String var0) {
      String var1 = var0 == null ? "" : var0.trim();
      if (FLPVOrgs.byName(var1) != null) {
         return new String[]{null, var1};
      } else {
         int var2 = var1.indexOf(32);
         return var2 > 0 && squareCode(var1.substring(0, var2)) != null
            ? new String[]{var1.substring(0, var2), var1.substring(var2 + 1).trim()}
            : new String[]{null, var1};
      }
   }

   private static String hereCell(CommandSourceStack var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         if (!FLPVGrid.inside(var1.getX(), var1.getZ())) {
            fail(var0, "вы вне карты, укажите клетку: /fp org square C4 <название ЧВК>");
            return null;
         } else {
            return FLPVGrid.cellAt(var1.getX(), var1.getZ()).code();
         }
      } else {
         fail(var0, "из консоли укажите клетку: /fp org square C4 <название ЧВК>");
         return null;
      }
   }

   private static FLPVOrgs.Org squareOrg(CommandSourceStack var0, String var1) {
      FLPVOrgs.Org var2 = FLPVOrgs.byName(var1);
      if (var2 != null && var2.isPmc()) {
         return var2;
      } else {
         fail(var0, squareCode(var1) != null ? "после клетки нужно название ЧВК: /fp org square " + var1 + " <название ЧВК>" : "такой ЧВК нет: «" + var1 + "»");
         return null;
      }
   }

   private static int squareSet(CommandSourceStack var0, String var1) {
      String[] var2 = squareArgs(var1);
      FLPVOrgs.Org var3 = squareOrg(var0, var2[1]);
      if (var3 == null) {
         return 0;
      } else {
         String var4 = var2[0] != null ? var2[0] : hereCell(var0);
         if (var4 == null) {
            return 0;
         } else {
            String var5 = setSquare(var0.getLevel(), var4, var3);
            if (var5 != null) {
               return fail(var0, var5);
            } else {
               var0.sendSuccess(
                  () -> Component.literal(
                     "§a[Зоны ЧВК] §e"
                        + var3.name
                        + "§a: квадрат "
                        + squareCode(var4)
                        + " выделен на карте и миникарте, стороны не могут выбрать его для захвата."
                  ),
                  true
               );
               return 1;
            }
         }
      }
   }

   private static int spawnSet(CommandSourceStack var0, String var1) {
      FLPVOrgs.Org var2 = FLPVOrgs.byName(var1);
      if (var2 != null && var2.isPmc()) {
         if (var0.getEntity() instanceof ServerPlayer var3) {
            FLPVOrgs.setSpawn(var2, var3.level().dimension().location().toString(), var3.getX(), var3.getY(), var3.getZ(), var0.getTextName());
            version++;
            var0.sendSuccess(
               () -> Component.literal(
                  "§a[Зоны ЧВК] §e"
                     + var2.name
                     + "§a: спавн бойцов здесь ("
                     + (int)var3.getX()
                     + " "
                     + (int)var3.getY()
                     + " "
                     + (int)var3.getZ()
                     + "). Они появляются тут после смерти и после вербовщика."
               ),
               true
            );
            return 1;
         } else {
            return fail(var0, "встаньте туда, где должен быть спавн: команда берёт ваше место");
         }
      } else {
         return fail(var0, "такой ЧВК нет: «" + var1 + "»");
      }
   }

   private static int spawnRemove(CommandSourceStack var0, String var1) {
      FLPVOrgs.Org var2 = FLPVOrgs.byName(var1);
      if (var2 == null || !var2.isPmc()) {
         return fail(var0, "такой ЧВК нет: «" + var1 + "»");
      } else if (var2.spawnDim != null && !var2.spawnDim.isEmpty()) {
         FLPVOrgs.setSpawn(var2, null, 0.0, 0.0, 0.0, var0.getTextName());
         version++;
         var0.sendSuccess(
            () -> Component.literal("§a[Зоны ЧВК] §e" + var2.name + "§a: точка спавна снята (база ЧВК, если она есть, иначе база стороны)."), true
         );
         return 1;
      } else {
         return fail(var0, "у «" + var2.name + "» точка спавна не задана");
      }
   }

   private static int squareRemove(CommandSourceStack var0, String var1) {
      String[] var2 = squareArgs(var1);
      FLPVOrgs.Org var3 = squareOrg(var0, var2[1]);
      if (var3 == null) {
         return 0;
      } else {
         String var4 = var2[0] != null ? var2[0] : hereCell(var0);
         if (var4 == null) {
            return 0;
         } else if (!removeSquare(var4, var3)) {
            return fail(var0, "у «" + var3.name + "» нет квадрата «" + var4 + "»");
         } else {
            var0.sendSuccess(() -> Component.literal("§a[Зоны ЧВК] §e" + var3.name + "§a: квадрат " + squareCode(var4) + " снят."), true);
            return 1;
         }
      }
   }

   private static CompletableFuture<Suggestions> suggestSquareArgs(SuggestionsBuilder var0) {
      String var1 = var0.getRemaining();
      int var2 = var1.indexOf(32);
      if (var2 > 0 && squareCode(var1.substring(0, var2)) != null) {
         var0 = var0.createOffset(var0.getStart() + var2 + 1);
      }

      return SharedSuggestionProvider.suggest(names(), var0);
   }

   private static int remove(CommandSourceStack var0, String var1, String var2) {
      FLPVPmcZones.Kind var3 = FLPVPmcZones.Kind.parse(var1);
      if (var3 == null) {
         return fail(var0, "вид зоны: base, safe, nogo, kpp, oil, mine, drop, factory, vehicles или crates, а не «" + var1 + "»");
      } else {
         FLPVOrgs.Org var4 = FLPVOrgs.byName(var2);
         if (var4 == null || !var4.isPmc()) {
            return fail(var0, "такой ЧВК нет: «" + var2 + "»");
         } else if (!remove(var3, var4)) {
            return fail(var0, "у «" + var4.name + "» нет зоны: " + var3.title);
         } else {
            var0.sendSuccess(() -> Component.literal("§a[Зоны ЧВК] §e" + var4.name + "§a: " + var3.title + " убрана."), true);
            return 1;
         }
      }
   }

   private static int list(CommandSourceStack var0, String var1) {
      int var2 = 0;

      for (FLPVOrgs.Org var4 : FLPVOrgs.all()) {
         if (var4.isPmc() && (var1 == null || var4.name.equalsIgnoreCase(var1.trim()))) {
            List<Zone> var5 = zonesOf(var4.id);
            ArrayList<Object[]> var6 = new ArrayList<>();

            for (FLPVAreas.Area var8 : FLPVAreas.allPmc(FLPVAreas.Kind.NOGO, var4.id)) {
               var6.add(new Object[]{FLPVPmcZones.Kind.NOGO, var8});
            }

            for (FLPVAreas.Area var14 : FLPVAreas.allPmc(FLPVAreas.Kind.CHECKPOINT, var4.id)) {
               var6.add(new Object[]{FLPVPmcZones.Kind.KPP, var14});
            }

            int var13 = var5.size() + var6.size();
            var0.sendSuccess(() -> Component.literal("§6[Зоны ЧВК] §f" + var4.name + " §7(" + var4.id + "): " + (var13 == 0 ? "зон нет" : var13)), false);

            for (Object[] var9 : var6) {
               FLPVAreas.Area var10 = (FLPVAreas.Area)var9[1];
               FLPVPmcZones.Kind var11 = (FLPVPmcZones.Kind)var9[0];
               var0.sendSuccess(
                  () -> Component.literal(
                     "   §e"
                        + var11.word
                        + " §7("
                        + var11.title
                        + ") x "
                        + (int)var10.minX
                        + ".."
                        + ((int)var10.maxX - 1)
                        + ", z "
                        + (int)var10.minZ
                        + ".."
                        + ((int)var10.maxZ - 1)
                  ),
                  false
               );
               var2++;
            }

            for (Zone var17 : var5) {
               var0.sendSuccess(() -> Component.literal("   " + describe(var17)), false);
               var2++;
            }
         }
      }

      return var2;
   }

   public static enum Kind {
      BASE("base", "база ЧВК", ZoneType.PMC_BASE, 0),
      SAFE("safe", "неприкосновенная зона ЧВК", ZoneType.SPAWN, 1),
      FACTORY("factory", "промзона ЧВК (завод)", ZoneType.FACTORY, 2),
      VEHICLES("vehicles", "выдача техники ЧВК", ZoneType.DELIVERY_VEHICLE, 3),
      CRATES("crates", "выдача ящиков ЧВК", ZoneType.DELIVERY_CRATES, 4),
      NOGO("nogo", "непроходимая зона ЧВК", null, 5),
      SQUARE("square", "квадрат ЧВК", ZoneType.PMC_SQUARE, 6),
      OIL("oil", "нефтекачка ЧВК", ZoneType.OIL, 7),
      KPP("kpp", "зона КПП ЧВК", null, 8),
      MINE("mine", "шахта ЧВК", ZoneType.MINE, 9),
      DROP("drop", "зона сдачи ящиков и угонок ЧВК", ZoneType.CRATE_DROP, 10);

      public final String word;
      public final String title;
      public final ZoneType type;
      public final int code;

      private Kind(String var3, String var4, ZoneType var5, int var6) {
         this.word = var3;
         this.title = var4;
         this.type = var5;
         this.code = var6;
      }

      public boolean onMap() {
         return this.code == 0 || this.code == 2 || this.code == 6 || this.code == 7 || this.code == 9;
      }

      public static FLPVPmcZones.Kind parse(String var0) {
         if (var0 == null) {
            return null;
         } else {
            String var1 = var0.trim().toLowerCase(Locale.ROOT);
            switch (var1) {
               case "base":
               case "база":
                  return BASE;
               case "safe":
               case "safezone":
               case "untouchable":
               case "неприкосновенная":
               case "неприкасаемая":
                  return SAFE;
               case "factory":
               case "prom":
               case "industry":
               case "завод":
               case "промзона":
                  return FACTORY;
               case "vehicles":
               case "vehicle":
               case "cars":
               case "техника":
                  return VEHICLES;
               case "crates":
               case "crate":
               case "chests":
               case "ящики":
                  return CRATES;
               case "nogo":
               case "impassable":
               case "непроходимая":
               case "непроходимую":
                  return NOGO;
               case "square":
               case "квадрат":
                  return SQUARE;
               case "oil":
               case "нефть":
               case "нефтекачка":
                  return OIL;
               case "kpp":
               case "кпп":
               case "checkpoint":
                  return KPP;
               case "mine":
               case "шахта":
                  return MINE;
               case "drop":
               case "turnin":
               case "сдача":
                  return DROP;
               default:
                  return null;
            }
         }
      }
   }
}
