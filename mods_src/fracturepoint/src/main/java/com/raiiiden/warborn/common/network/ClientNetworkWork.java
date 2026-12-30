package com.raiiiden.warborn.common.network;

import java.util.function.Supplier;
import net.minecraftforge.network.NetworkEvent.Context;

final class ClientNetworkWork {
   private ClientNetworkWork() {
   }

   static void enqueueClient(Supplier<Context> ctx, Runnable clientWork) {
      Context context = ctx.get();
      context.enqueueWork(() -> {
         if (context.getDirection().getReceptionSide().isClient()) {
            clientWork.run();
         }
      });
      context.setPacketHandled(true);
   }
}
