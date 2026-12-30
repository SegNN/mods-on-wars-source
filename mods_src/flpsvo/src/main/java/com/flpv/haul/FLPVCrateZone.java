package com.flpv.haul;

import com.flpv.apps.FLPVApps;
import com.flpv.data.FLPVTeam;
import com.flpv.data.Zone;
import com.flpv.data.ZoneType;
import com.flpv.network.FLPVAreaNoticeS2CPacket;
import com.flpv.network.FLPVNetwork;
import com.flpv.org.FLPVOrgs;
import com.flpv.server.FLPVPoi;
import com.flpv.server.FLPVSelection;
import com.flpv.server.FLPVTeams;
import com.flpv.server.FLPVZones;
import com.flpv.supplier.FLPVGrid;
import com.flpv.weed.WeedOrders;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.network.PacketDistributor;

public final class FLPVCrateZone {
   private static final String DEFAULT_ID = "crates";
   public static final String APP = "zn";
   private static final Set<UUID> INSIDE = new HashSet<>();

   private FLPVCrateZone() {
   }

   public static double[] circle(Zone var0) {
      double var1 = (var0.minX + var0.maxX) / 2.0;
      double var3 = (var0.minZ + var0.maxZ) / 2.0;
      double var5 = Math.max(1.5, Math.min(var0.maxX - var0.minX, var0.maxZ - var0.minZ) / 2.0);
      return new double[]{var1, var3, var5};
   }

   public static boolean contains(Zone var0, String var1, double var2, double var4, double var6) {
      if (var0.dimension != null && !var0.dimension.equals(var1)) {
         return false;
      } else if (!(var4 < var0.minY) && !(var4 > var0.maxY)) {
         double[] var8 = circle(var0);
         double var9 = var2 - var8[0];
         double var11 = var6 - var8[1];
         return var9 * var9 + var11 * var11 <= var8[2] * var8[2];
      } else {
         return false;
      }
   }

   public static FLPVTeam sideOf(Zone var0) {
      if (var0 != null && pmcIdOf(var0) == null) {
         FLPVTeam var1 = FLPVTeam.parse(var0.side);
         if (var1.isPlayable()) {
            return var1;
         } else {
            double[] var2 = circle(var0);

            try {
               return FLPVGrid.ownerAt(var2[0], var2[1]);
            } catch (Throwable var4) {
               return FLPVTeam.NONE;
            }
         }
      } else {
         return FLPVTeam.NONE;
      }
   }

   public static String pmcIdOf(Zone var0) {
      return var0 != null && var0.side != null && var0.side.startsWith("pmc:") ? var0.side.substring("pmc:".length()) : null;
   }

   private static String pmcIdOf(ServerPlayer var0) {
      FLPVOrgs.Org var1 = var0 == null ? null : FLPVPoi.pmcOf(var0);
      return var1 == null ? null : var1.id;
   }

   public static Zone zoneFor(ServerPlayer var0, Entity var1) {
      if (var1 != null && !var1.level().isClientSide) {
         String var2 = var1.level().dimension().location().toString();
         String var3 = pmcIdOf(var0);
         Zone var4 = null;

         for (Zone var6 : FLPVZones.all()) {
            if (var6.type == ZoneType.CRATE_DROP && contains(var6, var2, var1.getX(), var1.getY(), var1.getZ())) {
               String var7 = pmcIdOf(var6);
               if (var7 == null) {
                  if (var4 == null) {
                     var4 = var6;
                  }
               } else if (var7.equals(var3)) {
                  return var6;
               }
            }
         }

         return var4;
      } else {
         return null;
      }
   }

