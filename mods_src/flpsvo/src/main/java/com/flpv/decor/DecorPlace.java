package com.flpv.decor;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.GameEvent.Context;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.event.ForgeEventFactory;

public final class DecorPlace {
   private DecorPlace() {
   }

   static int[] anchor(DecorBlock var0, Direction var1, Vec3 var2, int var3, int var4, int var5) {
      boolean var6 = var1.getAxis().isHorizontal();
      double var7 = var2.x * 16.0;
      double var9 = var2.y * 16.0;
      double var11 = var2.z * 16.0;
      int var13 = 0;
      if (var0.wall() && var6) {
         var3 = Math.floorMod((int)var1.toYRot() + 180, 360);
         var13 = var4;
      } else {
         DecorPiece var14 = new DecorPiece(0, var0, 0, 0, 0, var3, 0);
         double[] var15 = new double[3];
         if (!var6) {
            if (var0.wall()) {
               var14.turn(0.0, 0.0, (var0.box(2) + var0.box(5)) / 2.0 - var0.pivot(2), var15);
               var7 -= var15[0];
               var11 -= var15[2];
            }
         } else {
            double var16 = 0.0;

            for (int var18 = 0; var18 < 8; var18++) {
               var14.corner(var18, var15);
               var16 = Math.max(var16, -(var15[0] * var1.getStepX() + var15[2] * var1.getStepZ()));
            }

            var7 += var1.getStepX() * Math.ceil(var16 - 0.01);
            var11 += var1.getStepZ() * Math.ceil(var16 - 0.01);
         }

         if (var1 == Direction.DOWN) {
            var9 = Math.floor(var9 + 0.01 - var0.box(4) + var0.pivot(1));
         } else if (!var6) {
            var9 += var0.pivot(1) - var0.box(1);
         }
      }

      return new int[]{(int)Math.round(var7), (int)Math.round(var9) + var5, (int)Math.round(var11), var3, var13};
   }

   public static DecorPlace.Plan plan(Level var0, Player var1, DecorBlock var2, BlockPos var3, Direction var4, Vec3 var5, int var6, int var7, int var8) {
      if (plant(var0.getBlockState(var3))) {
         while (plant(var0.getBlockState(var3.below()))) {
            var3 = var3.below();
         }

         var5 = new Vec3(var5.x, var3.getY(), var5.z);
         var4 = Direction.UP;
      }

      int[] var9 = anchor(var2, var4, var5, var6, var7, var8);
      BlockPos var10 = own(var2, var4, var9);
      BlockPos var11 = cell(var1x -> usable(var0, var1x), var10, var9);
      if (var11 == null) {
         return new DecorPlace.Plan(var10, piece(var2, var10, var9), "flpv.decor.busy", 0);
      } else {
         DecorPiece var12 = piece(var2, var11, var9);
         if (var0.getBlockEntity(var11) instanceof DecorFreeBlockEntity var13) {
            for (DecorPiece var15 : var13.pieces()) {
               if (var15.same(var12)) {
                  return new DecorPlace.Plan(var11, var12, "flpv.decor.same", 0);
               }
            }
         }

         for (int var16 = 1; var16 < var2.tall(); var16++) {
            BlockPos var19 = new BlockPos(var10.getX(), Math.floorDiv(var9[1] + var16 * 16, 16), var10.getZ());
            BlockState var20 = var0.getBlockState(var19);
            if (!var0.isOutsideBuildHeight(var19) && !var20.canBeReplaced() && !var20.getCollisionShape(var0, var19).isEmpty() && !(var20.getBlock() instanceof DecorFreeBlock)) {
               return new DecorPlace.Plan(var11, var12, "flpv.decor.tall", var2.tall());
            }
         }

         ArrayList var17 = new ArrayList();
         var12.solid(var17);
         return !var17.isEmpty() && !var0.isUnobstructed(null, DecorShape.of(var17, List.of(var12)).move(var11.getX(), var11.getY(), var11.getZ()))
            ? new DecorPlace.Plan(var11, var12, "flpv.decor.stands", 0)
            : new DecorPlace.Plan(var11, var12, null, 0);
      }
   }

   private static DecorPiece piece(DecorBlock var0, BlockPos var1, int[] var2) {
      return new DecorPiece(0, var0, var2[0] - var1.getX() * 16, var2[1] - var1.getY() * 16, var2[2] - var1.getZ() * 16, var2[3], var2[4]);
   }

   static BlockPos own(DecorBlock var0, Direction var1, int[] var2) {
      boolean var3 = var0.wall() && var1.getAxis().isHorizontal();
      return new BlockPos(
         Math.floorDiv(var2[0] - (var3 && var1.getStepX() < 0 ? 1 : 0), 16),
         Math.floorDiv(var2[1], 16),
         Math.floorDiv(var2[2] - (var3 && var1.getStepZ() < 0 ? 1 : 0), 16)
      );
   }

