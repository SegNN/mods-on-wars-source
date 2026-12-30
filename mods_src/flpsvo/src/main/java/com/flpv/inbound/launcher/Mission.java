package com.flpv.inbound.launcher;

import com.flpv.inbound.strike.Waypoints;
import com.flpv.inbound.strike.WeaponType;
import com.flpv.inbound.target.Target;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.phys.Vec3;

public record Mission(WeaponType weapon, int count, int spread, Target target, Vec3 point, Waypoints via, int flightClearance) {
   public static final Codec<Mission> CODEC = RecordCodecBuilder.create(
      var0 -> var0.group(
            WeaponType.CODEC.fieldOf("weapon").forGetter(Mission::weapon),
            Codec.intRange(1, Integer.MAX_VALUE).fieldOf("count").forGetter(Mission::count),
            Codec.intRange(0, Integer.MAX_VALUE).fieldOf("spread").forGetter(Mission::spread),
            Target.CODEC.fieldOf("target").forGetter(Mission::target),
            Vec3.CODEC.fieldOf("point").forGetter(Mission::point),
            Waypoints.CODEC.optionalFieldOf("via", Waypoints.NONE).forGetter(Mission::via),
            Codec.INT.optionalFieldOf("flight_clearance", 0).forGetter(Mission::flightClearance)
         )
         .apply(var0, Mission::new)
   );

   public Mission(WeaponType var1, int var2, int var3, Target var4, Vec3 var5, Waypoints var6) {
      this(var1, var2, var3, var4, var5, var6, 0);
   }

   public Mission(WeaponType weapon, int count, int spread, Target target, Vec3 point, Waypoints via, int flightClearance) {
      if (!(target instanceof Target.Point) && !(target instanceof Target.Ground)) {
         target = new Target.Point(point);
      }

      if (!weapon.spec().route().waypoints()) {
         via = Waypoints.NONE;
      }

      this.weapon = weapon;
      this.count = count;
      this.spread = spread;
      this.target = (Target)target;
      this.point = point;
      this.via = via;
      this.flightClearance = flightClearance;
   }

   public static boolean accepts(WeaponType var0) {
      return var0.spec().rack() != null;
   }

   public Vec3 heading() {
      return this.via.isEmpty() ? this.point : this.via.points().get(0);
   }
}
