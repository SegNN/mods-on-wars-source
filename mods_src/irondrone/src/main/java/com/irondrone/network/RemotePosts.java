package com.irondrone.network;

import com.irondrone.entity.CommandPostEntity;
import com.irondrone.entity.MunitionChunkLoader;
import com.irondrone.item.ControlTabletItem;
import com.irondrone.mission.CommandPosts;
import com.irondrone.mission.Squads;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

public final class RemotePosts {
    private static final int KEEP_FOR = 60;
    private static final int CALL_FOR = 200;
    private static final Map<UUID, RemotePosts.Link> links = new HashMap<>();

    private RemotePosts() {
    }

    static void handle(ServerPlayer player, PostRemotePayload p) {
        switch (p.action()) {
            case 0:
                list(player);
                break;
            case 1:
                open(player, p.post());
                break;
            case 2:
                keep(player, p.id());
                break;
            case 3:
                close(player.getUUID());
        }
    }

    static boolean laptop(ServerPlayer player) {
        return player.getMainHandItem().getItem() instanceof ControlTabletItem || player.getOffhandItem().getItem() instanceof ControlTabletItem;
    }

    private static boolean mayCommand(MinecraftServer server, ServerPlayer player, @Nullable UUID owner) {
        return owner == null || owner.equals(player.getUUID()) || Squads.allied(server, owner, player.getUUID());
    }

    private static void list(ServerPlayer player) {
        if (laptop(player)) {
            List<PostListPayload.Entry> posts = new ArrayList<>();
            CommandPosts.get(player.server)
                .all()
                .stream()
                .filter(p -> p.dimension() == player.level().dimension() && mayCommand(player.server, player, p.owner()))
                .sorted(Comparator.comparingDouble(p -> Mth.square(p.x() - player.getX()) + Mth.square(p.z() - player.getZ())))
                .forEach(
                    p -> posts.add(new PostListPayload.Entry(p.uuid(), p.type(), (int)Math.round(Math.hypot(p.x() - player.getX(), p.z() - player.getZ()))))
                );
            PacketDistributor.sendToPlayer(player, new PostListPayload(posts), new CustomPacketPayload[0]);
        }
    }

    private static void open(ServerPlayer player, UUID uuid) {
        CommandPosts.Post post = CommandPosts.get(player.server).get(uuid);
        if (laptop(player) && post != null && post.dimension() == player.level().dimension() && mayCommand(player.server, player, post.owner())) {
            close(player.getUUID());
            ServerLevel level = player.serverLevel();
            long chunk = ChunkPos.asLong(Mth.floor(post.x()) >> 4, Mth.floor(post.z()) >> 4);
            MunitionChunkLoader.hold(level, ticket(player.getUUID()), chunk, true);
            links.put(player.getUUID(), new RemotePosts.Link(uuid, level, chunk, (long)(level.getServer().getTickCount() + 200), false));
            player.displayClientMessage(Component.translatable("message.irondrone.post.calling"), true);
        } else {
            player.displayClientMessage(Component.translatable("message.irondrone.post.lost").withStyle(ChatFormatting.YELLOW), true);
        }
    }

    private static void keep(ServerPlayer player, int id) {
        RemotePosts.Link l = links.get(player.getUUID());
        if (l != null && l.up() && l.level().getEntity(id) instanceof CommandPostEntity post && post.getUUID().equals(l.post())) {
            links.put(player.getUUID(), new RemotePosts.Link(l.post(), l.level(), l.chunk(), (long)(player.server.getTickCount() + 60), true));
        }
    }

    private static void close(UUID player) {
        RemotePosts.Link l = links.remove(player);
        if (l != null) {
            MunitionChunkLoader.letGo(l.level(), ticket(player), l.chunk(), true);
        }
    }

    private static UUID ticket(UUID player) {
        return new UUID(player.getMostSignificantBits() ^ 82808249339467L, player.getLeastSignificantBits());
    }

    public static void tick(MinecraftServer server) {
        if (!links.isEmpty()) {
            long now = server.getTickCount();
            Iterator<Entry<UUID, RemotePosts.Link>> it = links.entrySet().iterator();

            while (it.hasNext()) {
                Entry<UUID, RemotePosts.Link> e = it.next();
                RemotePosts.Link l = e.getValue();
                ServerPlayer player = server.getPlayerList().getPlayer(e.getKey());
                CommandPostEntity post = l.level().getEntity(l.post()) instanceof CommandPostEntity p && !p.isRemoved() && !p.isWreck() ? p : null;
                boolean gone = player == null
                    || player.level() != l.level()
                    || !laptop(player)
                    || now > l.until()
                    || post != null && !mayCommand(server, player, post.owner())
                    || l.up() && post == null;
                if (!gone) {
                    if (post != null) {
                        long chunk = post.chunkPosition().toLong();
                        if (chunk != l.chunk()) {
                            MunitionChunkLoader.hold(l.level(), ticket(e.getKey()), chunk, true);
                            MunitionChunkLoader.letGo(l.level(), ticket(e.getKey()), l.chunk(), true);
                        }

                        if (!l.up()) {
                            e.setValue(new RemotePosts.Link(l.post(), l.level(), chunk, now + 60L, true));
                            PacketDistributor.sendToPlayer(player, post.link(true), new CustomPacketPayload[0]);
                        } else if (chunk != l.chunk()) {
                            e.setValue(new RemotePosts.Link(l.post(), l.level(), chunk, l.until(), true));
                        }
                    }
                } else {
                    if (player != null && (l.up() ? post == null : now > l.until())) {
                        player.displayClientMessage(
                            Component.translatable(l.up() ? "message.irondrone.post.lost" : "message.irondrone.post.silent").withStyle(ChatFormatting.YELLOW),
                            true
                        );
                    }

                    MunitionChunkLoader.letGo(l.level(), ticket(e.getKey()), l.chunk(), true);
                    it.remove();
                }
            }
        }
    }

    public static boolean controls(ServerPlayer player, CommandPostEntity post) {
        RemotePosts.Link l = links.get(player.getUUID());
        return l != null
            && l.up()
            && l.post().equals(post.getUUID())
            && l.level() == post.level()
            && laptop(player)
            && mayCommand(player.server, player, post.owner());
    }

    public static List<ServerPlayer> watchers(CommandPostEntity post) {
        List<ServerPlayer> out = new ArrayList<>();
        if (!links.isEmpty() && post.level() instanceof ServerLevel level) {
            for (Entry<UUID, RemotePosts.Link> e : links.entrySet()) {
                ServerPlayer p = level.getServer().getPlayerList().getPlayer(e.getKey());
                if (p != null && e.getValue().up() && e.getValue().post().equals(post.getUUID()) && controls(p, post)) {
                    out.add(p);
                }
            }

            return out;
        } else {
            return out;
        }
    }

    public static void clear() {
        links.clear();
    }

    private record Link(UUID post, ServerLevel level, long chunk, long until, boolean up) {
    }
}
