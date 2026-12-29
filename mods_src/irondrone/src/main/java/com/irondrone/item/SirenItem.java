package com.irondrone.item;

import com.irondrone.entity.SirenEntity;
import com.irondrone.registry.ModEntities;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class SirenItem extends Item {
    public SirenItem(Properties properties) {
        super(properties);
    }

    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Direction face = context.getClickedFace();
        if (face == Direction.DOWN) {
            return InteractionResult.FAIL;
        } else {
            BlockPos wall = context.getClickedPos();
            if (!level.getBlockState(wall).isFaceSturdy(level, wall, face)) {
                return InteractionResult.FAIL;
            } else {
                BlockPos at = wall.relative(face);
                if (level.getBlockState(at).canBeReplaced() && level.getEntitiesOfClass(SirenEntity.class, new AABB(at)).isEmpty()) {
                    Player player = context.getPlayer();
                    SirenEntity siren = (SirenEntity)((EntityType)ModEntities.SIREN.get()).create(level);
                    if (siren == null) {
                        return InteractionResult.FAIL;
                    } else {
                        boolean onWall = face != Direction.UP;
                        float yaw = onWall ? face.toYRot() : (player == null ? 0.0F : Mth.wrapDegrees(player.getYRot() + 180.0F));
                        Vec3 foot = Vec3.atBottomCenterOf(at);
                        siren.moveTo(foot.x, foot.y, foot.z, yaw, 0.0F);
                        siren.setYHeadRot(yaw);
                        siren.setWall(onWall);
                        if (!level.isClientSide) {
                            siren.setOwner(player == null ? null : player.getUUID());
                            level.addFreshEntity(siren);
                            if (player == null || !player.getAbilities().instabuild) {
                                context.getItemInHand().shrink(1);
                            }
                        }

                        return InteractionResult.sidedSuccess(level.isClientSide);
                    }
                } else {
                    return InteractionResult.FAIL;
                }
            }
        }
    }

    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        for (String line : Component.translatable("tooltip.irondrone.siren").getString().split("\n")) {
            lines.add(Component.literal(line).withStyle(ChatFormatting.GRAY));
        }
    }
}
