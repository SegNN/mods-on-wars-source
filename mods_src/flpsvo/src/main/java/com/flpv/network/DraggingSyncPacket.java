package com.flpv.network;

import com.flpv.client.FLPVClientData;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record DraggingSyncPacket(UUID draggedUuid) {
   public static void encode(DraggingSyncPacket var0, FriendlyByteBuf var1) {
      if (var0.draggedUuid != null) {
         var1.writeBoolean(true);
         var1.writeUUID(var0.draggedUuid);
      } else {
         var1.writeBoolean(false);
      }
   }

   public static DraggingSyncPacket decode(FriendlyByteBuf var0) {
      return var0.readBoolean() ? new DraggingSyncPacket(var0.readUUID()) : new DraggingSyncPacket(null);
   }

   public static void handle(DraggingSyncPacket var0, Supplier<Context> var1) {
      ((Context)var1.get()).enqueueWork(() -> DistExecutor.safeRunWhenOn(Dist.CLIENT, () -> () -> FLPVClientData.draggedPlayerUuid = var0.draggedUuid()));
      ((Context)var1.get()).setPacketHandled(true);
   }
}
