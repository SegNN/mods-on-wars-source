package com.flpv.network;

import com.flpv.client.patch.FLPVPatchManager;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record SyncCustomPatchS2CPacket(UUID ownerUuid, String patchId, byte[] pngBytes) {
   public static void encode(SyncCustomPatchS2CPacket var0, FriendlyByteBuf var1) {
      var1.writeUUID(var0.ownerUuid());
      var1.writeUtf(var0.patchId());
      var1.writeByteArray(var0.pngBytes());
   }

   public static SyncCustomPatchS2CPacket decode(FriendlyByteBuf var0) {
      return new SyncCustomPatchS2CPacket(var0.readUUID(), var0.readUtf(), var0.readByteArray());
   }

   public static void handle(SyncCustomPatchS2CPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> FLPVPatchManager.savePatchLocal(var0.patchId(), var0.pngBytes())));
      var2.setPacketHandled(true);
   }
}
