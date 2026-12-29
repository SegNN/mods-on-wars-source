package com.irondrone.client;

import com.irondrone.network.SquadPayload;
import java.util.List;
import java.util.UUID;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import org.jetbrains.annotations.Nullable;

public final class SquadClient {
    private static SquadPayload now = new SquadPayload(List.of(), List.of(), Util.NIL_UUID, List.of(), List.of(), List.of());

    private SquadClient() {
    }

    public static void set(SquadPayload payload) {
        now = payload;
    }

    public static List<UUID> members() {
        return now.members();
    }

    public static boolean commands(@Nullable UUID owner) {
        Minecraft mc = Minecraft.getInstance();
        if (owner != null && mc.player != null && !owner.equals(mc.player.getUUID())) {
            if (now.members().contains(owner)) {
                return true;
            } else {
                PlayerInfo by = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(owner);
                return by != null && by.getTeam() != null && by.getTeam() == mc.player.getTeam();
            }
        } else {
            return true;
        }
    }

    public static UUID leader() {
        return now.leader();
    }

    public static List<UUID> asked() {
        return now.asked();
    }

    public static List<UUID> invites() {
        return now.invites();
    }

    public static String name(UUID id) {
        int i = now.members().indexOf(id);
        int k = now.invites().indexOf(id);
        return i >= 0 && i < now.names().size()
            ? now.names().get(i)
            : (k >= 0 && k < now.inviters().size() ? now.inviters().get(k) : id.toString().substring(0, 8));
    }
}
