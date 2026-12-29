package com.raiiiden.ragdollifiedpr.compat;

import com.raiiiden.ragdollifiedpr.client.ClientDownedState;
import com.raiiiden.ragdollifiedpr.config.ReviveConfig;
import com.tacz.guns.api.event.common.GunFireEvent;
import com.tacz.guns.api.event.common.GunFireSelectEvent;
import com.tacz.guns.api.event.common.GunMeleeEvent;
import com.tacz.guns.api.event.common.GunReloadEvent;
import com.tacz.guns.api.event.common.GunShootEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.LogicalSide;

public final class TaczClientCompat {
    private TaczClientCompat() {
    }

    public static void register() {
        MinecraftForge.EVENT_BUS.register(TaczClientCompat.class);
    }

    @SubscribeEvent(
        priority = EventPriority.HIGHEST
    )
    public static void onShoot(GunShootEvent event) {
        if (blocked(event.getShooter(), event.getLogicalSide())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(
        priority = EventPriority.HIGHEST
    )
    public static void onFire(GunFireEvent event) {
        if (blocked(event.getShooter(), event.getLogicalSide())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(
        priority = EventPriority.HIGHEST
    )
    public static void onMelee(GunMeleeEvent event) {
        if (blocked(event.getShooter(), event.getLogicalSide())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(
        priority = EventPriority.HIGHEST
    )
    public static void onReload(GunReloadEvent event) {
        if (blocked(event.getEntity(), event.getLogicalSide())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(
        priority = EventPriority.HIGHEST
    )
    public static void onFireSelect(GunFireSelectEvent event) {
        if (blocked(event.getShooter(), event.getLogicalSide())) {
            event.setCanceled(true);
        }
    }

    private static boolean blocked(LivingEntity shooter, LogicalSide side) {
        if (side != LogicalSide.CLIENT || shooter != Minecraft.getInstance().player) {
            return false;
        } else {
            return ClientDownedState.localDraggingEntityId() >= 0
                ? true
                : ClientDownedState.localDownedEntityId() >= 0 && ReviveConfig.blockActionsWhileKnocked();
        }
    }
}
