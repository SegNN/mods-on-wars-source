package com.flpv.data;

import net.minecraft.network.FriendlyByteBuf;

public record MapLinePoint(double x, double z) {
   public void encode(FriendlyByteBuf var1) {
      var1.writeDouble(this.x);
      var1.writeDouble(this.z);
   }

   public static MapLinePoint decode(FriendlyByteBuf var0) {
      return new MapLinePoint(var0.readDouble(), var0.readDouble());
   }
}
