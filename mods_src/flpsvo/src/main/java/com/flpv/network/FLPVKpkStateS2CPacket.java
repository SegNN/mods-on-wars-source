package com.flpv.network;

import com.flpv.client.kpk.KpkClientState;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVKpkStateS2CPacket(int entityId, boolean open) {
   public static void encode(FLPVKpkStateS2CPacket var0, FriendlyByteBuf var1) {
      var1.writeVarInt(var0.entityId);
      var1.writeBoolean(var0.open);
   }

   public static FLPVKpkStateS2CPacket decode(FriendlyByteBuf var0) {
      return new FLPVKpkStateS2CPacket(var0.readVarInt(), var0.readBoolean());
   }

   public static void handle(FLPVKpkStateS2CPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> KpkClientState.set(var0.entityId, var0.open)));
      var2.setPacketHandled(true);
   }
}
