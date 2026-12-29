package com.irondrone.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.Item.TooltipContext;

public class JetStoreItem extends Item {
    private final String tooltip;

    public JetStoreItem(String tooltip, Properties properties) {
        super(properties);
        this.tooltip = tooltip;
    }

    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        Tooltips.add(lines, this.tooltip);
        if (stack.isDamageableItem()) {
            lines.add(
                Component.translatable("tooltip.irondrone.b8m1.rockets", new Object[]{stack.getMaxDamage() - stack.getDamageValue(), stack.getMaxDamage()})
                    .withStyle(ChatFormatting.DARK_AQUA)
            );
        }
    }

    public boolean isEnchantable(ItemStack stack) {
        return false;
    }
}
