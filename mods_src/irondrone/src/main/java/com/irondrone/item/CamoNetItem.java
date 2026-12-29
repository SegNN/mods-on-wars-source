package com.irondrone.item;

import com.irondrone.entity.Nettable;
import com.irondrone.registry.ModItems;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.level.ItemLike;

public class CamoNetItem extends Item {
    public CamoNetItem(Properties properties) {
        super(properties);
    }

    public static <T extends Entity & Nettable> boolean cover(Player player, T vehicle, ItemStack stack) {
        if (!vehicle.netted() && vehicle.takesNet()) {
            if (!player.level().isClientSide) {
                vehicle.setNetted(true);
                stack.consume(1, player);
                vehicle.level().playSound(null, vehicle.getX(), vehicle.getY() + 1.5, vehicle.getZ(), SoundEvents.WOOL_PLACE, SoundSource.PLAYERS, 1.0F, 0.7F);
                player.displayClientMessage(
                    Component.translatable(vehicle.netBack() ? "message.irondrone.camo_net.waits" : "message.irondrone.camo_net.on"), true
                );
            }

            return true;
        } else {
            return false;
        }
    }

    public static <T extends Entity & Nettable> boolean uncover(Player player, T vehicle) {
        if (!vehicle.netted()) {
            return false;
        } else {
            if (!player.level().isClientSide) {
                vehicle.setNetted(false);
                ItemStack net = new ItemStack((ItemLike)ModItems.CAMO_NET.get());
                if (!player.getAbilities().instabuild && !player.getInventory().add(net)) {
                    player.drop(net, false);
                }

                vehicle.level().playSound(null, vehicle.getX(), vehicle.getY() + 1.5, vehicle.getZ(), SoundEvents.WOOL_BREAK, SoundSource.PLAYERS, 1.0F, 0.8F);
                player.displayClientMessage(Component.translatable("message.irondrone.camo_net.off"), true);
            }

            return true;
        }
    }

    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        for (String line : Component.translatable("tooltip.irondrone.camo_net").getString().split("\n")) {
            tooltip.add(Component.literal(line).withStyle(ChatFormatting.GRAY));
        }
    }
}
