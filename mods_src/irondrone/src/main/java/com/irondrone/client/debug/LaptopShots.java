package com.irondrone.client.debug;

import com.irondrone.IronDrone;
import com.irondrone.registry.ModItems;
import java.util.UUID;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

final class LaptopShots {
    private static ItemStack kept = ItemStack.EMPTY;

    private LaptopShots() {
    }

    static void tick(Minecraft mc, int ticks) {
        IntegratedServer server = mc.getSingleplayerServer();
        UUID uuid = mc.player.getUUID();
        if (ticks == 40) {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.player.getInventory().selected = 0;
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                ServerLevel level = sp.serverLevel();
                level.setDayTime(5000L);
                level.setWeatherParameters(6000, 0, false, false);
                kept = sp.getInventory().getItem(0).copy();
                sp.getInventory().selected = 0;
                sp.getInventory().setItem(0, ItemStack.EMPTY);
                sp.teleportTo(level, sp.getX(), sp.getY(), sp.getZ(), 0.0F, 50.0F);
            });
        } else if (ticks == 56) {
            mc.player.setXRot(50.0F);
            server.execute(() -> server.getPlayerList().getPlayer(uuid).getInventory().setItem(0, new ItemStack((ItemLike)ModItems.CONTROL_TABLET.get())));
        } else if (ticks >= 58 && ticks <= 84 && ticks % 2 == 0) {
            grab(mc, String.format("laptop_open_%02d", (ticks - 58) / 2));
        } else if (ticks == 90) {
            mc.player.setXRot(0.0F);
        } else if (ticks == 100) {
            grab(mc, "laptop_first_person");
            mc.player.setXRot(50.0F);
        } else if (ticks == 106) {
            grab(mc, "laptop_first_person_down");
            mc.player.setXRot(10.0F);
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
        } else if (ticks == 114) {
            grab(mc, "laptop_third_front");
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        } else if (ticks == 120) {
            grab(mc, "laptop_third_back");
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            server.execute(() -> server.getPlayerList().getPlayer(uuid).serverLevel().setDayTime(18000L));
        } else if (ticks == 140) {
            grab(mc, "laptop_third_night");
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.player.setXRot(50.0F);
        } else if (ticks == 146) {
            grab(mc, "laptop_first_night");
            mc.setScreen(new InventoryScreen(mc.player));
        } else if (ticks == 152) {
            grab(mc, "laptop_inventory");
            mc.setScreen(null);
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                sp.getInventory().setItem(0, kept);
                sp.serverLevel().setDayTime(5000L);
            });
        } else if (ticks == 160) {
            mc.stop();
        }
    }

    private static void grab(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), msg -> IronDrone.LOGGER.info("UI screenshot: {}", msg.getString()));
    }
}
