package com.irondrone.item;

import com.irondrone.entity.Markings;
import com.irondrone.entity.Strela10Entity;
import com.irondrone.registry.ModEntities;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.gameevent.GameEvent;

public class Strela10Item extends Item {
    public Strela10Item(Properties properties) {
        super(properties);
    }

    public InteractionResult useOn(UseOnContext context) {
        if (!(context.getLevel() instanceof ServerLevel level)) {
            return InteractionResult.SUCCESS;
        } else {
            BlockPos var8 = context.getClickedPos().relative(context.getClickedFace());
            Strela10Entity strela = (Strela10Entity)((EntityType)ModEntities.STRELA10.get()).create(level);
            if (strela == null) {
                return InteractionResult.FAIL;
            } else {
                float yaw = context.getPlayer() != null ? Math.round(context.getPlayer().getYRot() / 90.0F) * 90.0F : 0.0F;
                boolean fits = false;

                for (int up = 0; up <= 1 && !fits; up++) {
                    strela.moveTo(var8.getX() + 0.5, var8.getY() + up, var8.getZ() + 0.5, yaw, 0.0F);
                    fits = strela.fitsHere();
                }

                if (!fits) {
                    if (context.getPlayer() != null) {
                        context.getPlayer()
                            .displayClientMessage(Component.translatable("message.irondrone.strela.no_room").withStyle(ChatFormatting.RED), true);
                    }

                    return InteractionResult.FAIL;
                } else {
                    if (context.getPlayer() != null) {
                        strela.setOwner(context.getPlayer().getUUID());
                    }

                    strela.setMode(Strela10Entity.Mode.OFF);
                    strela.setMarkings(Markings.of(context.getItemInHand()));
                    strela.unpack(context.getItemInHand());
                    level.addFreshEntity(strela);
                    level.gameEvent(context.getPlayer(), GameEvent.ENTITY_PLACE, var8);
                    context.getItemInHand().consume(1, context.getPlayer());
                    return InteractionResult.CONSUME;
                }
            }
        }
    }

    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        Tooltips.add(tooltip, "tooltip.irondrone.strela10");
        Tooltips.packed(tooltip, stack);
        Tooltips.markings(tooltip, stack);
    }
}
