package com.raiiiden.warborn.common.item;

import com.raiiiden.warborn.client.patch.PatchItemRenderer;
import com.raiiiden.warborn.common.patch.PatchItemHelper;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.jetbrains.annotations.Nullable;

public class PatchItem extends Item {
   public PatchItem(Properties properties) {
      super(properties);
   }

   public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
      super.appendHoverText(stack, level, tooltip, flag);
      String patchId = PatchItemHelper.getPatchId(stack);
      if (patchId != null && !patchId.isEmpty()) {
         tooltip.add(Component.translatable("warborn.patch.item_tooltip", new Object[]{patchId}).withStyle(ChatFormatting.GRAY));
      } else {
         tooltip.add(Component.translatable("warborn.patch.item_empty").withStyle(ChatFormatting.DARK_GRAY));
      }
   }

   public boolean isFoil(ItemStack stack) {
      return PatchItemHelper.getPatchId(stack) != null;
   }

   public void initializeClient(Consumer<IClientItemExtensions> consumer) {
      consumer.accept(new IClientItemExtensions() {
         private PatchItemRenderer renderer;

         public BlockEntityWithoutLevelRenderer getCustomRenderer() {
            if (this.renderer == null) {
               this.renderer = PatchItemRenderer.create();
            }

            return this.renderer;
         }
      });
   }
}
