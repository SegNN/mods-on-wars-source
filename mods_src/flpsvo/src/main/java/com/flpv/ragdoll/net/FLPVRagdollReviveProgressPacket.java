package com.flpv.ragdoll.net;

import com.flpv.ragdoll.client.RagdollReviveClient;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public final class FLPVRagdollReviveProgressPacket {
   private final int ragdollEntityId;
   private final float progress;

   public FLPVRagdollReviveProgressPacket(int var1, float var2) {
      this.ragdollEntityId = var1;
      this.progress = var2;
   }

   public static void encode(FLPVRagdollReviveProgressPacket var0, FriendlyByteBuf var1) {
      var1.writeVarInt(var0.ragdollEntityId);
      var1.writeFloat(var0.progress);
   }

   public static FLPVRagdollReviveProgressPacket decode(FriendlyByteBuf var0) {
      int var1 = var0.readVarInt();
      float var2 = var0.readFloat();
      return new FLPVRagdollReviveProgressPacket(var1, var2);
   }

   public static void handle(FLPVRagdollReviveProgressPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> RagdollReviveClient.setProgress(var0.ragdollEntityId, var0.progress)));
      var2.setPacketHandled(true);
   }
}
