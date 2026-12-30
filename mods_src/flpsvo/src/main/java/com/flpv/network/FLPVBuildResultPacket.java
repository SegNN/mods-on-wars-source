package com.flpv.network;

import com.flpv.client.FLPVBuildMode;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVBuildResultPacket(boolean success, int structureOrdinal, String message) {
   private static final int MAX_MESSAGE_LENGTH = 160;

   public static void encode(FLPVBuildResultPacket var0, FriendlyByteBuf var1) {
      var1.writeBoolean(var0.success);
      var1.writeVarInt(var0.structureOrdinal);
      var1.writeUtf(var0.message, 160);
   }

   public static FLPVBuildResultPacket decode(FriendlyByteBuf var0) {
      return new FLPVBuildResultPacket(var0.readBoolean(), var0.readVarInt(), var0.readUtf(160));
   }

   public static void handle(FLPVBuildResultPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> FLPVBuildMode.handlePlacementResult(var0.success, var0.structureOrdinal, var0.message));
      var2.setPacketHandled(true);
   }
}
