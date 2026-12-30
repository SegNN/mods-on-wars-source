package com.flpv.weed;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;

public class WeedWateringCanItem extends WeedGeoItem {
   public static final String TAG = "Filled";

   public WeedWateringCanItem(Properties var1) {
      super(var1, "weed_watering_can", shownWhen("Filled", "water"));
   }

   public static boolean full(ItemStack var0) {
      return var0.hasTag() && var0.getTag().getBoolean("Filled");
   }

   private static void setFull(ItemStack var0, boolean var1) {
      if (var1) {
         var0.getOrCreateTag().putBoolean("Filled", true);
      } else if (var0.hasTag()) {
         var0.getTag().remove("Filled");
         if (var0.getTag().isEmpty()) {
            var0.setTag(null);
         }
      }
   }

   public InteractionResult useOn(UseOnContext var1) {
      Level var2 = var1.getLevel();
      BlockPos var3 = var1.getClickedPos();
      BlockState var4 = var2.getBlockState(var3);
      if (!(var4.getBlock() instanceof WeedPotBlock)) {
         return InteractionResult.PASS;
      } else if (var2.isClientSide) {
         return InteractionResult.SUCCESS;
      } else {
         Player var5 = var1.getPlayer();
         ItemStack var6 = var1.getItemInHand();
         if (!full(var6)) {
            WeedNotes.bad(var5, this, "ЛЕЙКА ПУСТАЯ", "Сначала набери воды", "ПКМ лейкой по воде");
            return InteractionResult.CONSUME;
         } else {
            String var7 = WeedFarm.waterRefusal(var4);
            if (var7 != null) {
               WeedNotes.bad(var5, this, "НЕ ПОЛИТЬ", var7, "");
            } else if (var5 instanceof ServerPlayer var8) {
               WeedFarm.beginWater(var8, var3);
            }

            return InteractionResult.CONSUME;
         }
      }
   }

   static void watered(ServerPlayer var0, BlockPos var1, boolean var2, boolean var3) {
      Level var4 = var0.level();
      BlockState var5 = var4.getBlockState(var1);
      ItemStack var6 = var0.getMainHandItem();
      if (var6.getItem() instanceof WeedWateringCanItem var7 && full(var6) && WeedFarm.waterRefusal(var5) == null) {
         if (var2 || var3) {
            setFull(var6, false);
            if (var2) {
               WeedFarm.water(var4, var1, var5);
            }
         }
      }
   }

   public InteractionResultHolder<ItemStack> use(Level var1, Player var2, InteractionHand var3) {
      ItemStack var4 = var2.getItemInHand(var3);
      if (full(var4)) {
         return InteractionResultHolder.pass(var4);
      } else {
         BlockHitResult var5 = getPlayerPOVHitResult(var1, var2, Fluid.SOURCE_ONLY);
         if (var5.getType() == Type.BLOCK && var1.getFluidState(var5.getBlockPos()).is(FluidTags.WATER)) {
            if (!var1.isClientSide && var2 instanceof ServerPlayer) {
               setFull(var4, true);
               var1.playSound(null, var5.getBlockPos(), SoundEvents.BUCKET_FILL, SoundSource.PLAYERS, 0.8F, 1.2F);
            }

            return InteractionResultHolder.sidedSuccess(var4, var1.isClientSide);
         } else {
            return InteractionResultHolder.pass(var4);
         }
      }
   }
}
