package ru.liko.tacz_mechanics.data.core;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import java.util.function.Function;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

public sealed interface EntityTestable permits EntityTestable.EntityMatch, EntityTestable.EntityTagMatch {
    Codec<EntityTestable> CODEC = Codec.either(EntityTestable.EntityMatch.CODEC, EntityTestable.EntityTagMatch.CODEC)
        .xmap(
            either -> (EntityTestable)either.map(Function.identity(), Function.identity()),
            testable -> testable instanceof EntityTestable.EntityMatch em ? Either.left(em) : Either.right((EntityTestable.EntityTagMatch)testable)
        );

    boolean test(Entity var1);

    public record EntityMatch(EntityType<?> type) implements EntityTestable {
        public static final Codec<EntityTestable.EntityMatch> CODEC = BuiltInRegistries.ENTITY_TYPE
            .byNameCodec()
            .xmap(EntityTestable.EntityMatch::new, EntityTestable.EntityMatch::type);

        @Override
        public boolean test(Entity entity) {
            return entity.getType() == this.type;
        }
    }

    public record EntityTagMatch(TagKey<EntityType<?>> tag) implements EntityTestable {
        public static final Codec<EntityTestable.EntityTagMatch> CODEC = TagKey.hashedCodec(Registries.ENTITY_TYPE)
            .xmap(EntityTestable.EntityTagMatch::new, EntityTestable.EntityTagMatch::tag);

        @Override
        public boolean test(Entity entity) {
            return entity.getType().is(this.tag);
        }
    }
}
