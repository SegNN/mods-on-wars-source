package com.flpv.inbound.compat.mc120;

import io.netty.buffer.ByteBuf;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Function;

public interface StreamCodec<B extends ByteBuf, V> {
   V decode(B var1);

   void encode(B var1, V var2);

   static <B extends ByteBuf, V> StreamCodec<B, V> of(BiConsumer<B, V> var0, Function<B, V> var1) {
      return codec(var0, var1);
   }

   static <B extends ByteBuf, V> StreamCodec<B, V> unit(V var0) {
      return codec((var0x, var1) -> {}, var1 -> (V)var0);
   }

   default <B2 extends ByteBuf> StreamCodec<B2, V> cast() {
      return (StreamCodec<B2, V>)this;
   }

   default <R> StreamCodec<B, R> map(final Function<? super V, ? extends R> var1, final Function<? super R, ? extends V> var2) {
      return new StreamCodec<B, R>() {
         @Override
         public R decode(B var1x) {
            return (R)var1.apply(StreamCodec.this.decode(var1x));
         }

         @Override
         public void encode(B var1x, R var2x) {
            StreamCodec.this.encode(var1x, var2.apply(var2x));
         }
      };
   }

   default <R> R apply(Function<? super StreamCodec<B, V>, ? extends R> var1) {
      return (R)var1.apply(this);
   }

   static <B extends ByteBuf, A, R> StreamCodec<B, R> composite(StreamCodec<? super B, A> var0, Function<R, A> var1, Function<A, R> var2) {
      return codec((var2x, var3) -> var0.encode(var2x, var1.apply(var3)), var2x -> (R)var2.apply(var0.decode(var2x)));
   }

   static <B extends ByteBuf, A, C, R> StreamCodec<B, R> composite(
      StreamCodec<? super B, A> var0, Function<R, A> var1, StreamCodec<? super B, C> var2, Function<R, C> var3, BiFunction<A, C, R> var4
   ) {
      return codec((var4x, var5) -> {
         var0.encode(var4x, var1.apply(var5));
         var2.encode(var4x, var3.apply(var5));
      }, var3x -> (R)var4.apply(var0.decode(var3x), var2.decode(var3x)));
   }

   static <B extends ByteBuf, A, C, D, R> StreamCodec<B, R> composite(
      StreamCodec<? super B, A> var0,
      Function<R, A> var1,
      StreamCodec<? super B, C> var2,
      Function<R, C> var3,
      StreamCodec<? super B, D> var4,
      Function<R, D> var5,
      StreamCodec.Function3<A, C, D, R> var6
   ) {
      return codec((var6x, var7) -> {
         var0.encode(var6x, var1.apply(var7));
         var2.encode(var6x, var3.apply(var7));
         var4.encode(var6x, var5.apply(var7));
      }, var4x -> (R)var6.apply(var0.decode(var4x), var2.decode(var4x), var4.decode(var4x)));
   }

   static <B extends ByteBuf, A, C, D, E, R> StreamCodec<B, R> composite(
      StreamCodec<? super B, A> var0,
      Function<R, A> var1,
      StreamCodec<? super B, C> var2,
      Function<R, C> var3,
      StreamCodec<? super B, D> var4,
      Function<R, D> var5,
      StreamCodec<? super B, E> var6,
      Function<R, E> var7,
      StreamCodec.Function4<A, C, D, E, R> var8
   ) {
      return codec((var8x, var9) -> {
         var0.encode(var8x, var1.apply(var9));
         var2.encode(var8x, var3.apply(var9));
         var4.encode(var8x, var5.apply(var9));
         var6.encode(var8x, var7.apply(var9));
      }, var5x -> (R)var8.apply(var0.decode(var5x), var2.decode(var5x), var4.decode(var5x), var6.decode(var5x)));
   }

   static <B extends ByteBuf, A, C, D, E, F, R> StreamCodec<B, R> composite(
      StreamCodec<? super B, A> var0,
      Function<R, A> var1,
      StreamCodec<? super B, C> var2,
      Function<R, C> var3,
      StreamCodec<? super B, D> var4,
      Function<R, D> var5,
      StreamCodec<? super B, E> var6,
      Function<R, E> var7,
      StreamCodec<? super B, F> var8,
      Function<R, F> var9,
      StreamCodec.Function5<A, C, D, E, F, R> var10
   ) {
      return codec((var10x, var11) -> {
         var0.encode(var10x, var1.apply(var11));
         var2.encode(var10x, var3.apply(var11));
         var4.encode(var10x, var5.apply(var11));
         var6.encode(var10x, var7.apply(var11));
         var8.encode(var10x, var9.apply(var11));
      }, var6x -> (R)var10.apply(var0.decode(var6x), var2.decode(var6x), var4.decode(var6x), var6.decode(var6x), var8.decode(var6x)));
   }

