package com.irondrone.entity;

import com.irondrone.mission.CommandPosts;
import com.irondrone.mission.Sirens;
import com.irondrone.mission.Squads;
import com.irondrone.network.SirenAlertsPayload;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

public final class SirenAlerts {
    public static final double HEAR = 640.0;
    private static final int CHECK = 20;
    private static final int CALM = 2400;
    private static final int STEP_DOWN = 10;
    private static final Set<UUID> told = new HashSet<>();

    private SirenAlerts() {
    }

    public static void tick(MinecraftServer server) {
        if (server.getTickCount() % 20 == 0) {
            Sirens sirens = Sirens.get(server);
            if (!sirens.all().isEmpty() || !told.isEmpty()) {
                boolean changed = false;

                for (Sirens.Siren s : sirens.all()) {
                    ServerLevel level = server.getLevel(s.dimension);
                    if (level != null) {
                        SirenEntity.Alert was = s.alert;
                        step(server, level, s);
                        changed |= s.alert != was;
                        if (level.getEntity(s.uuid) instanceof SirenEntity siren) {
                            siren.show(s.alert);
                        }
                    }
                }

                if (changed) {
                    sirens.setDirty();
                }

                tell(server, sirens);
            }
        }
    }

    private static void step(MinecraftServer server, ServerLevel level, Sirens.Siren s) {
        boolean muted = !s.on || s.muted;
        CommandPosts.Post post = muted ? null : commandPost(server, level, s);
        s.voice = post == null ? 0 : post.voice();
        if (post != null && !post.autoAlerts()) {
            s.quiet = 0;
            s.clearing = 0;
            s.downgrade = 0;
            s.alert = post.said(level.getGameTime());
        } else {
            SirenEntity.Alert threat = muted ? SirenEntity.Alert.NONE : threat(server, level, s, post != null && post.ownAlerts());
            SirenEntity.Alert now = s.alert;
            if (threat == SirenEntity.Alert.NONE) {
                s.downgrade = 0;
                if (muted) {
                    s.alert = SirenEntity.Alert.NONE;
                } else if (now == SirenEntity.Alert.CLEAR) {
                    if ((s.clearing += 20) >= 240) {
                        s.alert = SirenEntity.Alert.NONE;
                    }
                } else if (now != SirenEntity.Alert.NONE && (s.quiet += 20) >= 2400) {
                    s.clearing = 0;
                    s.alert = SirenEntity.Alert.CLEAR;
                }
            } else {
                s.quiet = 0;
                s.clearing = 0;
                boolean up = now == SirenEntity.Alert.NONE || now == SirenEntity.Alert.CLEAR || threat.ordinal() > now.ordinal();
                if (threat == now || up || ++s.downgrade >= 10) {
                    s.downgrade = 0;
                    s.alert = threat;
                }
            }
        }
    }

    private static SirenEntity.Alert threat(MinecraftServer server, ServerLevel level, Sirens.Siren s, boolean own) {
        List<AirDefence> sites = AirDefence.LOADED.stream().filter(d -> {
            Entity e = d.entity();
            return !e.isRemoved() && e.level() == level && (s.owner == null || ours(server, s, d.owner())) && near(s, e.getX(), e.getZ(), 512.0);
        }).toList();
        List<RadarTruckEntity> radars = RadarTruckEntity.LOADED
            .stream()
            .filter(
                rx -> !rx.isRemoved()
                    && !rx.isWreck()
                    && rx.level() == level
                    && (s.owner == null || ours(server, s, rx.owner()))
                    && near(s, rx.getX(), rx.getZ(), 512.0)
            )
            .toList();
        if (sites.isEmpty() && radars.isEmpty()) {
            return SirenEntity.Alert.NONE;
        } else {
            for (HimarsRocketEntity r : HimarsRocketEntity.ballistic(level)) {
                if ((own || !ours(server, s, r.ownerId())) && (radars.stream().anyMatch(t -> t.sees(r)) || sites.stream().anyMatch(d -> spots(d, r)))) {
                    return SirenEntity.Alert.RED_BALLISTIC;
                }
            }

            boolean drones = false;

            for (GuidedMunition m : List.copyOf(GuidedMunition.TRACKED)) {
                if (!m.isRemoved()
                    && m.isFlying()
                    && m.getState() != GuidedMunition.State.FALLING
                    && m.level() == level
                    && (own || !ours(server, s, m.ownerId()))) {
                    boolean seen = sites.stream().anyMatch(d -> AirDefence.noticed(d, m)) || radars.stream().anyMatch(rx -> rx.sees(m));
                    if (seen) {
                        if (SirenEntity.missile(m)) {
                            return SirenEntity.Alert.RED_MISSILE;
                        }

                        drones = true;
                    }
                }
            }

            return drones ? SirenEntity.Alert.YELLOW : SirenEntity.Alert.NONE;
        }
    }

    private static boolean spots(AirDefence site, Entity e) {
        double reach = site.reach() * 1.25;
        Entity at = site.entity();
        return Mth.square(e.getX() - at.getX()) + Mth.square(e.getZ() - at.getZ()) <= reach * reach;
    }

    @Nullable
    private static CommandPosts.Post commandPost(MinecraftServer server, ServerLevel level, Sirens.Siren s) {
        if (s.owner == null) {
            return null;
        } else {
            CommandPosts.Post best = null;
            double nearest = Double.MAX_VALUE;

            for (CommandPosts.Post p : CommandPosts.get(server).all()) {
                double d = Mth.square(p.x() - s.x) + Mth.square(p.z() - s.z);
                if (p.dimension() == level.dimension() && ours(server, s, p.owner()) && d < nearest) {
                    nearest = d;
                    best = p;
                }
            }

            return best;
        }
    }

    private static boolean near(Sirens.Siren s, double x, double z, double reach) {
        return Mth.square(x - s.x) + Mth.square(z - s.z) <= reach * reach;
    }

    private static boolean ours(MinecraftServer server, Sirens.Siren s, @Nullable UUID who) {
        return s.owner != null && who != null && (who.equals(s.owner) || Squads.allied(server, s.owner, who));
    }

    private static void tell(MinecraftServer server, Sirens sirens) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            List<SirenAlertsPayload.Entry> heard = new ArrayList<>();

            for (Sirens.Siren s : sirens.all()) {
                if (s.alert != SirenEntity.Alert.NONE
                    && s.dimension == player.level().dimension()
                    && Mth.square(s.x - player.getX()) + Mth.square(s.y - player.getY()) + Mth.square(s.z - player.getZ()) <= 409600.0) {
                    heard.add(new SirenAlertsPayload.Entry(s.uuid, s.x, s.y, s.z, (byte)s.alert.ordinal(), s.voice));
                }
            }

            if (!heard.isEmpty() || told.remove(player.getUUID())) {
                PacketDistributor.sendToPlayer(player, new SirenAlertsPayload(heard), new CustomPacketPayload[0]);
            }

            if (!heard.isEmpty()) {
                told.add(player.getUUID());
            }
        }
    }

    public static void clear() {
        told.clear();
    }
}
