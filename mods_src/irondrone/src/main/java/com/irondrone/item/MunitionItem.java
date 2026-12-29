package com.irondrone.item;

import com.irondrone.entity.GuidedMunition;
import com.irondrone.entity.MunitionTypes;
import com.irondrone.registry.ModEntities;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.locale.Language;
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

public class MunitionItem extends Item {
    private final Supplier<? extends EntityType<? extends GuidedMunition>> type;

    public MunitionItem(Supplier<? extends EntityType<? extends GuidedMunition>> type, Properties properties) {
        super(properties);
        this.type = type;
    }

    public InteractionResult useOn(UseOnContext context) {
        GuidedMunition probe = (GuidedMunition)this.type.get().create(context.getLevel());
        if (probe != null && !probe.groundLaunch()) {
            return InteractionResult.PASS;
        } else if (context.getLevel() instanceof ServerLevel level) {
            BlockPos var7 = context.getClickedPos().relative(context.getClickedFace());
            GuidedMunition munition = (GuidedMunition)this.type.get().create(level);
            if (munition == null) {
                return InteractionResult.FAIL;
            } else {
                float yaw = context.getPlayer() != null ? context.getPlayer().getYRot() : 0.0F;
                munition.moveTo(var7.getX() + 0.5, var7.getY(), var7.getZ() + 0.5, yaw, 0.0F);
                if (!level.noCollision(munition)) {
                    return InteractionResult.FAIL;
                } else {
                    level.addFreshEntity(munition);
                    level.gameEvent(context.getPlayer(), GameEvent.ENTITY_PLACE, var7);
                    context.getItemInHand().consume(1, context.getPlayer());
                    return InteractionResult.CONSUME;
                }
            }
        } else {
            return InteractionResult.SUCCESS;
        }
    }

    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        EntityType<? extends GuidedMunition> kind = (EntityType<? extends GuidedMunition>)this.type.get();
        MunitionTypes own = MunitionTypes.ofItem(stack);
        if (own != null && Language.getInstance().has("tooltip.irondrone." + own.id)) {
            Tooltips.add(tooltip, "tooltip.irondrone." + own.id);
        } else {
            Tooltips.add(
                tooltip,
                kind == ModEntities.P1_SUN.get()
                    ? "tooltip.irondrone.p1_sun"
                    : (
                        kind == ModEntities.ORION.get()
                            ? "tooltip.irondrone.orion"
                            : (
                                kind == ModEntities.MQ9.get()
                                    ? "tooltip.irondrone.mq9"
                                    : (
                                        kind != ModEntities.HORNET.get() && kind != ModEntities.LANCET.get()
                                            ? "tooltip.irondrone.munition"
                                            : "tooltip.irondrone.loitering"
                                    )
                            )
                    )
            );
        }
    }
}
