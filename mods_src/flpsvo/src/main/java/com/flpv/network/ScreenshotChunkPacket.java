package com.flpv.network;

import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public class ScreenshotChunkPacket {
   private static final int MAX_CHUNK_BYTES = 16384;
   private static final int MAX_ADMIN_NAME_LENGTH = 32;
   private final UUID transactionId;
   private final int chunkIndex;
   private final int totalChunks;
   private final byte[] data;
   private final String adminName;

   public ScreenshotChunkPacket(UUID var1, int var2, int var3, byte[] var4, String var5) {
      this.transactionId = var1;
      this.chunkIndex = var2;
      this.totalChunks = var3;
      this.data = var4;
      this.adminName = var5;
   }

   public ScreenshotChunkPacket(FriendlyByteBuf var1) {
      this.transactionId = var1.readUUID();
      this.chunkIndex = var1.readInt();
      this.totalChunks = var1.readInt();
      this.data = var1.readByteArray(16384);
      this.adminName = var1.readUtf(32);
   }

   public void encode(FriendlyByteBuf var1) {
      var1.writeUUID(this.transactionId);
      var1.writeInt(this.chunkIndex);
      var1.writeInt(this.totalChunks);
      var1.writeByteArray(this.data);
      var1.writeUtf(this.adminName, 32);
   }

   public static void handle(ScreenshotChunkPacket var0, Supplier<Context> var1) {
      ((Context)var1.get()).enqueueWork(() -> FLPVNetwork.handleServerPacket(var0, (Context)var1.get()));
      ((Context)var1.get()).setPacketHandled(true);
   }

   public UUID getTransactionId() {
      return this.transactionId;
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

   public String getAdminName() {
      return this.adminName;
   }
}
