package com.flpv.inbound.nuclear.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;

public record NukeSeen(long bornAt, List<Integer> pulse, List<Integer> blast, long falloutAt) {
   public static final NukeSeen NONE = new NukeSeen(-1L, List.of(), List.of(), -1L);
   public static final Codec<NukeSeen> CODEC = RecordCodecBuilder.create(
      var0 -> var0.group(
            Codec.LONG.optionalFieldOf("born_at", -1L).forGetter(NukeSeen::bornAt),
            Codec.INT.listOf().optionalFieldOf("pulse", List.of()).forGetter(NukeSeen::pulse),
            Codec.INT.listOf().optionalFieldOf("blast", List.of()).forGetter(NukeSeen::blast),
            Codec.LONG.optionalFieldOf("fallout_at", -1L).forGetter(NukeSeen::falloutAt)
         )
         .apply(var0, NukeSeen::new)
   );

   public NukeSeen(long bornAt, List<Integer> pulse, List<Integer> blast, long falloutAt) {
      pulse = List.copyOf(pulse);
      blast = List.copyOf(blast);
      this.bornAt = bornAt;
      this.pulse = pulse;
      this.blast = blast;
      this.falloutAt = falloutAt;
   }

   public boolean bornAfter(double var1) {
      return this.bornAt >= 0L && this.bornAt > var1;
   }

   public boolean pulsed(int var1) {
      return this.pulse.contains(var1);
   }

   public boolean blasted(int var1) {
      return this.blast.contains(var1);
   }

   public NukeSeen withBorn(long var1) {
      return this.bornAt >= 0L ? this : new NukeSeen(var1, this.pulse, this.blast, this.falloutAt);
   }

   public NukeSeen withPulse(int var1) {
      return this.pulsed(var1) ? this : new NukeSeen(this.bornAt, plus(this.pulse, var1), this.blast, this.falloutAt);
   }

   public NukeSeen withBlast(int var1) {
      return this.blasted(var1) ? this : new NukeSeen(this.bornAt, this.pulse, plus(this.blast, var1), this.falloutAt);
   }

   public NukeSeen withFallout(long var1) {
      return var1 <= this.falloutAt ? this : new NukeSeen(this.bornAt, this.pulse, this.blast, var1);
   }

   private static List<Integer> plus(List<Integer> var0, int var1) {
      ArrayList var2 = new ArrayList(var0.size() + 1);
      var2.addAll(var0);
      var2.add(var1);
      return var2;
   }
}
