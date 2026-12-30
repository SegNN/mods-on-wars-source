package ivf.forge.vehicle;

import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;

public final class TowRopeItem extends Item {
   public TowRopeItem(Properties properties) {
      super(properties);
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (!player.isShiftKeyDown()) {
         return InteractionResultHolder.pass(stack);
      } else {
         if (!level.isClientSide && player instanceof ServerPlayer p) {
            TowRopes.forget(p);
         }

         return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
      }
   }

   public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
      lines.add(Component.translatable("tooltip.ivf.tow_rope", new Object[]{String.format(Locale.ROOT, "%.1f", 5.5)}).withStyle(ChatFormatting.GRAY));
      lines.add(Component.translatable("tooltip.ivf.tow_rope.off").withStyle(ChatFormatting.GRAY));
   }
}
