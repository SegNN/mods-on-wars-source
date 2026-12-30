package com.flpv.network;

import com.flpv.client.hud.FLPVHitMarkerRenderer;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVHitMarkerPacket(int hitType, float damage, int bodyPartOrdinal) {
   public static final int TYPE_BODY = 0;
   public static final int TYPE_HEADSHOT = 1;
   public static final int TYPE_ARMOR = 2;
   public static final int TYPE_KILL = 3;

   public static void encode(FLPVHitMarkerPacket var0, FriendlyByteBuf var1) {
      var1.writeByte(var0.hitType);
      var1.writeFloat(var0.damage);
      var1.writeByte(var0.bodyPartOrdinal);
   }

   public static FLPVHitMarkerPacket decode(FriendlyByteBuf var0) {
      byte var1 = var0.readByte();
      float var2 = var0.readFloat();
      byte var3 = var0.readByte();
      return new FLPVHitMarkerPacket(var1, var2, var3);
   }

   public static void handle(FLPVHitMarkerPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(
         () -> DistExecutor.safeRunWhenOn(
            Dist.CLIENT, () -> () -> FLPVHitMarkerRenderer.onHitReceived(var0.hitType(), var0.damage(), var0.bodyPartOrdinal())
         )
      );
      var2.setPacketHandled(true);
   }
}
