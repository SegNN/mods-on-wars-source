package com.flpv.pvd;

import com.flpv.block.FLPVBlocks;
import com.flpv.block.TrenchDirtBlock;
import com.flpv.contracts.FLPVJobUnits;
import com.flpv.data.Zone;
import com.flpv.economy.FLPVFractureArmor;
import com.flpv.housing.FLPVHousing;
import com.flpv.org.FLPVPmcZones;
import com.flpv.server.FLPVAreas;
import com.flpv.server.FLPVBuild;
import com.flpv.server.FLPVZones;
import com.flpv.supplier.FLPVGrid;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.BlockEvent.BreakEvent;

public final class FLPVTrench {
   public static final int DIG_TICKS = 80;
   public static final int SNOW_TICKS = 20;
   public static final int MAX_DEPTH = 3;
   public static final double REACH = 4.5;
   private static final Map<UUID, FLPVTrench.Dig> DIGS = new HashMap<>();

   private FLPVTrench() {
   }

   public static boolean diggable(BlockState var0) {
      return var0.is(Blocks.DIRT)
         || var0.is(Blocks.COARSE_DIRT)
         || var0.is(Blocks.GRASS_BLOCK)
         || var0.is(Blocks.PODZOL)
         || var0.is(Blocks.ROOTED_DIRT)
         || var0.is(Blocks.MYCELIUM)
         || var0.is(Blocks.DIRT_PATH)
         || var0.is(Blocks.FARMLAND)
         || var0.is(Blocks.MUD)
         || var0.is((Block)FLPVBlocks.TRENCH_DIRT.get());
   }

   private static boolean snow(BlockState var0) {
      return var0.is(Blocks.SNOW) || var0.is(Blocks.POWDER_SNOW);
   }

   private static boolean anySnow(BlockState var0) {
      return var0.is(Blocks.SNOW) || var0.is(Blocks.POWDER_SNOW) || var0.is(Blocks.SNOW_BLOCK);
   }

   public static BlockPos snowTarget(Level var0, Player var1) {
      Vec3 var2 = var1.getEyePosition();
      BlockHitResult var3 = var0.clip(
         new ClipContext(var2, var2.add(var1.getViewVector(1.0F).scale(4.5)), net.minecraft.world.level.ClipContext.Block.OUTLINE, Fluid.NONE, var1)
      );
      if (var3.getType() != Type.BLOCK) {
         return null;
      } else {
         BlockPos var4 = var3.getBlockPos();
         if (anySnow(var0.getBlockState(var4))) {
            return var4.immutable();
         } else {
            return anySnow(var0.getBlockState(var4.above())) ? var4.above().immutable() : null;
         }
      }
   }

   static int clearSnow(ServerLevel var0, BlockPos var1) {
      int var2 = 0;

      for (int var3 = -1; var3 <= 1; var3++) {
         for (int var4 = -1; var4 <= 1; var4++) {
            for (int var5 = -1; var5 <= 1; var5++) {
               BlockPos var6 = var1.offset(var3, var5, var4);
               if (var0.getChunkSource().getChunkNow(var6.getX() >> 4, var6.getZ() >> 4) != null && anySnow(var0.getBlockState(var6))) {
                  var0.setBlock(var6, Blocks.AIR.defaultBlockState(), 3);
                  var2++;
               }
            }
         }
      }

      if (var2 > 0) {
         var0.playSound(null, var1, SoundEvents.SNOW_BREAK, SoundSource.PLAYERS, 1.0F, 0.9F);
         var0.levelEvent(2001, var1, Block.getId(Blocks.SNOW.defaultBlockState()));
      }

      return var2;
   }

   public static BlockPos target(Level var0, Player var1) {
      Vec3 var2 = var1.getEyePosition();
      Vec3 var3 = var2.add(var1.getViewVector(1.0F).scale(4.5));
      BlockHitResult var4 = var0.clip(new ClipContext(var2, var3, net.minecraft.world.level.ClipContext.Block.OUTLINE, Fluid.NONE, var1));
      if (var4.getType() != Type.BLOCK) {
         return null;
      } else {
         BlockPos var5 = var4.getBlockPos();
         if (snow(var0.getBlockState(var5))) {
            var5 = var5.below();
         }

         return diggable(var0.getBlockState(var5)) ? var5.immutable() : null;
      }
   }

