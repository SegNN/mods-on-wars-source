package com.flpv.network;

import com.flpv.server.FLPVVehicleTerminalManager;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVVehicleTerminalExitPacket() {
   public static void encode(FLPVVehicleTerminalExitPacket var0, FriendlyByteBuf var1) {
   }

   public static FLPVVehicleTerminalExitPacket decode(FriendlyByteBuf var0) {
      return new FLPVVehicleTerminalExitPacket();
   }

   public static void handle(FLPVVehicleTerminalExitPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> {
         ServerPlayer var1x = var2.getSender();
         if (var1x != null) {
            FLPVVehicleTerminalManager.forgetViewer(var1x.getUUID());
         }
      });
      var2.setPacketHandled(true);
   }
}
