package com.flpv.inbound.nuclear.radiation;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public record RadiationDose(float doseGy, float contamination, long exposedAt, float rate) {
   public static final RadiationDose NONE = new RadiationDose(0.0F, 0.0F, -1L, 0.0F);
   public static final Codec<RadiationDose> CODEC = RecordCodecBuilder.create(
      var0 -> var0.group(
            Codec.FLOAT.fieldOf("dose").forGetter(RadiationDose::doseGy),
            Codec.FLOAT.optionalFieldOf("contamination", 0.0F).forGetter(RadiationDose::contamination),
            Codec.LONG.optionalFieldOf("exposed_at", -1L).forGetter(RadiationDose::exposedAt),
            Codec.FLOAT.optionalFieldOf("rate", 0.0F).forGetter(RadiationDose::rate)
         )
         .apply(var0, RadiationDose::new)
   );

   public boolean isExposed() {
      return this.exposedAt >= 0L;
   }
}
