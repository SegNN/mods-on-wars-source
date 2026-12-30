package com.flpv.inbound.grid;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public record Outage(int id, double x, double z, double radius, long start, double speed, long restoreAt, int restoreSpread, int node) {
   public static final long NEVER = Long.MAX_VALUE;
   private static final double SPREAD = 0.5;
   public static final Codec<Outage> CODEC = RecordCodecBuilder.create(
      var0 -> var0.group(
            Codec.INT.fieldOf("id").forGetter(Outage::id),
            Codec.DOUBLE.fieldOf("x").forGetter(Outage::x),
            Codec.DOUBLE.fieldOf("z").forGetter(Outage::z),
            Codec.DOUBLE.fieldOf("radius").forGetter(Outage::radius),
            Codec.LONG.fieldOf("start").forGetter(Outage::start),
            Codec.DOUBLE.fieldOf("speed").forGetter(Outage::speed),
            Codec.LONG.fieldOf("restore_at").forGetter(Outage::restoreAt),
            Codec.INT.fieldOf("restore_spread").forGetter(Outage::restoreSpread),
            Codec.INT.optionalFieldOf("node", -1).forGetter(Outage::node)
         )
         .apply(var0, Outage::new)
   );

   public boolean covers(long var1) {
      return covers(this.x, this.z, this.radius, var1);
   }

   public static boolean covers(double var0, double var2, double var4, long var6) {
      double var8 = Districts.seedX(var6) - var0;
      double var10 = Districts.seedZ(var6) - var2;
      return var8 * var8 + var10 * var10 <= var4 * var4;
   }

   public long darkAt(long var1) {
      double var3 = Math.hypot(Districts.seedX(var1) - this.x, Districts.seedZ(var1) - this.z);
      return this.start + Math.round(var3 / this.speed * (0.75 + 0.5 * Districts.unit(var1, 3)));
   }

   public long lightAt(long var1) {
      return this.restoreAt == Long.MAX_VALUE ? Long.MAX_VALUE : this.restoreAt + Math.round(this.restoreSpread * Districts.unit(var1, 4));
   }

   public boolean dark(long var1, long var3) {
      return this.covers(var1) && this.darkAt(var1) <= var3 && var3 < this.lightAt(var1);
   }

   public boolean over(long var1) {
      return this.restoreAt != Long.MAX_VALUE && var1 >= this.restoreAt + this.restoreSpread;
   }

   public Outage restoring(long var1, int var3) {
      return new Outage(this.id, this.x, this.z, this.radius, this.start, this.speed, var1, var3, this.node);
   }

   public long lastDark() {
      return this.start + Math.round(this.radius / this.speed * 1.25) + 1L;
   }
}
