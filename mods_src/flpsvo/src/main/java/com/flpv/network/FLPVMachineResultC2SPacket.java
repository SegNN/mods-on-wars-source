package com.flpv.network;

import com.flpv.economy.FLPVFactoryPlant;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVMachineResultC2SPacket(int sessionId, int kind, int arg, int clientMs) {
   public static void encode(FLPVMachineResultC2SPacket var0, FriendlyByteBuf var1) {
      var1.writeVarInt(var0.sessionId);
      var1.writeByte(var0.kind);
      var1.writeByte(var0.arg);
      var1.writeVarInt(Math.max(0, var0.clientMs));
   }

   public static FLPVMachineResultC2SPacket decode(FriendlyByteBuf var0) {
      return new FLPVMachineResultC2SPacket(var0.readVarInt(), var0.readByte(), var0.readByte(), var0.readVarInt());
   }

   public static void handle(FLPVMachineResultC2SPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      long var3 = System.currentTimeMillis();
      var2.enqueueWork(() -> {
         ServerPlayer var4 = var2.getSender();
         if (var4 != null) {
            FLPVFactoryPlant.assemblyInput(var4, var0.sessionId, var0.kind, var0.arg, var0.clientMs, var3);
         }
      });
      var2.setPacketHandled(true);
   }
}
