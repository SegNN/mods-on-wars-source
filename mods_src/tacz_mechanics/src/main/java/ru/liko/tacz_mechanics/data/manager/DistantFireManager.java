package ru.liko.tacz_mechanics.data.manager;

import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableMap.Builder;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.JsonOps;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import ru.liko.tacz_mechanics.data.DistantFire;

public class DistantFireManager extends SimpleJsonResourceReloadListener {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final Comparator<DistantFire> COMPARATOR = Comparator.comparingInt(DistantFire::priority)
        .reversed()
        .thenComparing(df -> df.ammoTypes().isEmpty() ? 1 : 0);
    public static final DistantFireManager INSTANCE = new DistantFireManager();
    private final Logger logger = LogUtils.getLogger();
    private Map<ResourceLocation, DistantFire> dataMap = Map.of();
    private List<DistantFire> sortedData = List.of();
    private final Queue<DistantFireManager.DelayedSound> delayedSounds = new ConcurrentLinkedQueue<>();

    private DistantFireManager() {
        super(GSON, "distant_fire_layers");
    }

    protected void apply(Map<ResourceLocation, JsonElement> elements, ResourceManager resourceManager, ProfilerFiller profiler) {
        Builder<ResourceLocation, DistantFire> builder = ImmutableMap.builder();

        for (Entry<ResourceLocation, JsonElement> entry : elements.entrySet()) {
            ResourceLocation id = entry.getKey();
            JsonElement json = entry.getValue();

            try {
                DistantFire distantFire = (DistantFire)DistantFire.CODEC
                    .parse(JsonOps.INSTANCE, json)
                    .getOrThrow(false, error -> new RuntimeException("Failed to parse " + id + ": " + error));
                builder.put(id, distantFire);
                this.logger.debug("Loaded distant fire config: {}", id);
            } catch (RuntimeException var10) {
                this.logger.error("Parsing error loading {}", id, var10);
            }
        }

        this.dataMap = builder.build();
        this.sortedData = this.dataMap.values().stream().sorted(COMPARATOR).toList();
        this.logger.info("Loaded {} distant fire configs", this.dataMap.size());
    }

    public void handleGunFire(ServerLevel level, Vec3 shooterPos, ResourceLocation ammoId) {
        DistantFire config = this.findConfig(ammoId);
        if (config != null) {
            for (ServerPlayer player : level.players()) {
                double distance = player.position().distanceTo(shooterPos);
                config.getLayerForDistance(distance)
                    .ifPresent(
                        layer -> {
                            int delayTicks = layer.calculateDelayTicks(distance);
                            if (delayTicks <= 0) {
                                this.playSound(level, player, shooterPos, layer);
                            } else {
                                this.delayedSounds
                                    .add(
                                        new DistantFireManager.DelayedSound(
                                            player.getUUID(), shooterPos, layer.sound(), layer.volume(), layer.pitch(), delayTicks
                                        )
                                    );
                            }
                        }
                    );
            }
        }
    }

    public void onServerTick(ServerLevel level) {
        Iterator<DistantFireManager.DelayedSound> iterator = this.delayedSounds.iterator();

        while (iterator.hasNext()) {
            DistantFireManager.DelayedSound sound = iterator.next();
            sound.remainingTicks--;
            if (sound.remainingTicks <= 0) {
                iterator.remove();
                ServerPlayer player = level.getServer().getPlayerList().getPlayer(sound.playerUuid);
                if (player != null && player.level() == level) {
                    this.playSoundToPlayer(level, player, sound);
                }
            }
        }
    }

    private DistantFire findConfig(ResourceLocation ammoId) {
        for (DistantFire config : this.sortedData) {
            if (config.matchesAmmo(ammoId)) {
                return config;
            }
        }

        return null;
    }

    private void playSound(ServerLevel level, ServerPlayer player, Vec3 pos, DistantFire.SoundLayer layer) {
        this.playSoundAtPosition(level, player, pos, layer.sound(), layer.volume(), layer.pitch());
    }

    private void playSoundToPlayer(ServerLevel level, ServerPlayer player, DistantFireManager.DelayedSound sound) {
        this.playSoundAtPosition(level, player, sound.position, sound.soundId, sound.volume, sound.pitch);
    }

    private void playSoundAtPosition(ServerLevel level, ServerPlayer player, Vec3 pos, ResourceLocation soundId, float volume, float pitch) {
        SoundEvent soundEvent = SoundEvent.createVariableRangeEvent(soundId);
        level.playSound(player, pos.x, pos.y, pos.z, soundEvent, SoundSource.PLAYERS, volume, pitch);
    }

    public void clearDelayedSounds() {
        this.delayedSounds.clear();
    }

    private static class DelayedSound {
        final UUID playerUuid;
        final Vec3 position;
        final ResourceLocation soundId;
        final float volume;
        final float pitch;
        int remainingTicks;

        DelayedSound(UUID playerUuid, Vec3 position, ResourceLocation soundId, float volume, float pitch, int remainingTicks) {
            this.playerUuid = playerUuid;
            this.position = position;
            this.soundId = soundId;
            this.volume = volume;
            this.pitch = pitch;
            this.remainingTicks = remainingTicks;
        }
    }
}
