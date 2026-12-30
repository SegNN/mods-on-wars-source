package com.flpv.network;

import com.flpv.client.FLPVVehicleSpawnMode;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVVehicleSpawnResultPacket(boolean success, String message) {
   private static final int MAX_MESSAGE = 160;

   public static void encode(FLPVVehicleSpawnResultPacket var0, FriendlyByteBuf var1) {
      var1.writeBoolean(var0.success);
      var1.writeUtf(var0.message == null ? "" : var0.message, 160);
   }

   public static FLPVVehicleSpawnResultPacket decode(FriendlyByteBuf var0) {
      return new FLPVVehicleSpawnResultPacket(var0.readBoolean(), var0.readUtf(160));
   }

   public static void handle(FLPVVehicleSpawnResultPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> FLPVVehicleSpawnMode.handleSpawnResult(var0.success, var0.message));
      var2.setPacketHandled(true);
   }
}
