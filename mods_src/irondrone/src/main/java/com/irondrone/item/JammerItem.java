package com.irondrone.item;

import com.irondrone.entity.JammerEntity;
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

public class JammerItem extends Item {
    private final Supplier<? extends EntityType<JammerEntity>> type;
    private final String tooltip;

    public JammerItem(Supplier<? extends EntityType<JammerEntity>> type, String tooltip, Properties properties) {
        super(properties);
        this.type = type;
        this.tooltip = tooltip;
    }

    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos at = context.getClickedPos().relative(context.getClickedFace());
        Player player = context.getPlayer();
        JammerEntity jammer = (JammerEntity)this.type.get().create(level);
        if (jammer == null) {
            return InteractionResult.FAIL;
        } else {
            Vec3 foot = Vec3.atBottomCenterOf(at);
            jammer.moveTo(foot.x, foot.y, foot.z, player == null ? 0.0F : player.getYRot() + 180.0F, 0.0F);
            if (!level.noCollision(jammer, jammer.getBoundingBox())) {
                return InteractionResult.FAIL;
            } else {
                if (!level.isClientSide) {
                    jammer.setOwner(player == null ? null : player.getUUID());
                    level.addFreshEntity(jammer);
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
    }
}
