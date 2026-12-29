package com.irondrone.item;

import com.irondrone.entity.HimarsEntity;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.Item.TooltipContext;

public class HimarsPodItem extends Item {
    public final HimarsEntity.Ammo ammo;

    public HimarsPodItem(HimarsEntity.Ammo ammo, Properties properties) {
        super(properties);
        this.ammo = ammo;
    }

    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        Tooltips.add(tooltip, this.getDescriptionId().replaceFirst("^item\\.", "tooltip."));
    }
}
