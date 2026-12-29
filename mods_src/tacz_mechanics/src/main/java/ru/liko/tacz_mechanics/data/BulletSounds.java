package ru.liko.tacz_mechanics.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;
import ru.liko.tacz_mechanics.data.codec.CodecUtils;
import ru.liko.tacz_mechanics.data.core.BlockTestable;
import ru.liko.tacz_mechanics.data.core.EntityTestable;
import ru.liko.tacz_mechanics.data.core.Target;

public sealed interface BulletSounds permits BulletSounds.BlockSound, BulletSounds.EntitySound {
    Codec<BulletSounds> CODEC = BulletSounds.SoundType.CODEC.dispatch(BulletSounds::getType, type -> type.getCodec().codec());

    List<Target> getTarget();

    int getPriority();

    BulletSounds.SoundType getType();

    public record BlockSound(
        List<Target> target,
        List<BlockTestable> blocks,
        List<BulletSounds.BlockSoundEntry> hit,
        List<BulletSounds.BlockSoundEntry> ricochet,
        List<BulletSounds.BlockSoundEntry> pierce,
        List<BulletSounds.BlockSoundEntry> breakSound,
        int priority
    ) implements BulletSounds {
        public static final MapCodec<BulletSounds.BlockSound> CODEC = RecordCodecBuilder.mapCodec(
            instance -> instance.group(
                    CodecUtils.strictOptionalFieldOf(CodecUtils.singleOrListCodec(Target.CODEC), "target", List.of())
                        .forGetter(BulletSounds.BlockSound::target),
                    CodecUtils.strictOptionalFieldOf(Codec.list(BlockTestable.CODEC), "blocks", List.of()).forGetter(BulletSounds.BlockSound::blocks),
                    CodecUtils.strictOptionalFieldOf(CodecUtils.singleOrListCodec(BulletSounds.BlockSoundEntry.CODEC), "hit", List.of())
                        .forGetter(BulletSounds.BlockSound::hit),
                    CodecUtils.strictOptionalFieldOf(CodecUtils.singleOrListCodec(BulletSounds.BlockSoundEntry.CODEC), "ricochet", List.of())
                        .forGetter(BulletSounds.BlockSound::ricochet),
                    CodecUtils.strictOptionalFieldOf(CodecUtils.singleOrListCodec(BulletSounds.BlockSoundEntry.CODEC), "pierce", List.of())
                        .forGetter(BulletSounds.BlockSound::pierce),
                    CodecUtils.strictOptionalFieldOf(CodecUtils.singleOrListCodec(BulletSounds.BlockSoundEntry.CODEC), "break", List.of())
                        .forGetter(BulletSounds.BlockSound::breakSound),
                    CodecUtils.strictOptionalFieldOf(Codec.INT, "priority", 0).forGetter(BulletSounds.BlockSound::priority)
                )
                .apply(instance, BulletSounds.BlockSound::new)
        );

        @Override
        public List<Target> getTarget() {
            return this.target;
        }

        @Override
        public int getPriority() {
            return this.priority;
        }

        @Override
        public BulletSounds.SoundType getType() {
            return BulletSounds.SoundType.BLOCK;
        }
    }

    public record BlockSoundEntry(List<Target> target, List<BlockTestable> blocks, ResourceLocation sound, float volume, float pitch, Optional<Float> range) {
        public static final Codec<BulletSounds.BlockSoundEntry> CODEC = RecordCodecBuilder.create(
            instance -> instance.group(
                    CodecUtils.strictOptionalFieldOf(CodecUtils.singleOrListCodec(Target.CODEC), "target", List.of())
                        .forGetter(BulletSounds.BlockSoundEntry::target),
                    CodecUtils.strictOptionalFieldOf(Codec.list(BlockTestable.CODEC), "blocks", List.of()).forGetter(BulletSounds.BlockSoundEntry::blocks),
                    ResourceLocation.CODEC.fieldOf("sound").forGetter(BulletSounds.BlockSoundEntry::sound),
                    CodecUtils.strictOptionalFieldOf(Codec.FLOAT, "volume", 1.0F).forGetter(BulletSounds.BlockSoundEntry::volume),
                    CodecUtils.strictOptionalFieldOf(Codec.FLOAT, "pitch", 1.0F).forGetter(BulletSounds.BlockSoundEntry::pitch),
                    CodecUtils.strictOptionalFieldOf(Codec.FLOAT, "range").forGetter(BulletSounds.BlockSoundEntry::range)
                )
                .apply(instance, BulletSounds.BlockSoundEntry::new)
        );
    }

