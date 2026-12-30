package com.flpv.network;

import com.flpv.client.gui.economy.FLPVRepairScreen;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVRepairStartS2CPacket(int sessionId, int pointId, long seed, int wires, int fault, int severity) {
   public static void encode(FLPVRepairStartS2CPacket var0, FriendlyByteBuf var1) {
      var1.writeVarInt(var0.sessionId);
      var1.writeVarInt(var0.pointId);
      var1.writeLong(var0.seed);
      var1.writeVarInt(var0.wires);
      var1.writeVarInt(var0.fault);
      var1.writeVarInt(var0.severity);
   }

   public static FLPVRepairStartS2CPacket decode(FriendlyByteBuf var0) {
      return new FLPVRepairStartS2CPacket(var0.readVarInt(), var0.readVarInt(), var0.readLong(), var0.readVarInt(), var0.readVarInt(), var0.readVarInt());
   }

   public static void handle(FLPVRepairStartS2CPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> FLPVRepairScreen.open(var0)));
      var2.setPacketHandled(true);
   }
}
