package ru.liko.tacz_mechanics.data.manager;

import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Map.Entry;
import java.util.function.Function;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import ru.liko.tacz_mechanics.data.BulletSounds;

public class BulletSoundsManager extends BaseDataManager<BulletSounds> {
    private static final Comparator<BulletSounds> COMPARATOR = Comparator.comparingInt(BulletSounds::getPriority)
        .thenComparing(s -> !s.getTarget().isEmpty() ? 0 : 1);
    public static final BulletSoundsManager INSTANCE = new BulletSoundsManager();

    private BulletSoundsManager() {
        super("bullet_sounds", COMPARATOR, BulletSounds.CODEC);
    }

    public void handleBlockSound(
        BulletSoundsManager.BlockSoundType type,
        ServerLevel level,
        ResourceLocation weaponId,
        ResourceLocation ammoId,
        float damage,
        BlockHitResult result,
        BlockState state
    ) {
        Map<ResourceLocation, BulletSounds.BlockSound> sounds = this.byType(BulletSounds.BlockSound.class);
        Iterator var9 = sounds.entrySet().iterator();

        ResourceLocation id;
        BulletSounds.BlockSound blockSound;
        while (true) {
            if (!var9.hasNext()) {
                return;
            }

            Entry<ResourceLocation, BulletSounds.BlockSound> entry = (Entry<ResourceLocation, BulletSounds.BlockSound>)var9.next();
            id = entry.getKey();
            blockSound = entry.getValue();
            if (matchesTarget(blockSound.target(), weaponId, ammoId, damage)) {
                if (blockSound.blocks().isEmpty()) {
                    break;
                }

                boolean matches = blockSound.blocks().stream().anyMatch(b -> b.test(level, result.getBlockPos(), state));
                if (matches) {
                    break;
                }
            }
        }

        this.logger.debug("Using block bullet sounds: {}", id);

        for (BulletSounds.BlockSoundEntry soundEntry : type.getSounds(blockSound)) {
            if (matchesTarget(soundEntry.target(), weaponId, ammoId, damage)) {
                if (!soundEntry.blocks().isEmpty()) {
                    boolean matches = soundEntry.blocks().stream().anyMatch(b -> b.test(level, result.getBlockPos(), state));
                    if (!matches) {
                        continue;
                    }
                }

                this.playSound(level, result.getLocation(), soundEntry.sound(), soundEntry.volume(), soundEntry.pitch(), soundEntry.range());
            }
        }
    }

    public void handleEntitySound(
        BulletSoundsManager.EntitySoundType type,
        ServerLevel level,
        ResourceLocation weaponId,
        ResourceLocation ammoId,
        float damage,
        Vec3 location,
        Entity target
    ) {
        Map<ResourceLocation, BulletSounds.EntitySound> sounds = this.byType(BulletSounds.EntitySound.class);
        Iterator var9 = sounds.entrySet().iterator();

        ResourceLocation id;
        BulletSounds.EntitySound entitySound;
        while (true) {
            if (!var9.hasNext()) {
                return;
            }

            Entry<ResourceLocation, BulletSounds.EntitySound> entry = (Entry<ResourceLocation, BulletSounds.EntitySound>)var9.next();
            id = entry.getKey();
            entitySound = entry.getValue();
            if (matchesTarget(entitySound.target(), weaponId, ammoId, damage)) {
                if (entitySound.entities().isEmpty()) {
                    break;
                }

                boolean matches = entitySound.entities().stream().anyMatch(e -> e.test(target));
                if (matches) {
                    break;
                }
            }
        }

        this.logger.debug("Using entity bullet sounds: {}", id);

        for (BulletSounds.EntitySoundEntry soundEntry : type.getSounds(entitySound)) {
            if (matchesTarget(soundEntry.target(), weaponId, ammoId, damage)) {
                if (!soundEntry.entities().isEmpty()) {
                    boolean matches = soundEntry.entities().stream().anyMatch(e -> e.test(target));
                    if (!matches) {
                        continue;
                    }
                }

                this.playSound(level, location, soundEntry.sound(), soundEntry.volume(), soundEntry.pitch(), soundEntry.range());
            }
        }
    }

    private void playSound(ServerLevel level, Vec3 position, ResourceLocation soundId, float volume, float pitch, Optional<Float> range) {
        SoundEvent soundEvent = range.<SoundEvent>map(r -> SoundEvent.createFixedRangeEvent(soundId, r)).orElseGet(() -> SoundEvent.createVariableRangeEvent(soundId));
        level.playSound(null, position.x, position.y, position.z, soundEvent, SoundSource.BLOCKS, volume, pitch);
    }

    public static enum BlockSoundType {
        HIT(BulletSounds.BlockSound::hit),
        RICOCHET(BulletSounds.BlockSound::ricochet),
        PIERCE(BulletSounds.BlockSound::pierce),
        BREAK(BulletSounds.BlockSound::breakSound);

        private final Function<BulletSounds.BlockSound, List<BulletSounds.BlockSoundEntry>> getter;

        private BlockSoundType(Function<BulletSounds.BlockSound, List<BulletSounds.BlockSoundEntry>> getter) {
            this.getter = getter;
        }

        public List<BulletSounds.BlockSoundEntry> getSounds(BulletSounds.BlockSound sound) {
            return this.getter.apply(sound);
        }
    }

    public static enum EntitySoundType {
        HIT(BulletSounds.EntitySound::hit),
        PIERCE(BulletSounds.EntitySound::pierce),
        KILL(BulletSounds.EntitySound::kill);

        private final Function<BulletSounds.EntitySound, List<BulletSounds.EntitySoundEntry>> getter;

        private EntitySoundType(Function<BulletSounds.EntitySound, List<BulletSounds.EntitySoundEntry>> getter) {
            this.getter = getter;
        }

        public List<BulletSounds.EntitySoundEntry> getSounds(BulletSounds.EntitySound sound) {
            return this.getter.apply(sound);
        }
    }
}