    public record EntitySound(
        List<Target> target,
        List<EntityTestable> entities,
        List<BulletSounds.EntitySoundEntry> hit,
        List<BulletSounds.EntitySoundEntry> pierce,
        List<BulletSounds.EntitySoundEntry> kill,
        int priority
    ) implements BulletSounds {
        public static final MapCodec<BulletSounds.EntitySound> CODEC = RecordCodecBuilder.mapCodec(
            instance -> instance.group(
                    CodecUtils.strictOptionalFieldOf(CodecUtils.singleOrListCodec(Target.CODEC), "target", List.of())
                        .forGetter(BulletSounds.EntitySound::target),
                    CodecUtils.strictOptionalFieldOf(Codec.list(EntityTestable.CODEC), "entities", List.of()).forGetter(BulletSounds.EntitySound::entities),
                    CodecUtils.strictOptionalFieldOf(CodecUtils.singleOrListCodec(BulletSounds.EntitySoundEntry.CODEC), "hit", List.of())
                        .forGetter(BulletSounds.EntitySound::hit),
                    CodecUtils.strictOptionalFieldOf(CodecUtils.singleOrListCodec(BulletSounds.EntitySoundEntry.CODEC), "pierce", List.of())
                        .forGetter(BulletSounds.EntitySound::pierce),
                    CodecUtils.strictOptionalFieldOf(CodecUtils.singleOrListCodec(BulletSounds.EntitySoundEntry.CODEC), "kill", List.of())
                        .forGetter(BulletSounds.EntitySound::kill),
                    CodecUtils.strictOptionalFieldOf(Codec.INT, "priority", 0).forGetter(BulletSounds.EntitySound::priority)
                )
                .apply(instance, BulletSounds.EntitySound::new)
        );

        @Override
        public List<Target> getTarget() {
            return this.target;
        }

        @Override
        public int getPriority() {
            return this.priority;
        }

        @Override
        public BulletSounds.SoundType getType() {
            return BulletSounds.SoundType.ENTITY;
        }
    }

    public record EntitySoundEntry(List<Target> target, List<EntityTestable> entities, ResourceLocation sound, float volume, float pitch, Optional<Float> range) {
        public static final Codec<BulletSounds.EntitySoundEntry> CODEC = RecordCodecBuilder.create(
            instance -> instance.group(
                    CodecUtils.strictOptionalFieldOf(CodecUtils.singleOrListCodec(Target.CODEC), "target", List.of())
                        .forGetter(BulletSounds.EntitySoundEntry::target),
                    CodecUtils.strictOptionalFieldOf(Codec.list(EntityTestable.CODEC), "entities", List.of())
                        .forGetter(BulletSounds.EntitySoundEntry::entities),
                    ResourceLocation.CODEC.fieldOf("sound").forGetter(BulletSounds.EntitySoundEntry::sound),
                    CodecUtils.strictOptionalFieldOf(Codec.FLOAT, "volume", 1.0F).forGetter(BulletSounds.EntitySoundEntry::volume),
                    CodecUtils.strictOptionalFieldOf(Codec.FLOAT, "pitch", 1.0F).forGetter(BulletSounds.EntitySoundEntry::pitch),
                    CodecUtils.strictOptionalFieldOf(Codec.FLOAT, "range").forGetter(BulletSounds.EntitySoundEntry::range)
                )
                .apply(instance, BulletSounds.EntitySoundEntry::new)
        );
    }

    public record Sound(List<Target> target, ResourceLocation sound, float volume, float pitch, Optional<Float> range) {
        public static final Codec<BulletSounds.Sound> CODEC = RecordCodecBuilder.create(
            instance -> instance.group(
                    CodecUtils.strictOptionalFieldOf(CodecUtils.singleOrListCodec(Target.CODEC), "target", List.of()).forGetter(BulletSounds.Sound::target),
                    ResourceLocation.CODEC.fieldOf("sound").forGetter(BulletSounds.Sound::sound),
                    CodecUtils.strictOptionalFieldOf(Codec.FLOAT, "volume", 1.0F).forGetter(BulletSounds.Sound::volume),
                    CodecUtils.strictOptionalFieldOf(Codec.FLOAT, "pitch", 1.0F).forGetter(BulletSounds.Sound::pitch),
                    CodecUtils.strictOptionalFieldOf(Codec.FLOAT, "range").forGetter(BulletSounds.Sound::range)
                )
                .apply(instance, BulletSounds.Sound::new)
        );
    }

    public static enum SoundType {
        BLOCK("block", () -> BulletSounds.BlockSound.CODEC),
        ENTITY("entity", () -> BulletSounds.EntitySound.CODEC);

        private final String key;
        private final Supplier<MapCodec<? extends BulletSounds>> codecSupplier;
        private static final Map<String, BulletSounds.SoundType> BY_KEY = Map.of("block", BLOCK, "entity", ENTITY);
        public static final Codec<BulletSounds.SoundType> CODEC = Codec.STRING.xmap(BulletSounds.SoundType::byKey, BulletSounds.SoundType::getKey);

        private SoundType(String key, Supplier<MapCodec<? extends BulletSounds>> codecSupplier) {
            this.key = key;
            this.codecSupplier = codecSupplier;
        }

        public String getKey() {
            return this.key;
        }

        public MapCodec<? extends BulletSounds> getCodec() {
            return this.codecSupplier.get();
        }

        public static BulletSounds.SoundType byKey(String key) {
            return BY_KEY.get(key);
        }
    }
}
