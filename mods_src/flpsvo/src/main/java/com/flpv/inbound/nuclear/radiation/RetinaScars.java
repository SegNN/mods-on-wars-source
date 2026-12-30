package com.flpv.inbound.nuclear.radiation;

import com.flpv.inbound.compat.mc120.ByteBufCodecs;
import com.flpv.inbound.compat.mc120.StreamCodec;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;

public record RetinaScars(List<RetinaScars.Scar> scars) {
   public static final int MAX = 8;
   public static final RetinaScars NONE = new RetinaScars(List.of());
   public static final Codec<RetinaScars> CODEC = RetinaScars.Scar.CODEC.listOf().xmap(RetinaScars::new, RetinaScars::scars);
   public static final StreamCodec<ByteBuf, RetinaScars> STREAM_CODEC = RetinaScars.Scar.STREAM_CODEC
      .apply(ByteBufCodecs.list(8))
      .map(RetinaScars::new, RetinaScars::scars);

   public RetinaScars(List<RetinaScars.Scar> scars) {
      scars = List.copyOf(scars);
      this.scars = scars;
   }

   public boolean isEmpty() {
      return this.scars.isEmpty();
   }

   public RetinaScars with(RetinaScars.Scar var1) {
      ArrayList var2 = new ArrayList<>(this.scars);
      var2.add(var1);

      while (var2.size() > 8) {
         var2.remove(0);
      }

      return new RetinaScars(var2);
   }

   public record Scar(float x, float y, float r) {
      public static final Codec<RetinaScars.Scar> CODEC = RecordCodecBuilder.create(
         var0 -> var0.group(
               Codec.FLOAT.fieldOf("x").forGetter(RetinaScars.Scar::x),
               Codec.FLOAT.fieldOf("y").forGetter(RetinaScars.Scar::y),
               Codec.FLOAT.fieldOf("r").forGetter(RetinaScars.Scar::r)
            )
            .apply(var0, RetinaScars.Scar::new)
      );
      public static final StreamCodec<ByteBuf, RetinaScars.Scar> STREAM_CODEC = StreamCodec.composite(
         ByteBufCodecs.FLOAT, RetinaScars.Scar::x, ByteBufCodecs.FLOAT, RetinaScars.Scar::y, ByteBufCodecs.FLOAT, RetinaScars.Scar::r, RetinaScars.Scar::new
      );
   }
}
