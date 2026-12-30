package com.flpv.item;

import com.flpv.client.guitar.GuitarClient;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

public class GuitarItem extends Item {
   public GuitarItem(Properties var1) {
      super(var1);
   }

   public InteractionResultHolder<ItemStack> use(Level var1, Player var2, InteractionHand var3) {
      ItemStack var4 = var2.getItemInHand(var3);
      if (var3 != InteractionHand.MAIN_HAND) {
         return InteractionResultHolder.pass(var4);
      } else {
         if (var1.isClientSide) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> GuitarClient.open());
         }

         return InteractionResultHolder.consume(var4);
      }
   }

   public boolean shouldCauseReequipAnimation(ItemStack var1, ItemStack var2, boolean var3) {
      return var3 || var1.getItem() != var2.getItem();
   }

   public boolean isEnchantable(ItemStack var1) {
      return false;
   }

   public void appendHoverText(ItemStack var1, @Nullable Level var2, List<Component> var3, TooltipFlag var4) {
      var3.add(Component.translatable("item.flpv.guitar.tooltip").withStyle(ChatFormatting.GRAY));
   }
}
