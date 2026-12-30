package com.flpv.vehicledmg.net;

import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.simple.SimpleChannel;

public final class VehicleDamageNetwork {
   private VehicleDamageNetwork() {
   }

   public static int register(SimpleChannel var0, int var1) {
      var0.messageBuilder(VehicleStateS2CPacket.class, var1++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(VehicleStateS2CPacket::encode)
         .decoder(VehicleStateS2CPacket::decode)
         .consumerMainThread(VehicleStateS2CPacket::handle)
         .add();
      var0.messageBuilder(VehicleHitDebugS2CPacket.class, var1++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(VehicleHitDebugS2CPacket::encode)
         .decoder(VehicleHitDebugS2CPacket::decode)
         .consumerMainThread(VehicleHitDebugS2CPacket::handle)
         .add();
      return var1;
   }
}
