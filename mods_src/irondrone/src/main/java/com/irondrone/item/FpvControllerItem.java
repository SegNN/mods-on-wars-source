package com.irondrone.item;

import com.irondrone.entity.GuidedMunition;
import com.irondrone.entity.P1SunEntity;
import com.irondrone.mission.OrionCamera;
import com.irondrone.registry.ModComponents;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class FpvControllerItem extends Item {
    private static final double AHEAD = 64.0;

    public FpvControllerItem(Properties properties) {
        super(properties);
    }

    public static boolean held(LivingEntity entity) {
        return entity.getMainHandItem().getItem() instanceof FpvControllerItem || entity.getOffhandItem().getItem() instanceof FpvControllerItem;
    }

    public static void bind(ServerPlayer player, ItemStack stack, P1SunEntity drone) {
        if (!drone.isIdle() && !player.getUUID().equals(drone.ownerId()) && !player.getAbilities().instabuild) {
            player.displayClientMessage(Component.translatable("message.irondrone.camera.unavailable"), true);
        } else {
            stack.set((DataComponentType)ModComponents.TABLET_LINK.get(), new TabletLink(drone.getUUID(), drone.getType().getDescriptionId()));
            player.displayClientMessage(Component.translatable("message.irondrone.fpv.linked", new Object[]{drone.getName()}), true);
            if (FpvGogglesItem.worn(player)) {
                fly(player, stack);
            }
        }
    }

    private static void fly(ServerPlayer player, ItemStack stack) {
        TabletLink link = (TabletLink)stack.get((DataComponentType)ModComponents.TABLET_LINK.get());
        if (link == null) {
            player.displayClientMessage(Component.translatable("message.irondrone.fpv.unlinked"), true);
        } else {
            GuidedMunition found = GuidedMunition.find(player.serverLevel(), link.munition());
            if (found == null && !GuidedMunition.gone(link.munition())) {
                player.displayClientMessage(Component.translatable("message.irondrone.fpv.far"), true);
            } else if (!(found instanceof P1SunEntity drone && !drone.isRemoved() && drone.getState() != GuidedMunition.State.DETONATED)) {
                stack.remove((DataComponentType)ModComponents.TABLET_LINK.get());
                player.displayClientMessage(Component.translatable("message.irondrone.fpv.lost"), true);
            } else if (!FpvGogglesItem.worn(player)) {
                player.displayClientMessage(Component.translatable("message.irondrone.fpv.no_goggles"), true);
            } else {
                if (drone.isIdle()) {
                    if (drone.isPassenger()) {
                        player.displayClientMessage(Component.translatable("message.irondrone.camera.unavailable"), true);
                        return;
                    }

                    Vec3 ahead = Vec3.directionFromRotation(0.0F, player.getYRot());
                    drone.setYRot(player.getYRot());
                    drone.launch(List.of(), drone.position().add(ahead.scale(64.0)), drone.spec().cruiseHeight(), player.getUUID());
                }

                OrionCamera.watch(player, drone);
            }
        }
    }

    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer sp) {
            fly(sp, stack);
        }

        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    public boolean isFoil(ItemStack stack) {
        return stack.has((DataComponentType)ModComponents.TABLET_LINK.get());
    }

    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        TabletLink link = (TabletLink)stack.get((DataComponentType)ModComponents.TABLET_LINK.get());
        if (link != null) {
            tooltip.add(
                Component.translatable("tooltip.irondrone.tablet.linked", new Object[]{Component.translatable(link.nameKey())}).withStyle(ChatFormatting.GREEN)
            );
        }

        Tooltips.add(tooltip, "tooltip.irondrone.fpv_controller");
    }
}
