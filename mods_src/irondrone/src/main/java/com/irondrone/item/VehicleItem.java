package com.irondrone.item;

import com.irondrone.entity.AirDefence;
import com.irondrone.entity.GroundVehicle;
import com.irondrone.entity.Markings;
import com.irondrone.entity.Strela10Entity;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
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

public class VehicleItem<T extends GroundVehicle> extends Item {
    private final Supplier<? extends EntityType<T>> type;
    private final String tooltip;
    private final BiConsumer<T, Player> placedBy;

    public VehicleItem(Supplier<? extends EntityType<T>> type, String tooltip, BiConsumer<T, Player> placedBy, Properties properties) {
        super(properties);
        this.type = type;
        this.tooltip = tooltip;
        this.placedBy = placedBy;
    }

    public InteractionResult useOn(UseOnContext context) {
        if (!(context.getLevel() instanceof ServerLevel level)) {
            return InteractionResult.SUCCESS;
        } else {
            BlockPos var9 = context.getClickedPos().relative(context.getClickedFace());
            T vehicle = (T)this.type.get().create(level);
            if (vehicle == null) {
                return InteractionResult.FAIL;
            } else {
                Player player = context.getPlayer();
                float yaw = player != null ? Math.round(player.getYRot() / 90.0F) * 90.0F : 0.0F;
                boolean fits = false;

                for (int up = 0; up <= 1 && !fits; up++) {
                    vehicle.moveTo(var9.getX() + 0.5, var9.getY() + up, var9.getZ() + 0.5, yaw, 0.0F);
                    fits = vehicle.fitsHere();
                }

                if (!fits) {
                    if (player != null) {
                        player.displayClientMessage(Component.translatable("message.irondrone.vehicle.no_room").withStyle(ChatFormatting.RED), true);
                    }

                    return InteractionResult.FAIL;
                } else {
                    if (player != null) {
                        this.placedBy.accept(vehicle, player);
                    }

                    vehicle.setMarkings(Markings.of(context.getItemInHand()));
                    vehicle.unpack(context.getItemInHand());
                    if (vehicle instanceof AirDefence site) {
                        site.setMode(Strela10Entity.Mode.OFF);
                    }

                    level.addFreshEntity(vehicle);
                    level.gameEvent(player, GameEvent.ENTITY_PLACE, var9);
                    context.getItemInHand().consume(1, player);
                    return InteractionResult.CONSUME;
                }
            }
        }
    }

    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        Tooltips.add(lines, this.tooltip);
        Tooltips.packed(lines, stack);
        Tooltips.markings(lines, stack);
    }
}
