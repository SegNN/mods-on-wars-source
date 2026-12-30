package com.flpv.network;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public class AdminRequestScreenshotPacket {
   private static final int MAX_PLAYER_NAME_LENGTH = 32;
   private final String targetPlayerName;

   public AdminRequestScreenshotPacket(String var1) {
      this.targetPlayerName = var1;
   }

   public AdminRequestScreenshotPacket(FriendlyByteBuf var1) {
      this.targetPlayerName = var1.readUtf(32);
   }

   public void encode(FriendlyByteBuf var1) {
      var1.writeUtf(this.targetPlayerName, 32);
   }

   public static void handle(AdminRequestScreenshotPacket var0, Supplier<Context> var1) {
      ((Context)var1.get()).enqueueWork(() -> FLPVNetwork.handleServerPacket(var0, (Context)var1.get()));
      ((Context)var1.get()).setPacketHandled(true);
   }

   public String getTargetPlayerName() {
      return this.targetPlayerName;
   }
}
