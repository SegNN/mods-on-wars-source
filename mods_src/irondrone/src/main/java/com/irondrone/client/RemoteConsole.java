package com.irondrone.client;

import com.irondrone.entity.CommandPostEntity;
import com.irondrone.item.ControlTabletItem;
import com.irondrone.network.PostLinkPayload;
import com.irondrone.network.PostListPayload;
import com.irondrone.network.PostRemotePayload;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

public final class RemoteConsole {
    private static final long ALIVE_MILLIS = 3000L;
    private static List<PostListPayload.Entry> posts = List.of();
    private static int version;
    private static boolean asked;
    private static boolean answered;
    private static final Map<Integer, Long> heard = new HashMap<>();
    @Nullable
    private static CommandPostEntity standIn;

    private RemoteConsole() {
    }

    public static void ask() {
        asked = true;
        PacketDistributor.sendToServer(PostRemotePayload.list(), new CustomPacketPayload[0]);
    }

    public static void refresh() {
        asked = false;
        PacketDistributor.sendToServer(PostRemotePayload.list(), new CustomPacketPayload[0]);
    }

    public static void list(List<PostListPayload.Entry> list) {
        posts = List.copyOf(list);
        version++;
        answered = true;
        if (asked && list.size() == 1) {
            open(list.get(0).uuid());
        }

        asked = false;
    }

    public static List<PostListPayload.Entry> posts() {
        return posts;
    }

    public static int version() {
        return version;
    }

    public static boolean answered() {
        return answered;
    }

    public static void open(UUID post) {
        PacketDistributor.sendToServer(PostRemotePayload.open(post), new CustomPacketPayload[0]);
    }

    public static Component label(PostListPayload.Entry e) {
        String path = e.type().substring(e.type().indexOf(58) + 1);
        Component far = e.distance() < 1000
            ? Component.translatable("screen.irondrone.tablet.post.m", new Object[]{e.distance()})
            : Component.translatable(
                "screen.irondrone.tablet.post.km",
                new Object[]{
                    String.format(Locale.ROOT, "%.1f", e.distance() / 1000.0)
                        .replace('.', (char)(Minecraft.getInstance().getLanguageManager().getSelected().startsWith("ru") ? ',' : '.'))
                }
            );
        return Component.translatable("screen.irondrone.tablet.post.entry", new Object[]{Component.translatable("screen.irondrone.tablet.post." + path), far});
    }

    public static void link(PostLinkPayload p) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && mc.player != null) {
            heard.put(p.id(), System.currentTimeMillis());
            CommandPostEntity post = standIn(p);
            if (p.open()) {
                if (post != null && mc.screen instanceof TabletScreen tablet) {
                    mc.setScreen(new AirDefenceConsoleScreen(post, tablet));
                } else {
                    PacketDistributor.sendToServer(PostRemotePayload.close(p.id()), new CustomPacketPayload[0]);
                }
            }
        }
    }

    @Nullable
    private static CommandPostEntity standIn(PostLinkPayload p) {
        Minecraft mc = Minecraft.getInstance();
        if (standIn == null
            || standIn.getId() != p.id()
            || standIn.level() != mc.level
            || !standIn.getType().equals(EntityType.byString(p.kind()).orElse(null))) {
            standIn = EntityType.byString(p.kind())
                .map(t -> t.create(mc.level))
                .filter(e -> e instanceof CommandPostEntity)
                .map(e -> (CommandPostEntity)e)
                .orElse(null);
            if (standIn == null) {
                return null;
            }

            standIn.setId(p.id());
        }

        standIn.moveTo(p.x(), p.y(), p.z(), p.yRot(), 0.0F);
        standIn.acceptRemote(p);
        return standIn;
    }

    @Nullable
    static CommandPostEntity post(int id) {
        return standIn != null && standIn.getId() == id && standIn.level() == Minecraft.getInstance().level ? standIn : null;
    }

    public static boolean alive(int id) {
        Long at = heard.get(id);
        return at != null && System.currentTimeMillis() - at < 3000L;
    }

    public static void keep(int id) {
        PacketDistributor.sendToServer(PostRemotePayload.keep(id), new CustomPacketPayload[0]);
    }

    public static void close(int id) {
        heard.remove(id);
        PacketDistributor.sendToServer(PostRemotePayload.close(id), new CustomPacketPayload[0]);
    }

    public static boolean laptopInHand(@Nullable Player player) {
        return player != null
            && (player.getMainHandItem().getItem() instanceof ControlTabletItem || player.getOffhandItem().getItem() instanceof ControlTabletItem);
    }
}