   public static Zone nearestFor(ServerPlayer var0) {
      String var1 = var0.level().dimension().location().toString();
      FLPVTeam var2 = FLPVTeams.teamOf(var0);
      Zone var3 = null;
      double var4 = Double.MAX_VALUE;
      int var6 = -1;
      String var7 = pmcIdOf(var0);

      for (Zone var9 : FLPVZones.all()) {
         if (var9.type == ZoneType.CRATE_DROP && (var9.dimension == null || var9.dimension.equals(var1))) {
            String var10 = pmcIdOf(var9);
            if (var10 == null || var10.equals(var7)) {
               FLPVTeam var11 = sideOf(var9);
               int var12 = var10 != null ? 2 : (var11 != var2 && var11.isPlayable() ? 0 : 1);
               double[] var13 = circle(var9);
               double var14 = var13[0] - var0.getX();
               double var16 = var13[1] - var0.getZ();
               double var18 = var14 * var14 + var16 * var16;
               if (var3 == null || var12 > var6 || var12 == var6 && var18 < var4) {
                  var3 = var9;
                  var4 = var18;
                  var6 = var12;
               }
            }
         }
      }

      return var3;
   }

   public static boolean markFor(ServerPlayer var0) {
      Zone var1 = nearestFor(var0);
      if (var1 == null) {
         return false;
      } else {
         double[] var2 = circle(var1);
         FLPVApps.send(var0, "nav", 1, var1x -> {
            var1x.writeUtf("Зона сдачи груза", 40);
            var1x.writeDouble(var2[0]);
            var1x.writeDouble(var2[1]);
            var1x.writeInt(900);
         });
         return true;
      }
   }

   public static boolean inZone(Entity var0) {
      return var0 != null
         && !var0.level().isClientSide
         && FLPVZones.hasCrateZone()
         && FLPVZones.crateZoneAt(var0.level().dimension().location().toString(), var0.getX(), var0.getY(), var0.getZ()) != null;
   }

   public static void syncTo(ServerPlayer var0) {
      String var1 = pmcIdOf(var0);
      List<Zone> var2 = FLPVZones.all()
         .stream()
         .filter(var2x -> var2x.type == ZoneType.CRATE_DROP && (pmcIdOf(var2x) == null || var0.hasPermissions(2) || pmcIdOf(var2x).equals(var1)))
         .toList();
      boolean var3 = false;

      for (Zone var5 : var2) {
         if (var5.floorY == Integer.MIN_VALUE && var0.getServer() != null) {
            for (ServerLevel var7 : var0.getServer().getAllLevels()) {
               if (var5.dimension == null || var5.dimension.equals(var7.dimension().location().toString())) {
                  int var8 = (int)Math.floor((var5.minX + var5.maxX) / 2.0);
                  int var9 = (int)Math.floor((var5.minZ + var5.maxZ) / 2.0);
                  if (var7.hasChunk(var8 >> 4, var9 >> 4)) {
                     var5.floorY = var7.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, var8, var9);
                     var3 = true;
                     break;
                  }
               }
            }
         }
      }

      if (var3) {
         FLPVZones.save();
      }