   public static String zoneBlock(ServerLevel var0, BlockPos var1) {
      double var2 = var1.getX() + 0.5;
      double var4 = var1.getY();
      double var6 = var1.getZ() + 0.5;
      String var8 = var0.dimension().location().toString();
      if (!FLPVGrid.inside(var2, var6)) {
         return "Окопы копают только в квадратах карты";
      } else {
         for (Zone var10 : FLPVZones.all()) {
            if ((var10.dimension == null || var10.dimension.equals(var8))
               && var2 >= var10.minX
               && var2 <= var10.maxX + 1.0
               && var6 >= var10.minZ
               && var6 <= var10.maxZ + 1.0) {
               return "Здесь зона «" + (var10.name != null && !var10.name.isBlank() ? var10.name : var10.type.label()) + "»: окопы только вне зон";
            }
         }

         if (FLPVAreas.at(var8, var2, var4, var6) != null) {
            return "Здесь база или КПП: окопы только вне зон";
         } else if (FLPVPmcZones.inAnyBase(var8, var2, var4, var6)) {
            return "Здесь зона ЧВК: окопы только вне зон";
         } else {
            return FLPVHousing.at(var0, var1) != null ? "Здесь жилая зона: окопы только вне зон" : null;
         }
      }
   }

   public static void tick(ServerPlayer var0, int var1) {
      boolean var2 = FLPVFractureArmor.trenchAllowed(var0);
      if (var2 && FLPVBuild.isConstructing(var0)) {
         DIGS.remove(var0.getUUID());
      } else {
         BlockPos var3 = snowTarget(var0.level(), var0);
         if (var3 != null) {
            FLPVTrench.Dig var9 = DIGS.get(var0.getUUID());
            if (var9 != null && var9.pos.equals(var3) && var1 >= var9.start) {
               if (var1 - var9.start >= 20) {
                  FLPVJobUnits.task(var0, FLPVJobUnits.Job.SNOW, clearSnow(var0.serverLevel(), var3));
                  DIGS.remove(var0.getUUID());
               }
            } else {
               DIGS.put(var0.getUUID(), new FLPVTrench.Dig(var3, var1));
            }
         } else if (!var2) {
            DIGS.remove(var0.getUUID());
         } else {
            BlockPos var4 = target(var0.level(), var0);
            FLPVTrench.Dig var5 = DIGS.get(var0.getUUID());
            if (var4 == null) {
               DIGS.remove(var0.getUUID());
               if (var1 % 40 == 1) {
                  var0.displayClientMessage(Component.literal("§cЛопатой копают землю: дёрн, землю, грязь (не камень и не песок)."), true);
               }
            } else {
               if (var5 == null || !var5.pos.equals(var4) || var1 < var5.start) {
                  String var6 = zoneBlock(var0.serverLevel(), var4);
                  if (var6 != null) {
                     DIGS.remove(var0.getUUID());
                     var0.displayClientMessage(Component.literal("§c" + var6), true);
                     var0.stopUsingItem();
                     return;
                  }

                  var5 = new FLPVTrench.Dig(var4, var1);
                  DIGS.put(var0.getUUID(), var5);
               }

               int var10 = var1 - var5.start;
               ServerLevel var7 = var0.serverLevel();
               if (var10 > 0 && var10 % 46 == 30) {
                  var7.playSound(null, var4, SoundEvents.ROOTED_DIRT_BREAK, SoundSource.PLAYERS, 0.8F, 0.85F + var7.random.nextFloat() * 0.2F);
                  var7.levelEvent(2001, var4, Block.getId(var7.getBlockState(var4)));
               }

               if (var10 >= 80) {
                  DIGS.put(var0.getUUID(), new FLPVTrench.Dig(var4, var1));
                  String var8 = digQuarter(var0, var7, var4);
                  if (var8 != null) {
                     var0.displayClientMessage(Component.literal("§c" + var8), true);
                  }
               }
            }
         }
      }
   }

