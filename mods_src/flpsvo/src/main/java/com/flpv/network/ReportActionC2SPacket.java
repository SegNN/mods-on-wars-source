package com.flpv.network;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public record ReportActionC2SPacket(int action, int ticketId, String text, String extra) {
   private static final int MAX_TEXT_LENGTH = 512;
   private static final int MAX_EXTRA_LENGTH = 64;

   public static void encode(ReportActionC2SPacket var0, FriendlyByteBuf var1) {
      var1.writeVarInt(var0.action);
      var1.writeVarInt(var0.ticketId);
      var1.writeUtf(var0.text == null ? "" : var0.text, 512);
      var1.writeUtf(var0.extra == null ? "" : var0.extra, 64);
   }

   public static ReportActionC2SPacket decode(FriendlyByteBuf var0) {
      return new ReportActionC2SPacket(var0.readVarInt(), var0.readVarInt(), var0.readUtf(512), var0.readUtf(64));
   }

   public static void handle(ReportActionC2SPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> FLPVNetwork.handleServerPacket(var0, var2));
      var2.setPacketHandled(true);
   }
}