      List<FLPVLoaderJob.DropBox> var10 = FLPVLoaderJob.dropsFor(var0);
      ArrayList<Object[]> var11 = new ArrayList<>(FLPVTrucker.boxesFor(var0));
      var11.addAll(WeedOrders.boxesFor(var0));
      FLPVApps.send(var0, "zn", 1, var3x -> {
         var3x.writeVarInt(Math.min(32, var2.size() + var10.size() + var11.size()));
         int[] var4 = new int[]{32};

         for (Zone var6 : var2) {
            if (var4[0]-- <= 0) {
               break;
            }

            var3x.writeUtf(var6.dimension == null ? "" : var6.dimension, 64);
            var3x.writeDouble(var6.minX);
            var3x.writeDouble(var6.minZ);
            var3x.writeDouble(var6.maxX);
            var3x.writeDouble(var6.maxZ);
            var3x.writeInt(var6.floorY);
         }

         for (FLPVLoaderJob.DropBox var9x : var10) {
            if (var4[0]-- <= 0) {
               break;
            }

            var3x.writeUtf(var9x.dim() == null ? "" : var9x.dim(), 64);
            var3x.writeDouble(var9x.minX());
            var3x.writeDouble(var9x.minZ());
            var3x.writeDouble(var9x.maxX());
            var3x.writeDouble(var9x.maxZ());
            var3x.writeInt(var9x.floorY());
         }

         for (Object[] var10x : var11) {
            if (var4[0]-- <= 0) {
               break;
            }

            var3x.writeUtf(String.valueOf(var10x[0]), 64);
            var3x.writeDouble((Double)var10x[1]);
            var3x.writeDouble((Double)var10x[2]);
            var3x.writeDouble((Double)var10x[3]);
            var3x.writeDouble((Double)var10x[4]);
            var3x.writeInt((Integer)var10x[5]);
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
   public static void login(PlayerLoggedInEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         syncTo(var1);
      }
   }

   @SubscribeEvent
   public static void logout(PlayerLoggedOutEvent var0) {
      INSIDE.remove(var0.getEntity().getUUID());
   }

   @SubscribeEvent
   public static void tick(ServerTickEvent var0) {
      if (var0.phase == Phase.END && var0.getServer().getTickCount() % 20 == 0 && FLPVZones.hasCrateZone()) {
         for (ServerPlayer var2 : var0.getServer().getPlayerList().getPlayers()) {
            boolean var3 = inZone(var2);
            if (var3 && INSIDE.add(var2.getUUID())) {
               FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var2), new FLPVAreaNoticeS2CPacket(1, 3, -1, 0, 0));
            } else if (!var3) {
               INSIDE.remove(var2.getUUID());
            }
         }
      }
   }

