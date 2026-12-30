package com.flpv.inbound.item;

import com.flpv.inbound.launcher.LauncherLinks;
import com.flpv.inbound.net.ClientHooks;
import com.flpv.inbound.registry.ModDataComponents;
import com.flpv.inbound.strike.Loadout;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;

public class DesignatorItem extends Item {
   public DesignatorItem(Properties var1) {
      super(var1.stacksTo(1));
   }

   public static Loadout loadout(ItemStack var0) {
      return ModDataComponents.loadout(var0);
   }

   public InteractionResultHolder<ItemStack> use(Level var1, Player var2, InteractionHand var3) {
      ItemStack var4 = var2.getItemInHand(var3);
      if (!var2.isShiftKeyDown()) {
         if (var1.isClientSide) {
            ClientHooks.get().openRemote();
         }

         return InteractionResultHolder.sidedSuccess(var4, var1.isClientSide);
      } else {
         var2.playSound(SoundEvents.SPYGLASS_USE, 1.0F, 1.0F);
         var2.startUsingItem(var3);
         return InteractionResultHolder.consume(var4);
      }
   }

   public int getUseDuration(ItemStack var1) {
      return 72000;
   }

   public UseAnim getUseAnimation(ItemStack var1) {
      return UseAnim.SPYGLASS;
   }

   public void releaseUsing(ItemStack var1, Level var2, LivingEntity var3, int var4) {
      var3.playSound(SoundEvents.SPYGLASS_STOP_USING, 1.0F, 1.0F);
   }

   public void appendHoverText(ItemStack var1, Level var2, List<Component> var3, TooltipFlag var4) {
      Loadout var5 = loadout(var1);
      var3.add(
         Component.translatable("item.flpv.strike_designator.loadout", new Object[]{var5.displayName(), var5.count(), var5.spread()})
            .withStyle(ChatFormatting.GOLD)
      );
      var3.add(Component.translatable("item.flpv.strike_designator.hint.scope").withStyle(ChatFormatting.GRAY));
      var3.add(Component.translatable("item.flpv.strike_designator.hint.fire").withStyle(ChatFormatting.GRAY));
      var3.add(Component.translatable("item.flpv.strike_designator.hint.menu").withStyle(ChatFormatting.GRAY));
      int var6 = LauncherLinks.of(var1).size();
      var3.add(
         var6 > 0
            ? Component.translatable("item.flpv.strike_designator.launchers", new Object[]{var6}).withStyle(ChatFormatting.GOLD)
            : Component.translatable("item.flpv.strike_designator.hint.link").withStyle(ChatFormatting.GRAY)
      );
   }
}
