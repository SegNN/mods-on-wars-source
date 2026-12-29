package com.irondrone.mission;

import com.irondrone.entity.Artillery;
import com.irondrone.entity.MunitionChunkLoader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.tick.ServerTickEvent.Post;
import org.jetbrains.annotations.Nullable;

public final class BatteryOrders {
    private static final int WAIT = 300;
    private static final List<BatteryOrders.Pending> PENDING = new ArrayList<>();

    private BatteryOrders() {
    }

    public static void give(ServerLevel level, AirDefenceSites.Site site, ServerPlayer player, @Nullable BlockPos target, int rounds, int area) {
        PENDING.removeIf(p -> p.battery().equals(site.uuid()) && letGo(level.getServer(), p));
        if (level.getEntity(site.uuid()) instanceof Artillery a) {
            a.order(player, target, rounds, area);
        } else if (target != null) {
            long chunk = ChunkPos.asLong(BlockPos.containing(site.x(), 0.0, site.z()));
            UUID ticket = UUID.nameUUIDFromBytes(("irondrone:order:" + site.uuid()).getBytes(StandardCharsets.UTF_8));
            MunitionChunkLoader.hold(level, ticket, chunk, true);
            PENDING.add(
                new BatteryOrders.Pending(site.uuid(), level.dimension(), chunk, ticket, player.getUUID(), target, rounds, area, level.getGameTime() + 300L)
            );
            player.displayClientMessage(Component.translatable("message.irondrone.battery.linking"), true);
        }
    }

    public static void onServerTick(Post event) {
        if (!PENDING.isEmpty()) {
            MinecraftServer server = event.getServer();
            PENDING.removeIf(p -> {
                ServerLevel level = server.getLevel(p.dimension());
                ServerPlayer player = server.getPlayerList().getPlayer(p.player());
                if (level != null && player != null) {
                    if (level.getEntity(p.battery()) instanceof Artillery a) {
                        a.order(player, p.target(), p.rounds(), p.area());
                        return letGo(server, p);
                    } else if (level.getGameTime() > p.until()) {
                        player.displayClientMessage(Component.translatable("message.irondrone.battery.lost").withStyle(ChatFormatting.RED), true);
                        return letGo(server, p);
                    } else {
                        return false;
                    }
                } else {
                    return letGo(server, p);
                }
            });
        }
    }

    private static boolean letGo(MinecraftServer server, BatteryOrders.Pending p) {
        ServerLevel level = server.getLevel(p.dimension());
        if (level != null) {
            MunitionChunkLoader.letGo(level, p.ticket(), p.chunk(), true);
        }

        return true;
    }

    private record Pending(UUID battery, ResourceKey<Level> dimension, long chunk, UUID ticket, UUID player, BlockPos target, int rounds, int area, long until) {
    }
}
