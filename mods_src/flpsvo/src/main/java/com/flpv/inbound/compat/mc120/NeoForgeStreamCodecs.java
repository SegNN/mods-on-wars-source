package com.flpv.inbound.compat.mc120;

import io.netty.buffer.ByteBuf;
import java.util.function.Function;

public final class NeoForgeStreamCodecs {
   public static <B extends ByteBuf, A, C, D, E, F, G, H, R> StreamCodec<B, R> composite(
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
      return StreamCodec.composite(var0, var1, var2, var3, var4, var5, var6, var7, var8, var9, var10, var11, var12, var13, var14);
   }

   private NeoForgeStreamCodecs() {
   }
}
