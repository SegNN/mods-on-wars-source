package com.irondrone.mission;

import com.irondrone.entity.Jamming;
import com.irondrone.network.JammersPayload;
import com.irondrone.network.Nearest;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent.Post;
import net.neoforged.neoforge.network.PacketDistributor;

public final class JamWatch {
    private static final int EVERY = 10;
    private static final Set<UUID> sent = new HashSet<>();

    private JamWatch() {
    }

    public static void onServerTick(Post event) {
        if (event.getServer().getTickCount() % 10 == 0) {
            for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
                UUID me = player.getUUID();
                List<JammersPayload.Site> mine = new ArrayList<>();

                for (Jamming.Jammer j : Jamming.placed(player.level())) {
                    if (Squads.allied(event.getServer(), me, j.jamOwner())) {
                        Vec3 at = j.jamOrigin();
                        mine.add(
                            new JammersPayload.Site(j.jamKind(), (float)at.x, (float)at.z, j.jamYaw(), (float)j.linkReach(), (float)j.gnssReach(), j.jamming())
                        );
                    }
                }

                if (mine.isEmpty()) {
                    if (!sent.remove(me)) {
                        continue;
                    }
                } else {
                    sent.add(me);
                }

                PacketDistributor.sendToPlayer(
                    player, new JammersPayload(Nearest.cut(mine, 256, player, JammersPayload.Site::x, JammersPayload.Site::z)), new CustomPacketPayload[0]
                );
            }
        }
    }

    public static void onServerStopping(ServerStoppingEvent event) {
        sent.clear();
    }
}
