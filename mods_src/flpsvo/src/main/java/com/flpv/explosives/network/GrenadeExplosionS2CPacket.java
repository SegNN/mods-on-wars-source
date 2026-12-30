package com.flpv.explosives.network;

import com.flpv.explosives.client.GrenadeExplosionClientHandler;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public class GrenadeExplosionS2CPacket {
   private final double x;
   private final double y;
   private final double z;
   private final byte profile;

   public GrenadeExplosionS2CPacket(double var1, double var3, double var5, byte var7) {
      this.x = var1;
      this.y = var3;
      this.z = var5;
      this.profile = var7;
   }

   public static void encode(GrenadeExplosionS2CPacket var0, FriendlyByteBuf var1) {
      var1.writeDouble(var0.x);
      var1.writeDouble(var0.y);
      var1.writeDouble(var0.z);
      var1.writeByte(var0.profile);
   }

   public static GrenadeExplosionS2CPacket decode(FriendlyByteBuf var0) {
      return new GrenadeExplosionS2CPacket(var0.readDouble(), var0.readDouble(), var0.readDouble(), var0.readByte());
   }

   public static void handle(GrenadeExplosionS2CPacket var0, Supplier<Context> var1) {
      ((Context)var1.get()).enqueueWork(() -> GrenadeExplosionClientHandler.handle(var0.x, var0.y, var0.z, var0.profile));
      ((Context)var1.get()).setPacketHandled(true);
   }
}
