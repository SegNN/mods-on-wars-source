package com.example.remotec4.item;

import com.example.remotec4.entity.C4ChargeEntity;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class C4ChargeItem extends Item {
    public C4ChargeItem(Properties properties) {
        super(properties);
    }

    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        if (Screen.hasShiftDown()) {
            tooltip.add(Component.translatable("tooltip.allah.c4_usage_1").withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable("tooltip.allah.c4_usage_2").withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable("tooltip.allah.c4_usage_3").withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.add(Component.translatable("tooltip.allah.hold_shift").withStyle(ChatFormatting.GRAY));
        }
    }

    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            C4ChargeEntity c4 = new C4ChargeEntity(level, player);
            Vec3 look = player.getLookAngle();
            c4.setPos(player.getX() - look.x * 0.5, player.getEyeY() - 0.15, player.getZ() - look.z * 0.5);
            c4.shoot(look.x, look.y, look.z, 0.36F, 2.0F);
            level.addFreshEntity(c4);
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
        }

        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
