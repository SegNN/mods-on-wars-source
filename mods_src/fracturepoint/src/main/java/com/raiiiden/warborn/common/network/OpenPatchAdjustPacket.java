package com.raiiiden.warborn.common.network;

import com.raiiiden.warborn.client.network.ClientPacketHandler;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public class OpenPatchAdjustPacket {
   public OpenPatchAdjustPacket() {
   }

   public OpenPatchAdjustPacket(FriendlyByteBuf buf) {
   }

   public void encode(FriendlyByteBuf buf) {
   }

   public static void handle(OpenPatchAdjustPacket packet, Supplier<Context> ctx) {
      ClientNetworkWork.enqueueClient(ctx, ClientPacketHandler::openPatchAdjust);
   }
}
