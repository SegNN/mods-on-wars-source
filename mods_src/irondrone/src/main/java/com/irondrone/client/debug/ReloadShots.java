package com.irondrone.client.debug;

import com.irondrone.IronDrone;
import com.irondrone.entity.GepardEntity;
import com.irondrone.entity.Strela10Entity;
import com.irondrone.mission.AirDefenceSites;
import com.irondrone.mission.Supplies;
import com.irondrone.registry.ModEntities;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;

final class ReloadShots {
    private static final int FAR = 800;
    private static final int AWAY_AT = 100;
    private static final int WATCH = 4800;
    private static UUID gepard;
    private static ServerLevel level;
    private static Vec3 start;
    private static Vec3 site;
    private static int done = -1;

    private ReloadShots() {
    }

    static void tick(Minecraft mc, int ticks) {
        IntegratedServer server = mc.getSingleplayerServer();
        UUID uuid = mc.player.getUUID();
        if (ticks == 40) {
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                level = sp.serverLevel();
                start = sp.position();
                int x = (int)Math.floor(start.x) + 6;
                int z = (int)Math.floor(start.z);
                int y = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                GepardEntity g = (GepardEntity)((EntityType)ModEntities.GEPARD.get()).create(level);
                g.moveTo(x + 0.5, y, z + 0.5, 0.0F, 0.0F);
                g.setOwner(uuid);
                CompoundTag tag = g.saveWithoutId(new CompoundTag());
                tag.putInt("Ammo", 320);
                g.load(tag);
                g.setMode(Strela10Entity.Mode.OFF);
                level.addFreshEntity(g);
                gepard = g.getUUID();
                site = g.position();
                IronDrone.LOGGER.info("RELOAD set down by the player: {} rounds loaded, {} in reserve", g.ammo(), g.reserve());
            });
        } else if (ticks == 100) {
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                double x = start.x + 800.0;
                double z = start.z;
                level.getChunk(BlockPos.containing(x, 0.0, z));
                int y = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, (int)Math.floor(x), (int)Math.floor(z));
                sp.teleportTo(level, x, y + 1, z, sp.getYRot(), 0.0F);
                Entity g = level.getEntity(gepard);
                IronDrone.LOGGER.info("RELOAD the player gone {} blocks off; it has {}", 800, g instanceof GepardEntity ge ? ge.ammo() + " loaded" : "?");
            });
        } else if (ticks > 100 && ticks % 40 == 0 && ticks < 4900 && done < 0) {
            server.execute(
                () -> {
                    AirDefenceSites.Site s = AirDefenceSites.get(server).all().stream().filter(t -> t.uuid().equals(gepard)).findFirst().orElse(null);
                    Entity g = level.getEntity(gepard);
                    boolean ticking = g != null && level.isPositionEntityTicking(g.blockPosition());
                    IronDrone.LOGGER
                        .info(
                            "RELOAD t={}s loaded={} ticked={} awake={} its ammo={} site ammo={}",
                            new Object[]{
                                (ticks - 100) / 20,
                                g != null,
                                ticking,
                                Supplies.awake(gepard),
                                g instanceof GepardEntity ge ? ge.ammo() : "-",
                                s == null ? "none" : s.ammo()
                            }
                        );
                    if (s != null && s.ammo() >= 640 && !Supplies.awake(gepard)) {
                        done = ticks;
                        IronDrone.LOGGER.info("RELOAD topped up away, and let sleep again, {} s after the player went", (ticks - 100) / 20);
                    }
                }
            );
        } else if ((done <= 0 || ticks != done + 20) && (done >= 0 || ticks != 4900)) {
            if ((done <= 0 || ticks != done + 80) && (done >= 0 || ticks != 4960)) {
                if (done > 0 && ticks == done + 100 || done < 0 && ticks == 4980) {
                    mc.stop();
                }
            } else {
                server.execute(
                    () -> {
                        Entity g = level.getEntity(gepard);
                        IronDrone.LOGGER
                            .info("RELOAD back by it: {}", g instanceof GepardEntity ge ? ge.ammo() + " loaded, " + ge.reserve() + " in reserve" : "not loaded");
                        if (g != null) {
                            g.discard();
                        }
                    }
                );
            }
        } else {
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                sp.teleportTo(level, start.x, start.y, start.z, sp.getYRot(), 0.0F);
            });
        }
    }
}
