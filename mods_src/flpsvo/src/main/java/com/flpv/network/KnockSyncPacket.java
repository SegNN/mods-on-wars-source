package com.flpv.network;

import com.flpv.client.FLPVClientData;
import com.flpv.knock.FLPVKnockState;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record KnockSyncPacket(UUID playerId, boolean knocked, long bleedoutEndMs) {
   public static void encode(KnockSyncPacket var0, FriendlyByteBuf var1) {
      var1.writeUUID(var0.playerId);
      var1.writeBoolean(var0.knocked);
      var1.writeLong(var0.bleedoutEndMs);
   }

   public static KnockSyncPacket decode(FriendlyByteBuf var0) {
      return new KnockSyncPacket(var0.readUUID(), var0.readBoolean(), var0.readLong());
   }

   public static void handle(KnockSyncPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> DistExecutor.safeRunWhenOn(Dist.CLIENT, () -> () -> {
         FLPVClientData.setPlayerKnocked(var0.playerId, var0.knocked, var0.bleedoutEndMs);
         FLPVKnockState.setKnocked(var0.playerId, var0.knocked);
      }));
      var2.setPacketHandled(true);
   }
}
