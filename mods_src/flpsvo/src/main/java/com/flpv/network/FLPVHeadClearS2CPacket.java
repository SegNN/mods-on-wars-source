package com.flpv.network;

import com.flpv.client.heads.ClientHeads;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVHeadClearS2CPacket(UUID player, int side) {
   public static final int ALL_SIDES = 255;

   public static void encode(FLPVHeadClearS2CPacket var0, FriendlyByteBuf var1) {
      var1.writeUUID(var0.player);
      var1.writeByte(var0.side);
   }

   public static FLPVHeadClearS2CPacket decode(FriendlyByteBuf var0) {
      return new FLPVHeadClearS2CPacket(var0.readUUID(), var0.readUnsignedByte());
   }

   public static void handle(FLPVHeadClearS2CPacket var0, Supplier<Context> var1) {
      ((Context)var1.get()).enqueueWork(() -> DistExecutor.safeRunWhenOn(Dist.CLIENT, () -> () -> ClientHeads.onClear(var0.player, var0.side)));
      ((Context)var1.get()).setPacketHandled(true);
   }
}