   static <B extends ByteBuf, A, C, D, E, F, G, R> StreamCodec<B, R> composite(
      StreamCodec<? super B, A> var0,
      Function<R, A> var1,
      StreamCodec<? super B, C> var2,
      Function<R, C> var3,
      StreamCodec<? super B, D> var4,
      Function<R, D> var5,
      StreamCodec<? super B, E> var6,
      Function<R, E> var7,
      StreamCodec<? super B, F> var8,
      Function<R, F> var9,
      StreamCodec<? super B, G> var10,
      Function<R, G> var11,
      StreamCodec.Function6<A, C, D, E, F, G, R> var12
   ) {
      return codec((var12x, var13) -> {
         var0.encode(var12x, var1.apply(var13));
         var2.encode(var12x, var3.apply(var13));
         var4.encode(var12x, var5.apply(var13));
         var6.encode(var12x, var7.apply(var13));
         var8.encode(var12x, var9.apply(var13));
         var10.encode(var12x, var11.apply(var13));
      }, var7x -> (R)var12.apply(var0.decode(var7x), var2.decode(var7x), var4.decode(var7x), var6.decode(var7x), var8.decode(var7x), var10.decode(var7x)));
   }

   static <B extends ByteBuf, A, C, D, E, F, G, H, R> StreamCodec<B, R> composite(
      StreamCodec<? super B, A> var0,
      Function<R, A> var1,
      StreamCodec<? super B, C> var2,
      Function<R, C> var3,
      StreamCodec<? super B, D> var4,
      Function<R, D> var5,
      StreamCodec<? super B, E> var6,
      Function<R, E> var7,
      StreamCodec<? super B, F> var8,
      Function<R, F> var9,
      StreamCodec<? super B, G> var10,
      Function<R, G> var11,
      StreamCodec<? super B, H> var12,
      Function<R, H> var13,
      StreamCodec.Function7<A, C, D, E, F, G, H, R> var14
   ) {
      return codec(
         (var14x, var15) -> {
            var0.encode(var14x, var1.apply(var15));
            var2.encode(var14x, var3.apply(var15));
            var4.encode(var14x, var5.apply(var15));
            var6.encode(var14x, var7.apply(var15));
            var8.encode(var14x, var9.apply(var15));
            var10.encode(var14x, var11.apply(var15));
            var12.encode(var14x, var13.apply(var15));
         },
         var8x -> (R)var14.apply(
            var0.decode(var8x), var2.decode(var8x), var4.decode(var8x), var6.decode(var8x), var8.decode(var8x), var10.decode(var8x), var12.decode(var8x)
         )
      );
   }

   static <B extends ByteBuf, A, C, D, E, F, G, H, I, R> StreamCodec<B, R> composite(
      StreamCodec<? super B, A> var0,
      Function<R, A> var1,
      StreamCodec<? super B, C> var2,
      Function<R, C> var3,
      StreamCodec<? super B, D> var4,
      Function<R, D> var5,
      StreamCodec<? super B, E> var6,
      Function<R, E> var7,
      StreamCodec<? super B, F> var8,
      Function<R, F> var9,
      StreamCodec<? super B, G> var10,
      Function<R, G> var11,
      StreamCodec<? super B, H> var12,
      Function<R, H> var13,
      StreamCodec<? super B, I> var14,
      Function<R, I> var15,
      StreamCodec.Function8<A, C, D, E, F, G, H, I, R> var16
   ) {
      return codec(
         (var16x, var17) -> {
            var0.encode(var16x, var1.apply(var17));
            var2.encode(var16x, var3.apply(var17));
            var4.encode(var16x, var5.apply(var17));
            var6.encode(var16x, var7.apply(var17));
            var8.encode(var16x, var9.apply(var17));
            var10.encode(var16x, var11.apply(var17));
            var12.encode(var16x, var13.apply(var17));
            var14.encode(var16x, var15.apply(var17));
         },
         var9x -> (R)var16.apply(
            var0.decode(var9x),
            var2.decode(var9x),
            var4.decode(var9x),
            var6.decode(var9x),
            var8.decode(var9x),
            var10.decode(var9x),
            var12.decode(var9x),
            var14.decode(var9x)
         )
      );
   }

   private static <B extends ByteBuf, R> StreamCodec<B, R> codec(final BiConsumer<B, R> var0, final Function<B, R> var1) {
      return new StreamCodec<B, R>() {
         @Override
         public R decode(B var1x) {
            return (R)var1.apply(var1x);
         }

         @Override
         public void encode(B var1x, R var2) {
            var0.accept(var1x, var2);
         }
      };
   }

   public interface Function3<A, B, C, R> {
      R apply(A var1, B var2, C var3);
   }

   public interface Function4<A, B, C, D, R> {
      R apply(A var1, B var2, C var3, D var4);
   }

   public interface Function5<A, B, C, D, E, R> {
      R apply(A var1, B var2, C var3, D var4, E var5);
   }

   public interface Function6<A, B, C, D, E, F, R> {
      R apply(A var1, B var2, C var3, D var4, E var5, F var6);
   }

   public interface Function7<A, B, C, D, E, F, G, R> {
      R apply(A var1, B var2, C var3, D var4, E var5, F var6, G var7);
   }

   public interface Function8<A, B, C, D, E, F, G, H, R> {
      R apply(A var1, B var2, C var3, D var4, E var5, F var6, G var7, H var8);
   }
}
