package ru.liko.tacz_mechanics.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import ru.liko.tacz_mechanics.data.codec.CodecUtils;
import ru.liko.tacz_mechanics.data.core.BlockTestable;
import ru.liko.tacz_mechanics.data.core.Target;

public sealed interface BulletInteractions permits BulletInteractions.BlockInteraction {
    Codec<BulletInteractions> CODEC = BulletInteractions.InteractionType.CODEC.dispatch(BulletInteractions::getType, type -> type.getCodec().codec());

    List<Target> getTarget();

    int getPriority();

    BulletInteractions.InteractionType getType();

    public record BlockInteraction(List<Target> target, List<BlockTestable> blocks, BulletInteractions.PierceSettings pierce, int priority)
        implements BulletInteractions {
        public static final MapCodec<BulletInteractions.BlockInteraction> CODEC = RecordCodecBuilder.mapCodec(
            instance -> instance.group(
                    CodecUtils.strictOptionalFieldOf(CodecUtils.singleOrListCodec(Target.CODEC), "target", List.of())
                        .forGetter(BulletInteractions.BlockInteraction::target),
                    CodecUtils.strictOptionalFieldOf(Codec.list(BlockTestable.CODEC), "blocks", List.of())
                        .forGetter(BulletInteractions.BlockInteraction::blocks),
                    BulletInteractions.PierceSettings.CODEC.fieldOf("pierce").forGetter(BulletInteractions.BlockInteraction::pierce),
                    CodecUtils.strictOptionalFieldOf(Codec.INT, "priority", 0).forGetter(BulletInteractions.BlockInteraction::priority)
                )
                .apply(instance, BulletInteractions.BlockInteraction::new)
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
        public BulletInteractions.InteractionType getType() {
            return BulletInteractions.InteractionType.BLOCK;
        }
    }

    public static enum InteractionType {
        BLOCK("block", () -> BulletInteractions.BlockInteraction.CODEC);

        private final String key;
        private final Supplier<MapCodec<? extends BulletInteractions>> codecSupplier;
        private static final Map<String, BulletInteractions.InteractionType> BY_KEY = Map.of("block", BLOCK);
        public static final Codec<BulletInteractions.InteractionType> CODEC = Codec.STRING
            .xmap(BulletInteractions.InteractionType::byKey, BulletInteractions.InteractionType::getKey);

        private InteractionType(String key, Supplier<MapCodec<? extends BulletInteractions>> codecSupplier) {
            this.key = key;
            this.codecSupplier = codecSupplier;
        }

        public String getKey() {
            return this.key;
        }

        public MapCodec<? extends BulletInteractions> getCodec() {
            return this.codecSupplier.get();
        }

        public static BulletInteractions.InteractionType byKey(String key) {
            return BY_KEY.get(key);
        }
    }

    public record PierceSettings(
        float chance,
        float minDamage,
        float maxDistance,
        float maxHardness,
        float damageMultiplier,
        float speedMultiplier,
        boolean spawnHole,
        boolean spawnExitHole,
        boolean spawnParticles,
        boolean spawnSounds
    ) {
        public static final Codec<BulletInteractions.PierceSettings> CODEC = RecordCodecBuilder.create(
            instance -> instance.group(
                    CodecUtils.strictOptionalFieldOf(Codec.FLOAT, "chance", 1.0F).forGetter(BulletInteractions.PierceSettings::chance),
                    CodecUtils.strictOptionalFieldOf(Codec.FLOAT, "min_damage", 0.0F).forGetter(BulletInteractions.PierceSettings::minDamage),
                    CodecUtils.strictOptionalFieldOf(Codec.FLOAT, "max_distance", -1.0F).forGetter(BulletInteractions.PierceSettings::maxDistance),
                    CodecUtils.strictOptionalFieldOf(Codec.FLOAT, "max_hardness", -1.0F).forGetter(BulletInteractions.PierceSettings::maxHardness),
                    CodecUtils.strictOptionalFieldOf(Codec.FLOAT, "damage_multiplier", 0.7F).forGetter(BulletInteractions.PierceSettings::damageMultiplier),
                    CodecUtils.strictOptionalFieldOf(Codec.FLOAT, "speed_multiplier", 0.7F).forGetter(BulletInteractions.PierceSettings::speedMultiplier),
                    CodecUtils.strictOptionalFieldOf(Codec.BOOL, "spawn_hole", true).forGetter(BulletInteractions.PierceSettings::spawnHole),
                    CodecUtils.strictOptionalFieldOf(Codec.BOOL, "spawn_exit_hole", true).forGetter(BulletInteractions.PierceSettings::spawnExitHole),
                    CodecUtils.strictOptionalFieldOf(Codec.BOOL, "spawn_particles", true).forGetter(BulletInteractions.PierceSettings::spawnParticles),
                    CodecUtils.strictOptionalFieldOf(Codec.BOOL, "spawn_sounds", true).forGetter(BulletInteractions.PierceSettings::spawnSounds)
                )
                .apply(instance, BulletInteractions.PierceSettings::new)
        );
    }
}
