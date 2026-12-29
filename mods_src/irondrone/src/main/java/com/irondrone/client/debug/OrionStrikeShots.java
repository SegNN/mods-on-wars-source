package com.irondrone.client.debug;

import com.irondrone.IronDrone;
import com.irondrone.client.OrionCameraView;
import com.irondrone.client.OrionStrikeScreen;
import com.irondrone.entity.BanderolEntity;
import com.irondrone.entity.OrionEntity;
import com.irondrone.mission.OrionCamera;
import com.irondrone.registry.ModEntities;
import java.lang.reflect.Field;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;

final class OrionStrikeShots {
    private static int orionId = -1;

    private OrionStrikeShots() {
    }

    static void tick(Minecraft mc, int ticks) {
        IntegratedServer server = mc.getSingleplayerServer();
        UUID uuid = mc.player.getUUID();
        if (ticks == 20) {
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                int x = sp.getBlockX() + 300;
                int z = sp.getBlockZ();
                sp.serverLevel().getChunk(x >> 4, z >> 4);
                int y = sp.serverLevel().getHeight(Types.MOTION_BLOCKING, x, z);
                sp.teleportTo(sp.serverLevel(), x + 0.5, y, z + 0.5, -90.0F, 0.0F);
            });
        } else if (ticks == 40) {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                sp.serverLevel().setDayTime(6000L);
                Vec3 along = sp.getLookAngle().multiply(1.0, 0.0, 1.0).normalize();
                Vec3 site = sp.position().add(0.0, 70.0, 0.0);
                OrionEntity orionx = (OrionEntity)((EntityType)ModEntities.ORION.get()).create(sp.serverLevel());
                orionx.moveTo(site.x, site.y, site.z, (float)(Mth.atan2(-along.x, along.z) * 180.0F / (float)Math.PI), 0.0F);
                sp.serverLevel().addFreshEntity(orionx);
                orionx.hangBanderol();
                orionx.hangBanderol();
                orionx.launch(List.of(), site.add(along.scale(4000.0)), 120.0, uuid);
                IronDrone.LOGGER.info("STRIKE hung {}", orionx.carriedCount());
                orionId = orionx.getId();
            });
        } else if (ticks == 60) {
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                OrionCamera.watch(sp, (OrionEntity)sp.serverLevel().getEntity(orionId));
            });
            OrionCameraView.request(orionId);
        } else if (ticks > 60 && ticks < 140 && ticks % 5 == 0) {
            server.execute(
                () -> {
                    Entity e = server.getPlayerList().getPlayer(uuid).serverLevel().getEntity(orionId);
                    IronDrone.LOGGER
                        .info(
                            "STRIKE server t{} {}",
                            ticks,
                            e instanceof OrionEntity ox
                                ? ox.getState()
                                    + " at "
                                    + ox.blockPosition().toShortString()
                                    + " v "
                                    + String.format("%.2f", ox.getDeltaMovement().length())
                                    + " removed "
                                    + ox.getRemovalReason()
                                : "none"
                        );
                }
            );
        } else if (ticks != 70 && ticks != 139 && ticks != 165) {
            if (ticks == 140 && mc.level.getEntity(orionId) instanceof OrionEntity orion) {
                OrionStrikeScreen map = new OrionStrikeScreen(orion);
                mc.setScreen(map);
                map.select(false);
                map.useTool(true);
                map.mark(ahead(orion, 300.0, 250.0));
                map.mark(ahead(orion, 650.0, -150.0));
                map.useTool(false);
                map.mark(ahead(orion, 950.0, 0.0));
            } else if (ticks == 150) {
                grab(mc, "map_course");
            } else if (ticks == 154 && mc.screen != null) {
                mc.screen.keyPressed(257, 0, 0);
            } else if (ticks == 160) {
                server.execute(
                    () -> IronDrone.LOGGER
                        .info(
                            "STRIKE course: {}",
                            server.getPlayerList().getPlayer(uuid).serverLevel().getEntity(orionId) instanceof OrionEntity ox
                                ? ox.getState() + " now for " + ox.target()
                                : "none"
                        )
                );
            } else if (ticks == 166 && mc.level.getEntity(orionId) instanceof OrionEntity orion) {
                OrionStrikeScreen map = new OrionStrikeScreen(orion);
                mc.setScreen(map);
                map.select(true);
                map.mark(ahead(orion, 700.0, 0.0));
            } else if (ticks == 176) {
                grab(mc, "strike_map");
            } else if (ticks == 180 && mc.screen != null) {
                mc.screen.keyPressed(257, 0, 0);
            } else if (ticks > 181 && ticks <= 320) {
                follow(mc, ticks);
            } else if (ticks == 330) {
                server.execute(() -> {
                    ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                    OrionCamera.leave(sp);
                    Entity e = sp.serverLevel().getEntity(orionId);
                    if (e != null) {
                        e.getPassengers().forEach(p -> p.discard());
                        e.discard();
                    }

                    sp.serverLevel().getEntitiesOfClass(BanderolEntity.class, sp.getBoundingBox().inflate(3000.0, 400.0, 3000.0)).forEach(b -> b.discard());
                });
            } else if (ticks == 350) {
                mc.stop();
            }
        } else {
            Entity e = mc.level.getEntity(orionId);
            IronDrone.LOGGER
                .info(
                    "STRIKE t{} orion {} camera {} screen {} active {}",
                    new Object[]{
                        ticks,
                        e instanceof OrionEntity o ? o.getState() + " " + o.carriedCount() + " y " + Math.round(o.getY()) : "none",
                        mc.getCameraEntity().getClass().getSimpleName(),
                        mc.screen == null ? null : mc.screen.getClass().getSimpleName(),
                        OrionCameraView.active()
                    }
                );
        }
    }

    private static BlockPos ahead(OrionEntity orion, double forward, double right) {
        Vec3 f = orion.forward().multiply(1.0, 0.0, 1.0).normalize();
        Vec3 r = new Vec3(-f.z, 0.0, f.x);
        Vec3 p = orion.position().add(f.scale(forward)).add(r.scale(right));
        return BlockPos.containing(p.x, 0.0, p.z);
    }

    private static void follow(Minecraft mc, int ticks) {
        BanderolEntity banderol = null;

        for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof BanderolEntity b && !b.isPassenger() && b.isFlying() && b.distanceTo(mc.getCameraEntity()) < 400.0F) {
                banderol = b;
            }
        }

        if (banderol != null) {
            Entity orion = mc.level.getEntity(orionId);

            try {
                Field aim = OrionCameraView.class.getDeclaredField("aim");
                aim.setAccessible(true);
                aim.set(null, banderol.position().add(0.0, 0.5, 0.0));
                Field zoom = OrionCameraView.class.getDeclaredField("zoom");
                zoom.setAccessible(true);
                zoom.set(null, ticks < 216 ? 2 : 1);
            } catch (ReflectiveOperationException var6) {
                throw new IllegalStateException(var6);
            }

            IronDrone.LOGGER
                .info(
                    "STRIKE t{} {} y {} below the Orion {} speed {} pitch {}",
                    new Object[]{
                        ticks,
                        banderol.getState(),
                        Math.round(banderol.getY()),
                        orion == null ? "-" : Math.round(orion.getY() - banderol.getY()),
                        String.format("%.2f", banderol.getDeltaMovement().length()),
                        Math.round(banderol.getXRot())
                    }
                );
            if (ticks == 186 || ticks == 194 || ticks == 202 || ticks == 212 || ticks == 246) {
                grab(mc, "strike_" + ticks);
            }
        }
    }

    private static void grab(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), msg -> IronDrone.LOGGER.info("UI screenshot: {}", msg.getString()));
    }
}
