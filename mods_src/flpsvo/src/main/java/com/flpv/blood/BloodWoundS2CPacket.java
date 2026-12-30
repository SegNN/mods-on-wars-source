package com.flpv.blood;

import com.flpv.blood.client.BloodWoundsClient;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record BloodWoundS2CPacket(int entityId, float x, float y, float z, byte face, byte strength, boolean head) {
   public static void encode(BloodWoundS2CPacket var0, FriendlyByteBuf var1) {
      var1.writeVarInt(var0.entityId);
      var1.writeFloat(var0.x);
      var1.writeFloat(var0.y);
      var1.writeFloat(var0.z);
      var1.writeByte(var0.face);
      var1.writeByte(var0.strength);
      var1.writeBoolean(var0.head);
   }

   public static BloodWoundS2CPacket decode(FriendlyByteBuf var0) {
      return new BloodWoundS2CPacket(
         var0.readVarInt(), var0.readFloat(), var0.readFloat(), var0.readFloat(), var0.readByte(), var0.readByte(), var0.readBoolean()
      );
   }

   public static void handle(BloodWoundS2CPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> BloodWoundsClient.add(var0)));
      var2.setPacketHandled(true);
   }
}
