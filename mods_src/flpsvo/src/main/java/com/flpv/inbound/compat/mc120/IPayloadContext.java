package com.flpv.inbound.compat.mc120;

import com.flpv.inbound.net.ClientHooks;
import com.flpv.inbound.net.InboundNetwork;
import net.minecraft.network.Connection;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.network.NetworkEvent.Context;

public final class IPayloadContext {
   private final Context context;

   public IPayloadContext(Context var1) {
      this.context = var1;
   }

   public Player player() {
      ServerPlayer var1 = this.context.getSender();
      return (Player)(var1 != null ? var1 : ClientHooks.get().player());
   }

   public Context forgeContext() {
      return this.context;
   }

   public Connection connection() {
      return this.context.getNetworkManager();
   }

   public void reply(CustomPacketPayload var1) {
      InboundNetwork.sendToServer(var1);
   }
}
