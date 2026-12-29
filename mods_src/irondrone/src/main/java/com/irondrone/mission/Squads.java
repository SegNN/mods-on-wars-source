package com.irondrone.mission;

import com.irondrone.network.SquadPayload;
import com.mojang.authlib.GameProfile;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ClickEvent.Action;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.GameProfileCache;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedData.Factory;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

public final class Squads extends SavedData {
    private static final String NAME = "irondrone_squads";
    private final Map<String, Squads.Squad> squads = new LinkedHashMap<>();
    private final Map<UUID, Squads.Squad> of = new HashMap<>();
    public static final int MOST = 64;
    private static final int INVITE_TICKS = 2400;
    private final Map<UUID, Map<UUID, Integer>> invites = new HashMap<>();

    public static Squads get(MinecraftServer server) {
        return (Squads)server.overworld().getDataStorage().computeIfAbsent(new Factory<>(Squads::new, Squads::load, null), "irondrone_squads");
    }

    public static boolean allied(@Nullable MinecraftServer server, @Nullable UUID a, @Nullable UUID b) {
        if (a == null || b == null) {
            return false;
        } else if (a.equals(b)) {
            return true;
        } else if (server == null) {
            return false;
        } else {
            Squads.Squad sa = get(server).of.get(a);
            if (sa != null && sa == get(server).of.get(b)) {
                return true;
            } else {
                ServerPlayer pa = server.getPlayerList().getPlayer(a);
                ServerPlayer pb = server.getPlayerList().getPlayer(b);
                return pa != null && pb != null && pa.getTeam() != null && pa.getTeam() == pb.getTeam();
            }
        }
    }

    @Nullable
    public Squads.Squad of(UUID player) {
        return this.of.get(player);
    }

    @Nullable
    public Squads.Squad named(String name) {
        return this.squads.get(name.toLowerCase(Locale.ROOT));
    }

    public static void act(ServerPlayer me, byte action, UUID who) {
        MinecraftServer server = me.server;
        Squads data = get(server);
        if (action == 0) {
            ServerPlayer them = server.getPlayerList().getPlayer(who);
            if (them != null && them != me) {
                invite(me, them);
            }
        } else if (action == 1) {
            Squads.Squad mine = data.of(me.getUUID());
            if (mine != null && !me.getUUID().equals(mine.leader)) {
                tell(me, ChatFormatting.YELLOW, "not_leader");
            } else if (mine != null && !who.equals(me.getUUID()) && data.of(who) == mine) {
                data.remove(who);
                ServerPlayer them = server.getPlayerList().getPlayer(who);
                if (them != null) {
                    tell(them, ChatFormatting.YELLOW, "removed_you", me.getDisplayName());
                }
            }
        } else if (action == 2) {
            data.remove(me.getUUID());
        } else if (action == 3) {
            accept(me, who);
        } else if (action == 4) {
            decline(me, who);
        }

        sync(server);
    }

    private static void tell(ServerPlayer player, ChatFormatting colour, String key, Object... args) {
        player.sendSystemMessage(Component.translatable("message.irondrone.squad." + key, args).withStyle(colour));
    }

