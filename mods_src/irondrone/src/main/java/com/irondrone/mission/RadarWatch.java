package com.irondrone.mission;

import com.irondrone.entity.FireRules;
import com.irondrone.entity.GuidedMunition;
import com.irondrone.entity.HimarsRocketEntity;
import com.irondrone.entity.MunitionTypes;
import com.irondrone.entity.RadarTruckEntity;
import com.irondrone.entity.SamVehicle;
import com.irondrone.entity.Su24mEntity;
import com.irondrone.network.Nearest;
import com.irondrone.network.RadarContactsPayload;
import com.irondrone.network.RadarScopePayload;
import com.irondrone.network.SamContactsPayload;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent.Post;
import net.neoforged.neoforge.network.PacketDistributor;

public final class RadarWatch {
    private static final int EVERY = 10;
    private static final int SCOPE_EVERY = 5;
    private static final int CALL_GAP = 40;
    private static final Map<UUID, Set<Integer>> seen = new HashMap<>();
    private static final Map<UUID, Long> called = new HashMap<>();

    private RadarWatch() {
    }

    public static void onServerTick(Post event) {
        int tick = event.getServer().getTickCount();
        if (tick % 5 == 0) {
            scopes(event);
            consoles(event.getServer());
        }

        if (tick % 10 == 0) {
            for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
                UUID me = player.getUUID();
                List<RadarTruckEntity> mine = RadarTruckEntity.LOADED
                    .stream()
                    .filter(r -> !r.isRemoved() && !r.isWreck() && r.level() == player.level() && Squads.allied(event.getServer(), me, r.owner()))
                    .toList();
                if (!mine.isEmpty()) {
                    List<RadarTruckEntity> up = mine.stream().filter(RadarTruckEntity::radarUp).toList();
                    List<RadarContactsPayload.Contact> contacts = new ArrayList<>();
                    Set<Integer> ids = new HashSet<>();
                    List<RadarWatch.Fresh> fresh = new ArrayList<>();
                    Set<Integer> before = seen.getOrDefault(me, Set.of());

                    for (Su24mEntity jet : List.copyOf(Su24mEntity.LOADED)) {
                        if (aloft(jet, player.level()) && !friendly(event.getServer(), me, jet) && RadarTruckEntity.seen(up, jet)) {
                            contacts.add(
                                new RadarContactsPayload.Contact(
                                    jet.getId(), typeOf(jet), (float)jet.getX(), (float)jet.getY(), (float)jet.getZ(), jet.getYRot()
                                )
                            );
                            ids.add(jet.getId());
                            if (!before.contains(jet.getId())) {
                                fresh.add(new RadarWatch.Fresh(jet, typeOf(jet)));
                            }
                        }
                    }

                    for (GuidedMunition m : GuidedMunition.airborne(player.level())) {
                        if (!Squads.allied(event.getServer(), me, m.ownerId()) && RadarTruckEntity.seen(up, m)) {
                            contacts.add(
                                new RadarContactsPayload.Contact(
                                    m.getId(), MunitionTypes.shown(m).id, (float)m.getX(), (float)m.getY(), (float)m.getZ(), m.getYRot()
                                )
                            );
                            ids.add(m.getId());
                            if (!before.contains(m.getId())) {
                                fresh.add(new RadarWatch.Fresh(m, MunitionTypes.shown(m).id));
                            }
                        }
                    }

                    List<RadarContactsPayload.Radar> radars = mine.stream()
                        .map(r -> new RadarContactsPayload.Radar(r.type(), (float)r.getX(), (float)r.getZ(), r.getYRot(), (float)r.range(), r.radarUp()))
                        .toList();
                    PacketDistributor.sendToPlayer(
                        player,
                        new RadarContactsPayload(
                            Nearest.cut(contacts, 512, player, RadarContactsPayload.Contact::x, RadarContactsPayload.Contact::z),
                            Nearest.cut(radars, 64, player, RadarContactsPayload.Radar::x, RadarContactsPayload.Radar::z)
                        ),
                        new CustomPacketPayload[0]
                    );
                    seen.put(me, ids);
                    long now = player.level().getGameTime();
                    if (!fresh.isEmpty() && now - called.getOrDefault(me, -4611686018427387904L) >= 40L) {
                        called.put(me, now);
                        callOut(player, up, fresh);
                    }
                } else if (seen.remove(me) != null) {
                    PacketDistributor.sendToPlayer(player, new RadarContactsPayload(List.of(), List.of()), new CustomPacketPayload[0]);
                }
            }
        }
    }

    private static void scopes(Post event) {
        for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
            if (player.getVehicle() instanceof RadarTruckEntity radar && !radar.isWreck() && radar.isRadar()) {
                List<RadarScopePayload.Blip> blips = new ArrayList<>();
                if (radar.radarUp()) {
                    for (GuidedMunition m : GuidedMunition.airborne(player.level())) {
                        if (radar.sees(m)) {
                            UUID by = m.ownerId();
                            boolean own = Squads.allied(event.getServer(), player.getUUID(), by) || Squads.allied(event.getServer(), radar.owner(), by);
                            blips.add(new RadarScopePayload.Blip(m.getId(), MunitionTypes.shown(m).id, (float)m.getX(), (float)m.getY(), (float)m.getZ(), own));
                        }
                    }

                    for (Su24mEntity jet : List.copyOf(Su24mEntity.LOADED)) {
                        if (aloft(jet, player.level()) && radar.sees(jet)) {
                            boolean own = jet.pilot() == player
                                || friendly(event.getServer(), player.getUUID(), jet)
                                || radar.owner() != null && friendly(event.getServer(), radar.owner(), jet);
                            blips.add(new RadarScopePayload.Blip(jet.getId(), typeOf(jet), (float)jet.getX(), (float)jet.getY(), (float)jet.getZ(), own));
                        }
                    }
                }

                PacketDistributor.sendToPlayer(
                    player,
                    new RadarScopePayload(radar.getId(), Nearest.cut(blips, 512, player, RadarScopePayload.Blip::x, RadarScopePayload.Blip::z)),
                    new CustomPacketPayload[0]
                );
            }
        }
    }

    private static void consoles(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.getVehicle() instanceof SamVehicle sam && sam.hasConsole() && !sam.isWreck() && sam.atConsole(player)) {
                List<SamContactsPayload.Contact> contacts = new ArrayList<>();

                for (GuidedMunition m : GuidedMunition.airborne(sam.level())) {
                    if (FireRules.possible(sam.siteKind(), MunitionTypes.of(m))) {
                        contact(contacts, sam, m, MunitionTypes.shown(m).id, m.getDeltaMovement());
                    }
                }

                if (FireRules.possible(sam.siteKind(), MunitionTypes.SU24M)) {
                    for (Su24mEntity jet : List.copyOf(Su24mEntity.LOADED)) {
                        if (jet.level() == sam.level() && jet.targetable()) {
                            contact(contacts, sam, jet, typeOf(jet), jet.motion());
                        }
                    }
                }

                if (sam.engagesBallistic()) {
                    for (HimarsRocketEntity r : HimarsRocketEntity.ballistic(sam.level())) {
                        contact(contacts, sam, r, MunitionTypes.ATACMS.id, r.getDeltaMovement());
                    }
                }

                PacketDistributor.sendToPlayer(
                    player,
                    new SamContactsPayload(sam.getId(), Nearest.cut(contacts, 512, sam, SamContactsPayload.Contact::x, SamContactsPayload.Contact::z)),
                    new CustomPacketPayload[0]
                );
            }
        }
    }

    private static void contact(List<SamContactsPayload.Contact> to, SamVehicle sam, Entity e, String type, Vec3 v) {
        double range = sam.searchRange();
        if (to.size() < 512 && Mth.square(e.getX() - sam.getX()) + Mth.square(e.getZ() - sam.getZ()) <= range * range) {
            to.add(
                new SamContactsPayload.Contact(
                    e.getId(),
                    BuiltInRegistries.ENTITY_TYPE.getId(e.getType()),
                    type,
                    (float)e.getX(),
                    (float)e.getY(),
                    (float)e.getZ(),
                    (float)v.x,
                    (float)v.y,
                    (float)v.z,
                    e.getYRot()
                )
            );
        }
    }

    private static boolean aloft(Su24mEntity jet, Level level) {
        return !jet.isRemoved() && !jet.isWreck() && jet.level() == level && jet.flying();
    }

    private static boolean friendly(MinecraftServer server, UUID me, Su24mEntity jet) {
        Player pilot = jet.pilot();
        return Squads.allied(server, me, pilot != null ? pilot.getUUID() : jet.owner());
    }

    private static String typeOf(Su24mEntity jet) {
        return EntityType.getKey(jet.getType()).getPath();
    }

    private static void callOut(ServerPlayer player, List<RadarTruckEntity> up, List<RadarWatch.Fresh> fresh) {
        RadarWatch.Fresh nearest = null;
        RadarTruckEntity by = null;
        double best = Double.MAX_VALUE;

        for (RadarWatch.Fresh f : fresh) {
            Entity m = f.entity();

            for (RadarTruckEntity r : up) {
                double d = Mth.square(m.getX() - r.getX()) + Mth.square(m.getZ() - r.getZ());
                if (r.sees(m) && d < best) {
                    best = d;
                    nearest = f;
                    by = r;
                }
            }
        }

        if (nearest != null) {
            double dx = nearest.entity().getX() - by.getX();
            double dz = nearest.entity().getZ() - by.getZ();
            int azimuth = Math.floorMod(Math.round((float)Math.toDegrees(Math.atan2(dx, -dz))), 360);
            Component what = Component.translatable("screen.irondrone.tablet.short." + nearest.type());
            Object[] where = new Object[]{Math.round(Math.sqrt(dx * dx + dz * dz)), String.format("%03d", azimuth)};
            Component text = fresh.size() == 1
                ? Component.translatable("message.irondrone.radar.contact", new Object[]{by.getDisplayName(), what, where[0], where[1]})
                : Component.translatable("message.irondrone.radar.contacts", new Object[]{by.getDisplayName(), fresh.size(), what, where[0], where[1]});
            player.displayClientMessage(text.copy().withStyle(ChatFormatting.RED), false);
            player.playNotifySound((SoundEvent)SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.PLAYERS, 1.0F, 1.5F);
        }
    }

    public static void onServerStopping(ServerStoppingEvent event) {
        seen.clear();
        called.clear();
    }

    private record Fresh(Entity entity, String type) {
    }
}
