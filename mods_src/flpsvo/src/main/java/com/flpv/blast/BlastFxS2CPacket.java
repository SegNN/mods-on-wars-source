package com.flpv.blast;

import com.flpv.client.BlastFx;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record BlastFxS2CPacket(float x, float y, float z, float radius, int kind) {
   public static void encode(BlastFxS2CPacket var0, FriendlyByteBuf var1) {
      var1.writeFloat(var0.x);
      var1.writeFloat(var0.y);
      var1.writeFloat(var0.z);
      var1.writeFloat(var0.radius);
      var1.writeByte(var0.kind);
   }

   public static BlastFxS2CPacket decode(FriendlyByteBuf var0) {
      return new BlastFxS2CPacket(var0.readFloat(), var0.readFloat(), var0.readFloat(), Math.min(64.0F, var0.readFloat()), var0.readByte());
   }

   public static void handle(BlastFxS2CPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> BlastFx.receive(var0)));
      var2.setPacketHandled(true);
   }
}
