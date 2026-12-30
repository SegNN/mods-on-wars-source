package com.flpv.network;

import com.flpv.client.FLPVVersionClient;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVHelloS2CPacket(int revision) {
   public static void encode(FLPVHelloS2CPacket var0, FriendlyByteBuf var1) {
      var1.writeVarInt(var0.revision);
   }

   public static FLPVHelloS2CPacket decode(FriendlyByteBuf var0) {
      return new FLPVHelloS2CPacket(var0.readVarInt());
   }

   public static void handle(FLPVHelloS2CPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> FLPVVersionClient.onServerRevision(var0.revision)));
      var2.setPacketHandled(true);
   }
}
