package com.irondrone.item;

import com.irondrone.client.ClientHooks;
import com.irondrone.registry.ModComponents;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.util.GeckoLibUtil;

public class ControlTabletItem extends Item implements GeoItem {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public ControlTabletItem(Properties properties) {
        super(properties);
    }

    public static boolean held(LivingEntity entity) {
        return entity.getMainHandItem().getItem() instanceof ControlTabletItem || entity.getOffhandItem().getItem() instanceof ControlTabletItem;
    }

    public void registerControllers(ControllerRegistrar controllers) {
    }

    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            ClientHooks.openTablet(
                hand,
                (TabletLink)stack.get((DataComponentType)ModComponents.TABLET_LINK.get()),
                (MissionPlan)stack.getOrDefault((DataComponentType)ModComponents.MISSION_PLAN.get(), MissionPlan.EMPTY),
                (StrikePlan)stack.getOrDefault((DataComponentType)ModComponents.STRIKE_PLAN.get(), StrikePlan.EMPTY)
            );
        }

        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    public static boolean linkedTo(ItemStack stack, Entity drone) {
        TabletLink link = stack.isEmpty() ? null : (TabletLink)stack.get((DataComponentType)ModComponents.TABLET_LINK.get());
        return link != null && link.munition().equals(drone.getUUID());
    }

    public boolean isFoil(ItemStack stack) {
        return stack.has((DataComponentType)ModComponents.TABLET_LINK.get());
    }

    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        TabletLink link = (TabletLink)stack.get((DataComponentType)ModComponents.TABLET_LINK.get());
        if (link == null) {
            Tooltips.add(tooltip, "tooltip.irondrone.tablet.unlinked");
        } else {
            tooltip.add(
                Component.translatable("tooltip.irondrone.tablet.linked", new Object[]{Component.translatable(link.nameKey())}).withStyle(ChatFormatting.GREEN)
            );
        }
    }
}
