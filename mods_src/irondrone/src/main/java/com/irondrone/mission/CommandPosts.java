package com.irondrone.mission;

import com.irondrone.entity.CommandPostEntity;
import com.irondrone.entity.SirenEntity;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedData.Factory;
import org.jetbrains.annotations.Nullable;

public final class CommandPosts extends SavedData {
    private static final String NAME = "irondrone_command_posts";
    private final Map<UUID, CommandPosts.Post> posts = new LinkedHashMap<>();

    public static CommandPosts get(MinecraftServer server) {
        return (CommandPosts)server.overworld()
            .getDataStorage()
            .computeIfAbsent(new Factory<>(CommandPosts::new, CommandPosts::load, null), "irondrone_command_posts");
    }

    public Collection<CommandPosts.Post> all() {
        return this.posts.values();
    }

    @Nullable
    public CommandPosts.Post get(UUID uuid) {
        return this.posts.get(uuid);
    }

    public void update(CommandPostEntity post) {
        CommandPosts.Post was = this.posts.get(post.getUUID());
        CommandPosts.Post now = new CommandPosts.Post(
            post.getUUID(),
            BuiltInRegistries.ENTITY_TYPE.getKey(post.getType()).toString(),
            post.level().dimension(),
            post.getX(),
            post.getY(),
            post.getZ(),
            post.owner(),
            post.autoAlerts(),
            (byte)post.alert().ordinal(),
            post.alertAt(),
            post.voice(),
            post.ownAlerts()
        );
        if (was == null
            || !was.type().equals(now.type())
            || was.dimension() != now.dimension()
            || !Objects.equals(was.owner(), now.owner())
            || was.autoAlerts() != now.autoAlerts()
            || was.alert() != now.alert()
            || was.alertAt() != now.alertAt()
            || was.voice() != now.voice()
            || was.ownAlerts() != now.ownAlerts()
            || Math.abs(was.x() - now.x()) + Math.abs(was.y() - now.y()) + Math.abs(was.z() - now.z()) > 1.0) {
            this.posts.put(now.uuid(), now);
            this.setDirty();
        }
    }

    public void remove(UUID uuid) {
        if (this.posts.remove(uuid) != null) {
            this.setDirty();
        }
    }

    public CompoundTag save(CompoundTag tag, Provider registries) {
        ListTag list = new ListTag();

        for (CommandPosts.Post p : this.posts.values()) {
            CompoundTag t = new CompoundTag();
            t.putUUID("Id", p.uuid());
            t.putString("Type", p.type());
            t.putString("Dim", p.dimension().location().toString());
            t.putDouble("X", p.x());
            t.putDouble("Y", p.y());
            t.putDouble("Z", p.z());
            if (p.owner() != null) {
                t.putUUID("Owner", p.owner());
            }

            t.putBoolean("AutoAlerts", p.autoAlerts());
            t.putByte("Alert", p.alert());
            t.putLong("AlertAt", p.alertAt());
            t.putByte("Voice", p.voice());
            t.putBoolean("OwnAlerts", p.ownAlerts());
            list.add(t);
        }

        tag.put("Posts", list);
        return tag;
    }

    private static CommandPosts load(CompoundTag tag, Provider registries) {
        CommandPosts data = new CommandPosts();

        for (Tag e : tag.getList("Posts", 10)) {
            CompoundTag t = (CompoundTag)e;
            ResourceLocation dim = ResourceLocation.tryParse(t.getString("Dim"));
            if (dim != null && t.hasUUID("Id")) {
                CommandPosts.Post p = new CommandPosts.Post(
                    t.getUUID("Id"),
                    t.getString("Type"),
                    ResourceKey.create(Registries.DIMENSION, dim),
                    t.getDouble("X"),
                    t.getDouble("Y"),
                    t.getDouble("Z"),
                    t.hasUUID("Owner") ? t.getUUID("Owner") : null,
                    t.getBoolean("AutoAlerts"),
                    t.getByte("Alert"),
                    t.getLong("AlertAt"),
                    t.getByte("Voice"),
                    t.getBoolean("OwnAlerts")
                );
                data.posts.put(p.uuid(), p);
            }
        }

        return data;
    }

    public record Post(
        UUID uuid,
        String type,
        ResourceKey<Level> dimension,
        double x,
        double y,
        double z,
        @Nullable UUID owner,
        boolean autoAlerts,
        byte alert,
        long alertAt,
        byte voice,
        boolean ownAlerts
    ) {
        public SirenEntity.Alert said(long now) {
            SirenEntity.Alert[] all = SirenEntity.Alert.values();
            SirenEntity.Alert a = all[Math.floorMod(this.alert, all.length)];
            return a == SirenEntity.Alert.CLEAR && now - this.alertAt >= 240L ? SirenEntity.Alert.NONE : a;
        }
    }
}
