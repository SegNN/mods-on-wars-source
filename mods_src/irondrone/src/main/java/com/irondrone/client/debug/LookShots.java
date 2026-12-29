package com.irondrone.client.debug;

import com.irondrone.IronDrone;
import com.irondrone.client.FirePanelScreen;
import com.irondrone.client.JetClient;
import com.irondrone.client.JetStrikeScreen;
import com.irondrone.client.map.TabletMapView;
import com.irondrone.entity.ContainerEntity;
import com.irondrone.entity.HimarsEntity;
import com.irondrone.entity.MunitionTypes;
import com.irondrone.entity.Stores;
import com.irondrone.entity.Su24mEntity;
import com.irondrone.entity.Tos2Entity;
import com.irondrone.registry.ModEntities;
import com.irondrone.registry.ModItems;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;

final class LookShots {
    private static final int X = 1280;
    private static final int Z = -768;
    private static final double SCALE = 0.22;
    private static final List<Entity> spawned = new ArrayList<>();
    private static Vec3 from;
    private static double scaleWas;

    private LookShots() {
    }

    static void tick(Minecraft mc, int ticks) {
        IntegratedServer server = mc.getSingleplayerServer();
        UUID uuid = mc.player.getUUID();
        if (ticks == 20) {
            scaleWas = TabletMapView.scale();
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                ServerLevel level = sp.serverLevel();
                from = sp.position();
                level.setDayTime(6000L);
                level.setWeatherParameters(6000, 0, false, false);
                level.getChunk(80, -48);
                sp.teleportTo(level, 1280.5, level.getHeight(Types.MOTION_BLOCKING, 1280, -768), -767.5, -90.0F, 0.0F);
            });
        } else if (ticks == 90) {
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                ServerLevel level = sp.serverLevel();
                Tos2Entity gun = (Tos2Entity)((EntityType)ModEntities.TOS2.get()).create(level);
                gun.moveTo(1286.5, ground(level, 1286, -768), -767.5, -90.0F, 0.0F);
                level.addFreshEntity(gun);
                gun.load(HimarsEntity.Ammo.HE);
                spawned.add(gun);
                IronDrone.LOGGER.info("LOOK gun boarded {} rounds {}", gun.board(sp), gun.rounds());
            });
        } else if (ticks == 125) {
            Entity gun = mc.player.getVehicle();
            IronDrone.LOGGER.info("LOOK client rides {}", gun == null ? null : gun.getClass().getSimpleName());
            if (gun != null) {
                TabletMapView.setScale(0.22);
                FirePanelScreen.open(gun);
            }
        } else if (ticks == 135) {
            press(mc, 134.2, -74.8);
        } else if (ticks == 160) {
            grab(mc, "look_fire");
        } else if (ticks == 166) {
            mc.setScreen(null);
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                ServerLevel level = sp.serverLevel();
                sp.stopRiding();
                clear();
                Su24mEntity jetx = (Su24mEntity)((EntityType)ModEntities.SU24M.get()).create(level);
                jetx.moveTo(1280.5, ground(level, 1280, -754), -753.5, -90.0F, 0.0F);
                level.addFreshEntity(jetx);
                spawned.add(jetx);
                boolean first = Stores.hang(jetx, MunitionTypes.STORM_SHADOW);
                boolean second = Stores.hang(jetx, MunitionTypes.STORM_SHADOW);
                IronDrone.LOGGER.info("LOOK jet hung {} {} boarded {}", new Object[]{first, second, jetx.board(sp)});
            });
        } else if (ticks == 200) {
            IronDrone.LOGGER.info("LOOK client rides {}", mc.player.getVehicle() == null ? null : mc.player.getVehicle().getClass().getSimpleName());
            if (mc.player.getVehicle() instanceof Su24mEntity jet) {
                TabletMapView.setScale(0.22);
                BlockPos at = jet.blockPosition();
                JetClient.setTarget(0, at.offset(820, 0, -410));
                JetClient.setTarget(1, at.offset(-560, 0, 330));
                mc.setScreen(new JetStrikeScreen(jet));
            }
        } else if (ticks == 225) {
            grab(mc, "look_jet");
        } else if (ticks == 231) {
            mc.setScreen(null);
            JetClient.clearTargets();
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                ServerLevel level = sp.serverLevel();
                sp.stopRiding();
                clear();
                ContainerEntity store = (ContainerEntity)((EntityType)ModEntities.CONTAINER_CAMO.get()).create(level);
                store.moveTo(sp.getX() + 5.0, sp.getY(), sp.getZ(), -90.0F, 0.0F);
                level.addFreshEntity(store);
                spawned.add(store);
                store.store().setItem(0, new ItemStack((ItemLike)ModItems.AMMO_CRATE.get(), 64));
                store.store().setItem(1, new ItemStack((ItemLike)ModItems.AMMO_CRATE.get(), 64));
                store.store().setItem(2, new ItemStack((ItemLike)ModItems.AMMO_CRATE.get(), 21));
                store.setRange(768);
                store.openStore(sp);
            });
        } else if (ticks == 262) {
            grab(mc, "look_store");
        } else if (ticks == 270) {
            mc.player.closeContainer();
            TabletMapView.setScale(scaleWas);
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                clear();
                sp.teleportTo(sp.serverLevel(), from.x, from.y, from.z, sp.getYRot(), sp.getXRot());
            });
        } else if (ticks == 290) {
            mc.stop();
        }
    }

    private static int ground(ServerLevel level, int x, int z) {
        return level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z);
    }

    private static void clear() {
        for (Entity e : spawned) {
            e.getPassengers().forEach(p -> {
                if (!(p instanceof ServerPlayer)) {
                    p.discard();
                }
            });
            e.discard();
        }

        spawned.clear();
    }

    private static void press(Minecraft mc, double dx, double dy) {
        Screen screen = mc.screen;
        if (screen == null) {
            IronDrone.LOGGER.info("LOOK no screen to press");
        } else {
            double scale = mc.getWindow().getGuiScale();
            float k = scale > 2.0 ? (float)(2.0 / scale) : 1.0F;
            k = Math.min(k, Math.min(screen.width / 760.0F, screen.height / 420.0F));
            int w = Mth.ceil(screen.width / k);
            int h = Mth.ceil(screen.height / k);
            double x = (Math.round((w - 262 - 13) / 2.0F) + dx) * k;
            double y = (Math.round(52.0F + (h - 52) / 2.0F) + dy) * k;
            screen.mouseClicked(x, y, 0);
            screen.mouseReleased(x, y, 0);
        }
    }

    private static void grab(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), msg -> IronDrone.LOGGER.info("UI screenshot: {}", msg.getString()));
        IronDrone.LOGGER
            .info(
                "LOOK {}: screen {} gui {}x{} scale {}",
                new Object[]{
                    name,
                    mc.screen == null ? null : mc.screen.getClass().getSimpleName(),
                    mc.getWindow().getGuiScaledWidth(),
                    mc.getWindow().getGuiScaledHeight(),
                    mc.getWindow().getGuiScale()
                }
            );
    }
}
