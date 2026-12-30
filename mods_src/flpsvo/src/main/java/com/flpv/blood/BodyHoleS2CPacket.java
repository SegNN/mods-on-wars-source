package com.flpv.blood;

import com.flpv.blood.client.BodyHolesClient;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record BodyHoleS2CPacket(int entityId, byte[] holes) {
   public static final int BYTES = 9;
   public static final int CUT = 8;

   public static void encode(BodyHoleS2CPacket var0, FriendlyByteBuf var1) {
      var1.writeVarInt(var0.entityId);
      var1.writeByteArray(var0.holes);
   }

   public static BodyHoleS2CPacket decode(FriendlyByteBuf var0) {
      return new BodyHoleS2CPacket(var0.readVarInt(), var0.readByteArray(108));
   }

   public static void handle(BodyHoleS2CPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> BodyHolesClient.set(var0)));
      var2.setPacketHandled(true);
   }
}
