package com.irondrone.item;

import com.irondrone.entity.DroneOperatorEntity;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.gameevent.GameEvent;

public class OperatorItem extends Item {
    private final Supplier<? extends EntityType<? extends DroneOperatorEntity>> type;
    private final String tooltip;

    public OperatorItem(Supplier<? extends EntityType<? extends DroneOperatorEntity>> type, String tooltip, Properties properties) {
        super(properties);
        this.type = type;
        this.tooltip = tooltip;
    }

    public InteractionResult useOn(UseOnContext context) {
        if (context.getLevel() instanceof ServerLevel level) {
            DroneOperatorEntity man = (DroneOperatorEntity)this.type.get().create(level);
            if (man == null) {
                return InteractionResult.FAIL;
            } else {
                Player player = context.getPlayer();
                BlockPos pos = context.getClickedPos().relative(context.getClickedFace());
                float yaw = player != null ? player.getYRot() + 180.0F : 0.0F;
                man.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, yaw, 0.0F);
                if (!level.noCollision(man)) {
                    return InteractionResult.FAIL;
                } else {
                    man.yBodyRot = yaw;
                    man.yHeadRot = yaw;
                    man.setOwner(player != null ? player.getUUID() : null);
                    level.addFreshEntity(man);
                    level.gameEvent(player, GameEvent.ENTITY_PLACE, pos);
                    context.getItemInHand().consume(1, player);
                    return InteractionResult.CONSUME;
                }
            }
        } else {
            return InteractionResult.SUCCESS;
        }
    }

    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        Tooltips.add(tooltip, this.tooltip);
    }
}
