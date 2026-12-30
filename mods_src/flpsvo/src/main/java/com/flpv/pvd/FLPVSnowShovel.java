package com.flpv.pvd;

import com.flpv.contracts.FLPVJobUnits;
import com.flpv.item.FLPVShovelItem;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVSnowShovel {
   public static final String TAG = "flpv_snow";
   private static final Map<UUID, Long> LAST = new HashMap<>();

   private FLPVSnowShovel() {
   }

   public static boolean isSnowShovel(ItemStack var0) {
      return var0.getItem() instanceof ShovelItem && !(var0.getItem() instanceof FLPVShovelItem);
   }

   private static boolean snow(BlockState var0) {
      return var0.is(Blocks.SNOW) || var0.is(Blocks.SNOW_BLOCK) || var0.is(Blocks.POWDER_SNOW);
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST,
      receiveCanceled = true
   )
   public static void onRightClickBlock(RightClickBlock var0) {
      if (var0.getEntity() instanceof ServerPlayer var1 && var0.getHand() == InteractionHand.MAIN_HAND) {
         ItemStack var14 = var1.getMainHandItem();
         if (isSnowShovel(var14)) {
            ServerLevel var3 = var1.serverLevel();
            BlockPos var4 = var0.getPos();
            BlockPos var5 = snow(var3.getBlockState(var4)) ? var4 : var4.above();
            if (snow(var3.getBlockState(var5))) {
               var0.setCanceled(true);
               long var6 = var3.getGameTime();
               Long var8 = LAST.get(var1.getUUID());
               if (var8 == null || var6 - var8 >= 10L) {
                  LAST.put(var1.getUUID(), var6);
                  int var9 = 0;

                  for (int var10 = -1; var10 <= 1; var10++) {
                     for (int var11 = -1; var11 <= 1; var11++) {
                        for (int var12 = -1; var12 <= 1; var12++) {
                           BlockPos var13 = var5.offset(var10, var12, var11);
                           if (var3.getChunkSource().getChunkNow(var13.getX() >> 4, var13.getZ() >> 4) != null && snow(var3.getBlockState(var13))) {
                              var3.setBlock(var13, Blocks.AIR.defaultBlockState(), 3);
                              var9++;
                           }
                        }
                     }
                  }

                  if (var9 != 0) {
                     FLPVJobUnits.task(var1, FLPVJobUnits.Job.SNOW, var9);
                     var3.playSound(null, var5, SoundEvents.SNOW_BREAK, SoundSource.BLOCKS, 1.0F, 0.9F);
                     var3.levelEvent(2001, var5, Block.getId(Blocks.SNOW.defaultBlockState()));
                     var14.hurtAndBreak(1, var1, var0x -> var0x.broadcastBreakEvent(InteractionHand.MAIN_HAND));
                     var1.swing(InteractionHand.MAIN_HAND, true);
                     if (var8 == null) {
                        var1.displayClientMessage(Component.literal("§b[Снег] ПКМ по снегу: лопата расчищает пятно 3×3."), true);
                     }
                  }
               }
            }
         }
      }
   }
}
