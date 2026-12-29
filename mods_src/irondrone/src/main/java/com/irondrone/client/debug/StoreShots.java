package com.irondrone.client.debug;

import com.irondrone.IronDrone;
import com.irondrone.entity.ContainerEntity;
import com.irondrone.registry.ModEntities;
import com.irondrone.registry.ModItems;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.phys.Vec3;

final class StoreShots {
    private static ContainerEntity store;

    private StoreShots() {
    }

    static void tick(Minecraft mc, int ticks) {
        IntegratedServer server = mc.getSingleplayerServer();
        UUID uuid = mc.player.getUUID();
        if (ticks == 40) {
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                Vec3 at = sp.position().add(sp.getLookAngle().multiply(1.0, 0.0, 1.0).normalize().scale(5.0));
                store = (ContainerEntity)((EntityType)ModEntities.CONTAINER_CAMO.get()).create(sp.serverLevel());
                store.moveTo(at.x, sp.getY(), at.z, sp.getYRot(), 0.0F);
                sp.serverLevel().addFreshEntity(store);
                store.store().setItem(0, new ItemStack((ItemLike)ModItems.AMMO_CRATE.get(), 64));
                store.store().setItem(1, new ItemStack((ItemLike)ModItems.AMMO_CRATE.get(), 21));
                store.setRange(768);
                store.openStore(sp);
            });
        } else if (ticks == 60) {
            Screenshot.grab(mc.gameDirectory, "store_window.png", mc.getMainRenderTarget(), msg -> IronDrone.LOGGER.info("UI screenshot: {}", msg.getString()));
            IronDrone.LOGGER.info("UI screenshot: the screen open is {}", mc.screen == null ? null : mc.screen.getClass().getSimpleName());
        } else if (ticks == 70) {
            mc.player.closeContainer();
            server.execute(() -> store.discard());
        } else if (ticks == 80) {
            mc.stop();
        }
    }
}
