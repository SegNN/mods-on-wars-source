package ru.liko.tacz_mechanics.data.core;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;
import ru.liko.tacz_mechanics.data.codec.CodecUtils;

public sealed interface Target permits Target.AllOf, Target.AnyOf, Target.Inverted, Target.Gun, Target.Ammo, Target.Damage, Target.RandomChance {
    Codec<Target> CODEC = Target.TargetType.CODEC.dispatch(Target::getType, type -> type.getCodec().codec());

    boolean test(ResourceLocation var1, ResourceLocation var2, float var3);

    Target.TargetType getType();

    public record AllOf(List<Target> terms) implements Target {
        public static final MapCodec<Target.AllOf> CODEC = RecordCodecBuilder.mapCodec(
            instance -> instance.group(Codec.list(Target.CODEC).fieldOf("terms").forGetter(Target.AllOf::terms)).apply(instance, Target.AllOf::new)
        );

        @Override
        public boolean test(ResourceLocation weaponId, ResourceLocation ammoId, float damage) {
            return this.terms.stream().allMatch(t -> t.test(weaponId, ammoId, damage));
        }

        @Override
        public Target.TargetType getType() {
            return Target.TargetType.ALL_OF;
        }
    }

    public record Ammo(List<ResourceLocation> values) implements Target {
        public static final MapCodec<Target.Ammo> CODEC = RecordCodecBuilder.mapCodec(
            instance -> instance.group(
                    CodecUtils.strictOptionalFieldOf(Codec.list(ResourceLocation.CODEC), "values", List.of()).forGetter(Target.Ammo::values)
                )
                .apply(instance, Target.Ammo::new)
        );

        @Override
        public boolean test(ResourceLocation weaponId, ResourceLocation ammoId, float damage) {
            return ammoId == null ? false : this.values.contains(ammoId);
        }

        @Override
        public Target.TargetType getType() {
            return Target.TargetType.AMMO;
        }
    }

    public record AnyOf(List<Target> terms) implements Target {
        public static final MapCodec<Target.AnyOf> CODEC = RecordCodecBuilder.mapCodec(
            instance -> instance.group(Codec.list(Target.CODEC).fieldOf("terms").forGetter(Target.AnyOf::terms)).apply(instance, Target.AnyOf::new)
        );

        @Override
        public boolean test(ResourceLocation weaponId, ResourceLocation ammoId, float damage) {
            return this.terms.stream().anyMatch(t -> t.test(weaponId, ammoId, damage));
        }

        @Override
        public Target.TargetType getType() {
            return Target.TargetType.ANY_OF;
        }
    }

    public record Damage(List<ValueRange> values) implements Target {
        public static final MapCodec<Target.Damage> CODEC = RecordCodecBuilder.mapCodec(
            instance -> instance.group(CodecUtils.strictOptionalFieldOf(Codec.list(ValueRange.CODEC), "values", List.of()).forGetter(Target.Damage::values))
                .apply(instance, Target.Damage::new)
        );

        @Override
        public boolean test(ResourceLocation weaponId, ResourceLocation ammoId, float damage) {
            return this.values.stream().anyMatch(r -> r.contains(damage));
        }

        @Override
        public Target.TargetType getType() {
            return Target.TargetType.DAMAGE;
        }
    }

    public record Gun(List<ResourceLocation> values) implements Target {
        public static final MapCodec<Target.Gun> CODEC = RecordCodecBuilder.mapCodec(
            instance -> instance.group(
                    CodecUtils.strictOptionalFieldOf(Codec.list(ResourceLocation.CODEC), "values", List.of()).forGetter(Target.Gun::values)
                )
                .apply(instance, Target.Gun::new)
        );

        @Override
        public boolean test(ResourceLocation weaponId, ResourceLocation ammoId, float damage) {
            return this.values.contains(weaponId);
        }

        @Override
        public Target.TargetType getType() {
            return Target.TargetType.GUN;
        }
    }

    public record Inverted(Target term) implements Target {
        public static final MapCodec<Target.Inverted> CODEC = RecordCodecBuilder.mapCodec(
            instance -> instance.group(Target.CODEC.fieldOf("term").forGetter(Target.Inverted::term)).apply(instance, Target.Inverted::new)
        );

        @Override
        public boolean test(ResourceLocation weaponId, ResourceLocation ammoId, float damage) {
            return !this.term.test(weaponId, ammoId, damage);
        }

        @Override
        public Target.TargetType getType() {
            return Target.TargetType.INVERTED;
        }
    }

    public record RandomChance(float chance) implements Target {
        public static final MapCodec<Target.RandomChance> CODEC = RecordCodecBuilder.mapCodec(
            instance -> instance.group(Codec.FLOAT.fieldOf("chance").forGetter(Target.RandomChance::chance)).apply(instance, Target.RandomChance::new)
        );

        @Override
        public boolean test(ResourceLocation weaponId, ResourceLocation ammoId, float damage) {
            return Math.random() < this.chance;
        }

        @Override
        public Target.TargetType getType() {
            return Target.TargetType.RANDOM_CHANCE;
        }
    }

    public static enum TargetType {
        ALL_OF("all_of", () -> Target.AllOf.CODEC),
        ANY_OF("any_of", () -> Target.AnyOf.CODEC),
        INVERTED("inverted", () -> Target.Inverted.CODEC),
        GUN("gun", () -> Target.Gun.CODEC),
        AMMO("ammo", () -> Target.Ammo.CODEC),
        DAMAGE("damage", () -> Target.Damage.CODEC),
        RANDOM_CHANCE("random_chance", () -> Target.RandomChance.CODEC);

        private final String key;
        private final Supplier<MapCodec<? extends Target>> codecSupplier;
        private static final Map<String, Target.TargetType> BY_KEY = Map.of(
            "all_of", ALL_OF, "any_of", ANY_OF, "inverted", INVERTED, "gun", GUN, "ammo", AMMO, "damage", DAMAGE, "random_chance", RANDOM_CHANCE
        );
        public static final Codec<Target.TargetType> CODEC = Codec.STRING.xmap(Target.TargetType::byKey, Target.TargetType::getKey);

        private TargetType(String key, Supplier<MapCodec<? extends Target>> codecSupplier) {
            this.key = key;
            this.codecSupplier = codecSupplier;
        }

        public String getKey() {
            return this.key;
        }

        public MapCodec<? extends Target> getCodec() {
            return this.codecSupplier.get();
        }

        public static Target.TargetType byKey(String key) {
            return BY_KEY.get(key);
        }
    }
}
