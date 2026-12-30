package com.raiiiden.warborn.common.network;

import com.raiiiden.warborn.client.network.ClientPacketHandler;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public class OpenPatchMenuPacket {
   public OpenPatchMenuPacket() {
   }

   public OpenPatchMenuPacket(FriendlyByteBuf buf) {
   }

   public void encode(FriendlyByteBuf buf) {
   }

   public static void handle(OpenPatchMenuPacket packet, Supplier<Context> ctx) {
      ClientNetworkWork.enqueueClient(ctx, ClientPacketHandler::openPatchMenu);
   }
}
