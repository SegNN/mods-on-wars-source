package com.flpv.network;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public class AdminScreenshotChunkPacket {
   private final String filename;
   private final int chunkIndex;
   private final int totalChunks;
   private final byte[] data;

   public AdminScreenshotChunkPacket(String var1, int var2, int var3, byte[] var4) {
      this.filename = var1;
      this.chunkIndex = var2;
      this.totalChunks = var3;
      this.data = var4;
   }

   public AdminScreenshotChunkPacket(FriendlyByteBuf var1) {
      this.filename = var1.readUtf();
      this.chunkIndex = var1.readInt();
      this.totalChunks = var1.readInt();
      this.data = var1.readByteArray();
   }

   public void encode(FriendlyByteBuf var1) {
      var1.writeUtf(this.filename);
      var1.writeInt(this.chunkIndex);
      var1.writeInt(this.totalChunks);
      var1.writeByteArray(this.data);
   }

   public static void handle(AdminScreenshotChunkPacket var0, Supplier<Context> var1) {
      ((Context)var1.get()).enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
         try {
            Class var2 = Class.forName("com.flpv.client.screenshot.ClientScreenshotPacketHandler");
            var2.getMethod("handleAdminScreenshotChunk", AdminScreenshotChunkPacket.class, Supplier.class).invoke(null, var0, var1);
         } catch (Exception var3) {
            var3.printStackTrace();
         }
      }));
      ((Context)var1.get()).setPacketHandled(true);
   }

   public String getFilename() {
      return this.filename;
   }

   public int getChunkIndex() {
      return this.chunkIndex;
   }

   public int getTotalChunks() {
      return this.totalChunks;
   }

   public byte[] getData() {
      return this.data;
   }
}
