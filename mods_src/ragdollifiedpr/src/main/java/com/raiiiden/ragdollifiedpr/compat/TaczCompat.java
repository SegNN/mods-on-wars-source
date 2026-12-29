package com.raiiiden.ragdollifiedpr.compat;

import com.raiiiden.ragdollifiedpr.DownedManager;
import com.tacz.guns.api.event.common.GunFireEvent;
import com.tacz.guns.api.event.common.GunFireSelectEvent;
import com.tacz.guns.api.event.common.GunMeleeEvent;
import com.tacz.guns.api.event.common.GunReloadEvent;
import com.tacz.guns.api.event.common.GunShootEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class TaczCompat {
    private TaczCompat() {
    }

    public static void register() {
        MinecraftForge.EVENT_BUS.register(TaczCompat.class);
    }

    @SubscribeEvent(
        priority = EventPriority.HIGHEST
    )
    public static void onShoot(GunShootEvent event) {
        if (blocked(event.getShooter())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(
        priority = EventPriority.HIGHEST
    )
    public static void onFire(GunFireEvent event) {
        if (blocked(event.getShooter())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(
        priority = EventPriority.HIGHEST
    )
    public static void onMelee(GunMeleeEvent event) {
        if (blocked(event.getShooter())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(
        priority = EventPriority.HIGHEST
    )
    public static void onReload(GunReloadEvent event) {
        if (blocked(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(
        priority = EventPriority.HIGHEST
    )
    public static void onFireSelect(GunFireSelectEvent event) {
        if (blocked(event.getShooter())) {
            event.setCanceled(true);
        }
    }

    private static boolean blocked(LivingEntity shooter) {
        return shooter instanceof ServerPlayer player && DownedManager.handsBlocked(player.getUUID());
    }
}
