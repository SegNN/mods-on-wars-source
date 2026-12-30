package com.flpv.network;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public record HealBodyPartPacket(int partOrdinal, boolean fromCarried, int slotIndex) {
   public HealBodyPartPacket(int var1) {
      this(var1, true, -1);
   }

   public static void encode(HealBodyPartPacket var0, FriendlyByteBuf var1) {
      var1.writeVarInt(var0.partOrdinal);
      var1.writeBoolean(var0.fromCarried);
      var1.writeVarInt(var0.slotIndex);
   }

   public static HealBodyPartPacket decode(FriendlyByteBuf var0) {
      return new HealBodyPartPacket(var0.readVarInt(), var0.readBoolean(), var0.readVarInt());
   }

   public static void handle(HealBodyPartPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> FLPVNetwork.handleServerPacket(var0, var2));
      var2.setPacketHandled(true);
   }
}
