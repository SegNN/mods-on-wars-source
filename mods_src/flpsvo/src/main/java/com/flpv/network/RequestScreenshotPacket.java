package com.flpv.network;

import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public class RequestScreenshotPacket {
   private final UUID transactionId;
   private final String adminName;

   public RequestScreenshotPacket(UUID var1, String var2) {
      this.transactionId = var1;
      this.adminName = var2;
   }

   public RequestScreenshotPacket(FriendlyByteBuf var1) {
      this.transactionId = var1.readUUID();
      this.adminName = var1.readUtf();
   }

   public void encode(FriendlyByteBuf var1) {
      var1.writeUUID(this.transactionId);
      var1.writeUtf(this.adminName);
   }

   public static void handle(RequestScreenshotPacket var0, Supplier<Context> var1) {
      ((Context)var1.get()).enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
         try {
            Class var2 = Class.forName("com.flpv.client.screenshot.ClientScreenshotPacketHandler");
            var2.getMethod("handleRequest", RequestScreenshotPacket.class, Supplier.class).invoke(null, var0, var1);
         } catch (Exception var3) {
            var3.printStackTrace();
         }
      }));
      ((Context)var1.get()).setPacketHandled(true);
   }

   public UUID getTransactionId() {
      return this.transactionId;
   }

   public String getAdminName() {
      return this.adminName;
   }
}
