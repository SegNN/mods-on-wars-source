package ru.liko.tacz_mechanics.data.codec;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.MapLike;
import com.mojang.serialization.RecordBuilder;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Stream;

public class CodecUtils {
    public static <T> Codec<List<T>> singleOrListCodec(Codec<T> codec) {
        return Codec.either(codec, Codec.list(codec))
            .xmap(either -> (List)either.map(List::of, Function.identity()), list -> list.size() == 1 ? Either.left(list.get(0)) : Either.right(list));
    }

    public static <A> MapCodec<Optional<A>> strictOptionalFieldOf(Codec<A> codec, String name) {
        return new CodecUtils.StrictOptionalFieldCodec<>(name, codec);
    }

    public static <A> MapCodec<A> strictOptionalFieldOf(Codec<A> codec, String name, A defaultValue) {
        return new CodecUtils.StrictOptionalFieldCodec<>(name, codec)
            .xmap(opt -> opt.orElse(defaultValue), value -> Objects.equals(value, defaultValue) ? Optional.empty() : Optional.of(value));
    }

    private static class StrictOptionalFieldCodec<A> extends MapCodec<Optional<A>> {
        private final String name;
        private final Codec<A> elementCodec;

        public StrictOptionalFieldCodec(String name, Codec<A> elementCodec) {
            this.name = name;
            this.elementCodec = elementCodec;
        }

        public <T> DataResult<Optional<A>> decode(DynamicOps<T> ops, MapLike<T> input) {
            T value = (T)input.get(this.name);
            if (value == null) {
                return DataResult.success(Optional.empty());
            } else {
                DataResult<A> parsed = this.elementCodec.parse(ops, value);
                return parsed.map(Optional::of);
            }
        }

        public <T> RecordBuilder<T> encode(Optional<A> input, DynamicOps<T> ops, RecordBuilder<T> prefix) {
            return input.isPresent() ? prefix.add(this.name, this.elementCodec.encodeStart(ops, input.get())) : prefix;
        }

        public <T> Stream<T> keys(DynamicOps<T> ops) {
            return Stream.of((T)ops.createString(this.name));
        }

        public boolean equals(Object o) {
            if (this == o) {
                return true;
            } else {
                return !(o instanceof CodecUtils.StrictOptionalFieldCodec<?> that)
                    ? false
                    : Objects.equals(this.name, that.name) && Objects.equals(this.elementCodec, that.elementCodec);
            }
        }

        public int hashCode() {
            return Objects.hash(this.name, this.elementCodec);
        }

        public String toString() {
            return "StrictOptionalFieldCodec[" + this.name + ": " + this.elementCodec + "]";
        }
    }
}
