package ivf.forge.vehicle;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;

public final class Welder extends Item {
   public static final int CHARGE = 600;

   public Welder(Properties properties) {
      super(properties.durability(600));
   }

   public static boolean is(ItemStack stack) {
      return stack.getItem() instanceof Welder;
   }

   public boolean isEnchantable(ItemStack stack) {
      return false;
   }

   public boolean isBookEnchantable(ItemStack stack, ItemStack book) {
      return false;
   }

   public boolean isValidRepairItem(ItemStack stack, ItemStack repair) {
      return false;
   }

   public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
      lines.add(Component.translatable("item.ivf.welder.help").withStyle(ChatFormatting.GRAY));
      lines.add(Component.translatable("item.ivf.welder.charge", new Object[]{(stack.getMaxDamage() - stack.getDamageValue() + 19) / 20}).withStyle(ChatFormatting.GOLD));
   }
}
