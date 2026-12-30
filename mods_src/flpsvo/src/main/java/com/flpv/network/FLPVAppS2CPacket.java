package com.flpv.network;

import com.flpv.client.kpk.app.AppsClient;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVAppS2CPacket(String app, int op, byte[] data) {
   public static final int MAX_BODY = 600000;

   public static void encode(FLPVAppS2CPacket var0, FriendlyByteBuf var1) {
      var1.writeUtf(var0.app, 16);
      var1.writeVarInt(var0.op);
      var1.writeByteArray(var0.data);
   }

   public static FLPVAppS2CPacket decode(FriendlyByteBuf var0) {
      return new FLPVAppS2CPacket(var0.readUtf(16), var0.readVarInt(), var0.readByteArray(600000));
   }

   public static void handle(FLPVAppS2CPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> AppsClient.receive(var0.app, var0.op, var0.data)));
      var2.setPacketHandled(true);
   }
}
