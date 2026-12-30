package com.flpv.network;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public class RequestScreenshotListPacket {
   public RequestScreenshotListPacket() {
   }

   public RequestScreenshotListPacket(FriendlyByteBuf var1) {
   }

   public void encode(FriendlyByteBuf var1) {
   }

   public static void handle(RequestScreenshotListPacket var0, Supplier<Context> var1) {
      ((Context)var1.get()).enqueueWork(() -> FLPVNetwork.handleServerPacket(var0, (Context)var1.get()));
      ((Context)var1.get()).setPacketHandled(true);
   }
}
