package com.flpv.item;

import com.flpv.ugon.FLPVUgonka;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public class LockpickItem extends Item {
   public LockpickItem(Properties var1) {
      super(var1);
   }

   public InteractionResultHolder<ItemStack> use(Level var1, Player var2, InteractionHand var3) {
      ItemStack var4 = var2.getItemInHand(var3);
      if (!var1.isClientSide && var2 instanceof ServerPlayer var5) {
         Entity var6 = FLPVUgonka.lockedTargetOf(var5);
         if (var6 == null) {
            var5.displayClientMessage(
               Component.literal("§7[Угонка] Отмычкой вскрывают угонки и запертые на ключ машины врага: подойдите и наведитесь на машину (до 3 блоков)."),
               true
            );
            return InteractionResultHolder.pass(var4);
         } else {
            FLPVUgonka.startPick(var5, var6);
            return InteractionResultHolder.consume(var4);
         }
      } else {
         return InteractionResultHolder.pass(var4);
      }
   }

   public boolean isEnchantable(ItemStack var1) {
      return false;
   }

   public void appendHoverText(ItemStack var1, @Nullable Level var2, List<Component> var3, TooltipFlag var4) {
      var3.add(Component.translatable("item.flpv.lockpick.tooltip").withStyle(ChatFormatting.GRAY));
      var3.add(Component.translatable("item.flpv.lockpick.tooltip2").withStyle(ChatFormatting.DARK_GRAY));
      int var5 = var1.getMaxDamage() - var1.getDamageValue();
      var3.add(Component.translatable("item.flpv.lockpick.uses", new Object[]{var5}).withStyle(var5 <= 1 ? ChatFormatting.RED : ChatFormatting.GOLD));
   }
}