   public static void stop(ServerPlayer var0) {
      DIGS.remove(var0.getUUID());
   }

   static String digQuarter(ServerPlayer var0, ServerLevel var1, BlockPos var2) {
      BlockState var3 = var1.getBlockState(var2);
      if (!diggable(var3)) {
         return "Здесь не земля.";
      } else {
         int var4 = FLPVTrench.TrenchData.get(var1).ground(var1, var2);
         if (var2.getY() < var4 - 2) {
            return "Окоп не глубже 3 блоков.";
         } else if (FLPVBuild.isStructureCollisionPosition(var1, var2.above())) {
            return "Под постройкой копать нельзя.";
         } else {
            BreakEvent var5 = new BreakEvent(var1, var2, var3, var0);
            if (MinecraftForge.EVENT_BUS.post(var5)) {
               return "Здесь копать нельзя.";
            } else {
               BlockState var6 = var1.getBlockState(var2.above());
               if (snow(var6)) {
                  var1.setBlock(var2.above(), Blocks.AIR.defaultBlockState(), 3);
               }

               if (var3.is((Block)FLPVBlocks.TRENCH_DIRT.get())) {
                  int var7 = (Integer)var3.getValue(TrenchDirtBlock.LAYERS);
                  var1.setBlock(var2, var7 <= 1 ? Blocks.AIR.defaultBlockState() : (BlockState)var3.setValue(TrenchDirtBlock.LAYERS, var7 - 1), 3);
               } else {
                  var1.setBlock(var2, ((Block)FLPVBlocks.TRENCH_DIRT.get()).defaultBlockState(), 3);
               }

               var1.playSound(null, var2, SoundEvents.SHOVEL_FLATTEN, SoundSource.PLAYERS, 1.0F, 0.8F);
               var1.levelEvent(2001, var2, Block.getId(var3));
               return null;
            }
         }
      }
   }

   private record Dig(BlockPos pos, int start) {
   }

   public static final class TrenchData extends SavedData {
      private static final String NAME = "flpv_trenches";
      private final Long2IntOpenHashMap ground = new Long2IntOpenHashMap();

      static FLPVTrench.TrenchData get(ServerLevel var0) {
         return (FLPVTrench.TrenchData)var0.getDataStorage().computeIfAbsent(FLPVTrench.TrenchData::load, FLPVTrench.TrenchData::new, "flpv_trenches");
      }

      int ground(ServerLevel var1, BlockPos var2) {
         long var3 = ChunkPos.asLong(var2.getX(), var2.getZ());
         if (this.ground.containsKey(var3)) {
            return this.ground.get(var3);
         } else {
            int var5 = var1.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, var2.getX(), var2.getZ()) - 1;
            MutableBlockPos var6 = new MutableBlockPos(var2.getX(), var5, var2.getZ());

            for (int var7 = 0; var7 < 4 && var5 > var2.getY(); var7++) {
               BlockState var8 = var1.getBlockState(var6.setY(var5));
               if (!var8.isAir() && !FLPVTrench.snow(var8) && !var8.canBeReplaced()) {
                  break;
               }

               var5--;
            }

            this.ground.put(var3, var5);
            this.setDirty();
            return var5;
         }
      }

      static FLPVTrench.TrenchData load(CompoundTag var0) {
         FLPVTrench.TrenchData var1 = new FLPVTrench.TrenchData();
         long[] var2 = var0.getLongArray("k");
         int[] var3 = var0.getIntArray("y");

         for (int var4 = 0; var4 < Math.min(var2.length, var3.length); var4++) {
            var1.ground.put(var2[var4], var3[var4]);
         }

         return var1;
      }

      public CompoundTag save(CompoundTag var1) {
         long[] var2 = this.ground.keySet().toLongArray();
         int[] var3 = new int[var2.length];

         for (int var4 = 0; var4 < var2.length; var4++) {
            var3[var4] = this.ground.get(var2[var4]);
         }

         var1.putLongArray("k", var2);
         var1.putIntArray("y", var3);
         return var1;
      }
   }
}
