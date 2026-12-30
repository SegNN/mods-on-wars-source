package com.raiiiden.warborn.common.network;

import com.raiiiden.warborn.common.event.PatchServerEvents;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public class RequestPatchTexturePacket {
   private final String patchId;

   public RequestPatchTexturePacket(String patchId) {
      this.patchId = patchId;
   }

   public RequestPatchTexturePacket(FriendlyByteBuf buf) {
      this.patchId = buf.readUtf();
   }

   public void encode(FriendlyByteBuf buf) {
      buf.writeUtf(this.patchId);
   }

   public String getPatchId() {
      return this.patchId;
   }

   public static void handle(RequestPatchTexturePacket packet, Supplier<Context> ctx) {
      ctx.get().enqueueWork(() -> {
         if (ctx.get().getDirection().getReceptionSide().isServer()) {
            PatchServerEvents.handleTextureRequest(ctx.get().getSender(), packet.getPatchId());
         }
      });
      ctx.get().setPacketHandled(true);
   }
}