    public static boolean invite(ServerPlayer me, ServerPlayer them) {
        Squads data = get(me.server);
        Squads.Squad mine = data.of(me.getUUID());
        Squads.Squad theirs = data.of(them.getUUID());
        if (mine != null && !me.getUUID().equals(mine.leader)) {
            tell(me, ChatFormatting.YELLOW, "not_leader");
            return false;
        } else if (mine != null && mine == theirs) {
            tell(me, ChatFormatting.YELLOW, "member", them.getDisplayName());
            return false;
        } else if (theirs != null && theirs.members.size() > 1) {
            tell(me, ChatFormatting.YELLOW, "busy", them.getDisplayName());
            return false;
        } else if (!data.asked(me.getUUID(), them.getUUID()) || mine != null && mine.members.size() != 1) {
            if (data.asked(them.getUUID(), me.getUUID())) {
                tell(me, ChatFormatting.YELLOW, "asked", them.getDisplayName());
                return false;
            } else {
                data.invites.computeIfAbsent(them.getUUID(), k -> new LinkedHashMap<>()).put(me.getUUID(), me.server.getTickCount() + 2400);
                tell(me, ChatFormatting.GREEN, "invited", them.getDisplayName());
                String name = me.getGameProfile().getName();
                them.sendSystemMessage(
                    Component.translatable("message.irondrone.squad.invite", new Object[]{me.getDisplayName()})
                        .withStyle(ChatFormatting.YELLOW)
                        .append(" ")
                        .append(answer("accept", name, ChatFormatting.GREEN))
                        .append(" ")
                        .append(answer("decline", name, ChatFormatting.RED))
                );
                return true;
            }
        } else {
            return accept(me, them.getUUID());
        }
    }

    private static Component answer(String word, String name, ChatFormatting colour) {
        return Component.translatable("message.irondrone.squad." + word)
            .withStyle(s -> s.withColor(colour).withClickEvent(new ClickEvent(Action.RUN_COMMAND, "/squad " + word + " " + name)));
    }

    private boolean asked(UUID who, UUID by) {
        return this.invites.getOrDefault(who, Map.of()).containsKey(by);
    }

    public static boolean accept(ServerPlayer me, UUID by) {
        Squads data = get(me.server);
        Squads.Squad mine = data.of(me.getUUID());
        if (!data.asked(me.getUUID(), by)) {
            tell(me, ChatFormatting.YELLOW, "no_invite");
            return false;
        } else if (mine != null && mine.members.size() > 1) {
            tell(me, ChatFormatting.YELLOW, "already", mine.name);
            return false;
        } else {
            Squads.Squad theirs = data.of(by);
            if (theirs != null && theirs.members.size() >= 64) {
                tell(me, ChatFormatting.YELLOW, "full", theirs.name);
                return false;
            } else {
                data.invites.get(me.getUUID()).remove(by);
                if (theirs == null) {
                    theirs = data.create(nameOf(me.server, by), by);
                } else if (!by.equals(theirs.leader)) {
                    tell(me, ChatFormatting.YELLOW, "no_invite");
                    return false;
                }

                data.add(theirs, me.getUUID());
                data.invites.remove(me.getUUID());
                tell(me, ChatFormatting.GREEN, "joined", theirs.name);
                ServerPlayer them = me.server.getPlayerList().getPlayer(by);
                if (them != null) {
                    tell(them, ChatFormatting.GREEN, "with", me.getDisplayName());
                }

                return true;
            }
        }
    }

    public static boolean decline(ServerPlayer me, UUID by) {
        Squads data = get(me.server);
        if (!data.asked(me.getUUID(), by)) {
            tell(me, ChatFormatting.YELLOW, "no_invite");
            return false;
        } else {
            data.invites.get(me.getUUID()).remove(by);
            tell(me, ChatFormatting.YELLOW, "declined", nameOf(me.server, by));
            ServerPlayer them = me.server.getPlayerList().getPlayer(by);
            if (them != null) {
                tell(them, ChatFormatting.YELLOW, "declined_by", me.getDisplayName());
            }

            return true;
        }
    }

    @Nullable
    public UUID inviter(MinecraftServer server, UUID who, @Nullable String name) {
        UUID last = null;

        for (UUID by : this.invites.getOrDefault(who, Map.of()).keySet()) {
            if (name == null || name.equalsIgnoreCase(nameOf(server, by))) {
                last = by;
            }
        }

        return last;
    }

    public static void tick(MinecraftServer server) {
        if (server.getTickCount() % 20 == 0) {
            Squads data = get(server);
            boolean gone = false;

            for (Map<UUID, Integer> asked : data.invites.values()) {
                gone |= asked.values().removeIf(till -> server.getTickCount() > till);
            }

            data.invites.values().removeIf(Map::isEmpty);
            if (gone) {
                sync(server);
            }
        }
    }

