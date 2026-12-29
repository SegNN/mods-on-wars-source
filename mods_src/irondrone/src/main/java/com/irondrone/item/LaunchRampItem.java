package com.irondrone.item;

import com.irondrone.entity.LaunchRampEntity;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class LaunchRampItem extends Item {
    private final Supplier<? extends EntityType<LaunchRampEntity>> type;
    private final String tooltipKey;

    public LaunchRampItem(Properties properties, Supplier<? extends EntityType<LaunchRampEntity>> type, String tooltipKey) {
        super(properties);
        this.type = type;
        this.tooltipKey = tooltipKey;
    }

    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos at = context.getClickedPos().relative(context.getClickedFace());
        Player player = context.getPlayer();
        LaunchRampEntity ramp = (LaunchRampEntity)this.type.get().create(level);
        if (ramp == null) {
            return InteractionResult.FAIL;
        } else {
            Vec3 foot = Vec3.atBottomCenterOf(at);
            ramp.moveTo(foot.x, foot.y, foot.z, player == null ? 0.0F : player.getYRot(), 0.0F);
            if (!level.noCollision(ramp, ramp.getBoundingBox())) {
                return InteractionResult.FAIL;
            } else {
                if (!level.isClientSide) {
                    level.addFreshEntity(ramp);
                    if (player == null || !player.getAbilities().instabuild) {
                        context.getItemInHand().shrink(1);
                    }
                }

                return InteractionResult.sidedSuccess(level.isClientSide);
            }
        }
    }

    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        Tooltips.add(tooltip, this.tooltipKey);
    }
}
