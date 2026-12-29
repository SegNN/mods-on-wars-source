package com.irondrone.mission;

import com.irondrone.entity.Su24mEntity;
import com.irondrone.network.JetsPayload;
import com.irondrone.network.Nearest;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent.Post;
import net.neoforged.neoforge.network.PacketDistributor;

public final class JetWatch {
    private static final int EVERY = 10;
    private static final Set<UUID> sent = new HashSet<>();

    private JetWatch() {
    }

    public static void onServerTick(Post event) {
        if (event.getServer().getTickCount() % 10 == 0) {
            for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
                UUID me = player.getUUID();
                List<JetsPayload.Jet> mine = new ArrayList<>();

                for (Su24mEntity jet : List.copyOf(Su24mEntity.LOADED)) {
                    if (!jet.isRemoved()
                        && !jet.isWreck()
                        && jet.level() == player.level()
                        && (Squads.allied(event.getServer(), me, jet.owner()) || jet.pilot() == player)) {
                        mine.add(
                            new JetsPayload.Jet(
                                jet.getId(),
                                (float)jet.getX(),
                                (float)jet.getZ(),
                                jet.getYRot(),
                                (float)jet.heightOverGround(),
                                (float)jet.groundSpeed(),
                                jet.missiles(),
                                jet.flying(),
                                JetsPayload.kindOf(jet)
                            )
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
                    player, new JetsPayload(Nearest.cut(mine, 64, player, JetsPayload.Jet::x, JetsPayload.Jet::z)), new CustomPacketPayload[0]
                );
            }
        }
    }

    public static void onServerStopping(ServerStoppingEvent event) {
        sent.clear();
    }
}
