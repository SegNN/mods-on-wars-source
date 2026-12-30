package com.flpv.weed;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public class WeedBucketItem extends WeedGeoItem {
   public static final String TAG = "Soil";
   public static final int POUR_ENOUGH = 60;

   public WeedBucketItem(Properties var1) {
      super(var1, "weed_bucket", shownWhen("Soil", "soil"));
   }

   public static boolean full(ItemStack var0) {
      return var0.hasTag() && var0.getTag().getBoolean("Soil");
   }

   public InteractionResult useOn(UseOnContext var1) {
      Level var2 = var1.getLevel();
      BlockPos var3 = var1.getClickedPos();
      BlockState var4 = var2.getBlockState(var3);
      ItemStack var5 = var1.getItemInHand();
      Player var6 = var1.getPlayer();
      boolean var7 = full(var5);
      if (var7 || !var4.is(Blocks.SAND) && !var4.is(Blocks.RED_SAND) && !var4.is(BlockTags.DIRT)) {
         if (!(var4.getBlock() instanceof WeedPotBlock)) {
            return InteractionResult.PASS;
         } else if (var2.isClientSide) {
            return InteractionResult.SUCCESS;
         } else if (!var7) {
            WeedNotes.bad(var6, this, "ВЕДРО ПУСТОЕ", "Сначала набери земли", "ПКМ ведром по земле или песку");
            return InteractionResult.CONSUME;
         } else if (pourRefusal(var6, var4) != null) {
            return InteractionResult.CONSUME;
         } else {
            if (var6 instanceof ServerPlayer var8) {
               WeedFarm.beginPour(var8, var3);
            }

            return InteractionResult.CONSUME;
         }
      } else {
         if (!var2.isClientSide) {
            var5.getOrCreateTag().putBoolean("Soil", true);
            var2.playSound(null, var3, var4.getSoundType().getBreakSound(), SoundSource.PLAYERS, 1.0F, 0.9F);
         }

         return InteractionResult.sidedSuccess(var2.isClientSide);
      }
   }

   static String pourRefusal(Player var0, BlockState var1) {
      if (!(var1.getBlock() instanceof WeedPotBlock)) {
         return "Это не горшок";
      } else {
         int var2 = (Integer)var1.getValue(WeedPotBlock.SOIL);
         if (var2 == 3) {
            WeedNotes.bad(var0, var1.getBlock().asItem(), "ЗЕМЛЯ ОТРАВЛЕНА", "Сначала высыпь её на улице", "ПКМ — поднять горшок, ЛКМ на улице — высыпать");
            return "poison";
         } else if (var2 >= 2) {
            WeedNotes.bad(var0, var1.getBlock().asItem(), "ГОРШОК ПОЛОН", "Больше земли не нужно", "ПКМ лейкой — пролить землю");
            return "full";
         } else {
            return null;
         }
      }
   }

   static void poured(ServerPlayer var0, BlockPos var1, int var2) {
      Level var3 = var0.level();
      BlockState var4 = var3.getBlockState(var1);
      ItemStack var5 = var0.getMainHandItem();
      if (var5.getItem() instanceof WeedBucketItem var6 && full(var5) && pourRefusal(var0, var4) == null) {
         var5.getTag().remove("Soil");
         if (var5.getTag().isEmpty()) {
            var5.setTag(null);
         }

         if (var2 < 60) {
            var3.playSound(null, var1, SoundEvents.GRAVEL_BREAK, SoundSource.BLOCKS, 0.8F, 0.8F);
         } else {
            int var8 = (Integer)var4.getValue(WeedPotBlock.SOIL);
            var3.setBlock(var1, (BlockState)var4.setValue(WeedPotBlock.SOIL, var8 + 1), 3);
            var3.playSound(null, var1, SoundEvents.ROOTED_DIRT_PLACE, SoundSource.BLOCKS, 1.0F, 1.0F);
         }
      }
   }
}
