package com.flpv.optics;

import com.flpv.optics.client.OpticItemExtensions;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.jetbrains.annotations.Nullable;

public final class OpticItem extends Item {
   private static final int LOOK_LIMIT_TICKS = 72000;
   private final OpticKind kind;

   public OpticItem(OpticKind var1) {
      super(new Properties().stacksTo(1));
      this.kind = var1;
   }

   public OpticKind kind() {
      return this.kind;
   }

   public static boolean isLookingThroughBinoculars(Player var0) {
      return var0 != null && var0.isUsingItem() && var0.getUseItem().getItem() instanceof OpticItem var1 && var1.kind == OpticKind.BINOCULARS;
   }

   public int getUseDuration(ItemStack var1) {
      return 72000;
   }

   public UseAnim getUseAnimation(ItemStack var1) {
      return UseAnim.NONE;
   }

   public InteractionResultHolder<ItemStack> use(Level var1, Player var2, InteractionHand var3) {
      var2.playSound(SoundEvents.SPYGLASS_USE, 1.0F, 1.0F);
      var2.awardStat(Stats.ITEM_USED.get(this));
      return ItemUtils.startUsingInstantly(var1, var2, var3);
   }

   public ItemStack finishUsingItem(ItemStack var1, Level var2, LivingEntity var3) {
      var3.playSound(SoundEvents.SPYGLASS_STOP_USING, 1.0F, 1.0F);
      return var1;
   }

   public void releaseUsing(ItemStack var1, Level var2, LivingEntity var3, int var4) {
      var3.playSound(SoundEvents.SPYGLASS_STOP_USING, 1.0F, 1.0F);
   }

   public void appendHoverText(ItemStack var1, @Nullable Level var2, List<Component> var3, TooltipFlag var4) {
      var3.add(Component.translatable("item.flpv." + this.kind.id() + ".look").withStyle(ChatFormatting.GRAY));
      var3.add(Component.translatable("item.flpv." + this.kind.id() + ".use").withStyle(ChatFormatting.DARK_GRAY));
      if (this.kind == OpticKind.BINOCULARS) {
         var3.add(Component.translatable("item.flpv.binoculars.ping").withStyle(ChatFormatting.DARK_GRAY));
      }
   }

   public void initializeClient(Consumer<IClientItemExtensions> var1) {
      var1.accept(OpticItemExtensions.create());
   }
}
