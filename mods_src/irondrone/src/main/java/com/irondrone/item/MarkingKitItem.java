package com.irondrone.item;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.Item.TooltipContext;
import net.neoforged.neoforge.entity.PartEntity;

public class MarkingKitItem extends Item {
    public static final double REACH = 16.0;

    public static boolean inReach(Player player, Entity target) {
        if (player.distanceToSqr(target) <= 256.0) {
            return true;
        } else {
            if (target.isMultipartEntity() && target.getParts() != null) {
                for (PartEntity<?> part : target.getParts()) {
                    if (part.distanceToSqr(player) <= 256.0) {
                        return true;
                    }
                }
            }

            return false;
        }
    }

    public MarkingKitItem(Properties properties) {
        super(properties);
    }

    public static boolean equipped(Player player) {
        return Carried.has(player, MarkingKitItem.class);
    }

    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        Tooltips.add(tooltip, "tooltip.irondrone.marking_kit");
    }
}
