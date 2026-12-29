package com.irondrone.item;

import com.irondrone.entity.Markings;
import com.irondrone.entity.Su24mEntity;
import com.irondrone.registry.ModEntities;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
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

public class Su24mItem extends Item {
    private final Supplier<? extends EntityType<? extends Su24mEntity>> type;
    private final String tooltip;

    public Su24mItem(Properties properties) {
        this(ModEntities.SU24M::get, "tooltip.irondrone.su24m", properties);
    }

    public Su24mItem(Supplier<? extends EntityType<? extends Su24mEntity>> type, String tooltip, Properties properties) {
        super(properties);
        this.type = type;
        this.tooltip = tooltip;
    }

    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos at = context.getClickedPos().relative(context.getClickedFace());
        Player player = context.getPlayer();
        Su24mEntity jet = (Su24mEntity)this.type.get().create(level);
        if (jet == null) {
            return InteractionResult.FAIL;
        } else {
            Vec3 foot = Vec3.atBottomCenterOf(at);
            jet.moveTo(foot.x, foot.y, foot.z, player == null ? 0.0F : player.getYRot(), 0.0F);
            if (!level.noCollision(jet, jet.getBoundingBox())) {
                return InteractionResult.FAIL;
            } else {
                if (!level.isClientSide) {
                    jet.setOwner(player == null ? null : player.getUUID());
                    jet.setMarkings(Markings.of(context.getItemInHand()));
                    level.addFreshEntity(jet);
                    if (player == null || !player.getAbilities().instabuild) {
                        context.getItemInHand().shrink(1);
                    }
                }

                return InteractionResult.sidedSuccess(level.isClientSide);
            }
        }
    }

    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        for (String line : Component.translatable(this.tooltip).getString().split("\n")) {
            lines.add(Component.literal(line).withStyle(ChatFormatting.GRAY));
        }

        Tooltips.markings(lines, stack);
    }
}
