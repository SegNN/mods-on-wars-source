package com.flpv.network;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public class RequestCapturedDataPacket {
   private static final int MAX_FILENAME_LENGTH = 128;
   private final String filename;

   public RequestCapturedDataPacket(String var1) {
      this.filename = var1;
   }

   public RequestCapturedDataPacket(FriendlyByteBuf var1) {
      this.filename = var1.readUtf(128);
   }

   public void encode(FriendlyByteBuf var1) {
      var1.writeUtf(this.filename, 128);
   }

   public static void handle(RequestCapturedDataPacket var0, Supplier<Context> var1) {
      ((Context)var1.get()).enqueueWork(() -> FLPVNetwork.handleServerPacket(var0, (Context)var1.get()));
      ((Context)var1.get()).setPacketHandled(true);
   }

   public String getFilename() {
      return this.filename;
   }
}
