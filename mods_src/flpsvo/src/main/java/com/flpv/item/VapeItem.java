package com.flpv.item;

import com.flpv.face.FLPVFace;
import com.flpv.face.SmokeKind;
import com.flpv.knock.FLPVKnockState;
import com.flpv.kpz.FLPVKpz;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;

public class VapeItem extends Item {
   public static final int CHARGES = 10;

   public VapeItem(Properties var1) {
      super(var1);
   }

   public InteractionResultHolder<ItemStack> use(Level var1, Player var2, InteractionHand var3) {
      ItemStack var4 = var2.getItemInHand(var3);
      if (!(!var1.isClientSide && var2 instanceof ServerPlayer var5) || FLPVFace.isVaping(var5)) {
         return InteractionResultHolder.pass(var4);
      } else if (FLPVFace.isLit(var5)) {
         var5.displayClientMessage(Component.literal("Сначала докури"), true);
         return InteractionResultHolder.pass(var4);
      } else if (!FLPVKpz.handsTied(var5) && !FLPVKnockState.isKnocked(var5.getUUID())) {
         boolean var6 = false;
         if (var4.getDamageValue() >= 10 && !var5.getAbilities().instabuild) {
            if (!takeNicotine(var5)) {
               var5.displayClientMessage(Component.literal("Вейп пустой: нужен флакон никотина, его делают на столе из табака"), true);
               return InteractionResultHolder.pass(var4);
            }

            var4.setDamageValue(0);
            var6 = true;
            var1.playSound(null, var5.getX(), var5.getEyeY(), var5.getZ(), SoundEvents.BOTTLE_EMPTY, SoundSource.PLAYERS, 0.4F, 1.5F);
         }

         if (!var5.getAbilities().instabuild) {
            var4.setDamageValue(var4.getDamageValue() + 1);
         }

         FLPVFace.light(var5, SmokeKind.VAPE);
         var1.playSound(null, var5.getX(), var5.getEyeY(), var5.getZ(), SoundEvents.COMPARATOR_CLICK, SoundSource.PLAYERS, 0.25F, 1.9F);
         var5.displayClientMessage(Component.literal((var6 ? "Вейп заправлен. " : "") + "Зажми ПКМ: затяжка · зарядов " + (10 - var4.getDamageValue()) + "/10"), true);
         return InteractionResultHolder.pass(var4);
      } else {
         return InteractionResultHolder.pass(var4);
      }
   }

   private static boolean takeNicotine(ServerPlayer var0) {
      for (ItemStack var2 : var0.getInventory().items) {
         if (var2.is((Item)FLPVItems.NICOTINE.get())) {
            var2.shrink(1);
            return true;
         }
      }

      return false;
   }

   public boolean shouldCauseReequipAnimation(ItemStack var1, ItemStack var2, boolean var3) {
      return var3 || var1.getItem() != var2.getItem();
   }

   public boolean isEnchantable(ItemStack var1) {
      return false;
   }

   public int getBarColor(ItemStack var1) {
      return 12159566;
   }

   public void appendHoverText(ItemStack var1, @Nullable Level var2, List<Component> var3, TooltipFlag var4) {
      var3.add(Component.translatable("item.flpv.vape.tooltip").withStyle(ChatFormatting.GRAY));
      var3.add(Component.translatable("item.flpv.vape.tooltip2", new Object[]{10 - var1.getDamageValue(), 10}).withStyle(ChatFormatting.DARK_GRAY));
   }
}
