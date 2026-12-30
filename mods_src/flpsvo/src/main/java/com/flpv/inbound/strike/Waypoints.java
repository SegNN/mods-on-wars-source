package com.flpv.inbound.strike;

import com.flpv.inbound.compat.mc120.ByteBufCodecs;
import com.flpv.inbound.compat.mc120.StreamCodec;
import com.flpv.inbound.guidance.Route;
import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.world.phys.Vec3;

public record Waypoints(List<Vec3> points) {
   public static final int MAX = 5;
   public static final Waypoints NONE = new Waypoints(List.of());
   private static final StreamCodec<ByteBuf, Vec3> POINT = StreamCodec.composite(
      ByteBufCodecs.DOUBLE, Vec3::x, ByteBufCodecs.DOUBLE, Vec3::z, (var0, var1) -> new Vec3(var0, 0.0, var1)
   );
   public static final StreamCodec<ByteBuf, Waypoints> STREAM_CODEC = POINT.apply(ByteBufCodecs.list(5)).map(Waypoints::new, Waypoints::points);
   public static final Codec<Waypoints> CODEC = Vec3.CODEC.listOf().xmap(Waypoints::new, Waypoints::points);

   public Waypoints(List<Vec3> points) {
      points = points.stream().limit(5L).map(var0 -> new Vec3(var0.x, 0.0, var0.z)).toList();
      this.points = points;
   }

   public boolean isEmpty() {
      return this.points.isEmpty();
   }

   public int size() {
      return this.points.size();
   }

   public double length(Vec3 var1, Vec3 var2) {
      return this.route(var1).remaining(var1, var2);
   }

   public boolean within(WeaponType var1, Vec3 var2, Vec3 var3) {
      WeaponSpec.Route var4 = var1.spec().route();
      return var4.waypoints() && this.length(var2, var3) <= var4.reach();
   }

   public Route route(Vec3 var1) {
      return Route.operator(this.points, var1);
   }

   public Vec3 afar(Vec3 var1, double var2) {
      Vec3 var4 = this.points.get(0);
      Vec3 var5 = this.points.size() > 1 ? this.points.get(1) : new Vec3(var1.x, 0.0, var1.z);
      Vec3 var6 = var5.subtract(var4);
      Vec3 var7 = var6.lengthSqr() < 1.0E-6 ? new Vec3(0.0, 0.0, 1.0) : var6.normalize();
      return var4.subtract(var7.scale(var2));
   }
}