    public static void sync(MinecraftServer server) {
        Squads data = get(server);

        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            UUID me = p.getUUID();
            Squads.Squad s = data.of(me);
            List<UUID> ids = (List<UUID>)(s == null ? List.of() : new ArrayList<>(s.members));
            List<UUID> asked = data.invites.entrySet().stream().filter(e -> e.getValue().containsKey(me)).map(Entry::getKey).limit(64L).toList();
            List<UUID> by = data.invites.getOrDefault(me, Map.of()).keySet().stream().limit(64L).toList();
            PacketDistributor.sendToPlayer(
                p, new SquadPayload(ids, names(server, ids), s == null ? Util.NIL_UUID : s.leader, asked, by, names(server, by)), new CustomPacketPayload[0]
            );
        }
    }

    private static List<String> names(MinecraftServer server, List<UUID> ids) {
        return ids.stream().map(id -> nameOf(server, id)).toList();
    }

    private static String nameOf(MinecraftServer server, UUID id) {
        ServerPlayer p = server.getPlayerList().getPlayer(id);
        if (p != null) {
            return p.getGameProfile().getName();
        } else {
            GameProfileCache cache = server.getProfileCache();
            return cache == null ? id.toString().substring(0, 8) : cache.get(id).<String>map(GameProfile::getName).orElse(id.toString().substring(0, 8));
        }
    }

    public Squads.Squad create(String name, UUID leader) {
        String base = name;

        for (int n = 2; this.named(name) != null; n++) {
            name = base + " " + n;
        }

        Squads.Squad s = new Squads.Squad(name, leader);
        this.squads.put(name.toLowerCase(Locale.ROOT), s);
        this.of.put(leader, s);
        this.setDirty();
        return s;
    }

    public void add(Squads.Squad squad, UUID player) {
        this.remove(player);
        squad.members.add(player);
        this.of.put(player, squad);
        this.setDirty();
    }

    @Nullable
    public Squads.Squad remove(UUID player) {
        this.invites.values().forEach(asked -> asked.remove(player));
        Squads.Squad s = this.of.remove(player);
        if (s == null) {
            return null;
        } else {
            s.members.remove(player);
            if (s.members.isEmpty()) {
                this.squads.remove(s.name.toLowerCase(Locale.ROOT));
            } else if (player.equals(s.leader)) {
                s.leader = s.members.iterator().next();
            }

            this.setDirty();
            return s;
        }
    }

    public CompoundTag save(CompoundTag tag, Provider registries) {
        ListTag list = new ListTag();

        for (Squads.Squad s : this.squads.values()) {
            CompoundTag t = new CompoundTag();
            t.putString("Name", s.name);
            t.put("Leader", NbtUtils.createUUID(s.leader));
            ListTag members = new ListTag();

            for (UUID m : s.members) {
                members.add(NbtUtils.createUUID(m));
            }

            t.put("Members", members);
            list.add(t);
        }

        tag.put("Squads", list);
        return tag;
    }

    private static Squads load(CompoundTag tag, Provider registries) {
        Squads data = new Squads();

        for (Tag e : tag.getList("Squads", 10)) {
            CompoundTag t = (CompoundTag)e;
            Squads.Squad s = new Squads.Squad(t.getString("Name"), NbtUtils.loadUUID(t.get("Leader")));

            for (Tag m : t.getList("Members", 11)) {
                s.members.add(NbtUtils.loadUUID(m));
            }

            data.squads.put(s.name.toLowerCase(Locale.ROOT), s);

            for (UUID m : s.members) {
                data.of.put(m, s);
            }
        }

        return data;
    }

    public static final class Squad {
        public final String name;
        public UUID leader;
        public final LinkedHashSet<UUID> members = new LinkedHashSet<>();

        Squad(String name, UUID leader) {
            this.name = name;
            this.leader = leader;
            this.members.add(leader);
        }
    }
}
