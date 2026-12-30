package com.flpv.inbound.compat.mc120;

import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.IntFunction;
import java.util.function.ToIntFunction;
import net.minecraft.core.IdMap;
import net.minecraft.network.FriendlyByteBuf;

public final class ByteBufCodecs {
   public static final StreamCodec<ByteBuf, Integer> VAR_INT = simple(var0 -> fb(var0).readVarInt(), (var0, var1) -> fb(var0).writeVarInt(var1));
   public static final StreamCodec<ByteBuf, Long> VAR_LONG = simple(var0 -> fb(var0).readVarLong(), (var0, var1) -> fb(var0).writeVarLong(var1));
   public static final StreamCodec<ByteBuf, Boolean> BOOL = simple(ByteBuf::readBoolean, ByteBuf::writeBoolean);
   public static final StreamCodec<ByteBuf, Float> FLOAT = simple(ByteBuf::readFloat, ByteBuf::writeFloat);
   public static final StreamCodec<ByteBuf, Double> DOUBLE = simple(ByteBuf::readDouble, ByteBuf::writeDouble);

   public static StreamCodec<ByteBuf, String> stringUtf8(int var0) {
      return simple(var1 -> fb(var1).readUtf(var0), (var1, var2) -> fb(var1).writeUtf(var2, var0));
   }

   public static StreamCodec<ByteBuf, byte[]> byteArray(int var0) {
      return simple(var1 -> {
         int var2 = fb(var1).readVarInt();
         if (var2 > var0) {
            throw new IllegalArgumentException("byte array too large");
         } else {
            byte[] var3 = new byte[var2];
            var1.readBytes(var3);
            return var3;
         }
      }, (var1, var2) -> {
         if (var2.length > var0) {
            throw new IllegalArgumentException("byte array too large");
         } else {
            fb(var1).writeVarInt(var2.length);
            var1.writeBytes(var2);
         }
      });
   }

   public static <T> StreamCodec<ByteBuf, Optional<T>> optional(StreamCodec<? super ByteBuf, T> var0) {
      return simple(var1 -> var1.readBoolean() ? Optional.of((T)var0.decode(var1)) : Optional.empty(), (var1, var2) -> {
         var1.writeBoolean(var2.isPresent());
         var2.ifPresent(var2x -> var0.encode(var1, var2x));
      });
   }

   public static <T> Function<StreamCodec<ByteBuf, T>, StreamCodec<ByteBuf, List<T>>> list() {
      return list(Integer.MAX_VALUE);
   }

   public static <T> Function<StreamCodec<ByteBuf, T>, StreamCodec<ByteBuf, List<T>>> list(int var0) {
      return var1 -> simple(var2 -> {
         int var3 = fb(var2).readVarInt();
         if (var3 >= 0 && var3 <= var0) {
            ArrayList var4 = new ArrayList(var3);

            for (int var5 = 0; var5 < var3; var5++) {
               var4.add(var1.decode(var2));
            }

            return var4;
         } else {
            throw new IllegalArgumentException("list too large");
         }
      }, (var2, var3) -> {
         if (var3.size() > var0) {
            throw new IllegalArgumentException("list too large");
         } else {
            fb(var2).writeVarInt(var3.size());

            for (Object var5 : var3) {
               var1.encode(var2, (T)var5);
            }
         }
      });
   }

   public static <T> StreamCodec<ByteBuf, T> idMapper(IntFunction<T> var0, ToIntFunction<T> var1) {
      return VAR_INT.map(var0::apply, var1::applyAsInt);
   }

   public static <T> StreamCodec<ByteBuf, T> idMapper(IdMap<T> var0) {
      return idMapper(var0::byId, var0::getId);
   }

   private static FriendlyByteBuf fb(ByteBuf var0) {
      return new FriendlyByteBuf(var0);
   }

   private static <T> StreamCodec<ByteBuf, T> simple(final Function<ByteBuf, T> var0, final BiConsumer<ByteBuf, T> var1) {
      return new StreamCodec<ByteBuf, T>() {
         @Override
         public T decode(ByteBuf var1x) {
            return (T)var0.apply(var1x);
         }

         @Override
         public void encode(ByteBuf var1x, T var2) {
            var1.accept(var1x, var2);
         }
      };
   }

   private ByteBufCodecs() {
   }
}
