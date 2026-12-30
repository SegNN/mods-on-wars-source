package com.flpv.network;

import com.flpv.economy.FLPVFactoryPlant;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVMachineModeC2SPacket(int machineId, int mode) {
   public static void encode(FLPVMachineModeC2SPacket var0, FriendlyByteBuf var1) {
      var1.writeVarInt(var0.machineId);
      var1.writeByte(var0.mode);
   }

   public static FLPVMachineModeC2SPacket decode(FriendlyByteBuf var0) {
      return new FLPVMachineModeC2SPacket(var0.readVarInt(), var0.readByte());
   }

   public static void handle(FLPVMachineModeC2SPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> {
         ServerPlayer var2x = var2.getSender();
         if (var2x != null) {
            FLPVFactoryPlant.chooseMode(var2x, var0.machineId, var0.mode);
         }
      });
      var2.setPacketHandled(true);
   }
}
