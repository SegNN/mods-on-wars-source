package com.raiiiden.warborn.common.network;

import com.raiiiden.warborn.client.network.ClientPacketHandler;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public class PatchTexturePacket {
   private final String patchId;
   private final byte[] pngData;

   public PatchTexturePacket(String patchId, byte[] pngData) {
      this.patchId = patchId;
      this.pngData = pngData;
   }

   public PatchTexturePacket(FriendlyByteBuf buf) {
      this.patchId = buf.readUtf();
      int len = buf.readVarInt();
      this.pngData = new byte[len];
      buf.readBytes(this.pngData);
   }

   public void encode(FriendlyByteBuf buf) {
      buf.writeUtf(this.patchId);
      buf.writeVarInt(this.pngData.length);
      buf.writeBytes(this.pngData);
   }

   public String getPatchId() {
      return this.patchId;
   }

   public byte[] getPngData() {
      return this.pngData;
   }

   public static void handle(PatchTexturePacket packet, Supplier<Context> ctx) {
      ClientNetworkWork.enqueueClient(ctx, () -> ClientPacketHandler.handlePatchTexture(packet));
   }
}
