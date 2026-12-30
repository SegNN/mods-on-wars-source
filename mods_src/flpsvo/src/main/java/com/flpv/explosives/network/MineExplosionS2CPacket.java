package com.flpv.explosives.network;

import com.flpv.explosives.client.MineExplosionClientHandler;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public class MineExplosionS2CPacket {
   private final double x;
   private final double y;
   private final double z;
   private final byte mineType;

   public MineExplosionS2CPacket(double var1, double var3, double var5, byte var7) {
      this.x = var1;
      this.y = var3;
      this.z = var5;
      this.mineType = var7;
   }

   public static void encode(MineExplosionS2CPacket var0, FriendlyByteBuf var1) {
      var1.writeDouble(var0.x);
      var1.writeDouble(var0.y);
      var1.writeDouble(var0.z);
      var1.writeByte(var0.mineType);
   }

   public static MineExplosionS2CPacket decode(FriendlyByteBuf var0) {
      return new MineExplosionS2CPacket(var0.readDouble(), var0.readDouble(), var0.readDouble(), var0.readByte());
   }

   public static void handle(MineExplosionS2CPacket var0, Supplier<Context> var1) {
      ((Context)var1.get()).enqueueWork(() -> MineExplosionClientHandler.handle(var0.x, var0.y, var0.z, var0.mineType));
      ((Context)var1.get()).setPacketHandled(true);
   }
}