   static BlockPos cell(Predicate<BlockPos> var0, BlockPos var1, int[] var2) {
      if (var0.test(var1)) {
         return var1;
      } else {
         BlockPos var3 = var1.above();
         BlockPos var4 = null;
         if (var0.test(var3)) {
            return var3;
         } else {
            double var5 = Double.MAX_VALUE;

            for (int var7 = -1; var7 <= 1; var7++) {
               for (int var8 = -1; var8 <= 1; var8++) {
                  for (int var9 = -1; var9 <= 1; var9++) {
                     BlockPos var10 = var1.offset(var7, var8, var9);
                     if (var10.getX() >> 4 == var1.getX() >> 4 && var10.getZ() >> 4 == var1.getZ() >> 4 && var0.test(var10)) {
                        double var11 = Mth.square(var10.getX() * 16 + 8 - var2[0])
                           + Mth.square(var10.getY() * 16 + 8 - var2[1])
                           + Mth.square(var10.getZ() * 16 + 8 - var2[2]);
                        if (var11 < var5) {
                           var5 = var11;
                           var4 = var10;
                        }
                     }
                  }
               }
            }

            return var4;
         }
      }
   }

   private static boolean usable(Level var0, BlockPos var1) {
      if (var0.isOutsideBuildHeight(var1)) {
         return false;
      } else {
         BlockState var2 = var0.getBlockState(var1);
         return var2.isAir()
            || plant(var2)
            || var2.getBlock() instanceof DecorFreeBlock && var0.getBlockEntity(var1) instanceof DecorFreeBlockEntity var3 && var3.pieces().size() < 24;
      }
   }

   private static boolean plant(BlockState var0) {
      return var0.getBlock() instanceof BushBlock && var0.canBeReplaced() && var0.getFluidState().isEmpty();
   }

   static InteractionResult use(UseOnContext var0, DecorBlock var1) {
      Level var2 = var0.getLevel();
      Player var3 = var0.getPlayer();
      if (var2.isClientSide) {
         return InteractionResult.SUCCESS;
      } else {
         DecorHands.Want var4 = DecorHands.take(var3);
         DecorPlace.Plan var5 = plan(var2, var3, var1, var0.getClickedPos(), var0.getClickedFace(), var0.getClickLocation(), var4.yaw(), var4.turn(), var4.lift());
         if (var5.why != null) {
            var3.displayClientMessage(Component.translatable(var5.why, new Object[]{var5.arg}), true);
            return InteractionResult.FAIL;
         } else if (var2.mayInteract(var3, var5.cell) && put(var2, var3, var5, var0.getClickedFace())) {
            Vec3 var6 = var5.piece.middle(var5.cell);
            SoundType var7 = var5.piece.look().getSoundType();
            var2.playSound(
               null, var6.x, var6.y, var6.z, var7.getPlaceSound(), SoundSource.BLOCKS, (var7.getVolume() + 1.0F) / 2.0F, var7.getPitch() * 0.8F
            );
            var2.gameEvent(GameEvent.BLOCK_PLACE, var5.cell, Context.of(var3, var2.getBlockState(var5.cell)));
            if (!var3.getAbilities().instabuild) {
               var0.getItemInHand().shrink(1);
            }

            return InteractionResult.CONSUME;
         } else {
            return InteractionResult.FAIL;
         }
      }
   }

   private static boolean put(Level var0, Player var1, DecorPlace.Plan var2, Direction var3) {
      BlockPos var4 = var2.cell;
      if (var0.getBlockEntity(var4) instanceof DecorFreeBlockEntity var13) {
         boolean var15 = var0.captureBlockSnapshots;
         var0.captureBlockSnapshots = false;

         boolean var9;
         try {
            BlockSnapshot var7 = BlockSnapshot.create(var0.dimension(), var0, var4);
            DecorPiece var8 = var13.add(var2.piece);
            if (ForgeEventFactory.onBlockPlace(var1, var7, var3)) {
               var13.remove(var8.id);
               return false;
            }

            var9 = true;
         } finally {
            var0.captureBlockSnapshots = var15;
         }

         return var9;
      } else {
         var0.setBlock(
            var4, (BlockState)((Block)FLPVDecor.FREE.get()).defaultBlockState().setValue(DecorFreeBlock.LIGHT, DecorFreeBlockEntity.light(List.of(var2.piece))), 11
         );
         if (var0.getBlockEntity(var4) instanceof DecorFreeBlockEntity var5) {
            var5.add(var2.piece);
            return true;
         } else {
            return false;
         }
      }
   }

   public record Plan(BlockPos cell, DecorPiece piece, String why, int arg) {
   }
}
