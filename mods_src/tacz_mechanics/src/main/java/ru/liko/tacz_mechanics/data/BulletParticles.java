package ru.liko.tacz_mechanics.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import ru.liko.tacz_mechanics.data.codec.CodecUtils;
import ru.liko.tacz_mechanics.data.core.BlockTestable;
import ru.liko.tacz_mechanics.data.core.EntityTestable;
import ru.liko.tacz_mechanics.data.core.Target;

public sealed interface BulletParticles permits BulletParticles.BlockParticles, BulletParticles.EntityParticles {
    Codec<BulletParticles> CODEC = BulletParticles.ParticleType.CODEC.dispatch(BulletParticles::getType, type -> type.getCodec().codec());

    List<Target> getTarget();

    int getPriority();

    BulletParticles.ParticleType getType();

    public record BlockParticleEntry(
        List<Target> target,
        List<BlockTestable> blocks,
        String particle,
        BulletParticles.Coordinates position,
        BulletParticles.Coordinates delta,
        double speed,
        int count,
        boolean force,
        int duration
    ) {
        public static final Codec<BulletParticles.BlockParticleEntry> CODEC = RecordCodecBuilder.create(
            instance -> instance.group(
                    CodecUtils.strictOptionalFieldOf(CodecUtils.singleOrListCodec(Target.CODEC), "target", List.of())
                        .forGetter(BulletParticles.BlockParticleEntry::target),
                    CodecUtils.strictOptionalFieldOf(Codec.list(BlockTestable.CODEC), "blocks", List.of())
                        .forGetter(BulletParticles.BlockParticleEntry::blocks),
                    Codec.STRING.fieldOf("particle").forGetter(BulletParticles.BlockParticleEntry::particle),
                    CodecUtils.strictOptionalFieldOf(BulletParticles.Coordinates.CODEC, "position", BulletParticles.Coordinates.RELATIVE_ZERO)
                        .forGetter(BulletParticles.BlockParticleEntry::position),
                    CodecUtils.strictOptionalFieldOf(BulletParticles.Coordinates.CODEC, "delta", BulletParticles.Coordinates.ABSOLUTE_ZERO)
                        .forGetter(BulletParticles.BlockParticleEntry::delta),
                    CodecUtils.strictOptionalFieldOf(Codec.DOUBLE, "speed", 0.0).forGetter(BulletParticles.BlockParticleEntry::speed),
                    CodecUtils.strictOptionalFieldOf(Codec.INT, "count", 1).forGetter(BulletParticles.BlockParticleEntry::count),
                    CodecUtils.strictOptionalFieldOf(Codec.BOOL, "force", false).forGetter(BulletParticles.BlockParticleEntry::force),
                    CodecUtils.strictOptionalFieldOf(Codec.INT, "duration", 1).forGetter(BulletParticles.BlockParticleEntry::duration)
                )
                .apply(instance, BulletParticles.BlockParticleEntry::new)
        );
    }

