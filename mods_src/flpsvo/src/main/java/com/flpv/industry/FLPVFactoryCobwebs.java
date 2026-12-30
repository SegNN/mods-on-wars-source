package com.flpv.industry;

import com.flpv.FLPV;
import com.flpv.data.FLPVTeam;
import com.flpv.data.Zone;
import com.flpv.data.ZoneType;
import com.flpv.server.FLPVTeams;
import com.flpv.server.FLPVWipe;
import com.flpv.server.FLPVZones;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.Tags.Items;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.level.BlockEvent.BreakEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVFactoryCobwebs {
   public static final long NOTICE_AFTER_MS = 5400000L;
   public static final long REMIND_EVERY_MS = 1800000L;
   private static final int CHECK_TICKS = 200;
   private static final int MAX_KEPT = 2048;
   private static final Map<String, FLPVFactoryCobwebs.Watch> WATCH = new HashMap<>();
   private static long testNow = -1L;

   private FLPVFactoryCobwebs() {
   }

   public static synchronized void resetForTests() {
      WATCH.clear();
      testNow = -1L;
   }

   public static synchronized void setNowForTests(long var0) {
      testNow = var0;
   }

   private static long now() {
      return testNow >= 0L ? testNow : System.currentTimeMillis();
   }

   private static FLPVFactoryCobwebs.Watch watch(Zone var0) {
      return WATCH.computeIfAbsent(var0.id.toLowerCase(Locale.ROOT), var0x -> new FLPVFactoryCobwebs.Watch());
   }

   public static synchronized int recount(ServerLevel var0, Zone var1) {
      if (var0 != null && var1 != null) {
         FLPVFactoryCobwebs.Watch var2 = watch(var1);
         int var3 = Mth.floor(var1.minX);
         int var4 = Mth.floor(var1.minY);
         int var5 = Mth.floor(var1.minZ);
         int var6 = Mth.floor(var1.maxX);
         int var7 = Mth.floor(var1.maxY);
         int var8 = Mth.floor(var1.maxZ);

         for (int var9 = var3 >> 4; var9 <= var6 >> 4; var9++) {
            for (int var10 = var5 >> 4; var10 <= var8 >> 4; var10++) {
               LevelChunk var11 = var0.getChunkSource().getChunkNow(var9, var10);
               if (var11 != null) {
                  long var12 = FLPVFactoryCobwebs.ChunkKey.of(var9, var10);
                  ArrayList var14 = new ArrayList();
                  int var15 = 0;
                  LevelChunkSection[] var16 = var11.getSections();

                  for (int var17 = 0; var17 < var16.length; var17++) {
                     LevelChunkSection var18 = var16[var17];
                     if (var18 != null && !var18.hasOnlyAir() && var18.getStates().maybeHas(var0x -> var0x.is(Blocks.COBWEB))) {
                        int var19 = var11.getSectionYFromSectionIndex(var17) << 4;
                        if (var19 + 15 >= var4 && var19 <= var7) {
                           for (int var20 = 0; var20 < 16; var20++) {
                              int var21 = var19 + var20;
                              if (var21 >= var4 && var21 <= var7) {
                                 for (int var22 = 0; var22 < 16; var22++) {
                                    int var23 = (var10 << 4) + var22;
                                    if (var23 >= var5 && var23 <= var8) {
                                       for (int var24 = 0; var24 < 16; var24++) {
                                          int var25 = (var9 << 4) + var24;
                                          if (var25 >= var3 && var25 <= var6 && var18.getBlockState(var24, var20, var22).is(Blocks.COBWEB)) {
                                             var15++;
                                             if (var14.size() < 2048) {
                                                var14.add(new BlockPos(var25, var21, var23));
                                             }
                                          }
                                       }
                                    }
                                 }
                              }
                           }
                        }
                     }
                  }

                  if (var15 > 0) {
                     var2.perChunk.put(var12, var15);
                     var2.positions.put(var12, var14);
                  } else {
                     var2.perChunk.remove(var12);
                     var2.positions.remove(var12);
                  }
               }
            }
         }

         return var2.total();
      } else {
         return 0;
      }
   }

   public static synchronized int known(Zone var0) {
      FLPVFactoryCobwebs.Watch var1 = var0 == null ? null : WATCH.get(var0.id.toLowerCase(Locale.ROOT));
      return var1 == null ? 0 : var1.total();
   }

   public static synchronized BlockPos nearest(Zone var0, double var1, double var3, double var5) {
      FLPVFactoryCobwebs.Watch var7 = var0 == null ? null : WATCH.get(var0.id.toLowerCase(Locale.ROOT));
      if (var7 == null) {
         return null;
      } else {
         BlockPos var8 = null;
         double var9 = Double.MAX_VALUE;

         for (List<BlockPos> var12 : var7.positions.values()) {
            for (BlockPos var14 : var12) {
               double var15 = var14.distToCenterSqr(var1, var3, var5);
               if (var15 < var9) {
                  var9 = var15;
                  var8 = var14;
               }
            }
         }

         return var8;
      }
   }

   public static Zone factoryNear(ServerLevel var0, double var1, double var3, double var5) {
      return FLPVIndustry.zoneNear(var0.dimension().location().toString(), var1, var3, var5, ZoneType.FACTORY);
   }

   public static String closedReason(ServerLevel var0, double var1, double var3, double var5, ServerPlayer var7) {
      Zone var8 = factoryNear(var0, var1, var3, var5);
      if (var8 == null) {
         return null;
      } else {
         int var9 = recount(var0, var8);
         if (var9 <= 0) {
            return null;
         } else {
            StringBuilder var10 = new StringBuilder("Завод не работает: в цехах паутина (осталось ").append(var9).append("). Очистите её — завод заработает.");
            if (var7 != null) {
               BlockPos var11 = nearest(var8, var7.getX(), var7.getY(), var7.getZ());
               if (var11 != null) {
                  int var12 = (int)Math.round(Math.sqrt(var11.distToCenterSqr(var7.getX(), var7.getY(), var7.getZ())));
                  var10.append(" Ближайшая: ")
                     .append(var12)
                     .append(" м (")
                     .append(var11.getX())
                     .append(' ')
                     .append(var11.getY())
                     .append(' ')
                     .append(var11.getZ())
                     .append(").");
               }
            }

            return var10.toString();
         }
      }
   }

   public static synchronized int fill(ServerLevel var0, Zone var1, int var2, Random var3) {
      if (var0 != null && var1 != null && var2 > 0) {
         int var4 = Mth.floor(var1.minX);
         int var5 = Mth.floor(var1.minY);
         int var6 = Mth.floor(var1.minZ);
         int var7 = Mth.floor(var1.maxX);
         int var8 = Mth.floor(var1.maxY);
         int var9 = Mth.floor(var1.maxZ);
         int var10 = 0;

         for (int var11 = 0; var11 < var2 * 60 && var10 < var2; var11++) {
            BlockPos var12 = new BlockPos(var4 + var3.nextInt(var7 - var4 + 1), var5 + var3.nextInt(var8 - var5 + 1), var6 + var3.nextInt(var9 - var6 + 1));
            if (var0.hasChunkAt(var12) && var0.getBlockState(var12).isAir()) {
               boolean var13 = false;

               for (Direction var17 : Direction.values()) {
                  BlockPos var18 = var12.relative(var17);
                  if (var0.getBlockState(var18).isFaceSturdy(var0, var18, var17.getOpposite())) {
                     var13 = true;
                     break;
                  }
               }

               if (var13 && (var0.getBlockState(var12.above()).isFaceSturdy(var0, var12.above(), Direction.DOWN) || countSolidSides(var0, var12) >= 2)) {
                  var0.setBlock(var12, Blocks.COBWEB.defaultBlockState(), 3);
                  var10++;
               }
            }
         }

         recount(var0, var1);
         return var10;
      } else {
         return 0;
      }
   }

   private static int countSolidSides(ServerLevel var0, BlockPos var1) {
      int var2 = 0;

      for (Direction var4 : Plane.HORIZONTAL) {
         BlockPos var5 = var1.relative(var4);
         if (var0.getBlockState(var5).isFaceSturdy(var0, var5, var4.getOpposite())) {
            var2++;
         }
      }

      return var2;
   }

   public static synchronized int clear(ServerLevel var0, Zone var1) {
      recount(var0, var1);
      FLPVFactoryCobwebs.Watch var2 = watch(var1);
      int var3 = 0;

      for (List<BlockPos> var5 : var2.positions.values()) {
         for (BlockPos var7 : var5) {
            if (var0.getBlockState(var7).is(Blocks.COBWEB)) {
               var0.setBlock(var7, Blocks.AIR.defaultBlockState(), 3);
               var3++;
            }
         }
      }

      recount(var0, var1);
      return var3;
   }

   public static LiteralArgumentBuilder<CommandSourceStack> node() {
      return (LiteralArgumentBuilder<CommandSourceStack>)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("cobwebs")
                  .executes(var0 -> info((CommandSourceStack)var0.getSource())))
               .then(Commands.literal("list").executes(var0 -> list((CommandSourceStack)var0.getSource()))))
            .then(Commands.literal("clear").executes(var0 -> {
               CommandSourceStack var1 = (CommandSourceStack)var0.getSource();
               Zone var2 = here(var1);
               if (var2 == null) {
                  return fail(var1);
               } else {
                  int var3 = clear(var1.getLevel(), var2);
                  var1.sendSuccess(() -> Component.literal("§a[Завод] Убрано паутины: " + var3 + " (" + FLPVIndustry.nameOf(var2) + ")."), true);
                  return 1;
               }
            })))
         .then(
            Commands.literal("fill")
               .then(
                  Commands.argument("count", IntegerArgumentType.integer(1, 2000))
                     .executes(
                        var0 -> {
                           CommandSourceStack var1 = (CommandSourceStack)var0.getSource();
                           Zone var2 = here(var1);
                           if (var2 == null) {
                              return fail(var1);
                           } else {
                              int var3 = IntegerArgumentType.getInteger(var0, "count");
                              int var4 = fill(var1.getLevel(), var2, var3, new Random());
                              int var5 = known(var2);
                              var1.sendSuccess(
                                 () -> Component.literal(
                                    "§a[Завод] Развешано паутины: "
                                       + var4
                                       + " из "
                                       + var3
                                       + "; всего в зоне "
                                       + var5
                                       + ". Завод не примет заказы, пока её не уберут."
                                 ),
                                 true
                              );
                              return 1;
                           }
                        }
                     )
               )
         );
   }

   private static Zone here(CommandSourceStack var0) {
      Vec3 var1 = var0.getPosition();
      return factoryNear(var0.getLevel(), var1.x, var1.y, var1.z);
   }

   private static int fail(CommandSourceStack var0) {
      var0.sendFailure(Component.literal("§c[Завод] Встаньте в зону завода (/factoryzone list)."));
      return 0;
   }

   private static int info(CommandSourceStack var0) {
      Zone var1 = here(var0);
      if (var1 == null) {
         return fail(var0);
      } else {
         int var2 = recount(var0.getLevel(), var1);
         Vec3 var3 = var0.getPosition();
         BlockPos var4 = nearest(var1, var3.x, var3.y, var3.z);
         var0.sendSuccess(
            () -> Component.literal(
               var2 == 0
                  ? "§a[Завод] " + FLPVIndustry.nameOf(var1) + ": паутины нет, завод работает."
                  : "§e[Завод] "
                     + FLPVIndustry.nameOf(var1)
                     + ": паутины "
                     + var2
                     + " — завод не работает."
                     + (var4 == null ? "" : " Ближайшая: " + var4.getX() + " " + var4.getY() + " " + var4.getZ() + ".")
            ),
            false
         );
         return 1;
      }
   }

   private static int list(CommandSourceStack var0) {
      StringBuilder var1 = new StringBuilder("§e[Завод] Паутина по зонам завода:");
      int var2 = 0;

      for (Zone var4 : FLPVZones.all()) {
         if (var4.type == ZoneType.FACTORY) {
            ServerLevel var5 = levelOf(var0.getServer(), var4.dimension);
            int var6 = var5 == null ? known(var4) : recount(var5, var4);
            var1.append('\n')
               .append("§7 ")
               .append(var4.id)
               .append(" (")
               .append(FLPVIndustry.nameOf(var4))
               .append("): ")
               .append(var6 == 0 ? "§aчисто" : "§c" + var6);
            var2++;
         }
      }

      if (var2 == 0) {
         var1.append(" зон завода нет.");
      }

      var0.sendSuccess(() -> Component.literal(var1.toString()), false);
      return 1;
   }

   public static boolean breakableHere(LevelAccessor var0, BlockPos var1) {
      if (var0 instanceof ServerLevel var2 && var2.getBlockState(var1).is(Blocks.COBWEB)) {
         String var3 = var2.dimension().location().toString();

         for (Zone var5 : FLPVZones.all()) {
            if (var5.type == ZoneType.FACTORY && var5.contains(var3, var1.getX() + 0.5, var1.getY() + 0.5, var1.getZ() + 0.5)) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public static boolean cutsCobwebs(Player var0) {
      if (var0 == null) {
         return false;
      } else if (var0.isCreative() && var0.hasPermissions(2)) {
         return true;
      } else {
         ItemStack var1 = var0.getMainHandItem();
         return var1.getItem() instanceof ShearsItem || var1.is(Items.SHEARS);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onBroken(BreakEvent var0) {
      if (!var0.isCanceled() && var0.getLevel() instanceof ServerLevel var1 && var0.getState().is(Blocks.COBWEB)) {
         BlockPos var3 = var0.getPos().immutable();
         var1.getServer().execute(() -> {
            String var3x = var1.dimension().location().toString();

            for (Zone var5 : FLPVZones.all()) {
               if (var5.type == ZoneType.FACTORY && var5.contains(var3x, var3.getX() + 0.5, var3.getY() + 0.5, var3.getZ() + 0.5)) {
                  int var6 = recount(var1, var5);
                  if (var0.getPlayer() instanceof ServerPlayer var7 && var6 > 0 && var6 % 5 == 0) {
                     var7.displayClientMessage(Component.literal("§e[Завод] Паутины осталось: " + var6), true);
                  }

                  checkWorks(var1.getServer(), var5, var6);
               }
            }
         });
      }
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END && var0.getServer().getTickCount() % 200 == 0) {
         try {
            tick(var0.getServer());
         } catch (RuntimeException var2) {
            FLPV.LOGGER.warn("Factory cobwebs: {}", var2.toString());
         }
      }
   }

   public static synchronized void tick(MinecraftServer var0) {
      FLPVWipe.Snapshot var1 = FLPVWipe.snapshot();
      long var2 = now();
      boolean var4 = var1.active() && var2 >= var1.startMs() + 5400000L && var2 < var1.endMs();

      for (Zone var6 : FLPVZones.all()) {
         if (var6.type == ZoneType.FACTORY) {
            ServerLevel var7 = levelOf(var0, var6.dimension);
            if (var7 != null) {
               int var8 = recount(var7, var6);
               FLPVFactoryCobwebs.Watch var9 = watch(var6);
               if (var4) {
                  if (var8 > 0) {
                     boolean var10 = var9.noticedForWipe != var1.startMs();
                     if (var10 || var2 - var9.lastNoticeMs >= 1800000L) {
                        var9.noticedForWipe = var1.startMs();
                        var9.lastNoticeMs = var2;
                        var9.dirtyAfterNotice = true;
                        tell(
                           var0,
                           var6,
                           "§c[Завод] "
                              + FLPVIndustry.nameOf(var6)
                              + " не работает: цеха заросли паутиной ("
                              + var8
                              + "). Очистите её — тогда завод заработает и примет заказы."
                        );
                     }
                  } else {
                     checkWorks(var0, var6, 0);
                  }
               }
            }
         }
      }
   }

   private static void checkWorks(MinecraftServer var0, Zone var1, int var2) {
      FLPVFactoryCobwebs.Watch var3 = watch(var1);
      if (var2 == 0 && var3.dirtyAfterNotice) {
         var3.dirtyAfterNotice = false;
         tell(var0, var1, "§a[Завод] Паутина убрана — " + FLPVIndustry.nameOf(var1) + " заработал!");
      }
   }

   private static void tell(MinecraftServer var0, Zone var1, String var2) {
      if (var0 != null) {
         FLPVTeam var3 = FLPVIndustry.sideOf(var1);

         for (ServerPlayer var5 : var0.getPlayerList().getPlayers()) {
            FLPVTeam var6 = FLPVTeams.teamOf(var5);
            if (var6.isPlayable() && (!var3.isPlayable() || var6 == var3)) {
               var5.sendSystemMessage(Component.literal(var2));
            }
         }
      }
   }

   private static ServerLevel levelOf(MinecraftServer var0, String var1) {
      if (var0 == null) {
         return null;
      } else {
         for (ServerLevel var3 : var0.getAllLevels()) {
            if (var3.dimension().location().toString().equals(var1 == null ? "minecraft:overworld" : var1)) {
               return var3;
            }
         }

         return null;
      }
   }

   private static final class ChunkKey {
      static long of(int var0, int var1) {
         return (long)var0 << 32 ^ var1 & 4294967295L;
      }
   }

   private static final class Watch {
      final Map<Long, Integer> perChunk = new HashMap<>();
      final Map<Long, List<BlockPos>> positions = new HashMap<>();
      long noticedForWipe = Long.MIN_VALUE;
      long lastNoticeMs;
      boolean dirtyAfterNotice;

      int total() {
         int var1 = 0;

         for (int var3 : this.perChunk.values()) {
            var1 += var3;
         }

         return var1;
      }
   }
}