   public static void attach(LiteralArgumentBuilder<CommandSourceStack> var0) {
      var0.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                    "cratezone"
                                 )
                                 .requires(var0x -> var0x.hasPermission(2)))
                              .then(
                                 Commands.literal("here")
                                    .then(
                                       ((RequiredArgumentBuilder)Commands.argument("radius", IntegerArgumentType.integer(2, 500))
                                             .executes(
                                                var0x -> here((CommandSourceStack)var0x.getSource(), IntegerArgumentType.getInteger(var0x, "radius"), null)
                                             ))
                                          .then(
                                             Commands.argument("id", StringArgumentType.word())
                                                .executes(
                                                   var0x -> here(
                                                      (CommandSourceStack)var0x.getSource(),
                                                      IntegerArgumentType.getInteger(var0x, "radius"),
                                                      StringArgumentType.getString(var0x, "id")
                                                   )
                                                )
                                          )
                                    )
                              ))
                           .then(FLPVSelection.pos1("/fp cratezone pos2 [id]")))
                        .then(
                           FLPVSelection.pos2(
                              "/fp cratezone",
                              "id",
                              List.of("crates"),
                              false,
                              (var0x, var1, var2, var3) -> Math.min(var1.getY(), var2.getY()) >= -64
                                    && Math.min(var1.getY(), var2.getY()) <= 400
                                 ? create(
                                    var0x,
                                    var3,
                                    Math.min(var1.getX(), var2.getX()),
                                    Math.min(var1.getZ(), var2.getZ()),
                                    Math.max(var1.getX(), var2.getX()) + 1,
                                    Math.max(var1.getZ(), var2.getZ()) + 1,
                                    Math.min(var1.getY(), var2.getY())
                                 )
                                 : fail(var0x, "пол от -64 до 400")
                           )
                        ))
                     .then(
                        Commands.literal("height")
                           .then(
                              ((RequiredArgumentBuilder)Commands.argument("y", IntegerArgumentType.integer(-64, 400))
                                    .executes(var0x -> height((CommandSourceStack)var0x.getSource(), null, IntegerArgumentType.getInteger(var0x, "y"))))
                                 .then(
                                    Commands.argument("id", StringArgumentType.word())
                                       .executes(
                                          var0x -> height(
                                             (CommandSourceStack)var0x.getSource(),
                                             StringArgumentType.getString(var0x, "id"),
                                             IntegerArgumentType.getInteger(var0x, "y")
                                          )
                                       )
                                 )
                           )
                     ))
                  .then(
                     Commands.literal("side")
                        .then(
                           ((RequiredArgumentBuilder)Commands.argument("side", StringArgumentType.word())
                                 .suggests((var0x, var1) -> SharedSuggestionProvider.suggest(List.of("red", "blue", "auto"), var1))
                                 .executes(var0x -> side((CommandSourceStack)var0x.getSource(), null, StringArgumentType.getString(var0x, "side"))))
                              .then(
                                 Commands.argument("id", StringArgumentType.word())
                                    .executes(
                                       var0x -> side(
                                          (CommandSourceStack)var0x.getSource(),
                                          StringArgumentType.getString(var0x, "id"),
                                          StringArgumentType.getString(var0x, "side")
                                       )
                                    )
                              )
                        )
                  ))
               .then(
                  ((LiteralArgumentBuilder)Commands.literal("remove").executes(var0x -> remove((CommandSourceStack)var0x.getSource(), null)))
                     .then(
                        Commands.argument("id", StringArgumentType.word())
                           .executes(var0x -> remove((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "id")))
                     )
               ))
            .then(Commands.literal("list").executes(var0x -> list((CommandSourceStack)var0x.getSource())))
      );
   }

   private static void ok(CommandSourceStack var0, String var1) {
      var0.sendSuccess(() -> Component.literal("§a[Сдача ящиков] " + var1), true);
   }

   private static int fail(CommandSourceStack var0, String var1) {
      var0.sendFailure(Component.literal("§c[Сдача ящиков] " + var1));
      return 0;
   }

   private static int here(CommandSourceStack var0, int var1, String var2) {
      if (!var0.isPlayer()) {
         return fail(var0, "из консоли: /fp cratezone pos1 <x y z>, pos2 <x y z>");
      } else {
         ServerPlayer var3 = var0.getPlayer();
         return create(
            var0, var2, var3.getX() - var1, var3.getZ() - var1, var3.getX() + var1, var3.getZ() + var1, (int)Math.floor(var3.getY() + 0.05)
         );
      }
   }

   private static int create(CommandSourceStack var0, String var1, double var2, double var4, double var6, double var8, int var10) {
      ServerLevel var11 = var0.getLevel();
      String var12 = var1 == null ? "crates" : var1;
      Zone var13 = FLPVZones.get(var12);
      if (var13 != null && var13.type != ZoneType.CRATE_DROP) {
         return fail(var0, "зона «" + var12 + "» уже есть и это не зона сдачи ящиков (/fp zone delete " + var12 + ")");
      } else {
         String var14 = var13 != null && var13.side != null ? var13.side : "";
         Zone var15 = FLPVZones.create(
            var12, ZoneType.CRATE_DROP, var11.dimension().location().toString(), var2, var11.getMinBuildHeight(), var4, var6, var11.getMaxBuildHeight(), var8, var12
         );
         var15.side = var14;
         var15.floorY = var10 != Integer.MIN_VALUE
            ? var10
            : var11.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, (int)Math.floor((var15.minX + var15.maxX) / 2.0), (int)Math.floor((var15.minZ + var15.maxZ) / 2.0));
         FLPVZones.save();
         syncAll(var0.getServer());
         ok(
            var0,
            "зона сдачи «"
               + var12
               + "»: x "
               + (int)var15.minX
               + ".."
               + (int)var15.maxX
               + ", z "
               + (int)var15.minZ
               + ".."
               + (int)var15.maxZ
               + ", пол y = "
               + var15.floorY
               + " (круглая площадка, светится зелёным цилиндром, когда подходишь ближе 10 блоков). Ящик, поставленный здесь (Shift + ПКМ), сдан: взломанный ящик даёт награду, поставка распаковывается в сундуки. Других мест сдачи нет (терминала завода больше нет). Угонку сдаёт её водитель своей стороны — сторона зоны: "
               + sideLabel(sideOf(var15))
               + " (/fp cratezone side <red|blue|auto> "
               + var12
               + ")."
         );
         return 1;
      }
   }

   private static int height(CommandSourceStack var0, String var1, int var2) {
      String var3 = var1 == null ? "crates" : var1;
      Zone var4 = FLPVZones.get(var3);
      if (var4 != null && var4.type == ZoneType.CRATE_DROP) {
         var4.floorY = var2;
         FLPVZones.save();
         syncAll(var0.getServer());
         ok(var0, "зона сдачи «" + var3 + "»: пол теперь на высоте y = " + var2 + ".");
         return 1;
      } else {
         return fail(var0, "зоны сдачи «" + var3 + "» нет");
      }
   }

   private static int side(CommandSourceStack var0, String var1, String var2) {
      String var3 = var1 == null ? "crates" : var1;
      Zone var4 = FLPVZones.get(var3);
      if (var4 != null && var4.type == ZoneType.CRATE_DROP) {
         String var5 = var2 == null ? "" : var2.trim().toLowerCase(Locale.ROOT);
         FLPVTeam var6 = FLPVTeam.parse(var5);
         if (var6.isPlayable()) {
            var4.side = var6.configName();
         } else {
            if (!var5.equals("auto") && !var5.equals("none") && !var5.equals("any") && !var5.equals("авто")) {
               return fail(var0, "сторона: red, blue или auto (по хозяину квадрата)");
            }

            var4.side = "";
         }

         FLPVZones.save();
         FLPVTeam var7 = sideOf(var4);
         ok(
            var0,
            "зона сдачи «"
               + var3
               + "»: "
               + (var4.side.isEmpty() ? "сторона по хозяину квадрата, сейчас — " + sideLabel(var7) : "сторона — " + sideLabel(var7))
               + ". Угонки здесь сдаёт только эта сторона; ящики и поставки принимаются у всех, как раньше."
         );
         return 1;
      } else {
         return fail(var0, "зоны сдачи «" + var3 + "» нет");
      }
   }

   private static String sideLabel(FLPVTeam var0) {
      return var0.isPlayable() ? var0.label() + " (" + var0.configName() + ")" : "нет (квадрат ничей: угонки здесь не сдать)";
   }

   private static int remove(CommandSourceStack var0, String var1) {
      String var2 = var1 == null ? "crates" : var1;
      Zone var3 = FLPVZones.get(var2);
      if (var3 != null && var3.type == ZoneType.CRATE_DROP) {
         FLPVZones.delete(var2);
         syncAll(var0.getServer());
         ok(
            var0,
            "зона сдачи «" + var2 + "» убрана" + (FLPVZones.hasCrateZone() ? "." : ": зон сдачи не осталось, ящики сдать негде (терминала завода больше нет).")
         );
         return 1;
      } else {
         return fail(var0, "зоны сдачи «" + var2 + "» нет");
      }
   }

   private static int list(CommandSourceStack var0) {
      List<Zone> var1 = FLPVZones.all().stream().filter(var0x -> var0x.type == ZoneType.CRATE_DROP).toList();
      if (var1.isEmpty()) {
         return fail(var0, "зон сдачи нет, ящики сдать негде: /fp cratezone here <радиус>");
      } else {
         for (Zone var3 : var1) {
            String var4 = (var3.side != null && !var3.side.isEmpty() ? "сторона: " : "сторона по квадрату: ") + sideLabel(sideOf(var3));
            var0.sendSuccess(
               () -> Component.literal(
                  "§e"
                     + var3.id
                     + " §7x "
                     + (int)var3.minX
                     + ".."
                     + (int)var3.maxX
                     + ", z "
                     + (int)var3.minZ
                     + ".."
                     + (int)var3.maxZ
                     + " §7("
                     + var3.dimension
                     + "), "
                     + var4
               ),
               false
            );
         }

         return var1.size();
      }
   }
}
