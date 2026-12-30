package com.flpv.network;

import com.flpv.client.render.StructureHitboxDebugRenderer;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVDebugHitboxesPacket(boolean enabled) {
   public static void encode(FLPVDebugHitboxesPacket var0, FriendlyByteBuf var1) {
      var1.writeBoolean(var0.enabled);
   }

   public static FLPVDebugHitboxesPacket decode(FriendlyByteBuf var0) {
      return new FLPVDebugHitboxesPacket(var0.readBoolean());
   }

   public static void handle(FLPVDebugHitboxesPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> StructureHitboxDebugRenderer.setEnabled(var0.enabled));
      var2.setPacketHandled(true);
   }
}