    public record BlockParticles(
        List<Target> target,
        List<BlockTestable> blocks,
        List<BulletParticles.BlockParticleEntry> hit,
        List<BulletParticles.BlockParticleEntry> pierce,
        List<BulletParticles.BlockParticleEntry> breakParticle,
        List<BulletParticles.BlockParticleEntry> ricochet,
        int priority
    ) implements BulletParticles {
        public static final MapCodec<BulletParticles.BlockParticles> CODEC = RecordCodecBuilder.mapCodec(
            instance -> instance.group(
                    CodecUtils.strictOptionalFieldOf(CodecUtils.singleOrListCodec(Target.CODEC), "target", List.of())
                        .forGetter(BulletParticles.BlockParticles::target),
                    CodecUtils.strictOptionalFieldOf(Codec.list(BlockTestable.CODEC), "blocks", List.of()).forGetter(BulletParticles.BlockParticles::blocks),
                    CodecUtils.strictOptionalFieldOf(CodecUtils.singleOrListCodec(BulletParticles.BlockParticleEntry.CODEC), "hit", List.of())
                        .forGetter(BulletParticles.BlockParticles::hit),
                    CodecUtils.strictOptionalFieldOf(CodecUtils.singleOrListCodec(BulletParticles.BlockParticleEntry.CODEC), "pierce", List.of())
                        .forGetter(BulletParticles.BlockParticles::pierce),
                    CodecUtils.strictOptionalFieldOf(CodecUtils.singleOrListCodec(BulletParticles.BlockParticleEntry.CODEC), "break", List.of())
                        .forGetter(BulletParticles.BlockParticles::breakParticle),
                    CodecUtils.strictOptionalFieldOf(CodecUtils.singleOrListCodec(BulletParticles.BlockParticleEntry.CODEC), "ricochet", List.of())
                        .forGetter(BulletParticles.BlockParticles::ricochet),
                    CodecUtils.strictOptionalFieldOf(Codec.INT, "priority", 0).forGetter(BulletParticles.BlockParticles::priority)
                )
                .apply(instance, BulletParticles.BlockParticles::new)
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
        public BulletParticles.ParticleType getType() {
            return BulletParticles.ParticleType.BLOCK;
        }
    }

    public record Coordinates(BulletParticles.CoordinatesType type, double x, double y, double z) {
        public static final BulletParticles.Coordinates RELATIVE_ZERO = new BulletParticles.Coordinates(BulletParticles.CoordinatesType.RELATIVE, 0.0, 0.0, 0.0);
        public static final BulletParticles.Coordinates ABSOLUTE_ZERO = new BulletParticles.Coordinates(BulletParticles.CoordinatesType.ABSOLUTE, 0.0, 0.0, 0.0);
        public static final Codec<BulletParticles.Coordinates> CODEC = RecordCodecBuilder.create(
            instance -> instance.group(
                    CodecUtils.strictOptionalFieldOf(BulletParticles.CoordinatesType.CODEC, "type", BulletParticles.CoordinatesType.RELATIVE)
                        .forGetter(BulletParticles.Coordinates::type),
                    CodecUtils.strictOptionalFieldOf(Codec.DOUBLE, "x", 0.0).forGetter(BulletParticles.Coordinates::x),
                    CodecUtils.strictOptionalFieldOf(Codec.DOUBLE, "y", 0.0).forGetter(BulletParticles.Coordinates::y),
                    CodecUtils.strictOptionalFieldOf(Codec.DOUBLE, "z", 0.0).forGetter(BulletParticles.Coordinates::z)
                )
                .apply(instance, BulletParticles.Coordinates::new)
        );
    }

    public static enum CoordinatesType {
        ABSOLUTE("absolute"),
        RELATIVE("relative"),
        LOCAL("local");

        private final String key;
        private static final Map<String, BulletParticles.CoordinatesType> BY_KEY = Map.of("absolute", ABSOLUTE, "relative", RELATIVE, "local", LOCAL);
        public static final Codec<BulletParticles.CoordinatesType> CODEC = Codec.STRING
            .xmap(BulletParticles.CoordinatesType::byKey, BulletParticles.CoordinatesType::getKey);

        private CoordinatesType(String key) {
            this.key = key;
        }

        public String getKey() {
            return this.key;
        }

        public static BulletParticles.CoordinatesType byKey(String key) {
            return BY_KEY.get(key);
        }
    }

    public record EntityParticleEntry(
        List<Target> target,
        List<EntityTestable> entities,
        String particle,
        BulletParticles.Coordinates position,
        BulletParticles.Coordinates delta,
        double speed,
        int count,
        boolean force,
        int duration
    ) {
        public static final Codec<BulletParticles.EntityParticleEntry> CODEC = RecordCodecBuilder.create(
            instance -> instance.group(
                    CodecUtils.strictOptionalFieldOf(CodecUtils.singleOrListCodec(Target.CODEC), "target", List.of())
                        .forGetter(BulletParticles.EntityParticleEntry::target),
                    CodecUtils.strictOptionalFieldOf(Codec.list(EntityTestable.CODEC), "entities", List.of())
                        .forGetter(BulletParticles.EntityParticleEntry::entities),
                    Codec.STRING.fieldOf("particle").forGetter(BulletParticles.EntityParticleEntry::particle),
                    CodecUtils.strictOptionalFieldOf(BulletParticles.Coordinates.CODEC, "position", BulletParticles.Coordinates.RELATIVE_ZERO)
                        .forGetter(BulletParticles.EntityParticleEntry::position),
                    CodecUtils.strictOptionalFieldOf(BulletParticles.Coordinates.CODEC, "delta", BulletParticles.Coordinates.ABSOLUTE_ZERO)
                        .forGetter(BulletParticles.EntityParticleEntry::delta),
                    CodecUtils.strictOptionalFieldOf(Codec.DOUBLE, "speed", 0.0).forGetter(BulletParticles.EntityParticleEntry::speed),
                    CodecUtils.strictOptionalFieldOf(Codec.INT, "count", 1).forGetter(BulletParticles.EntityParticleEntry::count),
                    CodecUtils.strictOptionalFieldOf(Codec.BOOL, "force", false).forGetter(BulletParticles.EntityParticleEntry::force),
                    CodecUtils.strictOptionalFieldOf(Codec.INT, "duration", 1).forGetter(BulletParticles.EntityParticleEntry::duration)
                )
                .apply(instance, BulletParticles.EntityParticleEntry::new)
        );
    }

    public record EntityParticles(
        List<Target> target,
        List<EntityTestable> entities,
        List<BulletParticles.EntityParticleEntry> hit,
        List<BulletParticles.EntityParticleEntry> pierce,
        List<BulletParticles.EntityParticleEntry> kill,
        int priority
    ) implements BulletParticles {
        public static final MapCodec<BulletParticles.EntityParticles> CODEC = RecordCodecBuilder.mapCodec(
            instance -> instance.group(
                    CodecUtils.strictOptionalFieldOf(CodecUtils.singleOrListCodec(Target.CODEC), "target", List.of())
                        .forGetter(BulletParticles.EntityParticles::target),
                    CodecUtils.strictOptionalFieldOf(Codec.list(EntityTestable.CODEC), "entities", List.of())
                        .forGetter(BulletParticles.EntityParticles::entities),
                    CodecUtils.strictOptionalFieldOf(CodecUtils.singleOrListCodec(BulletParticles.EntityParticleEntry.CODEC), "hit", List.of())
                        .forGetter(BulletParticles.EntityParticles::hit),
                    CodecUtils.strictOptionalFieldOf(CodecUtils.singleOrListCodec(BulletParticles.EntityParticleEntry.CODEC), "pierce", List.of())
                        .forGetter(BulletParticles.EntityParticles::pierce),
                    CodecUtils.strictOptionalFieldOf(CodecUtils.singleOrListCodec(BulletParticles.EntityParticleEntry.CODEC), "kill", List.of())
                        .forGetter(BulletParticles.EntityParticles::kill),
                    CodecUtils.strictOptionalFieldOf(Codec.INT, "priority", 0).forGetter(BulletParticles.EntityParticles::priority)
                )
                .apply(instance, BulletParticles.EntityParticles::new)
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
        public BulletParticles.ParticleType getType() {
            return BulletParticles.ParticleType.ENTITY;
        }
    }

    public record Particle(
        List<Target> target,
        String particle,
        BulletParticles.Coordinates position,
        BulletParticles.Coordinates delta,
        double speed,
        int count,
        boolean force,
        int duration
    ) {
        public static final Codec<BulletParticles.Particle> CODEC = RecordCodecBuilder.create(
            instance -> instance.group(
                    CodecUtils.strictOptionalFieldOf(CodecUtils.singleOrListCodec(Target.CODEC), "target", List.of())
                        .forGetter(BulletParticles.Particle::target),
                    Codec.STRING.fieldOf("particle").forGetter(BulletParticles.Particle::particle),
                    CodecUtils.strictOptionalFieldOf(BulletParticles.Coordinates.CODEC, "position", BulletParticles.Coordinates.RELATIVE_ZERO)
                        .forGetter(BulletParticles.Particle::position),
                    CodecUtils.strictOptionalFieldOf(BulletParticles.Coordinates.CODEC, "delta", BulletParticles.Coordinates.ABSOLUTE_ZERO)
                        .forGetter(BulletParticles.Particle::delta),
                    CodecUtils.strictOptionalFieldOf(Codec.DOUBLE, "speed", 0.0).forGetter(BulletParticles.Particle::speed),
                    CodecUtils.strictOptionalFieldOf(Codec.INT, "count", 1).forGetter(BulletParticles.Particle::count),
                    CodecUtils.strictOptionalFieldOf(Codec.BOOL, "force", false).forGetter(BulletParticles.Particle::force),
                    CodecUtils.strictOptionalFieldOf(Codec.INT, "duration", 1).forGetter(BulletParticles.Particle::duration)
                )
                .apply(instance, BulletParticles.Particle::new)
        );
    }

    public static enum ParticleType {
        BLOCK("block", () -> BulletParticles.BlockParticles.CODEC),
        ENTITY("entity", () -> BulletParticles.EntityParticles.CODEC);

        private final String key;
        private final Supplier<MapCodec<? extends BulletParticles>> codecSupplier;
        private static final Map<String, BulletParticles.ParticleType> BY_KEY = Map.of("block", BLOCK, "entity", ENTITY);
        public static final Codec<BulletParticles.ParticleType> CODEC = Codec.STRING
            .xmap(BulletParticles.ParticleType::byKey, BulletParticles.ParticleType::getKey);

        private ParticleType(String key, Supplier<MapCodec<? extends BulletParticles>> codecSupplier) {
            this.key = key;
            this.codecSupplier = codecSupplier;
        }

        public String getKey() {
            return this.key;
        }

        public MapCodec<? extends BulletParticles> getCodec() {
            return this.codecSupplier.get();
        }

        public static BulletParticles.ParticleType byKey(String key) {
            return BY_KEY.get(key);
        }
    }
}
